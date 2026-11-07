import { animate, createScope, onScroll, splitText, stagger } from 'animejs'

/**
 * Animasi landing page dengan Anime.js: judul hero muncul per baris, ponsel 3D yang tegak mengikuti scroll,
 * kartu melayang (parallax), teks pernyataan yang menyala per kata, dan konten yang muncul berurutan.
 * Mengembalikan fungsi pembersih (dipanggil saat komponen dilepas). Menghormati "kurangi gerakan".
 */
export function initLandingMotion(root: HTMLElement): () => void {
  const reveals = Array.from(root.querySelectorAll<HTMLElement>('[data-reveal]'))
  root.classList.add('lp-motion')
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    root.classList.remove('lp-motion')
    reveals.forEach((e) => e.classList.add('in'))
    return () => {}
  }

  const scope = createScope({ root }).add(() => {
    const $ = <T extends Element = HTMLElement>(s: string) => root.querySelector<T>(s)
    const $$ = (s: string) => Array.from(root.querySelectorAll<HTMLElement>(s))
    const handled = new Set<HTMLElement>()
    const show = (els: HTMLElement[]) => els.forEach((e) => handled.add(e))

    // 1) Hero: baris judul naik dari balik masker, lalu teks & tombol
    const hero = $('.lp-hero')!
    const heroItems = $$('.lp-hero [data-reveal]').filter((e) => !e.classList.contains('lp-hero-visual'))
    show(heroItems)
    animate('.lp-hero h1 .lp-line > span', { y: ['110%', '0%'], duration: 1100, delay: stagger(140, { start: 150 }), ease: 'outExpo' })
    animate('.lp-hero h1', { opacity: [0, 1], duration: 300, ease: 'linear' })
    animate(heroItems.filter((e) => e.tagName !== 'H1'), { opacity: [0, 1], y: [24, 0], duration: 1000, delay: stagger(90, { start: 450 }), ease: 'outQuart' })

    // 2) Ponsel 3D: miring ke belakang lalu tegak & mendekat seiring scroll
    const visual = $('.lp-hero-visual')!
    show([visual])
    animate(visual, { opacity: [0, 1], duration: 1200, delay: 500, ease: 'outQuad' })
    animate('.lp-phone', {
      rotateX: [26, 0], rotateZ: [-4, 0], scale: [0.86, 1.04], y: [40, -30], ease: 'linear',
      autoplay: onScroll({ target: visual, enter: 'bottom top', leave: 'center center', sync: 0.35 }),
    })
    // Kartu melayang bergerak lebih cepat dari ponsel (parallax)
    animate('.lp-float.a', { y: [90, -140], rotate: [-6, 3], ease: 'linear', autoplay: onScroll({ target: hero, enter: 'top top', leave: 'bottom top', sync: 0.4 }) })
    animate('.lp-float.b', { y: [140, -80], rotate: [5, -3], ease: 'linear', autoplay: onScroll({ target: hero, enter: 'top top', leave: 'bottom top', sync: 0.4 }) })
    show($$('.lp-float'))
    animate('.lp-float', { opacity: [0, 1], scale: [0.8, 1], duration: 900, delay: stagger(150, { start: 1100 }), ease: 'outBack(1.4)' })

    // 3) Pernyataan: kata demi kata menyala saat di-scroll
    const statement = $('.lp-statement h2')
    if (statement) {
      show([statement])
      statement.style.opacity = '1'
      const { words } = splitText(statement, { words: true })
      animate(words, {
        opacity: [0.12, 1], duration: 400, delay: stagger(80), ease: 'linear',
        autoplay: onScroll({ target: statement, enter: 'bottom-=10% top', leave: 'center+=10% bottom', sync: 0.25 }),
      })
    }

    // 4) Grup yang muncul berurutan
    const group = (container: string, items: string, from: Record<string, unknown>, step = 80) => {
      const box = $(container)
      const els = $$(items)
      if (!box || !els.length) return
      show(els)
      animate(els, { opacity: [0, 1], ...from, duration: 900, delay: stagger(step), ease: 'outQuart', autoplay: onScroll({ target: box, enter: 'bottom-=80 top', repeat: false }) })
    }
    group('.lp-bento', '.lp-bento .lp-tile', { y: [60, 0], scale: [0.96, 1] }, 90)
    group('.lp-nets', '.lp-nets figure', { y: [30, 0], scale: [0.6, 1] }, 60)
    group('.lp-sec', '.lp-sec .lp-sec-item', { x: [-30, 0] }, 80)

    const logo = $('.lp-final-logo')
    if (logo) {
      show([logo])
      animate(logo, { opacity: [0, 1], rotateY: [-120, 0], scale: [0.7, 1], duration: 1400, ease: 'outElastic(1, .7)', autoplay: onScroll({ target: logo, enter: 'bottom-=40 top', repeat: false }) })
    }

    // 5) Sisanya: naik perlahan saat terlihat
    reveals.filter((e) => !handled.has(e)).forEach((el) => {
      animate(el, { opacity: [0, 1], y: [36, 0], duration: 1000, ease: 'outQuart', autoplay: onScroll({ target: el, enter: 'bottom-=60 top', repeat: false }) })
    })
  })

  return () => { scope.revert(); root.classList.remove('lp-motion') }
}
