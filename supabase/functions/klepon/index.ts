// Supabase Edge Function "klepon": Klepon 1.0 memanggil Gemini di server untuk pengguna DRACK yang login.
// Kunci Gemini disimpan sebagai secret GEMINI_API_KEY (Supabase → Edge Functions → Secrets), tidak pernah di aplikasi.
// Batas harian per akun di tabel public.klepon_usage (hanya bisa diakses service role).
import { createClient } from 'npm:@supabase/supabase-js@2'

class HttpError extends Error {
  constructor(public status: number, public code: string, message: string) { super(message) }
}

const KLEPON_MODEL = 'gemini-3.5-flash-lite'
const DAILY_LIMIT = 60 // permintaan per akun per hari (WIB)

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

const clip = (v: unknown, n: number) => String(v ?? '').slice(0, n)

/** Validasi & normalisasi permintaan dari website. */
function parseKleponBody(body: any) {
  const mode = body?.mode
  if (mode !== 'analyze' && mode !== 'chat') throw new HttpError(400, 'invalid-argument', 'Mode tidak dikenal.')
  const stats = clip(body.stats, 6000)
  if (!stats.trim()) throw new HttpError(400, 'invalid-argument', 'Data keuangan kosong.')
  if (mode === 'analyze') return { mode, stats }
  const question = clip(body.question, 400).trim()
  if (!question) throw new HttpError(400, 'invalid-argument', 'Pertanyaan kosong.')
  const history = (Array.isArray(body.history) ? body.history : []).slice(-10)
    .filter((m: any) => m && (m.role === 'user' || m.role === 'model') && typeof m.text === 'string')
    .map((m: any) => ({ role: m.role, text: clip(m.text, 800) }))
  return { mode, stats, question, history }
}

const todayKey = () => new Date(Date.now() + 7 * 3600_000).toISOString().slice(0, 10) // tanggal WIB

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
}
const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status, headers: { ...CORS, 'Content-Type': 'application/json' } })

Deno.serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: CORS })
  try {
    if (req.method !== 'POST') throw new HttpError(405, 'method-not-allowed', 'Gunakan POST.')
    const apiKey = Deno.env.get('GEMINI_API_KEY')
    if (!apiKey) throw new HttpError(503, 'unavailable', 'Klepon AI belum dikonfigurasi (GEMINI_API_KEY).')
    const url = Deno.env.get('SUPABASE_URL')!
    const admin = createClient(url, Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!, { auth: { persistSession: false } })
    // Pastikan pemanggil adalah pengguna yang login (token akses Supabase)
    const token = (req.headers.get('Authorization') ?? '').replace(/^Bearer\s+/i, '')
    const { data: u, error: ue } = await admin.auth.getUser(token)
    if (ue || !u?.user) throw new HttpError(401, 'unauthenticated', 'Masuk untuk memakai Klepon.')
    const uid = u.user.id

    const body = parseKleponBody(await req.json().catch(() => ({})))
    // Kuota harian (atomik lewat fungsi SQL)
    const { data: used, error: qe } = await admin.rpc('klepon_consume', { p_user: uid, p_day: todayKey(), p_limit: DAILY_LIMIT })
    if (qe) throw new HttpError(503, 'unavailable', 'Kuota Klepon tidak bisa diperiksa. Coba lagi nanti.')
    if (used === null || used === undefined) throw new HttpError(429, 'resource-exhausted', `Batas harian Klepon (${DAILY_LIMIT} pertanyaan) tercapai. Coba lagi besok.`)
    const remaining = DAILY_LIMIT - Number(used)

    const model = Deno.env.get('KLEPON_MODEL') || KLEPON_MODEL
    const contents = body.mode === 'analyze'
      ? [{ role: 'user', parts: [{ text: `${body.stats}\n\n${ANALYZE_INSTRUCTIONS}` }] }]
      : [
        { role: 'user', parts: [{ text: `Data keuangan saya bulan ini:\n${body.stats}` }] },
        { role: 'model', parts: [{ text: 'Baik, saya sudah membaca data keuangan Anda. Silakan bertanya.' }] },
        ...body.history.map((m: { role: string; text: string }) => ({ role: m.role, parts: [{ text: m.text }] })),
        { role: 'user', parts: [{ text: body.question }] },
      ]
    const payload = {
      systemInstruction: { parts: [{ text: body.mode === 'analyze' ? SYSTEM_ANALYZE : SYSTEM_CHAT }] },
      contents,
      generationConfig: body.mode === 'analyze'
        ? { temperature: 0.35, responseMimeType: 'application/json', responseSchema: RESPONSE_SCHEMA, maxOutputTokens: 2048 }
        : { temperature: 0.6, maxOutputTokens: 800 },
    }
    const res = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`, {
      method: 'POST', headers: { 'Content-Type': 'application/json', 'x-goog-api-key': apiKey }, body: JSON.stringify(payload),
    })
    if (!res.ok) {
      console.error('Gemini menolak', res.status, (await res.text()).slice(0, 400))
      throw new HttpError(res.status === 429 ? 429 : 503, res.status === 429 ? 'resource-exhausted' : 'unavailable',
        res.status === 429 ? 'Klepon sedang ramai. Coba lagi sebentar lagi.' : 'Klepon sedang tidak dapat dihubungi. Coba lagi nanti.')
    }
    const j = await res.json()
    const text = (j.candidates?.[0]?.content?.parts ?? []).map((p: { text?: string }) => p.text ?? '').join('').trim()
    if (!text) throw new HttpError(503, 'unavailable', 'Klepon tidak memberi jawaban. Coba ubah pertanyaan Anda.')
    if (body.mode === 'analyze') {
      try { return json(200, { mode: 'analyze', report: JSON.parse(text), remaining }) }
      catch { throw new HttpError(503, 'unavailable', 'Jawaban Klepon tidak valid. Coba lagi.') }
    }
    return json(200, { mode: 'chat', answer: text, remaining })
  } catch (e) {
    const err = e instanceof HttpError ? e : new HttpError(500, 'internal', 'Terjadi kesalahan pada Klepon.')
    if (!(e instanceof HttpError)) console.error(e)
    return json(err.status, { error: { code: err.code, message: err.message } })
  }
})
