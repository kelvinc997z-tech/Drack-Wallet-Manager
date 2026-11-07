// Klien Google/Firebase minimal untuk Workers (WebCrypto + fetch, tanpa SDK):
// verifikasi ID token Firebase, token akses service account, Firestore REST, dan Identity Toolkit (Auth admin).

const enc = new TextEncoder()
const b64urlToBytes = (s) => Uint8Array.from(atob(s.replace(/-/g, '+').replace(/_/g, '/') + '==='.slice((s.length + 3) % 4)), (c) => c.charCodeAt(0))
const bytesToB64url = (b) => btoa(String.fromCharCode(...new Uint8Array(b))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
const jsonB64url = (o) => bytesToB64url(enc.encode(JSON.stringify(o)))

export class HttpError extends Error {
  constructor(status, code, message, extra = {}) { super(message); this.status = status; this.code = code; this.extra = extra }
}

// ---------------------------------------------------------------- verifikasi ID token Firebase
const JWKS_URL = 'https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com'
let jwksCache = { keys: null, exp: 0 }

async function signingKey(kid, fetchImpl) {
  if (!jwksCache.keys || Date.now() > jwksCache.exp) {
    const res = await fetchImpl(JWKS_URL)
    if (!res.ok) throw new HttpError(503, 'unavailable', 'Kunci verifikasi Google tidak dapat diambil.')
    const maxAge = Number(/max-age=(\d+)/.exec(res.headers.get('cache-control') || '')?.[1] || 3600)
    jwksCache = { keys: (await res.json()).keys, exp: Date.now() + Math.min(maxAge, 21600) * 1000 }
  }
  const jwk = jwksCache.keys.find((k) => k.kid === kid)
  if (!jwk) throw new HttpError(401, 'unauthenticated', 'Sesi tidak valid. Silakan masuk lagi.')
  return crypto.subtle.importKey('jwk', { kty: jwk.kty, n: jwk.n, e: jwk.e, alg: 'RS256', ext: true }, { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['verify'])
}

/** Memverifikasi ID token Firebase Auth (tanda tangan RS256 + klaim). Mengembalikan payload. */
export async function verifyIdToken(token, projectId, fetchImpl = fetch, nowMs = Date.now()) {
  const bad = () => new HttpError(401, 'unauthenticated', 'Sesi tidak valid. Silakan masuk lagi.')
  const parts = String(token || '').split('.')
  if (parts.length !== 3) throw bad()
  let header, payload
  try { header = JSON.parse(new TextDecoder().decode(b64urlToBytes(parts[0]))); payload = JSON.parse(new TextDecoder().decode(b64urlToBytes(parts[1]))) } catch { throw bad() }
  if (header.alg !== 'RS256' || !header.kid) throw bad()
  const key = await signingKey(header.kid, fetchImpl)
  const ok = await crypto.subtle.verify('RSASSA-PKCS1-v1_5', key, b64urlToBytes(parts[2]), enc.encode(`${parts[0]}.${parts[1]}`))
  const now = Math.floor(nowMs / 1000)
  if (!ok || payload.aud !== projectId || payload.iss !== `https://securetoken.google.com/${projectId}`
    || typeof payload.sub !== 'string' || !payload.sub || payload.sub.length > 128
    || !(payload.exp > now) || !(payload.iat <= now + 300) || !(payload.auth_time <= now + 300)) throw bad()
  return payload
}

// ---------------------------------------------------------------- token akses service account
let tokenCache = { token: null, exp: 0, email: null }

function pemToDer(pem) {
  const body = pem.replace(/-----[^-]+-----/g, '').replace(/\s+/g, '')
  return Uint8Array.from(atob(body), (c) => c.charCodeAt(0))
}

export async function accessToken(sa, fetchImpl = fetch) {
  if (tokenCache.token && tokenCache.email === sa.client_email && Date.now() < tokenCache.exp) return tokenCache.token
  const now = Math.floor(Date.now() / 1000)
  const unsigned = `${jsonB64url({ alg: 'RS256', typ: 'JWT', kid: sa.private_key_id })}.${jsonB64url({
    iss: sa.client_email, sub: sa.client_email, aud: sa.token_uri || 'https://oauth2.googleapis.com/token',
    scope: 'https://www.googleapis.com/auth/cloud-platform', iat: now, exp: now + 3600,
  })}`
  const key = await crypto.subtle.importKey('pkcs8', pemToDer(sa.private_key), { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['sign'])
  const sig = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', key, enc.encode(unsigned))
  const res = await fetchImpl(sa.token_uri || 'https://oauth2.googleapis.com/token', {
    method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer', assertion: `${unsigned}.${bytesToB64url(sig)}` }),
  })
  if (!res.ok) throw new HttpError(500, 'internal', 'Kredensial server tidak valid.', { detail: (await res.text()).slice(0, 300) })
  const j = await res.json()
  tokenCache = { token: j.access_token, exp: Date.now() + (j.expires_in - 120) * 1000, email: sa.client_email }
  return j.access_token
}

// ---------------------------------------------------------------- Firestore REST (database bernama)
const toValue = (v) => typeof v === 'string' ? { stringValue: v }
  : typeof v === 'boolean' ? { booleanValue: v }
    : Number.isInteger(v) ? { integerValue: String(v) }
      : typeof v === 'number' ? { doubleValue: v }
        : v == null ? { nullValue: null } : { stringValue: String(v) }
const fromValue = (v) => 'stringValue' in v ? v.stringValue : 'integerValue' in v ? Number(v.integerValue) : 'booleanValue' in v ? v.booleanValue
  : 'doubleValue' in v ? v.doubleValue : 'timestampValue' in v ? Date.parse(v.timestampValue) : null
const toFields = (o) => Object.fromEntries(Object.entries(o).map(([k, v]) => [k, toValue(v)]))
const fromFields = (f = {}) => Object.fromEntries(Object.entries(f).map(([k, v]) => [k, fromValue(v)]))

export function firestore(env, token, fetchImpl = fetch) {
  const base = `https://firestore.googleapis.com/v1/projects/${env.FIREBASE_PROJECT_ID}/databases/${encodeURIComponent(env.FIRESTORE_DATABASE_ID)}/documents`
  const headers = { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' }
  return {
    async get(path) {
      const res = await fetchImpl(`${base}/${path}`, { headers })
      if (res.status === 404) return null
      if (!res.ok) throw new HttpError(503, 'unavailable', 'Database tidak dapat diakses.', { detail: (await res.text()).slice(0, 300) })
      const j = await res.json()
      return { data: fromFields(j.fields), updateTime: j.updateTime }
    },
    /** Menulis dokumen. precondition: { exists: false } atau { updateTime }. mask: hanya field tertentu (merge). */
    async set(path, data, { precondition, mask } = {}) {
      const q = new URLSearchParams()
      if (precondition?.exists === false) q.set('currentDocument.exists', 'false')
      if (precondition?.updateTime) q.set('currentDocument.updateTime', precondition.updateTime)
      for (const f of mask ?? []) q.append('updateMask.fieldPaths', f)
      const res = await fetchImpl(`${base}/${path}?${q}`, { method: 'PATCH', headers, body: JSON.stringify({ fields: toFields(data) }) })
      if (res.status === 409 || res.status === 412 || (res.status === 400 && /precondition|exists/i.test(await res.clone().text())))
        throw new HttpError(409, 'aborted', 'Permintaan bersamaan. Coba lagi.')
      if (!res.ok) throw new HttpError(503, 'unavailable', 'Database tidak dapat diakses.', { detail: (await res.text()).slice(0, 300) })
    },
  }
}

// ---------------------------------------------------------------- Identity Toolkit (Firebase Auth admin)
export function authAdmin(env, token, fetchImpl = fetch) {
  const base = `https://identitytoolkit.googleapis.com/v1/projects/${env.FIREBASE_PROJECT_ID}`
  const call = async (op, body) => {
    const res = await fetchImpl(`${base}/${op}`, { method: 'POST', headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' }, body: JSON.stringify(body) })
    if (!res.ok) throw new HttpError(503, 'unavailable', 'Layanan akun tidak dapat diakses.', { detail: (await res.text()).slice(0, 300) })
    return res.json()
  }
  return {
    async getUser(uid) { const j = await call('accounts:lookup', { localId: [uid] }); return j.users?.[0] ?? null },
    async markEmailVerified(uid) { await call('accounts:update', { localId: uid, emailVerified: true }) },
  }
}
