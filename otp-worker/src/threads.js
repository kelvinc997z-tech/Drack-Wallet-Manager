// Integrasi Meta Threads API resmi (graph.threads.net) untuk tool MCP pemasaran.
// Aturan: tidak ada retry otomatis pada operasi tulis; hasil yang tidak pasti (timeout) dilaporkan apa adanya.
// Token dikirim lewat header Authorization (bukan URL) dan tidak pernah dikembalikan ke klien.
export const THREADS_BASE = 'https://graph.threads.com/v1.0'
export const MAX_TEXT = 500
const TIMEOUT_MS = 15_000
const DUP_WINDOW_MS = 24 * 3600 * 1000

export class ThreadsError extends Error {
  constructor(message, { status = 0, code, unknown = false } = {}) {
    super(message)
    this.status = status
    this.code = code
    /** true bila hasil tidak diketahui (timeout/jaringan putus): tulisan MUNGKIN sudah terbit. */
    this.unknown = unknown
  }
}

export const textLength = (s) => [...String(s)].length

const inFlight = new Set() // cegah dua permintaan identik bersamaan di isolate yang sama

function cfg(env) {
  const token = env.THREADS_ACCESS_TOKEN
  if (!token) throw new ThreadsError('THREADS_ACCESS_TOKEN belum diatur di Worker.', { code: 'not-configured' })
  return { token, uid: env.THREADS_USER_ID || 'me' }
}

async function call(env, fetchImpl, method, path, params = {}) {
  const { token } = cfg(env)
  const url = new URL(`${(env.THREADS_API_BASE || THREADS_BASE).replace(/\/+$/, '')}${path}`)
  const init = { method, headers: { Authorization: `Bearer ${token}` }, signal: AbortSignal.timeout(TIMEOUT_MS) }
  if (method === 'GET') for (const [k, v] of Object.entries(params)) url.searchParams.set(k, String(v))
  else {
    init.headers['Content-Type'] = 'application/x-www-form-urlencoded'
    init.body = new URLSearchParams(Object.entries(params).map(([k, v]) => [k, String(v)])).toString()
  }
  let res
  try { res = await fetchImpl(url.toString(), init) } catch (e) {
    const timeout = e?.name === 'TimeoutError' || e?.name === 'AbortError'
    throw new ThreadsError(timeout ? 'Threads API tidak merespons (timeout).' : 'Tidak dapat menghubungi Threads API.', { unknown: true, code: timeout ? 'timeout' : 'network' })
  }
  const body = await res.json().catch(() => ({}))
  if (!res.ok) {
    const err = body?.error || {}
    throw new ThreadsError(`Threads API menolak: ${err.message || `HTTP ${res.status}`}`, { status: res.status, code: err.code ?? err.type ?? res.status, unknown: res.status >= 500 })
  }
  return body
}

const POST_FIELDS = 'id,text,timestamp,permalink,username'
const mapPost = (p) => ({ id: p.id, username: p.username ?? null, text: p.text ?? null, timestamp: p.timestamp ?? null, permalink: p.permalink ?? null })

/** Cek duplikat: teks sama (dan balasan ke ID yang sama) dalam 24 jam terakhir di akun sendiri. */
async function findDuplicate(env, fetchImpl, text, replyToId) {
  const { uid } = cfg(env)
  const path = replyToId ? `/${uid}/replies` : `/${uid}/threads`
  const fields = replyToId ? `${POST_FIELDS},replied_to` : POST_FIELDS
  const r = await call(env, fetchImpl, 'GET', path, { fields, limit: 50 })
  const now = Date.now()
  return (r.data || []).find((p) => p.text === text && now - Date.parse(p.timestamp) < DUP_WINDOW_MS && (!replyToId || p.replied_to?.id === replyToId)) || null
}

async function createAndPublish(env, fetchImpl, text, replyToId) {
  const { uid } = cfg(env)
  const key = `${replyToId || ''}|${text}`
  if (inFlight.has(key)) throw new ThreadsError('Permintaan identik sedang diproses.', { code: 'duplicate' })
  inFlight.add(key)
  try {
    const dup = await findDuplicate(env, fetchImpl, text, replyToId)
    if (dup) throw Object.assign(new ThreadsError('Teks identik sudah terbit dalam 24 jam terakhir; tidak dipublikasikan ulang.', { code: 'duplicate' }), { existing: mapPost(dup) })
    const container = await call(env, fetchImpl, 'POST', `/${uid}/threads`, { media_type: 'TEXT', text, ...(replyToId ? { reply_to_id: replyToId } : {}) })
    let pub
    try { pub = await call(env, fetchImpl, 'POST', `/${uid}/threads_publish`, { creation_id: container.id }) } catch (e) {
      e.creationId = container.id
      throw e
    }
    let info = { id: pub.id }
    try { info = await call(env, fetchImpl, 'GET', `/${pub.id}`, { fields: POST_FIELDS }) } catch { /* permalink opsional */ }
    return { status: 'published', ...mapPost({ ...info, id: pub.id }) }
  } finally { inFlight.delete(key) }
}

export const publishPost = (env, text, fetchImpl = fetch) => createAndPublish(env, fetchImpl, text, null)
export const replyToPost = (env, replyToId, text, fetchImpl = fetch) => createAndPublish(env, fetchImpl, text, replyToId)

export async function searchPosts(env, { query, searchType = 'TOP', searchMode, mediaType, since, until, authorUsername, limit = 10, raw = false }, fetchImpl = fetch) {
  const params = { q: query, search_type: searchType, limit, fields: `${POST_FIELDS},media_type,has_replies,is_reply,is_quote_post` }
  if (searchMode) params.search_mode = searchMode
  if (mediaType) params.media_type = mediaType
  if (since) params.since = since
  if (until) params.until = until
  if (authorUsername) params.author_username = authorUsername.replace(/^@/, '')
  const r = await call(env, fetchImpl, 'GET', '/keyword_search', params)
  if (raw) return { endpoint: '/keyword_search', metaResponse: r } // respons Meta apa adanya, tanpa pemetaan
  const results = (r.data || []).slice(0, limit).map((p) => ({ ...mapPost(p), mediaType: p.media_type ?? null, hasReplies: p.has_replies ?? null, isReply: p.is_reply ?? null }))
  const out = { results }
  if (!results.length) out.note = 'Tidak ada hasil. Kemungkinan: tidak ada postingan cocok, kata kunci dianggap sensitif oleh Threads, atau token belum punya permission threads_keyword_search (tanpa itu pencarian hanya mencakup postingan akun sendiri).'
  return out
}

/** Read-only: konfigurasi + konektivitas. Tidak pernah memuat token. */
export async function threadsStatus(env, fetchImpl = fetch) {
  const out = { tokenConfigured: !!env.THREADS_ACCESS_TOKEN, userIdConfigured: !!env.THREADS_USER_ID, usingUserId: env.THREADS_USER_ID ? 'THREADS_USER_ID' : 'me', apiKeyConfigured: !!env.MCP_API_KEY, connected: false }
  if (!out.tokenConfigured) return { ...out, error: 'THREADS_ACCESS_TOKEN belum diatur.' }
  try {
    const me = await call(env, fetchImpl, 'GET', '/me', { fields: 'id,username' })
    out.connected = true
    out.account = { id: me.id, username: me.username ?? null }
    if (env.THREADS_USER_ID && me.id && String(me.id) !== String(env.THREADS_USER_ID)) out.warning = 'THREADS_USER_ID tidak sama dengan akun pemilik token.'
  } catch (e) { out.error = e.message }
  return out
}

export async function threadsProfile(env, fetchImpl = fetch) {
  const me = await call(env, fetchImpl, 'GET', '/me', { fields: 'id,username,name,threads_biography,threads_profile_picture_url' })
  return { id: me.id, username: me.username ?? null, name: me.name ?? null, biography: me.threads_biography ?? null, profilePictureUrl: me.threads_profile_picture_url ?? null }
}
