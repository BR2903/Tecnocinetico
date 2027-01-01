"""Armadura de Piroxita Abisal "Horno abierto" (usuario, 2026-12-31): la de Piroxita (misma geometría, tools/piroxite_armor_gen.py)
con el fuego casi blanco, un horno con reja en el pecho, hombreras de aleación de escoria y más chimeneas. Si cambia la normal, cambia esta.
python tools/refined_piroxite_armor_gen.py  -> armor_models/refined_piroxite.json, textures/models/armor/3d/refined_piroxite.png,
                                               models/item/refined_piroxite_*.json y build/jefes/abisal_armadura.png
"""
import piroxite_armor_gen as base
from plate_armor import build

PAL = {'slag': (118, 92, 72), 'slag2': (64, 52, 46), 'white': (255, 232, 168), 'lava': (240, 112, 30)}
HOTTER = {'fire': 'white', 'pyr': 'lava'}


def pixel(mat, x, y, w, h, rng):
    if mat not in PAL:
        return base.pixel(mat, x, y, w, h, rng)
    k = rng.uniform(.95, 1.05)
    edge = 1.26 if y == 0 or x == 0 else .74 if y == h - 1 or x == w - 1 else 1
    if mat in HOTTER.values():
        edge = 1
        k *= 1.15 if (x + y) % 4 == 0 else 1
    else:                                                                          # chapa con remaches
        k *= 1.5 if w >= 4 and h >= 4 and x in (1, w - 2) and y in (1, h - 2) else .92 if y % 3 == 2 else 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in PAL[mat])


def geometry():
    b = base.geometry()
    for i in b.info.values():
        i['cube']['material'] = HOTTER.get(i['cube']['material'], i['cube']['material'])
    H, B = 'head', 'body'
    b.slot = 'head'
    b.plate(H, 'slag', (0, -9.3, -4.6), (10.4, 1.4, 2.8), (-12, 0, 0))
    b.plate(H, 'slag2', (0, -9.3, 1), (3, 1.6, 7.34))
    b.plate(H, 'white', (0, -10, 1), (1, .8, 6.4))
    b.slot = 'chest'                                                               # horno: marco, boca, fuego y reja
    b.box(B, 'slag', (-2.9, 2.6, -5.3), (2.9, 8.2, -3.96))
    b.box(B, 'slag2', (-2.2, 3.3, -5.6), (2.2, 7.5, -5))
    b.box(B, 'white', (-1.7, 3.8, -5.8), (1.7, 7, -5.2))
    for x in (-1, 0, 1):
        b.box(B, 'slag2', (x - .22, 3.5, -6.1), (x + .22, 7.3, -5.63))
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot = 'chest'
        b.plate(A, 'slag', (s * 3, -4.9, 0), (6, 1.5, 8), (0, 0, s * 16))
        b.plate(A, 'slag', (s * 5.7, -2, 0), (1.5, 4.8, 7.4), (0, 0, s * -6))
        b.plate(A, 'lava', (s * 6.3, -1.8, 0), (.7, 2.8, .9), (26, 0, s * -6))
        b.plate(A, 'bas2', (s * 3.3, -6.3, -2), (2, 2.6, 2), (0, 0, s * 16))
        b.plate(A, 'white', (s * 3.7, -7.7, -2), (1.2, .8, 1.2), (0, 0, s * 16))
        b.plate(A, 'slag', (s * 4.9, 6.8, 0), (1, 3, 5))
        b.back = True                                                              # ranuras de calor de la espalda
        b.plate(B, 'slag2', (s * 3.2, 3.6, 5), (1.6, 7.6, 2))
        b.plate(B, 'white', (s * 3.2, 3.6, 5.8), (.7, 6, .9))
        b.back = False
        b.slot = 'legs'
        b.plate(L, 'slag', (0, 6.3, -4.3), (3, 2.6, 1.2), (-8, 0, 0))
        b.plate(L, 'lava', (0, 3, -3.8), (.8, 3.2, .6), (0, 0, s * 28))
        b.slot = 'feet'
        b.plate(L, 'slag', (0, 11.5, -4.55 - s * .01), (3.7, 1.7, 1))                     # puntera
    return b


def main(show=True):
    build('refined_piroxite', geometry, pixel, tuple(HOTTER.values()), 'abisal_armadura.png', show)


if __name__ == '__main__':
    main()
