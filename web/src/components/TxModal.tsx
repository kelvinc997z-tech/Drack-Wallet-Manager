import { useMemo, useState } from 'react'
import type { Tx, TxType } from '../types'
import { useApp } from '../ctx'
import { Modal, Seg } from './ui'
import { EmojiIcon } from '../icons'
import { argbToHex, formatAmountInput, fromDateInput, parseAmount, rp, toDateInput } from '../format'

type Mode = 'OUT' | 'IN' | 'TF'

export function TxModal({ initial, edit, onClose }: { initial?: TxType | 'TF'; edit?: Tx; onClose: () => void }) {
  const { data, categories, actions, notify, wealth } = useApp()
  const active = data.accounts.filter((a) => !a.isArchived || a.id === edit?.accountId)
  const [mode, setMode] = useState<Mode>(edit ? edit.type : initial ?? 'OUT')
  const [amount, setAmount] = useState(edit ? formatAmountInput(String(edit.amount)) : '')
  const [cat, setCat] = useState(edit?.categoryId ?? '')
  const [acc, setAcc] = useState<number>(edit?.accountId ?? active[0]?.id ?? 0)
  const [to, setTo] = useState<number>(active.find((a) => a.id !== (edit?.accountId ?? active[0]?.id))?.id ?? 0)
  const [date, setDate] = useState(toDateInput(edit?.date ?? Date.now()))
  const [note, setNote] = useState(edit?.note ?? '')
  const [error, setError] = useState('')

  const list = useMemo(() => categories.filter((c) => !c.isArchived && c.isIncome === (mode === 'IN')), [categories, mode])
  const dest = to !== acc && active.some((a) => a.id === to) ? to : active.find((a) => a.id !== acc)?.id ?? 0
  const chosen = list.find((c) => c.id === cat) ? cat : list[0]?.id ?? ''

  const save = () => {
    const n = parseAmount(amount)
    const when = fromDateInput(date, edit?.date ?? Date.now())
    const r = mode === 'TF'
      ? actions.transfer(acc, dest, n, when, note)
      : edit
        ? actions.updateTx(edit, { accountId: acc, categoryId: chosen, amount: n, type: mode, note, date: when })
        : actions.addTx({ accountId: acc, categoryId: chosen, amount: n, type: mode, note, date: when })
    if (!r.ok) { setError(r.message); return }
    notify(edit ? 'Transaksi diperbarui' : mode === 'TF' ? 'Transfer tersimpan' : 'Transaksi tersimpan', 'ok')
    onClose()
  }

  return (
    <Modal title={edit ? 'Ubah Transaksi' : 'Catat Transaksi'} sub="Tersimpan ke akun Anda dan langsung muncul di HP." onClose={onClose}>
      {!edit && (
        <div style={{ marginTop: 16 }}>
          <Seg value={mode} onChange={(v) => { setMode(v); setError('') }} options={[{ v: 'OUT', label: 'Pengeluaran' }, { v: 'IN', label: 'Pemasukan' }, { v: 'TF', label: 'Transfer' }]} />
        </div>
      )}
      {active.length === 0 ? (
        <div className="err">Belum ada rekening. Tambahkan rekening di menu Aset terlebih dulu.</div>
      ) : (
        <>
          <div className="field"><label htmlFor="amt">Nominal</label>
            <input id="amt" className="bigamt" inputMode="numeric" placeholder="Rp 0" autoFocus value={amount ? 'Rp ' + amount : ''} onChange={(e) => setAmount(formatAmountInput(e.target.value))} />
          </div>
          {mode !== 'TF' && (
            <div className="field"><label>Kategori</label>
              <div className="catgrid">
                {list.map((c) => {
                  const hex = argbToHex(c.color)
                  return (
                    <button key={c.id} type="button" className={c.id === chosen ? 'on' : ''} onClick={() => setCat(c.id)}>
                      <EmojiIcon emoji={c.icon} color={hex} size={20} /><span>{c.name}</span>
                    </button>
                  )
                })}
              </div>
            </div>
          )}
          <div className="row2">
            <div className="field"><label htmlFor="acc">{mode === 'TF' ? 'Dari rekening' : 'Rekening'}</label>
              <select id="acc" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>
                {active.map((a) => <option key={a.id} value={a.id}>{a.name} · {rp(wealth.balances.get(a.id) ?? 0)}</option>)}
              </select>
            </div>
            <div className="field"><label htmlFor="date">Tanggal</label><input id="date" type="date" value={date} max={toDateInput(Date.now())} onChange={(e) => setDate(e.target.value)} /></div>
          </div>
          {mode === 'TF' && (
            <div className="field"><label htmlFor="to">Ke rekening</label>
              <select id="to" value={dest} onChange={(e) => setTo(Number(e.target.value))}>
                {active.filter((a) => a.id !== acc).map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
              </select>
            </div>
          )}
          <div className="field"><label htmlFor="note">Catatan</label><input id="note" maxLength={120} placeholder={mode === 'TF' ? 'mis. Isi saldo e-wallet' : 'mis. Makan siang'} value={note} onChange={(e) => setNote(e.target.value)} /></div>
        </>
      )}
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot">
        <button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button>
        <button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={save} disabled={active.length === 0}>Simpan</button>
      </div>
    </Modal>
  )
}
