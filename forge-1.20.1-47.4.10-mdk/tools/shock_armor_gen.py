"""Armadura de Choque "Saltador" (usuario, 2027-01-01): cazadora de piel con borrego, gorro y gafas de aviador, y piernas mecánicas con ballesta y muelle
por detrás (el salto cinético). Luces ámbar, no celestes. El usuario rechazó la primera ronda porque las armaduras parecían copias: silueta propia.
python tools/shock_armor_gen.py   -> armor_models/exo.json, textures/models/armor/3d/exo.png, models/item/exo_*.json
                                     y build/jefes/exo_armadura.png. Lo común está en tools/plate_armor.py. (En el código se llama "exo".)
"""
from plate_armor import Armor, build

PAL = {'piel': (112, 74, 46), 'piel2': (78, 50, 32), 'lana': (196, 180, 146), 'pana': (74, 70, 58), 'fund': (84, 84, 86), 'fund2': (56, 56, 59),
       'lat': (186, 142, 70), 'ace': (158, 162, 168), 'cob': (188, 112, 66), 'negro': (34, 33, 34), 'amb': (255, 176, 64), 'lente': (196, 122, 40)}


def pixel(mat, x, y, w, h, rng):
    c, k = PAL[mat], rng.uniform(.96, 1.04)
    edge = 1.16 if y == 0 or x == 0 else .76 if y == h - 1 or x == w - 1 else 1
    if mat in ('piel', 'piel2'):                                                   # grietas del cuero
        k *= .86 if (x * 3 + y * 5) % 13 == 0 else 1
    elif mat == 'lana':
        k *= .88 if y % 2 else 1.04
    elif mat == 'pana':
        k *= .93 if x % 2 else 1.03
    elif mat in ('fund', 'fund2', 'lat'):                                          # remaches y golpes
        if w >= 7 and h >= 5 and x in (1, w - 2) and y in (1, h - 2):
            k *= 1.45
        elif rng.random() < .1:
            k *= .82
    elif mat == 'ace':
        k *= 1.1 if x == 0 else .94
    elif mat == 'amb':
        k, edge = 1, 1
    elif mat == 'lente':
        k *= 1.5 if (x - y) in (1, 2) else 1.1
        edge = 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in c)


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- gorro de aviador con orejeras de borrego y gafas puestas
    b.box(H, 'piel', (-4.6, -8.7, -4.55), (4.6, -5.7, 4.65))
    b.box(H, 'piel', (-4.65, -5.9, -2.2), (4.65, -.6, 4.6))
    b.box(H, 'piel', (-3.7, -9.2, -3.7), (3.7, -8.5, 3.8))
    b.box(H, 'piel2', (-.5, -9.4, -4.68), (.5, -5.8, 4.75))                           # costura
    b.box(H, 'piel2', (-4.8, -4.9, -4.3), (4.8, -3.9, 4.8))                           # cinta de las gafas
    for s in (-1, 1):
        b.plate(H, 'lana', (s * 4.9, -2.6, -.6), (.8, 5, 3.4), (0, 0, s * -6))
        p = b.sub(H, (s * 1.95, -4.3, 0))
        b.octo(p, 'lat', 1.75, -5.4, -4.2)
        b.octo(p, 'lente', 1.2, -5.65, -5.1)
    # ---- cazadora
    b.slot = 'chest'
    b.box(B, 'piel', (-4.5, -.05, -2.5), (4.5, 11.5, 2.5))
    b.box(B, 'lana', (-4.7, -1.5, -3.4), (4.7, .9, 3.3))                              # cuello
    b.plate(B, 'lana', (-.9, 4.4, -2.7), (1.1, 8.6, .8), (0, 0, 3))                   # solapa
    b.box(B, 'piel2', (-4.65, 8.9, -2.7), (4.65, 10.1, 2.7))                          # cinturón
    b.box(B, 'lat', (.6, 8.7, -3.1), (2.2, 10.3, -2.6))
    b.box(B, 'lana', (-4.8, 11, -2.85), (4.8, 12.2, 2.85))                            # bajo
    b.box(B, 'piel2', (1.4, 5, -3.1), (3.8, 7.6, -2.4))                               # bolsillo
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'piel', (-s * 1.3, -2.5, -2.53 - e), (s * 3.5, 7.6, 2.53 + e))
        b.box(A, 'lana', (-s * 1.5, 6.8, -2.8 - e), (s * 3.8, 8.3, 2.8 + e))           # puño de borrego
        b.box(A, 'piel2', (-s * 1.27, 8.2, -2.45 - e), (s * 3.45, 10.4, 2.45 + e))     # guante
        b.slot = 'legs'
        b.box(L, 'pana', (-2.2, -.1 - e, -2.4 - e), (2.2, 9 + e, 2.4 + e))
        b.box(L, 'fund', (-2.6, 2.6 - e, -3.4 - e), (2.6, 5.4 + e, 3 + e))            # aro de la rodilla
        b.plate(L, 'lat', (0, 4, -3.7), (3.4, 2, .8))
        b.slot = 'feet'
        b.box(L, 'fund2', (-2.5, 5.45 - e, -2.7 - e), (2.5, 10.6 + e, 2.3 + e))        # caña de metal
        b.plate(L, 'fund', (0, 7.6, -3), (3.4, 4, .9), (3, 0, 0))
        b.box(L, 'amb', (-1.1, 6.6, -3.7), (1.1, 7.2, -3.2))                          # testigo de carga
        b.box(L, 'negro', (-2.8, 10.4 - e, -4.4 - e), (2.8, 12.4 + e, 3.03 + e))
        b.box(L, 'lat', (-2.9, 10.2 - e, -4.6 - e), (2.9, 11.2 + e, -2.9 + e))         # puntera
        X = s * .2                                                                 # ballesta que llega al suelo y muelle entre rodilla y talón
        b.plate(L, 'ace', (X, 5.6, 4.6), (3, .9, 4.2), (-28, 0, 0))
        b.plate(L, 'ace', (X, 8.4, 6.1), (2.9, 4.8, .9), (-8, 0, 0))
        b.plate(L, 'ace', (X, 11.2, 4.4), (3.1, .9, 4.2), (24, 0, 0))
        b.box(L, 'fund2', (X - .54, 5.6, 3.3), (X + .54, 11, 4.4))
        for k in range(5):
            b.plate(L, 'cob', (X, 6 + 1.2 * k, 3.88), (2.4, .6, 2.4), (0, 0, 9))
    b.slot = 'legs'
    b.box(B, 'pana', (-4.3, 7, -2.37), (4.3, 12.1, 2.37))                              # cintura, bajo la cazadora
    return b


def main(show=True):
    build('exo', geometry, pixel, ('amb', 'lente'), 'exo_armadura.png', show)


if __name__ == '__main__':
    main()
