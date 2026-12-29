"""Horno Eléctrico: frente (apagado / resistencias al rojo), modelos, botín, etiquetas, mejoras y recetas.
Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/electric_furnace_gen.py      (la interfaz: machine_gui_gen.py)
"""
import json
import sys
from pathlib import Path
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from metals_gen import A, D, T, jw, machine_front, machine_models, self_drop, tag_add  # noqa: E402

NAME = "electric_furnace"


def front(hot):
    img = machine_front(NAME)
    d = ImageDraw.Draw(img)
    dark, mid, light, hi = (22, 24, 30), (62, 66, 76), (92, 98, 110), (140, 146, 158)
    d.rectangle([9, 9, 54, 42], fill=mid, outline=light)                       # puerta
    d.rectangle([13, 13, 50, 38], fill=(58, 20, 12) if hot else (16, 15, 17), outline=dark)
    for y in (17, 24, 31):                                                     # resistencias en zigzag
        pts = [(x, y + (3 if i % 2 else 0)) for i, x in enumerate(range(16, 49, 4))]
        if hot:
            d.line([(x, yy + 1) for x, yy in pts], fill=(190, 52, 20), width=3)
            d.line(pts, fill=(255, 176, 70))
        else:
            d.line(pts, fill=(104, 84, 76), width=2)
    d.rectangle([20, 45, 43, 47], fill=hi, outline=dark)                       # tirador
    d.rectangle([10, 49, 54, 58], fill=(40, 44, 52))
    for i in range(5):                                                         # rejilla
        d.rectangle([12 + i * 5, 51, 14 + i * 5, 57], fill=dark)
    d.ellipse([42, 50, 50, 58], fill=dark, outline=hi)                         # termostato
    d.line([(46, 54), (49, 51) if hot else (43, 51)], fill=(240, 90, 50) if hot else light)
    return img


def item(name, rows, colors):
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, k in enumerate(row):
            if k != ".":
                im.putpixel((x, y), colors[k] + (255,))
    im.save(T / f"item/{name}.png")
    jw(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"tecnocinetico:item/{name}"}})


COIL = ["................",
        "..ssssssssssss..",
        "..sddddddddddS..",
        "...o.o.o.o.o....",
        "..oOoOoOoOoOo...",
        "..oYoYoYoYoYo...",
        "..oYoYoYoYoYo...",
        "..oYoYoYoYoYo...",
        "..oYoYoYoYoYo...",
        "..oYoYoYoYoYo...",
        "..oOoOoOoOoOo...",
        "...o.o.o.o.o....",
        "..ssssssssssss..",
        "..sddddddddddS..",
        "....k......k....",
        "....k......k...."]
SLAB = ["................",
        "................",
        "...bbbbbbbbbbb..",
        "..bBBBBbBBBBbd..",
        "..bbbbbbbbbbbd..",
        "..gGgGgGgGgGgh..",
        "..GgGgGgGgGgGh..",
        "..gGgGgGgGgGgh..",
        "..GgGgGgGgGgGh..",
        "..lLLLLLLLLLlk..",
        "..llllllllllkk..",
        "..bBBbBBBBbBBd..",
        "..bbbbbbbbbbbd..",
        "...ddddddddddd..",
        "................",
        "................"]


def shaped(rid, pattern, key):
    jw(D / f"tecnocinetico/recipes/{rid}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
       "key": {k: {"item": v} for k, v in key.items()}, "result": {"item": f"tecnocinetico:{rid}", "count": 1}})


def main():
    front(False).save(T / f"block/{NAME}_front.png")
    front(True).save(T / f"block/{NAME}_front_on.png")
    machine_models(NAME)
    on = A / f"models/block/{NAME}_on.json"
    m = json.loads(on.read_text(encoding="utf-8"))
    m["textures"]["front"] += "_on"
    jw(on, m)
    self_drop(NAME)
    for tag in ("mineable/pickaxe", "needs_iron_tool"):
        tag_add(D / f"minecraft/tags/blocks/{tag}.json", [f"tecnocinetico:{NAME}"])
    item("furnace_coil", COIL, {"s": (150, 156, 168), "S": (92, 98, 110), "d": (92, 98, 110), "o": (146, 74, 34), "O": (214, 122, 62),
                                "Y": (255, 168, 84), "k": (54, 57, 64)})
    item("furnace_insulation", SLAB, {"b": (132, 66, 50), "B": (168, 90, 68), "d": (92, 44, 34), "g": (226, 208, 150), "G": (200, 178, 116),
                                      "h": (160, 138, 84), "l": (88, 94, 118), "L": (132, 140, 166), "k": (52, 56, 74)})
    mc, t = "minecraft:", "tecnocinetico:"
    shaped(NAME, ["IRI", "CFC", "IPI"], {"I": mc + "iron_ingot", "R": t + "resistor_330_ohm", "C": mc + "copper_ingot", "F": mc + "furnace",
                                         "P": t + "inercita_plate"})
    shaped("furnace_coil", ["CRC", "RPR", "CRC"], {"C": mc + "copper_ingot", "R": t + "resistor_330_ohm", "P": t + "inercita_plate"})
    shaped("furnace_insulation", ["BGB", "GLG", "BGB"], {"B": mc + "brick", "G": mc + "glass", "L": t + "lead_ingot"})
    print("ok: horno eléctrico")


if __name__ == "__main__":
    main()
