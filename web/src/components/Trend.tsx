import { useEffect, useRef, useState } from 'react'
import type { Tx } from '../types'
import { dailyExpense } from '../ledger'
import { MONTHS_SHORT, rp, rpShort } from '../format'
import { Icon } from '../icons'
import { CardHead } from './ui'
import { tr } from '../i18n'

export function Trend({ txs, dark }: { txs: Tx[]; dark: boolean }) {
  const [range, setRange] = useState(30)
  const [hover, setHover] = useState<number | null>(null)
  const [reveal, setReveal] = useState(0)
  const ref = useRef<HTMLCanvasElement>(null)
  const [w, setW] = useState(600)
  const [h, setH] = useState(240)
  const days = dailyExpense(txs, range).map((d) => ({ ...d, l: `${new Date(d.date).getDate()} ${MONTHS_SHORT[new Date(d.date).getMonth()]}` }))
  const total = days.reduce((s, d) => s + d.amount, 0)
  const peak = Math.max(0, ...days.map((d) => d.amount))

  useEffect(() => {
    const el = ref.current
    if (!el) return
    const ro = new ResizeObserver(() => { setW(el.clientWidth); setH(el.clientHeight) })
    ro.observe(el)
    return () => ro.disconnect()
  }, [])
  useEffect(() => {
    let raf = 0
    const st = performance.now()
    const f = (now: number) => { const p = Math.min(1, (now - st) / 900); setReveal(1 - Math.pow(1 - p, 3)); if (p < 1) raf = requestAnimationFrame(f) }
    raf = requestAnimationFrame(f)
    return () => cancelAnimationFrame(raf)
  }, [range])

  useEffect(() => {
    const tc = ref.current
    if (!tc) return
    const css = (v: string) => getComputedStyle(document.body).getPropertyValue(v).trim()
    const dpr = window.devicePixelRatio || 1, W = tc.clientWidth || w, H = Math.max(200, tc.clientHeight || h)
    tc.width = W * dpr; tc.height = H * dpr
    const c = tc.getContext('2d')!
    c.scale(dpr, dpr)
    const n = days.length, axis = 56, top = 28, pw = W - axis, ph = H - top - 24
    const mx = Math.max(peak, 100000) * 1.12, y = (v: number) => top + ph - (v / mx) * ph, step = pw / (n - 1)
    const sky = css('--sky') || '#8AB4F8', dim = css('--dim') || '#9AA3B2', amber = css('--amber') || '#FFD166', mint = css('--mint') || '#5BE6A8', coral = css('--coral') || '#FF9B9B', hair = dark ? '255,255,255' : '15,23,42'
    c.font = '11px Inter, system-ui'; c.textBaseline = 'middle'
    ;[0, 0.5, 1].forEach((f) => {
      const v = (mx / 1.12) * f, yy = y(v)
      c.strokeStyle = `rgba(${hair},${f ? 0.07 : 0.14})`; c.setLineDash(f ? [4, 6] : []); c.beginPath(); c.moveTo(0, yy); c.lineTo(pw, yy); c.stroke(); c.setLineDash([])
      c.fillStyle = dim; c.fillText(rpShort(Math.round(v)), pw + 10, yy)
    })
    const pts = days.map((d, i) => [i * step, y(d.amount)] as [number, number]), base = top + ph
    const path = new Path2D(); path.moveTo(...pts[0])
    for (let i = 0; i < n - 1; i++) {
      const p0 = pts[Math.max(i - 1, 0)], p1 = pts[i], p2 = pts[i + 1], p3 = pts[Math.min(i + 2, n - 1)]
      path.bezierCurveTo(p1[0] + (p2[0] - p0[0]) / 6, Math.min(base, p1[1] + (p2[1] - p0[1]) / 6), p2[0] - (p3[0] - p1[0]) / 6, Math.min(base, p2[1] - (p3[1] - p1[1]) / 6), p2[0], p2[1])
    }
    const area = new Path2D(path); area.lineTo(pts[n - 1][0], base); area.lineTo(0, base); area.closePath()
    c.save(); c.beginPath(); c.rect(0, 0, pw * reveal + 2, H); c.clip()
    const g = c.createLinearGradient(0, top, 0, base); g.addColorStop(0, sky + '55'); g.addColorStop(1, 'transparent'); c.fillStyle = g; c.fill(area)
    c.strokeStyle = sky + '30'; c.lineWidth = 10; c.lineJoin = 'round'; c.lineCap = 'round'; c.stroke(path)
    const lg = c.createLinearGradient(0, 0, pw, 0); lg.addColorStop(0, sky); lg.addColorStop(1, '#A78BFA'); c.strokeStyle = lg; c.lineWidth = 2.6; c.stroke(path); c.restore()
    const avg = total / n, ay = y(avg)
    c.strokeStyle = amber + '99'; c.setLineDash([8, 6]); c.beginPath(); c.moveTo(0, ay); c.lineTo(pw * reveal, ay); c.stroke(); c.setLineDash([])
    c.fillStyle = amber; c.font = '600 11px Inter, system-ui'; if (reveal > 0.95 && avg > 0) c.fillText('rata-rata', 6, ay - 10)
    c.fillStyle = dim; c.font = '11px Inter, system-ui'; c.textBaseline = 'alphabetic'; c.fillText(days[0].l, 0, H - 4)
    c.textAlign = 'center'; c.fillText(days[Math.floor(n / 2)].l, pw / 2, H - 4); c.textAlign = 'right'; c.fillStyle = sky; c.fillText(tr('Hari ini'), pw, H - 4); c.textAlign = 'left'; c.textBaseline = 'middle'
    if (hover !== null && pts[hover]) {
      const p = pts[hover], d = days[hover]
      c.strokeStyle = sky + '99'; c.setLineDash([4, 4]); c.beginPath(); c.moveTo(p[0], top); c.lineTo(p[0], base); c.stroke(); c.setLineDash([])
      c.fillStyle = css('--side'); c.beginPath(); c.arc(p[0], p[1], 6, 0, 7); c.fill(); c.fillStyle = d.amount ? coral : mint; c.beginPath(); c.arc(p[0], p[1], 4, 0, 7); c.fill()
      const t1 = d.l, t2 = rp(d.amount); c.font = '11px Inter'; const w1 = c.measureText(t1).width; c.font = 'bold 13px Inter'; const w2 = c.measureText(t2).width
      const bw = Math.max(w1, w2) + 20, bh = 42, bx = Math.max(0, Math.min(W - bw, p[0] - bw / 2)), by = Math.max(0, p[1] - bh - 14)
      c.fillStyle = css('--side'); c.strokeStyle = sky + '66'; c.beginPath(); c.roundRect(bx, by, bw, bh, 10); c.fill(); c.stroke()
      c.fillStyle = dim; c.font = '11px Inter'; c.fillText(t1, bx + 10, by + 13); c.fillStyle = d.amount ? coral : mint; c.font = 'bold 13px Inter'; c.fillText(t2, bx + 10, by + 29)
    }
  })

  return (
    <div className="card c8 flexcol">
      <CardHead icon={<Icon name="trend" />} title={tr('Tren Pengeluaran')} sub={tr('{n} hari terakhir', { n: range })}>
        <div className="chips" role="group" aria-label={tr('Rentang hari')}>
          {[7, 14, 30].map((r) => <button key={r} type="button" aria-pressed={r === range} aria-label={tr('{n} hari', { n: r })} className={r === range ? 'on' : ''} onClick={() => setRange(r)}>{r}H</button>)}
        </div>
      </CardHead>
      <div className="trend-kpi">
        <div><div className="muted">{tr('Total')}</div><b>{rp(total)}</b></div>
        <div><div className="muted">{tr('Rata-rata/hari')}</div><b className="c-sky">{rpShort(Math.round(total / range))}</b></div>
        <div><div className="muted">{tr('Puncak')}</div><b className="c-amber">{rpShort(peak)}</b></div>
      </div>
      <div className="trend-plot"><canvas ref={ref} aria-label={tr('Grafik tren pengeluaran {n} hari terakhir', { n: range })} role="img"
        onMouseMove={(e) => { const b = e.currentTarget.getBoundingClientRect(); const i = Math.round(((e.clientX - b.left) / (b.width - 56)) * (range - 1)); setHover(Math.max(0, Math.min(range - 1, i))) }}
        onMouseLeave={() => setHover(null)} /></div>
    </div>
  )
}
