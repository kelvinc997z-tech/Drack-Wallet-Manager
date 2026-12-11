// DRACK Wallet — Worker OTP verifikasi email (Cloudflare Workers, gratis; tanpa Cloud Functions/Blaze).
//
// POST /otp/request   Authorization: Bearer <Firebase ID token>
//   → membuat kode 6 digit, menyimpan HANYA hash-nya di Firestore otp_codes/{uid} (klien tidak bisa membaca),
//     lalu mengirim email lewat Resend.  200 { sent, email } | { alreadyVerified }
// POST /mcp    Authorization: Bearer <MCP_API_KEY>   MCP pemasaran Threads (mcp.js, Streamable HTTP stateless)
// POST /saweria                  webhook donasi Saweria → aktivasi DRACK Pro (pro.js)
// GET  /logo?k=bk:bca            logo merek dari daftar tetap, PNG ≥ 32 px, cache 30 hari (logo.js)
// GET  /prices?ids=c:BTC,s:SPY   harga kripto (CoinGecko) & ETF/saham (Yahoo) dalam IDR + perubahan 24 jam, cache 45 dtk (prices.js)
// POST /otp/verify    Authorization: Bearer <Firebase ID token>   body { code }
// POST /klepon        Authorization: Bearer <Supabase access token>   body { mode: 'analyze'|'analyze2'|'chat', stats?, input?, question?, history? }
// POST /account/delete  Authorization: Bearer <Supabase access token>   body { confirm: 'HAPUS' }   hapus akun (account.js)
//   → Klepon 1.0 (Gemini) untuk website; batas harian per akun (lihat klepon.js)
//   → bila benar: akun ditandai emailVerified = true (Firebase Auth admin) + profil users/{uid}.
//     200 { verified: true } | { verified: false, reason: 'wrong'|'locked'|'expired', attemptsLeft? }
// Error: { error: { code, message, retryAfterS? } } dengan status HTTP yang sesuai.
import { accessToken, authAdmin, firestore, HttpError, verifyIdToken } from './google.js'
import { klepon } from './klepon.js'
import { deleteAccount } from './account.js'
import { pricesResponse } from './prices.js'
import { logoResponse } from './logo.js'
import { saweriaWebhook } from './pro.js'
import { handleMcp } from './mcp.js'
import { allow, maskUid } from './ratelimit.js'
import { checkCode, isCode, MAX_ATTEMPTS, newCode, nextOtpDoc, otpEmail, sendBlocked } from './otp.js'

const json = (body, status = 200, headers = {}) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', ...headers } })

function corsHeaders(req, env) {
  const origin = req.headers.get('Origin')
  if (!origin) return {} // aplikasi Android (bukan peramban) tidak mengirim Origin
  const allowed = (env.ALLOWED_ORIGINS || '').split(',').map((s) => s.trim()).filter(Boolean)
  const local = /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/.test(origin) && env.ALLOW_LOCALHOST === 'true'
  if (!allowed.includes(origin) && !local) return null
  return { 'Access-Control-Allow-Origin': origin, Vary: 'Origin', 'Access-Control-Allow-Headers': 'Authorization, Content-Type', 'Access-Control-Allow-Methods': 'GET, POST, OPTIONS', 'Access-Control-Max-Age': '86400' }
}

/** Perbaiki JSON yang rusak saat ditempel: baris baru sungguhan di dalam string (mis. private_key) → \\n. */
function escapeNewlinesInStrings(t) {
  let out = '', inStr = false, esc = false
  for (const ch of t) {
    if (inStr) {
      if (esc) { esc = false; out += ch; continue }
      if (ch === '\\') { esc = true; out += ch; continue }
      if (ch === '"') { inStr = false; out += ch; continue }
      if (ch === '\n') { out += '\\n'; continue }
      if (ch === '\r') continue
      out += ch
    } else {
      if (ch === '"') inStr = true
      out += ch
    }
  }
  return out
}

/** Baca kredensial service account dari Secret; toleran terhadap format tempelan yang umum. */
export function parseServiceAccount(env) {
  if (env.FIREBASE_CLIENT_EMAIL && env.FIREBASE_PRIVATE_KEY) {
    return { client_email: env.FIREBASE_CLIENT_EMAIL, private_key: String(env.FIREBASE_PRIVATE_KEY).replace(/\\n/g, '\n'), token_uri: 'https://oauth2.googleapis.com/token' }
  }
  // Terima variasi nama yang umum (huruf kecil, spasi, akhiran _KEY/_JSON)
  const key = Object.keys(env).find((k) => k.trim().toUpperCase().replace(/[\s-]+/g, '_').replace(/_(KEY|JSON)$/, '') === 'FIREBASE_SERVICE_ACCOUNT')
  const raw = key ? env[key] : undefined
  if (raw == null || raw === '') {
    // Hanya NAMA variabel (tanpa isi) agar mudah mengecek salah ketik / salah tempat
    const names = Object.keys(env).filter((k) => typeof env[k] === 'string').sort().join(', ') || '(tidak ada)'
    throw new HttpError(500, 'internal', `Server belum dikonfigurasi: Secret FIREBASE_SERVICE_ACCOUNT tidak ditemukan. Variabel yang terbaca Worker: ${names}.`)
  }
  let sa = typeof raw === 'object' ? raw : null
  if (!sa) {
    let t = String(raw).trim().replace(/^\uFEFF/, '')
    if ((t.startsWith("'") && t.endsWith("'")) || (t.startsWith('`') && t.endsWith('`'))) t = t.slice(1, -1).trim()
    if (!t.startsWith('{') && !t.startsWith('"')) { try { t = atob(t).trim() } catch { /* bukan base64 */ } }
    // Keyboard HP sering mengganti kutip lurus dengan kutip miring (smart punctuation)
    const straight = t.replace(/[\u201C\u201D\u201E\u201F\u2033\u00AB\u00BB]/g, '"').replace(/[\u2018\u2019\u201A\u201B\u2032]/g, "'").replace(/\u00A0/g, ' ')
    for (const cand of [t, escapeNewlinesInStrings(t), straight, escapeNewlinesInStrings(straight)]) {
      try { let v = JSON.parse(cand); if (typeof v === 'string') v = JSON.parse(v); sa = v; break } catch { /* coba perbaikan berikutnya */ }
    }
  }
  if (!sa) {
    // Diagnosa tanpa membuka rahasia: hanya panjang, karakter pembuka/penutup, dan ada/tidaknya kunci penting
    const t = String(raw).trim()
    const hint = `panjang ${t.length} karakter, diawali "${t.slice(0, 1)}" dan diakhiri "${t.slice(-1)}"`
      + `${/client_email/.test(t) ? '' : ', tanpa "client_email"'}${/BEGIN PRIVATE KEY/.test(t) ? '' : ', tanpa "BEGIN PRIVATE KEY"'}`
      + `${/[\u201C\u201D]/.test(t) ? ', berisi kutip miring' : ''}`
    throw new HttpError(500, 'internal', `Server belum dikonfigurasi: isi FIREBASE_SERVICE_ACCOUNT bukan JSON yang valid (${hint}). Isi file utuh biasanya sekitar 2.300 karakter, diawali "{" dan diakhiri "}".`)
  }
  if (!sa.client_email || !sa.private_key) throw new HttpError(500, 'internal', 'Server belum dikonfigurasi: FIREBASE_SERVICE_ACCOUNT tidak memuat client_email/private_key.')
  return { ...sa, private_key: String(sa.private_key).replace(/\\n/g, '\n') }
}

function serviceAccount(env) {
  return parseServiceAccount(env)
}

async function context(req, env, fetchImpl) {
  const auth = req.headers.get('Authorization') || ''
  if (!auth.startsWith('Bearer ')) throw new HttpError(401, 'unauthenticated', 'Silakan masuk terlebih dahulu.')
  const claims = await verifyIdToken(auth.slice(7), env.FIREBASE_PROJECT_ID, fetchImpl)
  const token = await accessToken(serviceAccount(env), fetchImpl)
  const users = authAdmin(env, token, fetchImpl)
  const user = await users.getUser(claims.sub)
  if (!user) throw new HttpError(401, 'unauthenticated', 'Akun tidak ditemukan. Silakan masuk lagi.')
  if (!user.email) throw new HttpError(400, 'failed-precondition', 'Akun ini tidak memiliki email.')
  return { uid: claims.sub, email: user.email, verified: !!user.emailVerified, users, db: firestore(env, token, fetchImpl) }
}

/** Klepon: akun Supabase. Token dicek ke Supabase Auth; token yang sama dipakai untuk RPC kuota (RLS tetap berlaku). */
async function supabaseContext(req, env, fetchImpl) {
  const auth = req.headers.get('Authorization') || ''
  if (!auth.startsWith('Bearer ') || !env.SUPABASE_URL || !env.SUPABASE_PUBLISHABLE_KEY) throw new HttpError(401, 'unauthenticated', 'Silakan masuk terlebih dahulu.')
  const res = await fetchImpl(`${env.SUPABASE_URL}/auth/v1/user`, { headers: { apikey: env.SUPABASE_PUBLISHABLE_KEY, Authorization: auth } })
  if (res.status === 401 || res.status === 403) throw new HttpError(401, 'unauthenticated', 'Sesi berakhir. Silakan masuk lagi.')
  if (!res.ok) throw new HttpError(503, 'unavailable', 'Server akun sedang tidak dapat dihubungi. Coba lagi nanti.')
  const user = await res.json()
  if (!user?.id) throw new HttpError(401, 'unauthenticated', 'Silakan masuk terlebih dahulu.')
  return { uid: user.id, email: user.email, supabaseAuth: auth }
}

async function sendWithResend(env, to, code, idempotencyKey, fetchImpl) {
  if (!env.RESEND_API_KEY) throw new HttpError(500, 'internal', 'Server belum dikonfigurasi (RESEND_API_KEY).')
  const { subject, html, text } = otpEmail(code)
  const res = await fetchImpl('https://api.resend.com/emails', {
    method: 'POST',
    headers: { Authorization: `Bearer ${env.RESEND_API_KEY}`, 'Content-Type': 'application/json', 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify({ from: env.MAIL_FROM, to: [to], subject, html, text }),
  })
  if (!res.ok) {
    console.error('Resend menolak email OTP', res.status, (await res.text()).slice(0, 500))
    throw new HttpError(503, 'unavailable', 'Email verifikasi gagal dikirim. Coba lagi beberapa saat lagi.')
  }
  return (await res.json().catch(() => ({}))).id ?? null
}

async function requestOtp(ctx, env, fetchImpl) {
  if (ctx.verified) return { alreadyVerified: true, email: ctx.email }
  const path = `otp_codes/${ctx.uid}`
  const now = Date.now()
  const prev = await ctx.db.get(path)
  const blocked = sendBlocked(prev?.data, now)
  if (blocked) {
    throw new HttpError(429, 'resource-exhausted', blocked.reason === 'cooldown'
      ? `Tunggu ${blocked.retryAfterS} detik sebelum meminta kode baru.`
      : 'Terlalu banyak permintaan kode. Coba lagi dalam satu jam.', { retryAfterS: blocked.retryAfterS })
  }
  const code = newCode()
  const doc = await nextOtpDoc(prev?.data, code, now, ctx.email)
  // Prasyarat dokumen: dua permintaan bersamaan tidak bisa sama-sama lolos jeda kirim ulang
  await ctx.db.set(path, doc, { precondition: prev ? { updateTime: prev.updateTime } : { exists: false } })
  try {
    const id = await sendWithResend(env, ctx.email, code, `otp-${ctx.uid}-${now}`, fetchImpl)
    console.log('OTP dikirim', maskUid(ctx.uid), id)
  } catch (e) {
    // Email gagal: kembalikan status sebelumnya agar pengguna bisa langsung mencoba lagi
    await ctx.db.set(path, prev?.data ? { ...prev.data } : { ...doc, codeHash: '', lastSentAt: 0, sendsInWindow: Math.max(0, doc.sendsInWindow - 1) }).catch(() => {})
    throw e
  }
  return { sent: true, email: ctx.email, expiresInS: 600, cooldownS: 60 }
}

async function verifyOtp(ctx, body) {
  const code = body?.code
  if (!isCode(code)) throw new HttpError(400, 'invalid-argument', 'Kode harus 6 digit angka.')
  if (ctx.verified) return { verified: true }
  const path = `otp_codes/${ctx.uid}`
  const now = Date.now()
  const cur = await ctx.db.get(path)
  const r = await checkCode(cur?.data, code, now, ctx.email)
  if (r === 'wrong') {
    const attempts = (cur.data.attempts ?? 0) + 1
    await ctx.db.set(path, { ...cur.data, attempts }, { precondition: { updateTime: cur.updateTime } })
    return { verified: false, reason: 'wrong', attemptsLeft: Math.max(0, MAX_ATTEMPTS - attempts) }
  }
  if (r === 'locked') return { verified: false, reason: 'locked' }
  if (r !== 'ok') return { verified: false, reason: 'expired' }
  await ctx.db.set(path, { ...cur.data, used: true, verifiedAt: now }, { precondition: { updateTime: cur.updateTime } })
  await ctx.users.markEmailVerified(ctx.uid)
  await ctx.db.set(`users/${ctx.uid}`, { emailOtpVerified: true, emailOtpVerifiedAt: now }, { mask: ['emailOtpVerified', 'emailOtpVerifiedAt'] }).catch((e) => console.warn('profil tidak diperbarui', e.message))
  console.log('Email terverifikasi lewat OTP', maskUid(ctx.uid))
  return { verified: true }
}

export async function handle(req, env, fetchImpl = fetch) {
  const url = new URL(req.url)
  const cors = corsHeaders(req, env)
  if (cors === null) return json({ error: { code: 'forbidden', message: 'Origin tidak diizinkan.' } }, 403)
  if (req.method === 'OPTIONS') return new Response(null, { status: 204, headers: cors })
  if (url.pathname === '/mcp') return handleMcp(req, env, fetchImpl) // sebelum validasi rute lain; autentikasi di mcp.js
  if (req.method === 'GET' && url.pathname === '/') return json({ ok: true, service: 'drack-otp', klepon: 2 }, 200, cors)
  const tooMany = () => json({ error: { code: 'resource-exhausted', message: 'Terlalu banyak permintaan. Coba lagi sebentar.', retryAfterS: 60 } }, 429, { ...cors, 'Retry-After': '60' })
  if (req.method === 'GET' && url.pathname === '/logo') {
    if (!allow(req, 'logo', 300)) return tooMany()
    return logoResponse(url, fetchImpl, cors)
  }
  if (req.method === 'GET' && url.pathname === '/prices') {
    if (!allow(req, 'prices', 60)) return tooMany()
    try { return await pricesResponse(url, fetchImpl, cors) } catch (e) {
      if (e instanceof HttpError) return json({ error: { code: e.code, message: e.message } }, e.status, cors)
      console.error('Harga gagal', e?.stack || e)
      return json({ error: { code: 'unavailable', message: 'Harga sedang tidak dapat dimuat.' } }, 503, cors)
    }
  }
  if (req.method === 'POST' && url.pathname === '/saweria') {
    try { return json(await saweriaWebhook(req, env, fetchImpl), 200, cors) } catch (e) {
      if (e instanceof HttpError) return json({ error: { code: e.code, message: e.message } }, e.status, cors)
      console.error('Saweria gagal', e?.stack || e)
      return json({ error: { code: 'internal', message: 'Gagal.' } }, 500, cors)
    }
  }
  if (req.method !== 'POST' || !['/otp/request', '/otp/verify', '/klepon', '/account/delete'].includes(url.pathname)) return json({ error: { code: 'not-found', message: 'Tidak ditemukan.' } }, 404, cors)
  try {
    const raw = await req.text()
    if (raw.length > (url.pathname === '/klepon' ? 700_000 : 1024)) throw new HttpError(413, 'invalid-argument', 'Permintaan terlalu besar.')
    let body = {}
    if (raw) { try { body = JSON.parse(raw) } catch { throw new HttpError(400, 'invalid-argument', 'Format permintaan tidak valid.') } }
    if (url.pathname === '/account/delete' && !allow(req, 'account-delete', 5)) return tooMany()
    const ctx = url.pathname === '/klepon' || url.pathname === '/account/delete' ? await supabaseContext(req, env, fetchImpl) : await context(req, env, fetchImpl)
    const out = url.pathname === '/otp/request' ? await requestOtp(ctx, env, fetchImpl)
      : url.pathname === '/klepon' ? await klepon(ctx, env, body, fetchImpl)
      : url.pathname === '/account/delete' ? await deleteAccount(ctx, env, body, fetchImpl)
      : await verifyOtp(ctx, body)
    return json(out, 200, cors)
  } catch (e) {
    if (e instanceof HttpError) {
      if (e.status >= 500) console.error(e.code, e.message, e.extra?.detail ?? '')
      return json({ error: { code: e.code, message: e.message, ...(e.extra?.retryAfterS ? { retryAfterS: e.extra.retryAfterS } : {}) } }, e.status, cors)
    }
    console.error('Galat tak terduga', e?.stack || e)
    return json({ error: { code: 'internal', message: 'Terjadi gangguan di server. Coba lagi.' } }, 500, cors)
  }
}

export default { fetch: (req, env) => handle(req, env) }
