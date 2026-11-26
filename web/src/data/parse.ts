/** Dokumen (user_docs.data) → model. Default nilai sama dengan fromDoc() di CloudSync.kt. */
import type { Account, Category, Debt, DebtEntry, Pocket, SpendLimit, Subcategory, Tx, Contact, PaymentReminder, Plan, Holding, HoldingKind } from '../types'
import { normQty, normSymbol } from './holdings.ts'

type D = Record<string, unknown>
const num = (d: D, k: string, def = 0) => (typeof d[k] === 'number' && Number.isFinite(d[k]) ? Math.trunc(d[k] as number) : def)
const numOrNull = (d: D, k: string) => (typeof d[k] === 'number' && Number.isFinite(d[k]) ? Math.trunc(d[k] as number) : null)
const str = (d: D, k: string, def: string) => (typeof d[k] === 'string' ? (d[k] as string) : def)
const strOrNull = (d: D, k: string) => (typeof d[k] === 'string' ? (d[k] as string) : null)
const bool = (d: D, k: string, def = false) => (typeof d[k] === 'boolean' ? (d[k] as boolean) : def)
const longId = (id: string) => (/^-?\d+$/.test(id) ? Number(id) : null)

export const parseAccount = (id: string, d: D): Account | null => {
  const key = longId(id)
  return key == null ? null : { id: key, name: str(d, 'name', 'Rekening'), initialBalance: num(d, 'initialBalance'), isArchived: bool(d, 'isArchived'), type: str(d, 'type', 'BANK'), icon: str(d, 'icon', '') }
}

export const parseCategory = (id: string, d: D): Category => ({
  id, name: str(d, 'name', id), color: num(d, 'color', 0xff94a3b8), isIncome: bool(d, 'isIncome'),
  isArchived: bool(d, 'isArchived'), sortOrder: num(d, 'sortOrder'), icon: str(d, 'icon', ''),
})

export const parseSubcategory = (id: string, d: D): Subcategory => ({
  id, parentCategoryId: str(d, 'parentCategoryId', 'other'), name: str(d, 'name', id), isArchived: bool(d, 'isArchived'), sortOrder: num(d, 'sortOrder'),
  icon: str(d, 'icon', ''),
})

export const parsePocket = (id: string, d: D): Pocket | null => {
  const key = longId(id)
  return key == null ? null : { id: key, name: str(d, 'name', 'Kantong'), goal: num(d, 'goal'), color: num(d, 'color', 0xff2e9bea), icon: str(d, 'icon', '') }
}

export const parseTx = (id: string, d: D): Tx | null => {
  const key = longId(id)
  if (key == null) return null
  return {
    id: key,
    accountId: num(d, 'accountId'),
    categoryId: str(d, 'categoryId', 'other'),
    amount: num(d, 'amount'),
    type: str(d, 'type', 'OUT').toUpperCase() === 'IN' ? 'IN' : 'OUT',
    note: str(d, 'note', ''),
    date: num(d, 'date', Date.now()),
    pocketId: numOrNull(d, 'pocketId'),
    isTransfer: bool(d, 'isTransfer'),
    transferId: strOrNull(d, 'transferId'),
    isRecurring: bool(d, 'isRecurring'),
    recurringFrequency: strOrNull(d, 'recurringFrequency'),
    nextRecurringDate: numOrNull(d, 'nextRecurringDate'),
    isUnlimitedRecurring: bool(d, 'isUnlimitedRecurring', true),
  }
}

export const parseLimit = (id: string, d: D): SpendLimit | null => {
  const key = longId(id)
  return key == null ? null : { id: key, categoryId: strOrNull(d, 'categoryId'), monthlyLimit: num(d, 'monthlyLimit'), periodMonth: str(d, 'periodMonth', '') }
}

export const parseDebt = (id: string, d: D): Debt | null => {
  const key = longId(id)
  if (key == null) return null
  return {
    id: key,
    type: str(d, 'type', 'DEBT').toUpperCase() === 'LEND' ? 'LEND' : 'DEBT',
    personName: str(d, 'personName', 'Tanpa nama'),
    amount: num(d, 'amount'),
    accountId: numOrNull(d, 'accountId'),
    date: num(d, 'date', Date.now()),
    dueDate: numOrNull(d, 'dueDate'),
    note: str(d, 'note', ''),
    isSettled: bool(d, 'isSettled'),
    settledAt: numOrNull(d, 'settledAt'),
    recordToBalance: bool(d, 'recordToBalance'),
    linkedTxId: numOrNull(d, 'linkedTxId'),
    settleTxId: numOrNull(d, 'settleTxId'),
  }
}

export const parseDebtEntry = (id: string, d: D): DebtEntry | null => {
  const key = longId(id)
  if (key == null) return null
  return {
    id: key,
    debtId: num(d, 'debtId'),
    kind: str(d, 'kind', 'PAY').toUpperCase() === 'ADD' ? 'ADD' : 'PAY',
    amount: num(d, 'amount'),
    accountId: numOrNull(d, 'accountId'),
    date: num(d, 'date', Date.now()),
    note: str(d, 'note', ''),
    txId: numOrNull(d, 'txId'),
  }
}

export const parseContact = (id: string, d: D): Contact | null => {
  const key = longId(id)
  if (key == null) return null
  return { id: key, name: str(d, 'name', 'Tanpa nama'), note: str(d, 'note', '') }
}
export const parseReminder = (id: string, d: D): PaymentReminder | null => {
  const key = longId(id)
  if (key == null) return null
  return {
    id: key, title: str(d, 'title', 'Pengingat'), amount: num(d, 'amount'), categoryId: str(d, 'categoryId', 'bill'),
    frequency: str(d, 'frequency', 'MONTHLY').toUpperCase(), dayOfWeek: num(d, 'dayOfWeek', 1), dayOfMonth: num(d, 'dayOfMonth', 1),
    timeHour: num(d, 'timeHour', 9), timeMinute: num(d, 'timeMinute'), isEnabled: bool(d, 'isEnabled', true), notes: str(d, 'notes', ''),
  }
}
export const parsePlan = (id: string, d: D): Plan | null => {
  const key = longId(id)
  if (key == null) return null
  return { id: key, title: str(d, 'title', 'Rencana'), date: num(d, 'date', Date.now()), amount: num(d, 'amount'), note: str(d, 'note', ''), done: bool(d, 'done') }
}
export const parseHolding = (id: string, d: D): Holding | null => {
  const key = longId(id)
  const kind = str(d, 'kind', '') as HoldingKind
  const symbol = normSymbol(str(d, 'symbol', ''))
  const qty = normQty(str(d, 'qty', ''))
  if (key == null || !['CRYPTO', 'ETF', 'STOCK', 'GOLD'].includes(kind) || !symbol || !qty) return null
  return { id: key, kind, symbol, name: str(d, 'name', ''), qty, avgCost: Math.max(0, num(d, 'avgCost')), note: str(d, 'note', '') }
}
// qty dikirim sebagai string desimal (presisi aman, sesuai validator 0008); field opsional hanya bila diisi
export const holdingDoc = (h: Holding) => ({ id: h.id, kind: h.kind, symbol: h.symbol, qty: h.qty, ...(h.name ? { name: h.name } : {}), ...(h.avgCost > 0 ? { avgCost: h.avgCost } : {}), ...(h.note ? { note: h.note } : {}) })
export const planDoc = (p: Plan) => ({ id: p.id, title: p.title, date: p.date, done: p.done, ...(p.amount ? { amount: p.amount } : {}), ...(p.note ? { note: p.note } : {}) })
export const contactDoc = (c: Contact) => ({ id: c.id, name: c.name, ...(c.note ? { note: c.note } : {}) })

/** Model → isi dokumen (semua field ditulis, seperti toMap() di CloudSync.kt). */
export const txDoc = (t: Tx) => ({
  id: t.id, accountId: t.accountId, categoryId: t.categoryId, amount: t.amount, type: t.type, note: t.note, date: t.date,
  pocketId: t.pocketId, isTransfer: t.isTransfer, transferId: t.transferId, isRecurring: t.isRecurring,
  recurringFrequency: t.recurringFrequency, nextRecurringDate: t.nextRecurringDate, isUnlimitedRecurring: t.isUnlimitedRecurring,
})
export const accountDoc = (a: Account) => ({ id: a.id, name: a.name, initialBalance: a.initialBalance, isArchived: a.isArchived, type: a.type, ...(a.icon ? { icon: a.icon } : {}) })
export const pocketDoc = (p: Pocket) => ({ id: p.id, name: p.name, goal: p.goal, color: p.color, ...(p.icon ? { icon: p.icon } : {}) })
export const limitDoc = (l: SpendLimit) => ({ id: l.id, categoryId: l.categoryId, monthlyLimit: l.monthlyLimit, periodMonth: l.periodMonth })
// "icon" hanya dikirim bila diisi (sama dengan CloudSync.kt): kompatibel dengan data lama
export const subcategoryDoc = (s: Subcategory) => ({ id: s.id, parentCategoryId: s.parentCategoryId, name: s.name, isArchived: s.isArchived, sortOrder: s.sortOrder, ...(s.icon ? { icon: s.icon } : {}) })
export const debtDoc = (x: Debt) => ({
  id: x.id, type: x.type, personName: x.personName, amount: x.amount, accountId: x.accountId, date: x.date, dueDate: x.dueDate, note: x.note,
  isSettled: x.isSettled, settledAt: x.settledAt, recordToBalance: x.recordToBalance, linkedTxId: x.linkedTxId, settleTxId: x.settleTxId,
})
export const debtEntryDoc = (e: DebtEntry) => ({
  id: e.id, debtId: e.debtId, kind: e.kind, amount: e.amount, accountId: e.accountId, date: e.date, note: e.note, txId: e.txId,
})
