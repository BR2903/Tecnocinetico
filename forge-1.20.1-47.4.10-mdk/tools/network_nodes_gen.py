"""Nodos principales de la red del Capataz (lore/CapatazNetwork): estructuras node_*, sus structure_set en anillos
concéntricos (posición fija por semilla, como las fortalezas), etiquetas de biomas y el bloque Núcleo de la Red.

Uso (desde forge-1.20.1-47.4.10-mdk/tools):  python network_nodes_gen.py
Ejecuta después vanilla_structure_tags.py (lo hace este script) para añadir los biomas vanilla a las etiquetas.

Los anillos de Minecraft usan el mismo ángulo para todos los conjuntos y un radio proporcional a "distance": con
distancias distintas los nodos quedan en un mismo rayo desde (0, 0), separados (producción ~350-670 bloques,
datos ~600-1200 y a 120°, antena ~900-1700, granja ~1200-2300, astillero ~1500-2850); "preferred_biomes" los mueve hasta 112 bloques
hacia un bioma de tierra. Las estructuras aceptan cualquier bioma del Overworld para no perder un nodo; si aun así
no se genera (agua), CapatazNetwork lo da por perdido al cargar el chunk.
"""
import json
import subprocess
import sys
from pathlib import Path
from PIL import Image
from world_structures_gen import write, DATA, NS, rl, biome_tag, structure

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/tecnocinetico"
LAND = ["scrap_meadows", "overgrown_ruins", "industrial_jungle", "dead_megacity", "ash_taiga", "coolant_swamp",
        "extraction_scars", "vitrified_desert", "fractured_lands", "antenna_peaks", "ruined_tundra"]
ANY = LAND + ["scrap_coast", "polluted_river", "debris_sea", "deep_debris_sea", "frozen_debris_sea"]
NODES = [  # id, tipo, extra, paso, adaptación, distance, count, spread, preferidos
    ("node_production", "ai_installation", {}, "surface_structures", "none", 8, 1, 1, LAND),
    ("node_data", "overworld_site", {"site": 1, "node": True}, "surface_structures", "beard_thin", 14, 3, 3, LAND),
    ("node_relay", "overworld_site", {"site": 0, "node": True}, "surface_structures", "none", 20, 1, 1,
     ["antenna_peaks", "fractured_lands", "ruined_tundra", "ash_taiga"]),
    ("node_shipyard", "sunken_shipyard", {"node": True}, "surface_structures", "none", 34, 1, 1,      # si cae en tierra excava su dársena
     ["debris_sea", "deep_debris_sea", "frozen_debris_sea"]),
    ("node_farm", "overworld_site", {"site": 3, "node": True}, "underground_structures", "none", 27, 1, 1, LAND),
]

SALT = {"node_production": 91307000, "node_data": 91307001, "node_relay": 91307002, "node_farm": 91307003, "node_shipyard": 91307004}

NETHER = [  # id, site (InfernalSiteStructure), distance, estructuras normales que se apartan (una zona de exclusión cada una)
    ("node_foundry", 0, 8, ["abyss_foundry", "cooling_depot"]),
    ("node_excavation", 1, 15, ["slag_excavation", "infernal_watchpost"]),
]


def nether():
    """Dos nodos en el Nether: ~350-670 y ~650-1270 bloques de Nether desde (0, 0). Se generan siempre (node: true)."""
    for i, (name, site, dist, apart) in enumerate(NETHER):
        write(DATA / NS / "worldgen/structure" / f"{name}.json", {
            "type": rl("infernal_site"), "biomes": "#minecraft:is_nether", "step": "surface_structures",
            "spawn_overrides": {}, "terrain_adaptation": "none", "site": site, "node": True})
        write(DATA / NS / "worldgen/structure_set" / f"{name}.json", {
            "structures": [{"structure": rl(name), "weight": 1}],
            "placement": {"type": "minecraft:concentric_rings", "distance": dist, "spread": 1, "count": 1,
                          "preferred_biomes": "#minecraft:is_nether", "salt": 91307010 + i}})
        for other in apart:
            path = DATA / NS / "worldgen/structure_set" / f"{other}.json"
            data = json.loads(path.read_text(encoding="utf-8"))
            data["placement"]["exclusion_zone"] = {"other_set": rl(name), "chunk_count": 7}
            write(path, data)


def main():
    nether()
    # copias normales del Astillero Sumergido, en mar abierto
    structure("sunken_shipyard", "sunken_shipyard", ["debris_sea", "deep_debris_sea"], {}, 40, 14, 74121005, adaptation="none")
    for own, other, chunks in (("sunken_shipyard", "node_shipyard", 8), ("sunken_city", "sunken_shipyard", 5)):      # sin pisarse
        path = DATA / NS / "worldgen/structure_set" / f"{own}.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        data["placement"]["exclusion_zone"] = {"other_set": rl(other), "chunk_count": chunks}
        write(path, data)
    for i, (name, stype, extra, step, adapt, dist, count, spread, pref) in enumerate(NODES):
        biome_tag(name, ANY)
        biome_tag(name + "_preferred", pref)
        write(DATA / NS / "worldgen/structure" / f"{name}.json", {
            "type": rl(stype), "biomes": f"#{rl('has_structure/' + name)}", "step": step,
            "spawn_overrides": {}, "terrain_adaptation": adapt, **extra})
        write(DATA / NS / "worldgen/structure_set" / f"{name}.json", {
            "structures": [{"structure": rl(name), "weight": 1}],
            "placement": {"type": "minecraft:concentric_rings", "distance": dist, "spread": spread, "count": count,
                          "preferred_biomes": f"#{rl('has_structure/' + name + '_preferred')}", "salt": SALT[name]}})
    # Núcleo de la Red: bloque de grafito con un núcleo de cristal rojo (LED del Capataz), sin botín
    tex = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c = (30, 31, 35) if edge else (46, 48, 54) if (x + y) % 5 else (40, 42, 47)
            if 4 <= x <= 11 and 4 <= y <= 11:
                d = max(abs(x - 7.5), abs(y - 7.5))
                c = (255, 90, 60) if d < 1.5 else (215, 40, 28) if d < 2.6 else (120, 18, 14) if d < 3.6 else (24, 25, 28)
            if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
                c = (150, 154, 160)
            tex.putpixel((x, y), c + (255,))
    tex.save(ASSETS / "textures/block/network_node_core.png")
    write(ASSETS / "blockstates/network_node_core.json", {"variants": {"": {"model": "tecnocinetico:block/network_node_core"}}})
    write(ASSETS / "models/block/network_node_core.json", {"parent": "minecraft:block/cube_all",
                                                          "textures": {"all": "tecnocinetico:block/network_node_core"}})
    write(ASSETS / "models/item/network_node_core.json", {"parent": "tecnocinetico:block/network_node_core"})
    subprocess.run([sys.executable, str(ROOT / "tools/vanilla_structure_tags.py")], check=True, stdout=subprocess.DEVNULL)
    print("ok: nodos de la red")


if __name__ == "__main__":
    main()
