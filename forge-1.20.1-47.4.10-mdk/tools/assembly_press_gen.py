"""Prensa de Ensamblaje Cinético (tier 1, se golpea con el Martillo Cinético): textura de taller postapocalíptico.

Mismo modelo de 5 piezas (base, yunque, columna, cabezal y caja superior) con UV limpios a 1 px por unidad
sobre un atlas 64x64 pintado por cara. Tres estilos para elegir:
  scrap  - taller de chatarra: placas de acero usadas, poco óxido (el usuario: "descuidada pero no tan oxidada,
             si no parece frágil"), con parches soldados y franjas de peligro gastadas
  alloy  - Aleación Industrial restaurada: placas oscuras con remaches y latón, un cristal de cinetrita en el cabezal
  forge  - forja: hierro ennegrecido, yunque pulido por los golpes y cabezal tiznado de calor

python tools/assembly_press_gen.py preview      -> build/press_styles.png (los tres, sin tocar el mod)
python tools/assembly_press_gen.py <estilo>     -> escribe textura y modelo del bloque
"""
import json
import random
import subprocess
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/tecnocinetico"

# piezas: nombre, from, to
PARTS = [("base", [2, 0, 2], [14, 3, 14]), ("plate", [3, 3, 3], [13, 5, 13]), ("column", [4, 5, 6], [12, 10, 12]),
         ("ram", [3, 10, 0], [13, 13, 5]), ("housing", [1, 10, 5], [15, 16, 16])]
FACES = ("north", "south", "east", "west", "up", "down")


def dims(fr, to, face):
    w, h, d = to[0] - fr[0], to[1] - fr[1], to[2] - fr[2]
    return {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}[face]


STYLES = {
    "scrap": dict(steel=[(38, 36, 34), (58, 54, 50), (80, 74, 66), (108, 100, 90)], rust=[(96, 48, 24), (130, 70, 34), (164, 98, 52)],
                  trim=[(150, 120, 40), (196, 160, 60)], rustiness=0.012, patches=True, stripes=True, crystal=False, heat=False),
    "alloy": dict(steel=[(28, 30, 36), (44, 47, 55), (64, 68, 78), (92, 98, 110)], rust=[(84, 46, 26), (112, 62, 34), (140, 84, 48)],
                  trim=[(150, 112, 50), (204, 164, 84)], rustiness=0.015, patches=False, stripes=False, crystal=True, heat=False),
    "forge": dict(steel=[(22, 22, 24), (36, 36, 38), (54, 53, 54), (78, 76, 76)], rust=[(70, 40, 26), (96, 56, 34), (120, 72, 44)],
                  trim=[(120, 90, 50), (160, 120, 70)], rustiness=0.02, patches=False, stripes=True, crystal=False, heat=True),
}


def paint_face(img, x0, y0, w, h, part, face, st, rnd):
    S = st["steel"]

    def put(x, y, c):
        if 0 <= x < w and 0 <= y < h:
            img.putpixel((x0 + x, y0 + y), tuple(max(0, min(255, int(v))) for v in c) + (255,))

    # placa base con bisel y ruido
    for y in range(h):
        for x in range(w):
            c = S[1]
            if x == 0 or y == 0:
                c = S[2]
            if x == w - 1 or y == h - 1:
                c = S[0]
            n = rnd.uniform(-6, 6)
            c = tuple(v + n for v in c)
            if rnd.random() < st["rustiness"] * (1.6 if y > h * 0.6 else 1):
                c = rnd.choice(st["rust"])
            put(x, y, c)
    big = w >= 6 and h >= 5
    if part == "plate" and face == "up":            # yunque: centro pulido por los golpes, con abolladuras
        for y in range(2, h - 2):
            for x in range(2, w - 2):
                c = S[3] if (x + y) % 3 else S[2]
                put(x, y, tuple(v + rnd.uniform(-8, 8) + (14 if st["heat"] else 0) for v in c))
        for _ in range(5):
            dx, dy = rnd.randint(3, w - 4), rnd.randint(3, h - 4)
            put(dx, dy, S[1])
            put(dx + 1, dy, S[0])
        return
    if part == "ram" and face == "down":            # cara de golpe del cabezal
        for y in range(1, h - 1):
            for x in range(1, w - 1):
                put(x, y, tuple(v + rnd.uniform(-6, 6) for v in S[3]))
        return
    if st["stripes"] and part == "base" and face in ("north", "south", "east", "west"):
        Y = (200, 160, 40) if not st["heat"] else (170, 120, 40)
        for y in range(h):
            for x in range(w):
                if ((x + y) // 2) % 2 == 0 and rnd.random() > 0.25:
                    put(x, y, tuple(v + rnd.uniform(-14, 6) for v in Y))
        return
    if st["patches"] and big and rnd.random() < 0.8:  # parche soldado
        pw, ph = rnd.randint(3, max(3, w // 2)), rnd.randint(2, max(2, h // 2))
        px, py = rnd.randint(1, w - pw - 1), rnd.randint(1, h - ph - 1)
        tone = rnd.choice([S[2], S[3], (70, 78, 70)])          # parches de acero, no de óxido
        for y in range(py, py + ph):
            for x in range(px, px + pw):
                put(x, y, tuple(v + rnd.uniform(-5, 5) for v in tone))
        for x in range(px - 1, px + pw + 1):
            put(x, py - 1, (150, 140, 120))
            put(x, py + ph, (150, 140, 120))
    if not st["patches"] and part in ("housing", "base") and face in ("north", "south", "east", "west"):
        for x in range(w):                         # moldura de latón
            put(x, 1 if part == "housing" else h - 1, st["trim"][x % 2])
    # remaches en las esquinas, con un chorreón de óxido debajo
    if big:
        for rx, ry in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
            put(rx, ry, S[3])
            if ry == 1 and rnd.random() < st["rustiness"] * 4:
                for k in range(1, rnd.randint(2, max(2, min(4, h - 2)))):
                    put(rx, ry + k, st["rust"][0 if k > 1 else 1])
    # caja superior por delante: placa estampada y manómetro
    if part == "housing" and face == "north":
        for x in range(2, 7):
            for y in range(2, 5):
                put(x, y, st["trim"][0] if (x + y) % 4 else st["trim"][1])
        put(3, 3, S[0]); put(5, 3, S[0])
        for x, y in ((10, 2), (11, 2), (9, 3), (12, 3), (10, 4), (11, 4)):
            put(x, y, (200, 200, 190))
        put(10, 3, (200, 200, 190)); put(11, 3, (140, 30, 26))
    if part == "column" and face in ("north", "south"):
        for y in range(h):                          # tubos verticales
            for x in (1, 3, 6):
                put(x, y, S[2])
    if part == "ram" and face == "north" and st["crystal"]:
        for x, y in ((4, 1), (5, 1), (4, 0), (5, 2)):
            put(x, y, (70, 220, 235) if (x, y) != (5, 2) else (30, 140, 160))
    if st["heat"] and part == "ram":
        for y in range(h):
            for x in range(w):
                if y >= h - 1 and rnd.random() < .6:
                    put(x, y, (120, 60, 40))


def build(style, tex_ref):
    st = STYLES[style]
    rnd = random.Random(7)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    rects, x, y, row = {}, 0, 0, 0
    order = sorted(((p, f) for p, _, _ in PARTS for f in FACES),
                   key=lambda pf: -dims(*[q for q in PARTS if q[0] == pf[0]][0][1:], pf[1])[1])
    for p, f in order:
        fr, to = [q for q in PARTS if q[0] == p][0][1:]
        w, h = dims(fr, to, f)
        if x + w > 64:
            x, y, row = 0, y + row, 0
        rects[(p, f)] = (x, y, w, h)
        x, row = x + w, max(row, h)
    assert y + row <= 64, "no cabe el atlas"
    for (p, f), (x0, y0, w, h) in rects.items():
        paint_face(img, x0, y0, w, h, p, f, st, rnd)
    els = []
    for p, fr, to in PARTS:
        faces = {}
        for f in FACES:
            x0, y0, w, h = rects[(p, f)]
            faces[f] = {"uv": [x0 / 4, y0 / 4, (x0 + w) / 4, (y0 + h) / 4], "texture": "#0"}
        els.append({"from": fr, "to": to, "faces": faces})
    model = {"parent": "minecraft:block/block", "textures": {"0": tex_ref, "particle": tex_ref}, "elements": els}
    return img, model


def preview():
    tmp = ROOT / "build/press_prev"
    (tmp / "models/item").mkdir(parents=True, exist_ok=True)
    (tmp / "textures/block").mkdir(parents=True, exist_ok=True)
    names = []
    for s in STYLES:
        img, m = build(s, f"tecnocinetico:block/press_{s}")
        img.save(tmp / f"textures/block/press_{s}.png")
        (tmp / f"models/item/press_{s}.json").write_text(json.dumps(m), encoding="utf-8")
        names.append(f"press_{s}")
    subprocess.run([sys.executable, str(ROOT / "tools/render_model.py"), str(tmp), str(ROOT / "build/press_styles.png"), *names], check=True)


def write(style):
    img, m = build(style, "tecnocinetico:block/kinetic_assembly_press")
    img.save(A / "textures/block/kinetic_assembly_press.png")
    (A / "models/block/kinetic_assembly_press.json").write_text(json.dumps(m, indent=1), encoding="utf-8")
    print("escrito estilo", style)


if __name__ == "__main__":
    arg = sys.argv[1] if len(sys.argv) > 1 else "preview"
    preview() if arg == "preview" else write(arg)
