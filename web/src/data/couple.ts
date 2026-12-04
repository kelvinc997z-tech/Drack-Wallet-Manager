// Logika murni Ruang Pasangan (tanpa React/peramban), disalin dari CoupleModels.kt, CoupleRepository.kt
// dan CoupleCollaborationScreen.kt agar web dan HP membaca/menulis dokumen yang sama.

export type Doc = Record<string, unknown>
export interface DocRow { coll: string; doc_id: string; data: Doc }
export type Coll = 'transactions' | 'goals' | 'groceries' | 'cards' | 'health' | 'wallets'

export interface CoupleSpace {
  id: string; inviteCode: string; coupleName: string
  partner1Uid: string; partner1Name: string; partner1Email: string; partner1Role: string
  partner2Uid: string | null; partner2Name: string | null; partner2Email: string | null; partner2Role: string | null
  partner1Income: number; partner2Income: number
}
export interface SharedTx {
  id: string; title: string; amount: number; type: string; category: string; wallet: string
  paidByUid: string; paidByName: string; splitType: string; dateMillis: number; notes: string
  reactions: Record<string, string>; createdAt: number | null
}
export interface Goal { id: string; title: string; targetAmount: number; currentAmount: number; category: string; targetDateMillis: number | null; createdAt: number | null }
export interface Grocery { id: string; item: string; isDone: boolean; addedByName: string; createdAt: number | null; price: number; category: string; subCategory: string; txId: string }
export interface ConvCard { id: string; question: string; category: string; answeredBy: string[] }
export interface Wallet { id: string; name: string; icon: string; order: number; note?: string }
export interface Advice { text: string; p?: number }
export interface Health { score: number; status: string; savingsRatio: number; expensesTotal: number; incomeTotal: number; balance: number; advice: Advice[] }

export const ROLES = ['Suami', 'Istri', 'Pasangan']
export const DEFAULT_COUPLE_NAME = 'Rumah Tangga Kita'
export const EXPENSE_CATEGORIES = ['Makanan & Minuman', 'Kebutuhan Rumah Tangga', 'Tagihan', 'Transportasi', 'Kesehatan', 'Hiburan', 'Lainnya']
/** Subkategori belanja per kategori pengeluaran bersama. */
export const GROCERY_SUBS: Record<string, string[]> = {
  'Makanan & Minuman': ['Sembako', 'Sayur & Buah', 'Daging & Ikan', 'Telur & Susu', 'Bumbu & Minyak', 'Camilan & Minuman'],
  'Kebutuhan Rumah Tangga': ['Kebersihan', 'Perlengkapan Mandi', 'Dapur', 'Peralatan Rumah'],
  'Kesehatan': ['Obat', 'Vitamin'],
}
const GUESS: [RegExp, string, string][] = [
  [/beras|gula|tepung|mie|mi instan|sembako/i, 'Makanan & Minuman', 'Sembako'],
  [/sayur|bayam|wortel|tomat|cabai|cabe|bawang|kentang|buah|apel|jeruk|pisang/i, 'Makanan & Minuman', 'Sayur & Buah'],
  [/ayam|daging|sapi|ikan|udang|sosis|bakso/i, 'Makanan & Minuman', 'Daging & Ikan'],
  [/telur|susu|keju|yogurt/i, 'Makanan & Minuman', 'Telur & Susu'],
  [/minyak|garam|kecap|saus|bumbu|santan/i, 'Makanan & Minuman', 'Bumbu & Minyak'],
  [/snack|camilan|kopi|teh|air mineral|minuman|biskuit/i, 'Makanan & Minuman', 'Camilan & Minuman'],
  [/sabun|detergen|pewangi|pel|pembersih|tisu|tisue|plastik/i, 'Kebutuhan Rumah Tangga', 'Kebersihan'],
  [/sampo|shampoo|pasta gigi|sikat gigi|odol/i, 'Kebutuhan Rumah Tangga', 'Perlengkapan Mandi'],
  [/obat|paracetamol|plester/i, 'Kesehatan', 'Obat'],
  [/vitamin/i, 'Kesehatan', 'Vitamin'],
]
/** Tebakan kategori & subkategori dari nama barang (bisa diubah pengguna). */
export const guessGrocery = (item: string): { category: string; subCategory: string } => {
  for (const [re, category, subCategory] of GUESS) if (re.test(item)) return { category, subCategory }
  return { category: 'Makanan & Minuman', subCategory: '' }
}
export const INCOME_CATEGORIES = ['Gaji', 'Bonus', 'Usaha', 'Lainnya']
export const REACTIONS = ['❤️', '👍', '👏']
export const DEFAULT_WALLETS: [string, string][] = [
  ['Kantong Bersama (Kas Dapur/Rumah)', '🏠'], ['Tabungan Impian', '🎯'], ['Rekening Darurat', '🛡'], ['Dompet Pribadi', '👛'],
]
export const SPLIT_OPTIONS = ['Patungan Bersama (50% : 50%)', 'Dibayar Penuh oleh Kamu (100%)', 'Dibayar Penuh oleh Pasangan (100%)', 'Proporsional Gaji (Fair Share)']
export const DECK: [string, string][] = [
  ['Impian Bersama', 'Kalau kita punya tabungan bebas 50 juta, mau dipakai untuk apa?'],
  ['Impian Bersama', 'Rumah impian kita lima tahun lagi seperti apa?'],
  ['Impian Bersama', 'Liburan apa yang ingin kita tabung bareng tahun ini?'],
  ['Uang & Kebiasaan', 'Pengeluaran kecil apa yang paling sulit kamu kurangi?'],
  ['Uang & Kebiasaan', 'Bagaimana keluargamu dulu membicarakan uang?'],
  ['Uang & Kebiasaan', 'Berapa batas belanja yang menurutmu perlu dibicarakan dulu sebelum dibeli?'],
  ['Uang & Kebiasaan', 'Barang apa yang paling kamu syukuri sudah kita beli?'],
  ['Uang & Kebiasaan', 'Lebih suka uang dikelola satu orang, berdua, atau dipisah sebagian?'],
  ['Rencana Keuangan', 'Berapa dana darurat yang membuat kita merasa aman?'],
  ['Rencana Keuangan', 'Tagihan rutin apa yang bisa kita hemat bulan depan?'],
  ['Rencana Keuangan', 'Apa satu target keuangan yang ingin kita capai bulan ini?'],
  ['Rencana Keuangan', 'Kalau penghasilan salah satu dari kita turun, apa rencana kita?'],
  ['Apresiasi & Kasih Sayang', 'Apa hal kecil yang aku lakukan minggu ini dan membuatmu senang?'],
  ['Apresiasi & Kasih Sayang', 'Kapan kamu merasa paling didukung olehku?'],
  ['Apresiasi & Kasih Sayang', 'Hadiah sederhana apa yang paling berkesan untukmu?'],
  ['Waktu Berkualitas', 'Kencan hemat apa yang ingin kita coba akhir pekan ini?'],
  ['Waktu Berkualitas', 'Kegiatan apa yang ingin kita lakukan rutin setiap minggu?'],
  ['Waktu Berkualitas', 'Kenangan liburan bersama mana yang paling kamu suka?'],
  ['Dukungan Emosional', 'Apa yang paling membuatmu cemas soal uang akhir-akhir ini?'],
  ['Dukungan Emosional', 'Bagaimana cara terbaik aku menghiburmu saat kamu lelah?'],
  ['Harmoni Rumah Tangga', 'Pekerjaan rumah mana yang ingin kamu tukar denganku?'],
  ['Harmoni Rumah Tangga', 'Aturan kecil apa yang bisa membuat rumah kita lebih nyaman?'],
]
/** Kartu yang ditulis ke ruang baru (id card_1..5), sama dengan SEED_CONVERSATION_CARDS. */
export const SEED_CARDS: { id: string; question: string; category: string }[] = [
  { id: 'card_1', question: 'Momen kebersamaan apa bulan ini yang paling membuatmu bersyukur bersamaku?', category: 'Apresiasi & Kasih Sayang' },
  { id: 'card_2', question: 'Apa target finansial atau impian terbesar yang ingin kita wujudkan bersama tahun ini?', category: 'Impian Bersama' },
  { id: 'card_3', question: 'Ide kencan atau liburan sederhana seperti apa yang paling kamu idamkan akhir pekan ini?', category: 'Waktu Berkualitas' },
  { id: 'card_4', question: 'Bagaimana kita bisa saling mendukung saat salah satu dari kita sedang lelah atau stres?', category: 'Dukungan Emosional' },
  { id: 'card_5', question: 'Kapan terakhir kali kamu merasa sangat dihargai dan dicintai dalam hal mengurus rumah tangga?', category: 'Harmoni Rumah Tangga' },
]

// ------------------------------------------------------------------ angka & kode undangan

/** Seperti kotlin.math.round: setengah dibulatkan ke genap (62,5 jadi 62). */
export const roundHalfEven = (x: number) => {
  const f = Math.floor(x), d = x - f
  return d < 0.5 ? f : d > 0.5 ? f + 1 : f % 2 === 0 ? f : f + 1
}

const INVITE_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789' // tanpa I, O, 0, 1; 32 huruf, jadi byte acak tanpa bias
export const INVITE_CODE_REGEX = /^DW-[A-HJ-NP-Z2-9]{8}$/

export const newInviteCode = () => 'DW-' + Array.from(crypto.getRandomValues(new Uint8Array(8)), (b) => INVITE_ALPHABET[b % 32]).join('')

/** Kode dari tautan (…/join?code=DW-XXXXXXXX), kode DW-XXXXXXXX (huruf kecil/spasi boleh) atau 8 karakternya saja; null bila tidak sah. */
export function parseInviteCode(input: string): string | null {
  const raw = input.trim()
  if (!raw) return null
  const picked = /[?&]code=([^&#\s]+)/i.exec(raw)?.[1] ?? /DW[-\s]?[A-Za-z0-9]{8}/i.exec(raw)?.[0] ?? raw
  let dec = picked
  try { dec = decodeURIComponent(picked) } catch { /* biarkan apa adanya */ }
  const c = dec.toUpperCase().replace(/[^\p{L}\p{N}]/gu, '')
  const body = c.length === 10 && c.startsWith('DW') ? c.slice(2) : c.length === 8 ? c : null
  const code = body && 'DW-' + body
  return code && INVITE_CODE_REGEX.test(code) ? code : null
}

// ------------------------------------------------------------------ kesehatan keuangan & bagi adil

/** Sama dengan SerumaConstants.calculateFinancialHealth (Kotlin). Saran memakai {p} untuk persen. */
export function calculateFinancialHealth(txs: SharedTx[], goals: Goal[]): Health {
  const income = txs.filter((t) => t.type === 'INCOME').reduce((s, t) => s + t.amount, 0)
  const expense = txs.filter((t) => t.type === 'EXPENSE').reduce((s, t) => s + t.amount, 0)
  const balance = income - expense
  const saved = goals.reduce((s, g) => s + g.currentAmount, 0)
  const savingsRatio = income > 0 ? (Math.max(balance, 0) / income) * 100 : 0
  const p = Math.trunc(savingsRatio)
  let score = 50
  const advice: Advice[] = []
  if (income > 0) {
    if (savingsRatio >= 20) { score += 25; advice.push({ text: 'Hebat! Rasio tabungan rumah tangga mencapai {p}%, melampaui batas aman 20%.', p }) }
    else if (savingsRatio > 0) { score += 10; advice.push({ text: 'Tabungan positif ({p}%). Tingkatkan pos tabungan hingga mencapai minimal 20% penghasilan.', p }) }
    else { score -= 15; advice.push({ text: 'Pengeluaran melebihi pemasukan. Evaluasi pengeluaran non-primer bersama pasangan.' }) }
  } else advice.push({ text: 'Catat pemasukan rutin bersama agar evaluasi keuangan lebih akurat.' })
  if (saved > 0) { score += 15; advice.push({ text: 'Kalian aktif menabung untuk target impian bersama. Teruskan komitmen ini!' }) }
  else advice.push({ text: 'Belum ada tabungan impian aktif. Mulai tentukan 1 target masa depan berdua.' })
  if (txs.length >= 5) { score += 10; advice.push({ text: 'Pencatatan keuangan sangat transparan dan konsisten antara kedua pasangan.' }) }
  const final = Math.min(100, Math.max(10, score))
  const status = final >= 80 ? 'Sangat Sehat & Harmonis ❤️' : final >= 60 ? 'Kondisi Baik & Terkendali ✨' : 'Perlu Perhatian & Diskusi 💡'
  return { score: final, status, savingsRatio, expensesTotal: expense, incomeTotal: income, balance, advice }
}

/** Porsi patungan sebanding penghasilan; bagi rata bila kedua penghasilan kosong. */
export function fairSplit(i1: number, i2: number, expense: number) {
  const total = i1 + i2
  const r1 = total > 0 ? i1 / total : 0.5
  return {
    ready: total > 0 && expense > 0,
    p1: { ratio: r1, pct: roundHalfEven(r1 * 100), amount: roundHalfEven(expense * r1) },
    p2: { ratio: 1 - r1, pct: roundHalfEven((1 - r1) * 100), amount: roundHalfEven(expense * (1 - r1)) },
  }
}

// ------------------------------------------------------------------ transaksi: saring & kelompokkan per bulan

/** 0 semua, 1 pengeluaran, 2 pemasukan. */
export const filterTxs = (txs: SharedTx[], f: number) => (f === 1 ? txs.filter((t) => t.type === 'EXPENSE') : f === 2 ? txs.filter((t) => t.type === 'INCOME') : txs)

/** Per bulan kalender lokal; urutan masuk dipertahankan (daftar sudah terurut terbaru dulu). `out` = total pengeluaran bulan itu. */
export function groupByMonth(txs: SharedTx[]) {
  const m = new Map<string, { y: number; m: number; items: SharedTx[]; out: number }>()
  for (const t of txs) {
    const d = new Date(t.dateMillis), key = d.getFullYear() * 12 + d.getMonth() + ''
    const g = m.get(key) ?? { y: d.getFullYear(), m: d.getMonth(), items: [], out: 0 }
    g.items.push(t)
    if (t.type === 'EXPENSE') g.out += t.amount
    m.set(key, g)
  }
  return [...m.values()]
}

/** Kode patungan lama ke label pilihan form (label baru dipakai apa adanya). */
export const splitOptionOf = (code: string) => ({ '50_50': SPLIT_OPTIONS[0], '100_PAID_BY_ME': SPLIT_OPTIONS[1], '100_PAID_BY_PARTNER': SPLIT_OPTIONS[2], FAIR_SHARE: SPLIT_OPTIONS[3], '': SPLIT_OPTIONS[0] } as Record<string, string>)[code] ?? code
/** Label ringkas di kartu transaksi. */
export const splitLabel = (code: string) => ({ '50_50': 'Patungan 50:50', '100_PAID_BY_ME': 'Dibayar penuh satu orang', '100_PAID_BY_PARTNER': 'Dibayar penuh satu orang', FAIR_SHARE: 'Proporsional gaji' } as Record<string, string>)[code] ?? code

// ------------------------------------------------------------------ target impian

const dayNumber = (ms: number) => { const d = new Date(ms); return Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 86400000 }

/** Sisa hari ke tenggat (negatif bila lewat); null bila tanpa tenggat. */
export const goalDaysLeft = (target: number | null | undefined, now: number): number | null => (target == null || target <= 0 ? null : Math.round(dayNumber(target) - dayNumber(now)))

/** Setoran per bulan agar target tercapai sebelum tenggat (paling sedikit 1 bulan). */
export const goalMonthlyNeed = (g: Pick<Goal, 'targetAmount' | 'currentAmount'>, daysLeft: number) =>
  Math.max(g.targetAmount - g.currentAmount, 0) / Math.max(1, Math.ceil(daysLeft / 30))

/** Awal hari ini + n bulan (hari dipotong ke akhir bulan, seperti LocalDate.plusMonths). */
export const goalDeadlineIn = (months: number, now: number) => {
  const d = new Date(now), m = d.getMonth() + months
  return new Date(d.getFullYear(), m, Math.min(d.getDate(), new Date(d.getFullYear(), m + 1, 0).getDate())).getTime()
}

export const goalProgress = (g: Goal) => (g.targetAmount > 0 ? Math.min(1, Math.max(0, g.currentAmount / g.targetAmount)) : 0)

// ------------------------------------------------------------------ kantong

export const normalizeWalletName = (n: string) => n.replace(/\s+/g, ' ').trim()

/** Alasan nama kantong ditolak, atau null bila boleh dipakai. `selfId` = kantong yang sedang diubah. */
export function walletNameProblem(name: string, others: Wallet[], selfId?: string | null): string | null {
  const n = normalizeWalletName(name)
  if (!n) return 'Nama kantong wajib diisi'
  if (n.length > 40) return 'Nama kantong maksimal 40 karakter'
  if (others.some((w) => w.id !== selfId && w.name.toLowerCase() === n.toLowerCase())) return 'Nama kantong sudah ada'
  return null
}

export const defaultWallets = (): Wallet[] => DEFAULT_WALLETS.map(([name, icon], i) => ({ id: 'w_default_' + i, name, icon, order: i }))

/** Kantong tersimpan (urut), atau kantong bawaan bila belum pernah diubah. */
export const parseWallets = (rows: DocRow[]): Wallet[] => {
  const w = rows.filter((r) => r.coll === 'wallets').map((r) => ({ id: r.doc_id, name: str(r.data.name), icon: str(r.data.icon), order: typeof r.data.order === 'number' ? Math.trunc(r.data.order) : 0, note: str(r.data.note) }))
    .filter((x) => x.name.trim()).sort((a, b) => a.order - b.order)
  return w.length ? w : defaultWallets()
}

/** Dokumen transaksi yang memakai nama kantong lama, ditulis ulang dengan nama baru (mengganti nama kantong). */
export const renameWalletOnTxs = (txRows: DocRow[], oldName: string, newName: string): DocRow[] =>
  txRows.filter((r) => r.coll === 'transactions' && r.data.wallet === oldName).map((r) => ({ ...r, data: { ...r.data, wallet: newName } }))

// ------------------------------------------------------------------ baca dokumen (sama dengan CoupleRepository.kt)

const str = (v: unknown, d = '') => (typeof v === 'string' ? v : d)
const num = (v: unknown) => (typeof v === 'number' ? v : 0)
const lng = (v: unknown) => (typeof v === 'number' ? v : null)

export interface SpaceRow { id: string; invite_code: string; partner1_uid: string; partner2_uid: string | null; data: Doc }

export const parseSpace = (r: SpaceRow): CoupleSpace => {
  const d = r.data ?? {}
  const opt = (v: unknown) => (typeof v === 'string' ? v : null)
  return {
    id: r.id, inviteCode: r.invite_code, coupleName: str(d.coupleName, DEFAULT_COUPLE_NAME),
    partner1Uid: r.partner1_uid ?? '', partner1Name: str(d.partner1Name), partner1Email: str(d.partner1Email), partner1Role: str(d.partner1Role, 'Suami'),
    partner2Uid: r.partner2_uid ?? null, partner2Name: opt(d.partner2Name), partner2Email: opt(d.partner2Email), partner2Role: opt(d.partner2Role),
    partner1Income: num(d.partner1Income), partner2Income: num(d.partner2Income),
  }
}
export const isPaired = (s: CoupleSpace) => !!s.partner2Uid

export const parseTxs = (rows: DocRow[]): SharedTx[] => rows.filter((r) => r.coll === 'transactions').map(({ doc_id: id, data: d }) => ({
  id, title: str(d.title), amount: num(d.amount), type: str(d.type, 'EXPENSE'), category: str(d.category, 'Kebutuhan Rumah Tangga'), wallet: str(d.wallet, 'Kantong Bersama'),
  paidByUid: str(d.paidByUid), paidByName: str(d.paidByName), splitType: str(d.splitType, '50_50'), dateMillis: num(d.dateMillis), notes: str(d.notes),
  reactions: Object.fromEntries(Object.entries((d.reactions && typeof d.reactions === 'object' ? d.reactions : {}) as Doc).map(([k, v]) => [k, v == null ? '' : String(v)])), createdAt: lng(d.createdAt),
})).sort((a, b) => b.dateMillis - a.dateMillis)

export const parseGoals = (rows: DocRow[]): Goal[] => rows.filter((r) => r.coll === 'goals').map(({ doc_id: id, data: d }) => ({
  id, title: str(d.title), targetAmount: num(d.targetAmount), currentAmount: num(d.currentAmount), category: str(d.category, 'Tabungan Bersama'), targetDateMillis: lng(d.targetDateMillis), createdAt: lng(d.createdAt),
})).sort((a, b) => (b.createdAt ?? 0) - (a.createdAt ?? 0))

export const parseGroceries = (rows: DocRow[]): Grocery[] => rows.filter((r) => r.coll === 'groceries').map(({ doc_id: id, data: d }) => ({
  id, item: str(d.item), isDone: d.isDone === true, addedByName: str(d.addedByName), createdAt: lng(d.createdAt),
  price: num(d.price), category: str(d.category), subCategory: str(d.subCategory), txId: str(d.txId),
})).sort((a, b) => (a.createdAt ?? 0) - (b.createdAt ?? 0))

export const parseCards = (rows: DocRow[]): ConvCard[] => rows.filter((r) => r.coll === 'cards').map(({ doc_id: id, data: d }) => ({
  id, question: str(d.question), category: str(d.category, 'Cinta & Masa Depan'), answeredBy: Array.isArray(d.answeredBy) ? d.answeredBy.filter((x): x is string => typeof x === 'string') : [],
})).sort((a, b) => (a.id < b.id ? -1 : a.id > b.id ? 1 : 0))

/** Dek kartu obrolan: pertanyaan bawaan + kartu tersimpan, tanpa duplikat. */
export const buildDeck = (cards: ConvCard[]) => {
  const seen = new Set<string>()
  return [...DECK, ...cards.map((c): [string, string] => [c.category, c.question])].filter(([, q]) => q.trim() && !seen.has(q) && !!seen.add(q))
}

// ------------------------------------------------------------------ tulis dokumen (sama dengan putDoc di Android)

export interface TxInput { title: string; amount: number; type: string; category: string; wallet: string; splitType: string; notes: string }

export const txDoc = (i: TxInput, who: { uid: string; name: string }, now: number): Doc => ({
  title: i.title.slice(0, 200), amount: i.amount, type: i.type, category: i.category, wallet: i.wallet,
  paidByUid: who.uid, paidByName: who.name, splitType: i.splitType, dateMillis: now, notes: i.notes.slice(0, 1000), reactions: {}, createdAt: now,
})
/** Ubah isi transaksi; pembayar, tanggal, reaksi dan waktu buat tetap seperti semula. */
export const txPatch = (old: Doc, i: TxInput): Doc => ({
  ...old, title: i.title.slice(0, 200), amount: i.amount, type: i.type, category: i.category, wallet: i.wallet, splitType: i.splitType, notes: i.notes.slice(0, 1000),
})
export const goalDoc = (title: string, target: number, date: number | null, now: number): Doc => ({
  title: title.slice(0, 200), targetAmount: target, currentAmount: 0, category: 'Tabungan Bersama', targetDateMillis: date, createdAt: now,
})
export const groceryDoc = (item: string, by: string, now: number, extra?: { price: number; category: string; subCategory: string }): Doc => ({
  item: item.slice(0, 200), isDone: false, addedByName: by.slice(0, 60), createdAt: now,
  ...(extra ? { price: Math.max(0, Math.round(extra.price)), category: extra.category.slice(0, 60), subCategory: extra.subCategory.slice(0, 60) } : {}),
})
