"""Lona Remendada: textura (plana), modelo y recetas (desde cuero, y armadura de cuero de Minecraft hecha con lona,
que es la base del traje antirradiación). Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/patched_canvas_gen.py
"""
import json
import random
from pathlib import Path
from PIL import Image

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
A, R = RES / "assets/tecnocinetico", RES / "data/tecnocinetico/recipes"
CANVAS = "tecnocinetico:patched_canvas"
SHAPE = ["................",
         "...ooooooo......",
         "..ohhhhhhhooo...",
         ".ohbbbbbbbbbboo.",
         ".ohbbbbbbbbbbbo.",
         ".obbbbsssssssbo.",
         ".obbbbspppppsdo.",
         "..obbbspqpppsdo.",
         "..obbbsppppqsdo.",
         ".ohbbbspppppsdo.",
         ".obbbbsssssssdo.",
         ".obtbtbtbbbbbdo.",
         ".odbbbbbbbbbddo.",
         "..oodddbbdddoo..",
         "....ooooooooo...",
         "................"]
COL = {"o": (52, 44, 30), "h": (178, 158, 112), "b": (148, 128, 86), "d": (112, 94, 60), "s": (222, 206, 164),
       "p": (92, 98, 78), "q": (112, 118, 94), "t": (222, 206, 164)}


def main():
    r = random.Random(4)
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(SHAPE):
        for x, k in enumerate(row):
            if k == ".":
                continue
            c = COL[k]
            if k == "s" and (x + y) % 2:                                            # puntadas: una sí, una no
                c = COL["d"]
            d = r.randint(-5, 5) if k in "bdp" else 0
            if k == "b" and (x + y) % 2:
                d -= 7                                                              # trama de la tela
            im.putpixel((x, y), tuple(v + d for v in c) + (255,))
    im.save(A / "textures/item/patched_canvas.png")
    write(A / "models/item/patched_canvas.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "tecnocinetico:item/patched_canvas"}})
    write(R / "patched_canvas.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "ingredients": [{"item": "minecraft:leather"}], "result": {"item": CANVAS, "count": 2}})
    for piece, pattern in {"helmet": ["XXX", "X X"], "chestplate": ["X X", "XXX", "XXX"], "leggings": ["XXX", "X X", "X X"], "boots": ["X X", "X X"]}.items():
        write(R / f"leather_{piece}_from_canvas.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
              "key": {"X": {"item": CANVAS}}, "result": {"item": f"minecraft:leather_{piece}"}})
    write(RES / "data/tecnocinetico/tags/items/canvas_or_leather.json", {"replace": False, "values": [CANVAS, "#forge:leather"]})
    print("ok: lona remendada")


def write(path, data):
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
