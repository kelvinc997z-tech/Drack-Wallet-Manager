// Pembatas laju sederhana per IP (jendela tetap, di memori isolate Worker). Upaya terbaik tanpa dependensi/penyimpanan:
// tiap isolate menghitung sendiri, jadi ini meredam penyalahgunaan ringan, bukan pengganti aturan WAF/Rate Limiting Cloudflare.
const buckets = new Map()
const MAX_KEYS = 5000

/** true bila permintaan boleh lanjut. Tanpa IP (mis. uji lokal) tidak dibatasi. */
export function allow(req, name, limit, windowMs = 60_000, now = Date.now()) {
  const ip = req.headers.get('CF-Connecting-IP')
  if (!ip) return true
  const key = `${name}|${ip}`
  const b = buckets.get(key)
  if (!b || now - b.start >= windowMs) {
    if (buckets.size >= MAX_KEYS) for (const [k, v] of buckets) if (now - v.start >= windowMs) buckets.delete(k)
    if (buckets.size >= MAX_KEYS) buckets.clear()
    buckets.set(key, { start: now, n: 1 })
    return true
  }
  b.n++
  return b.n <= limit
}

export const resetRateLimits = () => buckets.clear()

/** Samarkan pengenal di log: "DRK-1A2B3C4D" menjadi "DRK-******4D"; uid menjadi 6 karakter awal + "…". */
export const maskCode = (c) => (typeof c === 'string' && c.length > 6 ? `${c.slice(0, 4)}${'*'.repeat(c.length - 6)}${c.slice(-2)}` : '***')
export const maskUid = (u) => (typeof u === 'string' && u.length > 6 ? `${u.slice(0, 6)}…` : '***')

/**
 * Batas laju lintas isolate: dulu hitungan memori isolate ([allow]), lalu binding Rate Limiting Cloudflare (RATE_LIMITER di
 * wrangler.toml) bila tersedia. Binding gagal atau tidak ada (uji lokal) = hanya hitungan memori, tidak menolak permintaan.
 */
export async function allowEdge(req, env, name, limit, windowMs = 60_000) {
  if (!allow(req, name, limit, windowMs)) return false
  const rl = env?.RATE_LIMITER
  const ip = req.headers.get('CF-Connecting-IP')
  if (!rl || !ip) return true
  try { return (await rl.limit({ key: `${name}|${ip}` })).success !== false } catch { return true }
}
