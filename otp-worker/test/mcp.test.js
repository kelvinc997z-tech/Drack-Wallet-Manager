import { test } from 'node:test'
import assert from 'node:assert/strict'
import { handle } from '../src/index.js'
import { resetRateLimits } from '../src/ratelimit.js'

const env = { MCP_API_KEY: 'k-test', THREADS_ACCESS_TOKEN: 'tok', THREADS_USER_ID: '555' }
const j = (b, s = 200) => new Response(JSON.stringify(b), { status: s })
const H = { 'Content-Type': 'application/json', Accept: 'application/json, text/event-stream' }

function threadsFake() {
  const calls = []
  const f = async (url, init = {}) => {
    const p = new URL(url).pathname.replace('/v1.0', ''), key = `${init.method || 'GET'} ${p}`
    calls.push(key)
    if (key === 'GET /555/threads') return j({ data: [] })
    if (key === 'POST /555/threads') return j({ id: 'c1' })
    if (key === 'POST /555/threads_publish') return j({ id: 'p1' })
    if (key === 'GET /p1') return j({ id: 'p1', permalink: 'https://threads.net/p1' })
    if (key === 'GET /me') return j({ id: '555', username: 'drack' })
    return j({ error: { message: 'x' } }, 404)
  }
  f.calls = calls
  return f
}
const rpc = (body, { key = 'k-test', headers = {}, f = threadsFake(), e = env } = {}) =>
  handle(new Request('https://w.test/mcp', { method: 'POST', headers: { ...H, ...(key ? { Authorization: `Bearer ${key}` } : {}), ...headers }, body: JSON.stringify(body) }), e, f)
const init = { jsonrpc: '2.0', id: 1, method: 'initialize', params: { protocolVersion: '2025-03-26', capabilities: {}, clientInfo: { name: 't', version: '1' } } }
const call = (name, args) => ({ jsonrpc: '2.0', id: 2, method: 'tools/call', params: { name, arguments: args } })

test.beforeEach(() => resetRateLimits())

test('initialize berhasil tanpa session ID palsu', async () => {
  const r = await rpc(init)
  assert.equal(r.status, 200)
  assert.equal(r.headers.get('mcp-session-id'), null)
  const b = await r.json()
  assert.equal(b.result.serverInfo.name, 'drack-marketing')
  assert.ok(b.result.capabilities.tools)
})

test('notifications/initialized → 202', async () => {
  assert.equal((await rpc({ jsonrpc: '2.0', method: 'notifications/initialized' })).status, 202)
})

test('tools/list memuat 5 tool dengan schema', async () => {
  const b = await (await rpc({ jsonrpc: '2.0', id: 3, method: 'tools/list' })).json()
  const names = b.result.tools.map((t) => t.name).sort()
  assert.deepEqual(names, ['threads_profile', 'threads_publish', 'threads_reply', 'threads_search', 'threads_status'])
  const pub = b.result.tools.find((t) => t.name === 'threads_publish')
  assert.deepEqual(pub.inputSchema.required.sort(), ['confirm', 'text'])
})

test('tanpa autentikasi / key salah / tanpa MCP_API_KEY ditolak', async () => {
  assert.equal((await rpc(init, { key: null })).status, 401)
  assert.equal((await rpc(init, { key: 'salah' })).status, 401)
  assert.equal((await rpc(init, { e: { THREADS_ACCESS_TOKEN: 'tok' } })).status, 503)
  assert.equal((await rpc(init, { key: null, headers: { 'X-API-Key': 'k-test' } })).status, 200)
})

test('GET /mcp (SSE lawas) → 405, bukan 404', async () => {
  const r = await handle(new Request('https://w.test/mcp', { method: 'GET', headers: { Accept: 'text/event-stream' } }), env, threadsFake())
  assert.equal(r.status, 405)
})

test('threads_status read-only', async () => {
  const f = threadsFake()
  const b = await (await rpc(call('threads_status', {}), { f })).json()
  const out = JSON.parse(b.result.content[0].text)
  assert.equal(out.connected, true); assert.ok(!JSON.stringify(b).includes('"tok"'))
  assert.deepEqual(f.calls, ['GET /me'])
})

test('threads_publish confirm=false tidak memublikasikan; confirm hilang ditolak skema', async () => {
  const f = threadsFake()
  const b = await (await rpc(call('threads_publish', { text: 'Halo', confirm: false }), { f })).json()
  assert.equal(b.result.isError, true)
  assert.equal(f.calls.length, 0)
  const c = await (await rpc(call('threads_publish', { text: 'Halo' }), { f })).json()
  assert.ok(c.error || c.result.isError)
  assert.equal(f.calls.length, 0)
})

test('threads_publish confirm=true (Threads dipalsukan) terbit sekali', async () => {
  const f = threadsFake()
  const b = await (await rpc(call('threads_publish', { text: 'Halo', confirm: true }), { f })).json()
  const out = JSON.parse(b.result.content[0].text)
  assert.equal(out.status, 'published'); assert.equal(out.permalink, 'https://threads.net/p1')
  assert.equal(f.calls.filter((c) => c === 'POST /555/threads_publish').length, 1)
})

test('teks > 500 karakter ditolak sebelum menyentuh Threads', async () => {
  const f = threadsFake()
  const b = await (await rpc(call('threads_publish', { text: 'a'.repeat(501), confirm: true }), { f })).json()
  assert.ok(b.error || b.result.isError)
  assert.equal(f.calls.length, 0)
})

test('threads_reply confirm=false tidak menulis', async () => {
  const f = threadsFake()
  const b = await (await rpc(call('threads_reply', { post_id: '123', text: 'ok', confirm: false }), { f })).json()
  assert.equal(b.result.isError, true); assert.equal(f.calls.length, 0)
})

test('threads_search meneruskan error API apa adanya (tanpa data palsu)', async () => {
  const b = await (await rpc(call('threads_search', { query: 'crypto' }))).json()
  assert.equal(b.result.isError, true)
  assert.match(b.result.content[0].text, /failed/)
})

test('endpoint lama tetap jalan; rute asing tetap 404', async () => {
  const root = await handle(new Request('https://w.test/'), env, threadsFake())
  assert.equal((await root.json()).service, 'drack-otp')
  assert.equal((await handle(new Request('https://w.test/nope'), env, threadsFake())).status, 404)
  assert.equal((await handle(new Request('https://w.test/otp/request', { method: 'POST', body: '{}' }), env, threadsFake())).status, 401)
})

test('auth toleran: header alternatif, Secret berspasi/berawalan Bearer, tetap menolak yang salah', async () => {
  for (const h of ['x-api-key', 'api-key', 'x-mcp-api-key']) assert.equal((await rpc(init, { key: null, headers: { [h]: 'k-test' } })).status, 200, h)
  assert.equal((await rpc(init, { key: 'Bearer k-test' })).status, 200) // klien mengirim "Bearer " dua kali
  assert.equal((await rpc(init, { e: { ...env, MCP_API_KEY: ' Bearer k-test\n' } })).status, 200)
  assert.equal((await rpc(init, { key: 'k-tes' })).status, 401)
  assert.equal((await rpc(init, { key: null })).status, 401)
})

test('threads_profile read-only', async () => {
  const f = threadsFake()
  const b = await (await rpc(call('threads_profile', {}), { f })).json()
  assert.equal(JSON.parse(b.result.content[0].text).username, 'drack')
  assert.deepEqual(f.calls, ['GET /me'])
})

test('auth: Basic base64(user:key) diterima; kegagalan tidak mencatat nilai kunci', async () => {
  assert.equal((await rpc(init, { key: null, headers: { Authorization: 'Basic ' + btoa('x:k-test') } })).status, 200)
  const logs = []; const w = console.warn; console.warn = (...a) => logs.push(a.join(' '))
  try { assert.equal((await rpc(init, { key: 'rahasia-salah' })).status, 401) } finally { console.warn = w }
  const line = logs.join('\n')
  assert.match(line, /"scheme":"Bearer"/); assert.ok(!line.includes('rahasia-salah') && !line.includes('k-test'))
})

test('threads_search menerima q maupun query; keduanya kosong ditolak', async () => {
  const seen = []
  const f = async (url) => { seen.push(new URL(url).searchParams.get('q')); return j({ data: [{ id: '1', username: 'u', text: 't', timestamp: 'ts', permalink: 'p' }] }) }
  for (const args of [{ q: 'btc' }, { query: 'btc' }]) {
    const out = JSON.parse((await (await rpc(call('threads_search', args), { f })).json()).result.content[0].text)
    assert.equal(out.results[0].id, '1')
  }
  assert.deepEqual(seen, ['btc', 'btc'])
  const none = await (await rpc(call('threads_search', {}), { f })).json()
  assert.equal(none.result.isError, true); assert.equal(seen.length, 2)
  const list = await (await rpc({ jsonrpc: '2.0', id: 3, method: 'tools/list' })).json()
  const sch = list.result.tools.find((t) => t.name === 'threads_search').inputSchema
  assert.ok(sch.properties.q && sch.properties.query && !(sch.required || []).includes('query'))
})
