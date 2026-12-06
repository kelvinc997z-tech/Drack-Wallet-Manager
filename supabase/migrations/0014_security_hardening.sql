-- Penguatan keamanan Ruang Pasangan. Aman dijalankan ulang.
--  1) Pembatasan tebak kode undangan: join_couple menghitung kode salah per akun;
--     5 kegagalan dalam 15 menit mengunci join_couple akun itu selama 15 menit.
--  2) couple_messages.sender_name diturunkan di server (nama anggota di couples.data / profiles), bukan input klien.
-- Catatan: format kode undangan (DW- + 8 karakter) sengaja TIDAK diubah; klien Android/web yang sudah terpasang
-- memvalidasi tepat 8 karakter. Ruang kode 32^8 (~1,1 triliun) + pembatasan ini cukup untuk menutup tebak-tebakan.

create table if not exists public.couple_code_attempts (
  user_id uuid primary key references auth.users(id) on delete cascade,
  fails int not null default 0,
  window_start timestamptz not null default now(),
  locked_until timestamptz
);
alter table public.couple_code_attempts enable row level security;
revoke all on public.couple_code_attempts from anon, authenticated;

-- Guard atomik: pastikan baris ada lalu kunci (for update) sampai transaksi join_couple selesai, sehingga
-- request paralel satu akun berjalan berurutan dan semua melihat hitungan terbaru.
create or replace function public.drack_code_guard() returns void
language plpgsql security definer set search_path = public as $$
declare lu timestamptz;
begin
  insert into public.couple_code_attempts (user_id) values (auth.uid()) on conflict (user_id) do nothing;
  select locked_until into lu from public.couple_code_attempts where user_id = auth.uid() for update;
  if lu is not null and lu > now() then
    raise exception 'Terlalu banyak percobaan kode. Coba lagi beberapa menit lagi.';
  end if;
end;
$$;

create or replace function public.drack_code_fail() returns void
language plpgsql security definer set search_path = public as $$
begin
  insert into public.couple_code_attempts as a (user_id, fails, window_start)
  values (auth.uid(), 1, now())
  on conflict (user_id) do update set
    fails = case when a.window_start < now() - interval '15 minutes' then 1 else a.fails + 1 end,
    window_start = case when a.window_start < now() - interval '15 minutes' then now() else a.window_start end,
    locked_until = case
      when a.window_start >= now() - interval '15 minutes' and a.fails + 1 >= 5 then now() + interval '15 minutes'
      else null end;
end;
$$;
revoke all on function public.drack_code_guard() from public, anon, authenticated;
revoke all on function public.drack_code_fail() from public, anon, authenticated;

-- Pratinjau tidak dihitung ke lockout (klien web memanggilnya otomatis saat mengetik); hanya join_couple yang menghitung.
create or replace function public.couple_invite_preview(code text)
returns table (couple_id text, couple_name text, partner1_name text, is_full boolean)
language sql stable security definer set search_path = public as $$
  select c.id, c.data->>'coupleName', c.data->>'partner1Name', c.partner2_uid is not null
  from public.couples c where c.invite_code = upper(trim(code)) and auth.uid() is not null
$$;
revoke execute on function public.couple_invite_preview(text) from public, anon;
grant execute on function public.couple_invite_preview(text) to authenticated;

-- Join: kode tak dikenal mengembalikan NULL (bukan exception, karena exception membatalkan penghitung).
-- Klien terbaru memperlakukan NULL sebagai "kode tidak ditemukan".
create or replace function public.join_couple(code text, my_name text, my_role text)
returns text language plpgsql security definer set search_path = public as $$
declare c public.couples;
begin
  if auth.uid() is null then raise exception 'Masuk dulu'; end if;
  perform public.drack_code_guard();
  if char_length(coalesce(my_name,'')) > 60 or char_length(coalesce(my_role,'')) > 40 then raise exception 'Nama/peran terlalu panjang'; end if;
  select * into c from public.couples where invite_code = upper(trim(code)) for update;
  if not found then
    perform public.drack_code_fail();
    return null;
  end if;
  if c.partner1_uid = auth.uid() then raise exception 'Ini ruang milik Anda sendiri'; end if;
  if c.partner2_uid is not null and c.partner2_uid <> auth.uid() then raise exception 'Ruang ini sudah penuh'; end if;
  perform set_config('drack.joining', 'on', true);
  update public.couples set partner2_uid = auth.uid(), updated_at = now(),
    data = data || jsonb_build_object('partner2Uid', auth.uid()::text, 'partner2Name', my_name, 'partner2Role', my_role,
                                      'partner2Email', (select email from auth.users where id = auth.uid()),
                                      'joinedWithCode', c.invite_code)
  where id = c.id;
  perform set_config('drack.joining', 'off', true);
  insert into public.profiles (user_id, couple_id) values (auth.uid(), c.id)
    on conflict (user_id) do update set couple_id = excluded.couple_id, updated_at = now();
  delete from public.couple_code_attempts where user_id = auth.uid();
  return c.id;
end;
$$;
revoke execute on function public.join_couple(text, text, text) from public, anon;
grant execute on function public.join_couple(text, text, text) to authenticated;

-- sender_name: utamakan nama dari server; bila tak ada, pakai nilai klien (sudah dibatasi 100 karakter oleh CHECK)
create or replace function public.drack_couple_messages_sender() returns trigger
language plpgsql security definer set search_path = public as $$
declare srv text;
begin
  select nullif(btrim(case when c.partner1_uid = new.sender_uid then c.data->>'partner1Name' else c.data->>'partner2Name' end), '')
    into srv from public.couples c where c.id = new.couple_id;
  if srv is null then
    select nullif(btrim(p.name), '') into srv from public.profiles p where p.user_id = new.sender_uid;
  end if;
  new.sender_name := left(coalesce(srv, nullif(btrim(new.sender_name), ''), ''), 100);
  return new;
end;
$$;
revoke all on function public.drack_couple_messages_sender() from public, anon, authenticated;
drop trigger if exists couple_messages_sender on public.couple_messages;
create trigger couple_messages_sender before insert on public.couple_messages
  for each row execute function public.drack_couple_messages_sender();
