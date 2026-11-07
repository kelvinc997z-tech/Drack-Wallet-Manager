# DeFi Wallet (dompet kripto non-kustodian)

Dibuka dari tombol **+** di Beranda → accent bar → **DeFi Wallet**.

## Fitur
- **Impor seed phrase** BIP39 (12/15/18/21/24 kata) dari MetaMask, Rainbow, Coinbase Wallet,
  Trust Wallet, atau dompet lain yang dipakai lewat WAGMI/WalletConnect. Jalur turunan
  `m/44'/60'/0'/0/{n}`; saat impor ditampilkan 5 alamat pertama untuk memilih akun yang cocok.
- **Buat dompet baru** (12 kata dari `SecureRandom`) dengan verifikasi 3 kata acak.
- **Terima**: alamat + QR code. **Kirim**: koin native (ETH/POL/BNB) di Ethereum, Base,
  Arbitrum One, Optimism, Polygon, BNB Chain, dan Sepolia (testnet).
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
| Kriptografi | web3j crypto + BouncyCastle 1.80 (tanpa kripto buatan sendiri) |

Diuji: alamat turunan cocok dengan vektor uji resmi (`test … junk` → `0xf39F…2266`, `0x7099…79C8`);
transaksi bertanda tangan didekode ulang dengan ethers.js (tipe, chain, pengirim, tujuan, nominal cocok).

## Batasan yang perlu diketahui
- Hanya koin native; token ERC-20, NFT, swap, dan koneksi dApp (WalletConnect) belum ada.
- Passphrase BIP39 ("kata ke-25") belum didukung.
- Seed phrase sempat berada di memori sebagai `String` saat diproses (keterbatasan JVM/web3j);
  buffer byte dihapus, tetapi `String` dibersihkan oleh garbage collector.
- RPC memakai node publik (publicnode.com). Belum diaudit pihak ketiga — **uji dulu di Sepolia**
  dengan nominal kecil sebelum memakai dana besar.
- Bila kunci layar HP diganti/dihapus, kunci Keystore ikut hilang → impor ulang dengan seed phrase.
