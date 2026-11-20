import { useState } from 'react'
import { useApp } from '../ctx'
import { Icon, type UiIcon } from '../icons'
import { CardHead, Modal, PageHead, syncInfo } from '../components/ui'
import { formatAmountInput, parseAmount, rp } from '../format'
import { globalLimit } from '../ledger'
import { EMAIL_OTP_ENABLED } from '../supabase'
import { CategoryManager } from '../components/CategoryManager'
import { BudgetManager } from '../components/BudgetManager'
import { LANGS, setLang, tr, useLang, type Lang } from '../i18n'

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
  const { user, data, sync, actions, notify, dark, toggleTheme, signOut, openExport, openVerifyEmail, updateDisplayName } = useApp()
  const lang = useLang()
  const [nickOpen, setNickOpen] = useState(false)
  const [nick, setNick] = useState(user.displayName ?? '')
  const [nickBusy, setNickBusy] = useState(false)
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
            <div className="profile-name"><b>{tr(data.walletName)}</b><button className="iconbtn sm" onClick={() => { setName(data.walletName); setRename(true) }} aria-label={tr('Ubah nama dompet')}><Icon name="edit" size={16} /></button></div>
            <div className="muted">{user.demo ? tr('Mode demo · data hanya di peramban ini') : user.email}</div>
            {!user.demo && <span className="pill tone strong" style={{ ['--c' as string]: user.emailVerified ? '#5BE6A8' : '#FFD166' }}>{user.emailVerified ? tr('Email terverifikasi') : tr('Email belum terverifikasi')}</span>}
            {!user.demo && !user.emailVerified && EMAIL_OTP_ENABLED && <div><button className="btn primary sm" onClick={openVerifyEmail} id="btn-verify-settings">{tr('Verifikasi email dengan OTP')}</button></div>}
          </div>
        </div>
        <div className="card c6">
          <CardHead icon={<Icon name="settings" />} title={<>{tr('Tampilan & Data')}</>} sub={tr('Tema, batas pengeluaran, dan ekspor')} />
          <Row icon="edit" color="#C4B5FD" title={tr('Nama panggilan')} sub={user.displayName?.trim() || tr('Belum diatur, sapaan memakai nama dari email')} onClick={() => { setNick(user.displayName ?? ''); setNickOpen(true) }} right={<Icon name="chevron" color="var(--dim)" />} />
          <div className="sdiv" />
          <div className="srow">
            <div className="si" style={{ background: '#8AB4F826' }} aria-hidden="true"><Icon name="list" color="#8AB4F8" size={19} /></div>
            <div><label htmlFor="lang-select"><b>{tr('Bahasa')}</b></label><small>{tr('Bahasa tampilan dasbor dan landing page')}</small></div>
            <select id="lang-select" className="input lang-select" value={lang} onChange={(e) => setLang(e.target.value as Lang)}>
              {LANGS.map((l) => <option key={l.v} value={l.v}>{l.label}</option>)}
            </select>
          </div>
          <div className="sdiv" />
          <Row icon={dark ? 'moon' : 'sun'} color="#8AB4F8" title={tr('Mode malam')} sub={dark ? tr('Aktif · latar hitam') : tr('Nonaktif')} right={<button className="toggle" onClick={(e) => toggleTheme(e)} aria-label={tr('Ganti mode')} aria-pressed={dark}><i /></button>} />
          <div className="sdiv" />
          <Row icon="lock" color="#FFD166" title={tr('Batas pengeluaran bulanan')} sub={gl ? rp(gl.monthlyLimit) : tr('Belum diatur')} onClick={() => setLimitOpen(true)} right={<Icon name="chevron" color="var(--dim)" />} />
          <div className="sdiv" />
          <Row icon="download" color="#5BE6A8" title={tr('Ekspor transaksi')} sub={tr('Excel, PDF, atau CSV')} onClick={() => openExport()} right={<Icon name="chevron" color="var(--dim)" />} />
        </div>
        <div className="card c6">
          <CardHead tone="mint" icon={<Icon name="cloud" />} title={tr('Sinkronisasi')} sub={tr('Satu database dengan aplikasi HP')} />
          <Row icon="cloud" color="#5BE6A8" title={si.title} sub={si.text} right={<span className="pill strong" style={{ color: si.color }}>{sync.kind === 'synced' ? tr('Aktif') : sync.kind === 'demo' ? tr('Demo') : '…'}</span>} />
          <div className="prose sm">
            {tr('Website dan aplikasi HP memakai')} <b>{tr('database yang sama')}</b>{tr('. Masuk di HP dengan akun yang sama, buka Profil → Data → Sinkronisasi Cloud untuk memastikan statusnya “Tersinkron dengan website”.')}
          </div>
          <div className="sdiv full" />
          <Row icon="logout" color="#FF9B9B" title={tr('Keluar')} sub={user.demo ? tr('Tutup mode demo') : tr('Keluar dari akun di peramban ini')} onClick={signOut} />
        </div>
        <BudgetManager />
        <CategoryManager />
      </div>
      {rename && (
        <Modal title={tr('Ubah nama dompet')} onClose={() => setRename(false)} small>
          <div className="field"><label htmlFor="wn">{tr('Nama dompet')}</label><input id="wn" autoFocus maxLength={30} value={name} onChange={(e) => setName(e.target.value)} /><div className="hint">{tr('Nama ini juga muncul di aplikasi HP.')}</div></div>
          <div className="mfoot"><button className="btn ghost" onClick={() => setRename(false)}>{tr('Batal')}</button>
            <button className="btn primary" onClick={() => { const r = actions.renameWallet(name); notify(r.ok ? tr('Nama dompet diperbarui') : r.message, r.ok ? 'ok' : 'err'); if (r.ok) setRename(false) }}>{tr('Simpan')}</button></div>
        </Modal>
      )}
      {nickOpen && (
        <Modal title={tr('Ubah nama panggilan')} sub={tr('Nama ini dipakai untuk menyapa Anda di Ringkasan.')} onClose={() => setNickOpen(false)} small>
          <div className="field"><label htmlFor="nick">{tr('Nama panggilan')}</label><input id="nick" autoFocus maxLength={40} autoComplete="nickname" value={nick} onChange={(e) => setNick(e.target.value)} /></div>
          <div className="mfoot"><button className="btn ghost" onClick={() => setNickOpen(false)}>{tr('Batal')}</button>
            <button className="btn primary" disabled={nickBusy} onClick={async () => { setNickBusy(true); const r = await updateDisplayName(nick); setNickBusy(false); notify(r.ok ? tr('Nama panggilan diperbarui') : r.message, r.ok ? 'ok' : 'err'); if (r.ok) setNickOpen(false) }}>{nickBusy ? <span className="spinner" /> : null}{tr('Simpan')}</button></div>
        </Modal>
      )}
      {limitOpen && (
        <Modal title={tr('Batas pengeluaran bulanan')} sub={tr('Kosongkan untuk menghapus batas.')} onClose={() => setLimitOpen(false)} small>
          <div className="field"><label htmlFor="lm">{tr('Batas per bulan')}</label><input id="lm" autoFocus inputMode="numeric" placeholder={tr('Rp 0')} value={limit ? 'Rp ' + limit : ''} onChange={(e) => setLimit(formatAmountInput(e.target.value))} /></div>
          <div className="mfoot"><button className="btn ghost" onClick={() => setLimitOpen(false)}>{tr('Batal')}</button>
            <button className="btn primary" onClick={() => { const r = actions.setGlobalLimit(parseAmount(limit) || null); notify(r.ok ? tr('Batas pengeluaran disimpan') : r.message, r.ok ? 'ok' : 'err'); if (r.ok) setLimitOpen(false) }}>{tr('Simpan')}</button></div>
        </Modal>
      )}
    </>
  )
}
