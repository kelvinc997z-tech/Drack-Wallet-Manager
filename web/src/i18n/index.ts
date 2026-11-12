import { useSyncExternalStore } from 'react'
import en from './en'
import ms from './ms'
import zh from './zh'

/**
 * Terjemahan sederhana: teks Bahasa Indonesia di kode menjadi kunci, kamus per bahasa memetakannya.
 * Kunci yang belum diterjemahkan tampil dalam Bahasa Indonesia (tidak pernah kosong).
 * Variabel ditulis {nama}: t('{n} transaksi', { n: 3 }).
 */
export type Lang = 'id' | 'en' | 'ms' | 'zh'

export const LANGS: { v: Lang; label: string; short: string }[] = [
  { v: 'id', label: 'Bahasa Indonesia', short: 'ID' },
  { v: 'en', label: 'English', short: 'EN' },
  { v: 'ms', label: 'Bahasa Melayu', short: 'MS' },
  { v: 'zh', label: '简体中文', short: '中文' },
]

const DICT: Record<Exclude<Lang, 'id'>, Record<string, string>> = { en, ms, zh }
const KEY = 'drack_lang'

function detect(): Lang {
  try {
    const saved = localStorage.getItem(KEY)
    if (saved === 'id' || saved === 'en' || saved === 'ms' || saved === 'zh') return saved
  } catch { /* penyimpanan diblokir */ }
  const nav = (typeof navigator !== 'undefined' ? navigator.languages?.[0] || navigator.language : 'id').toLowerCase()
  if (nav.startsWith('id')) return 'id'
  // Banyak pengguna di Indonesia memakai peramban berbahasa Inggris: zona waktu WIB/WITA/WIT tetap memilih Bahasa Indonesia
  try {
    const tz = Intl.DateTimeFormat().resolvedOptions().timeZone
    if (['Asia/Jakarta', 'Asia/Pontianak', 'Asia/Makassar', 'Asia/Jayapura'].includes(tz) && !nav.startsWith('ms') && !nav.startsWith('zh')) return 'id'
  } catch { /* Intl tidak tersedia */ }
  if (nav.startsWith('ms')) return 'ms'
  if (nav.startsWith('zh')) return 'zh'
  return 'en'
}

let current: Lang = detect()
const listeners = new Set<() => void>()
const htmlLang = (l: Lang) => (l === 'zh' ? 'zh-CN' : l)
if (typeof document !== 'undefined') document.documentElement.lang = htmlLang(current)

export const getLang = () => current

export function setLang(l: Lang) {
  if (l === current) return
  current = l
  try { localStorage.setItem(KEY, l) } catch { /* abaikan */ }
  document.documentElement.lang = htmlLang(l)
  listeners.forEach((f) => f())
}

const subscribe = (f: () => void) => { listeners.add(f); return () => { listeners.delete(f) } }
/** Bahasa aktif; komponen yang memakainya dirender ulang saat bahasa diganti. */
export const useLang = () => useSyncExternalStore(subscribe, getLang, getLang)

export function t(s: string, vars?: Record<string, string | number>): string {
  const r = current === 'id' ? s : DICT[current][s] ?? s
  return vars ? r.replace(/\{(\w+)\}/g, (_, k: string) => (k in vars ? String(vars[k]) : `{${k}}`)) : r
}

/** Locale Intl untuk tanggal & angka non-mata-uang. */
export const intlLocale = () => ({ id: 'id-ID', en: 'en-GB', ms: 'ms-MY', zh: 'zh-CN' } as const)[current]
export const tr = t
