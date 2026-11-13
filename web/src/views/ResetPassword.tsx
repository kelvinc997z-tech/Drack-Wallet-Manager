import { useState } from 'react'
import { supabase } from '../supabase'
import { Logo } from '../icons'
import { tr } from '../i18n'

/** Halaman kata sandi baru setelah membuka tautan atur ulang dari email (event PASSWORD_RECOVERY Supabase). */
export function ResetPassword({ onDone, tokenHash }: { onDone: () => void; tokenHash?: string | null }) {
  const [pass, setPass] = useState('')
  const [pass2, setPass2] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const submit = async () => {
    if (pass.length < 8) return setError(tr('Kata sandi minimal 8 karakter.'))
    if (!/[A-Za-z]/.test(pass) || !/[0-9]/.test(pass)) return setError(tr('Kata sandi harus berisi huruf dan angka.'))
    if (pass !== pass2) return setError(tr('Konfirmasi kata sandi tidak sama.'))
    if (!supabase) return
    setBusy(true); setError('')
    if (tokenHash) {
      const { error: v } = await supabase.auth.verifyOtp({ token_hash: tokenHash, type: 'recovery' })
      if (v) { setBusy(false); return setError(tr('Tautan dari email sudah kedaluwarsa atau sudah dipakai. Minta tautan baru.')) }
    }
    const { error: e } = await supabase.auth.updateUser({ password: pass })
    setBusy(false)
    if (e) return setError(/same|different/i.test(e.message) ? tr('Kata sandi baru harus berbeda dari yang lama.') : tr('Kata sandi gagal disimpan. Buka lagi tautan dari email lalu coba lagi.'))
    history.replaceState(null, '', '/app')
    onDone()
  }

  return (
    <section className="auth auth-single"><div className="auth-main">
      <form className="auth-card" onSubmit={(e) => { e.preventDefault(); void submit() }} noValidate>
        <div className="auth-mobile-logo"><Logo size={40} /><b>{tr('DRACK Wallet')}</b></div>
        <h1>{tr('Buat kata sandi baru')}</h1>
        <p className="auth-sub">{tr('Minimal 8 karakter, berisi huruf dan angka.')}</p>
        <div className="field"><label htmlFor="np">{tr('Kata sandi baru')}</label>
          <input id="np" type="password" autoComplete="new-password" value={pass} onChange={(e) => setPass(e.target.value)} /></div>
        <div className="field"><label htmlFor="np2">{tr('Konfirmasi kata sandi')}</label>
          <input id="np2" type="password" autoComplete="new-password" value={pass2} onChange={(e) => setPass2(e.target.value)} /></div>
        {error && <div className="err" role="alert">{error}</div>}
        <button className="btn primary lg block auth-submit" disabled={busy} type="submit" id="btn-new-pass">
          {busy && <span className="spinner" />}{tr('Simpan kata sandi')}
        </button>
      </form>
    </div></section>
  )
}
