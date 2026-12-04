import { useEffect, useRef, useState } from 'react'
import type { Holding, HoldingKind } from '../types'
import { useApp } from '../ctx'
import { Icon } from '../icons'
import { RemoteLogo } from './AccountLogo'
import { formatAmountInput, parseAmount, rp } from '../format'
import { Modal, Seg } from './ui'
import { tr } from '../i18n'
import { CRYPTO_BADGE, CRYPTO_LOGOS, STOCK_LOGOS, stockLogoKey, POPULAR, TICKER_COLOR, TICKER_DEFAULT, fmtChange, fmtPrice, fmtQty, holdingName, holdingPnl, holdingsPnl, holdingValue, holdingsTotal, monogram, normQty, normSymbol, priceKey, type Quote } from '../data/holdings'
import { usePrices } from '../data/usePrices'
import { usePrefs } from '../data/prefs'
import { contrast } from '../data/brands'

const KIND_LABEL: Record<HoldingKind, string> = { CRYPTO: 'Kripto', ETF: 'ETF', STOCK: 'Saham', GOLD: 'Emas' }
const KIND_COLOR: Record<HoldingKind, string> = { CRYPTO: '#B45309', ETF: '#1D4ED8', STOCK: '#047857', GOLD: '#C9A227' }
const dir = (c: number | null) => (c == null || c === 0 ? '' : c > 0 ? ' gain' : ' loss')

/** Nilai pasar total holdings (harga live bersama; untuk ringkasan total aset). */
export function useMarketValue() {
  const { data, user } = useApp()
  const p = usePrices(data.holdings.map(priceKey), user.demo)
  return { total: holdingsTotal(data.holdings, p.quotes), state: p }
}

/** Angka yang berkedip hijau/merah sekilas saat nilainya naik/turun. */
function Live({ value, children }: { value: number; children: React.ReactNode }) {
  const prev = useRef(value)
  const [flash, setFlash] = useState('')
  useEffect(() => {
    if (value === prev.current) return
    setFlash(value > prev.current ? 'gain' : 'loss')
    prev.current = value
    const t = setTimeout(() => setFlash(''), 900)
    return () => clearTimeout(t)
  }, [value])
  return <span className={'live ' + flash}>{children}</span>
}

function Mono({ h, size = 36 }: { h: Pick<Holding, 'kind' | 'symbol'>; size?: number }) {
  const st = { width: size, height: size, fontSize: size * 0.3 }
  // Logo kripto CC0 lokal (bulat penuh); kripto lain: lencana warna koin; ETF/saham: monogram warna merek (atau warna jenis)
  if (h.kind === 'CRYPTO' && CRYPTO_LOGOS.includes(h.symbol)) return <img className="hmono" style={st} src={`${import.meta.env.BASE_URL}crypto/${h.symbol.toLowerCase()}.svg`} alt="" aria-hidden="true" loading="lazy" />
  if ((h.kind === 'ETF' || h.kind === 'STOCK') && STOCK_LOGOS.includes(h.symbol)) return <img className="hmono" style={st} src={`${import.meta.env.BASE_URL}logos/${stockLogoKey(h.symbol)}.png`} alt="" aria-hidden="true" loading="lazy" />
  const badge = h.kind === 'CRYPTO' ? CRYPTO_BADGE[h.symbol] : undefined
  const bg = badge?.[0] ?? (h.kind === 'CRYPTO' ? undefined : TICKER_COLOR[h.symbol]) ?? KIND_COLOR[h.kind]
  const mono = <span className="hmono" style={{ ...st, background: bg, color: contrast(bg, '#FFFFFF') >= contrast(bg, '#111111') ? '#fff' : '#111' }} aria-hidden="true">{badge?.[1] ?? monogram(h.symbol)}</span>
  return h.kind === 'ETF' || h.kind === 'STOCK' ? <RemoteLogo k={priceKey(h)} size={size} fallback={mono} /> : mono
}

const GOLD_KEY = 's:GC=F'
/** Label pita: kurs "USD/IDR", emas "Emas/oz", lainnya simbol. */
const tickerLabel = (k: string) => (k.startsWith('fx:') ? k.slice(3) + '/IDR' : k === GOLD_KEY ? tr('Emas/oz') : k === 'g:XAU' ? tr('Emas/g') : k.split(':')[1])

/** Pita harga pasar di Ringkasan (Pengaturan → Pita harga pasar): aset pengguna, BTC/ETH, emas, kurs USD. */
export function MarketTicker() {
  const { data, user } = useApp()
  const keys = [...new Set([...data.holdings.map(priceKey), 'c:BTC', 'c:ETH', GOLD_KEY, 'fx:USD'])].slice(0, 40)
  const p = usePrices(keys, user.demo)
  return <div className="card c12 mticker"><PriceTicker keys={keys} quotes={p.quotes} />{p.sample && <small className="hint pad">{tr('Harga contoh (mode demo), bukan harga sungguhan')}</small>}</div>
}

/** Pita harga berjalan: aset milik pengguna, atau aset populer bila belum ada. Statis bila "kurangi gerakan". */
export function PriceTicker({ keys, quotes }: { keys: string[]; quotes: Record<string, Quote> }) {
  const still = !usePrefs().tickerMove // Pengaturan → Gerak pita: Diam
  const items = keys.filter((k) => quotes[k])
  if (!items.length) return null
  const row = (hidden?: boolean) => (
    <div className="tick-row" aria-hidden={hidden || undefined}>
      {items.map((k) => {
        const q = quotes[k]
        return <span key={k} className="tick-item"><Mono h={{ kind: k.startsWith('c:') ? 'CRYPTO' : k.startsWith('g:') ? 'GOLD' : 'ETF', symbol: k === GOLD_KEY ? 'AU' : k.split(':')[1] }} size={16} /><b>{tickerLabel(k)}</b><Live value={q.price}>{fmtPrice(q.price)}</Live><em className={dir(q.change24h)}>{fmtChange(q.change24h)}</em></span>
      })}
    </div>
  )
  return (
    <div className={'ticker' + (still ? ' still' : '')} role="region" aria-label={tr('Harga live')}>
      <div className="tick-track" style={{ animationDuration: `${Math.max(20, items.length * 5)}s` }}>{row()}{row(true)}</div>
    </div>
  )
}

/** Bagian "Crypto & ETF" di tab Investasi. */
export function HoldingsSection() {
  const { data, user, actions, notify } = useApp()
  const hs = data.holdings
  const keys = hs.length ? hs.map(priceKey) : TICKER_DEFAULT
  const p = usePrices(keys, user.demo)
  const [modal, setModal] = useState<{ edit?: Holding } | null>(null)
  const total = holdingsTotal(hs, p.quotes)
  const sum = holdingsPnl(hs, p.quotes)
  const time = p.updatedAt ? new Date(p.updatedAt).toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' }) : ''
  const status = p.sample ? tr('Harga contoh (mode demo), bukan harga sungguhan')
    : p.error ? (time ? tr('Offline · terakhir diperbarui {t}', { t: time }) : tr('Harga belum bisa dimuat'))
    : time ? tr('Diperbarui {t} · otomatis tiap 45 dtk', { t: time }) : tr('Memuat harga…')
  return (
    <section className="hold" aria-labelledby="hold-h">
      <div className="hold-head">
        <div><h3 id="hold-h">{tr('Crypto & ETF')}</h3><small className={p.error ? 'warn' : ''}>{status}</small></div>
        <button className="btn primary sm" onClick={() => setModal({})}><Icon name="add" size={16} />{tr('Aset')}</button>
      </div>
      <PriceTicker keys={keys} quotes={p.quotes} />
      {hs.length > 0 && <div className="subtot"><span>{tr('Nilai pasar')}</span><b><Live value={total}>{rp(total)}</Live></b></div>}
      {sum && <div className="subtot hsum">
        <span>{tr('Modal')} <b>{rp(sum.cost)}</b></span>
        <span>{sum.rp >= 0 ? tr('Untung') : tr('Rugi')} <b className={'pnl' + dir(sum.rp)}>{sum.rp >= 0 ? '+' : '−'}{rp(Math.abs(sum.rp)).replace('- ', '')} ({fmtChange(sum.pct)})</b></span>
      </div>}
      {hs.map((h) => {
        const q = p.quotes[priceKey(h)]
        const val = q ? holdingValue(h.qty, q.price) : null
        const pnl = q ? holdingPnl(h.qty, q.price, h.avgCost) : null
        return (
          <div className="acc hrow" key={h.id}>
            <Mono h={h} />
            <div><b>{h.symbol} <span className="hname">{holdingName(h)}</span></b><small>{fmtQty(h.qty)} · {q ? <Live value={q.price}>{fmtPrice(q.price)}</Live> : tr('harga belum ada')}{q && <em className={'chg' + dir(q.change24h)}> {fmtChange(q.change24h)}</em>}</small></div>
            <div className="r">{val == null ? '–' : <Live value={val}>{rp(val)}</Live>}
              {pnl && <small className={'pnl' + dir(pnl.rp)}>{pnl.rp >= 0 ? '+' : '−'}{rp(Math.abs(pnl.rp)).replace('- ', '')} ({fmtChange(pnl.pct)})</small>}</div>
            <div className="rowact">
              <button title={tr('Ubah')} aria-label={tr('Ubah') + ' ' + h.symbol} onClick={() => setModal({ edit: h })}><Icon name="edit" size={17} /></button>
              <button title={tr('Hapus')} aria-label={tr('Hapus') + ' ' + h.symbol} onClick={() => { actions.deleteHolding(h.id); notify(tr('{s} dihapus', { s: h.symbol }), 'ok') }}><Icon name="trash" size={17} /></button>
            </div>
          </div>
        )
      })}
      {!hs.length && <div className="hint">{tr('Lacak kripto, ETF, dan saham dengan harga yang ikut diperbarui. Tidak memengaruhi saldo rekening.')}</div>}
      <div className="hint small">{tr('Harga bisa tertunda dan hanya perkiraan. Bukan saran investasi.')}</div>
      {modal && <HoldingModal edit={modal.edit} onClose={() => setModal(null)} />}
    </section>
  )
}

export function HoldingModal({ edit, onClose }: { edit?: Holding; onClose: () => void }) {
  const { actions, notify, user } = useApp()
  const [kind, setKind] = useState<HoldingKind>(edit?.kind ?? 'CRYPTO')
  const [symbol, setSymbol] = useState(edit?.symbol ?? '')
  const [name, setName] = useState(edit?.name ?? '')
  const [q, setQ] = useState('')
  const [qty, setQty] = useState(edit ? edit.qty.replace('.', ',') : '')
  const [avg, setAvg] = useState(edit?.avgCost ? formatAmountInput(String(edit.avgCost)) : '')
  const [error, setError] = useState('')
  const sym = normSymbol(symbol)
  const key = sym ? priceKey({ kind, symbol: sym }) : ''
  const p = usePrices(key ? [key] : [], user.demo)
  const quote = key ? p.quotes[key] : undefined
  const nq = normQty(qty)
  const value = quote && nq ? holdingValue(nq, quote.price) : null
  const list = POPULAR[kind].filter(([s, n]) => !q.trim() || s.toLowerCase().includes(q.trim().toLowerCase()) || n.toLowerCase().includes(q.trim().toLowerCase()))
  const save = () => {
    const r = actions.saveHolding({ kind, symbol, name, qty, avgCost: parseAmount(avg) }, edit?.id)
    if (!r.ok) return setError(r.message)
    notify(edit ? tr('Aset diperbarui') : tr('{s} ditambahkan', { s: sym ?? symbol }), 'ok')
    onClose()
  }
  return (
    <Modal title={edit ? tr('Ubah Aset') : tr('Tambah Aset')} sub={tr('Kripto, ETF, atau saham. Harga diperbarui otomatis.')} onClose={onClose} small>
      <Seg label={tr('Jenis aset')} value={kind} onChange={(k) => { setKind(k); if (!edit) { setSymbol(k === 'GOLD' ? 'XAU' : ''); setName('') } }} options={(['CRYPTO', 'ETF', 'STOCK', 'GOLD'] as const).map((k) => ({ v: k, label: tr(KIND_LABEL[k]) }))} />
      <div className="field"><div className="label" id="lbl-sym">{tr('Simbol')}</div>
        <input type="search" value={q} onChange={(e) => setQ(e.target.value.slice(0, 30))} placeholder={tr('Cari simbol populer…')} aria-label={tr('Cari simbol populer…')} style={{ marginBottom: 8 }} />
        <div className="catgrid symgrid" role="radiogroup" aria-labelledby="lbl-sym">
          {list.map(([s, n]) => <button key={s} type="button" role="radio" aria-checked={sym === s} className={sym === s ? 'on' : ''} onClick={() => { setSymbol(s); setName(n) }}><Mono h={{ kind, symbol: s }} size={30} /><span>{s}</span></button>)}
        </div>
      </div>
      <div className="field"><label htmlFor="hs">{tr('Atau ketik simbol')}</label><input id="hs" value={symbol} maxLength={20} onChange={(e) => setSymbol(e.target.value.toUpperCase())} placeholder={kind === 'STOCK' ? 'BBCA.JK / AAPL' : kind === 'ETF' ? 'SPY' : kind === 'GOLD' ? 'XAU' : 'BTC'} />
        <div className="hint" aria-live="polite">{!sym ? tr('Pilih atau ketik simbol.') : quote ? <>{tr('Harga live')}: <b><Live value={quote.price}>{fmtPrice(quote.price)}</Live></b> <em className={'chg' + dir(quote.change24h)}>{fmtChange(quote.change24h)}</em>{p.sample ? ' · ' + tr('contoh') : ''}</> : p.loading ? tr('Memuat harga…') : tr('Harga belum tersedia untuk simbol ini.')}</div></div>
      <div className="field"><label htmlFor="hn">{tr('Nama (opsional)')}</label><input id="hn" value={name} maxLength={60} onChange={(e) => setName(e.target.value)} /></div>
      <div className="field"><label htmlFor="hq">{kind === 'GOLD' ? tr('Jumlah gram') : tr('Jumlah unit')}</label><input id="hq" className="bigamt" inputMode="decimal" value={qty} onChange={(e) => setQty(e.target.value.replace(/[^0-9.,]/g, '').slice(0, 27))} placeholder={kind === 'GOLD' ? '1,5' : '0,0025'} />
        <div className="hint" aria-live="polite">{qty && !nq ? tr('Jumlah harus lebih dari 0 (maks. 10 angka desimal)') : value != null ? <>{tr('Nilai sekarang')}: <b>{rp(value)}</b></> : ' '}</div></div>
      <div className="field"><label htmlFor="ha">{tr('Harga beli rata-rata per unit (opsional)')}</label><input id="ha" inputMode="numeric" value={avg ? 'Rp ' + avg : ''} placeholder={tr('Rp 0')} onChange={(e) => setAvg(formatAmountInput(e.target.value))} /></div>
      {error && <div className="err" role="alert">{error}</div>}
      <div className="mfoot"><button className="btn ghost" onClick={onClose}>{tr('Batal')}</button><button className="btn primary" onClick={save}>{tr('Simpan')}</button></div>
    </Modal>
  )
}
