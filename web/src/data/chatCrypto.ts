/**
 * Enkripsi ujung-ke-ujung obrolan pasangan (format sama dengan app/.../security/ChatCrypto.kt).
 * Server hanya menyimpan "e1.<idKunci>.<data>". Kunci AES-256-GCM berasal dari kode obrolan 20 karakter
 * yang tidak pernah dikirim ke server: PBKDF2-HMAC-SHA256(kode, "drack-chat-v1:<coupleId>", 120.000 iterasi).
 * AAD = coupleId. Nama pengirim dan waktu tetap terlihat server; isi pesan, stiker, dan catatan tidak.
 */
export type ChatKey = { key: CryptoKey; bytes: Uint8Array; id: string }
export type ChatPayload = { kind: 'text' | 'sticker' | 'log'; value: string }
export type Opened = { type: 'ok'; payload: ChatPayload } | { type: 'locked'; keyId: string | null } | { type: 'plain'; body: string }

const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
const CODE_LEN = 20
const ITERATIONS = 120_000
const enc = new TextEncoder()

const b64u = (b: Uint8Array) => btoa(String.fromCharCode(...b)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
const unb64u = (s: string) => Uint8Array.from(atob(s.replace(/-/g, '+').replace(/_/g, '/')), (c) => c.charCodeAt(0))
const hex = (b: Uint8Array) => [...b].map((x) => x.toString(16).padStart(2, '0')).join('')

export const newChatCode = (): string => {
  const out: string[] = []
  while (out.length < CODE_LEN) { const b = crypto.getRandomValues(new Uint8Array(1))[0]; if (b < 224) out.push(ALPHABET[b % 32]) } // 224 = 7 x 32: tanpa bias
  return out.join('').replace(/(.{4})(?=.)/g, '$1-')
}
/** Huruf besar tanpa pemisah; null bila bukan kode yang sah. */
export const normalizeChatCode = (input: string): string | null => {
  const s = [...input.toUpperCase()].filter((c) => ALPHABET.includes(c)).join('')
  return s.length === CODE_LEN ? s : null
}
export const formatChatCode = (norm: string) => norm.replace(/(.{4})(?=.)/g, '$1-')

export async function deriveChatKey(code: string, coupleId: string): Promise<ChatKey> {
  const norm = normalizeChatCode(code)
  if (!norm) throw new Error('Kode obrolan tidak valid')
  const base = await crypto.subtle.importKey('raw', enc.encode(norm), 'PBKDF2', false, ['deriveBits'])
  const bytes = new Uint8Array(await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: enc.encode(`drack-chat-v1:${coupleId}`), iterations: ITERATIONS }, base, 256))
  const idFull = new Uint8Array(await crypto.subtle.digest('SHA-256', new Uint8Array([...enc.encode('keyid'), ...bytes])))
  return { key: await crypto.subtle.importKey('raw', bytes, 'AES-GCM', false, ['encrypt', 'decrypt']), bytes, id: hex(idFull.slice(0, 4)) }
}

export async function sealChat(k: ChatKey, coupleId: string, p: ChatPayload, iv: Uint8Array<ArrayBuffer> = crypto.getRandomValues(new Uint8Array(12))): Promise<string> {
  const ct = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv, additionalData: enc.encode(coupleId), tagLength: 128 }, k.key, enc.encode(JSON.stringify({ t: p.kind, v: p.value }))))
  return `e1.${k.id}.${b64u(new Uint8Array([...iv, ...ct]))}`
}

export const isEncryptedBody = (body: string) => body.startsWith('e1.')

export async function openChat(k: ChatKey | null, coupleId: string, body: string): Promise<Opened> {
  if (!isEncryptedBody(body)) return { type: 'plain', body }
  const parts = body.split('.')
  if (parts.length !== 3) return { type: 'locked', keyId: null }
  if (!k || parts[1] !== k.id) return { type: 'locked', keyId: parts[1] }
  try {
    const raw = unb64u(parts[2])
    const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: raw.slice(0, 12), additionalData: enc.encode(coupleId), tagLength: 128 }, k.key, raw.slice(12))
    const o = JSON.parse(new TextDecoder().decode(pt)) as { t: string; v: string }
    return { type: 'ok', payload: { kind: o.t as ChatPayload['kind'], value: o.v } }
  } catch { return { type: 'locked', keyId: parts[1] } }
}
