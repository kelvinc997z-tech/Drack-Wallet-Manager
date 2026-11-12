import { useState } from 'react'
import { useApp } from '../ctx'
import { Icon, type UiIcon } from '../icons'
import { CardHead, Modal, PageHead, syncInfo } from '../components/ui'
import { formatAmountInput, parseAmount, rp } from '../format'
import { globalLimit } from '../ledger'
import { EMAIL_OTP_ENABLED } from '../firebase'
import { CategoryManager } from '../components/CategoryManager'
import { BudgetManager } from '../components/BudgetManager'
import { tr } from '../i18n'

function Row({ icon, color, title, sub, right, onClick }: { icon: UiIcon; color: string; title: string; sub?: string; right?: React.ReactNode; onClick?: () => void }) {
  return (
    <div className="srow" onClick={onClick} role={onClick ? 'button' : undefined} tabIndex={onClick ? 0 : undefined} onKeyDown={onClick ? (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); onClick() } } : undefined}>
      <div className="si" style={{ background: color + '26' }}><Icon name={icon} color={color} size={19} /></div>
      <div><b>{title}</b>{sub && <small>{sub}</small>}</div>
      {right}
    </div>
  )
}

export function Settings() {
  const { user, data, sync, actions, notify, dark, toggleTheme, signOut, openExport, openVerifyEmail } = useApp()
  const [rename, setRename] = useState(false)
  const [limitOpen, setLimitOpen] = useState(false)
  const [name, setName] = useState(data.walletName)
  const gl = globalLimit(data.limits)
  const [limit, setLimit] = useState(gl ? formatAmountInput(String(gl.monthlyLimit)) : '')
  const si = syncInfo(sync)
  const initial = (data.walletName.match(/[\p{L}\p{N}]/u)?.[0] ?? 'D').toUpperCase()
  return (
    <>
      <PageHead title={tr('Akun')} sub={tr('Profil, tampilan, anggaran, kategori, dan sinkronisasi')} />
      <div className="grid">
        <div className="card c12 profile">
          <div className="profile-av"><div>{initial}</div></div>
          <div>
            <div className="profile-name"><b>{data.walletName}</b><button className="iconbtn sm" onClick={() => { setName(data.walletName); setRename(true) }} aria-label={tr('Ubah nama dompet')}><Icon name="edit" size={16} /></button></div>
            <div className="muted">{user.demo ? 'Mode demo · data hanya di peramban ini' : user.email}</div>
            {!user.demo && <span className="pill tone strong" style={{ ['--c' as string]: user.emailVerified ? '#5BE6A8' : '#FFD166' }}>{user.emailVerified ? 'Email terverifikasi' : 'Email belum terverifikasi'}</span>}
            {!user.demo && !user.emailVerified && EMAIL_OTP_ENABLED && <div><button className="btn primary sm" onClick={openVerifyEmail} id="btn-verify-settings">{tr('Verifikasi email dengan OTP')}</button></div>}
          </div>
        </div>
        <div className="card c6">
          <CardHead icon={<Icon name="settings" />} title={<>{tr('Tampilan & Data')}</>} sub={tr('Tema, batas pengeluaran, dan ekspor')} />
          <Row icon={dark ? 'moon' : 'sun'} color="#8AB4F8" title={tr('Mode malam')} sub={dark ? 'Aktif · latar hitam' : 'Nonaktif'} right={<button className="toggle" onClick={toggleTheme} aria-label={tr('Ganti mode')} aria-pressed={dark}><i /></button>} />
          <div className="sdiv" />
          <Row icon="lock" color="#FFD166" title={tr('Batas pengeluaran bulanan')} sub={gl ? rp(gl.monthlyLimit) : 'Belum diatur'} onClick={() => setLimitOpen(true)} right={<Icon name="chevron" color="var(--dim)" />} />
          <div className="sdiv" />
          <Row icon="download" color="#5BE6A8" title={tr('Ekspor transaksi')} sub={tr('Excel, PDF, atau CSV')} onClick={() => openExport()} right={<Icon name="chevron" color="var(--dim)" />} />
        </div>
        <div className="card c6">
          <CardHead tone="mint" icon={<Icon name="cloud" />} title={tr('Sinkronisasi')} sub={tr('Satu database dengan aplikasi HP')} />
          <Row icon="cloud" color="#5BE6A8" title={si.title} sub={si.text} right={<span className="pill strong" style={{ color: si.color }}>{sync.kind === 'synced' ? 'Aktif' : sync.kind === 'demo' ? 'Demo' : '…'}</span>} />
          <div className="prose sm">
            {tr('Website dan aplikasi HP memakai')} <b>{tr('database yang sama')}</b>{tr('. Masuk di HP dengan akun yang sama, buka Profil → Data → Sinkronisasi Cloud untuk memastikan statusnya “Tersinkron dengan website”.')}
          </div>
          <div className="sdiv full" />
          <Row icon="logout" color="#FF9B9B" title={tr('Keluar')} sub={user.demo ? 'Tutup mode demo' : 'Keluar dari akun di peramban ini'} onClick={signOut} />
        </div>
        <BudgetManager />
        <CategoryManager />
      </div>
      {rename && (
        <Modal title={tr('Ubah nama dompet')} onClose={() => setRename(false)} small>
          <div className="field"><label htmlFor="wn">{tr('Nama dompet')}</label><input id="wn" autoFocus maxLength={30} value={name} onChange={(e) => setName(e.target.value)} /><div className="hint">{tr('Nama ini juga muncul di aplikasi HP.')}</div></div>
          <div className="mfoot"><button className="btn ghost" onClick={() => setRename(false)}>{tr('Batal')}</button>
            <button className="btn primary" onClick={() => { const r = actions.renameWallet(name); notify(r.ok ? 'Nama dompet diperbarui' : r.message, r.ok ? 'ok' : 'err'); if (r.ok) setRename(false) }}>{tr('Simpan')}</button></div>
        </Modal>
      )}
      {limitOpen && (
        <Modal title={tr('Batas pengeluaran bulanan')} sub={tr('Kosongkan untuk menghapus batas.')} onClose={() => setLimitOpen(false)} small>
          <div className="field"><label htmlFor="lm">{tr('Batas per bulan')}</label><input id="lm" autoFocus inputMode="numeric" placeholder={tr('Rp 0')} value={limit ? 'Rp ' + limit : ''} onChange={(e) => setLimit(formatAmountInput(e.target.value))} /></div>
          <div className="mfoot"><button className="btn ghost" onClick={() => setLimitOpen(false)}>{tr('Batal')}</button>
            <button className="btn primary" onClick={() => { const r = actions.setGlobalLimit(parseAmount(limit) || null); notify(r.ok ? 'Batas pengeluaran disimpan' : r.message, r.ok ? 'ok' : 'err'); if (r.ok) setLimitOpen(false) }}>{tr('Simpan')}</button></div>
        </Modal>
      )}
    </>
  )
}
