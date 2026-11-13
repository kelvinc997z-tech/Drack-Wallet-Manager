import { useMemo, useState } from 'react'
import { EmojiIcon, Icon } from '../../icons'
import { Confirm, Empty } from '../ui'
import { MoneyField, Over, moneyText } from './CoupleModals'
import { dateLabel, monthLabel, parseAmount, rp } from '../../format'
import { tr } from '../../i18n'
import {
  REACTIONS, buildDeck, fairSplit, filterTxs, goalDaysLeft, goalMonthlyNeed, goalProgress, groupByMonth, splitLabel,
  type CoupleSpace, type ConvCard, type Goal, type Grocery, type Health, type SharedTx, type Wallet,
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

export function FairTab({ space, txs, onSave }: { space: CoupleSpace; txs: SharedTx[]; onSave: (a: number, b: number) => Promise<boolean> }) {
  const n1 = space.partner1Name.trim() || tr('Pasangan 1'), n2 = space.partner2Name?.trim() || tr('Pasangan 2')
  const monthExpense = useMemo(() => {
    const start = new Date(new Date().getFullYear(), new Date().getMonth(), 1).getTime()
    return txs.filter((t) => t.type === 'EXPENSE' && t.dateMillis >= start).reduce((s, t) => s + t.amount, 0)
  }, [txs])
  const [i1, setI1] = useState(moneyText(space.partner1Income))
  const [i2, setI2] = useState(moneyText(space.partner2Income))
  const [ex, setEx] = useState(moneyText(monthExpense))
  const [saving, setSaving] = useState(false)
  const a = parseAmount(i1), b = parseAmount(i2)
  const r = fairSplit(a, b, parseAmount(ex))
  return (
    <div className="cstack">
      <div className="card">
        <h3>{tr('Bagi adil sesuai penghasilan')}</h3>
        <div className="muted">{tr('Yang penghasilannya lebih besar menanggung bagian lebih besar dari pengeluaran bersama.')}</div>
        <MoneyField id="cf-1" label={tr('Penghasilan {n} per bulan', { n: n1 })} value={i1} onChange={setI1} />
        <MoneyField id="cf-2" label={tr('Penghasilan {n} per bulan', { n: n2 })} value={i2} onChange={setI2} />
        <MoneyField id="cf-3" label={tr('Pengeluaran bersama per bulan')} value={ex} onChange={setEx} />
        <div className="mfoot"><button type="button" className="btn primary" disabled={a + b <= 0 || saving} id="btn-save-incomes" onClick={async () => { setSaving(true); await onSave(a, b); setSaving(false) }}>{tr('Simpan penghasilan')}</button></div>
      </div>
      <div className="card" aria-live="polite">
        <h3>{tr('Hasil')}</h3>
        {!r.ready ? <p className="muted">{tr('Isi penghasilan dan pengeluaran bersama untuk melihat pembagiannya.')}</p> : (
          <>
            <div className="cshare"><b>{n1} ({r.p1.pct}%)</b><b style={{ color: 'var(--sky)' }} data-testid="share-1">{money(r.p1.amount)}</b></div>
            <div className="cshare"><b>{n2} ({r.p2.pct}%)</b><b style={{ color: 'var(--sky)' }} data-testid="share-2">{money(r.p2.amount)}</b></div>
            <div className="bar cshare-bar" role="img" aria-label={`${n1} ${r.p1.pct}%, ${n2} ${r.p2.pct}%`}><i style={{ width: r.p1.ratio * 100 + '%', background: 'var(--sky)' }} /></div>
          </>
        )}
      </div>
    </div>
  )
}

// ------------------------------------------------------------------ tab 4: impian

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

export function GroceriesTab({ items, actions }: { items: Grocery[]; actions: CoupleActions }) {
  const [text, setText] = useState('')
  const [confirm, setConfirm] = useState(false)
  const done = items.filter((i) => i.isDone)
  // Yang belum dibeli di atas; urutan tambah dipertahankan di tiap kelompok
  const sorted = useMemo(() => [...items].sort((a, b) => Number(a.isDone) - Number(b.isDone)), [items])
  const submit = () => { const t = text.trim(); if (t) { void actions.addGrocery(t); setText('') } }
  return (
    <div className="cstack">
      <form className="inline cgro-add" onSubmit={(e) => { e.preventDefault(); submit() }}>
        <input className="input" aria-label={tr('Tambah barang')} id="cgro-input" maxLength={120} placeholder={tr('Tambah barang, contoh: beras 5 kg')} value={text} onChange={(e) => setText(e.target.value)} />
        <button type="submit" className="btn primary" disabled={!text.trim()} id="btn-add-grocery" aria-label={tr('Tambah')}><Icon name="add" /></button>
      </form>
      {items.length > 0 && (
        <div className="csec">
          <span className="muted">{tr('{a} dari {b} sudah dibeli', { a: done.length, b: items.length })}</span>
          {done.length > 0 && <div className="csec-act"><button type="button" className="btn quiet sm" style={{ color: 'var(--coral)' }} onClick={() => setConfirm(true)} id="btn-clear-bought">{tr('Hapus yang sudah dibeli')}</button></div>}
        </div>
      )}
      {!items.length && <Empty icon="bag" title={tr('Daftar belanja masih kosong')} text={tr('Barang yang ditambahkan langsung terlihat oleh pasangan.')} />}
      <ul className="cgro">
        {sorted.map((i) => (
          <li key={i.id} className={i.isDone ? 'done' : ''} data-testid="couple-grocery">
            <label>
              <input type="checkbox" checked={i.isDone} onChange={(e) => void actions.toggleGrocery(i.id, e.target.checked)} />
              <span><b>{i.item}</b>{i.addedByName.trim() && <small>{tr('Ditambahkan {n}', { n: i.addedByName })}</small>}</span>
            </label>
            <button type="button" className="iconbtn sm" title={tr('Hapus')} aria-label={tr('Hapus') + ' ' + i.item} onClick={() => void actions.deleteGrocery(i.id)}><Icon name="close" size={16} /></button>
          </li>
        ))}
      </ul>
      {confirm && <Over>
        <Confirm title={tr('Hapus yang sudah dibeli?')} onClose={() => setConfirm(false)} onConfirm={() => { setConfirm(false); void actions.clearBought(done.map((i) => i.id)) }} confirmId="btn-confirm-clear">
          {tr('{n} barang yang sudah dicentang akan hilang dari daftar kalian berdua.', { n: done.length })}
        </Confirm>
      </Over>}
    </div>
  )
}

// ------------------------------------------------------------------ tab 6: kartu obrolan

export function CardsTab({ cards }: { cards: ConvCard[] }) {
  const deck = useMemo(() => buildDeck(cards), [cards])
  const [idx, setIdx] = useState(() => Math.floor(Math.random() * deck.length))
  const [flipped, setFlipped] = useState(false)
  const i = idx < deck.length ? idx : 0
  const next = () => {
    if (deck.length > 1) { let n = Math.floor(Math.random() * (deck.length - 1)); if (n >= i) n++; setIdx(n) }
    setFlipped(false)
  }
  if (!deck.length) return <Empty icon="bell" title={tr('Belum ada kartu obrolan')} />
  const [category, question] = deck[i]
  return (
    <div className="cstack ccards">
      <button type="button" className={'cflip' + (flipped ? ' on' : '')} aria-pressed={flipped} onClick={() => setFlipped(!flipped)} data-testid="flip-card"
        aria-label={flipped ? tr(category) + ': ' + tr(question) : tr('Ketuk untuk membuka')}>
        <span className="cflip-in">
          <span className="cflip-face front" aria-hidden={flipped}><span className="cflip-emoji">💬</span><b>{tr('Ketuk untuk membuka')}</b></span>
          <span className="cflip-face back" aria-hidden={!flipped}><span className="pill tone strong" style={{ ['--c' as string]: 'var(--sky)' }}>{tr(category)}</span><span className="cflip-q">{tr(question)}</span></span>
        </span>
      </button>
      <button type="button" className="btn primary lg block" onClick={next} id="btn-next-card">{tr('Kartu lain')}</button>
    </div>
  )
}
