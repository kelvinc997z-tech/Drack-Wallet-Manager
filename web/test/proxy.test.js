// Jalankan: npm test
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { onRequest } from '../functions/api/[[path]].js'

test('Proxy /api: hanya prices & klepon, query + method + body diteruskan ke Worker', async () => {
  const seen = []
  const env = { API: { fetch: async (r) => { seen.push([r.method, new URL(r.url).pathname + new URL(r.url).search, r.method === 'POST' ? await r.text() : null, r.headers.get('authorization')]); return new Response('ok') } } }
  const get = new Request('https://drack.site/api/prices?ids=c:BTC,fx:USD')
  assert.equal(await (await onRequest({ request: get, params: { path: ['prices'] }, env })).text(), 'ok')
  const post = new Request('https://drack.site/api/klepon', { method: 'POST', body: '{"q":1}', headers: { Authorization: 'Bearer t' } })
  await onRequest({ request: post, params: { path: ['klepon'] }, env })
  assert.deepEqual(seen, [['GET', '/prices?ids=c:BTC,fx:USD', null, null], ['POST', '/klepon', '{"q":1}', 'Bearer t']])
  for (const p of [['otp', 'request'], ['..'], []]) assert.equal((await onRequest({ request: get, params: { path: p }, env })).status, 404)
  assert.equal(seen.length, 2)
})
