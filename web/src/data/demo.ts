import type { Debt, DebtEntry, Tx, WalletData } from '../types'
import { DEFAULT_CATEGORIES, DEFAULT_SUBCATEGORIES } from '../types'
import { debtEntryIncoming, debtEntryTxNote, debtTxNote } from '../ledger'

/** Data contoh untuk mode demo (dibuat relatif terhadap hari ini). */
export function demoData(): WalletData {
  let seed = 11
  const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647
  const now = new Date()
  const day = (back: number, h = 12, m = 0) => new Date(now.getFullYear(), now.getMonth(), now.getDate() - back, h, m).getTime()
  let id = 1000
  const txs: Tx[] = []
  const base = { pocketId: null, isTransfer: false, transferId: null, isRecurring: false, recurringFrequency: null, nextRecurringDate: null, isUnlimitedRecurring: true }
  const add = (t: Partial<Tx> & Pick<Tx, 'accountId' | 'categoryId' | 'amount' | 'type' | 'date'>) => txs.push({ ...base, note: '', id: id++, ...t })

  const spend: [string, string, number, number][] = [
    ['food', '[Restoran & Cafe] Makan siang', 25000, 70000], ['food', '[Jajanan & Kopi] Kopi', 18000, 45000], ['trans', '[Ojek & Taksi Online] Grab ke kantor', 15000, 60000],
    ['shop', '[Kebutuhan Rumah] Belanja bulanan', 120000, 450000], ['fun', '[Bioskop & Nonton] Nonton bioskop', 50000, 120000], ['health', '[Obat & Apotek] Apotek', 30000, 150000],
  ]
  for (let back = 75; back >= 0; back--) {
    const n = rnd() < 0.18 ? 0 : 1 + Math.floor(rnd() * 2.4)
    for (let k = 0; k < n; k++) {
      const [cat, note, lo, hi] = spend[Math.floor(rnd() * spend.length)]
      add({ accountId: rnd() < 0.7 ? 1 : 3, categoryId: cat, amount: Math.round((lo + rnd() * (hi - lo)) / 1000) * 1000, type: 'OUT', note, date: day(back, 8 + Math.floor(rnd() * 12), Math.floor(rnd() * 60)) })
    }
  }
  for (const back of [now.getDate() - 1 + 61, now.getDate() - 1 + 30, now.getDate() - 1]) {
    if (back < 0) continue
    add({ accountId: 1, categoryId: 'sal', amount: 8_500_000, type: 'IN', note: 'Gaji bulanan', date: day(back, 9) })
    add({ accountId: 1, categoryId: 'bill', amount: 280_000 + Math.round(rnd() * 60) * 1000, type: 'OUT', note: 'Listrik PLN', date: day(Math.max(0, back - 1), 10) })
    add({ accountId: 3, categoryId: 'fun', amount: 186_000, type: 'OUT', note: 'Netflix', date: day(Math.max(0, back - 2), 20) })
  }
  add({ accountId: 1, categoryId: 'bonus', amount: 1_250_000, type: 'IN', note: 'Bonus proyek', date: day(12, 15) })
  // Transfer antar rekening (dua sisi, transferId sama)
  const tf = (from: number, to: number, amount: number, back: number, tid: string) => {
    add({ accountId: from, categoryId: 'tf', amount, type: 'OUT', note: 'Transfer keluar', date: day(back, 11), isTransfer: true, transferId: tid })
    add({ accountId: to, categoryId: 'tf', amount, type: 'IN', note: 'Transfer masuk', date: day(back, 11), isTransfer: true, transferId: tid })
  }
  tf(1, 2, 500_000, 4, 'tf_demo0001')
  tf(1, 3, 750_000, 20, 'tf_demo0002')
  // Setor ke kantong
  const pocketMove = (pocketId: number, name: string, amount: number, back: number) =>
    add({ accountId: 1, categoryId: 'tf', amount, type: 'OUT', note: 'Setor ke ' + name, date: day(back, 19), pocketId, isTransfer: true })
  pocketMove(1, 'Dana Darurat', 900_000, 25)
  pocketMove(2, 'Liburan Bali', 450_000, 9)
  pocketMove(3, 'Gadget Baru', 150_000, 2)

  // Utang & Piutang (dua di antaranya dicatat ke saldo rekening)
  const debtBase = { dueDate: null, note: '', isSettled: false, settledAt: null, recordToBalance: false, linkedTxId: null, settleTxId: null }
  const debts: Debt[] = []
  const debt = (d: Partial<Debt> & Pick<Debt, 'type' | 'personName' | 'amount' | 'date'>) => {
    const row: Debt = { ...debtBase, accountId: null, id: 5000 + debts.length, ...d }
    if (row.recordToBalance && row.accountId != null) {
      row.linkedTxId = id
      add({ accountId: row.accountId, categoryId: 'tf', amount: row.amount, type: row.type === 'DEBT' ? 'IN' : 'OUT', note: debtTxNote(row, false), date: row.date, isTransfer: true })
      if (row.isSettled && row.settledAt != null) {
        row.settleTxId = id
        add({ accountId: row.accountId, categoryId: 'tf', amount: row.amount, type: row.type === 'DEBT' ? 'OUT' : 'IN', note: debtTxNote(row, true), date: row.settledAt, isTransfer: true })
      }
    }
    debts.push(row)
  }
  debt({ type: 'LEND', personName: 'Rina', amount: 300_000, accountId: 1, date: day(6, 13, 15), dueDate: day(-10, 23, 59), note: 'Pinjam untuk servis motor', recordToBalance: true })
  debt({ type: 'DEBT', personName: 'Budi', amount: 150_000, accountId: 2, date: day(3, 19, 40), note: 'Patungan makan malam' })
  debt({ type: 'LEND', personName: 'Andi', amount: 500_000, accountId: 3, date: day(30, 10, 5), dueDate: day(16, 23, 59), recordToBalance: true, isSettled: true, settledAt: day(14, 17, 30) })

  // Riwayat cicilan & penambahan pada piutang Rina (dicatat ke saldo Bank Utama)
  const debtEntries: DebtEntry[] = []
  const entry = (d: Debt, kind: DebtEntry['kind'], amount: number, date: number, note = '') => {
    const e: DebtEntry = { id: 7000 + debtEntries.length, debtId: d.id, kind, amount, accountId: d.accountId, date, note, txId: null }
    if (d.recordToBalance && d.accountId != null) {
      e.txId = id
      add({ accountId: d.accountId, categoryId: 'tf', amount, type: debtEntryIncoming(d.type, kind) ? 'IN' : 'OUT', note: debtEntryTxNote(d, kind, note), date, isTransfer: true })
    }
    debtEntries.push(e)
  }
  entry(debts[0], 'ADD', 50_000, day(4, 9, 20), 'Tambahan ongkos')
  entry(debts[0], 'PAY', 100_000, day(1, 18, 5), 'Cicilan pertama')

  return {
    walletName: 'Dompet DRACK',
    holdings: [
      { id: 9301, kind: 'CRYPTO', symbol: 'BTC', name: 'Bitcoin', qty: '0.0025', avgCost: 1_350_000_000, note: '' },
      { id: 9302, kind: 'CRYPTO', symbol: 'ETH', name: 'Ethereum', qty: '0.15', avgCost: 56_000_000, note: '' },
      { id: 9303, kind: 'ETF', symbol: 'SPY', name: 'SPDR S&P 500', qty: '0.5', avgCost: 9_100_000, note: '' },
      { id: 9304, kind: 'STOCK', symbol: 'BBCA.JK', name: 'Bank Central Asia', qty: '200', avgCost: 0, note: '' },
      { id: 9305, kind: 'GOLD', symbol: 'XAU', name: 'Emas digital', qty: '5', avgCost: 1_950_000, note: '' },
    ],
    contacts: [{ id: 9001, name: 'Rina', note: '' }, { id: 9002, name: 'Budi', note: '' }],
    plans: [
      { id: 9201, title: 'Bayar SPP anak', date: new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate() + 3, 9).getTime(), amount: 750_000, note: '', done: false },
      { id: 9202, title: 'Servis motor', date: new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate() + 9, 10).getTime(), amount: 300_000, note: 'Ganti oli', done: false },
    ],
    reminders: [
      { id: 9101, title: 'Listrik PLN', amount: 450_000, categoryId: 'bill', frequency: 'MONTHLY', dayOfWeek: 1, dayOfMonth: 25, timeHour: 9, timeMinute: 0, isEnabled: true, notes: '' },
      { id: 9102, title: 'Internet', amount: 350_000, categoryId: 'bill', frequency: 'MONTHLY', dayOfWeek: 1, dayOfMonth: 5, timeHour: 9, timeMinute: 0, isEnabled: true, notes: '' },
      { id: 9103, title: 'Galon & gas', amount: 60_000, categoryId: 'food', frequency: 'WEEKLY', dayOfWeek: 6, dayOfMonth: 1, timeHour: 10, timeMinute: 0, isEnabled: true, notes: '' },
    ],
    accounts: [
      { id: 1, name: 'Bank Utama', initialBalance: 6_000_000, isArchived: false, type: 'BANK', icon: 'bk:mandiri' },
      { id: 2, name: 'Tunai', initialBalance: 400_000, isArchived: false, type: 'TUNAI' },
      { id: 3, name: 'GoPay', initialBalance: 3_500_000, isArchived: false, type: 'EWALLET', icon: 'ew:gopay' },
    ],
    categories: DEFAULT_CATEGORIES,
    subcategories: DEFAULT_SUBCATEGORIES,
    pockets: [
      { id: 1, name: 'Dana Darurat', goal: 3_000_000, color: 0xff2dd4bf },
      { id: 2, name: 'Liburan Bali', goal: 2_500_000, color: 0xfffbbf24 },
      { id: 3, name: 'Gadget Baru', goal: 1_500_000, color: 0xffa78bfa },
    ],
    txs: txs.sort((a, b) => b.date - a.date),
    limits: [
      { id: 1, categoryId: null, monthlyLimit: 4_000_000, periodMonth: '' },
      { id: 2, categoryId: 'food', monthlyLimit: 1_500_000, periodMonth: '' },
      { id: 3, categoryId: 'sub_food_3', monthlyLimit: 400_000, periodMonth: '' },
    ],
    debts,
    debtEntries,
  }
}
