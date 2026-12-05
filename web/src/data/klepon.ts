import { supabase } from '../supabase'
import { debtRemaining, splitSubNote, wealth, type Slice } from '../ledger'
import type { Category, Tx, WalletData } from '../types'

/**
 * Klepon 1.0 — analisis keuangan terstruktur.
 * Angka (skor, proyeksi, 50/30/20, perbandingan bulan lalu) dihitung PASTI di perangkat; Gemini (lewat Cloudflare Worker drack-otp,
 * model sama dengan Android) menulis narasi, penilaian per kategori, dan rekomendasi berprioritas. Bila AI tidak
 * tersedia, analisis berbasis aturan perencana keuangan dipakai dengan struktur yang sama.
 */
export const KLEPON_MODEL = 'gemini-3.5-flash-lite'

// ------------------------------------------------------------------ data masukan
export interface MonthStats {
  monthName: string
  income: number
  expense: number
  slices: Slice[]               // pengeluaran per kategori bulan ini
  incomeSlices?: Slice[]        // pemasukan per kategori bulan ini
  prevSlices?: Slice[]          // pengeluaran per kategori bulan lalu
  prevIncome?: number
  prevExpense?: number
  budget?: number | null        // batas pengeluaran bulanan
  daysInMonth?: number
  daysElapsed?: number          // hari berjalan (bulan ini) atau jumlah hari (bulan lampau)
  topTx?: { note: string; category: string; amount: number }[]
  txCount?: number
}

/** Kumpulkan statistik lengkap satu bulan untuk Klepon. */
export function buildStats(all: Tx[], y: number, m: number, categoryOf: (id: string) => Category, monthName: string, budget: number | null): MonthStats {
  const from = new Date(y, m, 1).getTime(), to = new Date(y, m + 1, 1).getTime()
  const pf = new Date(y, m - 1, 1).getTime()
  const month = all.filter((t) => t.date >= from && t.date < to && !t.isTransfer)
  const prev = all.filter((t) => t.date >= pf && t.date < from && !t.isTransfer)
  const group = (txs: Tx[], type: 'IN' | 'OUT'): Slice[] => {
    const mp = new Map<string, Slice>()
    for (const t of txs) {
      if (t.type !== type) continue
      const c = categoryOf(t.categoryId)
      const s = mp.get(c.id) ?? { id: c.id, name: c.name, color: c.color, icon: c.icon, amount: 0, count: 0 }
      s.amount += t.amount; s.count++; mp.set(c.id, s)
    }
    return [...mp.values()].sort((a, b) => b.amount - a.amount)
  }
  const sum = (txs: Tx[], type: 'IN' | 'OUT') => txs.reduce((s, t) => (t.type === type ? s + t.amount : s), 0)
  const daysInMonth = new Date(y, m + 1, 0).getDate()
  const now = new Date()
  const isCurrent = now.getFullYear() === y && now.getMonth() === m
  return {
    monthName, budget,
    income: sum(month, 'IN'), expense: sum(month, 'OUT'),
    slices: group(month, 'OUT'), incomeSlices: group(month, 'IN'), prevSlices: group(prev, 'OUT'),
    prevIncome: sum(prev, 'IN'), prevExpense: sum(prev, 'OUT'),
    daysInMonth, daysElapsed: isCurrent ? now.getDate() : daysInMonth,
    topTx: month.filter((t) => t.type === 'OUT').sort((a, b) => b.amount - a.amount).slice(0, 3).map((t) => ({ note: t.note || categoryOf(t.categoryId).name, category: categoryOf(t.categoryId).name, amount: t.amount })),
    txCount: month.length,
  }
}

// ------------------------------------------------------------------ Klepon 2.0: masukan teragregasi (angka dihitung di Worker)
/** Ringkasan untuk Klepon 2.0. Sama persis dengan buildKleponInput2() di Android (MainViewModel.kt). Tanpa nama orang utang/piutang. */
export function buildInput2(d: WalletData, y: number, m: number, categoryOf: (id: string) => Category, monthName: string, budget: number | null) {
  const SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des']
  const real = d.txs.filter((t) => !t.isTransfer)
  const months = [5, 4, 3, 2, 1, 0].map((back) => {
    const from = new Date(y, m - back, 1), to = new Date(y, m - back + 1, 1)
    const txs = real.filter((t) => t.date >= from.getTime() && t.date < to.getTime())
    const byCat: Record<string, number> = {}
    let income = 0, expense = 0
    for (const t of txs) {
      if (t.type === 'IN') income += t.amount
      else { expense += t.amount; const n = categoryOf(t.categoryId).name; byCat[n] = (byCat[n] ?? 0) + t.amount }
    }
    return { label: `${SHORT[from.getMonth()]} ${from.getFullYear()}`, income, expense, byCat }
  }).filter((x, i, all) => i === all.length - 1 || x.income > 0 || x.expense > 0 || all.slice(0, i).some((p) => p.income > 0 || p.expense > 0))
  const from = new Date(y, m, 1).getTime(), to = new Date(y, m + 1, 1).getTime()
  const month = real.filter((t) => t.date >= from && t.date < to)
  const out = month.filter((t) => t.type === 'OUT')
  const cats = new Map<string, { name: string; amount: number; count: number; subs: Map<string, { name: string; amount: number; count: number }> }>()
  const weekday = [0, 0, 0, 0, 0, 0, 0]
  for (const t of out) {
    const c = categoryOf(t.categoryId)
    const row = cats.get(c.name) ?? { name: c.name, amount: 0, count: 0, subs: new Map() }
    row.amount += t.amount; row.count++
    const sub = splitSubNote(t, d.subcategories).sub
    if (sub) { const sr = row.subs.get(sub.name) ?? { name: sub.name, amount: 0, count: 0 }; sr.amount += t.amount; sr.count++; row.subs.set(sub.name, sr) }
    cats.set(c.name, row)
    weekday[(new Date(t.date).getDay() + 6) % 7] += t.amount // Senin = 0
  }
  const incomeCats = new Map<string, number>()
  for (const t of month) if (t.type === 'IN') { const n = categoryOf(t.categoryId).name; incomeCats.set(n, (incomeCats.get(n) ?? 0) + t.amount) }
  const recurring = new Map<string, { title: string; amount: number; frequency: string }>()
  for (const t of [...real].sort((a, b) => a.date - b.date)) if (t.isRecurring && t.type === 'OUT') {
    const title = (splitSubNote(t, d.subcategories).rest || categoryOf(t.categoryId).name).slice(0, 40)
    recurring.set(title.toLowerCase(), { title, amount: t.amount, frequency: t.recurringFrequency ?? 'MONTHLY' })
  }
  const now = Date.now()
  const active = d.debts.map((x) => ({ x, rest: debtRemaining(x, d.debtEntries) })).filter((v) => v.rest > 0)
  const sumBy = (type: string) => active.filter((v) => v.x.type === type).reduce((a, v) => a + v.rest, 0)
  const overdue = (type: string) => active.filter((v) => v.x.type === type && v.x.dueDate != null && v.x.dueDate < now).length
  const w = wealth(d.accounts.filter((a) => !a.isArchived), d.pockets, d.txs)
  const daysInMonth = new Date(y, m + 1, 0).getDate()
  const today = new Date()
  return {
    monthName, budget, daysInMonth,
    daysElapsed: today.getFullYear() === y && today.getMonth() === m ? today.getDate() : daysInMonth,
    months,
    categories: [...cats.values()].sort((a, b) => b.amount - a.amount).map((c) => ({ name: c.name, amount: c.amount, count: c.count, subs: [...c.subs.values()].sort((a, b) => b.amount - a.amount) })),
    incomeCats: [...incomeCats].map(([name, amount]) => ({ name, amount })).sort((a, b) => b.amount - a.amount),
    weekday,
    topTx: [...out].sort((a, b) => b.amount - a.amount).slice(0, 5).map((t) => ({ note: (splitSubNote(t, d.subcategories).rest || categoryOf(t.categoryId).name).slice(0, 40), category: categoryOf(t.categoryId).name, amount: t.amount })),
    recurring: [...recurring.values()].slice(0, 15),
    debts: { debtRemaining: sumBy('DEBT'), lendRemaining: sumBy('LEND'), debtCount: active.filter((v) => v.x.type === 'DEBT').length, lendCount: active.filter((v) => v.x.type === 'LEND').length, overdueDebt: overdue('DEBT'), overdueLend: overdue('LEND') },
    assets: { accountsTotal: w.accounts, pockets: d.pockets.map((p) => ({ name: p.name, balance: w.pocketBalances.get(p.id) ?? 0, goal: p.goal })) },
  }
}
export type KleponInput2 = ReturnType<typeof buildInput2>

/** Metrik Klepon 2.0 dari Worker (lihat otp-worker/src/klepon2.js computeV2). */
export interface MetricsV2 {
  version: 2; score: number; status: Metrics['status']; scoreParts: Record<string, number>
  months: { label: string; income: number; expense: number }[]
  trends: { name: string; kind: 'needs' | 'wants'; now: number; avg: number; changePct: number | null; history: number[] }[]
  patterns: { peakDay: string | null; peakDayAmount: number; weekendSharePct: number | null; weekday: number[]; topSubs: { category: string; name: string; amount: number; count: number; sharePct: number }[]; unusual: { note: string; category: string; amount: number; timesAvg: number }[]; recurringMonthly: number; recurring: { title: string; amount: number; frequency: string }[] }
  debt: { debtRemaining: number; lendRemaining: number; debtCount: number; lendCount: number; overdueDebt: number; overdueLend: number; debtToIncomePct: number | null }
  assets: { liquid: number; accountsTotal: number; emergencyMonths: number | null; pockets: { name: string; balance: number; goal: number; progressPct: number | null }[] }
  actionPlan: { weeksLeft: number; targets: { category: string; weeklyCap: number; monthlySaving: number }[]; savingTarget: number; safeDaily: number | null }
  progress: { category: string; changePct: number; improved: boolean }[]
}
export interface KleponV2 { metrics: MetricsV2; trendNote: string; patternNote: string; debtNote: string; weeklyPlan: { week: number; focus: string; action: string }[] }

// ------------------------------------------------------------------ hasil
export type Verdict = 'Wajar' | 'Perlu dikurangi' | 'Boros'
export type Priority = 'Tinggi' | 'Sedang' | 'Rendah'
export type Area = 'Pengeluaran' | 'Pemasukan' | 'Tabungan' | 'Anggaran'
export interface CategoryRow { name: string; amount: number; share: number; change: number | null; verdict: Verdict; note: string; kind: 'needs' | 'wants' }
export interface Recommendation { priority: Priority; area: Area; title: string; action: string; impactRp: number }
export interface Metrics {
  net: number; savingsRatePct: number | null; score: number; status: 'Sangat Sehat' | 'Sehat' | 'Perlu Perhatian' | 'Waspada'
  dailyAvg: number; projection: number; safeDaily: number | null; remainingDays: number
  budgetUsagePct: number | null; expenseChangePct: number | null; incomeChangePct: number | null
  plan: { needs: { ideal: number; actual: number }; wants: { ideal: number; actual: number }; savings: { ideal: number; actual: number } }
}
export interface KleponReport {
  metrics: Metrics
  summary: string
  incomeNote: string
  expenseNote: string
  income: { name: string; amount: number; share: number }[]
  categories: CategoryRow[]
  recommendations: Recommendation[]
  observations: string[]
  source: 'ai' | 'local'
  monthName: string
  v2?: KleponV2
}

const idr = (v: number) => (v < 0 ? '-Rp ' : 'Rp ') + Math.abs(Math.round(v)).toLocaleString('id-ID')
const pctOf = (part: number, total: number) => (total > 0 ? (part / total) * 100 : 0)
const clamp = (v: number, lo: number, hi: number) => Math.max(lo, Math.min(hi, v))

/** Kategori kebutuhan pokok (50) vs keinginan (30) — berdasarkan nama kategori. */
const NEEDS = /makan|minum|groceri|belanja harian|sembako|transport|bensin|bbm|parkir|tol|tagihan|listrik|air|pdam|internet|pulsa|telepon|sewa|kos|kontrakan|rumah|cicilan|kpr|kredit|kesehatan|obat|dokter|bpjs|asuransi|pendidikan|sekolah|kuliah|anak|pajak|zakat|utilit/i
const kindOf = (name: string): 'needs' | 'wants' => (NEEDS.test(name) ? 'needs' : 'wants')

/** Metrik pasti (tidak bergantung AI). */
export function computeMetrics(s: MonthStats): Metrics {
  const net = s.income - s.expense
  const savingsRatePct = s.income > 0 ? (net / s.income) * 100 : null
  const days = Math.max(1, s.daysElapsed ?? 30), dim = s.daysInMonth ?? 30
  const remainingDays = Math.max(0, dim - days)
  const dailyAvg = s.expense / days
  const projection = remainingDays > 0 ? s.expense + dailyAvg * remainingDays : s.expense
  const cap = s.budget && s.budget > 0 ? s.budget : s.income > 0 ? s.income * 0.8 : null
  const safeDaily = cap != null && remainingDays > 0 ? Math.max(0, (cap - s.expense) / remainingDays) : null
  const budgetUsagePct = s.budget && s.budget > 0 ? (s.expense / s.budget) * 100 : null
  const expenseChangePct = s.prevExpense && s.prevExpense > 0 ? ((s.expense - s.prevExpense) / s.prevExpense) * 100 : null
  const incomeChangePct = s.prevIncome && s.prevIncome > 0 ? ((s.income - s.prevIncome) / s.prevIncome) * 100 : null
  const top = s.slices[0] ? pctOf(s.slices[0].amount, s.expense) : 0
  // Skor 0–100: tabungan (50) + anggaran (20) + tren (15) + sebaran pengeluaran (15)
  const sScore = savingsRatePct == null ? (s.expense > 0 ? 0 : 25) : clamp(((savingsRatePct + 50) / 90) * 50, 0, 50)
  const bScore = budgetUsagePct == null ? 10 : budgetUsagePct <= 90 ? 20 : budgetUsagePct <= 100 ? 12 : 0
  const tScore = expenseChangePct == null ? 10 : expenseChangePct <= 0 ? 15 : expenseChangePct <= 10 ? 10 : 3
  const cScore = s.expense === 0 ? 15 : top < 35 ? 15 : top < 50 ? 9 : 4
  const score = Math.round(clamp(sScore + bScore + tScore + cScore, 0, 100))
  const status = score >= 80 ? 'Sangat Sehat' : score >= 60 ? 'Sehat' : score >= 40 ? 'Perlu Perhatian' : 'Waspada'
  const needs = s.slices.filter((x) => kindOf(x.name) === 'needs').reduce((a, x) => a + x.amount, 0)
  const wants = s.expense - needs
  const base = s.income > 0 ? s.income : s.expense
  return {
    net, savingsRatePct, score, status, dailyAvg, projection, safeDaily, remainingDays, budgetUsagePct, expenseChangePct, incomeChangePct,
    plan: { needs: { ideal: base * 0.5, actual: needs }, wants: { ideal: base * 0.3, actual: wants }, savings: { ideal: base * 0.2, actual: Math.max(0, net) } },
  }
}

function categoryRows(s: MonthStats): CategoryRow[] {
  const prev = new Map((s.prevSlices ?? []).map((x) => [x.name, x.amount]))
  return s.slices.slice(0, 8).map((x) => {
    const share = pctOf(x.amount, s.expense)
    const p = prev.get(x.name)
    const change = p && p > 0 ? ((x.amount - p) / p) * 100 : null
    const kind = kindOf(x.name)
    const verdict: Verdict = (kind === 'wants' && share >= 25) || (change != null && change >= 50 && x.amount > 100_000) ? 'Boros'
      : (kind === 'wants' && share >= 15) || (change != null && change >= 20) ? 'Perlu dikurangi' : 'Wajar'
    const note = `${x.count} transaksi, rata-rata ${idr(x.amount / Math.max(1, x.count))} per transaksi.`
    return { name: x.name, amount: x.amount, share, change, verdict, note, kind }
  })
}

/** Teks data lengkap untuk prompt & obrolan. */
export function statsText(s: MonthStats, m = computeMetrics(s)) {
  const rows = categoryRows(s)
  const lines = [
    `Bulan: ${s.monthName} (hari ke-${s.daysElapsed ?? '-'} dari ${s.daysInMonth ?? '-'})`,
    `Pemasukan: ${idr(s.income)}${m.incomeChangePct != null ? ` (${m.incomeChangePct >= 0 ? '+' : ''}${m.incomeChangePct.toFixed(0)}% vs bulan lalu)` : ''}`,
    `Pengeluaran: ${idr(s.expense)}${m.expenseChangePct != null ? ` (${m.expenseChangePct >= 0 ? '+' : ''}${m.expenseChangePct.toFixed(0)}% vs bulan lalu)` : ''}`,
    `Arus kas bersih: ${idr(m.net)} · rasio tabungan: ${m.savingsRatePct == null ? '-' : m.savingsRatePct.toFixed(0) + '%'}`,
    `Rata-rata pengeluaran harian: ${idr(m.dailyAvg)} · proyeksi akhir bulan: ${idr(m.projection)}`,
    s.budget ? `Batas pengeluaran bulanan: ${idr(s.budget)} (terpakai ${m.budgetUsagePct?.toFixed(0)}%)` : 'Batas pengeluaran bulanan: belum diatur',
    m.safeDaily != null ? `Jatah aman per hari sisa bulan: ${idr(m.safeDaily)}` : '',
    `Skor kesehatan (dihitung): ${m.score}/100, ${m.status}`,
    `50/30/20: kebutuhan ${idr(m.plan.needs.actual)} (ideal ${idr(m.plan.needs.ideal)}), keinginan ${idr(m.plan.wants.actual)} (ideal ${idr(m.plan.wants.ideal)}), tabungan ${idr(m.plan.savings.actual)} (ideal ${idr(m.plan.savings.ideal)})`,
    'Sumber pemasukan:',
    ...((s.incomeSlices ?? []).slice(0, 5).map((x) => `- ${x.name}: ${idr(x.amount)} (${pctOf(x.amount, s.income).toFixed(0)}%)`)),
    'Pengeluaran per kategori:',
    ...(rows.length ? rows.map((r) => `- ${r.name} [${r.kind === 'needs' ? 'kebutuhan' : 'keinginan'}]: ${idr(r.amount)} (${r.share.toFixed(1)}%), ${r.change == null ? 'tanpa data bulan lalu' : `${r.change >= 0 ? 'naik' : 'turun'} ${Math.abs(r.change).toFixed(0)}% vs bulan lalu`}, ${r.note}`) : ['- tidak ada pengeluaran']),
    (s.topTx?.length ? 'Transaksi terbesar: ' + s.topTx.map((t) => `${t.note} (${t.category}) ${idr(t.amount)}`).join('; ') : ''),
  ]
  return lines.filter(Boolean).join('\n')
}

// ------------------------------------------------------------------ analisis lokal (aturan)
export function localReport(s: MonthStats): KleponReport {
  const m = computeMetrics(s)
  const rows = categoryRows(s)
  const recs: Recommendation[] = []
  const worst = rows.filter((r) => r.verdict !== 'Wajar').sort((a, b) => b.amount - a.amount)
  for (const r of worst.slice(0, 2)) {
    const cut = Math.round(r.amount * (r.verdict === 'Boros' ? 0.3 : 0.15) / 1000) * 1000
    recs.push({ priority: r.verdict === 'Boros' ? 'Tinggi' : 'Sedang', area: 'Pengeluaran', title: `Kurangi ${r.name}`,
      action: `Pasang batas kategori ${r.name} sekitar ${idr(r.amount - cut)} per bulan dan catat setiap transaksinya.`, impactRp: cut })
  }
  if (!s.budget) recs.push({ priority: 'Tinggi', area: 'Anggaran', title: 'Atur batas pengeluaran bulanan',
    action: `Tetapkan batas sekitar ${idr(Math.round((s.income > 0 ? s.income * 0.8 : s.expense) / 10000) * 10000)} di menu Akun agar jatah harian terpantau.`, impactRp: 0 })
  else if ((m.budgetUsagePct ?? 0) > 90) recs.push({ priority: 'Tinggi', area: 'Anggaran', title: 'Anggaran hampir habis',
    action: `Batasi pengeluaran harian maksimal ${idr(m.safeDaily ?? 0)} sampai akhir bulan.`, impactRp: Math.max(0, Math.round(m.projection - (s.budget ?? 0))) })
  const gap = Math.round(m.plan.savings.ideal - m.plan.savings.actual)
  if (s.income > 0 && gap > 0) recs.push({ priority: m.net < 0 ? 'Tinggi' : 'Sedang', area: 'Tabungan', title: 'Sisihkan tabungan di awal bulan',
    action: `Pindahkan ${idr(m.plan.savings.ideal)} (20% pemasukan) ke kantong tabungan begitu gaji masuk; saat ini kurang ${idr(gap)}.`, impactRp: gap })
  if ((s.incomeSlices?.length ?? 0) <= 1 && s.income > 0) recs.push({ priority: 'Rendah', area: 'Pemasukan', title: 'Tambah sumber pemasukan',
    action: 'Pemasukan hanya dari satu sumber. Pertimbangkan pemasukan tambahan agar arus kas lebih tahan guncangan.', impactRp: 0 })
  if (!recs.length) recs.push({ priority: 'Rendah', area: 'Tabungan', title: 'Pertahankan kebiasaan baik',
    action: 'Arus kas sehat. Alokasikan surplus ke dana darurat hingga setara 3–6 bulan pengeluaran.', impactRp: Math.max(0, Math.round(m.net * 0.5)) })
  const top = rows[0]
  const obs: string[] = []
  if (top) obs.push(`Pengeluaran terbesar: ${top.name} ${idr(top.amount)} (${top.share.toFixed(0)}% dari total).`)
  if (m.expenseChangePct != null) obs.push(`Total pengeluaran ${m.expenseChangePct >= 0 ? 'naik' : 'turun'} ${Math.abs(m.expenseChangePct).toFixed(0)}% dibanding bulan lalu.`)
  if (m.remainingDays > 0) obs.push(`Dengan laju ${idr(m.dailyAvg)}/hari, pengeluaran akhir bulan diproyeksikan ${idr(m.projection)}.`)
  if (s.topTx?.[0]) obs.push(`Transaksi terbesar: ${s.topTx[0].note} ${idr(s.topTx[0].amount)}.`)
  const income = (s.incomeSlices ?? []).slice(0, 5).map((x) => ({ name: x.name, amount: x.amount, share: pctOf(x.amount, s.income) }))
  return {
    metrics: m, monthName: s.monthName, source: 'local', income, categories: rows, observations: obs,
    recommendations: recs.sort((a, b) => ['Tinggi', 'Sedang', 'Rendah'].indexOf(a.priority) - ['Tinggi', 'Sedang', 'Rendah'].indexOf(b.priority)).slice(0, 5),
    summary: m.net >= 0
      ? `Keuangan ${s.monthName} berstatus ${m.status} (skor ${m.score}/100) dengan surplus ${idr(m.net)}${m.savingsRatePct != null ? ` atau ${m.savingsRatePct.toFixed(0)}% dari pemasukan` : ''}.`
      : `Keuangan ${s.monthName} berstatus ${m.status} (skor ${m.score}/100): pengeluaran melebihi pemasukan sebesar ${idr(-m.net)}.`,
    incomeNote: s.income > 0 ? `Pemasukan ${idr(s.income)} dari ${income.length} sumber${m.incomeChangePct != null ? `, ${m.incomeChangePct >= 0 ? 'naik' : 'turun'} ${Math.abs(m.incomeChangePct).toFixed(0)}% dari bulan lalu` : ''}.` : 'Belum ada pemasukan tercatat bulan ini.',
    expenseNote: s.expense > 0 ? `Kebutuhan pokok ${idr(m.plan.needs.actual)} dan keinginan ${idr(m.plan.wants.actual)}; ${worst.length ? `${worst.length} kategori perlu perhatian.` : 'semua kategori dalam batas wajar.'}` : 'Belum ada pengeluaran tercatat bulan ini.',
  }
}

// ------------------------------------------------------------------ Gemini (Cloudflare Worker drack-otp)
const withTimeout = <T,>(p: Promise<T>, ms: number) => Promise.race([p, new Promise<never>((_, rej) => setTimeout(() => rej(new Error('timeout')), ms))])

export class KleponError extends Error {}

const KLEPON_URL = '/api/klepon' // proxy drack.site/api (web/functions)

/** Klepon di server: Cloudflare Worker (Gemini, khusus pengguna login, batas harian per akun). */
async function callKlepon<T>(body: Record<string, unknown>): Promise<T> {
  const token = supabase ? (await supabase.auth.getSession()).data.session?.access_token : undefined
  if (!token) throw new KleponError('Masuk untuk memakai Klepon.')
  const res = await withTimeout(fetch(KLEPON_URL, { method: 'POST', headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' }, body: JSON.stringify(body) }), 45_000)
  const j = await res.json().catch(() => null)
  if (!res.ok) throw new KleponError(j?.error?.message || 'Klepon sedang tidak dapat dihubungi. Coba lagi nanti.')
  return j as T
}

export interface Receipt { merchant: string; total: number; date: string; category: string; items: string[] }

/** Kecilkan foto nota (sisi terpanjang 1280px, JPEG) agar muat batas Worker (~450KB) dan hemat kuota. */
export async function shrinkReceipt(file: File): Promise<string> {
  const bmp = await createImageBitmap(file)
  const k = Math.min(1, 1280 / Math.max(bmp.width, bmp.height))
  const c = document.createElement('canvas'); c.width = Math.round(bmp.width * k); c.height = Math.round(bmp.height * k)
  c.getContext('2d')!.drawImage(bmp, 0, 0, c.width, c.height); bmp.close()
  for (const q of [0.8, 0.65, 0.5, 0.35]) {
    const url = c.toDataURL('image/jpeg', q), b64 = url.slice(url.indexOf(',') + 1)
    if (b64.length <= 560_000) return b64
  }
  throw new KleponError('Foto terlalu besar. Coba foto lebih dekat.')
}

/** Scan nota lewat Worker (Gemini). Memakai kuota Klepon pengguna. */
export async function scanReceipt(file: File): Promise<Receipt> {
  if (!/^image\//.test(file.type)) throw new KleponError('Pilih file foto (JPEG/PNG/WebP).')
  const image = await shrinkReceipt(file)
  return (await callKlepon<{ receipt: Receipt }>({ mode: 'receipt', image, mime: 'image/jpeg' })).receipt
}

type AiJson = { trendNote?: string; patternNote?: string; debtNote?: string; weeklyPlan?: { week: number; focus: string; action: string }[]; summary?: string; incomeNote?: string; expenseNote?: string; observations?: string[]; categoryVerdicts?: { name: string; verdict: Verdict; note: string }[]; recommendations?: Recommendation[] }
function mergeAi(local: KleponReport, j: AiJson): KleponReport {
  const verdicts = new Map((j.categoryVerdicts ?? []).map((v) => [String(v.name).toLowerCase(), v]))
  const recs = (j.recommendations ?? []).filter((r) => r?.title && r?.action).slice(0, 5)
    .map((r) => ({ ...r, impactRp: Math.max(0, Math.round(Number(r.impactRp) || 0)) }))
    .sort((a, b) => ['Tinggi', 'Sedang', 'Rendah'].indexOf(a.priority) - ['Tinggi', 'Sedang', 'Rendah'].indexOf(b.priority))
  return {
    ...local, source: 'ai',
    summary: j.summary || local.summary, incomeNote: j.incomeNote || local.incomeNote, expenseNote: j.expenseNote || local.expenseNote,
    observations: j.observations?.length ? j.observations.slice(0, 4) : local.observations,
    categories: local.categories.map((c) => { const v = verdicts.get(c.name.toLowerCase()); return v ? { ...c, verdict: v.verdict, note: v.note || c.note } : c }),
    recommendations: recs.length ? recs : local.recommendations,
  }
}

export async function analyze(s: MonthStats, input2?: KleponInput2): Promise<KleponReport> {
  const local = localReport(s)
  if (s.income === 0 && s.expense === 0 || !kleponAiAvailable()) return local
  try {
    if (input2) {
      const r = await callKlepon<{ metrics: MetricsV2; report: AiJson | null }>({ mode: 'analyze2', input: input2 })
      return withV2(r.report ? mergeAi(local, r.report) : local, r.metrics, r.report)
    }
    return mergeAi(local, (await callKlepon<{ report: AiJson }>({ mode: 'analyze', stats: statsText(s, local.metrics) })).report)
  } catch (e) { console.warn('Klepon AI tidak tersedia, memakai analisis lokal', e); return local }
}

/** Gabungkan metrik pasti v2 (skor baru, tren, pola, utang, rencana) ke laporan. */
function withV2(base: KleponReport, mv: MetricsV2, j: AiJson | null): KleponReport {
  if (mv?.version !== 2) return base
  const t0 = mv.trends.filter((t) => t.changePct != null).sort((a, b) => (b.changePct ?? 0) - (a.changePct ?? 0))[0]
  const plan = (j?.weeklyPlan ?? []).filter((w) => w?.action).slice(0, 4)
  return {
    ...base,
    metrics: { ...base.metrics, score: mv.score, status: mv.status },
    v2: {
      metrics: mv,
      trendNote: j?.trendNote || (t0 ? `${t0.name} ${t0.changePct! >= 0 ? 'naik' : 'turun'} ${Math.abs(t0.changePct!)}% dibanding rata-rata bulan sebelumnya.` : ''),
      patternNote: j?.patternNote || (mv.patterns.peakDay ? `Belanja paling besar di hari ${mv.patterns.peakDay}${mv.patterns.weekendSharePct != null ? `; akhir pekan ${mv.patterns.weekendSharePct}% dari pengeluaran` : ''}.` : ''),
      debtNote: j?.debtNote || '',
      weeklyPlan: plan.length ? plan : mv.actionPlan.targets.map((t, i) => ({ week: i + 1, focus: t.category, action: `Batasi ${t.category} maksimal ${idr(t.weeklyCap)} per minggu (hemat ±${idr(t.monthlySaving)}/bulan).` })),
    },
  }
}

/** Sesi tanya-jawab lanjutan dengan konteks data bulan terpilih. */
export interface KleponChat { send(q: string): Promise<string> }

export function startChat(s: MonthStats): KleponChat | null {
  if (!kleponAiAvailable()) return null
  const stats = statsText(s)
  const history: { role: 'user' | 'model'; text: string }[] = []
  return {
    async send(q) {
      const r = await callKlepon<{ answer: string }>({ mode: 'chat', stats, question: q, history })
      history.push({ role: 'user', text: q }, { role: 'model', text: r.answer })
      return r.answer
    },
  }
}

export async function ask(chat: KleponChat, q: string): Promise<string> {
  return (await chat.send(q)).trim()
}

/** true bila Klepon AI (bukan analisis lokal) bisa dipakai di website. */
export const kleponAiAvailable = () => Boolean(supabase)
