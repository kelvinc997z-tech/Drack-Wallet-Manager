// Klepon 1.0 di website lewat Worker: memanggil Gemini (Google AI Studio API key, paket gratis) di server,
// hanya untuk pengguna DRACK yang login, dengan batas harian per akun. Prompt sistem tetap di server
// sehingga endpoint ini tidak bisa dipakai sebagai proxy AI umum.
import { HttpError } from './google.js'
import { parseInput2, computeV2, metricsPrompt, SYSTEM_ANALYZE2, ANALYZE2_INSTRUCTIONS, RESPONSE_SCHEMA2 } from './klepon2.js'

export const KLEPON_MODEL = 'gemini-3.5-flash-lite'
export const DAILY_LIMIT = 60 // permintaan per akun per hari (WIB)

const SYSTEM_CHAT = 'Anda Klepon 1.0, asisten keuangan pribadi di aplikasi DRACK Wallet. Jawab dalam Bahasa Indonesia, singkat (maks. 5 kalimat atau 5 butir), ramah, konkret dengan angka Rupiah dari data pengguna. Jangan mengarang transaksi. Bila ditanya di luar keuangan pribadi atau aplikasi DRACK, arahkan kembali dengan sopan. Jangan memberi saran membeli aset investasi atau kripto tertentu dan jangan menjanjikan keuntungan.'
const SYSTEM_ANALYZE = 'Anda Klepon 1.0, perencana keuangan pribadi di aplikasi DRACK Wallet. Analisis data keuangan pengguna dalam Bahasa Indonesia yang lugas dan konkret. Gunakan HANYA angka dari data; jangan mengarang transaksi. Jangan memberi saran membeli aset investasi tertentu.'

const ANALYZE_INSTRUCTIONS = `Kembalikan JSON:
- summary: 2-3 kalimat ringkasan eksekutif (sebut skor & status dari data).
- incomeNote: 1-2 kalimat analisis pemasukan.
- expenseNote: 1-2 kalimat analisis pengeluaran (kebutuhan vs keinginan, tren).
- categoryVerdicts: tiap kategori pengeluaran di data: verdict "Wajar" | "Perlu dikurangi" | "Boros" + note singkat berbasis angka.
- recommendations: 3-5 rekomendasi terurut prioritas, tiap butir: priority ("Tinggi"|"Sedang"|"Rendah"), area ("Pengeluaran"|"Pemasukan"|"Tabungan"|"Anggaran"), title singkat, action langkah konkret dengan angka Rupiah, impactRp (estimasi rupiah per bulan, 0 bila tidak relevan).
- observations: 3-4 temuan penting berbasis angka.`

const RESPONSE_SCHEMA = {
  type: 'OBJECT',
  properties: {
    summary: { type: 'STRING' }, incomeNote: { type: 'STRING' }, expenseNote: { type: 'STRING' },
    observations: { type: 'ARRAY', items: { type: 'STRING' } },
    categoryVerdicts: { type: 'ARRAY', items: { type: 'OBJECT', properties: { name: { type: 'STRING' }, verdict: { type: 'STRING', enum: ['Wajar', 'Perlu dikurangi', 'Boros'] }, note: { type: 'STRING' } } } },
    recommendations: { type: 'ARRAY', items: { type: 'OBJECT', properties: {
      priority: { type: 'STRING', enum: ['Tinggi', 'Sedang', 'Rendah'] }, area: { type: 'STRING', enum: ['Pengeluaran', 'Pemasukan', 'Tabungan', 'Anggaran'] },
      title: { type: 'STRING' }, action: { type: 'STRING' }, impactRp: { type: 'INTEGER' } } } },
  },
}

const clip = (v, n) => String(v ?? '').slice(0, n)

/** Validasi & normalisasi permintaan dari website. */
export function parseKleponBody(body) {
  const mode = body?.mode
  if (mode === 'analyze2') {
    const input = parseInput2(body.input)
    if (!input.months.length) throw new HttpError(400, 'invalid-argument', 'Data keuangan kosong.')
    return { mode, input }
  }
  if (mode !== 'analyze' && mode !== 'chat') throw new HttpError(400, 'invalid-argument', 'Mode tidak dikenal.')
  const stats = clip(body.stats, 6000)
  if (!stats.trim()) throw new HttpError(400, 'invalid-argument', 'Data keuangan kosong.')
  if (mode === 'analyze') return { mode, stats }
  const question = clip(body.question, 400).trim()
  if (!question) throw new HttpError(400, 'invalid-argument', 'Pertanyaan kosong.')
  const history = (Array.isArray(body.history) ? body.history : []).slice(-10)
    .filter((m) => m && (m.role === 'user' || m.role === 'model') && typeof m.text === 'string')
    .map((m) => ({ role: m.role, text: clip(m.text, 800) }))
  return { mode, stats, question, history }
}

const todayKey = () => new Date(Date.now() + 7 * 3600_000).toISOString().slice(0, 10) // tanggal WIB

/**
 * Kuota per akun (atomik, memakai token pengguna): RPC klepon_consume_v2 (Pro 60×/hari, Gratis 3×/bulan; migrasi 0010).
 * Bila 0010 belum dijalankan (fungsi tidak ada) → klepon_consume_self lama (60×/hari untuk semua).
 */
async function consumeQuota(ctx, env, fetchImpl) {
  const call = (fn, body) => fetchImpl(`${env.SUPABASE_URL}/rest/v1/rpc/${fn}`, {
    method: 'POST',
    headers: { apikey: env.SUPABASE_PUBLISHABLE_KEY, Authorization: ctx.supabaseAuth, 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  const v2 = await call('klepon_consume_v2', { p_day: todayKey() })
  if (v2.ok) {
    const r = await v2.json()
    if (r == null) throw new HttpError(429, 'resource-exhausted', 'Kuota Klepon habis. Gratis: 3 pertanyaan per bulan; DRACK Pro: 60 per hari.')
    return Number(r.limit) - Number(r.used)
  }
  if (v2.status !== 404) {
    console.error('Kuota Klepon gagal', v2.status, (await v2.text()).slice(0, 300))
    throw new HttpError(503, 'unavailable', 'Klepon sedang tidak dapat dihubungi. Coba lagi nanti.')
  }
  const res = await call('klepon_consume_self', { p_day: todayKey(), p_limit: DAILY_LIMIT })
  if (!res.ok) {
    console.error('Kuota Klepon gagal', res.status, (await res.text()).slice(0, 300))
    throw new HttpError(503, 'unavailable', 'Klepon sedang tidak dapat dihubungi. Coba lagi nanti.')
  }
  const used = await res.json()
  if (used == null) throw new HttpError(429, 'resource-exhausted', `Batas harian Klepon (${DAILY_LIMIT} pertanyaan) tercapai. Coba lagi besok.`)
  return DAILY_LIMIT - Number(used)
}

export async function klepon(ctx, env, body, fetchImpl = fetch) {
  if (!env.GEMINI_API_KEY) throw new HttpError(503, 'unavailable', 'Klepon AI di website belum dikonfigurasi (GEMINI_API_KEY).')
  const req = parseKleponBody(body)
  const remaining = await consumeQuota(ctx, env, fetchImpl)
  const model = env.KLEPON_MODEL || KLEPON_MODEL
  if (req.mode === 'analyze2') return analyze2(req.input, env, model, remaining, fetchImpl)
  const contents = req.mode === 'analyze'
    ? [{ role: 'user', parts: [{ text: `${req.stats}\n\n${ANALYZE_INSTRUCTIONS}` }] }]
    : [
      { role: 'user', parts: [{ text: `Data keuangan saya bulan ini:\n${req.stats}` }] },
      { role: 'model', parts: [{ text: 'Baik, saya sudah membaca data keuangan Anda. Silakan bertanya.' }] },
      ...req.history.map((m) => ({ role: m.role, parts: [{ text: m.text }] })),
      { role: 'user', parts: [{ text: req.question }] },
    ]
  const payload = {
    systemInstruction: { parts: [{ text: req.mode === 'analyze' ? SYSTEM_ANALYZE : SYSTEM_CHAT }] },
    contents,
    generationConfig: req.mode === 'analyze'
      ? { temperature: 0.35, responseMimeType: 'application/json', responseSchema: RESPONSE_SCHEMA, maxOutputTokens: 2048 }
      : { temperature: 0.6, maxOutputTokens: 800 },
  }
  const res = await fetchImpl(`https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', 'x-goog-api-key': env.GEMINI_API_KEY }, body: JSON.stringify(payload),
  })
  if (!res.ok) {
    console.error('Gemini menolak', res.status, (await res.text()).slice(0, 400))
    throw new HttpError(res.status === 429 ? 429 : 503, res.status === 429 ? 'resource-exhausted' : 'unavailable',
      res.status === 429 ? 'Klepon sedang ramai. Coba lagi sebentar lagi.' : 'Klepon sedang tidak dapat dihubungi. Coba lagi nanti.')
  }
  const j = await res.json()
  const text = (j.candidates?.[0]?.content?.parts ?? []).map((p) => p.text ?? '').join('').trim()
  if (!text) throw new HttpError(503, 'unavailable', 'Klepon tidak memberi jawaban. Coba ubah pertanyaan Anda.')
  if (req.mode === 'analyze') {
    try { return { mode: 'analyze', report: JSON.parse(text), remaining } } catch { throw new HttpError(503, 'unavailable', 'Jawaban Klepon tidak valid. Coba lagi.') }
  }
  return { mode: 'chat', answer: text, remaining }
}

/** Klepon 2.0: metrik pasti selalu dikembalikan; narasi AI opsional (bila Gemini gagal, klien memakai metrik saja). */
async function analyze2(input, env, model, remaining, fetchImpl) {
  const metrics = computeV2(input)
  const payload = {
    systemInstruction: { parts: [{ text: SYSTEM_ANALYZE2 }] },
    contents: [{ role: 'user', parts: [{ text: `${metricsPrompt(input.monthName, metrics)}\n\n${ANALYZE2_INSTRUCTIONS}` }] }],
    generationConfig: { temperature: 0.35, responseMimeType: 'application/json', responseSchema: RESPONSE_SCHEMA2, maxOutputTokens: 3072 },
  }
  let report = null
  try {
    const res = await fetchImpl(`https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`, {
      method: 'POST', headers: { 'Content-Type': 'application/json', 'x-goog-api-key': env.GEMINI_API_KEY }, body: JSON.stringify(payload),
    })
    if (res.ok) {
      const j = await res.json()
      const text = (j.candidates?.[0]?.content?.parts ?? []).map((p) => p.text ?? '').join('').trim()
      report = text ? JSON.parse(text) : null
    } else console.error('Gemini menolak (v2)', res.status, (await res.text()).slice(0, 400))
  } catch (e) { console.error('Narasi Klepon 2.0 gagal', String(e).slice(0, 300)) }
  return { mode: 'analyze2', metrics, report, remaining }
}
