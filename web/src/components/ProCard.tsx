import { useEffect, useState } from 'react'
import { supabase } from '../supabase'
import { useApp } from '../ctx'
import { tr } from '../i18n'
import { Icon } from '../icons'
import { CardHead } from './ui'

/** Halaman Saweria pembelian DRACK Pro; donasi berisi kode akun → webhook Worker /saweria mengaktifkan Pro. */
export const SAWERIA_URL = 'https://saweria.co/drackverse'
export const PRO_PRICE = 'Rp 129.000'

type Pro = { pro: boolean; source: string | null; code: string }

/** Kartu DRACK Pro di Pengaturan: status, kode akun, dan cara beli lewat Saweria (web saja, bukan di aplikasi Play Store). */
export function ProCard() {
  const { user } = useApp()
  const [st, setSt] = useState<Pro | null>(null)
  const [err, setErr] = useState(false)
  const [copied, setCopied] = useState(false)
  const load = async () => {
    if (!supabase || user.demo) return
    setErr(false)
    const { data, error } = await supabase.rpc('my_pro')
    if (error || !data) setErr(true); else setSt(data as Pro)
  }
  useEffect(() => { void load() }, [user.demo]) // eslint-disable-line react-hooks/exhaustive-deps
  const copy = async () => { if (!st) return; try { await navigator.clipboard.writeText(st.code); setCopied(true); setTimeout(() => setCopied(false), 1500) } catch { /* tanpa izin papan klip */ } }

  return (
    <div className="card c6">
      <CardHead tone="amber" icon={<Icon name="lock" />} title={tr('DRACK Pro')} sub={tr('Sekali bayar, semua fitur selamanya')} />
      {user.demo ? <p className="muted">{tr('Mode demo: pembelian tidak tersedia')}</p>
        : err ? <p className="muted">{tr('Status Pro belum bisa dimuat')} <button className="btn sm" onClick={load}>{tr('Cek status')}</button></p>
        : !st ? <p className="muted">…</p>
        : st.pro ? <p><span className="pill strong" style={{ color: '#5BE6A8' }}>{st.source === 'early' ? tr('Pro aktif · early adopter') : tr('Pro aktif')}</span></p>
        : (
          <div className="prose sm">
            <p><b>{PRO_PRICE}</b> · {tr('Cara aktivasi: kirim Rp 129.000 lewat Saweria dan tulis kode akun di pesan. Pro aktif otomatis dalam beberapa menit.')}</p>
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
