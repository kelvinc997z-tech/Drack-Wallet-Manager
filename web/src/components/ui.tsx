import { useEffect, type ButtonHTMLAttributes, type ReactNode } from 'react'
import { EmojiIcon, Icon, type UiIcon } from '../icons'
import type { Notice } from '../ctx'
import type { SyncState } from '../data/backend'
import { monthLabel } from '../format'
import { tr } from '../i18n'

/** Warna semantik untuk ubin ikon (.ico / .tile). */
export type Tone = 'sky' | 'mint' | 'coral' | 'amber' | 'blue'

/** Kepala halaman: judul + subjudul + aksi (pola yang sama di semua tampilan). */
export function PageHead({ title, sub, children }: { title: ReactNode; sub?: ReactNode; children?: ReactNode }) {
  return (
    <div className="page-head">
      <div><h1>{title}</h1>{sub && <div className="sub">{sub}</div>}</div>
      {children && <div className="page-actions">{children}</div>}
    </div>
  )
}

/** Kepala kartu: ubin ikon + judul + subjudul + aksi di kanan. */
export function CardHead({ icon, tone = 'sky', tileClass, title, sub, children }: { icon: ReactNode; tone?: Tone; tileClass?: string; title: ReactNode; sub?: ReactNode; children?: ReactNode }) {
  return (
    <div className="hd">
      <div className={'ico ' + (tileClass ?? tone)}>{icon}</div>
      <div className="hd-text"><h3>{title}</h3>{sub && <div className="muted">{sub}</div>}</div>
      {children && <div className="hd-actions">{children}</div>}
    </div>
  )
}

/** Ubin statistik: ikon + label, nilai besar, keterangan. */
export function Stat({ icon, tone = 'sky', label, value, valueClass, hint, hintClass, testId, children }: {
  icon: ReactNode; tone?: Tone; label: string; value?: ReactNode; valueClass?: string; hint?: ReactNode; hintClass?: string; testId?: string; children?: ReactNode
}) {
  return (
    <div className="card stat">
      <div className="hd"><div className={'ico ' + tone}>{icon}</div><span className="muted">{label}</span></div>
      {value != null && <div className={'v' + (valueClass ? ' ' + valueClass : '')} data-testid={testId}>{value}</div>}
      {children}
      {hint != null && <div className={'d' + (hintClass ? ' ' + hintClass : '')}>{hint}</div>}
    </div>
  )
}

/** Baris daftar dengan progres (anggaran / pengeluaran per kategori). */
export function ProgressRow({ emoji, hex, title, right, ratio, over, onClick, dim }: {
  emoji: string; hex: string; title: ReactNode; right: ReactNode; ratio: number; over?: boolean; onClick?: () => void; dim?: boolean
}) {
  return (
    <div className="srow prow" role={onClick ? 'button' : undefined} tabIndex={onClick ? 0 : undefined} onClick={onClick}
      onKeyDown={onClick ? (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); onClick() } } : undefined}>
      <div className="si" style={{ background: hex + '26' }}><EmojiIcon emoji={emoji} color={hex} size={19} /></div>
      <div>
        <div className="prow-top"><b className={dim ? 'dimtext' : undefined}>{title}</b><b className={over ? 'over' : undefined}>{right}</b></div>
        <div className="bar"><i style={{ width: Math.min(100, ratio * 100) + '%', background: over ? '#FF9B9B' : hex }} /></div>
      </div>
      <span className={'prow-pct' + (over ? ' over' : '')}>{Math.round(ratio * 100)}%</span>
    </div>
  )
}

/** Tautan sebaris berupa tombol (bisa difokus & dipicu lewat keyboard). */
export function LinkBtn({ className, ...p }: ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button type="button" className={'linkbtn' + (className ? ' ' + className : '')} {...p} />
}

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
          <button className="iconbtn sm" onClick={onClose} aria-label={tr('Tutup')}><Icon name="close" /></button>
        </div>
        {sub && <div className="muted">{sub}</div>}
        {children}
      </div>
    </div>
  )
}

/** Dialog konfirmasi (hapus, dsb.): teks + Batal + aksi. */
export function Confirm({ title, children, confirmLabel = 'Hapus', onConfirm, onClose, confirmId }: { title: string; children: ReactNode; confirmLabel?: string; onConfirm: () => void; onClose: () => void; confirmId?: string }) {
  return (
    <Modal title={title} small onClose={onClose}>
      <div className="mtext">{children}</div>
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn danger" onClick={onConfirm} id={confirmId}>{confirmLabel}</button></div>
    </Modal>
  )
}

export function Seg<T extends string | number>({ value, options, onChange, label }: { value: T; options: { v: T; label: string }[]; onChange: (v: T) => void; label?: string }) {
  return (
    <div className="seg" role="tablist" aria-label={label}>
      {options.map((o) => (
        <button key={String(o.v)} type="button" role="tab" aria-selected={o.v === value} className={o.v === value ? 'on' : ''} onClick={() => onChange(o.v)}>{o.label}</button>
      ))}
    </div>
  )
}

export function Island({ notice, onDone }: { notice: Notice | null; onDone: () => void }) {
  useEffect(() => {
    if (!notice) return
    const t = setTimeout(onDone, notice.tone === 'err' ? 8000 : notice.action ? 5500 : 3200)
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

/** Keadaan kosong. `compact` untuk di dalam kartu kecil / daftar. */
export function Empty({ icon, title, text, children, compact }: { icon: UiIcon; title: string; text?: string; children?: ReactNode; compact?: boolean }) {
  return (
    <div className={'empty' + (compact ? ' sm' : '')}>
      <div className="ei"><Icon name={icon} size={compact ? 20 : 26} /></div>
      <b>{title}</b>
      {text && <div>{text}</div>}
      {children && <div className="empty-act">{children}</div>}
    </div>
  )
}

export function MonthNav({ y, m, onChange, disabled }: { y: number; m: number; onChange: (y: number, m: number) => void; disabled?: boolean }) {
  const shift = (d: number) => { const t = new Date(y, m + d, 1); onChange(t.getFullYear(), t.getMonth()) }
  const now = new Date()
  const isNow = y === now.getFullYear() && m === now.getMonth()
  return (
    <div className={'monthnav' + (disabled ? ' off' : '')}>
      <button className="iconbtn sm" onClick={() => shift(-1)} aria-label={tr('Bulan sebelumnya')}><Icon name="chevron" className="flip" /></button>
      <b>{monthLabel(y, m)}</b>
      <button className="iconbtn sm" onClick={() => shift(1)} disabled={isNow} aria-label={tr('Bulan berikutnya')}><Icon name="chevron" /></button>
    </div>
  )
}

export const syncInfo = (s: SyncState): { color: string; title: string; text: string; pulse?: boolean } => {
  switch (s.kind) {
    case 'synced': return { color: 'var(--mint)', title: tr('Tersinkron dengan HP'), text: tr('Satu database dengan aplikasi') }
    case 'saving': return { color: 'var(--sky)', title: tr('Menyimpan…'), text: tr('Mengunggah perubahan'), pulse: true }
    case 'connecting': return { color: 'var(--amber)', title: tr('Menghubungkan…'), text: tr('Memuat data akun'), pulse: true }
    case 'offline': return { color: 'var(--amber)', title: tr('Offline'), text: tr('Perubahan dikirim saat online') }
    case 'error': return { color: 'var(--coral)', title: tr('Sinkronisasi bermasalah'), text: s.message }
    case 'demo': return { color: 'var(--amber)', title: tr('Mode demo'), text: tr('Data contoh di peramban ini') }
  }
}
