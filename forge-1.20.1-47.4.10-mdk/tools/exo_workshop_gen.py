"""Taller de Exoesqueletos: bloque (modelo + textura), interfaz e iconos de los árboles (Combatiente, Tirador y Pionero).

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/exo_workshop_gen.py [preview_gui.png]
- Iconos 16x16 en textures/gui/exo_tree/<id>.png (los ids de ExoTree). Color de acento según la fila.
- Interfaz textures/gui/exo_workshop.png: 238x220; posiciones de ExoWorkshopMenu / ExoWorkshopScreen.
- Bloque de 2,5 de alto en dos mitades (exo_workshop y exo_workshop_top, una textura cada una): tarima, arco con viga
  de aviso del que cuelga un exoesqueleto a tamaño casi real, focos, consola ámbar y banco. El objeto, a media escala.
Sin cian (solo cinetrita).
"""
import json
import random
import sys
from pathlib import Path
from PIL import Image, ImageDraw
import exo_modules_gen as mods

A = Path("src/main/resources/assets/tecnocinetico")
LIGHT = (238, 226, 196, 255)
RED, BLUE, YEL, ORA, GREY = (226, 104, 66, 255), (122, 166, 222, 255), (240, 190, 70, 255), (255, 165, 60, 255), (176, 184, 194, 255)

NEW = {
    "strength": (RED, """
..............
....####......
...#####......
...####.......
...###........
...###...##...
...###.######.
...###########
...###########
...++#########
...++++######.
....++++++++..
.....++++++...
..............""", ),
    "streak": (RED, """
..............
.#....#....#..
.##...##...##.
.###..###..###
..###..###..##
...###..###..#
....###..###..
....###..###..
...###..###..+
..###..###..++
.###..###..+++
.##...##...++.
.#....#....+..
.............."""),
    "pierce": (RED, """
..............
.......+++....
.......+++....
.......+++....
.......+.+....
############..
#############.
#############.
############..
.......+.+....
.......+++....
.......+++....
.......+++....
.............."""),
    "armor": (BLUE, """
..............
.###......###.
.####....####.
.############.
.#####++#####.
.####++++####.
..###++++###..
..####++####..
..##########..
..##########..
..##########..
...########...
....######....
.............."""),
    "vitality": (BLUE, """
..............
..###....###..
.#####..#####.
.############.
.#####++#####.
.#####++#####.
.###++++++###.
..##++++++##..
...###++###...
....##++##....
.....####.....
......##......
..............
.............."""),
    "leech": (BLUE, """
..............
......##......
......##......
.....####.....
.....####.....
....######....
...########...
..####++####..
..####++####..
..##++++++##..
..##++++++##..
..####++####..
...###++###...
....######...."""),
    "legs": (YEL, """
..............
...####.......
...####.......
...####...+...
...####...++..
...####.+++++.
...####...++..
...#####..+...
...#######....
...#########..
...##########.
...##########.
...++++++++++.
.............."""),
    "pistons": (YEL, """
..............
.####....####.
.####....####.
.#++#....#++#.
.#++#....#++#.
.####....#++#.
..##.....####.
..##......##..
..##......##..
.####.....##..
.####.....##..
.####....####.
.........####.
.........####."""),
    "footing": (YEL, """
......##......
.....#..#.....
......##......
...########...
......##......
......##......
......##......
.#....##....#.
.##...##...##.
.###..##..###.
..##########..
....######....
.++++++++++++.
.++++++++++++."""),
    "battery": (GREY, """
..............
....##..##....
..##########..
..#........#..
..#.++++++.#..
..#.++++++.#..
..#........#..
..#.++++++.#..
..#.++++++.#..
..#........#..
..#.++++++.#..
..#........#..
..##########..
.............."""),
    "pockets": (GREY, """
..............
....######....
....#....#....
..##########..
.############.
.#++++++++++#.
.#++++++++++#.
.#####++#####.
.#####++#####.
.############.
.############.
.############.
..##########..
.............."""),
    "fury": (ORA, """
......#.......
......##......
.....###......
.....####..#..
..#.#####.##..
..#######.##..
.###########..
.####++######.
.###++++#####.
.###+++++####.
.###++++++###.
..##++++++##..
...##++++##...
.....####....."""),
    "unstoppable": (ORA, """
.++++++++++++.
.+..........+.
.+...####...+.
.+...####...+.
.+....##....+.
.+.########.+.
.+.########.+.
.+.#.####.#.+.
.+...####...+.
.+...#..#...+.
.+..##..##..+.
.+..##..##..+.
.++++++++++++.
.............."""),
    "meteor": (ORA, """
.+...+........
..+...+..+....
...+...+......
.+..+.#####...
..+..#######..
...+.########.
.....########.
.....########.
......######..
.......####...
..............
#..##....##..#
##############
.############."""),
    # Tirador
    "caliber": (RED, """
......##......
.....####.....
.....####.....
....######....
....######....
....######....
....######....
....++++++....
....++++++....
....++++++....
....++++++....
....######....
.....####.....
....######...."""),
    "headshot": (RED, """
....######....
..##########..
..##########..
.############.
.############.
.##...##...##.
.##.+.##.+.##.
.##...##...##.
.############.
..####..####..
..##########..
....#.##.#....
....#.##.#....
.............."""),
    "armor_piercing": (RED, """
..........##..
.........###..
........####..
.......####...
......####....
..++.####.++..
..+.####..++..
..+####...++..
..####....++..
.####+...+++..
.###.++.+++...
.##...++++....
.#.....++.....
.............."""),
    "quick_hands": (BLUE, """
..............
...#.#.#......
...#.#.#.#....
...#.#.#.#....
...#.#.#.#....
.#.#######....
.#########.+++
..########....
...#######.+++
...#######....
....#####..+++
....#####.....
....#####.....
.............."""),
    "saver": (BLUE, """
..............
.......++.....
..##..+..+....
.####.+.......
.####..++.....
.####....+....
.####.+..+....
.++++..++..##.
.++++.....####
.++++.....####
.####.....++++
..........++++
..........####
.............."""),
    "stability": (YEL, """
......##......
......##......
......##......
..............
.....++++.....
....+....+....
###.+.##.+.###
###.+.##.+.###
....+....+....
.....++++.....
..............
......##......
......##......
......##......"""),
    "harness": (YEL, """
..............
.##........##.
.###......###.
..###....###..
...###..###...
....######....
.....++++.....
.....++++.....
....######....
...###..###...
..###....###..
.############.
.++++++++++++.
.............."""),
    "trigger": (YEL, """
..............
.############.
.############.
.##........##.
.##..###...##.
.##...##...##.
.##...##...##.
.##..+##...##.
.##.++#....##.
.##.+++....##.
.##........##.
..###....###..
...########...
.............."""),
    "barrage": (ORA, """
..............
.##........+..
.######...++..
.##......+++++
..........++..
.##........+..
.######.......
.##........+..
..........++..
.##......+++++
.######...++..
.##........+..
..............
.............."""),
    "mark": (ORA, """
++++......++++
+............+
+....####....+
+...######...+
....######....
.....####.....
......##......
...########...
...########...
...########...
+...######...+
+...##..##...+
+...##..##...+
++++......++++"""),
    "salvo": (ORA, """
.........####.
........#####.
..####.#####..
.#####.####...
#####.+###....
####.++.......
###.+....####.
..++....#####.
.++....#####..
......+####...
.....++###....
....++........
...++.........
.............."""),
    # Pionero
    "drilling": (RED, """
..............
...#######....
..###...####..
.........####.
........++.##.
.......++..##.
......++...##.
.....++....##.
....++.....##.
...++.......#.
..++..........
.++...........
.+............
.............."""),
    "servos": (RED, """
..............
.####.........
######........
##++####......
##++######....
######.####...
.####...####..
.........###..
.......#####..
......######..
......#++###..
......#++###..
......######..
.......####..."""),
    "prospecting": (RED, """
..............
.....####.....
...########...
..###++#####..
.####++######.
.######...###.
.#####..+..##.
.##++#.+++.##.
.##++#..+..##.
.######...###.
.##++########.
..#++#######..
....######....
.............."""),
    "stride": (BLUE, """
..............
.......##.....
......####....
.......##.....
.+...####.....
....######....
.++.##.##.##..
....##.####...
.+.....##.....
......####....
.++..##..##...
....##....##..
...##.....##..
.............."""),
    "insulation": (BLUE, """
..............
.############.
.############.
.####.++.####.
.####.++.####.
.###.++++.###.
.###.++++.###.
.##.++++++.##.
.##.++++++.##.
.##.++++++.##.
..##.++++.##..
...##....##...
....######....
......##......"""),
    "archery": (YEL, """
....######....
......+..##...
......+...##..
......+....##.
......+.....#.
...#..+.....#.
..############
..############
...#..+.....#.
......+.....#.
......+....##.
......+...##..
......+..##...
....######...."""),
    "efficiency": (YEL, """
..............
....##..##....
..##########..
..#........#..
..#....++..#..
..#...++...#..
..#..++....#..
..#.++++++.#..
..#....++..#..
..#...++...#..
..#..++....#..
..#........#..
..##########..
.............."""),
    "tunnel": (ORA, """
##############
##############
###........###
##..........##
##..........##
##.....+....##
##.....++...##
##..++++++..##
##..++++++..##
##.....++...##
##.....+....##
##..........##
##..........##
##############"""),
}
OLD = {"fists": ("exo_hydraulic_fists", RED), "plates": ("exo_armor_plates", BLUE), "adrenaline": ("exo_adrenaline", YEL),
       "fire_computer": ("exo_fire_computer", RED), "sprint_reload": ("exo_sprint_reload", BLUE), "auto_loader": ("exo_auto_loader", BLUE),
       "stabilizers": ("exo_stabilizer_arms", YEL),
       "magnet": ("exo_magnetic_arm", RED), "claws": ("exo_climbing_claws", BLUE), "absorbers": ("exo_shock_absorbers", BLUE),
       "welder": ("exo_field_welder", YEL), "dynamo": ("exo_kinetic_dynamo", YEL), "scanner": ("exo_terrain_scanner", ORA), "stealth": ("exo_stealth_field", ORA)}
TREES = {                                                                 # para la vista previa: pasivas, activas y rótulos
    "combatiente": ("melee", "strength fists streak pierce armor plates vitality leech legs pistons footing adrenaline", "fury unstoppable meteor", "Daño Resistencia Velocidad"),
    "tirador": ("shooter", "caliber fire_computer headshot armor_piercing quick_hands sprint_reload auto_loader saver stability stabilizers harness trigger", "barrage mark salvo", "Daño Recarga Control"),
    "pionero": ("explorer", "drilling servos magnet prospecting stride claws insulation absorbers archery welder dynamo efficiency", "tunnel scanner stealth", "Trabajo Movimiento Supervivencia"),
}


def symbols():
    out = {}
    for name, (acc, art, *_) in NEW.items():
        out[name] = (acc, art.strip("\n").split("\n"))
    for name, (key, acc) in OLD.items():
        out[name] = (acc, mods.SYMBOLS[key])
    icons = {}
    for name, (acc, rows) in out.items():
        assert len(rows) == 14 and all(len(r) == 14 for r in rows), (name, len(rows), [len(r) for r in rows])
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, r in enumerate(rows):
            for x, ch in enumerate(r):
                if ch != ".":
                    c = LIGHT if ch == "#" else acc
                    k = 1.0 - .018 * y                                   # algo más oscuro abajo: volumen
                    im.putpixel((x + 1, y + 1), tuple(int(v * k) for v in c[:3]) + (255,))
        icons[name] = im
    return icons


# ---------------------------------------------------------------- interfaz

def gui():
    W, H = 238, 220
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    BG, LI, SH = (198, 198, 198, 255), (255, 255, 255, 255), (85, 85, 85, 255)
    d.rectangle((1, 1, W - 2, H - 2), fill=BG)
    for a, b in (((2, 0), (W - 3, 0)), ((2, H - 1), (W - 3, H - 1)), ((0, 2), (0, H - 3)), ((W - 1, 2), (W - 1, H - 3))):
        d.line((a, b), fill=(0, 0, 0, 255))
    d.line(((1, 2), (1, H - 3)), fill=LI); d.line(((2, 1), (W - 3, 1)), fill=LI)
    d.line(((W - 2, 2), (W - 2, H - 3)), fill=SH); d.line(((2, H - 2), (W - 3, H - 2)), fill=SH)

    def slot(x, y):
        d.rectangle((x - 1, y - 1, x + 16, y + 16), fill=(139, 139, 139, 255))
        d.line((x - 1, y - 1, x + 15, y - 1), fill=(55, 55, 55, 255)); d.line((x - 1, y - 1, x - 1, y + 15), fill=(55, 55, 55, 255))
        d.line((x, y + 16, x + 16, y + 16), fill=LI); d.line((x + 16, y, x + 16, y + 16), fill=LI)
    d.rectangle((7, 16, W - 8, 124), fill=(34, 36, 41, 255), outline=(18, 19, 22, 255))
    for x in range(13, W - 9, 8):
        d.line((x, 17, x, 123), fill=(39, 41, 47, 255))
    for y in range(22, 123, 8):
        d.line((8, y, W - 9, y), fill=(39, 41, 47, 255))
    for p in ((9, 18), (W - 10, 18), (9, 122), (W - 10, 122)):
        d.point(p, fill=(120, 126, 134, 255))
    d.rectangle((20, 24, 49, 53), fill=(206, 110, 34, 255)); d.rectangle((21, 25, 48, 52), fill=(44, 40, 36, 255))   # hueco del marco
    slot(27, 31)
    for r in range(3):
        for c in range(9):
            slot(38 + c * 18, 138 + r * 18)
    for c in range(9):
        slot(38 + c * 18, 196)
    return im


# ---------------------------------------------------------------- bloque

STEEL, DARK, PLATE, ORANGE, RUBBER = (92, 98, 108), (50, 54, 61), (128, 135, 146), (206, 110, 34), (34, 35, 39)
AMBER, COPPER = (255, 178, 64), (168, 104, 62)
# nombre, desde, hasta, color, detalle. Frente = norte (z pequeña); la altura total es 40 (2,5 bloques)
BOX = [
    ("base", (0, 0, 0), (16, 2, 16), DARK, "plate"),
    ("tarima", (1, 2, 1), (15, 3, 15), STEEL, "tread"),
    ("poste_izq", (.6, 3, 12.4), (3, 36.5, 15), STEEL, "post"),
    ("poste_der", (13, 3, 12.4), (15.4, 36.5, 15), STEEL, "post"),
    ("travesano_bajo", (3, 11, 13), (13, 12.6, 14.4), DARK, "metal"),
    ("travesano_alto", (3, 29, 13), (13, 30.6, 14.4), DARK, "metal"),
    ("panel", (4, 15, 13.4), (12, 27, 14), DARK, "panel"),
    ("viga", (.2, 36.5, 5.5), (15.8, 40, 15.4), ORANGE, "hazard"),
    ("foco_izq", (2.6, 35.4, 6.2), (5.8, 36.5, 8.4), PLATE, "lamp"),
    ("foco_der", (10.2, 35.4, 6.2), (13.4, 36.5, 8.4), PLATE, "lamp"),
    ("cable_izq", (4.9, 29.6, 9.4), (5.6, 36.5, 10.1), RUBBER, "metal"),
    ("cable_der", (10.4, 29.6, 9.4), (11.1, 36.5, 10.1), RUBBER, "metal"),
    ("manguera", (7.5, 27, 11.4), (8.5, 36.5, 12.4), COPPER, "ribs"),
    # exoesqueleto colgado, casi a tamaño real
    ("columna", (7.1, 16.5, 10.2), (8.9, 28.2, 11.8), DARK, "ribs"),
    ("hombros", (4.2, 26.6, 8.4), (11.8, 28.6, 11), PLATE, "metal"),
    ("hombrera_izq", (2.1, 25, 7.4), (4.9, 29.6, 11.6), ORANGE, "edge"),
    ("hombrera_der", (11.1, 25, 7.4), (13.9, 29.6, 11.6), ORANGE, "edge"),
    ("pecho", (5.2, 21, 7.6), (10.8, 26.2, 10.4), PLATE, "screen"),
    ("biceps_izq", (2.7, 20.6, 8.6), (4.5, 25, 10.6), STEEL, "metal"),
    ("biceps_der", (11.5, 20.6, 8.6), (13.3, 25, 10.6), STEEL, "metal"),
    ("antebrazo_izq", (2.3, 14.8, 7.8), (4.9, 20.6, 10.8), PLATE, "edge2"),
    ("antebrazo_der", (11.1, 14.8, 7.8), (13.7, 20.6, 10.8), PLATE, "edge2"),
    ("cadera", (5, 15.4, 8), (11, 18, 11.2), PLATE, "metal"),
    ("muslo_izq", (5.1, 10, 8.4), (7.3, 15.4, 10.8), STEEL, "metal"),
    ("muslo_der", (8.7, 10, 8.4), (10.9, 15.4, 10.8), STEEL, "metal"),
    ("rodilla_izq", (4.9, 8.6, 7.8), (7.5, 10.8, 10.4), ORANGE, "edge"),
    ("rodilla_der", (8.5, 8.6, 7.8), (11.1, 10.8, 10.4), ORANGE, "edge"),
    ("canilla_izq", (5.3, 4, 8.6), (7.1, 8.6, 10.6), STEEL, "metal"),
    ("canilla_der", (8.9, 4, 8.6), (10.7, 8.6, 10.6), STEEL, "metal"),
    ("pie_izq", (5, 3, 6.8), (7.4, 4.4, 11), DARK, "metal"),
    ("pie_der", (8.6, 3, 6.8), (11, 4.4, 11), DARK, "metal"),
    # consola y banco, delante y a los lados para no tapar el marco
    ("consola_pie", (12, 3, 2.6), (14.2, 10.6, 5), DARK, "metal"),
    ("consola", (11, 10.6, 1.4), (15.2, 12.2, 6), STEEL, "console"),
    ("banco_pie", (1.8, 3, 2.8), (4, 8, 5.2), DARK, "metal"),
    ("banco", (1, 8, 1.4), (5.4, 9.2, 6.6), STEEL, "tread"),
    ("placa_suelta", (1.4, 9.2, 2), (3, 9.9, 5.4), ORANGE, "edge"),
    ("servo", (3.5, 9.2, 2.6), (4.9, 10.8, 4.2), COPPER, "metal"),
]
FACES = ("north", "east", "south", "west", "up", "down")
PPU, S = 2, 128


def halves():
    """Reparte las piezas entre la mitad de abajo (y 0-16) y la de arriba (16-40), cortando las que cruzan."""
    low, top = [], []
    for name, a, b, col, kind in BOX:
        if a[1] < 16:
            low.append((name, a, (b[0], min(16, b[1]), b[2]), col, kind, b[1] > 16, False, 0))
        if b[1] > 16:
            y = max(16, a[1])
            top.append((name, (a[0], y - 16, a[2]), (b[0], b[1] - 16, b[2]), col, kind, False, a[1] < 16, y))
    return low, top


def half(boxes, name, seed):
    rnd = random.Random(seed)
    size, skip = {}, set()
    for i, (_, a, b, _c, _k, cut_top, cut_bottom, _y) in enumerate(boxes):
        dx, dy, dz = (max(1, round((b[k] - a[k]) * PPU)) for k in range(3))
        for f in FACES:
            if f == "up" and cut_top or f == "down" and cut_bottom:
                skip.add((i, f))                                          # el corte entre mitades no se ve
                continue
            size[i, f] = (dx, dy) if f in ("north", "south") else (dz, dy) if f in ("east", "west") else (dx, dz)
    pos, x, y, row = {}, 0, 0, 0
    for k in sorted(size, key=lambda k: (-size[k][1], -size[k][0])):
        w, h = size[k]
        if x + w > S:
            x, y, row = 0, y + row, 0
        pos[k] = (x, y)
        x += w
        row = max(row, h)
    assert y + row <= S, (name, y + row)
    tex = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    for (i, f), (ox, oy) in pos.items():
        w, h = size[i, f]
        base, kind, cut_top, cut_bottom = boxes[i][3], boxes[i][4], boxes[i][5], boxes[i][6]
        side = f not in ("up", "down")
        for py in range(h):
            for px in range(w):
                c = base
                k = {"up": 1.16, "down": .6}.get(f, .94 if cut_top or cut_bottom else 1.04 - .2 * py / max(1, h - 1))
                if min(w, h) > 2 and (px in (0, w - 1) or py == 0 and not cut_top or py == h - 1 and not cut_bottom):
                    k *= 1.16 if px == 0 or py == 0 and not cut_top else .74
                if kind == "hazard" and side and 1 <= py < h - 1 and (px + py) // 4 % 2:
                    c = RUBBER
                if kind == "tread" and f == "up" and (px + 2 * py) % 5 == 0:
                    k *= .78
                if kind == "plate" and side and px % 8 == 4 and py == 1:
                    k *= 1.6
                if kind == "post" and side and 1 < px < w - 2 and py % 8 in (3, 4):
                    k *= .5                                               # agujeros del poste
                if kind == "ribs" and side and py % 3 == 0:
                    k *= .62
                if kind == "panel" and f == "north":
                    if px % 5 == 2 and 2 < py < h - 3:
                        k *= .6
                    if (px, py) in ((2, 2), (4, 2)):
                        c, k = AMBER, 1.0
                if kind == "edge" and py < h // 2 and f != "down":
                    c = PLATE
                if kind == "edge2" and side and py >= h - 4:
                    c = ORANGE
                if kind == "lamp" and f == "down":
                    c, k = AMBER if 0 < px < w - 1 and 0 < py < h - 1 else STEEL, 1.1
                if kind == "screen" and f == "north":
                    if 4 <= px < w - 4 and 3 <= py < h - 4:
                        c, k = AMBER if py not in (4,) else (196, 120, 40), 1.0
                    elif py >= h - 3 and px % 2:
                        k *= .7
                if kind == "console" and f == "up" and 1 <= px < w - 1 and 1 <= py < h - 1:
                    c, k = ((34, 26, 16), 1.0)
                    if py < h - 4 and ((py % 2 == 1 and px < 3 + (py * 5) % 5) or px == w - 3):
                        c = AMBER
                    elif py >= h - 3:
                        c, k = ((196, 74, 48), 1) if px == 2 else (STEEL, 1.2 if px % 2 else .8)
                k *= 1 + rnd.uniform(-.035, .035)
                tex.putpixel((ox + px, oy + py), tuple(max(0, min(255, int(v * k))) for v in c) + (255,))
    els = []
    for i, (n, a, b, *_r) in enumerate(boxes):
        faces = {}
        for f in FACES:
            if (i, f) not in skip:
                (ox, oy), (w, h) = pos[i, f], size[i, f]
                faces[f] = {"uv": [round(v * 16 / S, 4) for v in (ox, oy, ox + w, oy + h)], "texture": "#0"}
        els.append({"name": n, "from": list(a), "to": [round(v, 3) for v in b], "faces": faces})
    tex.save(A / f"textures/block/{name}.png")
    return els


def block():
    low, top = halves()
    parts = {"exo_workshop": half(low, "exo_workshop", 41), "exo_workshop_top": half(top, "exo_workshop_top", 42)}

    def put(p, o):
        (A / p).write_text(json.dumps(o, indent=1) + "\n", encoding="utf-8")
    for name, els in parts.items():
        put(f"models/block/{name}.json", {"parent": "minecraft:block/block", "credit": "Tecnocinetico - exo_workshop_gen.py", "texture_size": [S, S],
                                          "textures": {"0": f"tecnocinetico:block/{name}", "particle": f"tecnocinetico:block/{name}"}, "elements": els})
    item, k = [], .5                                                        # entero, a media escala y centrado
    for n, (name, els) in enumerate(parts.items()):
        for e in els:
            lift = 16 * n
            def sc(v):
                return [round(8 + (v[0] - 8) * k, 3), round(8 + (v[1] + lift - 20) * k, 3), round(8 + (v[2] - 8) * k, 3)]
            item.append({"name": e["name"], "from": sc(e["from"]), "to": sc(e["to"]),
                         "faces": {f: {**v, "texture": f"#{n}"} for f, v in e["faces"].items()}})
    put("models/item/exo_workshop.json", {"parent": "minecraft:block/block", "credit": "Tecnocinetico - exo_workshop_gen.py", "texture_size": [S, S],
                                          "textures": {"0": "tecnocinetico:block/exo_workshop", "1": "tecnocinetico:block/exo_workshop_top",
                                                       "particle": "tecnocinetico:block/exo_workshop"}, "elements": item})
    put("blockstates/exo_workshop.json", {"variants": {f"facing={f},half={h}": {"model": f"tecnocinetico:block/exo_workshop{t}", **({"y": r} if r else {})}
                                                       for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))
                                                       for h, t in (("lower", ""), ("upper", "_top"))}})


def main():
    icons = symbols()
    out = A / "textures/gui/exo_tree"
    out.mkdir(parents=True, exist_ok=True)
    for n, im in icons.items():
        im.save(out / f"{n}.png")
    g = gui()
    g.save(A / "textures/gui/exo_workshop.png")
    block()
    if len(sys.argv) > 1:                                                # imita ExoWorkshopScreen con un árbol a medias
        p = g.crop((0, 0, 238, 220)); d = ImageDraw.Draw(p)
        cls, order, actives, labels = (v.split() if i else v for i, v in enumerate(TREES[sys.argv[2] if len(sys.argv) > 2 else "combatiente"]))
        own = set(order[:5]) | {order[8], "battery", actives[0]}
        rc = [(214, 96, 60), (106, 148, 204), (226, 178, 64)]; dark = (74, 78, 86)
        d.rectangle((50, 40, 65, 41), fill=GREY); d.rectangle((64, 40, 65, 109), fill=GREY); d.rectangle((198, 40, 199, 109), fill=dark)
        for r in range(3):
            y = 41 + r * 34
            d.rectangle((66, y - 1, 78, y), fill=rc[r])
            for c in range(4):
                x = 78 + c * 29 + 22
                d.rectangle((x, y - 1, 198 if c == 3 else x + 6, y), fill=rc[r] if order[r * 4 + c] in own else dark)
            d.rectangle((199, y - 1, 205, y), fill=ORA if r == 0 else dark)
            d.text((78, y - 22), labels[r], fill=rc[r])

        def node(n, x, y, col):
            d.rectangle((x, y, x + 21, y + 21), fill=(16, 17, 20)); d.rectangle((x + 1, y + 1, x + 20, y + 20), fill=col if n in own else (232, 232, 232))
            d.rectangle((x + 2, y + 2, x + 19, y + 19), fill=(58, 49, 40) if n in own else (36, 38, 43)); p.alpha_composite(icons[n], (x + 3, y + 3))
        for i, n in enumerate(order):
            node(n, 78 + i % 4 * 29, 30 + i // 4 * 34, rc[i // 4])
        for i, n in enumerate(actives):
            node(n, 206, 30 + i * 34, ORA)
        node("battery", 14, 64, GREY); node("pockets", 14, 98, GREY)
        fr = Image.open(A / f"textures/item/exo_frame_{cls}_mk1.png").convert("RGBA").resize((16, 16), Image.NEAREST); p.alpha_composite(fr, (27, 31))
        p.resize((238 * 4, 220 * 4), Image.NEAREST).save(sys.argv[1])
    print(f"ok: {len(icons)} iconos, interfaz y bloque del Taller")


if __name__ == "__main__":
    main()
