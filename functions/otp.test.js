import { test } from 'node:test'
import assert from 'node:assert/strict'
import { checkCode, hashCode, isCode, MAX_ATTEMPTS, newCode, nextOtpDoc, otpEmail, sendBlocked } from './otp.js'

test('kode 6 digit acak', () => {
  for (let i = 0; i < 200; i++) assert.match(newCode(), /^[0-9]{6}$/)
  assert.equal(isCode('123456'), true); assert.equal(isCode('12345'), false); assert.equal(isCode('12a456'), false); assert.equal(isCode(123456), false)
})

test('kode benar diterima, salah ditolak, hash tidak memuat kode', () => {
  const now = 1_000_000
  const d = nextOtpDoc(null, '482913', now)
  assert.ok(!JSON.stringify(d).includes('482913'))
  assert.equal(d.codeHash, hashCode(d.salt, '482913'))
  assert.equal(checkCode(d, '482913', now + 1000), 'ok')
  assert.equal(checkCode(d, '000000', now + 1000), 'wrong')
})

test('kedaluwarsa, sudah dipakai, dan terkunci', () => {
  const now = 1_000_000
  const d = nextOtpDoc(null, '111111', now)
  assert.equal(checkCode(d, '111111', now + 10 * 60_000 + 1), 'expired')
  assert.equal(checkCode({ ...d, used: true }, '111111', now), 'expired')
  assert.equal(checkCode({ ...d, attempts: MAX_ATTEMPTS }, '111111', now), 'locked')
  assert.equal(checkCode(null, '111111', now), 'missing')
})

test('jeda 60 detik dan maks. 5 email per jam', () => {
  let now = 10_000_000, prev = null
  for (let i = 0; i < 5; i++) {
    assert.equal(sendBlocked(prev, now), null)
    prev = nextOtpDoc(prev, '123456', now)
    assert.equal(sendBlocked(prev, now + 30_000)?.reason, 'cooldown')
    now += 61_000
  }
  assert.equal(sendBlocked(prev, now)?.reason, 'hourly')
  assert.equal(sendBlocked(prev, prev.windowStart + 3_600_001), null)
})

test('isi email memuat kode & peringatan', () => {
  const e = otpEmail('905172')
  assert.match(e.subject, /905172/)
  assert.match(e.text, /905172/)
  assert.match(e.html, /Jangan bagikan/)
})
