"""Draga (calamar-submarino): geometría. Media escala, el renderer la dobla. Y hacia abajo, frente -Z, origen en el
centro del casco (parte `pivot`). Los brazos (`arm_<i>_<j>`) coinciden con entity/boss/DredgerPose.java, que lleva las poses.
"""
import math
from nether_remodel_rigs import Rig

PALETTE = {'hull': (62, 74, 84), 'hull2': (82, 96, 106), 'dark': (30, 34, 40), 'edge': (134, 144, 150), 'copper': (168, 98, 50),
           'yellow': (196, 150, 44), 'hazard': (206, 160, 40), 'red': (255, 44, 30), 'keel': (104, 40, 34), 'cable': (44, 46, 50),
           'steel': (150, 158, 164)}
BASE = ((12, -8, -12.5), (-12, -8, -12.5), (13.5, 2, -12.5), (-13.5, 2, -12.5), (10, 10, -12.5), (-10, 10, -12.5))
TIPS = ('shear', 'hook', 'hook', 'shear', 'claw', 'claw')
SEG, SEGMENTS = 8.5, 6
CENTER_Y = 10.4                                     # 24 - 1,7 bloques * 8


def taper(j):
    return 1 - .5 * j / SEGMENTS


def geometry():
    r = Rig()
    n = [0]

    def box(p, m, f, t):
        r.box(p, m, tuple(f), tuple(b - a for a, b in zip(f, t)))

    def sub(parent, at=(0, 0, 0), rot=(0, 0, 0)):
        n[0] += 1
        return r.part(f'x{n[0]}', parent, at, tuple(math.radians(v) for v in rot))

    r.part('pivot', 'root', (0, CENTER_Y, 0))
    r.part('body', 'pivot', (0, 0, -7.5))
    # Casco: diez costados; cada uno lleva sus planchas y sus aros de todos los anillos.
    rings = ((-7, 3, 12), (3, 13, 13), (13, 23, 12.5), (23, 32, 10.5), (32, 39, 7.5), (39, 45, 4))
    for k in range(10):
        p = sub('body', rot=(0, 0, 36 * k))
        for i, (z0, z1, rad) in enumerate(rings):
            half = rad * math.tan(math.pi / 10) + .12
            box(p, 'hull' if i % 2 else 'hull2', (-half, -rad, z0), (half, -rad + 2.8, z1))
            half = (rad + .7) * math.tan(math.pi / 10) + .12
            box(p, 'edge', (-half, -rad - .7, z0 - .75), (half, -rad + .5, z0 + .75))
    for z in (-5, 41):
        box('body', 'dark', (-3.5, -3.5, z), (3.5, 3.5, z + 3))
    # Torreta con periscopio
    box('body', 'hull', (-3.5, -19, 7), (3.5, -11, 20))
    box('body', 'hull2', (-4, -20, 6), (4, -18.5, 21))
    box('body', 'steel', (-.75, -28, 15), (.75, -20, 16.5))
    box('body', 'dark', (-.74, -27.9, 13), (.74, -26.5, 15))
    box('body', 'red', (-2, -17, 6.3), (2, -14.5, 7.1))
    for z in (-4, 7.4, 18.8):
        box('body', 'keel', (-1, 11, z), (1, 14, z + 11))
    for s in (-1, 1):
        fin = r.part('fin_' + ('left' if s > 0 else 'right'), 'body', (s * 9, 0, 30), (0, math.radians(s * 18), 0))
        x = sorted((0, s * 13)); y = sorted((s * 12, s * 14))
        box(fin, 'hull2', (x[0], -.75, -7), (x[1], .75, 10))
        box(fin, 'hazard', (y[0], -1.1, -6), (y[1], 1.1, 11))
        box('body', 'dark', (s * 10 - 3, -7, -11), (s * 10 + 3, -1, -3))
        box('body', 'edge', (s * 10.5 - 3.25, -7.25, -12.5), (s * 10.5 + 3.25, -.75, -10))
        box('body', 'red', (s * 10.5 - 2.25, -6.25, -13.25), (s * 10.5 + 2.25, -1.75, -12.3))
    # Hélice de popa
    r.part('screw', 'body', (0, 0, 46))
    box('screw', 'copper', (-1, -1, -1.5), (1, 1, 2))
    for k in range(4):
        box(sub('screw', rot=(0, 0, 90 * k)), 'copper', (-1.4, -6.5, -.3), (1.4, -.8, .5))
    # Boca: collar, tambor y seis muelas que se cierran
    for k in range(8):
        half = 9 * math.tan(math.pi / 8) + .12
        box(sub('body', rot=(0, 0, 45 * k)), 'edge', (-half, -9, -12), (half, -7, -6.5))
    box('body', 'dark', (-6.5, -6.5, -10), (6.5, 6.5, -6.9))
    r.part('mouth', 'body', (0, 0, -10.2))
    box('mouth', 'red', (-3.5, -3.5, -.4), (3.5, 3.5, .4))
    for k in range(6):
        j = r.part(f'jaw_{k}', sub('mouth', rot=(0, 0, 60 * k)), (0, -7, -1.3), (math.radians(22), 0, 0))
        box(j, 'hazard', (-2.25, -1.5, -5), (2.25, 1.5, 0))
        box(sub(j, (0, 1, -5), (25, 0, 0)), 'steel', (-1.25, -1, -4), (1.25, 1, 0))
    # Brazos: cadena de tramos de celosía. `skin` se estrecha (escala); la cadena no.
    h = 2.75
    for i, base in enumerate(BASE):
        parent = 'pivot'
        for j in range(SEGMENTS):
            seg = r.part(f'arm_{i}_{j}', parent, base if j == 0 else (0, 0, -SEG))
            skin = r.part(f'skin_{i}_{j}', seg)
            r.parts[-1]['scale'] = (taper(j), taper(j), 1)
            box(skin, 'dark', (-h * 1.25, -h * 1.25, -h * .9), (h * 1.25, h * 1.25, h * .9))
            box(skin, 'copper', (-h * 1.5, -h * .55, -h * .55), (h * 1.5, h * .55, h * .55))
            box(skin, 'cable', (-.6, -.6, -SEG), (.6, .6, 0))
            for x in (-1, 1):
                for y in (-1, 1):
                    box(skin, 'yellow', (x * h * .8 - .75, y * h * .8 - .75, -SEG + .05), (x * h * .8 + .75, y * h * .8 + .75, -h * .6))
            span = SEG - h * .6
            ang = math.degrees(math.atan2(h * 1.6, span))
            half = math.hypot(h * 1.6, span) / 2 - .3
            zc = -h * .6 - span / 2
            for s in (-1, 1):
                box(sub(skin, (s * h * .8, 0, zc), (s * ang, 0, 0)), 'yellow', (-.5, -.5, -half), (.5, .5, half))
                box(sub(skin, (0, s * h * .8, zc), (0, s * ang, 0)), 'yellow', (-.5, -.5, -half), (.5, .5, half))
            if j == 2:
                box(skin, 'red', (-1, -h * 1.45, -5.2), (1, -h * 1.08, -3.2))
            parent = seg
        tip = r.part(f'tip_{i}', parent, (0, 0, -SEG))
        w = 2.75
        box(tip, 'dark', (-w, -w * .8, -w * 1.4), (w, w * .8, w * .4))
        kind = TIPS[i]
        if kind == 'hook':
            box(tip, 'steel', (-1, -1.1, -9.5), (1, 1.1, -3.6))
            box(tip, 'steel', (-.98, -1, -11.5), (.98, 8.5, -9.4))
            box(tip, 'steel', (-.96, 6.6, -9.5), (.96, 8.4, -5))
            box(tip, 'edge', (-.7, 6.0, -6), (.7, 7.6, -3.4))
        else:
            blades = ((-1, 0), (1, 0)) if kind == 'shear' else ((0, 0), (0, 120), (0, 240))
            for b, (d, roll) in enumerate(blades):
                hold = tip if kind == 'shear' else sub(tip, rot=(0, 0, roll))
                f = r.part(f'finger_{i}_{b}', hold, (0, d * .8 if d else -1, -3.6), (math.radians(d * 24 if d else 38), 0, 0))
                if kind == 'shear':
                    box(f, 'hazard', (-1.2 + b * .1, -1.2, -7), (1.2 + b * .1, 1.2, 0))
                    box(sub(f, (0, 0, -6.6), (d * -38, 0, 0)), 'steel', (-.8 + b * .1, -1, -7), (.8 + b * .1, 1, 0))
                else:
                    box(f, 'hull2', (-1, -.8, -6), (1, .8, 0))
                    box(sub(f, (0, 0, -5.7), (-62, 0, 0)), 'steel', (-.8, -.8, -6), (.8, .8, 0))
    for i, c in enumerate(c for p in r.parts for c in p['cubes']):
        c['inset'] = round((i % 400 + 1) * .00012, 6)
    return r
