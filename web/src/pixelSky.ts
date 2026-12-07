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
  [7.5, '#4f97e6', '#bfe4ff'], [12, '#3a8ae4', '#a6dcff'], [16, '#4a90e0', '#ffe0b0'], [17.4, '#4a4f9e', '#ff9a62'],
  [18.2, '#2f2f78', '#ff7a58'], [19, '#1d2156', '#8c4a7a'], [20.2, '#0e1338', '#272d5e'], [24, '#0a0f2e', '#1a2150'],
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

type Layer = { c: HTMLCanvasElement; depth: number }
type Opts = { hour: () => number; weather: () => Weather; reduce: boolean }

export function pixelSky(canvas: HTMLCanvasElement, opts: Opts) {
  const ctx = canvas.getContext('2d')!
  const M = 14 // margin parallax (pixel rendah)
  let W = 320, H = 180, HZ = 100
  let layers: Layer[] = []
  let skyC: HTMLCanvasElement | null = null
  let river: { y: number; x0: number; x1: number }[] = []
  let houses: { x: number; y: number; s: number }[] = []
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
    W = aspect >= 1 ? 384 : 216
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

  /* blob pohon berpixel dengan sisi terang/gelap */
  function blob(g: CanvasRenderingContext2D, cx: number, cy: number, r: number, base: RGB, lt: RGB, seed: number) {
    const R = rnd(seed)
    for (let y = -r; y <= r; y++) for (let x = -r; x <= r; x++) {
      const d = Math.hypot(x, y * 1.1) + (R() - 0.5) * 1.6
      if (d > r) continue
      const s = (x * -0.6 + y * -0.8) / r // arah cahaya kiri atas
      let c = mix(base, [base[0] * 0.55, base[1] * 0.55, base[2] * 0.6], Math.max(0, -s) * 0.9)
      c = mix(c, lt, Math.max(0, s - 0.15) * 0.8)
      if (R() < 0.12) c = mix(c, lt, 0.5)
      g.fillStyle = css(c); g.fillRect(cx + x, cy + y, 1, 1)
    }
  }
  function pine(g: CanvasRenderingContext2D, x: number, by: number, hgt: number, c: RGB, dk: RGB) {
    for (let i = 0; i < hgt; i++) {
      const w = Math.max(0, Math.round((i / hgt) * hgt * 0.42 + ((i % 3) === 2 ? -1 : 0)))
      g.fillStyle = css(c); g.fillRect(x - w, by - hgt + i, w + 1, 1)
      g.fillStyle = css(dk); g.fillRect(x + 1, by - hgt + i, w, 1)
    }
    g.fillStyle = css(dk); g.fillRect(x, by, 1, 2)
  }

  function build(h: number, wx: Weather) {
    const { tint, haze } = light(h, wx)
    const { night, dusk } = phase(h)
    const L = (c: string | RGB, hz = 0) => mix(mul(typeof c === 'string' ? hex(c) : c, tint), haze, hz)
    const LW = W + M * 2
    layers = []

    /* langit + gradasi dither */
    skyC = mk(W, H)
    { const g = skyC.getContext('2d')!; const [top, bot] = skyColors(h, wx)
      const steps = 14
      for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
        const t = Math.min(1, y / (HZ + 6)) * (steps - 1)
        const b = Math.floor(t) + (t - Math.floor(t) > BAYER[(y & 3) * 4 + (x & 3)] ? 1 : 0)
        g.fillStyle = css(mix(top, bot, Math.min(1, b / (steps - 1)))); g.fillRect(x, y, 1, 1)
      }
    }

    /* gunung jauh (2 punggung) */
    { const c = mk(LW, H), g = c.getContext('2d')!
      // puncak bergerigi: noise dipangkatkan supaya muncul puncak, bukan dataran
      const peaks = (x: number, seed: number, f: number) => { const n = fbm(x * f, seed); return Math.pow(n, 1.8) * 1.6 + Math.abs(vnoise(x * f * 3, seed + 9) - 0.5) * 0.25 }
      const ridge2 = (seed: number, amp: number, base: number, f: number, col: RGB, snow: boolean) => {
        for (let x = 0; x < LW; x++) {
          const v = peaks(x, seed, f), top = Math.round(HZ - base - amp * v)
          g.fillStyle = css(col); g.fillRect(x, top, 1, HZ - top + 2)
          const slope = peaks(x + 1, seed, f) - v
          if (slope > 0) { g.fillStyle = css(mix(col, [10, 14, 40], 0.16)); g.fillRect(x, top + 1, 1, HZ - top) }
          else { g.fillStyle = css(mix(col, [255, 255, 255], 0.08)); g.fillRect(x, top, 1, 2) }
          if (snow && v > 0.62) { g.fillStyle = css(mix(col, L('#f4f6ff'), 0.75)); g.fillRect(x, top, 1, Math.round((v - 0.6) * amp * 0.35) + 1) }
        }
      }
      ridge2(11, H * 0.34, H * 0.03, 0.014, L('#7584c4', 0.6), true)
      ridge2(23, H * 0.2, 0, 0.022, L('#5670ae', 0.42), false)
      layers.push({ c, depth: 0.25 })
    }

    /* bukit tengah + pinus */
    { const c = mk(LW, H), g = c.getContext('2d')!; const R = rnd(5)
      const hill = L('#3f8a52', 0.22), hillDk = L('#2e6b42', 0.22)
      const tops: number[] = []
      for (let x = 0; x < LW; x++) {
        const top = Math.round(HZ - H * 0.075 * fbm(x * 0.03, 41) - 1)
        tops.push(top)
        for (let y = top; y < HZ + 3; y++) { g.fillStyle = css((x + y) % 7 === 0 || R() < 0.08 ? hillDk : hill); g.fillRect(x, y, 1, 1) }
      }
      for (let i = 0; i < LW / 5; i++) {
        const x = Math.floor(R() * LW); const hh = 4 + Math.floor(R() * 6)
        pine(g, x, tops[x] + 1 + Math.floor(R() * 2), hh, L('#2f6a40', 0.18), L('#1f4c30', 0.18))
      }
      layers.push({ c, depth: 0.5 })
    }

    /* tanah: sawah, sungai, rumah */
    { const c = mk(LW, H), g = c.getContext('2d')!; const R = rnd(9)
      const fields = ['#8bc34a', '#a5cf4c', '#c9d65a', '#7cb342', '#9ccc65'].map((s) => L(s, 0.06))
      const span = H - HZ
      river = []
      for (let y = HZ; y < H; y++) {
        const d = (y - HZ) / span // 0 cakrawala … 1 depan
        const band = Math.floor(Math.pow(d, 0.55) * 11)
        const base = fields[band % fields.length]
        for (let x = 0; x < LW; x++) {
          let col = base
          const r = R()
          if (r < 0.1 + d * 0.12) col = mix(base, [base[0] * 0.7, base[1] * 0.75, base[2] * 0.6], 0.6)
          else if (r > 0.94) col = mix(base, L('#f2f7a0'), 0.45)
          g.fillStyle = css(col); g.fillRect(x, y, 1, 1)
        }
        // garis pematang
        if (Math.floor(Math.pow(d, 0.55) * 11) !== Math.floor(Math.pow((y + 1 - HZ) / span, 0.55) * 11)) {
          g.fillStyle = css(mix(base, [60, 80, 30], 0.35)); g.fillRect(0, y, LW, 1)
        }
        // sungai berkelok, melebar ke depan
        const cx = LW / 2 + Math.sin(d * 5.2 + 0.6) * LW * 0.16 * (0.25 + d) + (1 - d) * LW * 0.08
        const w = 1 + d * d * W * 0.34 + d * 5
        const x0 = Math.round(cx - w / 2), x1 = Math.round(cx + w / 2)
        river.push({ y, x0, x1 })
      }
      const [sTop, sBot] = skyColors(h, wx)
      const water = mix(mix(sBot, sTop, 0.35), L('#2f7fd0'), 0.45)
      for (const { y, x0, x1 } of river) {
        for (let x = x0; x <= x1; x++) {
          const e = Math.min(x - x0, x1 - x)
          let col = e < 1 ? mix(water, L('#dff3ff'), 0.55) : e < 3 ? mix(water, [10, 30, 70], 0.18) : water
          if (R() < 0.05) col = mix(col, [255, 255, 255], 0.35)
          g.fillStyle = css(col); g.fillRect(x, y, 1, 1)
        }
      }
      // rumah kecil di tepi sungai
      houses = []
      for (const [dd, side, s] of [[0.22, 1, 5], [0.42, -1, 8], [0.12, -1, 4]] as const) {
        const y = Math.round(HZ + dd * span), rv = river[y - HZ]
        const x = side > 0 ? rv.x1 + 4 + s : rv.x0 - 4 - s * 2
        houses.push({ x, y, s })
        const wall = L('#e9d3b8'), wallDk = L('#c7ab8c'), roof = L('#9a4b3c'), roofDk = L('#6e2f27')
        g.fillStyle = css(wall); g.fillRect(x, y - s, s * 2, s)
        g.fillStyle = css(wallDk); g.fillRect(x + s * 2 - Math.max(1, s >> 2), y - s, Math.max(1, s >> 2), s)
        for (let i = 0; i <= s; i++) { g.fillStyle = css(i < s * 0.5 ? roof : roofDk); g.fillRect(x - 1 + i, y - s - i * 0.7 - 1, (s * 2 + 2) - i * 2, 1) }
        const win = night > 0.4 || isStorm(wx.code) ? mix(L('#ffd27a'), [255, 214, 120], 0.8) : L('#7fb8e0')
        g.fillStyle = css(win)
        g.fillRect(x + Math.round(s * 0.35), y - Math.round(s * 0.65), Math.max(1, s >> 2), Math.max(1, s >> 2))
        g.fillRect(x + Math.round(s * 1.25), y - Math.round(s * 0.65), Math.max(1, s >> 2), Math.max(1, s >> 2))
      }
      // pohon kecil sepanjang tepi
      for (let i = 0; i < 26; i++) {
        const y = Math.round(HZ + 3 + R() * span * 0.55), rv = river[y - HZ]
        const left = R() < 0.5, x = left ? rv.x0 - 3 - Math.floor(R() * 26) : rv.x1 + 3 + Math.floor(R() * 26)
        const s = 1 + Math.round(((y - HZ) / span) * 6)
        blob(g, x, y - s, s, L(R() < 0.3 ? '#e58fb4' : '#3f8f4f'), L(R() < 0.3 ? '#ffd0e2' : '#8fd27a'), i * 7 + 3)
        g.fillStyle = css(L('#5a3b2a')); g.fillRect(x, y - 1, 1, 2)
      }
      layers.push({ c, depth: 1 })
    }

    /* depan: pohon sakura besar di sisi + rumput */
    { const c = mk(LW, H), g = c.getContext('2d')!; const R = rnd(77)
      const r0 = Math.round(Math.min(W, H) * 0.16)
      const trunk = L('#4a2f22'), trunkLt = L('#7a5038')
      const tree = (x: number, y: number, r: number, pink: boolean, seed: number) => {
        for (let i = 0; i < r * 2.2; i++) { g.fillStyle = css(i % 4 === 0 ? trunkLt : trunk); g.fillRect(x - 1, y + i, 3, 1) }
        const base = L(pink ? '#e88db6' : '#2f8a4a'), lt = L(pink ? '#ffd6e7' : '#9be07f')
        blob(g, x - r * 0.6, y + r * 0.2, Math.round(r * 0.75), base, lt, seed)
        blob(g, x + r * 0.55, y + r * 0.1, Math.round(r * 0.7), base, lt, seed + 1)
        blob(g, x, y - r * 0.35, r, base, lt, seed + 2)
      }
      tree(M + Math.round(W * 0.04), H - Math.round(r0 * 3.1), r0, true, 101)
      tree(M + W - Math.round(W * 0.03), H - Math.round(r0 * 2.7), Math.round(r0 * 0.9), R() < 2, 202)
      tree(M + Math.round(W * 0.2), H - Math.round(r0 * 1.6), Math.round(r0 * 0.45), false, 303)
      // rumput depan
      const gr = L('#4f9a3a'), grLt = L('#a8dd6a')
      for (let x = 0; x < LW; x++) {
        const hh = 2 + Math.floor(R() * 5)
        for (let i = 0; i < hh; i++) { g.fillStyle = css(i === hh - 1 && R() < 0.5 ? grLt : gr); g.fillRect(x, H - i - 1, 1, 1) }
      }
      if (night > 0.3) { g.fillStyle = css([8, 12, 32], 0.12 * night); g.fillRect(0, 0, LW, H) }
      layers.push({ c, depth: 1.8 })
    }
    void dusk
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

    // matahari / bulan
    const sunUp = h >= 5.6 && h <= 18.6
    const arc = sunUp ? (h - 5.6) / 13 : ((h + 24 - 18.6) % 24) / 11
    const bx = Math.round(W * (0.12 + 0.76 * arc) - px * 2), by = Math.round(HZ - Math.sin(Math.PI * Math.min(1, arc)) * HZ * 0.78 + 4 - py)
    const veil = 1 - Math.min(0.85, (wx.cloud / 100) * (isRain(wx.code) || isSnow(wx.code) ? 1 : 0.6))
    if (sunUp) {
      const r = Math.round(Math.min(W, H) * (0.05 + dusk * 0.03))
      const core = mix([255, 244, 196], [255, 140, 80], dusk), glow = mix([255, 240, 190], [255, 120, 90], dusk)
      for (let ring = 3; ring >= 1; ring--) { ctx.fillStyle = css(glow, 0.12 * veil); disc(bx, by, r + ring * 3) }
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
      ctx.fillStyle = css([246, 244, 228], veil); disc(bx, by, r)
      ctx.fillStyle = skyAtCss(h, wx); disc(bx + Math.round(r * 0.5), by - Math.round(r * 0.3), r)
    }

    // lapisan pemandangan + awan di antara
    const sy = Math.min(1, scrollY / Math.max(1, canvas.clientHeight))
    const off = (d: number) => [Math.round(-M - px * M * d * 0.55), Math.round(-py * 4 * d + sy * H * 0.12 * d)] as const
    const cloudCount = Math.round(3 + (wx.cloud / 100) * 6)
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
  function skyAtCss(h: number, wx: Weather) { const [top, bot] = skyColors(h, wx); return css(mix(top, bot, 0.25)) }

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
