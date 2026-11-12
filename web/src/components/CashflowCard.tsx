import { motion, useReducedMotion } from 'framer-motion'
import { ArrowDownRight, ArrowUpRight } from 'lucide-react'
import { TxIcon } from '../icons'
import { tr } from '../i18n'

interface Side { value: string; change?: number | null }

function Half({ kind, title, side, changeLabel }: { kind: 'in' | 'out'; title: string; side: Side; changeLabel?: string }) {
  const up = (side.change ?? 0) >= 0
  const good = kind === 'out' ? !up : up // kenaikan pengeluaran = buruk
  const Arrow = up ? ArrowUpRight : ArrowDownRight
  return (
    <div className="cashflow-half">
      <p className="stats-card-title"><span className={'cashflow-ic ' + kind} aria-hidden="true"><TxIcon kind={kind} size={14} color="currentColor" /></span>{title}</p>
      <h2 className={'stats-card-value ' + (kind === 'in' ? 'pos' : 'neg')} data-testid={kind === 'in' ? 'stat-income' : 'stat-expense'}>{side.value}</h2>
      {side.change != null && (
        <p className={'stats-card-change ' + (good ? 'up' : 'down')}><Arrow size={16} aria-hidden="true" /> {up ? '+' : '−'}{Math.abs(side.change)}%{changeLabel && <span> {changeLabel}</span>}</p>
      )}
    </div>
  )
}

/** Pemasukan dan pengeluaran bulan ini dalam satu kartu, dengan batang perbandingan di bawahnya. */
export function CashflowCard({ income, expense, ratio, changeLabel, note }: { income: Side; expense: Side; /** pengeluaran ÷ pemasukan (0..1+), null bila belum ada pemasukan */ ratio: number | null; changeLabel?: string; note?: string }) {
  const reduce = useReducedMotion()
  const pct = ratio == null ? 0 : Math.min(100, Math.round(ratio * 100))
  return (
    <motion.div whileHover={reduce ? undefined : { y: -5 }} transition={{ type: 'spring', stiffness: 380, damping: 26 }} className="glass-card stats-card cashflow">
      <div className="cashflow-row">
        <Half kind="in" title={tr('Pemasukan')} side={income} changeLabel={changeLabel} />
        <i className="cashflow-sep" aria-hidden="true" />
        <Half kind="out" title={tr('Pengeluaran')} side={expense} changeLabel={changeLabel} />
      </div>
      {ratio != null && (
        <div className="stats-card-foot">
          <div className="bar" role="img" aria-label={tr('Pengeluaran {p}% dari pemasukan', { p: Math.round(ratio * 100) })}><i style={{ width: pct + '%', background: ratio > 1 ? 'var(--coral)' : ratio >= 0.85 ? 'linear-gradient(90deg,var(--amber),var(--coral))' : 'linear-gradient(90deg,var(--mint),var(--amber))' }} /></div>
          {note}
        </div>
      )}
    </motion.div>
  )
}
