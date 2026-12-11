import { test } from 'node:test'
import assert from 'node:assert/strict'
import { checkCode, hashCode, isCode, MAX_ATTEMPTS, newCode, nextOtpDoc, otpEmail, sendBlocked } from '../src/otp.js'
import { handle } from '../src/index.js'
import { verifyIdToken } from '../src/google.js'

// ------------------------------------------------------------ logika OTP
test('kode 6 digit acak & validasi format', () => {
  const seen = new Set()
  for (let i = 0; i < 300; i++) { const c = newCode(); assert.match(c, /^[0-9]{6}$/); seen.add(c) }
  assert.ok(seen.size > 290)
  assert.equal(isCode('123456'), true); assert.equal(isCode('12345'), false); assert.equal(isCode('12a456'), false); assert.equal(isCode(123456), false)
})

test('hash tidak memuat kode; benar diterima, salah ditolak', async () => {
  const d = await nextOtpDoc(null, '482913', 1_000_000, 'a@b.c')
  assert.ok(!JSON.stringify(d).includes('482913'))
  assert.equal(d.codeHash, await hashCode(d.salt, '482913'))
  assert.equal(await checkCode(d, '482913', 1_001_000, 'a@b.c'), 'ok')
  assert.equal(await checkCode(d, '000000', 1_001_000, 'a@b.c'), 'wrong')
  assert.equal(await checkCode(d, '482913', 1_001_000, 'lain@b.c'), 'expired') // email akun berubah
})

test('kedaluwarsa, sudah dipakai, terkunci, tidak ada', async () => {
  const d = await nextOtpDoc(null, '111111', 1_000_000, 'a@b.c')
  assert.equal(await checkCode(d, '111111', 1_000_000 + 600_001, 'a@b.c'), 'expired')
  assert.equal(await checkCode({ ...d, used: true }, '111111', 1_000_000, 'a@b.c'), 'expired')
  assert.equal(await checkCode({ ...d, attempts: MAX_ATTEMPTS }, '111111', 1_000_000, 'a@b.c'), 'locked')
  assert.equal(await checkCode(null, '111111', 1_000_000, 'a@b.c'), 'missing')
})

test('jeda 60 detik dan maks. 5 email per jam', async () => {
  let now = 10_000_000, prev = null
  for (let i = 0; i < 5; i++) {
    assert.equal(sendBlocked(prev, now), null)
    prev = await nextOtpDoc(prev, '123456', now, 'a@b.c')
    assert.equal(sendBlocked(prev, now + 30_000)?.reason, 'cooldown')
    now += 61_000
  }
  assert.equal(sendBlocked(prev, now)?.reason, 'hourly')
  assert.equal(sendBlocked(prev, prev.windowStart + 3_600_001), null)
})

test('isi email memuat kode & peringatan', () => {
  const e = otpEmail('905172')
  assert.match(e.subject, /905172/); assert.match(e.text, /905172/); assert.match(e.html, /Jangan bagikan/)
})

// ------------------------------------------------------------ verifikasi ID token (kunci RSA buatan sendiri)
const PROJECT = 'demo-drack'
const b64u = (b) => Buffer.from(b).toString('base64url')
const { publicKey, privateKey } = await crypto.subtle.generateKey({ name: 'RSASSA-PKCS1-v1_5', modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: 'SHA-256' }, true, ['sign', 'verify'])
const jwk = { ...(await crypto.subtle.exportKey('jwk', publicKey)), kid: 'k1', alg: 'RS256', use: 'sig' }
async function idToken(claims = {}, header = {}) {
  const now = Math.floor(Date.now() / 1000)
  const h = b64u(JSON.stringify({ alg: 'RS256', kid: 'k1', typ: 'JWT', ...header }))
  const p = b64u(JSON.stringify({ iss: `https://securetoken.google.com/${PROJECT}`, aud: PROJECT, sub: 'uid1', iat: now, exp: now + 3600, auth_time: now, email: 'user@contoh.com', ...claims }))
  const sig = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', privateKey, new TextEncoder().encode(`${h}.${p}`))
  return `${h}.${p}.${b64u(sig)}`
}

// Layanan Google, Firestore, dan Resend tiruan
function fakeGoogle() {
  const st = { docs: new Map(), user: { localId: 'uid1', email: 'user@contoh.com', emailVerified: false }, emails: [], ver: 0, resendFail: false }
  const res = (body, status = 200, headers = {}) => new Response(typeof body === 'string' ? body : JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json', ...headers } })
  const toFields = (o) => Object.fromEntries(Object.entries(o).map(([k, v]) => [k, typeof v === 'string' ? { stringValue: v } : typeof v === 'boolean' ? { booleanValue: v } : { integerValue: String(v) }]))
  st.fetch = async (url, init = {}) => {
    const u = new URL(url)
    if (u.href.startsWith('https://www.googleapis.com/service_accounts')) return res({ keys: [jwk] }, 200, { 'cache-control': 'max-age=600' })
    if (u.hostname === 'oauth2.googleapis.com') return res({ access_token: 'ya29.test', expires_in: 3600 })
    if (u.hostname === 'identitytoolkit.googleapis.com') {
      if (u.pathname.endsWith('accounts:lookup')) return res({ users: [st.user] })
      if (u.pathname.endsWith('accounts:update')) { st.user.emailVerified = JSON.parse(init.body).emailVerified; return res({}) }
    }
    if (u.hostname === 'firestore.googleapis.com') {
      const path = decodeURIComponent(u.pathname.split('/documents/')[1])
      const cur = st.docs.get(path)
      if (!init.method || init.method === 'GET') return cur ? res({ fields: toFields(cur.data), updateTime: cur.updateTime }) : res({ error: {} }, 404)
      const exists = u.searchParams.get('currentDocument.exists'), ut = u.searchParams.get('currentDocument.updateTime')
      if ((exists === 'false' && cur) || (ut && (!cur || cur.updateTime !== ut))) return res({ error: { status: 'FAILED_PRECONDITION' } }, 400)
      const incoming = Object.fromEntries(Object.entries(JSON.parse(init.body).fields).map(([k, v]) => [k, v.stringValue ?? v.booleanValue ?? Number(v.integerValue)]))
      const mask = u.searchParams.getAll('updateMask.fieldPaths')
      st.docs.set(path, { data: mask.length ? { ...(cur?.data ?? {}), ...incoming } : incoming, updateTime: `t${++st.ver}` })
      return res({})
    }
    if (u.hostname === 'api.resend.com') {
      if (st.resendFail) return res({ message: 'down' }, 500)
      const b = JSON.parse(init.body); st.emails.push(b); return res({ id: 'em_' + st.emails.length })
    }
    throw new Error('host tak terduga ' + url)
  }
  return st
}

const SA = { client_email: 'sa@demo.iam.gserviceaccount.com', private_key_id: 'x', token_uri: 'https://oauth2.googleapis.com/token',
  private_key: `-----BEGIN PRIVATE KEY-----\n${Buffer.from(await crypto.subtle.exportKey('pkcs8', privateKey)).toString('base64')}\n-----END PRIVATE KEY-----\n` }
const ENV = { FIREBASE_PROJECT_ID: PROJECT, FIRESTORE_DATABASE_ID: 'db1', MAIL_FROM: 'DRACK <no-reply@drack.site>', RESEND_API_KEY: 're_test',
  FIREBASE_SERVICE_ACCOUNT: JSON.stringify(SA), ALLOWED_ORIGINS: 'https://drack.site' }
const call = async (g, path, { token, body, origin = 'https://drack.site', method = 'POST' } = {}) => {
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`
  if (origin) headers.Origin = origin
  const r = await handle(new Request('https://otp.test' + path, { method, headers, body: body ? JSON.stringify(body) : undefined }), ENV, g.fetch)
  return { status: r.status, body: r.status === 204 ? null : await r.json(), headers: r.headers }
}

test('ID token: valid diterima; tanda tangan/klaim salah ditolak', async () => {
  const g = fakeGoogle()
  assert.equal((await verifyIdToken(await idToken(), PROJECT, g.fetch)).sub, 'uid1')
  await assert.rejects(verifyIdToken(await idToken({ aud: 'proyek-lain' }), PROJECT, g.fetch))
  await assert.rejects(verifyIdToken(await idToken({ exp: Math.floor(Date.now() / 1000) - 10 }), PROJECT, g.fetch))
  await assert.rejects(verifyIdToken(await idToken({}, { alg: 'none' }), PROJECT, g.fetch))
  const t = await idToken(); const forged = t.split('.'); forged[1] = b64u(JSON.stringify({ ...JSON.parse(Buffer.from(forged[1], 'base64url')), sub: 'korban' }))
  await assert.rejects(verifyIdToken(forged.join('.'), PROJECT, g.fetch))
})

test('alur lengkap: kirim kode → salah → benar → akun terverifikasi', async () => {
  const g = fakeGoogle(); const token = await idToken()
  const r1 = await call(g, '/otp/request', { token })
  assert.equal(r1.status, 200); assert.equal(r1.body.sent, true); assert.equal(r1.headers.get('access-control-allow-origin'), 'https://drack.site')
  assert.equal(g.emails.length, 1); assert.deepEqual(g.emails[0].to, ['user@contoh.com'])
  const code = /\b(\d{6})\b/.exec(g.emails[0].text)[1]
  assert.ok(!JSON.stringify([...g.docs.values()]).includes(code), 'kode tidak boleh tersimpan')
  const again = await call(g, '/otp/request', { token })
  assert.equal(again.status, 429); assert.ok(again.body.error.retryAfterS > 0)
  const wrong = await call(g, '/otp/verify', { token, body: { code: code === '000000' ? '111111' : '000000' } })
  assert.deepEqual(wrong.body, { verified: false, reason: 'wrong', attemptsLeft: MAX_ATTEMPTS - 1 })
  const ok = await call(g, '/otp/verify', { token, body: { code } })
  assert.deepEqual(ok.body, { verified: true })
  assert.equal(g.user.emailVerified, true)
  assert.equal(g.docs.get('users/uid1').data.emailOtpVerified, true)
  const reuse = await call(g, '/otp/request', { token })
  assert.equal(reuse.body.alreadyVerified, true)
})

test('terkunci setelah 5 kali salah', async () => {
  const g = fakeGoogle(); const token = await idToken()
  await call(g, '/otp/request', { token })
  const code = /\b(\d{6})\b/.exec(g.emails[0].text)[1]
  const bad = code === '000000' ? '111111' : '000000'
  for (let i = 0; i < MAX_ATTEMPTS; i++) await call(g, '/otp/verify', { token, body: { code: bad } })
  assert.deepEqual((await call(g, '/otp/verify', { token, body: { code } })).body, { verified: false, reason: 'locked' })
  assert.equal(g.user.emailVerified, false)
})

test('tanpa token / origin asing / kode tidak valid ditolak; Resend gagal tidak memakan jeda', async () => {
  const g = fakeGoogle(); const token = await idToken()
  assert.equal((await call(g, '/otp/request')).status, 401)
  assert.equal((await call(g, '/otp/request', { token, origin: 'https://jahat.example' })).status, 403)
  assert.equal((await call(g, '/otp/verify', { token, body: { code: '12' } })).status, 400)
  assert.equal((await call(g, '/otp/request', { token, origin: null })).status, 200) // aplikasi Android (tanpa Origin)
  const g2 = fakeGoogle(); g2.resendFail = true
  assert.equal((await call(g2, '/otp/request', { token })).status, 503)
  g2.resendFail = false
  assert.equal((await call(g2, '/otp/request', { token })).status, 200, 'bisa langsung coba lagi setelah email gagal')
  const pre = await call(g, '/otp/request', { token, method: 'OPTIONS' })
  assert.equal(pre.status, 204)
})

// ------------------------------------------------------------ format Secret yang rusak saat ditempel
import { parseServiceAccount } from '../src/index.js'
test('FIREBASE_SERVICE_ACCOUNT: toleran terhadap format tempelan umum', () => {
  const good = JSON.stringify(SA)
  const variants = {
    asli: good,
    rapi: JSON.stringify(SA, null, 2),
    baris_baru_di_private_key: good.replace(/\\n/g, '\n'),          // \n menjadi baris baru sungguhan
    dikutip_tunggal: `'${good}'`,
    base64: Buffer.from(good).toString('base64'),
    string_ganda: JSON.stringify(good),
    crlf: JSON.stringify(SA, null, 2).replace(/\n/g, '\r\n'),
    kutip_miring: good.replace(/"/g, (_, i) => (i % 2 ? '\u201D' : '\u201C')),
  }
  for (const [name, v] of Object.entries(variants)) {
    const sa = parseServiceAccount({ FIREBASE_SERVICE_ACCOUNT: v })
    assert.equal(sa.client_email, SA.client_email, name)
    assert.ok(sa.private_key.includes('-----BEGIN PRIVATE KEY-----\n'), name)
  }
  assert.throws(() => parseServiceAccount({ MAIL_FROM: 'x' }), /tidak ditemukan.*MAIL_FROM/)
  assert.equal(parseServiceAccount({ ' firebase_service_account_key ': JSON.stringify(SA) }).client_email, SA.client_email)
  assert.throws(() => parseServiceAccount({ FIREBASE_SERVICE_ACCOUNT: 'bukan json' }), /bukan JSON yang valid \(panjang 10 karakter/)
  assert.throws(() => parseServiceAccount({ FIREBASE_SERVICE_ACCOUNT: '{"type":"service_account"}' }), /client_email/)
  assert.equal(parseServiceAccount({ FIREBASE_CLIENT_EMAIL: 'a@b', FIREBASE_PRIVATE_KEY: 'X\\nY' }).private_key, 'X\nY')
})

test('alur tetap jalan dengan Secret yang barisnya rusak', async () => {
  const g = fakeGoogle(); const token = await idToken()
  const broken = { ...ENV, FIREBASE_SERVICE_ACCOUNT: JSON.stringify(SA).replace(/\\n/g, '\n') }
  const r = await handle(new Request('https://otp.test/otp/request', { method: 'POST', headers: { Authorization: `Bearer ${token}`, Origin: 'https://drack.site' } }), broken, g.fetch)
  assert.equal(r.status, 200)
})

// ------------------------------------------------------------ Klepon (Gemini lewat Worker)
import { DAILY_LIMIT, parseKleponBody } from '../src/klepon.js'
const SB = 'https://sb.test'
const withGemini = (g, reply) => async (url, init) => {
  const u = String(url)
  if (u === `${SB}/auth/v1/user`) return init.headers.Authorization === 'Bearer sb-user-token' ? new Response(JSON.stringify({ id: 'uuid-1', email: 'user@contoh.com' })) : new Response('{}', { status: 401 })
  if (u === `${SB}/rest/v1/rpc/klepon_consume_v2`) {
    if (!g.v2) return new Response('{"code":"PGRST202"}', { status: 404 }) // migrasi 0010 belum dijalankan → fungsi lama
    g.used = (g.used ?? 0) + 1
    return new Response(JSON.stringify(g.used > 3 ? null : { used: g.used, limit: 3, pro: false }))
  }
  if (u === `${SB}/rest/v1/rpc/klepon_consume_self`) {
    assert.equal(init.headers.Authorization, 'Bearer sb-user-token')
    g.used = (g.used ?? 0) + 1
    return new Response(JSON.stringify(g.used > DAILY_LIMIT ? null : g.used))
  }
  if (u.includes('generativelanguage.googleapis.com')) {
    g.lastGemini = { url: String(url), key: init.headers['x-goog-api-key'], body: JSON.parse(init.body) }
    return new Response(JSON.stringify({ candidates: [{ content: { parts: [{ text: reply }] } }] }), { status: 200, headers: { 'Content-Type': 'application/json' } })
  }
  return g.fetch(url, init)
}
const KENV = { ...ENV, SUPABASE_URL: SB, SUPABASE_PUBLISHABLE_KEY: 'sb_publishable_x' }
const kcall = async (g, fetchImpl, body, env = { ...KENV, GEMINI_API_KEY: 'AIza-test' }, token = 'sb-user-token') => {
  const r = await handle(new Request('https://otp.test/klepon', { method: 'POST', headers: { Authorization: `Bearer ${token}`, Origin: 'https://drack.site', 'Content-Type': 'application/json' }, body: JSON.stringify(body) }), env, fetchImpl)
  return { status: r.status, body: await r.json() }
}

test('Klepon: tanya jawab & analisis lewat Gemini, kunci API tidak bocor', async () => {
  const g = fakeGoogle()
  const chat = await kcall(g, withGemini(g, 'Belanja Anda naik 28%.'), { mode: 'chat', stats: 'Pemasukan: Rp 8.500.000', question: 'Paling boros di mana?', history: [{ role: 'user', text: 'halo' }, { role: 'model', text: 'Halo!' }] })
  assert.equal(chat.status, 200); assert.equal(chat.body.answer, 'Belanja Anda naik 28%.'); assert.equal(chat.body.remaining, DAILY_LIMIT - 1)
  assert.equal(g.lastGemini.key, 'AIza-test'); assert.ok(!g.lastGemini.url.includes('AIza'), 'kunci lewat header, bukan URL')
  assert.match(g.lastGemini.body.systemInstruction.parts[0].text, /Klepon 1\.0/)
  const an = await kcall(g, withGemini(g, JSON.stringify({ summary: 'Sehat.', recommendations: [] })), { mode: 'analyze', stats: 'Pemasukan: Rp 8.500.000' })
  assert.equal(an.status, 200); assert.equal(an.body.report.summary, 'Sehat.')
  assert.equal(g.lastGemini.body.generationConfig.responseMimeType, 'application/json')
})

test('Klepon: tanpa GEMINI_API_KEY → 503; input tidak valid → 400; batas harian → 429', async () => {
  const g = fakeGoogle()
  assert.equal((await kcall(g, withGemini(g, 'x'), { mode: 'chat', stats: 's', question: 'q' }, KENV)).status, 503)
  assert.equal((await kcall(g, withGemini(g, 'x'), { mode: 'chat', stats: 's', question: 'q' }, undefined, await idToken())).status, 401, 'token Firebase ditolak')
  assert.equal((await kcall(g, withGemini(g, 'x'), { mode: 'bebas', stats: 's' })).status, 400)
  assert.equal((await kcall(g, withGemini(g, 'x'), { mode: 'chat', stats: 's', question: '   ' })).status, 400)
  g.used = DAILY_LIMIT
  assert.equal((await kcall(g, withGemini(g, 'x'), { mode: 'chat', stats: 's', question: 'q' })).status, 429)
  assert.throws(() => parseKleponBody({ mode: 'chat', stats: '', question: 'q' }))
  assert.equal(parseKleponBody({ mode: 'chat', stats: 's', question: 'q', history: Array(30).fill({ role: 'user', text: 'a' }) }).history.length, 10)
})

test('Klepon v2 (migrasi 0010): akun Gratis 3× per bulan lalu 429 dengan pesan Pro', async () => {
  const g = { fetch: async () => new Response('{}', { status: 404 }), v2: true }
  for (let i = 0; i < 3; i++) assert.equal((await kcall(g, withGemini(g, 'ok'), { mode: 'chat', stats: 's', question: 'q' })).status, 200)
  const r = await kcall(g, withGemini(g, 'ok'), { mode: 'chat', stats: 's', question: 'q' })
  assert.equal(r.status, 429)
  assert.match(r.body.error.message, /DRACK Pro/)
})

// ------------------------------------------------------------ hapus akun (account.js)
const acall = async (calls, over = {}, body = { confirm: 'HAPUS' }, env = { ...KENV, SUPABASE_SERVICE_KEY: 'sb_secret_x' }, token = 'sb-user-token') => {
  const f = async (url, init) => {
    const u = String(url)
    calls.push(`${init?.method ?? 'GET'} ${u}`)
    if (u === `${SB}/auth/v1/user`) return init.headers.Authorization === 'Bearer sb-user-token' ? new Response(JSON.stringify({ id: 'uuid-9', email: 'u@contoh.com' })) : new Response('{}', { status: 401 })
    if (u === `${SB}/rest/v1/rpc/drack_account_delete_prepare`) { assert.equal(JSON.parse(init.body).p_uid, 'uuid-9'); return over.prep ?? new Response('"couple_kept_for_partner"') }
    if (u === `${SB}/auth/v1/admin/users/uuid-9`) { assert.equal(init.headers.apikey, 'sb_secret_x'); return over.del ?? new Response('{}') }
    throw new Error('panggilan tak terduga ' + u)
  }
  const r = await handle(new Request('https://otp.test/account/delete', { method: 'POST', headers: { Authorization: `Bearer ${token}`, Origin: 'https://drack.site', 'Content-Type': 'application/json' }, body: JSON.stringify(body) }), env, f)
  return { status: r.status, body: await r.json() }
}

test('hapus akun: siapkan ruang pasangan lalu hapus pengguna', async () => {
  const calls = []
  const r = await acall(calls)
  assert.equal(r.status, 200); assert.deepEqual(r.body, { deleted: true, couple: 'couple_kept_for_partner' })
  assert.ok(calls.indexOf(`POST ${SB}/rest/v1/rpc/drack_account_delete_prepare`) < calls.indexOf(`DELETE ${SB}/auth/v1/admin/users/uuid-9`))
})

test('hapus akun: tanpa konfirmasi, tanpa sesi, atau tanpa kunci server → tidak ada yang dihapus', async () => {
  let calls = []
  assert.equal((await acall(calls, {}, { confirm: 'hapus' })).status, 400)
  assert.ok(!calls.some((c) => c.startsWith('DELETE')))
  calls = []
  assert.equal((await acall(calls, {}, { confirm: 'HAPUS' }, undefined, 'token-salah')).status, 401)
  assert.ok(!calls.some((c) => c.startsWith('DELETE')))
  calls = []
  assert.equal((await acall(calls, {}, { confirm: 'HAPUS' }, KENV)).status, 503)
  assert.ok(!calls.some((c) => c.startsWith('DELETE')))
})

test('hapus akun: gagal tertutup bila persiapan ruang pasangan gagal (migrasi belum jalan)', async () => {
  const calls = []
  const r = await acall(calls, { prep: new Response('{"code":"PGRST202"}', { status: 404 }) })
  assert.equal(r.status, 503)
  assert.ok(!calls.some((c) => c.startsWith('DELETE')))
})
