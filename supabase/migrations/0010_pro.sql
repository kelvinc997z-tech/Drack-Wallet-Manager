-- DRACK Pro (sekali bayar lewat Saweria). Aman dijalankan ulang.
-- 1) Hak Pro per akun: hanya bisa dibaca pemiliknya, hanya ditulis lewat fungsi security definer di bawah.
-- 2) Semua akun yang SUDAH ADA saat migrasi ini dijalankan otomatis Pro selamanya (early adopter).
-- 3) Webhook Saweria (Worker /saweria) memberi Pro lewat pro_grant_saweria dengan token rahasia.
--
-- Setelah menjalankan file ini, buat token webhook SEKALI (jangan ditempel di chat / repo):
--   insert into private.settings select 'pro_webhook_token', encode(extensions.gen_random_bytes(32), 'hex') on conflict do nothing;
--   select value from private.settings where key = 'pro_webhook_token';
-- lalu salin nilainya ke Cloudflare → Workers → drack-otp → Settings → Variables and Secrets → Secret PRO_WEBHOOK_TOKEN.

create table if not exists public.pro_entitlements (
  user_id uuid primary key references auth.users(id) on delete cascade,
  source text not null check (source in ('early', 'saweria', 'manual')),
  ref text unique,          -- id donasi Saweria (satu donasi = satu aktivasi)
  amount int,
  created_at timestamptz not null default now()
);
alter table public.pro_entitlements enable row level security;
revoke all on public.pro_entitlements from anon, authenticated;
grant select on public.pro_entitlements to authenticated;
drop policy if exists pro_select_own on public.pro_entitlements;
create policy pro_select_own on public.pro_entitlements for select to authenticated using (user_id = auth.uid());

-- Early adopter: akun yang ada sekarang
insert into public.pro_entitlements (user_id, source)
select id, 'early' from auth.users
on conflict (user_id) do nothing;

-- Skema privat (tidak diekspos API) untuk token webhook
create schema if not exists private;
revoke all on schema private from public, anon, authenticated;
create table if not exists private.settings (key text primary key, value text not null);

/** Kode akun untuk ditulis di pesan Saweria: DRK- + 8 heksa pertama id pengguna. */
create or replace function public.pro_code(uid uuid) returns text
language sql immutable as $$ select 'DRK-' || upper(substr(replace(uid::text, '-', ''), 1, 8)) $$;

/** Status Pro + kode akun milik pemanggil. */
create or replace function public.my_pro() returns json
language sql stable security definer set search_path = public as $$
  select json_build_object(
    'pro', exists (select 1 from public.pro_entitlements where user_id = auth.uid()),
    'source', (select source from public.pro_entitlements where user_id = auth.uid()),
    'code', public.pro_code(auth.uid()))
  where auth.uid() is not null
$$;
revoke execute on function public.my_pro() from public, anon;
grant execute on function public.my_pro() to authenticated;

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
  if p_amount is null or p_amount < 129000 then return 'amount_low'; end if;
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

/** Kuota Klepon v2: Pro 60×/hari, Gratis 3×/bulan. Mengembalikan {used, limit, pro} atau NULL bila habis. */
create or replace function public.klepon_consume_v2(p_day text) returns json
language plpgsql security definer set search_path = public as $$
declare uid uuid := auth.uid(); is_pro boolean; n int; lim int;
begin
  if uid is null then return null; end if;
  is_pro := exists (select 1 from public.pro_entitlements where user_id = uid);
  lim := case when is_pro then 60 else 3 end;
  n := public.klepon_consume(uid, case when is_pro then p_day else 'M' || substr(p_day, 1, 7) end, lim);
  if n is null then return null; end if;
  return json_build_object('used', n, 'limit', lim, 'pro', is_pro);
end;
$$;
revoke execute on function public.klepon_consume_v2(text) from public, anon;
grant execute on function public.klepon_consume_v2(text) to authenticated;
