import { createClient, type SupabaseClient } from '@supabase/supabase-js'

const env = import.meta.env

/**
 * Proyek Supabase DRACK. URL proyek dan kunci "publishable" memang dirancang untuk dipakai di aplikasi
 * (akses data dibatasi Row Level Security, lihat supabase/migrations). Kunci secret TIDAK PERNAH ada di sini.
 * Isi VITE_SUPABASE_URL kosong untuk mode demo (data contoh di peramban).
 */
const DEFAULT_URL = 'https://tpiuiwaxlihmhyfwvkcr.supabase.co'
const DEFAULT_KEY = 'sb_publishable_aZXKuOmWTj31jNiy1duCTA_5pnPf4jt'

export const SUPABASE_URL = ((env.VITE_SUPABASE_URL as string | undefined) ?? DEFAULT_URL).replace(/\/+$/, '')
const SUPABASE_KEY = (env.VITE_SUPABASE_PUBLISHABLE_KEY as string | undefined) || DEFAULT_KEY

export const isBackendConfigured = Boolean(SUPABASE_URL)

/** "Ingat saya": sesi di localStorage (bertahan) atau sessionStorage (hilang saat tab ditutup). */
const REMEMBER = 'drack_remember'
export const setRemember = (on: boolean) => { try { localStorage.setItem(REMEMBER, on ? '1' : '0') } catch { /* abaikan */ } }
const store = () => { try { return localStorage.getItem(REMEMBER) === '0' ? sessionStorage : localStorage } catch { return sessionStorage } }
const authStorage = {
  getItem: (k: string) => { try { return localStorage.getItem(k) ?? sessionStorage.getItem(k) } catch { return null } },
  setItem: (k: string, v: string) => { try { const s = store(); (s === localStorage ? sessionStorage : localStorage).removeItem(k); s.setItem(k, v) } catch { /* penuh */ } },
  removeItem: (k: string) => { try { localStorage.removeItem(k); sessionStorage.removeItem(k) } catch { /* abaikan */ } },
}

export const supabase: SupabaseClient | null = isBackendConfigured
  ? createClient(SUPABASE_URL, SUPABASE_KEY, {
    auth: { storage: authStorage, persistSession: true, autoRefreshToken: true, detectSessionInUrl: true, flowType: 'implicit' }, // implicit: tautan reset dari email bisa dibuka di browser/perangkat lain
    realtime: { params: { eventsPerSecond: 20 } },
  })
  : null

/** Pendaftaran wajib verifikasi email dengan kode OTP 6 digit (Supabase Auth). */
export const EMAIL_OTP_ENABLED = isBackendConfigured
