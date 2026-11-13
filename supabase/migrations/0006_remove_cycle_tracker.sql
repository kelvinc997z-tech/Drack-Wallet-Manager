-- Hapus fitur siklus (0005). Aman dijalankan ulang. PERMANEN: semua data siklus terhapus.
drop policy if exists couple_docs_cycle_share_owner on public.couple_docs;
drop policy if exists couple_docs_cycle_share_owner_upd on public.couple_docs;
drop policy if exists couple_docs_cycle_share_owner_del on public.couple_docs;

delete from public.couple_docs where coll = 'cycle_share';
alter table public.couple_docs drop constraint if exists couple_docs_coll_check;
alter table public.couple_docs add constraint couple_docs_coll_check
  check (coll in ('transactions','goals','groceries','cards','health','wallets'));

drop table if exists public.cycle_days;
drop table if exists public.cycle_settings;
drop function if exists public.drack_cycle_symptoms_ok(text[]);
