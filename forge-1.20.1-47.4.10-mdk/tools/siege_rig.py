"""Araña de Asedio, rediseño "Viuda" (el usuario la eligió el 2026-12-31 entre tres propuestas).
Lo que significa cada parte en la pelea:
  shin{i} / lamp{i}   rodilla (con la canilla) y su luz: punto débil con vida; parpadea a media vida. Al romperse, la canilla
                      desaparece y queda stump{i}. La posición la calcula también el
                      servidor (SiegeSpiderEntity.LEG_ANCHORS, LEG_LIFT, LEG_FEMUR): siege_gen.py comprueba que coincidan
  gun0/1              cañones; con las seis patas suman ocho, como una araña de verdad
  missiles            lanzamisiles, sobre el abdomen
  abdomen             lo levanta para lanzar el haz de arrastre desde las hileras (las cuatro puntas del final)
Y hacia abajo, frente -Z, suelo en Y = 24; el renderer la escala x2.
"""
import math
from nether_remodel_rigs import Rig

PALETTE = {'dark': (30, 31, 36), 'steel': (104, 108, 116), 'chrome': (178, 184, 192), 'red': (255, 48, 40),
           'black': (24, 24, 30), 'gloss': (40, 42, 54), 'crimson': (124, 18, 24)}
rad = lambda *v: tuple(math.radians(q) for q in v)


class Build:
    def __init__(self):
        self.r, self.n = Rig(), 0

    def part(self, name, parent='root', at=(0, 0, 0), rot=(0, 0, 0)):
        return self.r.part(name, parent, at, rad(*rot))

    def sub(self, parent, at=(0, 0, 0), rot=(0, 0, 0)):
        self.n += 1
        return self.part(f'x{self.n}', parent, at, rot)

    def box(self, p, m, f, t):
        f, t = zip(*[(min(a, b), max(a, b)) for a, b in zip(f, t)])
        self.r.box(p, m, tuple(f), tuple(b - a for a, b in zip(f, t)))

    def plate(self, parent, m, at, size, rot=(0, 0, 0)):
        p = self.sub(parent, at, rot)
        self.box(p, m, [-v / 2 for v in size], [v / 2 for v in size])
        return p

    def beam(self, parent, m, a, b, w, d=None):
        """Barra de a a b (en el espacio de parent) de sección w x d."""
        d = d or w
        dx, dy, dz = (q - p for p, q in zip(a, b))
        L = math.sqrt(dx * dx + dy * dy + dz * dz)
        rx, rz = math.degrees(math.asin(dz / L)), math.degrees(math.atan2(-dx, dy))
        p = self.sub(parent, a, (rx, 0, rz))
        self.box(p, m, (-w / 2, 0, -d / 2), (w / 2, L, d / 2))
        return p

    def leg(self, i, side, at, yaw, lift, femur, splay):
        """Cadera (giro Y) -> muslo (sube `lift`) -> rodilla -> canilla hasta el suelo. Devuelve los nombres y el largo de la canilla."""
        hip = self.part(f'hip{i}', 'root', at, (0, side * yaw, 0))
        leg = self.part(f'leg{i}', hip, (0, 0, 0), (0, 0, -side * lift))
        shin = self.part(f'shin{i}', leg, (side * femur, 0, 0), (0, 0, side * (lift - splay)))
        knee_y = at[1] - femur * math.sin(math.radians(lift))
        return hip, leg, shin, (24 - knee_y) / math.cos(math.radians(splay))


LEGS = [(1, -1), (1, 0), (1, 1), (-1, -1), (-1, 0), (-1, 1)]                        # lado, fila (delante, medio, detrás): el orden del juego


LIFT, SPLAY = 54, 17                                                              # grados: subida del muslo y apertura de la canilla
FEMUR = (19, 17, 19)                                                              # delante, medio, detrás


def geometry():
    """Viuda negra. Cuerpo bajo colgado de patas muy arqueadas, abdomen enorme con el reloj de arena rojo y colmillos."""
    b = Build()
    b.part('body', 'root', (0, 10, -2))
    b.box('body', 'black', (-6, -3, -7), (6, 3, 7))
    b.box('body', 'gloss', (-5, -4.4, -6), (5, -3, 6))
    b.box('body', 'steel', (-3, -5, -4), (3, -4.4, 4))
    for s in (-1, 1):
        b.plate('body', 'gloss', (s * 6, -1.6, 0), (2.6, 4, 12), (0, 0, s * -26))
        for z in (-4, 0, 4):
            b.box('body', 'red', (s * 2 - .5, -5.4, z - .7), (s * 2 + .5, -4.8, z + .7))
    b.box('body', 'dark', (-2.4, -2.6, 6), (2.4, 1.6, 10))
    # abdomen: bulbo por capas, levantado
    ab = b.part('abdomen', 'body', (0, -1, 9), (24, 0, 0))
    for m, w, y0, y1, z0, z1 in (('black', 7, -7, 6, 0, 4), ('gloss', 10, -10, 8, 3, 8), ('black', 11.4, -11.4, 9, 7, 14), ('gloss', 10, -10, 7.6, 13, 18), ('black', 6.6, -7, 5, 17, 21.5)):
        b.box(ab, m, (-w, y0 + 2, z0), (w, y1 - 2, z1))
        b.box(ab, m, (-w + 2.4, y0, z0 + .2), (w - 2.4, y1, z1 - .2))
    for z, w in ((4.6, 8), (9.6, 9.4), (14.8, 8)):                                          # costillas de chapa
        b.box(ab, 'steel', (-w, -10.4 if w < 9 else -11.9, z), (w, -9.4, z + 1.4))
    # reloj de arena: en la panza y repetido en la grupa
    for k, w in enumerate((4, 2.6, 1.2, 2.6, 4)):
        b.box(ab, 'red', (-w, 8.2, 5.4 + k * 2.2), (w, 9.6, 7.6 + k * 2.2))
        b.box(ab, 'red', (-w * .8, -5 + k * 1.9, 20.8), (w * .8, -3.1 + k * 1.9, 22.2))
    for s in (-1, 1):
        for k, w in enumerate((3, 1.8, 3)):
            b.box(ab, 'red', (s * 10.6, -4 + k * 2.4, 10.5 - w), (s * 11.9, -1.6 + k * 2.4, 10.5 + w))
    for x, y in ((-2, 3), (2, 3), (0, 1), (0, 5)):                                           # hileras: emisor del haz
        b.box(ab, 'chrome', (x - .8, y - .8, 21), (x + .8, y + .8, 25))
    m = b.part('missiles', ab, (0, -11, 10.5))
    b.box(m, 'dark', (-6, -1.6, -4.4), (6, .6, 4.4))
    for x in (-4, 0, 4):
        for z in (-2.2, 2.2):
            b.box(m, 'steel', (x - 1.6, -2.4, z - 1.6), (x + 1.6, -1.2, z + 1.6))
            b.box(m, 'red', (x - .8, -2.9, z - .8), (x + .8, -2, z + .8))
    h = b.part('head', 'body', (0, 0, -7), (6, 0, 0))
    b.box(h, 'gloss', (-4.6, -4, -6), (4.6, 2, 1))
    b.box(h, 'black', (-3.6, -5, -5), (3.6, -4, 0))
    b.box(h, 'dark', (-3.8, -3, -6.6), (3.8, 1.4, -5.8))
    for x, y, q in ((-1.3, -.9, 2.2), (1.3, -.9, 2.2), (-3.3, -1.5, 1.4), (3.3, -1.5, 1.4), (-.8, -2.9, 1), (.8, -2.9, 1), (-2.4, -3, .9), (2.4, -3, .9)):
        b.box(h, 'red', (x - q / 2, y - q / 2, -7.2), (x + q / 2, y + q / 2, -6.4))
    for i, s in enumerate((-1, 1)):
        j = b.part(f'jaw{i}', h, (s * 2.2, 1.6, -5), (10, 0, s * -4))
        b.box(j, 'gloss', (-1.7, -1, -3), (1.7, 4.6, 1))
        b.box(j, 'crimson', (-1.9, 3, -3.2), (1.9, 4.4, 1.2))
        f = b.part(f'fang{i}', j, (0, 4.4, -1.6), (-16, 0, s * 12))
        b.box(f, 'chrome', (-.9, 0, -.9), (.9, 4, .9))
        t = b.sub(f, (0, 3.8, 0), (26, 0, 0))
        b.box(t, 'chrome', (-.6, 0, -.6), (.6, 3.6, .6))
    for i, s in enumerate((-1, 1)):
        g = b.part(f'gun{i}', 'body', (s * 6, -1, -7), (2, s * 8, 0))
        b.box(g, 'gloss', (-1.8, -2, -5), (1.8, 1.8, 2))
        b.box(g, 'dark', (-1, -1, -14), (1, 1, -5))
        b.box(g, 'steel', (-1.5, -1.5, -8), (1.5, 1.5, -6.6))
        b.box(g, 'steel', (-1.5, -1.5, -15.5), (1.5, 1.5, -13))
        b.box(g, 'red', (-.7, -.7, -15.9), (.7, .7, -15.2))
    for i, (s, row) in enumerate(LEGS):
        hip, leg, shin, T = b.leg(i, s, (s * 5.5, 9, row * 4.6 - 2), -row * 42, LIFT, FEMUR[row + 1], SPLAY)
        F = FEMUR[row + 1]
        b.box(hip, 'gloss', (-2, -2, -2), (2, 2, 2))
        b.box(leg, 'black', (0, -1.3, -1.3), (s * F, 1.3, 1.3))
        b.box(leg, 'gloss', (s * 3, -2.1, -1.8), (s * 10, .8, 1.8))
        b.box(leg, 'crimson', (s * 10, -1.8, -1.6), (s * 11.6, 1.6, 1.6))
        b.box(leg, 'gloss', (s * 12.4, -1.9, -1.6), (s * (F - 1.6), .8, 1.6))
        b.box(shin, 'steel', (-2, -2, -2), (2, 2, 2))
        b.box(shin, 'dark', (-1.2, -1.2, -2.2), (1.2, 1.2, 2.2))                               # lente rota debajo de la luz
        b.box(shin, 'dark', (s * 1.4, -1.2, -1.2), (s * 2.2, 1.2, 1.2))
        st = b.part(f'stump{i}', leg, (s * F, 0, 0))                                             # solo se ve con la pata partida
        b.box(st, 'steel', (s * -1.6, -1.9, -1.9), (s * .6, 1.7, 1.9))
        b.box(st, 'dark', (s * .4, -1.1, -1.1), (s * 1.6, 1.1, 1.1))
        b.box(st, 'chrome', (s * 1, -.9, -.8), (s * 3.4, -.2, -.1))
        b.box(st, 'crimson', (s * 1, .1, .2), (s * 2.8, .8, .9))
        c = b.sub(st, (s * 1.4, .4, -.6), (0, 0, s * 38))
        b.box(c, 'crimson', (0, -.3, -.3), (s * 2.6, .3, .3))
        lamp = b.part(f'lamp{i}', shin)
        b.box(lamp, 'red', (-1.3, -1.3, -2.6), (1.3, 1.3, 2.6))
        b.box(lamp, 'red', (s * 1.3, -1.3, -1.3), (s * 2.6, 1.3, 1.3))
        b.box(shin, 'black', (-1.1, 1.6, -1.1), (1.1, T * .5, 1.1))
        b.box(shin, 'gloss', (-1.6, 3, -1.6), (1.6, T * .42, 1.6))
        b.box(shin, 'crimson', (-1.5, T * .47, -1.5), (1.5, T * .47 + 1.6, 1.5))
        b.box(shin, 'black', (-.9, T * .5, -.9), (.9, T - 5, .9))
        b.box(shin, 'gloss', (-1.3, T * .58, -1.3), (1.3, T * .76, 1.3))
        b.box(shin, 'chrome', (-.6, T - 6, -.6), (.6, T, .6))
    for i, c in enumerate(c for p in b.r.parts for c in p['cubes']):                         # ninguna cara queda en el mismo plano que otra
        c['inset'] = round((i + 1) * .00018, 6)
    return b.r


def pixel(mat, x, y, w, h, rng):
    c, k = PALETTE[mat], rng.uniform(.93, 1.06)
    blot = math.sin(x * .9 + w * 1.7) + math.sin(y * .8 + h * 2.3) + math.sin((x + y) * .6 + w)
    if mat == 'red':
        return tuple(min(255, round(v * rng.uniform(.86, 1.05))) for v in c)
    if mat == 'steel':
        c = (126, 84, 60) if blot > 1.8 else c
    elif mat == 'gloss':                                                         # laca negra con reflejo
        c = (74, 78, 100) if y == 1 and h > 3 or blot > 2.3 else c
    elif mat == 'black':
        c = (38, 38, 48) if blot > 1.6 else c
    elif mat == 'chrome':
        c = (214, 220, 226) if x % 4 == 1 else (132, 138, 148) if x % 4 == 3 else c
    if w > 1 and h > 1:
        if y == 0 or x == 0:
            k *= 1.22
        elif y == h - 1 or x == w - 1:
            k *= .7
        if mat in ('steel', 'gloss') and w > 6 and h > 3 and x in (1, w - 2) and y in (1, h - 2):
            return (164, 160, 156) if mat != 'gloss' else (104, 106, 122)                       # remaches
    return tuple(max(0, min(255, round(v * k))) for v in c)
