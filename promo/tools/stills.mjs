// Pakai: node tools/stills.mjs out/st 120 420 ...  (banyak still dengan satu bundle)
import { bundle } from '@remotion/bundler';
import { renderStill, selectComposition } from '@remotion/renderer';
import path from 'node:path';
const [outDir, ...frames] = process.argv.slice(2);
const chrome = process.env.REMOTION_CHROME;
const serveUrl = await bundle({ entryPoint: path.resolve('src/index.ts') });
const comp = await selectComposition({ serveUrl, id: process.env.COMP || 'DrackInstitusional', browserExecutable: chrome, chromeMode: process.env.CHROME_MODE || 'chrome-for-testing' });
for (const f of frames) {
  await renderStill({ serveUrl, composition: comp, frame: Number(f), output: path.join(outDir, `f${String(f).padStart(4, '0')}.png`), browserExecutable: chrome, chromeMode: process.env.CHROME_MODE || 'chrome-for-testing' });
  console.log('ok', f);
}
