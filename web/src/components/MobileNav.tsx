import { useEffect, useState } from 'react'
import { AnimatePresence, motion, useReducedMotion } from 'framer-motion'
import { Icon, type UiIcon } from '../icons'
import type { View } from '../ctx'
import { tr } from '../i18n'

interface Item { v: View; icon: UiIcon; label: string; short: string; hint?: string }

/** Tab bawah (HP): tiga tab utama + tombol Menu. Menu membagikan kartu satu per satu (efek "card deal"). */
export function MobileNav({ view, setView, main, more }: { view: View; setView: (v: View) => void; main: Item[]; more: Item[] }) {
  const [open, setOpen] = useState(false)
  const reduce = useReducedMotion()
  const inMore = more.some((n) => n.v === view)

  useEffect(() => { setOpen(false) }, [view])
  useEffect(() => {
    if (!open) return
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') setOpen(false) }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  const go = (v: View) => { setOpen(false); setView(v) }
  const n = more.length

  return (
    <>
      <AnimatePresence>
        {open && (
          <motion.div key="bg" className="mdeal-bg" onClick={() => setOpen(false)} aria-hidden="true"
            initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: 0.18 }} />
        )}
        {open && (
          <div key="deck" className="mdeal" id="mnav-menu" role="menu" aria-label={tr('Menu lainnya')}>
            {more.map((m, i) => {
              const col = i % 2
              // Kartu berangkat dari tumpukan di atas tombol Menu (kanan bawah), miring, lalu mendarat lurus di tempatnya
              const from = reduce ? { opacity: 0 } : { opacity: 0, x: col === 0 ? 150 : 24, y: 140 + Math.floor(i / 2) * -40, rotate: 16 - i * 7, scale: 0.55 }
              const to = reduce ? { opacity: 1 } : { opacity: 1, x: 0, y: 0, rotate: 0, scale: 1 }
              return (
                <motion.button key={m.v} type="button" role="menuitem" className={'mdeal-card' + (view === m.v ? ' on' : '')} onClick={() => go(m.v)}
                  initial={from} animate={{ ...to, transition: reduce ? { duration: 0.12 } : { type: 'spring', stiffness: 380, damping: 28, delay: i * 0.07 } }}
                  exit={{ ...from, transition: { duration: 0.16, delay: reduce ? 0 : (n - 1 - i) * 0.04 } }}
                  whileTap={reduce ? undefined : { scale: 0.96 }}>
                  <span className="mdeal-ic"><Icon name={m.icon} size={22} /></span>
                  <b>{tr(m.label)}</b>
                  {m.hint && <small>{tr(m.hint)}</small>}
                </motion.button>
              )
            })}
          </div>
        )}
      </AnimatePresence>
      <nav className="mnav" aria-label={tr('Navigasi utama')}>
        {main.map((m) => (
          <button key={m.v} className={view === m.v && !open ? 'on' : ''} onClick={() => go(m.v)} aria-current={view === m.v ? 'page' : undefined}><Icon name={m.icon} />{tr(m.short)}</button>
        ))}
        <button id="mnav-more" className={open || inMore ? 'on' : ''} onClick={() => setOpen((o) => !o)} aria-haspopup="menu" aria-expanded={open} aria-controls="mnav-menu">
          <Icon name={open ? 'close' : 'menu'} />{open ? tr('Tutup') : tr('Menu')}
        </button>
      </nav>
    </>
  )
}
