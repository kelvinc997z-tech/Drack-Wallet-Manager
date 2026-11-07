import React from 'react';
import { AbsoluteFill, Audio, Sequence, continueRender, delayRender, staticFile } from 'remotion';
import { Sfx } from './components';
import { S1Hook, S2Intro, S3Catat, S4Aset, S5Analisis, S6Batas, SLight, S7Widget, S8Sync, S9Defi, S10Aman, S11CTA } from './scenes';
import vo from './vo-manifest.json';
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

/** Urutan adegan (frame @60 fps). Total 5400 frame = 90 detik. id = nama file voice over (public/vo/<id>.mp3). */
const SCENES: [string, React.FC, number][] = [
  ['s01', S1Hook, 300],      // 0:00 – 0:05  Hook
  ['s02', S2Intro, 300],     // 0:05 – 0:10  Perkenalan
  ['s03', S3Catat, 660],     // 0:10 – 0:21  Catat transaksi, kategori ketik sendiri
  ['s04', S4Aset, 480],      // 0:21 – 0:29  Rekening & kantong
  ['s05', S5Analisis, 540],  // 0:29 – 0:38  Analisis + AI Klepon
  ['s06', S6Batas, 480],     // 0:38 – 0:46  Batas pengeluaran & pengingat
  ['s07', SLight, 240],      // 0:46 – 0:50  Mode siang & malam
  ['s08', S7Widget, 480],    // 0:50 – 0:58  Widget
  ['s09', S8Sync, 480],      // 0:58 – 1:06  HP ⇄ website, ekspor, cadangan
  ['s10', S9Defi, 600],      // 1:06 – 1:16  DeFi Wallet (EVM, Solana, Kaspa)
  ['s11', S10Aman, 480],     // 1:16 – 1:24  Keamanan
  ['s12', S11CTA, 360],      // 1:24 – 1:30  Ajakan download
];

export const TOTAL_FRAMES = SCENES.reduce((a, [, , d]) => a + d, 0);

const VO = vo as { enabled: boolean; files: Record<string, string> };

export const Promo: React.FC = () => {
  let from = 0;
  return (
    <AbsoluteFill style={{ background: C.bg }}>
      {SCENES.map(([id, Comp, dur], i) => {
        const voFile = VO.enabled ? VO.files[id] : undefined;
        const seq = (
          <Sequence key={id} from={from} durationInFrames={dur} name={`${id} ${Comp.name}`}>
            <Comp />
            {/* whoosh di setiap pergantian adegan */}
            {i > 0 && <Sfx name="whoosh" at={0} volume={0.35} />}
            {/* voice over adegan (dibuat oleh tools/make_vo.py), mulai 0,25 dtk setelah adegan masuk */}
            {voFile && (
              <Sequence from={15} durationInFrames={dur - 15} layout="none">
                <Audio src={staticFile(voFile)} volume={1} />
              </Sequence>
            )}
          </Sequence>
        );
        from += dur;
        return seq;
      })}
    </AbsoluteFill>
  );
};
