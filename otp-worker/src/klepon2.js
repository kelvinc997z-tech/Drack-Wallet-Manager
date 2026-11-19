// Klepon 2.0: analisis rinci. Angka dihitung PASTI di sini (satu sumber untuk HP dan web), Gemini hanya menulis narasi.
// Masukan = ringkasan teragregasi dari aplikasi (tanpa nama orang di utang/piutang, tanpa daftar transaksi lengkap).

const num = (v) => (Number.isFinite(Number(v)) ? Number(v) : 0)
const str = (v, n = 60) => String(v ?? '').slice(0, n)
const arr = (v, n) => (Array.isArray(v) ? v.slice(0, n) : [])
const clamp = (v, lo, hi) => Math.max(lo, Math.min(hi, v))
const round = (v) => Math.round(v)
const pct = (a, b) => (b > 0 ? (a / b) * 100 : null)

/** Kategori kebutuhan pokok (50) vs keinginan (30), sama dengan Klepon 1.0 di web. */
const NEEDS = /makan|minum|groceri|belanja harian|sembako|transport|bensin|bbm|parkir|tol|tagihan|listrik|air|pdam|internet|pulsa|telepon|sewa|kos|kontrakan|rumah|cicilan|kpr|kredit|kesehatan|obat|dokter|bpjs|asuransi|pendidikan|sekolah|kuliah|anak|pajak|zakat|utilit/i
const kindOf = (name) => (NEEDS.test(name) ? 'needs' : 'wants')
const DAYS = ['Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu', 'Minggu']

/** Validasi & normalisasi masukan v2 (batas ukuran agar endpoint tidak bisa disalahgunakan). */
export function parseInput2(raw) {
  const i = raw && typeof raw === 'object' ? raw : {}
  const months = arr(i.months, 6).map((m) => ({
    label: str(m?.label, 20), income: num(m?.income), expense: num(m?.expense),
    byCat: Object.fromEntries(Object.entries(m?.byCat && typeof m.byCat === 'object' ? m.byCat : {}).slice(0, 30).map(([k, v]) => [str(k, 40), num(v)])),
  }))
  return {
    monthName: str(i.monthName, 30),
    daysInMonth: clamp(num(i.daysInMonth) || 30, 28, 31),
    daysElapsed: clamp(num(i.daysElapsed) || 1, 1, 31),
    budget: num(i.budget) > 0 ? num(i.budget) : null,
    months,
    categories: arr(i.categories, 30).map((c) => ({
      name: str(c?.name, 40), amount: num(c?.amount), count: num(c?.count),
      subs: arr(c?.subs, 12).map((s) => ({ name: str(s?.name, 40), amount: num(s?.amount), count: num(s?.count) })),
    })),
    incomeCats: arr(i.incomeCats, 15).map((c) => ({ name: str(c?.name, 40), amount: num(c?.amount) })),
    weekday: arr(i.weekday, 7).map(num).concat(Array(7).fill(0)).slice(0, 7),
    topTx: arr(i.topTx, 5).map((t) => ({ note: str(t?.note, 40), category: str(t?.category, 40), amount: num(t?.amount) })),
    recurring: arr(i.recurring, 15).map((r) => ({ title: str(r?.title, 40), amount: num(r?.amount), frequency: str(r?.frequency, 12) })),
    debts: {
      debtRemaining: num(i.debts?.debtRemaining), lendRemaining: num(i.debts?.lendRemaining),
      debtCount: num(i.debts?.debtCount), lendCount: num(i.debts?.lendCount),
      overdueDebt: num(i.debts?.overdueDebt), overdueLend: num(i.debts?.overdueLend),
    },
    assets: {
      accountsTotal: num(i.assets?.accountsTotal),
      pockets: arr(i.assets?.pockets, 10).map((p) => ({ name: str(p?.name, 40), balance: num(p?.balance), goal: num(p?.goal) })),
    },
  }
}

/** Semua angka Klepon 2.0. Fungsi murni: diuji di test/klepon2.test.js. */
export function computeV2(s) {
  const cur = { income: s.months.at(-1)?.income ?? 0, expense: s.months.at(-1)?.expense ?? 0 }
  const income = cur.income, expense = cur.expense, net = income - expense
  const past = s.months.slice(0, -1).filter((m) => m.income > 0 || m.expense > 0)
  const avg = (xs) => (xs.length ? xs.reduce((a, b) => a + b, 0) / xs.length : 0)
  const avgExpense = avg(past.map((m) => m.expense)) || expense
  const avgIncome = avg(past.map((m) => m.income)) || income

  // Proyeksi bulan berjalan
  const remainingDays = Math.max(0, s.daysInMonth - s.daysElapsed)
  const dailyAvg = expense / s.daysElapsed
  const projection = remainingDays > 0 ? expense + dailyAvg * remainingDays : expense
  const savingsRatePct = pct(net, income)

  // Tren per kategori: bulan ini (diproyeksikan bila berjalan) vs rata-rata bulan sebelumnya
  const scale = remainingDays > 0 ? s.daysInMonth / s.daysElapsed : 1
  const names = [...new Set([...s.categories.map((c) => c.name), ...past.flatMap((m) => Object.keys(m.byCat))])]
  const trends = names.map((name) => {
    const now = s.categories.find((c) => c.name === name)?.amount ?? 0
    const history = s.months.map((m) => round(m.byCat[name] ?? 0))
    const base = avg(past.map((m) => m.byCat[name] ?? 0))
    const changePct = base > 0 ? round(((now * scale - base) / base) * 100) : null
    return { name, kind: kindOf(name), now: round(now), avg: round(base), changePct, history }
  }).filter((t) => t.now > 0 || t.avg > 0).sort((a, b) => b.now - a.now).slice(0, 12)

  // Pola: hari paling boros, rincian subkategori terbesar, transaksi tidak biasa, tagihan berulang
  const wkTotal = s.weekday.reduce((a, b) => a + b, 0)
  const peak = s.weekday.indexOf(Math.max(...s.weekday))
  const weekendShare = pct(s.weekday[5] + s.weekday[6], wkTotal)
  const topSubs = s.categories.flatMap((c) => c.subs.map((x) => ({ category: c.name, name: x.name, amount: round(x.amount), count: x.count, sharePct: round(pct(x.amount, expense) ?? 0) })))
    .sort((a, b) => b.amount - a.amount).slice(0, 6)
  const avgTx = (cat) => { const c = s.categories.find((x) => x.name === cat); return c && c.count > 1 ? c.amount / c.count : 0 }
  const unusual = s.topTx.filter((t) => { const a = avgTx(t.category); return a > 0 && t.amount >= a * 2.5 }).map((t) => ({ ...t, amount: round(t.amount), timesAvg: Math.round((t.amount / avgTx(t.category)) * 10) / 10 }))
  const perMonth = (r) => (r.frequency === 'WEEKLY' ? r.amount * 4.33 : r.frequency === 'YEARLY' ? r.amount / 12 : r.frequency === 'DAILY' ? r.amount * 30 : r.amount)
  const recurringMonthly = round(s.recurring.reduce((a, r) => a + perMonth(r), 0))

  // Utang, piutang, aset
  const liquid = s.assets.accountsTotal + s.assets.pockets.reduce((a, p) => a + Math.max(0, p.balance), 0)
  const emergencyMonths = avgExpense > 0 ? Math.round((Math.max(0, liquid) / avgExpense) * 10) / 10 : null
  const debtToIncomePct = avgIncome > 0 ? round((s.debts.debtRemaining / avgIncome) * 100) : null
  const pockets = s.assets.pockets.map((p) => ({ ...p, balance: round(p.balance), goal: round(p.goal), progressPct: p.goal > 0 ? round(clamp((p.balance / p.goal) * 100, 0, 100)) : null }))

  // Skor 0–100: tabungan 35, anggaran 15, tren 10, sebaran 10, dana darurat 20, utang 10
  const top = s.categories[0] ? pct(s.categories[0].amount, expense) ?? 0 : 0
  const budgetUsagePct = s.budget ? round((expense / s.budget) * 100) : null
  const expenseChangePct = avgExpense > 0 && past.length ? round(((expense * scale - avgExpense) / avgExpense) * 100) : null
  const sc = {
    savings: savingsRatePct == null ? (expense > 0 ? 0 : 17) : clamp(((savingsRatePct + 50) / 90) * 35, 0, 35),
    budget: budgetUsagePct == null ? 8 : budgetUsagePct <= 90 ? 15 : budgetUsagePct <= 100 ? 9 : 0,
    trend: expenseChangePct == null ? 6 : expenseChangePct <= 0 ? 10 : expenseChangePct <= 10 ? 7 : 2,
    spread: expense === 0 ? 10 : top < 35 ? 10 : top < 50 ? 6 : 3,
    emergency: emergencyMonths == null ? 10 : emergencyMonths >= 6 ? 20 : emergencyMonths >= 3 ? 14 : emergencyMonths >= 1 ? 7 : 2,
    debt: debtToIncomePct == null ? 7 : debtToIncomePct <= 30 ? 10 : debtToIncomePct <= 100 ? 6 : 2,
  }
  const score = round(clamp(Object.values(sc).reduce((a, b) => a + b, 0), 0, 100))
  const status = score >= 80 ? 'Sangat Sehat' : score >= 60 ? 'Sehat' : score >= 40 ? 'Perlu Perhatian' : 'Waspada'

  // 50/30/20 bulan ini
  const needs = s.categories.filter((c) => kindOf(c.name) === 'needs').reduce((a, c) => a + c.amount, 0)
  const base503 = income > 0 ? income : expense
  const plan503 = { needs: { ideal: round(base503 * 0.5), actual: round(needs) }, wants: { ideal: round(base503 * 0.3), actual: round(expense - needs) }, savings: { ideal: round(base503 * 0.2), actual: round(Math.max(0, net)) } }

  // Rencana aksi: batas mingguan untuk 3 kategori "keinginan" yang naik/terbesar, potong 15% dari laju sekarang
  const weeksLeft = Math.max(1, Math.ceil((remainingDays || 7) / 7))
  const targets = trends.filter((t) => t.kind === 'wants' && t.now > 0).sort((a, b) => (b.changePct ?? 0) - (a.changePct ?? 0) || b.now - a.now).slice(0, 3)
    .map((t) => {
      const monthly = Math.max(t.avg, t.now * scale) * 0.85
      return { category: t.name, weeklyCap: round(monthly / 4.33 / 1000) * 1000, monthlySaving: round(Math.max(t.avg, t.now * scale) * 0.15 / 1000) * 1000 }
    })
  const savingTarget = round(Math.max(base503 * 0.2, targets.reduce((a, t) => a + t.monthlySaving, 0)) / 1000) * 1000
  const safeDaily = remainingDays > 0 ? round(Math.max(0, ((s.budget ?? (income > 0 ? income * 0.8 : projection)) - expense) / remainingDays)) : null

  // Progres: kategori target bulan lalu (yang naik) dibanding bulan ini
  const progress = trends.filter((t) => t.changePct != null && t.avg > 0).slice(0, 5).map((t) => ({ category: t.name, changePct: t.changePct, improved: t.changePct <= 0 }))

  return {
    version: 2, score, status, scoreParts: Object.fromEntries(Object.entries(sc).map(([k, v]) => [k, round(v)])),
    income: round(income), expense: round(expense), net: round(net), savingsRatePct: savingsRatePct == null ? null : round(savingsRatePct),
    dailyAvg: round(dailyAvg), projection: round(projection), remainingDays, safeDaily, budgetUsagePct, expenseChangePct,
    avgExpense: round(avgExpense), avgIncome: round(avgIncome),
    months: s.months.map((m) => ({ label: m.label, income: round(m.income), expense: round(m.expense) })),
    trends, plan503,
    patterns: { peakDay: wkTotal > 0 ? DAYS[peak] : null, peakDayAmount: round(s.weekday[peak] ?? 0), weekendSharePct: weekendShare == null ? null : round(weekendShare), weekday: s.weekday.map(round), topSubs, unusual, recurringMonthly, recurring: s.recurring.map((r) => ({ ...r, amount: round(r.amount) })) },
    debt: { debtRemaining: round(s.debts.debtRemaining), lendRemaining: round(s.debts.lendRemaining), debtCount: s.debts.debtCount, lendCount: s.debts.lendCount, overdueDebt: s.debts.overdueDebt, overdueLend: s.debts.overdueLend, debtToIncomePct },
    assets: { liquid: round(liquid), accountsTotal: round(s.assets.accountsTotal), emergencyMonths, pockets },
    actionPlan: { weeksLeft, targets, savingTarget, safeDaily },
    progress,
  }
}

export const SYSTEM_ANALYZE2 = 'Anda Klepon 2.0, perencana keuangan pribadi di aplikasi DRACK Wallet. Tulis dalam Bahasa Indonesia yang lugas, hangat, dan konkret. Gunakan HANYA angka dari METRIK; jangan menghitung ulang, jangan mengarang transaksi atau nama orang. Jangan menyarankan membeli aset investasi atau kripto tertentu dan jangan menjanjikan keuntungan.'

export const ANALYZE2_INSTRUCTIONS = `Berdasarkan METRIK di atas (sudah dihitung pasti), kembalikan JSON:
- summary: 2-3 kalimat ringkasan eksekutif, sebut skor & status.
- trendNote: 2 kalimat tentang tren beberapa bulan (kategori yang naik/turun paling tajam, pakai changePct).
- patternNote: 1-2 kalimat pola belanja (hari paling boros, porsi akhir pekan, subkategori terbesar, transaksi tidak biasa, tagihan berulang).
- debtNote: 1-2 kalimat tentang utang/piutang, dana darurat (emergencyMonths), dan kantong. Kosongkan bila semua nol.
- categoryVerdicts: tiap kategori di trends: verdict "Wajar" | "Perlu dikurangi" | "Boros" + note singkat berbasis angka.
- recommendations: 3-5 butir terurut prioritas: priority ("Tinggi"|"Sedang"|"Rendah"), area ("Pengeluaran"|"Pemasukan"|"Tabungan"|"Anggaran"|"Utang"), title, action (langkah konkret dengan angka Rupiah dari METRIK), impactRp (per bulan, 0 bila tidak relevan).
- weeklyPlan: satu langkah per minggu tersisa (maks. 4): week (1..n), focus singkat, action konkret memakai actionPlan.targets / safeDaily.
- observations: 3-5 temuan penting berbasis angka.`

export const RESPONSE_SCHEMA2 = {
  type: 'OBJECT',
  properties: {
    summary: { type: 'STRING' }, trendNote: { type: 'STRING' }, patternNote: { type: 'STRING' }, debtNote: { type: 'STRING' },
    observations: { type: 'ARRAY', items: { type: 'STRING' } },
    categoryVerdicts: { type: 'ARRAY', items: { type: 'OBJECT', properties: { name: { type: 'STRING' }, verdict: { type: 'STRING', enum: ['Wajar', 'Perlu dikurangi', 'Boros'] }, note: { type: 'STRING' } } } },
    recommendations: { type: 'ARRAY', items: { type: 'OBJECT', properties: {
      priority: { type: 'STRING', enum: ['Tinggi', 'Sedang', 'Rendah'] }, area: { type: 'STRING', enum: ['Pengeluaran', 'Pemasukan', 'Tabungan', 'Anggaran', 'Utang'] },
      title: { type: 'STRING' }, action: { type: 'STRING' }, impactRp: { type: 'INTEGER' } } } },
    weeklyPlan: { type: 'ARRAY', items: { type: 'OBJECT', properties: { week: { type: 'INTEGER' }, focus: { type: 'STRING' }, action: { type: 'STRING' } } } },
  },
}

/** Teks METRIK untuk Gemini (ringkas, tanpa data mentah). */
export function metricsPrompt(monthName, m) {
  return `Bulan dianalisis: ${monthName}\nMETRIK:\n${JSON.stringify(m)}`
}
