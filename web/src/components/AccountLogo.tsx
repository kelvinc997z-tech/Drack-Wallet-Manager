import type { Brand } from '../data/brands'
import { accountEmoji, findBrand } from '../data/brands'
import { EmojiIcon } from '../icons'

/** Lencana monogram merek (bukan logo asli): warna utama + singkatan, dengan label aksesibel. */
export function BrandBadge({ brand, size = 36, decorative }: { brand: Brand; size?: number; decorative?: boolean }) {
  const k = brand.short.length <= 2 ? 0.42 : brand.short.length === 3 ? 0.34 : brand.short.length === 4 ? 0.27 : 0.22
  return (
    <span className="brandb" {...(decorative ? { 'aria-hidden': true } : { role: 'img', 'aria-label': brand.name, title: brand.name })}
      style={{ width: size, height: size, borderRadius: size * 0.28, background: brand.bg, color: brand.fg, fontSize: size * k }}>
      {brand.short}
    </span>
  )
}

/** Satu-satunya cara menampilkan ikon rekening: lencana logo bila ada, selain itu ikon emoji jenis/pilihan. */
export function AccountLogo({ icon, type, size = 19, color = 'var(--sky)' }: { icon?: string; type?: string; size?: number; color?: string }) {
  const b = findBrand(icon)
  return b ? <BrandBadge brand={b} size={size} /> : <EmojiIcon emoji={accountEmoji(icon, type)} color={color} size={size} />
}
