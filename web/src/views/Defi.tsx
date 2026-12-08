import { useState } from 'react'
import { useApp } from '../ctx'
import { supabase as db } from '../supabase'
import { Icon } from '../icons'
import { rp } from '../format'
import { CardHead, PageHead } from '../components/ui'
import { addressOf, CHAINS, formatUnits, toNumber, useDefi, type Chain } from '../data/defi'
import { tr } from '../i18n'

const short = (a: string) => (a.length > 20 ? `${a.slice(0, a.startsWith('kaspa:') ? 12 : 6)}…${a.slice(-6)}` : a)
const HIDDEN = '••••••'

export function Defi() {
  const { user, notify } = useApp()
  const s = useDefi(db, user.uid, user.demo)
  const [hide, setHide] = useState(() => localStorage.getItem('drack_defi_hide') === '1')
  const toggleHide = () => { localStorage.setItem('drack_defi_hide', hide ? '0' : '1'); setHide(!hide) }

  const copy = async (a: string, label: string) => {
    try { await navigator.clipboard.writeText(a); notify(tr('Alamat {label} disalin', { label }), 'ok') } catch { notify(tr('Gagal menyalin alamat'), 'err') }
  }
  const idrOf = (c: Chain) => {
    const b = s.balances[c.id], p = s.prices[c.cg]
    return b == null || p == null ? null : toNumber(b, c.decimals) * p
  }
  const parts = CHAINS.map(idrOf).filter((v): v is number => v != null)
  const total = parts.length ? parts.reduce((x, y) => x + y, 0) : null

  if (!s.loaded) return <div className="empty loading" role="status"><span className="spinner lg" />{tr('Memuat DeFi Wallet…')}</div>

  const header = (
    <PageHead title={tr('DeFi Wallet')} sub={tr('Mode pantau · alamat publik dari aplikasi DRACK di ponsel Anda')}>
      {s.addresses && (<>
        <button className="btn ghost" onClick={toggleHide} aria-label={hide ? tr('Tampilkan saldo') : tr('Sembunyikan saldo')}><Icon name="visibility" />{hide ? tr('Tampilkan') : tr('Sembunyikan')}</button>
        <button className="btn ghost" onClick={s.refresh} disabled={s.loading} id="btn-defi-refresh">{s.loading ? <span className="spinner" /> : <Icon name="cloud" />}{tr('Muat ulang')}</button>
      </>)}
    </PageHead>
  )

  if (!s.addresses) {
    return (
      <>
        {header}
        <div className="card defi-empty">
          <div className="ei"><Icon name="wallet" size={26} /></div>
          <h3>{tr('DeFi Wallet belum terhubung ke akun ini')}</h3>
          <p className="muted">{user.demo ? tr('Mode demo tidak memiliki dompet kripto.') : tr('Alamat dompet akan muncul otomatis setelah langkah berikut.')}</p>
          <ol className="defi-steps">
            <li>{tr('Buka aplikasi')} <b>{tr('DRACK Wallet')}</b> {tr('di ponsel Android dan masuk dengan akun')} <b>{user.email ?? tr('yang sama')}</b>.</li>
            <li>{tr('Buka menu')} <b>{tr('DeFi Wallet')}</b>{tr(', lalu buat dompet baru atau impor frasa pemulihan.')}</li>
            <li>{tr('Alamat publik (EVM, Solana, Kaspa) tersinkron ke akun Anda dan tampil di sini.')}</li>
          </ol>
          <div className="defi-safe"><Icon name="lock" size={16} />{tr('Frasa pemulihan & kunci privat tidak pernah meninggalkan ponsel Anda.')}</div>
        </div>
      </>
    )
  }

  const a = s.addresses
  const addrRows: [string, string | undefined, string][] = [
    ['EVM', a.evm, 'Ethereum · Base · Arbitrum · Optimism · Polygon · BNB Chain'],
    ['Solana', a.sol, 'Solana Mainnet'],
    ['Kaspa', a.kaspa[0], a.kaspa.length > 1 ? tr('Alamat utama · {n} alamat dipantau', { n: a.kaspa.length }) : tr('Alamat utama')],
    ['Bitcoin', a.btc, 'Bitcoin Mainnet (SegWit)'],
    ['TRON', a.trx, 'TRON Mainnet'],
    ['XRP Ledger', a.xrp, 'XRP Ledger Mainnet'],
  ]

  return (
    <>
      {header}
      <div className="grid defi">
        <div className="card hero c7 defi-hero">
          <div className="hero-top">
            <span className="lbl">{tr('Total aset digital (perkiraan)')}</span>
            <span className="chip"><Icon name="visibility" size={14} />{tr('Hanya pantau')}</span>
          </div>
          <div className="bal" data-testid="defi-total">{hide ? 'Rp ' + HIDDEN : total == null ? (s.loading ? tr('Memuat…') : '-') : rp(Math.round(total))}</div>
          <div className="lbl">{tr('Harga CoinGecko dalam Rupiah')}{s.lastRefresh ? ' · diperbarui ' + new Date(s.lastRefresh).toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' }) : ''}</div>
          <div className="defi-hero-note"><Icon name="lock" size={16} />{tr('Untuk mengirim aset, gunakan aplikasi DRACK di ponsel. Kunci privat tidak pernah ada di web.')}</div>
        </div>

        <div className="card c5">
          <CardHead icon={<Icon name="wallet" />} title={tr('Alamat penerima')} sub={tr('Bagikan untuk menerima aset')} />
          <div className="defi-addrs">
            {addrRows.map(([label, addr, sub]) => (
              <div className="defi-addr" key={label}>
                <div>
                  <b>{label}</b><small>{sub}</small>
                  <code title={addr}>{addr ? short(addr) : tr('Belum dibuat di aplikasi HP')}</code>
                </div>
                {addr && <button className="btn ghost sm" onClick={() => copy(addr, label)} aria-label={'Salin alamat ' + label}>{tr('Salin')}</button>}
              </div>
            ))}
          </div>
        </div>

        <div className="card c12">
          <CardHead icon={<Icon name="chart" />} title={tr('Saldo per jaringan')} sub={tr('Dibaca langsung dari jaringan blockchain publik')} />
          <div className="defi-nets">
            {CHAINS.map((c) => {
              const addr = addressOf(a, c)
              const b = s.balances[c.id]
              const idr = idrOf(c)
              return (
                <div className="defi-net" key={c.id}>
                  <img src={c.logo} alt="" width={36} height={36} />
                  <div className="defi-net-name"><b>{c.name}</b><small>{c.symbol}</small></div>
                  <div className="defi-net-bal">
                    {!addr ? <small className="muted">{tr('Alamat belum ada')}</small>
                      : s.errors[c.id] ? <small className="neg">{s.errors[c.id]}</small>
                        : b == null ? <small className="muted">{tr('Memuat…')}</small>
                          : <><b>{hide ? HIDDEN : formatUnits(b, c.decimals)} {c.symbol}</b><small className="muted">{hide ? '' : idr != null ? '≈ ' + rp(Math.round(idr)) : ''}</small></>}
                  </div>
                  {addr && <a className="btn ghost sm" href={c.explorer(addr)} target="_blank" rel="noopener noreferrer">{tr('Explorer')}<Icon name="chevron" size={14} /></a>}
                </div>
              )
            })}
          </div>
          <div className="notice">{tr('Aset kripto bernilai fluktuatif. Nilai Rupiah adalah perkiraan. Saldo token selain koin utama jaringan ditampilkan di aplikasi HP.')}</div>
        </div>
      </div>
    </>
  )
}
