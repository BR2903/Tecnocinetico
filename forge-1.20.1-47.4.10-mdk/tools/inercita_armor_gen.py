"""Armadura de Inercita "Yunque" (usuario, 2027-01-01, opción C): la más maciza. Láminas gruesas solapadas como tejas, hombros altos y cuello que protegen
el casco. Conserva lo que le gustaba de la anterior: azul acero, casco de rendija con cresta y los dos tubos de la espalda (se ocultan con mochila).
python tools/inercita_armor_gen.py   -> armor_models/inercita.json, textures/models/armor/3d/inercita.png, models/item/inercita_*.json
                                        y build/jefes/inercita_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

PAL = {'az': (80, 98, 132), 'az2': (54, 67, 92), 'azc': (134, 152, 172), 'azo': (32, 41, 56), 'malla': (48, 55, 60), 'malla2': (34, 40, 44),
       'ran': (14, 24, 30), 'gom': (24, 27, 30)}


def pixel(mat, x, y, w, h, rng):
    c, k = PAL[mat], rng.uniform(.97, 1.03)
    edge = 1.24 if y == 0 or x == 0 else .7 if y == h - 1 or x == w - 1 else 1
    if mat in ('az', 'az2', 'azc', 'azo'):
        if w >= 7 and h >= 4 and x in (1, w - 2) and y in (1, h - 2):              # remaches claros
            c, edge = PAL['azc'], 1.1
        elif w >= 6 and h >= 5 and (x + y) % 9 == 0 and rng.random() < .5:         # brillo en diagonal, como la Placa de Inercita
            k *= 1.13
        elif rng.random() < .04:
            k *= .85
    elif mat in ('malla', 'malla2'):
        k *= .88 if (x + y) % 2 else 1.08
    elif mat == 'ran':
        k *= 2 if (x - y) in (1, 2) else 1
        edge = 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in c)


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- casco de rendija
    b.box(H, 'az', (-4.8, -8.9, -4.7), (4.8, .2, 4.8))
    b.box(H, 'az', (-4, -9.6, -4), (4, -8.7, 4))
    b.box(H, 'azo', (-.7, -10.3, -4.2), (.7, -9.1, 3.6))                              # cresta
    b.box(H, 'ran', (-3.9, -5.9, -4.95), (3.9, -4.3, -4.4))                           # rendija
    b.plate(H, 'az', (0, -7.2, -5), (8.8, 2.4, 1.1), (-9, 0, 0))                      # frente
    b.plate(H, 'az', (0, -2, -5), (8.6, 3.8, 1.6), (9, 0, 0))                         # careta
    b.plate(H, 'azc', (0, -4.1, -5.3), (8.9, .7, 1.5), (9, 0, 0))
    for s in (-1, 1):
        q = b.sub(H, (s * 5, -4.6, .3), (0, 90, 0))
        b.octo(q, 'azo', 2, -.5, .5)
        b.octo(q, 'az2', 1.2, -.8, .8)
    # ---- malla, cuello y peto de tejas
    b.slot = 'chest'
    b.box(B, 'malla', (-4.5, -.1, -2.5), (4.5, 12.25, 2.5))
    b.box(B, 'malla2', (-4.3, -1, -2.95), (4.3, 1, 2.95))
    b.plate(B, 'az2', (0, -.6, -4.2), (9.2, 2.6, 1.3), (-18, 0, 0))                   # gola
    b.plate(B, 'az2', (0, -.8, 4.2), (9.2, 3, 1.3), (14, 0, 0))
    for k, m in enumerate(('az', 'az2', 'az')):
        b.plate(B, m, (0, 2.8 + 2.55 * k, -3.75 + .2 * k), (9 - .7 * k, 3.5, 1.5), (-9, 0, 0))
    b.box(B, 'azo', (-4.75, 9.7, -3), (4.75, 11.2, 3))                                # cinturón
    b.box(B, 'azc', (-1.1, 9.5, -3.6), (1.1, 11.8, -2.9))
    b.box(B, 'az', (-4.1, 1.2, 2.7), (4.1, 9, 3.8))                                   # espalda
    b.back = True
    for s in (-1, 1):                                                              # tubos: no se ven con mochila
        b.box(B, 'gom', (s * 1.6, 1.6, 3.7), (s * 2.9, 8, 5))
        b.box(B, 'azc', (s * 1.4, .9, 3.6), (s * 3.1, 2, 5.2))
        b.box(B, 'azc', (s * 1.4, 7.4, 3.6), (s * 3.1, 8.5, 5.2))
    b.back = False
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'malla', (-s * 1.3, -2.5, -2.53 - e), (s * 3.5, 10.25, 2.53 + e))
        b.plate(A, 'az', (s * 2, -2.7, 0), (6.4, 3.2, 7.4 + 2 * e), (0, 0, s * 13))    # hombrera de tres láminas
        b.plate(A, 'az2', (s * 3, 0, 0), (3, 3, 6.9 + 2 * e), (0, 0, s * 3))
        b.plate(A, 'az', (s * 3, 2.5, 0), (2.4, 2.8, 6.4 + 2 * e), (0, 0, s * 2))
        b.box(A, 'az2', (-s * 1.6, 5, -3.03 - e), (s * 4.1, 8.9, 3.03 + e))           # antebrazo
        b.plate(A, 'azc', (s * 4, 6.9, 0), (1, 3, 4))
        b.box(A, 'gom', (-s * 1.5, 8.8, -2.7 - e), (s * 3.7, 10.6, 2.7 + e))           # guante
        b.slot = 'legs'
        b.box(L, 'malla', (-2.2, -.2 - e, -2.47 - e), (2.2, 9 + e, 2.47 + e))
        for k, m in enumerate(('az', 'az2')):                                       # muslo de dos tejas
            b.plate(L, m, (s * .28, 1.4 + 2.4 * k, -3.2), (3.9 - .1 * k, 3.4, 1.4), (-8, 0, 0))
        b.plate(L, 'az2', (s * 2.7, 2.2, 0), (1.2, 4.4, 4.8), (0, 0, s * -4))
        b.plate(L, 'az', (0, 6.1, -3.3), (3.7, 2.4, 1.5), (-8, 0, 0))                 # rodillera
        b.slot = 'feet'
        b.box(L, 'az2', (-2.5, 7.8 - e, -2.8 - e), (2.5, 11.9 + e, 2.8 + e))
        b.box(L, 'gom', (-2.65, 11 - e, -3.8 - e), (2.65, 12.4 + e, 3.05 + e))
        b.plate(L, 'az', (0, 10.3, -3.1), (4.7, 2 + 2 * e, 1.7 + 2 * e), (-9, 0, 0))   # puntera
        b.plate(L, 'az', (0, 8.4, -3.1), (3.6, 3.6, 1), (2, 0, 0))                    # espinillera
    b.slot = 'legs'
    b.box(B, 'malla', (-4.4, 7, -2.43), (4.4, 12.1, 2.43))                             # cintura, bajo el peto
    return b


def main(show=True):
    build('inercita', geometry, pixel, (), 'inercita_armadura.png', show)


if __name__ == '__main__':
    main()
