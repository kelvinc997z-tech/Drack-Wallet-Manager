#!/usr/bin/env python3
"""
Mengemas kaspa_bg.wasm (SDK resmi rusty-kaspa) menjadi beberapa file teks kecil di app/src/main/assets/kaspa/.

Alasan: GitHub Sync di Google AI Studio tidak membawa file biner besar (12,5 MB), sehingga SDK hilang dari APK.
File teks < 1 MB ikut tersinkron. Aplikasi menyatukan potongan, mendekompresi, lalu memverifikasi SHA-256
(lihat KaspaEngine.wasmBytes) sehingga isinya tetap identik byte-per-byte dengan build resmi.

Pakai:  python3 tools/pack_kaspa_wasm.py path/ke/kaspa_bg.wasm
"""
import base64, gzip, hashlib, pathlib, sys

PART_CHARS = 900_000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/kaspa"

def main(src: str) -> None:
    raw = pathlib.Path(src).read_bytes()
    digest = hashlib.sha256(raw).hexdigest()
    packed = base64.b64encode(gzip.compress(raw, compresslevel=9, mtime=0)).decode("ascii")
    for old in OUT.glob("kaspa_wasm_part*.txt"):
        old.unlink()
    parts = [packed[i:i + PART_CHARS] for i in range(0, len(packed), PART_CHARS)]
    for i, p in enumerate(parts):
        (OUT / f"kaspa_wasm_part{i:02d}.txt").write_text(p, encoding="ascii")
    print(f"{len(raw)} byte -> {len(parts)} potongan teks; SHA-256 {digest}")

if __name__ == "__main__":
    main(sys.argv[1])
