import { MASCOTS } from '../data/themes'

/** Maskot tema karakter (SVG dari tools/gen_themes.py, sama dengan drawable Android). */
export function Mascot({ id, size = 96, className }: { id: string; size?: number; className?: string }) {
  const shapes = MASCOTS[id]
  if (!shapes) return null
  return (
    <svg className={className} width={size} height={size} viewBox="0 0 120 120" aria-hidden="true">
      {shapes.map((s, i) => s.fill
        ? <path key={i} d={s.d} fill={s.fill} fillOpacity={s.alpha} />
        : <path key={i} d={s.d} fill="none" stroke={s.stroke} strokeWidth={s.w} strokeLinecap="round" strokeLinejoin="round" />)}
    </svg>
  )
}
