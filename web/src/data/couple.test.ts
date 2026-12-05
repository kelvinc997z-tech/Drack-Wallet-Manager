// Jalankan: npm test  (node --test dengan type stripping; tanpa paket tambahan)
import { test } from 'node:test'
import assert from 'node:assert/strict'
import {
  DECK, INVITE_CODE_REGEX, buildDeck, calculateFinancialHealth, defaultWallets, fairSplit, filterTxs, goalDaysLeft, goalDeadlineIn, goalDoc, goalMonthlyNeed,
  groceryDoc, groupByMonth, guessGrocery, newInviteCode, parseCards, parseGoals, parseInviteCode, parseTxs, parseWallets, renameWalletOnTxs, roundHalfEven, splitOptionOf,
  txDoc, txPatch, walletNameProblem, type Goal, type SharedTx,
} from './couple.ts'

const tx = (o: Partial<SharedTx>): SharedTx => ({ id: 'x', title: 't', amount: 0, type: 'EXPENSE', category: 'Lainnya', wallet: 'w', paidByUid: '', paidByName: '', splitType: '', dateMillis: 0, notes: '', reactions: {}, createdAt: null, ...o })
const goal = (o: Partial<Goal>): Goal => ({ id: 'g', title: 'g', targetAmount: 0, currentAmount: 0, category: 'Tabungan Bersama', targetDateMillis: null, createdAt: null, ...o })

// Nilai harapan dihitung tangan dari SerumaConstants.calculateFinancialHealth (CoupleModels.kt)
test('kesehatan: kosong = 50, perlu perhatian', () => {
  const h = calculateFinancialHealth([], [])
  assert.equal(h.score, 50); assert.equal(h.status, 'Perlu Perhatian & Diskusi 💡'); assert.equal(h.savingsRatio, 0)
  assert.deepEqual(h.advice.map((a) => a.text), ['Catat pemasukan rutin bersama agar evaluasi keuangan lebih akurat.', 'Belum ada tabungan impian aktif. Mulai tentukan 1 target masa depan berdua.'])
})
test('kesehatan: tabungan 30% + target impian = 90, sangat sehat', () => {
  const h = calculateFinancialHealth([tx({ type: 'INCOME', amount: 1000 }), tx({ amount: 700 })], [goal({ currentAmount: 100 })])
  assert.equal(h.score, 90); assert.equal(h.status, 'Sangat Sehat & Harmonis ❤️'); assert.equal(h.savingsRatio, 30)
  assert.equal(h.advice[0].p, 30); assert.match(h.advice[0].text, /^Hebat! Rasio tabungan rumah tangga mencapai \{p\}%/)
  assert.equal(h.balance, 300); assert.equal(h.incomeTotal, 1000); assert.equal(h.expensesTotal, 700)
})
test('kesehatan: pengeluaran melebihi pemasukan = 35', () => {
  const h = calculateFinancialHealth([tx({ type: 'INCOME', amount: 1000 }), tx({ amount: 1500 })], [])
  assert.equal(h.score, 35); assert.equal(h.savingsRatio, 0); assert.equal(h.advice[0].text, 'Pengeluaran melebihi pemasukan. Evaluasi pengeluaran non-primer bersama pasangan.')
})
test('kesehatan: 10% + 5 transaksi = 70, baik; persen dipotong (19,99 jadi 19)', () => {
  const five = [tx({ type: 'INCOME', amount: 1000 }), ...Array.from({ length: 4 }, () => tx({ amount: 225 }))]
  const h = calculateFinancialHealth(five, [])
  assert.equal(h.score, 70); assert.equal(h.status, 'Kondisi Baik & Terkendali ✨'); assert.equal(h.savingsRatio, 10)
  const h2 = calculateFinancialHealth([tx({ type: 'INCOME', amount: 10000 }), tx({ amount: 8001 })], [])
  assert.equal(h2.advice[0].p, 19); assert.equal(h2.score, 60)
})
test('kesehatan: batas atas 100', () => {
  const t = [tx({ type: 'INCOME', amount: 1000 }), ...Array.from({ length: 4 }, () => tx({ amount: 10 }))]
  assert.equal(calculateFinancialHealth(t, [goal({ currentAmount: 1 })]).score, 100)
})

test('bagi adil: sebanding penghasilan', () => {
  const r = fairSplit(6, 4, 1000)
  assert.deepEqual([r.ready, r.p1.pct, r.p2.pct, r.p1.amount, r.p2.amount], [true, 60, 40, 600, 400])
})
test('bagi adil: setengah dibulatkan ke genap seperti Kotlin (62,5 jadi 62; 37,5 jadi 38)', () => {
  const r = fairSplit(5, 3, 1000)
  assert.deepEqual([r.p1.pct, r.p2.pct, r.p1.amount, r.p2.amount], [62, 38, 625, 375])
  assert.deepEqual([roundHalfEven(2.5), roundHalfEven(3.5), roundHalfEven(-2.5), roundHalfEven(2.4), roundHalfEven(2.6)], [2, 4, -2, 2, 3])
})
test('bagi adil: penghasilan kosong = 50/50 tapi belum siap; tanpa pengeluaran belum siap', () => {
  assert.equal(fairSplit(0, 0, 1000).p1.pct, 50); assert.equal(fairSplit(0, 0, 1000).ready, false)
  assert.equal(fairSplit(1, 1, 0).ready, false)
})

test('kelompok bulan: urutan masuk, total pengeluaran per bulan, saring', () => {
  const nov = (d: number) => new Date(2026, 10, d, 12).getTime(), okt = (d: number) => new Date(2026, 9, d, 12).getTime()
  const list = [tx({ id: 'a', dateMillis: nov(20), amount: 100 }), tx({ id: 'b', dateMillis: nov(2), amount: 50, type: 'INCOME' }), tx({ id: 'c', dateMillis: okt(30), amount: 70 }), tx({ id: 'd', dateMillis: okt(1), amount: 30 })]
  const g = groupByMonth(list)
  assert.deepEqual(g.map((x) => [x.y, x.m, x.items.map((i) => i.id), x.out]), [[2026, 10, ['a', 'b'], 100], [2026, 9, ['c', 'd'], 100]])
  assert.equal(filterTxs(list, 0).length, 4); assert.equal(filterTxs(list, 1).length, 3); assert.equal(filterTxs(list, 2).length, 1)
  assert.deepEqual(groupByMonth(filterTxs(list, 2)).map((x) => x.out), [0])
})

test('target impian: sisa hari dan setoran per bulan', () => {
  const now = new Date(2026, 10, 13, 23, 59).getTime()
  assert.equal(goalDaysLeft(new Date(2026, 10, 20, 0, 0).getTime(), now), 7)
  assert.equal(goalDaysLeft(new Date(2026, 10, 13, 0, 0).getTime(), now), 0)
  assert.equal(goalDaysLeft(new Date(2026, 10, 12, 8, 0).getTime(), now), -1)
  assert.equal(goalDaysLeft(null, now), null); assert.equal(goalDaysLeft(0, now), null)
  assert.equal(goalMonthlyNeed({ targetAmount: 1200, currentAmount: 0 }, 100), 300) // ceil(100/30) = 4 bulan
  assert.equal(goalMonthlyNeed({ targetAmount: 1200, currentAmount: 0 }, 5), 1200) // paling sedikit 1 bulan
  assert.equal(goalMonthlyNeed({ targetAmount: 1200, currentAmount: 0 }, 30), 1200)
  assert.equal(goalMonthlyNeed({ targetAmount: 1200, currentAmount: 0 }, 31), 600)
  assert.equal(goalMonthlyNeed({ targetAmount: 100, currentAmount: 500 }, 60), 0)
})
test('target impian: tenggat preset (awal hari, hari dipotong ke akhir bulan)', () => {
  const at = (y: number, m: number, d: number) => new Date(y, m, d).getTime()
  assert.equal(goalDeadlineIn(3, new Date(2026, 10, 13, 17, 5).getTime()), at(2027, 1, 13))
  assert.equal(goalDeadlineIn(1, new Date(2026, 0, 31, 10).getTime()), at(2026, 1, 28))
  assert.equal(goalDeadlineIn(12, new Date(2028, 1, 29, 10).getTime()), at(2029, 1, 28))
  assert.equal(goalDeadlineIn(24, new Date(2026, 10, 13).getTime()), at(2028, 10, 13))
})

test('kantong: aturan nama', () => {
  const ws = defaultWallets()
  assert.equal(walletNameProblem('   ', ws), 'Nama kantong wajib diisi')
  assert.equal(walletNameProblem('x'.repeat(41), ws), 'Nama kantong maksimal 40 karakter')
  assert.equal(walletNameProblem('x'.repeat(40), ws), null)
  assert.equal(walletNameProblem('  tabungan   IMPIAN ', ws), 'Nama kantong sudah ada')
  assert.equal(walletNameProblem('tabungan impian', ws, 'w_default_1'), null) // mengubah kantong sendiri
  assert.equal(walletNameProblem('Dana Liburan', ws), null)
})
test('kantong: bawaan w_default_0..3 sampai daftar diubah, lalu urut dan tanpa nama kosong', () => {
  assert.deepEqual(parseWallets([]).map((w) => [w.id, w.icon]), [['w_default_0', '🏠'], ['w_default_1', '🎯'], ['w_default_2', '🛡'], ['w_default_3', '👛']])
  const rows = [
    { coll: 'wallets', doc_id: 'b', data: { name: 'B', icon: '🍔', order: 1 } }, { coll: 'wallets', doc_id: 'a', data: { name: 'A', icon: '', order: 0 } },
    { coll: 'wallets', doc_id: 'z', data: { name: ' ', order: 2 } }, { coll: 'cards', doc_id: 'c', data: { name: 'bukan kantong' } },
  ]
  assert.deepEqual(parseWallets(rows).map((w) => w.id), ['a', 'b'])
})
test('kantong: ganti nama menulis ulang hanya transaksi dengan nama lama', () => {
  const rows = [
    { coll: 'transactions', doc_id: '1', data: { title: 'a', wallet: 'Lama' } }, { coll: 'transactions', doc_id: '2', data: { title: 'b', wallet: 'Lain' } },
    { coll: 'goals', doc_id: '3', data: { wallet: 'Lama' } },
  ]
  const out = renameWalletOnTxs(rows, 'Lama', 'Baru')
  assert.deepEqual(out, [{ coll: 'transactions', doc_id: '1', data: { title: 'a', wallet: 'Baru' } }])
  assert.equal(rows[0].data.wallet, 'Lama') // masukan tidak diubah
})

test('kode undangan: bentuk yang diterima', () => {
  for (const s of ['DW-AB23CD45', 'dw-ab23cd45 ', 'dw ab23cd45', 'AB23CD45', 'ab23cd45', 'https://drack.site/join?code=DW-AB23CD45', 'https://drack.site/join?x=1&code=dw-ab23cd45#a', 'drackwallet://couple/join?code=ab23cd45', 'Kode saya DW-AB23CD45 ya', 'DW%2DAB23CD45'.replace(/^/, '?code=')])
    assert.equal(parseInviteCode(s), 'DW-AB23CD45', s)
})
// Seperti Kotlin: karakter berlebih setelah 8 karakter pertama diabaikan, jadi 'DW-AB23CD455' tetap sah
test('kode undangan: bentuk yang ditolak', () => {
  for (const s of ['', '   ', 'DW-AB23CD4', 'DW-AB2OCD45', 'DW-AB20CD45', 'DW-AB2ICD45', 'DW-1234', 'DW-AB12CD34', 'halo', 'https://drack.site/join', 'https://drack.site/join?code=DW-12'])
    assert.equal(parseInviteCode(s), null, s)
})
test('kode undangan baru selalu sah', () => {
  const seen = new Set<string>()
  for (let i = 0; i < 300; i++) { const c = newInviteCode(); assert.match(c, INVITE_CODE_REGEX); assert.equal(parseInviteCode(c), c); seen.add(c) }
  assert.ok(seen.size > 290)
})

test('dokumen: bentuk sama dengan putDoc Android', () => {
  const d = txDoc({ title: 'a', amount: 5, type: 'EXPENSE', category: 'Tagihan', wallet: 'W', splitType: 'S', notes: 'n' }, { uid: 'u', name: 'Ani' }, 123)
  assert.deepEqual(Object.keys(d).sort(), ['amount', 'category', 'createdAt', 'dateMillis', 'notes', 'paidByName', 'paidByUid', 'reactions', 'splitType', 'title', 'type', 'wallet'])
  assert.deepEqual([d.dateMillis, d.createdAt, d.reactions, typeof d.amount], [123, 123, {}, 'number'])
  assert.deepEqual(Object.keys(goalDoc('g', 9, null, 1)).sort(), ['category', 'createdAt', 'currentAmount', 'targetAmount', 'targetDateMillis', 'title'])
  assert.equal(goalDoc('g', 9, null, 1).targetDateMillis, null); assert.equal(goalDoc('g', 9, null, 1).category, 'Tabungan Bersama')
  assert.deepEqual(groceryDoc('beras', 'Ani', 7), { item: 'beras', isDone: false, addedByName: 'Ani', createdAt: 7 })
  assert.deepEqual(groceryDoc('beras', 'Ani', 7, { price: 65000.4, category: 'Makanan & Minuman', subCategory: 'Sembako' }), { item: 'beras', isDone: false, addedByName: 'Ani', createdAt: 7, price: 65000, category: 'Makanan & Minuman', subCategory: 'Sembako' })
  assert.deepEqual(guessGrocery('Beras 5 kg'), { category: 'Makanan & Minuman', subCategory: 'Sembako' })
  assert.deepEqual(guessGrocery('sabun cuci'), { category: 'Kebutuhan Rumah Tangga', subCategory: 'Kebersihan' })
  assert.equal(guessGrocery('xyz').subCategory, '')
  assert.equal((txDoc({ title: 'x'.repeat(300), amount: 1, type: 'INCOME', category: '', wallet: '', splitType: '', notes: 'y'.repeat(2000) }, { uid: '', name: '' }, 1).title as string).length, 200)
})
test('ubah transaksi: pembayar, tanggal, reaksi, waktu buat tetap', () => {
  const old = { title: 'a', amount: 1, type: 'EXPENSE', category: 'c', wallet: 'w', paidByUid: 'u', paidByName: 'Ani', splitType: 's', dateMillis: 5, notes: '', reactions: { u: '👍' }, createdAt: 5, ekstra: 1 }
  const n = txPatch(old, { title: 'b', amount: 2, type: 'INCOME', category: 'Gaji', wallet: 'w2', splitType: '', notes: 'z' })
  assert.deepEqual([n.paidByUid, n.paidByName, n.dateMillis, n.reactions, n.createdAt, n.ekstra], ['u', 'Ani', 5, { u: '👍' }, 5, 1])
  assert.deepEqual([n.title, n.amount, n.type, n.category, n.wallet, n.splitType, n.notes], ['b', 2, 'INCOME', 'Gaji', 'w2', '', 'z'])
})
test('baca dokumen: nilai bawaan dan urutan seperti Android', () => {
  const rows = [
    { coll: 'transactions', doc_id: 'old', data: { title: 'lama', amount: 1, dateMillis: 10 } }, { coll: 'transactions', doc_id: 'new', data: { title: 'baru', amount: 2, dateMillis: 20, reactions: { u: '❤️' } } },
    { coll: 'goals', doc_id: 'g1', data: { title: 'a', createdAt: 1 } }, { coll: 'goals', doc_id: 'g2', data: { title: 'b', createdAt: 2, targetDateMillis: 99 } },
    { coll: 'cards', doc_id: 'card_2', data: { question: 'q2' } }, { coll: 'cards', doc_id: 'card_1', data: { question: 'q1', answeredBy: ['a', 3] } },
  ]
  const t = parseTxs(rows)
  assert.deepEqual(t.map((x) => x.id), ['new', 'old'])
  assert.deepEqual([t[1].type, t[1].category, t[1].wallet, t[1].splitType], ['EXPENSE', 'Kebutuhan Rumah Tangga', 'Kantong Bersama', '50_50'])
  assert.deepEqual(t[0].reactions, { u: '❤️' })
  assert.deepEqual(parseGoals(rows).map((g) => [g.id, g.targetDateMillis]), [['g2', 99], ['g1', null]])
  const c = parseCards(rows)
  assert.deepEqual(c.map((x) => [x.id, x.category, x.answeredBy]), [['card_1', 'Cinta & Masa Depan', ['a']], ['card_2', 'Cinta & Masa Depan', []]])
})
test('dek kartu: 22 bawaan + kartu tersimpan tanpa duplikat; kode patungan lama', () => {
  assert.equal(DECK.length, 22); assert.equal(buildDeck([]).length, 22)
  const extra = [{ id: 'a', question: DECK[0][1], category: 'x', answeredBy: [] }, { id: 'b', question: 'Baru?', category: 'y', answeredBy: [] }, { id: 'c', question: ' ', category: 'y', answeredBy: [] }]
  assert.equal(buildDeck(extra).length, 23)
  assert.equal(splitOptionOf('50_50'), 'Patungan Bersama (50% : 50%)'); assert.equal(splitOptionOf('FAIR_SHARE'), 'Proporsional Gaji (Fair Share)')
  assert.equal(splitOptionOf(''), 'Patungan Bersama (50% : 50%)'); assert.equal(splitOptionOf('label baru'), 'label baru')
})
