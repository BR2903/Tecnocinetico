"""Válvula de Refrigerante de la Fundición del Abismo: textura, 3 modelos (lista, abierta, vacía) y blockstate.
Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/coolant_valve_gen.py
El volante gira 45° al abrirla; el piloto es azul hielo con presión, blanco abierta y apagado vacía.
"""
import json
import random
from pathlib import Path
from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"
NS = "tecnocinetico:"


def texture():
    """32x32: placa (0,0 16x16), tubo (16,0 16x16), volante (0,16 16x16), pilotos (16,16), (20,16), (24,16) de 4x4."""
    r = random.Random(7)
    im = Image.new("RGBA", (32, 32))

    def px(x, y, c, n=5):
        d = r.randint(-n, n)
        im.putpixel((x, y), tuple(max(0, min(255, v + d)) for v in c) + (255,))

    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c = (38, 36, 38) if edge else (62, 59, 60)
            if (x in (2, 13)) and (y in (2, 13)):
                c = (128, 122, 116)                                        # tornillos
            elif (x in (3, 14)) and (y in (3, 14)):
                c = (34, 32, 34)
            elif y in (1,) or x in (1,):
                c = (84, 80, 80)
            elif r.random() < 0.06:
                c = (104, 62, 40)                                          # óxido
            px(x, y, c)
            band = [74, 98, 128, 146, 150, 142, 128, 114, 102, 92, 84, 76, 68, 60, 54, 48][x]
            c = (band, band + 4, band + 8)
            if y in (4, 11):
                c = tuple(v // 2 for v in c)                               # juntas
            px(16 + x, y, c, 3)
            v = 1.15 if y < 5 else 0.95 if y < 11 else 0.75
            c = (188 * v, 140 * v, 58 * v) if r.random() > 0.12 else (120, 84, 38)
            px(x, 16 + y, tuple(int(k) for k in c), 6)
    for i, (mid, out) in enumerate([((205, 236, 255), (120, 176, 226)), ((255, 255, 255), (214, 236, 250)), ((48, 54, 62), (30, 34, 40))]):
        for y in range(4):
            for x in range(4):
                px(16 + 4 * i + x, 16 + y, mid if 0 < x < 3 and 0 < y < 3 else out, 0)
    im.save(A / "textures/block/coolant_valve.png")


ORIGIN = {"plate": (0, 0), "pipe": (8, 0), "wheel": (0, 8)}                   # en unidades UV (16 = toda la textura)


def cube(a, b, mat, lamp=None, rot=0):
    size = [b[i] - a[i] for i in range(3)]
    dims = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
    faces = {}
    for f, (u, v) in dims.items():
        if lamp is not None:
            u0, v0, w, h = 8 + 2 * lamp, 8, 2, 2
        else:
            ox, oy = ORIGIN[mat]
            w, h = size[u] / 2, size[v] / 2                                  # 1 píxel de textura por unidad del modelo
            u0, v0 = ox + (a[0] / 2 if mat == "plate" and u == 0 and w < 8 else 0), oy
            if mat == "pipe" and u == 0:                                     # todo el degradado a lo ancho: tubo redondo
                w = 8
        faces[f] = {"uv": [round(k, 3) for k in (u0, v0, u0 + w, v0 + h)], "texture": "#t"}
    e = {"from": a, "to": b, "faces": faces}
    if rot:
        e["rotation"] = {"angle": rot, "axis": "z", "origin": [8, 8, 9.6]}
    return e


def model(state, name):
    turn = 45 if state == 1 else 0
    el = [cube([2, 1, 14], [14, 15, 16], "plate"),
          cube([6, 1.2, 11.4], [10, 14.8, 14.2], "pipe"),
          cube([5, 12.4, 10.8], [11, 14.2, 14.3], "plate"),
          cube([5, 1.8, 10.8], [11, 3.6, 14.3], "plate"),
          cube([5.4, 13.3, 5.3], [10.6, 16, 13.9], "plate"),                    # codo hasta la tubería, que va por el centro del bloque
          cube([7, 7, 8.6], [9, 9, 11.6], "wheel", rot=turn),
          cube([5.2, 11, 9.1], [10.8, 12.1, 10.1], "wheel", rot=turn),
          cube([5.2, 3.9, 9.1], [10.8, 5, 10.1], "wheel", rot=turn),
          cube([3.9, 5.2, 9.1], [5, 10.8, 10.1], "wheel", rot=turn),
          cube([11, 5.2, 9.1], [12.1, 10.8, 10.1], "wheel", rot=turn),
          cube([4.9, 7.5, 9.3], [11.1, 8.5, 9.9], "wheel", rot=turn),
          cube([7.5, 4.9, 9.35], [8.5, 11.1, 9.85], "wheel", rot=turn),
          # esquinas del volante (aro casi redondo)
          cube([4.6, 10.3, 9.15], [5.7, 11.4, 10.05], "wheel", rot=turn), cube([10.3, 10.3, 9.15], [11.4, 11.4, 10.05], "wheel", rot=turn),
          cube([4.6, 4.6, 9.15], [5.7, 5.7, 10.05], "wheel", rot=turn), cube([10.3, 4.6, 9.15], [11.4, 5.7, 10.05], "wheel", rot=turn),
          cube([11.8, 11.8, 12.6], [13.4, 13.4, 14.4], None, lamp=state)]
    (A / f"models/block/{name}.json").write_text(json.dumps({"parent": "minecraft:block/block", "ambientocclusion": False,
        "textures": {"t": NS + "block/coolant_valve", "particle": NS + "block/coolant_valve"}, "elements": el}, indent=1) + "\n", encoding="utf-8")


def main():
    texture()
    names = ["coolant_valve", "coolant_valve_open", "coolant_valve_empty"]
    for i, n in enumerate(names):
        model(i, n)
    var = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for p, n in zip(("ready", "open", "empty"), names):
            var[f"facing={f},pressure={p}"] = {"model": f"{NS}block/{n}", **({"y": y} if y else {})}
    (A / "blockstates/coolant_valve.json").write_text(json.dumps({"variants": var}, indent=1) + "\n", encoding="utf-8")
    print("ok: válvula de refrigerante")


if __name__ == "__main__":
    main()
