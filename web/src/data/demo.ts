import type { Tx, WalletData } from '../types'
import { DEFAULT_CATEGORIES } from '../types'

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
    ['food', 'Makan siang', 25000, 70000], ['food', 'Kopi', 18000, 45000], ['trans', 'Grab ke kantor', 15000, 60000],
    ['shop', 'Belanja bulanan', 120000, 450000], ['fun', 'Nonton bioskop', 50000, 120000], ['health', 'Apotek', 30000, 150000],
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

  return {
    walletName: 'Dompet DRACK',
    accounts: [
      { id: 1, name: 'Bank Utama', initialBalance: 6_000_000, isArchived: false, type: 'BANK' },
      { id: 2, name: 'Tunai', initialBalance: 400_000, isArchived: false, type: 'TUNAI' },
      { id: 3, name: 'GoPay', initialBalance: 3_500_000, isArchived: false, type: 'EWALLET' },
    ],
    categories: DEFAULT_CATEGORIES,
    subcategories: [],
    pockets: [
      { id: 1, name: 'Dana Darurat', goal: 3_000_000, color: 0xff2dd4bf },
      { id: 2, name: 'Liburan Bali', goal: 2_500_000, color: 0xfffbbf24 },
      { id: 3, name: 'Gadget Baru', goal: 1_500_000, color: 0xffa78bfa },
    ],
    txs: txs.sort((a, b) => b.date - a.date),
    limits: [{ id: 1, categoryId: null, monthlyLimit: 4_000_000, periodMonth: '' }],
  }
}
