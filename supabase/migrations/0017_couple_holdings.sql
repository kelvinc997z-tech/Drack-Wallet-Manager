-- Aset investasi bersama (kripto, ETF, saham, emas) di Ruang Pasangan: koleksi 'holdings' di couple_docs.
alter table public.couple_docs drop constraint if exists couple_docs_coll_check;
alter table public.couple_docs add constraint couple_docs_coll_check
  check (coll in ('transactions','goals','groceries','cards','health','wallets','tasks','holdings'));
