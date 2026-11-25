import { useEffect, useSyncExternalStore } from 'react'
import { DEMO_QUOTES, PRICES_URL, POLL_MS, parsePrices, type Quote } from './holdings'

/**
 * Harga live untuk pelacak aset: satu poller bersama untuk semua komponen (tanpa permintaan ganda),
 * jalan tiap POLL_MS hanya saat tab terlihat, dan menyimpan harga terakhir di localStorage untuk mode offline.
 */
export interface PriceState { quotes: Record<string, Quote>; updatedAt: number; loading: boolean; error: boolean; sample: boolean }

const CACHE_KEY = 'drack_prices_v1'
let state: PriceState = (() => {
  try {
    const c = JSON.parse(localStorage.getItem(CACHE_KEY) ?? '') as { quotes: Record<string, Quote>; updatedAt: number }
    return { quotes: c.quotes ?? {}, updatedAt: c.updatedAt ?? 0, loading: false, error: false, sample: false }
  } catch { return { quotes: {}, updatedAt: 0, loading: false, error: false, sample: false } }
})()
const subs = new Set<() => void>()
const set = (p: Partial<PriceState>) => { state = { ...state, ...p }; subs.forEach((f) => f()) }

const wanted = new Map<symbol, string[]>()
let timer: ReturnType<typeof setTimeout> | null = null
let inflight = false
let demo = false
let lastFetch = 0

async function tick() {
  timer = null
  const keys = [...new Set([...wanted.values()].flat())].sort().slice(0, 40)
  if (!keys.length || document.hidden) return
  if (demo) {
    set({ quotes: { ...state.quotes, ...DEMO_QUOTES }, updatedAt: Date.now(), sample: true, error: false })
  } else if (!inflight && !(Date.now() - lastFetch < 15_000 && keys.every((k) => state.quotes[k]))) {
    lastFetch = Date.now()
    inflight = true
    set({ loading: true })
    try {
      const r = await fetch(`${PRICES_URL}?ids=${encodeURIComponent(keys.join(','))}`, { credentials: 'omit', referrerPolicy: 'no-referrer' })
      if (!r.ok) throw new Error(String(r.status))
      const { quotes, updatedAt } = parsePrices(await r.json())
      const next = { ...state.quotes, ...quotes }
      set({ quotes: next, updatedAt, loading: false, error: false, sample: false })
      try { localStorage.setItem(CACHE_KEY, JSON.stringify({ quotes: next, updatedAt })) } catch { /* penuh: abaikan */ }
    } catch {
      set({ loading: false, error: true }) // tetap tampilkan harga terakhir yang tersimpan
    } finally { inflight = false }
  }
  schedule()
}
function schedule(delay = POLL_MS) {
  if (timer) clearTimeout(timer)
  if (wanted.size && !document.hidden) timer = setTimeout(tick, delay)
}
if (typeof document !== 'undefined') document.addEventListener('visibilitychange', () => {
  if (document.hidden) { if (timer) clearTimeout(timer); timer = null } else schedule(0)
})

/** Daftarkan kunci harga yang dibutuhkan komponen ini; harga dimuat segera lalu diperbarui berkala. */
export function usePrices(keys: string[], isDemo: boolean): PriceState {
  const sig = [...new Set(keys)].sort().join(',')
  useEffect(() => {
    if (!sig) return
    demo = isDemo
    const id = Symbol('prices')
    wanted.set(id, sig.split(','))
    schedule(300) // jeda singkat: mengetik simbol tidak memicu banyak permintaan
    return () => { wanted.delete(id); if (!wanted.size && timer) { clearTimeout(timer); timer = null } }
  }, [sig, isDemo])
  return useSyncExternalStore((f) => { subs.add(f); return () => { subs.delete(f) } }, () => state)
}
