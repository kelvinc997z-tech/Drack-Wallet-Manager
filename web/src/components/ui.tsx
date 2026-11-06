import { useEffect, type ReactNode } from 'react'
import { Icon, type UiIcon } from '../icons'
import type { Notice } from '../ctx'
import type { SyncState } from '../data/backend'
import { monthLabel } from '../format'

export function Modal({ title, sub, onClose, children, small }: { title: string; sub?: string; onClose: () => void; children: ReactNode; small?: boolean }) {
  useEffect(() => {
    const k = (e: KeyboardEvent) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', k)
    return () => window.removeEventListener('keydown', k)
  }, [onClose])
  return (
    <div className="scrim" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={'modal' + (small ? ' sm' : '')} role="dialog" aria-modal="true" aria-label={title}>
        <div className="mhead">
          <h2>{title}</h2>
          <button className="iconbtn" style={{ width: 34, height: 34 }} onClick={onClose} aria-label="Tutup"><Icon name="close" /></button>
        </div>
        {sub && <div className="muted">{sub}</div>}
        {children}
      </div>
    </div>
  )
}

export function Seg<T extends string | number>({ value, options, onChange }: { value: T; options: { v: T; label: string }[]; onChange: (v: T) => void }) {
  return (
    <div className="seg" role="tablist">
      {options.map((o) => (
        <button key={String(o.v)} role="tab" aria-selected={o.v === value} className={o.v === value ? 'on' : ''} onClick={() => onChange(o.v)}>{o.label}</button>
      ))}
    </div>
  )
}

export function Island({ notice, onDone }: { notice: Notice | null; onDone: () => void }) {
  useEffect(() => {
    if (!notice) return
    const t = setTimeout(onDone, notice.action ? 5500 : 3200)
    return () => clearTimeout(t)
  }, [notice, onDone])
  if (!notice) return null
  const c = notice.tone === 'err' ? '#FF9B9B' : notice.tone === 'ok' ? '#5BE6A8' : '#8AB4F8'
  const ic: UiIcon = notice.tone === 'err' ? 'close' : notice.tone === 'ok' ? 'cloud' : 'bell'
  return (
    <div className="island" key={notice.id} role="status" aria-live="polite">
      <span className="ii" style={{ background: c + '33' }}><Icon name={ic} color={c} size={16} /></span>
      <span>{notice.message}</span>
      {notice.action && <button id="island-action" onClick={() => { notice.action!.run(); onDone() }}>{notice.action.label}</button>}
    </div>
  )
}

export function Empty({ icon, title, text, children }: { icon: UiIcon; title: string; text?: string; children?: ReactNode }) {
  return (
    <div className="empty">
      <div className="ei"><Icon name={icon} color="var(--sky)" size={26} /></div>
      <b>{title}</b>
      {text && <div>{text}</div>}
      {children && <div style={{ marginTop: 14 }}>{children}</div>}
    </div>
  )
}

export function MonthNav({ y, m, onChange, disabled }: { y: number; m: number; onChange: (y: number, m: number) => void; disabled?: boolean }) {
  const shift = (d: number) => { const t = new Date(y, m + d, 1); onChange(t.getFullYear(), t.getMonth()) }
  const now = new Date()
  const isNow = y === now.getFullYear() && m === now.getMonth()
  return (
    <div className="monthnav" style={{ opacity: disabled ? 0.45 : 1, pointerEvents: disabled ? 'none' : undefined }}>
      <button className="iconbtn" style={{ width: 34, height: 34 }} onClick={() => shift(-1)} aria-label="Bulan sebelumnya"><Icon name="chevron" style={{ transform: 'rotate(180deg)' }} /></button>
      <b>{monthLabel(y, m)}</b>
      <button className="iconbtn" style={{ width: 34, height: 34 }} onClick={() => shift(1)} disabled={isNow} aria-label="Bulan berikutnya"><Icon name="chevron" color={isNow ? 'var(--line2)' : 'currentColor'} /></button>
    </div>
  )
}

export const syncInfo = (s: SyncState): { color: string; title: string; text: string; pulse?: boolean } => {
  switch (s.kind) {
    case 'synced': return { color: 'var(--mint)', title: 'Tersinkron dengan HP', text: 'Satu database dengan aplikasi' }
    case 'saving': return { color: 'var(--sky)', title: 'Menyimpan…', text: 'Mengunggah perubahan', pulse: true }
    case 'connecting': return { color: 'var(--amber)', title: 'Menghubungkan…', text: 'Memuat data akun', pulse: true }
    case 'offline': return { color: 'var(--amber)', title: 'Offline', text: 'Perubahan dikirim saat online' }
    case 'error': return { color: 'var(--coral)', title: 'Sinkronisasi bermasalah', text: s.message }
    case 'demo': return { color: 'var(--amber)', title: 'Mode demo', text: 'Data contoh di peramban ini' }
  }
}
