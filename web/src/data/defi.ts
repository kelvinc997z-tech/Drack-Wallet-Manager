import { useCallback, useEffect, useState } from 'react'
import type { SupabaseClient } from '@supabase/supabase-js'

/**
 * DeFi Wallet di web = mode pantau (watch-only).
 * Aplikasi HP menyalin alamat PUBLIK ke users/{uid}/wallet/public (WalletAddressSync.kt).
 * Seed phrase & kunci privat tetap di Android Keystore; web tidak pernah bisa mengirim aset.
 * Saldo dibaca langsung dari node publik (tanpa server perantara), sama dengan aplikasi HP.
 */
export interface PublicAddresses { evm?: string; sol?: string; kaspa: string[]; btc?: string; trx?: string; xrp?: string; updatedAt?: Date }

export type ChainKind = 'evm' | 'sol' | 'kas'
export interface Chain { id: string; name: string; symbol: string; decimals: number; kind: ChainKind; logo: string; color: string; cg: string; rpc?: string[]; explorer: (a: string) => string }

export const CHAINS: Chain[] = [
  { id: 'sol', name: 'Solana', symbol: 'SOL', decimals: 9, kind: 'sol', logo: '/net/sol.png', color: '#9945FF', cg: 'solana',
    rpc: ['https://solana-rpc.publicnode.com', 'https://api.mainnet-beta.solana.com'], explorer: (a) => `https://explorer.solana.com/address/${a}` },
  { id: 'eth', name: 'Ethereum', symbol: 'ETH', decimals: 18, kind: 'evm', logo: '/net/eth.png', color: '#627EEA', cg: 'ethereum',
    rpc: ['https://ethereum-rpc.publicnode.com'], explorer: (a) => `https://etherscan.io/address/${a}` },
  { id: 'base', name: 'Base', symbol: 'ETH', decimals: 18, kind: 'evm', logo: '/net/base.png', color: '#2151F5', cg: 'ethereum',
    rpc: ['https://base-rpc.publicnode.com'], explorer: (a) => `https://basescan.org/address/${a}` },
  { id: 'arb', name: 'Arbitrum One', symbol: 'ETH', decimals: 18, kind: 'evm', logo: '/net/arb.png', color: '#28A0F0', cg: 'ethereum',
    rpc: ['https://arbitrum-one-rpc.publicnode.com'], explorer: (a) => `https://arbiscan.io/address/${a}` },
  { id: 'op', name: 'Optimism', symbol: 'ETH', decimals: 18, kind: 'evm', logo: '/net/op.png', color: '#FF0420', cg: 'ethereum',
    rpc: ['https://optimism-rpc.publicnode.com'], explorer: (a) => `https://optimistic.etherscan.io/address/${a}` },
  { id: 'polygon', name: 'Polygon', symbol: 'POL', decimals: 18, kind: 'evm', logo: '/net/polygon.png', color: '#8247E5', cg: 'polygon-ecosystem-token',
    rpc: ['https://polygon-bor-rpc.publicnode.com'], explorer: (a) => `https://polygonscan.com/address/${a}` },
  { id: 'bsc', name: 'BNB Chain', symbol: 'BNB', decimals: 18, kind: 'evm', logo: '/net/bsc.png', color: '#F3BA2F', cg: 'binancecoin',
    rpc: ['https://bsc-rpc.publicnode.com'], explorer: (a) => `https://bscscan.com/address/${a}` },
  { id: 'kas', name: 'Kaspa', symbol: 'KAS', decimals: 8, kind: 'kas', logo: '/net/kas.png', color: '#49EACB', cg: 'kaspa',
    explorer: (a) => `https://explorer.kaspa.org/addresses/${a}` },
]

const EVM = /^0x[0-9a-fA-F]{40}$/
const SOL = /^[1-9A-HJ-NP-Za-km-z]{32,44}$/
const KAS = /^kaspa:[a-z0-9]{61,63}$/
const BTC = /^bc1q[02-9ac-hj-np-z]{38}$/
const TRX = /^T[1-9A-HJ-NP-Za-km-z]{33}$/
const XRP = /^r[1-9A-HJ-NP-Za-km-z]{24,34}$/

export function parsePublic(d: Record<string, unknown> | undefined): PublicAddresses | null {
  if (!d) return null
  const evm = typeof d.evm === 'string' && EVM.test(d.evm) ? d.evm : undefined
  const sol = typeof d.sol === 'string' && SOL.test(d.sol) ? d.sol : undefined
  const kaspa = typeof d.kaspa === 'string' ? d.kaspa.split(',').filter((a) => KAS.test(a)) : []
  const ts = d.updatedAt as { toDate?: () => Date } | undefined
  const btc = typeof d.btc === 'string' && BTC.test(d.btc) ? d.btc : undefined
  const trx = typeof d.trx === 'string' && TRX.test(d.trx) ? d.trx : undefined
  const xrp = typeof d.xrp === 'string' && XRP.test(d.xrp) ? d.xrp : undefined
  if (!evm && !sol && !kaspa.length && !btc && !trx && !xrp) return null
  return { evm, sol, kaspa, btc, trx, xrp, updatedAt: ts?.toDate?.() }
}

export const addressOf = (a: PublicAddresses, c: Chain) => (c.kind === 'evm' ? a.evm : c.kind === 'sol' ? a.sol : a.kaspa[0])

async function post<T>(url: string, body: unknown, signal: AbortSignal): Promise<T> {
  const res = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json', Accept: 'application/json' }, body: JSON.stringify(body), signal, credentials: 'omit', referrerPolicy: 'no-referrer' })
  if (!res.ok) throw new Error('HTTP ' + res.status)
  return res.json() as Promise<T>
}

async function rpc<T>(urls: string[], method: string, params: unknown[], signal: AbortSignal): Promise<T> {
  let last: unknown
  for (const u of urls) {
    try {
      const r = await post<{ result?: T; error?: { message?: string } }>(u, { jsonrpc: '2.0', id: 1, method, params }, signal)
      if (r.error) throw new Error(r.error.message || 'RPC error')
      if (r.result === undefined) throw new Error('Respons kosong')
      return r.result
    } catch (e) { if (signal.aborted) throw e; last = e }
  }
  throw last
}

/** Saldo native dalam unit terkecil (wei / lamport / sompi). */
async function balanceOf(c: Chain, a: PublicAddresses, signal: AbortSignal): Promise<bigint | null> {
  if (c.kind === 'evm') {
    if (!a.evm) return null
    return BigInt(await rpc<string>(c.rpc!, 'eth_getBalance', [a.evm, 'latest'], signal))
  }
  if (c.kind === 'sol') {
    if (!a.sol) return null
    const r = await rpc<{ value: number }>(c.rpc!, 'getBalance', [a.sol, { commitment: 'confirmed' }], signal)
    return BigInt(r.value)
  }
  if (!a.kaspa.length) return null
  const r = await post<{ address: string; balance: number }[]>('https://api.kaspa.org/addresses/balances', { addresses: a.kaspa }, signal)
  return r.reduce((s, x) => s + BigInt(Math.trunc(Number(x.balance) || 0)), 0n)
}

async function idrPrices(signal: AbortSignal): Promise<Record<string, number>> {
  const ids = [...new Set(CHAINS.map((c) => c.cg))].join(',')
  const res = await fetch(`https://api.coingecko.com/api/v3/simple/price?ids=${ids}&vs_currencies=idr`, { signal, credentials: 'omit', referrerPolicy: 'no-referrer' })
  if (!res.ok) return {}
  const j = (await res.json()) as Record<string, { idr?: number }>
  return Object.fromEntries(Object.entries(j).filter(([, v]) => typeof v?.idr === 'number').map(([k, v]) => [k, v.idr as number]))
}

/** Mengubah unit terkecil ke teks desimal (tanpa kehilangan presisi). */
export function formatUnits(v: bigint, decimals: number, maxFrac = 6): string {
  const base = 10n ** BigInt(decimals)
  const whole = v / base
  let frac = (v % base).toString().padStart(decimals, '0').slice(0, maxFrac).replace(/0+$/, '')
  if (!frac && v > 0n && whole === 0n) frac = '0'.repeat(maxFrac - 1) + '1'
  const w = whole.toLocaleString('id-ID')
  return frac ? `${w},${frac}` : w
}
export const toNumber = (v: bigint, decimals: number) => Number(v) / 10 ** decimals

export interface DefiState {
  addresses: PublicAddresses | null
  loaded: boolean
  balances: Record<string, bigint>
  errors: Record<string, string>
  prices: Record<string, number>
  loading: boolean
  lastRefresh: number | null
  refresh: () => void
}

export function useDefi(db: SupabaseClient | null, uid: string, demo: boolean): DefiState {
  const [addresses, setAddresses] = useState<PublicAddresses | null>(null)
  const [loaded, setLoaded] = useState(false)
  const [balances, setBalances] = useState<Record<string, bigint>>({})
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [prices, setPrices] = useState<Record<string, number>>({})
  const [loading, setLoading] = useState(false)
  const [lastRefresh, setLastRefresh] = useState<number | null>(null)
  const [tick, setTick] = useState(0)

  useEffect(() => {
    if (!db || demo) { setLoaded(true); return }
    // Alamat publik dari HP: user_docs (coll 'wallet', doc 'public'), ikut berubah seketika lewat realtime
    let alive = true
    const load = async () => {
      const { data, error } = await db.from('user_docs').select('data').eq('user_id', uid).eq('coll', 'wallet').eq('doc_id', 'public').maybeSingle()
      if (!alive) return
      setAddresses(error ? null : parsePublic((data as { data?: Record<string, unknown> } | null)?.data))
      setLoaded(true)
    }
    void load()
    const ch = db.channel('wallet:' + uid)
      .on('postgres_changes', { event: '*', schema: 'public', table: 'user_docs', filter: 'user_id=eq.' + uid }, (p) => {
        const row = (p.eventType === 'DELETE' ? p.old : p.new) as { coll?: string }
        if (row.coll === 'wallet') void load()
      })
      .subscribe()
    return () => { alive = false; void db.removeChannel(ch) }
  }, [db, uid, demo])

  const key = addresses ? [addresses.evm, addresses.sol, addresses.kaspa.join(',')].join('|') : ''
  useEffect(() => {
    if (!addresses) { setBalances({}); setErrors({}); return }
    const ctl = new AbortController()
    setLoading(true)
    const jobs = CHAINS.map(async (c) => {
      try {
        const b = await balanceOf(c, addresses, ctl.signal)
        if (b != null) setBalances((m) => ({ ...m, [c.id]: b }))
        setErrors((m) => { const n = { ...m }; delete n[c.id]; return n })
      } catch {
        if (!ctl.signal.aborted) setErrors((m) => ({ ...m, [c.id]: 'Gagal memuat saldo' }))
      }
    })
    const pr = idrPrices(ctl.signal).then((p) => { if (Object.keys(p).length) setPrices(p) }).catch(() => {})
    Promise.allSettled([...jobs, pr]).then(() => { if (!ctl.signal.aborted) { setLoading(false); setLastRefresh(Date.now()) } })
    return () => ctl.abort()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, tick])

  // Muat ulang otomatis tiap 2 menit selama halaman terbuka
  useEffect(() => {
    if (!addresses) return
    const t = setInterval(() => { if (document.visibilityState === 'visible') setTick((n) => n + 1) }, 120_000)
    return () => clearInterval(t)
  }, [key]) // eslint-disable-line react-hooks/exhaustive-deps

  const refresh = useCallback(() => setTick((n) => n + 1), [])
  return { addresses, loaded, balances, errors, prices, loading, lastRefresh, refresh }
}
