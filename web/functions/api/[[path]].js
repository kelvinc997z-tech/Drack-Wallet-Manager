// Proxy drack.site/api/{prices,klepon,logo} → Worker drack-otp lewat service binding API (web/wrangler.toml).
// Alasan: *.workers.dev diblokir sebagian ISP Indonesia (peringatan sertifikat / TrustPositif), drack.site tidak.
const PATHS = new Set(['prices', 'klepon', 'logo'])

export async function onRequest({ request, params, env }) {
  const path = [].concat(params.path ?? []).join('/')
  if (!PATHS.has(path)) return Response.json({ error: { code: 'not-found', message: 'Tidak ditemukan.' } }, { status: 404 })
  const url = new URL(request.url)
  // Host internal mana pun boleh; Worker hanya membaca pathname + query
  return env.API.fetch(new Request(`https://drack-otp.internal/${path}${url.search}`, request))
}
