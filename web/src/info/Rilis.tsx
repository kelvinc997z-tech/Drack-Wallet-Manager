import { InfoPage, S } from './layout'
import { RELEASES } from './releases'

export default function Rilis() {
  return (
    <InfoPage
      title="Catatan rilis"
      intro="Perubahan di aplikasi Android DRACK Wallet, dari yang terbaru. Daftar yang sama muncul sekali di aplikasi setelah Anda memperbaruinya."
    >
      {RELEASES.map(r => (
        <section key={r.version} id={`v${r.version}`}>
          <h2 style={S.h2}>{r.version} <span style={{ fontSize: 14, fontWeight: 400, color: 'var(--dim)' }}>· {r.date}</span></h2>
          <ul>{r.notes.map(n => <li key={n} style={S.li}>{n}</li>)}</ul>
        </section>
      ))}
      <p style={{ ...S.p, marginTop: 28 }}>Perbaikan kecil dan versi yang lebih lama tidak dicantumkan di sini.</p>
    </InfoPage>
  )
}
