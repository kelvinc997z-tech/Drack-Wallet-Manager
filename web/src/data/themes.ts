import { RAINBOW, THEMES, type ThemeDef } from './themes.gen.ts'
import { contrast } from './brands.ts'

export { THEMES, MASCOTS, RAINBOW, type ThemeDef, type MascotShape } from './themes.gen.ts'
export const THEME_GROUPS = ['Lucu', 'Karakter', 'Alam', 'Profesional', 'Kaca', 'Gradasi'] as const

/** Tema kustom yang berlaku: hanya tema gratis, atau semua tema untuk akun Pro. */
export const activeTheme = (id: string, pro: boolean): ThemeDef | null => THEMES.find((t) => t.id === id && (t.free || pro)) ?? null

const mix = (c: string, pct: number, base = 'transparent') => `color-mix(in srgb, ${c} ${pct}%, ${base})`
/** Warna teks di kartu saldo: putih, kecuali hero terlalu terang untuk teks putih (mis. Thumbelina) — pakai ink. */
export const heroInk = (t: ThemeDef) => (contrast('#FFFFFF', t.hero) >= 3 ? '#FFFFFF' : t.ink)

/** Token CSS dasbor dari 8 warna tema (menimpa token studio/terang/gelap di styles.css). */
export function themeVars(t: ThemeDef): Record<string, string> {
  const glass = t.fx === 'glass'
  // Clear Glass: kartu tembus pandang (blur di styles.css); Rainbow: kartu utama pelangi dengan lapisan gelap tipis
  const liquid = t.fx === 'liquid'
  // Liquid Glass: semua kartu kaca gelap tembus pandang (blur + lensa di styles.css)
  const flowers = t.fx === 'flowers'
  const frost = t.fx === 'frost' // Kaca Salju/Obsidian: kaca beku monokrom di atas cahaya lembut
  // Thumbelina: Liquid Glass terang, kartu kaca putih di atas taman bunga
  const card = glass ? mix(t.card, 55) : liquid ? mix(t.card, 50) : flowers ? mix(t.card, 58) : frost ? mix(t.card, 13) : t.card
  const hero = frost ? `linear-gradient(160deg, ${mix(t.hero, 46)}, ${mix(t.hero, 32)})` : t.grad ? `linear-gradient(160deg, ${t.grad.join(', ')})` : flowers ? `linear-gradient(160deg, ${mix(t.hero, 70)}, ${mix(t.hero, 88)})` : liquid ? 'linear-gradient(160deg, rgba(255,255,255,.10), rgba(255,255,255,.02) 45%, rgba(0,0,0,.18))' : t.fx === 'rainbow' ? `linear-gradient(rgba(0,0,0,.12),rgba(0,0,0,.12)), linear-gradient(115deg, ${RAINBOW.join(', ')})` : glass ? mix(t.hero, 78) : t.hero
  return {
    '--bg': t.bg, '--side': card, '--card': card, '--hero-bg': hero, '--card2': mix(t.ink, 4), '--line': mix(t.ink, 8), '--line2': mix(t.ink, 14),
    '--ink': t.ink, '--dim': t.dim, '--field': mix(t.ink, 4, t.card), '--hover': mix(t.ink, 5),
    '--cta': t.cta, '--cta-ink': t.ctaInk, '--seg-on': t.cta, '--focus': t.accent, '--ring': `0 0 0 3px ${mix(t.accent, 28)}`,
    '--accent': t.accent, '--accent-soft': mix(t.accent, 16), '--sky': t.accent, '--blue': t.accent, '--blue-soft': mix(t.accent, 16), '--blue-line': mix(t.accent, 50),
    '--rail-on': t.cta, '--rail-on-ink': t.ctaInk, '--sky-soft': mix(t.accent, 14),
    '--accent-card': t.hero, '--accent-ink': heroInk(t), '--accent-dim': mix(heroInk(t), 72),
    'color-scheme': t.dark ? 'dark' : 'light',
  }
}

/** Waktu hari untuk tema dinamis (Kaca Waktu): pagi 05-10, siang 10-15, sore 15-18, malam selebihnya. */
export const timeOfDay = (h = new Date().getHours()) => (h >= 5 && h < 10 ? 'pagi' : h >= 10 && h < 15 ? 'siang' : h >= 15 && h < 18 ? 'sore' : 'malam')
let todTimer = 0
let applied: string[] = []
/** Pasang/lepas token tema di <body>. null = kembali ke Terang/Dua nada/Gelap bawaan. */
export function applyTheme(t: ThemeDef | null) {
  const s = document.body.style
  applied.forEach((k) => s.removeProperty(k))
  applied = []
  document.body.dataset.theme = t?.id ?? ''
  clearInterval(todTimer)
  if (t?.id === 'waktu') {
    const tick = () => { document.body.dataset.tod = timeOfDay() }
    tick(); todTimer = window.setInterval(tick, 60_000)
  } else delete document.body.dataset.tod
  document.body.toggleAttribute('data-grad', !!t?.grad)
  // backdrop-filter:url(#lg-lens) hanya dirender Chromium; Safari/Firefox memakai blur biasa
  document.body.toggleAttribute('data-lens', (t?.fx === 'liquid' || t?.fx === 'flowers' || t?.fx === 'frost') && /Chrom/.test(navigator.userAgent))
  if (!t) return
  for (const [k, v] of Object.entries(themeVars(t))) { s.setProperty(k, v); applied.push(k) }
  document.querySelector('meta[name=theme-color]')?.setAttribute('content', t.bg)
}
