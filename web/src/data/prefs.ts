import { useSyncExternalStore } from 'react'
import { CURRENCIES } from './money.ts'
import { PRICES_URL, parsePrices } from './holdings.ts'
import { setDisplayCurrency } from '../format'

/**
 * Preferensi tampilan web (lokal di peramban, tidak disinkron): nada tema terang, mata uang tampilan + kurs,
 * pita harga pasar, gerak pita, tingkat animasi. Tema gelap/terang tetap di 'drack_theme'.
 */
export interface Prefs {
  tone: 'light' | 'twotone'
  currency: string
  fx: Record<string, number>
  fxAt: number
  tickerOn: boolean
  tickerMove: boolean
  anim: 'off' | 'fast' | 'full'
  /** Tema kustom (data/themes.ts); '' = Terang/Dua nada/Gelap bawaan. */
  theme: string
  /** Warna Tema Kustom (sama dengan aplikasi): warna utama dan latar. */
  customAccent: string
  customBg: string
}
const KEY = 'drack_prefs_v1'
const DEF: Prefs = { tone: 'twotone', currency: 'IDR', fx: {}, fxAt: 0, tickerOn: false, tickerMove: true, anim: 'full', theme: '', customAccent: '#2E9BEA', customBg: '#EFF5FF' }
/** Kurs CONTOH untuk mode demo (bukan kurs sungguhan). */
export const DEMO_FX: Record<string, number> = { USD: 16_300, SGD: 12_150, MYR: 3_650, EUR: 17_600, JPY: 105.4, CNY: 2_250, AUD: 10_600, GBP: 20_700 }

let state: Prefs = (() => {
  try {
    const p = { ...DEF, ...JSON.parse(localStorage.getItem(KEY) ?? '{}') } as Prefs
    if (!(CURRENCIES as readonly string[]).includes(p.currency)) p.currency = 'IDR'
    return p
  } catch { return DEF }
})()
const subs = new Set<() => void>()
const apply = () => {
  setDisplayCurrency(state.currency, state.fx[state.currency] ?? null)
  if (typeof document !== 'undefined') {
    document.body.classList.toggle('tone-light', state.tone === 'light')
    document.body.classList.toggle('anim-off', state.anim === 'off')
    document.body.classList.toggle('anim-fast', state.anim === 'fast')
  }
}
apply()

export function setPrefs(p: Partial<Prefs>) {
  state = { ...state, ...p }
  try { localStorage.setItem(KEY, JSON.stringify(state)) } catch { /* penuh: abaikan */ }
  apply()
  subs.forEach((f) => f())
}
export const getPrefs = () => state
export const usePrefs = () => useSyncExternalStore((f) => { subs.add(f); return () => { subs.delete(f) } }, () => state)

/** Muat kurs mata uang tampilan (sekali saat dibuka / saat diganti); gagal → kurs terakhir tersimpan. */
export async function refreshFx(code: string, demo: boolean) {
  if (code === 'IDR') return
  if (demo) return setPrefs({ fx: { ...state.fx, ...DEMO_FX }, fxAt: Date.now() })
  try {
    const r = await fetch(`${PRICES_URL}?ids=fx:${code}`, { credentials: 'omit', referrerPolicy: 'no-referrer' })
    if (!r.ok) return
    const { quotes, updatedAt } = parsePrices(await r.json())
    const rate = quotes[`fx:${code}`]?.price
    if (rate && rate > 0) setPrefs({ fx: { ...state.fx, [code]: rate }, fxAt: updatedAt })
  } catch { /* offline: tetap kurs terakhir */ }
}
