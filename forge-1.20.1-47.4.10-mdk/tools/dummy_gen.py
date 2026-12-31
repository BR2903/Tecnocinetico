"""Maniquí de Práctica: textura (64x64), icono (16x16) y vista previa. python tools/dummy_gen.py [--previa]
Las medidas de las piezas son las de PracticeDummyRenderer.createLayer."""
import math
import random
import sys
from pathlib import Path

from PIL import Image

from nether_remodel_gen import faces

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / 'src/main/resources/assets/tecnocinetico/textures'
CANVAS, STITCH, WOOD, RED, WHITE, DARK = (176, 154, 112), (96, 78, 54), (122, 88, 52), (178, 44, 38), (222, 214, 196), (52, 44, 38)
PARTS = {'head': ((0, 0), (8, 8, 8)), 'body': ((16, 16), (8, 12, 4)), 'arm': ((40, 16), (2, 12, 2)), 'leg': ((48, 16), (2, 11, 2)), 'base': ((0, 32), (12, 1, 12))}


def pixel(part, face, x, y, w, h, rng):
    k = rng.uniform(.92, 1.06)
    if part in ('arm', 'leg', 'base'):
        c = tuple(v - 22 for v in WOOD) if (x if part == 'base' else y) % 4 == 3 else WOOD
        if part == 'base' and (x in (0, w - 1) or y in (0, h - 1)):
            c = DARK
    else:
        c = tuple(v - 14 for v in CANVAS) if (x + y) % 2 else CANVAS                                   # trama de la lona
        if y == h - 1 or part == 'body' and x in (0, w - 1):
            c = tuple(v - 40 for v in CANVAS)
        if part == 'body' and face in ('north', 'south'):                                           # diana
            r = math.hypot(x - 3.5, y - 4.5)
            c = RED if r < 1 else WHITE if r < 2.2 else RED if r < 3.4 else c
            if y == 10:
                c = STITCH
        if part == 'head':
            if y == h - 1 and face not in ('up', 'down'):
                c = RED if x % 4 == 0 else STITCH                                                   # cuerda del cuello
            if face == 'north' and y in (2, 3) and x in (1, 2, 5, 6):
                c = DARK                                                                            # ojos: dos botones
            if face == 'north' and y == 6 and 1 < x < 6:
                c = STITCH if x % 2 else c
    return tuple(max(0, min(255, round(v * k))) for v in c) + (255,)


def main():
    im = Image.new('RGBA', (64, 64))
    for part, ((u, v), size) in PARTS.items():
        rng = random.Random(part)
        for face, a in faces(u, v, *size).items():
            x0, x1, y0, y1 = min(a[0], a[2]), max(a[0], a[2]), min(a[1], a[3]), max(a[1], a[3])
            for y in range(y0, y1):
                for x in range(x0, x1):
                    im.putpixel((x, y), pixel(part, face, x - x0, y - y0, x1 - x0, y1 - y0, rng))
    im.save(A / 'entity/practice_dummy.png')
    rows = ('......kkkk......', '.....kccccd.....', '.....kxcxcd.....', '.....kccccd.....', '......rrrr......', '..w.kccccccd.w..', '..wwkcrrrrcdww..', '...wkrwwwwrdw...',
            '....krwrrwrd....', '....krwwwwrd....', '....kcrrrrcd....', '....kddddddd....', '......w..w......', '......w..w......', '...bwwwwwwwwb...', '...bbbbbbbbbb...')
    col = {'k': (206, 186, 144), 'c': CANVAS, 'd': (130, 110, 76), 'x': DARK, 'r': RED, 'w': WOOD, 'b': (72, 52, 34)}
    icon = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                icon.putpixel((x, y), (*(WHITE if ch == 'w' and 7 <= y <= 9 and 4 < x < 11 else col[ch]), 255))
    icon.save(A / 'item/practice_dummy.png')
    if '--previa' in sys.argv:
        import preview_suppressor as ps
        from nether_remodel_rigs import Rig
        tex = ps.rz.tex_path
        ps.rz.tex_path = lambda ref, t: Path(ref[5:]) if ref.startswith('file:') else tex(ref, t)
        r = Rig()
        for name, part, at, rot, xyz in (('head', 'head', (0, 0, 0), .06, (-4, -8, -4)), ('body', 'body', (0, 0, 0), 0, (-4, 0, -2)), ('base', 'base', (0, 0, 0), 0, (-6, 23, -6)),
                                         ('ra', 'arm', (-5, 2, 0), .5, (-2, -2, -1)), ('la', 'arm', (5, 2, 0), -.5, (0, -2, -1)), ('rl', 'leg', (-1.9, 12, 0), 0, (-1, 0, -1)), ('ll', 'leg', (1.9, 12, 0), 0, (-1, 0, -1))):
            r.part(name, 'root', at, (0, 0, rot))
            r.box(name, part, xyz, PARTS[part][1])
        big = Image.new('RGBA', (128, 128))
        big.paste(im, (0, 0))
        out = ROOT / 'build/jefes'
        out.mkdir(parents=True, exist_ok=True)
        big.save(out / 'maniqui_tex.png')
        els = ps.scene(r, lambda c: PARTS[c['material']][0], 'file:' + str(out / 'maniqui_tex.png'), .94)
        sheet = Image.new('RGB', (1000, 420), (63, 63, 63))
        for k, yaw in enumerate((205, 25)):
            sheet.paste(ps.rz.render({'textures': {}, 'elements': els}, yaw, 12, 10, size=400), (k * 400, 10))
        sheet.paste(icon.resize((160, 160), Image.NEAREST), (820, 120), icon.resize((160, 160), Image.NEAREST))
        sheet.save(out / 'maniqui.png')


if __name__ == '__main__':
    main()
