// Logika OTP murni (WebCrypto; jalan di Cloudflare Workers & Node 20+): kode, hash, jeda kirim ulang, batas percobaan, isi email.

export const OTP_LENGTH = 6
export const OTP_TTL_MS = 10 * 60_000        // kode berlaku 10 menit
export const RESEND_COOLDOWN_MS = 60_000     // minimal 60 detik antar-pengiriman
export const MAX_SENDS_PER_HOUR = 5          // maks. 5 email per jam per akun
export const MAX_ATTEMPTS = 5                // maks. 5 kali salah per kode
const HOUR = 3_600_000

const hex = (buf) => [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, '0')).join('')

/** Kode 6 digit acak tanpa bias (rejection sampling). */
export function newCode() {
  const out = []
  const buf = new Uint8Array(1)
  while (out.length < OTP_LENGTH) {
    crypto.getRandomValues(buf)
    if (buf[0] < 250) out.push(buf[0] % 10)
  }
  return out.join('')
}

export const newSalt = () => hex(crypto.getRandomValues(new Uint8Array(16)))

export async function hashCode(salt, code) {
  return hex(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(`${salt}:${code}`)))
}

/** Perbandingan waktu-konstan dua string hex. */
export function sameHash(a, b) {
  a = String(a); b = String(b)
  if (!a || a.length !== b.length) return false
  let diff = 0
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i)
  return diff === 0
}

/** null bila boleh mengirim kode baru, atau { reason, retryAfterS }. */
export function sendBlocked(prev, now) {
  if (!prev) return null
  if (prev.lastSentAt && now - prev.lastSentAt < RESEND_COOLDOWN_MS)
    return { reason: 'cooldown', retryAfterS: Math.ceil((RESEND_COOLDOWN_MS - (now - prev.lastSentAt)) / 1000) }
  const windowStart = prev.windowStart ?? 0
  if (now - windowStart < HOUR && (prev.sendsInWindow ?? 0) >= MAX_SENDS_PER_HOUR)
    return { reason: 'hourly', retryAfterS: Math.ceil((HOUR - (now - windowStart)) / 1000) }
  return null
}

/** Dokumen OTP baru — hanya hash yang disimpan, tidak pernah kodenya. */
export async function nextOtpDoc(prev, code, now, email) {
  const salt = newSalt()
  const inWindow = prev?.windowStart && now - prev.windowStart < HOUR
  return {
    codeHash: await hashCode(salt, code), salt, email, expiresAt: now + OTP_TTL_MS, attempts: 0, used: false,
    lastSentAt: now, windowStart: inWindow ? prev.windowStart : now, sendsInWindow: inWindow ? (prev.sendsInWindow ?? 0) + 1 : 1,
  }
}

/** 'ok' | 'wrong' | 'expired' | 'locked' | 'missing' */
export async function checkCode(doc, input, now, email) {
  if (!doc || !doc.codeHash) return 'missing'
  if (doc.email && email && doc.email !== email) return 'expired'
  if (doc.used || now > doc.expiresAt) return 'expired'
  if ((doc.attempts ?? 0) >= MAX_ATTEMPTS) return 'locked'
  return sameHash(await hashCode(doc.salt, input), doc.codeHash) ? 'ok' : 'wrong'
}

export const isCode = (v) => typeof v === 'string' && /^[0-9]{6}$/.test(v)

export function otpEmail(code) {
  const digits = code.split('').map((d) => `<td style="width:44px;height:54px;background:#14263F;border-radius:10px;font:700 26px Arial,sans-serif;color:#ffffff;text-align:center">${d}</td>`).join('<td style="width:8px"></td>')
  const html = `<!doctype html><html lang="id"><body style="margin:0;background:#F1F5F9;padding:24px 12px">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0"><tr><td align="center">
<table role="presentation" width="440" cellpadding="0" cellspacing="0" style="max-width:440px;width:100%;background:#0B1324;border-radius:20px;padding:32px 28px;font-family:Arial,sans-serif;color:#ffffff">
<tr><td style="font-size:18px;font-weight:700;letter-spacing:.2px">DRACK Wallet</td></tr>
<tr><td style="padding-top:20px;font-size:22px;font-weight:700">Kode verifikasi Anda</td></tr>
<tr><td style="padding-top:8px;font-size:14px;line-height:1.6;color:#C3D3E6">Masukkan kode berikut di aplikasi atau website DRACK Wallet untuk memverifikasi email Anda.</td></tr>
<tr><td style="padding-top:22px"><table role="presentation" cellpadding="0" cellspacing="0"><tr>${digits}</tr></table></td></tr>
<tr><td style="padding-top:22px;font-size:12px;line-height:1.6;color:#8FA3BF">Berlaku 10 menit. Jangan bagikan kode ini kepada siapa pun, termasuk yang mengaku dari DRACK Wallet. Abaikan email ini bila Anda tidak mendaftar.</td></tr>
</table>
<div style="font:12px Arial,sans-serif;color:#64748B;padding-top:14px">© DRACK Wallet · drack.site</div>
</td></tr></table></body></html>`
  const text = `Kode verifikasi DRACK Wallet Anda: ${code}\n\nBerlaku 10 menit. Jangan bagikan kode ini kepada siapa pun. Abaikan email ini bila Anda tidak mendaftar.`
  return { subject: `${code} adalah kode verifikasi DRACK Wallet Anda`, html, text }
}
