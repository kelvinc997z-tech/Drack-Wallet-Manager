/**
 * Model data — nama field SAMA PERSIS dengan entity Room di aplikasi Android
 * (lihat CloudSync.kt). Dokumen Firestore: users/{uid}/<koleksi>/{id}.
 */
export type TxType = 'IN' | 'OUT'

export interface Account {
  id: number
  name: string
  initialBalance: number
  isArchived: boolean
  type: string
  icon?: string
}

export interface Category {
  id: string
  name: string
  color: number // ARGB (mis. 0xFFF87171)
  isIncome: boolean
  isArchived: boolean
  sortOrder: number
  icon: string // emoji, dipetakan ke ikon Material saat ditampilkan
}

export interface Subcategory {
  id: string
  parentCategoryId: string
  name: string
  isArchived: boolean
  sortOrder: number
}

export interface Pocket {
  id: number
  name: string
  goal: number
  color: number
  icon?: string
}

export interface Tx {
  id: number
  accountId: number
  categoryId: string
  amount: number
  type: TxType
  note: string
  date: number // epoch millis
  pocketId: number | null
  isTransfer: boolean
  transferId: string | null
  isRecurring: boolean
  recurringFrequency: string | null
  nextRecurringDate: number | null
  isUnlimitedRecurring: boolean
}

export interface SpendLimit {
  id: number
  categoryId: string | null // null = batas bulanan keseluruhan
  monthlyLimit: number
  periodMonth: string
}

export interface WalletData {
  accounts: Account[]
  categories: Category[]
  subcategories: Subcategory[]
  pockets: Pocket[]
  txs: Tx[]
  limits: SpendLimit[]
  walletName: string
}

export type CollectionName = 'accounts' | 'categories' | 'subcategories' | 'pockets' | 'transactions' | 'spend_limits'

export const ACCOUNT_TYPES: { id: string; title: string; icon: string }[] = [
  { id: 'TUNAI', title: 'Tunai / Kas', icon: '💵' },
  { id: 'BANK', title: 'Bank', icon: '🏦' },
  { id: 'EWALLET', title: 'E-Wallet', icon: '📱' },
  { id: 'TABUNGAN', title: 'Tabungan', icon: '🐖' },
  { id: 'INVESTASI', title: 'Investasi', icon: '📈' },
  { id: 'KARTU_KREDIT', title: 'Kartu Kredit', icon: '💳' },
  { id: 'LAINNYA', title: 'Lainnya', icon: '👛' },
]

export const accountType = (t: string | undefined) =>
  ACCOUNT_TYPES.find((a) => a.id.toLowerCase() === (t ?? '').toLowerCase()) ?? ACCOUNT_TYPES[1]

/** Kategori bawaan — sama dengan DEFAULT_CATEGORIES di Data.kt. */
export const DEFAULT_CATEGORIES: Category[] = [
  { id: 'food', name: 'Makan', color: 0xfff87171, isIncome: false, icon: '🍔' },
  { id: 'trans', name: 'Transport', color: 0xff5aa9f0, isIncome: false, icon: '🚗' },
  { id: 'shop', name: 'Belanja', color: 0xffa78bfa, isIncome: false, icon: '🛍️' },
  { id: 'bill', name: 'Tagihan', color: 0xfffbbf24, isIncome: false, icon: '⚡' },
  { id: 'fun', name: 'Hiburan', color: 0xff2dd4bf, isIncome: false, icon: '🎮' },
  { id: 'health', name: 'Kesehatan', color: 0xff94a3b8, isIncome: false, icon: '💊' },
  { id: 'sal', name: 'Gaji', color: 0xff34d399, isIncome: true, icon: '💰' },
  { id: 'bonus', name: 'Bonus', color: 0xff2dd4bf, isIncome: true, icon: '🎁' },
  { id: 'other', name: 'Lainnya', color: 0xff94a3b8, isIncome: true, icon: '📦' },
].map((c, i) => ({ ...c, isArchived: false, sortOrder: i }))

export const TRANSFER_CATEGORY: Category = {
  id: 'tf', name: 'Transfer', color: 0xff5aa9f0, isIncome: false, isArchived: false, sortOrder: 999, icon: '🔄',
}

export const DEFAULT_WALLET_NAME = 'Dompet DRACK'
