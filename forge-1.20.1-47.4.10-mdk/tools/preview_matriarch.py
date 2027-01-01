"""La Matriarca con su textura real: python tools/preview_matriarch.py  -> build/jefes/matriarca_poses.png
Las posturas son las mismas cuentas que SwarmMatriarchModel.setupAnim (matriarch_gen.py); si cambias unas, cambia las otras.
"""
import math

from PIL import Image, ImageDraw, ImageFont

import preview_suppressor as ps
import preview_siege                                                              # noqa: F401 (deja usar texturas 'file:')
from matriarch_gen import pack
from matriarch_rig import geometry
from nether_remodel_gen import key, verify_surfaces
from preview_siege import OUT
from siege_gen import TEX


def elements(uv, swing=0, amount=0, rear=0, run=0, slam=0, dead=0, out=0, reach=0, grab=0, hold=0, broken=False):
    lean = -.16 * rear + .2 * run - .45 * slam + .5 * dead - .14 * reach + .14 * grab
    rot, rig = {'upper': (lean, 0, math.cos(swing) * .05 * amount), 'head': (-lean * (1 - dead), 0, 0)}, geometry()
    for i in range(2):
        side, gait = (-1, 1)[i], math.cos(swing + i * math.pi) * amount * (.55 + .35 * run)
        rot[f'arm{i}'] = (-lean + gait - 2.35 * slam + rear * (-.25 + (.22 if i else -.22)) - .5 * dead - .75 * reach - 1.15 * grab - .12 * hold, 0, side * (.16 * slam - .35 * dead - .75 * reach + .3 * grab - .24 * hold))
        rot[f'fore{i}'] = (-.45 * max(0, -gait) - .3 * slam - .35 * rear - .3 * reach - .5 * grab - .3 * hold, 0, 0)
        rot[f'leg{i}'], rot[f'shin{i}'] = (-gait * .8, 0, 0), (max(0, gait) * .7, 0, 0)
    for p in rig.parts:
        if p['name'] == 'upper':
            x, y, z = p['at']
            p['at'] = (x, y - abs(math.sin(swing)) * 1.2 * amount - 2 * run + 4 * dead, z)
    return ps.scene(rig, lambda c: uv[key(c)], 'file:' + str(TEX / 'swarm_matriarch.png'), 2.0, pose={k: tuple(math.degrees(v) for v in q) for k, q in rot.items()}, hide=[f'brood{i}' for i in range(out)] + ['cage' if broken else 'torn'] + (['fetus', 'lining'] if hold else []))


def main():
    ps.OUT.mkdir(parents=True, exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)
    uv, _ = pack(geometry())
    font, W, H = ImageFont.truetype('arial.ttf', 22), 760, 660
    cells = [('En reposo', {}, 206), ('Por detrás: tres crías fuera, tres cápsulas vacías', {'out': 3}, 30), ('Andando sobre los puños', {'swing': .3, 'amount': .8}, 235),
             ('Prepara la embestida', {'rear': 1}, 220), ('Embestida', {'run': 1, 'amount': 1, 'swing': .2}, 235), ('Golpe al suelo: levanta los brazos', {'slam': 1}, 215),
             ('Secuestro: abre los brazos', {'reach': 1}, 206), ('Con un jugador dentro', {'hold': 1}, 206), ('Reja rota: cae aturdida', {'dead': .75, 'broken': True}, 206)]
    sheet = Image.new('RGB', (3 * W, 3 * H), (63, 63, 63))
    d = ImageDraw.Draw(sheet)
    for n, (name, k, yaw) in enumerate(cells):
        els = elements(uv, **k)
        verify_surfaces(els)
        if k.get('hold'):
            inside = ps.player(0, -14.4)
            for e in inside:
                e['from'][1] += 35.2
                e['to'][1] += 35.2
            els += inside
        els += ps.player(-62 if yaw > 90 else 62, -44) + [{'from': [-66, -14, -66], 'to': [66, 124, 66], 'faces': {}}]
        pic = ps.rz.render({'textures': {}, 'elements': els}, yaw, 12, 4.6, size=W)
        at = (n % 3 * W, n // 3 * H)
        sheet.paste(pic.crop((0, (W - H) // 2, W, (W + H) // 2)), at)
        d.text((at[0] + 14, at[1] + 10), name, font=font, fill='#ffd9a0')
    sheet.save(OUT / 'matriarca_poses.png')


if __name__ == '__main__':
    main()
