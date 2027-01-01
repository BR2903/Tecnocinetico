"""Armadura de Combate Mk I "Infantería" (usuario, 2027-01-01, opción A): hierro, chatarra y lona hechos en un taller. Casco verde con gafas,
chaleco con una placa de hierro, portacargadores, hombreras y rodilleras. Base de la línea: la Mk II y la Mk III crecen desde aquí.
python tools/combat_mk1_armor_gen.py   -> armor_models/combat_mk1.json, textures/models/armor/3d/combat_mk1.png, models/item/combat_mk1_*.json
                                          y build/jefes/combat_mk1_armadura.png. Lo común está en tools/plate_armor.py.
"""
from plate_armor import Armor, build

PAL = {'lona': (140, 126, 90), 'lona2': (108, 96, 66), 'tela': (78, 86, 58), 'oliva': (84, 94, 58), 'oliva2': (62, 70, 44), 'hierro': (142, 144, 146),
       'hierro2': (98, 100, 104), 'cuero': (98, 66, 42), 'cuero2': (66, 44, 30), 'suela': (34, 31, 29), 'lente': (52, 64, 62), 'oxido': (132, 84, 54)}


def pixel(mat, x, y, w, h, rng):
    c, k = PAL[mat], rng.uniform(.96, 1.04)
    edge = 1.17 if y == 0 or x == 0 else .76 if y == h - 1 or x == w - 1 else 1
    if mat in ('lona', 'lona2', 'tela'):                                           # trama y arrugas
        k *= (.95 if (x + y) % 2 else 1.03) * (.87 if (x * 2 + y * 5) % 17 in (0, 1) and 0 < y < h - 1 else 1)
    elif mat in ('hierro', 'hierro2', 'oliva', 'oliva2'):                          # remaches, golpes, óxido y pintura saltada
        if w >= 5 and h >= 4 and x in (1, w - 2) and y in (1, h - 2):
            k *= 1.4 if mat[0] == 'o' else 1.28
        elif rng.random() < .07:
            k *= .8
        if mat[0] == 'h' and w >= 4 and h >= 4 and rng.random() < .07:
            c = PAL['oxido']
        if mat[0] == 'o' and (x in (0, w - 1) or y in (0, h - 1)) and rng.random() < .07:
            c, edge = PAL['hierro2'], 1.1
    elif mat in ('cuero', 'cuero2'):
        k *= .9 if (x + 2 * y) % 7 == 0 else 1
    elif mat == 'lente':                                                           # reflejo en diagonal
        k *= 2.2 if (x - y) in (0, 1) else 1.25 - .4 * y / max(1, h)
        edge = 1
    if w > 1 and h > 1:
        k *= edge
    return tuple(max(0, min(255, round(v * k))) for v in c)


def geometry():
    b = Armor()
    H, B = 'head', 'body'
    # ---- casco
    b.box(H, 'oliva', (-4.7, -8.9, -4.7), (4.7, -5, 4.7))
    b.box(H, 'oliva', (-3.8, -9.8, -3.8), (3.8, -8.7, 3.8))
    b.box(H, 'oliva2', (-5.2, -5.6, -5.3), (5.2, -4.72, 5.2))                          # ala
    b.box(H, 'oliva', (-4.6, -4.9, 2.2), (4.6, -2.2, 4.8))                            # nuca
    b.box(H, 'cuero2', (-4.26, -.2, -4.36), (4.26, .45, -.9))                           # barbuquejo
    b.box(H, 'cuero2', (-4.95, -7.6, -4.5), (4.95, -6.4, 4.93))                       # cinta de las gafas
    for s in (-1, 1):
        b.plate(H, 'oliva', (s * 4.75, -3.9, .6), (1, 2.6, 4.4), (0, 0, s * -7))
        b.box(H, 'cuero2', (s * 4.05, -3, -1.8), (s * 4.55, .3, -1.05))
        p = b.sub(H, (s * 1.95, -7, 0))
        b.octo(p, 'hierro2', 1.6, -5.6, -4.4)
        b.octo(p, 'lente', 1.15, -5.85, -5.2)
    # ---- chaqueta y chaleco
    b.slot = 'chest'
    b.box(B, 'lona', (-4.5, -.1, -2.5), (4.5, 12.25, 2.5))
    b.box(B, 'lona2', (-4.3, -.9, -2.92), (4.3, .93, 2.92))                           # cuello
    b.box(B, 'tela', (-4.65, 1.2, -2.85), (4.65, 9.4, 2.85))
    b.plate(B, 'hierro', (0, 3.5, -3.4), (6.6, 5, 1), (-3, 0, 0))
    b.box(B, 'oliva', (-3.4, 1.43, 2.7), (3.4, 8.2, 3.5))                             # placa de la espalda: fina, cabe bajo la mochila
    for s in (-1, 1):
        b.box(B, 'cuero', (s * 2.1, -1, -3.15), (s * 3.5, 1.8, 3.15))
    for x in (-2.55, 0, 2.55):                                                     # portacargadores con solapa
        b.box(B, 'lona', (x - 1.1, 6.4, -4.3), (x + 1.1, 9.2, -2.8))
        b.box(B, 'lona2', (x - 1.2, 6.2, -4.5), (x + 1.2, 7.3, -2.77))
    b.box(B, 'cuero', (-4.8, 9.6, -2.97), (4.8, 11, 2.97))
    b.box(B, 'hierro2', (-.9, 9.43, -3.3), (.9, 11.2, -2.83))
    for A, L, s in (('right_arm', 'right_leg', -1), ('left_arm', 'left_leg', 1)):
        b.slot, e = 'chest', .012 if s > 0 else 0                                      # los dos lados no comparten plano
        b.box(A, 'lona', (-s * 1.3, -2.5, -2.53 - e), (s * 3.5, 10.25, 2.53 + e))
        b.plate(A, 'hierro', (s * 1.6, -1.7, 0), (5, 2.6, 5.8 + 2 * e), (0, 0, s * 10))
        b.box(A, 'cuero', (-s * 1.5, 1, -2.7 - e), (s * 3.7, 1.9, 2.7 + e))
        b.box(A, 'cuero', (-s * 1.53, 7.2, -2.76 - e), (s * 3.75, 10.5, 2.76 + e))      # guante
        b.slot = 'legs'
        b.box(L, 'lona', (-2.2, -.2 - e, -2.47 - e), (2.2, 9 + e, 2.47 + e))
        b.box(L, 'cuero2', (-2.35, 4 - e, -2.65 - e), (2.35, 4.7 + e, 2.65 + e))
        b.plate(L, 'hierro', (0, 5.3, -3), (3.7, 3, 1), (-4, 0, 0))
        b.box(L, 'lona2', (s * 2, 1, -1.6), (s * 3.2, 3.8, 1.7))                        # bolsillo
        b.slot = 'feet'
        b.box(L, 'cuero', (-2.45, 8.2 - e, -2.75 - e), (2.45, 11.9 + e, 2.75 + e))
        b.box(L, 'suela', (-2.6, 11 - e, -3.7 - e), (2.6, 12.4 + e, 2.95 + e))
        b.box(L, 'cuero', (-2.33, 9.7 - e, -3.5 - e), (2.33, 11.2 + e, -2.4 + e))           # puntera
        b.box(L, 'cuero2', (-2.55, 8.1 - e, -2.9 - e), (2.55, 9.1 + e, 2.9 + e))
    b.slot = 'legs'
    b.box(B, 'lona', (-4.4, 7, -2.43), (4.4, 12.1, 2.43))                              # cintura, bajo la chaqueta
    return b


def main(show=True):
    build('combat_mk1', geometry, pixel, (), 'combat_mk1_armadura.png', show)


if __name__ == '__main__':
    main()
