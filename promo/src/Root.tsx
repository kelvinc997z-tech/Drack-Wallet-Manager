import { Composition } from 'remotion';
import { Promo, TOTAL_FRAMES } from './Promo';
import { Reel, REEL_FRAMES } from './reel/Reel';
import { Institusional, INST_FRAMES } from './institusional/Institusional';

/** Video promosi TikTok DRACK Wallet: 1080×1920 (9:16), 60 fps, 90 detik. */
export const Root: React.FC = () => (
  <>
    <Composition id="DrackPromo" component={Promo} durationInFrames={TOTAL_FRAMES} fps={60} width={1080} height={1920} />
    {/* Reel 60 dtk: efek institusional, voice over perempuan */}
    <Composition id="DrackReel" component={Reel} durationInFrames={REEL_FRAMES} fps={60} width={1080} height={1920} />
    {/* Promo institusional 90 dtk dengan seluruh fitur (storyboard: STORYBOARD-INSTITUSIONAL-90S.md) */}
    <Composition id="DrackInstitusional" component={Institusional} durationInFrames={INST_FRAMES} fps={60} width={1080} height={1920} />
  </>
);
