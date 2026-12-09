-- Kuota Klepon: hari/bulan dihitung di SERVER (WIB), bukan dari parameter klien.
-- Sebelumnya klien bisa memanggil klepon_consume_v2 / klepon_consume_self dengan p_day sembarang
-- sehingga hitungan kuota selalu kembali ke 1 (kuota tak terbatas). Parameter p_day tetap ada demi
-- kompatibilitas Worker lama, tetapi DIABAIKAN. Aman dijalankan ulang.

create or replace function public.klepon_consume_v2(p_day text) returns json
language plpgsql security definer set search_path = public as $$
declare
  uid uuid := auth.uid(); is_pro boolean; n int; lim int;
  wib timestamp := (now() at time zone 'Asia/Jakarta');
begin
  if uid is null then return null; end if;
  is_pro := exists (select 1 from public.pro_entitlements where user_id = uid);
  lim := case when is_pro then 60 else 3 end;
  n := public.klepon_consume(uid, case when is_pro then to_char(wib, 'YYYY-MM-DD') else 'M' || to_char(wib, 'YYYY-MM') end, lim);
  if n is null then return null; end if;
  return json_build_object('used', n, 'limit', lim, 'pro', is_pro);
end;
$$;
revoke execute on function public.klepon_consume_v2(text) from public, anon;
grant execute on function public.klepon_consume_v2(text) to authenticated;

create or replace function public.klepon_consume_self(p_day text, p_limit int)
returns int language sql security definer set search_path = public as $$
  select public.klepon_consume(
    auth.uid(),
    to_char((now() at time zone 'Asia/Jakarta'), 'YYYY-MM-DD'),
    least(greatest(p_limit, 0), 60)
  ) where auth.uid() is not null;
$$;
revoke execute on function public.klepon_consume_self(text, int) from public, anon;
grant execute on function public.klepon_consume_self(text, int) to authenticated;
