import React from 'react';
import { AbsoluteFill, Sequence, continueRender, delayRender, staticFile } from 'remotion';
import { S1Hook, S2Intro, S3Catat, S4Aset, S5Analisis, S6Batas, S7Widget, S8Sync, S9Defi, S10Aman, S11CTA } from './scenes';
import { C } from './theme';

// Font Inter dimuat dari public/fonts agar hasil render sama di komputer mana pun.
const fontHandle = delayRender('Memuat font Inter');
const WEIGHTS: [string, number][] = [['Regular', 400], ['Medium', 500], ['SemiBold', 600], ['Bold', 700], ['ExtraBold', 800], ['Black', 900]];
Promise.all(
  WEIGHTS.map(([name, weight]) =>
    new FontFace('DrackInter', `url(${staticFile(`fonts/Inter-${name}.otf`)}) format('opentype')`, { weight: String(weight) })
      .load()
      .then((f) => (document.fonts as unknown as { add: (f: FontFace) => void }).add(f)),
  ),
)
  .then(() => continueRender(fontHandle))
  .catch(() => continueRender(fontHandle));

/** Urutan adegan (frame @60 fps). Total 5400 frame = 90 detik. */
const SCENES: [React.FC, number][] = [
  [S1Hook, 300],      // 0:00 – 0:05  Hook
  [S2Intro, 300],     // 0:05 – 0:10  Perkenalan
  [S3Catat, 720],     // 0:10 – 0:22  Catat transaksi, kategori ketik sendiri
  [S4Aset, 540],      // 0:22 – 0:31  Rekening & kantong
  [S5Analisis, 600],  // 0:31 – 0:41  Analisis + AI Klepon
  [S6Batas, 480],     // 0:41 – 0:49  Batas pengeluaran & pengingat
  [S7Widget, 480],    // 0:49 – 0:57  Widget
  [S8Sync, 480],      // 0:57 – 1:05  HP ⇄ website, ekspor, cadangan
  [S9Defi, 660],      // 1:05 – 1:16  DeFi Wallet (EVM, Solana, Kaspa)
  [S10Aman, 480],     // 1:16 – 1:24  Keamanan
  [S11CTA, 360],      // 1:24 – 1:30  Ajakan download
];

export const TOTAL_FRAMES = SCENES.reduce((a, [, d]) => a + d, 0);

export const Promo: React.FC = () => {
  let from = 0;
  return (
    <AbsoluteFill style={{ background: C.bg }}>
      {SCENES.map(([Comp, dur], i) => {
        const seq = (
          <Sequence key={i} from={from} durationInFrames={dur} name={Comp.name}>
            <Comp />
          </Sequence>
        );
        from += dur;
        return seq;
      })}
    </AbsoluteFill>
  );
};
