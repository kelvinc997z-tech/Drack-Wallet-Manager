-- Kuota harian Klepon AI per akun. Tanpa policy RLS = hanya Edge Function (service role) yang bisa membaca/menulis.
create table if not exists public.klepon_usage (
  user_id uuid primary key references auth.users(id) on delete cascade,
  day text not null,
  count int not null default 0
);
alter table public.klepon_usage enable row level security;
revoke all on public.klepon_usage from anon, authenticated;

-- Menambah pemakaian secara atomik. Mengembalikan jumlah setelah ditambah, atau NULL bila batas tercapai.
create or replace function public.klepon_consume(p_user uuid, p_day text, p_limit int)
returns int language plpgsql security definer set search_path = public as $$
declare n int;
begin
  insert into public.klepon_usage as k (user_id, day, count) values (p_user, p_day, 1)
  on conflict (user_id) do update
    set count = case when k.day = p_day then k.count + 1 else 1 end, day = p_day
    where k.day <> p_day or k.count < p_limit
  returning count into n;
  return n;
end;
$$;
revoke execute on function public.klepon_consume(uuid, text, int) from public, anon, authenticated;
