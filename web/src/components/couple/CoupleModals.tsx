import { ScanReceipt } from '../ScanReceipt'
import { useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { EmojiIcon, Icon } from '../../icons'
import { Confirm, Modal, Seg } from '../ui'
import { IconPicker } from '../IconPicker'
import { dateLabel, formatAmountInput, parseAmount, rp } from '../../format'
import { tr } from '../../i18n'
import {
  EXPENSE_CATEGORIES, INCOME_CATEGORIES, REMIND_OPTIONS, SPLIT_OPTIONS, goalDeadlineIn, normalizeWalletName, splitLabel, splitOptionOf, walletNameProblem,
  type CoupleSpace, type Goal, type SharedTx, type Task, type TaskInput, type Wallet,
} from '../../data/couple'
import type { CoupleActions } from '../../data/useCouple'

/** Dialog dirender di body (bukan di dalam <main>) agar menutupi navigasi bawah HP seperti dialog lain di aplikasi. */
export const Over = ({ children }: { children: ReactNode }) => createPortal(<div className="couple">{children}</div>, document.body)

export function MoneyField({ id, label, value, onChange, autoFocus, invalid }: { id: string; label: string; value: string; onChange: (v: string) => void; autoFocus?: boolean; invalid?: boolean }) {
  return (
    <div className="field"><label htmlFor={id}>{label}</label>
      <input id={id} className="bigamt" autoFocus={autoFocus} inputMode="numeric" maxLength={20} placeholder={tr('Rp 0')} aria-invalid={invalid || undefined}
        value={value ? 'Rp ' + value : ''} onChange={(e) => onChange(formatAmountInput(e.target.value.slice(0, 20)))} />
    </div>
  )
}
export const moneyText = (n: number) => (n > 0 ? formatAmountInput(String(Math.round(n))) : '')

/** Catat atau ubah transaksi bersama. Tombol hapus hanya ada di mode ubah. */
export function TxModal({ wallets, initial, onSave, onDelete, onClose }: {
  wallets: Wallet[]; initial?: SharedTx; onSave: (i: { title: string; amount: number; type: string; category: string; wallet: string; splitType: string; notes: string }) => void
  onDelete?: () => void; onClose: () => void
}) {
  const [type, setType] = useState(initial?.type ?? 'EXPENSE')
  const [title, setTitle] = useState(initial?.title ?? '')
  const [amount, setAmount] = useState(initial ? moneyText(initial.amount) : '')
  const [category, setCategory] = useState(initial?.category ?? EXPENSE_CATEGORIES[0])
  const [wallet, setWallet] = useState(initial?.wallet ?? wallets[0]?.name ?? '')
  const [split, setSplit] = useState(initial ? splitOptionOf(initial.splitType) : SPLIT_OPTIONS[0])
  const [notes, setNotes] = useState(initial?.notes ?? '')
  const [more, setMore] = useState(!!initial)
  const [tried, setTried] = useState(false)
  const expense = type === 'EXPENSE'
  const n = parseAmount(amount)
  const bad = !title.trim() || n <= 0
  // Kantong yang sudah dihapus tetap tampil bila transaksi ini masih memakainya
  const choices = [...wallets.map((w) => ({ name: w.name, icon: w.icon })), ...(wallets.some((w) => w.name === wallet) ? [] : [{ name: wallet, icon: '' }])]
  const save = () => {
    setTried(true)
    if (!bad) onSave({ title: title.trim(), amount: n, type, category, wallet, splitType: expense ? split : '', notes: notes.trim() })
  }
  return (
    <Modal title={initial ? tr('Ubah transaksi') : tr('Catat transaksi bersama')} onClose={onClose}>
      <form onSubmit={(e) => { e.preventDefault(); save() }}>
        <Seg label={tr('Jenis transaksi')} value={type} onChange={(v) => { setType(v); setCategory(v === 'EXPENSE' ? EXPENSE_CATEGORIES[0] : INCOME_CATEGORIES[0]) }} options={[{ v: 'EXPENSE', label: tr('Pengeluaran') }, { v: 'INCOME', label: tr('Pemasukan') }]} />
        {expense && !initial && <ScanReceipt onResult={(r) => {
          setAmount(moneyText(r.total)); setTitle((r.merchant || r.items[0] || title).slice(0, 100))
          if (EXPENSE_CATEGORIES.includes(r.category)) setCategory(r.category)
          if (r.items.length) setNotes(r.items.join(', ').slice(0, 160))
        }} />}
        <div className="field"><label htmlFor="ct-title">{tr('Keterangan')}</label>
          <input id="ct-title" autoFocus maxLength={100} aria-invalid={tried && !title.trim() || undefined} placeholder={expense ? tr('Contoh: belanja mingguan') : tr('Contoh: gaji bulan ini')} value={title} onChange={(e) => setTitle(e.target.value)} /></div>
        <MoneyField id="ct-amount" label={tr('Jumlah')} value={amount} onChange={setAmount} invalid={tried && n <= 0} />
        <div className="field"><span className="label" id="ct-cat">{tr('Kategori')}</span>
          <div className="chiprow" role="group" aria-labelledby="ct-cat">
            {(expense ? EXPENSE_CATEGORIES : INCOME_CATEGORIES).map((c) => <button type="button" key={c} className={'fchip' + (category === c ? ' on' : '')} aria-pressed={category === c} onClick={() => setCategory(c)}>{tr(c)}</button>)}
          </div>
        </div>
        <button type="button" className="linkbtn cmore" aria-expanded={more} onClick={() => setMore(!more)}>{tr('Opsi lainnya')} {more ? '▲' : '▼'}</button>
        {!more && <div className="hint">{tr(wallet)}{expense ? ' · ' + tr(splitLabel(split)) : ''}</div>}
        {more && <>
          <div className="field"><span className="label" id="ct-wal">{tr('Kantong')}</span>
            <div className="chiprow" role="group" aria-labelledby="ct-wal">
              {choices.map((w) => <button type="button" key={w.name} className={'fchip' + (wallet === w.name ? ' on' : '')} aria-pressed={wallet === w.name} onClick={() => setWallet(w.name)}>{w.icon && <EmojiIcon emoji={w.icon} size={16} />}{tr(w.name)}</button>)}
            </div>
          </div>
          {expense && <div className="field"><span className="label" id="ct-split">{tr('Siapa yang menanggung')}</span>
            <div className="chiprow" role="group" aria-labelledby="ct-split">
              {SPLIT_OPTIONS.map((o) => <button type="button" key={o} className={'fchip' + (split === o ? ' on' : '')} aria-pressed={split === o} onClick={() => setSplit(o)}>{tr(o)}</button>)}
              {!SPLIT_OPTIONS.includes(split) && <button type="button" className="fchip on" aria-pressed>{tr(splitLabel(split))}</button>}
            </div>
          </div>}
          <div className="field"><label htmlFor="ct-notes">{tr('Catatan (opsional)')}</label><input id="ct-notes" maxLength={300} value={notes} onChange={(e) => setNotes(e.target.value)} /></div>
        </>}
        {tried && bad && <div className="err" role="alert">{tr('Isi keterangan dan jumlah.')}</div>}
        <div className="mfoot">
          {onDelete && <button type="button" className="btn danger" onClick={onDelete}>{tr('Hapus transaksi')}</button>}
          <button type="button" className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
          <button type="submit" className="btn primary" id="btn-save-ctx">{initial ? tr('Simpan perubahan') : tr('Simpan')}</button>
        </div>
      </form>
    </Modal>
  )
}

/** Target impian baru atau ubah (nama, target dana, tenggat). */
export function GoalModal({ initial, onSave, onDelete, onClose }: { initial?: Goal; onSave: (title: string, target: number, date: number | null) => void; onDelete?: () => void; onClose: () => void }) {
  const existing = initial?.targetDateMillis && initial.targetDateMillis > 0 ? initial.targetDateMillis : null
  const [title, setTitle] = useState(initial?.title ?? '')
  const [target, setTarget] = useState(initial ? moneyText(initial.targetAmount) : '')
  // 0 = tanpa tenggat, -1 = tetap tenggat lama, selain itu jumlah bulan dari hari ini
  const [months, setMonths] = useState(existing ? -1 : 0)
  const [tried, setTried] = useState(false)
  const n = parseAmount(target)
  const bad = !title.trim() || n <= 0
  const save = () => {
    setTried(true)
    if (!bad) onSave(title.trim(), n, months === 0 ? null : months === -1 ? existing : goalDeadlineIn(months, Date.now()))
  }
  const opts: { v: number; label: string }[] = [{ v: 0, label: tr('Tanpa tenggat') }, ...(existing ? [{ v: -1, label: dateLabel(existing) }] : []), ...[3, 6, 12, 24].map((m) => ({ v: m, label: m % 12 === 0 ? tr('{n} tahun', { n: m / 12 }) : tr('{n} bulan', { n: m }) }))]
  return (
    <Modal title={initial ? tr('Ubah target impian') : tr('Target impian baru')} onClose={onClose} small>
      <form onSubmit={(e) => { e.preventDefault(); save() }}>
        <div className="field"><label htmlFor="cg-title">{tr('Nama target')}</label>
          <input id="cg-title" autoFocus maxLength={80} aria-invalid={tried && !title.trim() || undefined} placeholder={tr('Contoh: DP rumah')} value={title} onChange={(e) => setTitle(e.target.value)} /></div>
        <MoneyField id="cg-target" label={tr('Target dana')} value={target} onChange={setTarget} invalid={tried && n <= 0} />
        <div className="field"><span className="label" id="cg-due">{tr('Tenggat (opsional)')}</span>
          <div className="chiprow" role="group" aria-labelledby="cg-due">
            {opts.map((o) => <button type="button" key={o.v} className={'fchip' + (months === o.v ? ' on' : '')} aria-pressed={months === o.v} onClick={() => setMonths(o.v)}>{o.label}</button>)}
          </div>
        </div>
        {tried && bad && <div className="err" role="alert">{tr('Isi nama dan target dana.')}</div>}
        <div className="mfoot">
          {onDelete && <button type="button" className="btn danger" onClick={onDelete}>{tr('Hapus target')}</button>}
          <button type="button" className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
          <button type="submit" className="btn primary" id="btn-save-goal">{initial ? tr('Simpan perubahan') : tr('Simpan')}</button>
        </div>
      </form>
    </Modal>
  )
}

export function DepositModal({ goal, onDeposit, onClose }: { goal: Goal; onDeposit: (n: number) => void; onClose: () => void }) {
  const [amount, setAmount] = useState('')
  const n = parseAmount(amount)
  return (
    <Modal title={tr('Setor ke {n}', { n: goal.title })} sub={tr('Terkumpul {a} dari {b}', { a: rp(goal.currentAmount), b: rp(goal.targetAmount) })} onClose={onClose} small>
      <form onSubmit={(e) => { e.preventDefault(); if (n > 0) onDeposit(n) }}>
        <MoneyField id="cg-dep" label={tr('Jumlah setoran')} value={amount} onChange={setAmount} autoFocus />
        <div className="mfoot">
          <button type="button" className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
          <button type="submit" className="btn primary" disabled={n <= 0} id="btn-save-deposit">{tr('Setor')}</button>
        </div>
      </form>
    </Modal>
  )
}

/** Kelola kantong: tambah, ubah nama/ikon, hapus (tombol terlihat, bukan geser). */
export function WalletModal({ wallets, actions, notify, onClose }: { wallets: Wallet[]; actions: CoupleActions; notify: (m: string, t?: 'ok' | 'err' | 'info') => void; onClose: () => void }) {
  // null = tertutup; id kosong = kantong baru
  const [edit, setEdit] = useState<Wallet | null>(null)
  const [del, setDel] = useState<Wallet | null>(null)
  // Dialog hapus menggantikan pengelola (bukan ditumpuk) agar Esc hanya menutup satu lapis
  if (del) return (
    <Confirm title={tr('Hapus kantong "{n}"?', { n: tr(del.name) })} onClose={() => setDel(null)} onConfirm={async () => { const w = del; setDel(null); await actions.deleteWallet(w.id) }} confirmId="btn-confirm-delete-wallet">
      {tr('Transaksi lama tetap tercatat dengan nama kantong ini.')}
    </Confirm>
  )
  return (
    <Modal title={tr('Kantong bersama')} sub={tr('Atur jenis kantong untuk mencatat uang berdua. Ubah nama atau ikon, atau hapus yang tidak dipakai.')} onClose={onClose}>
      {edit && <WalletEditor key={edit.id} wallet={edit} others={wallets} onCancel={() => setEdit(null)} onSave={async (name, icon, note) => { if (await actions.saveWallet(edit.id || null, name, icon, note)) setEdit(null) }} />}
      <ul className="cwallets">
        {wallets.map((w) => (
          <li key={w.id} data-testid={'wallet-' + w.id}>
            <span className="cw-ic"><EmojiIcon emoji={w.icon || '👛'} size={20} color="var(--sky)" /></span>
            <span className="cw-txt"><b>{tr(w.name)}</b>{w.note && <small className="dimtext">{w.note}</small>}</span>
            <button type="button" className="iconbtn sm" title={tr('Ubah')} aria-label={tr('Ubah') + ' ' + tr(w.name)} onClick={() => setEdit(w)}><Icon name="edit" size={17} /></button>
            <button type="button" className="iconbtn sm" title={tr('Hapus')} aria-label={tr('Hapus') + ' ' + tr(w.name)} onClick={() => (wallets.length <= 1 ? notify(tr('Minimal harus ada satu kantong'), 'err') : setDel(w))}><Icon name="trash" size={17} /></button>
          </li>
        ))}
      </ul>
      {!edit && <div className="mfoot"><button type="button" className="btn primary" id="btn-new-wallet" onClick={() => setEdit({ id: '', name: '', icon: '', order: 0 })}><Icon name="add" />{tr('Kantong baru')}</button></div>}
    </Modal>
  )
}

function WalletEditor({ wallet, others, onSave, onCancel }: { wallet: Wallet; others: Wallet[]; onSave: (name: string, icon: string, note: string) => void; onCancel: () => void }) {
  const isNew = !wallet.id
  const [name, setName] = useState(wallet.name)
  const [icon, setIcon] = useState(wallet.icon)
  const [note, setNote] = useState(wallet.note ?? '')
  const problem = name.trim() ? walletNameProblem(name, others, wallet.id || null) : null
  return (
    <form className="card cweditor" onSubmit={(e) => { e.preventDefault(); if (name.trim() && !problem) onSave(normalizeWalletName(name), icon, note) }}>
      <h3>{isNew ? tr('Kantong baru') : tr('Ubah kantong')}</h3>
      <div className="field"><label htmlFor="cw-name">{tr('Nama kantong')}</label>
        <input id="cw-name" autoFocus maxLength={40} aria-invalid={!!problem || undefined} aria-describedby={problem ? 'cw-err' : undefined} placeholder={tr('Contoh: Dana Liburan')} value={name} onChange={(e) => setName(e.target.value)} />
        {problem && <div className="hint neg" id="cw-err" role="alert">{tr(problem)}</div>}
      </div>
      <div className="field"><span className="label">{tr('Ikon')}</span><IconPicker value={icon} onChange={setIcon} color="var(--sky)" fallback="👛" /></div>
      <div className="field"><label htmlFor="cw-note">{tr('Keterangan (opsional)')}</label>
        <textarea id="cw-note" rows={2} maxLength={120} placeholder={tr('Contoh: untuk belanja dapur & tagihan rumah')} value={note} onChange={(e) => setNote(e.target.value)} />
      </div>
      <div className="mfoot">
        <button type="button" className="btn ghost" onClick={onCancel}>{tr('Batal')}</button>
        <button type="submit" className="btn primary" disabled={!name.trim() || !!problem} id="btn-save-wallet">{tr('Simpan')}</button>
      </div>
    </form>
  )
}

const remindLabel = (m: number | null) => (m === null ? tr('Tanpa pengingat') : m === 0 ? tr('Tepat waktu') : m === 15 ? tr('15 menit sebelum') : m === 60 ? tr('1 jam sebelum') : m === 1440 ? tr('1 hari sebelum') : tr('{n} menit sebelum', { n: m }))
/** "2026-12-06T09:30" untuk <input type="datetime-local"> (zona waktu lokal). */
const toLocalInput = (ms: number) => { const d = new Date(ms - new Date(ms).getTimezoneOffset() * 60000); return d.toISOString().slice(0, 16) }

export function TaskModal({ initial, space, uid, onSave, onDelete, onClose }: { initial?: Task; space: CoupleSpace; uid: string; onSave: (i: TaskInput) => void; onDelete?: () => void; onClose: () => void }) {
  const [title, setTitle] = useState(initial?.title ?? '')
  const [notes, setNotes] = useState(initial?.notes ?? '')
  const [who, setWho] = useState(initial?.assigneeUid ?? '')
  const [due, setDue] = useState(initial?.dueAt != null ? toLocalInput(initial.dueAt) : '')
  const [remind, setRemind] = useState<number | null>(initial?.remindBeforeMin ?? null)
  const [tried, setTried] = useState(false)
  const dueMs = due ? new Date(due).getTime() : null
  const save = () => {
    setTried(true)
    if (title.trim()) onSave({ title: title.trim(), notes, assigneeUid: who, dueAt: dueMs !== null && Number.isFinite(dueMs) ? dueMs : null, remindBeforeMin: dueMs !== null ? remind : null })
  }
  const people = [space.partner1Uid, space.partner2Uid].filter((u): u is string => !!u)
  const nameOf = (u: string) => ((u === space.partner1Uid ? space.partner1Name : space.partner2Name) || tr('Pasangan')) + (u === uid ? ' ' + tr('(saya)') : '')
  return (
    <Modal title={initial ? tr('Ubah tugas') : tr('Tugas baru')} onClose={onClose} small>
      <form onSubmit={(e) => { e.preventDefault(); save() }}>
        <div className="field"><label htmlFor="ct-title">{tr('Tugas')}</label>
          <input id="ct-title" autoFocus maxLength={200} aria-invalid={tried && !title.trim() || undefined} placeholder={tr('Contoh: bayar listrik')} value={title} onChange={(e) => setTitle(e.target.value)} /></div>
        <div className="field"><label htmlFor="ct-notes">{tr('Catatan (opsional)')}</label>
          <textarea id="ct-notes" rows={2} maxLength={1000} value={notes} onChange={(e) => setNotes(e.target.value)} /></div>
        <div className="field"><span className="label" id="ct-who">{tr('Siapa yang mengerjakan')}</span>
          <div className="chiprow" role="group" aria-labelledby="ct-who">
            <button type="button" className={'fchip' + (who === '' ? ' on' : '')} aria-pressed={who === ''} onClick={() => setWho('')}>{tr('Berdua')}</button>
            {people.map((u) => <button type="button" key={u} className={'fchip' + (who === u ? ' on' : '')} aria-pressed={who === u} onClick={() => setWho(u)}>{nameOf(u)}</button>)}
          </div></div>
        <div className="field"><label htmlFor="ct-due">{tr('Jatuh tempo (opsional)')}</label>
          <input id="ct-due" type="datetime-local" value={due} onChange={(e) => { setDue(e.target.value); if (!e.target.value) setRemind(null) }} /></div>
        {due && <div className="field"><span className="label" id="ct-rem">{tr('Pengingat')}</span>
          <div className="chiprow" role="group" aria-labelledby="ct-rem">
            {REMIND_OPTIONS.map((m) => <button type="button" key={String(m)} className={'fchip' + (remind === m ? ' on' : '')} aria-pressed={remind === m} onClick={() => setRemind(m)}>{remindLabel(m)}</button>)}
          </div></div>}
        {tried && !title.trim() && <div className="err" role="alert">{tr('Isi nama tugas.')}</div>}
        <div className="mfoot">
          {onDelete && <button type="button" className="btn danger" onClick={onDelete}>{tr('Hapus tugas')}</button>}
          <button type="button" className="btn ghost" onClick={onClose}>{tr('Batal')}</button>
          <button type="submit" className="btn primary" id="btn-save-task">{initial ? tr('Simpan perubahan') : tr('Simpan')}</button>
        </div>
      </form>
    </Modal>
  )
}
