import { test } from 'node:test'
import assert from 'node:assert/strict'
import { allow, maskCode, maskUid, resetRateLimits } from '../src/ratelimit.js'
import { handle } from '../src/index.js'

const reqIp = (ip, url = 'https://w/') => new Request(url, { headers: ip ? { 'CF-Connecting-IP': ip } : {} })

test('allow: batas per IP per jendela, jendela baru mereset, tanpa IP tidak dibatasi', () => {
  resetRateLimits()
  const r = reqIp('1.2.3.4')
  assert.deepEqual([1, 2, 3, 4].map(() => allow(r, 't', 3, 1000, 0)), [true, true, true, false])
  assert.equal(allow(reqIp('5.6.7.8'), 't', 3, 1000, 0), true)
  assert.equal(allow(r, 't', 3, 1000, 1000), true)
  assert.equal(allow(reqIp(null), 't', 1, 1000, 0) && allow(reqIp(null), 't', 1, 1000, 0), true)
})

test('maskCode/maskUid tidak membocorkan pengenal utuh', () => {
  assert.equal(maskCode('DRK-1A2B3C4D'), 'DRK-******4D')
  assert.ok(!maskUid('abcdef123456').includes('123456'))
})

test('/prices dibatasi 60/menit per IP: ke-61 mendapat 429', async () => {
  resetRateLimits()
  const f = async () => new Response('{}', { status: 500 })
  let last
  for (let i = 0; i < 61; i++) last = await handle(reqIp('9.9.9.9', 'https://w/prices?ids=c:BTC'), {}, f)
  assert.equal(last.status, 429)
  assert.equal(last.headers.get('Retry-After'), '60')
})
