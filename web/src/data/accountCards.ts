/** Logika tampilan "tumpukan kartu" rekening. Sama dengan AccountCards.kt di Android. */
import type { Tx } from '../types'
import { accountType } from './brands.ts'

/** Aksen DRACK per jenis (bukan warna merek), sama dengan AccountCards.accent di Android. Dipakai sebagai rona tipis. */
const TYPE_ACCENT: Record<string, string> = {
  BANK: '#C4B5FD', EWALLET: '#8EA2FF', TUNAI: '#5BE6A8', TABUNGAN: '#FFD166', INVESTASI: '#C4B5FD', KARTU_KREDIT: '#FF9B9B', LAINNYA: '#94A3B8',
}
export const typeAccent = (type: string) => TYPE_ACCENT[accountType(type).id]
/** Rona kartu persen aksen: kartu depan (--accent-card) dan strip (--card); sama dengan color-mix di styles.css. */
export const TINT_OPEN = 22
export const TINT_STRIP = 16

/** color-mix(in srgb, over p%, base) — untuk menguji kontras rona kartu. */
export function mixHex(base: string, over: string, pct: number) {
  const ch = (h: string, i: number) => parseInt(h.slice(1 + i * 2, 3 + i * 2), 16)
  return '#' + [0, 1, 2].map((i) => Math.round(ch(base, i) * (1 - pct / 100) + ch(over, i) * (pct / 100)).toString(16).padStart(2, '0')).join('').toUpperCase()
}

export interface CardStats { weekOut: number; spark: number[] }
const isSpend = (t: Tx) => t.type === 'OUT' && !t.isTransfer && t.pocketId == null

/** Keluar minggu ini (Senin–sekarang, waktu lokal) + saldo akhir hari 30 hari; tanpa transaksi 30 hari → spark kosong. */
export function cardStats(accountId: number, balance: number, txs: Tx[], now: number): CardStats {
  const mine = txs.filter((t) => t.accountId === accountId)
  const d = new Date(now)
  const today = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  const weekStart = new Date(today.getFullYear(), today.getMonth(), today.getDate() - ((today.getDay() + 6) % 7)).getTime()
  const weekOut = mine.filter((t) => isSpend(t) && t.date >= weekStart && t.date <= now).reduce((s, t) => s + t.amount, 0)
  const from = new Date(today.getFullYear(), today.getMonth(), today.getDate() - 29).getTime()
  if (!mine.some((t) => t.date >= from)) return { weekOut, spark: [] }
  const spark: number[] = []
  for (let back = 29; back >= 0; back--) {
    const end = new Date(today.getFullYear(), today.getMonth(), today.getDate() - back + 1).getTime()
    spark.push(balance - mine.filter((t) => t.date >= end).reduce((s, t) => s + (t.type === 'IN' ? t.amount : -t.amount), 0))
  }
  return { weekOut, spark }
}

/** "Rp 48.750.000" → ["Rp 48.750", ".000"]: ribuan terakhir ditampilkan lebih tipis. */
export function splitThousands(s: string): [string, string] {
  const i = s.lastIndexOf('.')
  return i < 0 || s.length - i !== 4 ? [s, ''] : [s.slice(0, i), s.slice(i)]
}
