-- Koleksi 'wallet' (alamat publik untuk dasbor web) kini menerima alamat Bitcoin (bc1q…) dan TRON (T…).
-- Sebelumnya CHECK menolak field 'btc' dan 'trx' sehingga sinkron alamat gagal diam-diam.
-- Fungsi validasi diganti utuh (isi sama dengan 0009, hanya cabang 'wallet' diperluas). Aman dijalankan ulang.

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
  when 'plans' then
    -- rencana bertanggal di Planner (web)
    return public.drack_keys_only(d, array['id','title','date','amount','note','done'])
      and d ?& array['id','title','date'] and id_matches
      and public.drack_is_str(d->'title', 120) and char_length(d->>'title') > 0
      and public.drack_is_int(d->'date', 0, 9223372036854775807)
      and (d->'amount' is null or public.drack_is_int(d->'amount', 0, money_max))
      and public.drack_opt_str(d->'note', 500) and public.drack_opt_bool(d->'done');
  when 'holdings' then
    -- aset kripto/ETF/saham/emas (GOLD: simbol XAU, qty dalam gram): jumlah unit + harga beli rata-rata (opsional, rupiah)
    return public.drack_keys_only(d, array['id','kind','symbol','name','qty','avgCost','note'])
      and d ?& array['id','kind','symbol','qty'] and id_matches
      and jsonb_typeof(d->'kind') = 'string' and d->>'kind' in ('CRYPTO','ETF','STOCK','GOLD')
      and jsonb_typeof(d->'symbol') = 'string' and d->>'symbol' ~ '^[A-Z0-9^][A-Z0-9.=-]{0,19}$'
      and public.drack_opt_str(d->'name', 60)
      and jsonb_typeof(d->'qty') = 'string' and d->>'qty' ~ '^[0-9]{1,15}([.][0-9]{1,10})?$' and (d->>'qty')::numeric > 0
      and (d->'avgCost' is null or public.drack_is_int(d->'avgCost', 0, money_max))
      and public.drack_opt_str(d->'note', 200);
  when 'wallet' then
    return doc_id = 'public'
      and public.drack_keys_only(d, array['evm','sol','kaspa','xrp','btc','trx','updatedAt'])
      and (d->'evm' is null or (jsonb_typeof(d->'evm') = 'string' and d->>'evm' ~ '^0x[0-9a-fA-F]{40}$'))
      and (d->'sol' is null or (jsonb_typeof(d->'sol') = 'string' and d->>'sol' ~ '^[1-9A-HJ-NP-Za-km-z]{32,44}$'))
      and (d->'xrp' is null or (jsonb_typeof(d->'xrp') = 'string' and d->>'xrp' ~ '^r[1-9A-HJ-NP-Za-km-z]{24,34}$'))
      and (d->'btc' is null or (jsonb_typeof(d->'btc') = 'string' and d->>'btc' ~ '^bc1q[02-9ac-hj-np-z]{38}$'))
      and (d->'trx' is null or (jsonb_typeof(d->'trx') = 'string' and d->>'trx' ~ '^T[1-9A-HJ-NP-Za-km-z]{33}$'))
      and (d->'kaspa' is null or (jsonb_typeof(d->'kaspa') = 'string' and char_length(d->>'kaspa') <= 7000
           and d->>'kaspa' ~ '^kaspa:[a-z0-9]{61,63}(,kaspa:[a-z0-9]{61,63}){0,99}$'));
  else
    return false;
  end case;
end;
$$;
