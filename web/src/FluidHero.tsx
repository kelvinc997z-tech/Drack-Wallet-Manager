import { useEffect, useRef, useState, type FormEvent } from 'react'
import { fluidSimulation } from './fluid'
import './fluid-hero.css'
import { tr } from './i18n'

const HEADING = 'Uang harian dan dompet kripto Anda, di satu tempat'
const SUB = 'Catat pemasukan dan pengeluaran di HP atau web, lalu tanya Klepon AI ke mana uang Anda pergi. Dompet kripto non-kustodian ada di aplikasi Android.'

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
    <section className={'fs' + (shown ? ' in' : '') + (webgl ? '' : ' no-gl') + (dark ? '' : ' light')} aria-label={tr('DRACK Wallet')}>
      <canvas ref={canvas} className="fs-canvas" aria-hidden="true" />
      <div className="fs-scrim" aria-hidden="true" />

      <header className="fs-nav fs-rv" style={{ transitionDelay: '150ms' }}>
        <a className="fs-brand" href="/"><img src="/logo.png" alt="" width={28} height={28} />{tr('DRACK Wallet')}</a>
        <nav className="fs-links" aria-label={tr('Navigasi')}>
          <a href="#dasbor">{tr('Dasbor')}</a><a href="#fitur">{tr('Fitur')}</a><a href="#galeri">{tr('Tampilan')}</a><a href="#defi">{tr('DeFi Wallet')}</a><a href="#klepon">{tr('Klepon AI')}</a><a href="#keamanan">{tr('Keamanan')}</a>
        </nav>
        <div className="fs-right">
          <button type="button" className="fs-theme" onClick={onToggleTheme} aria-label={dark ? tr('Ganti ke mode terang') : tr('Ganti ke mode gelap')} title={dark ? tr('Mode terang') : tr('Mode gelap')}>
            {dark
              ? <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" aria-hidden="true"><circle cx="12" cy="12" r="4" /><path d="M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8" /></svg>
              : <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z" /></svg>}
          </button>
          <a className="fs-pill" href="/app">{tr('Masuk')}</a>
        </div>
      </header>

      <div className="fs-center">
        <h1 className="fs-h1"><Words text={tr(HEADING)} base={480} stagger={85} cls="h" /></h1>
        <p className="fs-sub"><Words text={tr(SUB)} base={1150} stagger={22} cls="s" /></p>
        <div className="fs-form-wrap fs-rv" style={{ transitionDelay: '1450ms' }}>
          <form className="fs-form" onSubmit={submit}>
            <div className="fs-bar">
              <input type="email" placeholder={tr('Masukkan email Anda')} aria-label={tr('Email')} value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
              <button className="fs-pill" type="submit">{tr('Buat akun gratis')}</button>
            </div>
          </form>
        </div>
        <p className="fs-facts fs-rv" style={{ transitionDelay: '1550ms' }}>{tr('Satu akun untuk Android dan web · Dompet kripto di 8 jaringan')}</p>
      </div>

      <a className="fs-foot fs-rv" style={{ transitionDelay: '1650ms' }} href="#fitur">
        {tr('Lihat daftar fitur')}
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M6 9l6 6 6-6" /></svg>
      </a>
    </section>
  )
}
