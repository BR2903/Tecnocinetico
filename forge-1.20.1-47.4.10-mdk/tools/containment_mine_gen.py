"""Mina de Contención (arena del Supresor): conductos, compuerta, luz de emergencia, mando de la grúa, datos de mundo y
botín de sus cofres. Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/containment_mine_gen.py
El mando usa los modelos del cuadro de la perforadora (tools/nether_arena_gen.py). Vista previa de la estructura:
runGameTestServer y python tools/render_dump.py build/mina.png --cut=X,Z --maxy=N run/gametest_dump/containment_mine.txt
"""
import json
import math
import random
import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from boss_loot_gen import HEAVY, pool
from world_structures_gen import item

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
A, D = RES / "assets/tecnocinetico", RES / "data/tecnocinetico"
NS = "tecnocinetico:"
STEEL = [(38, 40, 46), (47, 50, 57), (57, 60, 68), (70, 74, 82)]


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def plate(seed):
    """Chapa oscura con el borde claro arriba y remaches: la base de las tres texturas."""
    r = random.Random(seed)
    im = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            k = 1 + (r.random() < 0.3) - (r.random() < 0.2)
            if x == 0 or y == 0:
                k = 3
            elif x == 15 or y == 15:
                k = 0
            im.putpixel((x, y), STEEL[k])
    for p in ((2, 2), (13, 2), (2, 13), (13, 13)):
        im.putpixel(p, (112, 116, 124))
    return im


COLORS = {"off": [(26, 28, 32), (34, 37, 42), (44, 48, 54)], "red": [(110, 20, 16), (190, 38, 28), (255, 96, 70)],
          "cyan": [(24, 96, 104), (60, 184, 190), (170, 246, 240)]}


def conduit(node, colors, k=1.0):
    im = plate(7)
    col = [tuple(int(v * k) for v in c) for c in colors]
    for y in range(16):
        for x in range(16):
            if node:
                d = max(abs(x - 7.5), abs(y - 7.5))
                c = col[2] if d < 1 else col[1] if d < 3 else col[0] if d < 4 else (20, 21, 24) if d < 5 else None
                if c is None and (abs(x - 7.5) < 3 or abs(y - 7.5) < 3):
                    e = min(abs(x - 7.5), abs(y - 7.5))
                    c = col[1] if e < 1 else col[0] if e < 2 else (20, 21, 24)
            else:                                                                        # a lo largo de X
                e = abs(y - 7.5)
                c = col[2] if e < 1 else col[1] if e < 2 else col[0] if e < 3 else (20, 21, 24) if e < 4 else None
                if c is not None and x % 8 in (0, 7) and e >= 1:
                    c = STEEL[2]                                                            # abrazaderas
            if c:
                im.putpixel((x, y), c)
    return im


def textures():
    out = A / "textures/block"
    for node in (False, True):
        name = "containment_conduit_" + ("node" if node else "line")
        for f in ("off", "red", "cyan"):
            conduit(node, COLORS[f]).save(out / f"{name}_{f}.png")
        frames = 8
        sheet = Image.new("RGB", (16, 16 * frames))
        for i in range(frames):
            sheet.paste(conduit(node, COLORS["red"], 0.45 + 0.55 * (0.5 + 0.5 * math.cos(2 * math.pi * i / frames))), (0, 16 * i))
        sheet.save(out / f"{name}_pulse.png")
        (out / f"{name}_pulse.png.mcmeta").write_text('{ "animation": { "frametime": 2, "interpolate": true } }\n', encoding="utf-8")
    side = plate(9)
    side.save(out / "containment_plate.png")
    hatch = plate(11)
    for y in range(3, 13):
        for x in range(3, 13):
            if x in (3, 12) or y in (3, 12):
                hatch.putpixel((x, y), (214, 164, 40) if (x + y) // 2 % 2 else (28, 28, 30))
    for y in range(6, 10):
        for x in range(6, 10):
            hatch.putpixel((x, y), (255, 96, 70) if 6 < x < 9 and 6 < y < 9 else (96, 18, 14))
    hatch.save(out / "containment_hatch.png")
    lamp = plate(13)
    for y in range(3, 13):
        for x in range(3, 13):
            d = max(abs(x - 7.5), abs(y - 7.5))
            c = (255, 150, 120) if d < 2 else (244, 70, 50) if d < 3.6 else (176, 32, 24)
            if x in (7, 8) and d > 2 or y in (7, 8) and d > 2:
                c = STEEL[1]                                                                # rejilla
            lamp.putpixel((x, y), c)
    lamp.save(out / "emergency_light.png")


def models():
    b = A / "models/block"
    for node in ("line", "node"):
        for f in ("off", "red", "pulse", "cyan"):
            write(b / f"containment_conduit_{node}_{f}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
                "top": f"{NS}block/containment_conduit_{node}_{f}", "bottom": NS + "block/containment_plate", "side": NS + "block/containment_plate"}})
    write(A / "blockstates/containment_conduit.json", {"variants": {
        f"flow={f},shape={s}": {"model": f"{NS}block/containment_conduit_{'node' if s == 'node' else 'line'}_{f}", **({"y": 90} if s == "z" else {})}
        for f in ("off", "red", "pulse", "cyan") for s in ("x", "z", "node")}})
    write(b / "containment_hatch.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": NS + "block/containment_hatch", "bottom": NS + "block/containment_hatch", "side": NS + "block/containment_plate"}})
    write(b / "containment_hatch_open.json", {"textures": {"particle": NS + "block/containment_plate"}, "elements": []})
    write(A / "blockstates/containment_hatch.json", {"variants": {"open=false": {"model": NS + "block/containment_hatch"},
                                                                   "open=true": {"model": NS + "block/containment_hatch_open"}}})
    write(b / "emergency_light.json", {"parent": "minecraft:block/cube_all", "textures": {"all": NS + "block/emergency_light"}})
    write(A / "blockstates/emergency_light.json", {"variants": {"": {"model": NS + "block/emergency_light"}}})
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    lamp = {"ready": "drill_panel", "moving": "drill_panel_on", "down": "drill_panel_off"}
    write(A / "blockstates/crane_panel.json", {"variants": {
        f"facing={f},lamp={k}": {"model": f"{NS}block/{m}", **({"y": y} if y else {})} for f, y in turn.items() for k, m in lamp.items()}})


def world():
    """Una por mundo: anillo de una sola estructura, más allá de todos los nodos de la red."""
    write(D / "worldgen/structure/containment_mine.json", {
        "type": NS + "containment_mine", "biomes": "#tecnocinetico:has_structure/node_farm", "step": "underground_structures",
        "spawn_overrides": {"monster": {"bounding_box": "piece", "spawns": []}}, "terrain_adaptation": "none"})
    write(D / "worldgen/structure_set/containment_mine.json", {
        "structures": [{"structure": NS + "containment_mine", "weight": 1}],
        "placement": {"type": "minecraft:concentric_rings", "distance": 46, "spread": 1, "count": 1,
                      "preferred_biomes": "#tecnocinetico:has_structure/node_farm_preferred", "salt": 91307005}})
    tag = RES / "data/minecraft/tags/blocks/climbable.json"
    if tag.exists():
        data = json.loads(tag.read_text(encoding="utf-8"))
        if NS + "containment_hatch" not in data["values"]:
            data["values"].append(NS + "containment_hatch")
    else:
        data = {"replace": False, "values": [NS + "containment_hatch"]}
    write(tag, data)


def loot():
    esc = lambda t: json.dumps(t, ensure_ascii=False)
    pages = ["Sujeto 01: responde al tratamiento. Los otros cuatro no llegaron a la segunda semana. Sus celdas se quedan abiertas, para que las vea.",
             "La coraza se alimenta de las cuatro anclas. Si se desvían tres, se abre.\n\nLa grúa lleva mineral de inercita: nada pesa más. Una vez se le soltó encima y tardó seis segundos en levantarse.",
             "Orden del Capataz: si cae, se arrastra por el túnel, se repara y se vuelve a encerrar.\n\nNo hay que buscar otro. No queda otro."]
    nbt = "{title:" + esc("Registro del Sujeto 01") + ",author:" + esc("Mina de Contención") + ",pages:[" + ",".join(
        esc(json.dumps({"text": p}, ensure_ascii=False)) for p in pages) + "]}"
    book = {"type": "minecraft:item", "name": "minecraft:written_book", "functions": [{"function": "minecraft:set_nbt", "tag": nbt}]}
    write(D / "loot_tables/chests/containment_mine.json", {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [book]},
        pool([item("inercita_plate", 7, 6, 12), item("titanium_ingot", 7, 6, 12), item("nullite_ingot", 6, 4, 8), item("uranium_ingot", 5, 4, 8),
              item("precision_mechanism", 5, 2, 5), item("kinetic_servo", 5, 2, 5), item("minecraft:diamond", 6, 5, 10),
              item("minecraft:netherite_scrap", 4, 2, 4)], 8, 11),
        pool(HEAVY, 2, 3),
        pool([item("core_processor", 1, 2, 4)])]})


if __name__ == "__main__":
    textures(); models(); world(); loot()
    print("ok: Mina de Contención")
