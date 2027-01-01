"""Armadura del Capataz (tier 5). Usuario, 2027-01-01: blanco limpio con luz celeste, corona de antenas flotante, filos
dorados y el gran anillo de antenas a la espalda en blanco y gris; sin capa.
python tools/core_armor_gen.py   -> armor_models/core.json, textures/models/armor/3d/core.png, models/item/core_*.json
                                    y la vista previa build/jefes/capataz_armadura.png. Lo común está en tools/plate_armor.py.
"""
import math

from plate_armor import Armor, build

PAL = {'wht': (226, 229, 233), 'gry': (158, 163, 172), 'seam': (44, 46, 53), 'face': (24, 25, 30), 'gold': (206, 160, 66),
       'led': (96, 226, 244), 'ledh': (214, 252, 255)}


def pixel(mat, x, y, w, h, rng):
    k = rng.uniform(.985, 1.015)
    if mat == 'face':
        k *= 2.1 if (x - y) in (2, 3) else 1                                       # reflejo del visor
    elif mat == 'seam':
        k *= .9 if (x + y) % 2 == 0 else 1.06
    elif mat in ('wht', 'gry', 'gold') and w > 1 and h > 1:
        k *= 1.1 if y == 0 or x == 0 else .8 if y == h - 1 or x == w - 1 else 1 - .07 * y / h
    return tuple(max(0, min(255, round(v * k))) for v in PAL[mat])


def ring(b, parent, mats, r, n, width, depth, axis):
    """Aro de n tramos alrededor del eje y o z de la pieza."""
    half = r * math.tan(math.pi / n) + .06
    for k in range(n):
        e, a = (k % 2) * .03, 360 / n * k
        if axis == 'y':
            b.box(b.sub(parent, (0, 0, 0), (0, a, 0)), mats[k % len(mats)], (-half, -width / 2 - e, r - depth / 2 - e), (half, width / 2 + e, r + depth / 2 + e))
        else:
            b.box(b.sub(parent, (0, 0, 0), (0, 0, a)), mats[k % len(mats)], (-half, -r - width / 2 - e, -depth / 2 - e), (half, -r + width / 2 + e, depth / 2 + e))


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- casco y corona
    b.box(H, 'wht', (-4.9, -8.9, -4.8), (4.9, .3, 4.9))
    b.box(H, 'face', (-4.2, -6.7, -5.3), (4.2, -1.6, -4.6))
    b.box(H, 'led', (-3.9, -5.4, -5.6), (3.9, -4.6, -5))
    b.box(H, 'led', (-.4, -4.7, -5.57), (.4, -2, -5.03))
    b.plate(H, 'wht', (0, -7.9, -5.1), (9.4, 2.6, 1.5), (-10, 0, 0))
    b.plate(H, 'wht', (0, -.7, -5.2), (4.6, 2, 1.4), (12, 0, 0))
    for s in (-1, 1):
        b.plate(H, 'wht', (s * 3.3, -2.3, -5.2), (2.6, 4.4, 1.3), (0, s * -12, s * 8))
        b.plate(H, 'wht', (s * 5.2, -4.6, .5), (1.2, 7, 7))
        b.box(H, 'led', (s * 5.6, -5.2, -1.8), (s * 6.1, -4.7, 3))
    crown = b.sub(H, (0, -11.6, .2), (-8, 0, 0))
    ring(b, crown, ('gold', 'wht'), 5.6, 12, .9, 1, 'y')
    for k in range(12):
        tall = 5.4 if k == 6 else 3.8 if k % 2 == 0 else 2.2                         # k = 6: la punta de delante
        q = b.sub(crown, (0, 0, 0), (0, k * 30, 0))
        b.box(q, 'wht' if k % 2 == 0 else 'led', (-.5, -tall, 5.2), (.5, 0, 6))
        if k % 2 == 0:
            b.box(q, 'led', (-.3, -tall - .7, 5.3), (.3, -tall + .05, 5.9))
    # ---- peto
    b.slot = 'chest'
    b.box(B, 'seam', (-4.45, -.1, -2.45), (4.45, 12.22, 2.45))
    b.box(B, 'wht', (-4.94, -.3, -3.2), (4.94, 6.2, 3.1))
    b.box(B, 'wht', (-4.55, 6.8, -3), (4.55, 9.4, 2.9))
    b.box(B, 'gry', (-4.92, 10, -3.15), (4.92, 11.8, 3))
    b.box(B, 'led', (-4.65, 6.1, -2.95), (4.65, 6.9, 2.85))
    b.octo(B, 'gry', 2.5, -4, -3, (0, 3))
    b.octo(B, 'face', 2, -4.35, -3.85, (0, 3))
    b.octo(B, 'led', 1.3, -4.75, -4.2, (0, 3))
    b.box(B, 'ledh', (-.45, 2.55, -5), (.45, 3.45, -4.5))
    b.box(B, 'gold', (-5, 10.2, -3.3), (5, 10.7, 3.2))
    b.octo(B, 'gold', 1.5, -3.9, -3.05, (0, 10.9))
    b.octo(B, 'led', .8, -4.25, -3.75, (0, 10.9))
    for s in (-1, 1):
        b.plate(B, 'wht', (s * 3.3, 2.6, -3.7), (2.8, 5.4, 1.2), (0, s * -12, s * 12))
        b.plate(B, 'wht', (s * 2.2, 8, -3.4), (3.6, 2.4, 1), (0, 0, s * -8))
    # ---- anillo de antenas: se esconde con mochila o gadget de espalda
    b.back = True
    b.box(B, 'wht', (-3.2, 0, 2.95), (3.2, 8, 5.4))
    b.octo(B, 'gry', 2.4, 5.2, 6.2, (0, 1.4))
    b.octo(B, 'led', 1.5, 6, 6.65, (0, 1.4))
    dish = b.sub(B, (0, 1.4, 6.2))
    ring(b, dish, ('wht', 'wht', 'wht', 'gry'), 10.4, 16, 1.2, .9, 'z')                  # 16 tramos: giros de 22,5, los del objeto
    ring(b, dish, ('led',), 9.35, 16, .5, .5, 'z')
    for k in range(12):
        a = k * 30 + 15
        if 150 < a < 210:                                                          # abajo no: estorbaría a las piernas
            continue
        q, big = b.sub(dish, (0, 0, 0), (0, 0, a if a < 180 else a - 360)), k % 3 == 1
        end = 16.4 if big else 13.8
        w = k * .004                                                               # las antenas opuestas no comparten plano
        if big:
            b.box(q, 'gry', (-.35 - w, -9.4, -.2), (.35 + w, -2.2, .2))
        b.box(q, 'wht', (-.9 - w, -end, -.36), (.9 + w, -10.7, .36))
        b.box(q, 'led', (-.3 - w, -end - .9, -.3), (.3 + w, -end + .05, .3))
    b.back = False
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'seam', (-s * 1.35, -2.45, -2.48 - e), (s * 3.45, 10.25, 2.48 + e))
        b.box(A, 'wht', (-s * 1.6, -3.6, -3.4 - e), (s * 4.6, 1.6, 3.4 + e))
        b.box(A, 'wht', (-s * 1.5, 3.8, -3.05 - e), (s * 4, 9.3, 3.05 + e))
        b.box(A, 'gry', (-s * 1.6, 9.6, -3.1 - e), (s * 4.1, 10.9, 3.1 + e))
        b.box(A, 'led', (-s * 1.45, 9.2, -2.8 - e), (s * 3.8, 9.7, 2.8 + e))
        for x, y, r, w, d in ((2.6, -4.6, 14, 7.2, 8.4), (4.4, -2.6, 30, 5.6, 7.6), (5.3, -.4, 48, 4.2, 6.9)):      # hombrera de tres láminas
            p = b.sub(A, (s * x, y, 0), (0, 0, s * r))
            b.box(p, 'wht', (-w / 2, -.7, -d / 2 - e), (w / 2, .8, d / 2 + e))
            b.box(p, 'led', (s * (w / 2 - .5), .1, -d / 2 + .4 - e), (s * (w / 2 + .15), .5, d / 2 - .4 + e))
        # ---- pantalón: el faldón va en la pierna, para que no la atraviese al andar
        b.slot = 'legs'
        b.box(L, 'seam', (-2.31, -.2 - e, -2.41 - e), (2.31, 9 + e, 2.41 + e))
        b.box(L, 'wht', (-2.4, .4 - e, -3 - e), (2.4, 5.2 + e, 2.9 + e))
        b.box(L, 'gry', (-1.7, 5.4 - e, -3.2 - e), (1.7, 7 + e, -2.3))
        b.plate(L, 'wht', (s * 1.2, 3.2, -3.4), (3.2, 7, 1), (-7, 0, s * -6))
        b.plate(L, 'gold', (s * 1.56, 6.6, -3.82), (3.4, .6, 1.2), (-7, 0, s * -6))
        b.slot = 'feet'
        b.box(L, 'seam', (-2.37, 7.7 - e, -2.47 - e), (2.37, 12.2 + e, 2.47 + e))
        b.box(L, 'wht', (-2.5, 7.2 - e, -3.1 - e), (2.5, 11 + e, 3.05 + e))
        b.box(L, 'led', (-2.45, 10.9 - e, -3.03 - e), (2.45, 11.4 + e, 2.95 + e))
        b.box(L, 'gry', (-2.6, 11.3 - e, -4.1 - e), (2.6, 12.5 + e, 3.1 + e))
    b.slot = 'legs'
    b.box(B, 'seam', (-4.37, 7, -2.37), (4.37, 12.1, 2.37))                            # cintura, bajo el peto
    return b


def main(show=True):
    build('core', geometry, pixel, ('led', 'ledh'), 'capataz_armadura.png', show)


if __name__ == '__main__':
    main()
