// Logika OTP murni (tanpa Firebase) agar mudah diuji: pembuatan kode, hash, aturan jeda & percobaan, isi email.
import { createHash, randomBytes, randomInt, timingSafeEqual } from 'node:crypto'

export const OTP_LENGTH = 6
export const OTP_TTL_MS = 10 * 60_000        // kode berlaku 10 menit
export const RESEND_COOLDOWN_MS = 60_000     // minimal 60 detik antar-pengiriman
export const MAX_SENDS_PER_HOUR = 5          // maks. 5 email per jam per akun
export const MAX_ATTEMPTS = 5                // maks. 5 kali salah per kode

export const newCode = () => Array.from({ length: OTP_LENGTH }, () => randomInt(10)).join('')
export const newSalt = () => randomBytes(16).toString('hex')
export const hashCode = (salt, code) => createHash('sha256').update(`${salt}:${code}`).digest('hex')

export function sameHash(a, b) {
  const x = Buffer.from(String(a), 'hex'), y = Buffer.from(String(b), 'hex')
  return x.length === y.length && x.length > 0 && timingSafeEqual(x, y)
}

/** Boleh kirim kode baru? Mengembalikan null bila boleh, atau { reason, retryAfterS }. */
export function sendBlocked(prev, now) {
  if (!prev) return null
  if (prev.lastSentAt && now - prev.lastSentAt < RESEND_COOLDOWN_MS)
    return { reason: 'cooldown', retryAfterS: Math.ceil((RESEND_COOLDOWN_MS - (now - prev.lastSentAt)) / 1000) }
  const windowStart = prev.windowStart ?? 0
  if (now - windowStart < 3_600_000 && (prev.sendsInWindow ?? 0) >= MAX_SENDS_PER_HOUR)
    return { reason: 'hourly', retryAfterS: Math.ceil((3_600_000 - (now - windowStart)) / 1000) }
  return null
}

/** Dokumen OTP baru (disimpan di server saja). */
export function nextOtpDoc(prev, code, now) {
  const salt = newSalt()
  const inWindow = prev?.windowStart && now - prev.windowStart < 3_600_000
  return {
    codeHash: hashCode(salt, code), salt, expiresAt: now + OTP_TTL_MS, attempts: 0, used: false,
    lastSentAt: now, windowStart: inWindow ? prev.windowStart : now, sendsInWindow: inWindow ? (prev.sendsInWindow ?? 0) + 1 : 1,
  }
}

/** Hasil pemeriksaan kode: 'ok' | 'wrong' | 'expired' | 'locked' | 'missing'. */
export function checkCode(doc, input, now) {
  if (!doc || !doc.codeHash) return 'missing'
  if (doc.used || now > doc.expiresAt) return 'expired'
  if ((doc.attempts ?? 0) >= MAX_ATTEMPTS) return 'locked'
  return sameHash(hashCode(doc.salt, input), doc.codeHash) ? 'ok' : 'wrong'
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
