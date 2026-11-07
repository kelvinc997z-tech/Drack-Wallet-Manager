import init, * as k from './kaspa.js';
import { createHandlers, stringify } from './bridge-core.js';

// Kanal pesan dari aplikasi (WebViewCompat.addWebMessageListener, hanya untuk origin aset lokal)
const ch = globalThis.DrackKaspa;
ch.postMessage(stringify({ type: 'stage', stage: 'module' }));

(async () => {
  ch.postMessage(stringify({ type: 'stage', stage: 'wasm' }));
  try {
    await init({ module_or_path: new URL('./kaspa_bg.wasm', import.meta.url) });
  } catch (e) {
    ch.postMessage(stringify({ type: 'fatal', error: String(e?.message ?? e) }));
    return;
  }
  const h = createHandlers(k);
  ch.onmessage = async (ev) => {
    let req;
    try { req = JSON.parse(ev.data); } catch { return; }
    const { id, method, args } = req;
    try {
      if (!Object.prototype.hasOwnProperty.call(h, method)) throw new Error('Metode tidak dikenal');
      const data = await h[method](args ?? {});
      ch.postMessage(stringify({ id, ok: true, data }));
    } catch (e) {
      ch.postMessage(stringify({ id, ok: false, error: String(e?.message ?? e) }));
    } finally {
      if (args && typeof args === 'object' && 'phrase' in args) args.phrase = '';
    }
  };
  ch.postMessage(stringify({ type: 'ready', version: k.version() }));
})();
