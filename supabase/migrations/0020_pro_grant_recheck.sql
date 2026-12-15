-- Pastikan ulang pro_grant_saweria hanya untuk service_role (Worker), apa pun status 0012 yang dulu dijalankan manual.
-- Aman dijalankan berulang. Worker sudah wajib SUPABASE_SERVICE_KEY (otp-worker/src/pro.js gagal tertutup tanpa kunci itu).
revoke execute on function public.pro_grant_saweria(text, text, text, int) from public, anon, authenticated;
grant execute on function public.pro_grant_saweria(text, text, text, int) to service_role;
