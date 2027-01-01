"""Armadura Táctica "Sombra" (usuario, 2027-01-01, opción B): infiltrador ligero de tela balística azul noche. Capucha, media máscara, visor de DOS
lentes verdes (las pidió a juego con los dos ojos), bandolera cruzada y vendas en los antebrazos. Casi sin placas: es la de velocidad.
python tools/tactical_armor_gen.py   -> armor_models/tactical.json, textures/models/armor/3d/tactical.png, models/item/tactical_*.json
                                        y build/jefes/tactical_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

PAL = {'noc': (54, 62, 72), 'noc2': (38, 44, 52), 'neo': (28, 29, 32), 'pol': (48, 50, 54), 'nvg': (70, 168, 84)}


def pixel(mat, x, y, w, h, rng):
    c, k = PAL[mat], rng.uniform(.97, 1.03)
    edge = 1.18 if y == 0 or x == 0 else .76 if y == h - 1 or x == w - 1 else 1
    if mat in ('noc', 'noc2'):                                                     # tela balística: trama y arrugas
        k *= (.94 if (x + y) % 2 else 1.03) * (.88 if (x * 2 + y * 5) % 17 in (0, 1) and 0 < y < h - 1 else 1)
    elif mat == 'nvg':                                                             # reflejo de la lente
        k *= 1.5 if (x - y) in (0, 1) else 1
        edge = 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in c)


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- capucha, visor y media máscara
    b.box(H, 'noc', (-4.9, -8.9, -4.2), (4.9, .2, 4.9))
    b.box(H, 'noc', (-3.9, -9.7, -3.2), (3.9, -8.7, 4.2))
    b.plate(H, 'noc', (0, -8.3, -4.8), (9.2, 1.8, 1.7), (-16, 0, 0))                  # visera de tela
    b.box(H, 'neo', (-4.2, -7.6, -4.4), (4.2, .25, -3.6))                             # fondo oscuro de la capucha
    b.plate(H, 'pol', (0, -4.6, -4.7), (7.4, 2.7, .9))                                # montura del visor
    b.plate(H, 'pol', (0, -1.5, -4.8), (5.6, 2.9, 1.2), (8, 0, 0))                    # máscara
    for s in (-1, 1):
        b.plate(H, 'noc', (s * 4.5, -3.8, -4.6), (1.2, 7.8, 1.4), (0, 0, s * 4))      # borde de la capucha
        p = b.sub(H, (s * 1.9, -4.55, 0))                                          # una lente por ojo
        b.octo(p, 'neo', 1.5, -5.75, -5)
        b.octo(p, 'nvg', 1.1, -6, -5.5)
    # ---- chaqueta, cuello de la capucha y bandolera
    b.slot = 'chest'
    b.box(B, 'noc2', (-4.4, -.1, -2.4), (4.4, 12.2, 2.4))
    b.box(B, 'noc', (-4.85, -1.2, -3.2), (4.85, 1.4, 3.2))
    b.plate(B, 'noc', (0, 1.8, 3), (7, 3.4, 1), (6, 0, 0))                            # capucha caída por detrás
    b.box(B, 'noc', (-4.5, 1, -2.7), (4.5, 9.8, 2.7))
    b.plate(B, 'neo', (0, 5, -3), (1.4, 11, .7), (0, 0, 36))
    b.plate(B, 'neo', (0, 5, 2.85), (1.4, 11, .6), (0, 0, -36))
    for k in (-1, 0, 1):                                                           # munición de la bandolera
        b.plate(B, 'pol', (k * 1.9, 5 - k * 2.6, -3.6), (1.6, 1.9, .9), (0, 0, 36))
    b.box(B, 'neo', (-4.65, 9.7, -2.85), (4.65, 10.9, 2.85))                          # cinturón
    b.box(B, 'pol', (1.6, 9.4, -3.8), (3.8, 11.8, -2.6))                              # bolsa
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'noc2', (-s * 1.25, -2.4, -2.43 - e), (s * 3.4, 10.2, 2.43 + e))
        b.box(A, 'noc', (-s * 1.5, -2.8, -2.73 - e), (s * 3.7, 2, 2.73 + e))           # hombro de tela
        b.box(A, 'neo', (-s * 1.45, 5.4, -2.6 - e), (s * 3.6, 10.45, 2.6 + e))         # manga y guante
        for y in (5.8, 7.4):
            b.box(A, 'pol', (-s * 1.55, y, -2.76 - e), (s * 3.75, y + .6, 2.76 + e))   # correas
        b.slot = 'legs'
        b.box(L, 'noc2', (-2.2, -.2 - e, -2.37 - e), (2.2, 9 + e, 2.37 + e))
        b.box(L, 'neo', (-2.3, 2.6 - e, -2.6 - e), (2.3, 3.4 + e, 2.6 + e))
        b.plate(L, 'pol', (0, 5.3, -2.75), (3.4, 2.5, .8), (-4, 0, 0))                # rodillera
        if s < 0:
            b.box(L, 'pol', (-2, .8, -.8), (-2.9, 5.4, .8))                           # funda del cuchillo
        b.slot = 'feet'
        b.box(L, 'neo', (-2.4, 7.4 - e, -2.7 - e), (2.4, 11.9 + e, 2.7 + e))
        b.box(L, 'pol', (-2.5, 11.1 - e, -3.4 - e), (2.5, 12.35 + e, 2.87 + e))       # suela
        b.box(L, 'neo', (-2.25, 10 - e, -3.2 - e), (2.25, 11.3 + e, -2.4 - e))
        b.box(L, 'noc', (-2.5, 7.2 - e, -2.8 - e), (2.5, 8 + e, 2.8 + e))
    b.slot = 'legs'
    b.box(B, 'noc2', (-4.3, 7, -2.33), (4.3, 12.1, 2.33))                              # cintura, bajo la chaqueta
    return b


def main(show=True):
    build('tactical', geometry, pixel, (), 'tactical_armadura.png', show)


if __name__ == '__main__':
    main()
