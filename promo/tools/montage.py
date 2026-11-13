#!/usr/bin/env python3
"""Lembar kontak: python3 tools/montage.py hasil.png kolom lebar file1.png file2.png ..."""
import sys
from PIL import Image
out, cols, w, *files = sys.argv[1:]
cols, w = int(cols), int(w)
ims = [Image.open(f).convert('RGB') for f in files]
h = int(w * ims[0].height / ims[0].width)
rows = -(-len(ims) // cols)
sheet = Image.new('RGB', (cols * w, rows * h), (0, 0, 0))
for i, im in enumerate(ims):
    sheet.paste(im.resize((w, h), Image.LANCZOS), ((i % cols) * w, (i // cols) * h))
sheet.save(out)
