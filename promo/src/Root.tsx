import { Composition } from 'remotion';
import { Promo, TOTAL_FRAMES } from './Promo';
import { Reel, REEL_FRAMES } from './reel/Reel';
import { Institusional, INST_FRAMES } from './institusional/Institusional';
import { WebReel, WEB_REEL_FRAMES } from './web/WebReel';
import { Story, STORY_FRAMES } from './story/Story';
import { TikTokAE, TIKTOK_AE_FRAMES } from './tiktok/TikTokAE';

/** Video promosi TikTok DRACK Wallet: 1080×1920 (9:16), 60 fps, 90 detik. */
export const Root: React.FC = () => (
  <>
    <Composition id="DrackPromo" component={Promo} durationInFrames={TOTAL_FRAMES} fps={60} width={1080} height={1920} />
    {/* Reel 60 dtk: efek institusional, voice over perempuan */}
    <Composition id="DrackReel" component={Reel} durationInFrames={REEL_FRAMES} fps={60} width={1080} height={1920} />
    {/* Promo institusional 90 dtk dengan seluruh fitur (storyboard: STORYBOARD-INSTITUSIONAL-90S.md) */}
    <Composition id="DrackInstitusional" component={Institusional} durationInFrames={INST_FRAMES} fps={60} width={1080} height={1920} />
    {/* Reel 90 dtk untuk web drack.site, tanpa VO (storyboard: STORYBOARD-WEB-REEL-90S.md) */}
    <Composition id="DrackWebReel" component={WebReel} durationInFrames={WEB_REEL_FRAMES} fps={60} width={1080} height={1920} />
    {/* Promo 60 dtk motion graphic dengan karakter Dita, VO: story-vo-script.json */}
    <Composition id="DrackStory" component={Story} durationInFrames={STORY_FRAMES} fps={60} width={1080} height={1920} />
    {/* Promo TikTok 30 dtk gaya motion graphic After Effects, tanpa VO (musik + SFX) */}
    <Composition id="DrackTikTokAE" component={TikTokAE} durationInFrames={TIKTOK_AE_FRAMES} fps={60} width={1080} height={1920} />
  </>
);
