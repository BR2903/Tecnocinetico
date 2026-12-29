"""Envases de combustible vacíos, Combustible Improvisado y sus recetas; y huesos en el botín de los Lotes.
Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/fuel_containers_gen.py
Las cantidades (4 depósitos o 2 células por cubo) deben coincidir con item/custom/FuelContainers.java.
"""
import colorsys
import json
import random
from pathlib import Path
from PIL import Image

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
A, R = RES / "assets/tecnocinetico", RES / "data/tecnocinetico/recipes"
T = "tecnocinetico:"


def write(path, data):
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def recolor(src, dst, rule):
    im = Image.open(src).convert("RGBA")
    out = Image.new("RGBA", im.size)
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            n = rule(h, l, s) if a else None
            out.putpixel((x, y), tuple(int(max(0, min(1, v)) * 255) for v in n) + (a,) if n else (r, g, b, a))
    out.save(dst)


def flat(name):
    write(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{T}item/{name}"}})


def shapeless(rid, items, result, count):
    write(R / f"{rid}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                              "ingredients": [{"tag": i[1:]} if i[0] == "#" else {"item": i} for i in items],
                              "result": {"item": result, "count": count}})


def improvised():
    """Montoncito de carbón molido con motas de hueso."""
    r = random.Random(11)
    im = Image.new("RGBA", (16, 16))
    for y in range(5, 14):
        half = int((y - 4) * 0.75) + (1 if y > 8 else 0)
        for x in range(8 - half, 8 + half):
            edge = x == 8 - half or x == 7 + half or y == 13
            v = 18 if edge else r.choice((34, 42, 50, 62))
            c = (v, v, v + 4)
            if not edge and r.random() < 0.24:
                c = r.choice(((232, 228, 206), (206, 200, 174)))
            im.putpixel((x, y), c + (255,))
    for x, y, c in ((3, 12, (40, 40, 44)), (12, 11, (222, 216, 192)), (13, 13, (30, 30, 34))):
        im.putpixel((x, y), c + (255,))
    im.save(A / "textures/item/improvised_fuel.png")
    flat("improvised_fuel")


def main():
    # depósito vacío: el mismo bidón sin pintura roja y sin tapón
    gun = A / "textures/item/gun"
    recolor(gun / "fuel_canister.png", gun / "empty_fuel_canister.png",
            lambda h, l, s: (l * 1.15 + .12, l * 1.17 + .13, l * 1.2 + .15) if (h <= .04 or h >= .95) and s > .4 and l > .1 else None)
    m = json.loads((A / "models/item/fuel_canister.json").read_text(encoding="utf-8"))
    m["textures"] = {k: v.replace("fuel_canister", "empty_fuel_canister") for k, v in m["textures"].items()}
    m["elements"] = [e for e in m["elements"] if e["from"] != [7.4, 10.0, 7.4]]
    write(A / "models/item/empty_fuel_canister.json", m)
    # célula vacía: el cristal apagado
    recolor(A / "textures/item/kinetic_fuel_cell.png", A / "textures/item/empty_fuel_cell.png",
            lambda h, l, s: (l * .42, l * .46, l * .5) if .42 <= h <= .58 and s > .3 else None)
    flat("empty_fuel_cell")
    improvised()

    can, cell = T + "empty_fuel_canister", T + "empty_fuel_cell"
    write(R / "empty_fuel_canister.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" N ", "I I", " I "],
          "key": {"N": {"item": "minecraft:iron_nugget"}, "I": {"item": "minecraft:iron_ingot"}}, "result": {"item": can, "count": 2}})
    shapeless("empty_fuel_cell", ["minecraft:iron_ingot", "minecraft:copper_ingot"], cell, 2)
    shapeless("improvised_fuel", ["#minecraft:coals", "minecraft:bone_meal"], T + "improvised_fuel", 1)
    shapeless("fuel_canister", [can, T + "improvised_fuel", T + "improvised_fuel"], T + "fuel_canister", 1)
    for bucket, empty, full, rid, most in (("gasoline", can, "fuel_canister", "fuel_canister_from_gasoline", 4),
                                           ("kinetic_fuel", cell, "kinetic_fuel_cell", "kinetic_fuel_cell", 2),
                                           ("igneous_plasma", cell, "plasma_cell", "plasma_cell", 2)):
        for n in range(1, most + 1):
            shapeless(rid if n == most else f"{rid}_{n}", [f"{T}{bucket}_bucket"] + [empty] * n, T + full, n)

    # los Lotes sustituyen a los esqueletos en el Overworld: sin esto no había huesos
    loot = RES / "data/tecnocinetico/loot_tables/entities"
    looting = {"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}
    bones = {"corrupted_gunner": {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:bone", "weight": 1, "functions": [
                 {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}}, looting]}]},
             "corrupted": {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance_with_looting", "chance": 0.25, "looting_multiplier": 0.1}],
                           "entries": [{"type": "minecraft:item", "name": "minecraft:bone", "weight": 1}]}}
    for mob, pool in bones.items():
        d = json.loads((loot / f"{mob}.json").read_text(encoding="utf-8"))
        d["pools"] = [p for p in d["pools"] if p["entries"][0].get("name") != "minecraft:bone"] + [pool]
        write(loot / f"{mob}.json", d)
    print("ok: envases de combustible")


if __name__ == "__main__":
    main()
