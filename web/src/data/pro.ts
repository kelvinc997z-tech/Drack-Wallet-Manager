import { useEffect, useSyncExternalStore } from 'react'
import { supabase } from '../supabase'

/** Status DRACK Pro akun aktif (RPC my_pro, migrasi 0010). Satu store bersama + cache per akun di localStorage. */
export interface ProState { pro: boolean; source: string | null; code: string; loaded: boolean }

/** Batas akun Gratis (sama dengan Pro.FREE_* di Android). */
export const FREE_ACCOUNTS = 3
export const FREE_POCKETS = 2

/** Harga Pro: promo Rp 99.000 s.d. 27 Des 2026 23:59 WIB, lalu Rp 129.000 (sama dengan migrasi 0011 & Pro.kt). */
export const PROMO_END = Date.parse('2026-12-28T00:00:00+07:00')
export const NORMAL_PRICE = 'Rp 129.000'
export const isPromo = (now = Date.now()) => now < PROMO_END
export const proPrice = (now = Date.now()) => (isPromo(now) ? 'Rp 99.000' : NORMAL_PRICE)

let st: ProState = { pro: false, source: null, code: '', loaded: false }
let uid: string | null = null
const subs = new Set<() => void>()
const set = (p: Partial<ProState>) => { st = { ...st, ...p }; subs.forEach((f) => f()) }
const key = (u: string) => 'drack_pro_' + u

export async function refreshPro() {
  if (!supabase || !uid) return
  const u = uid
  const { data, error } = await supabase.rpc('my_pro')
  if (u !== uid) return
  if (error || !data) {
    // shortcut: gagal memuat & belum ada cache → anggap Pro agar pembeli/early adopter tidak terkunci karena jaringan;
    // penguncian ini hanya di klien (kuota Klepon tetap dijaga server). Upgrade: cek di server bila ada fitur Pro berbiaya.
    if (!st.loaded) set({ pro: true, loaded: true })
    return
  }
  const d = data as { pro: boolean; source: string | null; code: string }
  set({ pro: !!d.pro, source: d.source, code: d.code, loaded: true })
  try { localStorage.setItem(key(u), JSON.stringify(d)) } catch { /* penuh */ }
}

export function usePro(userId: string | null, demo: boolean): ProState {
  useEffect(() => {
    if (demo) { uid = null; set({ pro: true, source: 'demo', code: '', loaded: true }); return }
    if (!userId || userId === uid) return
    uid = userId
    let cached: ProState | null = null
    try { const c = JSON.parse(localStorage.getItem(key(userId)) ?? 'null'); if (c) cached = { ...c, loaded: true } } catch { /* abaikan */ }
    set(cached ?? { pro: false, source: null, code: '', loaded: false })
    void refreshPro()
  }, [userId, demo])
  return useSyncExternalStore((f) => { subs.add(f); return () => { subs.delete(f) } }, () => st)
}

/** Akses status tanpa memicu pemuatan (komponen di bawah App). */
export const useProState = () => useSyncExternalStore((f) => { subs.add(f); return () => { subs.delete(f) } }, () => st)
