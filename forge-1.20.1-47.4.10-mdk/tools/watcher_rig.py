"""Vigía de la Red, "El Ojo" (elegido por el usuario el 2026-12-31 entre tres propuestas). Y hacia abajo, frente -Z, suelo Y = 24, escala x2.
Partes que se mueven: eye (con lid0/lid1 y radar), ring, gun0/1, capacitor0/1 (o stump0/1 al romperse) y nerve.
BODY_Y y GUN los usa también OverworldGuardianEntity (watcher_gen.py comprueba que coinciden).
"""
import math

import siege_rig
from siege_rig import Build

BODY_Y, GUN, CAPACITOR = 10.4, (10, 13, -4), (7.6, -6.2, 16.6)                   # respecto al cuerpo; CAPACITOR = su centro
PALETTE = {**siege_rig.PALETTE, 'white': (206, 204, 194), 'signal': (176, 40, 34), 'glass': (58, 10, 16), 'cable': (54, 34, 36), 'rust': (124, 72, 44), 'hot': (255, 150, 120)}


def pixel(mat, x, y, w, h, rng):
    if mat not in ('white', 'signal', 'glass', 'cable', 'rust', 'hot'):
        return siege_rig.pixel(mat, x, y, w, h, rng)
    c, k = PALETTE[mat], rng.uniform(.94, 1.05)
    blot = math.sin(x * .9 + w * 1.7) + math.sin(y * .5 + h * 2.3) + math.sin((x + y) * .6 + w)
    if mat == 'hot':
        return tuple(min(255, round(v * rng.uniform(.9, 1.05))) for v in c)
    if mat in ('white', 'signal'):                                                  # esmalte de intemperie: chorretes y desconchones
        if blot > 2.0:
            c = (126, 82, 56)
        elif math.sin(x * 2.3 + w) > .8 and y > h * .35:
            c = tuple(v * .82 for v in c)
    elif mat == 'rust':
        c = (150, 92, 54) if blot > 1.2 else (84, 50, 38) if blot < -1 else c
    if w > 1 and h > 1 and mat != 'glass':
        k *= 1.1 if y == 0 or x == 0 else .74 if y == h - 1 or x == w - 1 else 1
    return tuple(max(0, min(255, round(v * k))) for v in c)


def octo(b, parent, m, r, z0, z1, at=(0, 0), axis='z'):
    """Prisma de ocho lados (cuatro cajas giradas) a lo largo de z o de y."""
    for k in range(4):
        s = round(r * .414, 2)
        if axis == 'z':
            p = b.sub(parent, (at[0], at[1], 0), (0, 0, k * 45)); b.box(p, m, (-r, -s, z0), (r, s, z1))
        else:
            p = b.sub(parent, (at[0], 0, at[1]), (0, k * 45, 0)); b.box(p, m, (-r, z0, -s), (r, z1, s))


def ring(b, parent, m, R, n, w, h, y=0, axis='y', skip=()):
    L = 2 * (R + w / 2) * math.tan(math.pi / n)
    for k in range(n):
        if k in skip: continue
        a = 360 / n * k
        if axis == 'y':
            p = b.sub(parent, (0, y, 0), (0, a, 0)); b.box(p, m[k % len(m)], (-L / 2, -h / 2, R - w / 2), (L / 2, h / 2, R + w / 2))
        else:
            p = b.sub(parent, (0, 0, y), (0, 0, a)); b.box(p, m[k % len(m)], (-L / 2, R - w / 2, -h / 2), (L / 2, R + w / 2, h / 2))


def dish(b, name, parent, at, rot, R, m='white', feed='red'):
    """Plato de antena que mira a -Z: fondo, corona inclinada y receptor en trípode."""
    d = b.part(name, parent, at, rot)
    octo(b, d, m, R * .5, -.6, .8)
    for k in range(8):
        q = b.sub(d, (0, 0, 0), (0, 0, k * 45))
        t = b.sub(q, (0, R * .46, 0), (-28, 0, 0))
        b.box(t, m, (-R * .4, 0, -.5), (R * .4, R * .58, .5))
    octo(b, d, 'dark', R * .3, .7, 2.4)
    for k in range(3):
        a = math.radians(90 + 120 * k)
        b.beam(d, 'steel', (math.cos(a) * R * .7, math.sin(a) * R * .7, -R * .2), (0, 0, -R * .85), .6)
    b.box(d, 'dark', (-1.1, -1.1, -R * .85 - 1), (1.1, 1.1, -R * .85 + 1.2))
    b.box(d, feed, (-.7, -.7, -R * .85 - 1.6), (.7, .7, -R * .85 - .8))
    return d


def gun(b, i, parent, at, rot, skin):
    g = b.part(f'gun{i}', parent, at, rot)
    b.box(g, skin, (-2.2, -2.2, -5), (2.2, 2, 3))
    b.box(g, 'dark', (-1.6, -1.6, -6.4), (1.6, 1.6, 3.8))
    for x in (-.9, .9):
        b.box(g, 'dark', (x - .6, -.6, -15), (x + .6, .6, -6))
    b.box(g, 'steel', (-2, -1.1, -10), (2, 1.1, -8.8))
    b.box(g, 'steel', (-2, -1.2, -16), (2, 1.2, -13.6))
    for x in (-.9, .9):
        b.box(g, 'red', (x - .4, -.4, -16.4), (x + .4, .4, -15.4))


def capacitor(b, i, parent, at, rot=(0, 0, 0), L=9):
    """Punto débil: pila roja entre aros, hacia atrás (+Z)."""
    m = b.part(f'capacitorMount{i}', parent, at, rot)
    octo(b, m, 'dark', 3.2, -2, 1)
    c = b.part(f'capacitor{i}', parent, at, rot)
    octo(b, c, 'red', 2.2, 1, L)
    for z in (1, L * .48, L - .6):
        octo(b, c, 'steel', 3, z, z + 1.3)
    b.box(c, 'chrome', (-.8, -.8, L), (.8, .8, L + 2))


def geometry():
    """El Ojo: cámara de vigilancia gigante con párpados blindados y diafragma, anillo de cuchillas y el nervio óptico arrancado colgando."""
    b = Build()
    b.part('body', 'root', (0, BODY_Y, 0))
    e = b.part('eye', 'body')
    for r, z0, z1, m in ((7, 8, 11, 'dark'), (9.6, 4.4, 8.6, 'white'), (11, -3.4, 4.8, 'white'), (10.4, -7, -3, 'white'), (9, -9, -6.6, 'steel'),
                         (7.4, -9.6, -8.6, 'black'), (5.4, -10.2, -9, 'glass'), (3.4, -10.8, -9.6, 'red'), (1.5, -11.5, -10.4, 'hot')):
        octo(b, e, m, r, z0, z1)
    octo(b, e, 'signal', 11.3, .2, 1.8)
    for k in range(8):                                                             # hojas del diafragma
        q = b.sub(e, (0, 0, -9.8), (0, 0, k * 45 + 10)); t = b.sub(q, (0, 6.4, 0), (0, 0, 24))
        b.box(t, 'steel', (-2.8, -2, -.5 - k * .03), (2.2, 1.4, .2))
    for i, s in enumerate((-1, 1)):                                                # párpados
        l = b.part(f'lid{i}', e, (0, 0, -1), (0, 0, 0))
        for j, (a, w) in enumerate(((16, 9.4), (39, 8.4)) if s < 0 else ((14, 8.8), (34, 7))):
            t = b.sub(l, (0, 0, 0), (s * (90 - a), 0, 0))
            b.box(t, 'black' if j == 1 else 'white', (-w, -2.4 - .1 * j, -13.2 - .12 * j), (w, 2.4 + .1 * j, -11.4))
        for x in (-1, 1):
            t = b.sub(l, (0, 0, 0), (s * 38, 0, 0))
            b.box(t, 'steel', (x * 10.6 - 1, -2, -9), (x * 10.6 + 1, 2, 2))
    for s in (-1, 1):                                                              # bisagras y cabeza del balancín
        p = b.sub('body', (s * 11, 0, 0), (0, 90, 0)); octo(b, p, 'dark', 3.6, -1.4, 1.4); octo(b, p, 'steel', 2, -2.4, 2.4)
    b.part('rotor', 'body', (0, 5, 1), (15, 0, 0))                                 # anillo de cuchillas: se inclina el soporte y gira el anillo
    r = b.part('ring', 'rotor')
    ring(b, r, ('dark',), 13.4, 16, 1.6, 2)
    ring(b, r, ('white', 'white', 'signal', 'signal'), 22, 16, 1.6, 4)
    for k in range(16):
        q = b.sub(r, (0, 0, 0), (0, k * 22.5 + 11, 0)); t = b.sub(q, (0, 0, 17.6), (0, 0, 24))
        b.box(t, 'steel' if k % 4 else 'red', (-1.8, -.3, -4), (1.8, .3, 4))
    for i, s in enumerate((-1, 1)):
        b.beam('body', 'dark', (s * 7, 7, -2), (s * 10, 12, -3), 2)
        gun(b, i, 'body', (s * GUN[0], GUN[1], GUN[2]), (0, 0, 0), 'white')
        b.beam('body', 'dark', (s * 5, -3, 8), (s * 6.4, -5, 11), 2.4)
        capacitor(b, i, 'body', (s * 6.2, -5, 11), (12, s * 14, 0), 9)
        t = b.part(f'stump{i}', 'body', (s * 6.2, -5, 11), (12, s * 14, 0))                # reventado: muñón con las chapas abiertas
        b.box(t, 'black', (-1.8, -1.8, .4), (1.8, 1.8, 2.2))
        for k in range(5):
            q = b.sub(t, (0, 0, .6), (0, 0, k * 72 + 20)); p = b.sub(q, (0, 2.2, 0), (-34 - k * 5, 0, 0)); b.box(p, 'rust', (-.9, -.4, 0), (.9, .4, 3 + k % 3))
    b.beam('body', 'dark', (0, 9, 0), (0, 14, 0), 4)                                    # foco de barrido
    octo(b, 'body', 'steel', 3, 13, 15.4, axis='y'); octo(b, 'body', 'red', 2, 15, 16, axis='y')
    pts = lambda x, z, k: [(x, 3 + k, 10), (x * 1.5, 6 + k, 15 + z), (x * 1.9, 13 + k, 18 + z), (x * 1.6, 20 + k, 17 + z)]
    n = b.part('nerve', 'body')
    for k, (x, z) in enumerate(((-2.6, 0), (0, 2.4), (2.6, 0), (1, -1.5))):
        q = pts(x, z, -k % 3)
        for a, c in zip(q, q[1:]): b.beam(n, 'cable' if k % 2 else 'signal', a, c, 1.7)
        b.box(n, 'chrome', (q[-1][0] - .5, q[-1][1], q[-1][2] - .5), (q[-1][0] + .5, q[-1][1] + 2.4, q[-1][2] + .5))
    b.beam(e, 'steel', (0, -9, 2), (0, -18, 3), 1.6)
    dish(b, 'radar', e, (0, -19, 2), (-20, 0, 0), 6)
    for s in (-1, 1): b.beam(e, 'dark', (s * 5, -9, 4), (s * 7, -20, 6), .7)
    n = 0
    for p in b.r.parts:                                                            # cada cubo encoge un pelo distinto: sin caras en el mismo plano
        for c in p['cubes']:
            c['size'] = tuple(round(v, 3) for v in c['size'])
            c['inset'] = round(.004 + .05 * (n * .618034 % 1), 4)
            n += 1
    return b.r
