-- Obrolan pasangan (tabel sendiri, satu baris per pesan) dan tugas bersama (koleksi 'tasks' di couple_docs).
-- Aman dijalankan ulang. Kartu pertanyaan lama ('cards') dibiarkan; tidak dipakai lagi oleh aplikasi.
alter table public.couple_docs drop constraint if exists couple_docs_coll_check;
alter table public.couple_docs add constraint couple_docs_coll_check
  check (coll in ('transactions','goals','groceries','cards','health','wallets','tasks'));

create table if not exists public.couple_messages (
  id uuid primary key default gen_random_uuid(),
  couple_id text not null references public.couples(id) on delete cascade,
  sender_uid uuid not null default auth.uid() references auth.users(id) on delete cascade,
  sender_name text not null default '' check (char_length(sender_name) <= 100),
  body text not null check (char_length(btrim(body)) between 1 and 2000),
  created_at timestamptz not null default now()
);
create index if not exists couple_messages_by_couple on public.couple_messages (couple_id, created_at desc);

alter table public.couple_messages enable row level security;
drop policy if exists couple_messages_read on public.couple_messages;
drop policy if exists couple_messages_insert on public.couple_messages;
drop policy if exists couple_messages_delete on public.couple_messages;
-- Pesan tidak bisa diubah. Hanya anggota ruang yang membaca; kirim atas nama sendiri; hapus hanya pesan sendiri.
create policy couple_messages_read on public.couple_messages for select to authenticated
  using (public.drack_is_couple_member(couple_id));
create policy couple_messages_insert on public.couple_messages for insert to authenticated
  with check (sender_uid = auth.uid() and public.drack_is_couple_member(couple_id));
create policy couple_messages_delete on public.couple_messages for delete to authenticated
  using (sender_uid = auth.uid() and public.drack_is_couple_member(couple_id));

revoke all on public.couple_messages from anon;
grant select, insert, delete on public.couple_messages to authenticated;

do $$ begin
  alter publication supabase_realtime add table public.couple_messages;
exception when duplicate_object then null; end $$;
-- Event DELETE membawa couple_id agar lolos filter realtime
alter table public.couple_messages replica identity full;
