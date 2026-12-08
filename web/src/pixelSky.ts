/* Lanskap pixel art adaptif (lembah, sungai, gunung) yang digambar di kanvas resolusi rendah
 * lalu diperbesar tanpa penghalusan. Warna langit, matahari/bulan, awan, hujan dan salju mengikuti
 * jam lokal dan cuaca. Lapisan diam digambar sekali per perubahan palet; yang bergerak tiap frame. */

export type Weather = { code: number; cloud: number; temp: number | null; place: string }
export const WX_CLEAR: Weather = { code: 0, cloud: 10, temp: null, place: 'Jakarta' }

type RGB = [number, number, number]
const hex = (h: string): RGB => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)]
const mix = (a: RGB, b: RGB, t: number): RGB => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t]
const mul = (a: RGB, b: RGB): RGB => [a[0] * b[0] / 255, a[1] * b[1] / 255, a[2] * b[2] / 255]
const css = (c: RGB, a = 1) => `rgba(${c[0] | 0},${c[1] | 0},${c[2] | 0},${a})`

/* palet langit per jam: [jam, atas, bawah] */
const SKY: [number, string, string][] = [
  [0, '#0a0f2e', '#1a2150'], [4.5, '#11163a', '#2b2b5c'], [5.5, '#2a2f6a', '#9a5a7e'], [6.3, '#4d6db4', '#ffb27a'],
  [7.5, '#4f97e6', '#bfe4ff'], [12, '#3a8ae4', '#a6dcff'], [16, '#4a90e0', '#ffe0b0'], [17.2, '#6a5aa8', '#ffb070'], [17.7, '#8a4a86', '#ff9e5e'],
  [18.2, '#b5455e', '#ffb867'], [18.8, '#5e2c6e', '#ff7a58'], [19.4, '#1d2156', '#8c4a7a'], [20.2, '#0e1338', '#272d5e'], [24, '#0a0f2e', '#1a2150'],
]
function skyAt(h: number): [RGB, RGB] {
  for (let i = 0; i < SKY.length - 1; i++) {
    const [h0, a0, b0] = SKY[i], [h1, a1, b1] = SKY[i + 1]
    if (h >= h0 && h <= h1) { const t = (h - h0) / (h1 - h0); return [mix(hex(a0), hex(a1), t), mix(hex(b0), hex(b1), t)] }
  }
  return [hex(SKY[0][1]), hex(SKY[0][2])]
}
/** 0 siang … 1 malam; dusk = puncak saat matahari terbit/terbenam */
export function phase(h: number) {
  const night = h < 5 || h > 20 ? 1 : h < 6.5 ? 1 - (h - 5) / 1.5 : h > 18.5 ? (h - 18.5) / 1.5 : 0
  const dusk = Math.max(0, 1 - Math.abs(h - 6.2) / 1.2, 1 - Math.abs(h - 18) / 1.3)
  return { night, dusk }
}
export const isRain = (c: number) => (c >= 51 && c <= 67) || (c >= 80 && c <= 82) || c >= 95
export const isSnow = (c: number) => (c >= 71 && c <= 77) || c === 85 || c === 86
export const isFog = (c: number) => c === 45 || c === 48
export const isStorm = (c: number) => c >= 95
export function wxLabel(c: number, cloud: number) {
  if (isStorm(c)) return 'Badai petir'
  if (isSnow(c)) return 'Salju'
  if (isRain(c)) return c >= 61 ? 'Hujan' : 'Gerimis'
  if (isFog(c)) return 'Berkabut'
  if (c === 3 || cloud > 80) return 'Berawan'
  if (c === 2 || cloud > 40) return 'Cerah berawan'
  return 'Cerah'
}

/* noise 1D halus yang deterministik */
function rnd(seed: number) { let s = seed >>> 0; return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296) }
function vnoise(x: number, seed: number) {
  const i = Math.floor(x), f = x - i, u = f * f * (3 - 2 * f)
  const h = (n: number) => { const v = Math.sin((n + seed * 131) * 127.1) * 43758.5453; return v - Math.floor(v) }
  return h(i) * (1 - u) + h(i + 1) * u
}
const fbm = (x: number, seed: number) => vnoise(x, seed) * 0.6 + vnoise(x * 2.1, seed + 3) * 0.28 + vnoise(x * 4.3, seed + 7) * 0.12

/* titik dither Bayer 4x4 untuk gradasi pixel */
const BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5].map((v) => (v + 0.5) / 16)
const bayer = (x: number, y: number) => BAYER[(y & 3) * 4 + (x & 3)]

/* noise 2D (value noise), periodik di sumbu x bila P > 0 supaya lapisan awan bisa digulir tanpa sambungan */
function h2(ix: number, iy: number, seed: number) { let n = (ix * 374761393 + iy * 668265263 + seed * 2246822519) | 0; n = Math.imul(n ^ (n >>> 13), 1274126177); return ((n ^ (n >>> 16)) >>> 0) / 4294967296 }
function vn2(x: number, y: number, seed: number, P = 0) {
  const ix = Math.floor(x), iy = Math.floor(y), fx = x - ix, fy = y - iy
  const ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy)
  const w = (i: number) => (P > 0 ? ((i % P) + P) % P : i)
  const a = h2(w(ix), iy, seed), b = h2(w(ix + 1), iy, seed), c = h2(w(ix), iy + 1, seed), d = h2(w(ix + 1), iy + 1, seed)
  return (a * (1 - ux) + b * ux) * (1 - uy) + (c * (1 - ux) + d * ux) * uy
}
function fbm2(x: number, y: number, seed: number, P = 0, oct = 4) {
  let v = 0, a = 0.5, f = 1, n = 0
  for (let o = 0; o < oct; o++) { v += vn2(x * f, y * f, seed + o * 17, P > 0 ? P * f : 0) * a; n += a; a *= 0.5; f *= 2 }
  return v / n
}

/* buffer piksel (ImageData) agar penggambaran per piksel cepat */
function pixbuf(c: HTMLCanvasElement) {
  const g = c.getContext('2d')!, img = g.createImageData(c.width, c.height), d = img.data, w = c.width, h = c.height
  return {
    set(x: number, y: number, col: RGB, a = 1) {
      x |= 0; y |= 0; if (x < 0 || y < 0 || x >= w || y >= h) return
      const i = (y * w + x) * 4
      if (a >= 1 || d[i + 3] === 0) { d[i] = col[0]; d[i + 1] = col[1]; d[i + 2] = col[2]; d[i + 3] = Math.round(255 * Math.min(1, a)); return }
      d[i] += (col[0] - d[i]) * a; d[i + 1] += (col[1] - d[i + 1]) * a; d[i + 2] += (col[2] - d[i + 2]) * a; d[i + 3] = Math.max(d[i + 3], Math.round(255 * a))
    },
    get(x: number, y: number): RGB | null { x |= 0; y |= 0; if (x < 0 || y < 0 || x >= w || y >= h) return null; const i = (y * w + x) * 4; return d[i + 3] ? [d[i], d[i + 1], d[i + 2]] : null },
    put() { g.putImageData(img, 0, 0) },
  }
}
/* sprite hewan pixel: tiap huruf = warna di palet (lihat pal), '.' = kosong; menghadap kanan */
const SPRITES: Record<string, string[]> = {
  cow: ['......kk', 'wwbwwwkp', 'wbbwwww.', 'wwwwbww.', '.d.d.d.d'],
  goat: ['.....kh', 'nnnnnk.', 'nnnnn..', '.d..d..'],
  chicken: ['.rr.', 'wwwo', 'www.', '.y..'],
  duck: ['..gg.', 'wwwgo', '.ww..'],
}

/* pilih satu dari beberapa warna bertingkat dengan dither Bayer (gaya pixel art) */
function ramp(cols: RGB[], v: number, x: number, y: number): RGB {
  const t = Math.max(0, Math.min(0.9999, v)) * (cols.length - 1), i = Math.floor(t)
  return cols[Math.min(cols.length - 1, i + (t - i > bayer(x, y) ? 1 : 0))]
}

type Layer = { c: HTMLCanvasElement; depth: number }
type Opts = { hour: () => number; weather: () => Weather; reduce: boolean; portraitW?: number; onBuild?: (layers: Layer[]) => void }

export function pixelSky(canvas: HTMLCanvasElement, opts: Opts) {
  const ctx = canvas.getContext('2d')!
  const M = 14 // margin parallax (pixel rendah)
  let W = 320, H = 180, HZ = 100
  let layers: Layer[] = []
  let skyC: HTMLCanvasElement | null = null
  let cloudLayer: HTMLCanvasElement | null = null
  let river: { y: number; x0: number; x1: number }[] = []
  let houses: { x: number; y: number; s: number }[] = []
  type Animal = { kind: 'cow' | 'goat' | 'chicken' | 'duck'; x: number; y: number; k: number; ph: number; range: number; ry?: number }
  let animals: Animal[] = []
  let pal: Record<string, RGB> = {}
  let key = ''
  const mouse = { x: 0, y: 0, tx: 0, ty: 0 }
  let scrollY = 0
  let raf = 0, last = 0, running = true, slow = false
  let flash = 0
  let frozen = false

  const mk = (w: number, h: number) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c }

  function size() {
    const r = canvas.getBoundingClientRect()
    const aspect = Math.max(0.35, Math.min(3, (r.width || 1) / (r.height || 1)))
    W = aspect >= 1 ? 640 : (opts.portraitW ?? 360)
    H = Math.round(W / aspect)
    HZ = Math.round(H * (aspect >= 1 ? 0.6 : 0.52))
    canvas.width = W; canvas.height = H
    key = ''; frozen = false
  }

  /* warna pencahayaan pemandangan per waktu dan cuaca */
  function light(h: number, wx: Weather): { tint: RGB; haze: RGB; amb: number } {
    const { night, dusk } = phase(h)
    let tint: RGB = [255, 255, 255]
    tint = mix(tint, [255, 176, 140], dusk * 0.75)
    tint = mix(tint, [86, 98, 170], night * 0.85)
    const oc = Math.min(1, wx.cloud / 100) * (isRain(wx.code) || isSnow(wx.code) ? 1 : 0.55)
    tint = mix(tint, [170, 178, 196], oc * 0.45)
    const [, bot] = skyAt(h)
    return { tint, haze: bot, amb: 1 - night * 0.4 }
  }

  function skyColors(h: number, wx: Weather): [RGB, RGB] {
    let [top, bot] = skyAt(h)
    const wet = isRain(wx.code) || isSnow(wx.code) || isFog(wx.code)
    const oc = Math.min(1, wx.cloud / 100) * (wet ? 1 : 0.6)
    const { night } = phase(h)
    const grey: RGB = mix([138, 150, 170], [40, 46, 70], night)
    top = mix(top, grey, oc * 0.7); bot = mix(bot, mix(grey, [255, 255, 255], 0.15), oc * 0.6)
    if (isStorm(wx.code)) { top = mix(top, [30, 32, 48], 0.5); bot = mix(bot, [70, 74, 92], 0.5) }
    return [top, bot]
  }

  /* posisi matahari/bulan tanpa paralaks (koordinat kanvas rendah) */
  function sunXY(h: number) {
    const up = h >= 5.3 && h <= 19.1
    const arc = up ? (h - 5.3) / 13.8 : ((h + 24 - 19.1) % 24) / 10.2
    return { up, x: W * (0.7 - 0.42 * arc), y: HZ - Math.sqrt(Math.sin(Math.PI * Math.min(1, arc))) * HZ * 0.82 + 4 }
  }
  function sunColor(h: number): RGB { const { dusk, night } = phase(h); return mix(mix([255, 246, 214], [255, 150, 86], dusk), [190, 205, 255], night) }

  /* kanopi daun bertekstur: gumpalan-gumpalan kecil, diterangi dari arah matahari, 5 tingkat warna + dither */
  function canopy(px: ReturnType<typeof pixbuf>, cx: number, cy: number, r: number, tones: RGB[], seed: number, lx: number, blossom: RGB | null) {
    const R = rnd(seed)
    const clumps: [number, number, number][] = [[0, 0, r]]
    const n = 5 + Math.round(r * 0.5)
    for (let i = 0; i < n; i++) { const a = R() * Math.PI * 2, d = r * (0.35 + R() * 0.55); clumps.push([Math.cos(a) * d, Math.sin(a) * d * 0.8 - r * 0.1, r * (0.32 + R() * 0.3)]) }
    const ext = Math.ceil(r * 1.9)
    for (let y = -ext; y <= ext; y++) for (let x = -ext; x <= ext; x++) {
      let best = -1, nx = 0, ny = 0
      for (const [ox, oy, rr] of clumps) {
        const dx = x - ox, dy = (y - oy) * 1.08, d = Math.hypot(dx, dy) / rr
        const e = 1 - d + (vn2((cx + x) * 0.45, (cy + y) * 0.45, seed) - 0.5) * 0.35
        if (e > best) { best = e; nx = dx / rr; ny = dy / rr }
      }
      if (best <= 0) continue
      // cahaya: normal gumpalan dot arah cahaya (kiri/kanan atas), plus tekstur daun
      const lit = (-nx * lx - ny * 0.85) * 0.5 + 0.5
      const tex = fbm2((cx + x) * 0.6, (cy + y) * 0.6, seed + 5, 0, 2)
      const lowShade = Math.max(0, (y / ext)) * 0.35
      let v = lit * 0.75 + (tex - 0.5) * 0.55 - lowShade + (best < 0.12 ? -0.25 : 0)
      let col = ramp(tones, v, cx + x, cy + y)
      if (blossom && tex > 0.66 && lit > 0.45 && R() < 0.5) col = mix(blossom, [255, 255, 255], R() * 0.4)
      px.set(cx + x, cy + y, col)
    }
  }

  function build(h: number, wx: Weather) {
    const { tint, haze } = light(h, wx)
    const { night, dusk } = phase(h)
    const L = (c: string | RGB, hz = 0) => mix(mul(typeof c === 'string' ? hex(c) : c, tint), haze, hz)
    const LW = W + M * 2
    const sun = sunXY(h), sc = sunColor(h)
    const lx = sun.x < W / 2 ? 1 : -1 // cahaya datang dari sisi matahari
    const wet = isRain(wx.code) || isSnow(wx.code) || isFog(wx.code)
    const veil = 1 - Math.min(0.85, (wx.cloud / 100) * (wet ? 1 : 0.6))
    layers = []

    /* langit: gradasi halus 28 tingkat + pendar hangat di sekitar matahari dan di cakrawala */
    skyC = mk(W, H)
    { const px = pixbuf(skyC); const [top, bot] = skyColors(h, wx)
      const steps = 28
      const glowCol = mix(sc, [255, 255, 255], 0.1)
      for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
        const t = Math.min(1, y / (HZ + 6))
        let c = mix(top, bot, Math.pow(t, 1.25))
        const dsun = Math.hypot((x - sun.x) / W, (y - sun.y) / H * 0.8)
        const g = (sun.up || night < 0.6 ? 1 : 0.4) * veil * (Math.exp(-dsun * (5 - dusk * 2)) * (0.28 + dusk * 0.45))
        const hor = Math.exp(-Math.abs(y - HZ) / (H * 0.09)) * (0.15 + dusk * 0.5) * veil * (1 - night * 0.7)
        c = mix(c, glowCol, Math.min(0.85, g + hor * Math.exp(-Math.abs(x - sun.x) / (W * 0.6))))
        // kuantisasi ke tingkat warna + dither supaya tetap terasa pixel art
        const q = (v: number) => { const s = v / 255 * steps, i = Math.floor(s); return (i + (s - i > bayer(x, y) ? 1 : 0)) / steps * 255 }
        px.set(x, y, [q(c[0]), q(c[1]), q(c[2])])
      }
      px.put()
    }

    /* lapisan awan berlapis (seperti lukisan pixel): rapat di atas, menipis ke cakrawala; sisi menghadap matahari menyala */
    { const CW = W * 2, c = mk(CW, Math.round(HZ * 0.92)), px = pixbuf(c)
      const [top, bot] = skyColors(h, wx)
      const cover = Math.min(1, wx.cloud / 100 + (wet ? 0.35 : 0))
      const thr = 0.55 - cover * 0.26
      const dark = mix(mix(top, [40, 36, 70], 0.35), [20, 24, 40], night * 0.4)
      const mid = mix(mix(bot, top, 0.45), [235, 225, 235], 0.25 * (1 - night))
      const lit = mix(mix([255, 255, 255], sc, 0.55 + dusk * 0.3), [150, 160, 200], night * 0.7)
      const rim = mix(sc, [255, 255, 255], 0.25 + (1 - dusk) * 0.4)
      const grey = mix([150, 156, 172], [60, 64, 86], night)
      const P = 5
      // awan kumulus bergumpal: fbm dengan domain warp, paling rapat di sepertiga atas langit
      const dens = (x: number, y: number) => {
        const yy = y / c.height
        const wx0 = fbm2(x / CW * P * 1.5, y / (HZ * 0.3), 31, Math.round(P * 1.5), 2) - 0.5
        const n = fbm2(x / CW * P + wx0 * 0.9, y / (HZ * 0.24) + wx0 * 0.6, 71, P, 5)
        const env = 1 - Math.abs(yy - 0.3) * 1.25
        return n * 0.85 + env * 0.3 - (yy > 0.82 ? (yy - 0.82) * 2.2 : 0)
      }
      const dk = mix(dark, [92, 36, 78], dusk * 0.9 * veil), md = mix(mid, [236, 112, 98], dusk * 0.85 * veil), lt = mix(lit, [255, 164, 92], dusk * 0.8 * veil), rm = mix(rim, [255, 232, 168], dusk * 0.7 * veil)
      const tones5: RGB[] = wet ? [mix(grey, [0, 0, 0], 0.3), mix(grey, [0, 0, 0], 0.12), grey, mix(grey, [255, 255, 255], 0.2), mix(grey, [255, 255, 255], 0.38)]
        : [mix(dk, [0, 0, 0], 0.15), dk, md, lt, rm]
      for (let y = 0; y < c.height; y++) for (let x = 0; x < CW; x++) {
        const d = dens(x, y); if (d < thr) continue
        const yy = y / c.height; if (yy > 0.68 && bayer(x, y) < (yy - 0.68) / 0.3) continue // tepi bawah memudar (dither)
        // arah ke matahari (untuk tepi menyala); di malam hari cahaya bulan lemah dari atas
        const sx = (x % W) - sun.x, sy = y - sun.y, sl = Math.hypot(sx, sy) || 1
        const ux = -sx / sl, uy = -sy / sl
        const toward = dens(x + ux * 3, y + uy * 3)
        const fromSun = Math.exp(-sl / (W * 0.55))
        let v = 0.42 + Math.min(0.35, (d - thr) * 1.1)
        v += (d - toward) * 3.2 * (0.35 + 0.65 * fromSun) * veil   // sisi yang menghadap matahari lebih terang
        v -= (dens(x, y - 3) - d) * 1.2                              // bawah gumpalan lebih gelap
        const edge = d - thr < 0.025
        px.set(x, y, ramp(tones5, v, x, y), edge ? 0.6 : 1)
      }
      px.put()
      cloudLayer = c
    }

    /* gunung jauh: tiga punggung berkabut (perspektif udara), kaki gunung memudar ke warna kabut */
    { const c = mk(LW, H), px = pixbuf(c)
      const peaks = (x: number, seed: number, f: number) => { const n = fbm(x * f, seed); return Math.pow(n, 1.8) * 1.6 + Math.abs(vnoise(x * f * 3, seed + 9) - 0.5) * 0.25 }
      const fog = mix(haze, sc, 0.25 * veil * (sun.up ? 1 : 0.2))
      const ridge = (seed: number, amp: number, base: number, f: number, col: RGB, hz: number, snow: boolean) => {
        for (let x = 0; x < LW; x++) {
          const v = peaks(x, seed, f), top = Math.round(HZ - base - amp * v)
          const slope = peaks(x + 1, seed, f) - v
          const face = (slope > 0 ? -1 : 1) * lx // sisi yang menghadap matahari lebih terang
          for (let y = top; y < HZ + 2; y++) {
            const k = (y - top) / Math.max(1, HZ - top)
            let cc = mix(col, face > 0 ? mix(col, sc, 0.22) : mix(col, [12, 16, 40], 0.18), 0.8)
            cc = ramp([cc, mix(cc, fog, 0.33), mix(cc, fog, 0.66), fog], hz + k * 0.9, x, y)
            if (snow && v > 0.6 && y - top < (v - 0.58) * amp * 0.4 + 1) cc = mix(L('#f4f6ff'), cc, face > 0 ? 0.05 : 0.35)
            px.set(x, y, cc)
          }
        }
      }
      ridge(11, H * 0.36, H * 0.05, 0.012, L('#6f7fc0'), 0.45, true)
      ridge(23, H * 0.24, H * 0.01, 0.02, L('#5269a8'), 0.25, false)
      ridge(37, H * 0.13, -2, 0.03, L('#3f5f8e'), 0.1, false)
      px.put()
      layers.push({ c, depth: 0.25 })
    }


    /* bukit tengah dengan hutan lebat bertekstur */
    { const c = mk(LW, H), px = pixbuf(c); const R = rnd(5)
      const grass = [L('#2c5e3a', 0.2), L('#3b7a45', 0.2), L('#4f9550', 0.2), L('#76b35e', 0.2)]
      const leaf = [L('#173a2a', 0.15), L('#21503a', 0.15), L('#2f6a40', 0.15), L('#4a8a4c', 0.15), mix(L('#86c06a', 0.15), sc, 0.15)]
      const tops: number[] = []
      for (let x = 0; x < LW; x++) {
        const top = Math.round(HZ - H * 0.085 * fbm(x * 0.028, 41) - 1); tops.push(top)
        for (let y = top; y < HZ + 3; y++) px.set(x, y, ramp(grass, fbm2(x * 0.15, y * 0.3, 3, 0, 2) * 0.9 + (x - LW / 2) * lx * 0.0006, x, y))
      }
      // barisan pohon rapat di punggung bukit
      for (let x = 0; x < LW; x++) {
        const fh = Math.round(3 + fbm2(x * 0.09, 0, 77, 0, 3) * 9)
        const t0 = tops[x] - fh
        for (let y = t0; y <= tops[x] + 1; y++) {
          const e = fbm2(x * 0.5, y * 0.5, 13, 0, 2)
          if (y === t0 && e < 0.5) continue
          const sideLit = 0.5 + lx * (fbm(x * 0.3 + 1, 5) - 0.5) * 1.6
          px.set(x, y, ramp(leaf, sideLit * 0.5 + (1 - (y - t0) / (fh + 2)) * 0.45 + (e - 0.5) * 0.5, x, y))
        }
      }
      for (let i = 0; i < LW / 9; i++) { const x = Math.floor(R() * LW); canopy(px, x, tops[x] - 6 - Math.floor(R() * 4), 3 + Math.floor(R() * 3), leaf, 500 + i, lx, null) }
      px.put()
      layers.push({ c, depth: 0.5 })
    }

    /* kota di depan bukit: gedung tinggi berlapis kabut, jendela menyala saat senja/malam, antena dan papan neon */
    { const c = mk(LW, H), px = pixbuf(c); const R = rnd(404)
      const lights = Math.min(1, night * 1.2 + dusk * 0.7 + (isStorm(wx.code) ? 0.5 : 0))
      const fog = mix(haze, sc, 0.3 * veil * (sun.up ? 1 : 0.2))
      const winOn: RGB = mix([255, 214, 140], [255, 236, 190], R()), winOff = (b: RGB) => mix(mix(b, skyColors(h, wx)[0], 0.45 * (1 - night)), [20, 26, 50], 0.15)
      const neon: RGB[] = [[255, 70, 140], [70, 220, 255], [255, 120, 60]]
      const cx0 = LW * 0.5, spread = LW * 0.46
      // dua lapis: belakang (pudar) lalu depan (lebih tinggi & tajam)
      const GY = HZ + 3 // kaki gedung sedikit masuk ke sawah, di depan hutan
      for (const [rowFog, count, hMul, wMin] of [[0.55, 34, 0.7, 5], [0.3, 26, 0.95, 7], [0.06, 18, 1.25, 9]] as const) {
        for (let b = 0; b < count; b++) {
          const off = (R() - 0.5) * 2, x0 = Math.round(cx0 + off * spread * (0.6 + R() * 0.4))
          const bw = wMin + Math.floor(R() * 9)
          const near = 1 - Math.abs(off) // gedung paling tinggi di tengah kota
          const bh = Math.round((H * 0.1 + H * 0.3 * near * near * (0.5 + R() * 0.5) + H * 0.04) * hMul)
          const top = GY - bh, base = mix(L('#2c3550'), [30, 18, 42], Math.min(1, dusk * 0.8 + night * 0.4))
          const litSide = lx > 0 ? 0 : bw - 1
          for (let y = top; y < GY + 1; y++) for (let x = 0; x < bw; x++) {
            const k = (y - top) / bh
            let col = x === litSide ? mix(base, sc, 0.45 * veil * (1 - night)) : x === bw - 1 - litSide ? mix(base, [8, 10, 24], 0.3) : base
            // jendela kisi 2x2
            if (x > 0 && x < bw - 1 && (x % 2 === 1) && (y - top) % 3 === 1 && y > top + 1) {
              const on = h2(x0 + x, y, 7) < 0.25 + lights * 0.55
              col = on && lights > 0.15 ? mix(winOn, col, 0.2 + (1 - lights) * 0.6) : winOff(mix(col, sc, 0.15 * veil))
            }
            col = ramp([col, mix(col, fog, 0.3), mix(col, fog, 0.6), fog], rowFog * (1 - dusk * 0.5) + k * (0.6 - dusk * 0.25), x0 + x, y)
            px.set(x0 + x, y, col)
          }
          // atap: antena / menara kecil di gedung tinggi
          if (bh > H * 0.2) {
            const ax = x0 + (bw >> 1), ah = 3 + Math.floor(R() * 7)
            for (let i = 0; i < ah; i++) px.set(ax, top - i - 1, mix(base, fog, rowFog))
            if (lights > 0.3) px.set(ax, top - ah - 1, [255, 70, 70])
            if (R() < 0.5) for (let i = 0; i < bw - 2; i++) px.set(x0 + 1 + i, top - 1, mix(base, fog, rowFog))
          }
          // papan neon di beberapa gedung depan
          if (rowFog < 0.3 && bh > H * 0.14 && R() < 0.35) {
            const ny = top + 3 + Math.floor(R() * 4), nc = neon[Math.floor(R() * neon.length)]
            for (let x = 1; x < bw - 1; x++) for (let k = 0; k < 2; k++) px.set(x0 + x, ny + k, lights > 0.2 ? nc : mix(nc, base, 0.6))
          }
        }
      }
      // barisan pepohonan rapat di kaki kota
      const leafC = [L('#173a2a', 0.1), L('#21503a', 0.1), L('#2f6a40', 0.1), L('#4a8a4c', 0.1), mix(L('#86c06a', 0.1), sc, 0.2)]
      const pinkC = [L('#6e2a4e', 0.1), L('#a8467a', 0.1), L('#d9719f', 0.1), L('#f3a6c8', 0.1), mix(L('#ffe0ee', 0.1), sc, 0.25)]
      for (let x = 0; x < LW; x += 3 + Math.floor(R() * 3)) {
        const r = 3 + Math.floor(R() * 4)
        canopy(px, x, GY - r + 2 + Math.floor(R() * 2), r, R() < 0.18 ? pinkC : leafC, 900 + x, lx, null)
      }
      px.put()
      layers.push({ c, depth: 0.62 })
    }


    /* tanah: sawah bertekstur, sungai memantulkan langit, rumah */
    { const c = mk(LW, H), px = pixbuf(c); const R = rnd(9)
      const fieldSets = [['#5f9e3a', '#79b442', '#9acb52', '#c2df6f'], ['#6aa83e', '#8cc04a', '#b2d35c', '#d8e88a'], ['#4f8f36', '#68a63e', '#8bbd4a', '#b8d86a'], ['#7aa83c', '#9fc24a', '#c7d766', '#e6e79a']]
        .map((set) => set.map((s) => mix(L(s, 0.05), sc, 0.08 * veil)))
      const span = H - HZ
      river = []
      for (let y = HZ; y < H; y++) {
        const d = (y - HZ) / span
        const band = Math.floor(Math.pow(d, 0.55) * 11)
        const nb = Math.floor(Math.pow((y + 1 - HZ) / span, 0.55) * 11) !== band
        const plotW = 10 + d * W * 0.35
        for (let x = 0; x < LW; x++) {
          const pxr = (x - LW / 2) / plotW, plot = Math.floor(pxr)
          const set = fieldSets[Math.floor(h2(band, plot, 11) * fieldSets.length)]
          const tex = fbm2(x * (0.08 + d * 0.1), y * 0.35, band * 7 + 1, 0, 3)
          let v = 0.25 + tex * 0.75 - d * 0.1
          if (pxr - plot < 0.6 / plotW * (1 + d * 2)) v -= 0.25
          if (h2(x, y, 3) > 0.93 - d * 0.05) v += 0.35
          if (nb) v = 0.1
          px.set(x, y, ramp(set, v, x, y))
        }
        const cx = LW / 2 + Math.sin(d * 5.2 + 0.6) * LW * 0.16 * (0.25 + d) + (1 - d) * LW * 0.08
        const w = 1 + d * d * W * 0.34 + d * 5
        river.push({ y, x0: Math.round(cx - w / 2), x1: Math.round(cx + w / 2) })
      }
      const [sTop, sBot] = skyColors(h, wx)
      for (const { y, x0, x1 } of river) {
        const d = (y - HZ) / span
        const refl = mix(sBot, sTop, Math.min(1, d * 1.2)) // air memantulkan langit: dekat cakrawala terang
        const water = [mix(refl, [10, 30, 70], 0.45), mix(refl, L('#2f7fd0'), 0.4), mix(refl, [255, 255, 255], 0.1), mix(refl, [255, 255, 255], 0.45)]
        for (let x = x0; x <= x1; x++) {
          const e = Math.min(x - x0, x1 - x)
          const rip = 0.5 + 0.5 * Math.sin(x * 0.9 + y * 2.3 + fbm2(x * 0.2, y * 0.6, 4) * 5)
          let v = 0.35 + (rip - 0.5) * 0.35 + (e < 1 ? 0.5 : e < 3 ? -0.2 : 0)
          px.set(x, y, ramp(water, v, x, y))
        }
      }
      houses = []
      // perkampungan: rumah-rumah di pinggir sawah dan tepi sungai, makin kecil ke arah cakrawala
      const roofs = ['#a5523f', '#8a3f3a', '#b8683e', '#5d6f8a', '#7a4a3a'].map((c) => L(c))
      const walls = ['#ead6bc', '#f1e6d2', '#dcc3a0', '#e8d9c4'].map((c) => L(c))
      const drawHouse = (x: number, y: number, s: number, k: number) => {
        const wall = walls[k % walls.length], wallDk = mix(wall, [60, 40, 30], 0.3)
        const roof = roofs[k % roofs.length], roofDk = mix(roof, [20, 10, 10], 0.35), roofLt = mix(roof, [255, 220, 180], 0.3)
        const ww = Math.round(s * (1.6 + (k % 3) * 0.3))
        for (let yy = 0; yy < s; yy++) for (let xx = 0; xx < ww; xx++) px.set(x + xx, y - s + yy, (lx > 0 ? xx > ww * 0.75 : xx < ww * 0.25) ? wallDk : wall)
        for (let i = 0; i <= Math.ceil(s * 0.8); i++) for (let xx = 0; xx < ww + 2 - i * 2; xx++) px.set(x - 1 + i + xx, y - s - Math.round(i * 0.7) - 1, i === 0 ? roofLt : i < s * 0.4 ? roof : roofDk)
        const win: RGB = night > 0.4 || isStorm(wx.code) ? [255, 214, 120] : L('#7fb8e0')
        const ws = Math.max(1, Math.round(s / 4))
        if (s >= 3) for (const wx0 of [Math.round(ww * 0.2), Math.round(ww * 0.62)]) for (let a = 0; a < ws; a++) for (let b = 0; b < ws; b++) px.set(x + wx0 + a, y - Math.round(s * 0.65) + b, win)
        if (s >= 5) for (let b = 0; b < Math.round(s * 0.45); b++) px.set(x + (ww >> 1), y - 1 - b, mix(wallDk, [40, 25, 20], 0.4)) // pintu
        for (let xx = -1; xx <= ww; xx++) { const g0 = px.get(x + xx, y); if (g0) px.set(x + xx, y, mix(g0, [20, 40, 20], 0.4)) }
        houses.push({ x, y, s })
      }
      const HR = rnd(321)
      for (let k = 0; k < 46; k++) {
        const dd = 0.03 + Math.pow(HR(), 1.25) * 0.62, y = Math.round(HZ + dd * span), rv = river[y - HZ]
        const s = Math.max(2, Math.round(2 + dd * 13))
        const side = HR() < 0.5 ? -1 : 1
        const gap = 4 + Math.floor(Math.pow(HR(), 1.3) * LW * 0.42)
        const x = side > 0 ? rv.x1 + gap : rv.x0 - gap - s * 2
        if (x < 2 || x > LW - s * 3) continue
        if (houses.some((o) => Math.abs(o.y - y) < s + 2 && Math.abs(o.x - x) < (o.s + s) * 2 + 2)) continue
        drawHouse(x, y, s, k)
        if (s >= 4 && HR() < 0.6) { const bx = x + (HR() < 0.5 ? -s - 2 : s * 2 + 4); for (let a = 0; a < s; a++) px.set(bx, y - a, L('#4a2f22')); canopy(px, bx, y - s - 1, Math.max(2, Math.round(s * 0.7)), [L('#1d4a2c'), L('#2b6a3c'), L('#3f8f4f'), L('#68b25c'), mix(L('#a6dc7e'), sc, 0.2)], 700 + k, lx, null) }
      }
      // hewan: sapi & kambing di sawah, ayam dekat rumah, bebek di sungai
      pal = { w: L('#f4efe6'), b: L('#2a2420'), k: L('#3a2c26'), p: L('#e8a0a0'), d: L('#3a2c26'), n: L('#b08560'), h: L('#e6dccb'), r: L('#d8332e'), o: L('#f0a030'), y: L('#e8b040'), g: L('#2f7a4a') }
      animals = []
      const AR = rnd(888)
      const kOf = (d: number) => (d < 0.3 ? 1 : d < 0.62 ? 2 : 3)
      for (let i = 0; i < 16; i++) {
        const dd = 0.08 + AR() * 0.62, y = Math.round(HZ + dd * span), rv = river[y - HZ]
        const side = AR() < 0.5 ? -1 : 1, gap = 8 + Math.floor(AR() * LW * 0.32)
        const x = side > 0 ? rv.x1 + gap : rv.x0 - gap - 10
        if (x < 4 || x > LW - 20) continue
        animals.push({ kind: AR() < 0.6 ? 'cow' : 'goat', x, y, k: kOf(dd), ph: AR() * 6.28, range: 3 + AR() * 10 })
      }
      for (const hs of houses) if (hs.s >= 4 && AR() < 0.5) animals.push({ kind: 'chicken', x: hs.x + hs.s * 2 + 3, y: hs.y, k: kOf((hs.y - HZ) / span), ph: AR() * 6.28, range: 3 })
      for (let i = 0; i < 5; i++) {
        const dd = 0.3 + AR() * 0.6, ry = Math.round(HZ + dd * span)
        animals.push({ kind: 'duck', x: 0, y: ry, k: kOf(dd), ph: AR(), range: 0, ry })
      }
      const leafG = [L('#1d4a2c'), L('#2b6a3c'), L('#3f8f4f'), L('#68b25c'), mix(L('#a6dc7e'), sc, 0.2)]
      const leafP = [L('#8a3c64'), L('#c25a8c'), L('#e88db6'), L('#f7b8d4'), mix(L('#ffe2ee'), sc, 0.2)]
      for (let i = 0; i < 80; i++) {
        const y = Math.round(HZ + 3 + R() * span * 0.62), rv = river[y - HZ]
        const left = R() < 0.5, x = left ? rv.x0 - 3 - Math.floor(Math.pow(R(), 1.5) * LW * 0.4) : rv.x1 + 3 + Math.floor(Math.pow(R(), 1.5) * LW * 0.4)
        const s = 1 + Math.round(((y - HZ) / span) * 6)
        const pink = R() < 0.3
        for (let k = 0; k < 2 + s / 2; k++) px.set(x, y - k + 1, L('#4a2f22'))
        canopy(px, x, y - s, s, pink ? leafP : leafG, i * 7 + 3, lx, null)
      }
      px.put()
      layers.push({ c, depth: 1 })
    }

    /* depan: pohon sakura/rindang besar bertekstur + rumput tinggi */
    { const c = mk(LW, H), px = pixbuf(c); const R = rnd(77)
      const r0 = Math.round(Math.min(W, H) * 0.16)
      const bark = [L('#2e1c14'), L('#4a2f22'), L('#6b4630'), L('#8e6244')]
      const pinkT = [L('#6e2a4e'), L('#a8467a'), L('#d9719f'), L('#f3a6c8'), mix(L('#ffe0ee'), sc, 0.3)]
      const greenT = [L('#143a24'), L('#22573a'), L('#327a47'), L('#55a25a'), mix(L('#a8e08a'), sc, 0.3)]
      const tree = (x: number, y: number, r: number, pink: boolean, seed: number) => {
        const th = Math.round(r * 2.4)
        for (let i = 0; i < th; i++) { const w = 2 + Math.round((i / th) * 2); for (let k = -w; k <= w; k++) px.set(x + k + Math.round(Math.sin(i * 0.15) * 1.5), y + i, ramp(bark, 0.5 + (k / w) * 0.45 * lx + (h2(k, i, seed) - 0.5) * 0.3, x + k, y + i)) }
        const T = pink ? pinkT : greenT
        canopy(px, x - Math.round(r * 0.7), y + Math.round(r * 0.25), Math.round(r * 0.75), T, seed, lx, pink ? L('#ffd6e8') : null)
        canopy(px, x + Math.round(r * 0.65), y + Math.round(r * 0.15), Math.round(r * 0.72), T, seed + 1, lx, pink ? L('#ffd6e8') : null)
        canopy(px, x, y - Math.round(r * 0.4), r, T, seed + 2, lx, pink ? L('#ffd6e8') : null)
      }
      tree(M + Math.round(W * 0.04), H - Math.round(r0 * 3.1), r0, true, 101)
      tree(M + W - Math.round(W * 0.03), H - Math.round(r0 * 2.7), Math.round(r0 * 0.9), true, 202)
      tree(M + Math.round(W * 0.2), H - Math.round(r0 * 1.6), Math.round(r0 * 0.45), false, 303)
      tree(M + Math.round(W * 0.82), H - Math.round(r0 * 1.5), Math.round(r0 * 0.42), false, 404)
      tree(M + Math.round(W * 0.13), H - Math.round(r0 * 1.15), Math.round(r0 * 0.3), true, 505)
      tree(M + Math.round(W * 0.9), H - Math.round(r0 * 1.0), Math.round(r0 * 0.28), false, 606)
      // rumput tinggi bertekstur di depan
      const gT = [L('#21502a'), L('#33733a'), L('#4f9a3a'), L('#7cc052'), mix(L('#c4ec7c'), sc, 0.25)]
      for (let x = 0; x < LW; x++) {
        const hh = 3 + Math.floor(fbm2(x * 0.2, 0, 8, 0, 2) * 6 + R() * 3)
        for (let i = 0; i < hh; i++) px.set(x, H - i - 1, ramp(gT, (i / hh) * 0.8 + (h2(x, i, 2) - 0.5) * 0.3 + (x % 3 === 0 ? 0.1 : 0), x, H - i))
      }
      px.put()
      if (night > 0.3) { const g = c.getContext('2d')!; g.globalCompositeOperation = 'source-atop'; g.fillStyle = css([8, 12, 32], 0.18 * night); g.fillRect(0, 0, LW, H) }
      layers.push({ c, depth: 1.8 })
    }
    opts.onBuild?.(layers)
  }

  /* awan pixel (sprite di-cache) */
  const clouds = Array.from({ length: 9 }, (_, i) => ({ x: (i * 97) % 420, y: 0.06 + ((i * 37) % 30) / 100, s: 0.7 + ((i * 53) % 60) / 100, v: 1.5 + (i % 4) * 0.7, seed: i * 13 + 1 }))
  const cloudSprite = new Map<string, HTMLCanvasElement>()
  function cloudImg(seed: number, s: number, col: RGB, sh: RGB) {
    const k = seed + '|' + css(col) + css(sh)
    let c = cloudSprite.get(k); if (c) return c
    const w = Math.round(46 * s), h = Math.round(18 * s)
    c = mk(w, h); const g = c.getContext('2d')!; const R = rnd(seed)
    const puffs = Array.from({ length: 5 }, (_, i) => [w * (0.18 + i * 0.16), h * (0.62 - Math.sin((i / 4) * Math.PI) * 0.28), h * (0.3 + R() * 0.22)])
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
      let inside = false, edge = 1
      for (const [px, py, pr] of puffs) { const d = Math.hypot(x - px, (y - py) * 1.2); if (d < pr) { inside = true; edge = Math.min(edge, d / pr) } }
      if (!inside || y > h * 0.86) continue
      const lower = y / h
      g.fillStyle = css(lower > 0.62 ? sh : edge > 0.8 && y < h * 0.4 ? mix(col, [255, 255, 255], 0.5) : col); g.fillRect(x, y, 1, 1)
    }
    cloudSprite.set(k, c); return c
  }

  const stars = Array.from({ length: 90 }, (_, i) => { const R = rnd(i * 31 + 7); return { x: R(), y: R() * 0.55, p: R() * 6.28, b: R() } })
  const drops = Array.from({ length: 160 }, (_, i) => { const R = rnd(i * 17 + 3); return { x: R(), y: R(), v: 0.6 + R() * 0.5 } })
  const flies = Array.from({ length: 18 }, (_, i) => { const R = rnd(i * 19 + 5); return { x: R(), y: 0.66 + R() * 0.3, p: R() * 6.28 } })
  const birds = Array.from({ length: 4 }, (_, i) => ({ x: i * 0.23, y: 0.16 + i * 0.04, p: i }))

  function frame(now: number) {
    raf = requestAnimationFrame(frame)
    const minDt = 1000 / 30
    if (!running || now - last < minDt) return
    if (slow && frozen) return
    last = now
    const t = now / 1000
    const h = opts.hour(), wx = opts.weather()
    const k = `${W}x${H}|${Math.round(h * 6)}|${wx.code}|${Math.round(wx.cloud / 20)}`
    if (k !== key) { key = k; build(h, wx) }
    const { night, dusk } = phase(h)
    mouse.x += (mouse.tx - mouse.x) * 0.06; mouse.y += (mouse.ty - mouse.y) * 0.06
    const sway = opts.reduce ? 0 : Math.sin(t * 0.25) * 0.15
    const px = mouse.x + sway, py = mouse.y

    ctx.imageSmoothingEnabled = false
    ctx.drawImage(skyC!, 0, 0)

    // bintang
    if (night > 0.05) for (const s of stars) {
      const a = night * (0.45 + 0.55 * Math.sin(t * 1.6 + s.p * 3)) * (1 - Math.min(1, wx.cloud / 90))
      if (a <= 0.05) continue
      ctx.fillStyle = `rgba(255,255,240,${a})`; ctx.fillRect(Math.round(s.x * W), Math.round(s.y * HZ), 1, 1)
      if (s.b > 0.93) { ctx.fillStyle = `rgba(255,255,240,${a * 0.4})`; ctx.fillRect(Math.round(s.x * W) - 1, Math.round(s.y * HZ), 3, 1); ctx.fillRect(Math.round(s.x * W), Math.round(s.y * HZ) - 1, 1, 3) }
    }

    // lapisan awan berlapis bergeser pelan (digulung tanpa sambungan)
    if (cloudLayer) {
      const cx0 = -((t * 1.2) % (W * 2)) - px * 3
      ctx.drawImage(cloudLayer, Math.round(cx0), Math.round(-py * 2)); ctx.drawImage(cloudLayer, Math.round(cx0 + W * 2), Math.round(-py * 2))
    }
    // matahari / bulan
    const sunUp = h >= 5.3 && h <= 19.1
    const arc = sunUp ? (h - 5.3) / 13.8 : ((h + 24 - 19.1) % 24) / 10.2
    const bx = Math.round(W * (0.7 - 0.42 * arc) - px * 2), by = Math.round(HZ - Math.sqrt(Math.sin(Math.PI * Math.min(1, arc))) * HZ * 0.82 + 4 - py)
    const veil = 1 - Math.min(0.85, (wx.cloud / 100) * (isRain(wx.code) || isSnow(wx.code) ? 1 : 0.6))
    if (sunUp) {
      const r = Math.round(Math.min(W, H) * (0.05 + dusk * 0.05))
      const core = mix([255, 244, 196], [255, 140, 80], dusk), glow = mix([255, 240, 190], [255, 120, 90], dusk)
      for (let ring = 5; ring >= 1; ring--) { ctx.fillStyle = css(glow, (0.08 + dusk * 0.06) * veil); disc(bx, by, r + ring * (3 + Math.round(dusk * 3))) }
      ctx.fillStyle = css(core, veil); disc(bx, by, r)
      ctx.fillStyle = css(mix(core, [255, 255, 255], 0.5), veil); disc(bx - Math.round(r * 0.3), by - Math.round(r * 0.3), Math.max(1, Math.round(r * 0.35)))
      // sinar matahari diagonal saat langit cerah
      if (veil > 0.6 && night < 0.3) {
        ctx.fillStyle = css([255, 248, 210], 0.05 * veil)
        for (let i = 0; i < 4; i++) { ctx.beginPath(); const a0 = 1.3 + i * 0.32 + Math.sin(t * 0.2 + i) * 0.03; ctx.moveTo(bx, by); ctx.lineTo(bx + Math.cos(a0) * H * 2, by + Math.sin(a0) * H * 2); ctx.lineTo(bx + Math.cos(a0 + 0.08) * H * 2, by + Math.sin(a0 + 0.08) * H * 2); ctx.fill() }
      }
    } else {
      const r = Math.round(Math.min(W, H) * 0.045)
      ctx.fillStyle = css([200, 210, 255], 0.1 * veil); disc(bx, by, r + 6)
      ctx.fillStyle = css([246, 244, 228], veil)
      const ox = Math.round(r * 0.55), oy = -Math.round(r * 0.3)
      for (let y = -r; y <= r; y++) for (let x = -r; x <= r; x++) if (x * x + y * y <= r * r && (x - ox) ** 2 + (y - oy) ** 2 > r * r) ctx.fillRect(bx + x, by + y, 1, 1)
    }

    // lapisan pemandangan + awan di antara
    const sy = Math.min(1, scrollY / Math.max(1, canvas.clientHeight))
    const off = (d: number) => [Math.round(-M - px * M * d * 0.55), Math.round(-py * 4 * d + sy * H * 0.12 * d)] as const
    const cloudCount = 0
    const [ct, cb] = skyColors(h, wx)
    const ccol = mix(mix([255, 255, 255], cb, 0.25), [120, 128, 150], night * 0.6 + (isRain(wx.code) ? 0.35 : 0))
    const csh = mix(ccol, ct, 0.35)
    for (let i = 0; i < cloudCount; i++) {
      const cl = clouds[i]
      const img = cloudImg(cl.seed, cl.s * (W / 320), ccol, csh)
      const x = ((cl.x + t * cl.v) % (W + img.width * 2)) - img.width
      ctx.globalAlpha = isRain(wx.code) ? 0.95 : 0.9
      ctx.drawImage(img, Math.round(x - px * 3), Math.round(cl.y * HZ - py * 2))
    }
    ctx.globalAlpha = 1
    for (const L of layers) { const [ox, oy] = off(L.depth); ctx.drawImage(L.c, ox, oy) }

    // kilau air sungai
    const [gx, gy] = off(1)
    if (!opts.reduce) for (let i = 0; i < 60; i++) {
      const rr = river[Math.floor(((i * 7919 + Math.floor(t * 3) * 131) % river.length))]
      if (!rr) continue
      const w = rr.x1 - rr.x0; if (w < 3) continue
      const x = rr.x0 + ((i * 37 + Math.floor(t * 6) * 11) % w)
      const a = 0.35 + 0.35 * Math.sin(t * 4 + i)
      ctx.fillStyle = night > 0.5 ? `rgba(220,230,255,${a * 0.6})` : `rgba(255,255,255,${a})`
      ctx.fillRect(x + gx, rr.y + gy, (i % 3) + 1, 1)
    }
    // pantulan matahari di sungai saat senja
    if (sunUp && dusk > 0.2) for (const rr of river) if ((rr.y + Math.floor(t * 4)) % 3 === 0) {
      const cx = Math.round(bx + (rr.x0 + rr.x1) / 2 * 0) ; void cx
      const mid = (rr.x0 + rr.x1) >> 1
      ctx.fillStyle = `rgba(255,170,110,${0.35 * dusk * veil})`; ctx.fillRect(mid + gx - 1, rr.y + gy, 2 + ((rr.y * 3) % 3), 1)
    }

    // hewan bergerak pelan (siang); malam hari diam (tidur)
    const still = night > 0.6 || opts.reduce
    for (const a of animals) {
      const spr = SPRITES[a.kind], k = a.k
      let x = a.x, y = a.y, dir = 1
      if (a.kind === 'duck') {
        const rr = river[a.y - HZ]; if (!rr || rr.x1 - rr.x0 < 6 * k) continue
        const u = (Math.sin(t * 0.05 + a.ph * 6.28) + 1) / 2
        x = rr.x0 + 2 + u * (rr.x1 - rr.x0 - spr[0].length * k - 4); dir = Math.cos(t * 0.05 + a.ph * 6.28) > 0 ? 1 : -1
        y = a.y + (still ? 0 : Math.round(Math.sin(t * 2 + a.ph * 9) * 0.5))
      } else if (!still) {
        const v = Math.sin(t * 0.06 + a.ph)
        x = a.x + v * a.range; dir = Math.cos(t * 0.06 + a.ph) > 0 ? 1 : -1
      }
      const bob = !still && a.kind !== 'duck' && Math.sin(t * 3 + a.ph * 5) > 0.6 ? 1 : 0 // kepala menunduk makan rumput
      const wSpr = spr[0].length, hSpr = spr.length
      for (let r = 0; r < hSpr; r++) for (let c = 0; c < wSpr; c++) {
        const ch = spr[r][c]; if (ch === '.') continue
        const col = pal[ch]; if (!col) continue
        const cc = dir > 0 ? c : wSpr - 1 - c
        const head = (ch === 'k' || ch === 'p' || ch === 'h') && bob ? 1 : 0
        ctx.fillStyle = css(night > 0.5 ? mix(col, [30, 36, 70], 0.45) : col)
        ctx.fillRect(Math.round(x + cc * k + gx), Math.round(y - (hSpr - r) * k + head * k + gy), k, k)
      }
    }
    // kupu-kupu siang
    if (night < 0.3 && !isRain(wx.code) && !opts.reduce) for (let i = 0; i < 7; i++) {
      const bx2 = Math.round(((i * 0.137 + t * 0.008 * (1 + (i % 3) * 0.3)) % 1) * W), by2 = Math.round(HZ + (H - HZ) * (0.35 + (i % 4) * 0.15) + Math.sin(t * 1.7 + i) * 6)
      const open = Math.sin(t * 14 + i) > 0
      ctx.fillStyle = ['#ffd84a', '#ffffff', '#ff9ad0', '#9ad8ff'][i % 4]
      ctx.fillRect(bx2 - (open ? 1 : 0), by2, open ? 3 : 1, 1); ctx.fillRect(bx2, by2 + 1, 1, 1)
    }
    // burung siang
    if (night < 0.4 && !isRain(wx.code) && !opts.reduce) for (const b of birds) {
      const x = Math.round(((b.x + t * 0.012) % 1.1) * W), y = Math.round(b.y * HZ + Math.sin(t * 1.3 + b.p) * 2)
      const up = Math.sin(t * 8 + b.p) > 0
      ctx.fillStyle = 'rgba(40,40,60,.8)'; ctx.fillRect(x - 1, y - (up ? 1 : 0), 1, 1); ctx.fillRect(x, y, 1, 1); ctx.fillRect(x + 1, y - (up ? 1 : 0), 1, 1)
    }
    // kunang-kunang malam
    if (night > 0.4 && !isRain(wx.code)) for (const f of flies) {
      const x = Math.round(f.x * W + Math.sin(t * 0.7 + f.p) * 6), y = Math.round(f.y * H + Math.cos(t * 0.9 + f.p) * 3)
      const a = night * (0.4 + 0.6 * Math.max(0, Math.sin(t * 2 + f.p * 2)))
      ctx.fillStyle = `rgba(255,236,140,${a})`; ctx.fillRect(x, y, 1, 1)
      ctx.fillStyle = `rgba(255,236,140,${a * 0.25})`; ctx.fillRect(x - 1, y, 3, 1); ctx.fillRect(x, y - 1, 1, 3)
    }
    // hujan / salju
    if (isRain(wx.code) || isSnow(wx.code)) {
      const snow = isSnow(wx.code), n = isStorm(wx.code) ? 160 : wx.code >= 61 ? 120 : 60
      ctx.fillStyle = snow ? 'rgba(255,255,255,.9)' : 'rgba(210,225,255,.55)'
      for (let i = 0; i < n; i++) {
        const d = drops[i]
        const y = ((d.y + t * (snow ? 0.06 : 0.9) * d.v) % 1) * H
        const x = ((d.x + (snow ? Math.sin(t + i) * 0.01 : -y / H * 0.06)) % 1 + 1) % 1 * W
        if (snow) ctx.fillRect(Math.round(x), Math.round(y), 1, 1)
        else { ctx.fillRect(Math.round(x), Math.round(y), 1, 3) }
      }
    }
    if (isFog(wx.code)) { ctx.fillStyle = 'rgba(220,226,236,.35)'; ctx.fillRect(0, HZ - 20, W, H) }
    if (isStorm(wx.code) && !opts.reduce) {
      if (flash <= 0 && Math.random() < 0.004) flash = 1
      if (flash > 0) { ctx.fillStyle = `rgba(235,240,255,${flash * 0.55})`; ctx.fillRect(0, 0, W, H); flash -= 0.12 }
    }
    if (slow) frozen = true
  }
  function disc(cx: number, cy: number, r: number) {
    for (let y = -r; y <= r; y++) { const w = Math.round(Math.sqrt(r * r - y * y)); ctx.fillRect(cx - w, cy + y, w * 2 + 1, 1) }
  }

  const onMove = (e: PointerEvent) => { mouse.tx = (e.clientX / innerWidth) * 2 - 1; mouse.ty = (e.clientY / innerHeight) * 2 - 1 }
  const onTilt = (e: DeviceOrientationEvent) => { if (e.gamma == null || e.beta == null) return; mouse.tx = Math.max(-1, Math.min(1, e.gamma / 25)); mouse.ty = Math.max(-1, Math.min(1, (e.beta - 45) / 30)) }
  const onScroll = () => { scrollY = window.scrollY }
  const onVis = () => { running = !document.hidden }
  const ro = new ResizeObserver(() => size())
  size(); ro.observe(canvas)
  if (!opts.reduce) { addEventListener('pointermove', onMove, { passive: true }); addEventListener('deviceorientation', onTilt, { passive: true }) }
  addEventListener('scroll', onScroll, { passive: true }); document.addEventListener('visibilitychange', onVis)
  raf = requestAnimationFrame(frame)
  return {
    setSlow(v: boolean) { if (!v) frozen = false; slow = v },
    stop() { cancelAnimationFrame(raf); ro.disconnect(); removeEventListener('pointermove', onMove); removeEventListener('deviceorientation', onTilt); removeEventListener('scroll', onScroll); document.removeEventListener('visibilitychange', onVis) },
  }
}
