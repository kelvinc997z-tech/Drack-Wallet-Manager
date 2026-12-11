// POST /account/delete — hapus akun Supabase pengguna yang sedang masuk (dipakai tombol "Hapus akun" di aplikasi).
//   Authorization: Bearer <Supabase access token>   body { confirm: 'HAPUS' }
//   1) drack_account_delete_prepare (migrasi 0020): memindahkan kepemilikan ruang pasangan ke pasangan bila ada
//   2) Admin API DELETE /auth/v1/admin/users/{uid}: semua data milik pengguna ikut terhapus (on delete cascade)
// Gagal tertutup: bila langkah 1 gagal (mis. migrasi belum dijalankan), akun TIDAK dihapus.
import { HttpError } from './google.js'

export const CONFIRM_WORD = 'HAPUS'

const adminHeaders = (key, extra = {}) => ({ apikey: key, ...(key.startsWith('eyJ') ? { Authorization: `Bearer ${key}` } : {}), ...extra })

export async function deleteAccount(ctx, env, body, fetchImpl = fetch) {
  if (body?.confirm !== CONFIRM_WORD) throw new HttpError(400, 'invalid-argument', `Ketik ${CONFIRM_WORD} untuk mengonfirmasi.`)
  const key = env.SUPABASE_SERVICE_KEY
  if (!key || !env.SUPABASE_URL) throw new HttpError(503, 'unavailable', 'Penghapusan akun belum dikonfigurasi di server.')
  const prep = await fetchImpl(`${env.SUPABASE_URL}/rest/v1/rpc/drack_account_delete_prepare`, {
    method: 'POST', headers: adminHeaders(key, { 'Content-Type': 'application/json' }), body: JSON.stringify({ p_uid: ctx.uid }),
  })
  if (!prep.ok) {
    console.error('Persiapan hapus akun gagal', prep.status, (await prep.text()).slice(0, 300))
    throw new HttpError(503, 'unavailable', 'Akun belum bisa dihapus. Coba lagi nanti.')
  }
  const couple = await prep.json().catch(() => null)
  const del = await fetchImpl(`${env.SUPABASE_URL}/auth/v1/admin/users/${encodeURIComponent(ctx.uid)}`, { method: 'DELETE', headers: adminHeaders(key) })
  if (!del.ok && del.status !== 404) {
    console.error('Hapus akun gagal', del.status, (await del.text()).slice(0, 300))
    throw new HttpError(503, 'unavailable', 'Akun belum bisa dihapus. Coba lagi nanti.')
  }
  return { deleted: true, couple }
}
