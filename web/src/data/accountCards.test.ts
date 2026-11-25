// Jalankan: npm test
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { cardColor, cardStats, splitThousands, textOn, typeColor } from './accountCards.ts'
import { ACCOUNT_TYPES, BRANDS, contrast } from './brands.ts'

const tx = (o: object) => ({ id: 1, accountId: 1, categoryId: 'food', amount: 10_000, type: 'OUT' as const, note: '', date: 0, pocketId: null, isTransfer: false, transferId: null, isRecurring: false, recurringFrequency: null, nextRecurringDate: null, isUnlimitedRecurring: true, ...o })
const at = (y: number, m: number, d: number, h = 12) => new Date(y, m, d, h).getTime()

test('Kartu: warna dari logo, lalu palet jenis; teks selalu ≥ 4,5:1', () => {
  assert.equal(cardColor({ icon: 'bk:bca', type: 'BANK' }), '#005EB8')
  assert.equal(cardColor({ icon: '🐷', type: 'TUNAI' }), typeColor('TUNAI'))
  for (const c of [...ACCOUNT_TYPES.map((t) => typeColor(t.id)), ...BRANDS.map((b) => b.bg)]) assert.ok(contrast(c, textOn(c)) >= 4.5, c)
})

test('Kartu: keluar minggu ini (Senin–sekarang, tanpa transfer/kantong) & saldo 30 hari', () => {
  const now = at(2026, 10, 25) // Rabu 25 Nov 2026
  const txs = [
    tx({ amount: 50_000, date: at(2026, 10, 23) }), // Senin: masuk hitungan
    tx({ id: 2, amount: 20_000, date: at(2026, 10, 22) }), // Minggu lalu
    tx({ id: 3, amount: 99_000, date: at(2026, 10, 24), isTransfer: true }),
    tx({ id: 4, amount: 7_000, date: at(2026, 10, 24), pocketId: 3 }),
    tx({ id: 5, amount: 100_000, type: 'IN', date: at(2026, 10, 24) }),
    tx({ id: 6, accountId: 2, amount: 1, date: at(2026, 10, 24) }),
  ]
  const st = cardStats(1, 1_000_000, txs, now)
  assert.equal(st.weekOut, 50_000)
  assert.equal(st.spark.length, 30)
  assert.equal(st.spark[29], 1_000_000)
  assert.equal(st.spark[28], 1_000_000) // akhir 24 Nov
  assert.equal(st.spark[27], 1_000_000 - 100_000 + 99_000 + 7_000) // akhir 23 Nov: sebelum transaksi 24 Nov
  assert.deepEqual(cardStats(1, 500, [tx({ date: at(2026, 5, 1) })], now), { weekOut: 0, spark: [] }) // tanpa transaksi 30 hari: tanpa grafik
})

test('Angka: ribuan terakhir dipisah', () => {
  assert.deepEqual(splitThousands('Rp 48.750.000'), ['Rp 48.750', '.000'])
  assert.deepEqual(splitThousands('Rp 500'), ['Rp 500', ''])
})
