"""Armas con animación por piezas en primera persona (estilo armas realistas, con brazos).

Cada arma se construye UNA vez por piezas, en el mismo sistema de coordenadas que su modelo de objeto (cañón hacia -Z,
eje del ánima en x=8): las piezas móviles se guardan aparte en `models/item/fp/<arma>_<pieza>.json` y el renderizador
de primera persona (`client/fp/FirstPersonGuns`) las mueve alrededor de los pivotes que se listan aquí (los mismos
números están en la clase de animación de cada arma). El modelo normal del objeto (tercera persona, inventario, suelo)
es la suma de las piezas en reposo, y su variante de recarga es la suma con las piezas en posición de recarga.

Uso (desde forge-1.20.1-47.4.10-mdk):
    python tools/fp_guns_gen.py            # escribe modelos y la textura item/gun/<arma>.png
    python tools/fp_guns_gen.py preview    # además, build/fp_guns.png con las piezas y el arma abierta
Después: python tools/check_models.py y, si cambió el tamaño, python tools/gui_fit.py <assets> "y-90;z25" revolver revolver_open
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gunkit  # noqa: E402
from gunkit import el, model  # noqa: E402

GUN_DISPLAY = {"thirdperson_righthand": {"translation": [0, -1.5, 0]}, "thirdperson_lefthand": {"translation": [0, -1.5, 0]},
               "firstperson_righthand": {"translation": [-1, 0, -3.25]}, "firstperson_lefthand": {"translation": [-0.5, 0, -3]},
               "ground": {"translation": [0, -2, 0], "scale": [0.5, 0.5, 0.5]},
               "fixed": {"rotation": [0, 90, 0], "scale": [0.6, 0.6, 0.6]}}
NONE_DISPLAY = {}


def box(x0, y0, z0, x1, y1, z1, mat, rot=None, front=None, side=None):
    return el([x0, y0, z0], [x1, y1, z1], mat, side=side, rot=rot, front=front)


def octo(cx, cy, z0, z1, r, mat, front=None):
    """Prisma octogonal a lo largo de Z (radio interior r): un cuadrado recto y otro girado 45° sobre su centro."""
    # Las cuatro barras no comparten plano en los extremos (si no, sus caras delantera y trasera parpadean: z-fighting).
    s = r
    h = s * math.tan(math.pi / 8)
    e = [0.0, 0.012, 0.024, 0.036]
    a = box(cx - s, cy - h, z0, cx + s, cy + h, z1, mat, front=front)
    b = box(cx - h, cy - s, z0 + e[1], cx + h, cy + s, z1 - e[1], mat, front=front)
    c = box(cx - s, cy - h, z0 + e[2], cx + s, cy + h, z1 - e[2], mat, front=front,
            rot={"axis": "z", "angle": 45, "origin": [cx, cy, (z0 + z1) / 2]})
    d = box(cx - h, cy - s, z0 + e[3], cx + h, cy + s, z1 - e[3], mat, front=front,
            rot={"axis": "z", "angle": 45, "origin": [cx, cy, (z0 + z1) / 2]})
    return [a, b, c, d]


def rot_z(elements, pivot, deg):
    """Gira piezas alrededor de un eje paralelo a Z (solo múltiplos de 90° para que las cajas sigan rectas)."""
    k = round(deg / 90) % 4
    if k == 0:
        return elements
    out = []
    px, py = pivot
    for e in elements:
        e2 = dict(e)
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        cx, cy = (x0 + x1) / 2 - px, (y0 + y1) / 2 - py
        w, h = x1 - x0, y1 - y0
        for _ in range(k):
            cx, cy, w, h = -cy, cx, h, w
        cx += px; cy += py
        e2["from"] = [round(cx - w / 2, 4), round(cy - h / 2, 4), z0]
        e2["to"] = [round(cx + w / 2, 4), round(cy + h / 2, 4), z1]
        if "rotation" in e:
            r = dict(e["rotation"])
            assert r["axis"] == "z", "rot_z solo admite piezas giradas sobre Z"
            ox, oy = r["origin"][0] - px, r["origin"][1] - py
            for _ in range(k):
                ox, oy = -oy, ox
            r["origin"] = [round(ox + px, 4), round(oy + py, 4), r["origin"][2]]
            e2["rotation"] = r
        # las caras cambian de lado: rotar también los materiales de los lados
        mats = dict(e["_mats"])
        for _ in range(k):
            mats["north"], mats["south"] = mats["north"], mats["south"]
            mats["east"], mats["up"], mats["west"], mats["down"] = mats["down"], mats["east"], mats["up"], mats["west"]
        e2["_mats"] = mats
        out.append(e2)
    return out


# ============================================================================ revólver
# Revólver clásico de seis tiros con tambor basculante (sale hacia la izquierda del tirador, -X).
REV = {
    "bore": (8.0, 12.6),            # eje del ánima
    "cyl": (8.0, 11.8),             # eje del tambor (la recámara de arriba queda alineada con el ánima)
    "chamber_r": 0.8,
    "cyl_z": (2.25, 5.35),
    "crane_pivot": (7.15, 10.55),   # bisagra del brazo del tambor (eje paralelo a Z)
    "hammer_pivot": (8.0, 12.05, 6.0),
    "trigger_pivot": (8.0, 10.3, 3.9),
    "muzzle": (8.0, 12.6, -5.0),
}
GRIP = {"axis": "x", "angle": -22.5, "origin": [8, 10.0, 5.6]}


def rev_frame():
    p = []
    bx, by = REV["bore"]
    p += octo(bx, by, -5.0, 1.7, 0.58, "steel_dark", front="black")            # cañón
    p.append(box(7.72, 12.95, -5.0, 8.28, 13.4, 1.7, "steel_dark"))           # banda superior ventilada
    for z in (-4.0, -2.6, -1.2, 0.2):
        p.append(box(7.68, 13.15, z, 8.32, 13.42, z + 0.5, "steel"))
    p.append(box(7.52, 11.3, -4.7, 8.48, 12.2, 1.7, "steel_dark"))            # funda de la varilla extractora
    p.append(box(7.86, 13.4, -4.95, 8.14, 14.05, -4.25, "steel_hi"))          # punto de mira (rampa)
    p.append(box(7.86, 13.4, -4.25, 8.14, 13.7, -3.9, "steel_dark"))
    # armazón alrededor del tambor
    p.append(box(7.32, 13.18, 1.6, 8.68, 13.72, 6.3, "steel_dark"))           # puente superior
    p.append(box(7.2, 10.45, 1.6, 8.8, 13.18, 2.2, "steel_dark"))             # frente del armazón
    p.append(box(7.2, 10.45, 5.4, 8.8, 13.18, 6.3, "steel_dark"))             # escudo trasero
    p.append(box(7.25, 9.95, 1.6, 8.75, 10.45, 6.3, "steel_dark"))            # base
    p.append(box(7.16, 11.0, 5.55, 7.2, 12.4, 6.1, "steel_hi"))               # pestillo del tambor (lado izq.)
    p.append(box(7.05, 11.3, 5.6, 7.18, 11.9, 6.25, "steel_hi"))
    p.append(box(7.4, 13.72, 5.55, 7.78, 14.0, 6.25, "steel_dark"))           # alza (muesca)
    p.append(box(8.22, 13.72, 5.55, 8.6, 14.0, 6.25, "steel_dark"))
    # guardamonte
    p.append(box(7.76, 8.7, 2.5, 8.24, 9.0, 5.4, "steel_dark"))
    p.append(box(7.76, 8.7, 2.3, 8.24, 9.95, 2.6, "steel_dark"))
    # empuñadura: armazón de acero y cachas de madera, inclinadas hacia atrás
    p.append(box(7.42, 6.6, 5.3, 8.58, 10.0, 5.75, "steel_dark", rot=GRIP))   # lomo delantero del armazón
    p.append(box(7.42, 9.3, 5.75, 8.58, 10.0, 7.0, "steel_dark", rot=GRIP))   # unión con el armazón
    p.append(box(7.1, 6.5, 5.6, 8.9, 9.3, 7.3, "wood", rot=GRIP))           # cachas
    p.append(box(7.2, 6.0, 5.7, 8.8, 6.5, 7.2, "wood_dark", rot=GRIP))       # culata redondeada
    p.append(box(7.06, 7.7, 6.2, 8.94, 8.0, 6.7, "steel_hi", rot=GRIP))       # tornillo de las cachas
    for y in (6.9, 8.5):                                                    # estrías de las cachas
        p.append(box(7.04, y, 5.75, 8.96, y + 0.16, 7.15, "wood_dark", rot=GRIP))
    return p


def rev_cylinder():
    p = []
    cx, cy = REV["cyl"]
    z0, z1 = REV["cyl_z"]
    p += octo(cx, cy, z0, z1, 1.35, "steel")
    for i in range(6):                                                    # estrías entre recámaras
        a = math.radians(90 + 30 + i * 60)
        x, y = cx + math.cos(a) * 1.22, cy + math.sin(a) * 1.22
        p.append(box(x - .16, y - .16, z0 + .5, x + .16, y + .16, z1 - .4, "steel_dark"))
    for i in range(6):                                                    # bocas de las recámaras
        a = math.radians(90 + i * 60)
        x, y = cx + math.cos(a) * REV["chamber_r"], cy + math.sin(a) * REV["chamber_r"]
        p.append(box(x - .26, y - .26, z0 - .03, x + .26, y + .26, z0 + .2, "black"))
        p.append(box(x - .26, y - .26, z1 - .2, x + .26, y + .26, z1 + .03, "black"))
    p.append(box(cx - .12, cy - .12, -3.0, cx + .12, cy + .12, z0, "steel_hi"))     # varilla extractora
    p.append(box(cx - .2, cy - .2, -3.3, cx + .2, cy + .2, -3.0, "steel_hi"))
    p.append(box(cx - .35, cy - .35, z1, cx + .35, cy + .35, z1 + .06, "steel_hi"))  # estrella extractora
    return p


def rev_crane():
    cx, cy = REV["cyl"]
    hx, hy = REV["crane_pivot"]
    return [box(hx - .15, hy - .15, 1.75, cx + .2, hy + .35, 2.22, "steel_dark"),           # brazo
            box(hx - .15, hy - .15, 1.75, hx + .35, cy + .2, 2.22, "steel_dark"),
            box(hx - .2, hy - .2, 1.7, hx + .2, hy + .2, 2.3, "steel_hi")]                  # bisagra


def rev_hammer():
    return [box(7.66, 11.85, 5.75, 8.34, 13.45, 6.35, "steel_dark"),
            box(7.62, 13.2, 6.1, 8.38, 13.85, 7.05, "steel_dark"),
            box(7.6, 13.65, 6.55, 8.4, 13.95, 7.25, "steel_hi")]                            # espuela estriada


def rev_trigger():
    return [box(7.8, 9.35, 3.55, 8.2, 10.4, 3.95, "steel_hi"),
            box(7.8, 9.05, 3.8, 8.2, 9.45, 4.25, "steel_hi")]


def rev_round():
    """Una bala en la recámara de arriba (la animación la gira a las demás o la lleva en la mano)."""
    bx, by = REV["bore"]
    z0, z1 = REV["cyl_z"]
    return [box(bx - .22, by - .22, z0 + .1, bx + .22, by + .22, z1, "brass"),
            box(bx - .27, by - .27, z1, bx + .27, by + .27, z1 + .12, "brass"),
            box(bx - .16, by - .16, z0 - .25, bx + .16, by + .16, z0 + .1, "copper")]


REV_OPEN_DEG = 90


def revolver():
    frame, cyl, crane, hammer, trigger = rev_frame(), rev_cylinder(), rev_crane(), rev_hammer(), rev_trigger()
    for name, parts in (("frame", frame), ("cylinder", cyl), ("crane", crane), ("hammer", hammer),
                        ("trigger", trigger), ("round", rev_round())):
        model(f"fp/revolver_{name}", parts, NONE_DISPLAY, group="revolver")
    pivot = REV["crane_pivot"]
    swung = rot_z(cyl + crane, pivot, REV_OPEN_DEG)
    model("revolver_open", frame + hammer + trigger + swung, GUN_DISPLAY, group="revolver")
    model("revolver", frame + hammer + trigger + cyl + crane, GUN_DISPLAY,
          [{"predicate": {"tecnocinetico:reload": 1}, "model": "tecnocinetico:item/revolver_open"}], group="revolver")


if __name__ == "__main__":
    revolver()
    gunkit.flush()
    print("ok: revólver por piezas")
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        import subprocess
        root = Path(__file__).resolve().parent.parent
        subprocess.run([sys.executable, str(root / "tools/render_model.py"), str(root / "src/main/resources/assets/tecnocinetico"),
                        str(root / "build/fp_guns.png"), "revolver", "revolver_open", "revolver@gui"], check=True)
