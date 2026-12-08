import { useEffect, useRef, useState } from 'react'
import { supabase } from '../supabase'
import { Logo } from '../icons'
import { SignUpSteps } from '../components/SignUpSteps'
import { verifiedDone } from '../components/VerifiedDone'
import { LinkBtn } from '../components/ui'
import { tr } from '../i18n'

const otpError = (e: unknown) => {
  const code = String((e as { code?: string })?.code ?? '')
  const msg = String((e as { message?: string })?.message ?? '')
  if (code === 'otp_expired' || /expired|invalid/i.test(msg)) return tr('Kode salah atau sudah kedaluwarsa. Periksa lagi atau minta kode baru.')
  if (code.startsWith('over_') || /rate limit/i.test(msg)) return tr('Terlalu sering meminta kode. Tunggu sebentar lalu coba lagi.')
  if (!navigator.onLine) return tr('Tidak ada koneksi internet.')
  return tr('Layanan verifikasi sedang tidak tersedia. Coba lagi beberapa saat lagi.')
}

/**
 * Verifikasi email dengan OTP 6 digit dari Supabase Auth (email pendaftaran).
 * variant "page": setelah daftar / saat masuk dengan email yang belum terverifikasi. Sesi baru dibuat setelah kode benar.
 * justSent: kode baru saja dikirim (oleh pendaftaran), jadi tidak dikirim ulang otomatis.
 */
export function VerifyEmail({ email, onVerified, onSignOut, variant = 'page', justSent = false }: { email: string; onVerified: () => Promise<void>; onSignOut: () => void; variant?: 'page' | 'modal'; justSent?: boolean }) {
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
    if (!supabase) return
    setSending(true); setError(''); setInfo('')
    try {
      const { error: e } = await supabase.auth.resend({ type: 'signup', email })
      if (e) throw e
      setInfo(tr('Kode 6 digit telah dikirim ke {email}. Periksa juga folder Spam/Promosi.', { email }))
      setCooldown(60)
      sessionStorage.setItem('drack_otp_sent', String(Date.now()))
      inputs.current[0]?.focus()
    } catch (e) { setError(otpError(e)) } finally { setSending(false) }
  }

  // Kirim kode otomatis sekali saat dibuka, kecuali baru saja dikirim
  useEffect(() => {
    if (started.current) return
    started.current = true
    const last = justSent ? Date.now() : Number(sessionStorage.getItem('drack_otp_sent') || 0)
    if (justSent) sessionStorage.setItem('drack_otp_sent', String(last))
    if (Date.now() - last > 60_000) void send()
    else { setCooldown(Math.ceil((60_000 - (Date.now() - last)) / 1000)); setInfo(tr('Kode sudah dikirim ke {email}.', { email })) }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const code = digits.join('')
  const verify = async (c = code) => {
    if (c.length !== 6 || busy || !supabase) return
    setBusy(true); setError('')
    try {
      const { error: e } = await supabase.auth.verifyOtp({ email, token: c, type: 'signup' })
      if (e) throw e
      sessionStorage.removeItem('drack_otp_sent'); setInfo(tr('Email terverifikasi.'))
      if (variant === 'page') {
        const { data } = await supabase.auth.getUser()
        const m = (data.user?.user_metadata ?? {}) as { display_name?: string }
        verifiedDone.show({ email, name: m.display_name ?? '' })
      }
      await onVerified()
    } catch (e) {
      setDigits(Array(6).fill('')); inputs.current[0]?.focus()
      setError(otpError(e))
    } finally { setBusy(false) }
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
        <div className="auth-mobile-logo"><Logo size={40} /><b>{tr('DRACK Wallet')}</b></div>
        <h1>{tr('Verifikasi Email')}</h1>
        <SignUpSteps step={1} />
      </>}
      <p className={variant === 'page' ? 'auth-sub' : 'mtext'}>
        {variant === 'page' ? tr('Satu langkah lagi untuk menyelesaikan pendaftaran. ') : ''}{tr('Masukkan 6 digit kode yang kami kirim ke')} <b>{email}</b>{tr('. Kode berlaku 1 jam.')}
      </p>

      <div className="otp-row" role="group" aria-label={tr('Kode verifikasi 6 digit')}>
        {digits.map((d, i) => (
          <input key={i} ref={(el) => { inputs.current[i] = el }} value={d} inputMode="numeric" autoComplete={i === 0 ? 'one-time-code' : 'off'} maxLength={6}
            aria-label={`Digit ${i + 1}`} onChange={(e) => setAt(i, e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Backspace' && !d && i > 0) inputs.current[i - 1]?.focus() }} />
        ))}
      </div>

      {error && <div className="err" role="alert">{error}</div>}
      {info && !error && <div className="okmsg" role="status">{info}</div>}

      <button className="btn primary lg block auth-submit" disabled={busy || code.length !== 6} type="submit" id="btn-verify-otp">
        {busy && <span className="spinner" />}{tr('Verifikasi')}
      </button>

      <div className="auth-switch">
        {tr('Tidak menerima kode?')}{' '}
        {cooldown > 0 ? <span className="muted">{tr('Kirim ulang dalam')} {cooldown} {tr('dtk')}</span>
          : <LinkBtn onClick={() => { if (!sending) void send() }}>{sending ? tr('Mengirim…') : tr('Kirim ulang kode')}</LinkBtn>}
      </div>
      <div className="auth-switch">
        {variant === 'page' ? <>{tr('Salah email?')} <LinkBtn onClick={onSignOut}>{tr('Kembali')}</LinkBtn></> : <LinkBtn onClick={onSignOut}>{tr('Nanti saja')}</LinkBtn>}
      </div>
      {variant === 'page' && <div className="auth-secure">{tr('Jangan bagikan kode kepada siapa pun, termasuk yang mengaku dari DRACK.')}</div>}
    </form>
  )

  if (variant === 'modal') return form
  return <section className="auth auth-single"><div className="auth-main">{form}</div></section>
}
