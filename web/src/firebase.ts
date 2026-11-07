import { initializeApp, type FirebaseApp } from 'firebase/app'
import { browserLocalPersistence, browserSessionPersistence, indexedDBLocalPersistence, initializeAuth, type Auth } from 'firebase/auth'
import {
  initializeFirestore,
  memoryLocalCache,
  persistentLocalCache,
  persistentMultipleTabManager,
  type Firestore,
} from 'firebase/firestore'
import { initializeAppCheck, ReCaptchaEnterpriseProvider, ReCaptchaV3Provider } from 'firebase/app-check'

const env = import.meta.env

export const firebaseConfig = {
  apiKey: env.VITE_FIREBASE_API_KEY as string | undefined,
  authDomain: env.VITE_FIREBASE_AUTH_DOMAIN as string | undefined,
  projectId: env.VITE_FIREBASE_PROJECT_ID as string | undefined,
  appId: env.VITE_FIREBASE_APP_ID as string | undefined,
  storageBucket: (env.VITE_FIREBASE_STORAGE_BUCKET as string | undefined) || undefined,
  messagingSenderId: (env.VITE_FIREBASE_MESSAGING_SENDER_ID as string | undefined) || undefined,
}

/** Database Firestore bernama yang sama dengan aplikasi Android (firebase_applet_config.xml). */
export const FIRESTORE_DB_ID =
  (env.VITE_FIRESTORE_DATABASE_ID as string | undefined) || 'ai-studio-android-finease-69036a8f-8edd-4c3e-97ca-8ebbddd8e537'

/** true bila konfigurasi Firebase web sudah diisi di .env. */
export const isFirebaseConfigured = Boolean(firebaseConfig.apiKey && firebaseConfig.projectId && firebaseConfig.appId)

let app: FirebaseApp | null = null
let auth: Auth | null = null
let db: Firestore | null = null

if (isFirebaseConfigured) {
  app = initializeApp(firebaseConfig)
  // App Check (wajib untuk Klepon/Gemini di project ini). reCAPTCHA v3 gratis; Enterprise opsional.
  const enterpriseKey = env.VITE_RECAPTCHA_ENTERPRISE_SITE_KEY as string | undefined
  const v3Key = env.VITE_RECAPTCHA_V3_SITE_KEY as string | undefined
  if (enterpriseKey || v3Key) {
    try {
      initializeAppCheck(app, {
        provider: enterpriseKey ? new ReCaptchaEnterpriseProvider(enterpriseKey) : new ReCaptchaV3Provider(v3Key!),
        isTokenAutoRefreshEnabled: true,
      })
    } catch (e) {
      console.warn('App Check gagal diinisialisasi', e)
    }
  }
  // Hanya email + kata sandi (tanpa popup/redirect Google): tidak memuat iframe/skrip pihak ketiga,
  // sehingga Content-Security-Policy bisa lebih ketat.
  auth = initializeAuth(app, { persistence: [indexedDBLocalPersistence, browserLocalPersistence, browserSessionPersistence] })
  try {
    // Cache offline + sinkron antar-tab: perubahan tetap tersimpan saat koneksi putus.
    db = initializeFirestore(app, { localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }) }, FIRESTORE_DB_ID)
  } catch (e) {
    console.warn('Cache offline tidak tersedia, memakai cache memori', e)
    db = initializeFirestore(app, { localCache: memoryLocalCache() }, FIRESTORE_DB_ID)
  }
}

/** true bila App Check aktif di web (diperlukan untuk Klepon AI). */
export const hasAppCheck = Boolean(env.VITE_RECAPTCHA_ENTERPRISE_SITE_KEY || env.VITE_RECAPTCHA_V3_SITE_KEY)

export { app, auth, db }

/** Alamat Worker OTP (Cloudflare, lihat otp-worker/). Kosong = verifikasi OTP nonaktif. */
export const OTP_API_URL = ((env.VITE_OTP_API_URL as string | undefined) || '').replace(/\/+$/, '')
/** Verifikasi email dengan OTP (Resend) aktif bila alamat Worker diisi. */
export const EMAIL_OTP_ENABLED = Boolean(OTP_API_URL)
/**
 * Akun yang dibuat sejak tanggal ini WAJIB verifikasi OTP sebelum memakai dasbor (pendaftaran baru).
 * Akun lama yang belum terverifikasi tetap bisa masuk dan dapat memverifikasi dari halaman Akun.
 */
export const OTP_REQUIRED_SINCE = Date.parse('2026-11-07T00:00:00+07:00')
