import { test } from 'node:test'
import assert from 'node:assert/strict'
import { LOGO_DOMAINS, logoResponse, pngWidth } from '../src/logo.js'

const png = (w) => { const b = new Uint8Array(40); b.set([137, 80, 78, 71, 13, 10, 26, 10]); b[16] = w >>> 24; b[17] = (w >>> 16) & 255; b[18] = (w >>> 8) & 255; b[19] = w & 255; return b.buffer }

test('pngWidth membaca IHDR; bukan PNG → 0', () => {
  assert.equal(pngWidth(png(128)), 128)
  assert.equal(pngWidth(new TextEncoder().encode('<html>').buffer), 0)
})

test('/logo: hanya kunci terdaftar, PNG ≥ 32 px, sisanya 404', async () => {
  const seen = []
  const f = async (u) => { seen.push(new URL(u).searchParams.get('url')); return new Response(u.includes('bca.co.id') ? png(64) : png(16)) }
  const get = (k) => logoResponse(new URL('https://x/logo?k=' + encodeURIComponent(k)), f, { 'Access-Control-Allow-Origin': 'https://drack.site' }, null)
  const ok = await get('bk:bca')
  assert.equal(ok.status, 200); assert.equal(ok.headers.get('content-type'), 'image/png')
  assert.equal((await get('s:AMD')).status, 404) // 16 px: terlalu buram
  assert.equal((await get('https://evil.example')).status, 404)
  assert.equal((await get('constructor')).status, 404)
  assert.deepEqual(seen, ['https://bca.co.id', 'https://amd.com'])
  assert.ok(Object.values(LOGO_DOMAINS).every((d) => /^[a-z0-9.-]+\.[a-z]{2,}$/.test(d)))
})
