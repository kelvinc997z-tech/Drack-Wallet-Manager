// GET /prices?ids=c:BTC,c:ETH,s:SPY,s:BBCA.JK — harga terkini untuk pelacak aset (tanpa kunci rahasia).
// c: = kripto (CoinGecko, peta simbol → id di bawah), s: = ETF/saham (Yahoo Finance chart).
// Tanpa awalan: kripto bila simbol ada di peta, selain itu ETF/saham.
// Jawaban: { prices: { "c:BTC": { price, change24h, currency, native } }, usdIdr, updatedAt, missing: [] }
//   price = harga dalam IDR (desimal), native = harga di mata uang asli, change24h = perubahan 24 jam dalam %.
import { HttpError } from './google.js'

export const COINS = {
  BTC: 'bitcoin', ETH: 'ethereum', SOL: 'solana', BNB: 'binancecoin', XRP: 'ripple', USDT: 'tether', USDC: 'usd-coin',
  DOGE: 'dogecoin', ADA: 'cardano', TRX: 'tron', TON: 'the-open-network', AVAX: 'avalanche-2', DOT: 'polkadot',
  LINK: 'chainlink', POL: 'polygon-ecosystem-token', MATIC: 'polygon-ecosystem-token', SHIB: 'shiba-inu', LTC: 'litecoin',
  BCH: 'bitcoin-cash', ATOM: 'cosmos', NEAR: 'near', APT: 'aptos', ARB: 'arbitrum', OP: 'optimism', SUI: 'sui',
  KAS: 'kaspa', PEPE: 'pepe', UNI: 'uniswap', XLM: 'stellar', ETC: 'ethereum-classic', FIL: 'filecoin',
}

export const MAX_IDS = 40
export const CACHE_S = 45
const SYMBOL = /^[A-Z0-9^][A-Z0-9.\-=]{0,19}$/

/** "c:btc, s:SPY" → [{ key: 'c:BTC', kind: 'c', symbol: 'BTC' }, …]; tolak format salah / terlalu banyak. */
export function parseIds(raw) {
  const parts = String(raw || '').split(',').map((s) => s.trim()).filter(Boolean)
  if (!parts.length) throw new HttpError(400, 'invalid-argument', 'Parameter ids wajib diisi.')
  if (parts.length > MAX_IDS) throw new HttpError(400, 'invalid-argument', `Maksimal ${MAX_IDS} simbol per permintaan.`)
  const out = new Map()
  for (const p of parts) {
    const m = /^(?:([cs]):)?(.+)$/i.exec(p)
    const symbol = m[2].toUpperCase()
    if (!SYMBOL.test(symbol)) throw new HttpError(400, 'invalid-argument', `Simbol tidak valid: ${p.slice(0, 24)}`)
    const kind = m[1] ? m[1].toLowerCase() : COINS[symbol] ? 'c' : 's'
    out.set(`${kind}:${symbol}`, { key: `${kind}:${symbol}`, kind, symbol })
  }
  return [...out.values()].sort((a, b) => a.key.localeCompare(b.key))
}

const pct = (now, prev) => (prev > 0 && Number.isFinite(now) ? ((now - prev) / prev) * 100 : null)
const num = (v) => (typeof v === 'number' && Number.isFinite(v) ? v : null)

/** Jawaban CoinGecko simple/price → { BTC: { price, change24h, native } } dan kurs USD→IDR (dari USDT). */
export function parseCoinGecko(j, symbols) {
  const out = {}
  for (const s of symbols) {
    const r = j?.[COINS[s]]
    const idr = num(r?.idr)
    if (idr == null) continue
    out[s] = { price: idr, change24h: num(r.idr_24h_change), currency: 'IDR', native: num(r.usd) }
  }
  const t = j?.tether
  const usdIdr = num(t?.idr) && num(t?.usd) ? t.idr / t.usd : null
  return { prices: out, usdIdr }
}

/** Jawaban Yahoo chart → { native, currency, change24h } (perubahan dari penutupan sebelumnya). */
export function parseYahoo(j) {
  const m = j?.chart?.result?.[0]?.meta
  const price = num(m?.regularMarketPrice)
  if (price == null || typeof m.currency !== 'string') return null
  const prev = num(m.chartPreviousClose) ?? num(m.previousClose)
  return { native: price, currency: m.currency.toUpperCase(), change24h: pct(price, prev) }
}

/** Konversi ke IDR; mata uang selain IDR/USD tidak dikonversi (price = null). */
export function toIdr(q, usdIdr) {
  if (q.currency === 'IDR') return q.native
  if (q.currency === 'USD' && usdIdr) return q.native * usdIdr
  return null
}

export async function fetchPrices(ids, fetchImpl) {
  // Kripto di luar peta tidak didukung: dilaporkan di missing, tidak menggagalkan simbol lain
  const coins = ids.filter((i) => i.kind === 'c' && COINS[i.symbol]).map((i) => i.symbol)
  const unsupported = ids.filter((i) => i.kind === 'c' && !COINS[i.symbol]).map((i) => i.key)
  const stocks = ids.filter((i) => i.kind === 's').map((i) => i.symbol)
  const cgIds = [...new Set([...coins.map((s) => COINS[s]), 'tether'])]
  const cgUrl = `https://api.coingecko.com/api/v3/simple/price?ids=${cgIds.join(',')}&vs_currencies=idr,usd&include_24hr_change=true`
  const get = async (url) => {
    const r = await fetchImpl(url, { headers: { Accept: 'application/json', 'User-Agent': 'Mozilla/5.0 (compatible; DrackWallet/1.0)' } })
    if (!r.ok) throw new Error(`HTTP ${r.status}`)
    return r.json()
  }
  const [cg, ...ys] = await Promise.all([
    get(cgUrl).catch((e) => { console.warn('CoinGecko gagal', e.message); return null }),
    ...stocks.map((s) => get(`https://query1.finance.yahoo.com/v8/finance/chart/${encodeURIComponent(s)}?range=1d&interval=1d`).catch(() => null)),
  ])
  const { prices: cp, usdIdr } = parseCoinGecko(cg, coins)
  const prices = {}
  const missing = [...unsupported]
  for (const s of coins) cp[s] ? (prices[`c:${s}`] = cp[s]) : missing.push(`c:${s}`)
  stocks.forEach((s, i) => {
    const q = parseYahoo(ys[i])
    const idr = q ? toIdr(q, usdIdr) : null
    if (q && idr != null) prices[`s:${s}`] = { price: idr, change24h: q.change24h, currency: q.currency, native: q.native }
    else missing.push(`s:${s}`)
  })
  return { prices, usdIdr, updatedAt: Date.now(), missing }
}

/** Handler GET /prices dengan Cache API (CACHE_S detik) agar polling banyak pengguna tidak membanjiri sumber harga. */
export async function pricesResponse(url, fetchImpl, cors, cache = globalThis.caches?.default) {
  const ids = parseIds(url.searchParams.get('ids'))
  const key = new Request(`https://cache.drack/prices?ids=${ids.map((i) => i.key).join(',')}`)
  const headers = { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': `public, max-age=${CACHE_S}` }
  const hit = cache ? await cache.match(key).catch(() => null) : null
  if (hit) return new Response(hit.body, { status: 200, headers: { ...headers, ...cors, 'X-Cache': 'HIT' } })
  const body = JSON.stringify(await fetchPrices(ids, fetchImpl))
  if (cache) await cache.put(key, new Response(body, { headers })).catch(() => {})
  return new Response(body, { status: 200, headers: { ...headers, ...cors, 'X-Cache': 'MISS' } })
}
