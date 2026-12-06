// GET /logo?k=bk:bca | s:AAPL — logo merek (bank, e-wallet, aplikasi investasi, saham/ETF) dari layanan ikon situs Google.
// Hanya kunci di LOGO_DOMAINS (bukan domain bebas) agar Worker bukan proxy terbuka; pengguna tidak terhubung langsung ke Google.
// Ikon < 32 px (buram) atau bukan PNG dianggap tidak ada → klien memakai lencana warna. Disimpan di Cache API 30 hari.
export const LOGO_DOMAINS = {
  'bk:allo': 'allobank.com', 'bk:bca': 'bca.co.id', 'bk:bjb': 'bankbjb.co.id', 'bk:bcasyariah': 'www.bcasyariah.co.id', 'bk:blu': 'blubybcadigital.id', 'bk:bni': 'bni.co.id',
  'bk:bri': 'bri.co.id', 'bk:bsi': 'bankbsi.co.id', 'bk:btn': 'btn.co.id', 'bk:cimb': 'cimbniaga.co.id', 'bk:danamon': 'danamon.co.id',
  'bk:jago': 'jago.com', 'bk:jenius': 'jenius.com', 'bk:linebank': 'linebank.co.id', 'bk:mandiri': 'bankmandiri.co.id',
  'bk:maybank': 'www.maybank.co.id', 'bk:mega': 'bankmega.com', 'bk:neo': 'bankneocommerce.co.id', 'bk:ocbc': 'ocbc.id',
  'bk:panin': 'www.panin.co.id', 'bk:permata': 'permatabank.com', 'bk:seabank': 'seabank.co.id', 'ew:dana': 'dana.id', 'ew:flip': 'flip.id',
  'ew:gopay': 'gopay.co.id', 'ew:isaku': 'www.indomaret.co.id', 'ew:ovo': 'ovo.id', 'ew:sakuku': 'bca.co.id', 'ew:shopeepay': 'shopeepay.co.id', 'iv:ajaib': 'ajaib.co.id', 'iv:bareksa': 'bareksa.com', 'iv:bibit': 'bibit.id',
  'iv:indodax': 'indodax.com', 'iv:ipot': 'indopremier.com', 'iv:makmur': 'makmur.id', 'iv:mirae': 'miraeasset.com', 'iv:pegadaian': 'pegadaian.co.id', 'iv:pintu': 'pintu.co.id',
  'iv:pluang': 'pluang.com', 'iv:reku': 'reku.id', 'iv:stockbit': 'stockbit.com', 'iv:tanamduit': 'tanamduit.com', 'iv:tokocrypto': 'tokocrypto.com',
  's:AAPL': 'apple.com', 's:AMD': 'amd.com', 's:AMZN': 'amazon.com', 's:ANTM.JK': 'antam.com', 's:ARKK': 'ark-funds.com', 's:ASII.JK': 'astra.co.id',
  's:AVGO': 'broadcom.com', 's:BABA': 'alibaba.com', 's:BBCA.JK': 'bca.co.id', 's:BBNI.JK': 'bni.co.id', 's:BBRI.JK': 'bri.co.id',
  's:BMRI.JK': 'bankmandiri.co.id', 's:COIN': 'coinbase.com', 's:COST': 'costco.com', 's:DIA': 'ssga.com', 's:DIS': 'disney.com',
  's:ETHA': 'ishares.com', 's:GLD': 'ssga.com', 's:GOOGL': 'google.com', 's:GOTO.JK': 'gotocompany.com', 's:HOOD': 'robinhood.com',
  's:IBIT': 'ishares.com', 's:INTC': 'intel.com', 's:IVV': 'ishares.com', 's:IWM': 'ishares.com', 's:JEPI': 'jpmorgan.com',
  's:JPM': 'jpmorganchase.com', 's:KO': 'coca-cola.com', 's:MA': 'mastercard.com', 's:META': 'meta.com', 's:MSFT': 'microsoft.com',
  's:MSTR': 'strategy.com', 's:NFLX': 'netflix.com', 's:NVDA': 'nvidia.com', 's:ORCL': 'oracle.com', 's:PLTR': 'palantir.com',
  's:QQQ': 'invesco.com', 's:SCHD': 'schwab.com', 's:SLV': 'ishares.com', 's:SMH': 'vaneck.com', 's:SOXX': 'ishares.com', 's:SPY': 'ssga.com',
  's:TLKM.JK': 'telkom.co.id', 's:TLT': 'ishares.com', 's:TSLA': 'tesla.com', 's:TSM': 'tsmc.com', 's:UBER': 'uber.com', 's:V': 'visa.com',
  's:VGT': 'vanguard.com', 's:VNQ': 'vanguard.com', 's:VOO': 'vanguard.com', 's:VT': 'vanguard.com', 's:VTI': 'vanguard.com',
  's:VUG': 'vanguard.com', 's:WMT': 'walmart.com', 's:XLK': 'ssga.com',
}

const MIN_PX = 32
const MAX_BYTES = 200_000

/** Lebar PNG dari header IHDR; 0 bila bukan PNG. */
export function pngWidth(buf) {
  const b = new Uint8Array(buf)
  const sig = [137, 80, 78, 71, 13, 10, 26, 10]
  if (b.length < 24 || sig.some((v, i) => b[i] !== v)) return 0
  return ((b[16] << 24) | (b[17] << 16) | (b[18] << 8) | b[19]) >>> 0
}

export async function logoResponse(url, fetchImpl, cors, cache = globalThis.caches?.default) {
  const k = url.searchParams.get('k') ?? ''
  const domain = Object.hasOwn(LOGO_DOMAINS, k) ? LOGO_DOMAINS[k] : null
  const miss = (ttl) => new Response('Logo tidak tersedia.', { status: 404, headers: { ...cors, 'Content-Type': 'text/plain; charset=utf-8', 'Cache-Control': `public, max-age=${ttl}` } })
  if (!domain) return miss(86400)
  const key = new Request(`https://cache.drack/logo/${domain}`)
  const hit = cache ? await cache.match(key).catch(() => null) : null
  if (hit) return new Response(hit.body, { status: hit.status, headers: { ...Object.fromEntries(hit.headers), ...cors, 'X-Cache': 'HIT' } })
  const r = await fetchImpl(`https://t3.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&url=https://${domain}&size=128`).catch(() => null)
  const buf = r?.ok ? await r.arrayBuffer() : null
  const ok = buf && buf.byteLength <= MAX_BYTES && pngWidth(buf) >= MIN_PX
  const res = ok
    ? new Response(buf, { status: 200, headers: { 'Content-Type': 'image/png', 'Cache-Control': 'public, max-age=2592000', 'X-Content-Type-Options': 'nosniff' } })
    : new Response('Logo tidak tersedia.', { status: 404, headers: { 'Content-Type': 'text/plain; charset=utf-8', 'Cache-Control': 'public, max-age=86400' } })
  if (cache) await cache.put(key, res.clone()).catch(() => {})
  return new Response(res.body, { status: res.status, headers: { ...Object.fromEntries(res.headers), ...cors, 'X-Cache': 'MISS' } })
}
