import { useEffect, useRef, useState, type ReactNode } from 'react'
import './landing.css'
import { TxIcon } from './icons'
import { initLandingMotion } from './landingMotion'

/* ---------- ikon garis (SVG, tajam di layar apa pun) ---------- */
const Line = ({ d, size = 26 }: { d: ReactNode; size?: number }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{d}</svg>
)
const I = {
  piggy: <><path d="M5 11a6 5 0 0 1 11-2.5h2l1 2v3l-1.5.8L16 17v2h-2.5v-1.5h-4V19H7v-2.3A5 5 0 0 1 5 11z" /><circle cx="15" cy="11" r=".6" fill="currentColor" /></>,
  chart: <><path d="M4 20V4" /><path d="M4 20h16" /><path d="M7 15l4-4 3 3 5-6" /></>,
  bell: <><path d="M6 16V11a6 6 0 1 1 12 0v5l1.5 2h-15z" /><path d="M10 20a2 2 0 0 0 4 0" /></>,
  grid: <><rect x="3.5" y="3.5" width="7" height="7" rx="1.6" /><rect x="13.5" y="3.5" width="7" height="7" rx="1.6" /><rect x="3.5" y="13.5" width="7" height="7" rx="1.6" /><rect x="13.5" y="13.5" width="7" height="7" rx="1.6" /></>,
  doc: <><path d="M6 3h8l4 4v14H6z" /><path d="M14 3v4h4" /><path d="M9 13h6M9 17h6" /></>,
  cloud: <><path d="M7 18h10a4 4 0 0 0 .6-7.95A6 6 0 0 0 6.1 9.5 4.3 4.3 0 0 0 7 18z" /><path d="M12 11v5M9.8 13.8 12 16l2.2-2.2" /></>,
  heart: <><path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z" /></>,
  sun: <><circle cx="12" cy="12" r="4" /><path d="M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8" /></>,
  lock: <><rect x="5" y="10.5" width="14" height="10" rx="2.5" /><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5" /></>,
  finger: <><path d="M8.5 20c-1-2-1.5-4-1.5-6a5 5 0 0 1 10 0" /><path d="M12 21c-.8-2.2-1-4.3-1-7a1 1 0 0 1 2 0c0 2 .3 3.8 1 5.5" /><path d="M5 11a7 7 0 0 1 13.5-2.5" /></>,
  key: <><circle cx="8" cy="15" r="4" /><path d="M11 12l8-8M16 7l2 2M14 9l1.5 1.5" /></>,
  shield: <><path d="M12 3 4.5 6v6c0 4.8 3.2 8.4 7.5 9.8 4.3-1.4 7.5-5 7.5-9.8V6z" /><path d="M8.8 12.2l2.3 2.3 4.2-4.4" /></>,
  sync: <><path d="M20 8a8 8 0 0 0-14.5-2.5L4 7" /><path d="M4 3v4h4" /><path d="M4 16a8 8 0 0 0 14.5 2.5L20 17" /><path d="M20 21v-4h-4" /></>,
  moon: <><path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z" /></>,
  spark: <><path d="M12 3v4M12 17v4M3 12h4M17 12h4M6 6l2.5 2.5M15.5 15.5 18 18M6 18l2.5-2.5M15.5 8.5 18 6" /></>,
}

const NETS: [string, string][] = [['eth', 'Ethereum'], ['base', 'Base'], ['arb', 'Arbitrum'], ['op', 'Optimism'], ['polygon', 'Polygon'], ['bsc', 'BNB Chain'], ['sol', 'Solana'], ['kas', 'Kaspa']]

/* ---------- latar segitiga bersudut (SVG vektor) ---------- */
function Facets({ className = '' }: { className?: string }) {
  const id = className || 'f'
  return (
    <svg className={'mm-facets ' + className} viewBox="0 0 800 600" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <defs>
        <linearGradient id={id + 'a'} x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#E3EBFF" /><stop offset="1" stopColor="#B9CCFF" /></linearGradient>
        <linearGradient id={id + 'b'} x1="1" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#F2F6FF" /><stop offset="1" stopColor="#D2DEFF" /></linearGradient>
        <linearGradient id={id + 'c'} x1="0" y1="1" x2="1" y2="0"><stop offset="0" stopColor="#9DB6FF" /><stop offset="1" stopColor="#E8EEFF" /></linearGradient>
      </defs>
      <g data-facet="1"><polygon points="120,80 520,20 380,420" fill={`url(#${id}a)`} opacity=".85" /><polygon points="380,420 760,300 520,520" fill={`url(#${id}c)`} opacity=".5" /></g>
      <g data-facet="2"><polygon points="380,420 520,20 760,300" fill={`url(#${id}b)`} /><polygon points="520,520 760,300 700,590" fill={`url(#${id}a)`} opacity=".7" /></g>
      <g data-facet="3"><polygon points="60,420 380,420 220,590" fill={`url(#${id}c)`} opacity=".6" /></g>
    </svg>
  )
}

/* ---------- mockup ponsel (HTML/CSS: HD di semua kepadatan layar) ---------- */
function Phone({ children, className = '', label }: { children: ReactNode; className?: string; label?: string }) {
  return (
    <div className={'mm-phone ' + className} role="img" aria-label={label}>
      <div className="mm-phone-screen"><div className="mm-notch" />{children}</div>
    </div>
  )
}

const StatusBar = () => <div className="mm-status"><span>9:41</span><span className="mm-status-r"><i /><i /><b /></span></div>

function HomeScreen() {
  return (
    <>
      <StatusBar />
      <div className="mm-sc-top"><div><small>Selamat pagi,</small><b>Kelvin</b></div><span className="mm-ava">K</span></div>
      <div className="mm-balance">
        <small>Total saldo</small>
        <b>Rp 12.450.000</b>
        <div className="mm-acts">
          <div><i className="on"><TxIcon kind="out" size={18} /></i>Pengeluaran</div>
          <div><i><TxIcon kind="in" size={18} /></i>Pemasukan</div>
          <div><i><TxIcon kind="swap" size={18} /></i>Transfer</div>
        </div>
      </div>
      <div className="mm-two"><div><small>Pemasukan</small><b className="pos">Rp 8,5 jt</b></div><div><small>Pengeluaran</small><b className="neg">Rp 3,2 jt</b></div></div>
      <div className="mm-list-h">Transaksi terakhir</div>
      {[['out', 'Makan siang', 'Makan', '−Rp 45.000', 'neg'], ['in', 'Gaji November', 'Gaji', '+Rp 8.500.000', 'pos'], ['swap', 'Ke Dana Darurat', 'Kantong', 'Rp 500.000', 'tf'], ['out', 'Listrik', 'Tagihan', '−Rp 320.000', 'neg']].map(([k, t, c, a, cl]) => (
        <div className="mm-row" key={t}><i className={'k-' + k}><TxIcon kind={k as 'out'} size={15} color="currentColor" /></i><span><b>{t}</b><small>{c}</small></span><em className={cl}>{a}</em></div>
      ))}
    </>
  )
}

function DefiScreen() {
  const rows: [string, string, string, string][] = [['sol', 'Solana', '2,5 SOL', 'Rp 6.000.000'], ['eth', 'Ethereum', '0,12 ETH', 'Rp 6.419.000'], ['kas', 'Kaspa', '1.500 KAS', 'Rp 2.250.000'], ['bsc', 'BNB Chain', '0,12 BNB', 'Rp 1.209.000'], ['polygon', 'Polygon', '24 POL', 'Rp 84.000']]
  return (
    <>
      <StatusBar />
      <div className="mm-sc-title">DeFi Wallet</div>
      <div className="mm-defi-total"><small>Total aset digital</small><b>Rp 15.962.000</b><span className="mm-chip">+4,2% hari ini</span></div>
      <div className="mm-defi-acts"><span>Terima</span><span className="on">Kirim</span><span>Riwayat</span></div>
      {rows.map(([id, n, a, v]) => (
        <div className="mm-tok" key={id}><img src={`/net/${id}.png`} alt="" width={30} height={30} /><span><b>{n}</b><small>{a}</small></span><em>{v}</em></div>
      ))}
    </>
  )
}

function AddScreen() {
  return (
    <>
      <StatusBar />
      <div className="mm-sc-title">Catat transaksi</div>
      <div className="mm-seg"><span className="on">Pengeluaran</span><span>Pemasukan</span><span>Transfer</span></div>
      <div className="mm-amount"><small>Nominal</small><b>Rp 45.000</b></div>
      <div className="mm-field"><small>Kategori</small><div className="mm-cats"><span className="on">🍔 Makan</span><span>🚗 Transport</span><span>🛍️ Belanja</span></div></div>
      <div className="mm-field"><small>Rekening</small><b>Bank Utama</b></div>
      <div className="mm-field"><small>Catatan</small><b>Makan siang</b></div>
      <div className="mm-cta-btn">Simpan</div>
    </>
  )
}

/* ---------- obrolan asisten AI ---------- */
const CHAT: ['me' | 'ai', string][] = [
  ['me', 'Pengeluaranku bulan ini paling banyak di mana?'],
  ['ai', 'Belanja naik 28% dari Oktober — Rp 457.000. Makan dan transport masih sesuai anggaran.'],
  ['me', 'Berapa yang aman dipakai per hari?'],
  ['ai', 'Sisa anggaran Rp 2,4 jt untuk 23 hari: sekitar Rp 104.000 per hari. 👍'],
  ['me', 'Bagaimana supaya bisa menabung 20%?'],
  ['ai', 'Batasi belanja ke Rp 300.000 dan sisihkan Rp 1,7 jt di awal bulan ke kantong Dana Darurat.'],
]

const FEATURES: [ReactNode, string, string][] = [
  [I.piggy, 'Kantong tabungan', 'Pisahkan dana darurat, liburan, atau DP rumah lengkap dengan target dan progresnya.'],
  [I.chart, 'Analisis & tren', 'Proporsi pengeluaran per kategori, tren 30 hari, dan perbandingan dengan bulan lalu.'],
  [I.bell, 'Anggaran & pengingat', 'Batas bulanan dengan jatah harian, plus pengingat sebelum tagihan jatuh tempo.'],
  [I.grid, 'Widget layar utama', 'Saldo, catat cepat, anggaran, transaksi terakhir, dan pengingat tanpa membuka aplikasi.'],
  [I.doc, 'Ekspor laporan', 'Unduh laporan ke Excel, PDF, atau CSV dari HP maupun dasbor web.'],
  [I.cloud, 'Cadangan otomatis', 'Cadangan terjadwal ke Google Drive dan cloud DRACK, pulihkan kapan saja.'],
  [I.heart, 'Ruang pasangan', 'Kelola keuangan bersama pasangan dengan undangan kode yang aman.'],
  [I.sun, 'Mode terang & gelap', 'Tampilan yang nyaman di mata, siang maupun malam.'],
  [I.sync, 'Sinkron HP ⇄ web', 'Catat di ponsel, tinjau di laptop. Data yang sama, di mana pun Anda masuk.'],
]

const SECURITY: [ReactNode, string, string][] = [
  [I.lock, 'PIN 6 digit', 'Jeda bertahap saat salah memasukkan.'],
  [I.finger, 'Biometrik', 'Sidik jari atau wajah untuk membuka aplikasi dan menyetujui kiriman kripto.'],
  [I.key, 'Android Keystore', 'Frasa pemulihan terenkripsi di perangkat, tidak pernah ke server.'],
  [I.shield, 'Akses khusus pemilik', 'Koneksi HTTPS, kebijakan keamanan ketat, dan keluar otomatis 30 menit.'],
]

export default function Landing() {
  const root = useRef<HTMLDivElement>(null)
  // Tema: pilihan tersimpan (sama dengan dasbor), atau ikuti setelan perangkat
  const [dark, setDark] = useState(() => {
    const saved = localStorage.getItem('drack_theme')
    return saved ? saved === 'dark' : window.matchMedia('(prefers-color-scheme: dark)').matches
  })
  useEffect(() => (root.current ? initLandingMotion(root.current) : undefined), [])
  useEffect(() => {
    document.title = 'DRACK Wallet — Keuangan pribadi & dompet kripto dalam satu aplikasi'
  }, [])
  useEffect(() => {
    document.body.classList.toggle('light', !dark)
    document.body.style.background = dark ? '#070A12' : '#ffffff'
    document.querySelector('meta[name=theme-color]')?.setAttribute('content', dark ? '#070A12' : '#ffffff')
    return () => { document.body.style.background = '' }
  }, [dark])
  const toggleTheme = () => { const d = !dark; setDark(d); localStorage.setItem('drack_theme', d ? 'dark' : 'light') }

  return (
    <div className={'mm' + (dark ? ' dark' : '')} ref={root}>
      <nav className="mm-nav">
        <div className="mm-wrap mm-nav-in">
          <a className="mm-brand" href="/"><img src="/logo.png" alt="" width={34} height={34} />DRACK Wallet</a>
          <div className="mm-links"><a href="#fitur">Fitur</a><a href="#defi">DeFi Wallet</a><a href="#klepon">Asisten AI</a><a href="#keamanan">Keamanan</a></div>
          <button type="button" className="mm-theme" onClick={toggleTheme} aria-label={dark ? 'Ganti ke mode terang' : 'Ganti ke mode gelap'} title={dark ? 'Mode terang' : 'Mode gelap'}>
            <span className="mm-theme-ic">{dark ? <Line d={I.sun} size={18} /> : <Line d={I.moon} size={18} />}</span>
          </button>
          <a className="mm-btn-pill" href="/app">Masuk</a>
        </div>
      </nav>

      {/* HERO */}
      <header className="mm-hero">
        <Facets className="fx-hero" />
        <div className="mm-wrap mm-hero-in">
          <div className="mm-hero-copy">
            <h1 data-anim="title">Keuangan pribadi &amp; <span className="mm-blue">dompet kripto</span> dalam satu aplikasi</h1>
            <p className="mm-lead" data-anim="up">DRACK Wallet mencatat pemasukan, pengeluaran, dan tabungan Anda — lengkap dengan dompet aset digital non-kustodian di 8 jaringan blockchain.</p>
            <div className="mm-ctas" data-anim="up"><a className="mm-btn-pill lg" href="/app">Masuk ke dasbor</a><a className="mm-link" href="#fitur">Lihat fitur →</a></div>
            <div className="mm-stats" data-anim="up">
              <div><b data-count="8">8</b><small>jaringan kripto</small></div>
              <div><b>HP ⇄ Web</b><small>data selalu selaras</small></div>
              <div><b data-count="9">9</b><small>fitur keuangan</small></div>
            </div>
          </div>
          <div className="mm-hero-art">
            <Phone className="back" label="Layar DeFi Wallet"><DefiScreen /></Phone>
            <Phone className="front" label="Layar beranda DRACK Wallet"><HomeScreen /></Phone>
            <div className="mm-toast a" data-float="1"><i><TxIcon kind="in" size={16} color="#16A34A" /></i><span><b>Gaji masuk</b><small>+Rp 8.500.000</small></span></div>
            <div className="mm-toast b" data-float="2"><img src="/net/kas.png" alt="" width={28} height={28} /><span><b>Kaspa diterima</b><small>+250 KAS</small></span></div>
          </div>
        </div>
      </header>

      {/* CATAT */}
      <section className="mm-sec mm-split">
        <div className="mm-wrap mm-split-in">
          <div className="mm-art mm-art-tri">
            <div className="mm-tri" data-par="tri" />
            <Phone className="solo" label="Layar catat transaksi"><AddScreen /></Phone>
          </div>
          <div className="mm-copy">
            <h2 data-anim="up">Catat dalam <span className="mm-blue">hitungan detik</span>, lihat semua saldo sekaligus</h2>
            <div className="mm-duo" data-anim="stagger">
              <div><h3>Pengeluaran, pemasukan, transfer</h3><p>Sekali ketuk dari beranda, widget, atau dasbor web. Transfer antar-rekening tercatat di kedua sisi.</p></div>
              <div><h3>Kategori &amp; rekening Anda sendiri</h3><p>Atur kategori, subkategori, dan rekening — bank, e-wallet, tunai — sesuai kebiasaan Anda.</p></div>
            </div>
            <p className="mm-note" data-anim="up">Satu akun untuk aplikasi Android dan dasbor web. Perubahan tersimpan di cloud dan langsung tampil di perangkat lain.</p>
          </div>
        </div>
      </section>

      {/* GRID FITUR */}
      <section id="fitur" className="mm-sec mm-grid-sec">
        <div className="mm-wrap">
          <div className="mm-sec-head" data-anim="up"><span className="mm-badge">FITUR</span><h2>Semua yang Anda butuhkan untuk <span className="mm-blue">mengatur uang</span></h2></div>
          <div className="mm-grid" data-anim="grid">
            {FEATURES.map(([ic, t, d]) => (
              <article className="mm-feat" key={t}><div className="mm-feat-ic"><Line d={ic} /></div><h3>{t}</h3><p>{d}</p></article>
            ))}
          </div>
        </div>
      </section>

      {/* DEFI */}
      <section id="defi" className="mm-sec mm-split mm-defi">
        <Facets className="fx-soft" />
        <div className="mm-wrap mm-split-in">
          <div className="mm-copy">
            <h2 data-anim="up"><span className="mm-blue">Dompet kripto</span> non-kustodian, kunci tetap di tangan Anda</h2>
            <p className="mm-p" data-anim="up">Buat atau impor frasa pemulihan, lalu terima dan kirim aset di 8 jaringan. Frasa pemulihan dienkripsi Android Keystore dan tidak pernah dikirim ke server.</p>
            <div className="mm-nets" data-anim="nets">
              {NETS.map(([id, n]) => <figure key={id}><img src={`/net/${id}.png`} alt="" width={48} height={48} loading="lazy" /><figcaption>{n}</figcaption></figure>)}
            </div>
            <p className="mm-small" data-anim="up">Kaspa memakai SDK resmi rusty-kaspa. Setiap pengiriman dikonfirmasi sidik jari atau PIN. Saldo juga bisa dipantau dari dasbor web.</p>
            <div data-anim="up"><a className="mm-btn-pill" href="/app">Pantau di dasbor web</a></div>
          </div>
          <div className="mm-art"><Phone className="solo tilt" label="Layar DeFi Wallet"><DefiScreen /></Phone></div>
        </div>
      </section>

      {/* ASISTEN AI */}
      <section id="klepon" className="mm-sec mm-split">
        <div className="mm-wrap mm-split-in">
          <div className="mm-art">
            <div className="mm-chat-panel">
              <div className="mm-chat-head"><span className="mm-ai-ava"><Line d={I.spark} size={16} /></span><div><b>Klepon 1.0</b><small>Asisten keuangan AI</small></div></div>
              <div className="mm-chat">{CHAT.map(([who, t], i) => <div key={i} className={'mm-bub ' + who} data-bubble>{t}</div>)}</div>
            </div>
          </div>
          <div className="mm-copy">
            <h2 data-anim="up">Asisten AI yang <span className="mm-blue">memahami keuangan Anda</span></h2>
            <p className="mm-p" data-anim="up">Tanyakan apa saja tentang pengeluaran, anggaran, atau kebiasaan belanja. Klepon membaca data Anda sendiri dan menjawab dalam bahasa sehari-hari.</p>
            <div className="mm-quad" data-anim="stagger">
              <div><h3>Analisis otomatis</h3><p>Kategori yang paling boros dan perubahannya dari bulan lalu.</p></div>
              <div><h3>Jatah harian</h3><p>Berapa yang aman dipakai hari ini agar anggaran tidak jebol.</p></div>
              <div><h3>Tanya jawab</h3><p>Ajukan pertanyaan lanjutan tentang data keuangan Anda langsung di dasbor web.</p></div>
              <div><h3>Status kesehatan</h3><p>Penilaian Sangat Sehat hingga Waspada beserta rasio tabungan bulan ini.</p></div>
            </div>
          </div>
        </div>
      </section>

      {/* KEAMANAN */}
      <section id="keamanan" className="mm-sec mm-security">
        <div className="mm-wrap">
          <div className="mm-sec-head" data-anim="up"><span className="mm-badge">KEAMANAN</span><h2>Dibangun dengan <span className="mm-blue">keamanan</span> sejak awal</h2>
            <p className="mm-p">Data keuangan hanya bisa diakses pemilik akun. Aturan basis data diuji otomatis, dan sesi web berakhir sendiri saat tidak aktif.</p></div>
          <div className="mm-sec-cards" data-anim="grid">
            {SECURITY.map(([ic, t, d]) => <article className="mm-feat card" key={t}><div className="mm-feat-ic"><Line d={ic} /></div><h3>{t}</h3><p>{d}</p></article>)}
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="mm-cta">
        <div className="mm-wrap mm-cta-in" data-anim="up">
          <div><h2>Mulai kelola keuangan Anda hari ini</h2><p>Masuk dengan akun yang sama seperti di aplikasi DRACK di ponsel.</p></div>
          <a className="mm-btn-pill lg" href="/app">Masuk ke dasbor</a>
        </div>
      </section>

      <footer className="mm-foot">
        <div className="mm-wrap">
          <div className="mm-foot-top">
            <div><a className="mm-brand" href="/"><img src="/logo.png" alt="" width={34} height={34} />DRACK Wallet</a><p>Keuangan pribadi dan dompet aset digital non-kustodian dalam satu aplikasi. Aset kripto mengandung risiko — simpan frasa pemulihan Anda secara offline.</p></div>
            <div className="mm-foot-links"><a href="#fitur">Fitur</a><a href="#defi">DeFi Wallet</a><a href="#keamanan">Keamanan</a><a href="/app">Masuk</a></div>
          </div>
          <div className="mm-foot-bot"><span>© {new Date().getFullYear()} DRACK Wallet. Hak cipta dilindungi.</span><span>drack.site</span></div>
        </div>
      </footer>
    </div>
  )
}
