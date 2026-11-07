import { Composition } from 'remotion';
import { Promo, TOTAL_FRAMES } from './Promo';

/** Video promosi TikTok DRACK Wallet: 1080×1920 (9:16), 60 fps, 90 detik. */
export const Root: React.FC = () => (
  <Composition id="DrackPromo" component={Promo} durationInFrames={TOTAL_FRAMES} fps={60} width={1080} height={1920} />
);
