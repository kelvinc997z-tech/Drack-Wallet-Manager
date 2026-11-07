import { useState } from 'react'
import type { Tx } from '../types'
import { useApp } from '../ctx'
import { Modal, Seg } from './ui'
import { Icon, type UiIcon } from '../icons'
import { dateLabel, fromDateInput, monthLabel, toDateInput } from '../format'
import { monthRange } from '../ledger'
import { runExport, type ExportFormat } from '../export'

type Range = 'month' | 'last' | 'year' | 'all' | 'custom'
type Kind = 'all' | 'out' | 'in' | 'tf'

export function ExportModal({ preset, onClose }: { preset?: { txs?: Tx[]; label?: string }; onClose: () => void }) {
  const { data, categoryOf, user, notify } = useApp()
  const [format, setFormat] = useState<ExportFormat>('xlsx')
  const [range, setRange] = useState<Range | 'preset'>(preset?.txs ? 'preset' : 'month')
  const [kind, setKind] = useState<Kind>('all')
  const now = new Date()
  const [from, setFrom] = useState(toDateInput(new Date(now.getFullYear(), now.getMonth(), 1).getTime()))
  const [to, setTo] = useState(toDateInput(now.getTime()))
  const [busy, setBusy] = useState(false)

  const pick = (): { txs: Tx[]; label: string } => {
    if (range === 'preset' && preset?.txs) return { txs: preset.txs, label: preset.label ?? 'Pilihan' }
    let a = 0, b = Infinity, label = 'Semua waktu'
    if (range === 'month') { [a, b] = monthRange(now.getFullYear(), now.getMonth()); label = monthLabel(now.getFullYear(), now.getMonth()) }
    if (range === 'last') { const d = new Date(now.getFullYear(), now.getMonth() - 1, 1); [a, b] = monthRange(d.getFullYear(), d.getMonth()); label = monthLabel(d.getFullYear(), d.getMonth()) }
    if (range === 'year') { a = new Date(now.getFullYear(), 0, 1).getTime(); b = new Date(now.getFullYear() + 1, 0, 1).getTime(); label = `Tahun ${now.getFullYear()}` }
    if (range === 'custom') { a = fromDateInput(from, new Date(2000, 0, 1).getTime()); const e = new Date(fromDateInput(to)); b = new Date(e.getFullYear(), e.getMonth(), e.getDate() + 1).getTime(); label = `${dateLabel(a)} - ${dateLabel(b - 1)}` }
    const txs = data.txs.filter((t) => t.date >= a && t.date < b)
    return { txs, label }
  }
  const { txs: base, label } = pick()
  const txs = base
    .filter((t) => kind === 'all' || (kind === 'tf' ? t.isTransfer : !t.isTransfer && t.type === (kind === 'in' ? 'IN' : 'OUT')))
    .sort((x, y) => y.date - x.date)

  const go = async () => {
    if (!txs.length) { notify('Tidak ada transaksi pada pilihan ini', 'err'); return }
    setBusy(true)
    try {
      await runExport(format, { txs, accounts: data.accounts, pockets: data.pockets, categoryOf, walletName: data.walletName, periodLabel: label, email: user.email })
      notify(`Ekspor ${format.toUpperCase()} berhasil diunduh`, 'ok')
      onClose()
    } catch (e) {
      console.error(e)
      notify('Ekspor gagal: ' + (e as Error).message, 'err')
    } finally { setBusy(false) }
  }

  const formats: { v: ExportFormat; icon: UiIcon; title: string; text: string }[] = [
    { v: 'xlsx', icon: 'chart', title: 'Excel', text: '.xlsx · 2 sheet' },
    { v: 'pdf', icon: 'list', title: 'PDF', text: 'Laporan siap cetak' },
    { v: 'csv', icon: 'download', title: 'CSV', text: 'Data mentah' },
  ]
  return (
    <Modal title="Ekspor Transaksi" sub="Unduh laporan dari data yang sama dengan aplikasi HP." onClose={onClose}>
      <div className="field"><label>Format</label>
        <div className="optgrid">
          {formats.map((f) => (
            <button key={f.v} className={'opt' + (format === f.v ? ' on' : '')} onClick={() => setFormat(f.v)} data-format={f.v}>
              <Icon name={f.icon} color={format === f.v ? 'var(--sky)' : 'currentColor'} size={22} /><b>{f.title}</b>{f.text}
            </button>
          ))}
        </div>
      </div>
      <div className="field"><label htmlFor="exr">Periode</label>
        <select id="exr" value={range} onChange={(e) => setRange(e.target.value as Range)}>
          {preset?.txs && <option value="preset">{preset.label ?? 'Sesuai filter saat ini'}</option>}
          <option value="month">Bulan ini</option>
          <option value="last">Bulan lalu</option>
          <option value="year">Tahun ini</option>
          <option value="all">Semua waktu</option>
          <option value="custom">Pilih tanggal…</option>
        </select>
      </div>
      {range === 'custom' && (
        <div className="row2">
          <div className="field"><label htmlFor="exf">Dari</label><input id="exf" type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></div>
          <div className="field"><label htmlFor="ext">Sampai</label><input id="ext" type="date" value={to} onChange={(e) => setTo(e.target.value)} /></div>
        </div>
      )}
      <div className="field"><label>Jenis</label>
        <Seg value={kind} onChange={setKind} options={[{ v: 'all', label: 'Semua' }, { v: 'out', label: 'Pengeluaran' }, { v: 'in', label: 'Pemasukan' }, { v: 'tf', label: 'Transfer' }]} />
      </div>
      <div className="muted" style={{ marginTop: -4 }}>{txs.length} transaksi · {label}</div>
      <div className="mfoot">
        <button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button>
        <button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={go} disabled={busy} id="do-export">
          {busy ? <span className="spinner" /> : <Icon name="download" color="#fff" />}Unduh {format.toUpperCase()}
        </button>
      </div>
    </Modal>
  )
}
