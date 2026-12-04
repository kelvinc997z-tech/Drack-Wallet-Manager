import { useMemo, useState } from 'react'
import type { Tx, TxType } from '../types'
import { useApp } from '../ctx'
import { Modal, Seg } from './ui'
import { EmojiIcon } from '../icons'
import { argbToHex, formatAmountInput, fromDateTimeInput, parseAmount, rp, toDateInput, toTimeInput } from '../format'
import { joinSubNote, splitSubNote, subIcon } from '../ledger'
import { tr } from '../i18n'
import { ScanReceipt } from './ScanReceipt'
import type { Receipt } from '../data/klepon'

type Mode = 'OUT' | 'IN' | 'TF'

export function TxModal({ initial, edit, accountId, onClose }: { initial?: TxType | 'TF'; edit?: Tx; accountId?: number; onClose: () => void }) {
  const { data, categories, categoryOf, actions, notify, wealth } = useApp()
  const active = data.accounts.filter((a) => !a.isArchived || a.id === edit?.accountId)
  const [mode, setMode] = useState<Mode>(edit ? edit.type : initial ?? 'OUT')
  const [amount, setAmount] = useState(edit ? formatAmountInput(String(edit.amount)) : '')
  const [cat, setCat] = useState(edit?.categoryId ?? '')
  const [acc, setAcc] = useState<number>(edit?.accountId ?? (active.some((a) => a.id === accountId) ? accountId! : active[0]?.id ?? 0))
  const [to, setTo] = useState<number>(active.find((a) => a.id !== (edit?.accountId ?? active[0]?.id))?.id ?? 0)
  const [date, setDate] = useState(toDateInput(edit?.date ?? Date.now()))
  const [time, setTime] = useState(toTimeInput(edit?.date ?? Date.now()))
  // Subkategori tersimpan sebagai awalan "[Nama Sub]" di catatan (sama dengan aplikasi HP)
  const initialSplit = useMemo(() => (edit ? splitSubNote(edit, data.subcategories) : { sub: null, rest: '' }), [edit, data.subcategories])
  const [subId, setSubId] = useState<string>(initialSplit.sub?.id ?? '')
  const [note, setNote] = useState(edit ? initialSplit.rest : '')
  const [error, setError] = useState('')

  const list = useMemo(() => categories.filter((c) => !c.isArchived && c.isIncome === (mode === 'IN')), [categories, mode])
  const dest = to !== acc && active.some((a) => a.id === to) ? to : active.find((a) => a.id !== acc)?.id ?? 0
  const chosen = list.find((c) => c.id === cat) ? cat : list[0]?.id ?? ''
  const subs = useMemo(() => data.subcategories.filter((x) => x.parentCategoryId === chosen && (!x.isArchived || x.id === subId)).sort((a, b) => a.sortOrder - b.sortOrder || a.name.localeCompare(b.name)), [data.subcategories, chosen, subId])
  const sub = subs.find((x) => x.id === subId) ?? null

  const applyReceipt = (r: Receipt) => {
    setAmount(formatAmountInput(String(r.total)))
    const c = categories.find((x) => !x.isArchived && !x.isIncome && x.name.toLowerCase() === r.category.toLowerCase())
    if (c) { setCat(c.id); setSubId('') }
    if (r.date) { const t = Date.parse(r.date + 'T12:00:00'); if (t <= Date.now()) setDate(r.date) }
    setNote([r.merchant, r.items.slice(0, 3).join(', ')].filter(Boolean).join(' · ').slice(0, 100))
    setError('')
  }

  const save = () => {
    const n = parseAmount(amount)
    if (!date) { setError(tr('Tanggal wajib diisi')); return }
    const when = fromDateTimeInput(date, time)
    if (when > Date.now() + 60_000) { setError(tr('Waktu transaksi tidak boleh di masa depan')); return }
    const fullNote = joinSubNote(sub, note)
    if (fullNote.length > 160) { setError(tr('Catatan terlalu panjang')); return }
    const r = mode === 'TF'
      ? actions.transfer(acc, dest, n, when, note)
      : edit
        ? actions.updateTx(edit, { accountId: acc, categoryId: chosen, amount: n, type: mode, note: fullNote, date: when })
        : actions.addTx({ accountId: acc, categoryId: chosen, amount: n, type: mode, note: fullNote, date: when })
    if (!r.ok) { setError(r.message); return }
    notify(edit ? tr('Transaksi diperbarui') : mode === 'TF' ? tr('Transfer tersimpan') : tr('Transaksi tersimpan'), 'ok')
    onClose()
  }

  return (
    <Modal title={edit ? tr('Ubah Transaksi') : tr('Catat Transaksi')} sub={tr('Tersimpan ke akun Anda dan langsung muncul di HP.')} onClose={onClose}>
      <Seg label={tr('Jenis transaksi')} value={mode} onChange={(v) => { setMode(v); setSubId(''); setError('') }} options={edit
          ? [{ v: 'OUT', label: tr('Pengeluaran') }, { v: 'IN', label: tr('Pemasukan') }]
          : [{ v: 'OUT', label: tr('Pengeluaran') }, { v: 'IN', label: tr('Pemasukan') }, { v: 'TF', label: tr('Transfer') }]} />
      {active.length === 0 ? (
        <div className="err">{tr('Belum ada rekening. Tambahkan rekening di menu Aset terlebih dulu.')}</div>
      ) : (
        <>
          {mode === 'OUT' && !edit && <ScanReceipt onResult={applyReceipt} />}
          <div className="field"><label htmlFor="amt">{tr('Nominal')}</label>
            <input id="amt" className="bigamt" inputMode="numeric" placeholder={tr('Rp 0')} autoFocus value={amount ? 'Rp ' + amount : ''} onChange={(e) => setAmount(formatAmountInput(e.target.value))} />
          </div>
          {mode !== 'TF' && (
            <div className="field"><div className="label" id="lbl-cat">{tr('Kategori')}</div>
              <div className="catgrid" role="radiogroup" aria-labelledby="lbl-cat">
                {list.map((c) => {
                  const hex = argbToHex(c.color)
                  return (
                    <button key={c.id} type="button" role="radio" aria-checked={c.id === chosen} className={c.id === chosen ? 'on' : ''} onClick={() => { if (c.id !== chosen) setSubId(''); setCat(c.id) }}>
                      <EmojiIcon emoji={c.icon} color={hex} size={20} /><span>{c.name}</span>
                    </button>
                  )
                })}
              </div>
            </div>
          )}
          {mode !== 'TF' && subs.length > 0 && (() => {
            const hex = argbToHex(categoryOf(chosen).color)
            return (
              <div className="field"><div className="label">{tr('Subkategori')} <span className="optional">{tr('(opsional)')}</span></div>
                <div className="subchips" role="radiogroup" aria-label={tr('Subkategori')}>
                  <button type="button" role="radio" aria-checked={!sub} className={'fchip' + (!sub ? ' on' : '')} onClick={() => setSubId('')}>{tr('Tanpa subkategori')}</button>
                  {subs.map((x) => (
                    <button key={x.id} type="button" role="radio" aria-checked={sub?.id === x.id} className={'fchip' + (sub?.id === x.id ? ' on' : '')} onClick={() => setSubId(x.id)}>
                      <EmojiIcon emoji={subIcon(x, categoryOf)} color={hex} size={15} />{x.name}
                    </button>
                  ))}
                </div>
              </div>
            )
          })()}
          <div className="field"><label htmlFor="acc">{mode === 'TF' ? tr('Dari rekening') : tr('Rekening')}</label>
            <select id="acc" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>
              {active.map((a) => <option key={a.id} value={a.id}>{a.name} · {rp(wealth.balances.get(a.id) ?? 0)}</option>)}
            </select>
          </div>
          <div className="row2">
            <div className="field"><label htmlFor="date">{tr('Tanggal')}</label><input id="date" type="date" value={date} max={toDateInput(Date.now())} onChange={(e) => setDate(e.target.value)} /></div>
            <div className="field"><label htmlFor="time">{tr('Jam')}</label><input id="time" type="time" value={time} onChange={(e) => setTime(e.target.value)} /></div>
          </div>
          {mode === 'TF' && (
            <div className="field"><label htmlFor="to">{tr('Ke rekening')}</label>
              <select id="to" value={dest} onChange={(e) => setTo(Number(e.target.value))}>
                {active.filter((a) => a.id !== acc).map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
              </select>
            </div>
          )}
          <div className="field"><label htmlFor="note">{tr('Catatan')}</label><input id="note" maxLength={120} placeholder={mode === 'TF' ? tr('mis. Isi saldo e-wallet') : tr('mis. Makan siang')} value={note} onChange={(e) => setNote(e.target.value)} />
            {sub && <div className="hint">{tr('Tersimpan sebagai “')}{joinSubNote(sub, note)}{tr('”, sama dengan aplikasi HP.')}</div>}</div>
        </>
      )}
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
        <button className="btn primary" onClick={save} disabled={active.length === 0}>{tr('Simpan')}</button>
      </div>
    </Modal>
  )
}
