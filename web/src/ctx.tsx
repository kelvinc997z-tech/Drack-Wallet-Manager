import { createContext, useContext } from 'react'
import type { Category, Tx, TxType, WalletData } from './types'
import type { SyncState } from './data/backend'
import type { WalletActions } from './data/useWallet'
import type { Wealth } from './ledger'

export type View = 'home' | 'list' | 'planner' | 'pie' | 'wallet' | 'debts' | 'couple' | 'defi' | 'settings'

export interface Notice { id: number; message: string; tone: 'ok' | 'err' | 'info'; action?: { label: string; run: () => void } }

export interface AppUser { uid: string; email: string | null; displayName: string | null; emailVerified: boolean; demo: boolean; createdAt?: number }

export interface AppCtxValue {
  user: AppUser
  data: WalletData
  ready: boolean
  sync: SyncState
  actions: WalletActions
  categories: Category[]
  categoryOf: (id: string) => Category
  wealth: Wealth
  view: View
  setView: (v: View) => void
  search: string
  setSearch: (s: string) => void
  notify: (message: string, tone?: Notice['tone'], action?: Notice['action']) => void
  openTx: (opts?: { type?: TxType | 'TF'; edit?: Tx; accountId?: number }) => void
  openExport: (preset?: { txs?: Tx[]; label?: string }) => void
  confirmDelete: (t: Tx) => void
  /** Buka verifikasi email dengan OTP (akun yang belum terverifikasi). */
  openVerifyEmail: () => void
  /** Ubah nama panggilan di profil akun (dipakai di sapaan Ringkasan). */
  updateDisplayName: (name: string) => Promise<{ ok: true } | { ok: false; message: string }>
  dark: boolean
  toggleTheme: (e?: { clientX: number; clientY: number }) => void
  signOut: () => void | Promise<void>
  /** Akun DRACK Pro (atau early adopter / demo). */
  pro: boolean
  /** true bila boleh; selain itu buka pop-up upgrade untuk [feature] dan kembalikan false. */
  requirePro: (feature: string) => boolean
}

export const AppCtx = createContext<AppCtxValue | null>(null)
export const useApp = () => {
  const v = useContext(AppCtx)
  if (!v) throw new Error('AppCtx belum tersedia')
  return v
}
