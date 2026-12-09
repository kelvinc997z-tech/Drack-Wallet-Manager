import { test } from 'node:test'
import assert from 'node:assert/strict'
import { VARIANTS, skinFor, skinBackground, variantsOf } from './cardSkins.ts'
import { findBrand } from './brands.ts'

test('Template kartu: merujuk merek yang ada dan id unik per merek', () => {
  for (const [key, list] of Object.entries(VARIANTS)) {
    assert.ok(findBrand(key), key)
    assert.equal(new Set(list.map((v) => v.id)).size, list.length, key)
  }
})

test('Template kartu: template memilih kulit; id tak dikenal jatuh ke kulit merek', () => {
  const gold = variantsOf('bk:mandiri').find((v) => v.id === 'gold')!
  assert.equal(skinFor('bk:mandiri', 'gold'), gold.skin)
  assert.equal(skinFor('bk:mandiri', 'tidak-ada'), skinFor('bk:mandiri'))
})

test('Template kartu: merek tanpa kulit khusus tetap dapat kulit; tanpa merek null', () => {
  assert.ok(skinFor('iv:bibit'))
  assert.equal(skinFor('', undefined), null)
})

test('Template kartu: latar CSS dibuat untuk setiap template', () => {
  for (const list of Object.values(VARIANTS)) for (const v of list) assert.ok(skinBackground(v.skin).includes('linear-gradient'))
})
