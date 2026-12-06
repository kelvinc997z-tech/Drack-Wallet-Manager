import test from 'node:test'
import assert from 'node:assert/strict'
import { deriveChatKey, formatChatCode, newChatCode, normalizeChatCode, openChat, sealChat } from './chatCrypto.ts'

const CODE = 'ABCD-EFGH-JKLM-NPQR-STUV'
const CID = 'couple-123'
const IV = new Uint8Array(12)

test('kode obrolan: 20 karakter, dinormalkan, ditolak bila salah', () => {
  const c = newChatCode()
  assert.match(c, /^([A-HJ-NP-Z2-9]{4}-){4}[A-HJ-NP-Z2-9]{4}$/)
  assert.equal(normalizeChatCode(c.toLowerCase().replace(/-/g, ' ')), c.replace(/-/g, ''))
  assert.equal(formatChatCode(normalizeChatCode(c)!), c)
  assert.equal(normalizeChatCode('ABCD-EFGH'), null)
  assert.equal(normalizeChatCode('0000-0000-0000-0000-0000'), null)
})

test('enkripsi: bolak-balik, kunci salah / ruang lain / data diubah menjadi terkunci', async () => {
  const k = await deriveChatKey(CODE, CID)
  const body = await sealChat(k, CID, { kind: 'text', value: 'Halo sayang' })
  assert.ok(body.startsWith(`e1.${k.id}.`))
  assert.ok(!body.includes('Halo'))
  assert.deepEqual(await openChat(k, CID, body), { type: 'ok', payload: { kind: 'text', value: 'Halo sayang' } })
  assert.equal((await openChat(await deriveChatKey(newChatCode(), CID), CID, body)).type, 'locked')
  assert.equal((await openChat(k, 'couple-lain', body)).type, 'locked')
  assert.equal((await openChat(k, CID, body.slice(0, -2) + 'AA')).type, 'locked')
  assert.equal((await openChat(null, CID, body)).type, 'locked')
  assert.deepEqual(await openChat(k, CID, 'pesan lama'), { type: 'plain', body: 'pesan lama' })
})

// Vektor tetap yang sama dengan ChatCryptoTest.kt di Android: pastikan kedua platform saling membaca.
const VECTOR = 'e1.5d411347.AAAAAAAAAAAAAAAAWXNIxJoH5UWhN21ITZkIJ9EJlVuIRsY_J7a_82dw-xSJhW-ELMRQB8rHq4y0Uw'
test('vektor silang web/Android', async () => {
  const k = await deriveChatKey(CODE, CID)
  assert.equal(await sealChat(k, CID, { kind: 'text', value: 'Halo sayang' }, IV), VECTOR)
  assert.deepEqual(await openChat(k, CID, VECTOR), { type: 'ok', payload: { kind: 'text', value: 'Halo sayang' } })
})
