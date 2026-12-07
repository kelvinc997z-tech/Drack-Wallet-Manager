/**
 * Pertukaran kunci obrolan otomatis antar perangkat pasangan (format sama dengan ChatKeyExchange di app/.../security/ChatCrypto.kt).
 * Tiap perangkat punya pasangan kunci ECDH P-256; kunci publik (65 byte, base64url) ada di tabel `couple_chat_keys`.
 * Perangkat yang sudah punya kode obrolan membungkusnya untuk kunci publik perangkat lain:
 * rahasia = ECDH(privatSaya, publikTujuan); kunci bungkus = HKDF-SHA256(rahasia, salt "drack-chat-wrap-v1:<coupleId>", info = publikTujuan || publikPengirim);
 * amplop = "w1." + base64url(iv(12) || AES-256-GCM(kode 20 huruf, AAD = coupleId)).
 */
import { formatChatCode, newChatCode, normalizeChatCode } from './chatCrypto.ts'

export type DeviceKeys = { priv: CryptoKey; pub: Uint8Array }
export type ChatKeyRow = { id: string; userId: string; deviceId: string; pub: string; wrapped: string | null; wrappedByPub: string | null; createdAt: number }

const enc = new TextEncoder()
const ECDH = { name: 'ECDH', namedCurve: 'P-256' } as const
export const b64u = (b: Uint8Array) => btoa(String.fromCharCode(...b)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
export const unb64u = (s: string) => Uint8Array.from(atob(s.replace(/-/g, '+').replace(/_/g, '/')), (c) => c.charCodeAt(0))
const concat = (a: Uint8Array, b: Uint8Array) => { const o = new Uint8Array(a.length + b.length); o.set(a); o.set(b, a.length); return o }
const buf = (u: Uint8Array): Uint8Array<ArrayBuffer> => new Uint8Array(u)

/** Kunci publik yang sah (65 byte, titik pada kurva) atau null. */
export async function decodePub(s: string): Promise<Uint8Array | null> {
  try {
    const raw = unb64u(s)
    if (raw.length !== 65 || raw[0] !== 4) return null
    await crypto.subtle.importKey('raw', buf(raw), ECDH, false, []) // menolak titik di luar kurva
    return raw
  } catch { return null }
}

export async function newDeviceKeys(): Promise<DeviceKeys> {
  const kp = await crypto.subtle.generateKey(ECDH, false, ['deriveBits'])
  return { priv: kp.privateKey, pub: new Uint8Array(await crypto.subtle.exportKey('raw', kp.publicKey)) }
}

async function wrapKey(priv: CryptoKey, theirPub: Uint8Array, recipientPub: Uint8Array, senderPub: Uint8Array, cid: string): Promise<CryptoKey> {
  const their = await crypto.subtle.importKey('raw', buf(theirPub), ECDH, false, [])
  const shared = await crypto.subtle.deriveBits({ name: 'ECDH', public: their }, priv, 256)
  const hk = await crypto.subtle.importKey('raw', shared, 'HKDF', false, ['deriveBits'])
  const bits = await crypto.subtle.deriveBits({ name: 'HKDF', hash: 'SHA-256', salt: enc.encode(`drack-chat-wrap-v1:${cid}`), info: buf(concat(recipientPub, senderPub)) }, hk, 256)
  return crypto.subtle.importKey('raw', bits, 'AES-GCM', false, ['encrypt', 'decrypt'])
}

export async function wrapChatCode(me: DeviceKeys, theirPub: Uint8Array, cid: string, code: string, iv: Uint8Array = crypto.getRandomValues(new Uint8Array(12))): Promise<string> {
  const norm = normalizeChatCode(code)
  if (!norm) throw new Error('Kode obrolan tidak valid')
  const key = await wrapKey(me.priv, theirPub, theirPub, me.pub, cid)
  const ct = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv: buf(iv), additionalData: enc.encode(cid) }, key, enc.encode(norm)))
  return 'w1.' + b64u(concat(iv, ct))
}

export async function unwrapChatCode(me: DeviceKeys, senderPub: Uint8Array, cid: string, envelope: string): Promise<string | null> {
  try {
    if (!envelope.startsWith('w1.')) return null
    const raw = unb64u(envelope.slice(3))
    const key = await wrapKey(me.priv, senderPub, me.pub, senderPub, cid)
    const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: buf(raw.slice(0, 12)), additionalData: enc.encode(cid) }, key, buf(raw.slice(12)))
    const norm = normalizeChatCode(new TextDecoder().decode(pt))
    return norm ? formatChatCode(norm) : null
  } catch { return null }
}

/** Kode keamanan pendek (sama di kedua perangkat bila kode obrolannya sama) untuk dibandingkan lewat tatap muka. */
export async function safetyCode(code: string): Promise<string> {
  const norm = normalizeChatCode(code)
  if (!norm) return ''
  const h = new Uint8Array(await crypto.subtle.digest('SHA-256', enc.encode(`safety-v1:${norm}`))).slice(0, 4)
  const hex = [...h].map((x) => x.toString(16).padStart(2, '0')).join('').toUpperCase()
  return `${hex.slice(0, 4)} ${hex.slice(4)}`
}

export type ExchangeDeps = {
  cid: string
  rows: ChatKeyRow[]
  deviceId: string
  me: DeviceKeys
  getCode: () => string | null
  saveCode: (code: string) => void
  publish: (pubB64: string) => Promise<void>
  /** Baca ulang baris sesudah menerbitkan kunci sendiri. */
  reload: () => Promise<ChatKeyRow[]>
  fulfill: (rowId: string, wrapped: string, byPub: string) => Promise<void>
  remove: (rowId: string) => Promise<void>
  /** Kode ini dibuat otomatis oleh perangkat ini (boleh diganti kode dari perangkat yang barisnya lebih awal bila terjadi fork). */
  isAuto: () => boolean
  setAuto: (v: boolean) => void
  /** Sudah pernah menghapus baris yang amplopnya rusak (sekali per sesi). */
  resetTried: Set<string>
}

/**
 * Satu putaran pertukaran. Perangkat tanpa kode menunggu amplop; bila barisnya paling awal di ruang dan belum ada amplop,
 * ia membuat kode baru. Perangkat dengan kode mengisi amplop untuk perangkat lain yang belum punya. Mengembalikan true bila kode berubah.
 */
export async function runKeyExchange(d: ExchangeDeps): Promise<boolean> {
  const myPub = b64u(d.me.pub)
  const clean = async (list: ChatKeyRow[]) => {
    // Abaikan baris sampah (kunci publik tidak sah) agar tidak bisa memblokir pembuatan kode
    const ok = await Promise.all(list.map(async (r) => r.deviceId === d.deviceId || (await decodePub(r.pub)) !== null))
    return list.filter((_, i) => ok[i])
  }
  // Peringkat: HP (id tanpa awalan "web-") selalu menang atas peramban; selebihnya baris paling awal
  const rank = (r: ChatKeyRow) => (r.deviceId.startsWith('web-') ? 1 : 0)
  const earlier = (a: ChatKeyRow, b: ChatKeyRow) => rank(a) !== rank(b) ? rank(a) < rank(b) : a.createdAt < b.createdAt || (a.createdAt === b.createdAt && a.id < b.id)
  let rows = await clean(d.rows)
  let mine = rows.find((r) => r.deviceId === d.deviceId)
  if (!mine) {
    await d.publish(myPub)
    rows = await clean(await d.reload())
    mine = rows.find((r) => r.deviceId === d.deviceId)
    if (!mine) return false
  }
  let code = d.getCode()
  let changed = false
  const env = mine.wrapped
  const sender = mine.wrappedByPub ? await decodePub(mine.wrappedByPub) : null
  if (!code) {
    let generated = false
    if (env) {
      code = sender ? await unwrapChatCode(d.me, sender, d.cid, env) : null
      if (!code && !d.resetTried.has(d.deviceId)) { d.resetTried.add(d.deviceId); await d.remove(mine.id); return false }
    } else {
      const first = [...rows].sort((a, b) => (earlier(a, b) ? -1 : 1))[0]
      if (first.id === mine.id && !rows.some((r) => r.wrapped)) { code = newChatCode(); generated = true }
    }
    if (code) { d.saveCode(code); d.setAuto(generated); changed = true }
  } else if (d.isAuto() && env && sender) {
    // Fork (dua perangkat membuat kode bersamaan): kode buatan sendiri diganti kode dari perangkat yang barisnya lebih awal
    const from = rows.find((r) => r.pub === mine!.wrappedByPub)
    const adopted = from && earlier(from, mine) ? await unwrapChatCode(d.me, sender, d.cid, env) : null
    if (adopted && adopted !== code) { d.saveCode(adopted); d.setAuto(false); code = adopted; changed = true }
  }
  if (code) for (const r of rows) {
    if (r.wrapped || r.deviceId === d.deviceId) continue
    const pub = await decodePub(r.pub)
    if (pub) await d.fulfill(r.id, await wrapChatCode(d.me, pub, d.cid, code), myPub)
  }
  return changed
}

// ---- penyimpanan perangkat: kunci privat tidak bisa diekspor (IndexedDB), id perangkat di localStorage
const openDb = () => new Promise<IDBDatabase>((res, rej) => {
  const r = indexedDB.open('drack-chat', 1)
  r.onupgradeneeded = () => r.result.createObjectStore('kv')
  r.onsuccess = () => res(r.result)
  r.onerror = () => rej(r.error)
})
const idb = async <T,>(mode: IDBTransactionMode, f: (s: IDBObjectStore) => IDBRequest<T>): Promise<T> => {
  const db = await openDb()
  return new Promise<T>((res, rej) => { const r = f(db.transaction('kv', mode).objectStore('kv')); r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error) })
}

let deviceKeysP: Promise<DeviceKeys> | null = null
export const deviceKeys = (): Promise<DeviceKeys> => (deviceKeysP ??= (async () => {
  const saved = await idb<DeviceKeys | undefined>('readonly', (s) => s.get('pair'))
  if (saved?.priv && saved.pub) return saved
  const k = await newDeviceKeys()
  await idb('readwrite', (s) => s.put(k, 'pair'))
  return k
})().catch((e) => { deviceKeysP = null; throw e }))

export const deviceId = (): string => {
  try {
    const k = 'drack_chat_device_v2'
    let id = localStorage.getItem(k)
    if (!id) { id = 'web-' + [...crypto.getRandomValues(new Uint8Array(16))].map((b) => b.toString(16).padStart(2, '0')).join(''); localStorage.setItem(k, id) }
    return id
  } catch { return memoryDeviceId }
}
// localStorage tidak tersedia: satu id per sesi (bukan id baru tiap panggilan, supaya tabel tidak dibanjiri baris)
const memoryDeviceId = 'web-' + [...crypto.getRandomValues(new Uint8Array(8))].map((b) => b.toString(16).padStart(2, '0')).join('')
