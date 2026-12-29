"""Armas de fuego sin cinetrita y munición industrial con Create (decisiones del usuario, 2026-12-18).

- Las armas de fuego son mecánicas: Mecanismo de Disparo + Cañón (hierro) en tier 1, Cañón Reforzado (inercita) en
  tier 2, titanio desde el tier 3 (el tier 3 está en AssemblerRecipes.java). La cinetrita queda para la munición
  cinética y las armas de energía (Rifle de Riel, Cañón de Impulso, Arco Voltaico, hoja y martillo).
- Munición: a mano rinde poco (recetas existentes); el Fabricador de Munición, el doble; Create (ensamblaje
  secuencial), el triple. Pólvora en el mezclador de Create y azufre moliendo carbón.

Escribe: texturas y modelos de las piezas nuevas, modelos de la munición a medio montar, recetas de mesa de las
armas y piezas, recetas de Create y nombres (es_es / en_us + sync_lang).
Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/firearms_gen.py
"""
import json
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw

MOD = Path(__file__).resolve().parent.parent / "src/main/resources"
A = MOD / "assets/tecnocinetico"
R = MOD / "data/tecnocinetico/recipes"
T = "tecnocinetico:"


def jw(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# ------------------------------------------------------------------ texturas (32 x 32, arte plano)
OUT = (20, 20, 22, 255)
STEEL = [(52, 56, 62, 255), (86, 92, 100, 255), (128, 134, 142, 255), (176, 182, 190, 255), (214, 218, 224, 255)]
COPPER = [(120, 64, 40, 255), (176, 100, 62, 255), (222, 146, 96, 255)]
INER = [(40, 46, 60, 255), (64, 72, 90, 255), (88, 98, 120, 255), (118, 130, 154, 255)]


def tube(img, x0, y0, x1, y1, ramp, half=2.6, t0=0.0, t1=1.0):
    """Tubo en diagonal píxel a píxel: sombreado según la distancia al eje (luz arriba-izquierda) y contorno."""
    import math
    px = img.load()
    dx, dy = x1 - x0, y1 - y0
    L = math.hypot(dx, dy)
    ux, uy = dx / L, dy / L
    nx, ny = -uy, ux                                                           # normal (hacia abajo-derecha)
    for y in range(img.height):
        for x in range(img.width):
            rx, ry = x + 0.5 - x0, y + 0.5 - y0
            t = (rx * ux + ry * uy) / L
            s = rx * nx + ry * ny
            if t < t0 - 0.02 or t > t1 + 0.02:
                continue
            if abs(s) <= half:
                k = int((s + half) / (2 * half) * len(ramp))
                px[x, y] = ramp[::-1][min(k, len(ramp) - 1)]
            elif abs(s) <= half + 1.0:
                px[x, y] = OUT


def firing_mechanism():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # armazón del grupo de disparo
    d.rectangle([4, 9, 27, 19], fill=OUT)
    d.rectangle([5, 10, 26, 18], fill=STEEL[1])
    d.rectangle([5, 10, 26, 12], fill=STEEL[2])
    d.line([(5, 10), (26, 10)], fill=STEEL[3])
    d.line([(5, 18), (26, 18)], fill=STEEL[0])
    # ventana con el muelle
    d.rectangle([7, 14, 17, 17], fill=OUT)
    for x in range(8, 17):
        d.point((x, 15), fill=STEEL[4] if x % 2 else STEEL[2])
        d.point((x, 16), fill=STEEL[2] if x % 2 else STEEL[4])
    # martillo
    d.rectangle([5, 4, 9, 9], fill=OUT)
    d.rectangle([6, 5, 8, 9], fill=STEEL[3])
    d.point((6, 5), fill=STEEL[4])
    # pasadores de cobre
    for x in (20, 23):
        d.rectangle([x, 13, x + 1, 14], fill=COPPER[1])
        d.point((x, 13), fill=COPPER[2])
    # guardamonte (U) y gatillo curvo
    d.rectangle([13, 19, 24, 26], fill=OUT)
    d.rectangle([14, 19, 23, 25], fill=(0, 0, 0, 0))
    d.line([(14, 25), (23, 25)], fill=STEEL[2])
    d.line([(14, 19), (14, 25)], fill=STEEL[2])
    d.line([(23, 19), (23, 25)], fill=STEEL[1])
    for (x, y) in ((17, 19), (17, 20), (18, 21), (18, 22), (19, 23)):
        d.point((x, y), fill=STEEL[3])
        d.point((x + 1, y), fill=OUT)
    return img


def gun_barrel(reinforced=False):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    tube(img, 6, 26, 27, 5, STEEL, half=2.4, t0=0.0, t1=0.97)
    # boca: corona más ancha con el ánima oscura
    tube(img, 6, 26, 27, 5, [STEEL[1], STEEL[2], STEEL[3], STEEL[2]], half=3.4, t0=0.86, t1=1.0)
    d.point((26, 5), fill=(10, 10, 12, 255))
    d.point((27, 6), fill=(10, 10, 12, 255))
    # recámara cuadrada
    d.rectangle([2, 23, 9, 30], fill=OUT)
    d.rectangle([3, 24, 8, 29], fill=STEEL[2])
    d.line([(3, 24), (8, 24)], fill=STEEL[4])
    d.line([(3, 24), (3, 29)], fill=STEEL[3])
    d.line([(4, 29), (8, 29)], fill=STEEL[0])
    if reinforced:
        # dos manguitos de inercita remachados alrededor del tubo
        for t0, t1 in ((0.30, 0.44), (0.56, 0.70)):
            tube(img, 6, 26, 27, 5, INER, half=3.6, t0=t0, t1=t1)
        for (x, y) in ((11, 20), (17, 14)):
            d.point((x, y), fill=STEEL[4])
    return img


def textures():
    tex = A / "textures/item"
    firing_mechanism().save(tex / "firing_mechanism.png")
    gun_barrel().save(tex / "gun_barrel.png")
    gun_barrel(True).save(tex / "reinforced_barrel.png")
    for name in ("firing_mechanism", "gun_barrel", "reinforced_barrel"):
        jw(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": T + "item/" + name}})
    # la munición a medio montar se ve como la terminada
    for name, done in (("incomplete_round", "standard_round"), ("incomplete_rifle_round", "rifle_round"),
                       ("incomplete_shell", "shotgun_shell")):
        jw(A / f"models/item/{name}.json", {"parent": T + "item/" + done})


def preview():
    names = ["firing_mechanism", "gun_barrel", "reinforced_barrel"]
    sheet = Image.new("RGBA", (len(names) * 268, 268), (34, 39, 45, 255))
    for i, n in enumerate(names):
        im = Image.open(A / f"textures/item/{n}.png").convert("RGBA").resize((256, 256), Image.NEAREST)
        sheet.alpha_composite(im, (i * 268 + 6, 6))
    out = MOD.parent.parent.parent / "build/firearms/piezas.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)
    return out


# ------------------------------------------------------------------ recetas de mesa
def ing(x):
    return {"tag": x[1:]} if x.startswith("#") else {"item": x if ":" in x else T + x}


def shaped(name, pattern, key, result, count=1, category="equipment"):
    jw(R / f"{name}.json", {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
                            "key": {k: ing(v) for k, v in key.items()}, "result": {"item": T + result, "count": count}})


def shapeless(name, items, result, count=1, category="misc"):
    jw(R / f"{name}.json", {"type": "minecraft:crafting_shapeless", "category": category,
                            "ingredients": [ing(i) for i in items], "result": {"item": T + result, "count": count}})


IRON, COPPER_I, PLANKS = "minecraft:iron_ingot", "minecraft:copper_ingot", "#minecraft:planks"


def firearm_recipes():
    # piezas
    shaped("firing_mechanism", [" N ", "ICI", " N "], {"N": "minecraft:iron_nugget", "I": IRON, "C": COPPER_I},
           "firing_mechanism", 2, "misc")
    shaped("gun_barrel", ["  I", " I ", "N  "], {"I": IRON, "N": "minecraft:iron_nugget"}, "gun_barrel", 1, "misc")
    shapeless("reinforced_barrel", ["gun_barrel", "inercita_plate", "inercita_plate"], "reinforced_barrel")
    # tier 1: hierro, cobre, madera, chatarra
    shaped("kinetic_pistol", ["IIB", "PF "], {"I": IRON, "B": "gun_barrel", "F": "firing_mechanism", "P": PLANKS},
           "kinetic_pistol")
    shaped("revolver", ["IIB", "SF ", "P  "], {"I": IRON, "B": "gun_barrel", "S": "scrap_metal", "F": "firing_mechanism",
                                               "P": PLANKS}, "revolver")
    shaped("bolt_rifle", ["IBB", "DFT", "D  "], {"I": IRON, "B": "gun_barrel", "D": "#minecraft:planks", "F": "firing_mechanism",
                                                 "T": "minecraft:tripwire_hook"}, "bolt_rifle")
    # tier 2: + inercita (placas y cañón reforzado)
    shaped("pump_shotgun", ["IRL", "PF ", "P  "], {"I": IRON, "R": "reinforced_barrel", "L": "inercita_plate",
                                                   "P": PLANKS, "F": "firing_mechanism"}, "pump_shotgun")
    shaped("semi_rifle", ["IIR", "PFL", "P  "], {"I": IRON, "R": "reinforced_barrel", "L": "inercita_plate",
                                                 "P": PLANKS, "F": "firing_mechanism"}, "semi_rifle")
    shaped("kinetic_smg", ["IRL", "FF ", "I  "], {"I": IRON, "R": "reinforced_barrel", "L": "inercita_plate",
                                                  "F": "firing_mechanism"}, "kinetic_smg")
    shaped("light_machine_gun", ["IIR", "LFR", "I F"], {"I": IRON, "R": "reinforced_barrel", "L": "inercita_plate",
                                                        "F": "firing_mechanism"}, "light_machine_gun")
    shaped("kinetic_sniper", ["S  ", "IRR", "LFP"], {"S": "minecraft:spyglass", "I": IRON, "R": "reinforced_barrel",
                                                     "L": "inercita_plate", "F": "firing_mechanism", "P": PLANKS},
           "kinetic_sniper")
    shaped("flamethrower", ["ICT", "IFL", "I  "], {"I": IRON, "C": COPPER_I, "T": "minecraft:flint_and_steel",
                                                   "F": "firing_mechanism", "L": "inercita_plate"}, "flamethrower")


# ------------------------------------------------------------------ Create
def create_recipes():
    C = R / "create"

    def cond():
        return [{"type": "forge:mod_loaded", "modid": "create"}]

    def deploy(inc, what):
        return {"type": "create:deploying", "ingredients": [{"item": T + inc}, ing(what)], "results": [{"item": T + inc}]}

    def press(inc):
        return {"type": "create:pressing", "ingredients": [{"item": T + inc}], "results": [{"item": T + inc}]}

    def assembly(name, base, inc, steps, result, count):
        jw(C / f"{name}.json", {"conditions": cond(), "type": "create:sequenced_assembly", "ingredient": ing(base),
                                "transitionalItem": {"item": T + inc},
                                "sequence": [deploy(inc, s) if s != "press" else press(inc) for s in steps],
                                "results": [{"item": T + result, "count": count}], "loops": 1})

    LEAD, GP, SHARD = "#forge:nuggets/lead", "minecraft:gunpowder", "cinetrite_shard"
    SHEET = "#forge:plates/copper"                                              # la Chapa de Cobre de Create
    # 1 chapa de cobre + pólvora + plomo -> 3 paquetes (18 balas); a mano 6, en el Fabricador 12 con más plomo.
    # Cinéticas: 2 fragmentos -> 3 paquetes (a mano 2 fragmentos por paquete; en el Fabricador 1,5).
    assembly("standard_round", SHEET, "incomplete_round", [GP, LEAD, "press"], "standard_round", 3)
    assembly("kinetic_round", SHEET, "incomplete_round", [GP, SHARD, SHARD, LEAD, "press"], "kinetic_round", 3)
    assembly("rifle_round", SHEET, "incomplete_rifle_round", [GP, LEAD, LEAD, "press"], "rifle_round", 3)
    assembly("kinetic_rifle_round", SHEET, "incomplete_rifle_round", [GP, SHARD, SHARD, LEAD, LEAD, "press"], "kinetic_rifle_round", 3)
    assembly("shotgun_shell", "minecraft:paper", "incomplete_shell", [GP, LEAD, LEAD, "press"], "shotgun_shell", 3)
    assembly("kinetic_shotgun_shell", "minecraft:paper", "incomplete_shell", [GP, SHARD, SHARD, LEAD, LEAD, "press"],
             "kinetic_shotgun_shell", 3)
    # pólvora negra en el mezclador (a mano salen 4) y azufre moliendo carbón
    jw(C / "gunpowder_mixing.json", {"conditions": cond(), "type": "create:mixing",
                                     "ingredients": [{"tag": "minecraft:coals"}, ing("sulfur_dust"), ing("sulfur_dust"),
                                                     {"item": "minecraft:bone_meal"}],
                                     "results": [{"item": "minecraft:gunpowder", "count": 6}]})
    # Sustituye a la de Create (carbón -> tinte negro): con dos recetas para el mismo objeto ganaba siempre la suya.
    # Va en un paquete aparte por encima de los mods (compat/CreateDataPack).
    mill = MOD / "datapacks/create_overrides/data/create/recipes/milling"
    mill.mkdir(parents=True, exist_ok=True)
    jw(mill / "coal.json", {"conditions": cond(), "type": "create:milling",
                            "ingredients": [{"item": "minecraft:coal"}], "processingTime": 150,
                            "results": [{"item": T + "sulfur_dust"}, {"item": T + "sulfur_dust", "chance": 0.25},
                                        {"item": "minecraft:black_dye"}, {"item": "minecraft:gray_dye", "chance": 0.1}]})


# ------------------------------------------------------------------ nombres
LANG = {
    "es_es": {
        "item.tecnocinetico.firing_mechanism": "Mecanismo de Disparo",
        "item.tecnocinetico.gun_barrel": "Cañón de Arma",
        "item.tecnocinetico.reinforced_barrel": "Cañón Reforzado",
        "item.tecnocinetico.incomplete_round": "Bala a Medio Montar",
        "item.tecnocinetico.incomplete_rifle_round": "Bala de Rifle a Medio Montar",
        "item.tecnocinetico.incomplete_shell": "Cartucho a Medio Montar",
        "item.tecnocinetico.kinetic_pistol": "Pistola",
        "item.tecnocinetico.kinetic_smg": "Subfusil",
        "item.tecnocinetico.kinetic_sniper": "Rifle de Francotirador",
        "key.tecnocinetico.reload": "Recargar",
        "gui.tecnocinetico.bench.weapon_slot": "Coloca aquí la Pistola",
        "jei.tecnocinetico.bench_info": "Los módulos se montan en el Banco de Armas Cinético: coloca la Pistola en su ranura y pon cada módulo en la suya (mira, cargador, cañón o brocal). Saca un módulo de su ranura para desmontarlo y recuperarlo.",
    },
    "en_us": {
        "item.tecnocinetico.firing_mechanism": "Firing Mechanism",
        "item.tecnocinetico.gun_barrel": "Gun Barrel",
        "item.tecnocinetico.reinforced_barrel": "Reinforced Barrel",
        "item.tecnocinetico.incomplete_round": "Incomplete Round",
        "item.tecnocinetico.incomplete_rifle_round": "Incomplete Rifle Round",
        "item.tecnocinetico.incomplete_shell": "Incomplete Shell",
        "item.tecnocinetico.kinetic_pistol": "Pistol",
        "item.tecnocinetico.kinetic_smg": "Submachine Gun",
        "item.tecnocinetico.kinetic_sniper": "Sniper Rifle",
        "key.tecnocinetico.reload": "Reload",
        "gui.tecnocinetico.bench.weapon_slot": "Place the Pistol here",
        "jei.tecnocinetico.bench_info": "Modules are fitted at the Kinetic Weapon Bench: put the Pistol in its slot and each module in its own slot (sight, magazine, barrel or magwell). Take a module out of its slot to remove it and get it back.",
    },
}


def lang():
    for code, entries in LANG.items():
        p = A / f"lang/{code}.json"
        data = json.loads(p.read_text(encoding="utf-8"))
        data.update(entries)
        p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    subprocess.run([sys.executable, str(Path(__file__).parent / "sync_lang.py")], check=True)


def main():
    textures()
    firearm_recipes()
    create_recipes()
    lang()
    print("ok: armas de fuego y munición con Create ->", preview())


if __name__ == "__main__":
    main()
