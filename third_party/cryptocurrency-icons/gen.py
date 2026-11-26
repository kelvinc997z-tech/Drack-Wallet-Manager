#!/usr/bin/env python3
"""Buat aset logo kripto DRACK dari paket npm `cryptocurrency-icons` (spothq, CC0-1.0).

Pakai:  python3 gen.py <folder package/svg/color>
- Menyalin SVG berwarna ke web/public/crypto/<simbol>.svg
- Menulis app/src/main/java/com/example/moneymanager/CryptoIcons.kt (lapisan path + warna, digambar dengan Canvas)
Koin yang tidak ada di paket memakai lencana bulat (warna + teks) — didefinisikan di CryptoIcons.kt/holdings.ts.
"""
import os, re, sys, xml.etree.ElementTree as ET

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
# simbol DRACK → nama file di paket (POL = rebrand MATIC, memakai logo Polygon)
FILES = {s: s.lower() for s in 'BTC ETH SOL BNB XRP USDT USDC DOGE ADA TRX AVAX DOT LINK LTC BCH ATOM UNI XLM ETC FIL AAVE ALGO ICP XMR'.split()}
FILES['POL'] = 'matic'
FILES['MATIC'] = 'matic'
NS = '{http://www.w3.org/2000/svg}'
XL = '{http://www.w3.org/1999/xlink}href'

NUM = re.compile(r'[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?')
ARGS = {'m': 2, 'l': 2, 'h': 1, 'v': 1, 'c': 6, 's': 4, 'q': 4, 't': 2, 'a': 7, 'z': 0}

def norm(d):
    """Path SVG → bentuk eksplisit (angka dipisah spasi, flag busur terpisah) agar mudah diurai di Android."""
    out, i, cmd = [], 0, None
    while i < len(d):
        ch = d[i]
        if ch.isspace() or ch == ',': i += 1; continue
        if ch.isalpha():
            cmd = ch; out.append(ch); i += 1
            if ch in 'zZ': cmd = None
            continue
        n = ARGS[cmd.lower()]
        vals = []
        for k in range(n):
            while i < len(d) and (d[i].isspace() or d[i] == ','): i += 1
            if cmd.lower() == 'a' and k in (3, 4):
                vals.append(d[i]); i += 1  # flag busur: satu digit
            else:
                m = NUM.match(d, i)
                if not m: raise SystemExit(f'path rusak di {d[max(0, i - 10):i + 10]}')
                vals.append(m.group(0)); i = m.end()
        out.append(' '.join(vals))
        if cmd in 'mM': cmd = 'l' if cmd == 'm' else 'L'  # pasangan berikutnya setelah moveto = lineto
    return ' '.join(out)

def color(c):
    c = c.strip()
    if re.fullmatch(r'#[0-9a-fA-F]{3}', c): c = '#' + ''.join(ch * 2 for ch in c[1:])
    return c.upper() if re.fullmatch(r'#[0-9a-fA-F]{6}', c) else None

def layers(path):
    root = ET.parse(path).getroot()
    ids = {e.get('id'): e for e in root.iter() if e.get('id')}
    out = []
    def walk(e, fill, rule, alpha, dx, dy):
        tag = e.tag.replace(NS, '')
        if tag in ('defs', 'filter', 'title', 'desc'): return
        if e.get('filter'): return  # bayangan dekoratif dilewati
        fill = e.get('fill', fill); rule = e.get('fill-rule', rule)
        alpha *= float(e.get('opacity', 1)) * float(e.get('fill-opacity', 1))
        m = re.fullmatch(r'translate\(([-\d.]+)[ ,]+([-\d.]+)\)', e.get('transform', '') or 'translate(0 0)')
        if not m: raise SystemExit(f'transform tak didukung di {path}: {e.get("transform")}')
        dx += float(m.group(1)); dy += float(m.group(2))
        if tag == 'use':
            ref = ids.get((e.get(XL) or e.get('href') or '').lstrip('#'))
            if ref is not None: walk(ref, fill, rule, alpha, dx, dy)
            return
        d = None
        if tag == 'path': d = e.get('d')
        elif tag == 'circle':
            cx, cy, r = (float(e.get(k)) for k in ('cx', 'cy', 'r'))
            d = f'M{cx - r},{cy}a{r},{r} 0 1,0 {2 * r},0a{r},{r} 0 1,0 {-2 * r},0Z'
        if d and fill and fill != 'none':
            c = color(fill)
            if not c: raise SystemExit(f'warna tak didukung di {path}: {fill}')
            out.append((norm(d), c, round(alpha, 3), rule == 'evenodd', dx, dy))
        for ch in e: walk(ch, fill, rule, alpha, dx, dy)
    walk(root, None, None, 1.0, 0.0, 0.0)
    return out

def main(src):
    web = os.path.join(ROOT, 'web', 'public', 'crypto'); os.makedirs(web, exist_ok=True)
    kt = ['package com.example.moneymanager', '',
          '// DIBUAT OTOMATIS oleh third_party/cryptocurrency-icons/gen.py — jangan diubah manual.',
          '// Sumber: paket npm cryptocurrency-icons 0.18.1 (spothq), lisensi CC0-1.0 (lihat third_party/cryptocurrency-icons/LICENSE).', '',
          '/** Satu lapisan logo: path SVG (viewBox 32×32), warna ARGB, isi even-odd, geser. */',
          'class CryptoLayer(val d: String, val color: Long, val evenOdd: Boolean, val dx: Float = 0f, val dy: Float = 0f)', '',
          'object CryptoIconData {', '    val icons: Map<String, List<CryptoLayer>> = mapOf(']
    for sym, f in sorted(FILES.items()):
        p = os.path.join(src, f + '.svg')
        data = open(p, encoding='utf-8').read()
        open(os.path.join(web, sym.lower() + '.svg'), 'w', encoding='utf-8').write(data)
        ls = layers(p)
        items = []
        for d, c, a, eo, dx, dy in ls:
            argb = f'0x{int(round(a * 255)):02X}{c[1:]}'
            items.append(f'CryptoLayer("{d}", {argb}, {str(eo).lower()}' + (f', {dx}f, {dy}f' if dx or dy else '') + ')')
        kt.append(f'        "{sym}" to listOf(\n            ' + ',\n            '.join(items) + '\n        ),')
    kt[-1] = kt[-1].rstrip(',')
    kt += ['    )', '}', '']
    open(os.path.join(ROOT, 'app/src/main/java/com/example/moneymanager/CryptoIcons.kt'), 'w', encoding='utf-8').write('\n'.join(kt))
    print('ok', len(FILES), 'koin')

if __name__ == '__main__':
    main(sys.argv[1])
