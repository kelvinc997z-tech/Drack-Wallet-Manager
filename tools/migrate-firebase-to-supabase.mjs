#!/usr/bin/env node
// Migrasi data DRACK Wallet: Firebase (Auth + Firestore) → Supabase.
//
// Pakai:
//   1) firebase login                       (akun pemilik proyek Firebase)
//   2) firebase auth:export /tmp/fb-users.json --format=json --project gen-lang-client-0404618107
//   3) SUPABASE_SECRET_KEY=sb_secret_... node tools/migrate-firebase-to-supabase.mjs --users /tmp/fb-users.json [--dry-run]
//
// Yang dipindahkan per akun: profil, rekening, kategori, subkategori, kantong, transaksi, batas pengeluaran,
// utang/piutang + riwayat, pengingat, alamat publik DeFi, cadangan cloud, dan Ruang Pasangan.
// Akun Supabase dibuat dengan email yang sama (sudah terverifikasi) dan kata sandi acak: pengguna membuat
// kata sandi baru lewat "Lupa kata sandi?" (hash kata sandi Firebase tidak bisa dipindahkan).
// Aman diulang: akun yang sudah ada dipakai ulang, dokumen ditulis dengan upsert.

import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import crypto from 'node:crypto'

const args = process.argv.slice(2)
const flag = (n) => args.includes(n)
const opt = (n, d) => { const i = args.indexOf(n); return i >= 0 ? args[i + 1] : d }

const DRY = flag('--dry-run')
const PROJECT = opt('--project', 'gen-lang-client-0404618107')
const DB = opt('--database', 'ai-studio-android-finease-69036a8f-8edd-4c3e-97ca-8ebbddd8e537')
const USERS_FILE = opt('--users')
const SB_URL = (process.env.SUPABASE_URL || 'https://tpiuiwaxlihmhyfwvkcr.supabase.co').replace(/\/+$/, '')
const SB_KEY = process.env.SUPABASE_SECRET_KEY || ''

const USER_COLLS = ['accounts', 'categories', 'subcategories', 'pockets', 'transactions', 'spend_limits', 'debts', 'debt_entries', 'payment_reminders']
const COUPLE_COLLS = ['transactions', 'goals', 'groceries', 'cards']

if (!USERS_FILE) { console.error('Wajib: --users <hasil firebase auth:export>'); process.exit(1) }
if (!DRY && !SB_KEY) { console.error('Wajib: SUPABASE_SECRET_KEY (atau pakai --dry-run)'); process.exit(1) }

// ------------------------------------------------------------------ token Google dari firebase login
async function googleToken() {
  const cfg = JSON.parse(fs.readFileSync(path.join(os.homedir(), '.config/configstore/firebase-tools.json'), 'utf8'))
  const refresh = cfg.tokens?.refresh_token
  if (!refresh) throw new Error('Belum firebase login')
  // Klien OAuth publik firebase-tools (sama dengan yang dipakai CLI)
  const res = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'refresh_token', refresh_token: refresh,
      client_id: '563584335869-fgrhgmd47bqnekij5i8b5pr03ho849e6.apps.googleusercontent.com',
      client_secret: 'j9iVZfS8kkCEFUPaAeJV0sAi',
    }),
  })
  const j = await res.json()
  if (!j.access_token) throw new Error('Token Google gagal: ' + JSON.stringify(j))
  return j.access_token
}

// ------------------------------------------------------------------ Firestore REST
let GTOKEN = ''
const FS = `https://firestore.googleapis.com/v1/projects/${PROJECT}/databases/${DB}/documents`

async function fsGet(url) {
  for (let i = 0; i < 4; i++) {
    const r = await fetch(url, { headers: { Authorization: 'Bearer ' + GTOKEN } })
    if (r.status === 404) return null
    if (r.ok) return r.json()
    if (r.status === 429 || r.status >= 500) { await new Promise((s) => setTimeout(s, 1500 * (i + 1))); continue }
    throw new Error(`Firestore ${r.status}: ${(await r.text()).slice(0, 300)}`)
  }
  throw new Error('Firestore tidak merespons')
}

/** Semua dokumen dalam koleksi (path relatif, mis. "users/abc/transactions"). */
async function listDocs(rel) {
  const out = []
  let token = ''
  do {
    const j = await fsGet(`${FS}/${rel}?pageSize=300${token ? '&pageToken=' + encodeURIComponent(token) : ''}`)
    if (!j) break
    for (const d of j.documents ?? []) out.push({ id: d.name.split('/').pop(), data: decodeFields(d.fields ?? {}) })
    token = j.nextPageToken ?? ''
  } while (token)
  return out
}

async function getDoc(rel) {
  const d = await fsGet(`${FS}/${rel}`)
  return d ? decodeFields(d.fields ?? {}) : null
}

function decodeValue(v) {
  if ('nullValue' in v) return null
  if ('booleanValue' in v) return v.booleanValue
  if ('integerValue' in v) return Number(v.integerValue)
  if ('doubleValue' in v) return v.doubleValue
  if ('stringValue' in v) return v.stringValue
  if ('timestampValue' in v) return Date.parse(v.timestampValue) // milidetik, seperti field "date" lain
  if ('mapValue' in v) return decodeFields(v.mapValue.fields ?? {})
  if ('arrayValue' in v) return (v.arrayValue.values ?? []).map(decodeValue)
  if ('referenceValue' in v) return v.referenceValue
  return null
}
const decodeFields = (f) => Object.fromEntries(Object.entries(f).map(([k, v]) => [k, decodeValue(v)]))

// ------------------------------------------------------------------ Supabase REST
// SUPABASE_SECRET_KEY=proxy : kunci asli disisipkan proxy jaringan ke header apikey (nilai tidak pernah terlihat di sini)
const PROXIED = SB_KEY === 'proxy'
const sbHeaders = PROXIED
  ? { apikey: 'sb_secret_placeholder', 'Content-Type': 'application/json' }
  : { apikey: SB_KEY, Authorization: 'Bearer ' + SB_KEY, 'Content-Type': 'application/json' }

async function sb(method, p, body, extra = {}) {
  if (DRY) return null
  const r = await fetch(SB_URL + p, { method, headers: { ...sbHeaders, ...extra }, body: body === undefined ? undefined : JSON.stringify(body) })
  const text = await r.text()
  if (!r.ok) { const e = new Error(`${method} ${p} → ${r.status}: ${text.slice(0, 300)}`); e.status = r.status; throw e }
  return text ? JSON.parse(text) : null
}

const upsert = (table, rows, onConflict) =>
  sb('POST', `/rest/v1/${table}?on_conflict=${onConflict}`, rows, { Prefer: 'resolution=merge-duplicates,return=minimal' })

/** Upsert per 300 baris; bila satu baris ditolak validasi, kirim satu per satu dan laporkan yang dilewati. */
async function upsertSafe(table, rows, onConflict, report) {
  for (let i = 0; i < rows.length; i += 300) {
    const chunk = rows.slice(i, i + 300)
    try { await upsert(table, chunk, onConflict) } catch (e) {
      if (e.status !== 400 && e.status !== 409) throw e
      for (const r of chunk) {
        try { await upsert(table, [r], onConflict) } catch (x) { report.skipped.push({ table, row: r.doc_id ?? r.id, error: x.message.slice(0, 200) }) }
      }
    }
  }
}

let existingUsers = null
async function findSupabaseUser(email) {
  if (DRY) return null
  if (!existingUsers) {
    existingUsers = new Map()
    for (let page = 1; ; page++) {
      const j = await sb('GET', `/auth/v1/admin/users?page=${page}&per_page=1000`)
      const list = j?.users ?? []
      list.forEach((u) => u.email && existingUsers.set(u.email.toLowerCase(), u.id))
      if (list.length < 1000) break
    }
  }
  return existingUsers.get(email.toLowerCase()) ?? null
}

async function ensureSupabaseUser(u) {
  const found = await findSupabaseUser(u.email)
  if (found) return found
  if (DRY) return 'dry-' + u.localId
  const created = await sb('POST', '/auth/v1/admin/users', {
    email: u.email,
    email_confirm: true,
    password: crypto.randomBytes(24).toString('base64url') + 'A1', // diganti pengguna lewat "Lupa kata sandi?"
    user_metadata: u.displayName ? { display_name: String(u.displayName).slice(0, 60), migrated_from: 'firebase' } : { migrated_from: 'firebase' },
  })
  existingUsers.set(u.email.toLowerCase(), created.id)
  return created.id
}

// ------------------------------------------------------------------ main
const report = { users: 0, skippedUsers: [], docs: {}, backups: 0, couples: 0, skipped: [] }

async function main() {
  GTOKEN = await googleToken()
  const fbUsers = JSON.parse(fs.readFileSync(USERS_FILE, 'utf8')).users ?? []
  const uidMap = new Map() // uid Firebase → uuid Supabase

  for (const u of fbUsers) {
    if (!u.email) { report.skippedUsers.push({ uid: u.localId, reason: 'tanpa email' }); continue }
    const id = await ensureSupabaseUser(u)
    uidMap.set(u.localId, id)
    report.users++
  }
  console.log(`Akun: ${report.users} (dilewati ${report.skippedUsers.length})`)

  for (const [fbUid, sbUid] of uidMap) {
    const prof = (await getDoc(`users/${fbUid}`)) ?? {}
    const userRows = []
    for (const coll of USER_COLLS) {
      const docs = await listDocs(`users/${fbUid}/${coll}`)
      report.docs[coll] = (report.docs[coll] ?? 0) + docs.length
      for (const d of docs) userRows.push({ user_id: sbUid, coll, doc_id: d.id, data: d.data })
    }
    const wallet = await getDoc(`users/${fbUid}/wallet/public`)
    if (wallet) {
      const w = Object.fromEntries(['evm', 'sol', 'kaspa'].filter((k) => typeof wallet[k] === 'string').map((k) => [k, wallet[k]]))
      if (typeof wallet.updatedAt === 'number') w.updatedAt = wallet.updatedAt
      userRows.push({ user_id: sbUid, coll: 'wallet', doc_id: 'public', data: w })
    }
    await upsert('profiles', [{
      user_id: sbUid,
      name: prof.name ?? null, email: prof.email ?? null, role: prof.role ?? null,
      wallet_name: prof.walletName ?? null,
      // couple_id diisi setelah ruang pasangan dipindahkan
    }], 'user_id')
    await upsertSafe('user_docs', userRows, 'user_id,coll,doc_id', report)

    for (const b of await listDocs(`users/${fbUid}/backups`)) {
      const parts = (await listDocs(`users/${fbUid}/backups/${b.id}/parts`)).sort((x, y) => Number(x.id) - Number(y.id))
      if (!parts.length) continue
      await upsert('backups', [{
        user_id: sbUid, id: b.id, created_at: new Date(b.data.createdAt || Date.now()).toISOString(),
        device: String(b.data.device ?? '').slice(0, 80), schema: b.data.schema ?? 2, format: 'gzip-base64',
        size_bytes: b.data.sizeBytes ?? 0, parts: parts.length, accounts: b.data.accounts ?? 0, pockets: b.data.pockets ?? 0,
        categories: b.data.categories ?? 0, transactions: b.data.transactions ?? 0, sha256: String(b.data.sha256 ?? '').slice(0, 64),
      }], 'user_id,id')
      await upsert('backup_parts', parts.map((p, i) => ({ user_id: sbUid, backup_id: b.id, idx: i, data: p.data.data })), 'user_id,backup_id,idx')
      report.backups++
    }
    console.log(`  ${prof.email ?? fbUid}: ${userRows.length} dokumen`)
  }

  // Ruang Pasangan (hanya yang pembuatnya ikut dipindahkan)
  for (const c of await listDocs('couples')) {
    const p1 = uidMap.get(c.data.partner1Uid)
    if (!p1) continue
    const p2 = c.data.partner2Uid ? uidMap.get(c.data.partner2Uid) ?? null : null
    const code = /^DW-[A-HJ-NP-Z2-9]{8}$/.test(c.data.inviteCode ?? '') ? c.data.inviteCode
      : 'DW-' + Array.from(crypto.randomBytes(8), (b) => 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'[b % 32]).join('')
    const data = { ...c.data }
    for (const k of ['id', 'partner1Uid', 'partner2Uid', 'memberUids', 'inviteCode', 'createdAt', 'updatedAt']) delete data[k]
    if (p2) data.partner2Uid = p2
    await upsert('couples', [{ id: c.id, invite_code: code, partner1_uid: p1, partner2_uid: p2, data }], 'id')
    const rows = []
    for (const coll of COUPLE_COLLS) for (const d of await listDocs(`couples/${c.id}/${coll}`)) rows.push({ couple_id: c.id, coll, doc_id: d.id, data: d.data })
    await upsertSafe('couple_docs', rows, 'couple_id,coll,doc_id', report)
    for (const uid of [p1, p2].filter(Boolean)) await upsert('profiles', [{ user_id: uid, couple_id: c.id }], 'user_id')
    report.couples++
  }

  console.log('\nRingkasan:', JSON.stringify({ ...report, skipped: report.skipped.length }, null, 2))
  if (report.skipped.length) {
    fs.writeFileSync('migrasi-dilewati.json', JSON.stringify(report.skipped, null, 2))
    console.log('Dokumen yang ditolak validasi disimpan di migrasi-dilewati.json')
  }
  if (DRY) console.log('\n(--dry-run: tidak ada yang ditulis ke Supabase)')
}

main().catch((e) => { console.error(e); process.exit(1) })
