"""Revisa que cada objeto del mod tenga una forma de conseguirse que JEI o la guía enseñen.

Cuenta como "explicado": receta JSON, receta en código (prensa, ensambladores, máquinas), página de información de JEI,
paso de la guía (incluye "also") o botín. Los que no tienen nada salen en la lista, salvo los de IGNORE.

Uso: python tools/check_recipes.py      (sale con 1 si hay objetos sin explicar)
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "bryanamaya", "tecnocinetico")
CODE = ["block/entity/PressRecipes.java", "block/entity/AssemblerRecipes.java", "machine/MachineRecipes.java",
        "compat/jei/TecnocineticoJeiPlugin.java", "compat/jei/FluidMachineRecipeCategory.java"]
# solo creativo, antiguos (ya no se consiguen), piezas internas y bloques de las estructuras de la IA
IGNORE = re.compile(r"spawn_egg$|_egg$|^incomplete_|^(creative_energy_source|jetpack_fuel|propulsor_cell|core_missile|core_barrier|"
                    r"core_console|exo_frame_mk1|exo_frame_engineer_mk2|exo_frame_engineer_mk3|exo_frame_explorer_mk2|exo_frame_explorer_mk3|exo_frame_melee_mk2|exo_frame_melee_mk3|exo_frame_shooter_mk2|exo_frame_shooter_mk3|practice_dummy|network_node_core|antimatter_rifle|antimatter_ampoule|void_emitter|nullite_capsule|singularity_rifle|singularity_sphere|heavy_launcher|nuclear_missile|"
                    r"core_helmet|core_chestplate|core_leggings|core_boots)$")                    # tiers 4 y 5: sin receta hasta su dimensión


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def files(*parts):
    return glob.glob(os.path.join(RES, "data", "**", *parts, "**", "*.json"), recursive=True)


def main():
    lang = load(os.path.join(RES, "assets", "tecnocinetico", "lang", "es_es.json"))
    names = {m[1]: v for k, v in lang.items() if (m := re.fullmatch(r"(?:item|block)\.tecnocinetico\.([a-z0-9_]+)", k))}
    models = {os.path.basename(f)[:-5] for f in glob.glob(os.path.join(RES, "assets", "tecnocinetico", "models", "item", "*.json"))}
    known = set()
    for f in files("recipes"):
        d = load(f)
        known |= set(re.findall(r"tecnocinetico:([a-z0-9_]+)", json.dumps([d.get("result"), d.get("results")])))
    for f in files("loot_tables"):
        known |= set(re.findall(r'"name": "tecnocinetico:([a-z0-9_]+)"', json.dumps(load(f))))
    known |= {os.path.basename(f)[:-5] for f in files("loot_tables", "blocks")}     # bloques que se pican
    for f in CODE:
        with open(os.path.join(JAVA, f), encoding="utf-8") as h:
            text = h.read()
        known |= {m.lower() for m in re.findall(r"Mod(?:Items|Blocks)\.([A-Z0-9_]+)", text)}
        known |= {m.lower() + "_bucket" for m in re.findall(r"ModFluids\.([A-Z0-9_]+)", text)}
    for stage in load(os.path.join(RES, "assets", "tecnocinetico", "guide", "steps.json"))["stages"]:
        for step in stage["steps"]:
            known |= {i.split(":")[1] for i in step.get("jei", [])}
    missing = sorted(i for i in models & names.keys() if i not in known and not IGNORE.search(i))
    for i in missing:
        print(f"sin receta ni explicación: {i} ({names[i]})")
    print(f"{len(models & names.keys())} objetos revisados, {len(missing)} sin explicar")
    return 1 if missing else 0


if __name__ == "__main__":
    sys.exit(main())
