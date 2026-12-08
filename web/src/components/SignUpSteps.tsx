import { tr } from '../i18n'

/** Indikator langkah daftar, sama dengan aplikasi: Data Diri, Verifikasi, Selesai. */
export function SignUpSteps({ step, done = false }: { step: 0 | 1 | 2; done?: boolean }) {
  const labels = [tr('Data Diri'), tr('Verifikasi'), tr('Selesai')]
  return (
    <ol className="signup-steps" aria-label={tr('Langkah pendaftaran')}>
      {labels.map((l, i) => <li key={l} className={i < step || done ? 'done' : i === step ? 'on' : ''} aria-current={i === step && !done ? 'step' : undefined}><span>{i < step || done ? '✓' : i + 1}</span>{l}</li>)}
    </ol>
  )
}
