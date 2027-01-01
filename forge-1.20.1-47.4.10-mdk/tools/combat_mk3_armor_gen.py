"""Armadura de Combate Mk III "Vanguardia" en grafito (usuario, 2027-01-01): el paso final del soldado de la Mk I y la Mk II, toda de inercita oscura.
Casco cerrado con máscara de dos filtros y visor ámbar, peto y vientre de láminas, hombreras triples y pistones en codos y rodillas. Sin verde ni celeste.
python tools/combat_mk3_armor_gen.py   -> armor_models/combat_mk3.json, textures/models/armor/3d/combat_mk3.png, models/item/combat_mk3_*.json
                                          y build/jefes/combat_mk3_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

PAL = {'graf': (74, 79, 91), 'graf2': (52, 56, 66), 'osc': (58, 62, 72), 'osc2': (40, 43, 51), 'neg': (44, 46, 48), 'neg2': (32, 33, 36),
       'caucho': (28, 28, 30), 'vis': (150, 92, 34), 'piston': (186, 188, 192)}


def pixel(mat, x, y, w, h, rng):
    c, k = PAL[mat], rng.uniform(.97, 1.03)
    edge = 1.22 if y == 0 or x == 0 else .73 if y == h - 1 or x == w - 1 else 1
    if mat in ('graf', 'graf2', 'osc', 'osc2'):                                    # remaches y golpes
        if w >= 7 and h >= 4 and x in (1, w - 2) and y in (1, h - 2):
            k *= 1.33
        elif rng.random() < .04:
            k *= .86
    elif mat in ('neg', 'neg2'):                                                   # tejido balístico
        k *= .9 if (x + y) % 2 else 1.06
    elif mat == 'vis':
        k *= 1.75 if (x - y) in (2, 3) else 1.25 - .55 * y / max(1, h)
        edge = 1
    elif mat == 'piston':
        k *= 1.15 if x == 0 else .9
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in c)


def piston(b, p, a, c, w=.9):
    b.beam(p, 'osc2', a, tuple(i * .05 + j * .95 for i, j in zip(a, c)), w)
    b.beam(p, 'piston', tuple(i * .35 + j * .65 for i, j in zip(a, c)), c, w * 1.25)


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- casco cerrado
    b.box(H, 'neg2', (-4.55, -8.4, -4.55), (4.55, .4, 4.55))
    b.box(H, 'graf', (-4.85, -9.1, -4.85), (4.85, -5.3, 4.85))
    b.box(H, 'graf', (-3.8, -10, -3.8), (3.8, -8.9, 3.8))
    b.box(H, 'graf', (-4.75, -5.4, 1.2), (4.75, -.8, 5))                              # nuca
    b.plate(H, 'osc', (0, -7.4, -5.1), (4.8, 3, 1.1), (-6, 0, 0))
    b.box(H, 'osc2', (-4.9, -5.8, -5.5), (4.9, -5, -4.4))                             # ceja
    b.plate(H, 'vis', (0, -4.1, -4.95), (7.8, 1.9, 1), (-4, 0, 0))
    b.plate(H, 'osc', (0, -1.6, -5), (6.4, 3.2, 1.5), (10, 0, 0))                     # máscara
    for s in (-1, 1):
        b.plate(H, 'osc', (s * 4.1, -1.8, -3.6), (1.5, 3.3, 3), (0, s * -18, 0))      # mejillas
        p = b.sub(H, (s * 2.1, -1.3, 0))                                           # filtros
        b.octo(p, 'osc2', 1.05, -6.6, -5)
        b.octo(p, 'caucho', .65, -6.85, -6.4)
        b.octo(b.sub(H, (s * 5, -3.66, .2), (0, 90, 0)), 'osc2', 1.7, -.7, .7)       # auriculares
    # ---- traje, peto y vientre
    b.slot = 'chest'
    b.box(B, 'neg', (-4.5, -.1, -2.5), (4.5, 12.25, 2.5))
    b.box(B, 'neg2', (-4.3, -1, -2.95), (4.3, .97, 2.95))                             # cuello
    b.box(B, 'neg2', (-4.7, 1, -2.9), (4.7, 9.4, 2.9))
    b.box(B, 'caucho', (-4.85, 9.6, -3), (4.85, 11, 3))
    for s in (-1, 1):
        b.plate(B, 'osc', (s * 2.15, 3.4, -3.7), (4.1, 5.2, 1.5), (-5, s * -7, 0))
        b.box(B, 'graf2', (s * 2, -1.2, -3.3), (s * 3.67, 1.5, 3.3))
    for k in range(2):
        b.plate(B, 'osc2', (0, 7 + 1.8 * k, -3.45), (7 - k, 2.2, 1), (7, 0, 0))
    b.box(B, 'osc', (-3.7, 1.23, 2.7), (3.7, 8.6, 3.7))                               # espalda: fina, cabe bajo la mochila
    b.box(B, 'osc2', (-1, 1.1, 3.5), (1, 9.2, 4.4))
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'neg', (-s * 1.3, -2.5, -2.53 - e), (s * 3.5, 10.25, 2.53 + e))
        b.plate(A, 'graf', (s * 1.8, -2.3, 0), (5.8, 2.7, 6.8 + 2 * e), (0, 0, s * 12))  # hombrera de tres láminas
        b.plate(A, 'osc', (s * 2.9, .1, 0), (2.3, 2.9, 6.2 + 2 * e), (0, 0, s * -4))
        b.plate(A, 'osc2', (s * 3.1, 2.4, 0), (1.5, 2, 5.64 + 2 * e), (0, 0, s * -6))
        b.box(A, 'osc', (-s * 1.5, 5.4, -2.85 - e), (s * 3.9, 8.6, 2.85 + e))          # antebrazo
        b.box(A, 'caucho', (-s * 1.47, 8.4, -2.7 - e), (s * 3.7, 10.5, 2.7 + e))       # guante
        piston(b, A, (s * 3.9, 2.6, 1.6), (s * 4.1, 6.4, 1.6))
        b.slot = 'legs'
        b.box(L, 'neg', (-2.2, -.2 - e, -2.47 - e), (2.2, 9 + e, 2.47 + e))
        b.plate(L, 'osc', (s * .2, 1.9, -3), (3.8, 3.6, 1.1), (4, 0, 0))               # muslo
        b.plate(L, 'osc', (s * 2.5, 2.2, 0), (1, 3.8, 4), (0, 0, s * -3))
        b.plate(L, 'graf2', (0, 5, -3.3), (3.7, 2.6, 1.5), (-6, 0, 0))                # rodillera
        piston(b, L, (s * 2.7, 4.2, .4), (s * 2.8, 9.4, .4))
        b.slot = 'feet'
        b.box(L, 'neg', (-2.45, 7.4 - e, -2.75 - e), (2.45, 11.9 + e, 2.75 + e))
        b.box(L, 'caucho', (-2.6, 11 - e, -3.8 - e), (2.6, 12.4 + e, 3.03 + e))
        b.plate(L, 'osc2', (0, 10.4, -3.1), (4.6, 2 + 2 * e, 1.6 + 2 * e), (-8, 0, 0))  # puntera
        b.plate(L, 'osc', (0, 8.1, -3.1), (3.6, 4, 1), (2, 0, 0))                     # espinillera
        b.box(L, 'osc2', (-2.5, 9.6 - e, 2.3 + e), (2.5, 11.2 + e, 3.4 + e))               # talón
    b.slot = 'legs'
    b.box(B, 'neg', (-4.4, 7, -2.43), (4.4, 12.1, 2.43))                               # cintura, bajo la chaqueta
    b.plate(B, 'osc', (0, 12, -3.1), (3.6, 3.4, 1), (-4, 0, 0))
    return b


def main(show=True):
    build('combat_mk3', geometry, pixel, (), 'combat_mk3_armadura.png', show)


if __name__ == '__main__':
    main()
