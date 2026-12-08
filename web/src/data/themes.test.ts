// Jalankan: npm test
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { APP_THEME_GROUPS, MASCOTS, PICKER_THEMES, RAINBOW, THEMES, THEME_GROUPS, activeTheme, baseThemeId, heroInk, themeVars } from './themes.ts'
import { contrast } from './brands.ts'

test('Tema: teks terbaca (AA) di latar, kartu, hero, dan tombol utama', () => {
  for (const t of THEMES) {
    assert.ok(contrast(t.ink, t.bg) >= 7, `${t.id} ink/bg`)
    assert.ok(contrast(t.ink, t.card) >= 7, `${t.id} ink/card`)
    assert.ok(contrast(t.dim, t.card) >= 4.5, `${t.id} dim/card ${contrast(t.dim, t.card).toFixed(2)}`)
    assert.ok(contrast(heroInk(t), t.hero) >= 3, `${t.id} teks di hero ${contrast(heroInk(t), t.hero).toFixed(2)}`)
    for (const c of t.grad ?? []) assert.ok(contrast(heroInk(t), c) >= 3, `${t.id} teks di gradasi ${c} ${contrast(heroInk(t), c).toFixed(2)}`)
    assert.ok(contrast(t.ctaInk, t.cta) >= 4.5, `${t.id} cta ${contrast(t.ctaInk, t.cta).toFixed(2)}`)
    assert.ok(contrast(t.accent, t.card) >= 3, `${t.id} aksen/kartu ${contrast(t.accent, t.card).toFixed(2)}`)
    assert.ok((THEME_GROUPS as readonly string[]).includes(t.group), t.group)
    if (t.mascot) assert.ok(MASCOTS[t.mascot]?.length, t.mascot)
  }
})

test('Tema Rainbow: teks putih terbaca di setiap warna pelangi', () => {
  for (const c of RAINBOW) assert.ok(contrast('#FFFFFF', c) >= 3, `${c} ${contrast('#FFFFFF', c).toFixed(2)}`)
})

test('Tema: tiap grup punya satu tema gratis; tema Pro terkunci untuk akun Gratis', () => {
  // Sama dengan aplikasi: tiap grup punya minimal satu tema gratis (grup Kaca punya Kaca Senja dan Liquid Glass Penuh)
  for (const g of THEME_GROUPS) assert.ok(THEMES.filter((t) => t.group === g && t.free).length >= 1, g)
  const pro = THEMES.find((t) => !t.free)!
  assert.equal(activeTheme(pro.id, false), null)
  assert.equal(activeTheme(pro.id, true)?.id, pro.id)
  assert.equal(activeTheme('stroberi', false)?.id, 'stroberi')
  assert.equal(activeTheme('', true), null)
  assert.equal(themeVars(pro)['--bg'], pro.bg)
})

test('Pemilih tema web sama dengan aplikasi: grup Lucu/Karakter/Alam/Kaca, tanpa varian malam sendiri', () => {
  assert.deepEqual([...APP_THEME_GROUPS], ['Lucu', 'Karakter', 'Alam', 'Kaca'])
  const ids = PICKER_THEMES.map((t) => t.id)
  assert.deepEqual(ids.sort(), ['alam', 'boba', 'kapas', 'lgfull', 'matcha', 'rainbow', 'stroberi', 'thumbelina'].sort())
  for (const t of PICKER_THEMES) assert.ok((APP_THEME_GROUPS as readonly string[]).includes(t.group), t.id)
  assert.equal(PICKER_THEMES.filter((t) => t.free).map((t) => t.id).sort().join(), 'lgfull,stroberi')
})

test('Tema lama yang sudah dilepas dari aplikasi tidak berlaku lagi', () => {
  for (const id of ['hutan', 'navy', 'horizon', 'liquid', 'kucing']) assert.equal(activeTheme(id, true), null, id)
})

test('Thumbelina ikut mode gelap dan Alam Live ikut malam, tanpa mengubah tema tersimpan', () => {
  assert.equal(activeTheme('thumbelina', true, { dark: false })?.id, 'thumbelina')
  assert.equal(activeTheme('thumbelina', true, { dark: true })?.id, 'thumbelinamalam')
  assert.equal(activeTheme('alam', true, { night: false })?.id, 'alam')
  assert.equal(activeTheme('alam', true, { night: true })?.id, 'alammalam')
  assert.equal(activeTheme('thumbelinamalam', true, { dark: false })?.id, 'thumbelina')
  assert.equal(activeTheme('alam', false, { night: true }), null, 'Alam Live butuh Pro')
  assert.equal(baseThemeId('alammalam'), 'alam')
  assert.equal(baseThemeId('stroberi'), 'stroberi')
})

test('Tema Kustom: butuh Pro, diturunkan dari dua warna', () => {
  const custom = { accent: '#2E9BEA', bg: '#EFF5FF' }
  assert.equal(activeTheme('custom', false, { custom }), null)
  const t = activeTheme('custom', true, { custom })!
  assert.equal(t.id, 'custom'); assert.equal(t.dark, false); assert.equal(t.accent, '#2E9BEA'); assert.equal(t.bg, '#EFF5FF')
  const d = activeTheme('custom', true, { custom: { accent: '#7FB6FF', bg: '#0B1630' } })!
  assert.equal(d.dark, true); assert.equal(d.ink, '#F2F4F8')
  assert.ok(contrast(d.ink, d.bg) >= 7)
})
