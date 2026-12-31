"""Vistas del Supresor junto al Warden original (de la caché de Gradle, solo para comparar) y un jugador.
python tools/preview_suppressor.py [lámina.jpg]   ->   build/supresor/comparativa.png
python tools/preview_suppressor.py --ataques      ->   build/supresor/ataques.png
"""
import math
import sys
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import render_zbuffer as rz
from nether_remodel_gen import faces, key, transform, verify_surfaces
from nether_remodel_rigs import Rig
from suppressor_gen import pack
from suppressor_rig import ATTACKS, DOOR, FALL, OPEN as SLUMP, SCALE, anchor, geometry, pose as attack_pose

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'build/supresor'
OPEN = {**SLUMP, 'shield_left': (0, -DOOR, 0), 'shield_right': (0, DOOR, 0)}
GROWTHS = [p['name'] for p in geometry().parts if p['name'].startswith('growth_')]
OFF = ('shield_light_0', 'shield_light_1', 'shield_light_3')
CLIENT = Path.home() / '.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client.jar'


def scene(rig, uv, tex, scale, dx=0., dz=0., yaw=0., pose=None, hide=()):
    m, els, hide = {'root': np.eye(4)}, [], set(hide)
    c0, s0 = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    for p in rig.parts:
        p = dict(p)
        if pose and p['name'] in pose:
            p['rot'] = tuple(a + math.radians(b) for a, b in zip(p['rot'], pose[p['name']]))
        m[p['name']] = m[p['parent']] @ transform(p)
        if p['name'] in hide or p['parent'] in hide:
            hide.add(p['name'])
            continue
        for c in p['cubes']:
            e = c.get('inset', 0)
            x, y, z = [v + e for v in c['xyz']]
            w, h, d = [v - 2 * e for v in c['size']]
            verts = {}
            for f in ('north', 'south', 'east', 'west', 'up', 'down'):
                verts[f] = []
                for q in rz.corners([x, -y - h, z], [x + w, -y, z + d], f):
                    v = m[p['name']] @ np.array([q[0], -q[1], q[2], 1])
                    X, Y, Z = -float(v[0]) * scale, (24 - float(v[1])) * scale, float(v[2]) * scale
                    verts[f].append([X * c0 + Z * s0 + dx, Y, -X * s0 + Z * c0 + dz])
            pts = np.array([v for f in verts.values() for v in f])
            u, v = uv(c)
            els.append({'part': p['name'], 'from': pts.min(0).tolist(), 'to': pts.max(0).tolist(), 'preview_vertices': verts,
                        'faces': {f: {'texture': tex, 'uv': [k / 8 for k in ((q[2], q[1], q[0], q[3]) if f not in ('up', 'down') else q)]} for f, q in faces(u, v, *c['size']).items()}})
    return els


def warden():
    r = Rig()
    r.part('body', 'root', (0, 3, 0)); r.part('head', 'body', (0, -13, 0))
    r.part('ra', 'body', (-13, -13, 1)); r.part('la', 'body', (13, -13, 1)); r.part('rl', 'root', (-5.9, 11, 0)); r.part('ll', 'root', (5.9, 11, 0))
    for part, uv, at, size in (('body', (0, 0), (-9, -13, -4), (18, 21, 11)), ('head', (0, 32), (-8, -16, -5), (16, 16, 10)),
                               ('head', (52, 32), (-24, -25, 0), (16, 16, 0)), ('head', (58, 0), (8, -25, 0), (16, 16, 0)),
                               ('ra', (44, 50), (-4, 0, -4), (8, 28, 8)), ('la', (0, 58), (-4, 0, -4), (8, 28, 8)),
                               ('rl', (76, 48), (-3.1, 0, -3), (6, 13, 6)), ('ll', (76, 76), (-2.9, 0, -3), (6, 13, 6))):
        r.box(part, 'w', at, size)
        next(p for p in r.parts if p['name'] == part)['cubes'][-1]['uv'] = uv
    return r


def player(dx, dz):
    out = []
    for f, t, c in (((-4, 24, -4), (4, 32, 4), 'c49670'), ((-4, 12, -2), (4, 24, 2), '427882'), ((-8, 12, -2), (-4, 24, 2), 'c49670'),
                    ((4, 12, -2), (8, 24, 2), 'c49670'), ((-4, 0, -2), (4, 12, 2), '38424e')):
        path = OUT / f'{c}.png'
        Image.new('RGBA', (4, 4), '#' + c).save(path)
        out.append({'part': 'player', 'from': [f[0] * .9 + dx, f[1] * .9, f[2] * .9 + dz], 'to': [t[0] * .9 + dx, t[1] * .9, t[2] * .9 + dz],
                    'faces': {n: {'texture': 'file:' + str(path), 'uv': [0, 0, 16, 16]} for n in rz.SHADE}})
    return out


def attacks():
    """build/supresor/ataques.png: cada ataque preparado y en el golpe, la caída y el ancla en sus tres estados."""
    rig = geometry()
    uv, _ = pack(rig)
    mine = lambda **k: scene(rig, lambda c: uv[key(c)], 'tecnocinetico:entity/suppressor', SCALE, hide=GROWTHS, **k)
    cells = []
    for name, (_, _, hit) in ATTACKS.items():
        for label, tick in (('prepara', hit - 6), ('golpe', hit + 1 if name != 'CHARGE' else 40)):
            cells.append((f'{name}: {label}', mine(pose=attack_pose(name, tick)), 215))
    cells.append(('Muerto', mine(pose=FALL), 215))
    post = anchor()
    auv, _ = pack(post)
    for name, hide in (('Ancla: alimenta', ('lamp_cyan', 'turn_0', 'turn_1', 'turn_2')), ('Ancla: 2 vueltas', ('lamp_cyan', 'turn_2')), ('Ancla: desviada', ('lamp_red',))):
        cells.append((name, scene(post, lambda c: auv[key(c)], 'tecnocinetico:entity/containment_anchor', 1, hide=hide), 205))
    font, W = ImageFont.truetype('arial.ttf', 18), 420
    sheet = Image.new('RGB', (4 * W, (len(cells) + 3) // 4 * (W + 28)), (30, 35, 42))
    d = ImageDraw.Draw(sheet)
    for k, (name, what, yaw) in enumerate(cells):
        x, y = k % 4 * W, k // 4 * (W + 28)
        half, top = (26, 44) if 'Ancla' in name else (84, 130)
        cam = [{'part': 'cam', 'from': [-half, 0, -half], 'to': [half, top, half], 'faces': {}}]
        sheet.paste(rz.render({'textures': {}, 'elements': what + cam}, yaw, 8, 3 if half > 50 else 8, size=W), (x, y + 28))
        d.text((x + 8, y + 4), name, font=font, fill='#ffd9a0')
    sheet.save(OUT / 'ataques.png')


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    wtex = OUT / 'warden.png'
    with zipfile.ZipFile(CLIENT) as z:
        wtex.write_bytes(z.read('assets/minecraft/textures/entity/warden/warden.png'))
    old = rz.tex_path
    rz.tex_path = lambda ref, tex: Path(ref[5:]) if ref.startswith('file:') else old(ref, tex)
    if '--ataques' in sys.argv:
        return attacks()
    rig = geometry()
    uv, _ = pack(rig)
    mine = lambda hide=GROWTHS, **k: scene(rig, lambda c: uv[key(c)], 'tecnocinetico:entity/suppressor', SCALE, hide=hide, **k)
    try:
        verify_surfaces(mine())
    except ValueError as ex:
        print(str(ex)[:400])
    font = ImageFont.truetype('arial.ttf', 22)
    cells = [('Tamaño: jugador, Warden original y Supresor', mine(dx=22) + scene(warden(), lambda c: c['uv'], 'file:' + str(wtex), 1, dx=-52) + player(-82, 0), 180),
             ('De frente', mine(), 180), ('Tres cuartos', mine(), 212), ('De perfil', mine(), 90), ('Espalda', mine(), 0), ('Pecho: escudo puesto', mine(), 180),
             ('Escudo caído: pecho expuesto', mine(pose=OPEN, hide=OFF), 180)]
    if len(sys.argv) > 1:
        cells.insert(0, ('Tu lámina', Path(sys.argv[1]), 0))
    W, H = 640, 640
    cols = 4
    sheet = Image.new('RGB', (cols * W, (len(cells) + cols - 1) // cols * (H + 34)), (30, 35, 42))
    d = ImageDraw.Draw(sheet)
    for k, (name, what, yaw) in enumerate(cells):
        x, y = k % cols * W, k // cols * (H + 34)
        if isinstance(what, Path):
            im = Image.open(what).convert('RGB')
            im.thumbnail((W, H))
        else:
            half = 90 if 'Tama' in name else 70
            cam = [{'part': 'cam', 'from': [-half, 0, -half], 'to': [half, 122, half], 'faces': {}}]
            if name.startswith('Pecho'):                                         # primer plano: se recorta una imagen más grande
                im = rz.render({'textures': {}, 'elements': what + cam}, yaw, 6, 11, size=1530)
                sheet.paste(im.crop((445, 450, 445 + W, 450 + H)), (x, y + 34))
                d.text((x + 10, y + 5), name, font=font, fill='#ffd9a0')
                continue
            im = rz.render({'textures': {}, 'elements': what + cam}, yaw, 6, 4.6 if half < 80 else 3.6, size=W)
        sheet.paste(im, (x, y + 34))
        d.text((x + 10, y + 5), name, font=font, fill='#ffd9a0')
    sheet.save(OUT / 'comparativa.png')
    print('build/supresor/comparativa.png')


if __name__ == '__main__':
    main()
