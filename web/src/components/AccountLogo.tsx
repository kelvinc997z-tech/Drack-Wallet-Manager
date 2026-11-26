import { useState } from 'react'
import type { Brand } from '../data/brands'
import { accountEmoji, findBrand } from '../data/brands'
import { EmojiIcon } from '../icons'

/** Logo resmi lewat drack.site/api/logo (kunci merek, mis. "bk:bca" atau "s:AAPL"); gagal → [fallback]. */
const failed = new Set<string>()
export function RemoteLogo({ k, size, label, fallback }: { k: string; size: number; label?: string; fallback: React.ReactNode }) {
  const [bad, setBad] = useState(() => failed.has(k))
  if (bad) return <>{fallback}</>
  return <img className="rlogo" src={`/api/logo?k=${encodeURIComponent(k)}`} width={size} height={size} alt={label ?? ''} aria-hidden={label ? undefined : true} loading="lazy"
    style={{ width: size, height: size }} onError={() => { failed.add(k); setBad(true) }} />
}

/** Logo merek: logo resmi bila tersedia, selain itu lencana monogram (warna utama + singkatan). */
export function BrandBadge({ brand, size = 36, decorative }: { brand: Brand; size?: number; decorative?: boolean }) {
  return <RemoteLogo k={brand.key} size={size} label={decorative ? undefined : brand.name} fallback={<MonoBadge brand={brand} size={size} decorative={decorative} />} />
}

function MonoBadge({ brand, size = 36, decorative }: { brand: Brand; size?: number; decorative?: boolean }) {
  const k = brand.short.length <= 2 ? 0.38 : brand.short.length === 3 ? 0.30 : brand.short.length === 4 ? 0.24 : 0.20
  return (
    <span className="brandb" {...(decorative ? { 'aria-hidden': true } : { role: 'img', 'aria-label': brand.name, title: brand.name })}
      style={{ width: size, height: size, borderRadius: '50%', background: brand.bg, color: brand.fg, fontSize: size * k }}>
      {brand.short}
    </span>
  )
}

/** Satu-satunya cara menampilkan ikon rekening: lencana logo bila ada, selain itu ikon emoji jenis/pilihan. */
export function AccountLogo({ icon, type, size = 19, color = 'var(--sky)' }: { icon?: string; type?: string; size?: number; color?: string }) {
  const b = findBrand(icon)
  return b ? <BrandBadge brand={b} size={size} /> : <EmojiIcon emoji={accountEmoji(icon, type)} color={color} size={size} />
}
