# SDK resmi Kaspa — asal-usul file

- Sumber: https://github.com/kaspanet/rusty-kaspa tag **v2.1.0** (commit 01b532e8b553523216471682649693af92f0fd16)
- Varian: `wasm32-core` (kunci & alamat, Wallet SDK: createTransactions/sign) — sama dengan `web/kaspa-core` di rilis resmi
- Perintah build (mengikuti `wasm/build-web` resmi):
  - `RUSTFLAGS=-Ctarget-cpu=mvp cargo build --release --target wasm32-unknown-unknown -p kaspa-wasm --features wasm32-core`
  - `wasm-bindgen 0.2.100 --target web --weak-refs --out-name kaspa` (versi sesuai Cargo.lock)
  - Toolchain: rustc 1.97.0 (2d8144b78 2026-07-07)
  - Tanpa wasm-opt (ukuran setelah kompresi APK hampir sama).
- SHA-256:
  - kaspa_bg.wasm: `d6045d94969fb5c7d90a77e185d89ed6b73896ea7e5f4ff078ddeb88bfc0fac9`
  - kaspa.js: `7a4c217f52f3508d2036a2a4a9a2df0d086d5f4e1e1aee2ff886c9e35a5b6fa2`
- **Penyimpanan di APK**: `kaspa_bg.wasm` disimpan sebagai `kaspa_wasm_part00.txt … part06.txt`
  (gzip + base64, < 1 MB per file) karena GitHub Sync di Google AI Studio tidak membawa file biner 12,5 MB.
  Saat dijalankan, `KaspaEngine` menyatukan potongan, mendekompresi, dan **menolak** hasil yang SHA-256-nya
  tidak sama dengan nilai di atas. Membuat ulang potongan: `python3 tools/pack_kaspa_wasm.py kaspa_bg.wasm`.
- Diuji: vektor uji resmi `wallet/keys/src/derivation/gen1/hd.rs`
  (`hunt bitter … silk`, index 1 → `kaspatest:qrc2959g…ave6wyg`) cocok; estimate/sign/sweep berhasil;
  penandatanganan sebagian ditolak SDK.
- `boot.js`, `bridge*.js` / `bridge.html` adalah kode DRACK (penghubung aplikasi ⇄ SDK), bukan bagian SDK.
- Lisensi SDK: ISC (lihat LICENSE-rusty-kaspa.txt).
