"""Armadura de Piroxita "Basalto" (usuario, 2026-12-31: "Basalto sin los cuernos"): bloques gruesos de piedra volcánica con la
piroxita encendida asomando por las grietas.
python tools/piroxite_armor_gen.py  -> armor_models/piroxite.json, textures/models/armor/3d/piroxite.png, models/item/piroxite_*.json
                                       y la vista previa build/jefes/piroxita_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

PAL = {'ash': (40, 34, 34), 'pyr': (196, 78, 30), 'fire': (255, 176, 64), 'bas': (74, 68, 72), 'bas2': (50, 46, 50)}


def pixel(mat, x, y, w, h, rng):
    k = rng.uniform(.95, 1.05)
    edge = 1.22 if y == 0 or x == 0 else .74 if y == h - 1 or x == w - 1 else 1
    if mat == 'pyr':                                                               # vetas de mineral en diagonal
        t = (x + y * 1.4 + h) % 5
        k *= 1.34 if t < 1 else 1.1 if t < 2.2 else .86 if t > 4 else 1
    elif mat == 'ash':
        k *= .84 if (x + y) % 2 == 0 else 1.1
    elif mat == 'fire':
        edge = 1
    else:                                                                          # columnas de basalto
        k *= (.84, 1.06, .96, 1.12)[x % 4] * (1 if rng.random() > .1 else .8)
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in PAL[mat])


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- casco
    b.box(H, 'bas2', (-4.7, -8.7, -4.7), (4.7, .4, 4.7))
    b.plate(H, 'bas', (0, -7.7, -4.9), (9.6, 3.2, 2), (-12, 0, 0))
    b.plate(H, 'bas', (0, -4.6, -5.2), (1.6, 3.4, 1.4))
    b.plate(H, 'bas', (0, -1.3, -5), (8.6, 3.6, 1.8), (10, 0, 0))
    for x in (-2.2, 0, 2.2):
        b.plate(H, 'fire', (x, -1.3, -5.7), (.6, 2.2, .9), (10, 0, 0))
    for s in (-1, 1):
        b.box(H, 'fire', (s * .9, -5.5, -5.1), (s * 3.8, -4.3, -4.5))
        b.plate(H, 'bas', (s * 5, -4.4, .8), (1.6, 7.4, 6.6))
        b.plate(H, 'pyr', (s * 5.9, -4.6, .8), (.6, 1, 5), (s * 14, 0, 0))
    b.plate(H, 'bas', (0, -4.6, 5.1), (8, 6, 1.4))
    b.plate(H, 'pyr', (.6, -4.6, 5.7), (.8, 5, .6), (0, 0, 20))
    # ---- peto
    b.slot = 'chest'
    b.box(B, 'ash', (-4.45, -.1, -2.45), (4.45, 12.22, 2.45))
    for s in (-1, 1):
        b.plate(B, 'bas', (s * 2.5, 2.8, -3.4), (4.6, 5, 2), (0, 0, s * 4))
        b.plate(B, 'bas', (s * 2.3, 7.6, -3.1), (4, 3.2, 1.5))
        b.plate(B, 'bas2', (s * 2.3, 10.7, -3), (4, 2.2, 1.3))
        b.plate(B, 'bas', (s * 2.5, 3.2, 3.5 + s * .01), (4.6, 6, 2), (0, 0, s * -4))
        b.plate(B, 'bas2', (s * 2.3, 8.9, 3.1), (4, 4, 1.4))
        b.plate(B, 'pyr', (s * 2.6, 3.4, -4.3), (.7, 3.6, .6), (0, 0, s * 38))
        b.plate(B, 'pyr', (s * 2.6, 3.4, 4.4), (.7, 4, .6), (0, 0, s * -34))
        b.back = True                                                               # respiraderos de la espalda
        b.plate(B, 'bas2', (s * 2.6, -.8, 4.4), (2.6, 4.4, 2.6), (-22, 0, s * 10))
        b.plate(B, 'bas', (s * 2.5, -3, 5.3), (1.7, .9, 1.7), (-22, 0, s * 10))
        b.back = False
    b.box(B, 'fire', (-4.1, 5.2, -2.95), (4.1, 6, -2.3))
    b.box(B, 'fire', (-.3, .6, -3.1), (.3, 9, -2.27))
    b.box(B, 'fire', (-3.8, 6.4, 2.3), (3.8, 7, 2.95))
    b.plate(B, 'pyr', (0, 5.5, -3.7), (2, 2, 1.54), (0, 0, 45))
    b.plate(B, 'fire', (0, 5.5, -4.2), (1, 1, 1), (0, 0, 45))
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'ash', (-s * 1.35, -2.45, -2.48 - e), (s * 3.45, 10.25, 2.48 + e))
        b.plate(A, 'bas', (s * 2.2, -2.9, 0), (6.6, 3, 7), (0, 0, s * 10))
        b.plate(A, 'bas2', (s * 4.7, .2, 0), (1.6, 3.6, 5.8))
        b.plate(A, 'pyr', (s * 2.6, -4.3, .4), (4.6, .7, .8), (0, 28, s * 10))
        b.plate(A, 'bas2', (s * 3.2, -5.2, 1.4), (2, 2.4, 2), (0, 0, s * 18))
        b.plate(A, 'fire', (s * 3.6, -6.5, 1.4), (1.2, .7, 1.2), (0, 0, s * 18))
        b.box(A, 'fire', (-s * 1.45, 2.7, -2.62), (s * 3.6, 3.4, 2.62))
        b.box(A, 'bas', (-s * 1.9, 4, -3.3), (s * 4.3, 9.4, 3.3))
        b.plate(A, 'pyr', (s * 4.3, 6.7, 0), (.6, 4.4, .8), (28, 0, 0))
        b.plate(A, 'pyr', (s * 1.2, 6.7, -3.3), (.8, 4.4, .6), (0, 0, 24))
        b.box(A, 'bas2', (-s * 1.7, 9.2, -3), (s * 4.1, 11, 3))
        # ---- pantalón hasta la rodilla; la bota lleva la espinillera
        b.slot = 'legs'
        b.box(L, 'ash', (-2.31, -.2 - e, -2.41 - e), (2.31, 9 + e, 2.41 + e))
        b.plate(L, 'bas', (0, 2.9, -2.9 - e), (3.8, 5, 1.63 + e))
        b.plate(L, 'bas2', (s * 2.8, 3, 0), (1.3, 5.2, 4.8))
        b.box(L, 'fire', (-2.4, 5.7 - e, -2.6 - e), (2.4, 6.3 + e, 2.6 + e))
        b.plate(L, 'bas', (0, 6.5, -3.4 - e), (3.6, 2.4, 1.7))
        b.slot = 'feet'
        b.box(L, 'bas', (-2.7, 7.9 - e, -3.2 - e), (2.7, 11 + e, 3.2 + e))
        b.plate(L, 'pyr', (0, 9.3, -3.2), (.7, 2.4, .6), (0, 0, s * 26))
        b.box(L, 'bas2', (-2.85, 10.7 - e, -4.4 - e), (2.85, 12.4 + e, 3.4 + e))
        b.box(L, 'fire', (-2.78, 10.4 - e, -3.3 - e), (2.78, 10.9 + e, 3.3 + e))
    b.slot = 'legs'
    b.box(B, 'ash', (-4.37, 7, -2.37), (4.37, 12.1, 2.37))                             # cintura, bajo el peto
    return b


def main(show=True):
    build('piroxite', geometry, pixel, ('fire', 'pyr'), 'piroxita_armadura.png', show)


if __name__ == '__main__':
    main()
