// POST /saweria — webhook donasi Saweria → aktivasi DRACK Pro.
// Signature: header Saweria-Callback-Signature = HMAC-SHA256(stream key, version+id+amount_raw+donator_name+donator_email), hex.
// Kode akun "DRK-XXXXXXXX" (Pengaturan → DRACK Pro) dibaca dari pesan donasi; aktivasi di Supabase lewat RPC pro_grant_saweria
// (token PRO_WEBHOOK_TOKEN, satu id donasi sekali; nominal minimal dicek di SQL: Rp 99.000 promo s.d. 27 Des 2026, lalu Rp 129.000).
// Bukti asal Saweria: signature (secret SAWERIA_STREAM_KEY) bila diisi; selain itu kunci rahasia di URL webhook
// /saweria?k=... (secret SAWERIA_HOOK_SECRET, min. 32 karakter) — URL itu hanya diisi pemilik di dasbor Saweria.
// Kode "DRK-NXXXXXXX" milik NKRI Simulator: diteruskan ke Worker nkri-akun lewat service binding NKRI. N bukan heksa, jadi
// findCode tidak pernah menganggapnya kode Pro, dan jalur Pro berjalan tanpa menyentuh NKRI sama sekali.
import { HttpError } from './google.js'
import { maskCode } from './ratelimit.js'

export const PRO_PRICE = 129000
const enc = new TextEncoder()

export async function saweriaSignature(key, p) {
  const k = await crypto.subtle.importKey('raw', enc.encode(key), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign'])
  const data = `${p.version ?? ''}${p.id ?? ''}${p.amount_raw ?? ''}${p.donator_name ?? ''}${p.donator_email ?? ''}`
  return [...new Uint8Array(await crypto.subtle.sign('HMAC', k, enc.encode(data)))].map((b) => b.toString(16).padStart(2, '0')).join('')
}

const sameHex = (a, b) => {
  if (typeof a !== 'string' || typeof b !== 'string' || a.length !== b.length) return false
  let d = 0
  for (let i = 0; i < a.length; i++) d |= a.charCodeAt(i) ^ b.charCodeAt(i)
  return d === 0
}

/** "... drk-1a2b3c4d ..." → "DRK-1A2B3C4D" (boleh tanpa tanda hubung). */
export const findCode = (msg) => {
  const m = /\bDRK-?([0-9A-F]{8})\b/i.exec(String(msg ?? ''))
  return m ? `DRK-${m[1].toUpperCase()}` : null
}

/** "... drk-n2345678 ..." → "DRK-N2345678" (kode bayar NKRI Simulator). */
export const findNkriCode = (msg) => {
  const m = /\bDRK[-\s\u2010-\u2015]*(N[2-9A-HJKMNP-TV-Z]{7})\b/i.exec(String(msg ?? ''))
  return m ? `DRK-${m[1].toUpperCase()}` : null
}

/** Catat pembayaran NKRI. Aman diulang: satu id donasi dihitung sekali di nkri-akun. */
async function nkriPaid(env, code, p) {
  try {
    const result = await env.NKRI.bayar({ transaksi: String(p.id ?? ''), kode: code, nominal: Number(p.amount_raw) })
    console.log('Saweria NKRI', p.id, maskCode(code), p.amount_raw, result)
    return { result: `nkri_${result}` }
  } catch (e) {
    console.error('Pembayaran NKRI gagal dicatat', p.id, maskCode(code), p.amount_raw, e?.message)
    throw new HttpError(503, 'unavailable', 'Pembayaran NKRI gagal dicatat, coba lagi.')
  }
}

export async function saweriaWebhook(req, env, fetchImpl = fetch) {
  const hook = env.SAWERIA_HOOK_SECRET && env.SAWERIA_HOOK_SECRET.length >= 32 ? env.SAWERIA_HOOK_SECRET : null
  if ((!env.SAWERIA_STREAM_KEY && !hook) || !env.PRO_WEBHOOK_TOKEN || !env.SUPABASE_SERVICE_KEY) throw new HttpError(503, 'unavailable', 'Webhook Saweria belum dikonfigurasi.')
  const raw = await req.text()
  if (raw.length > 8192) throw new HttpError(413, 'invalid-argument', 'Permintaan terlalu besar.')
  let p
  try { p = JSON.parse(raw) } catch { throw new HttpError(400, 'invalid-argument', 'JSON tidak valid.') }
  if (env.SAWERIA_STREAM_KEY) {
    const sig = req.headers.get('Saweria-Callback-Signature')
    if (!sig || !sameHex(sig.toLowerCase(), await saweriaSignature(env.SAWERIA_STREAM_KEY, p))) throw new HttpError(403, 'permission-denied', 'Signature tidak valid.')
  } else if (!sameHex(new URL(req.url).searchParams.get('k') ?? '', hook)) {
    throw new HttpError(403, 'permission-denied', 'Kunci webhook tidak valid.')
  }
  if (p.type !== 'donation') return { result: 'ignored' }
  const code = findCode(p.message)
  if (!code) {
    const nkri = findNkriCode(p.message)
    return nkri ? nkriPaid(env, nkri, p) : { result: 'no_code' }
  }
  // Gagal tertutup: hanya service_role (fungsi tertutup untuk anon sejak migrasi 0012); tanpa fallback ke kunci publik.
  const key = env.SUPABASE_SERVICE_KEY
  const res = await fetchImpl(`${env.SUPABASE_URL}/rest/v1/rpc/pro_grant_saweria`, {
    method: 'POST',
    // Kunci baru (sb_secret_/sb_publishable_) bukan JWT: cukup di apikey. Authorization hanya untuk kunci JWT lama.
    headers: { apikey: key, ...(key.startsWith('eyJ') ? { Authorization: `Bearer ${key}` } : {}), 'Content-Type': 'application/json' },
    body: JSON.stringify({ p_token: env.PRO_WEBHOOK_TOKEN, p_code: code, p_ref: String(p.id ?? ''), p_amount: Number(p.amount_raw) }),
  })
  if (!res.ok) {
    console.error('Aktivasi Pro gagal', res.status, (await res.text()).slice(0, 300))
    throw new HttpError(503, 'unavailable', 'Aktivasi Pro gagal, coba lagi.')
  }
  const result = await res.json()
  console.log('Saweria', p.id, maskCode(code), p.amount_raw, result)
  return { result }
}
