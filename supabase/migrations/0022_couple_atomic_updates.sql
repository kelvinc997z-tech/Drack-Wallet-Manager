-- Setoran target dan reaksi emoji Ruang Pasangan secara atomik (tanpa baca-lalu-tulis ulang dari aplikasi).
-- Aman dijalankan ulang. Aplikasi lama (1.1.81) tetap jalan: fungsi ini hanya tambahan, tidak ada yang diubah/dihapus.

create or replace function public.couple_goal_deposit(p_couple text, p_goal text, p_amount numeric)
returns numeric
language plpgsql security invoker set search_path = public as $$
declare v_new numeric;
begin
  if auth.uid() is null or not public.drack_is_couple_member(p_couple) then
    raise exception 'Bukan anggota ruang ini';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount > 1000000000000 then
    raise exception 'Nominal tidak valid';
  end if;
  update public.couple_docs
     set data = jsonb_set(data, '{currentAmount}',
                          to_jsonb(coalesce((data->>'currentAmount')::numeric, 0) + p_amount), true),
         updated_at = now()
   where couple_id = p_couple and coll = 'goals' and doc_id = p_goal
   returning (data->>'currentAmount')::numeric into v_new;
  if not found then raise exception 'Target tidak ditemukan'; end if;
  return v_new;
end $$;

create or replace function public.couple_tx_react(p_couple text, p_tx text, p_emoji text)
returns void
language plpgsql security invoker set search_path = public as $$
begin
  if auth.uid() is null or not public.drack_is_couple_member(p_couple) then
    raise exception 'Bukan anggota ruang ini';
  end if;
  if p_emoji is null or char_length(p_emoji) not between 1 and 16 then
    raise exception 'Emoji tidak valid';
  end if;
  update public.couple_docs
     set data = data || jsonb_build_object(
           'reactions', coalesce(data->'reactions', '{}'::jsonb) || jsonb_build_object(auth.uid()::text, p_emoji)),
         updated_at = now()
   where couple_id = p_couple and coll = 'transactions' and doc_id = p_tx;
  if not found then raise exception 'Transaksi tidak ditemukan'; end if;
end $$;

revoke all on function public.couple_goal_deposit(text, text, numeric) from public, anon;
revoke all on function public.couple_tx_react(text, text, text) from public, anon;
grant execute on function public.couple_goal_deposit(text, text, numeric) to authenticated;
grant execute on function public.couple_tx_react(text, text, text) to authenticated;
