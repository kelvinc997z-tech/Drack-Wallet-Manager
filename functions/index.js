// Cloud Functions DRACK Wallet — verifikasi email pendaftaran dengan OTP yang dikirim lewat Resend.
//
// requestEmailOtp : membuat kode 6 digit, menyimpan HANYA hash-nya di otp_codes/{uid} (tidak bisa dibaca/ditulis
//                   klien), lalu mengirim email lewat API Resend.
// verifyEmailOtp  : mencocokkan kode di server; bila benar, akun ditandai emailVerified = true lewat Admin SDK.
//
// Rahasia: RESEND_API_KEY (Secret Manager). Parameter: MAIL_FROM (alamat di domain yang sudah diverifikasi di Resend).
import { setGlobalOptions } from 'firebase-functions/v2'
import { HttpsError, onCall } from 'firebase-functions/v2/https'
import { defineSecret, defineString } from 'firebase-functions/params'
import { logger } from 'firebase-functions'
import { initializeApp } from 'firebase-admin/app'
import { getAuth } from 'firebase-admin/auth'
import { getFirestore } from 'firebase-admin/firestore'
import { checkCode, isCode, MAX_ATTEMPTS, newCode, nextOtpDoc, otpEmail, sendBlocked } from './otp.js'

const REGION = 'asia-southeast1'
setGlobalOptions({ region: REGION, maxInstances: 10 })

const RESEND_API_KEY = defineSecret('RESEND_API_KEY')
const MAIL_FROM = defineString('MAIL_FROM', { default: 'DRACK Wallet <no-reply@drack.site>', description: 'Pengirim email OTP (domain terverifikasi di Resend)' })
const DATABASE_ID = 'ai-studio-android-finease-69036a8f-8edd-4c3e-97ca-8ebbddd8e537'

initializeApp()
const db = getFirestore(DATABASE_ID)
const otpRef = (uid) => db.collection('otp_codes').doc(uid)

function requireEmailUser(request) {
  const a = request.auth
  if (!a) throw new HttpsError('unauthenticated', 'Silakan masuk terlebih dahulu.')
  const email = a.token.email
  if (!email) throw new HttpsError('failed-precondition', 'Akun ini tidak memiliki email.')
  return { uid: a.uid, email }
}

async function sendWithResend(to, code, idempotencyKey) {
  const { subject, html, text } = otpEmail(code)
  const res = await fetch('https://api.resend.com/emails', {
    method: 'POST',
    headers: { Authorization: `Bearer ${RESEND_API_KEY.value()}`, 'Content-Type': 'application/json', 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify({ from: MAIL_FROM.value(), to: [to], subject, html, text }),
  })
  if (!res.ok) {
    const body = await res.text().catch(() => '')
    logger.error('Resend menolak email OTP', { status: res.status, body: body.slice(0, 500) })
    throw new HttpsError('unavailable', 'Email verifikasi gagal dikirim. Coba lagi beberapa saat lagi.')
  }
  return (await res.json().catch(() => ({}))).id ?? null
}

export const requestEmailOtp = onCall({ secrets: [RESEND_API_KEY], timeoutSeconds: 30 }, async (request) => {
  const { uid, email } = requireEmailUser(request)
  const user = await getAuth().getUser(uid)
  if (user.emailVerified) return { alreadyVerified: true, email }

  const now = Date.now()
  const code = newCode()
  // Transaksi: jeda kirim ulang & batas per jam tidak bisa diakali dengan permintaan paralel
  const sentAt = await db.runTransaction(async (tx) => {
    const snap = await tx.get(otpRef(uid))
    const prev = snap.exists ? snap.data() : null
    const blocked = sendBlocked(prev, now)
    if (blocked) {
      throw new HttpsError('resource-exhausted', blocked.reason === 'cooldown'
        ? `Tunggu ${blocked.retryAfterS} detik sebelum meminta kode baru.`
        : 'Terlalu banyak permintaan kode. Coba lagi dalam satu jam.', { retryAfterS: blocked.retryAfterS })
    }
    tx.set(otpRef(uid), { ...nextOtpDoc(prev, code, now), email })
    return now
  })
  const id = await sendWithResend(email, code, `otp-${uid}-${sentAt}`)
  logger.info('OTP dikirim', { uid, resendId: id })
  return { sent: true, email, expiresInS: 600, cooldownS: 60 }
})

export const verifyEmailOtp = onCall({ timeoutSeconds: 30 }, async (request) => {
  const { uid, email } = requireEmailUser(request)
  const code = request.data?.code
  if (!isCode(code)) throw new HttpsError('invalid-argument', 'Kode harus 6 digit angka.')

  const now = Date.now()
  const result = await db.runTransaction(async (tx) => {
    const snap = await tx.get(otpRef(uid))
    const doc = snap.exists ? snap.data() : null
    // Kode hanya berlaku untuk email yang sama dengan saat dikirim
    const r = doc && doc.email !== email ? 'expired' : checkCode(doc, code, now)
    if (r === 'wrong') {
      const attempts = (doc.attempts ?? 0) + 1
      tx.update(otpRef(uid), { attempts })
      return { r, attemptsLeft: Math.max(0, MAX_ATTEMPTS - attempts) }
    }
    if (r === 'ok') tx.update(otpRef(uid), { used: true, verifiedAt: now })
    return { r }
  })

  switch (result.r) {
    case 'ok':
      await getAuth().updateUser(uid, { emailVerified: true })
      await db.collection('users').doc(uid).set({ email, emailOtpVerified: true, emailOtpVerifiedAt: now }, { merge: true })
      logger.info('Email terverifikasi lewat OTP', { uid })
      return { verified: true }
    case 'wrong':
      return { verified: false, reason: 'wrong', attemptsLeft: result.attemptsLeft }
    case 'locked':
      return { verified: false, reason: 'locked' }
    default:
      return { verified: false, reason: 'expired' }
  }
})
