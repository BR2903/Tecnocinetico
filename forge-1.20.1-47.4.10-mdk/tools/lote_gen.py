"""Humanoides de Lote (zombis, tiradores y ahogados fabricados por el Capataz): pieles, relieve, capa Java y vista previa.

Salida:
  textures/entity/remodel/corrupted/{wanderer,worker,crystal,raider,soldier,drowned,breaker,guard}.png (+ _glow.png)
      atlas 128x128: piel de jugador 64x64 arriba a la izquierda + materiales del relieve (propios de cada variante)
  src/main/java/.../entity/client/LoteLayers.java   (malla del modelo y qué piezas lleva cada variante)
  build/lote/lote.png                                (vista previa, frente y espalda)

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/lote_gen.py
Estilo (lore 2026-12-18, opción A): cuerpos de serie, piel gris ceniza con costuras grapadas, ojos de LED rojo,
collar de control con LED, crotal amarillo de ganado en la oreja, código de lote. Nada de cian (cinetrita).
Sustituye a corrupted_skin_gen.py + capataz_palette.py + la parte humanoide de remodel_mobs.py.
"""
import copy
import random
import sys
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFont, ImageOps

sys.path.insert(0, str(Path(__file__).resolve().parent))
from guardian_rig import ROOT, UV, Rig, java_parts, preview  # noqa: E402
from mob_remodel_rigs import panel  # noqa: E402
from survivor_skin_gen import (Skin, ramp_of, HEAD, HAT, BODY, JACKET, R_ARM, R_SLEEVE, L_ARM, L_SLEEVE,  # noqa: E402
                               R_LEG, R_PANTS, L_LEG, L_PANTS)

TEX = ROOT / "src/main/resources/assets/tecnocinetico/textures/entity/remodel/corrupted"
JAVA = ROOT / "src/main/java/com/bryanamaya/tecnocinetico/entity/client/LoteLayers.java"
OUT = ROOT / "build/lote"

# ------------------------------------------------------------------ paleta
ASH = [(78, 80, 82), (104, 106, 106), (128, 129, 127), (150, 150, 146)]      # piel de serie: sombra .. brillo
ASH_WET = [(70, 84, 88), (94, 110, 112), (118, 134, 134), (142, 156, 154)]   # ahogado: pálida y húmeda
SEAM = (54, 50, 52)
STAPLE = (178, 180, 176)
LED = [(120, 14, 12), (200, 30, 24), (240, 60, 46), (255, 170, 150)]        # rojo del Capataz
TAG = [(150, 118, 20), (206, 168, 34), (236, 200, 48), (252, 232, 120)]     # crotal amarillo
INK = (36, 34, 34)
BOOT = [(28, 27, 28), (42, 40, 40), (60, 58, 56)]
STEEL = [(40, 43, 48), (58, 62, 68), (80, 85, 92), (112, 118, 124)]

# materiales del relieve: (u, v) y región (ancho, alto) en el atlas
REGIONS = {"l_skin_head": ((0, 0), None), "l_skin_body": ((16, 16), None), "l_skin_arm": ((40, 16), None),
           "l_skin_leg": ((0, 16), None),
           "l_steel": ((64, 0), (64, 32)), "l_main": ((64, 32), (64, 32)),
           "l_dark": ((0, 64), (64, 32)), "l_tag": ((64, 64), (32, 32)), "l_led": ((96, 64), (32, 32)),
           "l_cloth": ((0, 96), (64, 32)), "l_accent": ((64, 96), (64, 32))}
UV.update({k: v[0] for k, v in REGIONS.items()})
BASE = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"}


def shade(ramp, face, x, y, w, h, rnd=None, grain=0.0):
    """Sombreado más trabajado que 'banded': luz arriba, sombra abajo, caras laterales y espalda más oscuras,
    borde inferior marcado y un grano leve (fijo por píxel)."""
    i = 2 if y == 0 else 1
    if y >= h - 1:
        i = 0
    if face in ("left", "right") and i == 2:
        i = 1
    if face == "bottom":
        i = 0
    if face == "top":
        i = 2
    c = ramp[i]
    if rnd is not None and grain and rnd.random() < grain:
        k = 0.9 if rnd.random() < 0.6 else 1.08
        c = tuple(max(0, min(255, int(v * k))) for v in c)
    return c


class LSkin(Skin):
    """Piel 64x64 con capa de brillo (los LED)."""

    def __init__(self, seed):
        super().__init__()
        self.glow = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.r = random.Random(seed)

    def put(self, part, fn):
        for name, (x0, y0, fw, fh) in self.faces(*part).items():
            for y in range(fh):
                for x in range(fw):
                    c = fn(name, x, y, fw, fh)
                    if c is None:
                        continue
                    if isinstance(c[0], tuple):                   # (color, True) = brilla
                        self.px(x0 + x, y0 + y, c[0])
                        self.glow.putpixel((x0 + x, y0 + y), (*c[0][:3], 255))
                    else:
                        self.px(x0 + x, y0 + y, c)

    def at(self, part, face, x, y, c, lit=False):
        x0, y0, w, h = self.faces(*part)[face]
        if 0 <= x < w and 0 <= y < h:
            self.px(x0 + x, y0 + y, c)
            if lit:
                self.glow.putpixel((x0 + x, y0 + y), (*c[:3], 255))


# ------------------------------------------------------------------ partes comunes de la piel

def lote_head(s, skin=ASH, mask_mouth=False, tag_side="left"):
    """Cabeza rapada de serie: costura grapada en la frente, ojos LED, boca cosida, código en la nuca."""
    def fn(face, x, y, w, h):
        if face == "top":
            if x == 3 and 1 <= y <= 6:
                return STAPLE if y % 3 == 1 else SEAM                  # sutura del cráneo
            return shade(skin, face, x, y, w, h, s.r, 0.25)
        if face == "bottom":
            return skin[0]
        if face == "back":
            if y == 7 and 2 <= x <= 5:
                return INK if x in (2, 3, 5) else skin[1]              # código de barras en la nuca
            return shade(skin, face, x, y, w, h, s.r, 0.2)
        if face in ("left", "right"):
            if face == tag_side and y in (3, 4) and x in (3, 4):
                return TAG[1] if y == 3 else TAG[0]                    # crotal (además tiene relieve)
            if 3 <= y <= 5 and x == (5 if face == "left" else 2):
                return skin[0]                                         # oreja
            return shade(skin, face, x, y, w, h, s.r, 0.2)
        # frente
        if (x, y) in ((4, 0), (5, 1), (6, 1)):
            return SEAM                                                # cicatriz de la frente
        if (x, y) == (5, 0) or (x, y) == (7, 2):
            return STAPLE
        if y == 0:
            return skin[2]
        if y == 3 and x in (1, 2, 5, 6):
            return skin[0]                                             # cuencas
        if y == 4:
            if x in (1, 6):
                return (40, 20, 20)
            if x in (2, 5):
                return (LED[3], True)                                  # núcleo del LED
            return skin[1] if x in (3, 4) else skin[2]
        if y == 5 and x in (2, 5):
            return (LED[1], True)                                      # reflejo bajo el ojo
        if y == 5 and x in (3, 4):
            return skin[1]
        if not mask_mouth:
            if y == 6 and 2 <= x <= 5:
                return (52, 38, 40)                                    # boca cosida
            if y in (5, 7) and x in (3, 5) and y == 7:
                return STAPLE
            if y == 7 and x in (2, 4):
                return SEAM
        if x == 0 or x == 7:
            return skin[1]
        return skin[2] if y < 6 else skin[1]
    s.put(HEAD, fn)


def bare_arm(s, skin, part, cuff_row=None):
    """Brazo de piel ceniza: anillo grapado en el hombro y código de lote en la muñeca."""
    def fn(face, x, y, w, h):
        if face == "top":
            return skin[2]
        if face == "bottom":
            return skin[0]
        if y == 2 and face in ("front", "right", "left"):
            return STAPLE if x == 1 else SEAM if x in (0, 2) else skin[1]
        if face == "front" and y == 9:
            return INK if x % 2 == 0 else skin[2]                      # código en la muñeca
        if y >= 10:
            return skin[1] if y == 10 else skin[0]                     # manos más oscuras
        return shade(skin, face, x, y, 12, h, s.r, 0.15)
    s.put(part, fn)


def sleeved_arm(s, part, cloth, skin, sleeve_rows, rnd, cuff=None, glove=None):
    def fn(face, x, y, w, h):
        if face == "top":
            return cloth[2]
        if face == "bottom":
            return (glove or skin)[0]
        if y < sleeve_rows:
            if y == sleeve_rows - 1:
                return cuff or cloth[0]
            if face in ("left", "right") and y == 0:
                return cloth[1]
            return shade(cloth, face, x, y, w, sleeve_rows, rnd, 0.12)
        if glove and y >= 9:
            return glove[1] if y < h - 1 else glove[0]
        if face == "front" and y == sleeve_rows and not glove:
            return INK if x % 2 == 0 else skin[2]
        return shade(skin, face, x, y - sleeve_rows, w, h - sleeve_rows, rnd, 0.12)
    s.put(part, fn)


def legs(s, pants, rnd, boot_rows=3, knee=None, stripe=None):
    def fn(face, x, y, w, h):
        if y >= h - boot_rows:
            if face == "front" and y == h - boot_rows:
                return BOOT[2]                                         # puntera
            if face in ("front", "left", "right") and y == h - boot_rows + 1 and x % 2:
                return BOOT[0]                                         # cordones
            return BOOT[1] if face != "bottom" else BOOT[0]
        if knee and face == "front" and 5 <= y <= 6:
            return knee[1] if y == 5 else knee[0]
        if stripe and face in ("left", "right") and x in (1, 2):
            return stripe                                              # franja lateral
        if face == "front" and x == 0 and y > 1:
            return pants[0]                                            # pliegue interior
        return shade(pants, face, x, y, w, h - boot_rows, rnd, 0.12)
    s.put(R_LEG, fn)
    s.put(L_LEG, fn)


def number(s, part, face, x, y, color=INK):
    """Número de lote 'L7' en 3x3 por letra, legible en 7 píxeles."""
    glyph = ["#..##", "#...#", "##..#"]
    for dy, row in enumerate(glyph):
        for dx, ch in enumerate(row):
            if ch == "#":
                s.at(part, face, x + dx, y + dy, color)


# ------------------------------------------------------------------ variantes

def wanderer():
    """Unidad estándar: mono de serie gris acero con cremallera, número de lote en el pecho y la espalda."""
    s = LSkin(11)
    lote_head(s)
    suit = ramp_of((74, 82, 92))

    def body(face, x, y, w, h):
        if face == "top":
            return suit[2]
        if face == "bottom":
            return suit[0]
        if y == 8:
            return (40, 40, 42) if not (face == "front" and x in (3, 4)) else STEEL[3]   # cinturón
        if face == "front" and x == 4 and y < 8:
            return STEEL[2] if y % 2 else suit[0]                      # cremallera
        if face == "front" and x == 3 and y < 2:
            return ASH[1]                                              # escote
        if face in ("left", "right") and y > 1:
            return suit[0] if x == 1 else shade(suit, face, x, y, w, h, s.r, 0.1)
        return shade(suit, face, x, y, w, h, s.r, 0.1)
    s.put(BODY, body)
    number(s, BODY, "front", 0, 3, (220, 220, 214))
    number(s, BODY, "back", 1, 3, (200, 200, 196))
    sleeved_arm(s, R_ARM, suit, ASH, 7, s.r)
    sleeved_arm(s, L_ARM, suit, ASH, 7, s.r)
    # manga derecha remangada: capa exterior con el pliegue
    s.put(R_SLEEVE, lambda f, x, y, w, h: suit[2] if f not in ("top", "bottom") and y == 6 else None)
    legs(s, suit, s.r, knee=[(56, 62, 70), (66, 72, 80)])
    return s


def worker():
    """Obrero: mono naranja de alta visibilidad con bandas reflectantes, guantes; casco y batería en relieve."""
    s = LSkin(23)
    lote_head(s)
    orange = ramp_of((206, 100, 34))
    refl = [(150, 150, 140), (196, 198, 190), (228, 230, 224)]

    def body(face, x, y, w, h):
        if face == "top":
            return orange[2]
        if face == "bottom":
            return orange[0]
        if y in (5, 6):
            return refl[2] if y == 5 else refl[1]                     # banda reflectante
        if face in ("front", "back") and x in (1, 6) and y < 5:
            return refl[1]                                            # tirantes reflectantes
        if y == 9:
            return (52, 44, 36)
        if face == "front" and y == 2 and x in (2, 3):
            return orange[0]                                          # bolsillo
        return shade(orange, face, x, y, w, h, s.r, 0.12)
    s.put(BODY, body)
    sleeved_arm(s, R_ARM, orange, ASH, 9, s.r, cuff=refl[1], glove=[(40, 38, 36), (62, 58, 52)])
    sleeved_arm(s, L_ARM, orange, ASH, 9, s.r, cuff=refl[1], glove=[(40, 38, 36), (62, 58, 52)])
    legs(s, orange, s.r, boot_rows=4, stripe=None, knee=[(50, 48, 46), (70, 66, 60)])
    for part in (R_LEG, L_LEG):
        for f in ("front", "back", "left", "right"):
            for x in range(4):
                s.at(part, f, x, 6, refl[1])                          # banda reflectante en el pantalón
    return s


def crystal():
    """Prototipo: torso abierto con costillar de acero y núcleo de LED, media cara de placa (en relieve),
    brazo izquierdo mecánico. (Era el 'cristalizado'; el nombre interno se conserva.)"""
    s = LSkin(37)
    lote_head(s, tag_side="left")

    def body(face, x, y, w, h):
        if face == "top":
            return ASH[2]
        if face == "bottom":
            return (34, 32, 32)
        if y >= 10:
            return (38, 36, 36) if face != "front" or x not in (3, 4) else (52, 50, 48)
        if face == "front":
            if 2 <= x <= 5 and 2 <= y <= 8:
                if x in (3, 4) and y in (4, 5):
                    return (LED[2] if (x + y) % 2 else LED[3], True)   # núcleo (además tiene relieve)
                return STEEL[0] if y % 2 else STEEL[2]                 # costillar de acero
            if x in (1, 6) and 2 <= y <= 8:
                return SEAM if y % 2 else STAPLE                       # bordes grapados del corte
        if face == "back" and x in (3, 4):
            return STEEL[1] if y % 2 else STEEL[2]                     # columna metálica
        return shade(ASH, face, x, y, w, h, s.r, 0.18)
    s.put(BODY, body)
    bare_arm(s, ASH, R_ARM)

    def mech(face, x, y, w, h):                                        # brazo izquierdo mecánico
        if y < 3:
            return shade(ASH, face, x, y, w, 3, s.r, 0.15) if y < 2 else (STAPLE if x == 1 else SEAM)
        if face == "top":
            return STEEL[2]
        if y in (6, 10):
            return STEEL[0]
        if face == "front" and x == 2 and 4 <= y <= 9:
            return (LED[1], True) if y == 7 else STEEL[3]
        return STEEL[2] if x == 0 else STEEL[1]
    s.put(L_ARM, mech)
    legs(s, ramp_of((40, 40, 42)), s.r, boot_rows=2)
    return s


def raider():
    """Tirador saqueador: gabardina de cuero ennegrecido, máscara de gas y bandolera (en relieve)."""
    s = LSkin(41)
    lote_head(s, mask_mouth=True)
    coat = ramp_of((66, 50, 40))
    shirt = ramp_of((60, 62, 60))

    def body(face, x, y, w, h):
        if face == "top":
            return coat[2]
        if face == "bottom":
            return coat[0]
        if face == "front" and x in (3, 4):
            return shirt[1] if y < 9 else coat[0]                     # camisa entre las solapas
        if face == "front" and x in (2, 5) and y < 6:
            return coat[3] if y == 0 else coat[2]                     # solapas
        if y == 9:
            return (30, 28, 26)
        if face == "back" and x in (3, 4) and y > 6:
            return coat[0]                                            # abertura trasera
        return shade(coat, face, x, y, w, h, s.r, 0.16)
    s.put(BODY, body)
    sleeved_arm(s, R_ARM, coat, ASH, 10, s.r, cuff=coat[0], glove=[(30, 28, 28), (46, 42, 40)])
    sleeved_arm(s, L_ARM, coat, ASH, 10, s.r, cuff=coat[0], glove=[(30, 28, 28), (46, 42, 40)])
    legs(s, ramp_of((54, 54, 56)), s.r, boot_rows=4)
    return s


def soldier():
    """Tirador soldado: uniforme de campaña con camuflaje digital gris; casco, chaleco y hombreras en relieve."""
    s = LSkin(53)
    lote_head(s)
    camo = [(70, 74, 68), (80, 86, 78), (94, 98, 88), (60, 64, 60)]

    def pattern(face, x, y, w, h, ox=0):
        if face == "bottom":
            return camo[3]
        k = ((x + ox) // 3 * 5 + (y // 3) * 7 + ox) % 11
        c = camo[3] if k < 2 else camo[0] if k < 5 else camo[2] if k == 10 else camo[1]
        if y == 0 and face != "top":
            c = tuple(min(255, v + 10) for v in c)
        return c

    def body(face, x, y, w, h):
        if y == 10:
            return (40, 40, 38)
        return pattern(face, x, y, w, h)
    s.put(BODY, body)
    for part, ox in ((R_ARM, 1), (L_ARM, 3)):
        s.put(part, lambda f, x, y, w, h, ox=ox: ((44, 42, 40) if y >= 10 else pattern(f, x, y, w, h, ox)))
    s.put(R_LEG, lambda f, x, y, w, h: (BOOT[1] if f != "bottom" else BOOT[0]) if y >= 9 else
          (BOOT[2] if y == 8 and f == "front" else pattern(f, x, y, w, h, 5)))
    s.put(L_LEG, lambda f, x, y, w, h: (BOOT[1] if f != "bottom" else BOOT[0]) if y >= 9 else
          (BOOT[2] if y == 8 and f == "front" else pattern(f, x, y, w, h, 2)))
    return s


def drowned():
    """Ahogado: traje de neopreno roto, piel pálida húmeda, percebes y algas; respirador y botellas en relieve."""
    s = LSkin(67)
    lote_head(s, skin=ASH_WET, mask_mouth=True)
    neo = [(24, 30, 34), (34, 42, 46), (48, 58, 62), (64, 76, 80)]
    weed = [(30, 64, 40), (46, 92, 56), (66, 120, 70)]

    def body(face, x, y, w, h):
        if face == "top":
            return neo[2]
        if face == "bottom":
            return neo[0]
        if face == "front" and (x, y) in ((1, 6), (2, 7), (6, 3)):
            return (190, 186, 170)                                    # percebes
        if face == "front" and (x, y) in ((1, 7), (6, 4)):
            return (120, 116, 104)
        if face == "front" and 4 <= x <= 6 and 7 <= y <= 9:
            return shade(ASH_WET, face, x, y, w, h, s.r, 0.2)         # desgarro: se ve la piel
        if face in ("front", "back") and y == 3:
            return (140, 40, 30) if face == "front" else neo[2]       # franja (era naranja, ya desteñida)
        if face == "front" and x == 2 and y < 6:
            return weed[1] if y % 2 else weed[0]                      # alga enganchada
        return shade(neo, face, x, y, w, h, s.r, 0.14)
    s.put(BODY, body)
    sleeved_arm(s, R_ARM, neo, ASH_WET, 6, s.r)
    sleeved_arm(s, L_ARM, neo, ASH_WET, 9, s.r)
    legs(s, neo, s.r, boot_rows=2)
    for (part, face, x, y) in ((R_LEG, "front", 2, 4), (L_LEG, "left", 1, 7), (L_ARM, "front", 1, 4)):
        s.at(part, face, x, y, (190, 186, 170))
    return s


def breaker():
    """A: mono de trabajo sucio, careta de soldar y puños hidráulicos."""
    s = LSkin(83)
    lote_head(s, mask_mouth=True)
    denim, leather = ramp_of((62, 72, 92)), ramp_of((104, 74, 48))

    def body(face, x, y, w, h):
        if face == "bottom":
            return denim[0]
        if face == "front" and 1 <= x <= 6 and y >= 2:
            if y == 2 or x in (1, 6):
                return leather[0]
            return leather[2] if (x * 5 + y * 3) % 11 == 0 else leather[1]   # delantal de cuero
        if face == "back" and x in (2, 5) and y < 8:
            return leather[1]
        if face == "back" and y == 8:
            return leather[0]
        return shade(denim, face, x, y, w, h, s.r, .12)
    s.put(BODY, body)
    number(s, BODY, "back", 1, 3, (206, 206, 200))
    for a in (R_ARM, L_ARM):
        sleeved_arm(s, a, denim, ASH, 5, s.r)
    legs(s, denim, s.r, boot_rows=4, knee=[(60, 44, 30), (84, 62, 42)])
    return s


def guard():
    """B: sudadera, casco y escudo hechos con una señal y chatarra; machete en la mano."""
    s = LSkin(97)
    lote_head(s)
    wool, pants = ramp_of((112, 52, 44)), ramp_of((64, 60, 54))

    def body(face, x, y, w, h):
        if face == "bottom":
            return wool[0]
        if y >= 10:
            return (44, 38, 34)
        if face == "front" and 2 <= x <= 5 and 7 <= y <= 9:
            return wool[0] if y == 7 else wool[1]
        return shade(wool, face, x, y, w, h, s.r, .16)
    s.put(BODY, body)
    sleeved_arm(s, R_ARM, wool, ASH, 8, s.r)
    sleeved_arm(s, L_ARM, wool, ASH, 9, s.r, glove=[(36, 34, 34), (52, 50, 48)])
    legs(s, pants, s.r, boot_rows=3)
    return s


SKINS = {"wanderer": wanderer, "worker": worker, "crystal": crystal, "raider": raider, "soldier": soldier,
         "drowned": drowned, "breaker": breaker, "guard": guard}

# material principal y de acento de cada variante (para el relieve)
MATS = {
    "wanderer": {"main": (74, 82, 92), "accent": (60, 62, 64), "kind": "canvas"},
    "worker": {"main": (206, 168, 34), "accent": (88, 66, 44), "kind": "hardhat"},
    "crystal": {"main": (80, 85, 92), "accent": (48, 50, 54), "kind": "plate"},
    "raider": {"main": (66, 50, 40), "accent": (92, 70, 46), "kind": "leather"},
    "soldier": {"main": (82, 88, 80), "accent": (66, 70, 64), "kind": "canvas"},
    "drowned": {"main": (34, 42, 46), "accent": (46, 92, 56), "kind": "weed"},
    "breaker": {"main": (92, 96, 100), "accent": (104, 74, 48), "kind": "leather"},
    "guard": {"main": (96, 88, 74), "accent": (84, 60, 40), "kind": "leather"},
}


# ------------------------------------------------------------------ materiales del atlas

def materials(im, glow, name):
    rnd = random.Random(name)
    px, gx = im.load(), glow.load()
    mat = MATS[name]

    def fill(x0, y0, w, h, fn):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                c = fn(x - x0, y - y0)
                px[x, y] = (*c[:3], 255)

    def steel(x, y):                                                   # acero pavonado con paneles y remaches
        n = rnd.random()
        if y % 8 == 0:
            return STEEL[0]
        if y % 8 == 1:
            return STEEL[3]
        if x % 6 == 2 and y % 8 == 4:
            return (150, 154, 156)                                    # remache
        if n > 0.97:
            return (128, 132, 134)                                    # rayón
        return STEEL[2] if n < 0.35 else STEEL[1]
    fill(64, 0, 64, 32, steel)

    def main(x, y):                                                    # material principal de la variante
        r = ramp_of(mat["main"])
        n = rnd.random()
        kind = mat["kind"]
        if kind == "hardhat":
            return r[3] if y % 8 == 1 else r[0] if y % 8 == 7 else r[2] if n < 0.3 else r[1]
        if kind == "plate":
            return steel(x, y)
        if kind == "leather":
            if y % 7 == 0 and x % 2 == 0:
                return r[0]                                           # costura
            return r[2] if n < 0.2 else r[0] if n > 0.9 else r[1]
        if kind == "weed":
            return r[2] if (x + y) % 5 == 0 else r[0] if n > 0.85 else r[1]
        if (x + y) % 4 == 0:
            return r[0]                                               # tejido de lona
        return r[2] if n < 0.18 else r[1]
    fill(64, 32, 64, 32, main)

    def dark(x, y):                                                    # caucho / polímero negro con estrías
        return (30, 30, 32) if y % 3 == 0 else (44, 44, 46) if rnd.random() < 0.8 else (54, 54, 56)
    fill(0, 64, 64, 32, dark)

    def tag(x, y):                                                     # plástico amarillo con número impreso
        if y % 8 == 0:
            return TAG[0]
        if y % 8 == 1:
            return TAG[3]
        if y % 8 in (3, 4, 5) and x % 4 in (1, 2) and rnd.random() < 0.6:
            return INK
        return TAG[2] if rnd.random() < 0.3 else TAG[1]
    fill(64, 64, 32, 32, tag)

    def led(x, y):
        return LED[3] if (x + y) % 4 == 0 else LED[2] if (x * y) % 3 else LED[1]
    fill(96, 64, 32, 32, led)
    for y in range(64, 96):
        for x in range(96, 128):
            gx[x, y] = px[x, y]

    def cloth(x, y):                                                   # tela del uniforme
        r = ramp_of(mat["main"] if mat["kind"] not in ("hardhat", "plate") else (60, 62, 64))
        if y % 6 == 5:
            return r[0]
        return r[2] if (x * 3 + y) % 7 == 0 else r[1]
    fill(0, 96, 64, 32, cloth)

    def accent(x, y):
        r = ramp_of(mat["accent"])
        n = rnd.random()
        if mat["kind"] == "weed":
            return r[2] if x % 3 == 0 else r[0] if n > 0.8 else r[1]   # algas en hebras
        if y % 5 == 0:
            return r[0]
        return r[2] if n < 0.2 else r[1]
    fill(64, 96, 64, 32, accent)


# ------------------------------------------------------------------ relieve (rig)

def rig():
    r = Rig()
    for name, at in [("head", (0, 0, 0)), ("body", (0, 0, 0)), ("right_arm", (-5, 2, 0)), ("left_arm", (5, 2, 0)),
                     ("right_leg", (-1.9, 12, 0)), ("left_leg", (1.9, 12, 0))]:
        r.part(name, "root", at)
        if name == "head":
            r.cube(name, "l_skin_head", (-4, -8, -4), (8, 8, 8))
        elif name == "body":
            r.cube(name, "l_skin_body", (-4, 0, -2), (8, 12, 4))
        elif "arm" in name:
            r.cube(name, "l_skin_arm", (-1 if name == "left_arm" else -3, -2, -2), (4, 12, 4))
        else:
            r.cube(name, "l_skin_leg", (-2, 0, -2), (4, 12, 4))
    # --- comunes: collar de control con LED, crotal, puerto en la nuca
    collar = panel(r, "collar", "body", (0, 0.5, 0), (8.8, 1.6, 4.8), material="l_steel")
    r.cube(collar, "l_led", (-0.8, -0.5, -2.8), (1.6, 1, 0.6))
    r.cube(collar, "l_dark", (-1.5, -0.6, 2.2), (3, 1.2, 0.8))             # cierre
    tag = panel(r, "ear_tag", "head", (4.3, -3.2, 0.6), (0.6, 2.2, 1.8), material="l_tag")
    r.cube(tag, "l_steel", (-0.1, -1.6, -0.3), (0.8, 0.6, 0.6))           # perno
    port = panel(r, "spine_port", "body", (0, 3.2, 2.4), (2.6, 3, 0.8), material="l_steel")
    r.cube(port, "l_led", (-0.5, -0.5, 0.3), (1, 1, 0.4))
    # --- errante: hombrera con número, mochila de suero y manguera al puerto
    panel(r, "w_plate", "left_arm", (3.25, 0.5, 0), (0.6, 3, 3.4), material="l_steel")
    pack = panel(r, "w_pack", "body", (0.8, 7.6, 2.9), (4, 4.4, 1.8), material="l_main")
    r.cube(pack, "l_dark", (-2, -2.4, -0.4), (4, 0.8, 2.2))
    panel(r, "w_hose", "body", (-1.4, 5.8, 2.6), (0.8, 4.6, 0.8), (0, 0, 0.5), "l_dark")
    # --- obrero: casco de obra con lámpara LED, batería a la espalda, cinturón de herramientas
    helmet = panel(r, "k_helmet", "head", (0, -8.2, 0), (8.8, 1.8, 8.8), material="l_main")
    r.cube(helmet, "l_main", (-4.8, 0.6, -5.4), (9.6, 0.6, 10.4))
    r.cube(helmet, "l_main", (-1, -1.4, -4.4), (2, 0.8, 8.8))             # cresta
    r.cube(helmet, "l_steel", (-1.2, -0.2, -5), (2.4, 1.6, 0.8))
    r.cube(helmet, "l_led", (-0.7, 0.2, -5.4), (1.4, 0.8, 0.4))
    batt = panel(r, "k_battery", "body", (0, 5.2, 3.6), (6.4, 7.6, 3), material="l_steel")
    r.cube(batt, "l_led", (-2.6, -2.8, 1.5), (1, 5.6, 0.4))
    r.cube(batt, "l_dark", (-2.2, -4.6, -1), (4.4, 1, 2))
    r.cube(batt, "l_tag", (0.2, 1.6, 1.5), (2.2, 1.4, 0.3))               # etiqueta de peligro
    belt = panel(r, "k_belt", "body", (0, 9.8, 0), (8.8, 1.4, 4.8), material="l_accent")
    r.cube(belt, "l_accent", (-4.6, 0.4, -3), (2, 2.4, 1.6))               # bolsa de herramientas
    r.cube(belt, "l_steel", (2.4, 0.2, -2.8), (1, 3, 1))                   # llave
    for i, leg in enumerate(("right_leg", "left_leg")):
        panel(r, f"k_knee{i}", leg, (0, 5.5, -2.3), (3.6, 2.6, 0.8), material="l_dark")
    # --- prototipo: media cara de acero con ojo LED, costillar, núcleo, brazo mecánico con pistones
    plate = panel(r, "p_faceplate", "head", (-2.2, -4.6, -4.3), (3.8, 5.4, 0.6), material="l_steel")
    r.cube(plate, "l_led", (-1.4, 0.6, -0.5), (1.6, 1, 0.4))
    r.cube(plate, "l_steel", (-2.1, -2.7, 0), (0.8, 5.4, 8.2))             # placa que da la vuelta al lado
    ribs = panel(r, "p_ribs", "body", (0, 5, -2.25), (4.4, 7, 0.5), material="l_steel")
    for k in range(3):
        r.cube(ribs, "l_steel", (-3, -2.6 + k * 2.2, -0.4), (6, 0.8, 0.6))
    r.cube(ribs, "l_led", (-1, -0.6, -0.6), (2, 2, 0.6))
    arm = panel(r, "p_arm", "left_arm", (1, 6.5, 0), (4.6, 6, 4.6), material="l_steel")
    for z in (-1.4, 1.4):
        r.cube(arm, "l_dark", (2.4, -4.4, z - 0.4), (0.8, 6, 0.8))         # pistones
    r.cube(arm, "l_steel", (-2.5, 2.6, -2.5), (5, 1, 5))
    panel(r, "p_shoulder", "left_arm", (1.2, -1.6, 0), (5, 2.2, 5), (0, 0, -0.15), "l_steel")
    # --- saqueador: máscara de gas con dos filtros, capucha, bandolera, faldones de la gabardina
    mask = panel(r, "r_mask", "head", (0, -1.7, -4.4), (5.6, 3, 1.2), material="l_dark")
    for side in (-1, 1):
        r.cube(mask, "l_steel", (side * 2.6 - 1.1, -0.2, -1.6), (2.2, 2.2, 1.6))
        r.cube(mask, "l_dark", (side * 2.6 - 0.7, 0.2, -2.0), (1.4, 1.4, 0.4))
    r.cube(mask, "l_dark", (-4.6, -0.6, 0), (9.2, 0.8, 8.6))                # correa
    panel(r, "r_hood", "head", (0, -8.5, 0.5), (9, 1, 8.4), material="l_main")
    panel(r, "r_hood_back", "head", (0, -4.4, 4.5), (9, 8, 1), material="l_main")
    panel(r, "r_hood_l", "head", (4.5, -5.6, 0.8), (1, 5, 7.6), material="l_main")
    panel(r, "r_hood_r", "head", (-4.5, -5.6, 0.8), (1, 5, 7.6), material="l_main")
    band = panel(r, "r_bandolier", "body", (0, 5.6, -2.3), (1.4, 13.4, 0.6), (0, 0, 0.62), "l_accent")
    for k in range(5):
        r.cube(band, "l_tag", (-0.5, -5 + k * 2.2, -0.6), (1, 1.2, 0.4))    # cartuchos de latón
    panel(r, "r_coat_r", "right_leg", (0, 3.2, 0), (4.6, 6.4, 4.6), material="l_main")
    panel(r, "r_coat_l", "left_leg", (0, 3.2, 0), (4.6, 6.4, 4.6), material="l_main")
    panel(r, "r_pad", "right_arm", (-1.2, -2.4, 0), (5, 2, 5.4), (0, 0, 0.15), "l_steel")
    # --- soldado: casco con visor LED, chaleco portaplacas con bolsillos, hombreras y rodilleras
    helm = panel(r, "s_helmet", "head", (0, -7.6, 0), (9, 2.4, 9), material="l_main")
    r.cube(helm, "l_main", (-4.7, 0.6, -2.6), (9.4, 3, 7.6))
    visor = panel(r, "s_visor", "head", (0, -4.2, -4.5), (8.2, 1.8, 0.8), material="l_dark")
    r.cube(visor, "l_led", (-3, -0.3, -0.6), (6, 0.6, 0.4))
    vest = panel(r, "s_vest", "body", (0, 4.8, 0), (8.8, 7, 4.8), material="l_main")
    for x in (-2.8, 0, 2.8):
        r.cube(vest, "l_accent", (x - 1.1, 0.4, -3.4), (2.2, 2.8, 1))
    r.cube(vest, "l_tag", (-1.6, -2.8, -2.7), (3.2, 1.2, 0.3))              # placa con el código de lote
    for i, (arm_, side) in enumerate((("right_arm", -1), ("left_arm", 1))):
        panel(r, f"s_pad{i}", arm_, (side * 1.2, -2.2, 0), (5, 2.2, 5.4), (0, 0, -side * 0.15), "l_steel")
    for i, leg in enumerate(("right_leg", "left_leg")):
        panel(r, f"s_knee{i}", leg, (0, 5.5, -2.3), (3.6, 2.6, 0.8), material="l_dark")
    # --- ahogado: respirador, dos botellas, tubo, algas colgando
    reb = panel(r, "d_mask", "head", (0, -2.6, -4.5), (4.6, 3, 1.2), material="l_dark")
    r.cube(reb, "l_steel", (-1, 0, -1.2), (2, 1.6, 0.8))
    for i, x in enumerate((-1.7, 1.7)):
        tank = panel(r, f"d_tank{i}", "body", (x, 5.2, 3.6), (2.8, 8.4, 2.8), material="l_steel")
        r.cube(tank, "l_dark", (-0.9, -5.4, -0.9), (1.8, 1.2, 1.8))
    r.cube("d_tank1", "l_tag", (-1.5, -1, -1.5), (3, 1.2, 3))              # franja amarilla
    panel(r, "d_hose", "head", (-3.6, -1.4, -1.2), (0.8, 0.8, 6), (0.35, 0, 0), "l_dark")
    for i, (parent, at, h) in enumerate((("head", (-2.5, -0.2, -4.2), 3), ("head", (3.2, -0.6, 4.2), 4),
                                         ("right_arm", (-3.2, 2.5, 0.8), 5), ("left_arm", (3.2, 4, -1), 4),
                                         ("body", (-3.2, 9.5, -2.3), 4))):
        panel(r, f"d_weed{i}", parent, at, (0.8, h, 0.4), material="l_accent")
    # --- luchador de puños: careta de soldar, compresor a la espalda, hombreras y puños hidráulicos
    mask = panel(r, "b_mask", "head", (0, -3.6, -4.6), (8.6, 7.6, 1.2), material="l_main")
    r.cube(mask, "l_dark", (-3.2, -2, -1), (6.4, 2.2, .6))
    r.cube(mask, "l_led", (-2.4, -1.2, -1.2), (4.8, .6, .4))              # rendija LED
    r.cube(mask, "l_main", (-2.6, 2.8, -.9), (5.2, 1.8, 1.4))
    r.cube(mask, "l_accent", (-4.7, -2.4, .4), (9.4, 1.2, 8.4))           # correa
    comp = panel(r, "b_pack", "body", (0, 5, 3.7), (6.6, 7, 3.2), material="l_steel")
    r.cube(comp, "l_tag", (-3, -1, 1.6), (6, 1, .3))
    r.cube(comp, "l_led", (-.7, 1, 1.6), (1.4, 1.4, .4))
    for s in (-1, 1):
        r.cube(comp, "l_dark", (s * 2.2 - .8, -5, -.8), (1.6, 2, 1.6))
    for i, (n, s) in enumerate((("right_arm", -1), ("left_arm", 1))):
        pad = panel(r, f"b_pad{i}", n, (s * 1.3, -2, 0), (5, 2.4, 5.4), (0, 0, s * .15), "l_steel")
        r.cube(pad, "l_tag", (-2.6, .4, -2.8), (5.2, .7, 5.6))
        fist = panel(r, f"b_fist{i}", n, (s, 8.6, 0), (5.6, 5, 5.8), material="l_steel")
        r.cube(fist, "l_dark", (-3, -2.9, -3), (6, 1, 6))
        r.cube(fist, "l_tag", (-2.9, .2, -3), (5.8, .8, 6))
        for z in (-2.3, -.6, 1.1):
            r.cube(fist, "l_dark", (-2.3, 2.4, z), (4.6, 1.4, 1.2))       # nudillos
        for z in (-1.5, 1.5):
            r.cube(fist, "l_dark", (s * 2.4 - .5, -7.6, z - .5), (1, 5.4, 1))   # pistones
        r.cube(fist, "l_led", (s * 2.9 - .25, -1.2, -.6), (.5, 1.2, 1.2))
    # --- luchador de escudo: casco con rejilla, peto, escudo de chapa (desaparece al romperse) y hombrera
    grid = panel(r, "g_helm", "head", (0, -7.8, 0), (9, 2.2, 9), material="l_steel")
    r.cube(grid, "l_steel", (-4.7, .8, -.6), (9.4, 3.6, 5.4))
    for x in (-2.6, 0, 2.6):
        r.cube(grid, "l_dark", (x - .4, 1, -5), (.8, 6.2, .6))
    r.cube(grid, "l_dark", (-3.8, 6.4, -5.1), (7.6, .8, .7))
    panel(r, "g_vest", "body", (0, 4.5, 0), (9, 5, 5.2), material="l_accent")
    panel(r, "g_plate", "body", (0, 4.4, -2.8), (6, 4.6, .8), material="l_steel")
    shield = r.part("g_shield", "left_arm", (3.6, 5, -.6))
    r.cube(shield, "l_steel", (0, -8, -5), (1, 17, 10))
    r.cube(shield, "l_tag", (.9, -5, -4), (.5, 5, 8))                     # trozo de señal amarilla
    for z in (-5.3, 4.3):
        r.cube(shield, "l_dark", (-.3, -8.3, z), (1.7, 17.6, 1))
    r.cube(shield, "l_led", (1, 4, -.8), (.6, 1.6, 1.6))
    panel(r, "g_pad", "right_arm", (-1.2, -2.2, 0), (5, 2, 5.4), (0, 0, -.15), "l_steel")
    return r


COMMON = {"collar", "ear_tag", "spine_port"}
VISIBLE = {
    "wanderer": COMMON | {"w_plate", "w_pack", "w_hose"},
    "worker": COMMON | {"k_helmet", "k_battery", "k_belt", "k_knee0", "k_knee1"},
    "crystal": COMMON | {"p_faceplate", "p_ribs", "p_arm", "p_shoulder"},
    "raider": COMMON | {"r_mask", "r_hood", "r_hood_back", "r_hood_l", "r_hood_r", "r_bandolier", "r_coat_r", "r_coat_l", "r_pad"},
    "soldier": COMMON | {"s_helmet", "s_visor", "s_vest", "s_pad0", "s_pad1", "s_knee0", "s_knee1"},
    "drowned": (COMMON - {"spine_port"}) | {"d_mask", "d_tank0", "d_tank1", "d_hose", "d_weed0", "d_weed1",
                                            "d_weed2", "d_weed3", "d_weed4"},
    "breaker": (COMMON - {"spine_port"}) | {"b_mask", "b_pack", "b_pad0", "b_pad1", "b_fist0", "b_fist1"},
    "guard": COMMON | {"g_helm", "g_vest", "g_plate", "g_shield", "g_pad"},
}


def top_level(r):
    """Piezas opcionales: las que cuelgan directamente de una parte base."""
    return [p for p in r.parts if p["parent"] in BASE]


def validate(r):
    known = {"root"}
    for p in r.parts:
        if p["parent"] not in known or p["name"] in known:
            raise ValueError("Jerarquía inválida: " + p["name"])
        known.add(p["name"])
        for material, xyz, size in p["cubes"]:
            (u, v), region = REGIONS[material]
            w, h, d = size
            if region and (2 * (w + d) > region[0] + 0.01 or d + h > region[1] + 0.01):
                raise ValueError(f"{p['name']}: {size} no cabe en {material} {region}")
    names = {p["name"] for p in top_level(r)}
    for v in VISIBLE.values():
        if v - names:
            raise ValueError(f"Piezas desconocidas: {v - names}")


def selected(r, visible):
    r = copy.deepcopy(r)
    keep, out = set(BASE) | {"root"}, []
    for p in r.parts:
        if p["name"] in BASE or (p["parent"] in BASE and p["name"] in visible) or p["parent"] in keep - BASE - {"root"}:
            keep.add(p["name"])
            out.append(p)
    r.parts = out
    return r


def write_java(r):
    body = copy.deepcopy(r)
    body.parts = [p for p in body.parts if p["name"] not in BASE]
    bindings = "\n".join(f'        var {p} = root.getChild("{p}");' for p in sorted(BASE))
    opt = ",\n".join(f'            {{"{p["parent"]}", "{p["name"]}"}}' for p in top_level(r))
    vis = ",\n".join(f'            "{k}", java.util.Set.of({", ".join(chr(34) + n + chr(34) for n in sorted(v))})'
                     for k, v in VISIBLE.items())
    JAVA.write_text(f'''package com.bryanamaya.tecnocinetico.entity.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Generado por tools/lote_gen.py: relieve de los humanoides de Lote sobre el modelo de jugador. */
public final class LoteLayers {{

    private LoteLayers() {{}}

    /** Piezas opcionales: {{parte base, pieza}}. */
    public static final String[][] OPTIONAL = {{
{opt}
    }};

    /** Piezas visibles en cada variante (nombre de la piel). */
    public static final java.util.Map<String, java.util.Set<String>> VISIBLE = java.util.Map.of(
{vis});

    public static LayerDefinition lote() {{
        var mesh = net.minecraft.client.model.PlayerModel.createMesh(CubeDeformation.NONE, false);
        var root = mesh.getRoot();
{bindings}
{java_parts(body)}
        return LayerDefinition.create(mesh, 128, 128);
    }}
}}
''', encoding="utf-8")


# ------------------------------------------------------------------ vista previa

def flattened(name):
    """Solo vista previa: capa exterior sobre la base y caras volteadas como las dibuja render_zbuffer."""
    im = Image.open(TEX / f"{name}.png").convert("RGBA")
    s = Skin()
    for base, over in ((HEAD, HAT), (BODY, JACKET), (R_ARM, R_SLEEVE), (L_ARM, L_SLEEVE), (R_LEG, R_PANTS), (L_LEG, L_PANTS)):
        fb, fo = s.faces(*base), s.faces(*over)
        for face in fb:
            x0, y0, w, h = fo[face]
            im.alpha_composite(im.crop((x0, y0, x0 + w, y0 + h)), (fb[face][0], fb[face][1]))
    src = im.copy()
    for base in (HEAD, BODY, R_ARM, L_ARM, R_LEG, L_LEG):
        f = s.faces(*base)
        for face, (x0, y0, w, h) in f.items():
            sx, sy, sw, sh = f[{"top": "bottom", "bottom": "top"}.get(face, face)]
            im.paste(src.crop((sx, sy, sx + sw, sy + sh)).transpose(Image.Transpose.FLIP_TOP_BOTTOM), (x0, y0))
    out = OUT / "tex" / f"{name}.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    im.save(out)
    return out


LABELS = {"wanderer": "Zombi de Lote", "worker": "Zombi obrero", "crystal": "Prototipo", "raider": "Tirador saqueador",
          "soldier": "Tirador soldado", "drowned": "Ahogado de Lote", "breaker": "Luchador (puños)", "guard": "Luchador (escudo)"}


def sheet(names):
    import json
    import render_zbuffer
    from render_zbuffer import render
    original = render_zbuffer.tex_path
    flat = {f"tecnocinetico:entity/lote/{n}": flattened(n) for n in names}
    render_zbuffer.tex_path = lambda ref, t: flat.get(t.get(ref[1:], ref) if ref.startswith("#") else ref) or original(ref, t)
    try:
        font = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 19)
    except OSError:
        font = ImageFont.load_default()
    tiles = []
    for name in names:
        model = json.loads((ROOT / f"build/guardian_previews/lote/{name}.json").read_text(encoding="utf-8"))
        for yaw in (205, 25):
            pic = render(model, yaw, 18, 9)
            bounds = ImageChops.difference(pic, Image.new("RGB", pic.size, (63, 63, 63))).getbbox()
            if bounds:
                pic = ImageOps.expand(pic.crop(bounds), border=8, fill=(63, 63, 63))
            f = min(200 / pic.width, 300 / pic.height)
            pic = pic.resize((int(pic.width * f), int(pic.height * f)), Image.Resampling.LANCZOS)
            tile = Image.new("RGB", (220, 350), (34, 39, 45))
            tile.paste(pic, ((220 - pic.width) // 2, 40 + (300 - pic.height) // 2))
            ImageDraw.Draw(tile).text((10, 8), LABELS[name] + (" (espalda)" if yaw == 25 else ""), font=font, fill="#dbe4e5")
            tiles.append(tile)
    out = Image.new("RGB", (220 * 6, 350 * ((len(tiles) + 5) // 6)), (34, 39, 45))
    for i, t in enumerate(tiles):
        out.paste(t, ((i % 6) * 220, (i // 6) * 350))
    OUT.mkdir(parents=True, exist_ok=True)
    out.save(OUT / "lote.png")
    render_zbuffer.tex_path = original
    return OUT / "lote.png"


# ------------------------------------------------------------------ Creeper de Lote (rig en mob_remodel_rigs.creeper)

CREEPER = ROOT / "src/main/resources/assets/tecnocinetico/textures/entity/remodel/corrupted_creeper.png"
HIDE = [(66, 76, 62), (86, 98, 80), (106, 118, 96), (126, 138, 112)]   # cuero sintético gris oliva


def creeper_atlas():
    """Bomba andante del Capataz: piel sintética con costuras, placa de acero, costillas con franjas de peligro,
    botes de carga con LED y crotal. Cada pieza tiene su región (antes cabeza y cuerpo compartían una)."""
    rnd = random.Random("creeper")
    im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    glow = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    sk = Skin()

    def paint(box, fn, lit=False):
        for name, (x0, y0, fw, fh) in sk.faces(*box).items():
            for y in range(fh):
                for x in range(fw):
                    c = fn(name, x, y, fw, fh)
                    if c is None:
                        continue
                    on = isinstance(c[0], tuple)
                    c = c[0] if on else c
                    im.putpixel((x0 + x, y0 + y), (*c[:3], 255))
                    if on or lit:
                        glow.putpixel((x0 + x, y0 + y), (*c[:3], 255))

    def hide(face, x, y, w, h):
        c = shade(HIDE, face, x, y, w, h, rnd, 0.12)
        if (x * 7 + y * 3) % 13 == 0:
            c = HIDE[0]                                                # manchas
        return c

    def head(face, x, y, w, h):
        if face == "front":
            if y in (2, 3) and x in (1, 2, 5, 6):
                return (34, 20, 20)                                    # cuencas detrás de los LED
            if 4 <= y <= 6 and x in (3, 4):
                return (30, 28, 28)                                    # boca (rejilla en relieve)
            if x == 4 and y < 4:
                return STAPLE if y % 2 else SEAM                       # costura de la placa
        if face == "top":
            if y == 3:
                return STAPLE if x % 3 == 1 else SEAM
        if face == "back" and y == 7 and 2 <= x <= 5:
            return INK if x in (2, 3, 5) else HIDE[1]                  # código de barras
        if face == "left" and y in (3, 4) and x in (3, 4):
            return TAG[2] if y == 3 else TAG[0]                        # crotal
        return hide(face, x, y, w, h)
    paint((0, 88, 8, 8, 8), head)

    def body(face, x, y, w, h):
        if face == "front" and x in (2, 3) and 3 <= y <= 8:
            return (30, 28, 28)                                        # hueco de la ventana LED
        if face == "back" and x in (2, 3):
            return STAPLE if y % 3 == 0 else SEAM                      # costura de la espalda
        if face == "back" and y == 10 and 1 <= x <= 4:
            return INK if x % 2 else HIDE[2]
        return hide(face, x, y, w, h)
    paint((32, 88, 6, 12, 4), body)

    def leg(face, x, y, w, h):
        if y >= h - 2:
            return BOOT[1] if face != "bottom" else BOOT[0]
        return hide(face, x, y, w, h)
    paint((0, 104, 3, 6, 3), leg)

    def plate(face, x, y, w, h):                                       # media máscara de acero
        if face == "front" and (x, y) in ((1, 1), (2, 5)):
            return (150, 154, 156)                                     # remaches
        return shade(STEEL, face, x, y, w, h, rnd, 0.15)
    paint((52, 88, 4, 7, 2), plate)

    px = im.load()
    for y in range(0, 38):                                             # armor: acero con franjas de peligro
        for x in range(64):
            k = (x + y) % 8
            c = TAG[2] if k < 3 else (34, 32, 30) if k < 7 else TAG[0]
            if rnd.random() < 0.08:
                c = STEEL[1]                                           # pintura saltada
            px[x, y] = (*c, 255)
    for y in range(40, 64):                                            # dark: botes de carga
        for x in range(64, 128):
            c = (38, 40, 42) if (y - 40) % 6 else (26, 26, 28)
            if (x - 64) % 12 in (5, 6) and (y - 40) % 12 == 7:
                c = LED[2]
                glow.putpixel((x, y), (*c, 255))
            elif (y - 40) % 12 == 3 and rnd.random() < 0.6:
                c = TAG[1]                                             # etiqueta amarilla
            px[x, y] = (*c, 255)
    for y in range(64, 88):                                            # copper: válvulas de latón gastado
        for x in range(64):
            px[x, y] = ((150, 116, 60) if (x + y) % 3 else (112, 84, 44)) + (255,)
    for y in range(64, 88):                                            # glow: LED rojo
        for x in range(96, 128):
            c = LED[3] if (x + y) % 4 == 0 else LED[2]
            px[x, y] = (*c, 255)
            glow.putpixel((x, y), (*c, 255))
    im.save(CREEPER)
    glow.save(CREEPER.with_name("corrupted_creeper_glow.png"))


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    r = rig()
    validate(r)
    write_java(r)
    for name, fn in SKINS.items():
        s = fn()
        im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
        glow = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
        im.paste(s.img, (0, 0))
        glow.paste(s.glow, (0, 0))
        materials(im, glow, name)
        im.save(TEX / f"{name}.png")
        glow.save(TEX / f"{name}_glow.png")
        for suffix in ("charge", "rage", "alert"):                       # ya no se usan en los humanoides
            (TEX / f"{name}_{suffix}.png").unlink(missing_ok=True)
        sel = selected(r, VISIBLE[name])
        preview(sel, f"lote/{name}")
        preview(sel, f"remodel/corrupted/{name}")                       # para la galería de preview_mob_remodel
    creeper_atlas()
    print(sheet(list(SKINS)))


if __name__ == "__main__":
    main()
