import { test } from 'node:test'
import assert from 'node:assert/strict'
import { publishPost, replyToPost, searchPosts, threadsStatus, ThreadsError } from '../src/threads.js'

const env = { THREADS_ACCESS_TOKEN: 'tok-secret', THREADS_USER_ID: '555' }
const j = (b, status = 200) => new Response(JSON.stringify(b), { status })

/** Threads palsu: mencatat panggilan; handler per "METHOD /path". */
function fake(routes) {
  const calls = []
  const f = async (url, init = {}) => {
    const u = new URL(url)
    const key = `${init.method || 'GET'} ${u.pathname.replace('/v1.0', '')}`
    calls.push({ key, auth: init.headers?.Authorization, body: init.body, search: u.search, url: String(url) })
    const h = routes[key]
    if (!h) throw new Error('rute tak terduga ' + key)
    return typeof h === 'function' ? h() : h
  }
  f.calls = calls
  return f
}

test('publish: cek duplikat → buat container → publish → permalink; token hanya di header', async () => {
  const f = fake({
    'GET /555/threads': j({ data: [] }),
    'POST /555/threads': j({ id: 'c1' }),
    'POST /555/threads_publish': j({ id: 'p1' }),
    'GET /p1': j({ id: 'p1', text: 'Halo', permalink: 'https://threads.net/@x/post/abc', username: 'x', timestamp: 't' }),
  })
  const r = await publishPost(env, 'Halo', f)
  assert.deepEqual(r, { status: 'published', id: 'p1', username: 'x', text: 'Halo', timestamp: 't', permalink: 'https://threads.net/@x/post/abc' })
  for (const c of f.calls) { assert.equal(c.auth, 'Bearer tok-secret'); assert.ok(!c.url.includes('tok-secret')) }
  assert.match(f.calls.find((c) => c.key === 'POST /555/threads').body, /media_type=TEXT&text=Halo/)
  assert.equal(f.calls.filter((c) => c.key.startsWith('POST')).length, 2)
})

test('publish: teks identik dalam 24 jam ditolak sebagai duplikat tanpa menulis', async () => {
  const f = fake({ 'GET /555/threads': j({ data: [{ id: 'old', text: 'Halo', timestamp: new Date().toISOString(), permalink: 'u' }] }) })
  await assert.rejects(publishPost(env, 'Halo', f), (e) => e.code === 'duplicate' && e.existing.id === 'old')
  assert.equal(f.calls.length, 1)
})

test('publish: error API dilaporkan apa adanya, tanpa retry', async () => {
  const f = fake({ 'GET /555/threads': j({ data: [] }), 'POST /555/threads': j({ error: { message: 'Invalid OAuth access token', code: 190 } }, 400) })
  await assert.rejects(publishPost(env, 'x', f), (e) => e instanceof ThreadsError && /Invalid OAuth/.test(e.message) && !e.unknown)
  assert.equal(f.calls.filter((c) => c.key === 'POST /555/threads').length, 1)
})

test('publish: timeout saat publish → hasil tidak pasti, tidak diulang, creationId dilaporkan', async () => {
  const f = fake({
    'GET /555/threads': j({ data: [] }), 'POST /555/threads': j({ id: 'c9' }),
    'POST /555/threads_publish': () => { throw Object.assign(new Error('t'), { name: 'TimeoutError' }) },
  })
  await assert.rejects(publishPost(env, 'x', f), (e) => e.unknown === true && e.code === 'timeout' && e.creationId === 'c9')
  assert.equal(f.calls.filter((c) => c.key === 'POST /555/threads_publish').length, 1)
})

test('reply: memakai reply_to_id; duplikat dicek pada balasan ke ID yang sama', async () => {
  const f = fake({
    'GET /555/replies': j({ data: [{ id: 'r0', text: 'lain', timestamp: new Date().toISOString(), replied_to: { id: '777' } }] }),
    'POST /555/threads': j({ id: 'c2' }), 'POST /555/threads_publish': j({ id: 'r1' }), 'GET /r1': j({ id: 'r1' }),
  })
  const r = await replyToPost(env, '777', 'Terima kasih', f)
  assert.equal(r.id, 'r1')
  assert.match(f.calls.find((c) => c.key === 'POST /555/threads').body, /reply_to_id=777/)
})

test('search: parameter resmi dikirim, data asli dipetakan; error permission diteruskan', async () => {
  const f = fake({ 'GET /keyword_search': j({ data: [{ id: '1', username: 'u', text: 't', timestamp: 'ts', permalink: 'p', media_type: 'TEXT_POST', has_replies: true, is_reply: false }] }) })
  const r = await searchPosts(env, { query: 'crypto', searchType: 'RECENT', authorUsername: '@bob', limit: 5 }, f)
  assert.deepEqual(r.results, [{ id: '1', username: 'u', text: 't', timestamp: 'ts', permalink: 'p', mediaType: 'TEXT_POST', hasReplies: true, isReply: false }])
  assert.match(f.calls[0].search, /q=crypto/); assert.match(f.calls[0].search, /search_type=RECENT/); assert.match(f.calls[0].search, /author_username=bob/); assert.match(f.calls[0].search, /limit=5/)
  assert.match(f.calls[0].url, /^https:\/\/graph\.threads\.com\/v1\.0\//)
  const g = fake({ 'GET /keyword_search': j({ error: { message: 'Requires threads_keyword_search permission', code: 10 } }, 403) })
  await assert.rejects(searchPosts(env, { query: 'x' }, g), /threads_keyword_search/)
})

test('search: hasil kosong memberi catatan penyebab yang mungkin, bukan data palsu', async () => {
  const r = await searchPosts(env, { query: 'zzz' }, fake({ 'GET /keyword_search': j({ data: [] }) }))
  assert.deepEqual(r.results, []); assert.match(r.note, /threads_keyword_search/)
})

test('status: tidak membocorkan token; melaporkan koneksi & ketidakcocokan user id', async () => {
  const f = fake({ 'GET /me': j({ id: '999', username: 'drack' }) })
  const s = await threadsStatus(env, f)
  assert.ok(!JSON.stringify(s).includes('tok-secret'))
  assert.equal(s.connected, true); assert.ok(s.warning)
  assert.equal((await threadsStatus({}, f)).tokenConfigured, false)
})

test('search raw: respons Meta apa adanya dari /keyword_search (bukan /me/threads); host bisa diganti', async () => {
  const meta = { data: [{ id: '9', text: 'x', extra: 1 }], paging: { cursors: {} } }
  const f = fake({ 'GET /keyword_search': j(meta) })
  const r = await searchPosts({ ...env, THREADS_API_BASE: 'https://graph.threads.net/v1.0/' }, { query: 'a', raw: true }, f)
  assert.deepEqual(r.metaResponse, meta)
  assert.equal(f.calls.length, 1); assert.match(f.calls[0].url, /^https:\/\/graph\.threads\.net\/v1\.0\/keyword_search\?/)
})
