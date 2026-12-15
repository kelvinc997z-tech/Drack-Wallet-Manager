import { useEffect, type ReactNode } from 'react'

/**
 * Kerangka bersama halaman informasi drack.site (keamanan, hapus akun, FAQ, izin, rilis, kontak).
 * Gaya mengikuti halaman Kebijakan Privasi dan Syarat & Ketentuan.
 */
export const COMPANY = 'PT DRACK THINGS INDONESIA'
export const CONTACT_EMAIL = 'support@drack.site'

export const S = {
  h2: { fontSize: 19, margin: '30px 0 8px' },
  h3: { fontSize: 16, margin: '18px 0 6px' },
  p: { color: 'var(--dim)', lineHeight: 1.7, margin: '0 0 10px' },
  li: { color: 'var(--dim)', lineHeight: 1.7, marginBottom: 6 },
} as const

/** Tautan halaman informasi, dipakai di kaki halaman dan footer landing. */
export const INFO_LINKS: [href: string, label: string][] = [
  ['/keamanan', 'Keamanan data'],
  ['/izin', 'Izin aplikasi'],
  ['/faq', 'Pertanyaan umum'],
  ['/rilis', 'Catatan rilis'],
  ['/hapus-akun', 'Hapus akun dan data'],
  ['/privasi', 'Kebijakan Privasi'],
  ['/syarat', 'Syarat & Ketentuan'],
  ['/kontak', 'Kontak'],
]

export function InfoPage({ title, intro, updated, children }: { title: string; intro: ReactNode; updated?: string; children: ReactNode }) {
  useEffect(() => { document.title = `${title} · DRACK Wallet` }, [title])
  return (
    <main style={{ minHeight: '100vh', padding: '32px 20px 64px' }}>
      <article style={{ maxWidth: 760, margin: '0 auto' }}>
        <a href="/" style={{ display: 'inline-flex', alignItems: 'center', gap: 10, color: 'var(--ink)', fontWeight: 700, textDecoration: 'none' }}>
          <img src="/logo.png" alt="" width={34} height={34} style={{ borderRadius: 9 }} />DRACK Wallet
        </a>
        <h1 style={{ fontSize: 30, margin: '26px 0 6px' }}>{title}</h1>
        <p style={S.p}>{intro}{updated ? ` Terakhir diperbarui ${updated}.` : ''}</p>
        {children}
        <nav aria-label="Halaman lain" style={{ marginTop: 44, paddingTop: 20, borderTop: '1px solid var(--line)', display: 'flex', flexWrap: 'wrap', gap: '8px 18px', fontSize: 14 }}>
          {INFO_LINKS.map(([href, label]) => <a key={href} href={href}>{label}</a>)}
        </nav>
        <p style={{ ...S.p, marginTop: 20 }}><a href="/">← Kembali ke beranda</a></p>
      </article>
    </main>
  )
}
