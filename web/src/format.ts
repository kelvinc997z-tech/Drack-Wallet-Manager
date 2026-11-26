import { getLang, tr } from './i18n'

const M: Record<string, [string[], string[]]> = {
  id: [['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'], ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des']],
  en: [['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'], ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']],
  ms: [['Januari', 'Februari', 'Mac', 'April', 'Mei', 'Jun', 'Julai', 'Ogos', 'September', 'Oktober', 'November', 'Disember'], ['Jan', 'Feb', 'Mac', 'Apr', 'Mei', 'Jun', 'Jul', 'Ogo', 'Sep', 'Okt', 'Nov', 'Dis']],
  zh: [['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月'], ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月']],
}
/** Nama bulan sesuai bahasa aktif (dibaca saat dipakai, jadi ikut berganti bersama bahasa). */
export const MONTHS: string[] = new Proxy([] as string[], { get: (_, k) => (M[getLang()][0] as unknown as Record<string | symbol, unknown>)[k] })
export const MONTHS_SHORT: string[] = new Proxy([] as string[], { get: (_, k) => (M[getLang()][1] as unknown as Record<string | symbol, unknown>)[k] })

import { formatIdr, formatMoney } from './data/money.ts'

const nf = new Intl.NumberFormat('id-ID', { maximumFractionDigits: 0 })

/** Mata uang tampilan aktif (diatur dari Pengaturan; data tetap rupiah). */
const display = { code: 'IDR', rate: null as number | null }
export const setDisplayCurrency = (code: string, rate: number | null) => { display.code = code; display.rate = rate }

/** Uang untuk TAMPILAN: rupiah, atau mata uang pilihan (kurs terakhir). Input nominal tetap rupiah. */
export const rp = (v: number) => formatMoney(v, display.code, display.rate)
/** Selalu rupiah (ekspor, isian nominal). */
export const idr = formatIdr

export const rpShort = (v: number) => {
  // Mata uang tampilan selain rupiah: angka lengkap (singkatan jt/rb hanya untuk rupiah)
  if (display.code !== 'IDR' && display.rate) return rp(v)
  const a = Math.abs(v)
  const s = v < 0 ? '-' : ''
  // Singkatan per bahasa: id jt/rb (M = miliar), en & zh K/M/B, ms j/k
  const u = { id: ['T', 'M', 'jt', 'rb'], en: ['T', 'B', 'M', 'K'], zh: ['T', 'B', 'M', 'K'], ms: ['T', 'B', 'j', 'k'] }[getLang()]
  if (a >= 1e12) return `${s}Rp${trim(a / 1e12)}${u[0]}`
  if (a >= 1e9) return `${s}Rp${trim(a / 1e9)}${u[1]}`
  if (a >= 1e6) return `${s}Rp${trim(a / 1e6)}${u[2]}`
  if (a >= 1e3) return `${s}Rp${Math.round(a / 1e3)}${u[3]}`
  return `${s}Rp${Math.round(a)}`
}
const trim = (x: number) => { const t = x.toFixed(1).replace(/\.0$/, ''); return getLang() === 'id' ? t.replace('.', ',') : t }

export const dateLabel = (ms: number) => {
  const d = new Date(ms)
  return getLang() === 'zh' ? `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日` : `${d.getDate()} ${MONTHS_SHORT[d.getMonth()]} ${d.getFullYear()}`
}
export const timeLabel = (ms: number) => {
  const d = new Date(ms)
  return `${String(d.getHours()).padStart(2, '0')}.${String(d.getMinutes()).padStart(2, '0')}`
}
export const monthLabel = (y: number, m: number) => (getLang() === 'zh' ? `${y}年${m + 1}月` : `${MONTHS[m]} ${y}`)

/** "2026-11-06" untuk <input type="date"> (zona waktu lokal). */
export const toDateInput = (ms: number) => {
  const d = new Date(ms)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
/** Tanggal input + jam sekarang (agar urutan transaksi di hari yang sama tetap natural). */
export const fromDateInput = (s: string, keepTimeOf: number = Date.now()) => {
  const [y, m, d] = s.split('-').map(Number)
  const t = new Date(keepTimeOf)
  return new Date(y, (m || 1) - 1, d || 1, t.getHours(), t.getMinutes(), t.getSeconds()).getTime()
}

/** Angka dari input bebas "Rp 45.000" → 45000. */
export const parseAmount = (s: string) => {
  const digits = s.replace(/[^0-9]/g, '')
  return digits ? Number(digits) : 0
}
export const formatAmountInput = (s: string) => {
  const n = parseAmount(s)
  return n ? nf.format(n) : ''
}

/** Warna ARGB (Long Android) → CSS hex #RRGGBB. */
export const argbToHex = (c: number) => '#' + (c >>> 0 & 0xffffff).toString(16).padStart(6, '0').toUpperCase()
export const hexA = (hex: string, alpha: number) => hex + Math.round(alpha * 255).toString(16).padStart(2, '0')

export const luminance = (hex: string) => {
  const n = parseInt(hex.slice(1, 7), 16)
  const ch = [(n >> 16) & 255, (n >> 8) & 255, n & 255].map((v) => {
    const c = v / 255
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4)
  })
  return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2]
}

export const greeting = (d = new Date()) => {
  const h = d.getHours()
  return tr(h < 11 ? 'Selamat pagi' : h < 15 ? 'Selamat siang' : h < 18 ? 'Selamat sore' : 'Selamat malam')
}

/** "14:05" untuk <input type="time"> (zona waktu lokal). */
export const toTimeInput = (ms: number) => {
  const d = new Date(ms)
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}
/** Tanggal + jam dari input → epoch millis lokal. Jam kosong/tidak valid = 00:00. */
export const fromDateTimeInput = (date: string, time: string) => {
  const [y, m, d] = date.split('-').map(Number)
  const [h, min] = (time || '').split(':').map(Number)
  return new Date(y, (m || 1) - 1, d || 1, Number.isFinite(h) ? h : 0, Number.isFinite(min) ? min : 0).getTime()
}
