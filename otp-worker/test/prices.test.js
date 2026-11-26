import { test } from 'node:test'
import assert from 'node:assert/strict'
import { COINS, MAX_IDS, fetchPrices, parseCoinGecko, parseIds, parseYahoo, pricesResponse, toIdr } from '../src/prices.js'
import { handle } from '../src/index.js'

// Sumber harga tiruan: tidak ada panggilan jaringan sungguhan
const CG = { bitcoin: { idr: 1_500_000_000, usd: 92_000, idr_24h_change: 2.5 }, ethereum: { idr: 50_000_000, usd: 3_100, idr_24h_change: -1.25 }, tether: { idr: 16_300, usd: 1 } }
const yahoo = (price, currency, prev) => ({ chart: { result: [{ meta: { regularMarketPrice: price, currency, chartPreviousClose: prev } }] } })
function fakeFetch(log = []) {
  return async (url) => {
    log.push(url)
    const u = new URL(url)
    if (u.hostname === 'api.coingecko.com') return Response.json(CG)
    if (u.pathname.endsWith('/SPY')) return Response.json(yahoo(600, 'USD', 594))
    if (u.pathname.endsWith('/BBCA.JK')) return Response.json(yahoo(9_875, 'IDR', 10_000))
    if (u.pathname.endsWith('/7203.T')) return Response.json(yahoo(2_500, 'JPY', 2_400))
    return new Response('not found', { status: 404 })
  }
}

test('parseIds: awalan, huruf, duplikat, batas & validasi', () => {
  assert.deepEqual(parseIds('btc, s:spy,c:BTC, BBCA.JK').map((i) => i.key), ['c:BTC', 's:BBCA.JK', 's:SPY'])
  assert.throws(() => parseIds(''), /wajib/)
  assert.throws(() => parseIds('s:<script>'), /tidak valid/)
  assert.deepEqual(parseIds('c:NOTACOIN').map((i) => i.key), ['c:NOTACOIN'])
  assert.throws(() => parseIds(Array.from({ length: MAX_IDS + 1 }, (_, i) => `s:A${i}`).join(',')), /Maksimal/)
  assert.ok(Object.keys(COINS).length >= 30)
})

test('parse CoinGecko & Yahoo: harga IDR, perubahan 24 jam, kurs USD', () => {
  const r = parseCoinGecko(CG, ['BTC', 'ETH', 'SOL'])
  assert.deepEqual(r.prices.BTC, { price: 1_500_000_000, change24h: 2.5, currency: 'IDR', native: 92_000 })
  assert.equal(r.prices.ETH.change24h, -1.25)
  assert.equal(r.prices.SOL, undefined)
  assert.equal(r.usdIdr, 16_300)
  const q = parseYahoo(yahoo(600, 'usd', 594))
  assert.equal(q.currency, 'USD'); assert.ok(Math.abs(q.change24h - 1.0101) < 1e-3)
  assert.equal(parseYahoo({ chart: { result: [{ meta: { regularMarketPrice: 5, currency: 'IDR', previousClose: 4 } }] } }).change24h, 25)
  assert.equal(parseYahoo({ chart: { result: null } }), null)
  assert.equal(toIdr({ native: 600, currency: 'USD' }, 16_300), 9_780_000)
  assert.equal(toIdr({ native: 1, currency: 'JPY' }, 16_300), null)
})

test('fetchPrices: gabungan kripto + ETF/saham, yang gagal masuk missing', async () => {
  const log = []
  const r = await fetchPrices(parseIds('c:BTC,c:ETH,s:SPY,s:BBCA.JK,s:7203.T,s:NOPE,c:NOTACOIN'), fakeFetch(log))
  assert.equal(r.prices['c:BTC'].price, 1_500_000_000)
  assert.equal(r.prices['s:SPY'].price, 600 * 16_300)
  assert.equal(r.prices['s:BBCA.JK'].price, 9_875)
  assert.ok(Math.abs(r.prices['s:BBCA.JK'].change24h + 1.25) < 1e-9)
  assert.deepEqual(r.missing.sort(), ['c:NOTACOIN', 's:7203.T', 's:NOPE'])
  assert.equal(log.filter((u) => u.includes('coingecko')).length, 1)
  assert.match(log.find((u) => u.includes('coingecko')), /include_24hr_change=true/)
})

test('pricesResponse: cache dipakai pada permintaan kedua', async () => {
  const store = new Map()
  const cache = { match: async (k) => store.get(k.url)?.clone(), put: async (k, v) => { store.set(k.url, v) } }
  const log = []
  const url = new URL('https://w.dev/prices?ids=s:SPY,c:btc')
  const a = await pricesResponse(url, fakeFetch(log), {}, cache)
  assert.equal(a.headers.get('X-Cache'), 'MISS')
  assert.match(a.headers.get('Cache-Control'), /max-age=45/)
  const n = log.length
  const b = await pricesResponse(new URL('https://w.dev/prices?ids=c:BTC,s:SPY'), fakeFetch(log), {}, cache)
  assert.equal(b.headers.get('X-Cache'), 'HIT')
  assert.equal(log.length, n)
  assert.equal((await b.json()).prices['c:BTC'].price, 1_500_000_000)
})

test('GET /prices lewat handle: CORS, galat 400, endpoint lama tetap', async () => {
  const env = { ALLOWED_ORIGINS: 'https://drack.app' }
  const ok = await handle(new Request('https://w.dev/prices?ids=c:ETH', { headers: { Origin: 'https://drack.app' } }), env, fakeFetch())
  assert.equal(ok.status, 200)
  assert.equal(ok.headers.get('Access-Control-Allow-Origin'), 'https://drack.app')
  assert.equal((await ok.json()).prices['c:ETH'].change24h, -1.25)
  const bad = await handle(new Request('https://w.dev/prices?ids=s:<x>'), env, fakeFetch())
  assert.equal(bad.status, 400)
  const blocked = await handle(new Request('https://w.dev/prices?ids=c:ETH', { headers: { Origin: 'https://jahat.example' } }), env, fakeFetch())
  assert.equal(blocked.status, 403)
  assert.equal((await handle(new Request('https://w.dev/otp/request'), env, fakeFetch())).status, 404) // GET ke endpoint POST tetap 404
})

test('Cadangan: CoinGecko & Yahoo query1 ditolak → Binance + Indodax + Yahoo query2', async () => {
  const f = async (url) => {
    const u = new URL(url)
    if (u.hostname === 'api.coingecko.com' || u.hostname === 'query1.finance.yahoo.com') return new Response('blocked', { status: 403 })
    if (u.hostname === 'indodax.com') return Response.json({ ticker: { last: '16000' } })
    if (u.hostname === 'data-api.binance.vision') return Response.json([{ symbol: 'BTCUSDT', lastPrice: '90000', priceChangePercent: '-3.1' }])
    if (u.hostname === 'query2.finance.yahoo.com' && u.pathname.endsWith('/SPY')) return Response.json(yahoo(600, 'USD', 594))
    return new Response('nf', { status: 404 })
  }
  const r = await fetchPrices(parseIds('c:BTC,c:USDT,s:SPY'), f)
  assert.equal(r.usdIdr, 16_000)
  assert.equal(r.prices['c:BTC'].price, 90_000 * 16_000)
  assert.equal(r.prices['c:BTC'].change24h, -3.1)
  assert.equal(r.prices['c:USDT'].price, 16_000)
  assert.equal(r.prices['s:SPY'].price, 600 * 16_000)
  assert.deepEqual(r.missing, [])
  assert.ok(r.errors.some((e) => e.startsWith('coingecko')))
})

test('Kurs cadangan dari Yahoo IDR=X bila CoinGecko 429 & Indodax 403', async () => {
  const f = async (url) => {
    const u = new URL(url)
    if (u.hostname === 'api.coingecko.com') return new Response('rate', { status: 429 })
    if (u.hostname === 'indodax.com') return new Response('no', { status: 403 })
    if (u.hostname === 'data-api.binance.vision') return Response.json([{ symbol: 'ETHUSDT', lastPrice: '3000', priceChangePercent: '1' }])
    if (u.pathname.endsWith('/IDR%3DX') || u.pathname.endsWith('/IDR=X')) return Response.json(yahoo(16_500, 'IDR', 16_400))
    if (u.pathname.endsWith('/SPY')) return Response.json(yahoo(600, 'USD', 594))
    return new Response('nf', { status: 404 })
  }
  const r = await fetchPrices(parseIds('c:ETH,s:SPY'), f)
  assert.equal(r.usdIdr, 16_500)
  assert.equal(r.prices['c:ETH'].price, 3000 * 16_500)
  assert.equal(r.prices['s:SPY'].price, 600 * 16_500)
  assert.deepEqual(r.missing, [])
})

test('Kripto cadangan terakhir dari Yahoo SYMBOL-USD bila CoinGecko & Binance menolak', async () => {
  const f = async (url) => {
    const u = new URL(url)
    if (['api.coingecko.com', 'data-api.binance.vision', 'indodax.com'].includes(u.hostname)) return new Response('no', { status: 403 })
    const sym = decodeURIComponent(u.pathname.split('/').pop())
    if (sym === 'IDR=X') return Response.json(yahoo(16_000, 'IDR', 16_000))
    if (sym === 'BTC-USD') return Response.json(yahoo(90_000, 'USD', 92_000))
    return new Response('nf', { status: 404 })
  }
  const r = await fetchPrices(parseIds('c:BTC,c:PEPE'), f)
  assert.equal(r.prices['c:BTC'].price, 90_000 * 16_000)
  assert.ok(r.prices['c:BTC'].change24h < 0)
  assert.deepEqual(r.missing, ['c:PEPE'])
})

test('Kripto dengan ID Yahoo bernomor (HYPE → HYPE32196-USD)', async () => {
  const f = async (url) => {
    const u = new URL(url)
    if (u.hostname !== 'query1.finance.yahoo.com' && u.hostname !== 'query2.finance.yahoo.com') return new Response('no', { status: 403 })
    const sym = decodeURIComponent(u.pathname.split('/').pop())
    if (sym === 'IDR=X') return Response.json(yahoo(16_000, 'IDR', 16_000))
    if (sym === 'HYPE32196-USD') return Response.json(yahoo(60, 'USD', 58))
    return new Response('nf', { status: 404 })
  }
  const r = await fetchPrices(parseIds('c:HYPE'), f)
  assert.equal(r.prices['c:HYPE'].price, 60 * 16_000)
  assert.deepEqual(r.missing, [])
})

test('Kurs fx: rupiah per unit (USD dari kurs konversi, lainnya Yahoo KODEIDR=X), kode asing ditolak', async () => {
  assert.deepEqual(parseIds('fx:usd,fx:SGD').map((i) => i.key), ['fx:SGD', 'fx:USD'])
  assert.throws(() => parseIds('fx:XYZ'), /belum didukung/)
  const f = fakeFetch()
  const fx = async (url) => {
    const p = new URL(url).pathname
    if (p.endsWith('/SGDIDR%3DX') || p.endsWith('/SGDIDR=X')) return Response.json(yahoo(12_150, 'IDR', 12_000))
    if (p.endsWith('/JPYIDR%3DX') || p.endsWith('/JPYIDR=X')) return Response.json(yahoo(105.4, 'IDR', 105.4))
    return f(url)
  }
  const r = await fetchPrices(parseIds('fx:USD,fx:SGD,fx:JPY,fx:EUR,c:BTC'), fx)
  assert.equal(r.prices['fx:USD'].price, 16_300)
  assert.equal(r.prices['fx:SGD'].price, 12_150)
  assert.equal(r.prices['fx:SGD'].change24h, 1.25)
  assert.equal(r.prices['fx:JPY'].price, 105.4)
  assert.ok(r.missing.includes('fx:EUR')) // sumber gagal → missing, tidak menggagalkan yang lain
  assert.equal(r.prices['c:BTC'].price, 1_500_000_000)
})

test('Emas digital g:XAU = GC=F (USD/oz) × kurs ÷ 31,1035 per gram; logam lain → missing, tidak 400', async () => {
  const f = async (url) => {
    const u = new URL(url)
    if (!u.hostname.endsWith('finance.yahoo.com')) return new Response('no', { status: 403 })
    const sym = decodeURIComponent(u.pathname.split('/').pop())
    if (sym === 'IDR=X') return Response.json(yahoo(16_000, 'IDR', 16_000))
    if (sym === 'GC=F') return Response.json(yahoo(3_110.34768, 'USD', 3_000))
    return new Response('nf', { status: 404 })
  }
  const r = await fetchPrices(parseIds('g:XAU,g:XAG'), f)
  assert.ok(Math.abs(r.prices['g:XAU'].price - 1_600_000) < 1)
  assert.ok(Math.abs(r.prices['g:XAU'].native - 100) < 1e-6)
  assert.equal(r.prices['s:GC=F'], undefined) // hanya diambil untuk emas, tidak ikut dijawab
  assert.deepEqual(r.missing, ['g:XAG'])
})
