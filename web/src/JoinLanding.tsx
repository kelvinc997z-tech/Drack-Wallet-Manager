import { useState } from 'react'
import { tr } from './i18n'

/**
 * Halaman tautan undangan ruang pasangan: https://drack.site/join?code=DW-XXXXXXXX
 * Kode divalidasi formatnya (DW- + 8 karakter) sebelum ditampilkan; tidak ada data yang dikirim ke server.
 */
export default function JoinLanding() {
  const raw = (new URLSearchParams(location.search).get('code') ?? '').trim().toUpperCase()
  const code = /^DW-[A-Z0-9]{4,12}$/.test(raw) ? raw : null
  const [copied, setCopied] = useState(false)
  const copy = async () => {
    if (!code) return
    try { await navigator.clipboard.writeText(code); setCopied(true); setTimeout(() => setCopied(false), 1800) } catch { /* abaikan */ }
  }
  return (
    <main style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 24 }}>
      <section style={{ width: '100%', maxWidth: 440, background: 'var(--card)', border: '1px solid var(--line)', borderRadius: 24, padding: 32, textAlign: 'center' }}>
        <img src="/logo.png" alt={tr('DRACK Wallet')} width={72} height={72} style={{ borderRadius: 18 }} />
        <h1 style={{ fontSize: 24, margin: '18px 0 6px' }}>{tr('Undangan Ruang Pasangan')}</h1>
        {code ? (
          <>
            <p style={{ color: 'var(--dim)', fontSize: 14, lineHeight: 1.5, margin: 0 }}>{tr('Anda diundang mengelola keuangan bersama di DRACK Wallet. Gunakan kode berikut:')}</p>
            <div style={{ margin: '22px 0', padding: '16px 12px', borderRadius: 16, border: '1px dashed var(--line2)', fontSize: 28, fontWeight: 800, letterSpacing: 3 }}>{code}</div>
            <a className="btn primary" href={`/app?join=${code}#couple`} onClick={() => sessionStorage.setItem('drack_join_code', code)} style={{ justifyContent: 'center', width: '100%', marginBottom: 10 }}>{tr('Gabung lewat web')}</a>
            <button className="btn ghost" onClick={copy} style={{ justifyContent: 'center', width: '100%' }}>{copied ? tr('Kode disalin') : tr('Salin kode')}</button>
            <ol style={{ textAlign: 'left', color: 'var(--dim)', fontSize: 14, lineHeight: 1.7, margin: '22px 0 0', paddingLeft: 20 }}>
              <li>{tr('Buka aplikasi DRACK Wallet dan masuk dengan akun Anda.')}</li>
              <li>{tr('Buka menu')} <b style={{ color: 'var(--ink)' }}>{tr('Ruang Pasangan')}</b> → <b style={{ color: 'var(--ink)' }}>{tr('Gabung')}</b>.</li>
              <li>{tr('Tempel kode di atas, lalu konfirmasi.')}</li>
            </ol>
          </>
        ) : (
          <p style={{ color: 'var(--dim)', fontSize: 14 }}>{tr('Tautan undangan tidak valid atau sudah tidak lengkap. Minta pasangan Anda mengirim ulang tautannya.')}</p>
        )}
        <a href="/app" style={{ display: 'inline-block', marginTop: 24, fontSize: 14 }}>{tr('Buka dasbor DRACK Wallet')}</a>
      </section>
    </main>
  )
}
