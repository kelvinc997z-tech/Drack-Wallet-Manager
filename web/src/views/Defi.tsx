import { useState } from 'react'
import { useApp } from '../ctx'
import { db } from '../firebase'
import { Icon } from '../icons'
import { rp } from '../format'
import { addressOf, CHAINS, formatUnits, toNumber, useDefi, type Chain } from '../data/defi'

const short = (a: string) => (a.length > 20 ? `${a.slice(0, a.startsWith('kaspa:') ? 12 : 6)}…${a.slice(-6)}` : a)
const HIDDEN = '••••••'

export function Defi() {
  const { user, notify } = useApp()
  const s = useDefi(db, user.uid, user.demo)
  const [hide, setHide] = useState(() => localStorage.getItem('drack_defi_hide') === '1')
  const toggleHide = () => { localStorage.setItem('drack_defi_hide', hide ? '0' : '1'); setHide(!hide) }

  const copy = async (a: string, label: string) => {
    try { await navigator.clipboard.writeText(a); notify(`Alamat ${label} disalin`, 'ok') } catch { notify('Gagal menyalin alamat', 'err') }
  }
  const idrOf = (c: Chain) => {
    const b = s.balances[c.id], p = s.prices[c.cg]
    return b == null || p == null ? null : toNumber(b, c.decimals) * p
  }
  const parts = CHAINS.map(idrOf).filter((v): v is number => v != null)
  const total = parts.length ? parts.reduce((x, y) => x + y, 0) : null

  if (!s.loaded) return <div className="empty"><span className="spinner" style={{ margin: '0 auto 12px', display: 'block', borderColor: 'var(--line2)', borderTopColor: 'var(--sky)' }} />Memuat DeFi Wallet…</div>

  const header = (
    <div className="title-row">
      <div><h1>DeFi Wallet</h1><div className="sub">Mode pantau · alamat publik dari aplikasi DRACK di ponsel Anda</div></div>
      {s.addresses && (
        <div style={{ display: 'flex', gap: 10 }}>
          <button className="btn ghost" onClick={toggleHide} aria-label={hide ? 'Tampilkan saldo' : 'Sembunyikan saldo'}><Icon name="visibility" />{hide ? 'Tampilkan' : 'Sembunyikan'}</button>
          <button className="btn ghost" onClick={s.refresh} disabled={s.loading} id="btn-defi-refresh">{s.loading ? <span className="spinner" style={{ borderColor: 'var(--line2)', borderTopColor: 'var(--sky)' }} /> : <Icon name="cloud" />}Muat ulang</button>
        </div>
      )}
    </div>
  )

  if (!s.addresses) {
    return (
      <>
        {header}
        <div className="card defi-empty">
          <div className="defi-empty-ic"><Icon name="wallet" size={30} color="var(--sky)" /></div>
          <h3>DeFi Wallet belum terhubung ke akun ini</h3>
          <p className="muted">{user.demo ? 'Mode demo tidak memiliki dompet kripto.' : 'Alamat dompet akan muncul otomatis setelah langkah berikut.'}</p>
          <ol className="defi-steps">
            <li>Buka aplikasi <b>DRACK Wallet</b> di ponsel Android dan masuk dengan akun <b>{user.email ?? 'yang sama'}</b>.</li>
            <li>Buka menu <b>DeFi Wallet</b>, lalu buat dompet baru atau impor frasa pemulihan.</li>
            <li>Alamat publik (EVM, Solana, Kaspa) tersinkron ke akun Anda dan tampil di sini.</li>
          </ol>
          <div className="defi-safe"><Icon name="lock" size={16} />Frasa pemulihan &amp; kunci privat tidak pernah meninggalkan ponsel Anda.</div>
        </div>
      </>
    )
  }

  const a = s.addresses
  const addrRows: [string, string | undefined, string][] = [
    ['EVM', a.evm, 'Ethereum · Base · Arbitrum · Optimism · Polygon · BNB Chain'],
    ['Solana', a.sol, 'Solana Mainnet'],
    ['Kaspa', a.kaspa[0], a.kaspa.length > 1 ? `Alamat utama · ${a.kaspa.length} alamat dipantau` : 'Alamat utama'],
  ]

  return (
    <>
      {header}
      <div className="grid">
        <div className="card hero c7 defi-hero">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
            <span className="lbl">Total aset digital (perkiraan)</span>
            <span className="chip"><Icon name="visibility" color="#fff" size={14} />Hanya pantau</span>
          </div>
          <div className="bal" data-testid="defi-total">{hide ? 'Rp ' + HIDDEN : total == null ? (s.loading ? 'Memuat…' : '—') : rp(Math.round(total))}</div>
          <div className="lbl">Harga CoinGecko dalam Rupiah{s.lastRefresh ? ' · diperbarui ' + new Date(s.lastRefresh).toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' }) : ''}</div>
          <div className="defi-hero-note"><Icon name="lock" color="#fff" size={16} />Untuk mengirim aset, gunakan aplikasi DRACK di ponsel. Kunci privat tidak pernah ada di web.</div>
        </div>

        <div className="card c5">
          <div className="hd"><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="wallet" color="var(--sky)" /></div><div><h3>Alamat penerima</h3><div className="muted">Bagikan untuk menerima aset</div></div></div>
          <div className="defi-addrs">
            {addrRows.map(([label, addr, sub]) => (
              <div className="defi-addr" key={label}>
                <div style={{ minWidth: 0, flex: 1 }}>
                  <b>{label}</b><small>{sub}</small>
                  <code title={addr}>{addr ? short(addr) : 'Belum dibuat di aplikasi HP'}</code>
                </div>
                {addr && <button className="btn ghost sm" onClick={() => copy(addr, label)} aria-label={'Salin alamat ' + label}>Salin</button>}
              </div>
            ))}
          </div>
        </div>

        <div className="card c12">
          <div className="hd"><div className="ico" style={{ background: 'rgba(138,180,248,.14)' }}><Icon name="chart" color="var(--sky)" /></div><div><h3>Saldo per jaringan</h3><div className="muted">Dibaca langsung dari jaringan blockchain publik</div></div></div>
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
                    {!addr ? <small className="muted">Alamat belum ada</small>
                      : s.errors[c.id] ? <small style={{ color: 'var(--coral)' }}>{s.errors[c.id]}</small>
                        : b == null ? <small className="muted">Memuat…</small>
                          : <><b>{hide ? HIDDEN : formatUnits(b, c.decimals)} {c.symbol}</b><small className="muted">{hide ? '' : idr != null ? '≈ ' + rp(Math.round(idr)) : ''}</small></>}
                  </div>
                  {addr && <a className="btn ghost sm" href={c.explorer(addr)} target="_blank" rel="noopener noreferrer">Explorer<Icon name="chevron" size={14} /></a>}
                </div>
              )
            })}
          </div>
          <div className="notice">Aset kripto bernilai fluktuatif. Nilai Rupiah adalah perkiraan. Saldo token selain koin utama jaringan ditampilkan di aplikasi HP.</div>
        </div>
      </div>
    </>
  )
}
