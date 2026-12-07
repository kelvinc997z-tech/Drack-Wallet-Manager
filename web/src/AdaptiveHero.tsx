import { useEffect, useRef, useState } from 'react'
import { pixelSky, WX_CLEAR, wxLabel, phase, type Weather } from './pixelSky'
import './fluid-hero.css'
import './liquid-glass.css'
import { tr } from './i18n'

const HEADING = 'Uang harian dan dompet kripto Anda, di satu tempat'
const SUB = 'Catat pemasukan dan pengeluaran di HP atau web, lalu tanya Klepon AI ke mana uang Anda pergi. Dompet kripto non-kustodian ada di aplikasi Android.'

function Words({ text, base, stagger, cls }: { text: string; base: number; stagger: number; cls: string }) {
  const words = text.split(' ')
  return <>{words.map((w, i) => <span key={i} className={'fs-word ' + cls} style={{ transitionDelay: `${base + i * stagger}ms` }}>{w}</span>).flatMap((el, i) => i < words.length - 1 ? [el, ' '] : [el])}</>
}

/* ?jam=18.2&cuaca=61 untuk pratinjau waktu/cuaca tertentu */
const q = new URLSearchParams(location.search)
const forcedHour = q.has('jam') ? Number(q.get('jam')) : null
const forcedCode = q.has('cuaca') ? Number(q.get('cuaca')) : null
const nowHour = () => forcedHour ?? (() => { const d = new Date(); return d.getHours() + d.getMinutes() / 60 })()

async function fetchWeather(lat: number, lon: number, place: string): Promise<Weather> {
  const u = `https://api.open-meteo.com/v1/forecast?latitude=${lat.toFixed(2)}&longitude=${lon.toFixed(2)}&current=temperature_2m,weather_code,cloud_cover`
  const r = await fetch(u); if (!r.ok) throw new Error('cuaca ' + r.status)
  const j = await r.json()
  return { code: j.current.weather_code ?? 0, cloud: j.current.cloud_cover ?? 0, temp: j.current.temperature_2m ?? null, place }
}

function useLocalWeather() {
  const [wx, setWx] = useState<Weather>(forcedCode != null ? { ...WX_CLEAR, code: forcedCode, cloud: forcedCode > 2 ? 90 : 10 } : WX_CLEAR)
  const [usingGps, setUsingGps] = useState(false)
  const [gpsMsg, setGpsMsg] = useState('')
  const load = (lat: number, lon: number, place: string) => fetchWeather(lat, lon, place).then((w) => { if (forcedCode == null) setWx(w) }).catch(() => {})
  const askGps = () => {
    if (!navigator.geolocation) { setGpsMsg(tr('Browser tidak mendukung lokasi')); return }
    setGpsMsg(tr('Mencari lokasi…'))
    navigator.geolocation.getCurrentPosition(
      (p) => { setUsingGps(true); setGpsMsg(''); load(p.coords.latitude, p.coords.longitude, tr('Lokasi Anda')) },
      (e) => setGpsMsg(e.code === 1 ? tr('Izin lokasi ditolak') : tr('Lokasi tidak ditemukan')),
      { maximumAge: 30 * 60_000, timeout: 10000 })
  }
  useEffect(() => {
    if (forcedCode != null) return
    load(-6.2, 106.8, 'Jakarta')
    // pakai lokasi hanya kalau izinnya sudah pernah diberikan (tanpa memunculkan permintaan izin saat halaman dibuka)
    navigator.permissions?.query({ name: 'geolocation' as PermissionName }).then((s) => { if (s.state === 'granted') askGps() }).catch(() => {})
    const id = setInterval(() => load(-6.2, 106.8, 'Jakarta'), 20 * 60_000)
    return () => clearInterval(id)
  }, [])
  return { wx, usingGps, askGps, gpsMsg }
}

/** Hero layar penuh: lanskap pixel yang mengikuti jam dan cuaca lokal, dengan panel Liquid Glass. */
export function AdaptiveHero({ dark, onToggleTheme }: { dark: boolean; onToggleTheme: (e?: { clientX: number; clientY: number }) => void }) {
  const canvas = useRef<HTMLCanvasElement>(null)
  const [shown, setShown] = useState(false)
  const { wx, usingGps, askGps, gpsMsg } = useLocalWeather()
  const wxRef = useRef(wx); wxRef.current = wx
  const [hour, setHour] = useState(nowHour())
  const night = phase(hour).night > 0.5

  useEffect(() => {
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    let ctl: ReturnType<typeof pixelSky> | null = null
    if (canvas.current) ctl = pixelSky(canvas.current, { hour: nowHour, weather: () => wxRef.current, reduce })
    const tick = setInterval(() => setHour(nowHour()), 60_000)
    // di bawah hero, kanvas tetap jadi latar kaca tapi digambar lebih jarang
    const onScroll = () => { const past = window.scrollY > window.innerHeight * 0.9; ctl?.setSlow(past); document.documentElement.classList.toggle('lg-past', past) }
    addEventListener('scroll', onScroll, { passive: true }); onScroll()
    const r = requestAnimationFrame(() => requestAnimationFrame(() => setShown(true)))
    return () => { cancelAnimationFrame(r); clearInterval(tick); removeEventListener('scroll', onScroll); ctl?.stop(); document.documentElement.classList.remove('lg-past') }
  }, [])

  const hh = Math.floor(hour), mm = Math.floor((hour - hh) * 60)
  const clock = `${String(hh).padStart(2, '0')}.${String(mm).padStart(2, '0')}`

  return (
    <section className={'fs ah' + (shown ? ' in' : '') + (night ? ' night' : ' day')} aria-label={tr('DRACK Wallet')}>
      <canvas ref={canvas} className="ah-sky" aria-hidden="true" />
      <div className="ah-shade" aria-hidden="true" />
      <div className="ah-veil" aria-hidden="true" />

      <header className="fs-nav fs-rv" style={{ transitionDelay: '150ms' }}>
        <a className="fs-brand" href="/"><img src="/logo.png" alt="" width={28} height={28} />{tr('DRACK Wallet')}</a>
        <nav className="fs-links lg" aria-label={tr('Navigasi')}>
          <a href="#dasbor">{tr('Dasbor')}</a><a href="#fitur">{tr('Fitur')}</a><a href="#galeri">{tr('Tampilan')}</a><a href="#defi">{tr('DeFi Wallet')}</a><a href="#klepon">{tr('Klepon AI')}</a><a href="#keamanan">{tr('Keamanan')}</a>
        </nav>
        <div className="fs-right">
          <button type="button" className="fs-theme lg" onClick={(e) => onToggleTheme(e)} aria-label={dark ? tr('Ganti ke mode terang') : tr('Ganti ke mode gelap')} title={dark ? tr('Mode terang') : tr('Mode gelap')}>
            {dark
              ? <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden="true"><circle cx="12" cy="12" r="4" /><path d="M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8" /></svg>
              : <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z" /></svg>}
          </button>
          <a className="fs-pill lg lg-solid" href="/app">{tr('Masuk')}</a>
        </div>
      </header>

      <div className="fs-center">
        <div className="ah-panel lg lg-strong fs-rv" style={{ transitionDelay: '320ms' }}>
          <h1 className="fs-h1"><Words text={tr(HEADING)} base={480} stagger={85} cls="h" /></h1>
          <p className="fs-sub"><Words text={tr(SUB)} base={1150} stagger={22} cls="s" /></p>
          <div className="fs-form-wrap fs-rv" style={{ transitionDelay: '1450ms' }}>
            <a className="fs-pill fs-dl lg lg-solid" href="https://dl.drack.site/drack-wallet.apk" rel="noopener">{tr('Unduh APK Android')}</a>
          </div>
        </div>
        <div className="ah-wx lg fs-rv" style={{ transitionDelay: '1650ms' }}>
          <span>{wx.place}</span><i aria-hidden="true" />
          <span>{clock}</span><i aria-hidden="true" />
          {wx.temp != null && <><span>{Math.round(wx.temp)}°C</span><i aria-hidden="true" /></>}
          <span>{tr(wxLabel(wx.code, wx.cloud))}</span>
          {!usingGps && forcedCode == null && (gpsMsg ? <em>{gpsMsg}</em> : <button type="button" onClick={askGps}>{tr('Pakai lokasi saya')}</button>)}
        </div>
      </div>

      <a className="fs-foot fs-rv" style={{ transitionDelay: '1800ms' }} href="#fitur">
        {tr('Lihat daftar fitur')}
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M6 9l6 6 6-6" /></svg>
      </a>
    </section>
  )
}
