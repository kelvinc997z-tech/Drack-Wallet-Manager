// Tes aturan keamanan Firestore DRACK Wallet dengan Firestore Emulator resmi.
// Jalankan: npm install && npm test   (butuh Java 21)
import { readFileSync } from 'node:fs'
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing'
import { doc, setDoc, getDoc, getDocs, updateDoc, deleteDoc, collection, query, where, serverTimestamp, writeBatch, arrayUnion } from 'firebase/firestore'

const env = await initializeTestEnvironment({
  projectId: 'demo-drack',
  firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 },
})

let passed = 0, failed = 0
async function t(name, fn) {
  try { await fn(); passed++; console.log('  ✓', name) } catch (e) { failed++; console.log('  ✗', name, '\n     ', e.message.split('\n')[0]) }
}

const alice = env.authenticatedContext('alice', { email: 'alice@contoh.com', email_verified: false }).firestore()
const bob = env.authenticatedContext('bob', { email: 'bob@contoh.com' }).firestore()
const carol = env.authenticatedContext('carol', { email: 'carol@contoh.com' }).firestore()
const anon = env.unauthenticatedContext().firestore()

// Bentuk dokumen persis seperti CloudSync.kt (Android) / web/src/data/parse.ts
const tx = (id, extra = {}) => ({ id, accountId: 1730000000000001, categoryId: 'food', amount: 45000, type: 'OUT', note: 'Makan siang',
  date: 1762400000000, pocketId: null, isTransfer: false, transferId: null, isRecurring: false, recurringFrequency: null,
  nextRecurringDate: null, isUnlimitedRecurring: true, ...extra })
const OTP_HTML_1 = '<div style="font-family:Arial,sans-serif;max-width:420px;margin:auto;padding:24px;background:#0E1A2E;border-radius:18px;color:#ffffff"><h2 style="margin:0 0 8px">DRACK Wallet</h2><p style="color:#C3D3E6">Gunakan kode berikut untuk memverifikasi email Anda:</p><div style="font-size:32px;letter-spacing:10px;font-weight:bold;text-align:center;padding:16px;background:#14263F;border-radius:14px;color:#5BE6A8">'
const OTP_HTML_2 = '</div><p style="color:#C3D3E6;font-size:12px">Berlaku 10 menit. Jangan bagikan kode ini kepada siapa pun, termasuk yang mengaku dari DRACK Wallet. Abaikan email ini bila Anda tidak mendaftar.</p></div>'
const otpMail = (to, code) => ({ to, message: { subject: 'Kode Verifikasi DRACK Wallet: ' + code, html: OTP_HTML_1 + code + OTP_HTML_2 } })

console.log('\nData keuangan (users/{uid}/…)')
await t('pemilik menulis transaksi (format Android/web)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/transactions/1730000000000123'), tx(1730000000000123))))
await t('transfer dengan pocketId & transferId', () => assertSucceeds(setDoc(doc(alice, 'users/alice/transactions/1730000000000124'), tx(1730000000000124, { categoryId: 'tf', type: 'IN', pocketId: 1730000000000999, isTransfer: true, transferId: 'tf_ab12cd34' }))))
await t('menolak field tak dikenal', () => assertFails(setDoc(doc(alice, 'users/alice/transactions/1730000000000125'), tx(1730000000000125, { isAdmin: true }))))
await t('menolak nominal negatif', () => assertFails(setDoc(doc(alice, 'users/alice/transactions/1730000000000126'), tx(1730000000000126, { amount: -5 }))))
await t('menolak nominal > 100 triliun', () => assertFails(setDoc(doc(alice, 'users/alice/transactions/1730000000000127'), tx(1730000000000127, { amount: 100000000000001 }))))
await t('menolak tipe selain IN/OUT', () => assertFails(setDoc(doc(alice, 'users/alice/transactions/1730000000000128'), tx(1730000000000128, { type: 'STEAL' }))))
await t('menolak ID dokumen ≠ field id', () => assertFails(setDoc(doc(alice, 'users/alice/transactions/999'), tx(1730000000000129))))
await t('menolak catatan > 1000 karakter', () => assertFails(setDoc(doc(alice, 'users/alice/transactions/1730000000000130'), tx(1730000000000130, { note: 'x'.repeat(1001) }))))
await t('orang lain tidak bisa membaca', () => assertFails(getDoc(doc(bob, 'users/alice/transactions/1730000000000123'))))
await t('orang lain tidak bisa menulis', () => assertFails(setDoc(doc(bob, 'users/alice/transactions/1730000000000131'), tx(1730000000000131))))
await t('tanpa login ditolak', () => assertFails(getDoc(doc(anon, 'users/alice/transactions/1730000000000123'))))
await t('pemilik menghapus transaksi', () => assertSucceeds(deleteDoc(doc(alice, 'users/alice/transactions/1730000000000124'))))
await t('rekening', () => assertSucceeds(setDoc(doc(alice, 'users/alice/accounts/1730000000000001'), { id: 1730000000000001, name: 'Bank Utama', initialBalance: 0, isArchived: false, type: 'BANK' })))
await t('rekening dengan ikon pilihan', () => assertSucceeds(setDoc(doc(alice, 'users/alice/accounts/1730000000000002'), { id: 1730000000000002, name: 'Dompet', initialBalance: 0, isArchived: false, type: 'TUNAI', icon: '👛' })))
await t('menolak ikon rekening > 16 karakter', () => assertFails(setDoc(doc(alice, 'users/alice/accounts/1730000000000003'), { id: 1730000000000003, name: 'X', initialBalance: 0, icon: 'x'.repeat(17) })))
await t('kantong dengan ikon pilihan', () => assertSucceeds(setDoc(doc(alice, 'users/alice/pockets/1730000000000998'), { id: 1730000000000998, name: 'Liburan', goal: 5000000, color: 4281193663, icon: '✈️' })))
await t('menolak ikon kantong bukan teks', () => assertFails(setDoc(doc(alice, 'users/alice/pockets/1730000000000997'), { id: 1730000000000997, name: 'X', goal: 0, color: 4281193663, icon: 5 })))
await t('kategori (warna ARGB)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/categories/food'), { id: 'food', name: 'Makan', color: 4294472049, isIncome: false, isArchived: false, sortOrder: 0, icon: '🍔' })))
await t('subkategori', () => assertSucceeds(setDoc(doc(alice, 'users/alice/subcategories/sub_food_1'), { id: 'sub_food_1', parentCategoryId: 'food', name: 'Sarapan', isArchived: false, sortOrder: 0 })))
await t('subkategori dengan ikon pilihan', () => assertSucceeds(setDoc(doc(alice, 'users/alice/subcategories/sub_food_ab12cd34'), { id: 'sub_food_ab12cd34', parentCategoryId: 'food', name: 'Kopi', isArchived: false, sortOrder: 4, icon: '☕' })))
await t('menolak ikon subkategori > 16 karakter', () => assertFails(setDoc(doc(alice, 'users/alice/subcategories/sub_food_x'), { id: 'sub_food_x', parentCategoryId: 'food', name: 'X', icon: 'x'.repeat(17) })))
await t('batas pengeluaran subkategori (categoryId = ID subkategori)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/spend_limits/1730000000000778'), { id: 1730000000000778, categoryId: 'sub_food_ab12cd34', monthlyLimit: 300000, periodMonth: '' })))
await t('kantong', () => assertSucceeds(setDoc(doc(alice, 'users/alice/pockets/1730000000000999'), { id: 1730000000000999, name: 'Dana Darurat', goal: 3000000, color: 4281193663 })))
await t('batas pengeluaran global (categoryId null)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/spend_limits/1730000000000777'), { id: 1730000000000777, categoryId: null, monthlyLimit: 4000000, periodMonth: '' })))
await t('pengingat pembayaran', () => assertSucceeds(setDoc(doc(alice, 'users/alice/payment_reminders/1730000000000555'), { id: 1730000000000555, title: 'Listrik', amount: 300000, categoryId: 'bill', frequency: 'MONTHLY', dayOfWeek: 1, dayOfMonth: 5, timeHour: 9, timeMinute: 0, isEnabled: true, linkedTxId: null, notes: '' })))
await t('pengingat jam 25 ditolak', () => assertFails(setDoc(doc(alice, 'users/alice/payment_reminders/1730000000000556'), { id: 1730000000000556, title: 'X', amount: 1, timeHour: 25 })))
const debt = (id, extra = {}) => ({ id, type: 'DEBT', personName: 'Budi', amount: 250000, accountId: 1730000000000001, date: 1762400000000,
  dueDate: null, note: 'Patungan', isSettled: false, settledAt: null, recordToBalance: true, linkedTxId: 1730000000000200, settleTxId: null, ...extra })
await t('utang (format Android)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/debts/1730000000000300'), debt(1730000000000300))))
await t('piutang lunas tanpa rekening', () => assertSucceeds(setDoc(doc(alice, 'users/alice/debts/1730000000000301'), debt(1730000000000301, { type: 'LEND', accountId: null, recordToBalance: false, linkedTxId: null, isSettled: true, settledAt: 1762500000000, dueDate: 1762600000000 }))))
await t('menolak jenis utang tak dikenal', () => assertFails(setDoc(doc(alice, 'users/alice/debts/1730000000000302'), debt(1730000000000302, { type: 'GIFT' }))))
await t('menolak nominal utang 0', () => assertFails(setDoc(doc(alice, 'users/alice/debts/1730000000000303'), debt(1730000000000303, { amount: 0 }))))
await t('menolak nama kosong', () => assertFails(setDoc(doc(alice, 'users/alice/debts/1730000000000304'), debt(1730000000000304, { personName: '' }))))
await t('menolak field tak dikenal di utang', () => assertFails(setDoc(doc(alice, 'users/alice/debts/1730000000000305'), debt(1730000000000305, { interest: 5 }))))
await t('menolak ID dokumen utang ≠ field id', () => assertFails(setDoc(doc(alice, 'users/alice/debts/999'), debt(1730000000000306))))
await t('orang lain tidak bisa membaca utang', () => assertFails(getDoc(doc(bob, 'users/alice/debts/1730000000000300'))))
await t('orang lain tidak bisa menulis utang', () => assertFails(setDoc(doc(bob, 'users/alice/debts/1730000000000307'), debt(1730000000000307))))
const entry = (id, o = {}) => ({ id, debtId: 1730000000000300, kind: 'PAY', amount: 50000, accountId: 1730000000000001, date: 1762500000000, note: '', txId: null, ...o })
await t('cicilan utang (format Android)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/debt_entries/1730000000000400'), entry(1730000000000400))))
await t('penambahan utang dengan transaksi', () => assertSucceeds(setDoc(doc(alice, 'users/alice/debt_entries/1730000000000401'), entry(1730000000000401, { kind: 'ADD', txId: 1730000000000999, note: 'tambah' }))))
await t('menolak jenis entri tak dikenal', () => assertFails(setDoc(doc(alice, 'users/alice/debt_entries/1730000000000402'), entry(1730000000000402, { kind: 'GIFT' }))))
await t('menolak nominal entri 0', () => assertFails(setDoc(doc(alice, 'users/alice/debt_entries/1730000000000403'), entry(1730000000000403, { amount: 0 }))))
await t('menolak field tak dikenal di entri', () => assertFails(setDoc(doc(alice, 'users/alice/debt_entries/1730000000000404'), entry(1730000000000404, { bunga: 1 }))))
await t('orang lain tidak bisa menulis entri', () => assertFails(setDoc(doc(bob, 'users/alice/debt_entries/1730000000000405'), entry(1730000000000405))))
await t('orang lain tidak bisa membaca entri', () => assertFails(getDoc(doc(bob, 'users/alice/debt_entries/1730000000000400'))))
await t('pemilik menghapus entri', () => assertSucceeds(deleteDoc(doc(alice, 'users/alice/debt_entries/1730000000000401'))))
await t('pemilik menghapus utang', () => assertSucceeds(deleteDoc(doc(alice, 'users/alice/debts/1730000000000301'))))
await t('koleksi tak dikenal ditolak', () => assertFails(setDoc(doc(alice, 'users/alice/secrets/x'), { a: 1 })))

console.log('\nCadangan Cloud (users/{uid}/backups/…)')
const BK = '1762500000000_ab12cd34'
const bkMeta = (extra = {}) => ({ id: BK, createdAt: serverTimestamp(), device: 'Samsung SM-A556E', schema: 2, format: 'gzip-base64',
  sizeBytes: 123456, parts: 1, accounts: 2, pockets: 1, categories: 12, transactions: 340, sha256: 'a'.repeat(64), ...extra })
await t('pemilik menulis bagian cadangan', () => assertSucceeds(setDoc(doc(alice, `users/alice/backups/${BK}/parts/0`), { index: 0, data: 'H4sI' + 'A'.repeat(1000) })))
await t('pemilik menulis ringkasan cadangan', () => assertSucceeds(setDoc(doc(alice, `users/alice/backups/${BK}`), bkMeta())))
await t('pemilik membaca daftar cadangan', () => assertSucceeds(getDocs(collection(alice, 'users/alice/backups'))))
await t('pemilik membaca bagian cadangan', () => assertSucceeds(getDoc(doc(alice, `users/alice/backups/${BK}/parts/0`))))
await t('cadangan tidak bisa diubah', () => assertFails(updateDoc(doc(alice, `users/alice/backups/${BK}`), { transactions: 1 })))
await t('bagian cadangan tidak bisa ditimpa', () => assertFails(setDoc(doc(alice, `users/alice/backups/${BK}/parts/0`), { index: 0, data: 'X' })))
await t('orang lain tidak bisa membaca cadangan', () => assertFails(getDoc(doc(bob, `users/alice/backups/${BK}/parts/0`))))
await t('orang lain tidak bisa menulis cadangan', () => assertFails(setDoc(doc(bob, 'users/alice/backups/1762500000001_zz'), bkMeta({ id: '1762500000001_zz' }))))
await t('menolak createdAt dari HP (harus waktu server)', () => assertFails(setDoc(doc(alice, 'users/alice/backups/1762500000002_cc'), bkMeta({ id: '1762500000002_cc', createdAt: new Date() }))))
await t('menolak field tak dikenal di cadangan', () => assertFails(setDoc(doc(alice, 'users/alice/backups/1762500000003_dd'), bkMeta({ id: '1762500000003_dd', shared: true }))))
await t('menolak bagian > 800 rb karakter', () => assertFails(setDoc(doc(alice, 'users/alice/backups/1762500000004_ee/parts/0'), { index: 0, data: 'A'.repeat(800001) })))
await t('menolak nomor bagian tidak cocok', () => assertFails(setDoc(doc(alice, 'users/alice/backups/1762500000004_ee/parts/1'), { index: 2, data: 'A' })))
await t('pemilik menghapus cadangan', () => assertSucceeds(deleteDoc(doc(alice, `users/alice/backups/${BK}`))))

console.log('\nProfil (users/{uid})')
await t('nama dompet dari HP/web (merge)', () => assertSucceeds(setDoc(doc(alice, 'users/alice'), { walletName: 'Dompet Alice', updatedAt: Date.now() }, { merge: true })))
await t('profil pasangan (serverTimestamp)', () => assertSucceeds(setDoc(doc(alice, 'users/alice'), { userId: 'alice', name: 'Alice', email: 'alice@contoh.com', coupleId: null, role: 'Istri', createdAt: serverTimestamp(), updatedAt: serverTimestamp() }, { merge: true })))
await t('profil akun saat daftar (seperti aplikasi)', () => assertSucceeds(setDoc(doc(alice, 'users/alice'), { userId: 'alice', email: 'alice@contoh.com', name: 'Alice', createdAt: serverTimestamp(), updatedAt: serverTimestamp() }, { merge: true })))
await t('profil akun saat masuk (merge email & updatedAt)', () => assertSucceeds(setDoc(doc(alice, 'users/alice'), { userId: 'alice', email: 'alice@contoh.com', updatedAt: serverTimestamp() }, { merge: true })))
await t('menolak field tak dikenal di profil', () => assertFails(setDoc(doc(alice, 'users/alice'), { isAdmin: true }, { merge: true })))
await t('menolak userId milik orang lain', () => assertFails(setDoc(doc(alice, 'users/alice'), { userId: 'bob' }, { merge: true })))
await t('profil orang lain tidak bisa dibaca', () => assertFails(getDoc(doc(bob, 'users/alice'))))
await t('daftar semua pengguna ditolak', () => assertFails(getDocs(collection(bob, 'users'))))

console.log('\nOTP & antrean email')
await t('membuat OTP (stempel waktu server)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/private/emailOtp'), { codeHash: 'h'.repeat(64), salt: 's'.repeat(32), expiresAt: Date.now() + 600000, attempts: 0, createdAt: serverTimestamp(), used: false })))
const otpSnap = await getDoc(doc(alice, 'users/alice/private/emailOtp'))
const mailId = 'alice_' + otpSnap.data().createdAt.toMillis()
await t('email OTP format tetap ke email sendiri', () => assertSucceeds(setDoc(doc(alice, 'mail/' + mailId), otpMail('alice@contoh.com', '482913'))))
await t('email kedua untuk kode yang sama ditolak', () => assertFails(setDoc(doc(alice, 'mail/' + mailId), otpMail('alice@contoh.com', '111222'))))
await t('ID email lain (spam) ditolak', () => assertFails(setDoc(doc(alice, 'mail/alice_spam'), otpMail('alice@contoh.com', '482913'))))
await t('email ke alamat lain ditolak', () => assertFails(setDoc(doc(alice, 'mail/' + mailId + 'x'), otpMail('korban@contoh.com', '482913'))))
await t('isi HTML bebas (phishing) ditolak', () => assertFails(setDoc(doc(alice, 'mail/' + mailId), { to: 'alice@contoh.com', message: { subject: 'Kode Verifikasi DRACK Wallet: 123456', html: '<a href="https://jahat.example">Klik</a>' } })))
await t('subjek bebas ditolak', () => assertFails(setDoc(doc(alice, 'mail/' + mailId), { to: 'alice@contoh.com', message: { subject: 'Hadiah!', html: OTP_HTML_1 + '123456' + OTP_HTML_2 } })))
await t('membaca status email sendiri', () => assertSucceeds(getDoc(doc(alice, 'mail/' + mailId))))
await t('membaca email orang lain ditolak', () => assertFails(getDoc(doc(bob, 'mail/' + mailId))))
await t('daftar antrean email ditolak', () => assertFails(getDocs(collection(alice, 'mail'))))
await t('kode baru < 60 dtk ditolak (anti-spam)', () => assertFails(setDoc(doc(alice, 'users/alice/private/emailOtp'), { codeHash: 'x'.repeat(64), salt: 's'.repeat(32), expiresAt: Date.now() + 600000, attempts: 0, createdAt: serverTimestamp(), used: false })))
await t('hapus OTP untuk mengakali jeda ditolak', () => assertFails(deleteDoc(doc(alice, 'users/alice/private/emailOtp'))))
await t('attempts naik 1', () => assertSucceeds(updateDoc(doc(alice, 'users/alice/private/emailOtp'), { attempts: 1 })))
await t('attempts direset ditolak', () => assertFails(updateDoc(doc(alice, 'users/alice/private/emailOtp'), { attempts: 0 })))
await t('tandai OTP terpakai', () => assertSucceeds(updateDoc(doc(alice, 'users/alice/private/emailOtp'), { used: true })))
await t('OTP orang lain tidak bisa dibaca', () => assertFails(getDoc(doc(bob, 'users/alice/private/emailOtp'))))

console.log('\nRuang pasangan & undangan')
const CODE = 'DW-K7Q2M9XZ'
const couple = { id: 'c1', inviteCode: CODE, coupleName: 'Rumah Kita', partner1Uid: 'alice', partner1Name: 'Alice', partner1Email: 'alice@contoh.com', partner1Role: 'Istri',
  partner2Uid: null, partner2Name: null, partner2Email: null, partner2Role: null, memberUids: ['alice'], partner1Income: 0, partner2Income: 0, createdAt: serverTimestamp(), updatedAt: serverTimestamp() }
await t('membuat ruang', () => assertSucceeds(setDoc(doc(alice, 'couples/c1'), couple)))
await t('membuat ruang atas nama orang lain ditolak', () => assertFails(setDoc(doc(bob, 'couples/c2'), { ...couple, id: 'c2' })))
await t('membuat ruang dengan anggota palsu ditolak', () => assertFails(setDoc(doc(alice, 'couples/c3'), { ...couple, id: 'c3', memberUids: ['alice', 'bob'] })))
await t('membuat undangan', () => assertSucceeds(setDoc(doc(alice, 'couple_invites/' + CODE), { coupleId: 'c1', partner1Uid: 'alice', coupleName: 'Rumah Kita', partner1Name: 'Alice', createdAt: serverTimestamp() })))
await t('kode undangan lemah ditolak', () => assertFails(setDoc(doc(alice, 'couple_invites/DW-1234'), { coupleId: 'c1', partner1Uid: 'alice' })))
await t('non-anggota tidak bisa membaca ruang', () => assertFails(getDoc(doc(bob, 'couples/c1'))))
await t('mencari ruang lewat kode (enumerasi) ditolak', () => assertFails(getDocs(query(collection(bob, 'couples'), where('inviteCode', '==', CODE)))))
await t('mendaftar semua undangan ditolak', () => assertFails(getDocs(collection(bob, 'couple_invites'))))
await t('membaca undangan bila tahu kodenya', () => assertSucceeds(getDoc(doc(bob, 'couple_invites/' + CODE))))
await t('bergabung dengan kode salah ditolak', () => assertFails(updateDoc(doc(carol, 'couples/c1'), { partner2Uid: 'carol', partner2Name: 'C', partner2Email: 'carol@contoh.com', partner2Role: 'Suami', memberUids: ['alice', 'carol'], joinedWithCode: 'DW-AAAAAAAA' })))
await t('bergabung sambil mengambil alih partner1 ditolak', () => assertFails(updateDoc(doc(carol, 'couples/c1'), { partner1Uid: 'carol', partner2Uid: 'carol', memberUids: ['alice', 'carol'], joinedWithCode: CODE, partner2Email: 'carol@contoh.com' })))
await t('bergabung dengan email orang lain ditolak', () => assertFails(updateDoc(doc(carol, 'couples/c1'), { partner2Uid: 'carol', partner2Name: 'C', partner2Email: 'bob@contoh.com', partner2Role: 'Suami', memberUids: ['alice', 'carol'], joinedWithCode: CODE })))
await t('bergabung dengan kode benar', () => assertSucceeds(updateDoc(doc(bob, 'couples/c1'), { partner2Uid: 'bob', partner2Name: 'Bob', partner2Email: 'bob@contoh.com', partner2Role: 'Suami', memberUids: ['alice', 'bob'], joinedWithCode: CODE, updatedAt: serverTimestamp() })))
await t('anggota baru bisa membaca ruang', () => assertSucceeds(getDoc(doc(bob, 'couples/c1'))))
await t('ruang penuh: orang ketiga ditolak', () => assertFails(updateDoc(doc(carol, 'couples/c1'), { partner2Uid: 'carol', memberUids: ['alice', 'bob', 'carol'], joinedWithCode: CODE, partner2Email: 'carol@contoh.com' })))
await t('anggota mengubah pemasukan', () => assertSucceeds(updateDoc(doc(bob, 'couples/c1'), { partner1Income: 8000000, partner2Income: 6000000, updatedAt: serverTimestamp() })))
await t('anggota mengubah keanggotaan ditolak', () => assertFails(updateDoc(doc(bob, 'couples/c1'), { memberUids: ['bob'] })))
await t('pasangan 2 mengganti kode ditolak', () => assertFails(updateDoc(doc(bob, 'couples/c1'), { inviteCode: 'DW-ZZZZZZZZ' })))
await t('isi ruang: anggota menulis transaksi bersama', () => assertSucceeds(setDoc(doc(bob, 'couples/c1/transactions/t1'), { title: 'Belanja', amount: 100000 })))
await t('isi ruang: orang luar ditolak', () => assertFails(getDoc(doc(carol, 'couples/c1/transactions/t1'))))
await t('anggota menghapus undangan setelah bergabung', () => assertSucceeds(deleteDoc(doc(bob, 'couple_invites/' + CODE))))
await t('hanya partner1 yang bisa menghapus ruang', () => assertFails(deleteDoc(doc(bob, 'couples/c1'))))

console.log('\nAlur aplikasi: batch, migrasi kode lama, arrayUnion')
const C2 = 'DW-PQRS2345'
await t('buat ruang + undangan dalam satu batch (seperti aplikasi)', () => {
  const b = writeBatch(alice)
  b.set(doc(alice, 'couples/c9'), { ...couple, id: 'c9', inviteCode: C2 })
  b.set(doc(alice, 'couple_invites/' + C2), { coupleId: 'c9', partner1Uid: 'alice', coupleName: 'Rumah Kita', partner1Name: 'Alice', createdAt: serverTimestamp() })
  return assertSucceeds(b.commit())
})
await env.withSecurityRulesDisabled(async (ctx) => {
  await setDoc(doc(ctx.firestore(), 'couples/legacy'), { ...couple, id: 'legacy', inviteCode: 'DW-1234', createdAt: new Date(), updatedAt: new Date() })
})
await t('kode lama DW-1234 tidak bisa dipakai bergabung', () => assertFails(updateDoc(doc(carol, 'couples/legacy'), { partner2Uid: 'carol', partner2Email: 'carol@contoh.com', memberUids: arrayUnion('carol'), joinedWithCode: 'DW-1234' })))
const NEW = 'DW-MIGRAT9X'.replace('I', 'J')
await t('pembuat ruang memigrasi ke kode kuat (batch)', () => {
  const b = writeBatch(alice)
  b.update(doc(alice, 'couples/legacy'), { inviteCode: NEW, updatedAt: serverTimestamp() })
  b.set(doc(alice, 'couple_invites/' + NEW), { coupleId: 'legacy', partner1Uid: 'alice', coupleName: 'Rumah Kita', partner1Name: 'Alice', createdAt: serverTimestamp() })
  return assertSucceeds(b.commit())
})
await t('orang lain membuat undangan untuk ruang Alice ditolak', () => assertFails(setDoc(doc(bob, 'couple_invites/DW-HACKZZZ2'), { coupleId: 'legacy', partner1Uid: 'bob' })))
await t('bergabung memakai arrayUnion (seperti aplikasi)', () => assertSucceeds(updateDoc(doc(carol, 'couples/legacy'), { partner2Uid: 'carol', partner2Name: 'Carol', partner2Email: 'carol@contoh.com', partner2Role: 'Suami', memberUids: arrayUnion('carol'), joinedWithCode: NEW, updatedAt: serverTimestamp() })))
await t('undangan dihapus pembuat setelah berpasangan', () => assertSucceeds(deleteDoc(doc(alice, 'couple_invites/' + NEW))))

console.log('\nAlamat publik DeFi Wallet (users/{uid}/wallet/public)')
const KAS = (c) => 'kaspa:q' + c.repeat(60)
const wpub = (extra = {}) => ({ evm: '0x52908400098527886E0F7030069857D2E4169EE7', sol: '7EcDhSYGxXyscszYEp35KHN8vvw3svAuLKTzXwCFLtV',
  kaspa: [KAS('p'), KAS('z')].join(','), updatedAt: serverTimestamp(), ...extra })
await t('pemilik menyimpan alamat publik', () => assertSucceeds(setDoc(doc(alice, 'users/alice/wallet/public'), wpub())))
await t('pemilik membaca alamat publik', () => assertSucceeds(getDoc(doc(alice, 'users/alice/wallet/public'))))
await t('alamat EVM saja (tanpa Solana/Kaspa)', () => assertSucceeds(setDoc(doc(alice, 'users/alice/wallet/public'), { evm: '0x52908400098527886E0F7030069857D2E4169EE7', updatedAt: serverTimestamp() })))
await t('orang lain tidak bisa membaca alamat', () => assertFails(getDoc(doc(bob, 'users/alice/wallet/public'))))
await t('orang lain tidak bisa menulis alamat', () => assertFails(setDoc(doc(bob, 'users/alice/wallet/public'), wpub())))
await t('menolak field seed / kunci privat', () => assertFails(setDoc(doc(alice, 'users/alice/wallet/public'), wpub({ seed: 'abandon abandon abandon' }))))
await t('menolak alamat EVM tidak valid', () => assertFails(setDoc(doc(alice, 'users/alice/wallet/public'), wpub({ evm: '0x123' }))))
await t('menolak alamat Solana tidak valid', () => assertFails(setDoc(doc(alice, 'users/alice/wallet/public'), wpub({ sol: '0OIl' + 'x'.repeat(40) }))))
await t('menolak daftar Kaspa tidak valid', () => assertFails(setDoc(doc(alice, 'users/alice/wallet/public'), wpub({ kaspa: KAS('p') + ',bukan-alamat' }))))
await t('menolak updatedAt bukan waktu server', () => assertFails(setDoc(doc(alice, 'users/alice/wallet/public'), wpub({ updatedAt: 1 }))))
await t('menolak dokumen dompet selain "public"', () => assertFails(setDoc(doc(alice, 'users/alice/wallet/keys'), wpub())))
await t('pemilik menghapus alamat publik', () => assertSucceeds(deleteDoc(doc(alice, 'users/alice/wallet/public'))))

console.log('\nOTP server (otp_codes/{uid}) - hanya Cloud Functions')
await t('pemilik tidak bisa membaca hash OTP', () => assertFails(getDoc(doc(alice, 'otp_codes/alice'))))
await t('pemilik tidak bisa menulis OTP sendiri', () => assertFails(setDoc(doc(alice, 'otp_codes/alice'), { codeHash: 'x', salt: 'y', expiresAt: 9e12, attempts: 0, used: false })))

console.log('\nLain-lain')
await t('koleksi lain di root ditolak', () => assertFails(setDoc(doc(alice, 'admin/config'), { open: true })))
await t('tanpa login: profil ditolak', () => assertFails(getDoc(doc(anon, 'users/alice'))))

console.log(`\n${passed} lulus, ${failed} gagal`)
await env.cleanup()
process.exit(failed ? 1 : 0)
