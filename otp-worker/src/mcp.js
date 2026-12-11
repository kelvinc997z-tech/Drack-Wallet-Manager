// Server MCP "pemasaran" DRACK di Cloudflare Worker: SDK resmi, Streamable HTTP, stateless (tanpa session ID).
// Autentikasi: header "Authorization: Bearer <MCP_API_KEY>" atau "X-API-Key: <MCP_API_KEY>". Tanpa MCP_API_KEY → ditolak (fail-closed).
// SSE lawas (GET /mcp) tidak didukung: klien harus memakai transport Streamable HTTP.
import { McpServer } from '@modelcontextprotocol/sdk/server/mcp.js'
import { WebStandardStreamableHTTPServerTransport } from '@modelcontextprotocol/sdk/server/webStandardStreamableHttp.js'
import { z } from 'zod'
import { allow } from './ratelimit.js'
import { MAX_TEXT, publishPost, replyToPost, searchPosts, textLength, ThreadsError, threadsProfile, threadsStatus } from './threads.js'

const enc = new TextEncoder()
async function sameSecret(a, b) {
  const [x, y] = await Promise.all([a, b].map(async (s) => new Uint8Array(await crypto.subtle.digest('SHA-256', enc.encode(String(s))))))
  let d = 0
  for (let i = 0; i < x.length; i++) d |= x[i] ^ y[i]
  return d === 0
}

const rpcError = (status, message, headers = {}) =>
  new Response(JSON.stringify({ jsonrpc: '2.0', error: { code: -32001, message }, id: null }), { status, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store', ...headers } })

const KEY_HEADERS = ['x-api-key', 'api-key', 'x-mcp-api-key', 'x-auth-token', 'x-api-token', 'x-access-token', 'apikey']
const clean = (v) => String(v ?? '').trim().replace(/^((bearer|token|apikey|api-key)\s+)+/i, '').replace(/^["']|["']$/g, '').trim()

/** Kandidat kunci dari header yang lazim dipakai klien MCP (nama header saja yang dicatat, tidak pernah nilainya). */
function presented(req) {
  const out = []
  const auth = req.headers.get('Authorization')
  if (auth) out.push(clean(auth))
  for (const h of KEY_HEADERS) { const v = req.headers.get(h); if (v) out.push(clean(v)) }
  return out.filter(Boolean)
}

/** null bila lolos; Response bila ditolak. Rahasia dibandingkan dengan waktu konstan; spasi/newline/awalan "Bearer " pada Secret diabaikan. */
export async function authenticate(req, env) {
  const want = clean(env.MCP_API_KEY)
  if (!want) return rpcError(503, 'MCP belum dikonfigurasi (MCP_API_KEY).')
  const given = presented(req)
  for (const g of given) if (await sameSecret(g, want)) return null
  const seen = ['authorization', ...KEY_HEADERS].filter((h) => req.headers.has(h))
  console.warn('MCP ditolak; header kredensial yang diterima:', seen.join(',') || '(tidak ada)')
  return rpcError(401, 'Tidak berwenang.', { 'WWW-Authenticate': 'Bearer realm="drack-mcp"' })
}

const text = z.string().min(1).refine((s) => textLength(s) <= MAX_TEXT, `Maksimum ${MAX_TEXT} karakter.`)
const confirm = z.boolean().describe('Wajib true, hanya setelah pengguna menyetujui teks final secara eksplisit.')

const reply = (obj, isError = false) => ({ content: [{ type: 'text', text: JSON.stringify(obj, null, 2) }], isError })

function failure(e) {
  if (e instanceof ThreadsError) {
    const o = { status: e.code === 'duplicate' ? 'duplicate' : e.unknown ? 'unknown' : 'failed', error: e.message }
    if (e.existing) o.existing = e.existing
    if (e.creationId) o.creationId = e.creationId
    if (e.unknown) o.note = 'Hasil tidak pasti: kiriman MUNGKIN sudah terbit. Periksa akun Threads sebelum mencoba lagi. Server tidak mengulang otomatis.'
    return reply(o, true)
  }
  console.error('Tool MCP gagal', e?.stack || e)
  return reply({ status: 'failed', error: 'Kesalahan internal.' }, true)
}
const refused = () => reply({ status: 'not_published', error: 'confirm harus true. Tampilkan teks final ke pengguna dan minta persetujuan eksplisit dulu.' }, true)

export function buildServer(env, fetchImpl = fetch) {
  const server = new McpServer({ name: 'drack-marketing', version: '1.0.0' })
  const rules = ' Konten hanya untuk pemasaran DRACK Crypto & ETF Investment Tracker sebagai alat pemantau portofolio (bukan eksekusi atau penawaran investasi). Dilarang testimoni palsu.'

  server.registerTool('threads_publish', {
    description: `Publikasikan satu postingan teks ke Threads (maks ${MAX_TEXT} karakter). Hanya berjalan bila confirm=true. Tanpa retry otomatis.${rules}`,
    inputSchema: { text, confirm },
    annotations: { readOnlyHint: false, destructiveHint: false, idempotentHint: false, openWorldHint: true },
  }, async ({ text, confirm }) => {
    if (confirm !== true) return refused()
    try { return reply(await publishPost(env, text, fetchImpl)) } catch (e) { return failure(e) }
  })

  server.registerTool('threads_search', {
    description: 'Cari postingan publik Threads lewat API resmi (butuh permission threads_keyword_search). Mengembalikan data asli atau error sebenarnya.',
    inputSchema: {
      query: z.string().min(1).max(200).describe('Kata kunci pencarian'),
      search_type: z.enum(['TOP', 'RECENT']).default('TOP').optional(),
      limit: z.number().int().min(1).max(25).default(10).optional(),
    },
    annotations: { readOnlyHint: true, openWorldHint: true },
  }, async ({ query, search_type, limit }) => {
    try { return reply({ results: await searchPosts(env, { query, searchType: search_type, limit }, fetchImpl) }) } catch (e) { return failure(e) }
  })

  server.registerTool('threads_reply', {
    description: `Balas postingan Threads asli (ID dari threads_search). Hanya berjalan bila confirm=true. Tanpa retry otomatis.${rules}`,
    inputSchema: { post_id: z.string().regex(/^[0-9]+$/, 'ID postingan harus angka.'), text, confirm },
    annotations: { readOnlyHint: false, destructiveHint: false, idempotentHint: false, openWorldHint: true },
  }, async ({ post_id, text, confirm }) => {
    if (confirm !== true) return refused()
    try { return reply(await replyToPost(env, post_id, text, fetchImpl)) } catch (e) { return failure(e) }
  })

  server.registerTool('threads_profile', {
    description: 'Profil akun Threads yang tersambung (read-only): id, username, nama, bio. Tidak menampilkan token.',
    inputSchema: {},
    annotations: { readOnlyHint: true, openWorldHint: true },
  }, async () => { try { return reply(await threadsProfile(env, fetchImpl)) } catch (e) { return failure(e) } })

  server.registerTool('threads_status', {
    description: 'Periksa konfigurasi dan konektivitas Threads API (read-only; tidak memublikasikan, tidak menampilkan token).',
    inputSchema: {},
    annotations: { readOnlyHint: true, openWorldHint: true },
  }, async () => reply(await threadsStatus(env, fetchImpl)))

  return server
}

const WRITE_TOOLS = new Set(['threads_publish', 'threads_reply'])

export async function handleMcp(req, env, fetchImpl = fetch) {
  if (req.method !== 'POST') {
    // Stateless: tidak ada aliran SSE / sesi. 405 sesuai spesifikasi Streamable HTTP.
    return new Response(JSON.stringify({ jsonrpc: '2.0', error: { code: -32000, message: 'Gunakan POST (Streamable HTTP stateless). SSE lawas tidak didukung.' }, id: null }), { status: 405, headers: { Allow: 'POST', 'Content-Type': 'application/json' } })
  }
  const denied = await authenticate(req, env)
  if (denied) return denied
  if (!allow(req, 'mcp', 120)) return rpcError(429, 'Terlalu banyak permintaan.', { 'Retry-After': '60' })
  const raw = await req.text()
  if (raw.length > 64 * 1024) return rpcError(413, 'Permintaan terlalu besar.')
  let msg
  try { msg = JSON.parse(raw) } catch { msg = undefined }
  const calls = (Array.isArray(msg) ? msg : [msg]).filter((m) => m?.method === 'tools/call')
  if (calls.some((m) => WRITE_TOOLS.has(m.params?.name)) && !allow(req, 'mcp-write', 10, 3600_000)) return rpcError(429, 'Batas publikasi tercapai (10 per jam).', { 'Retry-After': '3600' })
  const server = buildServer(env, fetchImpl)
  const transport = new WebStandardStreamableHTTPServerTransport({ sessionIdGenerator: undefined, enableJsonResponse: true })
  await server.connect(transport)
  try {
    return await transport.handleRequest(new Request(req.url, { method: 'POST', headers: req.headers, body: raw }), { parsedBody: msg })
  } finally { /* stateless: server & transport dibuang bersama request */ }
}
