#!/usr/bin/env python3
"""Satu sumber tema kustom + maskot DRACK. Menghasilkan:
  web/src/data/themes.gen.ts, app/.../moneymanager/ThemesGen.kt, app/src/main/res/drawable/mascot_*.xml
Jalankan ulang setelah mengubah tema:  python3 tools/gen_themes.py
"""
import random
import json, math, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent

# id, nama, grup, gelap?, gratis?, maskot, warna: bg card ink dim accent hero cta ctaInk
# hero cukup tegas untuk teks putih, kecuali hero terang (Thumbelina): teksnya memakai ink (lihat heroInk).
THEMES = [
    ('stroberi', 'Stroberi Susu', 'Lucu', False, True, None, '#FFF0F4 #FFFFFF #3A1D2B #86606F #C2386C #D94B80 #C2386C #FFFFFF'),
    ('matcha', 'Mochi Matcha', 'Lucu', False, False, None, '#F1F6EC #FFFFFF #1F2A1A #5F6C57 #5E8C40 #557A3B #557A3B #FFFFFF'),
    ('boba', 'Bubble Tea', 'Lucu', False, False, None, '#F7EFE4 #FFFBF5 #3B2618 #7E6252 #A0673F #6B4228 #6B4228 #FFFFFF'),
    ('kapas', 'Langit Kapas', 'Lucu', False, False, None, '#EEF1FF #FFFFFF #1E2347 #62678F #5A61CC #6970D8 #5A61CC #FFFFFF'),
    ('kucing', 'Si Oren', 'Karakter', False, True, 'kucing', '#FFF4E8 #FFFFFF #3A2414 #85654D #B0560F #E0731C #B0560F #FFFFFF'),
    ('panda', 'Panpan', 'Karakter', False, False, 'panda', '#F3F4F1 #FFFFFF #1A1A1A #666666 #2F7A4B #1E1E1E #1E1E1E #FFFFFF'),
    ('kelinci', 'Momo', 'Karakter', False, False, 'kelinci', '#FBF1FA #FFFFFF #35203A #7D6385 #9A55BC #A15FC2 #9A55BC #FFFFFF'),
    ('thumbelina', 'Thumbelina', 'Karakter', False, False, None, '#FFF3F6 #FFFFFF #3A1F2A #85616F #B23C70 #F5C7C9 #F5C7C9 #3A1F2A'),
    ('thumbelinamalam', 'Thumbelina Malam', 'Karakter', True, False, None, '#1A0F1C #FFFFFF #3A1F2A #85616F #B23C70 #F5C7C9 #F5C7C9 #3A1F2A'),
    ('hutan', 'Hutan', 'Alam', True, True, None, '#0B1410 #13211A #E8F2EA #93A89A #6FCF97 #1F4D36 #6FCF97 #08130D'),
    ('pasir', 'Pasir Pantai', 'Alam', False, False, None, '#F5EEE3 #FFFDF8 #2E2418 #76685A #9C6A2E #8A5A2B #2E2418 #FFFFFF'),
    ('laut', 'Laut Malam', 'Alam', True, False, None, '#07101F #0E1B30 #E6EEFA #8FA0BA #5AB0F0 #134A7C #5AB0F0 #04101F'),
    ('navy', 'Navy Eksekutif', 'Profesional', False, True, None, '#EEF1F6 #FFFFFF #0F1B33 #56617A #1F3A6B #13264A #13264A #FFFFFF'),
    ('grafit', 'Grafit', 'Profesional', True, False, None, '#111214 #1B1C1F #EDEDED #9A9CA1 #C9CCD1 #2A2C30 #EDEDED #111214'),
    ('emas', 'Emas Hitam', 'Profesional', True, False, None, '#0A0A0A #161512 #F3EEDF #A39D8A #D4AF37 #1F1B10 #D4AF37 #1A1406'),
    ('bank', 'Biru Bank', 'Profesional', False, False, None, '#F4F7FB #FFFFFF #0B1F3A #56677E #0B5BBF #0B63CE #0B5BBF #FFFFFF'),
    ('rainbow', 'Rainbow', 'Lucu', False, False, None, '#FFF8FB #FFFFFF #2A1F3D #6A5E7C #6F35D9 #6F35D9 #6F35D9 #FFFFFF'),
    ('kaca', 'Clear Glass', 'Profesional', False, False, None, '#EAF1FF #FFFFFF #10203A #4B5C76 #2459C9 #1C3D78 #1C3D78 #FFFFFF'),
    ('liquid', 'Liquid Glass', 'Profesional', True, False, None, '#0C0D10 #16181D #F2F3F5 #A0A4AD #C4B5FD #2A2C33 #F2F3F5 #0C0D10'),
    # Kaca: liquid glass (fx 'frost') di atas foto kota & air (web/public/theme/frost-*.webp, app/res/drawable-nodpi/frost_*.webp); satu terang gratis, satu gelap Pro.
    ('salju', 'Kaca Senja', 'Kaca', True, True, None, '#1B1F28 #232936 #FFFFFF #D3D9E4 #A6C8F5 #3A4558 #FFFFFF #1B1F28'),
    ('obsidian', 'Kaca Malam', 'Kaca', True, False, None, '#0A1322 #111C2F #E9F0FA #93A5BF #8DB4E6 #2E4A6E #E9F0FA #0A1322'),
    # Kaca Waktu: latar berganti pagi/siang/sore/malam mengikuti jam (web: data-tod, Android: jam perangkat).
    ('waktu', 'Kaca Waktu', 'Kaca', True, False, None, '#1B1F28 #232936 #FFFFFF #D3D9E4 #A6C8F5 #3A4558 #FFFFFF #1B1F28'),
    # Gradasi: kartu hero berupa gradasi 3 warna (GRAD); 8 warna lain diturunkan dari palet yang sama.
    ('horizon', 'Horizon', 'Gradasi', True, True, None, '#0A0D14 #121A2A #E8EEF8 #8FA0BA #2F8FD8 #0C3A78 #2F8FD8 #04101F'),
    ('ember', 'Amber', 'Gradasi', True, False, None, '#1A0506 #2A0C0E #FFEFE6 #C79A8A #FD9503 #B50102 #FD9503 #2A0C0E'),
    ('peach', 'Peach', 'Gradasi', False, False, None, '#FFF3EE #FFFFFF #3A2229 #8A6A72 #B84A62 #FFCAD4 #B84A62 #FFFFFF'),
    ('reef', 'Reef', 'Gradasi', False, False, None, '#F1FAFD #FFFFFF #06324A #4F7585 #01708F #015C88 #01708F #FFFFFF'),
    ('lime', 'Lime', 'Gradasi', True, False, None, '#0B0B0B #151A0A #F1F6DC #9AA37E #C9F31D #1C2A06 #C9F31D #0B0B0B'),
    ('lagoon', 'Lagoon', 'Gradasi', False, False, None, '#EFFBFE #FFFFFF #03045E #4C6D8A #0077B6 #0077B6 #0077B6 #FFFFFF'),
    ('rose', 'Rose', 'Gradasi', True, False, None, '#0B0B1E #15152E #F6EEF3 #A59BB8 #E0577E #3A2A8C #E0577E #0B0B1E'),
    ('candy', 'Candy', 'Gradasi', False, False, None, '#FFF3F1 #FFFFFF #3A2A4A #7E6A8F #8E5FC4 #FBC2EB #8E5FC4 #FFFFFF'),
    ('tangerine', 'Tangerine', 'Gradasi', False, False, None, '#FFF6E3 #FFFFFF #2B1200 #8A6A45 #C23A00 #FEC83A #FE4801 #2B1200'),
]
# Gradasi hero (atas ke bawah di kartu): tiga warna per tema. Teks hero ikut heroInk (putih, atau ink bila hero terang).
GRAD = {
    'horizon': ['#0A2A5C', '#0C3A78', '#2F8FD8'], 'ember': ['#5A0104', '#B00102', '#FE0102'], 'peach': ['#9D8189', '#F4ACB7', '#FFCAD4'],
    'reef': ['#015C88', '#01808F', '#02A08F'], 'lime': ['#0B0B0B', '#1C2A06', '#53700D'], 'lagoon': ['#03045E', '#0077B6', '#0096C7'],
    'rose': ['#0B0B1E', '#3A2A8C', '#E0577E'], 'candy': ['#A18CD1', '#FBC2EB', '#FF9A9E'], 'tangerine': ['#FE4801', '#FB6001', '#FDAE01'],
}
# Efek di luar 8 warna: rainbow = hero & latar pelangi; glass = kartu tembus pandang di atas latar berwarna.
FX = {'rainbow': 'rainbow', 'kaca': 'glass', 'liquid': 'liquid', 'thumbelina': 'flowers', 'thumbelinamalam': 'flowers', 'salju': 'frost', 'obsidian': 'frost', 'waktu': 'frost', **{i: 'gradient' for i in GRAD}}
# Pelangi tua agar teks putih tetap terbaca (hero juga diberi lapisan gelap tipis).
RAINBOW = ['#E5446D', '#EE6A2C', '#A87800', '#1F9D57', '#2A78E4', '#7A3FE0']
# Thumbelina: Liquid Glass terang di atas taman bunga warna-warni. Satu ubin (x, y dalam 0..1, jari-jari relatif lebar ubin, warna kelopak, warna putik).
def _flowers(n=44, seed=7):
    import random
    rnd = random.Random(seed); out = []
    petals = ['#FF8FB8', '#FFC94D', '#B79CFF', '#7FD4FF', '#FF9E6B', '#FFFFFF']
    while len(out) < n:
        x, y, r = rnd.random(), rnd.random(), rnd.uniform(0.028, 0.052)
        if all((x - a) ** 2 + (y - b) ** 2 > (r + c + 0.018) ** 2 for a, b, c, _, _ in out):
            pc = petals[len(out) % len(petals)]
            out.append((round(x, 3), round(y, 3), round(r, 3), pc, '#FF8A3D' if pc == '#FFC94D' else '#FFD54A'))
    return out


FLOWERS = _flowers()
KEYS = ['bg', 'card', 'ink', 'dim', 'accent', 'hero', 'cta', 'ctaInk']


# ---------- bentuk maskot (viewBox 0 0 120 120), hanya path agar bisa jadi VectorDrawable ----------
def f(x): return f'{x:.1f}'.rstrip('0').rstrip('.')


def ellipse(cx, cy, rx, ry, rot=0.0, n=48):
    a = math.radians(rot); pts = []
    for i in range(n):
        t = 2 * math.pi * i / n
        x, y = rx * math.cos(t), ry * math.sin(t)
        pts.append((cx + x * math.cos(a) - y * math.sin(a), cy + x * math.sin(a) + y * math.cos(a)))
    return 'M' + ' L'.join(f'{f(x)} {f(y)}' for x, y in pts) + ' Z'


def circle(cx, cy, r): return ellipse(cx, cy, r, r)


def eyes(y=66, dx=17, cx=60, r=6.5):
    out = []
    for s in (-1, 1):
        out.append({'d': ellipse(cx + s * dx, y, r * 0.86, r), 'fill': '#2B1B14'})
        out.append({'d': circle(cx + s * dx + 2, y - 2.4, r * 0.34), 'fill': '#FFFFFF'})
    return out


def cheeks(y=76, dx=27, c='#FF8FA8'):
    return [{'d': ellipse(60 + s * dx, y, 7, 4.5), 'fill': c, 'alpha': 0.55} for s in (-1, 1)]


SMILE = {'d': 'M52 79 Q56 84 60 79 Q64 84 68 79', 'stroke': '#2B1B14', 'w': 2.6}

MASCOTS = {
    'kucing': [
        {'d': 'M22 52 L30 14 L54 36 Z', 'fill': '#F29A3E'}, {'d': 'M98 52 L90 14 L66 36 Z', 'fill': '#F29A3E'},
        {'d': 'M29 44 L33 24 L46 37 Z', 'fill': '#FFC2CF'}, {'d': 'M91 44 L87 24 L74 37 Z', 'fill': '#FFC2CF'},
        {'d': ellipse(60, 66, 44, 38), 'fill': '#F5A54D'},
        {'d': 'M60 28 L54 44 L60 42 L66 44 Z', 'fill': '#D97A22'},
        {'d': ellipse(60, 82, 22, 15), 'fill': '#FFF3E4'},
        *eyes(), *cheeks(),
        {'d': 'M56 74 L64 74 L60 78.5 Z', 'fill': '#F07A92'}, SMILE,
        {'d': 'M18 70 L36 72 M18 78 L36 77 M102 70 L84 72 M102 78 L84 77', 'stroke': '#B8651C', 'w': 2},
    ],
    'panda': [
        {'d': circle(28, 34, 14), 'fill': '#1E1E1E'}, {'d': circle(92, 34, 14), 'fill': '#1E1E1E'},
        {'d': ellipse(60, 66, 44, 39), 'fill': '#FFFFFF'},
        {'d': ellipse(60, 66, 44, 39), 'stroke': '#1E1E1E', 'w': 2.4},
        {'d': ellipse(42, 64, 11, 14, 35), 'fill': '#1E1E1E'}, {'d': ellipse(78, 64, 11, 14, -35), 'fill': '#1E1E1E'},
        {'d': circle(43, 63, 4.6), 'fill': '#FFFFFF'}, {'d': circle(77, 63, 4.6), 'fill': '#FFFFFF'},
        {'d': circle(43.8, 63.4, 2.6), 'fill': '#1E1E1E'}, {'d': circle(76.2, 63.4, 2.6), 'fill': '#1E1E1E'},
        *cheeks(y=80, dx=30),
        {'d': ellipse(60, 76, 6, 4), 'fill': '#1E1E1E'}, SMILE | {'d': 'M52 82 Q56 87 60 82 Q64 87 68 82'},
    ],
    'kelinci': [
        {'d': ellipse(42, 26, 11, 27, -10), 'fill': '#FFFFFF'}, {'d': ellipse(78, 26, 11, 27, 10), 'fill': '#FFFFFF'},
        {'d': ellipse(42, 28, 5.5, 19, -10), 'fill': '#FFC2DD'}, {'d': ellipse(78, 28, 5.5, 19, 10), 'fill': '#FFC2DD'},
        {'d': ellipse(60, 72, 42, 36), 'fill': '#FFFFFF'},
        {'d': ellipse(60, 72, 42, 36), 'stroke': '#E7C9EF', 'w': 2.4},
        *eyes(y=70, dx=16), *cheeks(y=80, dx=26, c='#FF9CC8'),
        {'d': 'M56 78 L64 78 L60 82 Z', 'fill': '#F07AA8'}, SMILE | {'d': 'M52 84 Q56 89 60 84 Q64 89 68 84'},
    ],
}


def hex8(c, alpha=1.0):
    return '#' + format(round(alpha * 255), '02X') + c[1:]




def main():
    themes = [dict(id=i, name=n, group=g, dark=d, free=fr, mascot=m, fx=FX.get(i), grad=GRAD.get(i), **dict(zip(KEYS, cs.split()))) for i, n, g, d, fr, m, cs in THEMES]
    # Web memakai palet malam penuh untuk Thumbelina Malam; hanya Android yang menjaga kartu tetap terang (latar saja yang gelap).
    web_themes = [dict(t, **dict(zip(KEYS, '#1A0F1C #2A1830 #FBEAF2 #CDAEBE #FF8FB8 #6B2A55 #FF8FB8 #2A0F1E'.split()))) if t['id'] == 'thumbelinamalam' else t for t in themes]
    ts = ['// Dihasilkan oleh tools/gen_themes.py — jangan diedit manual.',
          'export interface ThemeDef { id: string; name: string; group: string; dark: boolean; free: boolean; mascot: string | null; fx: "rainbow" | "glass" | "liquid" | "flowers" | "frost" | "gradient" | null; grad: string[] | null;',
          '  bg: string; card: string; ink: string; dim: string; accent: string; hero: string; cta: string; ctaInk: string }',
          'export interface MascotShape { d: string; fill?: string; stroke?: string; w?: number; alpha?: number }',
          f'export const THEMES: ThemeDef[] = {json.dumps(web_themes, ensure_ascii=False)}',
          f'export const RAINBOW = {json.dumps(RAINBOW)}',
          '/** Bunga tema Thumbelina: [x, y, jari-jari, kelopak, putik], relatif terhadap lebar ubin. */',
          f'export const FLOWERS: [number, number, number, string, string][] = {json.dumps(FLOWERS)}',
          f'export const MASCOTS: Record<string, MascotShape[]> = {json.dumps(MASCOTS)}', '']
    (ROOT / 'web/src/data/themes.gen.ts').write_text('\n'.join(ts))

    def col(c): return f'Color(0xFF{c[1:]})'
    kt = ['// Dihasilkan oleh tools/gen_themes.py — jangan diedit manual.', 'package com.example.moneymanager', '',
          'import androidx.compose.ui.graphics.Color', 'import com.example.R', '',
          'data class ThemeDef(val id: String, val name: String, val group: String, val dark: Boolean, val free: Boolean, val mascot: Int?, val fx: String?, val grad: List<Color>?,',
          '    val bg: Color, val card: Color, val ink: Color, val dim: Color, val accent: Color, val hero: Color, val cta: Color, val ctaInk: Color)', '',
          'val THEMES = listOf(']
    for t in themes:
        m = f'R.drawable.mascot_{t["mascot"]}' if t['mascot'] else 'null'
        fx = f'"{t["fx"]}"' if t['fx'] else 'null'
        gr = 'listOf(' + ', '.join(col(c) for c in t['grad']) + ')' if t['grad'] else 'null'
        kt.append(f'    ThemeDef("{t["id"]}", "{t["name"]}", "{t["group"]}", {str(t["dark"]).lower()}, {str(t["free"]).lower()}, {m}, {fx}, {gr}, ' + ', '.join(col(t[k]) for k in KEYS) + '),')
    kt += [')', '', 'val RAINBOW = listOf(' + ', '.join(col(c) for c in RAINBOW) + ')', '',
           '/** Bunga tema Thumbelina: x, y, jari-jari (relatif lebar ubin), kelopak, putik. */',
           'data class Flower(val x: Float, val y: Float, val r: Float, val petal: Color, val center: Color)',
           'val FLOWERS = listOf(' + ', '.join(f'Flower({x}f, {y}f, {r}f, {col(p)}, {col(c)})' for x, y, r, p, c in FLOWERS) + ')', '']
    (ROOT / 'app/src/main/java/com/example/moneymanager/ThemesGen.kt').write_text('\n'.join(kt))

    for name, shapes in MASCOTS.items():
        x = ['<?xml version="1.0" encoding="utf-8"?>', '<!-- Dihasilkan oleh tools/gen_themes.py -->',
             '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="120dp" android:height="120dp"',
             '    android:viewportWidth="120" android:viewportHeight="120">']
        for s in shapes:
            if 'fill' in s:
                x.append(f'    <path android:fillColor="{hex8(s["fill"], s.get("alpha", 1))}" android:pathData="{s["d"]}"/>')
            else:
                x.append(f'    <path android:strokeColor="{s["stroke"]}" android:strokeWidth="{s["w"]}" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{s["d"]}"/>')
        x.append('</vector>')
        (ROOT / f'app/src/main/res/drawable/mascot_{name}.xml').write_text('\n'.join(x) + '\n')

    # Widget layar utama mengikuti tema: tiap tema punya latar hero/kartu/chip/tombol (wt_*), dipilih lewat nama di DrackWidget.kt.
    def lum(c):
        v = [int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)]
        v = [x / 12.92 if x <= .03928 else ((x + .055) / 1.055) ** 2.4 for x in v]
        return .2126 * v[0] + .7152 * v[1] + .0722 * v[2]
    def argb(c, a): return '#' + format(round(a * 255), '02X') + c[1:]
    wd = ROOT / 'app/src/main/res/drawable'
    for old in wd.glob('wt_*.xml'): old.unlink()
    NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
    def shape(name, body, radius):
        (wd / f'{name}.xml').write_text(f'<?xml version="1.0" encoding="utf-8"?>\n<!-- Dihasilkan oleh tools/gen_themes.py -->\n<shape {NS} android:shape="rectangle">\n{body}    <corners android:radius="{radius}" />\n</shape>\n')
    for t in themes:
        i, hero_light = t['id'], 1.05 / (lum(t['hero']) + .05) < 3  # sama dengan heroInk di web
        if t['grad']: g3 = t['grad']
        elif t['fx'] == 'rainbow': g3 = [RAINBOW[0], RAINBOW[2], RAINBOW[4]]
        else: g3 = [t['hero']] * 3
        edge = argb('#000000', .12) if hero_light else argb('#FFFFFF', .16)
        over = argb(t['ink'], .12) if hero_light else argb('#FFFFFF', .14)
        shape(f'wt_hero_{i}', f'    <gradient android:angle="315" android:startColor="{argb(g3[0], 1)}" android:centerColor="{argb(g3[1], 1)}" android:endColor="{argb(g3[2], 1)}" />\n    <stroke android:width="1dp" android:color="{edge}" />\n', '@dimen/widget_radius')
        shape(f'wt_card_{i}', f'    <solid android:color="{argb(t["card"], 1)}" />\n    <stroke android:width="1dp" android:color="{argb(t["ink"], .14)}" />\n', '@dimen/widget_radius')
        shape(f'wt_chip_{i}', f'    <solid android:color="{argb(t["ink"], .10)}" />\n', '999dp')
        shape(f'wt_cta_{i}', f'    <solid android:color="{argb(t["cta"], 1)}" />\n', '14dp')
        shape(f'wt_pill_{i}', f'    <solid android:color="{over}" />\n    <stroke android:width="1dp" android:color="{edge}" />\n', '999dp')
        shape(f'wt_tile_{i}', f'    <solid android:color="{over}" />\n    <stroke android:width="1dp" android:color="{edge}" />\n', '14dp')
    (ROOT / 'app/src/main/res/raw').mkdir(exist_ok=True)
    (ROOT / 'app/src/main/res/raw/keep_widget.xml').write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources xmlns:tools="http://schemas.android.com/tools" tools:keep="@drawable/wt_*" />\n')

    def flower_svg(alpha):
        g = []
        for x, y, r, pc, cc in FLOWERS:
            for dx in (-1, 0, 1):  # ubin bersambung di tepi kiri/kanan dan atas/bawah
                for dy in (-1, 0, 1):
                    cx, cy, R = (x + dx) * 400, (y + dy) * 400, r * 400
                    if -R < cx < 400 + R and -R < cy < 400 + R:
                        for k in range(5):
                            a = math.radians(k * 72 + x * 360)
                            g.append(f'<circle cx="{f(cx + math.cos(a) * R * .55)}" cy="{f(cy + math.sin(a) * R * .55)}" r="{f(R * .5)}" fill="{pc}"/>')
                        g.append(f'<circle cx="{f(cx)}" cy="{f(cy)}" r="{f(R * .32)}" fill="{cc}"/>')
        return f'<svg xmlns="http://www.w3.org/2000/svg" width="400" height="400" viewBox="0 0 400 400"><!-- Dihasilkan oleh tools/gen_themes.py --><g opacity="{alpha}">' + ''.join(g) + '</g></svg>\n'
    (ROOT / 'web/public/theme').mkdir(exist_ok=True)
    (ROOT / 'web/public/theme/flowers.svg').write_text(flower_svg(0.75))
    (ROOT / 'web/public/theme/flowers-dark.svg').write_text(flower_svg(0.5))

    assert len({t['id'] for t in themes}) == len(themes)
    assert all(t['mascot'] in MASCOTS for t in themes if t['mascot'])
    print(len(themes), 'tema,', len(MASCOTS), 'maskot')


if __name__ == '__main__':
    main()
