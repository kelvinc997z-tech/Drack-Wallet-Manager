-- Kalender siklus (tab "Siklus" di Ruang Pasangan). Aman dijalankan ulang.
-- Data harian bersifat PRIBADI: tabel sendiri dengan RLS hanya-pemilik (pasangan pun tidak bisa membaca).
-- Yang dibagikan (bila pemilik menyalakan) hanya satu ringkasan kecil di couple_docs, coll = 'cycle_share'.

create table if not exists public.cycle_days (
  user_id uuid not null default auth.uid() references auth.users on delete cascade,
  day date not null,
  flow smallint not null default 0 check (flow between 0 and 3),
  symptoms text[] not null default '{}',
  mood text check (mood is null or char_length(mood) <= 40),
  note text check (note is null or char_length(note) <= 300),
  updated_at timestamptz not null default now(),
  primary key (user_id, day)
);

-- Setiap item gejala maksimal 40 karakter (CHECK tidak boleh memakai subquery, jadi lewat fungsi immutable)
create or replace function public.drack_cycle_symptoms_ok(s text[])
returns boolean language sql immutable as $$
  select coalesce(cardinality(s), 0) <= 12
     and not exists (select 1 from unnest(s) as x where x is null or char_length(x) > 40)
$$;
alter table public.cycle_days drop constraint if exists cycle_days_symptoms_items;
alter table public.cycle_days add constraint cycle_days_symptoms_items check (public.drack_cycle_symptoms_ok(symptoms));

create table if not exists public.cycle_settings (
  user_id uuid primary key default auth.uid() references auth.users on delete cascade,
  cycle_length smallint not null default 28 check (cycle_length between 15 and 60),
  period_length smallint not null default 5 check (period_length between 1 and 14),
  share_with_partner boolean not null default false,
  updated_at timestamptz not null default now()
);

alter table public.cycle_days enable row level security;
alter table public.cycle_settings enable row level security;

drop policy if exists cycle_days_owner on public.cycle_days;
create policy cycle_days_owner on public.cycle_days for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
drop policy if exists cycle_settings_owner on public.cycle_settings;
create policy cycle_settings_owner on public.cycle_settings for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

revoke all on public.cycle_days, public.cycle_settings from anon;
grant select, insert, update, delete on public.cycle_days, public.cycle_settings to authenticated;

-- Ringkasan yang dibagikan: coll baru di couple_docs (daftar lama tetap, termasuk 'wallets')
alter table public.couple_docs drop constraint if exists couple_docs_coll_check;
alter table public.couple_docs add constraint couple_docs_coll_check
  check (coll in ('transactions','goals','groceries','cards','health','wallets','cycle_share'));

-- Dokumen ringkasan hanya boleh ditulis/dihapus oleh pemiliknya (doc_id = id pengguna), bukan oleh pasangan.
-- Kebijakan RESTRICTIVE ditambahkan di atas couple_docs_all, jadi koleksi lain tidak terpengaruh.
drop policy if exists couple_docs_cycle_share_owner on public.couple_docs;
create policy couple_docs_cycle_share_owner on public.couple_docs as restrictive
  for insert to authenticated
  with check (coll <> 'cycle_share' or doc_id = auth.uid()::text);
drop policy if exists couple_docs_cycle_share_owner_upd on public.couple_docs;
create policy couple_docs_cycle_share_owner_upd on public.couple_docs as restrictive
  for update to authenticated
  using (coll <> 'cycle_share' or doc_id = auth.uid()::text)
  with check (coll <> 'cycle_share' or doc_id = auth.uid()::text);
drop policy if exists couple_docs_cycle_share_owner_del on public.couple_docs;
create policy couple_docs_cycle_share_owner_del on public.couple_docs as restrictive
  for delete to authenticated
  using (coll <> 'cycle_share' or doc_id = auth.uid()::text);
