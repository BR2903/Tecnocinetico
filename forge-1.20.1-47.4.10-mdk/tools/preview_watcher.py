"""El Vigía de la Red con su textura real: python tools/preview_watcher.py  -> build/jefes/vigia_poses.png
Las posturas son las mismas cuentas que NetworkWatcherModel.setupAnim (watcher_gen.py); si cambias unas, cambia las otras.
"""
import math

from PIL import Image, ImageDraw, ImageFont

import preview_suppressor as ps
import preview_siege                                                              # noqa: F401 (deja usar texturas 'file:')
from nether_remodel_gen import key, verify_surfaces
from preview_siege import OUT
from siege_gen import TEX
from watcher_gen import pack
from watcher_rig import geometry

D = math.degrees


def pose(down=0, lid=.08, pitch=0, broken=(), speed=0):
    lean = (0 in broken) - (1 in broken)
    bx = .2 * speed + .22 * down
    rot = {'body': (bx, 0, lean * .13 + .2 * down), 'eye': (math.radians(pitch) * (1 - down) + .35 * down, 0, 0), 'lid0': (.68 * lid, 0, 0), 'lid1': (-.77 * lid, 0, 0), 'nerve': (.5 * speed + .5 * down, 0, 0)}
    for i in range(2):
        rot[f'gun{i}'] = (math.radians(pitch) * (1 - down) - .15 * down - bx * (1 - down), 0, 0)
    return {k: tuple(D(v) for v in q) for k, q in rot.items()}


def elements(uv, **k):
    broken = k.get('broken', ())
    rig = geometry()
    x, y, z = rig.parts[0]['at']
    rig.parts[0]['at'] = (x, y - 4 * k.get('down', 0), z)
    return ps.scene(rig, lambda c: uv[key(c)], 'file:' + str(TEX / 'network_watcher.png'), 2.0, pose=pose(**k), hide=[f'capacitor{i}' if i in broken else f'stump{i}' for i in range(2)])


def main():
    ps.OUT.mkdir(parents=True, exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)
    uv, _ = pack(geometry())
    font, W, H = ImageFont.truetype('arial.ttf', 22), 760, 600
    cells = [('En reposo', {}, 206, 12), ('Por detrás: los dos condensadores', {}, 30, 20), ('Apuntando hacia abajo', {'lid': .35, 'pitch': 35, 'speed': .3}, 215, 4),
             ('Ojo cerrado: pulso EMP', {'lid': 1}, 206, 12), ('Un condensador menos', {'broken': (0,)}, 30, 20), ('Derribado', {'down': 1, 'lid': .75, 'broken': (0,)}, 206, 12)]
    sheet = Image.new('RGB', (3 * W, 2 * H), (63, 63, 63))
    d = ImageDraw.Draw(sheet)
    for n, (name, k, yaw, pitch) in enumerate(cells):
        els = elements(uv, **k)
        verify_surfaces(els)
        els += ps.player(-60 if yaw > 90 else 60, -40) + [{'from': [-62, -16, -62], 'to': [62, 92, 62], 'faces': {}}]
        pic = ps.rz.render({'textures': {}, 'elements': els}, yaw, pitch, 5, size=W)
        at = (n % 3 * W, n // 3 * H)
        sheet.paste(pic.crop((0, (W - H) // 2, W, (W + H) // 2)), at)
        d.text((at[0] + 14, at[1] + 10), name, font=font, fill='#ffd9a0')
    sheet.save(OUT / 'vigia_poses.png')


if __name__ == '__main__':
    main()
