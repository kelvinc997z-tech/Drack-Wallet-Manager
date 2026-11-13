import { tr } from './i18n'
/**
 * Aturan pembukuan — port dari Ledger.kt agar angka di web SAMA dengan di HP.
 *  - Saldo rekening = saldo awal + Σ IN − Σ OUT (semua transaksi rekening itu).
 *  - Saldo kantong  = Σ OUT berpocketId − Σ IN berpocketId.
 *  - Pemasukan/pengeluaran bulan = IN/OUT yang BUKAN transfer.
 */
import type { Account, Category, Debt, DebtEntry, DebtEntryKind, Pocket, SpendLimit, Subcategory, Tx, WalletData } from './types'
import { DEFAULT_CATEGORIES, TRANSFER_CATEGORY } from './types'

export const MAX_AMOUNT = 100_000_000_000_000

export const accountBalance = (a: Account, txs: Tx[]) =>
  a.initialBalance + txs.reduce((s, t) => (t.accountId === a.id ? s + (t.type === 'IN' ? t.amount : -t.amount) : s), 0)

export const pocketBalance = (pocketId: number, txs: Tx[]) =>
  txs.reduce((s, t) => (t.pocketId === pocketId ? s + (t.type === 'OUT' ? t.amount : -t.amount) : s), 0)

export const monthRange = (y: number, m: number) => [new Date(y, m, 1).getTime(), new Date(y, m + 1, 1).getTime()] as const

export const inRange = (txs: Tx[], from: number, to: number) => txs.filter((t) => t.date >= from && t.date < to)

export const income = (txs: Tx[]) => txs.reduce((s, t) => (t.type === 'IN' && !t.isTransfer ? s + t.amount : s), 0)
export const expense = (txs: Tx[]) => txs.reduce((s, t) => (t.type === 'OUT' && !t.isTransfer ? s + t.amount : s), 0)

/** Semua transaksi yang ikut terhapus (dua sisi transfer antar rekening). */
export const deletionGroup = (all: Tx[], t: Tx) => (t.transferId ? all.filter((x) => x.transferId === t.transferId) : [t])

export const newTransferId = () => 'tf_' + crypto.randomUUID().replace(/-/g, '').slice(0, 8)

/** ID numerik baru untuk dokumen (aman sebagai Long di Room, unik antar perangkat). */
export const newNumericId = () => Date.now() * 1000 + Math.floor(Math.random() * 1000)

/** Kategori lengkap: dari database bila ada, jika belum tersinkron pakai kategori bawaan. */
export const allCategories = (d: WalletData): Category[] =>
  (d.categories.length ? [...d.categories] : DEFAULT_CATEGORIES).sort((a, b) => a.sortOrder - b.sortOrder)

export const makeCategoryOf = (cats: Category[]) => {
  const map = new Map(cats.map((c) => [c.id, c]))
  const defs = new Map(DEFAULT_CATEGORIES.map((c) => [c.id, c]))
  return (id: string): Category => map.get(id) ?? defs.get(id) ?? TRANSFER_CATEGORY
}

export interface Wealth {
  total: number
  accounts: number
  pockets: number
  balances: Map<number, number>
  pocketBalances: Map<number, number>
}

export const wealth = (accounts: Account[], pockets: Pocket[], txs: Tx[]): Wealth => {
  const balances = new Map<number, number>()
  let accTotal = 0
  for (const a of accounts) {
    const b = accountBalance(a, txs)
    balances.set(a.id, b)
    accTotal += b
  }
  const pocketBalances = new Map<number, number>()
  let pTotal = 0
  for (const p of pockets) {
    const b = pocketBalance(p.id, txs)
    pocketBalances.set(p.id, b)
    pTotal += b
  }
  return { total: accTotal + pTotal, accounts: accTotal, pockets: pTotal, balances, pocketBalances }
}

export interface Slice { id: string; name: string; color: number; icon: string; amount: number; count: number }

/** Pengeluaran per kategori (tanpa transfer), urut terbesar. */
export const expenseByCategory = (txs: Tx[], categoryOf: (id: string) => Category): Slice[] => {
  const m = new Map<string, Slice>()
  for (const t of txs) {
    if (t.type !== 'OUT' || t.isTransfer) continue
    const c = categoryOf(t.categoryId)
    const s = m.get(c.id) ?? { id: c.id, name: c.name, color: c.color, icon: c.icon, amount: 0, count: 0 }
    s.amount += t.amount
    s.count++
    m.set(c.id, s)
  }
  return [...m.values()].sort((a, b) => b.amount - a.amount)
}

export const globalLimit = (limits: SpendLimit[]) => limits.find((l) => l.categoryId == null && l.monthlyLimit > 0) ?? null
export const categoryLimit = (limits: SpendLimit[], catId: string) =>
  limits.find((l) => l.categoryId === catId && l.monthlyLimit > 0) ?? null

/** Pengeluaran harian N hari terakhir (hari ini termasuk). */
export const dailyExpense = (txs: Tx[], days: number) => {
  const today = new Date()
  const start = new Date(today.getFullYear(), today.getMonth(), today.getDate() - (days - 1)).getTime()
  const out = Array.from({ length: days }, (_, i) => {
    const d = new Date(today.getFullYear(), today.getMonth(), today.getDate() - (days - 1) + i)
    return { date: d.getTime(), amount: 0 }
  })
  for (const t of txs) {
    if (t.type !== 'OUT' || t.isTransfer || t.date < start) continue
    const d = new Date(t.date)
    const idx = Math.round((new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime() - start) / 86400000)
    if (idx >= 0 && idx < days) out[idx].amount += t.amount
  }
  return out
}

export type Check = { ok: true } | { ok: false; message: string }
const ok: Check = { ok: true }
const err = (message: string): Check => ({ ok: false, message })

export const checkAmount = (amount: number): Check =>
  !Number.isFinite(amount) || amount <= 0 || amount > MAX_AMOUNT ? err('Nominal tidak valid') : ok
export const checkName = (label: string, name: string, others: string[]): Check => {
  const n = name.trim()
  if (!n) return err(`${label} wajib diisi`)
  if (others.some((o) => o.toLowerCase() === n.toLowerCase())) return err(`${label} sudah dipakai`)
  return ok
}

// ---------------- Subkategori ----------------
// Subkategori transaksi disimpan sebagai awalan catatan "[Nama Sub] sisa catatan" (sama dengan aplikasi HP).

export const isSubId = (id: string | null | undefined) => !!id && id.startsWith('sub_')
export const subTag = (s: Pick<Subcategory, 'name'>) => `[${s.name}]`

/** ID subkategori baru: sub_<induk (maks. 40)>_<acak 8> — sama dengan MainViewModel.addSubcategory. */
export const newSubcategoryId = (parentId: string) => `sub_${parentId.slice(0, 40)}_${crypto.randomUUID().replace(/-/g, '').slice(0, 8)}`

/** Ikon subkategori: pilihan pengguna, atau ikon kategori induk (displayIcon di Data.kt). */
export const subIcon = (s: Subcategory, categoryOf: (id: string) => Category) => s.icon?.trim() || categoryOf(s.parentCategoryId).icon

/** Subkategori yang ditandai di catatan transaksi (hanya dari kategori transaksi tsb.) + catatan tanpa penanda. */
export const splitSubNote = (t: Pick<Tx, 'categoryId' | 'note'>, subs: Subcategory[]): { sub: Subcategory | null; rest: string } => {
  const own = subs.filter((s) => s.parentCategoryId === t.categoryId && t.note.includes(subTag(s)))
  // Nama terpanjang dulu agar "[Kopi Susu]" tidak tertukar dengan "[Kopi]"
  const sub = own.sort((a, b) => b.name.length - a.name.length)[0] ?? null
  if (!sub) return { sub: null, rest: t.note }
  return { sub, rest: t.note.replace(subTag(sub), '').replace(/\s{2,}/g, ' ').trim() }
}

/** Catatan akhir dengan penanda subkategori di depan (ManualAddTxScreen.kt). */
export const joinSubNote = (sub: Subcategory | null | undefined, rest: string) => {
  const clean = rest.trim()
  if (!sub) return clean
  return clean ? `${subTag(sub)} ${clean}` : subTag(sub)
}

/** Pengeluaran subkategori: OUT non-transfer kategori induk yang catatannya memuat "[Nama Sub]". */
export const subExpense = (txs: Tx[], sub: Subcategory) => {
  const tag = subTag(sub)
  return txs.reduce((s, t) => (t.type === 'OUT' && !t.isTransfer && t.categoryId === sub.parentCategoryId && t.note.includes(tag) ? s + t.amount : s), 0)
}

/** Batas per kategori / subkategori (bukan batas keseluruhan). */
export const scopedLimits = (limits: SpendLimit[]) => limits.filter((l) => l.categoryId != null && l.monthlyLimit > 0)

// ---------------- Utang & Piutang ----------------
export const debtLabel = (d: Pick<Debt, 'type'>) => (d.type === 'LEND' ? tr('Piutang') : tr('Utang'))
/** Catatan transaksi saldo utang/piutang — sama dengan debtTxNote() di MainViewModel.kt. */
export const debtTxNote = (d: Pick<Debt, 'type' | 'personName' | 'note'>, settle: boolean) => {
  const label = d.type === 'DEBT' ? (settle ? '[Bayar Utang]' : '[Utang]') : settle ? '[Piutang Lunas]' : '[Piutang]'
  return (label + ' ' + d.personName + (d.note.trim() ? ' · ' + d.note.trim() : '')).slice(0, 1000)
}


// Riwayat cicilan & penambahan (DebtEntry) — sama dengan totalOf/paidOf/remainingOf di Data.kt
type DebtCore = Pick<Debt, 'id' | 'amount' | 'isSettled'>
/** Pokok awal + semua penambahan. */
export const debtTotal = (d: DebtCore, entries: DebtEntry[]) => d.amount + entries.reduce((s, e) => (e.debtId === d.id && e.kind === 'ADD' ? s + e.amount : s), 0)
/** Total yang sudah dibayar (cicilan). */
export const debtPaid = (d: DebtCore, entries: DebtEntry[]) => entries.reduce((s, e) => (e.debtId === d.id && e.kind === 'PAY' ? s + e.amount : s), 0)
/** Sisa menurut riwayat, tanpa melihat status lunas. */
/** Penambahan yang sudah tertutup pembayaran tidak boleh dihapus (total jadi lebih kecil dari yang sudah dibayar). */
export const canDeleteDebtEntry = (d: DebtCore, entry: DebtEntry, entries: DebtEntry[]) => {
  if (entry.kind !== 'ADD') return true
  const rest = entries.filter((e) => e.id !== entry.id)
  return debtPaid(d, rest) <= debtTotal(d, rest)
}

export const debtOutstanding = (d: DebtCore, entries: DebtEntry[]) => Math.max(0, debtTotal(d, entries) - debtPaid(d, entries))
/** Sisa yang belum dibayar (0 bila lunas). */
export const debtRemaining = (d: DebtCore, entries: DebtEntry[]) => (d.isSettled ? 0 : debtOutstanding(d, entries))
/** Riwayat sebuah utang/piutang, terbaru dulu. */
export const entriesOf = (debtId: number, entries: DebtEntry[]) => entries.filter((e) => e.debtId === debtId).sort((a, b) => b.date - a.date || b.id - a.id)

/** Label entri: Bayar/Terima pembayaran/Tambah utang/Tambah piutang. */
export const debtEntryLabel = (type: Debt['type'], kind: DebtEntryKind) =>
  tr(kind === 'PAY' ? (type === 'DEBT' ? 'Bayar utang' : 'Terima pembayaran') : type === 'DEBT' ? 'Tambah utang' : 'Tambah piutang')
/** Arah uang entri pada saldo rekening: bayar utang & tambah piutang = keluar; terima piutang & tambah utang = masuk. */
export const debtEntryIncoming = (type: Debt['type'], kind: DebtEntryKind) => (type === 'DEBT') === (kind === 'ADD')
/** Catatan transaksi saldo untuk entri riwayat. */
export const debtEntryTxNote = (d: Pick<Debt, 'type' | 'personName'>, kind: DebtEntryKind, note: string) => {
  const label = kind === 'PAY' ? (d.type === 'DEBT' ? '[Bayar Utang]' : '[Terima Piutang]') : d.type === 'DEBT' ? '[Tambah Utang]' : '[Tambah Piutang]'
  return (label + ' ' + d.personName + (note.trim() ? ' · ' + note.trim() : '')).slice(0, 1000)
}
/** ID transaksi yang dimiliki Utang & Piutang (pencatatan, pelunasan lama, dan entri riwayat). */
export const debtOwnedTxIds = (d: Pick<WalletData, 'debts' | 'debtEntries'>) => {
  const ids = new Set<number>()
  for (const x of d.debts) { if (x.linkedTxId != null) ids.add(x.linkedTxId); if (x.settleTxId != null) ids.add(x.settleTxId) }
  for (const e of d.debtEntries) if (e.txId != null) ids.add(e.txId)
  return ids
}

export interface LimitTarget { name: string; icon: string; color: number; category: Category; sub: Subcategory | null; missing: boolean }

/** Tampilan target batas: "Kategori" atau "Kategori › Subkategori" beserta ikon. */
export const limitTarget = (catId: string, categoryOf: (id: string) => Category, subs: Subcategory[]): LimitTarget => {
  if (isSubId(catId)) {
    const sub = subs.find((s) => s.id === catId) ?? null
    if (!sub) {
      const cat = categoryOf(catId.split('_')[1] ?? 'other')
      return { name: `${cat.name} › (subkategori terhapus)`, icon: cat.icon, color: cat.color, category: cat, sub: null, missing: true }
    }
    const cat = categoryOf(sub.parentCategoryId)
    return { name: `${cat.name} › ${sub.name}`, icon: subIcon(sub, categoryOf), color: cat.color, category: cat, sub, missing: false }
  }
  const cat = categoryOf(catId)
  return { name: cat.name, icon: cat.icon, color: cat.color, category: cat, sub: null, missing: false }
}

/** Terpakai untuk sebuah batas kategori / subkategori pada daftar transaksi (biasanya satu bulan). */
export const limitSpent = (txs: Tx[], catId: string, subs: Subcategory[]) => {
  if (isSubId(catId)) {
    const sub = subs.find((s) => s.id === catId)
    return sub ? subExpense(txs, sub) : 0
  }
  return txs.reduce((s, t) => (t.type === 'OUT' && !t.isTransfer && t.categoryId === catId ? s + t.amount : s), 0)
}
