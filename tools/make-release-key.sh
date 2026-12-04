#!/usr/bin/env bash
# Buat kunci tanda tangan rilis DRACK. JALANKAN DI KOMPUTER ANDA, bukan di repo/chat.
# Hasil: file .jks (SIMPAN OFFLINE + cadangan; hilang = tidak bisa update app) dan teks base64
# yang Anda tempel sendiri ke GitHub → Settings → Secrets and variables → Actions.
set -euo pipefail
OUT="${1:-$HOME/drack-release.jks}"
[ -e "$OUT" ] && { echo "Sudah ada: $OUT (hapus/ganti nama dulu)"; exit 1; }
read -rsp "Password keystore (min 12 karakter): " PW; echo
[ "${#PW}" -ge 12 ] || { echo "Terlalu pendek"; exit 1; }
keytool -genkeypair -v -keystore "$OUT" -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "$PW" -keypass "$PW" -dname "CN=DRACK Wallet, O=DRACK, C=ID"
echo; echo "== Sidik jari sertifikat (SHA-256), untuk halaman /unduh =="
keytool -list -v -keystore "$OUT" -alias upload -storepass "$PW" | grep "SHA256:"
echo; echo "== Secret GitHub yang harus dibuat =="
echo "KEYSTORE_BASE64 : isi file ini → $OUT.b64"
base64 -w0 "$OUT" > "$OUT.b64" 2>/dev/null || base64 "$OUT" | tr -d '\n' > "$OUT.b64"
echo "STORE_PASSWORD  : password yang barusan Anda ketik"
echo "KEY_PASSWORD    : sama dengan STORE_PASSWORD"
echo; echo "Setelah ditempel ke GitHub: hapus $OUT.b64, simpan $OUT di tempat aman (password manager + flashdisk)."
