import { deriveChatKey, formatChatCode, normalizeChatCode, sealChat, type ChatKey, type ChatPayload } from './chatCrypto'

/** Kode obrolan per ruang disimpan di peramban ini saja (localStorage); tidak pernah dikirim ke server. */
const storeKey = (cid: string) => 'drack_chat_code_' + cid
export const getChatCode = (cid: string): string | null => { try { return localStorage.getItem(storeKey(cid)) } catch { return null } }
/** False bila bentuk kode salah. */
export const saveChatCode = (cid: string, input: string): boolean => {
  const norm = normalizeChatCode(input)
  if (!norm) return false
  localStorage.setItem(storeKey(cid), formatChatCode(norm))
  return true
}

const cache = new Map<string, Promise<ChatKey>>()
export const chatKeyFor = async (cid: string): Promise<ChatKey | null> => {
  const code = getChatCode(cid)
  if (!code) return null
  const k = cid + '|' + code
  let p = cache.get(k)
  if (!p) { p = deriveChatKey(code, cid); cache.set(k, p) }
  return p
}

/** Isi pesan terenkripsi siap kirim; null bila belum ada kode obrolan. */
export const sealFor = async (cid: string, kind: ChatPayload['kind'], value: string): Promise<string | null> => {
  const k = await chatKeyFor(cid)
  return k ? sealChat(k, cid, { kind, value }) : null
}
