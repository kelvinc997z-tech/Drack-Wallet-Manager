import React from 'react';
import { AbsoluteFill, Audio, Sequence, continueRender, delayRender, interpolate, staticFile } from 'remotion';
import { Sfx } from './components';
import { P01Open, P02Brand, P03Record, P04Assets, P05Insight, P06Budget, P07Theme, P08Widgets, P09Sync, P10Digital, P11Security, P12Close } from './scenesPro';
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
  ['s01', P01Open, 300],      // 0:00 – 0:05  Pembuka
  ['s02', P02Brand, 300],     // 0:05 – 0:10  Merek
  ['s03', P03Record, 660],    // 0:10 – 0:21  Pencatatan
  ['s04', P04Assets, 480],    // 0:21 – 0:29  Aset (rekening & kantong)
  ['s05', P05Insight, 540],   // 0:29 – 0:38  Analisis + AI Klepon
  ['s06', P06Budget, 480],    // 0:38 – 0:46  Anggaran & pengingat
  ['s07', P07Theme, 240],     // 0:46 – 0:50  Mode terang & gelap
  ['s08', P08Widgets, 480],   // 0:50 – 0:58  Widget
  ['s09', P09Sync, 480],      // 0:58 – 1:06  Sinkronisasi, ekspor, cadangan
  ['s10', P10Digital, 600],   // 1:06 – 1:16  Aset digital (EVM, Solana, Kaspa)
  ['s11', P11Security, 480],  // 1:16 – 1:24  Keamanan
  ['s12', P12Close, 360],     // 1:24 – 1:30  Penutup
];

export const TOTAL_FRAMES = SCENES.reduce((a, [, , d]) => a + d, 0);

const VO = vo as { enabled: boolean; files: Record<string, string>; durations?: Record<string, number> };
const VO_OFFSET = 15; // narasi mulai 0,25 dtk setelah adegan masuk

/** Rentang frame saat narasi berbicara (untuk merendahkan musik). */
const VO_SPANS: [number, number][] = (() => {
  const spans: [number, number][] = [];
  let at = 0;
  for (const [id, , dur] of SCENES) {
    const d = VO.enabled && VO.files[id] ? VO.durations?.[id] ?? dur / 60 : 0;
    if (d > 0) spans.push([at + VO_OFFSET, at + VO_OFFSET + Math.round(d * 60)]);
    at += dur;
  }
  return spans;
})();

/** Volume musik: 0,30 saat jeda, 0,11 saat narasi (transisi halus 14 frame), fade di awal & akhir. */
const musicVolume = (f: number) => {
  let duck = 0;
  for (const [a, b] of VO_SPANS) {
    duck = Math.max(duck, interpolate(f, [a - 14, a, b, b + 14], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' }));
  }
  const edge = interpolate(f, [0, 60, TOTAL_FRAMES - 120, TOTAL_FRAMES], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  return (0.3 - 0.19 * duck) * edge;
};

export const Promo: React.FC = () => {
  let from = 0;
  return (
    <AbsoluteFill style={{ background: C.bg }}>
      <Audio src={staticFile('music/bed.mp3')} volume={musicVolume} />
      {SCENES.map(([id, Comp, dur], i) => {
        const voFile = VO.enabled ? VO.files[id] : undefined;
        const seq = (
          <Sequence key={id} from={from} durationInFrames={dur} name={`${id} ${Comp.name}`}>
            <Comp />
            {/* transisi halus antar-adegan */}
            {i > 0 && <Sfx name="whoosh" at={0} volume={0.16} />}
            {voFile && (
              <Sequence from={VO_OFFSET} durationInFrames={dur - VO_OFFSET} layout="none">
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
