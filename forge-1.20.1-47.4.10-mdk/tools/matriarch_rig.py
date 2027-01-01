"""Matriarca del Enjambre, "La Nodriza" (elegida por el usuario el 2026-12-31: no quería otro insecto). Y hacia abajo, frente -Z, suelo Y = 24, escala x2.
Coloso que anda sobre los puños. Partes que se mueven: upper (tronco, cabeza y brazos), arm0/1 con fore0/1, leg0/1 con shin0/1, head, fetus y
brood0..5: el huevo de cada cápsula de la espalda, que desaparece mientras su cría está fuera.
"""
import math

import siege_rig
from siege_rig import Build

PALETTE = {**siege_rig.PALETTE, 'mint': (150, 172, 160), 'amber': (196, 120, 30), 'egg': (226, 196, 142), 'hazard': (206, 152, 38), 'flesh': (112, 30, 36), 'cable': (54, 34, 36), 'rust': (124, 72, 44)}


def pixel(mat, x, y, w, h, rng):
    if mat not in ('mint', 'amber', 'egg', 'hazard', 'flesh', 'cable', 'rust'):
        return siege_rig.pixel(mat, x, y, w, h, rng)
    c, k = PALETTE[mat], rng.uniform(.93, 1.05)
    blot = math.sin(x * .9 + w * 1.7) + math.sin(y * .5 + h * 2.3) + math.sin((x + y) * .6 + w)
    if mat == 'mint':                                                              # esmalte de laboratorio con óxido en los bordes
        c = (118, 84, 58) if blot > 2.1 else tuple(v * .84 for v in c) if math.sin(x * 2.3 + w) > .8 and y > h * .35 else c
    elif mat == 'amber': c = (232, 166, 62) if blot > 1.2 else (150, 82, 22) if blot < -1 else c
    elif mat == 'hazard': c = (30, 31, 36) if (x + y) % 6 < 3 else c
    elif mat == 'flesh': c = (150, 46, 48) if blot > 1.3 else (78, 20, 28) if blot < -1.3 else c
    elif mat == 'rust': c = (150, 92, 54) if blot > 1.2 else (84, 50, 38) if blot < -1 else c
    if w > 1 and h > 1 and mat != 'flesh': k *= 1.12 if y == 0 or x == 0 else .72 if y == h - 1 or x == w - 1 else 1
    return tuple(max(0, min(255, round(v * k))) for v in c)


def octo(b, parent, m, r, z0, z1, at=(0, 0), axis='z'):
    """Prisma de ocho lados (cuatro cajas giradas) a lo largo de z o de y."""
    for k in range(4):
        s = round(r * .414, 2)
        if axis == 'z':
            p = b.sub(parent, (at[0], at[1], 0), (0, 0, k * 45)); b.box(p, m, (-r, -s, z0), (r, s, z1))
        else:
            p = b.sub(parent, (at[0], 0, at[1]), (0, k * 45, 0)); b.box(p, m, (-r, z0, -s), (r, z1, s))


def geometry():
    b = Build(); b.part('body', 'root', (0, 0, 0))
    b.box('body', 'dark', (-6, 2, 1), (6, 10, 9)); b.box('body', 'mint', (-7, 6, .4), (7, 9, 9.6))
    b.part('upper', 'body', (0, 4, 4))
    t = b.part('torso', 'upper', (0, 0, 0), (24, 0, 0))
    b.box(t, 'dark', (-9, -19, -5), (9, 0, 5)); b.box(t, 'mint', (-12, -22, -5.6), (12, -13, 6)); b.box(t, 'hazard', (-12.4, -13.4, -6), (12.4, -12, 6.4)); b.box(t, 'steel', (-8, -11, -5.6), (8, -3, 5.6))
    for s in (-1, 1):
        b.beam(t, 'cable', (s * 8, -3, 4), (s * 5, 3, 3), 1.8); b.beam(t, 'cable', (s * 5, -2, -5.4), (s * 10.4, -12, -6.4), 1.4)
        b.beam(t, 'rust', (s * 9.6, -21, 3), (s * 11, -29, 5), 2.4); b.beam(t, 'dark', (s * 10.8, -28, 4.7), (s * 11.2, -30.4, 5.3), 3)
    # incubadora del pecho
    k = b.part('womb', t, (0, -10, -7))
    octo(b, k, 'steel', 7.4, 6.4, 8.2, axis='y'); octo(b, k, 'steel', 7.4, -9, -7.2, axis='y'); octo(b, b.part('lining', k), 'flesh', 5, -7.2, 6.4, axis='y')
    cage, torn = b.part('cage', k), b.part('torn', k)                                  # reja entera o arrancada (se ve una u otra)
    for q in range(-3, 4):
        p = b.sub(cage, (0, 0, 0), (0, q * 30 + 180, 0)); b.box(p, 'steel', (-.6, -7.2, 6.2), (.6, 6.4, 7.2))
        p = b.sub(torn, (0, 0, 0), (0, q * 30 + 180, 0))
        for y, s in ((-7.2, 1), (6.4, -1)): b.box(b.sub(p, (0, y, 6.7), (s * (34 + q % 3 * 12), 0, q * 9)), 'steel', (-.6, 0, -.5), (.6, s * (2.4 + q % 2), .5))
    for s in (-1, 1): b.box(k, 'red', (s * 7, -8.6, -1.6), (s * 8, 7.8, 1.6))
    f = b.part('fetus', k, (0, 0, -4))
    b.plate(f, 'egg', (0, 1.6, -.4), (5.6, 6.6, 3.6), (20, 0, 8)); b.plate(f, 'egg', (.4, -3.6, -.8), (4.8, 4.6, 3.6), (-14, 0, -6)); b.beam(f, 'flesh', (1, 3, -2.2), (-3.4, 6, -1), 1.4)
    b.box(f, 'red', (-1.5, -4.4, -3.4), (-.3, -3, -2)); b.box(f, 'red', (1, -4.4, -3.4), (2.2, -3, -2))
    h = b.part('head', t, (0, -21, -6), (-22, 0, 0))
    b.box(h, 'dark', (-3, -2, -2), (3, 3, 3)); b.box(h, 'mint', (-4.4, -6.6, -6), (4.4, .6, 1.4)); b.box(h, 'dark', (-3.6, -4, -6.6), (3.6, -1.4, -5.6)); b.box(h, 'red', (-3, -3.4, -7), (3, -2, -6.2)); b.box(h, 'steel', (-3, .2, -6.8), (3, 3.6, -2))
    for x in (-1.8, 0, 1.8): b.box(h, 'dark', (x - .5, .8, -7.2), (x + .5, 3.2, -6.6))
    for s in (-1, 1): b.beam(h, 'steel', (s * 3.6, -6, 0), (s * 5, -11, 2), .9); b.box(h, 'red', (s * 5 - .7, -12.2, 1.4), (s * 5 + .7, -10.8, 2.8))
    # seis cápsulas: tantas como crías puede tener fuera
    for i in range(6):
        at = ((-7.4, 0, 7.4)[i % 3], (-17, -7)[i // 3], 7.6)
        c = b.sub(t, at)
        octo(b, c, 'amber', 2.4, -3.6, 3.6, axis='y'); octo(b, c, 'steel', 2.9, 3, 4.4, axis='y'); octo(b, c, 'steel', 2.9, -4.4, -3, axis='y')
        e = b.part(f'brood{i}', t, at); b.box(e, 'egg', (-1.45, -1.8, 0), (1.45, 1.8, 2.9)); b.box(e, 'red', (-.8, -.95, 1), (.8, .95, 3.4))
    for i, s in enumerate((-1, 1)):
        a = b.part(f'arm{i}', 'upper', (s * 15, -17.4, -8))
        q = b.sub(a, (0, 0, 0), (0, 90, 0)); octo(b, q, 'mint', 6.4, -4, 4); octo(b, q, 'red', 2.4, -4.5, 4.5)
        b.beam(a, 'dark', (s, 1.4, 0), (s * 5, 16.4, -2), 5); b.beam(a, 'chrome', (-s, 6.4, -2.4), (s * 2, 17.4, -5), 1.3)
        r = b.part(f'fore{i}', a, (s * 5, 16.8, -2))
        b.plate(r, 'steel', (0, 0, 0), (7, 7, 7), (0, 0, s * -10)); b.box(r, 'red', (s * 3.2, -1.4, -1.4), (s * 4.4, 1.4, 1.4))
        b.beam(r, 'mint', (0, 1.6, -.4), (s * -2, 13.6, -5), 7.6); b.beam(r, 'hazard', (s * -1.5, 11, -4), (s * -1.9, 13.2, -4.8), 8.2)
        b.box(r, 'steel', (s * -6.4, 13.2, -10.4), (s * 2.4, 18.6, -1.4)); b.box(r, 'dark', (s * -6.8, 16.6, -11.6), (s * 2.8, 20.6, -3.6))
        for x in range(4): b.box(r, 'steel', (s * (-5.4 + x * 2.25) - .9, 14.6, -12.6), (s * (-5.4 + x * 2.25) + .9, 19.2, -10))
        l = b.part(f'leg{i}', 'root', (s * 5, 8, 5)); b.beam(l, 'dark', (0, 0, 0), (s * 3.6, 7, -3), 5)
        n = b.part(f'shin{i}', l, (s * 3.6, 7, -3)); b.plate(n, 'steel', (0, 0, 0), (6, 5, 6)); b.beam(n, 'mint', (0, 0, 0), (s * -.2, 7, 4), 5); b.box(n, 'dark', (s * -3.6, 6.4, -3), (s * 3.4, 9, 7))
    n = 0
    for p in b.r.parts:                                                            # cada cubo encoge un pelo distinto: sin caras en el mismo plano
        for c in p['cubes']:
            c['size'] = tuple(round(v, 3) for v in c['size'])
            c['inset'] = round(.004 + .05 * (n * .618034 % 1), 4)
            n += 1
    return b.r
