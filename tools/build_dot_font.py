"""Membuat res/font/nunito_dot_*.ttf untuk tema Titik Matriks: angka Doto ditanam ke Nunito.

Pakai:
  pyftsubset Doto[ROND,wght].ttf --unicodes="U+0030-0039,U+002B-002E,U+0025,U+2212" --layout-features='*' --output-file=doto_digits.ttf
  python3 tools/build_dot_font.py doto_digits.ttf app/src/main/res/font app/src/main/res/font
Doto: https://github.com/oliverlalan/Doto (SIL OFL 1.1). Nunito: SIL OFL 1.1.
"""
import sys, copy
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from fontTools.ttLib.scaleUpem import scale_upem
doto_path, res_dir, out_dir = sys.argv[1:4]
chars = '0123456789.,+-%'
for w, name in [(400,'regular'),(500,'medium'),(600,'semibold'),(700,'bold'),(800,'extrabold')]:
    nun = TTFont(f'{res_dir}/nunito_{name}.ttf')
    assert 'glyf' in nun
    upem = nun['head'].unitsPerEm
    d = instancer.instantiateVariableFont(TTFont(doto_path), {'wght': min(900, w+200), 'ROND': 0})
    if d['head'].unitsPerEm != upem: scale_upem(d, upem)
    dcm, ncm = d.getBestCmap(), nun.getBestCmap()
    order = nun.getGlyphOrder(); n_glyf = nun['glyf']; n_hmtx = nun['hmtx']
    d_glyf = d['glyf']; d_hmtx = d['hmtx']
    replaced = []
    # Glyph gabungan (mis. ellipsis dari tiga "period") dipecah dulu supaya tidak ikut berubah bentuk
    tset = set()
    for ch in chars:
        cp = ord(ch)
        if cp in dcm and cp in ncm:
            tset.update(g for g in order if g == ncm[cp] or g.startswith(ncm[cp] + '.'))
    from fontTools.pens.ttGlyphPen import TTGlyphPen
    gs = nun.getGlyphSet()
    for g in order:
        gl = n_glyf[g]
        if g not in tset and gl.isComposite() and any(c.glyphName in tset for c in gl.components):
            from fontTools.pens.recordingPen import DecomposingRecordingPen
            rec = DecomposingRecordingPen(gs); gs[g].draw(rec)
            pen = TTGlyphPen(None); rec.replay(pen); n_glyf[g] = pen.glyph()
    for ch in chars:
        cp = ord(ch)
        if cp not in dcm or cp not in ncm: continue
        base = ncm[cp]; src = dcm[cp]
        targets = [g for g in order if g == base or g.startswith(base + '.')]
        for g in targets:
            glyph = copy.deepcopy(d_glyf[src])
            if glyph.isComposite():
                glyph = d_glyf[src]; glyph.expand(d_glyf)
                # gabungkan komponen menjadi kontur biasa
                from fontTools.pens.ttGlyphPen import TTGlyphPen
                pen = TTGlyphPen(d.getGlyphSet()); d.getGlyphSet()[src].draw(pen); glyph = pen.glyph()
            n_glyf[g] = glyph
            n_hmtx[g] = d_hmtx[src]
            replaced.append(g)
    nun['glyf'].compile(nun)  # validasi
    out = f'{out_dir}/nunito_dot_{name}.ttf'
    for r in nun['name'].names:
        if r.nameID in (1,4,6,16,17,18,21,22):
            r.string = r.toUnicode().replace('Nunito','DrackDot').replace('nunito','drackdot')
    nun.save(out)
    print(name, len(replaced), replaced[:6])
