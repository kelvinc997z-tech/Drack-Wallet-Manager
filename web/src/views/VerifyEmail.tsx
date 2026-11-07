import { useEffect, useRef, useState } from 'react'
import { auth, OTP_API_URL } from '../firebase'
import { Logo } from '../icons'

type SendRes = { sent?: boolean; alreadyVerified?: boolean; email?: string }
type VerifyRes = { verified: boolean; reason?: 'wrong' | 'locked' | 'expired'; attemptsLeft?: number }
class OtpError extends Error { constructor(message: string, public retryAfterS?: number) { super(message) } }

/** Panggil Worker OTP (Cloudflare) dengan ID token Firebase pengguna. */
async function callOtp<T>(path: '/otp/request' | '/otp/verify', body?: unknown): Promise<T> {
  const u = auth?.currentUser
  if (!u) throw new OtpError('Sesi berakhir. Silakan masuk lagi.')
  if (!navigator.onLine) throw new OtpError('Tidak ada koneksi internet.')
  let res: Response
  try {
    res = await fetch(OTP_API_URL + path, {
      method: 'POST', credentials: 'omit', referrerPolicy: 'no-referrer',
      headers: { Authorization: `Bearer ${await u.getIdToken()}`, 'Content-Type': 'application/json' },
      body: JSON.stringify(body ?? {}),
    })
  } catch { throw new OtpError('Layanan verifikasi tidak terjangkau. Coba lagi beberapa saat lagi.') }
  const j = await res.json().catch(() => ({})) as { error?: { message?: string; retryAfterS?: number } } & T
  if (!res.ok) throw new OtpError(j.error?.message || 'Layanan verifikasi sedang tidak tersedia. Coba lagi beberapa saat lagi.', j.error?.retryAfterS)
  return j
}

/**
 * Verifikasi email dengan OTP 6 digit (dikirim lewat Resend oleh Worker).
 * variant "page": wajib setelah daftar (halaman penuh). variant "modal": dari halaman Akun / pengingat di dasbor.
 */
export function VerifyEmail({ email, onVerified, onSignOut, variant = 'page' }: { email: string; onVerified: () => Promise<void>; onSignOut: () => void; variant?: 'page' | 'modal' }) {
  const [digits, setDigits] = useState<string[]>(Array(6).fill(''))
  const [busy, setBusy] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')
  const [cooldown, setCooldown] = useState(0)
  const inputs = useRef<(HTMLInputElement | null)[]>([])
  const started = useRef(false)

  useEffect(() => { if (cooldown > 0) { const t = setTimeout(() => setCooldown(cooldown - 1), 1000); return () => clearTimeout(t) } }, [cooldown])

  const send = async () => {
    setSending(true); setError(''); setInfo('')
    try {
      const r = await callOtp<SendRes>('/otp/request')
      if (r.alreadyVerified) { await onVerified(); return }
      setInfo(`Kode 6 digit telah dikirim ke ${r.email ?? email}. Periksa juga folder Spam/Promosi.`)
      setCooldown(60)
      sessionStorage.setItem('drack_otp_sent', String(Date.now()))
      inputs.current[0]?.focus()
    } catch (e) {
      const err = e as OtpError
      if (err.retryAfterS) { setCooldown(err.retryAfterS); setInfo(`Kode sudah dikirim ke ${email}. Anda bisa meminta kode baru setelah jeda berakhir.`) }
      else setError(err.message)
    } finally { setSending(false) }
  }

  // Kirim kode otomatis sekali saat dibuka (kecuali baru saja dikirim di sesi ini)
  useEffect(() => {
    if (started.current) return
    started.current = true
    const last = Number(sessionStorage.getItem('drack_otp_sent') || 0)
    if (Date.now() - last > 60_000) void send()
    else { setCooldown(Math.ceil((60_000 - (Date.now() - last)) / 1000)); setInfo(`Kode sudah dikirim ke ${email}.`) }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const code = digits.join('')
  const verify = async (c = code) => {
    if (c.length !== 6 || busy) return
    setBusy(true); setError('')
    try {
      const r = await callOtp<VerifyRes>('/otp/verify', { code: c })
      if (r.verified) { sessionStorage.removeItem('drack_otp_sent'); setInfo('Email terverifikasi.'); await onVerified(); return }
      setDigits(Array(6).fill('')); inputs.current[0]?.focus()
      setError(r.reason === 'wrong' ? `Kode salah. Sisa ${r.attemptsLeft ?? 0} percobaan.`
        : r.reason === 'locked' ? 'Terlalu banyak percobaan salah. Minta kode baru.'
          : 'Kode kedaluwarsa atau sudah dipakai. Minta kode baru.')
    } catch (e) { setError((e as Error).message) } finally { setBusy(false) }
  }

  const setAt = (i: number, v: string) => {
    const only = v.replace(/\D/g, '')
    if (only.length > 1) { // tempel kode lengkap
      const next = only.slice(0, 6).split('').concat(Array(6).fill('')).slice(0, 6)
      setDigits(next); inputs.current[Math.min(only.length, 5)]?.focus()
      if (only.length >= 6) void verify(only.slice(0, 6))
      return
    }
    const next = [...digits]; next[i] = only; setDigits(next)
    if (only && i < 5) inputs.current[i + 1]?.focus()
    if (next.every(Boolean)) void verify(next.join(''))
  }

  const form = (
    <form className={variant === 'modal' ? 'verify-modal' : 'auth-card'} onSubmit={(e) => { e.preventDefault(); void verify() }} noValidate>
      {variant === 'page' && <>
        <div className="auth-mobile-logo" style={{ display: 'flex' }}><Logo size={40} /><b>DRACK Wallet</b></div>
        <h1>Verifikasi email Anda</h1>
      </>}
      <p className={variant === 'page' ? 'auth-sub' : 'muted'} style={variant === 'modal' ? { fontSize: 13, lineHeight: 1.6, marginTop: 6 } : undefined}>
        {variant === 'page' ? 'Satu langkah lagi untuk menyelesaikan pendaftaran. ' : ''}Masukkan 6 digit kode yang kami kirim ke <b>{email}</b>. Kode berlaku 10 menit.
      </p>

      <div className="otp-row" role="group" aria-label="Kode verifikasi 6 digit">
        {digits.map((d, i) => (
          <input key={i} ref={(el) => { inputs.current[i] = el }} value={d} inputMode="numeric" autoComplete={i === 0 ? 'one-time-code' : 'off'} maxLength={6}
            aria-label={`Digit ${i + 1}`} onChange={(e) => setAt(i, e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Backspace' && !d && i > 0) inputs.current[i - 1]?.focus() }} />
        ))}
      </div>

      {error && <div className="err" role="alert">{error}</div>}
      {info && !error && <div className="okmsg" role="status">{info}</div>}

      <button className="btn primary block auth-submit" style={{ marginTop: 16 }} disabled={busy || code.length !== 6} type="submit" id="btn-verify-otp">
        {busy && <span className="spinner" />}Verifikasi
      </button>

      <div className="auth-switch" style={{ marginTop: 14, textAlign: 'center', fontSize: 13 }}>
        Tidak menerima kode?{' '}
        {cooldown > 0 ? <span className="muted">Kirim ulang dalam {cooldown} dtk</span>
          : <a onClick={() => { if (!sending) void send() }}>{sending ? 'Mengirim…' : 'Kirim ulang kode'}</a>}
      </div>
      <div className="auth-switch" style={{ marginTop: 8, textAlign: 'center', fontSize: 13 }}>
        {variant === 'page' ? <>Salah email? <a onClick={onSignOut}>Keluar dan daftar ulang</a></> : <a onClick={onSignOut}>Nanti saja</a>}
      </div>
      {variant === 'page' && <div className="auth-secure">Kode dikirim dari domain resmi drack.site. Jangan bagikan kode kepada siapa pun.</div>}
    </form>
  )

  if (variant === 'modal') return form
  return <section className="auth auth-single"><div className="auth-main">{form}</div></section>
}
