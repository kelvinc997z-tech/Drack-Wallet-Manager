import test from 'node:test'
import assert from 'node:assert/strict'
import { b64u, decodePub, runKeyExchange, safetyCode, unb64u, unwrapChatCode, wrapChatCode, type ChatKeyRow, type DeviceKeys } from './chatKeyExchange.ts'
import { normalizeChatCode } from './chatCrypto.ts'

const hex = (s: string) => Uint8Array.from(s.match(/../g)!.map((x) => parseInt(x, 16)))
// Vektor tetap yang sama dengan ChatKeyExchangeTest.kt (dihitung dengan pustaka lain)
const dA = '0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20'
const dB = '2021222324252627282930313233343536373839404142434445464748494a4b'
const pubA = 'BFFcPW6545a5BNP-yn9U_c0MwemXvzddylFa0KbDtANfRTa-OlDzGPv5pUdZAqIhUCvvDVfgjFOyzApW8X2fk1Q'
const pubB = 'BImp44Mb7cszXJwflw375fOcHIU67WV-QtTGDXNhQISGFhj_zXRs-O8wp7LsdajHktyJr9X9ps1ifz3CBjvq0W4'
const CODE = 'ABCD-EFGH-JKLM-NPQR-STUV'

const keys = async (d: string, pub: string): Promise<DeviceKeys> => {
  const p = unb64u(pub)
  const jwk = { kty: 'EC', crv: 'P-256', d: b64u(hex(d)), x: b64u(p.slice(1, 33)), y: b64u(p.slice(33, 65)), ext: true }
  return { priv: await crypto.subtle.importKey('jwk', jwk, { name: 'ECDH', namedCurve: 'P-256' }, false, ['deriveBits']), pub: p }
}

test('pertukaran kunci: cocok dengan vektor Android', async () => {
  const [a, b] = [await keys(dA, pubA), await keys(dB, pubB)]
  const env = await wrapChatCode(a, b.pub, 'couple-1', CODE, Uint8Array.from({ length: 12 }, (_, i) => i + 1))
  assert.equal(env, 'w1.AQIDBAUGBwgJCgsMNE8uQOQLBTYurzY1OWd1pNt0h8baFUX3eN91ZANPotU51aeV')
  assert.equal(await unwrapChatCode(b, a.pub, 'couple-1', env), CODE)
})

test('pertukaran kunci: penerima atau ruang salah tidak bisa membuka', async () => {
  const [a, b] = [await keys(dA, pubA), await keys(dB, pubB)]
  const env = await wrapChatCode(a, b.pub, 'couple-1', CODE)
  assert.equal(await unwrapChatCode(a, a.pub, 'couple-1', env), null)
  assert.equal(await unwrapChatCode(b, a.pub, 'couple-2', env), null)
  assert.equal(await unwrapChatCode(b, a.pub, 'couple-1', 'w1.AAAA'), null)
})

test('pertukaran kunci: validasi kunci publik dan kode keamanan', async () => {
  assert.notEqual(await decodePub(pubA), null)
  assert.equal(await decodePub('AAAA'), null)
  const bad = unb64u(pubA); bad[10] ^= 1
  assert.equal(await decodePub(b64u(bad)), null)
  assert.equal(await safetyCode(CODE), '2D38 B4B1')
  assert.equal(await safetyCode('salah'), '')
})

test('pertukaran kunci: dua perangkat bertukar otomatis tanpa mengetik kode', async () => {
  const cid = 'couple-x'
  const table: ChatKeyRow[] = []
  let clock = 1
  const mk = async (device: string, d: string, pub: string) => {
    let code: string | null = null
    let auto = false
    const me = await keys(d, pub)
    const tried = new Set<string>()
    const run = () => runKeyExchange({
      cid, rows: table.map((r) => ({ ...r })), deviceId: device, me, resetTried: tried,
      getCode: () => code, saveCode: (c) => { code = c }, isAuto: () => auto, setAuto: (v) => { auto = v },
      publish: async (p) => { if (!table.some((r) => r.deviceId === device)) table.push({ id: 'row-' + device, userId: device, deviceId: device, pub: p, wrapped: null, wrappedByPub: null, createdAt: clock++ }) },
      reload: async () => table.map((r) => ({ ...r })),
      fulfill: async (id, w, by) => { const r = table.find((x) => x.id === id)!; r.wrapped = w; r.wrappedByPub = by },
      remove: async (id) => { table.splice(table.findIndex((x) => x.id === id), 1) },
    })
    return { run, code: () => code, isAuto: () => auto }
  }
  const A = await mk('devA', dA, pubA), B = await mk('devB', dB, pubB)
  await A.run()                          // A paling awal: membuat kode
  assert.notEqual(A.code(), null)
  await B.run()                          // B menerbitkan kuncinya, belum ada amplop
  assert.equal(B.code(), null)
  await A.run()                          // A mengisi amplop untuk B
  await B.run()                          // B membuka amplop
  assert.equal(B.code(), A.code())
  assert.notEqual(normalizeChatCode(B.code()!), null)
})

test('pertukaran kunci: fork (dua perangkat membuat kode bersamaan) pulih ke kode perangkat paling awal', async () => {
  const cid = 'couple-fork'
  let table: ChatKeyRow[] = []
  const row = (device: string, pub: string, at: number): ChatKeyRow => ({ id: 'row-' + device, userId: device, deviceId: device, pub, wrapped: null, wrappedByPub: null, createdAt: at })
  const mk = async (device: string, d: string, pub: string) => {
    let code: string | null = null
    let auto = false
    const me = await keys(d, pub)
    const run = () => runKeyExchange({
      cid, rows: table.map((r) => ({ ...r })), deviceId: device, me, resetTried: new Set(),
      getCode: () => code, saveCode: (c) => { code = c }, isAuto: () => auto, setAuto: (v) => { auto = v },
      publish: async () => {}, reload: async () => table.map((r) => ({ ...r })),
      fulfill: async (id, w, by) => { const r = table.find((x) => x.id === id)!; if (!r.wrapped) { r.wrapped = w; r.wrappedByPub = by } },
      remove: async (id) => { table = table.filter((x) => x.id !== id) },
    })
    return { run, code: () => code }
  }
  const A = await mk('devA', dA, pubA), B = await mk('devB', dB, pubB)
  const rowA = row('devA', pubA, 1), rowB = row('devB', pubB, 2)
  table = [{ ...rowA }]; await A.run()        // A melihat hanya barisnya sendiri: membuat kode
  table = [{ ...rowB }]; await B.run()        // B juga, karena belum melihat baris A: fork
  assert.notEqual(A.code(), null)
  assert.notEqual(B.code(), null)
  assert.notEqual(A.code(), B.code())
  const codeA = A.code()
  table = [{ ...rowA }, { ...rowB }]
  await A.run()                               // A mengisi amplop untuk B
  await B.run()                               // B (kode buatan sendiri, baris lebih akhir) mengadopsi kode A
  await B.run()                               // B mengisi amplop untuk A dengan kode yang sama
  await A.run()                               // A tidak mengganti kodenya (baris pengirim lebih akhir)
  assert.equal(B.code(), codeA)
  assert.equal(A.code(), codeA)
})

test('pertukaran kunci: HP menang atas peramban walau baris peramban lebih awal', async () => {
  const cid = 'couple-web'
  let table: ChatKeyRow[] = []
  const row = (device: string, pub: string, at: number): ChatKeyRow => ({ id: 'row-' + device, userId: device, deviceId: device, pub, wrapped: null, wrappedByPub: null, createdAt: at })
  const mk = async (device: string, d: string, pub: string) => {
    let code: string | null = null
    let auto = false
    const me = await keys(d, pub)
    const run = () => runKeyExchange({
      cid, rows: table.map((r) => ({ ...r })), deviceId: device, me, resetTried: new Set(),
      getCode: () => code, saveCode: (c) => { code = c }, isAuto: () => auto, setAuto: (v) => { auto = v },
      publish: async () => {}, reload: async () => table.map((r) => ({ ...r })),
      fulfill: async (id, w, by) => { const r = table.find((x) => x.id === id)!; if (!r.wrapped) { r.wrapped = w; r.wrappedByPub = by } },
      remove: async (id) => { table = table.filter((x) => x.id !== id) },
    })
    return { run, code: () => code }
  }
  const W = await mk('web-aaaa', dA, pubA), P = await mk('phone1', dB, pubB)
  const rowW = row('web-aaaa', pubA, 1), rowP = row('phone1', pubB, 2)
  table = [{ ...rowW }]; await W.run()          // web sendirian: membuat kode
  table = [{ ...rowW }, { ...rowP }]
  await P.run()                                 // HP: baris web lebih awal tapi HP berperingkat lebih tinggi, jadi HP yang membuat kode
  assert.notEqual(P.code(), null)
  assert.notEqual(P.code(), W.code())
  const codeP = P.code()
  await P.run(); await W.run(); await W.run(); await P.run()
  assert.equal(W.code(), codeP)                 // web mengadopsi kode HP
  assert.equal(P.code(), codeP)                 // HP tidak berubah
})
