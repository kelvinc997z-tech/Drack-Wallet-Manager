/** Kulit & template kartu rekening bergaya kartu bank. Sama dengan BankCardSkin.kt di Android. Hanya warna dan motif, bukan logo/desain resmi. */
import { findBrand, fgFor } from './brands.ts'

export interface CardSkin { colors: [string, string, string]; accent: string; pattern: 'waves' | 'circles' | 'diag' | 'band' }
export interface CardVariant { id: string; name: string; skin: CardSkin }

const S = (a: string, b: string, c: string, accent: string, pattern: CardSkin['pattern']): CardSkin => ({ colors: [a, b, c], accent, pattern })

const BASE: Record<string, CardSkin> = {
  'bk:bca': S('#0A6FD1', '#005EB8', '#003F87', '#FFFFFF', 'waves'),
  'bk:bri': S('#0B63B8', '#00529C', '#0A3D7A', '#F37021', 'band'),
  'bk:bni': S('#0A7E9C', '#006883', '#00495C', '#F15A23', 'band'),
  'bk:mandiri': S('#0A4F94', '#003D79', '#002650', '#FDB813', 'waves'),
  'bk:bsi': S('#0A9B90', '#00857C', '#005F58', '#F2C94C', 'band'),
  'bk:btn': S('#1A6FC2', '#005BAA', '#003F7A', '#FFD100', 'diag'),
  'bk:cimb': S('#B31212', '#990000', '#5E0000', '#FFFFFF', 'diag'),
  'bk:permata': S('#14A04E', '#00843D', '#005A2A', '#E30613', 'circles'),
  'bk:danamon': S('#FFA43A', '#F7941D', '#D9730A', '#003B7A', 'band'),
  'bk:ocbc': S('#E0102A', '#D0021B', '#8E0013', '#FFFFFF', 'circles'),
  'bk:maybank': S('#FFD54F', '#FFC72C', '#E8A800', '#1A1A1A', 'diag'),
  'bk:jago': S('#FFCB3D', '#FDB913', '#F39C12', '#5B2E91', 'circles'),
  'bk:blu': S('#00A3E0', '#0077C8', '#0A4F9E', '#FFFFFF', 'waves'),
  'bk:seabank': S('#F97316', '#EA580C', '#B83E07', '#FFFFFF', 'circles'),
  'bk:jenius': S('#00A3C4', '#0074A6', '#00507A', '#FFFFFF', 'waves'),
  'bk:linebank': S('#1BC25C', '#06A847', '#047A33', '#FFFFFF', 'circles'),
  'ew:gopay': S('#00AED6', '#0093B8', '#007799', '#FFFFFF', 'circles'),
  'ew:ovo': S('#6A4FC0', '#4C3494', '#2E1D63', '#FFFFFF', 'waves'),
  'ew:dana': S('#2A9BF0', '#108EE9', '#0B6FD0', '#FFFFFF', 'waves'),
  'ew:shopeepay': S('#FF6A3D', '#EE4D2D', '#C5301A', '#FFFFFF', 'circles'),
  'ew:linkaja': S('#E8333A', '#D31F26', '#9E1218', '#FFFFFF', 'diag'),
}

const SILVER: [string, string, string] = ['#E3E7EC', '#C3CAD3', '#8E97A3']
const GRAPHITE: [string, string, string] = ['#4A505A', '#2B2F36', '#14161A']
const GOLD: [string, string, string] = ['#F3D78A', '#D4AF37', '#9C7A1C']
const V = (id: string, name: string, a: string, b: string, c: string, accent: string, pattern: CardSkin['pattern']): CardVariant => ({ id, name, skin: S(a, b, c, accent, pattern) })
const M = (id: string, name: string, m: [string, string, string], accent: string, pattern: CardSkin['pattern']): CardVariant => V(id, name, m[0], m[1], m[2], accent, pattern)

export const VARIANTS: Record<string, CardVariant[]> = {
  'bk:bca': [
    V('everyday', 'BCA Everyday', '#0A6FD1', '#005EB8', '#003F87', '#FFFFFF', 'waves'),
    M('gold', 'BCA Debit Gold', GOLD, '#0A4F94', 'waves'),
    M('platinum', 'BCA Platinum', SILVER, '#005EB8', 'waves'),
    M('black', 'BCA Black', GRAPHITE, '#4FA3F0', 'diag'),
    V('flazz', 'BCA Flazz', '#FFFFFF', '#E8F1FB', '#B9D4F0', '#005EB8', 'band'),
  ],
  'bk:mandiri': [
    V('debit', 'Mandiri Debit', '#0A4F94', '#003D79', '#002650', '#FDB813', 'waves'),
    M('gold', 'Mandiri Gold', GOLD, '#003D79', 'waves'),
    M('platinum', 'Mandiri Platinum', GRAPHITE, '#FDB813', 'waves'),
    V('emoney', 'Mandiri e-money', '#FFD54F', '#FDB813', '#E09A00', '#003D79', 'band'),
    V('livin', "Livin' by Mandiri", '#3FA9F5', '#1B7FD1', '#0A4F94', '#FDB813', 'circles'),
  ],
  'bk:bri': [
    V('britama', 'BRI Britama', '#0B63B8', '#00529C', '#0A3D7A', '#F37021', 'band'),
    V('simpedes', 'BRI Simpedes', '#FFFFFF', '#E6EFFA', '#B4CCE8', '#00529C', 'band'),
    V('brizzi', 'BRIZZI', '#FF9248', '#F37021', '#B94F0B', '#00529C', 'diag'),
    M('gold', 'BRI Gold', GOLD, '#00529C', 'band'),
    M('platinum', 'BRI Platinum', GRAPHITE, '#F37021', 'band'),
  ],
  'bk:bni': [
    V('taplus', 'BNI Taplus', '#0A7E9C', '#006883', '#00495C', '#F15A23', 'band'),
    M('silver', 'BNI Debit Silver', SILVER, '#006883', 'band'),
    M('gold', 'BNI Debit Gold', GOLD, '#006883', 'band'),
    M('emerald', 'BNI Emerald', GRAPHITE, '#F15A23', 'diag'),
    V('tapcash', 'BNI TapCash', '#F47B3F', '#F15A23', '#B93D0E', '#006883', 'circles'),
  ],
  'bk:bsi': [
    V('mudharabah', 'BSI Tabungan Mudharabah', '#0A9B90', '#00857C', '#005F58', '#F2C94C', 'band'),
    M('gold', 'BSI Gold', GOLD, '#00857C', 'band'),
    M('platinum', 'BSI Platinum', GRAPHITE, '#F2C94C', 'band'),
  ],
  'bk:btn': [
    V('batara', 'BTN Batara', '#1A6FC2', '#005BAA', '#003F7A', '#FFD100', 'diag'),
    M('gold', 'BTN Gold', GOLD, '#005BAA', 'diag'),
  ],
  'bk:cimb': [
    V('niaga', 'CIMB Niaga Xtra', '#B31212', '#990000', '#5E0000', '#FFFFFF', 'diag'),
    M('platinum', 'CIMB Niaga Platinum', GRAPHITE, '#E30613', 'diag'),
    M('gold', 'CIMB Niaga Gold', GOLD, '#990000', 'diag'),
  ],
  'bk:permata': [
    V('debit', 'PermataBank Debit', '#14A04E', '#00843D', '#005A2A', '#E30613', 'circles'),
    M('platinum', 'PermataBank Platinum', GRAPHITE, '#14A04E', 'circles'),
  ],
  'bk:ocbc': [
    V('nyala', 'OCBC NYALA', '#E0102A', '#D0021B', '#8E0013', '#FFFFFF', 'circles'),
    M('platinum', 'OCBC Platinum', GRAPHITE, '#E0102A', 'circles'),
  ],
  'bk:jago': [
    V('jago', 'Bank Jago', '#FFCB3D', '#FDB913', '#F39C12', '#5B2E91', 'circles'),
    M('black', 'Jago Kartu Hitam', GRAPHITE, '#FDB913', 'circles'),
  ],
  'bk:jenius': [
    V('blue', 'Jenius Card', '#00A3C4', '#0074A6', '#00507A', '#FFFFFF', 'waves'),
    M('black', 'Jenius Black', GRAPHITE, '#00A3C4', 'waves'),
    M('platinum', 'Jenius Platinum', SILVER, '#0074A6', 'waves'),
  ],
  'bk:seabank': [
    V('orange', 'SeaBank', '#F97316', '#EA580C', '#B83E07', '#FFFFFF', 'circles'),
    M('black', 'SeaBank Hitam', GRAPHITE, '#F97316', 'circles'),
  ],
  'ew:gopay': [
    V('gopay', 'GoPay', '#00AED6', '#0093B8', '#007799', '#FFFFFF', 'circles'),
    V('plus', 'GoPay Plus', '#1F2A44', '#121A2E', '#0A0F1C', '#00AED6', 'circles'),
  ],
  'ew:ovo': [
    V('ovo', 'OVO', '#6A4FC0', '#4C3494', '#2E1D63', '#FFFFFF', 'waves'),
    V('premier', 'OVO Premier', '#2A2A2E', '#18181B', '#0A0A0C', '#6A4FC0', 'waves'),
  ],
  'ew:dana': [
    V('dana', 'DANA', '#2A9BF0', '#108EE9', '#0B6FD0', '#FFFFFF', 'waves'),
    V('premium', 'DANA Premium', '#23324A', '#16233A', '#0B1424', '#108EE9', 'waves'),
  ],
}

export const variantsOf = (brandKey: string | undefined): CardVariant[] => (brandKey ? VARIANTS[brandKey] : undefined) ?? []

/** Kulit untuk rekening: template pilihan, selain itu kulit merek (merek lain: warnanya sendiri). Tanpa merek → null. */
export function skinFor(icon: string | undefined, variantId?: string): CardSkin | null {
  const b = findBrand(icon)
  if (!b) return null
  const v = variantsOf(b.key).find((x) => x.id === variantId)
  if (v) return v.skin
  if (BASE[b.key]) return BASE[b.key]
  const mix = (to: number, p: number) => '#' + [1, 3, 5].map((i) => Math.round(parseInt(b.bg.slice(i, i + 2), 16) * (1 - p) + to * p).toString(16).padStart(2, '0')).join('')
  return S(mix(255, 0.12), b.bg, mix(0, 0.3), '#FFFFFF', 'waves')
}

/** Latar kartu: gradien + motif sebagai lapisan CSS. */
export function skinBackground(s: CardSkin): string {
  const grad = `linear-gradient(135deg, ${s.colors[0]}, ${s.colors[1]} 55%, ${s.colors[2]})`
  const shine = 'linear-gradient(135deg, rgba(255,255,255,.16), transparent 60%)'
  const a = s.accent
  const pat = s.pattern === 'circles'
    ? 'radial-gradient(circle at 95% 5%, rgba(255,255,255,.10) 0 42%, transparent 42%), radial-gradient(circle at 78% 102%, rgba(255,255,255,.08) 0 30%, transparent 30%)'
    : s.pattern === 'diag'
      ? `repeating-linear-gradient(135deg, transparent 0 18px, ${a}12 18px 28px)`
      : s.pattern === 'band'
        ? `linear-gradient(170deg, transparent 72%, ${a}D9 72% 79%, transparent 79%)`
        : `repeating-radial-gradient(ellipse at 0% 100%, transparent 0 16px, ${a}1A 16px 18px)`
  return [shine, pat, grad].join(', ')
}

/** Teks putih atau hampir hitam di atas warna tengah kartu. */
export const skinInk = (s: CardSkin) => fgFor(s.colors[1])

// Pilihan template per rekening: lokal di peramban ini, tidak disinkron (sama dengan aplikasi).
const KEY = 'drack_card_tpl_v1'
const read = (): Record<string, string> => { try { return JSON.parse(localStorage.getItem(KEY) ?? '{}') } catch { return {} } }
export const cardTemplate = (accountId: number): string | undefined => read()[String(accountId)]
export function setCardTemplate(accountId: number, id: string | null) {
  const m = read()
  if (id) m[String(accountId)] = id; else delete m[String(accountId)]
  try { localStorage.setItem(KEY, JSON.stringify(m)) } catch { /* penyimpanan penuh/diblokir */ }
}
