import { useState } from 'react'
import { useApp } from '../ctx'
import { Icon, type UiIcon } from '../icons'
import { Modal, syncInfo } from '../components/ui'
import { formatAmountInput, parseAmount, rp } from '../format'
import { globalLimit } from '../ledger'
import { EMAIL_OTP_ENABLED } from '../firebase'
import { CategoryManager } from '../components/CategoryManager'
import { BudgetManager } from '../components/BudgetManager'

function Row({ icon, color, title, sub, right, onClick }: { icon: UiIcon; color: string; title: string; sub?: string; right?: React.ReactNode; onClick?: () => void }) {
  return (
    <div className="srow" style={{ cursor: onClick ? 'pointer' : undefined }} onClick={onClick} role={onClick ? 'button' : undefined} tabIndex={onClick ? 0 : undefined} onKeyDown={onClick ? (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); onClick() } } : undefined}>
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
      <div className="title-row"><div><h1>Akun</h1><div className="sub">Profil, tampilan, anggaran, kategori, dan sinkronisasi</div></div></div>
      <div className="grid">
        <div className="card c12" style={{ display: 'flex', alignItems: 'center', gap: 16, flexWrap: 'wrap' }}>
          <div className="profile-av"><div>{initial}</div></div>
          <div style={{ flex: 1, minWidth: 0 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}><b style={{ fontSize: 18 }}>{data.walletName}</b><button className="iconbtn" style={{ width: 28, height: 28 }} onClick={() => { setName(data.walletName); setRename(true) }} aria-label="Ubah nama dompet"><Icon name="edit" size={14} /></button></div>
            <div className="muted">{user.demo ? 'Mode demo · data hanya di peramban ini' : user.email}</div>
            {!user.demo && <span className="vchip" style={{ display: 'inline-block', marginTop: 6, color: user.emailVerified ? 'var(--mint)' : 'var(--amber)', background: user.emailVerified ? 'rgba(91,230,168,.14)' : 'rgba(255,209,102,.14)' }}>{user.emailVerified ? 'Email terverifikasi' : 'Email belum terverifikasi'}</span>}
            {!user.demo && !user.emailVerified && EMAIL_OTP_ENABLED && <div style={{ marginTop: 10 }}><button className="btn primary sm" onClick={openVerifyEmail} id="btn-verify-settings">Verifikasi email dengan OTP</button></div>}
          </div>
        </div>
        <div className="card c6">
          <h3 className="card-title">Tampilan &amp; Data</h3>
          <Row icon={dark ? 'moon' : 'sun'} color="#8AB4F8" title="Mode malam" sub={dark ? 'Aktif · latar hitam' : 'Nonaktif'} right={<button className="toggle" onClick={toggleTheme} aria-label="Ganti mode"><i /></button>} />
          <div className="sdiv" />
          <Row icon="lock" color="#FFD166" title="Batas pengeluaran bulanan" sub={gl ? rp(gl.monthlyLimit) : 'Belum diatur'} onClick={() => setLimitOpen(true)} right={<Icon name="chevron" color="var(--dim)" />} />
          <div className="sdiv" />
          <Row icon="download" color="#5BE6A8" title="Ekspor transaksi" sub="Excel, PDF, atau CSV" onClick={() => openExport()} right={<Icon name="chevron" color="var(--dim)" />} />
        </div>
        <div className="card c6">
          <h3 className="card-title">Sinkronisasi</h3>
          <Row icon="cloud" color="#5BE6A8" title={si.title} sub={si.text} right={<span className="vchip" style={{ color: si.color, background: 'var(--card2)' }}>{sync.kind === 'synced' ? 'Aktif' : sync.kind === 'demo' ? 'Demo' : '…'}</span>} />
          <div className="muted" style={{ lineHeight: 1.6, margin: '8px 4px 12px', fontSize: 12 }}>
            Website dan aplikasi HP memakai <b style={{ color: 'var(--ink)' }}>database yang sama</b>. Masuk di HP dengan akun yang sama, buka Profil → Data → Sinkronisasi Cloud untuk memastikan statusnya “Tersinkron dengan website”.
          </div>
          <div className="sdiv" style={{ marginLeft: 0 }} />
          <Row icon="logout" color="#FF9B9B" title="Keluar" sub={user.demo ? 'Tutup mode demo' : 'Keluar dari akun di peramban ini'} onClick={signOut} />
        </div>
        <BudgetManager />
        <CategoryManager />
      </div>
      {rename && (
        <Modal title="Ubah nama dompet" onClose={() => setRename(false)} small>
          <div className="field"><label htmlFor="wn">Nama dompet</label><input id="wn" autoFocus maxLength={30} value={name} onChange={(e) => setName(e.target.value)} /><div className="hint">Nama ini juga muncul di aplikasi HP.</div></div>
          <div className="mfoot"><button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={() => setRename(false)}>Batal</button>
            <button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={() => { const r = actions.renameWallet(name); notify(r.ok ? 'Nama dompet diperbarui' : r.message, r.ok ? 'ok' : 'err'); if (r.ok) setRename(false) }}>Simpan</button></div>
        </Modal>
      )}
      {limitOpen && (
        <Modal title="Batas pengeluaran bulanan" sub="Kosongkan untuk menghapus batas." onClose={() => setLimitOpen(false)} small>
          <div className="field"><label htmlFor="lm">Batas per bulan</label><input id="lm" autoFocus inputMode="numeric" placeholder="Rp 0" value={limit ? 'Rp ' + limit : ''} onChange={(e) => setLimit(formatAmountInput(e.target.value))} /></div>
          <div className="mfoot"><button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={() => setLimitOpen(false)}>Batal</button>
            <button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={() => { const r = actions.setGlobalLimit(parseAmount(limit) || null); notify(r.ok ? 'Batas pengeluaran disimpan' : r.message, r.ok ? 'ok' : 'err'); if (r.ok) setLimitOpen(false) }}>Simpan</button></div>
        </Modal>
      )}
    </>
  )
}
