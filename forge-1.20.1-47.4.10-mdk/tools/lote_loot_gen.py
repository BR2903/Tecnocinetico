"""Botín del Armazón y del Luchador de Lote.   Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/lote_loot_gen.py"""
import json
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/data/tecnocinetico/loot_tables/entities"


def pool(item, lo=1, hi=1, chance=None, looting=0.1, player=False, more=False):
    entry = {"type": "minecraft:item", "name": item}
    fn = []
    if (lo, hi) != (1, 1):
        fn.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if more:
        fn.append({"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}})
    if fn:
        entry["functions"] = fn
    p = {"rolls": 1, "entries": [entry]}
    c = [{"condition": "minecraft:killed_by_player"}] if player else []
    if chance is not None:
        c.append({"condition": "minecraft:random_chance_with_looting", "chance": chance, "looting_multiplier": looting})
    if c:
        p["conditions"] = c
    return p


def write(name, *pools):
    (OUT / f"{name}.json").write_text(json.dumps({"type": "minecraft:entity", "pools": list(pools)}, indent=2) + "\n", encoding="utf-8")


M, T = "minecraft:", "tecnocinetico:"
write("corrupted_frame", pool(M + "bone", 1, 3, more=True), pool(T + "scrap_metal", chance=0.45), pool(M + "iron_nugget", 1, 3, chance=0.4),
      pool(T + "cinetrite_shard", chance=0.05, looting=0.02, player=True))
write("corrupted_brawler", pool(M + "rotten_flesh", 0, 1, more=True), pool(T + "scrap_metal", 1, 2, chance=0.6), pool(T + "patched_canvas", chance=0.5),
      pool(T + "cinetrite_shard", 1, 2, chance=0.07, looting=0.02, player=True))
print("ok: botín de Armazón y Luchador")
