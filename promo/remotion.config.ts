import { Config } from '@remotion/cli/config';

// Video TikTok: H.264, kualitas tinggi, 60 fps (fps & ukuran diatur di src/Root.tsx)
Config.setVideoImageFormat('jpeg');
Config.setJpegQuality(92);
Config.setCodec('h264');
Config.setCrf(18);
Config.setPixelFormat('yuv420p');
Config.setConcurrency(4);
// Bila Chrome milik Remotion tidak bisa diunduh, arahkan ke Chrome/Chromium yang terpasang:
if (process.env.REMOTION_CHROME) Config.setBrowserExecutable(process.env.REMOTION_CHROME);
