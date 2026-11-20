/**
 * Model data — nama field SAMA PERSIS dengan entity Room di aplikasi Android
 * (lihat CloudSync.kt). Supabase: user_docs (user_id, coll, doc_id, data).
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
  /** Ikon pilihan pengguna (emoji); kosong = ikon kategori induk. */
  icon: string
}

export type DebtType = 'DEBT' | 'LEND'

/**
 * Utang & Piutang — sama dengan DebtEntity di Data.kt (koleksi "debts").
 * DEBT = saya berutang (uang masuk), LEND = saya meminjamkan (uang keluar).
 * Bila recordToBalance & accountId diisi, perpindahan uang dicatat sebagai transaksi
 * isTransfer = true (linkedTxId), dan saat lunas dibuat transaksi kebalikannya (settleTxId).
 */
export interface Debt {
  id: number
  type: DebtType
  personName: string
  amount: number
  accountId: number | null
  date: number // epoch millis (tanggal + jam)
  dueDate: number | null
  note: string
  isSettled: boolean
  settledAt: number | null
  recordToBalance: boolean
  linkedTxId: number | null
  settleTxId: number | null
}

export type DebtEntryKind = 'PAY' | 'ADD'

/**
 * Riwayat utang/piutang — sama dengan DebtEntryEntity di Data.kt (koleksi "debt_entries").
 * PAY = pembayaran sebagian (nominal bebas), ADD = penambahan pokok.
 * Total = amount + Σ ADD; sudah dibayar = Σ PAY; sisa = total − dibayar (0 bila lunas).
 * Bila txId terisi, entri ini juga tercatat ke saldo rekening (transaksi isTransfer = true).
 */
export interface DebtEntry {
  id: number
  debtId: number
  kind: DebtEntryKind
  amount: number
  accountId: number | null
  date: number // epoch millis (tanggal + jam)
  note: string
  txId: number | null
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
  categoryId: string | null // null = batas bulanan keseluruhan; "sub_…" = subkategori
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
  debts: Debt[]
  debtEntries: DebtEntry[]
  contacts: Contact[]
  /** Pengingat tagihan dari HP (dibaca saja di web, untuk Planner). */
  reminders: PaymentReminder[]
  /** Rencana bertanggal buatan pengguna (Planner, web). */
  plans: Plan[]
  walletName: string
}

/** Rencana di Planner: judul + tanggal, nominal & catatan opsional, bisa dicentang selesai. */
export interface Plan { id: number; title: string; date: number; amount: number; note: string; done: boolean }

/** Pengingat tagihan (PaymentReminderEntity di Android). frequency: DAILY | WEEKLY | MONTHLY | YEARLY. */
export interface PaymentReminder {
  id: number
  title: string
  amount: number
  categoryId: string
  frequency: string
  dayOfWeek: number // 1 = Senin … 7 = Minggu
  dayOfMonth: number
  timeHour: number
  timeMinute: number
  isEnabled: boolean
  notes: string
}

/** Nama orang untuk Utang & Piutang (dipilih cepat saat mencatat). Sama dengan ContactEntity di Android. */
export interface Contact {
  id: number
  name: string
  note: string
}

export type CollectionName = 'accounts' | 'categories' | 'subcategories' | 'pockets' | 'transactions' | 'spend_limits' | 'debts' | 'debt_entries' | 'contacts' | 'payment_reminders' | 'plans'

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

/** Subkategori bawaan — sama dengan DEFAULT_SUBCATEGORIES di Data.kt. */
export const DEFAULT_SUBCATEGORIES: Subcategory[] = ([
  ['sub_food_1', 'food', 'Restoran & Cafe', '🍜'], ['sub_food_2', 'food', 'Bahan Makanan / Pasar', '🛒'], ['sub_food_3', 'food', 'Jajanan & Kopi', '☕'], ['sub_food_4', 'food', 'Delivery Online', '🛵'],
  ['sub_trans_1', 'trans', 'Bensin / BBM', '⛽'], ['sub_trans_2', 'trans', 'Ojek & Taksi Online', '🚕'], ['sub_trans_3', 'trans', 'Parkir & Tol', '🅿️'], ['sub_trans_4', 'trans', 'Servis Kendaraan', '🛠️'],
  ['sub_shop_1', 'shop', 'Pakaian & Fashion', '👗'], ['sub_shop_2', 'shop', 'Elektronik & Gadget', '📱'], ['sub_shop_3', 'shop', 'Kebutuhan Rumah', '🛋️'], ['sub_shop_4', 'shop', 'Skincare & Perawatan', '🧴'],
  ['sub_bill_1', 'bill', 'Listrik & Air (PLN/PDAM)', '💡'], ['sub_bill_2', 'bill', 'Internet & Pulsa', '🌐'], ['sub_bill_3', 'bill', 'Sewa Rumah / Kos', '🏠'], ['sub_bill_4', 'bill', 'Pajak & Asuransi', '🛡️'],
  ['sub_fun_1', 'fun', 'Bioskop & Nonton', '🎬'], ['sub_fun_2', 'fun', 'Game & Hobi', '🎮'], ['sub_fun_3', 'fun', 'Liburan & Wisata', '🏖️'], ['sub_fun_4', 'fun', 'Langganan Streaming', '📺'],
  ['sub_health_1', 'health', 'Obat & Apotek', '💊'], ['sub_health_2', 'health', 'Dokter & Klinik', '🩺'], ['sub_health_3', 'health', 'Gym & Olahraga', '🏋️'],
  ['sub_sal_1', 'sal', 'Gaji Pokok', '💵'], ['sub_sal_2', 'sal', 'Tunjangan', '💼'], ['sub_sal_3', 'sal', 'Bonus / THR', '🎁'], ['sub_sal_4', 'sal', 'Freelance / Sampingan', '💻'],
  ['sub_bonus_1', 'bonus', 'Bonus Prestasi', '🏆'], ['sub_bonus_2', 'bonus', 'Dividen & Hadiah', '📈'],
] as const).map(([id, parentCategoryId, name, icon]) => {
  const siblings = id.split('_')
  return { id, parentCategoryId, name, icon, isArchived: false, sortOrder: Number(siblings[siblings.length - 1]) - 1 }
})
