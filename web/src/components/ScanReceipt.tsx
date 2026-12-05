import { useRef, useState } from 'react'
import { scanReceipt, type Receipt } from '../data/klepon'
import { tr } from '../i18n'

/** Tombol "Scan nota": foto/pilih gambar → Klepon membaca total, toko, tanggal, kategori → form terisi, pengguna memeriksa dulu. */
export function ScanReceipt({ onResult }: { onResult: (r: Receipt) => void }) {
  const ref = useRef<HTMLInputElement>(null)
  const gal = useRef<HTMLInputElement>(null)
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState('')
  const pick = async (f?: File) => {
    if (!f) return
    setBusy(true); setErr('')
    try { onResult(await scanReceipt(f)) } catch (e) { setErr(e instanceof Error ? e.message : tr('Nota tidak terbaca.')) } finally { setBusy(false); if (ref.current) ref.current.value = ''; if (gal.current) gal.current.value = '' }
  }
  return (
    <div className="scanrcpt">
      <input ref={ref} type="file" accept="image/*" capture="environment" hidden onChange={(e) => void pick(e.target.files?.[0])} />
      <input ref={gal} type="file" accept="image/*" hidden onChange={(e) => void pick(e.target.files?.[0])} />
      <button type="button" className="btn sm" disabled={busy} onClick={() => ref.current?.click()}>{busy ? tr('Membaca nota…') : tr('Foto nota')}</button>
      <button type="button" className="btn sm" disabled={busy} onClick={() => gal.current?.click()}>{tr('Galeri')}</button>
      {err && <div className="err" role="alert">{err}</div>}
      {!err && !busy && <small>{tr('Foto dibaca Klepon lalu dibuang. Periksa hasilnya sebelum menyimpan.')}</small>}
    </div>
  )
}
