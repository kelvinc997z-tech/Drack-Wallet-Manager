import { useState } from 'react'
import { refreshPro, useProState } from '../data/pro'
import { tr } from '../i18n'
import { Icon } from '../icons'
import { Modal } from './ui'
import { PRO_PRICE, SAWERIA_URL } from './ProCard'

const BENEFITS = [
  'Rekening & kantong tanpa batas',
  'Anggaran per kategori & subkategori',
  'Planner, Ruang Pasangan, dan Investasi (kripto, ETF, saham, emas)',
  'Ekspor Excel, PDF, CSV',
  'Klepon AI 60× per hari',
  'Semua widget HP',
]

/** Pop-up upgrade: [feature] = fitur yang memicu (null = sambutan akun baru). */
export function UpgradeModal({ feature, onClose }: { feature: string | null; onClose: () => void }) {
  const st = useProState()
  const [copied, setCopied] = useState(false)
  const copy = async () => { try { await navigator.clipboard.writeText(st.code); setCopied(true); setTimeout(() => setCopied(false), 1500) } catch { /* tanpa izin */ } }
  return (
    <Modal title={tr('Upgrade ke DRACK Pro')} onClose={onClose}>
      <div className="prose sm">
        <p>{feature ? tr('{f} khusus DRACK Pro.', { f: tr(feature) }) : tr('Selamat datang! Akun Anda memakai paket Gratis. Buka semua fitur dengan sekali bayar.')}</p>
        <ul>{BENEFITS.map((b) => <li key={b}>{tr(b)}</li>)}</ul>
        <p><b>{PRO_PRICE}</b> · {tr('sekali bayar, selamanya')}</p>
        {st.code && <p>{tr('Tulis kode akun ini di pesan Saweria')}: <code style={{ fontSize: 16, fontWeight: 800 }}>{st.code}</code> <button className="btn sm" onClick={copy}>{copied ? tr('Tersalin') : tr('Salin')}</button></p>}
      </div>
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 12 }}>
        <a className="btn primary" href={SAWERIA_URL} target="_blank" rel="noopener noreferrer">{tr('Beli lewat Saweria')}</a>
        <button className="btn" onClick={() => void refreshPro()}>{tr('Cek status')}</button>
        <button className="btn ghost" onClick={onClose}>{tr('Nanti')}</button>
      </div>
    </Modal>
  )
}

/** Pengganti halaman/bagian Pro untuk akun Gratis. */
export function ProLocked({ feature, onUpgrade }: { feature: string; onUpgrade: () => void }) {
  return (
    <div className="card c12" style={{ textAlign: 'center', padding: 32 }}>
      <div style={{ fontSize: 40 }} aria-hidden="true">⭐</div>
      <h3 style={{ margin: '8px 0' }}>{tr('{f} khusus DRACK Pro', { f: tr(feature) })}</h3>
      <p className="muted">{tr('Buka semua fitur dengan sekali bayar {p}.', { p: PRO_PRICE })}</p>
      <button className="btn primary" onClick={onUpgrade}><Icon name="lock" size={16} />{tr('Upgrade ke Pro')}</button>
    </div>
  )
}
