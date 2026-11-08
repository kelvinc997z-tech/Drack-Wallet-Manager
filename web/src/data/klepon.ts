import { getAI, getGenerativeModel, GoogleAIBackend, Schema, type GenerativeModel } from 'firebase/ai'
import { app, auth, hasAppCheck, OTP_API_URL } from '../firebase'
import type { Slice } from '../ledger'
import type { Category, Tx } from '../types'

/**
 * Klepon 1.0 — analisis keuangan terstruktur.
 * Angka (skor, proyeksi, 50/30/20, perbandingan bulan lalu) dihitung PASTI di perangkat; Gemini (Firebase AI Logic,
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
    `Skor kesehatan (dihitung): ${m.score}/100 — ${m.status}`,
    `50/30/20 — kebutuhan ${idr(m.plan.needs.actual)} (ideal ${idr(m.plan.needs.ideal)}), keinginan ${idr(m.plan.wants.actual)} (ideal ${idr(m.plan.wants.ideal)}), tabungan ${idr(m.plan.savings.actual)} (ideal ${idr(m.plan.savings.ideal)})`,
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

// ------------------------------------------------------------------ Gemini
const reportSchema = Schema.object({
  properties: {
    summary: Schema.string(),
    incomeNote: Schema.string(),
    expenseNote: Schema.string(),
    observations: Schema.array({ items: Schema.string() }),
    categoryVerdicts: Schema.array({ items: Schema.object({ properties: {
      name: Schema.string(), verdict: Schema.enumString({ enum: ['Wajar', 'Perlu dikurangi', 'Boros'] }), note: Schema.string(),
    } }) }),
    recommendations: Schema.array({ items: Schema.object({ properties: {
      priority: Schema.enumString({ enum: ['Tinggi', 'Sedang', 'Rendah'] }),
      area: Schema.enumString({ enum: ['Pengeluaran', 'Pemasukan', 'Tabungan', 'Anggaran'] }),
      title: Schema.string(), action: Schema.string(), impactRp: Schema.integer(),
    } }) }),
  },
})

let ai: ReturnType<typeof getAI> | null = null
function model(json: boolean, system?: string): GenerativeModel | null {
  // Project mewajibkan App Check untuk Gemini: tanpa App Check web, langsung pakai analisis lokal
  if (!app || !hasAppCheck) return null
  ai ??= getAI(app, { backend: new GoogleAIBackend(), useLimitedUseAppCheckTokens: true })
  return getGenerativeModel(ai, {
    model: KLEPON_MODEL,
    ...(system ? { systemInstruction: system } : {}),
    generationConfig: json ? { responseMimeType: 'application/json', responseSchema: reportSchema, temperature: 0.35 } : { temperature: 0.6, maxOutputTokens: 800 },
  })
}

const withTimeout = <T,>(p: Promise<T>, ms: number) => Promise.race([p, new Promise<never>((_, rej) => setTimeout(() => rej(new Error('timeout')), ms))])

/** Jalur cadangan tanpa App Check: Klepon lewat Worker DRACK (Gemini di server, khusus pengguna login). */
const workerReady = () => !hasAppCheck && !!OTP_API_URL && !!auth?.currentUser
export class KleponError extends Error {}

async function callWorker<T>(body: Record<string, unknown>): Promise<T> {
  const u = auth?.currentUser
  if (!u) throw new KleponError('Masuk untuk memakai Klepon.')
  const res = await withTimeout(fetch(OTP_API_URL + '/klepon', {
    method: 'POST', credentials: 'omit', referrerPolicy: 'no-referrer',
    headers: { Authorization: `Bearer ${await u.getIdToken()}`, 'Content-Type': 'application/json' }, body: JSON.stringify(body),
  }), 45_000)
  const j = await res.json().catch(() => ({})) as { error?: { message?: string } } & T
  if (!res.ok) throw new KleponError(j.error?.message || 'Klepon sedang tidak dapat dihubungi. Coba lagi nanti.')
  return j
}

type AiJson = { summary?: string; incomeNote?: string; expenseNote?: string; observations?: string[]; categoryVerdicts?: { name: string; verdict: Verdict; note: string }[]; recommendations?: Recommendation[] }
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

export async function analyze(s: MonthStats): Promise<KleponReport> {
  const local = localReport(s)
  if (s.income === 0 && s.expense === 0) return local
  if (workerReady()) {
    try { return mergeAi(local, (await callWorker<{ report: AiJson }>({ mode: 'analyze', stats: statsText(s, local.metrics) })).report) }
    catch (e) { console.warn('Klepon (Worker) tidak tersedia, memakai analisis lokal', e); return local }
  }
  const m = model(true)
  if (!m) return local
  try {
    const prompt = `Anda Klepon 1.0, perencana keuangan pribadi di aplikasi DRACK Wallet. Analisis data berikut dalam Bahasa Indonesia yang lugas dan konkret. Gunakan HANYA angka dari data; jangan mengarang transaksi.

${statsText(s, local.metrics)}

Kembalikan:
- summary: 2-3 kalimat ringkasan eksekutif (sebut skor & status).
- incomeNote: 1-2 kalimat analisis pemasukan (sumber, tren, ketergantungan).
- expenseNote: 1-2 kalimat analisis pengeluaran (kebutuhan vs keinginan, tren).
- categoryVerdicts: untuk tiap kategori pengeluaran di data, verdict Wajar/Perlu dikurangi/Boros + note singkat berbasis angka.
- recommendations: 3-5 rekomendasi terurut prioritas; tiap butir punya area (Pengeluaran/Pemasukan/Tabungan/Anggaran), title singkat, action berupa langkah konkret dengan angka Rupiah, dan impactRp = estimasi rupiah yang dihemat/ditambah per bulan (0 bila tidak relevan).
- observations: 3-4 temuan penting berbasis angka.`
    const res = await withTimeout(m.generateContent(prompt), 30_000)
    return mergeAi(local, JSON.parse(res.response.text()) as AiJson)
  } catch (e) {
    console.warn('Klepon AI tidak tersedia, memakai analisis lokal', e)
    return local
  }
}

/** Sesi tanya-jawab lanjutan dengan konteks data bulan terpilih (Firebase AI Logic, atau Worker bila tanpa App Check). */
export interface KleponChat { send(q: string): Promise<string> }

export function startChat(s: MonthStats): KleponChat | null {
  if (workerReady()) {
    const stats = statsText(s)
    const history: { role: 'user' | 'model'; text: string }[] = []
    return {
      async send(q) {
        const r = await callWorker<{ answer: string }>({ mode: 'chat', stats, question: q, history })
        history.push({ role: 'user', text: q }, { role: 'model', text: r.answer })
        return r.answer
      },
    }
  }
  const m = model(false, `Anda Klepon 1.0, asisten keuangan pribadi di aplikasi DRACK Wallet. Jawab dalam Bahasa Indonesia, singkat (maks. 5 kalimat atau 5 butir), ramah, konkret dengan angka Rupiah dari data pengguna berikut. Jangan mengarang transaksi. Bila ditanya di luar keuangan pribadi, arahkan kembali dengan sopan. Jangan memberi saran membeli aset investasi tertentu.\n\n${statsText(s)}`)
  if (!m) return null
  const chat = m.startChat()
  return { async send(q) { const res = await withTimeout(chat.sendMessage(q), 30_000); return res.response.text().trim() } }
}

export async function ask(chat: KleponChat, q: string): Promise<string> {
  return (await chat.send(q)).trim()
}

/** true bila Klepon AI (bukan analisis lokal) bisa dipakai di website. */
export const kleponAiAvailable = () => hasAppCheck || workerReady()
