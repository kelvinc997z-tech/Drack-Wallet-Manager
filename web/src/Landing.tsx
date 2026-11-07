import { useEffect } from 'react'
import './landing.css'
import { TxIcon } from './icons'


const Line = ({ d, size = 28 }: { d: React.ReactNode; size?: number }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{d}</svg>
)
const I = {
  bolt: <path d="M13 3 5 13.5h6L10 21l8-10.5h-6z" />,
  wallet: <><rect x="3" y="6" width="18" height="13" rx="3" /><path d="M16 12.5h2.5" /><path d="M6 6V5a2 2 0 0 1 2-2h8" /></>,
  chart: <><path d="M4 20V4" /><path d="M4 20h16" /><path d="M7 15l4-4 3 3 5-6" /></>,
  bell: <><path d="M6 16V11a6 6 0 1 1 12 0v5l1.5 2h-15z" /><path d="M10 20a2 2 0 0 0 4 0" /></>,
  sun: <><circle cx="12" cy="12" r="4" /><path d="M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8" /></>,
  grid: <><rect x="3.5" y="3.5" width="7" height="7" rx="1.6" /><rect x="13.5" y="3.5" width="7" height="7" rx="1.6" /><rect x="3.5" y="13.5" width="7" height="7" rx="1.6" /><rect x="13.5" y="13.5" width="7" height="7" rx="1.6" /></>,
  lock: <><rect x="5" y="10.5" width="14" height="10" rx="2.5" /><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5" /></>,
  finger: <><path d="M8.5 20c-1-2-1.5-4-1.5-6a5 5 0 0 1 10 0" /><path d="M12 21c-.8-2.2-1-4.3-1-7a1 1 0 0 1 2 0c0 2 .3 3.8 1 5.5" /><path d="M5 11a7 7 0 0 1 13.5-2.5" /></>,
  key: <><circle cx="8" cy="15" r="4" /><path d="M11 12l8-8M16 7l2 2M14 9l1.5 1.5" /></>,
  shield: <><path d="M12 3 4.5 6v6c0 4.8 3.2 8.4 7.5 9.8 4.3-1.4 7.5-5 7.5-9.8V6z" /><path d="M8.8 12.2l2.3 2.3 4.2-4.4" /></>,
  sync: <><path d="M20 8a8 8 0 0 0-14.5-2.5L4 7" /><path d="M4 3v4h4" /><path d="M4 16a8 8 0 0 0 14.5 2.5L20 17" /><path d="M20 21v-4h-4" /></>,
  doc: <><path d="M6 3h8l4 4v14H6z" /><path d="M14 3v4h4" /><path d="M9 13h6M9 17h6" /></>,
}

const NETS: [string, string][] = [['eth', 'Ethereum'], ['base', 'Base'], ['arb', 'Arbitrum'], ['op', 'Optimism'], ['polygon', 'Polygon'], ['bsc', 'BNB Chain'], ['sol', 'Solana'], ['kas', 'Kaspa']]

/** Animasi muncul saat bagian masuk layar (dimatikan bila pengguna memilih gerakan dikurangi). */
function useReveal() {
  useEffect(() => {
    const els = Array.from(document.querySelectorAll<HTMLElement>('.lp [data-reveal]'))
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches || !('IntersectionObserver' in window)) {
      els.forEach((e) => e.classList.add('in')); return
    }
    const io = new IntersectionObserver((entries) => entries.forEach((en) => { if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target) } }), { threshold: 0.15, rootMargin: '0px 0px -40px 0px' })
    els.forEach((e) => io.observe(e))
    return () => io.disconnect()
  }, [])
}

function Phone() {
  return (
    <div className="lp-phone" aria-hidden="true">
      <div className="lp-phone-screen">
        <div className="lp-phone-notch" />
        <div className="lp-ph-top"><span>Beranda</span><span className="lp-ph-pill" /></div>
        <div className="lp-ph-card">
          <small>Total saldo</small>
          <b>Rp 12.450.000</b>
          <div className="lp-ph-acts">
            <div><i className="primary"><TxIcon kind="out" size={20} /></i>Pengeluaran</div>
            <div><i><TxIcon kind="in" size={20} /></i>Pemasukan</div>
            <div><i><TxIcon kind="swap" size={20} /></i>Transfer</div>
          </div>
        </div>
        <div className="lp-ph-sum"><div><small>Pemasukan</small><b className="pos">Rp 8,5 jt</b></div><div><small>Pengeluaran</small><b className="neg">Rp 3,2 jt</b></div></div>
        {[['out', 'Makan siang', '−Rp 45.000', 'neg'], ['in', 'Gaji', '+Rp 8.500.000', 'pos'], ['swap', 'Dana Darurat', '−Rp 500.000', 'tf']].map(([k, t, a, c]) => (
          <div className="lp-ph-row" key={t}><i><TxIcon kind={k as 'out'} size={16} /></i><span>{t}</span><b className={c}>{a}</b></div>
        ))}
      </div>
    </div>
  )
}

export default function Landing() {
  useReveal()
  useEffect(() => {
    document.body.classList.remove('light')
    document.title = 'DRACK Wallet — Keuangan pribadi & aset digital'
  }, [])

  return (
    <div className="lp">
      <nav className="lp-nav">
        <div className="lp-wrap lp-nav-in">
          <a className="lp-brand" href="/"><img src="/logo.png" alt="" width={26} height={26} />DRACK Wallet</a>
          <div className="lp-links">
            <a href="#fitur">Fitur</a><a href="#aset-digital">Aset Digital</a><a href="#keamanan">Keamanan</a>
          </div>
          <a className="lp-btn sm" href="/app">Masuk</a>
        </div>
      </nav>

      <header className="lp-hero">
        <div className="lp-wrap">
          <p className="lp-eyebrow" data-reveal>DRACK Wallet</p>
          <h1 data-reveal>Keuangan Anda.<br /><span className="lp-grad">Lebih jernih.</span></h1>
          <p className="lp-lead" data-reveal>Catat, pantau, dan rencanakan keuangan pribadi — lengkap dengan dompet aset digital — dalam satu aplikasi yang aman.</p>
          <div className="lp-ctas" data-reveal>
            <a className="lp-btn" href="/app">Masuk ke dasbor</a>
            <a className="lp-link" href="#fitur">Pelajari lebih lanjut <span>›</span></a>
          </div>
          <div className="lp-hero-visual" data-reveal><Phone /></div>
        </div>
      </header>

      <section className="lp-statement">
        <div className="lp-wrap">
          <h2 data-reveal>Setiap rupiah tercatat.<br /><span className="lp-dim">Setiap keputusan lebih yakin.</span></h2>
        </div>
      </section>

      <section id="fitur" className="lp-section">
        <div className="lp-wrap">
          <p className="lp-eyebrow" data-reveal>Fitur</p>
          <h2 className="lp-h2" data-reveal>Semua yang Anda butuhkan.<br /><span className="lp-dim">Tanpa yang tidak perlu.</span></h2>
          <div className="lp-bento">
            <article className="lp-tile big" data-reveal>
              <div className="lp-tile-ic"><Line d={I.bolt} /></div>
              <h3>Catat dalam hitungan detik.</h3>
              <p>Pengeluaran, pemasukan, dan transfer antar-rekening cukup sekali ketuk. Kategori dan ikon bisa Anda tentukan sendiri.</p>
              <div className="lp-tiles-row">
                <div><i className="primary"><TxIcon kind="out" size={26} /></i>Pengeluaran</div>
                <div><i><TxIcon kind="in" size={26} /></i>Pemasukan</div>
                <div><i><TxIcon kind="swap" size={26} /></i>Transfer</div>
              </div>
            </article>
            <article className="lp-tile" data-reveal>
              <div className="lp-tile-ic"><Line d={I.wallet} /></div>
              <h3>Semua aset, satu tampilan.</h3>
              <p>Rekening bank, dompet elektronik, tunai, dan kantong tabungan bertarget.</p>
              <div className="lp-meter"><span style={{ width: '64%' }} /></div><small className="lp-small">Dana Darurat · 64%</small>
            </article>
            <article className="lp-tile" data-reveal>
              <div className="lp-tile-ic"><Line d={I.chart} /></div>
              <h3>Analisis yang jelas.</h3>
              <p>Proporsi dan tren pengeluaran, plus rekomendasi dari asisten AI <b>Klepon 1.0</b>.</p>
            </article>
            <article className="lp-tile" data-reveal>
              <div className="lp-tile-ic"><Line d={I.bell} /></div>
              <h3>Anggaran &amp; pengingat.</h3>
              <p>Batas bulanan dengan jatah per hari, dan pengingat sebelum tagihan jatuh tempo.</p>
            </article>
            <article className="lp-tile" data-reveal>
              <div className="lp-tile-ic"><Line d={I.grid} /></div>
              <h3>Widget layar utama.</h3>
              <p>Saldo, catat cepat, anggaran, transaksi terakhir, dan pengingat — tanpa membuka aplikasi.</p>
            </article>
            <article className="lp-tile" data-reveal>
              <div className="lp-tile-ic"><Line d={I.sun} /></div>
              <h3>Terang atau gelap.</h3>
              <p>Tampilan yang nyaman di mata, siang maupun malam.</p>
            </article>
            <article className="lp-tile wide" data-reveal>
              <div className="lp-tile-ic"><Line d={I.sync} /></div>
              <h3>Ponsel dan web, selalu selaras.</h3>
              <p>Masuk dengan akun yang sama di aplikasi Android dan di dasbor web. Ekspor laporan ke Excel, PDF, atau CSV, dan simpan cadangan otomatis di cloud.</p>
              <div className="lp-chips"><span>Excel</span><span>PDF</span><span>CSV</span><span>Cadangan cloud</span></div>
            </article>
          </div>
        </div>
      </section>

      <section id="aset-digital" className="lp-section lp-dark2">
        <div className="lp-wrap lp-center">
          <p className="lp-eyebrow" data-reveal>Aset Digital</p>
          <h2 className="lp-h2" data-reveal>Dompet kripto non-kustodian.<br /><span className="lp-dim">Kunci privat tetap di perangkat Anda.</span></h2>
          <div className="lp-nets" data-reveal>
            {NETS.map(([id, name]) => <figure key={id}><img src={`/net/${id}.png`} alt="" width={72} height={72} loading="lazy" /><figcaption>{name}</figcaption></figure>)}
          </div>
          <p className="lp-lead small" data-reveal>Kaspa menggunakan SDK resmi rusty-kaspa. Setiap pengiriman dikonfirmasi dengan sidik jari atau PIN.</p>
          <p className="lp-note" data-reveal>Aset kripto mengandung risiko. Simpan frasa pemulihan Anda secara offline.</p>
        </div>
      </section>

      <section id="keamanan" className="lp-section">
        <div className="lp-wrap">
          <p className="lp-eyebrow" data-reveal>Keamanan</p>
          <h2 className="lp-h2" data-reveal>Privasi bukan fitur tambahan.<br /><span className="lp-dim">Ia fondasinya.</span></h2>
          <div className="lp-sec">
            {[[I.lock, 'PIN aplikasi 6 digit', 'Dengan jeda bertahap saat salah memasukkan.'],
              [I.finger, 'Autentikasi biometrik', 'Sidik jari atau wajah untuk membuka aplikasi dan menyetujui transaksi.'],
              [I.key, 'Enkripsi Android Keystore', 'Frasa pemulihan tidak pernah dikirim ke server.'],
              [I.shield, 'Akses khusus pemilik', 'Aturan basis data yang diuji memastikan data hanya bisa dibaca pemilik akun.'],
              [I.doc, 'Sesi web yang aman', 'Koneksi HTTPS, kebijakan keamanan ketat, dan keluar otomatis saat tidak aktif.']].map(([ic, t, d]) => (
              <div className="lp-sec-item" data-reveal key={t as string}>
                <div className="lp-tile-ic"><Line d={ic as React.ReactNode} /></div>
                <div><h3>{t as string}</h3><p>{d as string}</p></div>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-final">
        <div className="lp-wrap lp-center">
          <img src="/logo.png" alt="" width={84} height={84} className="lp-final-logo" data-reveal />
          <h2 className="lp-h2" data-reveal>Kendali penuh atas keuangan Anda.</h2>
          <div className="lp-ctas center" data-reveal>
            <a className="lp-btn" href="/app">Masuk ke dasbor</a>
            <a className="lp-link" href="/app">Buat akun <span>›</span></a>
          </div>
        </div>
      </section>

      <footer className="lp-foot">
        <div className="lp-wrap lp-foot-in">
          <span>© {new Date().getFullYear()} DRACK Wallet</span>
          <span className="lp-foot-links"><a href="/app">Masuk</a><a href="#keamanan">Keamanan</a><a href="https://drack.site">drack.site</a></span>
        </div>
      </footer>
    </div>
  )
}
