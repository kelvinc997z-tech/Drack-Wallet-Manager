-- Tanda "dibaca" obrolan pasangan: satu baris per pengguna per ruang berisi waktu pesan terakhir yang sudah ia buka.
-- Tidak berisi isi pesan. Aman dijalankan ulang. Tanpa tabel ini aplikasi tetap jalan (hanya tanda "terkirim" yang tampil).
create table if not exists public.couple_chat_reads (
  couple_id text not null references public.couples(id) on delete cascade,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  read_at timestamptz not null default now(),
  primary key (couple_id, user_id)
);

alter table public.couple_chat_reads enable row level security;
drop policy if exists couple_chat_reads_read on public.couple_chat_reads;
drop policy if exists couple_chat_reads_insert on public.couple_chat_reads;
drop policy if exists couple_chat_reads_update on public.couple_chat_reads;
create policy couple_chat_reads_read on public.couple_chat_reads for select to authenticated
  using (public.drack_is_couple_member(couple_id));
create policy couple_chat_reads_insert on public.couple_chat_reads for insert to authenticated
  with check (user_id = auth.uid() and public.drack_is_couple_member(couple_id));
create policy couple_chat_reads_update on public.couple_chat_reads for update to authenticated
  using (user_id = auth.uid() and public.drack_is_couple_member(couple_id))
  with check (user_id = auth.uid() and public.drack_is_couple_member(couple_id));

revoke all on public.couple_chat_reads from anon;
revoke all on public.couple_chat_reads from authenticated;
grant select on public.couple_chat_reads to authenticated;
grant insert (couple_id, user_id, read_at) on public.couple_chat_reads to authenticated;
grant update (read_at) on public.couple_chat_reads to authenticated;

-- Waktu hanya boleh maju
create or replace function public.drack_chat_reads_forward() returns trigger
language plpgsql security invoker set search_path = public as $$
begin
  if new.read_at < old.read_at then new.read_at := old.read_at; end if;
  return new;
end $$;
drop trigger if exists couple_chat_reads_forward on public.couple_chat_reads;
create trigger couple_chat_reads_forward before update on public.couple_chat_reads
  for each row execute function public.drack_chat_reads_forward();

do $$ begin
  alter publication supabase_realtime add table public.couple_chat_reads;
exception when duplicate_object then null; end $$;
alter table public.couple_chat_reads replica identity full;
