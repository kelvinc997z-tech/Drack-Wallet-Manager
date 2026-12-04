import { test } from 'node:test'
import assert from 'node:assert/strict'
import { computeV2, parseInput2 } from '../src/klepon2.js'
import { parseKleponBody } from '../src/klepon.js'

const input = () => parseInput2({
  monthName: 'November 2026', daysInMonth: 30, daysElapsed: 15, budget: 6_000_000,
  months: [
    { label: 'Sep 2026', income: 10_000_000, expense: 6_000_000, byCat: { Makan: 2_000_000, Hiburan: 1_000_000 } },
    { label: 'Okt 2026', income: 10_000_000, expense: 6_000_000, byCat: { Makan: 2_000_000, Hiburan: 1_000_000 } },
    { label: 'Nov 2026', income: 10_000_000, expense: 4_000_000, byCat: { Makan: 1_000_000, Hiburan: 1_000_000 } },
  ],
  categories: [
    { name: 'Makan', amount: 1_000_000, count: 20, subs: [{ name: 'Kopi', amount: 300_000, count: 10 }] },
    { name: 'Hiburan', amount: 1_000_000, count: 4, subs: [] },
  ],
  weekday: [100, 100, 100, 100, 100, 500, 300],
  topTx: [{ note: 'Konser', category: 'Hiburan', amount: 700_000 }, { note: 'Makan siang', category: 'Makan', amount: 60_000 }],
  recurring: [{ title: 'Netflix', amount: 54_000, frequency: 'MONTHLY' }, { title: 'Galon', amount: 20_000, frequency: 'WEEKLY' }],
  debts: { debtRemaining: 2_000_000, lendRemaining: 500_000, debtCount: 1, lendCount: 1 },
  assets: { accountsTotal: 9_000_000, pockets: [{ name: 'Darurat', balance: 3_000_000, goal: 12_000_000 }] },
})

test('Klepon 2.0: tren, pola, utang, rencana dihitung pasti', () => {
  const m = computeV2(input())
  assert.equal(m.version, 2)
  assert.equal(m.net, 6_000_000)
  assert.equal(m.projection, 8_000_000) // 4 jt dalam 15 hari → 8 jt sebulan
  const hib = m.trends.find((t) => t.name === 'Hiburan')
  assert.equal(hib.changePct, 100) // laju 2 jt/bulan vs rata-rata 1 jt
  assert.deepEqual(hib.history, [1_000_000, 1_000_000, 1_000_000])
  assert.equal(m.trends.find((t) => t.name === 'Makan').changePct, 0)
  assert.equal(m.patterns.peakDay, 'Sabtu')
  assert.equal(m.patterns.weekendSharePct, 62)
  assert.equal(m.patterns.unusual.length, 1) // Konser 700 rb vs rata-rata Hiburan 250 rb
  assert.equal(m.patterns.unusual[0].note, 'Konser')
  assert.equal(m.patterns.recurringMonthly, 54_000 + Math.round(20_000 * 4.33))
  assert.equal(m.assets.emergencyMonths, 2) // (9 + 3) jt / 6 jt rata-rata
  assert.equal(m.debt.debtToIncomePct, 20)
  assert.equal(m.assets.pockets[0].progressPct, 25)
  assert.equal(m.actionPlan.targets[0].category, 'Hiburan') // keinginan yang paling naik
  assert.equal(m.actionPlan.targets[0].weeklyCap, Math.round(2_000_000 * 0.85 / 4.33 / 1000) * 1000)
  assert.ok(m.score >= 0 && m.score <= 100)
})

test('Klepon 2.0: data kosong aman, masukan dibatasi', () => {
  const m = computeV2(parseInput2({ months: [{ label: 'Nov', income: 0, expense: 0 }] }))
  assert.equal(m.patterns.peakDay, null)
  assert.equal(m.savingsRatePct, null)
  assert.ok(Number.isFinite(m.score))
  const big = parseInput2({ months: Array(20).fill({ label: 'x'.repeat(99) }), categories: Array(99).fill({ name: 'y' }) })
  assert.equal(big.months.length, 6)
  assert.equal(big.months[0].label.length, 20)
  assert.equal(big.categories.length, 30)
  assert.throws(() => parseKleponBody({ mode: 'analyze2', input: {} }), /kosong/)
  assert.equal(parseKleponBody({ mode: 'analyze2', input: { months: [{ label: 'a' }] } }).mode, 'analyze2')
})

test('receipt: validasi masukan', async () => {
  const { parseKleponBody, normalizeReceipt } = await import('../src/klepon.js')
  assert.throws(() => parseKleponBody({ mode: 'receipt', image: 'QUJD', mime: 'image/gif' }), /Format foto/)
  assert.throws(() => parseKleponBody({ mode: 'receipt', image: 'bukan base64!', mime: 'image/jpeg' }), /tidak valid/)
  assert.throws(() => parseKleponBody({ mode: 'receipt', image: 'A'.repeat(600_001), mime: 'image/jpeg' }), /terlalu besar/)
  assert.equal(parseKleponBody({ mode: 'receipt', image: 'QUJD', mime: 'image/jpeg' }).mode, 'receipt')
  assert.deepEqual(normalizeReceipt({ merchant: ' Indomaret ', total: 65000.4, date: '2025-13-45', category: 'X', items: ['beras', ''] }),
    { merchant: 'Indomaret', total: 65000, date: '', category: 'Lainnya', items: ['beras'] })
  assert.equal(normalizeReceipt({ total: -5 }).total, 0)
})
