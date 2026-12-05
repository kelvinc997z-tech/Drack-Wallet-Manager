// Jalankan: npm test
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { fmtChange, fmtQty, holdingPnl, holdingsPnl, holdingValue, holdingsTotal, normQty, normSymbol, parsePrices, priceKey } from './holdings.ts'

test('Jumlah unit: koma/titik desimal, nol & format salah ditolak', () => {
  assert.equal(normQty('0,0025'), '0.0025')
  assert.equal(normQty(' 1.50 '), '1.5')
  assert.equal(normQty('007'), '7')
  assert.equal(normQty('0'), null)
  assert.equal(normQty('0,000'), null)
  assert.equal(normQty('-1'), null)
  assert.equal(normQty('1.2.3'), null)
  assert.equal(normQty('1.12345678901'), null) // > 10 desimal
  assert.equal(fmtQty('12345.678'), '12.345,678')
  assert.equal(normSymbol(' bbca.jk '), 'BBCA.JK')
  assert.equal(normSymbol('<x>'), null)
  assert.equal(priceKey({ kind: 'CRYPTO', symbol: 'BTC' }), 'c:BTC')
  assert.equal(priceKey({ kind: 'ETF', symbol: 'SPY' }), 's:SPY')
})

test('Konversi qty × harga live dibulatkan ke rupiah; untung/rugi vs harga beli', () => {
  assert.equal(holdingValue('0.0025', 1_520_000_000), 3_800_000)
  assert.equal(holdingValue('0.333', 0.4567), 0) // 0,152 → Rp 0
  assert.equal(holdingValue('3', 0.5), 2) // 1,5 → Rp 2 (setengah dibulatkan ke atas)
  assert.equal(holdingValue('0.1', 33_333), 3_333)
  assert.deepEqual(holdingPnl('0.0025', 1_520_000_000, 1_350_000_000), { rp: 425_000, pct: (425_000 / 3_375_000) * 100 })
  assert.equal(holdingPnl('2', 900, 1_000)!.rp, -200)
  assert.equal(holdingPnl('2', 900, 0), null)
  const hs = [{ id: 1, kind: 'CRYPTO' as const, symbol: 'BTC', name: '', qty: '0.0025', avgCost: 0, note: '' }, { id: 2, kind: 'ETF' as const, symbol: 'SPY', name: '', qty: '1', avgCost: 0, note: '' }]
  assert.equal(holdingsTotal(hs, { 'c:BTC': { price: 1_520_000_000, change24h: 1, currency: 'IDR', native: null } }), 3_800_000) // SPY tanpa harga diabaikan
})

test('Parsing jawaban harga: perubahan 24 jam, entri rusak dibuang', () => {
  const r = parsePrices({ prices: { 'c:BTC': { price: 1.5e9, change24h: -2.345, currency: 'IDR', native: 92000 }, 's:SPY': { price: 9.8e6, change24h: null, currency: 'USD' }, 's:BAD': { price: 'x' }, 'zz:1': { price: 1 } }, updatedAt: 123 })
  assert.deepEqual(Object.keys(r.quotes).sort(), ['c:BTC', 's:SPY'])
  assert.equal(r.quotes['c:BTC'].change24h, -2.345)
  assert.equal(r.quotes['s:SPY'].change24h, null)
  assert.equal(r.quotes['s:SPY'].native, null)
  assert.equal(r.updatedAt, 123)
  assert.deepEqual(parsePrices(null).quotes, {})
  assert.equal(fmtChange(-2.345), '−2,35%')
  assert.equal(fmtChange(1.2), '+1,20%')
  assert.equal(fmtChange(null), '–')
})

test('Logo kripto: tiap koin populer punya logo SVG lokal atau lencana', async () => {
  const { existsSync } = await import('node:fs')
  const { CRYPTO_BADGE, CRYPTO_LOGOS, STOCK_LOGOS, stockLogoKey, POPULAR } = await import('./holdings.ts')
  for (const s of STOCK_LOGOS) assert.ok(existsSync(new URL(`../../public/logos/${stockLogoKey(s)}.png`, import.meta.url)), s)
  for (const s of CRYPTO_LOGOS) assert.ok(existsSync(new URL(`../../public/crypto/${s.toLowerCase()}.svg`, import.meta.url)), s)
  for (const [s] of POPULAR.CRYPTO) assert.ok(CRYPTO_LOGOS.includes(s) || CRYPTO_BADGE[s], s)
})

test('Emas: kunci harga g:XAU, nilai = gram × harga per gram', async () => {
  const { priceKey, holdingValue, parsePrices } = await import('./holdings.ts')
  assert.equal(priceKey({ kind: 'GOLD', symbol: 'XAU' }), 'g:XAU')
  assert.equal(holdingValue('2.5', 1_600_000), 4_000_000)
  assert.equal(parsePrices({ prices: { 'g:XAU': { price: 1_600_000 } } }).quotes['g:XAU'].price, 1_600_000)
})

test('holdingsPnl: akumulasi hanya aset bermodal & berharga', () => {
  const hs = [
    { id: 1, symbol: 'BTC', kind: 'crypto', qty: '1', avgCost: 100 },
    { id: 2, symbol: 'ETH', kind: 'crypto', qty: '2', avgCost: 0 },
  ] as never[]
  const q = { [priceKey(hs[0])]: { price: 150 }, [priceKey(hs[1])]: { price: 10 } } as never
  assert.deepEqual(holdingsPnl(hs, q), { cost: 100, value: 150, rp: 50, pct: 50, counted: 1 })
  assert.equal(holdingsPnl([], {}), null)
})
