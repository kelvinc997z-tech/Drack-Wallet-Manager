import type { ReactNode } from 'react'
import { motion, useReducedMotion } from 'framer-motion'
import { ArrowDownRight, ArrowUpRight, type LucideIcon } from 'lucide-react'

export interface StatsCardProps {
  title: string
  value: ReactNode
  /** Perubahan (%) dibanding periode sebelumnya. null/undefined = tidak ada pembanding (baris disembunyikan). */
  change?: number | null
  /** Keterangan setelah persentase, mis. "dari Oktober". */
  changeLabel?: string
  /** true bila kenaikan justru buruk (pengeluaran): warna dibalik, arah panah tetap mengikuti tanda. */
  invert?: boolean
  icon: LucideIcon
  /** Latar ubin ikon (CSS gradient). */
  gradient: string
  valueClass?: string
  testId?: string
  /** Keterangan tambahan di bawah nilai (teks, tautan, progres). */
  children?: ReactNode
}

/** Kartu statistik bento: judul, nilai, perubahan (%), dan ubin ikon bergradien di kanan. */
export function StatsCard({ title, value, change, changeLabel, invert, icon: Icon, gradient, valueClass, testId, children }: StatsCardProps) {
  const reduce = useReducedMotion()
  const up = (change ?? 0) >= 0
  const good = invert ? !up : up
  const Arrow = up ? ArrowUpRight : ArrowDownRight
  return (
    <motion.div whileHover={reduce ? undefined : { y: -2 }} transition={{ type: 'spring', stiffness: 380, damping: 26 }} className="glass-card stats-card">
      <div className="stats-card-row">
        <div className="stats-card-text">
          <p className="stats-card-title">{title}</p>
          <h2 className={'stats-card-value' + (valueClass ? ' ' + valueClass : '')} data-testid={testId}>{value}</h2>
          {change != null && (
            <p className={'stats-card-change ' + (good ? 'up' : 'down')}>
              <ArrowIcon Arrow={Arrow} /> {up ? '+' : '−'}{Math.abs(change)}%{changeLabel && <span> {changeLabel}</span>}
            </p>
          )}
        </div>
        <div className="stats-card-icon" style={{ background: gradient }} aria-hidden="true"><Icon size={22} /></div>
      </div>
      {children && <div className="stats-card-foot">{children}</div>}
    </motion.div>
  )
}

const ArrowIcon = ({ Arrow }: { Arrow: LucideIcon }) => <Arrow size={16} aria-hidden="true" />
