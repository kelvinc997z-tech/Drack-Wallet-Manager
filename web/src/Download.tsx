import { tr } from './i18n'
import './download.css'

const apk = {
  filename: 'DraackWalletManager.apk',
  version: import.meta.env.VITE_APK_VERSION?.trim(),
  sha256: import.meta.env.VITE_APK_SHA256?.trim(),
  url: import.meta.env.VITE_APK_DOWNLOAD_URL?.trim(),
}

export default function Download() {
  const ready = apk.url?.startsWith('https://') && apk.version && /^[a-f0-9]{64}$/i.test(apk.sha256 ?? '')
  return (
    <main className="download-page">
      <a className="download-brand" href="/">
        <img src="/logo.png" alt="" width={34} height={34} />
        DRACK Wallet
      </a>
      <article className="card download-card">
        <h1>{tr('Unduh DRACK Wallet untuk Android')}</h1>
        {ready ? (
          <>
            <p className="download-meta">Android · APK · v{apk.version}</p>
            <a className="btn primary" href={apk.url}>{tr('Unduh APK')}</a>
            <dl className="download-details">
              <dt>{tr('Nama file')}</dt>
              <dd>{apk.filename}</dd>
              <dt>SHA-256</dt>
              <dd><code>{apk.sha256}</code></dd>
            </dl>
          </>
        ) : <p className="download-meta" role="status">{tr('Unduhan publik sedang disiapkan.')}</p>}
      </article>
    </main>
  )
}
