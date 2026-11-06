import { useEffect, useState } from 'react'
import type { Slice } from '../ledger'
import { argbToHex, luminance, rp, rpShort } from '../format'

/**
 * Donut proporsi pengeluaran. Persentase ditulis DI DALAM irisan (seperti LiquidDonut di app):
 * label hanya untuk irisan ≥ 6% agar tidak berdesakan.
 */
export function Donut({ slices, size = 220, legend = true }: { slices: Slice[]; size?: number; legend?: boolean }) {
  const [sel, setSel] = useState<string | null>(null)
  const [reveal, setReveal] = useState(0)
  const total = slices.reduce((s, x) => s + x.amount, 0)
  const key = slices.map((s) => s.id + s.amount).join()
  useEffect(() => {
    setReveal(0)
    let raf = 0
    const st = performance.now()
    const f = (now: number) => {
      const p = Math.min(1, (now - st) / 900)
      setReveal(1 - Math.pow(1 - p, 3))
      if (p < 1) raf = requestAnimationFrame(f)
    }
    raf = requestAnimationFrame(f)
    return () => cancelAnimationFrame(raf)
  }, [key])
  if (!total) return null
  const c = size / 2
  const r = size * 0.36
  const width = size * 0.115
  const C = 2 * Math.PI * r
  const gap = slices.length > 1 ? 2.5 : 0
  let acc = 0
  const parts = slices.map((s) => {
    const f = s.amount / total
    const start = acc
    acc += f
    return { s, f, start, pct: Math.round(f * 100), hex: argbToHex(s.color) }
  })
  const selected = parts.find((p) => p.s.id === sel)
  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'center', position: 'relative' }}>
        <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} data-testid="donut" role="img" aria-label="Proporsi pengeluaran">
          {parts.map(({ s, f, start, hex }) => {
            const on = sel === s.id
            const dim = sel != null && !on
            const len = Math.max(0, f * C * reveal - gap)
            return (
              <circle key={s.id} cx={c} cy={c} r={r} fill="none" stroke={hex} strokeWidth={on ? width * 1.35 : width}
                strokeOpacity={dim ? 0.3 : 1} strokeDasharray={`${len} ${C - len}`} strokeDashoffset={-start * C * reveal}
                transform={`rotate(-90 ${c} ${c})`} onClick={() => setSel(on ? null : s.id)}
                style={{ cursor: 'pointer', transition: 'stroke-width .25s, stroke-opacity .25s', filter: on ? `drop-shadow(0 0 8px ${hex})` : undefined }} />
            )
          })}
          {reveal > 0.6 && parts.map(({ s, f, start, pct, hex }) => {
            if (f * 360 < 21.6) return null
            const mid = (start + f / 2) * 2 * Math.PI - Math.PI / 2
            const x = c + Math.cos(mid) * r
            const y = c + Math.sin(mid) * r
            const dim = sel != null && sel !== s.id
            return (
              <text key={'t' + s.id} x={x} y={y} textAnchor="middle" dominantBaseline="central" fontSize={Math.max(9, Math.min(12, width * 0.42))}
                fontWeight={800} fill={luminance(hex) > 0.45 ? '#0F172A' : '#FFFFFF'} opacity={(dim ? 0.35 : 1) * Math.min(1, (reveal - 0.6) / 0.4)}
                style={{ pointerEvents: 'none' }} data-testid="donut-pct">{pct}%</text>
            )
          })}
        </svg>
        <div style={{ position: 'absolute', inset: 0, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', pointerEvents: 'none' }}>
          {selected ? (
            <>
              <b style={{ fontSize: 24 }}>{selected.pct}%</b>
              <span style={{ fontSize: 12, fontWeight: 700, color: selected.hex }}>{selected.s.name}</span>
            </>
          ) : (
            <>
              <span style={{ fontSize: 11, color: 'var(--dim)' }}>Total</span>
              <b style={{ fontSize: 18 }}>{rpShort(total)}</b>
            </>
          )}
        </div>
      </div>
      {legend && (
        <div className="legend" style={{ marginTop: 10 }}>
          {parts.map(({ s, pct, hex }) => (
            <div key={s.id} onClick={() => setSel(sel === s.id ? null : s.id)} style={{ opacity: !sel || sel === s.id ? 1 : 0.45 }}>
              <i style={{ background: hex }} />
              <span style={{ flex: 1, minWidth: 0, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{s.name}</span>
              <b>{rp(s.amount)}</b>
              <span style={{ color: 'var(--dim)', width: 36, textAlign: 'right' }}>{pct}%</span>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
