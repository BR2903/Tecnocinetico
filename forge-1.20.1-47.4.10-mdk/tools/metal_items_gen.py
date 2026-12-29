"""Mineral en bruto y lingote de cada metal, al estilo de Minecraft (elegidos uno a uno por el usuario, 2026-12-29).

- En bruto: dibujo propio, sombreado desde una silueta por trozos (cada letra es un trozo; las posteriores van delante).
- Lingote: la forma del de hierro vanilla con los tonos de cada metal. No se copia la textura: el juego la recolorea al
  cargar con una paleta (`paletted_permutations` en assets/minecraft/atlases/blocks.json, como los adornos de armadura).
  La paleta sustituye cada gris del hierro por un tono, así que tiene más contraste que teñir. Titanio y uranio llevan forma propia.

python tools/metal_items_gen.py      (metals_gen.py lo llama al final)
"""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets"
A = ROOT / "tecnocinetico"
IRON = "353535 585858 5e5e5e 727272 828282 a8a8a8 d8d8d8 ffffff".split()     # grises del lingote de hierro vanilla
NUGGET = "393c40 585f68 738d8d a2b0be bac8da bdcadb d9dfe7 f2f2f2".split()   # y los de la pepita
NUGGET_TONE = (0, 1, 2, 3, 4, 4, 5, 6)
TO_TONE = (0, 1, 2, 3, 3, 4, 5, 6)                                           # qué tono de la paleta le toca a cada uno

# borde en sombra, borde con luz y 5 tonos de oscuro a claro
PALETTES = {
    "inercita": "191e30 2c3450 3d4768 53608a 6d7dad 93a4d2 c6d3f2".split(),
    "tin": "3f3c35 5f5b50 7f7a6c a09b8b c3beae e0dccf fbfaf2".split(),
    "lead": "15181f 272c37 3a404e 50586a 6b7488 8e98ad bcc6d8".split(),
    "titanium": "2f3640 4b5563 6c7888 93a0b0 b9c5d2 dbe4ec fafdff".split(),
    "uranium": "14260f 254219 37632a 558c36 7cb84a a9dd6c dcf7b0".split(),
    "piroxite": "1f0b08 4a1810 7a2a14 b04a1c e07a2a f7a848 ffe08a".split(),
    "nullite": "221838 3d2c62 5c4689 7f66b4 a288da c4b0f4 ece2ff".split(),
}
INGOT_PALETTES = {                                                           # si el lingote va en otro tono que el mineral
    "lead": "101218 1e212b 2b303c 3b4250 525b6e 717b92 a3aec4".split(),
}
INGOTS = {                                                                   # lingotes con forma propia (dígito = tono)
    "titanium": """
................
................
........1111....
......1155551...
....1155555551..
.11155555555561.
.16555555556630.
.14655555663330.
.14465566333330.
.14446633333330.
.14445333333000.
..1445333300....
...1452200......
....1000........
""",
    # pastilla de combustible
    "uranium": """
................
................
................
....11111111....
..115555555511..
..155555555550..
..155555555550..
..165555555550..
..146666666520..
..145544333220..
..145544333220..
..145544333220..
..105544333200..
....10000000....
................
................
""",
}
NUGGETS = ("tin", "lead", "titanium", "uranium")                             # los demás no tienen pepita
RAW = {
    "inercita": (7, """
................
....aaaaaaa.....
..aaaaaaaaaaa...
.aaaaaaaaaaaaa..
.aaaaaaaaaaaaaa.
aaaaaaaaaaaaaaa.
aaaaaaaaaaaaaaa.
aaaaaaaaaaabbbb.
aaaaaaaaaabbbbbb
.aaaaaaaabbbbbbb
.aaaaaaaabbbbbbb
..aaaaaa.bbbbbb.
...aaaa...bbbb..
"""),
    "tin": (12, """
................
................
......aaaaaa....
....aaaaaaaaa...
..aaaaaaaaaaaa..
.aaaaaaaaaaaaaa.
.aaaaaaaaaaaaaa.
aaaaaaaaaabbbbb.
aaaaaaaaabbbbbbb
aaaaaaaabbbbbbbb
.aaaaaaabbbbbbbb
..aaaaaabbbbbbb.
....aaaa.bbbb...
"""),
    "lead": (21, """
................
...aaaaaaaa.....
..aaaaaaaaaaa...
.aaaaaaaaaaaa...
.aaaaaaaaaaaaa..
.aaaaaaaaaaaaa..
.aaaaaaaaaaaaa..
.aaaaaaaaaabbbb.
.aaaaaaaaabbbbbb
.aaaaaaaaabbbbbb
..aaaaaaaabbbbbb
..aaaaaaaabbbbb.
....aaaaa.......
"""),
    "titanium": (41, """
................
....aaaa........
...aaaaaaa......
..aaaaaaaaaa....
..aaaaaaaaaaaa..
.aaaaaaaaaaaaaa.
.aaaaaaaaaaaaaa.
.bbbbaaaaaaaaaa.
bbbbbbbaaaaaaaa.
bbbbbbbbaaaaaa..
bbbbbbbbaaaaa...
.bbbbbbb........
..bbbb..........
"""),
    "uranium": (54, """
................
......aaaa......
....aaaaaaaa....
...aaaaaaaaaa...
..aaaaaaaaaaaa..
..aaaaaaaaaaaaa.
.aaaaaaaaaaaaaa.
.aaaaaaaabbbbaa.
aaaaaaaabbbbbbb.
aaaaaaaabbbbbbbb
.aaaaaaabbbbbbbb
..aaaaa.bbbbbbb.
.........bbbb...
"""),
    "piroxite": (61, """
................
.....aaaaaa.....
...aaaaaaaaaa...
..aaaaaaaaaaaa..
.aaaaaaaaaaaaaa.
.aaaaaaaaaaaaaa.
aaaaaabbbbbaaaa.
aaaaabbbbbbbaaa.
aaaaabbbbbbbbaaa
.aaaabbbbbbbbaaa
.aaaabbbbbbbbaa.
..aaa.bbbbbb....
.......bbb......
"""),
    "nullite": (73, """
.........aa.....
........aaaa....
...b....aaaa....
..bbb..aaaaa....
..bbbb.aaaaa....
..bbbb.aaaaa.c..
..bbbbbaaaaaccc.
...bbbbaaaacccc.
...bbbbbaaacccc.
.dddbbbbaacccc..
ddddddbbaacccc..
dddddddddccccc..
.ddddddddcccc...
...ddddddddc....
.....ddddd......
"""),
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def raw(mask, pal, seed):
    rows = [r.ljust(16, ".") for r in mask.strip("\n").split("\n")]
    rows = (rows + ["." * 16] * 16)[:16]
    at = lambda x, y: rows[y][x] if 0 <= x < 16 and 0 <= y < 16 else "."
    rnd, img, box = random.Random(seed), Image.new("RGBA", (16, 16)), {}
    for y in range(16):
        for x in range(16):
            b = box.setdefault(at(x, y), [99, 99, -1, -1])
            b[:] = min(b[0], x), min(b[1], y), max(b[2], x), max(b[3], y)
    for y in range(16):
        for x in range(16):
            c = at(x, y)
            if c == ".":
                continue
            up, left, right, down = at(x, y - 1), at(x - 1, y), at(x + 1, y), at(x, y + 1)
            if up == "." or left == ".":
                i = 1
            elif right == "." or down == ".":
                i = 0
            elif right > c or down > c:                     # sombra que deja el trozo de delante
                i = 0 if rnd.random() < .6 else 1
            else:
                b = box[c]
                u, v = (x - b[0] + .5) / (b[2] - b[0] + 1), (y - b[1] + .5) / (b[3] - b[1] + 1)
                i = 2 + max(0, min(4, int((1.22 - (u * .5 + v * 1.05) + rnd.uniform(-.17, .17)) * 5)))
            img.putpixel((x, y), rgb(pal[i]) + (255,))
    return img


def drawn(rows, pal):
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows.strip("\n").split("\n")):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), rgb(pal[int(c)]) + (255,))
    return img


def strip(tones):
    img = Image.new("RGBA", (8, 1))
    for i, h in enumerate(tones):
        img.putpixel((i, 0), rgb(h) + (255,))
    return img


def model(item, texture):
    (A / f"models/item/{item}.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": texture}}, indent=2) + "\n", encoding="utf-8")


def main():
    pal_dir = A / "textures/palette"
    pal_dir.mkdir(parents=True, exist_ok=True)
    strip(IRON).save(pal_dir / "iron_ingot.png")
    strip(NUGGET).save(pal_dir / "iron_nugget.png")
    for name, pal in PALETTES.items():
        seed, mask = RAW[name]
        raw(mask, pal, seed).save(A / f"textures/item/raw_{name}.png")
        model(f"raw_{name}", f"tecnocinetico:item/raw_{name}")
        pal = INGOT_PALETTES.get(name, pal)
        strip([pal[i] for i in TO_TONE]).save(pal_dir / f"{name}.png")
        if name in NUGGETS:
            strip([pal[i] for i in NUGGET_TONE]).save(pal_dir / f"{name}_nugget.png")
            model(f"{name}_nugget", f"minecraft:item/iron_nugget_{name}")
        model(f"{name}_ingot", f"minecraft:item/iron_ingot_{name}")
        if name in INGOTS:
            drawn(INGOTS[name], pal).save(A / f"textures/item/{name}_ingot.png")
            model(f"{name}_ingot", f"tecnocinetico:item/{name}_ingot")
    atlas = ROOT / "minecraft/atlases/blocks.json"
    data = json.loads(atlas.read_text(encoding="utf-8"))
    data["sources"] = [s for s in data["sources"] if not s.get("palette_key", "").startswith("tecnocinetico:palette/")] + [{
        "type": "paletted_permutations", "textures": ["minecraft:item/iron_ingot"], "palette_key": "tecnocinetico:palette/iron_ingot",
        "permutations": {n: f"tecnocinetico:palette/{n}" for n in PALETTES}}, {
        "type": "paletted_permutations", "textures": ["minecraft:item/iron_nugget"], "palette_key": "tecnocinetico:palette/iron_nugget",
        "permutations": {n: f"tecnocinetico:palette/{n}_nugget" for n in PALETTES if n in NUGGETS}}]
    atlas.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print("ok: en bruto y lingotes de", ", ".join(PALETTES))


if __name__ == "__main__":
    main()
