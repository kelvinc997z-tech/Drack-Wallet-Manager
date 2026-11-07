import { useEffect, useMemo, useRef, useState } from 'react'
import type { Account, Pocket, Tx, TxType, WalletData } from '../types'
import { DEFAULT_WALLET_NAME } from '../types'
import type { Backend, Op, SyncState } from './backend'
import { friendlyFirestoreError } from './backend'
import { accountDoc, limitDoc, pocketDoc, txDoc } from './parse'
import {
  accountBalance, allCategories, checkAmount, checkName, deletionGroup, makeCategoryOf, newNumericId, newTransferId, pocketBalance,
  type Check,
} from '../ledger'

const EMPTY: WalletData = { accounts: [], categories: [], subcategories: [], pockets: [], txs: [], limits: [], walletName: DEFAULT_WALLET_NAME }

export interface TxInput { accountId: number; categoryId: string; amount: number; type: TxType; note: string; date: number }

export type Result = Check

const fail = (message: string): Result => ({ ok: false, message })
const OK: Result = { ok: true }

export function useWallet(backend: Backend | null, onWriteError: (msg: string) => void) {
  const [data, setData] = useState<WalletData>(EMPTY)
  const [ready, setReady] = useState(false)
  const [sync, setSync] = useState<SyncState>({ kind: 'connecting' })
  const dataRef = useRef(data)
  dataRef.current = data
  const errRef = useRef(onWriteError)
  errRef.current = onWriteError

  useEffect(() => {
    if (!backend) return
    setData(EMPTY)
    setReady(false)
    return backend.subscribe(
      (patch) => setData((d) => ({ ...d, ...patch, ...(patch.txs ? { txs: [...patch.txs].sort((a, b) => b.date - a.date || b.id - a.id) } : {}) })),
      setSync,
      () => setReady(true),
    )
  }, [backend])

  const actions = useMemo(() => {
    const write = (ops: Op[]) => {
      if (!backend) return
      // Tidak ditunggu: perubahan tampil seketika (latency compensation) dan dikirim saat online.
      backend.write(ops).catch((e) => errRef.current(friendlyFirestoreError(e)))
    }
    const cats = () => allCategories(dataRef.current)
    const activeAccount = (id: number) => dataRef.current.accounts.find((a) => a.id === id && !a.isArchived)

    return {
      /** Catat transaksi baru — sama dengan MainViewModel.addTx. */
      addTx(input: TxInput): Result {
        if (!activeAccount(input.accountId)) return fail('Rekening tidak ditemukan')
        const c = checkAmount(input.amount)
        if (!c.ok) return c
        const category = makeCategoryOf(cats())(input.categoryId)
        const tx: Tx = {
          id: newNumericId(), accountId: input.accountId, categoryId: input.categoryId, amount: Math.round(input.amount),
          type: category.isIncome ? 'IN' : input.type, note: input.note.trim(), date: input.date, pocketId: null, isTransfer: false,
          transferId: null, isRecurring: false, recurringFrequency: null, nextRecurringDate: null, isUnlimitedRecurring: true,
        }
        write([{ kind: 'set', col: 'transactions', id: tx.id, data: txDoc(tx) }])
        return OK
      },

      /** Ubah transaksi biasa (bukan transfer/kantong). ID tetap, jadi HP ikut memperbarui. */
      updateTx(old: Tx, input: TxInput): Result {
        if (old.isTransfer) return fail('Transfer tidak bisa diubah. Hapus lalu buat ulang.')
        const acc = dataRef.current.accounts.find((a) => a.id === input.accountId)
        if (!acc || (acc.isArchived && acc.id !== old.accountId)) return fail('Rekening tidak ditemukan')
        const c = checkAmount(input.amount)
        if (!c.ok) return c
        const category = makeCategoryOf(cats())(input.categoryId)
        const tx: Tx = { ...old, accountId: input.accountId, categoryId: input.categoryId, amount: Math.round(input.amount), type: category.isIncome ? 'IN' : input.type, note: input.note.trim(), date: input.date }
        write([{ kind: 'set', col: 'transactions', id: tx.id, data: txDoc(tx) }])
        return OK
      },

      /** Hapus transaksi beserta pasangannya (dua sisi transfer). Mengembalikan data untuk Urungkan. */
      deleteTx(t: Tx): Tx[] {
        const victims = deletionGroup(dataRef.current.txs, t)
        write(victims.map((v) => ({ kind: 'del', col: 'transactions', id: v.id }) as Op))
        return victims
      },

      restoreTxs(txs: Tx[]) {
        write(txs.map((t) => ({ kind: 'set', col: 'transactions', id: t.id, data: txDoc(t) }) as Op))
      },

      /** Transfer antar rekening — sama dengan MainViewModel.transfer. */
      transfer(from: number, to: number, amount: number, date: number, note: string): Result {
        const src = activeAccount(from)
        if (!src || !activeAccount(to)) return fail('Rekening tidak ditemukan')
        if (from === to) return fail('Rekening asal dan tujuan tidak boleh sama')
        const c = checkAmount(amount)
        if (!c.ok) return c
        if (amount > accountBalance(src, dataRef.current.txs)) return fail('Saldo rekening asal tidak mencukupi')
        const tid = newTransferId()
        const n = note.trim()
        const base = { categoryId: 'tf', amount: Math.round(amount), date, pocketId: null, isTransfer: true, transferId: tid, isRecurring: false, recurringFrequency: null, nextRecurringDate: null, isUnlimitedRecurring: true }
        const id = newNumericId()
        const outTx: Tx = { ...base, id, accountId: from, type: 'OUT', note: n || 'Transfer keluar' }
        const inTx: Tx = { ...base, id: id + 1, accountId: to, type: 'IN', note: n || 'Transfer masuk' }
        write([outTx, inTx].map((t) => ({ kind: 'set', col: 'transactions', id: t.id, data: txDoc(t) }) as Op))
        return OK
      },

      /** Setor/tarik kantong — sama dengan MainViewModel.movePocket. */
      movePocket(pocket: Pocket, accountId: number, amount: number, deposit: boolean): Result {
        const a = activeAccount(accountId)
        if (!a) return fail('Rekening tidak ditemukan')
        const c = checkAmount(amount)
        if (!c.ok) return c
        const txs = dataRef.current.txs
        if (deposit && amount > accountBalance(a, txs)) return fail('Saldo rekening tidak cukup')
        if (!deposit && amount > pocketBalance(pocket.id, txs)) return fail('Saldo kantong tidak cukup')
        const tx: Tx = {
          id: newNumericId(), accountId, categoryId: 'tf', amount: Math.round(amount), type: deposit ? 'OUT' : 'IN',
          note: (deposit ? 'Setor ke ' : 'Tarik dari ') + pocket.name, date: Date.now(), pocketId: pocket.id, isTransfer: true,
          transferId: null, isRecurring: false, recurringFrequency: null, nextRecurringDate: null, isUnlimitedRecurring: true,
        }
        write([{ kind: 'set', col: 'transactions', id: tx.id, data: txDoc(tx) }])
        return OK
      },

      addPocket(name: string, goal: number): Result {
        const n = name.trim()
        const existing = dataRef.current.pockets
        if (!n) return fail('Nama kantong wajib diisi')
        if (existing.some((p) => p.name.toLowerCase() === n.toLowerCase())) return fail('Nama kantong sudah dipakai')
        if (goal < 0 || goal > 1e14) return fail('Target tidak valid')
        const palette = [0xff2dd4bf, 0xfffbbf24, 0xffa78bfa, 0xff5aa9f0, 0xfff87171]
        const p: Pocket = { id: newNumericId(), name: n, goal: Math.round(goal), color: palette[existing.length % palette.length] }
        write([{ kind: 'set', col: 'pockets', id: p.id, data: pocketDoc(p) }])
        return OK
      },

      addAccount(name: string, initial: number, type: string): Result {
        const n = name.trim()
        const c = checkName('Nama rekening', n, dataRef.current.accounts.map((a) => a.name))
        if (!c.ok) return c
        if (initial < 0 || initial > 1e14) return fail('Saldo awal tidak valid')
        const a: Account = { id: newNumericId(), name: n, initialBalance: Math.round(initial), isArchived: false, type }
        write([{ kind: 'set', col: 'accounts', id: a.id, data: accountDoc(a) }])
        return OK
      },

      updateAccount(old: Account, name: string, initial: number, type: string): Result {
        const n = name.trim()
        const c = checkName('Nama rekening', n, dataRef.current.accounts.filter((a) => a.id !== old.id).map((a) => a.name))
        if (!c.ok) return c
        if (initial < 0 || initial > 1e14) return fail('Saldo awal tidak valid')
        const a: Account = { ...old, name: n, initialBalance: Math.round(initial), type }
        write([{ kind: 'set', col: 'accounts', id: a.id, data: accountDoc(a) }])
        return OK
      },

      setAccountArchived(a: Account, archived: boolean): Result {
        if (archived) {
          const active = dataRef.current.accounts.filter((x) => !x.isArchived).length
          if (active <= 1) return fail('Minimal harus ada satu rekening aktif')
          if (accountBalance(a, dataRef.current.txs) !== 0) return fail('Hanya rekening bersaldo Rp 0 yang bisa diarsipkan')
        }
        write([{ kind: 'set', col: 'accounts', id: a.id, data: accountDoc({ ...a, isArchived: archived }) }])
        return OK
      },

      renameWallet(name: string): Result {
        const n = name.trim().slice(0, 30)
        if (!n) return fail('Nama dompet wajib diisi')
        write([{ kind: 'profile', data: { walletName: n, updatedAt: Date.now() } }])
        return OK
      },

      /** Batas pengeluaran bulanan keseluruhan (null/0 = hapus). */
      setGlobalLimit(amount: number | null): Result {
        const existing = dataRef.current.limits.find((l) => l.categoryId == null)
        if (!amount || amount <= 0) {
          if (existing) write([{ kind: 'del', col: 'spend_limits', id: existing.id }])
          return OK
        }
        if (amount > 1e14) return fail('Nominal tidak valid')
        const l = { id: existing?.id ?? newNumericId(), categoryId: null, monthlyLimit: Math.round(amount), periodMonth: existing?.periodMonth ?? '' }
        write([{ kind: 'set', col: 'spend_limits', id: l.id, data: limitDoc(l) }])
        return OK
      },

      setCategoryLimit(catId: string, amount: number | null): Result {
        const existing = dataRef.current.limits.find((l) => l.categoryId === catId)
        if (!amount || amount <= 0) {
          if (existing) write([{ kind: 'del', col: 'spend_limits', id: existing.id }])
          return OK
        }
        if (amount > 1e14) return fail('Nominal tidak valid')
        const l = { id: existing?.id ?? newNumericId(), categoryId: catId, monthlyLimit: Math.round(amount), periodMonth: existing?.periodMonth ?? '' }
        write([{ kind: 'set', col: 'spend_limits', id: l.id, data: limitDoc(l) }])
        return OK
      },
    }
  }, [backend])

  return { data, ready, sync, actions }
}

export type WalletActions = ReturnType<typeof useWallet>['actions']
