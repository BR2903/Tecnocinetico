"""Armadura de Combate Mk II "Asalto" (usuario, 2027-01-01, opción A): el soldado de la Mk I, acorazado con inercita. Mismo casco verde con visera
blindada y auriculares, peto partido en dos placas, hombreras de dos láminas, antebrazos y piernas con placas.
python tools/combat_mk2_armor_gen.py   -> armor_models/combat_mk2.json, textures/models/armor/3d/combat_mk2.png, models/item/combat_mk2_*.json
                                          y build/jefes/combat_mk2_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

PAL = {'ine': (92, 98, 110), 'ine2': (64, 69, 80), 'gris': (76, 80, 72), 'gris2': (56, 60, 54), 'verde': (70, 80, 52), 'verde2': (50, 58, 38),
       'correa': (44, 40, 36), 'goma': (34, 34, 36), 'cristal': (46, 62, 60), 'bota': (62, 48, 38)}


def pixel(mat, x, y, w, h, rng):
    c, k = PAL[mat], rng.uniform(.965, 1.035)
    edge = 1.22 if y == 0 or x == 0 else .72 if y == h - 1 or x == w - 1 else 1
    if mat in ('ine', 'ine2', 'verde', 'verde2'):                                  # remaches, golpes y pintura saltada
        if w >= 7 and h >= 4 and x in (1, w - 2) and y in (1, h - 2):
            k *= 1.38
        elif rng.random() < .05:
            k *= .84
        if mat[0] == 'v' and (x in (0, w - 1) or y in (0, h - 1)) and rng.random() < .05:
            c, edge = PAL['ine'], 1.1
    elif mat in ('gris', 'gris2'):                                                 # tela
        k *= (.94 if (x + y) % 2 else 1.03) * (.88 if (x * 2 + y * 5) % 17 in (0, 1) and 0 < y < h - 1 else 1)
    elif mat == 'cristal':
        k *= 2.1 if (x - y) in (2, 3) else 1.3 - .5 * y / max(1, h)
        edge = 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in c)


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- casco
    b.box(H, 'verde', (-4.75, -9, -4.75), (4.75, -5, 4.75))
    b.box(H, 'verde', (-3.8, -9.9, -3.8), (3.8, -8.8, 3.8))
    b.box(H, 'verde2', (-5.1, -5.6, -5.1), (5.1, -4.72, 5.15))                        # ala
    b.box(H, 'verde', (-4.65, -4.9, 1.4), (4.65, -1.4, 4.85))                         # nuca
    b.plate(H, 'ine', (0, -7.3, -4.95), (4.6, 2.8, 1), (-6, 0, 0))                    # refuerzo de la frente
    b.box(H, 'ine2', (-4.6, -5.5, -5.7), (4.6, -4.8, -4.7))                           # bisagra de la visera
    b.plate(H, 'cristal', (0, -3.9, -5.3), (8, 2.9, .9), (-6, 0, 0))
    b.box(H, 'correa', (-4.36, -.2, -4.4), (4.36, .5, -1))                            # barbuquejo
    for s in (-1, 1):
        b.box(H, 'correa', (s * 3.85, -2.6, -2), (s * 4.55, .3, -1.15))
        p = b.sub(H, (s * 4.9, -3.82, .3), (0, 90, 0))                              # auriculares
        b.octo(p, 'ine2', 1.7, -.7, .7)
        b.octo(p, 'goma', 1, -.95, .95)
    # ---- chaqueta y chaleco
    b.slot = 'chest'
    b.box(B, 'gris', (-4.5, -.1, -2.5), (4.5, 12.25, 2.5))
    b.box(B, 'gris2', (-4.3, -1, -2.95), (4.3, .97, 2.95))                            # cuello
    b.box(B, 'verde2', (-4.7, 1, -2.9), (4.7, 9.4, 2.9))
    for s in (-1, 1):
        b.plate(B, 'ine', (s * 2.05, 3.5, -3.5), (3.9, 5, 1.2), (-4, s * -5, 0))      # peto partido
        b.box(B, 'correa', (s * 2.1, -1.1, -3.2), (s * 3.5, 1.6, 3.2))
    b.box(B, 'ine', (-3.6, 1.23, 2.7), (3.6, 8.4, 3.6))                               # espalda: fina, cabe bajo la mochila
    for x in (-2.55, 0, 2.55):
        b.box(B, 'gris', (x - 1.1, 6.5, -4.5), (x + 1.1, 9.3, -2.87))
        b.box(B, 'gris2', (x - 1.2, 6.3, -4.7), (x + 1.2, 7.4, -2.84))
    b.box(B, 'correa', (-4.85, 9.6, -3), (4.85, 11, 3))
    b.box(B, 'ine2', (-1, 9.33, -3.5), (1, 11.3, -2.93))
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'gris', (-s * 1.3, -2.5, -2.53 - e), (s * 3.5, 10.25, 2.53 + e))
        b.plate(A, 'ine', (s * 1.6, -2, 0), (5.3, 2.6, 6.2 + 2 * e), (0, 0, s * 11))
        b.plate(A, 'ine2', (s * 2.9, .5, 0), (2, 2.8, 5.6 + 2 * e), (0, 0, s * -5))
        b.box(A, 'correa', (-s * 1.5, 7.2, -2.75 - e), (s * 3.75, 10.5, 2.75 + e))      # guante
        b.plate(A, 'ine', (s * 3.6, 6, 0), (1.1, 4, 4.2), (0, 0, s * -2))              # antebrazo
        b.slot = 'legs'
        b.box(L, 'gris', (-2.2, -.2 - e, -2.47 - e), (2.2, 9 + e, 2.47 + e))
        b.plate(L, 'ine', (s * .2, 1.9, -2.9), (3.8, 3.2, .9), (4, 0, 0))              # muslo
        b.plate(L, 'ine2', (0, 5.1, -3.1), (3.7, 2.4, 1.2), (-4, 0, 0))               # rodillera
        b.slot = 'feet'
        b.box(L, 'bota', (-2.45, 8.1 - e, -2.75 - e), (2.45, 11.9 + e, 2.75 + e))
        b.box(L, 'goma', (-2.6, 11 - e, -3.7 - e), (2.6, 12.4 + e, 2.95 + e))
        b.plate(L, 'ine2', (0, 10.5, -3.1), (4.5, 1.7 + 2 * e, 1.4 + 2 * e), (-6, 0, 0))              # puntera
        b.box(L, 'correa', (-2.55, 7.9 - e, -2.9 - e), (2.55, 8.9 + e, 2.9 + e))
        b.plate(L, 'ine', (0, 8.2, -3.05), (3.3, 3.6, .9), (2, 0, 0))                 # espinillera
    b.slot = 'legs'
    b.box(B, 'gris', (-4.4, 7, -2.43), (4.4, 12.1, 2.43))                              # cintura, bajo la chaqueta
    return b


def main(show=True):
    build('combat_mk2', geometry, pixel, (), 'combat_mk2_armadura.png', show)


if __name__ == '__main__':
    main()
