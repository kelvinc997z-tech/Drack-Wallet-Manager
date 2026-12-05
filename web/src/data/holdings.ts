/**
 * Pelacak aset kripto / ETF / saham: logika murni (bisa diuji di node). Sama dengan Holdings.kt di Android.
 * qty disimpan sebagai string desimal ("0.0025") agar presisi aman; harga dari Worker /prices dalam IDR.
 */
import type { Holding, HoldingKind } from '../types'

// Lewat proxy drack.site/api (web/functions): *.workers.dev diblokir sebagian ISP Indonesia
export const PRICES_URL = '/api/prices'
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

/** Kunci harga untuk Worker: c: kripto, g: emas per gram, s: ETF/saham. */
export const priceKey = (h: Pick<Holding, 'kind' | 'symbol'>) => (h.kind === 'CRYPTO' ? 'c:' : h.kind === 'GOLD' ? 'g:' : 's:') + h.symbol

/** Nilai rupiah = qty × harga, dibulatkan ke rupiah terdekat. */
export const holdingValue = (qty: string, price: number) => Math.round(Number(qty) * price)

/** Untung/rugi terhadap harga beli rata-rata (rupiah per unit); tanpa harga beli → null. */
export function holdingPnl(qty: string, price: number, avgCost: number): { rp: number; pct: number } | null {
  if (!(avgCost > 0)) return null
  const cost = Math.round(Number(qty) * avgCost)
  const rp = holdingValue(qty, price) - cost
  return { rp, pct: cost > 0 ? (rp / cost) * 100 : 0 }
}

/** Akumulasi untung/rugi semua aset yang punya harga dan modal (avgCost); aset tanpa modal tidak ikut dihitung. */
export function holdingsPnl(hs: Holding[], q: Record<string, Quote>): { cost: number; value: number; rp: number; pct: number; counted: number } | null {
  let cost = 0, value = 0, counted = 0
  for (const h of hs) {
    const p = q[priceKey(h)]
    if (!p || !(h.avgCost > 0)) continue
    cost += Math.round(Number(h.qty) * h.avgCost); value += holdingValue(h.qty, p.price); counted++
  }
  if (!counted || cost <= 0) return null
  return { cost, value, rp: value - cost, pct: ((value - cost) / cost) * 100, counted }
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
    if (!/^(c|s|fx|g):/.test(k) || !v || !finite(v.price) || v.price < 0) continue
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
    ['KAS', 'Kaspa'], ['PEPE', 'Pepe'], ['UNI', 'Uniswap'], ['XLM', 'Stellar'], ['ETC', 'Ethereum Classic'], ['FIL', 'Filecoin'],
    ['HYPE', 'Hyperliquid'], ['TAO', 'Bittensor'], ['ENA', 'Ethena'], ['ONDO', 'Ondo'], ['STRK', 'Starknet'], ['QRL', 'Quantum Resistant Ledger'], ['QANX', 'QANplatform'], ['QNT', 'Quant'], ['ABEL', 'Abelian'], ['MCM', 'Mochimo'], ['CELL', 'Cellframe'], ['AAVE', 'Aave'], ['RENDER', 'Render'], ['FET', 'ASI Alliance (FET)'], ['INJ', 'Injective'], ['SEI', 'Sei'], ['TIA', 'Celestia'], ['JUP', 'Jupiter'], ['WIF', 'dogwifhat'], ['BONK', 'Bonk'], ['ICP', 'Internet Computer'], ['HBAR', 'Hedera'], ['XMR', 'Monero'], ['ALGO', 'Algorand'], ['WLD', 'Worldcoin']],
  ETF: [['SPY', 'SPDR S&P 500'], ['VOO', 'Vanguard S&P 500'], ['QQQ', 'Invesco QQQ'], ['VTI', 'Vanguard Total Market'], ['IVV', 'iShares Core S&P 500'],
    ['GLD', 'SPDR Gold'], ['SCHD', 'Schwab US Dividend'], ['VT', 'Vanguard Total World'], ['ARKK', 'ARK Innovation'], ['XLK', 'Technology Select'],
    ['DIA', 'SPDR Dow Jones'], ['IWM', 'iShares Russell 2000'], ['VUG', 'Vanguard Growth'], ['VGT', 'Vanguard Info Tech'], ['SMH', 'VanEck Semiconductor'], ['SOXX', 'iShares Semiconductor'], ['TLT', 'iShares 20+ Year Treasury'], ['IBIT', 'iShares Bitcoin Trust'], ['ETHA', 'iShares Ethereum Trust'], ['JEPI', 'JPMorgan Equity Premium'], ['VNQ', 'Vanguard Real Estate'], ['SLV', 'iShares Silver']],
  STOCK: [['BBCA.JK', 'Bank Central Asia'], ['BBRI.JK', 'Bank Rakyat Indonesia'], ['BMRI.JK', 'Bank Mandiri'], ['TLKM.JK', 'Telkom Indonesia'], ['ASII.JK', 'Astra International'],
    ['BBNI.JK', 'Bank Negara Indonesia'], ['GOTO.JK', 'GoTo'], ['ANTM.JK', 'Aneka Tambang'], ['AAPL', 'Apple'], ['NVDA', 'NVIDIA'], ['MSFT', 'Microsoft'],
    ['GOOGL', 'Alphabet'], ['AMZN', 'Amazon'], ['TSLA', 'Tesla'], ['META', 'Meta'],
    ['NFLX', 'Netflix'], ['AMD', 'AMD'], ['AVGO', 'Broadcom'], ['TSM', 'TSMC'], ['BRK-B', 'Berkshire Hathaway'], ['JPM', 'JPMorgan Chase'], ['V', 'Visa'], ['MA', 'Mastercard'], ['COIN', 'Coinbase'], ['MSTR', 'Strategy'], ['PLTR', 'Palantir'], ['HOOD', 'Robinhood'], ['ORCL', 'Oracle'], ['INTC', 'Intel'], ['DIS', 'Disney'], ['KO', 'Coca-Cola'], ['WMT', 'Walmart'], ['COST', 'Costco'], ['UBER', 'Uber'], ['BABA', 'Alibaba']],
  GOLD: [['XAU', 'Emas (per gram)']],
}

/** Kripto dengan logo SVG lokal di web/public/crypto/: paket CC0 cryptocurrency-icons + @web3icons/core (MIT), lihat third_party/. Android: CryptoIcons.kt + CRYPTO_RASTER. */
export const CRYPTO_LOGOS = ['AAVE', 'ABEL', 'ADA', 'ALGO', 'APT', 'ARB', 'ATOM', 'AVAX', 'BCH', 'BNB', 'BONK', 'BTC', 'CELL', 'DOGE', 'DOT', 'ENA', 'ETC', 'ETH', 'FET', 'FIL', 'HBAR', 'HYPE', 'ICP', 'INJ', 'JUP', 'KAS', 'LINK', 'LTC', 'MATIC', 'MCM', 'NEAR', 'ONDO', 'OP', 'PEPE', 'POL', 'QANX', 'QNT', 'QRL', 'RENDER', 'SEI', 'SHIB', 'SOL', 'STRK', 'SUI', 'TAO', 'TIA', 'TON', 'TRX', 'UNI', 'USDC', 'USDT', 'WIF', 'WLD', 'XLM', 'XMR', 'XRP']
/** ETF/saham dengan logo lokal di web/public/logos/<simbol huruf kecil, . dan - jadi _>.png (ETF memakai logo penerbit). */
export const STOCK_LOGOS = ['AAPL', 'AMD', 'AMZN', 'ANTM.JK', 'ARKK', 'ASII.JK', 'AVGO', 'BABA', 'BBCA.JK', 'BBNI.JK', 'BBRI.JK', 'BMRI.JK', 'BRK-B', 'COIN', 'COST', 'DIA', 'DIS', 'ETHA', 'GLD', 'GOOGL', 'GOTO.JK', 'HOOD', 'IBIT', 'INTC', 'IVV', 'IWM', 'JEPI', 'JPM', 'KO', 'MA', 'META', 'MSFT', 'MSTR', 'NFLX', 'NVDA', 'ORCL', 'PLTR', 'QQQ', 'SCHD', 'SLV', 'SMH', 'SOXX', 'SPY', 'TLKM.JK', 'TLT', 'TSLA', 'TSM', 'UBER', 'V', 'VGT', 'VNQ', 'VOO', 'VT', 'VTI', 'VUG', 'WMT', 'XLK']
export const stockLogoKey = (s: string) => s.toLowerCase().replace(/[.-]/g, '_')

/** Kripto tanpa logo di paket ikon: lencana bulat warna koin + teks (sama dengan Holdings.CRYPTO_BADGE). */
export const CRYPTO_BADGE: Record<string, [bg: string, text: string]> = {
}

/** Warna merek ETF/saham untuk lencana bulat (teks = monogram); lainnya warna jenis. Sama dengan Holdings.TICKER_COLOR. */
export const TICKER_COLOR: Record<string, string> = {
  'AAPL': '#111111', 'NVDA': '#76B900', 'MSFT': '#00A4EF', 'GOOGL': '#4285F4', 'AMZN': '#FF9900', 'TSLA': '#E31937', 'META': '#0866FF', 'NFLX': '#E50914', 'AMD': '#111111', 'AVGO': '#CC092F', 'TSM': '#C4161C', 'BRK-B': '#000080', 'JPM': '#0F5BA7', 'V': '#1A1F71', 'MA': '#EB001B', 'COIN': '#0052FF', 'MSTR': '#FF4F00', 'PLTR': '#101113', 'HOOD': '#00C805', 'ORCL': '#C74634', 'INTC': '#0071C5', 'DIS': '#113CCF', 'KO': '#F40009', 'WMT': '#0071CE', 'COST': '#E31837', 'UBER': '#000000', 'BABA': '#FF6A00', 'XAU': '#C9A227', 'BBCA.JK': '#0060AF', 'BBRI.JK': '#00529C', 'BMRI.JK': '#003D79', 'TLKM.JK': '#E42313', 'BBNI.JK': '#F15A23', 'GOTO.JK': '#00AA13', 'ASII.JK': '#1D4F91', 'SPY': '#D6001C', 'GLD': '#D6001C', 'DIA': '#D6001C', 'XLK': '#D6001C', 'VOO': '#96151D', 'VTI': '#96151D', 'VT': '#96151D', 'VUG': '#96151D', 'VGT': '#96151D', 'VNQ': '#96151D', 'IVV': '#111111', 'IWM': '#111111', 'SOXX': '#111111', 'TLT': '#111111', 'IBIT': '#111111', 'ETHA': '#111111', 'SLV': '#111111', 'QQQ': '#001F5F', 'SCHD': '#00A0DF', 'ARKK': '#111111', 'SMH': '#0A2240', 'JEPI': '#0F5BA7',
}

/** Pita harga saat belum punya aset. */
export const TICKER_DEFAULT = ['c:BTC', 'c:ETH', 'c:SOL', 'c:XRP', 's:SPY', 's:QQQ', 's:BBCA.JK', 's:TLKM.JK']

/** Harga CONTOH statis untuk mode demo (bukan harga sungguhan). */
export const DEMO_QUOTES: Record<string, Quote> = {
  'c:BTC': { price: 1_520_000_000, change24h: 1.84, currency: 'IDR', native: 93_000 }, 'c:ETH': { price: 52_300_000, change24h: -0.92, currency: 'IDR', native: 3_200 },
  'c:SOL': { price: 3_150_000, change24h: 3.41, currency: 'IDR', native: 193 }, 'c:XRP': { price: 38_500, change24h: -2.1, currency: 'IDR', native: 2.36 },
  's:SPY': { price: 9_820_000, change24h: 0.45, currency: 'USD', native: 601 }, 's:QQQ': { price: 8_610_000, change24h: 0.72, currency: 'USD', native: 527 },
  's:GC=F': { price: 68_400_000, change24h: 0.31, currency: 'USD', native: 4_196 }, 'g:XAU': { price: 2_199_000, change24h: 0.31, currency: 'USD', native: 134.9 }, 'fx:USD': { price: 16_300, change24h: -0.12, currency: 'IDR', native: 16_300 },
  's:BBCA.JK': { price: 9_875, change24h: -0.5, currency: 'IDR', native: 9_875 }, 's:TLKM.JK': { price: 2_840, change24h: 1.07, currency: 'IDR', native: 2_840 },
}

/** Nama tampilan: nama tersimpan, nama populer, atau simbol. */
export const holdingName = (h: Pick<Holding, 'kind' | 'symbol' | 'name'>) => h.name || POPULAR[h.kind].find(([s]) => s === h.symbol)?.[1] || h.symbol

/** Monogram bulat simbol: 2–4 huruf pertama sebelum titik. */
export const monogram = (symbol: string) => symbol.replace(/^\^/, '').split('.')[0].replace(/[^A-Z0-9]/g, '').slice(0, 4)
