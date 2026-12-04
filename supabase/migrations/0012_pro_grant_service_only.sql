-- Tutup pro_grant_saweria untuk anon/authenticated: hanya Worker (service_role) yang boleh memanggil.
-- JANGAN jalankan sebelum secret Worker SUPABASE_SERVICE_KEY terpasang (npx wrangler secret put SUPABASE_SERVICE_KEY)
-- dan Worker sudah dideploy ulang; kalau tidak, aktivasi Pro lewat Saweria berhenti bekerja.
revoke execute on function public.pro_grant_saweria(text, text, text, int) from public, anon, authenticated;
grant execute on function public.pro_grant_saweria(text, text, text, int) to service_role;
