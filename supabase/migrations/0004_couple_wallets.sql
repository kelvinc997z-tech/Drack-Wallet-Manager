-- Kantong kas bersama yang bisa diubah pasangan (nama + ikon) disimpan di couple_docs dengan coll = 'wallets'.
-- Aman dijalankan ulang.
alter table public.couple_docs drop constraint if exists couple_docs_coll_check;
alter table public.couple_docs add constraint couple_docs_coll_check
  check (coll in ('transactions','goals','groceries','cards','health','wallets'));
