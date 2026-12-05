// GET /prices?ids=c:BTC,c:ETH,s:SPY,s:BBCA.JK — harga terkini untuk pelacak aset (tanpa kunci rahasia).
// c: = kripto (CoinGecko, peta simbol → id di bawah), s: = ETF/saham (Yahoo Finance chart).
// g:XAU = emas per gram dalam IDR (emas digital: Pluang, Tokopedia Emas, Pegadaian…), dari GC=F (USD/troy ons) × kurs ÷ 31,1035.
// fx: = kurs mata uang → IDR (fx:USD, fx:SGD, …; Yahoo {KODE}IDR=X, USD memakai kurs USD→IDR yang sama dengan konversi).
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
  HYPE: 'hyperliquid', TAO: 'bittensor', ENA: 'ethena', ONDO: 'ondo-finance', AAVE: 'aave', RENDER: 'render-token', FET: 'fetch-ai', INJ: 'injective-protocol', SEI: 'sei-network', TIA: 'celestia', JUP: 'jupiter-exchange-solana', WIF: 'dogwifcoin', BONK: 'bonk', ICP: 'internet-computer', HBAR: 'hedera-hashgraph', XMR: 'monero', ALGO: 'algorand', WLD: 'worldcoin-wld', STRK: 'starknet', QRL: 'quantum-resistant-ledger', QANX: 'qanplatform', ABEL: 'abelian', MCM: 'mochimo', CELL: 'cellframe', QNT: 'quant-network',
}

/** Yahoo memakai ID bernomor untuk koin yang simbolnya bentrok (mis. HYPE32196-USD); lainnya SYMBOL-USD. */
export const YAHOO_ID = { POL: 'POL28321', MATIC: 'POL28321', SUI: 'SUI20947', APT: 'APT21794', PEPE: 'PEPE24478', HYPE: 'HYPE32196', TAO: 'TAO22974', JUP: 'JUP29210' }

/** Mata uang tampilan yang didukung untuk fx: (kurs = rupiah per 1 unit). */
export const FX = ['USD', 'SGD', 'MYR', 'EUR', 'JPY', 'CNY', 'AUD', 'GBP']

/** Gram per troy ons (harga emas dunia dikutip per troy ons). */
export const GRAM_PER_OZ = 31.1034768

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
    const m = /^(?:(c|s|fx|g):)?(.+)$/i.exec(p)
    const symbol = m[2].toUpperCase()
    if (m[1]?.toLowerCase() === 'fx' && !FX.includes(symbol)) throw new HttpError(400, 'invalid-argument', `Mata uang belum didukung: ${symbol.slice(0, 8)}`)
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

/** Cadangan kripto (CoinGecko sering menolak IP Cloudflare): Binance data-api → { BTC: { price(USD), change24h } }. */
export function parseBinance(arr, symbols) {
  const out = {}
  for (const s of symbols) {
    if (s === 'USDT' || s === 'USDC') { out[s] = { usd: 1, change24h: 0 }; continue }
    const r = Array.isArray(arr) ? arr.find((x) => x?.symbol === `${s === 'MATIC' ? 'POL' : s}USDT`) : null
    const usd = r ? Number(r.lastPrice) : NaN
    if (Number.isFinite(usd) && usd > 0) out[s] = { usd, change24h: Number.isFinite(Number(r.priceChangePercent)) ? Number(r.priceChangePercent) : null }
  }
  return out
}

/** Kurs USD→IDR cadangan dari Indodax (USDT/IDR). */
export const parseIndodaxUsdt = (j) => { const v = Number(j?.ticker?.last); return Number.isFinite(v) && v > 0 ? v : null }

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
  const unsupported = ids.filter((i) => (i.kind === 'c' && !COINS[i.symbol]) || (i.kind === 'g' && i.symbol !== 'XAU')).map((i) => i.key)
  const stocks = ids.filter((i) => i.kind === 's').map((i) => i.symbol)
  const fxs = ids.filter((i) => i.kind === 'fx').map((i) => i.symbol)
  const gold = ids.some((i) => i.key === 'g:XAU')
  const fetchStocks = gold && !stocks.includes('GC=F') ? [...stocks, 'GC=F'] : stocks
  const cgIds = [...new Set([...coins.map((s) => COINS[s]), 'tether'])]
  const cgUrl = `https://api.coingecko.com/api/v3/simple/price?ids=${cgIds.join(',')}&vs_currencies=idr,usd&include_24hr_change=true`
  const get = async (url) => {
    const r = await fetchImpl(url, { headers: { Accept: 'application/json', 'User-Agent': 'Mozilla/5.0 (compatible; DrackWallet/1.0)' } })
    if (!r.ok) throw new Error(`HTTP ${r.status}`)
    return r.json()
  }
  const errors = []
  const fail = (src) => (e) => { errors.push(`${src}: ${e.message}`); return null }
  const yahoo = (s) => get(`https://query1.finance.yahoo.com/v8/finance/chart/${encodeURIComponent(s)}?range=1d&interval=1d`)
    .catch(() => get(`https://query2.finance.yahoo.com/v8/finance/chart/${encodeURIComponent(s)}?range=1d&interval=1d`))
    .catch(fail(`yahoo ${s}`))
  const fxOthers = fxs.filter((c) => c !== 'USD')
  const [cg, ...rest] = await Promise.all([get(cgUrl).catch(fail('coingecko')), ...fetchStocks.map(yahoo), ...fxOthers.map((c) => yahoo(`${c}IDR=X`))])
  const ys = rest.slice(0, fetchStocks.length)
  const fy = rest.slice(fetchStocks.length)
  let { prices: cp, usdIdr } = parseCoinGecko(cg, coins)
  // Cadangan bila CoinGecko gagal / kosong: Binance (USD) + Indodax (kurs USDT/IDR)
  if (usdIdr == null) { const fx = parseYahoo(await yahoo('IDR=X')); if (fx?.currency === 'IDR' && fx.native > 1000) usdIdr = fx.native }
  if (usdIdr == null) usdIdr = parseIndodaxUsdt(await get('https://indodax.com/api/ticker/usdtidr').catch(fail('indodax')))
  const lack = coins.filter((s) => !cp[s])
  if (lack.length && usdIdr) {
    const pairs = [...new Set(lack.filter((s) => s !== 'USDT' && s !== 'USDC').map((s) => `"${s === 'MATIC' ? 'POL' : s}USDT"`))]
    const arr = pairs.length ? await get(`https://data-api.binance.vision/api/v3/ticker/24hr?symbols=${encodeURIComponent(`[${pairs.join(',')}]`)}`).catch(fail('binance')) : []
    for (const [s, q] of Object.entries(parseBinance(arr, lack))) cp[s] = { price: q.usd * usdIdr, change24h: q.change24h, currency: 'IDR', native: q.usd }
  }
  // Cadangan terakhir kripto: Yahoo SYMBOL-USD (Binance juga sering menolak IP Cloudflare)
  const still = coins.filter((c) => !cp[c])
  if (still.length && usdIdr) {
    const qs = await Promise.all(still.map((c) => yahoo(`${YAHOO_ID[c] ?? c}-USD`)))
    still.forEach((c, i) => { const q = parseYahoo(qs[i]); if (q?.currency === 'USD') cp[c] = { price: q.native * usdIdr, change24h: q.change24h, currency: 'IDR', native: q.native } })
  }
  const prices = {}
  const missing = [...unsupported]
  for (const s of coins) cp[s] ? (prices[`c:${s}`] = cp[s]) : missing.push(`c:${s}`)
  stocks.forEach((s, i) => {
    const q = parseYahoo(ys[i])
    const idr = q ? toIdr(q, usdIdr) : null
    if (q && idr != null) prices[`s:${s}`] = { price: idr, change24h: q.change24h, currency: q.currency, native: q.native }
    else missing.push(`s:${s}`)
  })
  if (gold) {
    const q = parseYahoo(ys[fetchStocks.indexOf('GC=F')])
    const idr = q ? toIdr(q, usdIdr) : null
    if (q && idr != null) prices['g:XAU'] = { price: idr / GRAM_PER_OZ, change24h: q.change24h, currency: q.currency, native: q.native / GRAM_PER_OZ }
    else missing.push('g:XAU')
  }
  // Kurs: rupiah per 1 unit mata uang (USD dari kurs konversi; lainnya Yahoo {KODE}IDR=X)
  for (const c of fxs) {
    const q = c === 'USD' ? null : parseYahoo(fy[fxOthers.indexOf(c)])
    const rate = c === 'USD' ? usdIdr : q?.currency === 'IDR' ? q.native : null
    if (rate && rate > 0) prices[`fx:${c}`] = { price: rate, change24h: q?.change24h ?? null, currency: 'IDR', native: rate }
    else missing.push(`fx:${c}`)
  }
  return { prices, usdIdr, updatedAt: Date.now(), missing, ...(errors.length ? { errors } : {}) }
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
