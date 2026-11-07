import { useEffect, useRef, useState } from 'react'
import { getFunctions, httpsCallable } from 'firebase/functions'
import { app, FUNCTIONS_REGION } from '../firebase'
import { Logo } from '../icons'

type SendRes = { sent?: boolean; alreadyVerified?: boolean; email?: string }
type VerifyRes = { verified: boolean; reason?: 'wrong' | 'locked' | 'expired'; attemptsLeft?: number }

const call = <Req, Res>(name: string) => httpsCallable<Req, Res>(getFunctions(app!, FUNCTIONS_REGION), name)

const fnMessage = (e: unknown) => {
  const err = e as { code?: string; message?: string }
  const code = err?.code ?? ''
  if (code.includes('resource-exhausted') || code.includes('invalid-argument') || code.includes('unavailable') || code.includes('failed-precondition'))
    return err.message || 'Gagal mengirim kode.'
  if (code.includes('unauthenticated')) return 'Sesi berakhir. Silakan masuk lagi.'
  if (code.includes('network') || !navigator.onLine) return 'Tidak ada koneksi internet.'
  return 'Layanan verifikasi sedang tidak tersedia. Coba lagi beberapa saat lagi.'
}

/**
 * Verifikasi email wajib dengan OTP 6 digit (dikirim lewat Resend oleh Cloud Function).
 * Ditampilkan setelah daftar / masuk bila email akun belum terverifikasi.
 */
export function VerifyEmail({ email, onVerified, onSignOut }: { email: string; onVerified: () => Promise<void>; onSignOut: () => void }) {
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
      const r = (await call<void, SendRes>('requestEmailOtp')()).data
      if (r.alreadyVerified) { await onVerified(); return }
      setInfo(`Kode 6 digit telah dikirim ke ${r.email ?? email}. Periksa juga folder Spam/Promosi.`)
      setCooldown(60)
      sessionStorage.setItem('drack_otp_sent', String(Date.now()))
      inputs.current[0]?.focus()
    } catch (e) {
      const m = fnMessage(e)
      const wait = /Tunggu (\d+) detik/.exec(m)
      if (wait) { setCooldown(Number(wait[1])); setInfo(`Kode sudah dikirim ke ${email}. Anda bisa meminta kode baru setelah jeda berakhir.`) }
      else setError(m)
    } finally { setSending(false) }
  }

  // Kirim kode otomatis sekali saat halaman dibuka (kecuali baru saja dikirim di sesi ini)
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
      const r = (await call<{ code: string }, VerifyRes>('verifyEmailOtp')({ code: c })).data
      if (r.verified) { sessionStorage.removeItem('drack_otp_sent'); setInfo('Email terverifikasi. Membuka dasbor…'); await onVerified(); return }
      setDigits(Array(6).fill('')); inputs.current[0]?.focus()
      setError(r.reason === 'wrong' ? `Kode salah. Sisa ${r.attemptsLeft ?? 0} percobaan.`
        : r.reason === 'locked' ? 'Terlalu banyak percobaan salah. Minta kode baru.'
          : 'Kode kedaluwarsa atau sudah dipakai. Minta kode baru.')
    } catch (e) { setError(fnMessage(e)) } finally { setBusy(false) }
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

  return (
    <section className="auth auth-single">
      <div className="auth-main">
        <form className="auth-card" onSubmit={(e) => { e.preventDefault(); void verify() }} noValidate>
          <div className="auth-mobile-logo" style={{ display: 'flex' }}><Logo size={40} /><b>DRACK Wallet</b></div>
          <h1>Verifikasi email Anda</h1>
          <p className="auth-sub">Masukkan 6 digit kode yang kami kirim ke <b>{email}</b>. Kode berlaku 10 menit.</p>

          <div className="otp-row" role="group" aria-label="Kode verifikasi 6 digit">
            {digits.map((d, i) => (
              <input key={i} ref={(el) => { inputs.current[i] = el }} value={d} inputMode="numeric" autoComplete={i === 0 ? 'one-time-code' : 'off'} maxLength={6}
                aria-label={`Digit ${i + 1}`} onChange={(e) => setAt(i, e.target.value)}
                onKeyDown={(e) => { if (e.key === 'Backspace' && !d && i > 0) inputs.current[i - 1]?.focus() }} />
            ))}
          </div>

          {error && <div className="err" role="alert">{error}</div>}
          {info && !error && <div className="okmsg" role="status">{info}</div>}

          <button className="btn primary block auth-submit" disabled={busy || code.length !== 6} type="submit" id="btn-verify-otp">
            {busy && <span className="spinner" />}Verifikasi
          </button>

          <div className="auth-switch">
            Tidak menerima kode?{' '}
            {cooldown > 0 ? <span className="muted">Kirim ulang dalam {cooldown} dtk</span>
              : <a onClick={() => { if (!sending) void send() }}>{sending ? 'Mengirim…' : 'Kirim ulang kode'}</a>}
          </div>
          <div className="auth-switch" style={{ marginTop: 8 }}>Salah email? <a onClick={onSignOut}>Keluar dan daftar ulang</a></div>
          <div className="auth-secure">Kode dikirim dari domain resmi DRACK Wallet. Jangan bagikan kode kepada siapa pun.</div>
        </form>
      </div>
    </section>
  )
}
