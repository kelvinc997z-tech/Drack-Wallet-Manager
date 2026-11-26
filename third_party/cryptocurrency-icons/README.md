# cryptocurrency-icons (pihak ketiga)

- Sumber: paket npm `cryptocurrency-icons` 0.18.1 oleh spothq (https://github.com/spothq/cryptocurrency-icons), folder `svg/color/`.
- Lisensi: **CC0-1.0** (domain publik) — salinan utuh di `LICENSE` di folder ini.
- Merek dagang koin tetap milik pemiliknya masing-masing; logo dipakai hanya untuk mengenali aset di daftar pengguna.

Berkas yang dipakai (simbol DRACK ← berkas paket):
ADA←ada.svg, ATOM←atom.svg, AVAX←avax.svg, BCH←bch.svg, BNB←bnb.svg, BTC←btc.svg, DOGE←doge.svg, DOT←dot.svg,
ETC←etc.svg, ETH←eth.svg, FIL←fil.svg, LINK←link.svg, LTC←ltc.svg, MATIC←matic.svg, POL←matic.svg (rebrand Polygon),
SOL←sol.svg, TRX←trx.svg, UNI←uni.svg, USDC←usdc.svg, USDT←usdt.svg, XLM←xlm.svg, XRP←xrp.svg.

Tidak ada di paket → lencana bulat warna + teks (buatan sendiri): TON, SHIB, NEAR, APT, ARB, OP, SUI, KAS, PEPE.

Hasil: `web/public/crypto/*.svg` (salinan apa adanya) dan `app/src/main/java/com/example/moneymanager/CryptoIcons.kt`
(lapisan path, dibuat oleh `gen.py`). Buat ulang: `npm pack cryptocurrency-icons@0.18.1`, ekstrak, lalu
`python3 -I third_party/cryptocurrency-icons/gen.py <folder>/package/svg/color`.
