"""Armadura de Nulita "Desfase" (usuario, 2026-12-31: eligió la propuesta A tal cual): traje negro con placas de cristal
que flotan sin tocarse y luz violeta en las juntas.
python tools/nullite_armor_gen.py   -> armor_models/nullite.json, textures/models/armor/3d/nullite.png, models/item/nullite_*.json
                                       y la vista previa build/jefes/nulita_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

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


def main(show=True):
    build('nullite', geometry, pixel, ('nglow',), 'nulita_armadura.png', show)


if __name__ == '__main__':
    main()
