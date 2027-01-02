"""Menyiapkan folder assets untuk APK. Font dikecilkan: hanya huruf Latin dan tanda baca, ketebalan 400-700.
Huruf lain memakai font Android.

Pakai: python3 tools/assets.py <folder hasil>. Butuh fonttools 4.67.0.
"""
import os, shutil, sys
from fontTools.subset import Options, Subsetter
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets')
CHARS = [*range(0x20, 0x180), *range(0x2010, 0x2028), 0x2030, 0x2039, 0x203A, 0x20A9, 0x20AC, 0x2122, 0x2190, 0x2191, 0x2192, 0x2193, 0x2212, 0x2248]

out = sys.argv[1]
os.makedirs(out, exist_ok=True)
for name in ('Ubuntu', 'Inter', 'Atkinson', 'Jakarta', 'Cousine'):
    font = TTFont(f'{ASSETS}/{name}.ttf')
    options = Options()
    options.hinting = False
    options.layout_features = ['kern', 'mark', 'mkmk', 'ccmp', 'locl', 'liga']
    subset = Subsetter(options)
    subset.populate(unicodes=CHARS)
    subset.subset(font)
    if 'fvar' in font:
        axes = {a.axisTag for a in font['fvar'].axes}
        font = instantiateVariableFont(font, {'wght': (400, 400, 700), **({'opsz': 14} if 'opsz' in axes else {})})
    if name == 'Ubuntu':
        # Ubuntu Font Licence mengharuskan nama ini untuk versi yang diubah.
        for record in font['name'].names:
            if record.nameID in (1, 3, 4, 6):
                text = 'Ubuntu derivative Gratisin'
                record.string = text.replace(' ', '') if record.nameID == 6 else text
    font.save(f'{out}/{name}.ttf')
    print(name, os.path.getsize(f'{out}/{name}.ttf'))
for file in ('text.js', 'icons.js', 'Inter-OFL.txt', 'Atkinson-OFL.txt', 'Jakarta-OFL.txt', 'Cousine-OFL.txt', '../UFL.txt'):
    shutil.copy(f'{ASSETS}/{file}', out)
