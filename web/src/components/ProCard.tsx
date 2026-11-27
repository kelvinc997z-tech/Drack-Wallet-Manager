import { useState } from 'react'
import { proPrice, refreshPro, useProState } from '../data/pro'
import { PriceTag } from './Upgrade'
import { useApp } from '../ctx'
import { tr } from '../i18n'
import { Icon } from '../icons'
import { CardHead } from './ui'

/** Halaman Saweria pembelian DRACK Pro; donasi berisi kode akun → webhook Worker /saweria mengaktifkan Pro. */
export const SAWERIA_URL = 'https://saweria.co/drackverse'

/** Kartu DRACK Pro di Pengaturan: status, kode akun, dan cara beli lewat Saweria (web saja, bukan di aplikasi Play Store). */
export function ProCard() {
  const { user } = useApp()
  const st = useProState()
  const [copied, setCopied] = useState(false)
  const load = () => void refreshPro()
  const copy = async () => { try { await navigator.clipboard.writeText(st.code); setCopied(true); setTimeout(() => setCopied(false), 1500) } catch { /* tanpa izin papan klip */ } }

  return (
    <div className="card c6">
      <CardHead tone="amber" icon={<Icon name="lock" />} title={tr('DRACK Pro')} sub={tr('Sekali bayar, semua fitur selamanya')} />
      {user.demo ? <p className="muted">{tr('Mode demo: pembelian tidak tersedia')}</p>
        : !st.loaded ? <p className="muted">…</p>
        : st.pro ? <p><span className="pill strong" style={{ color: '#5BE6A8' }}>{st.source === 'early' ? tr('Pro aktif · early adopter') : tr('Pro aktif')}</span></p>
        : (
          <div className="prose sm">
            <p><PriceTag /></p>
            <p>{tr('Cara aktivasi: kirim {p} lewat Saweria dan tulis kode akun di pesan. Pro aktif otomatis dalam beberapa menit.', { p: proPrice() })}</p>
            <p>{tr('Kode akun')}: <code style={{ fontSize: 16, fontWeight: 800 }}>{st.code}</code> <button className="btn sm" onClick={copy}>{copied ? tr('Tersalin') : tr('Salin')}</button></p>
            <p style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <a className="btn primary sm" href={SAWERIA_URL} target="_blank" rel="noopener noreferrer">{tr('Beli lewat Saweria')}</a>
              <button className="btn sm" onClick={load}>{tr('Cek status')}</button>
            </p>
          </div>
        )}
    </div>
  )
}
