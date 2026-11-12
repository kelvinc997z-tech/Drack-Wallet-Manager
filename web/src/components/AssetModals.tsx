import { useState } from 'react'
import type { Account, Pocket } from '../types'
import { ACCOUNT_TYPES } from '../types'
import { useApp } from '../ctx'
import { Modal, Seg } from './ui'
import { formatAmountInput, parseAmount, rp } from '../format'
import { tr } from '../i18n'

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
    notify(edit ? tr('Rekening diperbarui') : tr('Rekening “{name}” ditambahkan', { name: name.trim() }), 'ok')
    onClose()
  }
  return (
    <Modal title={edit ? tr('Ubah Rekening') : tr('Tambah Rekening')} onClose={onClose} small>
      <div className="field"><label htmlFor="an">{tr('Nama rekening')}</label><input id="an" autoFocus maxLength={40} value={name} onChange={(e) => setName(e.target.value)} placeholder={tr('mis. BCA, GoPay')} /></div>
      <div className="field"><label htmlFor="at">{tr('Jenis')}</label>
        <select id="at" value={type} onChange={(e) => setType(e.target.value)}>{ACCOUNT_TYPES.map((t) => <option key={t.id} value={t.id}>{t.title}</option>)}</select>
      </div>
      <div className="field"><label htmlFor="ai">{tr('Saldo awal')}</label><input id="ai" inputMode="numeric" value={initial ? 'Rp ' + initial : ''} placeholder={tr('Rp 0')} onChange={(e) => setInitial(formatAmountInput(e.target.value))} />
        <div className="hint">{tr('Saldo saat ini = saldo awal + pemasukan − pengeluaran.')}</div></div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn primary" onClick={save}>{tr('Simpan')}</button></div>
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
    notify(tr('Kantong “{name}” dibuat', { name: name.trim() }), 'ok')
    onClose()
  }
  return (
    <Modal title={tr('Kantong Baru')} sub={tr('Sisihkan uang untuk tujuan tertentu.')} onClose={onClose} small>
      <div className="field"><label htmlFor="pn">{tr('Nama kantong')}</label><input id="pn" autoFocus maxLength={40} value={name} onChange={(e) => setName(e.target.value)} placeholder={tr('mis. Dana Darurat')} /></div>
      <div className="field"><label htmlFor="pg">{tr('Target (opsional)')}</label><input id="pg" inputMode="numeric" value={goal ? 'Rp ' + goal : ''} placeholder={tr('Rp 0')} onChange={(e) => setGoal(formatAmountInput(e.target.value))} /></div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn primary" onClick={save}>{tr('Buat Kantong')}</button></div>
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
    notify(deposit ? tr('Disetor ke {name}', { name: pocket.name }) : tr('Ditarik dari {name}', { name: pocket.name }), 'ok')
    onClose()
  }
  return (
    <Modal title={pocket.name} sub={tr('Saldo kantong {v}', { v: rp(avail) })} onClose={onClose} small>
      <Seg label={tr('Arah')} value={deposit ? 1 : 0} onChange={(v) => setDeposit(v === 1)} options={[{ v: 1, label: tr('Setor') }, { v: 0, label: tr('Tarik') }]} />
      <div className="field"><label htmlFor="pma">{tr('Nominal')}</label><input id="pma" className="bigamt" autoFocus inputMode="numeric" value={amount ? 'Rp ' + amount : ''} placeholder={tr('Rp 0')} onChange={(e) => setAmount(formatAmountInput(e.target.value))} /></div>
      <div className="field"><label htmlFor="pmr">{deposit ? tr('Dari rekening') : tr('Ke rekening')}</label>
        <select id="pmr" value={acc} onChange={(e) => setAcc(Number(e.target.value))}>{active.map((a) => <option key={a.id} value={a.id}>{a.name} · {rp(wealth.balances.get(a.id) ?? 0)}</option>)}</select>
      </div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn primary" onClick={save}>{deposit ? tr('Setor') : tr('Tarik')}</button></div>
    </Modal>
  )
}
