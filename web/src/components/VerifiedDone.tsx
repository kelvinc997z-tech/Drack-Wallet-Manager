import { useSyncExternalStore } from 'react'
import { Logo } from '../icons'
import { SignUpSteps } from './SignUpSteps'
import { tr } from '../i18n'

/** Layar "Selesai" setelah email terverifikasi (sama dengan aplikasi). Disimpan di luar React agar tetap tampil saat sesi baru dibuat. */
type Done = { email: string; name: string } | null
let current: Done = null
const subs = new Set<() => void>()
const emit = () => subs.forEach((f) => f())
export const verifiedDone = {
  show: (d: NonNullable<Done>) => { current = d; emit() },
  clear: () => { current = null; emit() },
}
export const useVerifiedDone = () => useSyncExternalStore((f) => { subs.add(f); return () => { subs.delete(f) } }, () => current)

export function VerifiedDone({ info }: { info: NonNullable<Done> }) {
  return (
    <section className="auth auth-single"><div className="auth-main">
      <div className="auth-card verified-done" role="status">
        <div className="auth-mobile-logo"><Logo size={40} /><b>{tr('DRACK Wallet')}</b></div>
        <SignUpSteps step={2} done />
        <svg className="done-check" viewBox="0 0 52 52" width="96" height="96" aria-hidden="true">
          <circle className="done-ring" cx="26" cy="26" r="23" fill="none" strokeWidth="3" />
          <path className="done-tick" d="M15 27.5l8 8L38 19" fill="none" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
        <h1>{tr('Email Terverifikasi')}</h1>
        <p className="auth-sub">{tr('Halo {name}, email {email} berhasil diverifikasi. Akun DRACK Wallet Anda sudah aktif.', { name: info.name || tr('Pengguna'), email: info.email })}</p>
        <button className="btn primary lg block auth-submit" type="button" autoFocus onClick={verifiedDone.clear}>{tr('Mulai Kelola Keuangan')}</button>
      </div>
    </div></section>
  )
}
