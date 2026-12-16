"""Estructuras del Overworld también en mundos normales (no "Postapocalíptico").

Las etiquetas data/tecnocinetico/tags/worldgen/biome/has_structure/*.json listan biomas del mod; en un mundo normal
esos biomas no existen y las estructuras (incluidas las arenas de los jefes) no aparecían. Este script lee
ModBiomes.VANILLA_TO_MOD (qué biomas vanilla sustituye cada bioma del mod) y añade a cada etiqueta los biomas vanilla
equivalentes, de modo que la estructura sale en el mismo tipo de terreno en los dos mundos.

Uso: python tools/vanilla_structure_tags.py   (idempotente; volver a ejecutarlo si cambia el mapa de biomas)
"""
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MOD_BIOMES = os.path.join(ROOT, "src", "main", "java", "com", "bryanamaya", "tecnocinetico", "worldgen", "ModBiomes.java")
TAGS = os.path.join(ROOT, "src", "main", "resources", "data", "tecnocinetico", "tags", "worldgen", "biome", "has_structure")


def vanilla_map():
    src = open(MOD_BIOMES, encoding="utf-8").read()
    consts = dict(re.findall(r'ResourceKey<Biome> (\w+) = key\("(\w+)"\)', src))
    block = src[src.index("static {"):]
    block = block[:block.index("\n    }")]
    out = {}
    for const, args in re.findall(r"map\((\w+),\s*([^;]*?)\);", block, re.S):
        vanilla = ["minecraft:" + b.lower() for b in re.findall(r"Biomes\.(\w+)", args)]
        out["tecnocinetico:" + consts[const]] = vanilla
    return out


def main():
    mapping = vanilla_map()
    for name in sorted(os.listdir(TAGS)):
        path = os.path.join(TAGS, name)
        data = json.load(open(path, encoding="utf-8"))
        values = data["values"]
        mod = [v for v in values if isinstance(v, str) and v.startswith("tecnocinetico:")]
        if not mod:
            continue                                        # End, Templo-Taller...: ya usan biomas vanilla
        wanted = list(values)
        for m in mod:
            for v in mapping.get(m, []):
                if v not in wanted:
                    wanted.append(v)
        if wanted != values:
            data["values"] = wanted
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, indent=2)
                f.write("\n")
        print(f"{name}: {len(mod)} del mod + {len(wanted) - len(values) if wanted != values else 0} vanilla nuevos")


if __name__ == "__main__":
    main()
