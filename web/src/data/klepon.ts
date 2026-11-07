import { getAI, getGenerativeModel, GoogleAIBackend, Schema, type ChatSession, type GenerativeModel } from 'firebase/ai'
import { app, hasAppCheck } from '../firebase'
import type { Slice } from '../ledger'

/**
 * Klepon 1.0 — analisis kesehatan keuangan dengan Gemini lewat Firebase AI Logic (sama dengan aplikasi Android:
 * model & format JSON identik). Bila AI tidak tersedia (offline, kuota, App Check), memakai analisis lokal
 * berbasis standar perencana keuangan sehingga pengguna selalu mendapat laporan.
 */
export const KLEPON_MODEL = 'gemini-3.5-flash-lite'

export interface KleponReport {
  healthStatus: string
  savingsRate: string
  summary: string
  topCategoryObservations: string[]
  recommendations: string[]
  source: 'ai' | 'local'
}

export interface MonthStats { monthName: string; income: number; expense: number; slices: Slice[]; budget?: number | null; prevExpense?: number }

const idr = (v: number) => 'Rp ' + Math.round(v).toLocaleString('id-ID')
const pct = (part: number, total: number) => (total > 0 ? (part / total) * 100 : 0)

const reportSchema = Schema.object({
  properties: {
    healthStatus: Schema.enumString({ enum: ['Sangat Sehat', 'Sehat', 'Perlu Perhatian', 'Waspada'] }),
    savingsRate: Schema.string(),
    summary: Schema.string(),
    topCategoryObservations: Schema.array({ items: Schema.string() }),
    recommendations: Schema.array({ items: Schema.string() }),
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
    generationConfig: json ? { responseMimeType: 'application/json', responseSchema: reportSchema, temperature: 0.4 } : { temperature: 0.6, maxOutputTokens: 700 },
  })
}

export function statsText(s: MonthStats) {
  const top = s.slices.slice(0, 5).map((x) => `- ${x.name}: ${idr(x.amount)} (${pct(x.amount, s.expense).toFixed(1)}%, ${x.count} transaksi)`).join('\n')
  return [
    `Bulan: ${s.monthName}`,
    `Pemasukan: ${idr(s.income)}`,
    `Pengeluaran: ${idr(s.expense)}`,
    `Arus kas: ${idr(s.income - s.expense)}`,
    s.prevExpense != null ? `Pengeluaran bulan lalu: ${idr(s.prevExpense)}` : '',
    s.budget ? `Batas pengeluaran bulanan: ${idr(s.budget)}` : '',
    'Kategori pengeluaran terbesar:',
    top || 'Tidak ada data pengeluaran tercatat.',
  ].filter(Boolean).join('\n')
}

/** Analisis lokal (tanpa jaringan) — logika sama dengan generateLocalFinancialHealthReport di Android. */
export function localReport(s: MonthStats): KleponReport {
  const net = s.income - s.expense
  const savingsRate = s.income > 0
    ? (() => { const p = Math.trunc((net / s.income) * 100); return p >= 0 ? `${p}% surplus` : `${Math.abs(p)}% defisit` })()
    : s.expense > 0 ? 'Defisit 100%' : '0%'
  const healthStatus = net > 0 && s.expense <= s.income * 0.7 ? 'Sangat Sehat' : net > 0 ? 'Sehat' : net === 0 || s.expense <= s.income * 1.1 ? 'Perlu Perhatian' : 'Waspada'
  const top = s.slices[0], second = s.slices[1]
  const obs: string[] = []
  if (top) obs.push(`Pos pengeluaran terbesar adalah ${top.name} (${pct(top.amount, s.expense).toFixed(1)}% total pengeluaran).`)
  obs.push(net >= 0 ? `Arus kas bulan ${s.monthName} positif, Anda berhasil menyisihkan surplus keuangan.` : `Pengeluaran melebihi pemasukan bulan ini sebesar ${idr(Math.abs(net))}.`)
  if (second) obs.push(`Kategori kedua tertinggi adalah ${second.name} (${idr(second.amount)}).`)
  const recs: string[] = []
  if (top) recs.push(`Evaluasi pos '${top.name}' dan buat batas pengeluaran kategori bulanan.`)
  recs.push(net < 0 ? 'Terapkan prinsip alokasi 50/30/20 untuk memprioritaskan kebutuhan pokok dan merem belanja sekunder.' : 'Alokasikan minimal 20% dari surplus kas bulan ini ke dana darurat atau tabungan kantong.')
  recs.push('Pertahankan pencatatan transaksi secara rutin di DRACK Wallet agar arus kas tetap terukur.')
  const summary = net >= 0
    ? `Kondisi finansial bulan ${s.monthName} tergolong ${healthStatus} dengan rasio tabungan ${savingsRate}. Arus kas positif menunjukkan disiplin anggaran yang baik.`
    : `Kondisi finansial bulan ${s.monthName} ${healthStatus} karena total pengeluaran melampaui pemasukan (${savingsRate}). Diperlukan penyesuaian belanja pada kategori prioritas.`
  return { healthStatus, savingsRate, summary, topCategoryObservations: obs, recommendations: recs, source: 'local' }
}

const withTimeout = <T,>(p: Promise<T>, ms: number) => Promise.race([p, new Promise<never>((_, rej) => setTimeout(() => rej(new Error('timeout')), ms))])

export async function analyze(s: MonthStats): Promise<KleponReport> {
  const m = model(true)
  if (!m || (s.income === 0 && s.expense === 0)) return localReport(s)
  try {
    const prompt = `Anda Klepon 1.0, asisten keuangan pribadi DRACK Wallet. Analisis data berikut dalam Bahasa Indonesia yang ringkas dan konkret (pakai angka Rupiah dari data).\n\n${statsText(s)}\n\nIsi: healthStatus, savingsRate (mis. "30% surplus"), summary (2 kalimat), topCategoryObservations (2-3 butir), recommendations (2-3 saran konkret).`
    const res = await withTimeout(m.generateContent(prompt), 25_000)
    const j = JSON.parse(res.response.text()) as Partial<KleponReport>
    const local = localReport(s)
    return {
      healthStatus: j.healthStatus || local.healthStatus,
      savingsRate: j.savingsRate || local.savingsRate,
      summary: j.summary || local.summary,
      topCategoryObservations: j.topCategoryObservations?.length ? j.topCategoryObservations.slice(0, 4) : local.topCategoryObservations,
      recommendations: j.recommendations?.length ? j.recommendations.slice(0, 4) : local.recommendations,
      source: 'ai',
    }
  } catch (e) {
    console.warn('Klepon AI tidak tersedia, memakai analisis lokal', e)
    return localReport(s)
  }
}

/** Sesi tanya-jawab lanjutan dengan konteks data bulan terpilih (data tidak disimpan oleh DRACK). */
export function startChat(s: MonthStats): ChatSession | null {
  const m = model(false, `Anda Klepon 1.0, asisten keuangan pribadi di aplikasi DRACK Wallet. Jawab dalam Bahasa Indonesia, singkat (maks. 4 kalimat atau 4 butir), ramah, dan berdasarkan data pengguna berikut. Jangan mengarang transaksi yang tidak ada. Bila ditanya hal di luar keuangan pribadi, arahkan kembali dengan sopan. Jangan memberi saran investasi aset tertentu.\n\n${statsText(s)}`)
  return m ? m.startChat() : null
}

export async function ask(chat: ChatSession, q: string): Promise<string> {
  const res = await withTimeout(chat.sendMessage(q), 30_000)
  return res.response.text().trim()
}
