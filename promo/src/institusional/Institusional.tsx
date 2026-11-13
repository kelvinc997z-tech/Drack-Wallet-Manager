import React from 'react';
import { AbsoluteFill, Audio, Sequence, interpolate, staticFile } from 'remotion';
import '../Promo'; // memuat font Inter (efek samping) agar sama dengan komposisi lain
import { Sfx } from '../components';
import { P, ProScene } from '../pro';
import { SceneRunner } from './kit';
import { BrandScene, CloseScene, OpenScene, SC_ANALISIS, SC_ASET, SC_CATAT, SC_DIGITAL, SC_KEAMANAN, SC_PASANGAN, SC_SINKRON, SC_UTANG, SC_WEB, SC_WIDGET } from './scenes';
import vo from './vo-manifest.json';

const scene = (def: Parameters<typeof SceneRunner>[0]['def']) => () => <SceneRunner def={def} />;
const dur = (d: Parameters<typeof SceneRunner>[0]['def']) => d.beats.reduce((a, b) => a + b.dur, 0);
const wrap = (C: React.FC) => () => <ProScene><C /></ProScene>;

/** [id narasi, komponen, durasi frame @60 fps]. Total 5400 frame = 90,00 detik. */
const SCENES: [string, React.FC, number][] = [
  ['i01', wrap(OpenScene), 300],
  ['i02', wrap(BrandScene), 240],
  ['i03', scene(SC_CATAT), dur(SC_CATAT)],
  ['i04', scene(SC_ASET), dur(SC_ASET)],
  ['i05', scene(SC_ANALISIS), dur(SC_ANALISIS)],
  ['i06', scene(SC_UTANG), dur(SC_UTANG)],
  ['i07', scene(SC_PASANGAN), dur(SC_PASANGAN)],
  ['i08', scene(SC_DIGITAL), dur(SC_DIGITAL)],
  ['i09', scene(SC_KEAMANAN), dur(SC_KEAMANAN)],
  ['i10', scene(SC_SINKRON), dur(SC_SINKRON)],
  ['i11', scene(SC_WIDGET), dur(SC_WIDGET)],
  ['i12', scene(SC_WEB), dur(SC_WEB)],
  ['i13', wrap(CloseScene), 240],
];
export const INST_FRAMES = SCENES.reduce((a, [, , d]) => a + d, 0);

const VO = vo as { enabled: boolean; files: Record<string, string>; durations?: Record<string, number> };
const VO_OFFSET = 18;
const SPANS: [number, number][] = (() => {
  const s: [number, number][] = [];
  let at = 0;
  for (const [id, , d] of SCENES) {
    const x = VO.enabled && VO.files[id] ? VO.durations?.[id] ?? 0 : 0;
    if (x > 0) s.push([at + VO_OFFSET, at + VO_OFFSET + Math.round(x * 60)]);
    at += d;
  }
  return s;
})();

/** Musik 0,30 saat jeda, 0,12 saat narasi (transisi 14 frame); fade awal/akhir. */
const musicVolume = (f: number) => {
  let duck = 0;
  for (const [a, b] of SPANS) duck = Math.max(duck, interpolate(f, [a - 14, a, b, b + 14], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' }));
  const edge = interpolate(f, [0, 60, INST_FRAMES - 150, INST_FRAMES], [0, 1, 1, 0], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  return (0.3 - 0.18 * duck) * edge;
};

export const Institusional: React.FC = () => {
  let from = 0;
  return (
    <AbsoluteFill style={{ background: P.bg }}>
      <Audio src={staticFile('music/bed.mp3')} volume={musicVolume} />
      {SCENES.map(([id, Comp, d], i) => {
        const file = VO.enabled ? VO.files[id] : undefined;
        const el = (
          <Sequence key={id} from={from} durationInFrames={d} name={`${id}`}>
            <Comp />
            {i > 0 && <Sfx name="whoosh" at={0} volume={0.14} />}
            {i === 1 && <Sfx name="impact" at={10} volume={0.3} />}
            {i === SCENES.length - 1 && <Sfx name="riser" at={0} volume={0.2} />}
            {file && <Sequence from={VO_OFFSET} durationInFrames={d - VO_OFFSET} layout="none"><Audio src={staticFile(file)} /></Sequence>}
          </Sequence>
        );
        from += d;
        return el;
      })}
    </AbsoluteFill>
  );
};
