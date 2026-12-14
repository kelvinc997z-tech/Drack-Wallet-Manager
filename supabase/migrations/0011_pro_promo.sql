-- Promo DRACK Pro Rp 99.000 sampai 27 Desember 2026 23:59 WIB (normal Rp 129.000). Hanya mengganti pro_grant_saweria; aman dijalankan ulang.

/**
 * Dipanggil Worker setelah signature Saweria terverifikasi. Mengembalikan 'ok' | 'amount_low' | 'bad_code' | 'no_user'.
 * Token salah → error 42501. Satu id donasi hanya bisa dipakai sekali (ref unik).
 */
create or replace function public.pro_grant_saweria(p_token text, p_code text, p_ref text, p_amount int) returns text
language plpgsql security definer set search_path = public as $$
declare t text; ids uuid[];
begin
  select value into t from private.settings where key = 'pro_webhook_token';
  if t is null or length(t) < 32 or p_token is distinct from t then
    raise exception 'forbidden' using errcode = '42501';
  end if;
  -- Promo peluncuran Rp 99.000 s.d. 27 Desember 2026 23:59 WIB, setelahnya Rp 129.000
  if p_amount is null or p_amount < (case when now() < timestamptz '2026-12-28 00:00:00+07' then 99000 else 129000 end) then return 'amount_low'; end if;
  if p_code is null or p_code !~ '^DRK-[0-9A-F]{8}$' then return 'bad_code'; end if;
  select array_agg(id) into ids from auth.users where replace(id::text, '-', '') like lower(substr(p_code, 5)) || '%';
  if coalesce(array_length(ids, 1), 0) <> 1 then return 'no_user'; end if;
  insert into public.pro_entitlements (user_id, source, ref, amount)
  values (ids[1], 'saweria', p_ref, p_amount)
  on conflict do nothing;
  return 'ok';
end;
$$;
revoke execute on function public.pro_grant_saweria(text, text, text, int) from public, anon, authenticated;
grant execute on function public.pro_grant_saweria(text, text, text, int) to service_role; -- dulu anon+authenticated (dicabut 0012); instalasi baru langsung tertutup
