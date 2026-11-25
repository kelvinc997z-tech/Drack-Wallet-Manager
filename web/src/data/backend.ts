import type { RealtimeChannel, SupabaseClient } from '@supabase/supabase-js'
import type { CollectionName, WalletData } from '../types'
import { DEFAULT_WALLET_NAME } from '../types'
import { parseAccount, parseCategory, parseContact, parseDebt, parseDebtEntry, parseLimit, parseHolding, parsePlan, parsePocket, parseReminder, parseSubcategory, parseTx } from './parse'
import { demoData } from './demo'
import { tr } from '../i18n'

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
  /** Menulis perubahan. Tampilan diperbarui seketika (optimistis), lalu dikirim ke server. */
  write(ops: Op[]): Promise<void>
}

const COLLECTIONS: CollectionName[] = ['accounts', 'categories', 'subcategories', 'pockets', 'transactions', 'spend_limits', 'debts', 'debt_entries', 'contacts', 'payment_reminders', 'plans', 'holdings']

const KEY_OF: Record<CollectionName, keyof WalletData> = {
  accounts: 'accounts', categories: 'categories', subcategories: 'subcategories', pockets: 'pockets', transactions: 'txs', spend_limits: 'limits', debts: 'debts', debt_entries: 'debtEntries', contacts: 'contacts', payment_reminders: 'reminders', plans: 'plans', holdings: 'holdings',
}

const PARSER: Record<CollectionName, (id: string, d: Record<string, unknown>) => unknown> = {
  accounts: parseAccount, categories: parseCategory, subcategories: parseSubcategory, pockets: parsePocket, transactions: parseTx, spend_limits: parseLimit, debts: parseDebt, debt_entries: parseDebtEntry, contacts: parseContact, payment_reminders: parseReminder, plans: parsePlan, holdings: parseHolding,
}

/** Pesan galat sinkronisasi yang bisa dibaca pengguna. */
export const friendlySyncError = (e: unknown) => {
  const msg = String((e as { message?: string })?.message ?? e)
  const code = String((e as { code?: string })?.code ?? '')
  if (!navigator.onLine || /fetch|network/i.test(msg)) return tr('Server tidak terjangkau. Periksa koneksi lalu coba lagi.')
  if (code === '42501' || /row-level security|permission/i.test(msg)) return tr('Akses database ditolak. Masuk ulang lalu coba lagi.')
  if (code === '23514' || /check constraint/i.test(msg)) return tr('Data ditolak server karena tidak valid.')
  return tr('Sinkronisasi gagal: {m}', { m: msg })
}

type Row = { coll: string; doc_id: string; data: Record<string, unknown> }

/** Data akun di Supabase: tabel user_docs (koleksi + id dokumen + JSON) — field sama dengan CloudSync.kt di Android. */
export function supabaseBackend(sb: SupabaseClient, uid: string): Backend {
  const docs = new Map<CollectionName, Map<string, Record<string, unknown>>>(COLLECTIONS.map((c) => [c, new Map()]))
  let emit: ((c: CollectionName) => void) | null = null
  let status: ((s: SyncState) => void) | null = null
  let saving = 0
  let reload: (() => void) | null = null
  const apply = (op: Op) => {
    if (op.kind === 'profile') return
    const m = docs.get(op.col)
    if (!m) return
    if (op.kind === 'del') m.delete(String(op.id)); else m.set(String(op.id), op.data)
  }
  return {
    subscribe(onData, onStatus, onReady) {
      status = onStatus
      onStatus({ kind: 'connecting' })
      let ready = false, closed = false
      const emitColl = (c: CollectionName) => {
        const list: unknown[] = []
        docs.get(c)!.forEach((d, id) => { const v = PARSER[c](id, d); if (v) list.push(v) })
        onData({ [KEY_OF[c]]: list } as Partial<WalletData>)
      }
      emit = emitColl
      const report = () => {
        if (closed) return
        if (!navigator.onLine) onStatus({ kind: 'offline' })
        else if (saving) onStatus({ kind: 'saving' })
        else if (ready) onStatus({ kind: 'synced', at: Date.now() })
      }
      const loadAll = async () => {
        try {
          for (const m of docs.values()) m.clear()
          for (let from = 0; ; from += 1000) {
            const { data, error } = await sb.from('user_docs').select('coll,doc_id,data').eq('user_id', uid).in('coll', COLLECTIONS).range(from, from + 999)
            if (error) throw error
            for (const r of (data ?? []) as Row[]) docs.get(r.coll as CollectionName)?.set(r.doc_id, r.data)
            if (!data || data.length < 1000) break
          }
          const { data: prof, error: pe } = await sb.from('profiles').select('wallet_name').eq('user_id', uid).maybeSingle()
          if (pe) throw pe
          if (closed) return
          COLLECTIONS.forEach(emitColl)
          const n = (prof as { wallet_name?: string } | null)?.wallet_name
          onData({ walletName: n && n.trim() ? n : DEFAULT_WALLET_NAME })
          if (!ready) { ready = true; onReady() }
          report()
        } catch (e) {
          console.error('Memuat data gagal', e)
          if (!ready) { ready = true; onReady() }
          onStatus({ kind: 'error', message: friendlySyncError(e) })
        }
      }
      reload = () => void loadAll()
      const channel: RealtimeChannel = sb.channel('user_docs:' + uid)
        .on('postgres_changes', { event: '*', schema: 'public', table: 'user_docs', filter: 'user_id=eq.' + uid }, (p) => {
          const row = (p.eventType === 'DELETE' ? p.old : p.new) as Partial<Row>
          const c = row.coll as CollectionName | undefined
          if (!c || !docs.has(c) || !row.doc_id) return
          if (p.eventType === 'DELETE') docs.get(c)!.delete(row.doc_id)
          else if (row.data) docs.get(c)!.set(row.doc_id, row.data)
          emitColl(c)
          report()
        })
        .on('postgres_changes', { event: '*', schema: 'public', table: 'profiles', filter: 'user_id=eq.' + uid }, (p) => {
          const n = (p.new as { wallet_name?: string } | null)?.wallet_name
          onData({ walletName: n && n.trim() ? n : DEFAULT_WALLET_NAME })
        })
        .subscribe((st) => {
          // Setiap kali (kembali) tersambung, muat ulang semua data agar tidak ada perubahan yang terlewat
          if (st === 'SUBSCRIBED') void loadAll()
          else if (st === 'CHANNEL_ERROR' || st === 'TIMED_OUT') { if (!ready) void loadAll(); else onStatus({ kind: navigator.onLine ? 'connecting' : 'offline' }) }
        })
      const onNet = () => report()
      window.addEventListener('online', onNet)
      window.addEventListener('offline', onNet)
      return () => {
        closed = true; emit = null; status = null; reload = null
        void sb.removeChannel(channel)
        window.removeEventListener('online', onNet)
        window.removeEventListener('offline', onNet)
      }
    },
    async write(ops) {
      // Tampilkan dulu di layar (optimistis), lalu kirim
      ops.forEach(apply)
      new Set(ops.flatMap((o) => (o.kind === 'profile' ? [] : [o.col]))).forEach((c) => emit?.(c))
      saving++; status?.({ kind: 'saving' })
      try {
        const sets = ops.filter((o): o is Extract<Op, { kind: 'set' }> => o.kind === 'set')
        for (let i = 0; i < sets.length; i += 500) {
          const rows = sets.slice(i, i + 500).map((o) => ({ user_id: uid, coll: o.col, doc_id: String(o.id), data: o.data, updated_at: new Date().toISOString() }))
          const { error } = await sb.from('user_docs').upsert(rows, { onConflict: 'user_id,coll,doc_id' })
          if (error) throw error
        }
        const dels = ops.filter((o): o is Extract<Op, { kind: 'del' }> => o.kind === 'del')
        for (const c of new Set(dels.map((d) => d.col))) {
          const ids = dels.filter((d) => d.col === c).map((d) => String(d.id))
          for (let i = 0; i < ids.length; i += 200) {
            const { error } = await sb.from('user_docs').delete().eq('user_id', uid).eq('coll', c).in('doc_id', ids.slice(i, i + 200))
            if (error) throw error
          }
        }
        for (const p of ops.filter((o): o is Extract<Op, { kind: 'profile' }> => o.kind === 'profile')) {
          const row: Record<string, unknown> = { user_id: uid, updated_at: new Date().toISOString() }
          if (typeof p.data.walletName === 'string') row.wallet_name = p.data.walletName
          if (typeof p.data.name === 'string') row.name = p.data.name
          const { error } = await sb.from('profiles').upsert(row, { onConflict: 'user_id' })
          if (error) throw error
        }
      } catch (e) {
        reload?.() // kembalikan tampilan ke isi server bila penulisan ditolak
        throw e
      } finally {
        saving--
        status?.(navigator.onLine ? (saving ? { kind: 'saving' } : { kind: 'synced', at: Date.now() }) : { kind: 'offline' })
      }
    },
  }
}

/** Mode demo (tanpa konfigurasi Supabase): data contoh di localStorage peramban ini saja. */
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
    if (!Array.isArray(data.contacts)) data.contacts = []
    if (!Array.isArray(data.reminders)) data.reminders = fresh.reminders
    if (!Array.isArray(data.plans)) data.plans = fresh.plans
    if (!Array.isArray(data.holdings)) data.holdings = fresh.holdings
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
