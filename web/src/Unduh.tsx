/** Halaman unduh APK: https://drack.site/unduh. Data dari https://dl.drack.site/latest.json (ditulis workflow "Rilis APK"). */
import { useEffect, useState } from 'react'

const HOST = 'https://dl.drack.site/'
type Rel = { version: string; sha256: string; certSha256: string; size: number; date: string; url: string }

/** Terima rilis hanya bila bentuknya benar dan URL-nya di host unduhan kita (cegah tautan sembarang). */
export function parseRelease(j: unknown): Rel | null {
  const r = j as Partial<Rel> | null
  if (!r || typeof r !== 'object') return null
  const hex = /^[0-9a-fA-F]{64}$/
  if (typeof r.version !== 'string' || !/^\d+\.\d+\.\d+$/.test(r.version)) return null
  if (typeof r.sha256 !== 'string' || !hex.test(r.sha256)) return null
  if (typeof r.certSha256 !== 'string' || !hex.test(r.certSha256.replace(/:/g, ''))) return null
  if (typeof r.url !== 'string' || !r.url.startsWith(HOST)) return null
  if (typeof r.size !== 'number' || typeof r.date !== 'string') return null
  return r as Rel
}

const S = { h2: { fontSize: 19, margin: '30px 0 8px' }, p: { color: 'var(--dim)', lineHeight: 1.7, margin: '0 0 10px' }, li: { color: 'var(--dim)', lineHeight: 1.7, marginBottom: 6 }, code: { display: 'block', overflowX: 'auto' as const, padding: 12, borderRadius: 8, background: 'rgba(127,127,127,.12)', fontSize: 13, wordBreak: 'break-all' as const, whiteSpace: 'pre-wrap' as const } }

export default function Unduh() {
  const [rel, setRel] = useState<Rel | null | undefined>(undefined)
  useEffect(() => {
    fetch(HOST + 'latest.json', { cache: 'no-store' }).then((r) => (r.ok ? r.json() : null)).then((j) => setRel(parseRelease(j))).catch(() => setRel(null))
  }, [])

  return (
    <main style={{ minHeight: '100vh', padding: '32px 20px 64px' }}>
      <article style={{ maxWidth: 760, margin: '0 auto' }}>
        <a href="/" style={{ display: 'inline-flex', alignItems: 'center', gap: 10, color: 'var(--ink)', fontWeight: 700, textDecoration: 'none' }}>
          <img src="/logo.png" alt="" width={34} height={34} style={{ borderRadius: 9 }} />DRACK Wallet
        </a>
        <h1 style={{ fontSize: 30, margin: '26px 0 6px' }}>Unduh aplikasi Android</h1>
        <p style={S.p}>Unduh hanya dari drack.site. Periksa hash dan sidik jari di bawah sebelum memasang.</p>

        {rel === undefined && <p style={S.p}>Memuat…</p>}
        {rel === null && <p style={S.p}><b>Belum tersedia.</b> Berkas rilis belum dipublikasikan atau tidak bisa dimuat. Coba lagi nanti.</p>}
        {rel && (
          <>
            <p><a href={rel.url} download="drack-wallet.apk" rel="noopener" style={{ display: 'inline-block', padding: '12px 22px', borderRadius: 10, background: 'var(--accent, #2563eb)', color: '#fff', fontWeight: 700, textDecoration: 'none' }}>Unduh APK v{rel.version}</a></p>
            <p style={S.p}>Versi {rel.version} · {(rel.size / 1048576).toFixed(1)} MB · dirilis {rel.date}</p>
            <h2 style={S.h2}>Sidik jari rilis</h2>
            <p style={S.p}>SHA-256 berkas APK:</p>
            <code style={S.code}>{rel.sha256}</code>
            <p style={{ ...S.p, marginTop: 10 }}>SHA-256 sertifikat penandatangan (harus sama untuk semua rilis DRACK):</p>
            <code style={S.code}>{rel.certSha256}</code>
          </>
        )}

        <h2 style={S.h2}>Cara memverifikasi</h2>
        <code style={S.code}>sha256sum drack-wallet.apk{'\n'}apksigner verify --print-certs drack-wallet.apk</code>
        <p style={{ ...S.p, marginTop: 10 }}>Nilai pertama harus sama dengan hash berkas, nilai kedua dengan sidik jari sertifikat. Bila berbeda, jangan pasang.</p>

        <h2 style={S.h2}>Cara memasang</h2>
        <ol>
          <li style={S.li}>Buka berkas APK dari browser atau pengelola berkas. Android akan meminta izin "pasang aplikasi dari sumber ini". Izinkan hanya untuk browser yang Anda pakai.</li>
          <li style={S.li}>Bila Play Protect memperingatkan aplikasi belum dikenal, itu karena aplikasi belum lewat Google Play. Pilih "Detail" lalu "Tetap pasang" hanya jika hash di atas cocok.</li>
          <li style={S.li}>Setelah selesai, cabut izin "pasang aplikasi tidak dikenal" dari browser tadi di Pengaturan.</li>
        </ol>
        <p style={S.p}>Pembaruan manual: unduh versi baru dari halaman ini dan pasang di atas yang lama; data tetap ada karena tanda tangannya sama.</p>
        <p style={S.p}>Butuh bantuan? Hubungi <a href="mailto:support@drack.site">support@drack.site</a>.</p>
      </article>
    </main>
  )
}
