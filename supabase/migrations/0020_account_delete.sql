-- Hapus akun dari aplikasi: persiapan ruang pasangan sebelum pengguna dihapus dari auth.users.
-- Worker drack-otp (POST /account/delete) memanggil fungsi ini dengan service_role, lalu menghapus pengguna lewat Admin API.
-- Semua tabel milik pengguna ikut terhapus lewat "on delete cascade".
--
-- Pengecualian: couples.partner1_uid juga "on delete cascade", jadi menghapus pembuat ruang akan menghapus seluruh ruang
-- (transaksi bersama, obrolan, dll.) milik pasangannya. Karena itu bila pembuat ruang punya pasangan, kepemilikan ruang
-- dipindahkan ke pasangan dulu. Ruang tanpa pasangan ikut terhapus. Bila yang dihapus adalah anggota kedua,
-- partner2_uid otomatis menjadi null (on delete set null) dan ruang tetap utuh.
create or replace function public.drack_account_delete_prepare(p_uid uuid)
returns text language plpgsql security definer set search_path = public as $$
declare c public.couples;
begin
  select * into c from public.couples where partner1_uid = p_uid for update;
  if not found then return 'no_owned_couple'; end if;
  if c.partner2_uid is null then return 'couple_removed_with_account'; end if;
  perform set_config('drack.joining', 'on', true); -- lewati penjaga anggota ruang (drack_couples_guard)
  update public.couples set partner1_uid = c.partner2_uid, partner2_uid = null where id = c.id;
  return 'couple_kept_for_partner';
end;
$$;
revoke all on function public.drack_account_delete_prepare(uuid) from public, anon, authenticated;
grant execute on function public.drack_account_delete_prepare(uuid) to service_role;
