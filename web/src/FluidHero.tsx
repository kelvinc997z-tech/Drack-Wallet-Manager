import { useEffect, useRef, useState, type FormEvent } from 'react'
import { fluidSimulation } from './fluid'
import './fluid-hero.css'

const HEADING = 'Uang harian dan aset kripto Anda, tercatat di satu tempat'
const SUB = 'Catat pemasukan dan pengeluaran, pantau anggaran, analisis dengan Klepon AI, dan kelola dompet kripto non-kustodian, di HP maupun web.'

/** Teks yang muncul kata demi kata (tiap kata punya jeda sendiri). */
function Words({ text, base, stagger, cls }: { text: string; base: number; stagger: number; cls: string }) {
  const words = text.split(' ')
  return (
    <>
      {words.map((w, i) => (
        <span key={i} className={'fs-word ' + cls} style={{ transitionDelay: `${base + i * stagger}ms` }}>
          {w}{i < words.length - 1 ? ' ' : ''}
        </span>
      ))}
    </>
  )
}

/** Hero layar penuh: simulasi fluida WebGL + judul per kata + formulir daftar kaca. */
export function FluidHero({ dark, onToggleTheme }: { dark: boolean; onToggleTheme: () => void }) {
  const canvas = useRef<HTMLCanvasElement>(null)
  const lightRef = useRef(!dark)
  lightRef.current = !dark
  const [shown, setShown] = useState(false)
  const [webgl, setWebgl] = useState(true)
  const [email, setEmail] = useState('')

  useEffect(() => {
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    let stop: (() => void) | null = null
    if (canvas.current && !reduce) {
      try { stop = fluidSimulation(canvas.current, { light: () => lightRef.current }) } catch (e) { console.warn('WebGL fluida tidak tersedia', e) }
    }
    if (!stop) setWebgl(false)
    const r = requestAnimationFrame(() => requestAnimationFrame(() => setShown(true)))
    return () => { cancelAnimationFrame(r); stop?.() }
  }, [])

  const submit = (e: FormEvent) => {
    e.preventDefault()
    const q = new URLSearchParams({ daftar: '1' })
    if (email.trim()) q.set('email', email.trim())
    location.href = '/app?' + q.toString()
  }

  return (
    <section className={'fs' + (shown ? ' in' : '') + (webgl ? '' : ' no-gl') + (dark ? '' : ' light')} aria-label="DRACK Wallet">
      <canvas ref={canvas} className="fs-canvas" aria-hidden="true" />
      <div className="fs-scrim" aria-hidden="true" />

      <header className="fs-nav fs-rv" style={{ transitionDelay: '150ms' }}>
        <a className="fs-brand" href="/"><img src="/logo.png" alt="" width={28} height={28} />DRACK Wallet</a>
        <nav className="fs-links" aria-label="Navigasi">
          <a href="#dasbor">Dasbor</a><a href="#fitur">Fitur</a><a href="#galeri">Tampilan</a><a href="#defi">DeFi Wallet</a><a href="#klepon">Klepon AI</a><a href="#keamanan">Keamanan</a>
        </nav>
        <div className="fs-right">
          <button type="button" className="fs-theme" onClick={onToggleTheme} aria-label={dark ? 'Ganti ke mode terang' : 'Ganti ke mode gelap'} title={dark ? 'Mode terang' : 'Mode gelap'}>
            {dark
              ? <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden="true"><circle cx="12" cy="12" r="4" /><path d="M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8" /></svg>
              : <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z" /></svg>}
          </button>
          <a className="fs-pill" href="/app">Masuk</a>
        </div>
      </header>

      <div className="fs-center">
        <h1 className="fs-h1"><Words text={HEADING} base={480} stagger={85} cls="h" /></h1>
        <p className="fs-sub"><Words text={SUB} base={1150} stagger={22} cls="s" /></p>
        <div className="fs-form-wrap fs-rv" style={{ transitionDelay: '1450ms' }}>
          <form className="fs-form" onSubmit={submit}>
            <div className="fs-bar">
              <input type="email" placeholder="Masukkan email Anda" aria-label="Email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
              <button className="fs-pill" type="submit">Buat akun gratis</button>
            </div>
          </form>
        </div>
        <p className="fs-facts fs-rv" style={{ transitionDelay: '1550ms' }}>Aplikasi Android dan dasbor web · 8 jaringan kripto · Asisten Klepon</p>
      </div>

      <a className="fs-foot fs-rv" style={{ transitionDelay: '1650ms' }} href="#fitur">
        Gulir untuk melihat semua fitur
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M6 9l6 6 6-6" /></svg>
      </a>
    </section>
  )
}
