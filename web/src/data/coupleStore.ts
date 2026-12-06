import type { SupabaseClient } from '@supabase/supabase-js'
import type { ChatKeyRow } from './chatKeyExchange'
import { DEFAULT_COUPLE_NAME, MESSAGE_MAX, parseMessage, type ChatMsg, type Coll, type Doc, type DocRow, type SpaceRow } from './couple'

export interface InvitePreview { coupleName: string; partner1Name: string; isFull: boolean }
export interface NewSpace { id: string; inviteCode: string; data: Doc }

/** Penyimpanan Ruang Pasangan: Supabase (couples + couple_docs, dibatasi RLS) atau memori (mode demo). Semua metode melempar galat bila gagal. */
export interface CoupleStore {
  myCoupleId(): Promise<string | null>
  space(cid: string): Promise<SpaceRow | null>
  docs(cid: string, coll?: Coll): Promise<DocRow[]>
  getDoc(cid: string, coll: Coll, id: string): Promise<Doc | null>
  putDoc(cid: string, coll: Coll, id: string, data: Doc): Promise<void>
  deleteDocs(cid: string, coll: Coll, ids: string[]): Promise<void>
  /** Gabungkan `patch` ke kolom data ruang (baca data terbaru dulu, seperti patchCoupleData di Android). */
  patchSpace(cid: string, patch: Doc): Promise<void>
  create(s: NewSpace): Promise<void>
  join(code: string, name: string, role: string): Promise<string>
  preview(code: string): Promise<InvitePreview | null>
  deleteUnpaired(cid: string): Promise<void>
  /** `cid` null = hanya memantau profil (menunggu bergabung dari perangkat lain). Mengembalikan fungsi berhenti. */
  subscribe(cid: string | null, onChange: () => void): () => void
  /** 200 pesan terbaru, lama ke baru. */
  messages(cid: string): Promise<ChatMsg[]>
  sendMessage(cid: string, senderName: string, body: string): Promise<void>
  deleteMessage(cid: string, id: string): Promise<void>
  /** Panggil [onChange] tiap ada perubahan pesan (dan sekali tiap tersambung). Mengembalikan fungsi berhenti. */
  subscribeMessages(cid: string, onChange: () => void): () => void
  /** Pertukaran kunci obrolan otomatis (tabel couple_chat_keys). Mode demo: kosong. */
  chatKeys(cid: string): Promise<ChatKeyRow[]>
  publishChatKey(cid: string, deviceId: string, pub: string): Promise<void>
  fulfillChatKey(rowId: string, wrapped: string, byPub: string): Promise<void>
  deleteChatKey(rowId: string): Promise<void>
  subscribeChatKeys(cid: string, onChange: () => void): () => void
  /** Hanya mode demo: pasangan "bergabung" ke ruang yang sedang menunggu. */
  simulatePartner?(cid: string): Promise<void>
}

export const uuid = () => crypto.randomUUID()

const ok = <T,>(r: { data: T; error: { message: string } | null }) => { if (r.error) throw r.error; return r.data }

export function supabaseCoupleStore(sb: SupabaseClient, uid: string): CoupleStore {
  return {
    async myCoupleId() {
      const d = ok(await sb.from('profiles').select('couple_id').eq('user_id', uid).maybeSingle()) as { couple_id?: string | null } | null
      return d?.couple_id?.trim() || null
    },
    async space(cid) {
      return ok(await sb.from('couples').select('id,invite_code,partner1_uid,partner2_uid,data').eq('id', cid).maybeSingle()) as SpaceRow | null
    },
    async docs(cid, coll) {
      const out: DocRow[] = []
      for (let from = 0; ; from += 1000) {
        let q = sb.from('couple_docs').select('coll,doc_id,data').eq('couple_id', cid)
        if (coll) q = q.eq('coll', coll)
        const rows = ok(await q.order('doc_id').range(from, from + 999)) as DocRow[]
        out.push(...rows)
        if (rows.length < 1000) break
      }
      return out
    },
    async getDoc(cid, coll, id) {
      const d = ok(await sb.from('couple_docs').select('data').eq('couple_id', cid).eq('coll', coll).eq('doc_id', id).maybeSingle()) as { data: Doc } | null
      return d?.data ?? null
    },
    async putDoc(cid, coll, id, data) {
      ok(await sb.from('couple_docs').upsert({ couple_id: cid, coll, doc_id: id, data, updated_at: new Date().toISOString() }, { onConflict: 'couple_id,coll,doc_id' }))
    },
    async deleteDocs(cid, coll, ids) {
      for (let i = 0; i < ids.length; i += 100) ok(await sb.from('couple_docs').delete().eq('couple_id', cid).eq('coll', coll).in('doc_id', ids.slice(i, i + 100)))
    },
    async patchSpace(cid, patch) {
      const cur = ok(await sb.from('couples').select('data').eq('id', cid).maybeSingle()) as { data: Doc } | null
      if (!cur) throw new Error('Ruang tidak ditemukan')
      ok(await sb.from('couples').update({ data: { ...cur.data, ...patch } }).eq('id', cid))
    },
    async create(s) {
      ok(await sb.from('couples').insert({ id: s.id, invite_code: s.inviteCode, partner1_uid: uid, data: s.data }))
      ok(await sb.from('profiles').upsert({ user_id: uid, couple_id: s.id, updated_at: new Date().toISOString() }, { onConflict: 'user_id' }))
    },
    async join(code, name, role) {
      let id: string | null
      try { id = ok(await sb.rpc('join_couple', { code, my_name: name, my_role: role })) as string | null } catch (e) {
        if (e instanceof Error && e.message.includes('Terlalu banyak percobaan')) throw new Error('Terlalu banyak percobaan kode. Tunggu 15 menit lalu coba lagi.')
        throw e
      }
      if (!id) throw new Error('Kode undangan tidak ditemukan') // server mengembalikan NULL untuk kode tak dikenal (dihitung untuk pembatasan percobaan)
      return id
    },
    async preview(code) {
      const rows = ok(await sb.rpc('couple_invite_preview', { code })) as { couple_name: string | null; partner1_name: string | null; is_full: boolean }[] | null
      const r = rows?.[0]
      return r ? { coupleName: r.couple_name || DEFAULT_COUPLE_NAME, partner1Name: r.partner1_name ?? '', isFull: r.is_full } : null
    },
    async deleteUnpaired(cid) {
      ok(await sb.from('couples').delete().eq('id', cid).eq('partner1_uid', uid))
    },
    async messages(cid) {
      const rows = ok(await sb.from('couple_messages').select('id,sender_uid,sender_name,body,created_at').eq('couple_id', cid).order('created_at', { ascending: false }).limit(200)) as Parameters<typeof parseMessage>[0][]
      return rows.map(parseMessage).reverse()
    },
    async sendMessage(cid, senderName, body) {
      ok(await sb.from('couple_messages').insert({ couple_id: cid, sender_uid: uid, sender_name: senderName.slice(0, 100), body: body.trim().slice(0, MESSAGE_MAX) }))
    },
    async deleteMessage(cid, id) {
      ok(await sb.from('couple_messages').delete().eq('couple_id', cid).eq('id', id))
    },
    subscribeMessages(cid, onChange) {
      const ch = sb.channel(`msgs:${cid}:${uid}:${Math.random().toString(36).slice(2, 8)}`)
        .on('postgres_changes', { event: '*', schema: 'public', table: 'couple_messages', filter: 'couple_id=eq.' + cid }, onChange)
      ch.subscribe((st) => { if (st === 'SUBSCRIBED') onChange() })
      return () => { void sb.removeChannel(ch) }
    },
    async chatKeys(cid) {
      const rows = ok(await sb.from('couple_chat_keys').select('id,user_id,device_id,pub,wrapped,wrapped_by_pub,created_at').eq('couple_id', cid).order('created_at', { ascending: true })) as { id: string; user_id: string; device_id: string; pub: string; wrapped: string | null; wrapped_by_pub: string | null; created_at: string }[]
      return rows.map((r) => ({ id: r.id, userId: r.user_id, deviceId: r.device_id, pub: r.pub, wrapped: r.wrapped, wrappedByPub: r.wrapped_by_pub, createdAt: Date.parse(r.created_at) || 0 }))
    },
    async publishChatKey(cid, deviceId, pub) {
      ok(await sb.from('couple_chat_keys').upsert({ couple_id: cid, device_id: deviceId, pub }, { onConflict: 'couple_id,device_id', ignoreDuplicates: true }))
    },
    async fulfillChatKey(rowId, wrapped, byPub) {
      ok(await sb.from('couple_chat_keys').update({ wrapped, wrapped_by_pub: byPub }).eq('id', rowId))
    },
    async deleteChatKey(rowId) {
      ok(await sb.from('couple_chat_keys').delete().eq('id', rowId))
    },
    subscribeChatKeys(cid, onChange) {
      const ch = sb.channel(`ckeys:${cid}:${uid}:${Math.random().toString(36).slice(2, 8)}`)
        .on('postgres_changes', { event: '*', schema: 'public', table: 'couple_chat_keys', filter: 'couple_id=eq.' + cid }, onChange)
      ch.subscribe((st) => { if (st === 'SUBSCRIBED') onChange() })
      return () => { void sb.removeChannel(ch) }
    },
    subscribe(cid, onChange) {
      let ch = sb.channel(`couple:${cid ?? 'none'}:${uid}:${Math.random().toString(36).slice(2, 8)}`)
        .on('postgres_changes', { event: '*', schema: 'public', table: 'profiles', filter: 'user_id=eq.' + uid }, onChange)
      if (cid) ch = ch
        .on('postgres_changes', { event: '*', schema: 'public', table: 'couple_docs', filter: 'couple_id=eq.' + cid }, onChange)
        .on('postgres_changes', { event: '*', schema: 'public', table: 'couples', filter: 'id=eq.' + cid }, onChange)
      // Tiap (kembali) tersambung, muat ulang agar tidak ada perubahan yang terlewat
      ch.subscribe((st) => { if (st === 'SUBSCRIBED') onChange() })
      return () => { void sb.removeChannel(ch) }
    },
  }
}

// ------------------------------------------------------------------ demo (memori)

const DAY = 86400000

/** Mode demo: ruang disimpan di memori halaman ini (hilang saat dimuat ulang), dengan data contoh. */
export function demoCoupleStore(uid: string, myName: string): CoupleStore {
  const docs = new Map<string, DocRow>()
  let space: SpaceRow | null = null
  const listeners = new Set<() => void>()
  const msgListeners = new Set<() => void>()
  let msgs: ChatMsg[] = []
  const emit = () => setTimeout(() => listeners.forEach((l) => l()), 0)
  const key = (c: string, id: string) => c + '/' + id
  const put = (coll: Coll, id: string, data: Doc) => { docs.set(key(coll, id), { coll, doc_id: id, data }) }
  const seed = () => {
    const now = Date.now(), me = { paidByUid: uid, paidByName: myName }, her = { paidByUid: 'demo-partner', paidByName: 'Sari' }
    const tx = (id: string, ago: number, o: Doc) => put('transactions', id, { type: 'EXPENSE', category: 'Kebutuhan Rumah Tangga', wallet: 'Kantong Bersama (Kas Dapur/Rumah)', splitType: 'Patungan Bersama (50% : 50%)', notes: '', reactions: {}, dateMillis: now - ago * DAY, createdAt: now - ago * DAY, ...o })
    tx('t1', 0, { title: 'Belanja mingguan', amount: 385000, category: 'Makanan & Minuman', ...me, reactions: { 'demo-partner': '👍' } })
    tx('t2', 2, { title: 'Listrik & air', amount: 520000, category: 'Tagihan', ...her, notes: 'Token PLN bulan ini' })
    tx('t3', 3, { title: 'Gaji bulan ini', amount: 8500000, type: 'INCOME', category: 'Gaji', splitType: '', ...me })
    tx('t4', 36, { title: 'Makan malam anniversary', amount: 310000, category: 'Hiburan', ...her, reactions: { 'demo-partner': '❤️', [uid]: '❤️' } })
    tx('t5', 38, { title: 'Gaji Sari', amount: 6200000, type: 'INCOME', category: 'Gaji', splitType: '', ...her })
    tx('t6', 40, { title: 'Bensin & tol', amount: 275000, category: 'Transportasi', ...me, splitType: 'Dibayar Penuh oleh Kamu (100%)' })
    put('goals', 'g1', { title: 'DP rumah', targetAmount: 150000000, currentAmount: 42000000, category: 'Tabungan Bersama', targetDateMillis: now + 400 * DAY, createdAt: now - 60 * DAY })
    put('goals', 'g2', { title: 'Liburan berdua', targetAmount: 12000000, currentAmount: 12000000, category: 'Tabungan Bersama', targetDateMillis: null, createdAt: now - 90 * DAY })
    put('groceries', 'b1', { item: 'Beras 5 kg', isDone: false, addedByName: 'Sari', createdAt: now - 3000 })
    put('groceries', 'b2', { item: 'Telur 1 kg', isDone: true, addedByName: myName, createdAt: now - 2000 })
    put('groceries', 'b3', { item: 'Minyak goreng', isDone: false, addedByName: myName, createdAt: now - 1000 })
    put('tasks', 't1', { title: 'Bayar listrik', notes: 'Token PLN', assigneeUid: uid, dueAt: now + DAY, remindBeforeMin: 60, done: false, doneByName: '', createdByName: 'Sari', createdByUid: 'demo-partner', createdAt: now - 5000 })
    put('tasks', 't2', { title: 'Beli galon', notes: '', assigneeUid: '', dueAt: null, remindBeforeMin: null, done: true, doneByName: 'Sari', createdByName: myName, createdByUid: uid, createdAt: now - 9000 })
    msgs = [
      { id: 'c1', senderUid: 'demo-partner', senderName: 'Sari', body: 'Sayang, jangan lupa belanja mingguan ya', createdAt: now - 3600000 },
      { id: 'c2', senderUid: uid, senderName: myName, body: 'Siap, nanti sore aku belanja', createdAt: now - 3000000 },
    ]
  }
  const pair = () => {
    if (!space) return
    space = { ...space, partner2_uid: 'demo-partner', data: { ...space.data, partner2Name: 'Sari', partner2Email: 'sari@drack.app', partner2Role: 'Istri', partner1Income: 8500000, partner2Income: 6200000 } }
  }
  return {
    async myCoupleId() { return space?.id ?? null },
    async space() { return space },
    async docs(_c, coll) { return [...docs.values()].filter((d) => !coll || d.coll === coll).map((d) => ({ ...d })) },
    async getDoc(_c, coll, id) { const d = docs.get(key(coll, id)); return d ? { ...d.data } : null },
    async putDoc(_c, coll, id, data) { put(coll, id, JSON.parse(JSON.stringify(data)) as Doc); emit() },
    async deleteDocs(_c, coll, ids) { ids.forEach((i) => docs.delete(key(coll, i))); emit() },
    async patchSpace(_c, patch) { if (space) space = { ...space, data: { ...space.data, ...patch } }; emit() },
    async create(s) { space = { id: s.id, invite_code: s.inviteCode, partner1_uid: uid, partner2_uid: null, data: s.data }; docs.clear(); seed(); emit() },
    async join(code, name, role) {
      if (code === 'DW-AAAAAAAA') throw new Error('Kode undangan tidak ditemukan')
      space = { id: uuid(), invite_code: code, partner1_uid: 'demo-partner', partner2_uid: uid, data: { coupleName: DEFAULT_COUPLE_NAME, partner1Name: 'Sari', partner1Email: 'sari@drack.app', partner1Role: 'Istri', partner1Income: 6200000, partner2Income: 8500000, partner2Name: name, partner2Role: role } }
      docs.clear(); seed(); emit(); return space.id
    },
    async preview(code) { return code === 'DW-AAAAAAAA' ? null : { coupleName: DEFAULT_COUPLE_NAME, partner1Name: 'Sari', isFull: code === 'DW-FULLFULL' } },
    async deleteUnpaired() { /* demo: ruang sendiri diganti oleh join() */ },
    async messages() { return msgs.map((m) => ({ ...m })) },
    async sendMessage(_c, name, body) { msgs = [...msgs, { id: uuid(), senderUid: uid, senderName: name, body: body.trim().slice(0, MESSAGE_MAX), createdAt: Date.now() }]; setTimeout(() => msgListeners.forEach((l) => l()), 0) },
    async deleteMessage(_c, id) { msgs = msgs.filter((m) => m.id !== id); setTimeout(() => msgListeners.forEach((l) => l()), 0) },
    subscribeMessages(_cid, onChange) { msgListeners.add(onChange); return () => { msgListeners.delete(onChange) } },
    async chatKeys() { return [] },
    async publishChatKey() {},
    async fulfillChatKey() {},
    async deleteChatKey() {},
    subscribeChatKeys() { return () => {} },
    subscribe(_cid, onChange) { listeners.add(onChange); return () => { listeners.delete(onChange) } },
    async simulatePartner() { pair(); emit() },
  }
}
