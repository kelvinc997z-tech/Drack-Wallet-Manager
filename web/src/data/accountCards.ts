/** Logika tampilan "tumpukan kartu" rekening. Sama dengan AccountCards.kt di Android. */
import type { Account, Tx } from '../types'
import { accountType, contrast, findBrand } from './brands.ts'

const TYPE_COLOR: Record<string, string> = {
  TUNAI: '#22C55E', EWALLET: '#7C3AED', TABUNGAN: '#7DD3FC', BANK: '#C6F432', INVESTASI: '#F97316', KARTU_KREDIT: '#DC2626', LAINNYA: '#64748B',
}
export const typeColor = (type: string) => TYPE_COLOR[accountType(type).id]
export const cardColor = (a: Pick<Account, 'icon' | 'type'>) => findBrand(a.icon)?.bg ?? typeColor(a.type)
/** Teks di atas kartu: putih atau hampir hitam, mana yang kontrasnya lebih tinggi. */
export const textOn = (bg: string) => (contrast(bg, '#FFFFFF') >= contrast(bg, '#111111') ? '#FFFFFF' : '#111111')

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
