// Jalankan: npm test
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { checkPlan, dailySpend, daysBetween, planEvents, weekStart } from './planner.ts'

const at = (y: number, m: number, d: number, h = 12) => new Date(y, m, d, h).getTime()
const rem = (o: object) => ({ id: 1, title: 'Listrik', amount: 450_000, categoryId: 'bill', frequency: 'MONTHLY', dayOfWeek: 1, dayOfMonth: 25, timeHour: 9, timeMinute: 0, isEnabled: true, notes: '', ...o })
const tx = (o: object) => ({ id: 7, accountId: 1, categoryId: 'fun', amount: 54_000, type: 'OUT' as const, note: 'Netflix', date: at(2026, 9, 1), pocketId: null, isTransfer: false, transferId: null, isRecurring: true, recurringFrequency: 'MONTHLY', nextRecurringDate: at(2026, 10, 3), isUnlimitedRecurring: true, ...o })
const debt = (o: object) => ({ id: 3, type: 'DEBT' as const, personName: 'Budi', amount: 300_000, accountId: null, date: at(2026, 9, 1), dueDate: at(2026, 10, 20), note: '', isSettled: false, settledAt: null, recordToBalance: false, linkedTxId: null, settleTxId: null, ...o })

test('Planner: tagihan, berulang, dan jatuh tempo dalam rentang', () => {
  const from = at(2026, 10, 1, 0), to = at(2026, 11, 1, 0) // November 2026
  const ev = planEvents({
    reminders: [rem({}), rem({ id: 2, title: 'Galon', frequency: 'WEEKLY', dayOfWeek: 6 }), rem({ id: 3, title: 'Mati', isEnabled: false }), rem({ id: 4, title: 'Akhir bulan', dayOfMonth: 31 })],
    txs: [tx({}), tx({ id: 8, recurringFrequency: 'WEEKLY', nextRecurringDate: at(2026, 10, 2), note: 'Les' }), tx({ id: 9, isRecurring: false })],
    debts: [debt({}), debt({ id: 4, type: 'LEND', dueDate: at(2026, 10, 10), personName: 'Rina' }), debt({ id: 5, isSettled: true }), debt({ id: 6, dueDate: at(2026, 11, 2) })],
    remaining: (d) => (d.id === 3 ? 200_000 : d.amount),
  }, from, to)
  const by = (title: string) => ev.filter((e) => e.title === title)
  assert.equal(by('Listrik').length, 1)
  assert.equal(new Date(by('Listrik')[0].date).getDate(), 25)
  assert.equal(by('Galon').length, 4) // Sabtu 7, 14, 21, 28 Nov 2026
  assert.equal(by('Mati').length, 0)
  assert.equal(new Date(by('Akhir bulan')[0].date).getDate(), 30) // November cuma 30 hari
  assert.equal(by('Netflix').length, 1)
  assert.equal(by('Les').length, 5) // 2, 9, 16, 23, 30
  assert.deepEqual(ev.filter((e) => e.kind === 'debt').map((e) => e.amount), [200_000])
  assert.equal(ev.find((e) => e.kind === 'lend')?.title, 'Rina')
  assert.ok(ev.every((e, i) => i === 0 || ev[i - 1].date <= e.date))
})

test('Planner: hari, awal minggu, pengeluaran harian', () => {
  assert.equal(new Date(weekStart(at(2026, 10, 20))).getDate(), 16) // Jumat 20 → Senin 16
  const days = daysBetween(at(2026, 10, 16, 0), at(2026, 10, 23, 0))
  assert.equal(days.length, 7)
  const spend = dailySpend([tx({ date: at(2026, 10, 16, 8) }), tx({ date: at(2026, 10, 16, 20), amount: 6_000 }), tx({ type: 'IN', date: at(2026, 10, 17) }), tx({ isTransfer: true, date: at(2026, 10, 18) })], days)
  assert.deepEqual(spend, [60_000, 0, 0, 0, 0, 0, 0])
})

test('Planner: rencana buatan sendiri masuk sesuai rentang', () => {
  const from = at(2026, 10, 1, 0), to = at(2026, 11, 1, 0)
  const ev = planEvents({ reminders: [], txs: [], debts: [], remaining: () => 0, plans: [
    { id: 1, title: 'SPP', date: at(2026, 10, 5, 9), amount: 750_000, note: '', done: false },
    { id: 2, title: 'Lalu', date: at(2026, 9, 30), amount: 0, note: '', done: true },
    { id: 3, title: 'Selesai', date: at(2026, 10, 6), amount: 0, note: '', done: true },
  ] }, from, to)
  assert.deepEqual(ev.map((e) => [e.title, e.kind, e.done, e.planId]), [['SPP', 'plan', false, 1], ['Selesai', 'plan', true, 3]])
})

test('Planner: cek judul & tanggal rencana', () => {
  assert.deepEqual(checkPlan('  Bayar   SPP ', at(2026, 10, 5)), { ok: true, title: 'Bayar SPP' })
  assert.equal(checkPlan('   ', at(2026, 10, 5)).ok, false)
  assert.equal(checkPlan('x'.repeat(121), at(2026, 10, 5)).ok, false)
  assert.equal(checkPlan('x'.repeat(120), at(2026, 10, 5)).ok, true)
  assert.equal(checkPlan('SPP', Number.NaN).ok, false)
})
