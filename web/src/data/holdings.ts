/**
 * Pelacak aset kripto / ETF / saham: logika murni (bisa diuji di node). Sama dengan Holdings.kt di Android.
 * qty disimpan sebagai string desimal ("0.0025") agar presisi aman; harga dari Worker /prices dalam IDR.
 */
import type { Holding, HoldingKind } from '../types'

export const PRICES_URL = 'https://drack-otp.kelvinc997z.workers.dev/prices'
export const POLL_MS = 45_000

export interface Quote { price: number; change24h: number | null; currency: string; native: number | null }

const QTY = /^[0-9]{1,15}(\.[0-9]{1,10})?$/
const SYMBOL = /^[A-Z0-9^][A-Z0-9.=-]{0,19}$/

/** Input pengguna "0,0025" / "1.5" / " 3 " → string kanonik "0.0025" / "1.5" / "3"; tidak valid atau 0 → null. */
export function normQty(input: string): string | null {
  const s = input.trim().replace(/\s/g, '').replace(',', '.')
  if (!QTY.test(s)) return null
  const [i, f = ''] = s.split('.')
  const int = i.replace(/^0+(?=\d)/, '')
  const frac = f.replace(/0+$/, '')
  const out = frac ? `${int}.${frac}` : int
  return Number(out) > 0 ? out : null
}

export const normSymbol = (s: string) => {
  const u = s.trim().toUpperCase()
  return SYMBOL.test(u) ? u : null
}

/** Kunci harga untuk Worker: c: kripto, s: ETF/saham. */
export const priceKey = (h: Pick<Holding, 'kind' | 'symbol'>) => (h.kind === 'CRYPTO' ? 'c:' : 's:') + h.symbol

/** Nilai rupiah = qty × harga, dibulatkan ke rupiah terdekat. */
export const holdingValue = (qty: string, price: number) => Math.round(Number(qty) * price)

/** Untung/rugi terhadap harga beli rata-rata (rupiah per unit); tanpa harga beli → null. */
export function holdingPnl(qty: string, price: number, avgCost: number): { rp: number; pct: number } | null {
  if (!(avgCost > 0)) return null
  const cost = Math.round(Number(qty) * avgCost)
  const rp = holdingValue(qty, price) - cost
  return { rp, pct: cost > 0 ? (rp / cost) * 100 : 0 }
}

/** Total nilai pasar semua holding yang punya harga. */
export const holdingsTotal = (hs: Holding[], q: Record<string, Quote>) =>
  hs.reduce((s, h) => { const p = q[priceKey(h)]; return p ? s + holdingValue(h.qty, p.price) : s }, 0)

const finite = (v: unknown): v is number => typeof v === 'number' && Number.isFinite(v)

/** Jawaban Worker → peta kunci → harga; entri rusak dibuang. */
export function parsePrices(j: unknown): { quotes: Record<string, Quote>; updatedAt: number } {
  const o = (j ?? {}) as { prices?: Record<string, Record<string, unknown>>; updatedAt?: unknown }
  const quotes: Record<string, Quote> = {}
  for (const [k, v] of Object.entries(o.prices ?? {})) {
    if (!/^(c|s|fx):/.test(k) || !v || !finite(v.price) || v.price < 0) continue
    quotes[k] = { price: v.price, change24h: finite(v.change24h) ? v.change24h : null, currency: typeof v.currency === 'string' ? v.currency : 'IDR', native: finite(v.native) ? v.native : null }
  }
  return { quotes, updatedAt: finite(o.updatedAt) ? o.updatedAt : Date.now() }
}

/** "0.0025" → "0,0025"; ribuan dengan titik (format Indonesia). */
export function fmtQty(q: string) {
  const [i, f] = q.split('.')
  return i.replace(/\B(?=(\d{3})+(?!\d))/g, '.') + (f ? ',' + f : '')
}

/** Harga satuan: di bawah Rp 1.000 tampil dengan desimal (mis. koin murah). */
export function fmtPrice(v: number) {
  const nf = new Intl.NumberFormat('id-ID', { maximumFractionDigits: v < 1 ? 6 : v < 1000 ? 2 : 0 })
  return 'Rp ' + nf.format(v)
}

export const fmtChange = (c: number | null) => (c == null ? '–' : (c > 0 ? '+' : c < 0 ? '−' : '') + Math.abs(c).toFixed(2).replace('.', ',') + '%')

export const POPULAR: Record<HoldingKind, [symbol: string, name: string][]> = {
  CRYPTO: [['BTC', 'Bitcoin'], ['ETH', 'Ethereum'], ['SOL', 'Solana'], ['BNB', 'BNB'], ['XRP', 'XRP'], ['USDT', 'Tether'], ['USDC', 'USD Coin'], ['DOGE', 'Dogecoin'],
    ['ADA', 'Cardano'], ['TRX', 'TRON'], ['TON', 'Toncoin'], ['AVAX', 'Avalanche'], ['DOT', 'Polkadot'], ['LINK', 'Chainlink'], ['POL', 'Polygon'], ['SHIB', 'Shiba Inu'],
    ['LTC', 'Litecoin'], ['BCH', 'Bitcoin Cash'], ['ATOM', 'Cosmos'], ['NEAR', 'NEAR'], ['APT', 'Aptos'], ['ARB', 'Arbitrum'], ['OP', 'Optimism'], ['SUI', 'Sui'],
    ['KAS', 'Kaspa'], ['PEPE', 'Pepe'], ['UNI', 'Uniswap'], ['XLM', 'Stellar'], ['ETC', 'Ethereum Classic'], ['FIL', 'Filecoin']],
  ETF: [['SPY', 'SPDR S&P 500'], ['VOO', 'Vanguard S&P 500'], ['QQQ', 'Invesco QQQ'], ['VTI', 'Vanguard Total Market'], ['IVV', 'iShares Core S&P 500'],
    ['GLD', 'SPDR Gold'], ['SCHD', 'Schwab US Dividend'], ['VT', 'Vanguard Total World'], ['ARKK', 'ARK Innovation'], ['XLK', 'Technology Select']],
  STOCK: [['BBCA.JK', 'Bank Central Asia'], ['BBRI.JK', 'Bank Rakyat Indonesia'], ['BMRI.JK', 'Bank Mandiri'], ['TLKM.JK', 'Telkom Indonesia'], ['ASII.JK', 'Astra International'],
    ['BBNI.JK', 'Bank Negara Indonesia'], ['GOTO.JK', 'GoTo'], ['ANTM.JK', 'Aneka Tambang'], ['AAPL', 'Apple'], ['NVDA', 'NVIDIA'], ['MSFT', 'Microsoft'],
    ['GOOGL', 'Alphabet'], ['AMZN', 'Amazon'], ['TSLA', 'Tesla'], ['META', 'Meta']],
}

/** Kripto dengan logo SVG lokal di web/public/crypto/ (paket CC0 cryptocurrency-icons; sama dengan CryptoIcons.kt). */
export const CRYPTO_LOGOS = ['ADA', 'ATOM', 'AVAX', 'BCH', 'BNB', 'BTC', 'DOGE', 'DOT', 'ETC', 'ETH', 'FIL', 'LINK', 'LTC', 'MATIC', 'POL', 'SOL', 'TRX', 'UNI', 'USDC', 'USDT', 'XLM', 'XRP']
/** Kripto tanpa logo di paket CC0: lencana bulat warna koin + teks (sama dengan Holdings.CRYPTO_BADGE). */
export const CRYPTO_BADGE: Record<string, [bg: string, text: string]> = {
  TON: ['#0098EA', 'TON'], SHIB: ['#E42D04', 'SHIB'], NEAR: ['#000000', 'Ⓝ'], APT: ['#06152A', 'APT'],
  ARB: ['#213147', 'ARB'], OP: ['#FF0420', 'OP'], SUI: ['#4DA2FF', 'SUI'], KAS: ['#49EACB', 'KAS'], PEPE: ['#3D8130', 'PEPE'],
}

/** Pita harga saat belum punya aset. */
export const TICKER_DEFAULT = ['c:BTC', 'c:ETH', 'c:SOL', 'c:XRP', 's:SPY', 's:QQQ', 's:BBCA.JK', 's:TLKM.JK']

/** Harga CONTOH statis untuk mode demo (bukan harga sungguhan). */
export const DEMO_QUOTES: Record<string, Quote> = {
  'c:BTC': { price: 1_520_000_000, change24h: 1.84, currency: 'IDR', native: 93_000 }, 'c:ETH': { price: 52_300_000, change24h: -0.92, currency: 'IDR', native: 3_200 },
  'c:SOL': { price: 3_150_000, change24h: 3.41, currency: 'IDR', native: 193 }, 'c:XRP': { price: 38_500, change24h: -2.1, currency: 'IDR', native: 2.36 },
  's:SPY': { price: 9_820_000, change24h: 0.45, currency: 'USD', native: 601 }, 's:QQQ': { price: 8_610_000, change24h: 0.72, currency: 'USD', native: 527 },
  's:GC=F': { price: 68_400_000, change24h: 0.31, currency: 'USD', native: 4_196 }, 'fx:USD': { price: 16_300, change24h: -0.12, currency: 'IDR', native: 16_300 },
  's:BBCA.JK': { price: 9_875, change24h: -0.5, currency: 'IDR', native: 9_875 }, 's:TLKM.JK': { price: 2_840, change24h: 1.07, currency: 'IDR', native: 2_840 },
}

/** Nama tampilan: nama tersimpan, nama populer, atau simbol. */
export const holdingName = (h: Pick<Holding, 'kind' | 'symbol' | 'name'>) => h.name || POPULAR[h.kind].find(([s]) => s === h.symbol)?.[1] || h.symbol

/** Monogram bulat simbol: 2–4 huruf pertama sebelum titik. */
export const monogram = (symbol: string) => symbol.replace(/^\^/, '').split('.')[0].slice(0, 4)
