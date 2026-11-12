import { useState } from 'react'
import type { Tx } from '../types'
import { useApp } from '../ctx'
import { Modal, Seg } from './ui'
import { Icon, type UiIcon } from '../icons'
import { dateLabel, fromDateInput, monthLabel, toDateInput } from '../format'
import { monthRange } from '../ledger'
import { runExport, type ExportFormat } from '../export'
import { tr } from '../i18n'

type Range = 'month' | 'last' | 'd7' | 'd30' | 'm3' | 'year' | 'all' | 'custom'
type Kind = 'all' | 'out' | 'in' | 'tf'

export function ExportModal({ preset, onClose }: { preset?: { txs?: Tx[]; label?: string }; onClose: () => void }) {
  const { data, categoryOf, user, notify } = useApp()
  const [format, setFormat] = useState<ExportFormat>('xlsx')
  const [range, setRange] = useState<Range | 'preset'>(preset?.txs ? 'preset' : 'month')
  const [kind, setKind] = useState<Kind>('all')
  const now = new Date()
  const [from, setFrom] = useState(toDateInput(new Date(now.getFullYear(), now.getMonth(), 1).getTime()))
  const [to, setTo] = useState(toDateInput(now.getTime()))
  const today = toDateInput(now.getTime())
  const earliest = data.txs.length ? toDateInput(Math.min(...data.txs.map((t) => t.date))) : today
  const day = (offset: number) => toDateInput(new Date(now.getFullYear(), now.getMonth(), now.getDate() + offset).getTime())
  /** Preset mengisi kolom tanggal; mengubah tanggal manual beralih ke rentang kustom. */
  const presets: { v: Range; label: string; from: string; to: string }[] = [
    { v: 'month', label: tr('Bulan ini'), from: toDateInput(new Date(now.getFullYear(), now.getMonth(), 1).getTime()), to: today },
    { v: 'last', label: tr('Bulan lalu'), from: toDateInput(new Date(now.getFullYear(), now.getMonth() - 1, 1).getTime()), to: toDateInput(new Date(now.getFullYear(), now.getMonth(), 0).getTime()) },
    { v: 'd7', label: tr('7 hari'), from: day(-6), to: today },
    { v: 'd30', label: tr('30 hari'), from: day(-29), to: today },
    { v: 'm3', label: tr('3 bulan'), from: toDateInput(new Date(now.getFullYear(), now.getMonth() - 2, 1).getTime()), to: today },
    { v: 'year', label: tr('Tahun ini'), from: toDateInput(new Date(now.getFullYear(), 0, 1).getTime()), to: today },
    { v: 'all', label: tr('Semua'), from: earliest, to: today },
  ]
  const choose = (v: Range) => { const pr = presets.find((x) => x.v === v); if (pr) { setFrom(pr.from); setTo(pr.to) } setRange(v) }
  const rangeError = range !== 'preset' && from && to && from > to ? tr('Tanggal "Dari" tidak boleh setelah tanggal "Sampai".') : ''
  const [busy, setBusy] = useState(false)

  const pick = (): { txs: Tx[]; label: string } => {
    if (range === 'preset' && preset?.txs) return { txs: preset.txs, label: preset.label ?? tr('Pilihan') }
    let a = 0, b = Infinity, label = 'Semua waktu'
    if (range === 'month') { [a, b] = monthRange(now.getFullYear(), now.getMonth()); label = monthLabel(now.getFullYear(), now.getMonth()) }
    else if (range === 'last') { const d = new Date(now.getFullYear(), now.getMonth() - 1, 1); [a, b] = monthRange(d.getFullYear(), d.getMonth()); label = monthLabel(d.getFullYear(), d.getMonth()) }
    else if (range === 'year') { a = new Date(now.getFullYear(), 0, 1).getTime(); b = new Date(now.getFullYear() + 1, 0, 1).getTime(); label = `Tahun ${now.getFullYear()}` }
    else if (range !== 'all' && from && to) {
      // Rentang tanggal (7/30 hari, 3 bulan, atau kustom): dari 00.00 tanggal awal s.d. 23.59 tanggal akhir
      const s0 = new Date(fromDateInput(from)), e0 = new Date(fromDateInput(to))
      a = new Date(s0.getFullYear(), s0.getMonth(), s0.getDate()).getTime()
      b = new Date(e0.getFullYear(), e0.getMonth(), e0.getDate() + 1).getTime()
      label = a === b - 86400000 ? dateLabel(a) : `${dateLabel(a)} - ${dateLabel(b - 1)}`
    }
    const txs = data.txs.filter((t) => t.date >= a && t.date < b)
    return { txs, label }
  }
  const { txs: base, label } = pick()
  const txs = base
    .filter((t) => kind === 'all' || (kind === 'tf' ? t.isTransfer : !t.isTransfer && t.type === (kind === 'in' ? 'IN' : 'OUT')))
    .sort((x, y) => y.date - x.date)

  const go = async () => {
    if (rangeError) { notify(rangeError, 'err'); return }
    if (!txs.length) { notify(tr('Tidak ada transaksi pada rentang ini'), 'err'); return }
    setBusy(true)
    try {
      await runExport(format, { txs, accounts: data.accounts, pockets: data.pockets, categoryOf, walletName: data.walletName, periodLabel: label, email: user.email })
      notify(tr('Ekspor {f} berhasil diunduh', { f: format.toUpperCase() }), 'ok')
      onClose()
    } catch (e) {
      console.error(e)
      notify('Ekspor gagal: ' + (e as Error).message, 'err')
    } finally { setBusy(false) }
  }

  const formats: { v: ExportFormat; icon: UiIcon; title: string; text: string }[] = [
    { v: 'xlsx', icon: 'chart', title: tr('Excel'), text: tr('.xlsx · 2 sheet') },
    { v: 'pdf', icon: 'list', title: tr('PDF'), text: tr('Laporan siap cetak') },
    { v: 'csv', icon: 'download', title: tr('CSV'), text: tr('Data mentah') },
  ]
  return (
    <Modal title={tr('Ekspor Transaksi')} sub={tr('Unduh laporan dari data yang sama dengan aplikasi HP.')} onClose={onClose}>
      <div className="field"><div className="label" id="lbl-fmt">{tr('Format')}</div>
        <div className="optgrid" role="radiogroup" aria-labelledby="lbl-fmt">
          {formats.map((f) => (
            <button key={f.v} type="button" role="radio" aria-checked={format === f.v} className={'opt' + (format === f.v ? ' on' : '')} onClick={() => setFormat(f.v)} data-format={f.v}>
              <Icon name={f.icon} color={format === f.v ? 'var(--sky)' : 'currentColor'} size={22} /><b>{f.title}</b>{f.text}
            </button>
          ))}
        </div>
      </div>
      <div className="field"><div className="label">{tr('Rentang tanggal')}</div>
        <div className="range-chips" role="group" aria-label={tr('Pilihan cepat rentang tanggal')}>
          {preset?.txs && <button type="button" className={'fchip' + (range === 'preset' ? ' on' : '')} aria-pressed={range === 'preset'} onClick={() => setRange('preset')}>{preset.label ?? tr('Sesuai filter')}</button>}
          {presets.map((pr) => <button type="button" key={pr.v} className={'fchip' + (range === pr.v ? ' on' : '')} aria-pressed={range === pr.v} onClick={() => choose(pr.v)}>{pr.label}</button>)}
          <button type="button" className={'fchip' + (range === 'custom' ? ' on' : '')} aria-pressed={range === 'custom'} onClick={() => setRange('custom')}>{tr('Kustom')}</button>
        </div>
      </div>
      <div className={'row2 keep' + (range === 'preset' ? ' dimmed' : '')}>
        <div className="field"><label htmlFor="exf">{tr('Dari')}</label><input id="exf" type="date" value={from} max={to || today} min="2000-01-01" onChange={(e) => { setFrom(e.target.value); setRange('custom') }} /></div>
        <div className="field"><label htmlFor="ext">{tr('Sampai')}</label><input id="ext" type="date" value={to} min={from} max={today} onChange={(e) => { setTo(e.target.value); setRange('custom') }} /></div>
      </div>
      {rangeError && <div className="err" role="alert">{rangeError}</div>}
      <div className="field"><div className="label">{tr('Jenis')}</div>
        <Seg label={tr('Jenis transaksi')} value={kind} onChange={setKind} options={[{ v: 'all', label: tr('Semua') }, { v: 'out', label: tr('Pengeluaran') }, { v: 'in', label: tr('Pemasukan') }, { v: 'tf', label: tr('Transfer') }]} />
      </div>
      <div className="hint">{txs.length} {tr('transaksi ·')} {label}</div>
      <div className="mfoot">
        <button className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
        <button className="btn primary" onClick={go} disabled={busy || !!rangeError} id="do-export">
          {busy ? <span className="spinner" /> : <Icon name="download" />}{tr('Unduh')} {format.toUpperCase()}
        </button>
      </div>
    </Modal>
  )
}
