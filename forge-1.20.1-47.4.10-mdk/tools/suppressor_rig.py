"""El Supresor: geometría según la lámina "El Warden de Inercita Corrupto" del usuario (2026-12-31), más el escudo que pidió en el pecho.
Lo que significa cada parte en la pelea:
  shield_left/right        hojas de la coraza: tapan el corazón y se abren como puertas (giro Y) al caer el escudo; no se desprenden
  shield_light_0..3        una luz por ancla: se apaga al redirigirla
  heart                    el corazón, punto débil; late
  chimney_i / chimney_light_i, jaw, drill (gira sobre Y), claw_k
  growth_*                 descargas y carne que solo salen al quedar expuesto
Y hacia abajo, frente -Z, suelo en Y = 24; el renderer lo escala x1,7.
"""
import math
from nether_remodel_rigs import Rig

PALETTE = {'sculk': (12, 58, 68), 'dark': (20, 18, 22), 'steel': (112, 114, 118), 'bone': (206, 190, 150), 'red': (255, 48, 40),
           'glow': (78, 224, 216), 'hot': (255, 150, 120), 'flesh': (96, 20, 28), 'talon': (70, 16, 22), 'metal': (138, 122, 110),
           'plate': (84, 94, 116), 'verd': (112, 120, 104), 'verdisc': (44, 124, 122), 'bronze': (128, 84, 50), 'pipe': (92, 62, 52),
           'rusty': (112, 56, 44), 'hose': (158, 34, 36), 'muscle': (158, 100, 92), 'heart': (206, 26, 30), 'number': (92, 100, 98), 'hazard': (206, 160, 44),
           'bandage': (190, 176, 150), 'cloth': (176, 160, 134), 'blood': (120, 12, 16)}
SCALE = 1.7
LEAN = 16

# Ataques: nombre -> (id, duración, tick del golpe) y poses: hueso -> [(tick, x, y, z), ...] en grados, sumadas a la postura
# de reposo. suppressor_gen.py las copia a SuppressorPose.java, así el juego y la vista previa usan los mismos números.
ATTACKS = {'DRILL': (1, 44, 24), 'CLAW': (2, 36, 18), 'ECHO': (3, 52, 28), 'CHARGE': (4, 66, 28), 'RESEAL': (5, 40, 24), 'ROAR': (6, 58, 34)}
POSES = {
    'DRILL': {'body': [(14, -6, 20, 0), (19, -6, 20, 0), (24, 14, -24, 0), (34, 12, -20, 0)], 'head': [(14, 4, -16, 0), (24, -12, 20, 0), (34, -10, 16, 0)],
              'arm_right': [(14, 34, 0, 8), (19, 38, 0, 8), (24, -62, 6, -14), (34, -58, 6, -14)], 'forearm_right': [(14, -52, 0, 0), (19, -56, 0, 0), (24, 18, 0, 0), (34, 14, 0, 0)],
              'arm_left': [(14, -20, 0, -10), (24, 26, 0, -14), (34, 22, 0, -12)], 'jaw': [(14, 4, 0, 0), (24, 16, 0, 0), (34, 10, 0, 0)]},
    'CLAW': {'body': [(12, -8, -24, 0), (15, -8, -26, 0), (20, 14, 28, 0), (27, 12, 24, 0)], 'head': [(12, 6, 20, 0), (20, -10, -22, 0), (27, -8, -18, 0)],
             'arm_left': [(12, -78, -46, -30), (15, -80, -52, -32), (20, -64, 48, 6), (27, -52, 50, 8)], 'forearm_left': [(12, -16, 0, 0), (20, 4, 0, 0), (27, 0, 0, 0)],
             'arm_right': [(12, 14, 0, 6), (20, 24, 0, 10), (27, 20, 0, 8)], 'jaw': [(12, 2, 0, 0), (20, 18, 0, 0), (27, 8, 0, 0)]},
    'ECHO': {'body': [(18, -22, 0, 0), (23, -24, 0, 0), (28, 30, 0, 0), (40, 27, 0, 0)], 'head': [(18, -12, 0, 0), (28, -24, 0, 0), (40, -20, 0, 0)],
             'arm_right': [(18, -138, 0, -12), (23, -144, 0, -12), (28, -48, 0, -10), (40, -46, 0, -10)], 'arm_left': [(18, -138, 0, 10), (23, -144, 0, 10), (28, -48, 0, 8), (40, -46, 0, 8)],
             'forearm_right': [(18, -10, 0, 0), (28, 20, 0, 0), (40, 18, 0, 0)], 'forearm_left': [(18, -10, 0, 0), (28, 16, 0, 0), (40, 14, 0, 0)], 'jaw': [(18, 14, 0, 0), (28, 4, 0, 0), (40, 4, 0, 0)]},
    'CHARGE': {'body': [(12, 24, 14, 0), (28, 26, 10, 0), (32, 22, -6, 0), (54, 22, -6, 0)], 'head': [(12, -30, -10, 0), (28, -30, -8, 0), (54, -26, 4, 0)],
               'arm_right': [(12, 10, 0, 4), (24, 16, 0, 4), (30, -66, 0, -12), (54, -66, 0, -12)], 'forearm_right': [(12, -30, 0, 0), (30, 14, 0, 0), (54, 14, 0, 0)],
               'arm_left': [(12, -36, 0, -8), (30, 36, 0, -18), (54, 36, 0, -18)], 'jaw': [(20, 6, 0, 0), (30, 20, 0, 0), (54, 16, 0, 0)]},
    'RESEAL': {'body': [(12, -14, 0, 0), (19, -16, 0, 0), (24, 12, 0, 0), (30, 10, 0, 0)], 'head': [(12, -18, 0, 0), (24, 10, 0, 0), (30, 8, 0, 0)],
               'arm_right': [(12, -20, 0, 52), (19, -20, 0, 58), (24, -34, -30, -12), (30, -34, -30, -12)], 'arm_left': [(12, -20, 0, -52), (19, -20, 0, -58), (24, -34, 30, 12), (30, -34, 30, 12)],
               'forearm_right': [(12, -10, 0, 0), (24, -44, 0, 0), (30, -44, 0, 0)], 'forearm_left': [(12, -10, 0, 0), (24, -44, 0, 0), (30, -44, 0, 0)], 'jaw': [(12, 20, 0, 0), (24, 0, 0, 0)]},
    'ROAR': {'body': [(20, -16, 0, 0), (29, -18, 0, 0), (34, 14, 0, 0), (48, 14, 0, 0)], 'head': [(20, -26, 0, 0), (29, -28, 0, 0), (34, -12, 0, 0), (48, -12, 0, 0)],
             'jaw': [(20, -8, 0, 0), (29, -10, 0, 0), (34, 34, 0, 0), (48, 32, 0, 0)], 'arm_right': [(20, -14, 0, 10), (34, 34, 0, 18), (48, 32, 0, 18)], 'arm_left': [(20, -14, 0, -10), (34, 34, 0, -20), (48, 32, 0, -20)],
             'forearm_right': [(34, -16, 0, 0), (48, -16, 0, 0)], 'forearm_left': [(34, -20, 0, 0), (48, -20, 0, 0)]}}
OPEN = {'body': (-12, 0, 0), 'head': (-14, 0, 5), 'jaw': (14, 0, 0), 'arm_left': (10, 0, -26), 'arm_right': (4, 0, 8), 'forearm_left': (-8, 0, -14)}   # expuesto
DOOR = 118                                                                             # giro de las hojas del escudo
FALL = {'body': (34, 0, 6), 'head': (22, 0, 8), 'jaw': (10, 0, 0), 'arm_left': (-44, 0, 6), 'arm_right': (-46, 0, -6), 'forearm_left': (14, 0, 0), 'forearm_right': (16, 0, 0)}   # muerto


def pose(attack, tick):
    """{hueso: (x, y, z)} de un ataque en un tick; mismo suavizado que SuppressorPose.sample."""
    out = {}
    for part, keys in POSES[attack].items():
        keys = [(0, 0, 0, 0)] + keys + [(ATTACKS[attack][1], 0, 0, 0)]
        for a, b in zip(keys, keys[1:]):
            if a[0] <= tick <= b[0]:
                t = (tick - a[0]) / (b[0] - a[0])
                t = t * t * (3 - 2 * t)
                out[part] = tuple(p + (q - p) * t for p, q in zip(a[1:], b[1:]))
                break
    return out


def geometry():
    r = Rig()
    n = [0]
    rad = lambda *v: tuple(math.radians(q) for q in v)

    def box(p, m, f, t):
        f, t = zip(*[(min(a, b), max(a, b)) for a, b in zip(f, t)])
        r.box(p, m, tuple(f), tuple(b - a for a, b in zip(f, t)))

    def sub(parent, at=(0, 0, 0), rot=(0, 0, 0)):
        n[0] += 1
        return r.part(f'x{n[0]}', parent, at, rad(*rot))

    def beam(parent, m, a, b, w, d=None):
        """Barra de sección w x d entre dos puntos."""
        v = [q - p for p, q in zip(a, b)]
        ln = math.sqrt(sum(q * q for q in v))
        p = sub(parent, a, (math.degrees(math.asin(v[2] / ln)), 0, math.degrees(math.atan2(-v[0], v[1]))))
        d = d or w
        box(p, m, (-w / 2, -.25, -d / 2), (w / 2, ln + .25, d / 2))
        return p

    def path(parent, m, pts, w, w1=None):
        for k, (a, b) in enumerate(zip(pts, pts[1:])):
            beam(parent, m, a, b, w + ((w1 or w) - w) * k / max(1, len(pts) - 2))

    def tentacle(name, parent, pts, w):
        """Tentáculo de carne corrupta; los `growth_*` solo se ven (crecen) al quedar expuesto."""
        g = r.part(name, parent, pts[0]) if name else sub(parent, pts[0])
        rel = [tuple(b - a for a, b in zip(pts[0], q)) for q in pts]
        path(g, 'flesh', rel, w, w * .45)

    def chain(parent, pts):
        """Cadena colgante: eslabones de canto y de plano a lo largo de una línea."""
        k = 0
        for a, b in zip(pts, pts[1:]):
            ln = math.dist(a, b)
            m = max(1, round(ln / 2.3))
            for i in range(m):
                p, q = [tuple(u + (v - u) * t / m for u, v in zip(a, b)) for t in (i, i + 1)]
                beam(parent, 'steel', p, q, *((1.9, .6) if k % 2 else (.6, 1.9)))
                k += 1

    def horn(parent, at, rot, ln, w):
        """Espina de sculk endurecido, con la punta encendida."""
        t = sub(parent, at, rot)
        box(t, 'verdisc', (-w / 2, -ln * .6, -w / 2), (w / 2, .6, w / 2))
        box(t, 'glow', (-w * .3, -ln, -w * .3), (w * .3, -ln * .55, w * .3))

    def fang(parent, at, rot, ln, s):
        """Colmillo de dos tramos; s = 1 cuelga, s = -1 sube."""
        t = sub(parent, at, rot)
        box(t, 'bone', (-.75, 0, -.75), (.75, s * ln * .6, .75))
        box(t, 'bone', (-.42, s * ln * .55, -.42), (.42, s * ln, .42))

    def pad(a, s):
        """Hombrera de chapa doblada, con espinas que la atraviesan."""
        p = sub(a, (s * .6, -2.4, 0), (0, 0, s * 7))
        box(p, 'verd', (-5.6, -3, -5.8), (5.6, 5.4, 5.8))
        box(p, 'verd', (-5, -4.2, -5), (5, -2.8, 5))
        box(p, 'bronze', (-6, 4, -6.2), (6, 5.8, 6.2))
        if s > 0:
            box(p, 'number', (-4.6, -2.7, -6.7), (4.6, 3.8, -5.5))                    # número de serie: solo queda uno
        for x, z, ln, rz in ((s * 4, -2.4, 7, s * 24), (s * 1, 1.6, 5, s * 6), (s * 4.4, 3, 5, s * 36)):
            horn(p, (x, -3.6, z), (-6, 0, rz), ln, 2)

    def arm_flesh(a):
        """Brazo en carne viva entre la hombrera y el antebrazo."""
        box(a, 'flesh', (-3.3, 1, -3.3), (3.3, 15.4, 3.3))
        for k, x in enumerate((-3, -1.2, .8, 2.6)):
            path(a, 'muscle', ((x, 2, -3.4), (x + .5 * (-1) ** k, 9, -3.9), (x * .8, 15, -3.4)), 1.3)
            path(a, 'muscle', ((x, 2, 3.4), (x - .5 * (-1) ** k, 9, 3.9), (x * .8, 15, 3.4)), 1.3)
        for s in (-1, 1):
            for k, z in enumerate((-2, .2, 2.2)):
                path(a, 'muscle', ((s * 3.4, 2, z), (s * 3.8, 9, z + .4), (s * 3.4, 15, z)), 1.2)

    def claw(g, k):
        """Dedo de tres falanges con uña manchada."""
        box(g, 'sculk', (-1.35 * k, -.6, -1.35 * k), (1.35 * k, 4.4 * k, 1.35 * k))
        t = sub(g, (0, 4 * k, 0), (30, 0, 0))
        box(t, 'sculk', (-1.05 * k, -.3, -1.05 * k), (1.05 * k, 3 * k, 1.05 * k))
        u = sub(t, (0, 2.7 * k, 0), (24, 0, 0))
        box(u, 'talon', (-.8 * k, 0, -.8 * k), (.8 * k, 2.4 * k, .8 * k))
        box(u, 'talon', (-.45 * k, 2.2 * k, -.45 * k), (.45 * k, 4.4 * k, .45 * k))

    # ------------------------------------------------------------------ tronco encorvado, con el pecho reventado
    r.part('body', 'root', (0, -5, 1.6), rad(LEAN, 0, 0))
    box('body', 'sculk', (-7.4, 0, -3.4), (7.4, 11.6, 5.4))                                    # vientre
    box('body', 'sculk', (-11, -16, 0), (11, 2, 8))
    box('body', 'sculk', (-11, -16, -5), (11, -9, .2))
    box('body', 'sculk', (-9.6, 1, -4.8), (9.6, 4.4, .2))
    for s in (-1, 1):
        box('body', 'sculk', (s * 7.8, -9.4, -5), (s * 11, 1.6, .2))
        for y in (-9.4, -.6):
            box('body', 'sculk', (s * 5.6, y, -4.7), (s * 8.2, y + 2, .2))
        box('body', 'verd', (s * 5.6, 7, -4.4), (s * 8.6, 12.4, 3))                    # placas de la cadera
        box('body', 'bronze', (s * 5.6, -17.4, -6), (s * 8.8, -10.4, -4.4))            # tirantes bajo la cabeza
    for s in (-1, 1):
        box('body', 'verd', (s * 12, -14, -6.4), (s * 4, -9.6, -4.6))
    box('body', 'flesh', (-7.9, -9.4, -.9), (7.9, 1.4, .3))
    for x, y, w, h, d in ((-6.3, -6.6, 2.8, 4, 3.2), (6.2, -6, 3, 4.4, 3), (-6.4, -.6, 2.8, 3.4, 3.4), (6, -.8, 3.2, 3.6, 3.1), (0, .8, 6, 2, 3.2), (-.6, -8.6, 7, 1.8, 3)):
        box('body', 'flesh', (x - w / 2, y - h / 2, -d), (x + w / 2, y + h / 2, -.6))
    for x, y, ln in ((-3.4, 1, 6), (.6, 1.4, 8), (3, 1, 4.4)):                          # lo que gotea del corazón
        box('body', 'flesh', (x - .45, y, -5.3), (x + .45, y + ln, -4.6))
    # corazón de carne, rojo siempre: late más fuerte al quedar expuesto
    c = r.part('heart', 'body', (0, -4, -3), rad(0, 0, 14))
    box(c, 'heart', (-3.2, -3, -1.9), (3, 1.6, 1.7))
    box(c, 'heart', (-2.2, 1.2, -1.6), (2, 3.4, 1.4))
    box(c, 'heart', (-1, 3, -1.2), (1, 4.6, 1))
    box(c, 'hot', (-1.9, -1.9, -2.4), (.4, .6, -1.7))
    for a, b, w in (((-1.6, -2.6, 0), (-2.2, -5.4, .4), 1.5), ((1, -2.6, 0), (1.8, -5.6, .4), 1.7), ((2.6, -1, 0), (6.4, -2.6, 1), 1.1), ((-2.8, 0, 0), (-6.6, 1, 1), 1.1), ((-2.6, -2, 0), (-6.4, -5, 1), .9), ((1.8, 2, 0), (5.4, 4, 1), 1)):
        beam(c, 'heart', a, b, w)
    for s in (-1, 1):                                                                # costillas alrededor
        for y, ln, up in ((-8.8, 3.4, 9), (-6, 4.6, 4), (-3.2, 5, -1), (-.4, 4.4, -6), (2.2, 3, -13)):
            a = sub('body', (s * 9, y, -5), (0, s * 14, s * up))
            box(a, 'bone', (s * 1.6, -.9, -1.3), (s * -ln, .9, .5))
            box(sub(a, (s * (-ln + .3), 0, -.5), (0, s * -44, 0)), 'bone', (0, -.6, -.7), (s * -2.2, .6, .6))
    # ------------------------------------------------------------------ ESCUDO del pecho: dos hojas de inercita que se abren como puertas
    for s in (-1, 1):
        d = r.part('shield_' + ('left' if s > 0 else 'right'), 'body', (s * 9.4, -3.4, -7.6))
        X = lambda x: s * (x - 9.4)
        box(d, 'steel', (X(10.2), -6.4, -.5), (X(8.8), 6.2, 1.1))                       # bisagra
        for y0, y1, inner in ((-5.8, -2.6, .15), (-2.8, 3, 3.4), (2.8, 6, .15)):
            box(d, 'plate', (X(9), y0, -.8), (X(inner), y1, .4))
        for y in (-3.1, 2.5):                                                        # marco de la mirilla y refuerzos
            box(d, 'bronze', (X(4.4), y - .45, -1.5), (X(.2), y + 1.05, -.2))
        box(d, 'bronze', (X(4.6), -2.6, -1.4), (X(3.2), 2.8, -.1))
        box(d, 'bronze', (X(8.9), -.7, -1.3), (X(4.6), .9, -.4))
        beam(d, 'steel', (X(3.4), -2.1, -.8), (X(.3), -.2, -.9), .65)
        beam(d, 'steel', (X(3.4), 2.3, -.8), (X(.3), .4, -.9), .65)
        for k, y in ((0, -4.4), (2, 4.4)):
            i = k + (1 if s > 0 else 0)
            box(d, 'dark', (X(6.8), y - 1.1, -1.4), (X(2.6), y + 1.1, -.5))
            box(r.part(f'shield_light_{i}', d), 'red', (X(6.2), y - .6, -1.8), (X(3.2), y + .6, -1))
        path(d, 'flesh', [(X(9), 1.6, .5), (X(6), 3, 1.1), (X(3.6), 1, .7)], 1.1)         # la carne la sujeta por dentro
        path(d, 'flesh', [(X(9), -3.6, .5), (X(6), -2, 1.1), (X(3.8), -3.4, .7)], 1.1)
    # ------------------------------------------------------------------ joroba: espaldar oxidado, espinas y tres chimeneas
    box('body', 'verd', (-9.4, -18.4, .6), (9.4, -15.6, 9.6))
    box('body', 'verd', (-10, -16.6, 7.6), (10, -2.4, 10.4))
    box('body', 'hazard', (1.8, -15, 10), (9.4, -9, 11))                             # franjas de aviso
    for y in (-14.4, -10.4, -6.4):
        box('body', 'dark', (-1.1, y, 10), (1.3, y + 2.4, 10.9))
        box('body', 'red', (-.6, y + .7, 10.4), (.8, y + 1.7, 11.2))
    for s in (-1, 1):
        box('body', 'bronze', (s * 9.4, -13, 6.8), (s * 11.6, -4, 9.6))
        path('body', 'verdisc', [(s * x, y, z) for x, y, z in ((5, -2.8, 10.4), (6.2, .4, 11), (4.4, 2.6, 10.6), (5.6, 5.4, 9.4))], 1.6, 1)
        path('body', 'verdisc', [(s * x, y, z) for x, y, z in ((6.2, .4, 11), (8.6, 1.4, 10.6), (9, 4, 10))], 1.2)
        path('body', 'verdisc', [(s * x, y, z) for x, y, z in ((4.4, 2.6, 10.6), (2.4, 3.4, 10.2))], 1.1)
        for x, z, ln, rx in ((1.6, 2.6, 3.4, -12), (3.2, 5.6, 4.6, -28), (1.4, 8.6, 3.6, -44)):
            horn('body', (s * x, -18, z), (rx, 0, s * 12), ln, 1.5)
    for i, (x, y, z, rx, rz, h, w) in enumerate(((-6.4, -15, 7, -LEAN - 10, -11, 17, 2.1), (6.4, -15, 7, -LEAN - 10, 11, 17, 2.1), (-8.4, -8, 8.6, -LEAN - 38, -24, 13, 1.8))):
        q = r.part(f'chimney_{i}', 'body', (x, y, z), rad(rx, 0, rz))
        box(q, 'verd', (-w - 1.3, -5.4, -w - 1.3), (w + 1.3, 1.6, w + 1.3))
        box(q, 'pipe', (-w, -h, -w), (w, -5, w))
        l = r.part(f'chimney_light_{i}', q)
        for y0 in (-h + 2.4, -h + 5.4):
            box(q, 'talon', (-w - .1, y0 + .1, -w - .1), (w + .1, y0 + 1.2, w + .1))
            box(l, 'red', (-w - .25, y0, -w - .25), (w + .25, y0 + 1.3, w + .25))
        box(q, 'bronze', (-w - .5, -h - .8, -w - .5), (w + .5, -h + .8, w + .5))
        box(l, 'red', (-w + .5, -h - 1.1, -w + .5), (w - .5, -h - .4, w - .5))
    # ------------------------------------------------------------------ cabeza adelantada: casi todo boca
    r.part('head', 'body', (0, -13.4, -5.6), rad(-LEAN + 5, 0, 0))
    box('head', 'sculk', (-7.6, -15.6, -8), (7.6, -9, 5))
    box('head', 'sculk', (-7.6, -9.2, -1.6), (7.6, 0, 5))
    for s in (-1, 1):
        box('head', 'sculk', (s * 5.8, -9.2, -7.8), (s * 7.6, -5, -1.4))
        box('head', 'flesh', (s * 5.9, -5.2, -7), (s * 7.3, -1.4, -1.4))                # mejillas desgarradas
        path('head', 'muscle', [(s * 7, -5.6, -6), (s * 7.3, -2, -5)], 1)
        path('head', 'muscle', [(s * 7, -5.6, -3.4), (s * 7.3, -1.6, -2.8)], 1)
    box('head', 'dark', (-5.9, -9.2, -2.3), (5.9, -.4, -1.4))
    box('head', 'flesh', (-5.9, -9.5, -7.7), (5.9, -8.4, -1.6))
    for x, y, w, h in ((-3.4, -2.6, 1.8, 1.4), (-.6, -1.8, 2.8, 1), (2.6, -2.6, 2, 1.6)):
        box('head', 'red', (x - w / 2, y - h / 2, -2.7), (x + w / 2, y + h / 2, -2))
    for k, x in enumerate((-5.2, -3.3, -1.2, 1, 3, 4.9)):                             # colmillos
        fang('head', (x + .1, -8.7, -7.3), (4 * (-1) ** k, 0, 4 * math.sin(k * 2.1)), (3.2, 4.6, 2.8, 3.2, 4.8, 3)[k], 1)
    for k, z in enumerate((-5.2, -3.2)):
        for s in (-1, 1):
            fang('head', (s * 5.5, -8.7, z), (0, 0, s * 5), 2.8 - k * .5, 1)
    for pts in (((-1.4, -15.7, -6), (0, -15.8, -3), (-1.6, -15.8, 0)), ((3.4, -15.5, -8.1), (4.4, -14.2, -8.2))):
        path('head', 'red', pts, .6)
    v = sub('head', (0, -11.9, -1.5), (0, 0, -3))                                     # venda ensangrentada donde estarían los ojos
    box(v, 'bandage', (-8.2, -2, -7.4), (8.2, 1.6, -6.4))
    box(sub(v, (0, 1, 0), (0, 0, 7)), 'cloth', (-8.4, -.8, -7.7), (8.4, .7, -6.6))
    box(v, 'cloth', (-8.2, -2, 6), (8.2, 1.6, 7))
    for s in (-1, 1):
        box(sub(v, (s * 7.9, 0, -.2), (0, 90, 0)), 'cloth', (-6.8, -2, -.5), (6.8, 1.6, .5))
    for x, y, ln in ((-4, 1.2, 2.6), (-2.9, 1.4, 1.4), (3.4, 1.4, 3.2), (4.5, 1.3, 1.8)):    # sangre que baja de las cuencas
        box(v, 'blood', (x - .4, y, -7.7), (x + .4, y + ln, -6.8))
    box(v, 'cloth', (-1.6, -1.5, 6.6), (1.4, 1.1, 8.4))                             # nudo y cabos sueltos por detrás
    path(v, 'cloth', ((-.8, .6, 8), (-2.4, 4, 9.4), (-2, 7.6, 9)), 1.5, 1.2)
    path(v, 'cloth', ((.8, .6, 8), (2.6, 3.4, 9.2), (3.4, 6, 9.8)), 1.4, 1.1)
    j = r.part('jaw', 'head', (0, -1.8, 0), rad(12, 0, 0))
    box(j, 'sculk', (-7.2, .6, -8.6), (7.2, 3.6, 2))
    box(j, 'flesh', (-6, -.1, -7.8), (6, 1, .6))
    for k, x in enumerate((-5.4, -3.5, -1.4, .9, 3, 5)):
        fang(j, (x, .6, -7.9), (5 * (-1) ** k, 0, 5 * math.cos(k * 1.7)), (3, 4, 2.4, 2.6, 3.8, 3)[k], -1)
    for x, y, ln in ((-4.8, 1.2, 4), (-2, 1.6, 3), (1.4, 1.2, 4.6), (4.4, 1.4, 3.6)):
        box(j, 'muscle', (x - .4, y, -9), (x + .4, y + ln, -8.4))
    for s in (-1, 1):                                                                # tentáculos del Warden hechos cuernos de óxido
        h = r.part('horn_' + ('left' if s > 0 else 'right'), 'head', (s * 7.2, -12.4, -1.4))
        q = lambda *pts: [(s * x, y, z) for x, y, z in pts]
        box(h, 'verdisc', (s * -.4, -1.6, -1.4), (s * 4, 2, 1.4))
        path(h, 'verdisc', q((3, 0, 0), (6.6, -.6, 0), (8.6, -4, 0), (8, -8.6, 0)), 3, 2.2)
        path(h, 'glow', q((8, -8.6, 0), (6.6, -11.4, 0)), 1.7)
        path(h, 'verdisc', q((8.4, -3.4, 0), (11, -5.4, 0)), 1.8)
        path(h, 'glow', q((11, -5.4, 0), (11.2, -8, 0)), 1.3)
        path(h, 'verdisc', q((7.6, -6, 0), (5.2, -7.2, 0)), 1.4)
        for x, y, ln in ((3.4, 1, 4), (5.4, .4, 5.2), (7.6, -1, 3.6)):
            box(h, 'rusty', (s * x - .5, y, -.5), (s * x + .5, y + ln, .5))
    # ------------------------------------------------------------------ brazo derecho: taladro con carcasa
    a = r.part('arm_right', 'body', (-14.2, -12, 0), rad(-LEAN - 12, 0, 21))
    pad(a, -1)
    arm_flesh(a)
    f = r.part('forearm_right', a, (0, 14.6, 0), rad(-26, 0, 4))
    box(f, 'verd', (-4.4, -1.4, -4.4), (4.4, 9.4, 4.4))
    box(f, 'bronze', (-5.1, -1, -5.1), (5.1, 1, 5.1))
    for x0, x1, z0, z1 in ((-2.6, 2.6, -4.9, -4.2), (-2.6, 2.6, 4.2, 4.9)):              # ventanas con la bobina
        box(f, 'dark', (x0, 1.8, z0), (x1, 7.8, z1))
    for x0, x1 in ((-4.9, -4.2), (4.2, 4.9)):
        box(f, 'dark', (x0, 1.8, -2.6), (x1, 7.8, 2.6))
    for k in range(4):
        beam(f, 'red', (-2.2, 2.6 + k * 1.4, -4.8), (2.2, 3.4 + k * 1.4, -4.8), .7)
        beam(f, 'red', (-4.8, 2.6 + k * 1.4, -2.2), (-4.8, 3.4 + k * 1.4, 2.2), .7)
    box(f, 'bronze', (-5.5, 8.6, -5.5), (5.5, 11.6, 5.5))
    path(a, 'hose', ((-3.4, 3, 4), (-7, 7, 5), (-8, 13, 3), (-5.2, 18, .4)), 1.5)
    path(a, 'hose', ((3, 4.4, 4.4), (6, 9, 5.4), (6, 14.6, 3.4), (4.6, 19, 1.6)), 1.4)
    horn(f, (-4.6, 1, 0), (0, 0, -66), 4, 1.4)
    horn(f, (-4.4, 4.6, 2), (0, 0, -52), 3, 1.2)
    r.part('drill', f, (0, 11.4, 0))
    for k in range(6):
        w, y0 = 4.7 - k * .74, k * 2.6
        for ang in (0, 45):
            box(sub('drill', (0, y0, 0), (0, ang, 0)), 'metal', (-w * .92, 0, -w * .92), (w * .92, 2.7, w * .92))
    turns = [(math.radians(40 * k), k * .8, 5.4 - k * .235) for k in range(20)]
    for (a0, y0, r0), (a1, y1, r1) in zip(turns, turns[1:]):
        beam('drill', 'steel', (r0 * math.cos(a0), y0 + .4, r0 * math.sin(a0)), (r1 * math.cos(a1), y1 + .4, r1 * math.sin(a1)), 1)
    box('drill', 'steel', (-.55, 15.2, -.55), (.55, 18, .55))
    # ------------------------------------------------------------------ brazo izquierdo: garra
    a = r.part('arm_left', 'body', (14.2, -12, 0), rad(-LEAN - 8, 0, -16))
    pad(a, 1)
    arm_flesh(a)
    f = r.part('forearm_left', a, (0, 14.6, 0), rad(-20, 0, 9))
    box(f, 'sculk', (-4.2, -1.4, -4.2), (4.2, 10, 4.2))
    box(f, 'bronze', (-5, 1.6, -5), (5, 6.6, 5))
    box(f, 'bronze', (-5.5, -.4, -5.5), (5.5, 2.6, 5.5))
    path(f, 'red', ((-1, 1.4, -5.6), (.6, 3.4, -5.2), (-.8, 5, -5.2), (.8, 7.4, -5)), .8)
    horn(f, (4.6, 2.6, 0), (0, 0, 60), 4.4, 1.5)
    horn(f, (4.6, 5.6, 2), (0, 0, 74), 3.2, 1.2)
    box(f, 'sculk', (-4.7, 8.6, -4.6), (4.7, 13.6, 4))
    path(f, 'red', ((-2, 8.8, -4.7), (-.4, 11, -4.8), (-2.2, 13.4, -4.7)), .8)
    path(f, 'red', ((2.6, 9, -4.7), (1.6, 12.8, -4.8)), .7)
    for k, (x, z, rx, rz) in enumerate(((-3.6, -3.4, -26, 12), (-1, -4, -32, 4), (1.8, -3.8, -28, -5), (4, -2, -14, -20))):
        claw(r.part(f'claw_{k}', f, (x, 12.8, z), rad(rx, 0, rz)), 1)
    claw(r.part('claw_4', f, (-3.6, 11, 2.6), rad(16, 0, 34)), .85)
    # ------------------------------------------------------------------ cadenas rotas
    chain('body', ((-10.6, -3, 8.6), (-12.4, 6, 10.6), (-12, 15, 12), (-14, 23, 15)))
    chain('body', ((10.6, -3, 8.6), (12.6, 6, 10), (12, 15, 11), (14.4, 22, 13)))
    chain(f, ((4.6, 5, 3.6), (6.4, 10, 5), (6, 15, 6)))
    # ------------------------------------------------------------------ piernas acorazadas
    for s in (-1, 1):
        g = r.part('leg_' + ('left' if s > 0 else 'right'), 'root', (s * 5.4, 5, 1), rad(0, s * -9, s * -5))
        box(g, 'sculk', (-3.7, -2, -3.8), (3.7, 18, 3.8))
        box(g, 'verd', (-3, 2, -5), (3.2, 8, -3.5))
        box(g, 'bronze', (-2.4, 8.6, -4.7), (2.2, 11.2, -3.5))
        box(g, 'verd', (s * 3.2, .8, -2.8), (s * 4.8, 8, 2.8))
        path(g, 'red', ((-2.6, 11.4, -4), (-1.2, 13.6, -4), (-2.4, 16.2, -4)), .6)
        box(g, 'sculk', (-4.5, 16, -5), (4.5, 18.9, 4.5))
        for x in (-3.1, 0, 3.1):
            box(g, 'bone', (x - 1.25, 15.5, -6.6), (x + 1.25, 18.9, -4.4))
    # ------------------------------------------------------------------ solo al quedar expuesto: descargas del corazón y carne que brota
    for i, pts in enumerate((((-3.4, -3, -1), (-6, -4, -3), (-5, -7, -4), (-10, -10, -6), (-9, -13, -6), (-15, -17, -7)), ((3.4, -2.4, -1), (6, -3, -3), (6, -6, -4), (11, -8, -6), (11, -11, -6), (17, -13, -7)),
                             ((-3.4, 2, -1), (-6, 2, -3), (-7, 4, -4), (-13, 5, -6), (-14, 9, -6)), ((3, 3, -1), (5, 3, -3), (6, 6, -4), (11, 8, -5), (12, 13, -6)))):
        path(r.part(f'growth_{i}', 'body', (0, -4, -4)), 'hot' if i % 3 == 0 else 'red', pts, 1.1, .5)
    tentacle('growth_4', 'body', ((-5.8, 1, -4), (-8, 4, -7), (-7, 8, -8), (-9.4, 10, -9.6)), 1.6)
    tentacle('growth_5', 'body', ((5.4, 1.4, -4), (7, 5, -6.6), (5.4, 9, -7.6), (7.6, 11.6, -9)), 1.6)
    for i, c in enumerate(c for p in r.parts for c in p['cubes']):
        c['inset'] = round((i % 600 + 1) * .00018, 6)
    return r


def anchor():
    """Ancla de contención: poste de inercita con volante. lamp_red alimenta el escudo; lamp_cyan, ya desviada; turn_k, vueltas dadas."""
    r = Rig()
    n = [0]

    def box(p, m, f, t):
        r.box(p, m, tuple(f), tuple(b - a for a, b in zip(f, t)))

    def bar(parent, m, a, b, w):
        v = [q - p for p, q in zip(a, b)]
        ln = math.sqrt(sum(q * q for q in v))
        n[0] += 1
        p = r.part(f'x{n[0]}', parent, a, (math.asin(v[2] / ln), 0, math.atan2(-v[0], v[1])))
        box(p, m, (-w / 2, -.2, -w / 2), (w / 2, ln + .2, w / 2))

    r.part('post')
    box('post', 'plate', (-8, 21, -8), (8, 24, 8))
    for x in (-6.6, 5):
        for z in (-6.6, 5):
            box('post', 'steel', (x, 20, z), (x + 1.6, 21.4, z + 1.6))
    box('post', 'verd', (-4.6, 3, -4.6), (4.6, 21.2, 4.6))
    for y in (16, 4.4):
        box('post', 'bronze', (-5.2, y, -5.2), (5.2, y + 2, 5.2))
    box('post', 'plate', (-6, -1, -6), (6, 3.2, 6))
    box('post', 'dark', (-2, -11, -2), (2, -.8, 2))
    for x in (-4.4, 4.4):
        for z in (-4.4, 4.4):
            bar('post', 'steel', (x, -11, z), (x, -.6, z), 1.1)
    box('post', 'bronze', (-5.4, -13, -5.4), (5.4, -10.8, 5.4))
    bar('post', 'steel', (0, -16, 0), (0, -12.6, 0), 1.6)
    for a, b in (((-4.6, 8, 0), (-8, 13, 1)), ((-8, 13, 1), (-7, 21.4, 2)), ((4.6, 8, 0), (8, 14, -1)), ((8, 14, -1), (6.8, 21.4, -2))):
        bar('post', 'hose', a, b, 1.7)
    for name, m in (('lamp_red', 'red'), ('lamp_cyan', 'glow')):
        r.part(name, 'post')
        box(name, m, (-3.3, -9.8, -3.3), (3.3, -2, 3.3))
    for k in range(3):
        box('post', 'dark', (-3.9 + k * 2.7, .2, -6.7), (-1.5 + k * 2.7, 2.2, -5.8))
        r.part(f'turn_{k}', 'post')
        box(f'turn_{k}', 'glow', (-3.4 + k * 2.7, .6, -7), (-2 + k * 2.7, 1.8, -6.2))
    r.part('wheel', 'post', (0, 11, -6.4))
    box('wheel', 'bronze', (-1.5, -1.5, -1.2), (1.5, 1.5, 2.2))
    ring = [(4.8 * math.cos(math.radians(45 * k + 22.5)), 4.8 * math.sin(math.radians(45 * k + 22.5)), 0) for k in range(9)]
    for a, b in zip(ring, ring[1:]):
        bar('wheel', 'hose', a, b, 1.2)
    for k in range(4):
        a = math.radians(90 * k)
        bar('wheel', 'steel', (math.cos(a), math.sin(a), 0), (4.4 * math.cos(a), 4.4 * math.sin(a), 0), .9)
    for i, c in enumerate(c for p in r.parts for c in p['cubes']):
        c['inset'] = round((i + 1) * .00018, 6)
    return r
