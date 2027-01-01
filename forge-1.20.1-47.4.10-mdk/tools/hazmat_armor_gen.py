"""Traje antirradiación "Clásico mejorado" (usuario, 2027-01-01: "El A pero sin las bombonas en la espalda"). Sencillo a propósito:
amarillo, visor grande, dos filtros, bandas reflectantes, goma en manos y pies, y el símbolo de radiación en el pecho.
python tools/hazmat_armor_gen.py   -> armor_models/hazmat.json, textures/models/armor/3d/hazmat.png, models/item/hazmat_*.json
                                      y build/jefes/hazmat_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

PAL = {'yel': (222, 184, 44), 'yel2': (186, 148, 32), 'rub': (38, 38, 43), 'rub2': (58, 58, 64), 'tape': (176, 180, 182), 'pane': (40, 74, 84),
       'can': (98, 110, 78), 'refl': (226, 230, 220), 'gauge': (214, 214, 200), 'red': (196, 44, 34)}


def pixel(mat, x, y, w, h, rng):
    k = rng.uniform(.965, 1.035)
    edge = 1.16 if y == 0 or x == 0 else .78 if y == h - 1 or x == w - 1 else 1
    if mat == 'yel':                                                               # arrugas de la tela
        t = (x * 2 + y * 5) % 17
        k *= .86 if t in (0, 1) and 0 < y < h - 1 else 1.07 if t == 3 else 1
    elif mat == 'tape':
        k *= .88 if x % 3 == 0 else 1.05
    elif mat == 'pane':                                                            # reflejo en diagonal
        k *= 2.3 if (x - y) in (1, 2) else 1.3 - .5 * y / max(1, h)
        edge = 1
    elif mat == 'can':
        k *= .85 if y % 3 == 2 else 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in PAL[mat])


def trefoil(b, parent, x, y, z, r, bg, fg):
    """Símbolo de radiación: disco y tres aspas que se ensanchan hacia fuera."""
    b.octo(parent, bg, r, z - .5, z, (x, y))
    b.box(parent, fg, (x - r * .16, y - r * .16, z - .75), (x + r * .16, y + r * .16, z - .1))
    for a in (60, 180, 300):
        q = b.sub(parent, (x, y, z), (0, 0, a))
        b.box(q, fg, (-r * .2, -r * .58, -.72), (r * .2, -r * .3, -.12))
        b.box(q, fg, (-r * .36, -r * .86, -.7), (r * .36, -r * .55, -.14))


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- capucha
    b.box(H, 'yel', (-5, -9, -4.62), (5, .2, 5))
    b.box(H, 'yel', (-4, -9.9, -3.4), (4, -8.8, 4))
    b.box(H, 'yel2', (-5.5, -.9, -3.6), (5.5, 1.5, 4))
    b.box(H, 'yel', (-4, -7.6, 4.8), (4, -1, 5.8))
    b.box(H, 'rub', (-4.5, -7.9, -5.3), (4.5, -1.9, -4.3))
    b.box(H, 'pane', (-3.9, -7.3, -5.7), (3.9, -3.1, -4.8))
    b.plate(H, 'rub2', (0, -2, -5.6), (4, 2.6, 1.8), (12, 0, 0))
    for s in (-1, 1):                                                              # filtros
        p = b.sub(H, (s * 3, -1.5, -5.6), (0, s * -38, 0))
        b.octo(p, 'can', 1.5, -2, .6)
        b.octo(p, 'rub', 1.1, -2.4, -1.8)
    # ---- chaqueta
    b.slot = 'chest'
    b.box(B, 'yel', (-4.75, -.1, -2.75), (4.75, 12.37, 2.75))
    b.box(B, 'yel2', (-.5, 0, -3.1), (.5, 9, -2.6))
    b.box(B, 'yel2', (-.5, 0, 2.6), (.5, 9, 3.1))
    b.box(B, 'rub', (-5, 8.8, -3.02), (5, 10.4, 3.02))
    b.box(B, 'tape', (-1.2, 8.5, -3.4), (1.2, 10.7, -2.63))
    trefoil(b, B, 2.4, 3.6, -2.68, 2, 'rub', 'yel')
    b.box(B, 'rub', (-4.5, -.83, -3.05), (-3.4, 8.9, -2.5))                            # correa con el dosímetro
    b.box(B, 'rub', (-3.7, 2, -3.3), (-1.7, 5, -2.55))
    b.box(B, 'gauge', (-3.3, 2.5, -3.6), (-2.1, 3.7, -3))
    b.box(B, 'red', (-3, 4.1, -3.5), (-2.4, 4.6, -3.07))
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'yel', (-s * 1.45, -2.75, -2.78 - e), (s * 3.75, 10.37, 2.78 + e))
        b.box(A, 'yel2', (-s * 1.6, -3.1, -3.06 - e), (s * 3.9, -.6, 3.06 + e))
        b.box(A, 'refl', (-s * 1.55, 2.6, -2.88 - e), (s * 3.8, 3.6, 2.88 + e))
        b.box(A, 'tape', (-s * 1.6, 6.2, -2.97 - e), (s * 3.85, 7.3, 2.97 + e))
        b.box(A, 'rub', (-s * 1.8, 7.2, -3.14 - e), (s * 4, 10.9, 3.14 + e))
        b.slot = 'legs'
        b.box(L, 'yel', (-2.27, -.2 - e, -2.6 - e), (2.27, 9 + e, 2.6 + e))
        b.box(L, 'refl', (-2.35, 2.4 - e, -2.72 - e), (2.35, 3.4 + e, 2.72 + e))
        b.box(L, 'rub2', (-1.88, 4.6, -3.2 - e), (1.88, 7.2, -2.5))                       # rodillera
        b.slot = 'feet'
        b.box(L, 'tape', (-2.4, 7.9 - e, -2.85 - e), (2.4, 9.05 + e, 2.85 + e))
        b.box(L, 'rub', (-2.5, 8.8 - e, -3 - e), (2.5, 12.2 + e, 3 + e))
        b.box(L, 'rub2', (-2.6, 10.8 - e, -4.1 - e), (2.6, 12.4 + e, 3.1 + e))
    b.slot = 'legs'
    b.box(B, 'yel', (-4.6, 7, -2.66), (4.6, 12.1, 2.66))                               # cintura, bajo la chaqueta
    return b


def main(show=True):
    build('hazmat', geometry, pixel, (), 'hazmat_armadura.png', show)


if __name__ == '__main__':
    main()
