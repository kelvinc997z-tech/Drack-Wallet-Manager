import type { CSSProperties } from 'react'
import { EMOJI_ICON, PATHS } from './iconPaths'

export type UiIcon =
  | 'home' | 'list' | 'pie' | 'wallet' | 'heart' | 'search' | 'settings' | 'logout' | 'add' | 'edit' | 'trash'
  | 'calendar' | 'bell' | 'savings' | 'bank' | 'card' | 'phone' | 'cash' | 'fastfood' | 'car' | 'bag' | 'bolt'
  | 'games' | 'med' | 'trend' | 'trenddown' | 'ne' | 'sw' | 'swap' | 'chart' | 'close' | 'more' | 'filter'
  | 'download' | 'sun' | 'moon' | 'menu' | 'alarm' | 'google' | 'mail' | 'lock' | 'visibility' | 'cloud'
  | 'category' | 'chevron'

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
    <svg width={size} height={size} viewBox="0 0 108 108" style={{ borderRadius: '28%', flex: 'none' }} aria-label="DRACK Wallet">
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

export function GoogleG({ size = 18 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden="true">
      <path fill="#FFC107" d="M43.6 20.5H42V20H24v8h11.3C33.7 32.7 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3.1 0 5.9 1.2 8 3.1l5.7-5.7C34.1 6.1 29.3 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.1-2.4-.4-3.5z" />
      <path fill="#FF3D00" d="M6.3 14.7l6.6 4.8C14.7 15.1 19 12 24 12c3.1 0 5.9 1.2 8 3.1l5.7-5.7C34.1 6.1 29.3 4 24 4 16.3 4 9.7 8.3 6.3 14.7z" />
      <path fill="#4CAF50" d="M24 44c5.2 0 9.9-2 13.4-5.2l-6.2-5.2C29.2 35.1 26.7 36 24 36c-5.2 0-9.6-3.3-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z" />
      <path fill="#1976D2" d="M43.6 20.5H42V20H24v8h11.3c-.8 2.2-2.2 4.2-4.1 5.6l6.2 5.2C37 39.2 44 34 44 24c0-1.3-.1-2.4-.4-3.5z" />
    </svg>
  )
}
