"""Armadura de Nulita "Desfase" (usuario, 2026-12-31: eligió la propuesta A tal cual): traje negro con placas de cristal
que flotan sin tocarse y luz violeta en las juntas.
python tools/nullite_armor_gen.py   -> armor_models/nullite.json, textures/models/armor/3d/nullite.png, models/item/nullite_*.json
                                       y la vista previa build/jefes/nulita_armadura.png
Cada placa es un cubo girado ("at" + "rot" en grados); "glow" brilla a oscuras y "back" se esconde con mochila o gadget de espalda
(lo lee client/Armor3DModels). Coordenadas locales de cada hueso, Y hacia abajo, frente -Z.
Los modelos de objeto solo admiten giros de un eje en pasos de 22,5 grados: cada placa usa su giro principal redondeado.
"""
import json
import math
import random

from PIL import Image, ImageDraw, ImageFont

from nether_remodel_gen import faces, key, verify_surfaces
from siege_rig import Build
from suppressor_gen import pack_boxes

from armor3d_gen import PIECE, PIVOT, ROOT, TEX

PAL = {'void': (30, 28, 40), 'gun': (74, 74, 92), 'gun2': (48, 48, 62), 'crys': (128, 84, 200), 'crysd': (82, 54, 138), 'nglow': (216, 168, 255)}


def pixel(mat, x, y, w, h, rng):
    k = rng.uniform(.95, 1.05)
    edge = 1.2 if y == 0 or x == 0 else .72 if y == h - 1 or x == w - 1 else 1
    if mat in ('crys', 'crysd'):                                                   # facetas: bandas en diagonal
        t = (x * 1.3 + y + w) % 5
        k *= 1.42 if t < 1 else 1.16 if t < 2 else .84 if t > 4 else 1
        edge = 1.25 if y == 0 or x == 0 else .8 if y == h - 1 or x == w - 1 else 1
    elif mat == 'void':
        k *= .84 if (x + y) % 2 == 0 else 1.1
    elif mat == 'nglow':
        edge = 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in PAL[mat])


class Armor(Build):
    """Build que apunta a qué pieza (casco, pecho...) pertenece cada cubo."""

    def __init__(self):
        super().__init__()
        self.slot, self.back, self.info = 'head', False, {}
        for bone, at in PIVOT.items():
            self.part(bone, 'root', at)

    def box(self, p, m, f, t):
        super().box(p, m, f, t)
        part = next(q for q in self.r.parts if q['name'] == p)
        c = part['cubes'][-1]
        bone = p if p in PIVOT else part['parent']
        assert bone in PIVOT, 'las placas cuelgan directamente de un hueso'
        self.info[id(c)] = dict(slot=self.slot, bone=bone, back=self.back, cube=c, part=part if p not in PIVOT else None)

    def octo(self, parent, m, r, z0, z1, at=(0, 0)):
        for k in range(4):
            e, s = k * .03, r * .414
            self.box(self.sub(parent, (at[0], at[1], 0), (0, 0, k * 45)), m, (-r, -s, z0 + e), (r, s, z1 - e))


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- casco: por encima de la segunda capa de la skin (0,5)
    b.box(H, 'void', (-4.62, -8.62, -4.62), (4.62, .4, 4.62))
    b.box(H, 'nglow', (-3.9, -5.2, -5), (3.9, -4.2, -4.4))
    b.box(H, 'nglow', (-.5, -4.3, -4.97), (.5, -1.2, -4.43))
    b.plate(H, 'crys', (0, -7.4, -5.2), (7.6, 3, 1.2), (-10, 0, 0))
    for s in (-1, 1):
        b.plate(H, 'crysd', (s * 2.9, -2, -5.3), (3.6, 4.4, 1.2), (8, s * -14, s * 6))
        b.plate(H, 'crys', (s * 5.3, -5.4, .6), (1.2, 5.6, 7), (0, 0, s * 4))
        b.plate(H, 'crysd', (s * 5.5, -9.2, 2.2), (1, 3, 6.4), (24, 0, s * 12))
        b.box(H, 'nglow', (s * 4.5, -2.1, -3), (s * 5, -1.5, 3.4))
    b.plate(H, 'crys', (0, -9.3, 1), (4.4, 1.1, 7.6), (-6, 0, 0))
    b.plate(H, 'crysd', (0, -5, 5.2), (7, 5.4, 1.1))
    # ---- peto y mangas
    b.slot = 'chest'
    b.box(B, 'void', (-4.45, -.1, -2.45), (4.45, 12.22, 2.45))
    for s in (-1, 1):
        b.plate(B, 'crys', (s * 2.35, 2.8, -3.6), (4.1, 4.6, 1.3), (4, s * -10, s * 5))
        b.plate(B, 'crysd', (s * 1.9, 7.2, -3.2), (3.2, 2.8, 1.1), (0, s * -8, 0))
        b.plate(B, 'crysd', (s * 1.7, 10.3, -3.1), (2.9, 2.4, 1.1))
        b.plate(B, 'crys', (s * 2.3, 3.2, 3.5), (3.9, 5.2, 1.2), (-4, s * 10, s * -5))
        b.plate(B, 'crysd', (s * 2, 8.8, 3.2), (3.3, 4, 1.1))
        b.box(B, 'nglow', (s * .2, 5.2, -2.9), (s * 4, 5.6, -2.37))
        b.box(B, 'nglow', (s * .2, 6, 2.36), (s * 4, 6.4, 2.77))
        b.back = True                                                               # aletas de la espalda
        b.plate(B, 'crys', (s * 3.4, -.2, 5.6), (1.4, 8, 2), (-34, s * 22, s * -22))
        b.plate(B, 'crysd', (s * 2.2, 5, 5.4), (1.2, 5.6, 1.7), (-20, s * 12, s * -14))
        b.back = False
    b.octo(B, 'gun2', 1.7, -4.3, -2.4, (0, 3.2))
    b.octo(B, 'nglow', 1, -4.6, -4, (0, 3.2))
    b.box(B, 'gun2', (-1, .6, 2.4), (1, 11, 3.6))
    b.box(B, 'nglow', (-.4, 1.4, 3.4), (.4, 10.4, 3.9))
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'void', (-s * 1.35, -2.45, -2.48 - e), (s * 3.45, 10.25, 2.48 + e))
        b.plate(A, 'crys', (s * 2, -3.9, 0), (6, 1.3, 6.4), (0, 0, s * 16))
        b.plate(A, 'crysd', (s * 4.6, -1.2, 0), (1.2, 4.6, 5.6), (0, 0, s * -8))
        b.plate(A, 'crys', (s * 3.7, -5.6, 0), (1.2, 3.4, 4), (0, 0, s * 30))
        b.plate(A, 'crys', (s * 4.1, 6.4, 0), (1.2, 5.6, 4.6), (0, 0, s * 4))
        b.plate(A, 'crysd', (s * 1.1, 6.2, -3.3), (3.6, 4.6, 1))
        b.box(A, 'nglow', (-s * 1.42, 2.6, -2.6), (s * 3.6, 3.1, 2.6))
        b.plate(A, 'gun', (s * 1.02, 9.6, 0), (4.98, 1.6, 5.2))
        # ---- pantalón: hasta la rodilla; la bota lleva la espinillera
        b.slot = 'legs'
        b.box(L, 'void', (-2.31, -.2 - e, -2.41 - e), (2.31, 9 + e, 2.41 + e))
        b.plate(L, 'crys', (s * .2, 3, -3.2), (3.6, 5, 1.1), (3, 0, 0))
        b.plate(L, 'crysd', (s * 3.1, 3.2, 0), (1.1, 5.4, 4.2))
        b.box(L, 'nglow', (-2.4, 5.9 - e, -2.6 - e), (2.4, 6.3 + e, 2.6 + e))
        b.plate(L, 'crys', (0, 6.5, -3.5), (3.4, 2, 1.4))
        b.slot = 'feet'
        b.box(L, 'void', (-2.37, 7.7 - e, -2.47 - e), (2.37, 12.2 + e, 2.47 + e))
        b.plate(L, 'crysd', (0, 9.6, -3.2), (3.8, 3.6, 1.1))
        b.plate(L, 'crysd', (0, 9, 3.2), (3.8, 4.6, 1))
        b.box(L, 'gun2', (-2.5, 10.6 - e, -4 - e), (2.5, 12.3 + e, 2.9 + e))
        b.plate(L, 'crys', (0, 11, -4.2), (3.4, 1.3, 1.6), (18, 0, 0))
    b.slot = 'legs'
    b.box(B, 'void', (-4.37, 7, -2.37), (4.37, 12.1, 2.37))                            # cintura, bajo el peto
    return b


def atlas(b):
    keys = list(dict.fromkeys(key(i['cube']) for i in b.info.values()))
    at = pack_boxes({k: (math.ceil(2 * (k[1] + k[3])) + 1, math.ceil(k[2] + k[3]) + 1) for k in keys})
    img = Image.new('RGBA', (TEX, TEX))
    for k in keys:
        rng = random.Random(str(k))
        for a in faces(*at[k], *k[1:]).values():
            x0, x1, y0, y1 = math.floor(a[0]), math.ceil(a[2]), math.floor(a[1]), math.ceil(a[3])
            for y in range(y0, y1):
                for x in range(x0, x1):
                    img.putpixel((x, y), (*pixel(k[0], x - x0, y - y0, x1 - x0, y1 - y0, rng), 255))
    img.save(ROOT / 'textures/models/armor/3d/nullite.png')
    return at


def worn(b, uv):
    slots = {s: [] for s in PIECE}
    for i in b.info.values():
        c, p = i['cube'], i['part']
        d = dict(bone=i['bone'], uv=list(uv[key(c)]), **{'from': [round(v, 3) for v in c['xyz']]}, size=[round(v, 3) for v in c['size']])
        if p:
            d |= dict(at=[round(v, 3) for v in p['at']], rot=[round(math.degrees(v), 3) for v in p['rot']])
        if c['material'] == 'nglow':
            d['glow'] = True
        if i['back']:
            d['back'] = True
        slots[i['slot']].append(d)
    (ROOT / 'armor_models/nullite.json').write_text(json.dumps({'texture': [TEX, TEX], 'slots': slots}, indent=1) + '\n', encoding='utf-8')


def items(b, uv):
    for slot, piece in PIECE.items():
        els = []
        for i in (i for i in b.info.values() if i['slot'] == slot):
            c, p, piv = i['cube'], i['part'], PIVOT[i['bone']]
            at, rot = (p['at'], [math.degrees(v) for v in p['rot']]) if p else ((0, 0, 0), (0, 0, 0))
            o = [piv[k] + at[k] for k in range(3)]
            f, t = list(c['xyz']), [a + s for a, s in zip(c['xyz'], c['size'])]
            ax = max(range(3), key=lambda k: abs(rot[k]))
            ang = rot[ax]
            if ang > 67.5:                                                         # octógonos: 90 y 135 = caja tumbada + 0 y 45
                f[0], f[1], t[0], t[1] = -t[1], f[0], -f[1], t[0]
                ang -= 90
            f, t = [v - len(els) * .0023 for v in f], [v + len(els) * .0023 for v in t]      # sin caras en el mismo plano al redondear giros
            ang = max(-45, min(45, round(ang / 22.5) * 22.5))
            e = {'from': [o[0] + f[0], -(o[1] + t[1]), o[2] + f[2]], 'to': [o[0] + t[0], -(o[1] + f[1]), o[2] + t[2]]}
            if ang:
                e['rotation'] = {'origin': [o[0], -o[1], o[2]], 'axis': 'xyz'[ax], 'angle': ang if ax == 1 else -ang}
            e['faces'] = {n: {'uv': [round(v * 16 / TEX, 4) for v in q], 'texture': '#0'} for n, q in faces(*uv[key(c)], *c['size']).items()}
            els.append(e)
        lo, hi = [min(e['from'][k] for e in els) for k in range(3)], [max(e['to'][k] for e in els) for k in range(3)]
        off = [8 - (lo[k] + hi[k]) / 2 for k in range(3)]
        for e in els:
            for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []):
                v[:] = [round(v[k] + off[k], 3) for k in range(3)]
        gui = round(12.5 / max(h - l for l, h in zip(lo, hi)), 3)
        hand = {'rotation': [75, 180, 0], 'translation': [0, 2.5, 0], 'scale': [.3] * 3}
        first = {'rotation': [0, 135, 0], 'translation': [0, 2, 0], 'scale': [.35] * 3}
        tex = 'tecnocinetico:models/armor/3d/nullite'
        (ROOT / f'models/item/nullite_{piece}.json').write_text(json.dumps({
            'credit': 'Tecnocinetico - nullite_armor_gen.py', 'texture_size': [TEX, TEX], 'textures': {'0': tex, 'particle': tex}, 'elements': els,
            'display': {'gui': {'rotation': [18, 200, 0], 'translation': [0, 0, 0], 'scale': [gui] * 3}, 'ground': {'translation': [0, 2, 0], 'scale': [.3] * 3},
                        'fixed': {'rotation': [0, 180, 0], 'scale': [round(gui * .9, 3)] * 3}, 'thirdperson_righthand': hand, 'thirdperson_lefthand': hand,
                        'firstperson_righthand': first, 'firstperson_lefthand': first}}, indent=1), encoding='utf-8')


def preview(b, uv):
    import preview_suppressor as ps
    import preview_siege                                                          # noqa: F401 (deja usar texturas 'file:')
    import render_zbuffer as rz
    tex, out = 'file:' + str(ROOT / 'textures/models/armor/3d/nullite.png'), ps.OUT.parent / 'jefes/nulita_armadura.png'
    walk = {'right_arm': (35, 0, 4), 'left_arm': (-35, 0, -4), 'right_leg': (-35, 0, 0), 'left_leg': (35, 0, 0)}
    rest = {'right_arm': (0, 0, 5), 'left_arm': (0, 0, -5)}
    font, W, Hh = ImageFont.truetype('arial.ttf', 20), 440, 640
    sheet = Image.new('RGB', (5 * W, Hh + 300), (63, 63, 63))
    d = ImageDraw.Draw(sheet)
    cam = [{'from': [-36, -2, -36], 'to': [36, 76, 36], 'faces': {}}]
    for n, (name, yaw, pose, only, back) in enumerate((('De frente', 206, rest, None, True), ('Por detrás', 32, rest, None, True), ('Andando', 235, walk, None, True),
                                                       ('Con mochila: sin aletas', 32, rest, None, False), ('Solo peto y botas', 206, rest, ('chest', 'feet'), True))):
        g = geometry()
        for i in g.info.values():
            if only and i['slot'] not in only or i['back'] and not back:
                q = i['part'] or next(p for p in g.r.parts if p['name'] == i['bone'])
                q['cubes'] = [c for c in q['cubes'] if c is not i['cube']]
        els = ps.scene(g.r, lambda c: uv[key(c)], tex, 2.0, pose=pose)
        verify_surfaces(els)
        sheet.paste(rz.render({'textures': {}, 'elements': els + cam}, yaw, 10, 7.6, size=Hh).crop(((Hh - W) // 2, 0, (Hh + W) // 2, Hh)), (n * W, 0))
        d.text((n * W + 12, 10), name, font=font, fill='#ffd9a0')
    for n, piece in enumerate(PIECE.values()):
        m = json.loads((ROOT / f'models/item/nullite_{piece}.json').read_text(encoding='utf-8'))
        sheet.paste(rz.render(m, 200, 18, 290 / 16 * m['display']['gui']['scale'][0], size=290), (n * W + 70, Hh + 5))
    sheet.save(out)


def main(show=True):
    b = geometry()
    uv = atlas(b)
    worn(b, uv)
    items(b, uv)
    print('Armadura de Nulita:', len(b.info), 'cubos')
    if show:
        preview(b, uv)


if __name__ == '__main__':
    main()
