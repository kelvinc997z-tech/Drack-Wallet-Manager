import type { CSSProperties } from 'react'
import { EMOJI_ICON, PATHS } from './iconPaths'
import { tr } from './i18n'

export type UiIcon =
  | 'home' | 'list' | 'pie' | 'wallet' | 'heart' | 'search' | 'settings' | 'logout' | 'add' | 'edit' | 'trash'
  | 'calendar' | 'bell' | 'savings' | 'bank' | 'card' | 'phone' | 'cash' | 'fastfood' | 'car' | 'bag' | 'bolt'
  | 'games' | 'med' | 'trend' | 'trenddown' | 'ne' | 'sw' | 'swap' | 'chart' | 'close' | 'more' | 'filter'
  | 'download' | 'sun' | 'moon' | 'menu' | 'alarm' | 'google' | 'mail' | 'lock' | 'visibility' | 'cloud'
  | 'category' | 'chevron' | 'bitcoin'

interface IconProps { name: UiIcon; color?: string; size?: number; style?: CSSProperties; className?: string }

/** Ikon antarmuka (Material Rounded, sama dengan aplikasi). */
export function Icon({ name, color = 'currentColor', size = 20, style, className }: IconProps) {
  return (
    <svg className={'i ' + (className ?? '')} width={size} height={size} viewBox="0 0 24 24" style={style} aria-hidden="true">
      <path fill={color} d={PATHS['ui_' + name] ?? ''} />
    </svg>
  )
}

const normalize = (e: string) => e.replace(/️/g, '').replace(/‍/g, '').trim()

/**
 * Ikon untuk emoji kategori/rekening — pemetaan sama dengan appIconFor() di Android.
 * Emoji tanpa padanan ditampilkan apa adanya (tidak ada ikon yang hilang).
 */
export function EmojiIcon({ emoji, color = 'currentColor', size = 20 }: { emoji: string; color?: string; size?: number }) {
  const key = EMOJI_ICON[normalize(emoji)]
  const d = key ? PATHS[key] : undefined
  if (!d) return <span style={{ fontSize: size * 0.9, lineHeight: 1, width: size, textAlign: 'center' }} aria-hidden="true">{emoji || '•'}</span>
  return (
    <svg className="i" width={size} height={size} viewBox="0 0 24 24" aria-hidden="true">
      <path fill={color} d={d} />
    </svg>
  )
}

export function Logo({ size = 36 }: { size?: number }) {
  const id = `l${size}`
  return (
    <svg width={size} height={size} viewBox="0 0 108 108" style={{ borderRadius: '28%', flex: 'none' }} aria-label={tr('DRACK Wallet')}>
      <defs>
        <linearGradient id={`${id}b`} x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#1A2030" /><stop offset="1" stopColor="#0B0E14" /></linearGradient>
        <linearGradient id={`${id}f`} x1="34" y1="30" x2="81" y2="78" gradientUnits="userSpaceOnUse"><stop offset="0" stopColor="#6E8BFF" /><stop offset=".5" stopColor="#2E9BEA" /><stop offset="1" stopColor="#5BE6A8" /></linearGradient>
      </defs>
      <rect width="108" height="108" fill={`url(#${id}b)`} />
      <path fillRule="evenodd" fill={`url(#${id}f)`} d="M34,30 H54 C70.5,30 81,41.5 81,54 C81,66.5 70.5,78 54,78 H34 Z M57,41 C57,41 47,52 47,59 A10,10 0 0 0 67,59 C67,52 57,41 57,41 Z" />
      <path fill="#5BE6A8" d="M76,22.5 C76,22.5 72.5,26.6 72.5,29 A3.5,3.5 0 0 0 79.5,29 C79.5,26.6 76,22.5 76,22.5 Z" />
    </svg>
  )
}

/** Ikon transaksi (sama dengan aplikasi): ↓ pengeluaran, ↑ pemasukan, ⇄ transfer. */
export function TxIcon({ kind, size = 22, color = '#fff' }: { kind: 'out' | 'in' | 'swap'; size?: number; color?: string }) {
  const head = (pts: string) => <polygon points={pts} fill={color} stroke={color} strokeWidth={2.34} strokeLinejoin="round" />
  const ln = (x1: number, y1: number, x2: number, y2: number) => <line x1={x1} y1={y1} x2={x2} y2={y2} stroke={color} strokeWidth={2.6} strokeLinecap="round" />
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true">
      {kind === 'out' && <>{ln(12, 19.5, 12, 11)}{head('7,11.5 17,11.5 12,5.2')}</>}
      {kind === 'in' && <>{ln(12, 4.5, 12, 13)}{head('7,12.5 17,12.5 12,18.8')}</>}
      {kind === 'swap' && <>{ln(5, 10, 18.5, 10)}{head('13.2,5.6 18.8,10 13.2,10')}{ln(19, 14, 5.5, 14)}{head('10.8,18.4 5.2,14 10.8,14')}</>}
    </svg>
  )
}
