# DeFi Wallet (dompet kripto non-kustodian)

Dibuka dari tombol **+** di Beranda → accent bar → **DeFi Wallet**.

## Fitur
- **Impor seed phrase** BIP39 (12/15/18/21/24 kata) dari MetaMask, Rainbow, Coinbase Wallet,
  Trust Wallet, atau dompet lain yang dipakai lewat WAGMI/WalletConnect. Jalur turunan
  `m/44'/60'/0'/0/{n}`; saat impor ditampilkan 5 alamat pertama untuk memilih akun yang cocok.
- **Buat dompet baru** (12 kata dari `SecureRandom`) dengan verifikasi 3 kata acak.
- **Terima**: alamat + QR code. **Kirim**: koin native (ETH/POL/BNB) di Ethereum, Base,
  Arbitrum One, Optimism, Polygon, BNB Chain, dan Sepolia (testnet).
- **Solana (SOL)** — kompatibel Phantom/Solflare: seed phrase yang sama, jalur `m/44'/501'/{akun}'/0'`
  (SLIP-0010 Ed25519). Kirim SOL (termasuk Maks) dengan biaya dari node (`getFeeForMessage`), pengecekan
  aturan *rent* (alamat baru minimal ±0,00089 SOL, sisa saldo 0 atau ≥ batas rent), token SPL ditampilkan
  (USDC/USDT dikenali), status konfirmasi otomatis, Solana Devnet untuk uji coba. Diimplementasikan native
  (BouncyCastle Ed25519 + web3j BIP39), tanpa WebView. Diverifikasi: vektor resmi SLIP-0010 cocok, alamat
  sama dengan pustaka independen (micro-key-producer), transaksi didekode & tanda tangan valid menurut SDK
  resmi **@solana/web3.js v3**.
- **Tampilan v2** bergaya dompet Solana: akun + identicon, pill jaringan, saldo besar + total semua jaringan,
  tombol bulat, tab Token/Aktivitas, aset di jaringan lain (pindah sekali ketuk), dan **pemilih jaringan**
  dengan pencarian, saldo per jaringan, serta sakelar jaringan uji.
- **Kaspa (KAS)** memakai **SDK resmi rusty-kaspa v2.1.0** (`wasm32-core`, kode yang sama dengan Kaspa-NG):
  alamat `kaspa:…` dari seed phrase yang sama (jalur resmi `m/44'/111111'/0'`, 25 alamat penerima +
  25 kembalian dipindai), terima (QR), kirim (termasuk Maks), biaya dihitung SDK (fee rate dari node),
  data jaringan lewat REST resmi `api.kaspa.org`, explorer `explorer.kaspa.org`.
- **DRACK Pay**: bayar tagihan KAS dan USDT (BEP-20) dari `pay.drackpay.online`. Tagihan dibuka lewat tombol di
  checkout (`drackwallet://pay/<ID>`), pindai QR, atau tempel tautan. Lihat bagian *Pembayaran DRACK Pay*.
- Saldo + estimasi Rupiah (CoinGecko), riwayat kirim dengan status, tautan explorer.

## Model keamanan
| Lapisan | Implementasi |
|---|---|
| Penyimpanan seed | AES-256-GCM, kunci di **Android Keystore** (StrongBox bila ada), tidak bisa diekspor |
| Akses kunci | Wajib sidik jari/wajah kuat atau PIN/pola perangkat (berlaku 30 detik), `setUnlockedDeviceRequired` |
| Integritas | Ciphertext diikat ke alamat via AAD; data rusak → ditolak |
| Membuka dompet | Autentikasi setiap kali layar DeFi dibuka; kirim & lihat seed phrase selalu autentikasi ulang |
| Layar | `FLAG_SECURE` (blok screenshot/rekam), pratinjau Recent dimatikan, anti-tapjacking |
| Clipboard | Seed yang ditempel langsung dihapus dari clipboard; tidak ada tombol salin seed |
| Backup | Brankas dikecualikan dari backup cloud & transfer perangkat; tidak pernah ke Firestore/website |
| Transaksi | Validasi checksum EIP-55, cek `eth_chainId` node, EIP-1559/EIP-155 (anti-replay), tanda tangan didekode ulang & diverifikasi (pengirim, tujuan, nominal, chain), hash dari node dicocokkan dengan hash lokal |
| Jaringan | Klien HTTP khusus: hanya HTTPS, tanpa logging, tanpa redirect |
| Kriptografi | EVM: web3j crypto + BouncyCastle 1.80. Kaspa: SDK resmi rusty-kaspa v2.1.0. Tanpa kripto buatan sendiri |
| Kaspa SDK | Berjalan di WebView tersembunyi **tanpa akses internet** (semua permintaan selain aset lokal diblokir), tanpa akses file, tanpa navigasi; kanal pesan `addWebMessageListener` dibatasi origin lokal; SDK menolak transaksi yang tidak lengkap ditandatangani; ID transaksi dari node harus sama dengan ID dari SDK |

Kaspa diuji: vektor uji resmi rusty-kaspa (`hunt bitter … silk`, index 1 → `kaspatest:qrc2959g…ave6wyg`) cocok;
estimate/sign/sweep dengan kunci dari beberapa alamat berhasil; payload lolos model resmi
`SubmitTransactionRequest` kaspa-rest-server. Asal-usul & SHA-256 file SDK: `app/src/main/assets/kaspa/BUILD-INFO.md`.

Diuji: alamat turunan cocok dengan vektor uji resmi (`test … junk` → `0xf39F…2266`, `0x7099…79C8`);
transaksi bertanda tangan didekode ulang dengan ethers.js (tipe, chain, pengirim, tujuan, nominal cocok).

## Batasan yang perlu diketahui
- Kirim: koin native (ETH/POL/BNB/SOL/KAS). Token SPL baru ditampilkan; kirim token SPL/ERC-20 secara bebas, NFT, swap,
  dan koneksi dApp belum ada.
- Kaspa: bila memori HP tidak cukup memuat SDK, aplikasi menampilkan pesan (tidak lagi tertutup paksa).
- Kaspa: hanya mainnet; dompet Kaspa generasi lama (KDX / web wallet lama, jalur `m/44'/972/0'`) belum didukung.
  Ukuran APK bertambah ±4–5 MB (file WASM SDK). Butuh "Android System WebView" versi baru.
- Passphrase BIP39 ("kata ke-25") belum didukung.
- Seed phrase sempat berada di memori sebagai `String` saat diproses (keterbatasan JVM/web3j);
  buffer byte dihapus, tetapi `String` dibersihkan oleh garbage collector.
- RPC memakai node publik (publicnode.com). Belum diaudit pihak ketiga — **uji dulu di Sepolia**
  dengan nominal kecil sebelum memakai dana besar.
- Bila kunci layar HP diganti/dihapus, kunci Keystore ikut hilang → impor ulang dengan seed phrase.

## Pembayaran DRACK Pay

- Tautan dan QR hanya membawa ID tagihan. Toko, nominal, dan alamat selalu dibaca dari `pay.drackpay.online`, dan
  dibaca ulang tepat sebelum tanda tangan. Bila ada yang berubah, tidak ada yang ditandatangani.
- USDT: kontrak dan chain ID (56) adalah konstanta di aplikasi (`BscUsdt.kt`), tidak pernah dari server. Saldo USDT dan
  BNB diperiksa, transfer disimulasikan lewat `eth_call`, lalu transaksi bertanda tangan didekode ulang: pengirim,
  penerima, nominal, kontrak, nonce, dan gas harus sama dengan yang ditinjau.
- Nominal ditampilkan lengkap tanpa pembulatan, karena gateway dapat membedakan pesanan dari selisih kecil.
- ID transaksi disimpan sebelum dikirim. Satu tagihan tidak bisa dibayar dua kali dari HP ini, kecuali transaksinya
  sudah pasti gagal di blockchain (15 konfirmasi dengan status gagal, USDT tidak berpindah).
- Bila jaringan tidak mengenal transaksi setelah satu menit, tombol **Kirim ulang** mengirim byte yang sama. Nonce-nya
  sama, jadi tidak bisa membayar dua kali.
- Bila tagihan membawa `paymentTag`, penanda itu ditambahkan di akhir data transfer USDT atau menjadi payload transaksi
  KAS, dan ikut diperiksa saat hasil tanda tangan didekode. Tanpa penanda yang tepat, gateway tidak melunasi tagihan.
- Tagihan dari toko yang dibekukan, tautan yang dicabut toko (`revoked`), dan tagihan lama yang terikat ke dompet tertentu
  (`senderBound`) tidak bisa dibayar di aplikasi. Alasannya ditampilkan.
  Pembayaran yang sudah terkirim sebelum tautan dicabut tetap dilaporkan ke gateway.
- Setelah 15 konfirmasi, ID transaksi diserahkan ke gateway. Gateway yang mendeteksi pembayaran sendiri tidak
  memerlukannya, dan aplikasi cukup membaca status lunas.

## Sebelum memakai uang sungguhan (Kaspa)

1. Aktifkan Kaspa sampai alamat `kaspa:q…` muncul.
2. Catat seed phrase di kertas (menu → Lihat seed phrase → "Saya sudah mencatatnya di kertas").
3. Halaman **Terima** → **Periksa dari seed phrase**: aplikasi menurunkan ulang alamat lewat SDK resmi dan
   mencocokkannya. Bila alamat tersimpan tidak cocok, alamat diganti dengan yang benar dan pengguna diperingatkan.
4. Impor seed phrase yang sama ke **Kaspa-NG** atau **Kaspium**: alamat penerima pertama (jalur
   `m/44'/111111'/0'/0/0`) harus sama persis.
5. Uji terima & kirim dengan nominal kecil sebelum menyimpan jumlah besar.

Halaman Terima menampilkan peringatan selama seed phrase belum ditandai dicatat atau alamat belum diverifikasi.

## Isolasi proses Kaspa

SDK resmi Kaspa (WASM ~12,5 MB) berjalan di WebView di dalam **proses Android terpisah** `:kaspa`
(`KaspaService`, tidak diekspor). Aplikasi utama berkomunikasi lewat `Messenger` (`KaspaClient`).
Bila proses itu mati (mis. kehabisan memori saat mengompilasi WASM), aplikasi utama tetap berjalan dan
menampilkan pesan. Proses `:kaspa` dihentikan saat DeFi Wallet ditutup agar memorinya dibebaskan.
Seed phrase hanya dikirim antar-proses di dalam aplikasi yang sama (UID sama), tidak pernah ke luar.

## Logo jaringan

Logo Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Solana, dan Kaspa ada di
`app/src/main/res/drawable-nodpi/ic_net_*.png`. Gambar ini dibuat dari SVG paket
[`@web3icons/core`](https://github.com/0xa3k5/web3icons) v4.0.58 (lisensi MIT, © 0xa3k5)
dan dipakai hanya untuk menandai jaringan. Merek dan logo tetap milik pemilik masing-masing.
Jaringan uji (Sepolia, Solana Devnet) memakai logo jaringan utamanya dalam warna abu-abu.
