import { animate, createScope, onScroll, splitText, stagger } from 'animejs'

/**
 * Animasi landing page (Anime.js). Hanya properti transform & opacity yang dianimasikan
 * sehingga dikerjakan GPU (komposit) dan tetap mulus 60 FPS. Menghormati "kurangi gerakan".
 */
export function initLandingMotion(root: HTMLElement): () => void {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return () => {}
  root.classList.add('mm-motion')

  const scope = createScope({ root }).add(() => {
    const $ = (s: string) => root.querySelector<HTMLElement>(s)
    const $$ = (s: string) => Array.from(root.querySelectorAll<HTMLElement>(s))
    const once = (target: HTMLElement, offset = 80) => onScroll({ target, enter: `bottom-=${offset} top`, repeat: false })

    // ---------- HERO ----------
    const title = $('.mm-hero h1')
    if (title) {
      title.style.opacity = '1'
      const { words } = splitText(title, { words: { wrap: 'clip' } })
      animate(words, { y: ['105%', '0%'], duration: 1000, delay: stagger(45, { start: 120 }), ease: 'outExpo' })
    }
    animate($$('.mm-hero [data-anim="up"]'), { opacity: [0, 1], y: [20, 0], duration: 900, delay: stagger(90, { start: 350 }), ease: 'outQuart' })
    animate('.mm-hero-art .mm-phone.front', { opacity: [0, 1], y: [80, 0], rotate: [-4, 0], duration: 1300, delay: 300, ease: 'outExpo' })
    animate('.mm-hero-art .mm-phone.back', { opacity: [0, 1], x: [60, 0], rotate: [16, 8], scale: [0.82, 0.88], duration: 1400, delay: 500, ease: 'outExpo' })
    animate('.mm-toast', { opacity: [0, 1], scale: [0.7, 1], duration: 900, delay: stagger(180, { start: 1100 }), ease: 'outBack(1.6)' })
    // Melayang terus-menerus (transform saja)
    animate('.mm-toast.a', { y: [-6, 6], duration: 2600, alternate: true, loop: true, ease: 'inOutSine', delay: 2000 })
    animate('.mm-toast.b', { y: [6, -6], duration: 3000, alternate: true, loop: true, ease: 'inOutSine', delay: 2200 })
    // Parallax saat scroll: ponsel & segitiga bergerak dengan kecepatan berbeda (ilusi kedalaman 3D)
    const hero = $('.mm-hero')!
    const heroScroll = () => onScroll({ target: hero, enter: 'top top', leave: 'bottom top', sync: 0.3 })
    animate('.mm-hero-art .mm-phone.front', { y: [0, -90], ease: 'linear', autoplay: heroScroll(), composition: 'blend' })
    animate('.mm-hero-art .mm-phone.back', { y: [0, -30], ease: 'linear', autoplay: heroScroll(), composition: 'blend' })
    animate('.mm-facets.fx-hero [data-facet="1"]', { y: [0, 60], rotate: [0, 4], ease: 'linear', autoplay: heroScroll() })
    animate('.mm-facets.fx-hero [data-facet="2"]', { y: [0, -40], ease: 'linear', autoplay: heroScroll() })
    animate('.mm-facets.fx-hero [data-facet="3"]', { y: [0, 90], x: [0, -30], ease: 'linear', autoplay: heroScroll() })

    // ---------- teks yang naik saat terlihat ----------
    $$('.mm-sec [data-anim="up"], .mm-cta [data-anim="up"]').forEach((el) => {
      animate(el, { opacity: [0, 1], y: [32, 0], duration: 1000, ease: 'outQuart', autoplay: once(el) })
    })
    $$('[data-anim="stagger"]').forEach((box) => {
      animate(Array.from(box.children) as HTMLElement[], { opacity: [0, 1], y: [24, 0], duration: 900, delay: stagger(110), ease: 'outQuart', autoplay: once(box) })
    })
    $$('[data-anim="grid"]').forEach((box) => {
      animate(Array.from(box.children) as HTMLElement[], { opacity: [0, 1], y: [40, 0], scale: [0.97, 1], duration: 900, delay: stagger(70, { grid: [box.classList.contains('mm-grid') ? 3 : 4, 3], from: 'first' }), ease: 'outQuart', autoplay: once(box, 60) })
    })
    const nets = $('[data-anim="nets"]')
    if (nets) animate(Array.from(nets.children) as HTMLElement[], { opacity: [0, 1], scale: [0.5, 1], y: [20, 0], duration: 800, delay: stagger(60), ease: 'outBack(1.8)', autoplay: once(nets) })

    // ---------- ponsel di tiap bagian: masuk + parallax ----------
    $$('.mm-split').forEach((sec) => {
      const phone = sec.querySelector<HTMLElement>('.mm-phone.solo')
      const tri = sec.querySelector<HTMLElement>('.mm-tri')
      const sync = () => onScroll({ target: sec, enter: 'bottom top', leave: 'top bottom', sync: 0.3 })
      if (phone) {
        const tilted = phone.classList.contains('tilt')
        animate(phone, { rotate: tilted ? [-14, -6] : [6, 0], y: [80, -50], ease: 'linear', autoplay: sync() })
      }
      if (tri) animate(tri, { rotate: [-8, 6], scale: [0.9, 1.05], y: [60, -40], ease: 'linear', autoplay: sync() })
    })
    animate('.mm-facets.fx-soft [data-facet="1"]', { y: [40, -40], ease: 'linear', autoplay: onScroll({ target: $('.mm-defi')!, enter: 'bottom top', leave: 'top bottom', sync: 0.3 }) })
    animate('.mm-facets.fx-soft [data-facet="2"]', { y: [-30, 50], ease: 'linear', autoplay: onScroll({ target: $('.mm-defi')!, enter: 'bottom top', leave: 'top bottom', sync: 0.3 }) })

    // ---------- obrolan AI: gelembung muncul bergantian ----------
    const chat = $('.mm-chat')
    if (chat) {
      const bubbles = $$('[data-bubble]')
      animate(bubbles, {
        opacity: [0, 1], y: [18, 0], scale: [0.92, 1], duration: 600, ease: 'outBack(1.4)',
        delay: stagger(650), autoplay: once(chat, 120),
      })
    }

    // ---------- angka statistik berhitung ----------
    $$('[data-count]').forEach((el) => {
      const to = Number(el.dataset.count)
      const o = { v: 0 }
      animate(o, { v: to, duration: 1400, delay: 900, ease: 'outExpo', modifier: Math.round, onUpdate: () => { el.textContent = String(o.v) } })
    })
  })

  return () => { scope.revert(); root.classList.remove('mm-motion') }
}
