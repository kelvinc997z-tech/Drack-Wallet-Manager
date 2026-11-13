-- Kuota Klepon untuk Worker Cloudflare: dipanggil dengan token pengguna sendiri, hanya menambah pemakaian akun itu.
create or replace function public.klepon_consume_self(p_day text, p_limit int)
returns int language sql security definer set search_path = public as $$
  select public.klepon_consume(auth.uid(), p_day, least(greatest(p_limit, 0), 60)) where auth.uid() is not null;
$$;
revoke execute on function public.klepon_consume_self(text, int) from public, anon;
grant execute on function public.klepon_consume_self(text, int) to authenticated;
