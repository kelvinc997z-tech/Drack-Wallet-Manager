/**
 * Mata uang TAMPILAN. Data tetap rupiah; hanya teks yang dikonversi (kurs = rupiah per 1 unit, dari Worker /prices
 * fx:KODE). Kurs hilang → tetap rupiah. Sama dengan Money.kt di Android.
 */
export const CURRENCIES = ['IDR', 'USD', 'SGD', 'MYR', 'EUR', 'JPY', 'CNY', 'AUD', 'GBP'] as const
export type Currency = (typeof CURRENCIES)[number]
const SYMBOL: Record<string, string> = { IDR: 'Rp', USD: 'US$', SGD: 'S$', MYR: 'RM', EUR: '€', JPY: '¥', CNY: 'CN¥', AUD: 'A$', GBP: '£' }
export const currencySymbol = (c: string) => SYMBOL[c] ?? c
export const currencyDecimals = (c: string) => (c === 'IDR' || c === 'JPY' ? 0 : 2)

const idrNf = new Intl.NumberFormat('id-ID', { maximumFractionDigits: 0 })
/** Format rupiah lama web: "Rp 1.234" / "- Rp 1.234". */
export const formatIdr = (v: number) => (v < 0 ? '- ' : '') + 'Rp ' + idrNf.format(Math.abs(Math.round(v)))

/** Nilai rupiah [v] dalam mata uang [code] dengan kurs [rate]; IDR atau kurs tidak valid → rupiah. */
export function formatMoney(v: number, code: string, rate: number | null | undefined) {
  if (code === 'IDR' || !(typeof rate === 'number' && rate > 0)) return formatIdr(v)
  const d = currencyDecimals(code)
  const x = Math.abs(Math.round(v)) / rate
  const f = Math.round(x * 10 ** d) / 10 ** d
  const s = new Intl.NumberFormat('id-ID', { minimumFractionDigits: d, maximumFractionDigits: d }).format(f)
  return (v < 0 && f !== 0 ? '- ' : '') + currencySymbol(code) + ' ' + s
}
