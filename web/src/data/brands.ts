/**
 * Logo bank / e-wallet / investasi sebagai lencana monogram netral (warna utama merek + singkatan),
 * bukan gambar logo asli. Disimpan di Account.icon sebagai kunci pendek (≤16 huruf), mis. "bk:bca".
 * Daftar ini HARUS sama dengan BrandLogos.kt di Android (dicek BrandLogosTest).
 */
export const ACCOUNT_TYPES: { id: string; title: string; icon: string }[] = [
  { id: 'TUNAI', title: 'Tunai / Kas', icon: '💵' },
  { id: 'BANK', title: 'Bank', icon: '🏦' },
  { id: 'EWALLET', title: 'E-Wallet', icon: '📱' },
  { id: 'TABUNGAN', title: 'Tabungan', icon: '🐖' },
  { id: 'INVESTASI', title: 'Investasi', icon: '📈' },
  { id: 'KARTU_KREDIT', title: 'Kartu Kredit', icon: '💳' },
  { id: 'LAINNYA', title: 'Lainnya', icon: '👛' },
]

export const accountType = (t: string | undefined) =>
  ACCOUNT_TYPES.find((a) => a.id.toLowerCase() === (t ?? '').toLowerCase()) ?? ACCOUNT_TYPES[1]

export interface Brand { key: string; name: string; short: string; bg: string; fg: string }

const RAW: [key: string, name: string, short: string, bg: string][] = [
  ['bk:bca', 'BCA', 'BCA', '#005EB8'],
  ['bk:bri', 'BRI', 'BRI', '#00529C'],
  ['bk:bni', 'BNI', 'BNI', '#006883'],
  ['bk:mandiri', 'Mandiri', 'MDR', '#003D79'],
  ['bk:bsi', 'BSI (Bank Syariah Indonesia)', 'BSI', '#00857C'],
  ['bk:btn', 'BTN', 'BTN', '#005BAA'],
  ['bk:cimb', 'CIMB Niaga', 'CIMB', '#990000'],
  ['bk:permata', 'PermataBank', 'PMT', '#00843D'],
  ['bk:danamon', 'Danamon', 'DNM', '#F7941D'],
  ['bk:ocbc', 'OCBC', 'OCBC', '#D0021B'],
  ['bk:maybank', 'Maybank', 'MAY', '#FFC72C'],
  ['bk:panin', 'Panin Bank', 'PNN', '#00529B'],
  ['bk:mega', 'Bank Mega', 'MEGA', '#C2410C'],
  ['bk:bjb', 'bank bjb', 'bjb', '#00599C'],
  ['bk:jago', 'Bank Jago', 'Jago', '#FDB913'],
  ['bk:blu', 'blu by BCA Digital', 'blu', '#0077C8'],
  ['bk:seabank', 'SeaBank', 'SEA', '#EA580C'],
  ['bk:jenius', 'Jenius', 'Jen', '#0074A6'],
  ['bk:allo', 'Allo Bank', 'Allo', '#C8102E'],
  ['bk:linebank', 'LINE Bank', 'LINE', '#06A847'],
  ['bk:neo', 'Bank Neo Commerce', 'neo', '#FFC20E'],
  ['bk:bcasyariah', 'BCA Syariah', 'BCAS', '#00796B'],
  ['ew:gopay', 'GoPay', 'GoPay', '#007799'],
  ['ew:ovo', 'OVO', 'OVO', '#4C3494'],
  ['ew:dana', 'DANA', 'DANA', '#0B6FD0'],
  ['ew:shopeepay', 'ShopeePay', 'SPay', '#D7381A'],
  ['ew:linkaja', 'LinkAja', 'Link', '#D31F26'],
  ['ew:isaku', 'i.saku', 'i.saku', '#1E5BAA'],
  ['ew:sakuku', 'Sakuku', 'Saku', '#0060AF'],
  ['ew:flip', 'Flip', 'Flip', '#FD6542'],
  ['iv:bibit', 'Bibit', 'Bibit', '#00875A'],
  ['iv:ajaib', 'Ajaib', 'Ajaib', '#1F4ED8'],
  ['iv:stockbit', 'Stockbit', 'SB', '#0F7B55'],
  ['iv:bareksa', 'Bareksa', 'BRK', '#0E7C3A'],
  ['iv:pluang', 'Pluang', 'PLG', '#2B59C3'],
  ['iv:ipot', 'IPOT (Indo Premier)', 'IPOT', '#C8102E'],
  ['iv:mirae', 'Mirae Asset (HOTS)', 'MAS', '#F37321'],
  ['iv:pintu', 'Pintu', 'Pintu', '#0A5CD6'],
  ['iv:indodax', 'Indodax', 'IDX', '#1B4F9C'],
  ['iv:tokocrypto', 'Tokocrypto', 'TKO', '#1E3A8A'],
  ['iv:reku', 'Reku', 'Reku', '#05A88A'],
  ['iv:pegadaian', 'Pegadaian (Emas)', 'PGD', '#00843D'],
  ['iv:tanamduit', 'Tanamduit', 'TND', '#1A7F33'],
  ['iv:makmur', 'Makmur', 'MKM', '#0D4A9E'],
]

const lum = (hex: string) => {
  const ch = (i: number) => { const x = parseInt(hex.slice(1 + i * 2, 3 + i * 2), 16) / 255; return x <= 0.03928 ? x / 12.92 : ((x + 0.055) / 1.055) ** 2.4 }
  return 0.2126 * ch(0) + 0.7152 * ch(1) + 0.0722 * ch(2)
}
export const contrast = (a: string, b: string) => { const x = lum(a), y = lum(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05) }
/** Teks putih atau hampir hitam, mana yang kontrasnya lebih tinggi terhadap warna latar. */
export const fgFor = (bg: string) => (contrast(bg, '#FFFFFF') >= contrast(bg, '#111111') ? '#FFFFFF' : '#111111')

export const BRANDS: Brand[] = RAW.map(([key, name, short, bg]) => ({ key, name, short, bg, fg: fgFor(bg) }))
const BY_KEY = new Map(BRANDS.map((b) => [b.key, b]))

/** Ikon generik investasi (emoji, disimpan apa adanya di kolom icon). */
export const INVEST_GLYPHS: [emoji: string, label: string][] = [
  ['📈', 'Saham'], ['📊', 'Reksa dana'], ['🪙', 'Emas'], ['🧾', 'Obligasi / SBN'], ['💎', 'Kripto'], ['🔒', 'Deposito'],
]

export const findBrand = (icon: string | undefined) => (icon ? BY_KEY.get(icon) : undefined)

const typeId = (type: string | undefined) => accountType(type).id

/** Logo yang relevan untuk jenis rekening (kartu kredit & tabungan biasanya dari bank). */
export function brandsForType(type: string): Brand[] {
  const t = typeId(type)
  if (t === 'BANK' || t === 'TABUNGAN' || t === 'KARTU_KREDIT') return BRANDS.filter((b) => b.key.startsWith('bk:'))
  if (t === 'EWALLET') return BRANDS.filter((b) => b.key.startsWith('ew:'))
  if (t === 'INVESTASI') return BRANDS.filter((b) => b.key.startsWith('iv:'))
  if (t === 'LAINNYA') return BRANDS
  return []
}

/** Ikon emoji rekening: pilihan pengguna, atau ikon jenis bila kosong / berupa kunci logo (sama dengan accountEmoji di Android). */
export const accountEmoji = (icon: string | undefined, type: string | undefined) =>
  !icon || icon.includes(':') ? accountType(type).icon : icon

export const isInvestment = (type: string | undefined) => typeId(type) === 'INVESTASI'
