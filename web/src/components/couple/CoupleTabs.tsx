import { useEffect, useMemo, useRef, useState } from 'react'
import { EmojiIcon, Icon } from '../../icons'
import { Confirm, Empty } from '../ui'
import { Over } from './CoupleModals'
import { dateLabel, monthLabel, rp, timeLabel } from '../../format'
import { tr } from '../../i18n'
import { safetyCode } from '../../data/chatKeyExchange'
import { STICKERS } from '../../data/themes.gen'
import { isLogMsg, logText,
  EXPENSE_CATEGORIES, GROCERY_SUBS, REACTIONS, guessGrocery, filterTxs, goalDaysLeft, goalMonthlyNeed, goalProgress, groupByMonth, splitLabel,
  type ChatMsg, type CoupleSpace, type Goal, type Grocery, type Health, type SharedTx, type Task, type Wallet,
} from '../../data/couple'
import type { CoupleActions } from '../../data/useCouple'

// Spasi setelah "Rp" tidak boleh jadi tempat pindah baris
const money = (v: number) => rp(v).replace(/ (?=\d)/, '\u00a0')

// ------------------------------------------------------------------ tab 1: kas bersama

export function CashTab({ txs, wallets, uid, onAdd, onEdit, onWallets, onReact }: {
  txs: SharedTx[]; wallets: Wallet[]; uid: string; onAdd: () => void; onEdit: (t: SharedTx) => void; onWallets: () => void; onReact: (id: string, emoji: string) => void
}) {
  const [filter, setFilter] = useState(0)
  const income = txs.filter((t) => t.type === 'INCOME').reduce((s, t) => s + t.amount, 0)
  const expense = txs.filter((t) => t.type === 'EXPENSE').reduce((s, t) => s + t.amount, 0)
  const balance = income - expense
  const groups = useMemo(() => groupByMonth(filterTxs(txs, filter)), [txs, filter])
  const iconOf = (name: string) => wallets.find((w) => w.name === name)?.icon
  return (
    <div className="cstack">
      <div className="card">
        <div className="muted">{tr('Saldo kas bersama')}</div>
        <div className={'cbal' + (balance < 0 ? ' neg' : '')} data-testid="couple-balance">{rp(balance)}</div>
        <div className="cbal-row">
          <div><small>{tr('Pemasukan')}</small><b className="pos">{money(income)}</b></div>
          <div><small>{tr('Pengeluaran')}</small><b className="neg">{money(expense)}</b></div>
        </div>
      </div>
      <div className="csec">
        <h2 className="sec-title">{tr('Transaksi bersama')}</h2>
        <div className="csec-act">
          <button type="button" className="btn ghost sm" onClick={onWallets} id="btn-couple-wallets"><EmojiIcon emoji="👛" size={16} />{tr('Kantong')}</button>
          <button type="button" className="btn primary sm" onClick={onAdd} id="btn-couple-add"><Icon name="add" size={16} />{tr('Catat')}</button>
        </div>
      </div>
      {!txs.length ? (
        <Empty icon="wallet" title={tr('Belum ada transaksi bersama')} text={tr('Catat belanja atau tagihan rumah agar kalian berdua bisa melihatnya.')} />
      ) : (
        <>
          <div className="filters start" role="group" aria-label={tr('Filter transaksi')}>
            {[tr('Semua'), tr('Pengeluaran'), tr('Pemasukan')].map((l, i) => <button type="button" key={i} className={'fchip' + (filter === i ? ' on' : '')} aria-pressed={filter === i} onClick={() => setFilter(i)}>{l}</button>)}
          </div>
          {!groups.length && <Empty icon="search" compact title={tr('Tidak ada transaksi di pilihan ini')} />}
          {groups.map((g) => (
            <section key={g.y * 12 + g.m} aria-label={monthLabel(g.y, g.m)} className="cstack">
              <div className="cmonth"><b>{monthLabel(g.y, g.m)}</b>{g.out > 0 && <span className="muted">{tr('Keluar {v}', { v: money(g.out) })}</span>}</div>
              {g.items.map((t) => {
                const exp = t.type === 'EXPENSE'
                return (
                  <article className="card ctx" key={t.id} data-testid="couple-tx">
                    <button type="button" className="ctx-main" onClick={() => onEdit(t)} aria-label={tr('Ubah transaksi') + ': ' + t.title}>
                      <span className="row-main">
                        <b>{t.title}</b>
                        <small>{tr('Oleh {n}', { n: t.paidByName.trim() || tr('Pasangan') })} · {iconOf(t.wallet) && <EmojiIcon emoji={iconOf(t.wallet)!} size={13} />} {tr(t.wallet)}{t.dateMillis > 0 ? ' · ' + dateLabel(t.dateMillis) : ''}</small>
                        {t.notes.trim() && <small className="cnote">{t.notes}</small>}
                      </span>
                      <span className={'amt ' + (exp ? 'neg' : 'pos')}>{exp ? '- ' : '+ '}{money(t.amount)}</span>
                    </button>
                    <div className="ctx-foot">
                      {exp && t.splitType.trim() && <span className="pill">{tr(splitLabel(t.splitType))}</span>}
                      <span className="grow" />
                      {REACTIONS.map((e) => {
                        const mine = t.reactions[uid] === e, count = Object.values(t.reactions).filter((x) => x === e).length
                        return (
                          <button type="button" key={e} className={'creact' + (mine ? ' on' : '')} aria-pressed={mine} aria-label={`${tr('Reaksi')} ${e}${count ? ' (' + count + ')' : ''}`} onClick={() => onReact(t.id, e)}>
                            {count > 1 ? `${e} ${count}` : e}
                          </button>
                        )
                      })}
                    </div>
                  </article>
                )
              })}
            </section>
          ))}
        </>
      )}
    </div>
  )
}

// ------------------------------------------------------------------ tab 2: kesehatan

export function HealthTab({ health }: { health: Health }) {
  const good = health.score >= 70, R = 44, C = 2 * Math.PI * R
  return (
    <div className="cstack">
      <div className="card chealth">
        <div className="cring" role="img" aria-label={tr('Skor {n} dari 100', { n: health.score })}>
          <svg width="108" height="108" viewBox="0 0 108 108" aria-hidden="true">
            <circle cx="54" cy="54" r={R} fill="none" stroke="var(--line2)" strokeWidth="9" />
            <circle cx="54" cy="54" r={R} fill="none" stroke={good ? 'var(--sky)' : 'var(--amber)'} strokeWidth="9" strokeLinecap="round" strokeDasharray={`${(C * health.score) / 100} ${C}`} transform="rotate(-90 54 54)" />
          </svg>
          <div><b data-testid="health-score">{health.score}</b><small>/100</small></div>
        </div>
        <div>
          <div className="muted">{tr('Skor keuangan berdua')}</div>
          <h3 data-testid="health-status">{tr(health.status)}</h3>
          <div className="muted">{tr('Dihitung dari transaksi dan target impian di ruang ini.')}</div>
        </div>
      </div>
      <div className="cgrid2">
        <div className="card cmini"><small>{tr('Pemasukan')}</small><b className="pos">{money(health.incomeTotal)}</b></div>
        <div className="card cmini"><small>{tr('Pengeluaran')}</small><b className="neg">{money(health.expensesTotal)}</b></div>
      </div>
      <div className="card cmini"><small>{tr('Bagian yang ditabung')}</small><b style={{ color: 'var(--sky)' }}>{Math.trunc(health.savingsRatio)}%</b></div>
      <div className="card">
        <h3>{tr('Saran')}</h3>
        <ul className="cadvice">{health.advice.map((a, i) => <li key={i}>{tr(a.text, a.p == null ? undefined : { p: a.p })}</li>)}</ul>
      </div>
    </div>
  )
}

// ------------------------------------------------------------------ tab 3: bagi adil

export function GoalsTab({ goals, onAdd, onEdit, onDeposit }: { goals: Goal[]; onAdd: () => void; onEdit: (g: Goal) => void; onDeposit: (g: Goal) => void }) {
  const now = Date.now()
  return (
    <div className="cstack">
      <div className="csec">
        <h2 className="sec-title">{tr('Target impian bersama')}</h2>
        <div className="csec-act"><button type="button" className="btn primary sm" onClick={onAdd} id="btn-couple-goal"><Icon name="add" size={16} />{tr('Target baru')}</button></div>
      </div>
      {!goals.length && <Empty icon="savings" title={tr('Belum ada target impian')} text={tr('Contoh: dana darurat, DP rumah, atau liburan berdua.')} />}
      {goals.map((g) => {
        const p = goalProgress(g), done = p >= 1, days = goalDaysLeft(g.targetDateMillis, now)
        return (
          <article className="card cgoal" key={g.id} data-testid="couple-goal">
            <div className="cgoal-top">
              <b>{g.title}</b>
              <span className="pill tone strong" style={{ ['--c' as string]: done ? 'var(--mint)' : 'var(--sky)' }}>{done ? tr('Tercapai') : Math.trunc(p * 100) + '%'}</span>
            </div>
            <div className="bar" role="progressbar" aria-label={tr('Progres target')} aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.trunc(p * 100)}><i style={{ width: p * 100 + '%', background: done ? 'var(--mint)' : 'var(--sky)' }} /></div>
            <div className="cgoal-row">
              <div><small className="muted">{tr('Terkumpul')}</small><b>{tr('{a} dari {b}', { a: money(g.currentAmount), b: money(g.targetAmount) })}</b></div>
              <button type="button" className="iconbtn" title={tr('Ubah')} aria-label={tr('Ubah') + ' ' + g.title} onClick={() => onEdit(g)}><Icon name="edit" size={18} /></button>
              <button type="button" className="btn ghost sm" onClick={() => onDeposit(g)}>{tr('Setor')}</button>
            </div>
            {done ? <div className="pos cgoal-note">{tr('Impian tercapai, selamat berdua! 🎉')}</div>
              : days != null && (days < 0 ? <div className="cgoal-note" style={{ color: 'var(--amber)' }}>{tr('Tenggat {d} sudah lewat. Ubah tenggat bila perlu.', { d: dateLabel(g.targetDateMillis!) })}</div>
                : <div className="cgoal-note muted">{tr('Tenggat {d}, {n} hari lagi', { d: dateLabel(g.targetDateMillis!), n: days })}<br />{tr('Perlu menyetor sekitar {v} per bulan', { v: money(goalMonthlyNeed(g, days)) })}</div>)}
          </article>
        )
      })}
    </div>
  )
}

// ------------------------------------------------------------------ tab 5: belanja

/** Kategori + subkategori + harga satu barang belanja. */
function GroceryFields({ cat, sub, price, onChange }: { cat: string; sub: string; price: string; onChange: (v: { cat?: string; sub?: string; price?: string }) => void }) {
  const subs = GROCERY_SUBS[cat] ?? []
  return (
    <div className="cgro-fields">
      <input className="input" inputMode="numeric" aria-label={tr('Harga')} placeholder={tr('Harga (Rp)')} value={price} onChange={(e) => onChange({ price: e.target.value.replace(/\D/g, '').slice(0, 12) })} />
      <select className="input" aria-label={tr('Kategori')} value={cat} onChange={(e) => onChange({ cat: e.target.value, sub: '' })}>
        {EXPENSE_CATEGORIES.map((c) => <option key={c} value={c}>{tr(c)}</option>)}
      </select>
      <input className="input" list="cgro-subs" maxLength={60} aria-label={tr('Subkategori')} placeholder={tr('Subkategori (ketik sendiri atau pilih)')} value={sub} onChange={(e) => onChange({ sub: e.target.value })} />
      <datalist id="cgro-subs">{subs.map((c) => <option key={c} value={c} label={tr(c)} />)}</datalist>
    </div>
  )
}

function GroceryRow({ i, actions }: { i: Grocery; actions: CoupleActions }) {
  const [edit, setEdit] = useState(false)
  const [cat, setCat] = useState(i.category || guessGrocery(i.item).category)
  const [sub, setSub] = useState(i.subCategory)
  const [price, setPrice] = useState(i.price ? String(i.price) : '')
  const meta = [i.category && tr(i.category), i.subCategory && tr(i.subCategory)].filter(Boolean).join(' › ')
  const save = async () => { if (await actions.editGrocery(i.id, { price: Number(price) || 0, category: cat, subCategory: sub })) setEdit(false) }
  return (
    <li className={i.isDone ? 'done' : ''} data-testid="couple-grocery">
      <div className="cgro-main">
        <label>
          <input type="checkbox" checked={i.isDone} onChange={(e) => void actions.toggleGrocery(i.id, e.target.checked)} />
          <span><b>{i.item}</b>
            {(meta || i.price > 0) && <small>{[meta, i.price > 0 && money(i.price)].filter(Boolean).join(' · ')}</small>}
            {!i.price && !i.isDone && <small>{tr('Isi harga agar masuk ke pengeluaran saat dicentang')}</small>}
            {i.isDone && i.txId && <small>{tr('Sudah masuk ke Kas Bersama')}</small>}
            {i.addedByName.trim() && <small>{tr('Ditambahkan {n}', { n: i.addedByName })}</small>}
          </span>
        </label>
        <button type="button" className="btn quiet sm" onClick={() => setEdit(!edit)} aria-expanded={edit} aria-label={tr('Atur harga dan kategori') + ' ' + i.item}>{tr('Atur')}</button>
        <button type="button" className="iconbtn sm" title={tr('Hapus')} aria-label={tr('Hapus') + ' ' + i.item} onClick={() => void actions.deleteGrocery(i.id)}><Icon name="close" size={16} /></button>
      </div>
      {edit && (
        <div className="cgro-edit">
          <GroceryFields cat={cat} sub={sub} price={price} onChange={(v) => { if (v.cat !== undefined) setCat(v.cat); if (v.sub !== undefined) setSub(v.sub); if (v.price !== undefined) setPrice(v.price) }} />
          <button type="button" className="btn primary sm" onClick={() => void save()}>{tr('Simpan')}</button>
        </div>
      )}
    </li>
  )
}

export function GroceriesTab({ items, actions }: { items: Grocery[]; actions: CoupleActions }) {
  const [text, setText] = useState('')
  const [cat, setCat] = useState(EXPENSE_CATEGORIES[0])
  const [sub, setSub] = useState('')
  const [price, setPrice] = useState('')
  const [confirm, setConfirm] = useState(false)
  const done = items.filter((i) => i.isDone)
  // Yang belum dibeli di atas; urutan tambah dipertahankan di tiap kelompok
  const sorted = useMemo(() => [...items].sort((a, b) => Number(a.isDone) - Number(b.isDone)), [items])
  const total = items.filter((i) => !i.isDone).reduce((s, i) => s + i.price, 0)
  const onText = (v: string) => { setText(v); const g = guessGrocery(v); if (v.trim()) { setCat(g.category); setSub(g.subCategory) } }
  const submit = () => {
    const t = text.trim()
    if (!t) return
    void actions.addGrocery(t, { price: Number(price) || 0, category: cat, subCategory: sub })
    setText(''); setPrice(''); setSub('')
  }
  return (
    <div className="cstack">
      <form className="cgro-add" onSubmit={(e) => { e.preventDefault(); submit() }}>
        <div className="inline">
          <input className="input" aria-label={tr('Tambah barang')} id="cgro-input" maxLength={120} placeholder={tr('Tambah barang, contoh: beras 5 kg')} value={text} onChange={(e) => onText(e.target.value)} />
          <button type="submit" className="btn primary" disabled={!text.trim()} id="btn-add-grocery" aria-label={tr('Tambah')}><Icon name="add" /></button>
        </div>
        {text.trim() && <GroceryFields cat={cat} sub={sub} price={price} onChange={(v) => { if (v.cat !== undefined) setCat(v.cat); if (v.sub !== undefined) setSub(v.sub); if (v.price !== undefined) setPrice(v.price) }} />}
      </form>
      {items.length > 0 && (
        <div className="csec">
          <span className="muted">{tr('{a} dari {b} sudah dibeli', { a: done.length, b: items.length })}{total > 0 && ' · ' + tr('Perkiraan sisa {n}', { n: money(total) })}</span>
          {done.length > 0 && <div className="csec-act"><button type="button" className="btn quiet sm" style={{ color: 'var(--coral)' }} onClick={() => setConfirm(true)} id="btn-clear-bought">{tr('Hapus yang sudah dibeli')}</button></div>}
        </div>
      )}
      {!items.length && <Empty icon="bag" title={tr('Daftar belanja masih kosong')} text={tr('Barang yang ditambahkan langsung terlihat oleh pasangan.')} />}
      <ul className="cgro">
        {sorted.map((i) => <GroceryRow key={i.id + ':' + i.price + i.category + i.subCategory + i.isDone} i={i} actions={actions} />)}
      </ul>
      {confirm && <Over>
        <Confirm title={tr('Hapus yang sudah dibeli?')} onClose={() => setConfirm(false)} onConfirm={() => { setConfirm(false); void actions.clearBought(done.map((i) => i.id)) }} confirmId="btn-confirm-clear">
          {tr('{n} barang yang sudah dicentang akan hilang dari daftar kalian berdua.', { n: done.length })}
        </Confirm>
      </Over>}
    </div>
  )
}

// ------------------------------------------------------------------ tab 6: obrolan

const sameDay = (a: number, b: number) => new Date(a).toDateString() === new Date(b).toDateString()

export function StickerArt({ id, size = 112 }: { id: string; size?: number }) {
  const st = STICKERS.find((s) => s.id === id)
  if (!st) return <span className="muted">{tr('Stiker tidak dikenal')}</span>
  return (
    <svg width={size} height={size} viewBox="0 0 120 120" role="img" aria-label={st.label}>
      {st.shapes.map((p, i) => p.fill
        ? <path key={i} d={p.d} fill={p.fill} opacity={p.alpha ?? 1} />
        : <path key={i} d={p.d} fill="none" stroke={p.stroke} strokeWidth={p.w} strokeLinecap="round" strokeLinejoin="round" />)}
    </svg>
  )
}

/** Kunci obrolan belum ada di peramban ini: biasanya terisi otomatis begitu perangkat pasangan online; kode manual tetap tersedia. */
function ChatKeyGate({ onCreate, onSet }: { onCreate: () => string | null; onSet: (code: string) => boolean }) {
  const [entered, setEntered] = useState('')
  const [bad, setBad] = useState(false)
  const [manual, setManual] = useState(false)
  return (
    <div className="cstack cchat-gate" data-testid="chat-key-gate">
      <h3>{tr('Menyiapkan enkripsi obrolan…')}</h3>
      <p className="muted">{tr('Kunci obrolan dibagikan otomatis antar HP kalian. Obrolan terbuka begitu HP pasangan online dan aplikasinya dibuka. Pesan, stiker, dan catatan keuangan dienkripsi di HP; server tidak bisa membacanya.')}</p>
      <button type="button" className="btn quiet" id="btn-chat-manual" aria-expanded={manual} onClick={() => setManual((v) => !v)}>{manual ? tr('Sembunyikan kode manual') : tr('Pakai kode manual')}</button>
      {manual && <>
        <button type="button" className="btn primary" id="btn-create-chat-key" onClick={() => void onCreate()}>{tr('Buat kode baru')}</button>
        <p className="muted">{tr('atau, bila pasangan sudah punya kode:')}</p>
        <div className="field"><label htmlFor="chat-key-input">{tr('Kode dari pasangan')}</label>
          <input id="chat-key-input" className="input" autoComplete="off" spellCheck={false} maxLength={32} aria-invalid={bad || undefined} value={entered} onChange={(e) => { setEntered(e.target.value); setBad(false) }} />
          {bad && <div className="err" role="alert">{tr('Kode tidak valid. Cek lagi (20 huruf/angka).')}</div>}</div>
        <button type="button" className="btn" id="btn-set-chat-key" onClick={() => { if (!onSet(entered)) setBad(true) }}>{tr('Pakai kode ini')}</button>
      </>}
    </div>
  )
}

/** Kode keamanan (dibandingkan dengan HP pasangan) dan kode cadangan untuk perangkat baru. */
function SafetyBody({ code, onSet, onDone }: { code: string; onSet?: (code: string) => boolean; onDone?: () => void }) {
  const [safety, setSafety] = useState('')
  const [entered, setEntered] = useState('')
  const [bad, setBad] = useState(false)
  useEffect(() => { void safetyCode(code).then(setSafety) }, [code])
  return (
    <>
      <p className="chatcode" data-testid="chat-safety">{safety}</p>
      <p className="muted">{tr('Bandingkan dengan HP pasangan (tatap muka atau telepon). Kalau sama, obrolan benar-benar hanya terbaca kalian berdua. Kalau beda, jangan kirim hal rahasia.')}</p>
      <p className="muted">{tr('Kode cadangan (untuk perangkat baru bila pasangan tidak online)')}</p>
      <p className="chatcode" data-testid="chat-code">{code}</p>
      {onSet && <>
        <p className="muted">{tr('Pesan pasangan terkunci? Tempel kode cadangan dari HP pasangan di sini.')}</p>
        <div className="field"><label htmlFor="chat-key-replace">{tr('Kode dari pasangan')}</label>
          <input id="chat-key-replace" className="input" autoComplete="off" spellCheck={false} maxLength={32} aria-invalid={bad || undefined} value={entered} onChange={(e) => { setEntered(e.target.value); setBad(false) }} />
          {bad && <div className="err" role="alert">{tr('Kode tidak valid. Cek lagi (20 huruf/angka).')}</div>}</div>
        <button type="button" className="btn" id="btn-replace-chat-key" disabled={!entered.trim()} onClick={() => { if (onSet(entered)) onDone?.(); else setBad(true) }}>{tr('Pakai kode ini')}</button>
      </>}
    </>
  )
}

export function ChatTab({ messages, uid, paired, onSend, onDelete, code = '-', onCreateCode = () => null, onSetCode = () => false, onSendSticker = () => Promise.resolve(false) }: {
  messages: ChatMsg[]; uid: string; paired: boolean; onSend: (body: string) => Promise<boolean>; onDelete: (id: string) => void
  /** null = belum ada kode obrolan; '-' = tidak dipakai (tes). */
  code?: string | null; onCreateCode?: () => string | null; onSetCode?: (code: string) => boolean; onSendSticker?: (id: string) => Promise<boolean>
}) {
  const [showStickers, setShowStickers] = useState(false)
  const [showCode, setShowCode] = useState(false)
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [del, setDel] = useState<ChatMsg | null>(null)
  const [perm, setPerm] = useState(() => (typeof Notification === 'undefined' ? 'unsupported' : Notification.permission))
  const end = useRef<HTMLDivElement>(null)
  const now = Date.now()
  useEffect(() => { end.current?.scrollIntoView({ block: 'end' }) }, [messages.length])
  const submit = async () => {
    const t = text.trim()
    if (!t || busy) return
    setBusy(true)
    if (await onSend(t)) setText('')
    setBusy(false)
  }
  const day = (ms: number) => (sameDay(ms, now) ? tr('Hari ini') : sameDay(ms, now - 86400000) ? tr('Kemarin') : dateLabel(ms))
  if (paired && code === null) return <ChatKeyGate onCreate={onCreateCode} onSet={onSetCode} />
  return (
    <div className="cstack cchat">
      {code && code !== '-' && <button type="button" className="cchat-lock muted" id="btn-chat-code" onClick={() => setShowCode(true)}>{tr('Terenkripsi ujung-ke-ujung · Kode keamanan')}</button>}
      {perm === 'default' && (
        <div className="cchat-perm"><span className="muted">{tr('Aktifkan notifikasi agar tahu saat pasangan membalas.')}</span>
          <button type="button" className="btn quiet sm" id="btn-chat-notif" onClick={() => void Notification.requestPermission().then(setPerm)}>{tr('Aktifkan')}</button></div>
      )}
      <div className="cchat-list" role="log" aria-live="polite" aria-label={tr('Pesan')} data-testid="chat-list">
        {!messages.length && <Empty icon="heart" title={tr('Belum ada pesan')} text={paired ? tr('Mulai obrolan dengan pasangan.') : tr('Pesan akan terbaca setelah pasangan bergabung.')} />}
        {messages.map((m, i) => {
          const prev = messages[i - 1], mine = m.senderUid === uid
          const newDay = !prev || !sameDay(prev.createdAt, m.createdAt), group = newDay || prev.senderUid !== m.senderUid
          if (m.kind === 'locked') return (
            <div key={m.id}>
              {newDay && <div className="cmsg-day muted">{day(m.createdAt)}</div>}
              <div className="cmsg-log muted" data-testid="chat-locked" role="button" tabIndex={0} style={{ cursor: 'pointer' }} onClick={() => setShowCode(true)} onKeyDown={(e) => { if (e.key === 'Enter') setShowCode(true) }}>{tr('Pesan terenkripsi, kode obrolan berbeda')} · {timeLabel(m.createdAt)}</div>
            </div>
          )
          if (m.kind === 'sticker') return (
            <div key={m.id}>
              {newDay && <div className="cmsg-day muted">{day(m.createdAt)}</div>}
              <div className={'cmsg' + (mine ? ' me' : '') + (group ? ' first' : '')}>
                {group && !mine && <small className="cmsg-name">{m.senderName || tr('Pasangan')}</small>}
                <div className="cmsg-st" data-testid="chat-sticker"><StickerArt id={m.body} />
                  <small>{timeLabel(m.createdAt)}</small>
                  {mine && <button type="button" className="cmsg-del" aria-label={tr('Hapus pesan')} title={tr('Hapus pesan')} onClick={() => setDel(m)}><Icon name="close" size={14} /></button>}
                </div>
              </div>
            </div>
          )
          if (isLogMsg(m)) return (
            <div key={m.id}>
              {newDay && <div className="cmsg-day muted">{day(m.createdAt)}</div>}
              <div className="cmsg-log muted" data-testid="chat-log">{m.senderName || tr('Pasangan')} {logText(m)} · {timeLabel(m.createdAt)}</div>
            </div>
          )
          return (
            <div key={m.id}>
              {newDay && <div className="cmsg-day muted">{day(m.createdAt)}</div>}
              <div className={'cmsg' + (mine ? ' me' : '') + (group ? ' first' : '')}>
                {group && !mine && <small className="cmsg-name">{m.senderName || tr('Pasangan')}</small>}
                <div className="cmsg-b" data-testid="chat-msg">
                  <span>{m.body}</span>
                  <small>{timeLabel(m.createdAt)}</small>
                  {mine && <button type="button" className="cmsg-del" aria-label={tr('Hapus pesan')} title={tr('Hapus pesan')} onClick={() => setDel(m)}><Icon name="close" size={14} /></button>}
                </div>
              </div>
            </div>
          )
        })}
        <div ref={end} />
      </div>
      {showStickers && (
        <div className="cchat-stickers" role="group" aria-label={tr('Stiker')} data-testid="sticker-picker">
          {STICKERS.map((s) => <button type="button" key={s.id} className="cchat-st" title={s.label} aria-label={s.label} onClick={() => { void onSendSticker(s.id); setShowStickers(false) }}><StickerArt id={s.id} size={64} /></button>)}
        </div>
      )}
      <form className="cchat-form" onSubmit={(e) => { e.preventDefault(); void submit() }}>
        <button type="button" className="btn quiet" id="btn-stickers" aria-pressed={showStickers} aria-label={tr('Stiker')} title={tr('Stiker')} onClick={() => setShowStickers((v) => !v)}>☺</button>
        <textarea className="input" rows={1} maxLength={1000} aria-label={tr('Tulis pesan')} placeholder={tr('Tulis pesan')} id="chat-input" value={text}
          onChange={(e) => setText(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); void submit() } }} />
        <button type="submit" className="btn primary" disabled={!text.trim() || busy} id="btn-send-chat">{tr('Kirim')}</button>
      </form>
      {showCode && code && code !== '-' && <Over>
        <Confirm title={tr('Kode keamanan')} confirmLabel={tr('Salin kode cadangan')} onClose={() => setShowCode(false)} onConfirm={() => { void navigator.clipboard?.writeText(code); setShowCode(false) }} confirmId="btn-copy-chat-code">
          <SafetyBody code={code} onSet={onSetCode} onDone={() => setShowCode(false)} />
        </Confirm>
      </Over>}
      {del && <Over>
        <Confirm title={tr('Hapus pesan ini?')} onClose={() => setDel(null)} onConfirm={() => { onDelete(del.id); setDel(null) }} confirmId="btn-confirm-del-msg">
          {tr('Pesan juga hilang dari layar pasangan.')}
        </Confirm>
      </Over>}
    </div>
  )
}

// ------------------------------------------------------------------ tab 7: tugas

export function TasksTab({ tasks, space, uid, onAdd, onEdit, onToggle }: { tasks: Task[]; space: CoupleSpace; uid: string; onAdd: () => void; onEdit: (t: Task) => void; onToggle: (id: string, done: boolean) => void }) {
  const now = Date.now()
  const open = tasks.filter((t) => !t.done).length
  const nameOf = (u: string) => (u === space.partner1Uid ? space.partner1Name : u === space.partner2Uid ? space.partner2Name : '') || tr('Pasangan')
  return (
    <div className="cstack">
      <div className="csec"><span className="muted">{tasks.length ? tr('{n} tugas belum selesai', { n: open }) : tr('Belum ada tugas')}</span>
        <div className="csec-act"><button type="button" className="btn primary sm" id="btn-add-task" onClick={onAdd}><Icon name="add" size={16} /> {tr('Tambah tugas')}</button></div></div>
      {!tasks.length && <Empty icon="bell" title={tr('Bagi tugas berdua')} text={tr('Tambah tugas, atur siapa yang mengerjakan, dan pasang pengingat.')} />}
      <ul className="ctask">
        {tasks.map((t) => {
          const late = !t.done && t.dueAt != null && t.dueAt < now
          const who = t.assigneeUid ? (t.assigneeUid === uid ? tr('Saya') : nameOf(t.assigneeUid)) : tr('Berdua')
          const meta = [who, t.dueAt != null && dateLabel(t.dueAt) + ' ' + timeLabel(t.dueAt), t.remindBeforeMin != null && !t.done && '🔔', t.done && t.doneByName && tr('selesai oleh {n}', { n: t.doneByName })].filter(Boolean).join(' · ')
          return (
            <li key={t.id} className={t.done ? 'done' : ''} data-testid="couple-task">
              <label>
                <input type="checkbox" checked={t.done} onChange={(e) => onToggle(t.id, e.target.checked)} aria-label={tr('Selesai') + ' ' + t.title} />
                <span><b>{t.title}</b><small style={late ? { color: 'var(--coral)' } : undefined}>{meta}</small>{t.notes && <small>{t.notes}</small>}</span>
              </label>
              <button type="button" className="iconbtn sm" title={tr('Ubah')} aria-label={tr('Ubah') + ' ' + t.title} onClick={() => onEdit(t)}><Icon name="edit" size={16} /></button>
            </li>
          )
        })}
      </ul>
    </div>
  )
}
