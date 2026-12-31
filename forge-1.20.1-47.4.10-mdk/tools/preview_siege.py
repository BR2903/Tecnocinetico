"""La Araña de Asedio con su textura real: python tools/preview_siege.py  -> build/jefes/arana_poses.png
Las posturas son las mismas cuentas que SiegeSpiderModel.setupAnim (siege_gen.py); si cambias unas, cambia las otras.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

import preview_suppressor as ps
from nether_remodel_gen import key, verify_surfaces
from siege_gen import TEX, pack
from siege_rig import geometry

OUT = Path(__file__).resolve().parent.parent / 'build/jefes'
_tex = ps.rz.tex_path
ps.rz.tex_path = lambda ref, t: Path(ref[5:]) if ref.startswith('file:') else _tex(ref, t)
D = math.degrees


def pose(rear=0, pull=0, down=0, dead=0, broken=()):
    """-> (giros en grados, desplazamientos en Y)."""
    down = max(down, dead)
    low, lean = max(down, (0, 0, .12, .28, .5, .75, 1)[len(broken)]), sum(1 if i < 3 else -1 for i in broken)
    rot = {'body': (.1 * pull - .3 * rear, 0, lean * .05 * (1 - .5 * low)), 'abdomen': (.7 * pull + .35 * rear - .3 * low, 0, 0), 'head': (-.2 * down, 0, 0)}
    move = {'body': 4.5 * low - 2 * rear}
    for s in range(2):
        rot[f'gun{s}'] = (.3 * down - rot['body'][0] * (1 - down), 0, 0)
        rot[f'jaw{s}'] = (-.9 * low - .45 * rear, 0, (1 if s == 0 else -1) * .25 * rear)
    for i in range(6):
        side, front = 1 if i < 3 else -1, i % 3 == 0
        lift = .35 * rear if front else 0
        rot[f'leg{i}'] = (0, 0, -side * (lift + .2 * dead - (.75 if i in broken else 0)))
        rot[f'shin{i}'] = (0, 0, side * (lift * (1 - .6 * rear if front else 1) - .4 * low * (1 - dead) + 1.0 * dead))
        move[f'hip{i}'] = 6 * low
    return {k: tuple(D(v) for v in q) for k, q in rot.items()}, move


def elements(uv, **k):
    rig, (rot, move) = geometry(), pose(**k)
    for p in rig.parts:
        x, y, z = p['at']
        p['at'] = (x, y + move.get(p['name'], 0), z)
    return ps.scene(rig, lambda c: uv[key(c)], 'file:' + str(TEX / 'siege_spider.png'), 2.0, pose=rot, hide=[f'shin{i}' if i in k.get('broken', ()) else f'stump{i}' for i in range(6)])


def main():
    ps.OUT.mkdir(parents=True, exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)
    uv, _ = pack(geometry())
    font, W, H = ImageFont.truetype('arial.ttf', 22), 760, 560
    cells = [('En reposo', {}, 208, 14), ('Por detrás', {}, 32, 22), ('Dos patas menos: cojea', {'broken': (0, 4)}, 208, 14),
             ('Cuatro patas menos: se arrastra', {'broken': (0, 1, 3, 5)}, 208, 14), ('Sin patas: búnker en el suelo', {'broken': range(6)}, 208, 14), ('Sin patas, lanzando el haz', {'broken': range(6), 'pull': 1}, 235, 14)]
    sheet = Image.new('RGB', (3 * W, 2 * H), (63, 63, 63))
    d = ImageDraw.Draw(sheet)
    for n, (name, k, yaw, pitch) in enumerate(cells):
        els = elements(uv, **k)
        verify_surfaces(els)
        low = min(e['from'][1] for e in els)
        if low < -3:
            print(f'{name}: se hunde {-low / 16:.2f} bloques en el suelo')
        els += ps.player(-46 if yaw > 90 else 46, -50) + [{'from': [-64, 0, -64], 'to': [64, 70, 64], 'faces': {}}]
        pic = ps.rz.render({'textures': {}, 'elements': els}, yaw, pitch, 4.7, size=W)
        at = (n % 3 * W, n // 3 * H)
        sheet.paste(pic.crop((0, (W - H) // 2, W, (W + H) // 2)), at)
        d.text((at[0] + 14, at[1] + 10), name, font=font, fill='#ffd9a0')
    sheet.save(OUT / 'arana_poses.png')


if __name__ == '__main__':
    main()
