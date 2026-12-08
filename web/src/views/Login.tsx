import { useEffect, useState } from 'react'
import { EMAIL_OTP_ENABLED, isBackendConfigured as isConfigured, setRemember as rememberSession, supabase } from '../supabase'
import { VerifyEmail } from './VerifyEmail'
import { Logo } from '../icons'
import { LinkBtn } from '../components/ui'
import { SignUpSteps } from '../components/SignUpSteps'
import { tr } from '../i18n'

type Mode = 'in' | 'up' | 'reset'

/** Pesan error yang jelas + petunjuk; tidak membocorkan apakah sebuah email terdaftar. */
const authMessage = (e: unknown): { text: string; hint?: 'reset' } => {
  const code = String((e as { code?: string })?.code ?? '')
  const msg = String((e as { message?: string })?.message ?? '')
  if (code === 'invalid_credentials' || /invalid login credentials/i.test(msg))
    return { text: tr('Email atau kata sandi tidak cocok. Pengguna lama dari sebelum pembaruan sistem perlu membuat kata sandi baru lewat "Lupa kata sandi?".'), hint: 'reset' }
  if (code === 'email_address_invalid' || /invalid.*email|email.*invalid/i.test(msg)) return { text: tr('Format email tidak valid.') }
  if (code.startsWith('over_') || /rate limit|too many/i.test(msg)) return { text: tr('Terlalu banyak percobaan. Akun dikunci sementara oleh sistem keamanan. Coba lagi beberapa menit lagi atau atur ulang kata sandi.'), hint: 'reset' }
  if (code === 'user_banned') return { text: tr('Akun ini dinonaktifkan. Hubungi dukungan DRACK Wallet.') }
  if (code === 'user_already_exists' || code === 'email_exists') return { text: tr('Email sudah terdaftar. Silakan masuk, atau atur ulang kata sandi bila lupa.'), hint: 'reset' }
  if (code === 'weak_password') return { text: tr('Kata sandi terlalu lemah.') }
  if (code === 'signup_disabled') return { text: tr('Pendaftaran akun baru sedang ditutup.') }
  if (!navigator.onLine || /fetch|network/i.test(msg)) return { text: tr('Tidak ada koneksi internet. Periksa jaringan Anda.') }
  return { text: tr('Gagal masuk. Silakan coba lagi.') }
}

/** Sama dengan aplikasi: minimal 6 karakter. */
const passwordProblem = (p: string) => p.length < 6 ? tr('Kata sandi minimal 6 karakter.') : ''

const Shield = () => (
  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round"><path d="M12 3 4.5 6v6c0 4.8 3.2 8.4 7.5 9.8 4.3-1.4 7.5-5 7.5-9.8V6z" /><path d="M8.8 12.2l2.3 2.3 4.2-4.4" /></svg>
)
const Lock = () => (
  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round"><rect x="5" y="10.5" width="14" height="10" rx="2.5" /><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5" /></svg>
)
const Sync = () => (
  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round"><path d="M20 8a8 8 0 0 0-14.5-2.5L4 7" /><path d="M4 3v4h4" /><path d="M4 16a8 8 0 0 0 14.5 2.5L20 17" /><path d="M20 21v-4h-4" /></svg>
)
const Eye = ({ off }: { off?: boolean }) => (
  <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round">
    <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z" /><circle cx="12" cy="12" r="3" />{off && <path d="M4 20 20 4" />}
  </svg>
)

const MAX_FAILS = 5

export function Login({ onDemo }: { onDemo: () => void }) {
  // Dari landing page: /app?daftar=1&email=... langsung membuka formulir daftar dengan email terisi
  const qp = new URLSearchParams(location.search)
  const [mode, setMode] = useState<Mode>(qp.get('daftar') ? 'up' : 'in')
  const [email, setEmail] = useState(() => (qp.get('email') ?? '').slice(0, 200))
  const [pass, setPass] = useState('')
  const [name, setName] = useState('')
  const [show, setShow] = useState(false)
  const [remember, setRemember] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<{ text: string; hint?: 'reset' } | null>(null)
  const [info, setInfo] = useState('')
  const [pending, setPending] = useState<{ email: string; justSent: boolean } | null>(null)
  // Jeda bertahap di perangkat ini setelah beberapa kali gagal (di samping perlindungan server)
  const [fails, setFails] = useState(0)
  const [lockedUntil, setLockedUntil] = useState(0)
  const [now, setNow] = useState(Date.now())
  useEffect(() => { if (lockedUntil > now) { const t = setTimeout(() => setNow(Date.now()), 1000); return () => clearTimeout(t) } }, [lockedUntil, now])
  const lockLeft = Math.max(0, Math.ceil((lockedUntil - now) / 1000))

  const switchMode = (m: Mode) => { setMode(m); setError(null); setInfo(''); setPass('') }

  const run = async (fn: () => Promise<unknown>) => {
    setError(null); setInfo(''); setBusy(true)
    try { await fn() } catch (e) {
      setError(authMessage(e))
      if (mode === 'in') {
        const n = fails + 1
        setFails(n)
        if (n >= MAX_FAILS) { setLockedUntil(Date.now() + 30_000 * 2 ** Math.min(n - MAX_FAILS, 4)); setNow(Date.now()) }
      }
    } finally { setBusy(false) }
  }

  const submit = () => run(async () => {
    if (!supabase) return onDemo()
    const em = email.trim()
    const back = location.origin + '/app'
    if (mode === 'reset') {
      const { error: e } = await supabase.auth.resetPasswordForEmail(em, { redirectTo: back })
      if (e && !String(e.message).match(/not found/i)) throw e
      setInfo(tr('Bila {email} terdaftar, tautan atur ulang kata sandi telah dikirim. Periksa juga folder Spam.', { email: em }))
      return
    }
    rememberSession(remember)
    if (mode === 'up') {
      if (name.trim().length < 2) { setError({ text: tr('Nama lengkap minimal 2 karakter.') }); return }
      const p = passwordProblem(pass)
      if (p) { setError({ text: p }); return }
      const { data, error: e } = await supabase.auth.signUp({ email: em, password: pass, options: { emailRedirectTo: back, data: { display_name: name.trim().slice(0, 60) } } })
      if (e) throw e
      // Email sudah terdaftar & terverifikasi: Supabase membalas sukses palsu dengan identities kosong dan tidak mengirim email
      if (data.user && Array.isArray(data.user.identities) && data.user.identities.length === 0) {
        setError({ text: tr('Email ini sudah terdaftar. Silakan masuk.') }); return
      }
      // Tanpa sesi = harus verifikasi email dengan kode OTP dulu
      if (!data.session) setPending({ email: em, justSent: true })
      return
    }
    if (lockLeft > 0) return
    const { error: e } = await supabase.auth.signInWithPassword({ email: em, password: pass })
    if (e) {
      if (e.code === 'email_not_confirmed') { setPending({ email: em, justSent: false }); return }
      throw e
    }
    setFails(0)
  })

  if (pending) return <VerifyEmail email={pending.email} justSent={pending.justSent} onVerified={async () => {}} onSignOut={() => { setPending(null); setMode('in') }} />

  const title = mode === 'in' ? tr('Masuk ke akun Anda') : mode === 'up' ? tr('Buat Akun') : tr('Atur ulang kata sandi')
  const sub = mode === 'in' ? tr('Gunakan email dan kata sandi yang sama dengan aplikasi DRACK di ponsel.')
    : mode === 'up' ? (EMAIL_OTP_ENABLED ? tr('Kami akan mengirim 6 digit kode OTP ke email yang Anda daftarkan.') : tr('Akun dan data Anda tersimpan aman di database, bisa dibuka lagi kapan saja dengan email ini.'))
      : tr('Masukkan email akun Anda. Kami akan mengirim tautan untuk membuat kata sandi baru.')

  return (
    <section className="auth">
      <aside className="auth-brand">
        <div className="auth-glow" />
        <div className="auth-logo"><Logo size={44} /><div><b>{tr('DRACK Wallet')}</b><small>{tr('Dasbor web')}</small></div></div>
        <div className="auth-hero">
          <div className="auth-kicker">{tr('KEUANGAN PRIBADI & ASET DIGITAL')}</div>
          <h2>{tr('Kendali penuh atas keuangan Anda.')}</h2>
          <p>{tr('Pantau saldo, anggaran, dan laporan Anda dari peramban dengan data yang sama seperti di aplikasi ponsel.')}</p>
          <ul className="auth-points">
            <li><span><Lock /></span>{tr('Koneksi terenkripsi (HTTPS) dan akses khusus pemilik akun')}</li>
            <li><span><Sync /></span>{tr('Perubahan tersimpan ke akun dan tampil di perangkat lain')}</li>
            <li><span><Shield /></span>{tr('Sesi berakhir otomatis setelah 30 menit tidak aktif')}</li>
          </ul>
        </div>
        <div className="auth-foot">© {new Date().getFullYear()} PT DRACK THINGS INDONESIA · <a href="/privasi">{tr('Kebijakan Privasi')}</a></div>
      </aside>

      <div className="auth-main">
        <form className="auth-card" onSubmit={(e) => { e.preventDefault(); submit() }} noValidate>
          <div className="auth-mobile-logo"><Logo size={40} /><b>{tr('DRACK Wallet')}</b></div>
          <h1>{title}</h1>
          {mode === 'up' && <SignUpSteps step={0} />}
          <p className="auth-sub">{sub}</p>

          {!isConfigured && (
            <div className="notice"><b>{tr('Mode demo.')}</b> {tr('Konfigurasi Supabase belum diisi (')}<code>{tr('web/.env')}</code>{tr('), jadi website memakai data contoh.')}</div>
          )}

          {mode === 'up' && (
            <div className="field">
              <label htmlFor="nm">{tr('Nama Lengkap')}</label>
              <input id="nm" type="text" autoComplete="name" maxLength={60} required={isConfigured} value={name} onChange={(e) => setName(e.target.value)} />
            </div>
          )}

          <div className="field">
            <label htmlFor="em">{tr('Email')}</label>
            <input id="em" type="email" autoComplete="username" inputMode="email" required={isConfigured} placeholder={tr('nama@email.com')} value={email} onChange={(e) => setEmail(e.target.value)} />
          </div>

          {mode !== 'reset' && (
            <div className="field">
              <div className="auth-label-row">
                <label htmlFor="pw">{tr('Kata sandi')}</label>
                {mode === 'in' && <LinkBtn onClick={() => switchMode('reset')}>{tr('Lupa kata sandi?')}</LinkBtn>}
              </div>
              <div className="auth-pass">
                <input id="pw" type={show ? 'text' : 'password'} autoComplete={mode === 'up' ? 'new-password' : 'current-password'} required={isConfigured} minLength={6} value={pass} onChange={(e) => setPass(e.target.value)} />
                <button type="button" className="auth-eye" onClick={() => setShow(!show)} aria-label={show ? tr('Sembunyikan kata sandi') : tr('Tampilkan kata sandi')}><Eye off={show} /></button>
              </div>
              {mode === 'up' && <div className="hint">{tr('Minimal 6 karakter.')}</div>}
            </div>
          )}

          {mode === 'in' && (
            <label className="auth-remember">
              <input type="checkbox" checked={remember} onChange={(e) => setRemember(e.target.checked)} />
              <span>{tr('Ingat saya di perangkat ini')}</span>
            </label>
          )}

          {error && (
            <div className="err" role="alert">
              {error.text}
              {error.hint === 'reset' && mode !== 'reset' && <> <LinkBtn onClick={() => switchMode('reset')}>{tr('Atur ulang kata sandi')}</LinkBtn></>}
            </div>
          )}
          {info && <div className="okmsg" role="status">{info}</div>}

          <button className="btn primary lg block auth-submit" disabled={busy || lockLeft > 0} type="submit" id="btn-login">
            {busy && <span className="spinner" />}
            {lockLeft > 0 ? tr('Coba lagi dalam {n} dtk', { n: lockLeft }) : mode === 'in' ? (isConfigured ? tr('Masuk') : tr('Masuk ke demo')) : mode === 'up' ? (EMAIL_OTP_ENABLED ? tr('Daftar & Kirim OTP') : tr('Daftar')) : tr('Kirim tautan')}
          </button>

          {mode === 'up' && <div className="hint auth-terms">{tr('Dengan mendaftar, Anda menyetujui Ketentuan & Kebijakan Privasi DRACK Wallet.')}</div>}

          <div className="auth-switch">
            {mode === 'in' && <>{tr('Belum punya akun?')} <LinkBtn onClick={() => switchMode('up')}>{tr('Daftar')}</LinkBtn></>}
            {mode === 'up' && <>{tr('Sudah punya akun?')} <LinkBtn onClick={() => switchMode('in')}>{tr('Masuk')}</LinkBtn></>}
            {mode === 'reset' && <>{tr('Ingat kata sandi?')} <LinkBtn onClick={() => switchMode('in')}>{tr('Kembali ke halaman masuk')}</LinkBtn></>}
          </div>

          <div className="auth-secure"><Lock /> {tr('Koneksi aman · data hanya dapat diakses oleh pemilik akun')}</div>
        </form>
      </div>
    </section>
  )
}
