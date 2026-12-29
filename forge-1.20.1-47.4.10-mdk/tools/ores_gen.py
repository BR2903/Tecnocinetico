"""Menas del Overworld al estilo de Minecraft (usuario, 2026-12-29: las de antes "se van mucho de la estética").

Regla, sacada de mirar el hierro, el cobre y el zinc de Create: manchas irregulares de 3-4 tonos del metal, borde
apagado del mismo color (nunca negro), luz abajo a la derecha y piedra algo más oscura justo encima. Los dibujos son
propios; cada metal tiene su forma para distinguirlo también sin color. Capa 16x16 sobre la piedra o la pizarra vanilla.
La cinetrita conserva su textura y solo cambia el morado por celeste.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/ores_gen.py
"""
import colorsys
import json
from pathlib import Path

from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"
B = A / "textures/block"
# s = piedra en sombra; 1 borde apagado, 2 medio, 3 claro, 4 brillo
SHADE = {"stone": (94, 94, 94), "deepslate": (46, 46, 54)}
ORES = {
    # granos sueltos, casi blancos y algo cálidos
    "tin": (["8a8578", "b4b0a2", "d9d6c9", "f4f3ea"], """
................
..ss.......ss...
.1223.....1123..
..234......34...
.......s........
......122.......
...s...344...s..
..12...........1
2..34....ss....3
........1223....
....s....344..s.
...1123......12.
....234.......34
..........s.....
.ss......1223...
.123......34....
"""),
    # trozos gruesos y pesados, gris azulado oscuro
    "lead": (["4c5468", "667089", "8590ac", "aab5d0"], """
................
...sss..........
..12222.....ss..
..122332...1122.
...12342...1233.
....133.....23..
................
.ss......sss....
1122....112222..
1233....1223332.
.23......123443.
..........1333..
...sss..........
..112223.....ss.
...123343...1123
....1233.....23.
"""),
    # esquirlas en diagonal, blanco con un punto lila
    "titanium": (["6c7888", "93a0b0", "c3ced9", "f4f8fb"], """
......s.........
.....12......s..
....123.....123.
...1234....1234.
...234.....34...
................
.s........s.....
12.......12.....
34......1233....
.......12344..s.
...s...2344..12.
..12....4...1234
.1233........34.
.234.....s......
.......1123.....
........234.....
"""),
    # racimos redondos y migas alrededor
    "uranium": (["3f6b2c", "5f9a34", "8bcb45", "c9f27a"], """
...........s....
...ss.....12....
..112......34...
.1223.3.........
..23442.....s...
...343.....12...
....3.......3...
........sss.....
.1.....112.2....
..3.....12233...
.......1.2344...
..ss.....343..1.
.112......3....3
..2343..........
...43.....s.....
.........123....
"""),
    # vetas anchas y tumbadas, azul profundo
    "inercita": (["39415e", "4f5b86", "7080ae", "a2b0da"], """
................
.sss........ss..
11222......122..
..123342..1233..
....2443....34..
.....3..........
.......sss......
.s...112222.....
12....1233342...
.33.....2344331.
..........33....
................
..ssss.......ss.
.112223.....122.
...233442..1233.
.....343.....34.
"""),
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def overlay(tones, text, stone):
    rows = text.strip().split("\n")
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "s":
                img.putpixel((x, y), (*SHADE[stone], 255))
            elif c != ".":
                t = rgb(tones[int(c) - 1])
                if c == "1":                                                    # el borde se funde un poco con la piedra
                    t = tuple((3 * a + b) // 4 for a, b in zip(t, SHADE[stone]))
                img.putpixel((x, y), (*t, 255))
    return img


def cinetrite(name):
    """El mismo dibujo: donde había morado, celeste con la misma fuerza."""
    img = Image.open(B / f"{name}.png").convert("RGBA")
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.getpixel((x, y))
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s > 0.03 and h > 0.69 or s > 0.22 and h > 0.55:                                           # solo lo morado: ni la pizarra (azulada) ni lo ya celeste
                out = colorsys.hsv_to_rgb(0.51, min(1, s * 1.35), min(1, v * 1.12 + 0.18 * s))
                img.putpixel((x, y), (*(int(c * 255) for c in out), a))
    img.save(B / f"{name}.png")


# Nether y End: van sobre una sola roca vanilla. (sombra, tonos, dibujo)
OTHER = {
    # grietas de lava en diagonal
    "piroxite": ("4a1a1a", ["8f3312", "cf5a1a", "f58f2e", "ffd46a"], """
..s.........s...
.12........123..
..23s....s123...
...23...1234....
....3..123......
........3.......
s...........ss..
12.....ss..1223.
233...1123...344
..3..12344......
....1234........
.....33.....s...
.ss........12...
1123......1234..
..344......233..
...........3....
"""),
    # esquirlas puntiagudas
    "nullite": ("c3bd86", ["6b549c", "9478cc", "b9a0ee", "e6dbff"], """
...........1....
....1.....12....
...12....123....
...123...234....
..1234...34.....
..234....4......
..34..........1.
......1......12.
.....12.....123.
1....1234...234.
12..12344...34..
34..2344........
4...344....1....
....4.....123...
..1.......234...
.12.......34....
"""),
}


def other(shade, tones, text):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(text.strip("\n").split("\n")):
        for x, c in enumerate(row):
            if c != ".":
                h = shade if c == "s" else tones[int(c) - 1]
                img.putpixel((x, y), tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    return img


def main():
    for metal, cfg in OTHER.items():
        other(*cfg).save(B / f"{metal}_ore_overlay.png")
    for metal, (tones, text) in ORES.items():
        for stone, prefix in (("stone", ""), ("deepslate", "deepslate_")):
            overlay(tones, text, stone).save(B / f"{prefix}{metal}_ore_overlay.png")
            p = A / f"models/block/{prefix}{metal}_ore.json"
            model = json.loads(p.read_text(encoding="utf-8"))
            model["textures"]["overlay"] = f"tecnocinetico:block/{prefix}{metal}_ore_overlay"
            p.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
    cinetrite("cinetrite_ore")
    cinetrite("deepslate_cinetrite_ore")
    print("ok: menas")


if __name__ == "__main__":
    main()
