import { useEffect, useMemo, useRef, useState } from 'react'
import { tr } from '../i18n'
import { rp } from '../format'
import { chatKeyFor, getChatCode, saveChatCode, sealFor } from './chatKey'
import { newChatCode, openChat } from './chatCrypto'
import { deviceId, deviceKeys, runKeyExchange } from './chatKeyExchange'
import {
  DEFAULT_COUPLE_NAME, MESSAGE_MAX, logText, calculateFinancialHealth, defaultWallets, goalDoc, groceryDoc, newInviteCode, normalizeWalletName, parseGoals, parseGroceries, parseTasks, taskDoc, taskIsMine, taskRemindAt,
  parseInviteCode, parseSpace, parseTxs, SPLIT_OPTIONS, parseWallets, renameWalletOnTxs, txDoc, txPatch, walletNameProblem,
  type ChatMsg, type CoupleSpace, type DocRow, type SpaceRow, type Task, type TaskInput, type TxInput,
} from './couple'
import { uuid, type CoupleStore, type InvitePreview } from './coupleStore'

export type CoupleStatus = 'loading' | 'none' | 'ready' | 'error'

/** Galat jaringan/sesi/RLS dibuat terbaca; pesan lain (mis. dari join_couple) dipetakan atau dipakai apa adanya. */
export function coupleError(e: unknown): string {
  const msg = String((e as { message?: string })?.message ?? e)
  const code = String((e as { code?: string })?.code ?? '')
  if (/tidak ditemukan/.test(msg) && /kode/i.test(msg)) return tr('Kode tidak ditemukan. Cek lagi kode dari pasangan.')
  if (/penuh/.test(msg)) return tr('Ruang ini sudah berisi 2 akun.')
  if (/milik Anda/.test(msg)) return tr('Ini kode ruang Anda sendiri. Kirim kode ini ke pasangan.')
  if (typeof navigator !== 'undefined' && !navigator.onLine || /fetch|network|timeout/i.test(msg)) return tr('Tidak ada koneksi internet. Coba lagi.')
  if (/JWT|not authenticated/i.test(msg)) return tr('Sesi masuk habis. Keluar lalu masuk lagi.')
  if (code === '42501' || /row-level security/i.test(msg)) return tr('Akses ditolak server. Coba keluar lalu masuk lagi.')
  return msg
}

export type GroceryExtra = { price: number; category: string; subCategory: string }

export interface CoupleActions {
  create(coupleName: string, myName: string, role: string): Promise<string | null>
  join(input: string, myName: string, role: string): Promise<string | null>
  preview(code: string): Promise<InvitePreview | null>
  renameSpace(name: string): Promise<boolean>
  addTx(i: TxInput): Promise<boolean>
  editTx(id: string, i: TxInput): Promise<boolean>
  deleteTx(id: string): Promise<boolean>
  react(id: string, emoji: string): Promise<boolean>
  addGoal(title: string, target: number, date: number | null): Promise<boolean>
  editGoal(id: string, title: string, target: number, date: number | null): Promise<boolean>
  deleteGoal(id: string): Promise<boolean>
  deposit(id: string, amount: number): Promise<boolean>
  addGrocery(item: string, extra?: GroceryExtra): Promise<boolean>
  editGrocery(id: string, extra: GroceryExtra): Promise<boolean>
  toggleGrocery(id: string, done: boolean): Promise<boolean>
  deleteGrocery(id: string): Promise<boolean>
  clearBought(ids: string[]): Promise<boolean>
  saveTask(id: string | null, i: TaskInput): Promise<boolean>
  toggleTask(id: string, done: boolean): Promise<boolean>
  deleteTask(id: string): Promise<boolean>
  saveWallet(id: string | null, name: string, icon: string, note?: string): Promise<boolean>
  deleteWallet(id: string): Promise<boolean>
  simulatePartner?: () => Promise<boolean>
  retry(): void
}

export function useCouple(store: CoupleStore, user: { uid: string; email: string | null; displayName: string | null }, onError: (m: string) => void) {
  const [status, setStatus] = useState<CoupleStatus>('loading')
  const [error, setError] = useState('')
  const [row, setRow] = useState<SpaceRow | null>(null)
  const [docs, setDocs] = useState<DocRow[]>([])
  const cid = useRef<string | null>(null)
  const seq = useRef(0)
  const loaded = useRef(false)
  const reloadRef = useRef<() => Promise<void>>(async () => {})
  const errRef = useRef(onError)
  errRef.current = onError

  useEffect(() => {
    cid.current = null; loaded.current = false
    setStatus('loading')
    let closed = false, timer: ReturnType<typeof setTimeout> | undefined, subCid: string | null | undefined, unsub: (() => void) | undefined
    const load = async () => {
      const my = ++seq.current
      try {
        if (!cid.current) cid.current = await store.myCoupleId()
        const id = cid.current
        const [space, all] = id ? await Promise.all([store.space(id), store.docs(id)]) : [null, [] as DocRow[]]
        if (closed || my !== seq.current) return
        if (id && !space) cid.current = null // couple_id lama menunjuk ruang yang sudah tidak ada
        loaded.current = true; setRow(space); setDocs(space ? all : []); setStatus(space ? 'ready' : 'none'); setError('')
        const want = space ? space.id : null
        if (subCid !== want) { unsub?.(); subCid = want; unsub = store.subscribe(want, schedule) }
      } catch (e) {
        if (closed || my !== seq.current) return
        console.error('Ruang Pasangan gagal dimuat', e)
        setError(coupleError(e))
        if (loaded.current) errRef.current(coupleError(e)); else setStatus('error')
      }
    }
    const schedule = () => { clearTimeout(timer); timer = setTimeout(() => void load(), 150) }
    reloadRef.current = load
    void load()
    return () => { closed = true; clearTimeout(timer); unsub?.() }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [store])

  const space: CoupleSpace | null = useMemo(() => (row ? parseSpace(row) : null), [row])
  const txs = useMemo(() => parseTxs(docs), [docs])
  const goals = useMemo(() => parseGoals(docs), [docs])
  const groceries = useMemo(() => parseGroceries(docs), [docs])
  const tasks = useMemo(() => parseTasks(docs), [docs])
  const wallets = useMemo(() => parseWallets(docs), [docs])
  const health = useMemo(() => calculateFinancialHealth(txs, goals), [txs, goals])

  const spaceRef = useRef(space)
  spaceRef.current = space
  const actions: CoupleActions = useMemo(() => {
    /** Nama saya di ruang ini (nama saat membuat/bergabung), cadangannya nama akun. */
    const myName = () => {
      const s = spaceRef.current
      const inSpace = s && (user.uid === s.partner1Uid ? s.partner1Name : user.uid === s.partner2Uid ? s.partner2Name : '')
      return inSpace?.trim() || user.displayName?.trim() || user.email?.split('@')[0] || tr('Pasangan')
    }
    const reload = () => reloadRef.current()
    /** Jalankan aksi lalu muat ulang; galat dilaporkan lewat onError. */
    const run = async (fn: (id: string) => Promise<void>) => {
      const id = cid.current
      if (!id) return false
      try { await fn(id); await reload(); return true } catch (e) { console.error(e); errRef.current(coupleError(e)); await reload().catch(() => {}); return false }
    }
    /** Catatan aktivitas di obrolan pasangan; gagal diam-diam agar tidak menggagalkan penyimpanan aslinya. */
    const postLog = async (id: string, text: string) => {
      const body = await sealFor(id, 'log', text).catch(() => null) // tanpa kode obrolan: dilewati, tidak pernah dikirim sebagai teks biasa
      if (body) await store.sendMessage(id, myName(), body).catch(() => {})
    }
    /** Barang dicentang & berharga: buat/perbarui pengeluaran Kas Bersama dan simpan tautannya di barang. */
    const syncGroceryTx = async (id: string, gid: string, doc: Record<string, unknown>) => {
      const price = typeof doc.price === 'number' ? doc.price : 0
      let txId = typeof doc.txId === 'string' ? doc.txId : ''
      if (price > 0) {
        const input = {
          title: String(doc.item ?? '').slice(0, 200), amount: price, type: 'EXPENSE', category: String(doc.category || 'Makanan & Minuman'),
          wallet: (await seedWallets(id))[0]?.name ?? 'Kantong Bersama', splitType: SPLIT_OPTIONS[0],
          notes: [String(doc.subCategory || ''), tr('Dari daftar belanja')].filter(Boolean).join(' · '),
        }
        const old = txId ? await store.getDoc(id, 'transactions', txId) : null
        if (old) await store.putDoc(id, 'transactions', txId, txPatch(old, input))
        else { txId = uuid(); await store.putDoc(id, 'transactions', txId, txDoc(input, { uid: user.uid, name: myName() }, Date.now())) }
      } else if (txId) { await store.deleteDocs(id, 'transactions', [txId]); txId = '' }
      await store.putDoc(id, 'groceries', gid, { ...doc, txId })
    }
    /** Menulis kantong bawaan ke database saat daftar pertama kali diubah. */
    const seedWallets = async (id: string) => {
      const rows = await store.docs(id, 'wallets')
      if (!rows.length) for (const w of defaultWallets()) await store.putDoc(id, 'wallets', w.id, { name: w.name, icon: w.icon, order: w.order })
      return parseWallets(rows)
    }
    const finish = async (id: string) => { cid.current = id; await reload(); return id }
    return {
      async create(coupleName, name, role) {
        try {
          const id = uuid()
          await store.create({
            id, inviteCode: newInviteCode(),
            data: {
              coupleName: (coupleName.trim() || DEFAULT_COUPLE_NAME).slice(0, 100), partner1Name: (name.trim() || 'Pasangan 1').slice(0, 60), partner1Email: user.email ?? '',
              partner1Role: (role || 'Suami').slice(0, 40), partner1Income: 0, partner2Income: 0,
            },
          })
          return await finish(id)
        } catch (e) { console.error(e); errRef.current(coupleError(e)); return null }
      },
      async join(input, name, role) {
        const code = parseInviteCode(input)
        if (!code) { errRef.current(tr('Kode tidak valid. Bentuknya DW- lalu 8 huruf/angka, contoh DW-AB23CD45.')); return null }
        const prev = spaceRef.current
        try {
          const id = await store.join(code, (name.trim() || 'Pasangan 2').slice(0, 60), (role || 'Istri').slice(0, 40))
          // Ruang sendiri yang belum berpasangan tidak dipakai lagi setelah bergabung ke ruang pasangan
          if (prev && prev.id !== id && prev.partner1Uid === user.uid && !prev.partner2Uid) void store.deleteUnpaired(prev.id).catch(() => {})
          return await finish(id)
        } catch (e) { console.error(e); errRef.current(coupleError(e)); return null }
      },
      preview: (code) => store.preview(code),
      renameSpace: (name) => run((id) => { const n = name.replace(/\s+/g, ' ').trim().slice(0, 60); if (!n) throw new Error(tr('Nama ruang wajib diisi')); return store.patchSpace(id, { coupleName: n }) }),
      addTx: (i) => run(async (id) => {
        await store.putDoc(id, 'transactions', uuid(), txDoc(i, { uid: user.uid, name: myName() }, Date.now()))
        await postLog(id, `${i.type === 'INCOME' ? 'mencatat pemasukan' : 'mencatat pengeluaran'} ${rp(i.amount)} · ${i.title} (${i.wallet})`)
      }),
      editTx: (txId, i) => run(async (id) => {
        const old = await store.getDoc(id, 'transactions', txId)
        if (!old) throw new Error(tr('Transaksi tidak ditemukan'))
        await store.putDoc(id, 'transactions', txId, txPatch(old, i))
      }),
      deleteTx: (txId) => run((id) => store.deleteDocs(id, 'transactions', [txId])),
      react: (txId, emoji) => run(async (id) => {
        const old = await store.getDoc(id, 'transactions', txId)
        if (!old) throw new Error(tr('Transaksi tidak ditemukan'))
        const r = (old.reactions && typeof old.reactions === 'object' ? old.reactions : {}) as Record<string, unknown>
        await store.putDoc(id, 'transactions', txId, { ...old, reactions: { ...r, [user.uid]: emoji } })
      }),
      addGoal: (title, target, date) => run((id) => store.putDoc(id, 'goals', uuid(), goalDoc(title, target, date, Date.now()))),
      editGoal: (goalId, title, target, date) => run(async (id) => {
        const old = await store.getDoc(id, 'goals', goalId)
        if (!old) throw new Error(tr('Target tidak ditemukan'))
        await store.putDoc(id, 'goals', goalId, { ...old, title: title.slice(0, 200), targetAmount: target, targetDateMillis: date })
      }),
      deleteGoal: (goalId) => run((id) => store.deleteDocs(id, 'goals', [goalId])),
      deposit: (goalId, amount) => run(async (id) => {
        const old = await store.getDoc(id, 'goals', goalId)
        if (!old) throw new Error(tr('Target tidak ditemukan'))
        await store.putDoc(id, 'goals', goalId, { ...old, currentAmount: (typeof old.currentAmount === 'number' ? old.currentAmount : 0) + amount })
      }),
      addGrocery: (item, extra) => run(async (id) => {
        await store.putDoc(id, 'groceries', uuid(), groceryDoc(item, myName(), Date.now(), extra))
        await postLog(id, `menambah belanjaan: ${item}${extra?.price ? ` (${rp(extra.price)})` : ''}`)
      }),
      editGrocery: (gid, extra) => run(async (id) => {
        const old = await store.getDoc(id, 'groceries', gid)
        if (!old) throw new Error(tr('Barang tidak ditemukan'))
        const price = Math.max(0, Math.round(extra.price))
        const doc: Record<string, unknown> = { ...old, price, category: extra.category.slice(0, 60), subCategory: extra.subCategory.slice(0, 60) }
        // Sudah dibeli: pengeluaran terkait ikut diperbarui (atau dibuat bila harga baru diisi sekarang)
        if (doc.isDone === true) await syncGroceryTx(id, gid, doc)
        else await store.putDoc(id, 'groceries', gid, doc)
      }),
      toggleGrocery: (gid, done) => run(async (id) => {
        const old = await store.getDoc(id, 'groceries', gid)
        if (!old) throw new Error(tr('Barang tidak ditemukan'))
        const doc: Record<string, unknown> = { ...old, isDone: done }
        if (done) await syncGroceryTx(id, gid, doc)
        else {
          // Batal dicentang: pengeluaran yang dibuat dari barang ini ikut dihapus
          if (typeof doc.txId === 'string' && doc.txId) await store.deleteDocs(id, 'transactions', [doc.txId])
          await store.putDoc(id, 'groceries', gid, { ...doc, txId: '' })
        }
      }),
      deleteGrocery: (gid) => run((id) => store.deleteDocs(id, 'groceries', [gid])),
      clearBought: (ids) => run((id) => store.deleteDocs(id, 'groceries', ids)),
      saveTask: (taskId, i) => run(async (id) => {
        if (!i.title.trim()) throw new Error(tr('Judul tugas wajib diisi'))
        const old = taskId ? await store.getDoc(id, 'tasks', taskId) : null
        await store.putDoc(id, 'tasks', taskId ?? uuid(), taskDoc(i, { uid: user.uid, name: myName() }, Date.now(), old ?? undefined))
      }),
      toggleTask: (taskId, done) => run(async (id) => {
        const old = await store.getDoc(id, 'tasks', taskId)
        if (!old) throw new Error(tr('Tugas tidak ditemukan'))
        await store.putDoc(id, 'tasks', taskId, { ...old, done, doneByName: done ? myName().slice(0, 60) : '' })
      }),
      deleteTask: (taskId) => run((id) => store.deleteDocs(id, 'tasks', [taskId])),
      saveWallet: (walletId, name, icon, note = '') => run(async (id) => {
        const current = await seedWallets(id)
        const clean = normalizeWalletName(name)
        const problem = walletNameProblem(clean, current, walletId)
        if (problem) throw new Error(tr(problem))
        const old = walletId ? current.find((w) => w.id === walletId) : undefined
        if (walletId && !old) throw new Error(tr('Kantong tidak ditemukan'))
        const order = old?.order ?? Math.max(-1, ...current.map((w) => w.order)) + 1
        await store.putDoc(id, 'wallets', walletId ?? uuid(), { name: clean, icon: icon.slice(0, 40), order, note: note.trim().slice(0, 120) })
        if (old && old.name !== clean) for (const r of renameWalletOnTxs(await store.docs(id, 'transactions'), old.name, clean)) await store.putDoc(id, 'transactions', r.doc_id, r.data)
      }),
      deleteWallet: (walletId) => run(async (id) => {
        if ((await seedWallets(id)).length <= 1) throw new Error(tr('Minimal harus ada satu kantong'))
        await store.deleteDocs(id, 'wallets', [walletId])
      }),
      simulatePartner: store.simulatePartner ? async () => run((id) => store.simulatePartner!(id)) : undefined,
      retry: () => { setStatus('loading'); void reload() },
    }
  }, [store, user.uid, user.email, user.displayName])

  const error_ = status === 'error' ? error : ''
  return { status, error: error_, space, txs, goals, groceries, tasks, wallets, health, actions, uid: user.uid }
}

export type CoupleData = ReturnType<typeof useCouple>

/** Notifikasi peramban bila diizinkan pengguna. Mengembalikan true bila terkirim. */
export function notifyBrowser(title: string, body: string): boolean {
  if (typeof Notification === 'undefined' || Notification.permission !== 'granted') return false
  try { new Notification(title, { body, tag: 'drack-couple' }); return true } catch { return false }
}

const readKey = (cid: string) => 'drack_chat_read_' + cid

/**
 * Obrolan pasangan: pesan, jumlah belum dibaca, kirim/hapus. [active] = tab Obrolan sedang dilihat
 * (pesan dianggap terbaca). Pesan baru dari pasangan memunculkan notifikasi peramban bila tab tersembunyi atau di tab lain.
 */
export function useCoupleChat(store: CoupleStore, space: CoupleSpace, uid: string, active: boolean, onError: (m: string) => void) {
  const [messages, setMessages] = useState<ChatMsg[]>([])
  const [code, setCodeState] = useState<string | null>(() => getChatCode(space.id))
  const [readAt, setReadAt] = useState(() => Number(localStorage.getItem(readKey(space.id)) || 0))
  const seen = useRef<Set<string> | null>(null)
  const activeRef = useRef(active); activeRef.current = active
  const reloadRef = useRef<() => Promise<void>>(async () => {})
  const errRef = useRef(onError); errRef.current = onError
  const cid = space.id
  const myName = (uid === space.partner1Uid ? space.partner1Name : space.partner2Name)?.trim() || tr('Pasangan')

  useEffect(() => {
    let closed = false, timer: ReturnType<typeof setTimeout> | undefined
    seen.current = null
    setReadAt(Number(localStorage.getItem(readKey(cid)) || 0))
    setCodeState(getChatCode(cid))
    const load = async () => {
      try {
        const key = await chatKeyFor(cid)
        const list = await Promise.all((await store.messages(cid)).map(async (m): Promise<ChatMsg> => {
          const o = await openChat(key, cid, m.body)
          return o.type === 'ok' ? { ...m, kind: o.payload.kind, body: o.payload.value } : o.type === 'locked' ? { ...m, kind: 'locked', body: '' } : m
        }))
        if (closed) return
        const before = seen.current
        seen.current = new Set(list.map((m) => m.id)); setMessages(list)
        const last = before ? list.filter((m) => !before.has(m.id) && m.senderUid !== uid).pop() : undefined
        if (last && (!activeRef.current || document.hidden)) notifyBrowser(last.senderName || tr('Pasangan'), last.kind === 'locked' ? tr('Pesan terenkripsi') : last.kind === 'sticker' ? tr('Mengirim stiker') : logText(last).slice(0, 200))
      } catch (e) { console.error('Obrolan gagal dimuat', e) }
    }
    reloadRef.current = load
    const schedule = () => { clearTimeout(timer); timer = setTimeout(() => void load(), 100) }
    const unsub = store.subscribeMessages(cid, schedule)
    return () => { closed = true; clearTimeout(timer); unsub() }
  }, [store, cid, uid])

  // Kunci obrolan otomatis: tukar kunci publik dengan perangkat pasangan (tanpa mengetik kode)
  useEffect(() => {
    let closed = false
    const tried = new Set<string>()
    let chain: Promise<void> = Promise.resolve()
    const run = () => { chain = chain.then(async () => {
      try {
        const me = await deviceKeys()
        const dev = deviceId()
        // Id lama (tanpa awalan web-) tak bisa dibedakan dari HP: hapus barisnya, baris baru diterbitkan dengan id baru
        try {
          const legacy = localStorage.getItem('drack_chat_device')
          if (legacy) {
            const old = (await store.chatKeys(cid)).find((r) => r.deviceId === legacy)
            if (old) await store.deleteChatKey(old.id)
            localStorage.removeItem('drack_chat_device')
          }
        } catch { /* abaikan */ }
        const changed = await runKeyExchange({
          cid, rows: await store.chatKeys(cid), deviceId: dev, me, resetTried: tried,
          getCode: () => getChatCode(cid), saveCode: (c) => { saveChatCode(cid, c) },
          isAuto: () => localStorage.getItem('drack_chat_auto_' + cid) === '1', setAuto: (v) => { try { v ? localStorage.setItem('drack_chat_auto_' + cid, '1') : localStorage.removeItem('drack_chat_auto_' + cid) } catch { /* abaikan */ } },
          publish: (p) => store.publishChatKey(cid, dev, p), reload: () => store.chatKeys(cid),
          fulfill: (id, w, by) => store.fulfillChatKey(id, w, by), remove: (id) => store.deleteChatKey(id),
        })
        if (changed && !closed) { setCodeState(getChatCode(cid)); void reloadRef.current() }
      } catch (e) { console.warn('Pertukaran kunci obrolan gagal', e) }
    }) }
    const unsub = store.subscribeChatKeys(cid, run)
    return () => { closed = true; unsub() }
  }, [store, cid])

  useEffect(() => {
    if (!active) return
    const latest = messages.reduce((m, x) => Math.max(m, x.createdAt), 0)
    if (latest > readAt) { setReadAt(latest); localStorage.setItem(readKey(cid), String(latest)) }
  }, [active, messages, readAt, cid])

  const unread = active ? 0 : messages.filter((m) => m.senderUid !== uid && m.createdAt > readAt).length
  const sendKind = async (kind: 'text' | 'sticker', value: string) => {
    try {
      const body = await sealFor(cid, kind, value)
      if (!body) { errRef.current(tr('Kunci obrolan belum siap. Tunggu pasangan membuka aplikasi, atau pakai kode manual.')); return false }
      if (body.length > MESSAGE_MAX) { errRef.current(tr('Pesan terlalu panjang')); return false }
      await store.sendMessage(cid, myName, body); await reloadRef.current(); return true
    } catch (e) { console.error(e); errRef.current(coupleError(e)); return false }
  }
  const send = async (body: string) => (body.trim() ? sendKind('text', body.trim().slice(0, 1000)) : false)
  const sendSticker = (id: string) => sendKind('sticker', id)
  /** Kode obrolan: buat baru (hanya bila belum ada) atau pasang dari pasangan. */
  const createCode = () => { const c = getChatCode(cid) ?? newChatCode(); saveChatCode(cid, c); setCodeState(getChatCode(cid)); void reloadRef.current(); return getChatCode(cid) }
  const setCode = (input: string) => { if (!saveChatCode(cid, input)) return false; setCodeState(getChatCode(cid)); void reloadRef.current(); return true }
  const remove = async (id: string) => {
    try { await store.deleteMessage(cid, id); await reloadRef.current() } catch (e) { console.error(e); errRef.current(coupleError(e)) }
  }
  return { messages, unread, send, sendSticker, remove, code, createCode, setCode }
}

/** Pengingat tugas saya selagi halaman terbuka (setTimeout; tidak berjalan saat tab ditutup). */
export function useTaskReminders(tasks: Task[], uid: string, onRemind: (t: Task) => void) {
  const cb = useRef(onRemind); cb.current = onRemind
  useEffect(() => {
    const now = Date.now(), timers: ReturnType<typeof setTimeout>[] = []
    for (const t of tasks) {
      const at = taskRemindAt(t)
      // setTimeout maksimal ~24 hari; sisanya terpasang saat daftar dimuat ulang
      if (t.done || !taskIsMine(t, uid) || at == null || at <= now || at - now > 2_000_000_000) continue
      timers.push(setTimeout(() => cb.current(t), at - now))
    }
    return () => timers.forEach(clearTimeout)
  }, [tasks, uid])
}
