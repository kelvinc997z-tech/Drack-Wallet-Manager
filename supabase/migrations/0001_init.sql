-- DRACK Wallet: skema Supabase (pengganti Firestore).
-- Jalankan sekali di Supabase → SQL Editor → New query → tempel seluruh file → Run.
-- Aman dijalankan ulang (idempotent) selama tabel belum berisi data yang bertentangan.
--
-- Struktur meniru Firestore agar sinkronisasi HP ⇄ web tetap sama:
--   users/{uid}/{koleksi}/{dok}      → public.user_docs (user_id, coll, doc_id, data jsonb)
--   users/{uid}                      → public.profiles
--   users/{uid}/backups/{id}/parts/* → public.backups + public.backup_parts
--   couples/{id} (+ subkoleksi)      → public.couples + public.couple_docs
-- Validasi isi dokumen = terjemahan firestore.rules (fungsi drack_valid_user_doc).

-- ---------------------------------------------------------------- helper validasi JSON
create or replace function public.drack_is_int(v jsonb, lo numeric, hi numeric)
returns boolean language sql immutable as $$
  select v is not null and jsonb_typeof(v) = 'number'
     and (v::text)::numeric = trunc((v::text)::numeric)
     and (v::text)::numeric between lo and hi
$$;

create or replace function public.drack_opt_int(v jsonb)
returns boolean language sql immutable as $$
  select v is null or jsonb_typeof(v) = 'null'
      or public.drack_is_int(v, -9223372036854775808, 9223372036854775807)
$$;

create or replace function public.drack_is_str(v jsonb, max_len int)
returns boolean language sql immutable as $$
  select v is not null and jsonb_typeof(v) = 'string' and char_length(v #>> '{}') <= max_len
$$;

create or replace function public.drack_opt_str(v jsonb, max_len int)
returns boolean language sql immutable as $$
  select v is null or jsonb_typeof(v) = 'null' or public.drack_is_str(v, max_len)
$$;

create or replace function public.drack_opt_bool(v jsonb)
returns boolean language sql immutable as $$
  select v is null or jsonb_typeof(v) = 'boolean'
$$;

create or replace function public.drack_keys_only(d jsonb, allowed text[])
returns boolean language sql immutable as $$
  select coalesce(bool_and(k = any(allowed)), true) from jsonb_object_keys(d) k
$$;

-- Validasi dokumen per koleksi (setara validAccount, validTransaction, dst. di firestore.rules)
create or replace function public.drack_valid_user_doc(coll text, doc_id text, d jsonb)
returns boolean language plpgsql immutable as $$
declare
  money_max constant numeric := 100000000000000;
  id_matches boolean := public.drack_is_int(d->'id', 0, 9223372036854775807) and (d->>'id') = doc_id;
begin
  if jsonb_typeof(d) <> 'object' then return false; end if;
  case coll
  when 'accounts' then
    return public.drack_keys_only(d, array['id','name','initialBalance','isArchived','type','icon'])
      and d ?& array['id','name','initialBalance'] and id_matches
      and public.drack_is_str(d->'name', 100) and public.drack_is_int(d->'initialBalance', -money_max, money_max)
      and public.drack_opt_bool(d->'isArchived') and public.drack_opt_str(d->'type', 32) and public.drack_opt_str(d->'icon', 16);
  when 'categories' then
    return public.drack_keys_only(d, array['id','name','color','isIncome','isArchived','sortOrder','icon'])
      and d ?& array['id','name','color','isIncome'] and (d->>'id') = doc_id
      and public.drack_is_str(d->'id', 64) and public.drack_is_str(d->'name', 100)
      and public.drack_is_int(d->'color', -2147483648, 4294967295) and jsonb_typeof(d->'isIncome') = 'boolean'
      and public.drack_opt_bool(d->'isArchived') and public.drack_opt_int(d->'sortOrder') and public.drack_opt_str(d->'icon', 64);
  when 'subcategories' then
    return public.drack_keys_only(d, array['id','parentCategoryId','name','isArchived','sortOrder','icon'])
      and d ?& array['id','parentCategoryId','name'] and (d->>'id') = doc_id
      and public.drack_is_str(d->'id', 64) and public.drack_is_str(d->'parentCategoryId', 64) and public.drack_is_str(d->'name', 100)
      and public.drack_opt_bool(d->'isArchived') and public.drack_opt_int(d->'sortOrder') and public.drack_opt_str(d->'icon', 16);
  when 'pockets' then
    return public.drack_keys_only(d, array['id','name','goal','color','icon'])
      and d ?& array['id','name','goal','color'] and id_matches
      and public.drack_is_str(d->'name', 100) and public.drack_is_int(d->'goal', 0, money_max)
      and public.drack_is_int(d->'color', -2147483648, 4294967295) and public.drack_opt_str(d->'icon', 16);
  when 'transactions' then
    return public.drack_keys_only(d, array['id','accountId','categoryId','amount','type','note','date','pocketId',
             'isTransfer','transferId','isRecurring','recurringFrequency','nextRecurringDate','isUnlimitedRecurring'])
      and d ?& array['id','accountId','categoryId','amount','type','date'] and id_matches
      and public.drack_opt_int(d->'accountId') and d->'accountId' is not null
      and public.drack_is_str(d->'categoryId', 64) and public.drack_is_int(d->'amount', 0, money_max)
      and d->>'type' in ('IN','OUT') and public.drack_opt_str(d->'note', 1000)
      and public.drack_opt_int(d->'date') and d->'date' is not null
      and public.drack_opt_int(d->'pocketId') and public.drack_opt_bool(d->'isTransfer')
      and public.drack_opt_str(d->'transferId', 64) and public.drack_opt_bool(d->'isRecurring')
      and public.drack_opt_str(d->'recurringFrequency', 16) and public.drack_opt_int(d->'nextRecurringDate')
      and public.drack_opt_bool(d->'isUnlimitedRecurring');
  when 'spend_limits' then
    return public.drack_keys_only(d, array['id','categoryId','monthlyLimit','periodMonth'])
      and d ?& array['id','monthlyLimit'] and id_matches
      and public.drack_opt_str(d->'categoryId', 64) and public.drack_is_int(d->'monthlyLimit', 0, money_max)
      and public.drack_opt_str(d->'periodMonth', 16);
  when 'debts' then
    return public.drack_keys_only(d, array['id','type','personName','amount','accountId','date','dueDate','note',
             'isSettled','settledAt','recordToBalance','linkedTxId','settleTxId'])
      and d ?& array['id','type','personName','amount','date'] and id_matches
      and d->>'type' in ('DEBT','LEND') and public.drack_is_str(d->'personName', 100) and char_length(d->>'personName') > 0
      and public.drack_is_int(d->'amount', 1, money_max) and public.drack_opt_int(d->'date') and d->'date' is not null
      and public.drack_opt_int(d->'accountId') and public.drack_opt_int(d->'dueDate') and public.drack_opt_str(d->'note', 1000)
      and public.drack_opt_bool(d->'isSettled') and public.drack_opt_int(d->'settledAt') and public.drack_opt_bool(d->'recordToBalance')
      and public.drack_opt_int(d->'linkedTxId') and public.drack_opt_int(d->'settleTxId');
  when 'debt_entries' then
    return public.drack_keys_only(d, array['id','debtId','kind','amount','accountId','date','note','txId'])
      and d ?& array['id','debtId','kind','amount','date'] and id_matches
      and public.drack_opt_int(d->'debtId') and d->'debtId' is not null and d->>'kind' in ('PAY','ADD')
      and public.drack_is_int(d->'amount', 1, money_max) and public.drack_opt_int(d->'date') and d->'date' is not null
      and public.drack_opt_int(d->'accountId') and public.drack_opt_str(d->'note', 1000) and public.drack_opt_int(d->'txId');
  when 'payment_reminders' then
    return public.drack_keys_only(d, array['id','title','amount','categoryId','frequency','dayOfWeek','dayOfMonth',
             'timeHour','timeMinute','isEnabled','linkedTxId','notes'])
      and d ?& array['id','title','amount'] and id_matches
      and public.drack_is_str(d->'title', 200) and public.drack_is_int(d->'amount', 0, money_max)
      and public.drack_opt_str(d->'categoryId', 64) and public.drack_opt_str(d->'frequency', 16)
      and (d->'dayOfWeek' is null or public.drack_is_int(d->'dayOfWeek', 1, 7))
      and (d->'dayOfMonth' is null or public.drack_is_int(d->'dayOfMonth', 1, 31))
      and (d->'timeHour' is null or public.drack_is_int(d->'timeHour', 0, 23))
      and (d->'timeMinute' is null or public.drack_is_int(d->'timeMinute', 0, 59))
      and public.drack_opt_bool(d->'isEnabled') and public.drack_opt_int(d->'linkedTxId') and public.drack_opt_str(d->'notes', 1000);
  when 'contacts' then
    -- daftar nama orang untuk Utang & Piutang
    return public.drack_keys_only(d, array['id','name','note'])
      and d ?& array['id','name'] and id_matches
      and public.drack_is_str(d->'name', 100) and char_length(d->>'name') > 0 and public.drack_opt_str(d->'note', 200);
  when 'wallet' then
    return doc_id = 'public'
      and public.drack_keys_only(d, array['evm','sol','kaspa','xrp','updatedAt'])
      and (d->'evm' is null or (jsonb_typeof(d->'evm') = 'string' and d->>'evm' ~ '^0x[0-9a-fA-F]{40}$'))
      and (d->'sol' is null or (jsonb_typeof(d->'sol') = 'string' and d->>'sol' ~ '^[1-9A-HJ-NP-Za-km-z]{32,44}$'))
      and (d->'xrp' is null or (jsonb_typeof(d->'xrp') = 'string' and d->>'xrp' ~ '^r[1-9A-HJ-NP-Za-km-z]{24,34}$'))
      and (d->'kaspa' is null or (jsonb_typeof(d->'kaspa') = 'string' and char_length(d->>'kaspa') <= 7000
           and d->>'kaspa' ~ '^kaspa:[a-z0-9]{61,63}(,kaspa:[a-z0-9]{61,63}){0,99}$'));
  else
    return false;
  end case;
end;
$$;

-- ---------------------------------------------------------------- profil
create table if not exists public.profiles (
  user_id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
  name text check (char_length(name) <= 100),
  email text check (char_length(email) <= 254),
  couple_id text check (char_length(couple_id) <= 128),
  role text check (char_length(role) <= 40),
  wallet_name text check (char_length(wallet_name) <= 60),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- ---------------------------------------------------------------- dokumen milik pengguna
create table if not exists public.user_docs (
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  coll text not null,
  doc_id text not null check (char_length(doc_id) between 1 and 64),
  data jsonb not null,
  updated_at timestamptz not null default now(),
  primary key (user_id, coll, doc_id),
  constraint user_docs_valid check (public.drack_valid_user_doc(coll, doc_id, data))
);
create index if not exists user_docs_updated on public.user_docs (user_id, updated_at);

-- ---------------------------------------------------------------- cadangan cloud (hanya tambah & hapus)
create table if not exists public.backups (
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  id text not null check (id ~ '^[A-Za-z0-9_-]{8,64}$'),
  created_at timestamptz not null default now(),
  device text not null check (char_length(device) <= 80),
  schema int not null check (schema between 1 and 100),
  format text not null check (format = 'gzip-base64'),
  size_bytes int not null check (size_bytes between 0 and 50000000),
  parts int not null check (parts between 1 and 20),
  accounts int not null default 0, pockets int not null default 0,
  categories int not null default 0, transactions int not null default 0,
  sha256 text not null check (char_length(sha256) <= 64),
  primary key (user_id, id)
);
create table if not exists public.backup_parts (
  user_id uuid not null default auth.uid(),
  backup_id text not null,
  idx int not null check (idx between 0 and 19),
  data text not null check (char_length(data) <= 800000),
  primary key (user_id, backup_id, idx),
  foreign key (user_id, backup_id) references public.backups(user_id, id) on delete cascade
);

-- ---------------------------------------------------------------- ruang pasangan
create table if not exists public.couples (
  id text primary key check (char_length(id) <= 128),
  invite_code text not null unique check (invite_code ~ '^DW-[A-HJ-NP-Z2-9]{8}$'),
  partner1_uid uuid not null default auth.uid() references auth.users(id) on delete cascade,
  partner2_uid uuid references auth.users(id) on delete set null,
  data jsonb not null default '{}'::jsonb check (jsonb_typeof(data) = 'object' and char_length(data::text) <= 20000),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create table if not exists public.couple_docs (
  couple_id text not null references public.couples(id) on delete cascade,
  coll text not null check (coll in ('transactions','goals','groceries','cards','health')),
  doc_id text not null check (char_length(doc_id) between 1 and 128),
  data jsonb not null check (jsonb_typeof(data) = 'object' and char_length(data::text) <= 20000),
  updated_at timestamptz not null default now(),
  primary key (couple_id, coll, doc_id)
);

create or replace function public.drack_is_couple_member(cid text)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.couples c
                 where c.id = cid and auth.uid() in (c.partner1_uid, c.partner2_uid))
$$;

-- Anggota tidak boleh mengubah siapa anggota ruangnya; kode undangan hanya boleh diganti pembuat ruang
create or replace function public.drack_couples_guard()
returns trigger language plpgsql as $$
begin
  if current_setting('drack.joining', true) = 'on' then return new; end if;
  if new.id <> old.id or new.partner1_uid <> old.partner1_uid
     or new.partner2_uid is distinct from old.partner2_uid or new.created_at <> old.created_at then
    raise exception 'Anggota ruang tidak bisa diubah langsung';
  end if;
  if new.invite_code <> old.invite_code and auth.uid() <> old.partner1_uid then
    raise exception 'Hanya pembuat ruang yang bisa mengganti kode undangan';
  end if;
  new.updated_at := now();
  return new;
end;
$$;
drop trigger if exists couples_guard on public.couples;
create trigger couples_guard before update on public.couples for each row execute function public.drack_couples_guard();

-- Pratinjau undangan (nama ruang & pembuat) tanpa membuka data lain
create or replace function public.couple_invite_preview(code text)
returns table (couple_id text, couple_name text, partner1_name text, is_full boolean)
language sql stable security definer set search_path = public as $$
  select c.id, c.data->>'coupleName', c.data->>'partner1Name', c.partner2_uid is not null
  from public.couples c where c.invite_code = upper(trim(code)) and auth.uid() is not null
$$;

-- Bergabung ke ruang pasangan dengan kode undangan
create or replace function public.join_couple(code text, my_name text, my_role text)
returns text language plpgsql security definer set search_path = public as $$
declare c public.couples;
begin
  if auth.uid() is null then raise exception 'Masuk dulu'; end if;
  if char_length(coalesce(my_name,'')) > 60 or char_length(coalesce(my_role,'')) > 40 then raise exception 'Nama/peran terlalu panjang'; end if;
  select * into c from public.couples where invite_code = upper(trim(code)) for update;
  if not found then raise exception 'Kode undangan tidak ditemukan'; end if;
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
  return c.id;
end;
$$;

-- ---------------------------------------------------------------- RLS
alter table public.profiles enable row level security;
alter table public.user_docs enable row level security;
alter table public.backups enable row level security;
alter table public.backup_parts enable row level security;
alter table public.couples enable row level security;
alter table public.couple_docs enable row level security;

drop policy if exists own_profile on public.profiles;
create policy own_profile on public.profiles for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

drop policy if exists own_docs on public.user_docs;
create policy own_docs on public.user_docs for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

drop policy if exists own_backups_read on public.backups;
drop policy if exists own_backups_insert on public.backups;
drop policy if exists own_backups_delete on public.backups;
create policy own_backups_read on public.backups for select to authenticated using (user_id = auth.uid());
create policy own_backups_insert on public.backups for insert to authenticated with check (user_id = auth.uid());
create policy own_backups_delete on public.backups for delete to authenticated using (user_id = auth.uid());

drop policy if exists own_parts_read on public.backup_parts;
drop policy if exists own_parts_insert on public.backup_parts;
drop policy if exists own_parts_delete on public.backup_parts;
create policy own_parts_read on public.backup_parts for select to authenticated using (user_id = auth.uid());
create policy own_parts_insert on public.backup_parts for insert to authenticated with check (user_id = auth.uid());
create policy own_parts_delete on public.backup_parts for delete to authenticated using (user_id = auth.uid());

drop policy if exists couple_read on public.couples;
drop policy if exists couple_create on public.couples;
drop policy if exists couple_update on public.couples;
drop policy if exists couple_delete on public.couples;
create policy couple_read on public.couples for select to authenticated
  using (auth.uid() in (partner1_uid, partner2_uid));
create policy couple_create on public.couples for insert to authenticated
  with check (partner1_uid = auth.uid() and partner2_uid is null);
create policy couple_update on public.couples for update to authenticated
  using (auth.uid() in (partner1_uid, partner2_uid)) with check (auth.uid() in (partner1_uid, partner2_uid));
create policy couple_delete on public.couples for delete to authenticated using (partner1_uid = auth.uid());

drop policy if exists couple_docs_all on public.couple_docs;
create policy couple_docs_all on public.couple_docs for all to authenticated
  using (public.drack_is_couple_member(couple_id)) with check (public.drack_is_couple_member(couple_id));

-- Tanpa akses untuk pengguna anonim
revoke all on public.profiles, public.user_docs, public.backups, public.backup_parts, public.couples, public.couple_docs from anon;
grant select, insert, update, delete on public.profiles, public.user_docs, public.couples, public.couple_docs to authenticated;
grant select, insert, delete on public.backups, public.backup_parts to authenticated;
revoke execute on function public.join_couple(text, text, text) from anon;
revoke execute on function public.couple_invite_preview(text) from anon;

-- ---------------------------------------------------------------- realtime (HP ⇄ web)
do $$ begin
  alter publication supabase_realtime add table public.user_docs;
exception when duplicate_object then null; end $$;
do $$ begin
  alter publication supabase_realtime add table public.couples;
exception when duplicate_object then null; end $$;
do $$ begin
  alter publication supabase_realtime add table public.couple_docs;
exception when duplicate_object then null; end $$;
do $$ begin
  alter publication supabase_realtime add table public.profiles;
exception when duplicate_object then null; end $$;
-- Agar event DELETE membawa kolom kunci (dipakai klien untuk menghapus baris lokal)
alter table public.user_docs replica identity full;
alter table public.couple_docs replica identity full;
