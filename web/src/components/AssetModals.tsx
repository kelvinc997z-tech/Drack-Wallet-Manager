import { useState } from 'react'
import type { Account, Pocket } from '../types'
import { ACCOUNT_TYPES } from '../types'
import { useApp } from '../ctx'
import { Modal, Seg } from './ui'
import { formatAmountInput, parseAmount, rp } from '../format'

export function AccountModal({ edit, onClose }: { edit?: Account; onClose: () => void }) {
  const { actions, notify } = useApp()
  const [name, setName] = useState(edit?.name ?? '')
  const [type, setType] = useState(edit?.type ?? 'BANK')
  const [initial, setInitial] = useState(edit ? formatAmountInput(String(edit.initialBalance)) : '')
  const [error, setError] = useState('')
  const save = () => {
    const n = parseAmount(initial)
    const r = edit ? actions.updateAccount(edit, name, n, type) : actions.addAccount(name, n, type)
    if (!r.ok) return setError(r.message)
    notify(edit ? 'Rekening diperbarui' : `Rekening "${name.trim()}" ditambahkan`, 'ok')
    onClose()
  }
  return (
    <Modal title={edit ? 'Ubah Rekening' : 'Tambah Rekening'} onClose={onClose} small>
      <div className="field"><label htmlFor="an">Nama rekening</label><input id="an" autoFocus maxLength={40} value={name} onChange={(e) => setName(e.target.value)} placeholder="mis. BCA, GoPay" /></div>
      <div className="field"><label htmlFor="at">Jenis</label>
        <select id="at" value={type} onChange={(e) => setType(e.target.value)}>{ACCOUNT_TYPES.map((t) => <option key={t.id} value={t.id}>{t.title}</option>)}</select>
      </div>
      <div className="field"><label htmlFor="ai">Saldo awal</label><input id="ai" inputMode="numeric" value={initial ? 'Rp ' + initial : ''} placeholder="Rp 0" onChange={(e) => setInitial(formatAmountInput(e.target.value))} />
        <div className="hint">Saldo saat ini = saldo awal + pemasukan − pengeluaran.</div></div>
      {error && <div className="err">{error}</div>}
      <div className="mfoot"><button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button><button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={save}>Simpan</button></div>
    </Modal>
  )
}

export function PocketModal({ onClose }: { onClose: () => void }) {
  const { actions, notify } = useApp()
  const [name, setName] = useState('')
  const [goal, setGoal] = useState('')
  const [error, setError] = useState('')
  const save = () => {
    const r = actions.addPocket(name, parseAmount(goal))
    if (!r.ok) return setError(r.message)
    notify(`Kantong "${name.trim()}" dibuat`, 'ok')
    onClose()
  }
  return (
    <Modal title="Kantong Baru" sub="Sisihkan uang untuk tujuan tertentu." onClose={onClose} small>
      <div className="field"><label htmlFor="pn">Nama kantong</label><input id="pn" autoFocus maxLength={40} value={name} onChange={(e) => setName(e.target.value)} placeholder="mis. Dana Darurat" /></div>
      <div className="field"><label htmlFor="pg">Target (opsional)</label><input id="pg" inputMode="numeric" value={goal ? 'Rp ' + goal : ''} placeholder="Rp 0" onChange={(e) => setGoal(formatAmountInput(e.target.value))} /></div>
      {error && <div className="err">{error}</div>}
      <div className="mfoot"><button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button><button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={save}>Buat Kantong</button></div>
    </Modal>
  )
}

export function PocketMoveModal({ pocket, initialDeposit, onClose }: { pocket: Pocket; initialDeposit: boolean; onClose: () => void }) {
  const { data, actions, notify, wealth } = useApp()
  const active = data.accounts.filter((a) => !a.isArchived)
  const [deposit, setDeposit] = useState(initialDeposit)
  const [acc, setAcc] = useState(active[0]?.id ?? 0)
  const [amount, setAmount] = useState('')
  const [error, setError] = useState('')
  const avail = wealth.pocketBalances.get(pocket.id) ?? 0
  const save = () => {
    const r = actions.movePocket(pocket, acc, parseAmount(amount), deposit)
    if (!r.ok) return setError(r.message)
    notify(deposit ? `Disetor ke ${pocket.name}` : `Ditarik dari ${pocket.name}`, 'ok')
    onClose()
  }
  return (
    <Modal title={pocket.name} sub={`Saldo kantong ${rp(avail)}`} onClose={onClose} small>
      <div style={{ marginTop: 16 }}><Seg value={deposit ? 1 : 0} onChange={(v) => setDeposit(v === 1)} options={[{ v: 1, label: 'Setor' }, { v: 0, label: 'Tarik' }]} /></div>
      <div className="field"><label htmlFor="pma">Nominal</label><input id="pma" className="bigamt" autoFocus inputMode="numeric" value={amount ? 'Rp ' + amount : ''} placeholder="Rp 0" onChange={(e) => setAmount(formatAmountInput(e.target.value))} /></div>
      <div className="field"><label htmlFor="pmr">{deposit ? 'Dari rekening' : 'Ke rekening'}</label>
        <select id="pmr" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>{active.map((a) => <option key={a.id} value={a.id}>{a.name} · {rp(wealth.balances.get(a.id) ?? 0)}</option>)}</select>
      </div>
      {error && <div className="err">{error}</div>}
      <div className="mfoot"><button className="btn ghost" style={{ flex: 1, justifyContent: 'center' }} onClick={onClose}>Batal</button><button className="btn primary" style={{ flex: 2, justifyContent: 'center' }} onClick={save}>{deposit ? 'Setor' : 'Tarik'}</button></div>
    </Modal>
  )
}
