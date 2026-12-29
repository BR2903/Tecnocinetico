"""Vistas de la Draga con las poses reales de DredgerPose.java (lo compila y lo ejecuta suelto: no depende de Minecraft).
python tools/preview_dredger.py   ->   build/draga/comparativa.png
"""
import math
import subprocess
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import render_zbuffer as rz
from nether_remodel_gen import pack, key, faces, transform, verify_surfaces
from dredger_rig import geometry

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'build/draga'
CASES = (('Reposo', 0, 0, 0, 0), ('Barrido · aviso', 1, .7, 0, 0), ('Barrido · a mitad', 1, .87, 0, 0), ('Agarre · aviso', 2, .7, 3, 0),
         ('Agarre · golpe', 2, 1, 3, 0), ('Te lleva a la boca', 6, 1, 3, 0), ('Remolino', 3, .6, 0, 0), ('Chatarra · aviso', 4, .7, 0, 0),
         ('Mordisco · aviso', 5, .7, 0, 0), ('Mordisco · golpe', 5, 1, 0, 0), ('Aturdida, un brazo cortado', 7, .5, 0, 1), ('Tres brazos cortados', 0, 0, 0, 0b10110))
MAIN = '''import com.bryanamaya.tecnocinetico.entity.boss.DredgerPose;
public class Dump { public static void main(String[] a) { for (int c = 0; c < a.length; c += 3) for (int i = 0; i < 6; i++) {
 int act = Integer.parseInt(a[c + 2]); StringBuilder b = new StringBuilder();
 for (float f : DredgerPose.target(i, Integer.parseInt(a[c]), Float.parseFloat(a[c + 1]), act, DredgerPose.aim(i, new double[]{-10, 8, -66}), 20)) b.append(f).append(' ');
 System.out.println(b); } } }'''


def poses():
    (OUT / 'java').mkdir(parents=True, exist_ok=True)
    (OUT / 'java/Dump.java').write_text(MAIN)
    pose = ROOT / 'src/main/java/com/bryanamaya/tecnocinetico/entity/boss/DredgerPose.java'
    subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(OUT / 'java'), str(pose), str(OUT / 'java/Dump.java')], check=True)
    args = [str(v) for c in CASES for v in c[1:4]]
    out = subprocess.run(['java', '-cp', str(OUT / 'java'), 'Dump', *args], check=True, capture_output=True, text=True).stdout.split('\n')
    return [[[float(v) for v in out[k * 6 + i].split()] for i in range(6)] for k in range(len(CASES))]


def scene(angles, cut):
    rig = geometry()
    uv, _ = pack(rig)
    m, els, off = {'root': np.eye(4)}, [], set()
    for p in rig.parts:
        p = dict(p)
        n = p['name']
        if n.startswith('arm_'):
            i, j = map(int, n.split('_')[1:])
            p['rot'] = (math.radians(angles[i][2 * j + 1]), math.radians(angles[i][2 * j]), 0)
            if j == 1 and cut >> i & 1:
                off.add(n)
        if p['parent'] in off:
            off.add(n)
        s = np.eye(4)
        s[0, 0], s[1, 1], s[2, 2] = p.get('scale', (1, 1, 1))
        m[n] = m[p['parent']] @ transform(p) @ s
        if n in off:
            continue
        for c in p['cubes']:
            e = c['inset']
            x, y, z = [v + e for v in c['xyz']]
            w, h, d = [v - 2 * e for v in c['size']]
            verts = {}
            for f in ('north', 'south', 'east', 'west', 'up', 'down'):
                verts[f] = []
                for q in rz.corners([x, -y - h, z], [x + w, -y, z + d], f):
                    v = m[n] @ np.array([q[0], -q[1], q[2], 1])
                    verts[f].append([-float(v[0]) * 2, (24 - float(v[1])) * 2, float(v[2]) * 2])
            pts = np.array([v for f in verts.values() for v in f])
            u, v = uv[key(c)]
            els.append({'part': n, 'from': pts.min(0).tolist(), 'to': pts.max(0).tolist(), 'preview_vertices': verts,
                        'faces': {f: {'texture': 'tecnocinetico:entity/dredger', 'uv': [k / 8 for k in q]} for f, q in faces(u, v, *c['size']).items()}})
    return els


def player():
    out = []
    for f, t, c in (((-4, 24, -4), (4, 32, 4), 'c49670'), ((-4, 12, -2), (4, 24, 2), '427882'), ((-8, 12, -2), (-4, 24, 2), 'c49670'),
                    ((4, 12, -2), (8, 24, 2), 'c49670'), ((-4, 0, -2), (4, 12, 2), '38424e')):
        path = OUT / f'{c}.png'
        Image.new('RGBA', (4, 4), '#' + c).save(path)
        a, b = [f[0] * .9 + 20, f[1] * .9, f[2] * .9 - 132], [t[0] * .9 + 20, t[1] * .9, t[2] * .9 - 132]
        out.append({'part': 'player', 'from': a, 'to': b, 'faces': {n: {'texture': 'file:' + str(path), 'uv': [0, 0, 16, 16]} for n in rz.SHADE}})
    return out


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    old = rz.tex_path
    rz.tex_path = lambda ref, tex: Path(ref[5:]) if ref.startswith('file:') else old(ref, tex)
    font = ImageFont.truetype('arial.ttf', 19)
    sheet = Image.new('RGB', (4 * 480, 3 * 400), (22, 26, 32))
    d = ImageDraw.Draw(sheet)
    cam = [{'part': 'cam', 'from': [-115, -20, -165], 'to': [115, 90, 80], 'faces': {}}]
    for k, (case, ang) in enumerate(zip(CASES, poses())):
        els = scene(ang, case[4])
        try:
            verify_surfaces(els)
        except ValueError as ex:
            print(case[0], str(ex)[:300])
        im = rz.render({'textures': {}, 'elements': els + player() + cam}, 215, 16, 1.95, size=560)
        x, y = k % 4 * 480, k // 4 * 400
        sheet.paste(im.crop((40, 95, 520, 465)), (x, y + 28))
        d.text((x + 8, y + 4), case[0], font=font, fill='#ffd9a0')
    sheet.save(OUT / 'comparativa.png')
    print('build/draga/comparativa.png')


if __name__ == '__main__':
    main()
