-- Pertukaran kunci obrolan otomatis antar perangkat pasangan (kunci publik + amplop terenkripsi).
-- Server hanya menyimpan kunci publik ECDH dan kode obrolan yang sudah dibungkus; tidak bisa membukanya.
-- Aman dijalankan ulang.
create table if not exists public.couple_chat_keys (
  id uuid primary key default gen_random_uuid(),
  couple_id text not null references public.couples(id) on delete cascade,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  device_id text not null check (char_length(device_id) between 8 and 64),
  pub text not null check (char_length(pub) between 80 and 100),
  wrapped text check (wrapped is null or char_length(wrapped) between 20 and 400),
  wrapped_by_pub text check (wrapped_by_pub is null or char_length(wrapped_by_pub) between 80 and 100),
  created_at timestamptz not null default now(),
  unique (couple_id, device_id)
);
create index if not exists couple_chat_keys_by_couple on public.couple_chat_keys (couple_id, created_at);

alter table public.couple_chat_keys enable row level security;
drop policy if exists couple_chat_keys_read on public.couple_chat_keys;
drop policy if exists couple_chat_keys_insert on public.couple_chat_keys;
drop policy if exists couple_chat_keys_update on public.couple_chat_keys;
drop policy if exists couple_chat_keys_delete on public.couple_chat_keys;
-- Anggota ruang membaca semua baris ruangnya; membuat baris hanya atas nama sendiri dan tanpa amplop
create policy couple_chat_keys_read on public.couple_chat_keys for select to authenticated
  using (public.drack_is_couple_member(couple_id));
create policy couple_chat_keys_insert on public.couple_chat_keys for insert to authenticated
  with check (user_id = auth.uid() and public.drack_is_couple_member(couple_id) and wrapped is null and wrapped_by_pub is null);
-- Perangkat yang punya kunci mengisi amplop untuk perangkat lain (hanya dua kolom amplop yang boleh diubah, lihat grant)
create policy couple_chat_keys_update on public.couple_chat_keys for update to authenticated
  using (public.drack_is_couple_member(couple_id)) with check (public.drack_is_couple_member(couple_id));
create policy couple_chat_keys_delete on public.couple_chat_keys for delete to authenticated
  using (user_id = auth.uid() and public.drack_is_couple_member(couple_id));

revoke all on public.couple_chat_keys from anon;
revoke all on public.couple_chat_keys from authenticated;
grant select, insert, delete on public.couple_chat_keys to authenticated;
grant update (wrapped, wrapped_by_pub) on public.couple_chat_keys to authenticated;

do $$ begin
  alter publication supabase_realtime add table public.couple_chat_keys;
exception when duplicate_object then null; end $$;
alter table public.couple_chat_keys replica identity full;
