"""Arenas de los jefes del Nether: tubería de refrigerante, cuadro de mando y broca de la perforadora, pisón, y los
cofres con los partes escritos. Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/nether_arena_gen.py
La broca parece girar porque su espiral es una textura animada (casa entre las cuatro caras y entre tramos).
"""
import json
import random
from pathlib import Path
from PIL import Image

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
A, D = RES / "assets/tecnocinetico", RES / "data/tecnocinetico"
NS = "tecnocinetico:"
MATS = {"steel": (0, 0), "dark": (16, 0), "hazard": (32, 0), "rust": (48, 0), "chrome": (0, 16), "slab": (16, 16),
        "amber": (32, 16), "hot": (40, 16), "off": (48, 16), "gauge": (32, 24)}


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c) + (255,)


def machinery():
    r = random.Random(11)
    im = Image.new("RGBA", (64, 64))
    for mat, (ox, oy) in MATS.items():
        n = 8 if mat in ("amber", "hot", "off", "gauge") else 16
        for y in range(n):
            for x in range(n):
                d, edge = r.randint(-5, 5), x == 0 or y == 0
                c = {"steel": (96, 92, 88), "dark": (44, 42, 43), "rust": (112, 70, 44), "slab": (66, 62, 60)}.get(mat)
                if mat == "chrome":
                    k = [90, 130, 175, 205, 190, 160, 130, 105][x % 8]
                    c = (k, k, k + 4)
                elif mat == "hazard":
                    c = (190, 142, 44) if (x + y) // 4 % 2 else (36, 34, 34)
                elif mat in ("amber", "hot", "off"):
                    c = {"amber": (255, 186, 70), "hot": (255, 240, 200), "off": (58, 50, 44)}[mat]
                    d = 0 if 1 < x < 6 and 1 < y < 6 else -45
                    edge = False
                elif mat == "gauge":
                    c = (210, 202, 178)
                    if x in (0, 7) or y in (0, 7):
                        c = (50, 48, 48)
                    elif x == y and x > 2:
                        c = (170, 40, 30)
                    edge = False
                if edge:
                    d += 22
                if mat in ("steel", "slab", "dark") and r.random() < 0.07:
                    c = (104, 66, 42)
                im.putpixel((ox + x, oy + y), clamp(v + d for v in c))
    im.save(A / "textures/block/mine_machinery.png")


def auger():
    """16 cuadros de 16x16: hélice a 45° (sube un bloque por cara, así casa alrededor) con huecos transparentes."""
    r = random.Random(3)
    grain = [[r.randint(-8, 8) for _ in range(16)] for _ in range(16)]

    def frame(shift):
        im = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                k = (x + y + shift) % 16
                if k < 8:
                    v = [214, 188, 150, 128, 112, 98, 80, 58][k] + grain[(y + shift) % 16][x]
                    im.putpixel((x, y), clamp((v, v * 0.95, v * 0.88)))
        return im

    frame(0).save(A / "textures/block/drill_auger.png")
    sheet = Image.new("RGBA", (16, 16 * 8))
    for i in range(8):
        sheet.paste(frame(16 - i * 2), (0, 16 * i))
    sheet.save(A / "textures/block/drill_auger_on.png")
    (A / "textures/block/drill_auger_on.png.mcmeta").write_text('{ "animation": { "frametime": 1 } }\n', encoding="utf-8")


def pipe():
    r = random.Random(5)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = [58, 74, 96, 124, 150, 164, 156, 140, 124, 110, 98, 88, 78, 70, 62, 54][x]
            c = (k, k + 5, k + 10)
            if y in (0, 15):
                c = tuple(v * 0.55 for v in c)
            elif 6 <= y <= 8:
                c = (k * 0.95 + 40, k * 1.05 + 62, k * 1.05 + 80)                       # banda azul hielo: "refrigerante"
            im.putpixel((x, y), clamp(v + r.randint(-3, 3) for v in c))
    im.save(A / "textures/block/coolant_pipe.png")


def cube(a, b, mat, origin=None, angle=0, axis="z"):
    size = [b[i] - a[i] for i in range(3)]
    dims = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
    ox, oy = MATS[mat]
    lim = 8 if mat in ("amber", "hot", "off", "gauge") else 16
    faces = {}
    for f, (u, v) in dims.items():
        w, h = min(lim, size[u]), min(lim, size[v])
        if lim == 8:
            w = h = 8
        faces[f] = {"uv": [round(k / 4, 3) for k in (ox, oy, ox + w, oy + h)], "texture": "#t"}
    e = {"from": a, "to": b, "faces": faces}
    if angle:
        e["rotation"] = {"angle": angle, "axis": axis, "origin": origin or [8, 8, 8]}
    return e


def save(name, elements, textures, extra=None):
    m = {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": textures, "elements": elements}
    m.update(extra or {})
    (A / f"models/block/{name}.json").write_text(json.dumps(m, indent=1) + "\n", encoding="utf-8")


def machine(name, elements):
    save(name, elements, {"t": NS + "block/mine_machinery", "particle": NS + "block/mine_machinery"})


def panel(name, lamp, up):
    machine(name, [
        cube([1, 1, 13], [15, 15, 16], "dark"),
        cube([2, 2, 10], [14, 14, 13], "steel"),
        cube([2.6, 12, 9.6], [13.4, 13.4, 10.4], "hazard"),
        cube([3, 7.6, 9.5], [7, 11.4, 10.3], "gauge"),
        cube([9, 9.4, 9.4], [11, 11.4, 10.2], lamp), cube([11.6, 9.4, 9.4], [13.2, 11.4, 10.2], lamp),
        cube([8.6, 3, 9.4], [13, 8.4, 10.3], "dark"),                                   # hueco de la palanca
        cube([10.2, 5.2, 6.4], [11.4, 6.4, 10.1], "chrome", [10.8, 5.8, 10], 22.5 if up else -22.5, "x"),
        cube([9.6, 4.9, 5.0], [12, 6.7, 6.6], "hazard", [10.8, 5.8, 10], 22.5 if up else -22.5, "x"),
        cube([3, 3, 9.3], [4.6, 6.6, 10.2], "rust"), cube([5.4, 3, 9.3], [7, 6.6, 10.2], "rust"),
        cube([4, 14.4, 11], [6, 16, 12.6], "dark"), cube([10, 14.4, 11], [12, 16, 12.6], "dark")])    # cables hacia el motor


def tamper(name, low, lamp):
    y = 1.6 if low else 8.2
    machine(name, [
        cube([1, 0, 1], [15, 1.5, 3], "slab"), cube([1, 0, 13], [15, 1.5, 15], "slab"),
        cube([1, 0, 3], [3, 1.45, 13], "slab"), cube([13, 0, 3], [15, 1.45, 13], "slab"),
        cube([1.4, 1.5, 6.4], [3.6, 24, 9.6], "steel"), cube([12.4, 1.5, 6.4], [14.6, 24, 9.6], "steel"),
        cube([0.8, 24, 5.4], [15.2, 28, 10.6], "hazard"),
        cube([5, 19.5, 5], [11, 24.2, 11], "dark"),                                     # cilindro
        cube([6.8, y + 5, 6.8], [9.2, 21, 9.2], "chrome"),                              # vástago
        cube([3.8, y, 3.8], [12.2, y + 3.4, 12.2], "dark"),                             # maza
        cube([4.6, y + 3.4, 4.6], [11.4, y + 5.2, 11.4], "rust"),
        cube([6.6, 25, 4.6], [9.4, 27, 5.8], lamp)])


def drill(name, tip, on):
    skin = NS + ("block/drill_auger_on" if on else "block/drill_auger")

    def shell(r, y0, y1, tint_uv=(0, 16)):
        faces = {f: {"uv": [0, 16 - y1, 16, 16 - y0], "texture": "#s"} for f in ("north", "south", "east", "west")}
        return {"from": [8 - r, y0, 8 - r], "to": [8 + r, y1, 8 + r], "faces": faces}

    el = []
    core = {"steel": 3.2}
    if tip:
        el += [cube([4.8, 6, 4.8], [11.2, 16, 11.2], "dark"), cube([6.2, 0, 6.2], [9.8, 6, 9.8], "dark"),
               shell(6.4, 10, 16), shell(5.0, 5, 10), shell(3.4, 0, 5)]
    else:
        el += [cube([4.8, 0, 4.8], [11.2, 16, 11.2], "dark"), shell(6.4, 0, 16), shell(5.6, 0, 16)]
    save(name, el, {"t": NS + "block/mine_machinery", "s": skin, "particle": NS + "block/mine_machinery"}, {"render_type": "minecraft:cutout"})


def pipes():
    def arm(a, b, long_axis):
        faces = {}
        for f in ("north", "south", "east", "west", "up", "down"):
            faces[f] = {"uv": [0, 0, 16, 16], "texture": "#t"}
        return {"from": a, "to": b, "faces": faces}
    tex = {"t": NS + "block/coolant_pipe", "particle": NS + "block/coolant_pipe"}
    save("coolant_pipe_core", [arm([5, 5, 5], [11, 11, 11], None)], tex)
    a = arm([5.4, 0, 5.4], [10.6, 5, 10.6], "y")
    for f in ("up", "down"):
        a["faces"][f]["uv"] = [4, 4, 8, 8]
    save("coolant_pipe_arm", [a], tex)                                                   # hacia abajo; el blockstate la gira
    m = NS + "block/coolant_pipe_arm"
    parts = [{"apply": {"model": NS + "block/coolant_pipe_core"}}]
    for d, rot in (("down", {}), ("up", {"x": 180}), ("north", {"x": 270}), ("south", {"x": 90}), ("east", {"x": 270, "y": 90}), ("west", {"x": 90, "y": 90})):
        parts.append({"when": {d: "true"}, "apply": {"model": m, **rot}})
    (A / "blockstates/coolant_pipe.json").write_text(json.dumps({"multipart": parts}, indent=1) + "\n", encoding="utf-8")


def blockstates():
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    panel_v, tamper_v, auger_v = {}, {}, {}
    for f, y in turn.items():
        r = {"y": y} if y else {}
        for ph, m in (("ready", "drill_panel"), ("starting", "drill_panel_on"), ("running", "drill_panel_on"), ("spent", "drill_panel_off")):
            panel_v[f"facing={f},phase={ph}"] = {"model": f"{NS}block/{m}", **r}
        for ph in ("ready", "starting", "running", "spent"):
            for low in ("false", "true"):
                lamp = "_off" if ph == "spent" else "_on" if ph in ("starting", "running") else ""
                tamper_v[f"facing={f},low={low},phase={ph}"] = {"model": f"{NS}block/mine_tamper{'_low' if low == 'true' else ''}{lamp}", **r}
    for ph in ("ready", "starting", "running", "spent"):
        for low in ("false", "true"):
            on = "_on" if ph in ("starting", "running") else ""
            auger_v[f"low={low},phase={ph}"] = {"model": f"{NS}block/drill_auger{'_tip' if low == 'true' else ''}{on}"}
    for n, v in (("drill_panel", panel_v), ("mine_tamper", tamper_v), ("drill_auger", auger_v)):
        (A / f"blockstates/{n}.json").write_text(json.dumps({"variants": v}, indent=1) + "\n", encoding="utf-8")


from boss_loot_gen import nether_extra                          # módulo y materiales: son cofres de jefe


def loot(name, title, author, pages):
    esc = lambda t: json.dumps(t, ensure_ascii=False)
    tag = "{title:" + esc(title) + ",author:" + esc(author) + ",pages:[" + ",".join(esc(json.dumps({"text": p}, ensure_ascii=False)) for p in pages) + "]}"
    book = {"type": "minecraft:item", "name": "minecraft:written_book", "functions": [{"function": "minecraft:set_nbt", "tag": tag}]}
    table = {"type": "minecraft:chest", "pools": [{"rolls": 1, "entries": [book]},
             {"rolls": 1, "entries": [{"type": "minecraft:loot_table", "name": NS + "chests/infernal_supplies"}]}] + nether_extra()}
    (D / f"loot_tables/chests/{name}.json").write_text(json.dumps(table, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    machinery(); auger(); pipe(); pipes(); blockstates()
    for suffix, lamp in (("", "amber"), ("_on", "hot"), ("_off", "off")):
        panel("drill_panel" + suffix, lamp, suffix != "_on")
        tamper("mine_tamper" + suffix, False, lamp)
        tamper("mine_tamper_low" + suffix, True, lamp)
    for on in (False, True):
        drill("drill_auger" + ("_on" if on else ""), False, on)
        drill("drill_auger_tip" + ("_on" if on else ""), True, on)
    loot("foundry_supplies", "Parte de mantenimiento", "Turno de la Fundición", [
        "El horno andante se pone al rojo y no hay herramienta que le entre. Para eso están las válvulas: una en cada pilar, con el tanque de arriba dando presión.",
        "Procedimiento: esperar a que se ponga delante, abrir la válvula y apartarse. El frío le agrieta la coraza unos segundos. Después hay que esperar a que el tubo recupere presión.\n\nNo se queden en medio."])
    loot("excavation_supplies", "Último parte de turno", "Cuadrilla de la Excavación", [
        "Día 1. Algo vive debajo de la escoria. No tiene ojos. Cada vez que arrancamos la perforadora, viene.",
        "Día 3. Embistió la broca en marcha y se dejó una placa entera clavada en ella. Tardamos medio turno en soltarla.\n\nLos pisones también lo atraen. Agachados y callados, no nos encuentra.",
        "Día 4. Hoy no paramos la perforadora a tiempo. Nos vamos. La máquina se queda ahí, todavía funciona. Que nadie la encienda."])
    print("ok: arenas del Nether")


if __name__ == "__main__":
    main()
