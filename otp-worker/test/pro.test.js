import { test } from 'node:test'
import assert from 'node:assert/strict'
import { findCode, findNkriCode, saweriaSignature, saweriaWebhook } from '../src/pro.js'

const env = { SAWERIA_STREAM_KEY: 'stream-key', PRO_WEBHOOK_TOKEN: 't'.repeat(64), SUPABASE_URL: 'https://sb.example', SUPABASE_PUBLISHABLE_KEY: 'pk', SUPABASE_SERVICE_KEY: 'sk' }
const donation = { version: '2022.01', created_at: '2026-11-26T10:00:00+00:00', id: 'd-1', type: 'donation', amount_raw: 129000, cut: 6450, donator_name: 'Budi', donator_email: 'b@example.com', message: 'aktivasi drk-1a2b3c4d ya' }

test('findCode: dengan/tanpa tanda hubung, huruf kecil', () => {
  assert.equal(findCode('kode DRK-1A2B3C4D'), 'DRK-1A2B3C4D')
  assert.equal(findCode('drk1a2b3c4d'), 'DRK-1A2B3C4D')
  assert.equal(findCode('tanpa kode'), null)
})

test('Signature cocok dengan HMAC-SHA256 node (vektor dari paket komunitas)', async () => {
  const { createHmac } = await import('node:crypto')
  const exp = createHmac('sha256', 'stream-key').update('2022.01d-1129000Budib@example.com').digest('hex')
  assert.equal(await saweriaSignature('stream-key', donation), exp)
})

test('Webhook: signature salah 403; benar → RPC pro_grant_saweria dengan token & kode', async () => {
  const calls = []
  const f = async (u, o) => { calls.push([u, JSON.parse(o.body)]); return Response.json('ok') }
  const req = (sig, body = donation) => new Request('https://w/saweria', { method: 'POST', headers: { 'Saweria-Callback-Signature': sig }, body: JSON.stringify(body) })
  await assert.rejects(saweriaWebhook(req('00'.repeat(32)), env, f), (e) => e.status === 403)
  const r = await saweriaWebhook(req(await saweriaSignature('stream-key', donation)), env, f)
  assert.equal(r.result, 'ok')
  assert.deepEqual(calls, [['https://sb.example/rest/v1/rpc/pro_grant_saweria', { p_token: env.PRO_WEBHOOK_TOKEN, p_code: 'DRK-1A2B3C4D', p_ref: 'd-1', p_amount: 129000 }]])
  const noCode = { ...donation, id: 'd-2', message: 'semangat!' }
  assert.equal((await saweriaWebhook(req(await saweriaSignature('stream-key', noCode), noCode), env, f)).result, 'no_code')
  assert.equal(calls.length, 1)
})

test('Webhook memakai SUPABASE_SERVICE_KEY bila ada', async () => {
  const seen = []
  const f = async (u, o) => { seen.push(o.headers); return Response.json('ok') }
  const sig = await saweriaSignature('stream-key', donation)
  await saweriaWebhook(new Request('https://w/saweria', { method: 'POST', headers: { 'Saweria-Callback-Signature': sig }, body: JSON.stringify(donation) }), { ...env, SUPABASE_SERVICE_KEY: 'sk' }, f)
  assert.equal(seen[0].apikey, 'sk')
  assert.equal(seen[0].Authorization, undefined)
  await saweriaWebhook(new Request('https://w/saweria', { method: 'POST', headers: { 'Saweria-Callback-Signature': sig }, body: JSON.stringify(donation) }), { ...env, SUPABASE_SERVICE_KEY: 'eyJabc' }, f)
  assert.equal(seen[1].Authorization, 'Bearer eyJabc')
})

test('Tanpa stream key: kunci rahasia di URL webhook (?k=) wajib cocok', async () => {
  const hookEnv = { ...env, SAWERIA_STREAM_KEY: undefined, SAWERIA_HOOK_SECRET: 'h'.repeat(48) }
  const f = async () => Response.json('ok')
  const req = (k) => new Request('https://w/saweria' + (k ? '?k=' + k : ''), { method: 'POST', body: JSON.stringify(donation) })
  await assert.rejects(saweriaWebhook(req(''), hookEnv, f), (e) => e.status === 403)
  await assert.rejects(saweriaWebhook(req('h'.repeat(47)), hookEnv, f), (e) => e.status === 403)
  assert.equal((await saweriaWebhook(req('h'.repeat(48)), hookEnv, f)).result, 'ok')
  await assert.rejects(saweriaWebhook(req('h'.repeat(48)), { ...hookEnv, SAWERIA_HOOK_SECRET: 'pendek' }, f), (e) => e.status === 503)
})

test('Kode NKRI (DRK-N…) dan kode Pro (heksa) tidak pernah tertukar', () => {
  assert.equal(findNkriCode('main dong drk-n2345abc ya'), 'DRK-N2345ABC')
  assert.equal(findNkriCode('DRKN2345ABC'), 'DRK-N2345ABC')
  assert.equal(findNkriCode('drk n2345abc'), 'DRK-N2345ABC')
  assert.equal(findNkriCode('DRK – N2345ABC'), 'DRK-N2345ABC') // tanda pisah otomatis papan ketik HP
  for (const m of ['DRK-N2345ABC', 'drkn2345abc', 'DRK-NABCDEFA', 'DRK-N2345678']) assert.equal(findCode(m), null)
  for (const m of ['DRK-1A2B3C4D', 'drk1a2b3c4d', 'DRK-ABCDEFAB', 'DRK-N2345AB', 'DRK-N2345ABCD', 'tanpa kode']) assert.equal(findNkriCode(m), null)
})

test('Webhook NKRI: diteruskan ke binding; Pro tidak menyentuh NKRI walau NKRI mati', async () => {
  const sent = [], rpc = []
  const f = async (u, o) => { rpc.push(JSON.parse(o.body)); return Response.json('ok') }
  const post = async (body, e) => saweriaWebhook(new Request('https://w/saweria', { method: 'POST', headers: { 'Saweria-Callback-Signature': await saweriaSignature('stream-key', body) }, body: JSON.stringify(body) }), e, f)
  const live = { ...env, NKRI: { bayar: async (x) => { sent.push(x); return 'cocok' } } }
  const nkri = { ...donation, id: 'n-1', amount_raw: 49000, message: 'DRK-N2345ABC' }
  assert.equal((await post(nkri, live)).result, 'nkri_cocok')
  assert.deepEqual(sent, [{ transaksi: 'n-1', kode: 'DRK-N2345ABC', nominal: 49000 }])
  assert.equal(rpc.length, 0)
  // Pesan berisi dua kode: jalur Pro menang, persis seperti sebelum ada NKRI
  assert.equal((await post({ ...donation, message: 'DRK-N2345ABC DRK-1A2B3C4D' }, live)).result, 'ok')
  assert.equal(sent.length, 1)
  // NKRI mati atau binding tidak ada: pembayaran NKRI 503, jalur Pro tetap jalan
  for (const e of [env, { ...env, NKRI: { bayar: async () => { throw new Error('mati') } } }]) {
    await assert.rejects(post(nkri, e), (x) => x.status === 503)
    assert.equal((await post(donation, e)).result, 'ok')
    assert.equal((await post({ ...donation, message: 'semangat!' }, e)).result, 'no_code')
  }
})
