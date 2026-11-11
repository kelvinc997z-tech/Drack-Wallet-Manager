import { collection, doc, onSnapshot, writeBatch, type Firestore } from 'firebase/firestore'
import type { CollectionName, WalletData } from '../types'
import { DEFAULT_WALLET_NAME } from '../types'
import { parseAccount, parseCategory, parseDebt, parseDebtEntry, parseLimit, parsePocket, parseSubcategory, parseTx } from './parse'
import { demoData } from './demo'

export type SyncState =
  | { kind: 'connecting' }
  | { kind: 'synced'; at: number }
  | { kind: 'saving' }
  | { kind: 'offline' }
  | { kind: 'error'; message: string }
  | { kind: 'demo' }

export type Op =
  | { kind: 'set'; col: CollectionName; id: string | number; data: Record<string, unknown> }
  | { kind: 'del'; col: CollectionName; id: string | number }
  | { kind: 'profile'; data: Record<string, unknown> }

export interface Backend {
  subscribe(onData: (patch: Partial<WalletData>) => void, onStatus: (s: SyncState) => void, onReady: () => void): () => void
  /** Menulis perubahan. Tidak perlu ditunggu: Firestore menampilkan perubahan lokal seketika lalu mengunggahnya. */
  write(ops: Op[]): Promise<void>
}

const COLLECTIONS: CollectionName[] = ['accounts', 'categories', 'subcategories', 'pockets', 'transactions', 'spend_limits', 'debts', 'debt_entries']

/**
 * Koleksi baru yang mungkin belum diizinkan oleh firestore.rules lama di server.
 * Bila ditolak, fitur terkait kosong saja — sinkronisasi data lain tetap berjalan normal.
 */
const OPTIONAL: ReadonlySet<CollectionName> = new Set(['debts', 'debt_entries'])

const KEY_OF: Record<CollectionName, keyof WalletData> = {
  accounts: 'accounts', categories: 'categories', subcategories: 'subcategories', pockets: 'pockets', transactions: 'txs', spend_limits: 'limits', debts: 'debts', debt_entries: 'debtEntries',
}

const PARSER: Record<CollectionName, (id: string, d: Record<string, unknown>) => unknown> = {
  accounts: parseAccount, categories: parseCategory, subcategories: parseSubcategory, pockets: parsePocket, transactions: parseTx, spend_limits: parseLimit, debts: parseDebt, debt_entries: parseDebtEntry,
}

export const friendlyFirestoreError = (e: unknown) => {
  const code = (e as { code?: string })?.code ?? ''
  if (code.includes('permission-denied'))
    return 'Akses Firestore ditolak. Deploy ulang firestore.rules terbaru di Firebase Console.'
  if (code.includes('unavailable')) return 'Server tidak terjangkau. Perubahan disimpan dan dikirim saat online.'
  return 'Sinkronisasi gagal: ' + ((e as Error)?.message ?? String(e))
}

/** Data akun di Firestore: users/{uid}/… — jalur & field sama dengan CloudSync.kt di Android. */
export function firestoreBackend(db: Firestore, uid: string): Backend {
  const root = doc(db, 'users', uid)
  return {
    subscribe(onData, onStatus, onReady) {
      onStatus({ kind: 'connecting' })
      const pending = new Set<string>()
      const cached = new Set<string>()
      const loaded = new Set<string>()
      let failed = false
      const report = () => {
        if (failed) return
        if (!navigator.onLine) onStatus({ kind: 'offline' })
        else if (pending.size) onStatus({ kind: 'saving' })
        else if (loaded.size < COLLECTIONS.length + 1 || cached.size) onStatus({ kind: 'connecting' })
        else onStatus({ kind: 'synced', at: Date.now() })
      }
      const markLoaded = (name: string) => {
        const first = !loaded.has(name)
        loaded.add(name)
        if (first && loaded.size === COLLECTIONS.length + 1) onReady()
      }
      const onErr = (name: string) => (e: unknown) => {
        console.error('Sinkronisasi ' + name + ' gagal', e)
        failed = true
        onStatus({ kind: 'error', message: friendlyFirestoreError(e) })
        markLoaded(name)
      }
      const unsubs = COLLECTIONS.map((name) =>
        onSnapshot(
          collection(root, name),
          { includeMetadataChanges: true },
          (snap) => {
            const list: unknown[] = []
            snap.forEach((d) => {
              const v = PARSER[name](d.id, d.data())
              if (v) list.push(v)
            })
            onData({ [KEY_OF[name]]: list } as Partial<WalletData>)
            if (snap.metadata.hasPendingWrites) pending.add(name)
            else pending.delete(name)
            if (snap.metadata.fromCache) cached.add(name)
            else cached.delete(name)
            markLoaded(name)
            report()
          },
          (e) => {
            if (OPTIONAL.has(name) && String((e as { code?: string })?.code ?? '').includes('permission-denied')) {
              console.warn('Koleksi ' + name + ' belum diizinkan aturan Firestore; fitur ini dilewati.', e)
              onData({ [KEY_OF[name]]: [] } as Partial<WalletData>)
              markLoaded(name)
              report()
              return
            }
            onErr(name)(e)
          },
        ),
      )
      unsubs.push(
        onSnapshot(
          root,
          { includeMetadataChanges: true },
          (snap) => {
            const name = snap.get('walletName')
            onData({ walletName: typeof name === 'string' && name.trim() ? name : DEFAULT_WALLET_NAME })
            if (snap.metadata.hasPendingWrites) pending.add('profile')
            else pending.delete('profile')
            if (snap.metadata.fromCache) cached.add('profile')
            else cached.delete('profile')
            markLoaded('profile')
            report()
          },
          onErr('profile'),
        ),
      )
      const onNet = () => report()
      window.addEventListener('online', onNet)
      window.addEventListener('offline', onNet)
      return () => {
        unsubs.forEach((u) => u())
        window.removeEventListener('online', onNet)
        window.removeEventListener('offline', onNet)
      }
    },
    async write(ops) {
      for (let i = 0; i < ops.length; i += 450) {
        const batch = writeBatch(db)
        for (const op of ops.slice(i, i + 450)) {
          if (op.kind === 'set') batch.set(doc(root, op.col, String(op.id)), op.data)
          else if (op.kind === 'del') batch.delete(doc(root, op.col, String(op.id)))
          else batch.set(root, op.data, { merge: true })
        }
        await batch.commit()
      }
    },
  }
}

/** Mode demo (tanpa konfigurasi Firebase): data contoh di localStorage peramban ini saja. */
export function demoBackend(): Backend {
  const KEY = 'drack_demo_data_v1'
  let data: WalletData
  try {
    data = JSON.parse(localStorage.getItem(KEY) ?? '') as WalletData
    if (!Array.isArray(data.txs)) throw new Error('rusak')
    // Data demo lama (sebelum fitur baru) dilengkapi agar tampilan tidak rusak
    const fresh = demoData()
    if (!Array.isArray(data.debts)) data.debts = fresh.debts
    if (!Array.isArray(data.debtEntries)) data.debtEntries = []
    if (!Array.isArray(data.subcategories) || !data.subcategories.length) data.subcategories = fresh.subcategories
    data.subcategories = data.subcategories.map((x) => ({ ...x, icon: typeof x.icon === 'string' ? x.icon : '' }))
  } catch {
    data = demoData()
  }
  const listeners = new Set<(d: WalletData) => void>()
  const save = () => {
    try { localStorage.setItem(KEY, JSON.stringify(data)) } catch { /* penyimpanan penuh: abaikan */ }
    listeners.forEach((l) => l(data))
  }
  return {
    subscribe(onData, onStatus, onReady) {
      const l = (d: WalletData) => onData({ ...d })
      listeners.add(l)
      onStatus({ kind: 'demo' })
      setTimeout(() => { l(data); onReady() }, 250)
      return () => { listeners.delete(l) }
    },
    async write(ops) {
      const next: WalletData = { ...data }
      for (const op of ops) {
        if (op.kind === 'profile') {
          if (typeof op.data.walletName === 'string') next.walletName = op.data.walletName
          continue
        }
        const key = KEY_OF[op.col]
        const list = [...((next[key] as { id: string | number }[] | undefined) ?? [])]
        const idx = list.findIndex((x) => String(x.id) === String(op.id))
        if (op.kind === 'del') {
          if (idx >= 0) list.splice(idx, 1)
        } else {
          const v = PARSER[op.col](String(op.id), op.data) as { id: string | number }
          if (idx >= 0) list[idx] = v
          else list.push(v)
        }
        ;(next as unknown as Record<string, unknown>)[key] = list
      }
      data = next
      save()
    },
  }
}
