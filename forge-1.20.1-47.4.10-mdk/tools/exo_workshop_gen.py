"""Taller de Exoesqueletos: bloque (modelo + textura), interfaz e iconos del árbol del Combatiente.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/exo_workshop_gen.py [preview_gui.png]
- Iconos 16x16 en textures/gui/exo_tree/<id>.png (los ids de ExoTree). Color de acento según la fila.
- Interfaz textures/gui/exo_workshop.png: 238x220; posiciones de ExoWorkshopMenu / ExoWorkshopScreen.
- Bloque: base de acero, arco trasero del que cuelga un marco a medio montar, brazo de herramientas y consola ámbar.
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
}
OLD = {"fists": ("exo_hydraulic_fists", RED), "plates": ("exo_armor_plates", BLUE), "adrenaline": ("exo_adrenaline", YEL)}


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
# nombre, desde, hasta, color, detalle
BOX = [
    ("base", (0, 0, 0), (16, 2, 16), DARK, "plate"),
    ("tarima", (1, 2, 1), (15, 3, 15), STEEL, "tread"),
    ("poste_izq", (1, 3, 11), (3, 15, 14), STEEL, "metal"),
    ("poste_der", (13, 3, 11), (15, 15, 14), STEEL, "metal"),
    ("viga", (.5, 14, 10.5), (15.5, 16, 14.5), ORANGE, "hazard"),
    ("gancho_izq", (5, 12.5, 11.5), (5.8, 14, 12.5), DARK, "metal"),
    ("gancho_der", (10.2, 12.5, 11.5), (11, 14, 12.5), DARK, "metal"),
    # marco colgado: columna, hombros, pecho, antebrazos, cadera y muslos
    ("columna", (7.2, 7, 11.8), (8.8, 13, 13.2), DARK, "metal"),
    ("hombros", (4.4, 11.2, 10.8), (11.6, 12.5, 13), PLATE, "metal"),
    ("hombrera_izq", (3.2, 10.2, 10.2), (5.4, 12.8, 13.4), ORANGE, "edge"),
    ("hombrera_der", (10.6, 10.2, 10.2), (12.8, 12.8, 13.4), ORANGE, "edge"),
    ("pecho", (6, 9, 10.2), (10, 11.4, 11.9), PLATE, "screen"),
    ("brazo_izq", (3.6, 6.2, 10.8), (5, 10.2, 12.6), STEEL, "metal"),
    ("brazo_der", (11, 6.2, 10.8), (12.4, 10.2, 12.6), STEEL, "metal"),
    ("cadera", (5.6, 6.2, 10.9), (10.4, 7.6, 13), PLATE, "metal"),
    ("pierna_izq", (5.8, 3, 11.2), (7.2, 6.2, 12.8), STEEL, "metal"),
    ("pierna_der", (8.8, 3, 11.2), (10.2, 6.2, 12.8), STEEL, "metal"),
    # consola y bandeja de herramientas delante
    ("consola_pie", (11.5, 3, 3), (14, 7.5, 6), DARK, "metal"),
    ("consola", (10.8, 7.5, 2), (14.8, 9, 6.6), STEEL, "console"),
    ("banco", (1.4, 5.4, 2), (7.6, 6.4, 7), STEEL, "tread"),
    ("banco_pie", (2.4, 3, 3), (6.6, 5.4, 6), DARK, "metal"),
    ("placa_suelta", (2, 6.4, 3), (4.4, 7, 6), ORANGE, "edge"),
    ("servo", (5.2, 6.4, 3.4), (6.8, 7.8, 5), COPPER, "metal"),
]
FACES = ("north", "east", "south", "west", "up", "down")
PPU = 2


def block():
    rnd = random.Random(41)
    size = {}
    for i, (_, a, b, *_r) in enumerate(BOX):
        dx, dy, dz = (max(1, round((b[k] - a[k]) * PPU)) for k in range(3))
        for f in FACES:
            size[i, f] = (dx, dy) if f in ("north", "south") else (dz, dy) if f in ("east", "west") else (dx, dz)
    S, pos, x, y, row = 128, {}, 0, 0, 0
    for k in sorted(size, key=lambda k: (-size[k][1], -size[k][0])):
        w, h = size[k]
        if x + w > S:
            x, y, row = 0, y + row, 0
        pos[k] = (x, y)
        x += w
        row = max(row, h)
    assert y + row <= S, y + row
    tex = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    for (i, f), (ox, oy) in pos.items():
        w, h = size[i, f]
        _, _, _, base, kind = BOX[i]
        for py in range(h):
            for px in range(w):
                c = base
                k = {"up": 1.16, "down": .6}.get(f, 1.06 - .28 * py / max(1, h - 1))
                if min(w, h) > 2 and (px in (0, w - 1) or py in (0, h - 1)):
                    k *= 1.16 if px == 0 or py == 0 else .74
                if kind == "hazard" and f in ("north", "south") and (px + py) // 3 % 2:
                    c = RUBBER
                if kind == "tread" and f == "up" and (px + 2 * py) % 5 == 0:
                    k *= .78
                if kind == "plate" and f not in ("up", "down") and px % 8 == 4 and py == 1:
                    k *= 1.6
                if kind == "edge" and py < h // 2 and f != "down":
                    c = PLATE
                if kind == "screen" and f == "north" and 2 <= px < w - 2 and 1 <= py < h - 2:
                    c, k = AMBER, 1.0
                if kind == "console" and f == "up" and 1 <= px < w - 1 and 1 <= py < h - 1:
                    c, k = ((34, 26, 16), 1.0)
                    if py < h - 4 and ((py % 2 == 1 and px < 3 + (py * 5) % 5) or px == w - 3):
                        c = AMBER
                    elif py >= h - 3:
                        c, k = ((196, 74, 48), 1) if px == 2 else (STEEL, 1.2 if px % 2 else .8)
                k *= 1 + rnd.uniform(-.035, .035)
                tex.putpixel((ox + px, oy + py), tuple(max(0, min(255, int(v * k))) for v in c) + (255,))
    els = []
    for i, (name, a, b, *_r) in enumerate(BOX):
        faces = {}
        for f in FACES:
            (ox, oy), (w, h) = pos[i, f], size[i, f]
            faces[f] = {"uv": [round(v * 16 / S, 4) for v in (ox, oy, ox + w, oy + h)], "texture": "#0"}
        els.append({"name": name, "from": list(a), "to": list(b), "faces": faces})
    model = {"parent": "minecraft:block/block", "credit": "Tecnocinetico - exo_workshop_gen.py", "texture_size": [S, S],
             "textures": {"0": "tecnocinetico:block/exo_workshop", "particle": "tecnocinetico:block/exo_workshop"}, "elements": els}
    tex.save(A / "textures/block/exo_workshop.png")

    def put(p, o):
        (A / p).write_text(json.dumps(o, indent=1) + "\n", encoding="utf-8")
    put("models/block/exo_workshop.json", model)
    put("models/item/exo_workshop.json", {"parent": "tecnocinetico:block/exo_workshop"})
    put("blockstates/exo_workshop.json", {"variants": {f"facing={f}": {"model": "tecnocinetico:block/exo_workshop", **({"y": r} if r else {})}
                                                       for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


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
        order = ["strength", "fists", "streak", "pierce", "armor", "plates", "vitality", "leech", "legs", "pistons", "footing", "adrenaline"]
        own = {"strength", "fists", "streak", "pierce", "armor", "legs", "battery", "fury"}
        rc = [(214, 96, 60), (106, 148, 204), (226, 178, 64)]; dark = (74, 78, 86)
        d.rectangle((50, 40, 65, 41), fill=GREY); d.rectangle((64, 40, 65, 109), fill=GREY); d.rectangle((198, 40, 199, 109), fill=dark)
        for r in range(3):
            y = 41 + r * 34
            d.rectangle((66, y - 1, 78, y), fill=rc[r])
            for c in range(4):
                x = 78 + c * 29 + 22
                d.rectangle((x, y - 1, 198 if c == 3 else x + 6, y), fill=rc[r] if order[r * 4 + c] in own else dark)
            d.rectangle((199, y - 1, 205, y), fill=ORA if r == 0 else dark)
            d.text((78, y - 22), ("Daño", "Resistencia", "Velocidad")[r], fill=rc[r])

        def node(n, x, y, col):
            d.rectangle((x, y, x + 21, y + 21), fill=(16, 17, 20)); d.rectangle((x + 1, y + 1, x + 20, y + 20), fill=col if n in own else (232, 232, 232))
            d.rectangle((x + 2, y + 2, x + 19, y + 19), fill=(58, 49, 40) if n in own else (36, 38, 43)); p.alpha_composite(icons[n], (x + 3, y + 3))
        for i, n in enumerate(order):
            node(n, 78 + i % 4 * 29, 30 + i // 4 * 34, rc[i // 4])
        for i, n in enumerate(("fury", "unstoppable", "meteor")):
            node(n, 206, 30 + i * 34, ORA)
        node("battery", 14, 64, GREY); node("pockets", 14, 98, GREY)
        fr = Image.open(A / "textures/item/exo_frame_melee_mk1.png").convert("RGBA").resize((16, 16), Image.NEAREST); p.alpha_composite(fr, (27, 31))
        p.resize((238 * 4, 220 * 4), Image.NEAREST).save(sys.argv[1])
    print(f"ok: {len(icons)} iconos, interfaz y bloque del Taller")


if __name__ == "__main__":
    main()
