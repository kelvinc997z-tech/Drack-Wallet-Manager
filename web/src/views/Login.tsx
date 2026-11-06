import { useState } from 'react'
import {
  createUserWithEmailAndPassword, GoogleAuthProvider, sendEmailVerification, sendPasswordResetEmail,
  signInWithEmailAndPassword, signInWithPopup, signInWithRedirect,
} from 'firebase/auth'
import { auth, isFirebaseConfigured } from '../firebase'
import { GoogleG, Logo } from '../icons'

const authMessage = (e: unknown) => {
  const code = (e as { code?: string })?.code ?? ''
  if (code.includes('invalid-credential') || code.includes('wrong-password') || code.includes('user-not-found')) return 'Email atau kata sandi salah.'
  if (code.includes('invalid-email')) return 'Format email tidak valid.'
  if (code.includes('too-many-requests')) return 'Terlalu banyak percobaan. Coba lagi beberapa saat lagi.'
  if (code.includes('email-already-in-use')) return 'Email sudah terdaftar. Silakan masuk.'
  if (code.includes('weak-password')) return 'Kata sandi minimal 6 karakter.'
  if (code.includes('network-request-failed')) return 'Tidak ada koneksi internet.'
  if (code.includes('popup-closed-by-user') || code.includes('cancelled-popup-request')) return ''
  if (code.includes('unauthorized-domain')) return 'Domain website ini belum diizinkan di Firebase Authentication → Settings → Authorized domains.'
  if (code.includes('operation-not-allowed')) return 'Metode masuk ini belum diaktifkan di Firebase Authentication.'
  return 'Gagal masuk: ' + ((e as Error)?.message ?? String(e))
}

export function Login({ onDemo }: { onDemo: () => void }) {
  const [mode, setMode] = useState<'in' | 'up' | 'reset'>('in')
  const [email, setEmail] = useState('')
  const [pass, setPass] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')

  const run = async (fn: () => Promise<unknown>) => {
    setError(''); setInfo(''); setBusy(true)
    try { await fn() } catch (e) { setError(authMessage(e)) } finally { setBusy(false) }
  }
  const submit = () => run(async () => {
    if (!auth) return onDemo()
    const em = email.trim()
    if (mode === 'reset') { await sendPasswordResetEmail(auth, em); setInfo('Tautan atur ulang kata sandi dikirim ke ' + em); return }
    if (mode === 'up') { const c = await createUserWithEmailAndPassword(auth, em, pass); await sendEmailVerification(c.user).catch(() => {}); return }
    await signInWithEmailAndPassword(auth, em, pass)
  })
  const google = () => run(async () => {
    if (!auth) return onDemo()
    const p = new GoogleAuthProvider()
    p.setCustomParameters({ prompt: 'select_account' })
    try { await signInWithPopup(auth, p) } catch (e) {
      if ((e as { code?: string }).code?.includes('popup-blocked')) await signInWithRedirect(auth, p)
      else throw e
    }
  })

  return (
    <section className="login">
      <div className="lpanel">
        <div className="coin" />
        <div className="brand" style={{ padding: 0 }}><Logo size={40} /><div><b>DRACK Wallet</b><small style={{ color: 'rgba(255,255,255,.7)' }}>Dashboard Web</small></div></div>
        <div>
          <h2>Kelola keuangan di HP dan web, tetap satu data.</h2>
          <p>Masuk dengan akun yang sama seperti di aplikasi. Transaksi yang dicatat di web langsung muncul di HP, begitu juga sebaliknya.</p>
        </div>
        <div className="mini"><div style={{ fontSize: 12, opacity: 0.85 }}>Satu akun · satu database</div><div style={{ fontSize: 22, fontWeight: 800, margin: '4px 0' }}>HP ⇄ Web</div><div style={{ fontSize: 12, opacity: 0.85 }}>Sinkron otomatis via Firebase</div></div>
      </div>
      <div className="lform"><form className="lbox" onSubmit={(e) => { e.preventDefault(); submit() }}>
        <h1>{mode === 'in' ? 'Masuk' : mode === 'up' ? 'Daftar' : 'Lupa kata sandi'}</h1>
        <div className="sub">{mode === 'reset' ? 'Kami akan mengirim tautan atur ulang ke email Anda.' : 'Gunakan email dan kata sandi DRACK Wallet Anda.'}</div>
        {!isFirebaseConfigured && (
          <div className="notice"><b>Mode demo.</b> Konfigurasi Firebase web belum diisi (file <code>web/.env</code>), jadi website memakai data contoh. Lihat <code>web/README.md</code> untuk menyambungkan ke database yang sama dengan HP.</div>
        )}
        <div className="field"><label htmlFor="em">Email</label><input id="em" type="email" autoComplete="email" required={isFirebaseConfigured} placeholder="nama@email.com" value={email} onChange={(e) => setEmail(e.target.value)} /></div>
        {mode !== 'reset' && (
          <div className="field"><label htmlFor="pw">Kata sandi</label><input id="pw" type="password" autoComplete={mode === 'up' ? 'new-password' : 'current-password'} required={isFirebaseConfigured} minLength={6} value={pass} onChange={(e) => setPass(e.target.value)} /></div>
        )}
        {mode === 'in' && <div style={{ textAlign: 'right', marginTop: 10, fontSize: 12 }}><a onClick={() => setMode('reset')}>Lupa kata sandi?</a></div>}
        {error && <div className="err" role="alert">{error}</div>}
        {info && <div className="okmsg">{info}</div>}
        <button className="btn primary block" style={{ marginTop: 20 }} disabled={busy} type="submit" id="btn-login">
          {busy && <span className="spinner" />}{mode === 'in' ? (isFirebaseConfigured ? 'Masuk' : 'Masuk ke demo') : mode === 'up' ? 'Buat akun' : 'Kirim tautan'}
        </button>
        {mode !== 'reset' && (<>
          <div className="or">atau</div>
          <button className="btn ghost block" type="button" onClick={google} disabled={busy}><GoogleG />Masuk dengan Google</button>
        </>)}
        <div style={{ textAlign: 'center', marginTop: 18, fontSize: 13, color: 'var(--dim)' }}>
          {mode === 'in' ? <>Belum punya akun? <a onClick={() => setMode('up')}>Daftar</a></> : <>Sudah punya akun? <a onClick={() => setMode('in')}>Masuk</a></>}
        </div>
      </form></div>
    </section>
  )
}
