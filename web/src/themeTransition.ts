import { flushSync } from 'react-dom'

type VT = { ready: Promise<void> }
type DocVT = Document & { startViewTransition?: (cb: () => void) => VT }

/**
 * Ganti tema dengan lingkaran yang melebar dari titik klik (View Transitions API).
 * Tanpa dukungan browser atau dengan "kurangi gerakan": langsung berganti seperti biasa.
 */
export function switchTheme(apply: () => void, e?: { clientX: number; clientY: number }) {
  const doc = document as DocVT
  // Pengaturan → Animasi "Mati" juga mematikan transisi tema
  if (!doc.startViewTransition || matchMedia('(prefers-reduced-motion: reduce)').matches || document.body.classList.contains('anim-off')) return apply()
  const x = e?.clientX || innerWidth - 40, y = e?.clientY || 40
  const r = Math.hypot(Math.max(x, innerWidth - x), Math.max(y, innerHeight - y))
  const vt = doc.startViewTransition(() => flushSync(apply))
  vt.ready.then(() => {
    document.documentElement.animate(
      { clipPath: [`circle(0px at ${x}px ${y}px)`, `circle(${r}px at ${x}px ${y}px)`] },
      { duration: 520, easing: 'cubic-bezier(.2,.8,.2,1)', pseudoElement: '::view-transition-new(root)' },
    )
  }).catch(() => {})
}
