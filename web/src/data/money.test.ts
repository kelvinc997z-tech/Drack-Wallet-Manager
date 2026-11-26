// Jalankan: npm test
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { formatMoney } from './money.ts'

test('Mata uang tampilan: format, pembulatan, kurs hilang → rupiah', () => {
  assert.equal(formatMoney(1_250_000, 'IDR', 16_300), 'Rp 1.250.000')
  assert.equal(formatMoney(1_000_000, 'USD', 16_300), 'US$ 61,35')
  assert.equal(formatMoney(-1_000_000, 'USD', 16_300), '- US$ 61,35')
  assert.equal(formatMoney(1_000_000, 'JPY', 105.4), '¥ 9.488')
  assert.equal(formatMoney(10, 'EUR', 18_000), '€ 0,00')
  assert.equal(formatMoney(1_000_000, 'SGD', null), 'Rp 1.000.000')
  assert.equal(formatMoney(1_000_000, 'SGD', 0), 'Rp 1.000.000')
  assert.equal(formatMoney(1_000_000, 'MYR', 3_500), 'RM 285,71')
})
