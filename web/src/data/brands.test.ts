// Jalankan: npm test
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { BRANDS, INVEST_GLYPHS, accountEmoji, brandsForType, contrast, findBrand, isInvestment } from './brands.ts'

test('Logo: kunci → merek, kunci tak dikenal & emoji lama jatuh ke ikon', () => {
  assert.equal(findBrand('bk:bca')?.name, 'BCA')
  assert.equal(findBrand('iv:bibit')?.short, 'Bibit')
  assert.equal(findBrand('bk:tidakada'), undefined)
  assert.equal(findBrand('🏦'), undefined)
  assert.equal(findBrand(''), undefined)
  assert.equal(accountEmoji('bk:tidakada', 'EWALLET'), '📱')
  assert.equal(accountEmoji('bk:bca', 'BANK'), '🏦')
  assert.equal(accountEmoji('', 'investasi'), '📈')
  assert.equal(accountEmoji('🐷', 'BANK'), '🐷')
  assert.equal(accountEmoji(undefined, 'aneh'), '🏦')
  assert.ok(isInvestment('INVESTASI') && isInvestment('investasi') && !isInvestment('BANK'))
})

test('Logo: kunci unik, ≤16 huruf, kontras teks ≥ 4,5:1, difilter per jenis', () => {
  assert.equal(new Set(BRANDS.map((b) => b.key)).size, BRANDS.length)
  for (const b of BRANDS) {
    assert.ok(b.key.length <= 16 && /^(bk|ew|iv):[a-z]+$/.test(b.key), b.key)
    assert.ok(contrast(b.bg, b.fg) >= 4.5, b.key)
  }
  assert.ok(brandsForType('BANK').every((b) => b.key.startsWith('bk:')))
  assert.ok(brandsForType('KARTU_KREDIT').some((b) => b.key === 'bk:bca'))
  assert.ok(brandsForType('EWALLET').every((b) => b.key.startsWith('ew:')))
  assert.ok(brandsForType('INVESTASI').every((b) => b.key.startsWith('iv:')))
  assert.equal(brandsForType('TUNAI').length, 0)
  assert.equal(INVEST_GLYPHS.length, 6)
})
