import { tr } from '../i18n'

/** Indikator langkah daftar, sama dengan aplikasi: Data Diri, Verifikasi, Selesai. */
export function SignUpSteps({ step }: { step: 0 | 1 | 2 }) {
  const labels = [tr('Data Diri'), tr('Verifikasi'), tr('Selesai')]
  return (
    <ol className="signup-steps" aria-label={tr('Langkah pendaftaran')}>
      {labels.map((l, i) => <li key={l} className={i < step ? 'done' : i === step ? 'on' : ''} aria-current={i === step ? 'step' : undefined}><span>{i < step ? '✓' : i + 1}</span>{l}</li>)}
    </ol>
  )
}
