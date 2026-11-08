import { useState } from 'react'
import { EmojiIcon } from '../icons'
import { ICON_PACK } from '../iconPack'

/**
 * Pemilih ikon (paket ikon sama dengan aplikasi HP). Nilai kosong = ikon bawaan (mis. ikon kategori induk).
 */
export function IconPicker({ value, onChange, color, fallback, fallbackLabel = 'Bawaan' }: {
  value: string
  onChange: (icon: string) => void
  color: string
  /** Ikon yang dipakai bila nilai kosong (ditampilkan sebagai pilihan pertama). */
  fallback?: string
  fallbackLabel?: string
}) {
  const startGroup = Math.max(0, ICON_PACK.findIndex((g) => g.icons.includes(value)))
  const [group, setGroup] = useState(startGroup)
  const g = ICON_PACK[group]
  return (
    <div>
      <div className="filters" style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 8 }} role="tablist" aria-label="Kelompok ikon">
        {ICON_PACK.map((x, i) => (
          <button key={x.title} type="button" role="tab" aria-selected={i === group} className={'fchip' + (i === group ? ' on' : '')} onClick={() => setGroup(i)} title={x.title} style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <EmojiIcon emoji={x.icon} size={16} color={i === group ? color : 'currentColor'} /><span className="hide-sm">{x.title.split(' ')[0]}</span>
          </button>
        ))}
      </div>
      <div className="catgrid iconpick" role="listbox" aria-label={'Ikon ' + g.title}>
        {fallback != null && (
          <button type="button" role="option" aria-selected={!value} className={!value ? 'on' : ''} onClick={() => onChange('')} title={fallbackLabel}>
            <EmojiIcon emoji={fallback} color={color} size={20} /><span>{fallbackLabel}</span>
          </button>
        )}
        {g.icons.map((e) => (
          <button key={e} type="button" role="option" aria-selected={value === e} aria-label={'Ikon ' + e} className={value === e ? 'on' : ''} onClick={() => onChange(e)}>
            <EmojiIcon emoji={e} color={color} size={20} />
          </button>
        ))}
      </div>
    </div>
  )
}
