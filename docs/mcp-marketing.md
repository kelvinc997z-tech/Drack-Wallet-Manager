# MCP pemasaran DRACK (Cloudflare Worker `drack-otp`)

Endpoint: `POST https://drack-otp.kelvinc997z.workers.dev/mcp` — MCP Streamable HTTP, **stateless** (tanpa session ID, tanpa SSE).
Kode: `otp-worker/src/mcp.js` (server + auth), `otp-worker/src/threads.js` (Threads API), tes di `otp-worker/test/{mcp,threads}.test.js`.

Riwayat Git tidak memuat implementasi MCP sebelumnya (hanya pernah ada di dasbor Cloudflare), sehingga ditulis ulang dengan `@modelcontextprotocol/sdk`.

## Autentikasi
`Authorization: Bearer <MCP_API_KEY>` atau `X-API-Key: <MCP_API_KEY>`. Tanpa Secret `MCP_API_KEY` → 503; kunci salah/tidak ada → 401. Kunci lewat query string tidak didukung (bocor di log).
Klien SSE lawas (`GET /mcp`) mendapat 405: ubah konfigurasi klien ke transport Streamable HTTP.

## Tool
| Tool | Catatan |
|---|---|
| `threads_publish` `{text 1–500, confirm}` | hanya bila `confirm=true`; cek duplikat 24 jam; tanpa retry |
| `threads_reply` `{post_id, text, confirm}` | idem, memakai `reply_to_id` |
| `threads_search` `{query, search_type?, limit?}` | butuh permission `threads_keyword_search`; error API diteruskan apa adanya |
| `threads_status` `{}` | read-only; tidak menampilkan token |

Timeout saat menulis → status `unknown` (kiriman mungkin sudah terbit), tidak diulang otomatis. Batas laju: 120 req/menit/IP, 10 publikasi/jam/IP (per isolate).

## Secret / variabel Cloudflare (atur di dasbor, jangan di Git)
`MCP_API_KEY`, `THREADS_ACCESS_TOKEN`, opsional `THREADS_USER_ID`. `keep_vars = true` menjaga variabel dasbor saat deploy GitHub.
Permission token Threads: `threads_basic`, `threads_content_publish`, `threads_manage_replies`, `threads_keyword_search`.
