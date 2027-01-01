"""Armaduras de placas giradas (Nulita, Piroxita...): lo común a tools/nullite_armor_gen.py y tools/piroxite_armor_gen.py.
Cada placa es un cubo girado ("at" + "rot" en grados); "glow" brilla a oscuras y "back" se esconde con mochila o gadget de espalda
(lo lee client/Armor3DModels). Coordenadas locales de cada hueso, Y hacia abajo, frente -Z.
Los modelos de objeto solo admiten giros de un eje en pasos de 22,5 grados: cada placa usa su giro principal redondeado.
"""
import json
import math
import random

from PIL import Image, ImageDraw, ImageFont

from nether_remodel_gen import faces, key, transform, verify_surfaces
from siege_rig import Build
from suppressor_gen import pack_boxes

from armor3d_gen import PIECE, PIVOT, ROOT, TEX


class Armor(Build):
    """Build que apunta a qué pieza (casco, pecho...) pertenece cada cubo."""

    def __init__(self):
        super().__init__()
        self.slot, self.back, self.info = 'head', False, {}
        for bone, at in PIVOT.items():
            self.part(bone, 'root', at)

    def sub(self, parent, at=(0, 0, 0), rot=(0, 0, 0)):
        if parent in PIVOT:
            return super().sub(parent, at, rot)
        p = next(q for q in self.r.parts if q['name'] == parent)                       # pieza de pieza: se pasa a giro directo del hueso
        m = transform(p) @ transform(dict(at=at, rot=[math.radians(v) for v in rot]))
        angles = math.atan2(m[2, 1], m[2, 2]), -math.asin(max(-1, min(1, m[2, 0]))), math.atan2(m[1, 0], m[0, 0])
        name = super().sub(p['parent'], tuple(float(v) for v in m[:3, 3]), [math.degrees(v) for v in angles])
        self.r.parts[-1]['own'] = rot                                                 # en el objeto solo cabe un giro: el suyo
        return name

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


def atlas(b, name, pixel):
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
    img.save(ROOT / f'textures/models/armor/3d/{name}.png')
    return at


def worn(b, uv, name, glow):
    slots = {s: [] for s in PIECE}
    for i in b.info.values():
        c, p = i['cube'], i['part']
        d = dict(bone=i['bone'], uv=list(uv[key(c)]), **{'from': [round(v, 3) for v in c['xyz']]}, size=[round(v, 3) for v in c['size']])
        if p:
            d |= dict(at=[round(v, 3) for v in p['at']], rot=[round(math.degrees(v), 3) for v in p['rot']])
        if c['material'] in glow:
            d['glow'] = True
        if i['back']:
            d['back'] = True
        slots[i['slot']].append(d)
    (ROOT / f'armor_models/{name}.json').write_text(json.dumps({'texture': [TEX, TEX], 'slots': slots}, indent=1) + '\n', encoding='utf-8')


def items(b, uv, name):
    for slot, piece in PIECE.items():
        els = []
        for i in (i for i in b.info.values() if i['slot'] == slot):
            c, p, piv = i['cube'], i['part'], PIVOT[i['bone']]
            at, rot = (p['at'], p.get('own') or [math.degrees(v) for v in p['rot']]) if p else ((0, 0, 0), (0, 0, 0))
            o = [piv[k] + at[k] for k in range(3)]
            f, t = list(c['xyz']), [a + s for a, s in zip(c['xyz'], c['size'])]
            ax = max(range(3), key=lambda k: abs(rot[k]))
            ang = rot[ax]
            if ax:                                                                 # cuartos de vuelta (ejes y, z) = caja tumbada; queda el resto
                u, v = (0, 1) if ax == 2 else (2, 0)
                ang = (ang + 180) % 360 - 180
                while ang > 45.01:
                    f[u], f[v], t[u], t[v] = -t[v], f[u], -f[v], t[u]
                    ang -= 90
                while ang < -45.01:
                    f[u], f[v], t[u], t[v] = f[v], -t[u], t[v], -f[u]
                    ang += 90
            f, t = [v - len(els) * .0023 for v in f], [v + len(els) * .0023 for v in t]      # sin caras en el mismo plano al redondear giros
            ang = max(-45, min(45, round(ang / 22.5) * 22.5))
            # media vuelta sobre Z (X e Y cambian de signo): si solo se voltea Y, el objeto sale como en un espejo
            e = {'from': [-(o[0] + t[0]), -(o[1] + t[1]), o[2] + f[2]], 'to': [-(o[0] + f[0]), -(o[1] + f[1]), o[2] + t[2]]}
            if ang:
                e['rotation'] = {'origin': [-o[0], -o[1], o[2]], 'axis': 'xyz'[ax], 'angle': ang if ax == 2 else -ang}
            side = {'east': 'west', 'west': 'east'}
            e['faces'] = {side.get(n, n): {'uv': [round(v * 16 / TEX, 4) for v in q], 'texture': '#0'} for n, q in faces(*uv[key(c)], *c['size']).items()}
            els.append(e)
        lo, hi = [min(e['from'][k] for e in els) for k in range(3)], [max(e['to'][k] for e in els) for k in range(3)]
        off = [8 - (lo[k] + hi[k]) / 2 for k in range(3)]
        for e in els:
            for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []):
                v[:] = [round(v[k] + off[k], 3) for k in range(3)]
        gui = round(12.5 / max(h - l for l, h in zip(lo, hi)), 3)
        hand = {'rotation': [75, 180, 0], 'translation': [0, 2.5, 0], 'scale': [.3] * 3}
        first = {'rotation': [0, 135, 0], 'translation': [0, 2, 0], 'scale': [.35] * 3}
        tex = f'tecnocinetico:models/armor/3d/{name}'
        (ROOT / f'models/item/{name}_{piece}.json').write_text(json.dumps({
            'credit': 'Tecnocinetico - plate_armor.py', 'texture_size': [TEX, TEX], 'textures': {'0': tex, 'particle': tex}, 'elements': els,
            'display': {'gui': {'rotation': [18, 200, 0], 'translation': [0, 0, 0], 'scale': [gui] * 3}, 'ground': {'translation': [0, 2, 0], 'scale': [.3] * 3},
                        'fixed': {'rotation': [0, 180, 0], 'scale': [round(gui * .9, 3)] * 3}, 'thirdperson_righthand': hand, 'thirdperson_lefthand': hand,
                        'firstperson_righthand': first, 'firstperson_lefthand': first}}, indent=1), encoding='utf-8')


def turned(model):
    """render_zbuffer no aplica "rotation" de los modelos JSON: le damos los vértices ya girados."""
    from render_zbuffer import corners
    for e in model['elements']:
        rot = e.get('rotation')
        if not rot:
            continue
        o, a, (i, j) = rot['origin'], math.radians(rot['angle']), {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[rot['axis']]
        e['preview_vertices'] = {}
        for f in e['faces']:
            out = []
            for v in corners(e['from'], e['to'], f):
                q, di, dj = list(v), v[i] - o[i], v[j] - o[j]
                q[i], q[j] = o[i] + di * math.cos(a) - dj * math.sin(a), o[j] + di * math.sin(a) + dj * math.cos(a)
                out.append(q)
            e['preview_vertices'][f] = out
    return model


def preview(geometry, uv, name, out):
    import preview_suppressor as ps
    import preview_siege                                                          # noqa: F401 (deja usar texturas 'file:')
    import render_zbuffer as rz
    tex, out = 'file:' + str(ROOT / f'textures/models/armor/3d/{name}.png'), ps.OUT.parent / 'jefes' / out
    walk = {'right_arm': (35, 0, 4), 'left_arm': (-35, 0, -4), 'right_leg': (-35, 0, 0), 'left_leg': (35, 0, 0)}
    rest = {'right_arm': (0, 0, 5), 'left_arm': (0, 0, -5)}
    font, W, Hh = ImageFont.truetype('arial.ttf', 20), 440, 640
    sheet = Image.new('RGB', (5 * W, Hh + 300), (63, 63, 63))
    d = ImageDraw.Draw(sheet)
    cam = [{'from': [-36, -2, -36], 'to': [36, 76, 36], 'faces': {}}]
    for n, (title, yaw, pose, only, back) in enumerate((('De frente', 206, rest, None, True), ('Por detrás', 32, rest, None, True), ('Andando', 235, walk, None, True),
                                                       ('Con mochila: sin aletas', 32, rest, None, False), ('Solo peto y botas', 206, rest, ('chest', 'feet'), True))):
        g = geometry()
        for i in g.info.values():
            if only and i['slot'] not in only or i['back'] and not back:
                q = i['part'] or next(p for p in g.r.parts if p['name'] == i['bone'])
                q['cubes'] = [c for c in q['cubes'] if c is not i['cube']]
        els = ps.scene(g.r, lambda c: uv[key(c)], tex, 2.0, pose=pose)
        verify_surfaces(els)
        sheet.paste(rz.render({'textures': {}, 'elements': els + cam}, yaw, 10, 7.6, size=Hh).crop(((Hh - W) // 2, 0, (Hh + W) // 2, Hh)), (n * W, 0))
        d.text((n * W + 12, 10), title, font=font, fill='#ffd9a0')
    for n, piece in enumerate(PIECE.values()):
        m = json.loads((ROOT / f'models/item/{name}_{piece}.json').read_text(encoding='utf-8'))
        sheet.paste(rz.render(turned(m), 200, 18, 290 / 16 * m['display']['gui']['scale'][0], size=290), (n * W + 70, Hh + 5))
    sheet.save(out)


def build(name, geometry, pixel, glow, out, show=True):
    """Modelo puesto, textura, cuatro objetos y vista previa build/jefes/<out>."""
    b = geometry()
    uv = atlas(b, name, pixel)
    worn(b, uv, name, glow)
    items(b, uv, name)
    print(f'Armadura {name}:', len(b.info), 'cubos')
    if show:
        preview(geometry, uv, name, out)
