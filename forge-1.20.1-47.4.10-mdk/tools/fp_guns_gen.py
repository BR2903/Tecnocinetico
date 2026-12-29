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


def move(elements, dx, dy, dz):
    """Desplaza piezas (y los orígenes de sus giros)."""
    out = []
    for e in elements:
        e = dict(e)
        e["from"] = [round(e["from"][0] + dx, 4), round(e["from"][1] + dy, 4), round(e["from"][2] + dz, 4)]
        e["to"] = [round(e["to"][0] + dx, 4), round(e["to"][1] + dy, 4), round(e["to"][2] + dz, 4)]
        if "rotation" in e:
            r = dict(e["rotation"]); o = r["origin"]; r["origin"] = [o[0] + dx, o[1] + dy, o[2] + dz]; e["rotation"] = r
        out.append(e)
    return out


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


# ============================================================================ escopeta de caño
# Escopeta clásica de dos cañones paralelos que bascula sobre una bisagra (los cañones bajan para recargar).
# Módulos (máscara local): 1 = choke (bocas de cobre), 2 = recortada, 4 = cargador rápido (canana en la culata).
SG = {
    "bores": (8.58, 7.42),          # ánima derecha (primer cartucho) e izquierda; eje a y=13.15
    "bore_y": 13.15,
    "front": -12.6, "front_sawed": -4.8, "breech": 3.0,
    "hinge": (8.0, 11.95, 3.1),     # bisagra (eje X)
    "choke": 0.6,
    "shell_z": (0.3, 3.1),          # cartucho en la recámara (culote de latón a ras de la recámara)
}
SG_OPEN_ITEM = -22.5                # el modelo de objeto abierto (las rotaciones de JSON van de 22,5 en 22,5)


def sg_barrels(sawed):
    front = SG["front_sawed"] if sawed else SG["front"]
    y, br = SG["bore_y"], SG["breech"]
    p = []
    for x in SG["bores"]:
        p += octo(x, y, front, br, 0.56, "steel_dark", front="black")
    p.append(box(7.82, 13.55, front + .2, 8.18, 13.85, br, "steel_dark"))        # banda superior
    p.append(box(7.9, 13.85, front + .3, 8.1, 14.1, front + .6, "brass"))         # punto de mira (perla)
    p.append(box(7.82, 12.48, front + .2, 8.18, 12.78, br, "steel_dark"))         # banda inferior
    p.append(box(7.5, 11.7, 1.2, 8.5, 12.6, br, "steel_dark"))                    # gancho de la bisagra
    # guardamanos de madera
    p.append(box(7.0, 11.72, -3.4, 9.0, 12.72, 1.6, "wood"))
    p.append(box(7.12, 11.84, -3.75, 8.88, 12.6, -3.4, "wood_dark"))
    p.append(box(7.3, 11.52, 0.4, 8.7, 11.72, 1.6, "steel"))
    if sawed:                                                                    # corte a sierra en bruto
        for x in SG["bores"]:
            p.append(box(x - .6, y - .6, front - .05, x + .6, y + .6, front + .25, "steel", front="black"))
    return p


def sg_choke(sawed):
    front = (SG["front_sawed"] if sawed else SG["front"])
    p = []
    for x in SG["bores"]:
        p += octo(x, SG["bore_y"], front - SG["choke"], front + .3, 0.63, "copper", front="black")
    return p


def sg_frame():
    p = []
    br = SG["breech"]
    p.append(box(6.95, 11.0, br, 9.05, 13.4, 6.6, "steel"))                      # cajón de mecanismos
    for x in SG["bores"]:                                                       # percutores en la recámara
        p.append(box(x - .14, SG["bore_y"] - .14, br - .04, x + .14, SG["bore_y"] + .14, br, "steel_hi"))
    p.append(box(7.6, 13.4, 4.2, 8.4, 13.65, 8.4, "steel_dark"))                 # lengüeta superior
    p.append(box(7.85, 13.65, 5.4, 8.15, 13.9, 7.4, "steel_dark"))               # palanca de apertura
    p.append(box(8.1, 13.65, 6.9, 8.95, 13.85, 7.4, "steel_dark"))
    p.append(box(7.88, 13.65, 7.8, 8.12, 13.8, 8.2, "steel_hi"))                  # seguro
    p.append(box(7.6, 10.6, 4.0, 8.4, 11.0, 8.6, "steel_dark"))                  # placa de gatillos
    p.append(box(7.75, 9.4, 4.4, 8.25, 9.7, 8.0, "steel_dark"))                  # guardamonte
    p.append(box(7.75, 9.4, 4.2, 8.25, 10.6, 4.5, "steel_dark"))
    p.append(box(7.75, 9.4, 7.9, 8.25, 10.6, 8.2, "steel_dark"))
    # culata de madera con empuñadura de pistola
    p.append(box(7.25, 10.4, 6.6, 8.75, 12.9, 10.2, "wood"))                     # garganta
    p.append(box(7.3, 8.5, 8.4, 8.7, 10.6, 10.2, "wood", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.4, 9.3]}))
    p.append(box(7.32, 8.2, 8.5, 8.68, 8.5, 10.1, "steel_dark", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.4, 9.3]}))
    p.append(box(7.08, 10.0, 10.2, 8.92, 12.75, 14.6, "wood"))                   # caña
    p.append(box(7.0, 8.7, 14.6, 9.0, 12.65, 19.2, "wood"))                      # culata
    p.append(box(7.04, 8.4, 15.0, 8.96, 8.7, 19.2, "wood_dark"))
    p.append(box(6.95, 8.4, 19.2, 9.05, 12.75, 19.6, "rubber"))                  # cantonera
    for z in (11.0, 12.4):                                                       # tiras de cinta (arreglo de taller)
        p.append(box(7.02, 9.98, z, 8.98, 12.78, z + .4, "tape"))
    return p


def sg_loader():
    p = [box(6.55, 9.5, 14.8, 6.98, 12.3, 18.6, "leather")]
    for z in (15.1, 16.3, 17.5):
        p.append(box(6.05, 9.9, z, 6.55, 12.0, z + .8, "shell_red"))
        p.append(box(6.03, 9.65, z - .02, 6.57, 9.9, z + .82, "brass"))
    return p


def sg_trigger(z):
    return [box(7.82, 9.85, z, 8.18, 10.6, z + .32, "steel_hi"),
            box(7.82, 9.75, z + .2, 8.18, 10.0, z + .5, "steel_hi")]


def sg_shell():
    x, y = SG["bores"][0], SG["bore_y"]
    z0, z1 = SG["shell_z"]
    return [box(x - .44, y - .44, z0, x + .44, y + .44, z1 - .3, "shell_red"),
            box(x - .47, y - .47, z1 - .3, x + .47, y + .47, z1, "brass")]


def hinge_x(elements, pivot, deg):
    """Basculado del modelo de objeto: rotación de JSON alrededor de la bisagra (las piezas ya giradas en Z se quitan)."""
    out = []
    for e in elements:
        if "rotation" in e:
            continue
        e2 = dict(e)
        e2["rotation"] = {"axis": "x", "angle": deg, "origin": list(pivot)}
        out.append(e2)
    return out


def pipe_shotgun():
    frame, loader = sg_frame(), sg_loader()
    parts = {"frame": frame, "loader": loader, "barrels_long": sg_barrels(False), "barrels_short": sg_barrels(True),
             "choke": sg_choke(False), "trigger_front": sg_trigger(5.0), "trigger_rear": sg_trigger(6.1),
             "shell": sg_shell()}
    for name, els in parts.items():
        model(f"fp/pipe_shotgun_{name}", els, NONE_DISPLAY, group="pipe_shotgun")
    overrides = []
    for m in range(8):
        name = "pipe_shotgun" if m == 0 else f"pipe_shotgun_m{m}"
        fixed = frame + parts["trigger_front"] + parts["trigger_rear"] + (loader if m & 4 else [])
        moving = sg_barrels(bool(m & 2)) + (sg_choke(bool(m & 2)) if m & 1 else [])
        model(f"{name}_open", fixed + hinge_x(moving, SG["hinge"], SG_OPEN_ITEM), GUN_DISPLAY, group="pipe_shotgun")
        if m:
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_open"})
        if m:
            model(name, fixed + moving, GUN_DISPLAY, group="pipe_shotgun")
    m0 = frame + parts["trigger_front"] + parts["trigger_rear"] + sg_barrels(False)
    model("pipe_shotgun", m0, GUN_DISPLAY, overrides, group="pipe_shotgun")


# ============================================================================ rifle de cerrojo
# Rifle militar clásico de cerrojo con culata entera de madera. El cerrojo gira sobre su eje (palanca abajo a la
# derecha = cerrado) y se desliza hacia atrás. Módulos: 1 = mira telescópica, 2 = cerrojo pulido (latón),
# 4 = cañón de inercita con freno de boca (boca en -16 en vez de -15.5).
BR = {
    "bore": (8.0, 13.0),
    "front": -15.5, "front_heavy": -16.0,
    "bolt_axis": (8.0, 13.3),       # eje del cerrojo (giro en Z) y recorrido hacia +Z
    "bolt_open_deg": 62, "bolt_travel": 3.4,
}


def br_frame():
    p = []
    bx, by = BR["bore"]
    p += octo(bx, by, 2.4, 9.2, 0.62, "steel")                                    # cajón de mecanismos
    p.append(box(8.5, 12.75, 5.3, 8.66, 13.55, 8.3, "black"))                     # ventana de expulsión (derecha)
    p.append(box(7.65, 13.55, 0.2, 8.35, 13.85, 1.8, "steel_dark"))               # alza
    p.append(box(7.65, 13.85, 1.3, 7.9, 14.3, 1.8, "steel_dark"))
    p.append(box(8.1, 13.85, 1.3, 8.35, 14.3, 1.8, "steel_dark"))
    # culata entera de madera
    p.append(box(7.1, 11.4, -9.4, 8.9, 12.75, 2.4, "wood"))                      # guardamanos inferior
    p.append(box(7.42, 13.3, -6.2, 8.58, 13.7, 1.6, "wood_dark"))                 # guardamanos superior
    p.append(box(7.2, 11.55, -9.9, 8.8, 13.0, -9.4, "steel_dark"))               # tapa de boca de la culata
    for z in (-8.6, -4.4):                                                       # abrazaderas
        p.append(box(7.04, 11.32, z, 8.96, 13.78, z + .45, "steel_dark"))
    p.append(box(7.1, 11.0, 2.4, 8.9, 12.75, 10.2, "wood"))                      # caja bajo el mecanismo
    p.append(box(7.6, 10.55, 4.0, 8.4, 11.0, 7.6, "steel_dark"))                 # chapa del depósito
    p.append(box(7.75, 9.5, 7.6, 8.25, 9.8, 10.2, "steel_dark"))                 # guardamonte
    p.append(box(7.75, 9.5, 7.4, 8.25, 11.0, 7.7, "steel_dark"))
    p.append(box(7.75, 9.5, 10.0, 8.25, 11.0, 10.3, "steel_dark"))
    p.append(box(7.84, 9.9, 8.5, 8.16, 11.0, 8.85, "steel_hi"))                   # gatillo
    p.append(box(7.25, 10.4, 10.2, 8.75, 12.7, 13.2, "wood"))                    # garganta
    p.append(box(7.1, 9.6, 13.2, 8.9, 12.65, 17.0, "wood"))                      # culata
    p.append(box(7.0, 8.7, 17.0, 9.0, 12.55, 22.6, "wood"))
    p.append(box(7.04, 8.4, 18.0, 8.96, 8.7, 22.6, "wood_dark"))
    p.append(box(6.95, 8.35, 22.6, 9.05, 12.6, 23.0, "steel_dark"))               # cantonera
    p.append(box(7.6, 9.0, 18.4, 8.4, 9.25, 19.2, "steel"))                       # anilla de la correa
    p.append(box(7.6, 11.15, -7.0, 8.4, 11.4, -6.2, "steel"))
    return p


def br_barrel(heavy):
    bx, by = BR["bore"]
    front = BR["front_heavy"] if heavy else BR["front"]
    mat = "inercita" if heavy else "steel_dark"
    p = octo(bx, by, BR["front"], 2.4, 0.44 if not heavy else 0.5, mat, front="black")
    p.append(box(7.88, 13.4, -15.1, 8.12, 14.3, -14.6, "steel_dark"))             # punto de mira
    p.append(box(7.6, 13.35, -15.2, 7.72, 14.35, -14.5, "steel_dark"))            # túnel del punto
    p.append(box(8.28, 13.35, -15.2, 8.4, 14.35, -14.5, "steel_dark"))
    if heavy:                                                                    # freno de boca
        p += octo(bx, by, front, BR["front"] + .9, 0.62, "steel_hi", front="black")
        for z in (front + .25, front + .75):
            p.append(box(7.3, 12.9, z, 8.7, 13.1, z + .25, "black"))
    return p


def br_bolt(polished):
    ax, ay = BR["bolt_axis"]
    mat = "brass" if polished else "steel_hi"
    # radio .3: con .32 su cara de arriba coincidía con la del cajón (13.62) y parpadeaba
    p = octo(ax, ay, 5.2, 10.6, 0.3, mat)                                       # cuerpo del cerrojo
    p.append(box(ax - .42, ay - .42, 10.6, ax + .42, ay + .42, 11.6, "steel_dark"))   # pieza de montar
    p.append(box(ax - .14, ay + .32, 10.9, ax + .14, ay + .55, 11.5, "steel_dark"))
    # palanca hacia abajo a la derecha (cerrado) y bola
    p.append(box(ax, ay - .14, 9.55, ax + 1.75, ay + .14, 9.95, mat,
                 rot={"axis": "z", "angle": -45, "origin": [ax, ay, 9.75]}))
    k = 1.75 * math.cos(math.radians(45))
    p.append(box(ax + k - .3, ay - k - .3, 9.45, ax + k + .3, ay - k + .3, 10.05, mat))
    return p


def br_scope():
    p = []
    p += octo(8.0, 15.0, 1.2, 7.6, 0.5, "steel_dark")
    p += octo(8.0, 15.0, -0.4, 1.2, 0.72, "steel_dark", front="glass")           # objetivo
    p += octo(8.0, 15.0, 7.6, 9.0, 0.66, "steel_dark")                           # ocular
    p.append(box(7.7, 15.4, 3.8, 8.3, 15.75, 4.6, "steel"))                       # torreta
    p.append(box(8.35, 14.7, 3.8, 8.7, 15.3, 4.6, "steel"))
    for z in (2.2, 6.2):                                                         # anillas y bases
        p.append(box(7.35, 14.35, z, 8.65, 15.6, z + .6, "steel"))
        p.append(box(7.6, 13.55, z, 8.4, 14.35, z + .6, "steel_dark"))
    return p


def br_round():
    bx, by = BR["bore"]
    return [box(bx - .24, by - .24, 4.2, bx + .24, by + .24, 6.9, "brass"),
            box(bx - .17, by - .17, 3.4, bx + .17, by + .17, 4.2, "copper")]


def bolt_rifle():
    parts = {"frame": br_frame(), "barrel": br_barrel(False), "barrel_heavy": br_barrel(True),
             "bolt": br_bolt(False), "bolt_polished": br_bolt(True), "scope": br_scope(), "round": br_round()}
    for name, els in parts.items():
        model(f"fp/bolt_rifle_{name}", els, NONE_DISPLAY, group="bolt_rifle")

    def back(els):
        out = []
        for e in els:
            e2 = dict(e)
            e2["from"] = [e["from"][0], e["from"][1], round(e["from"][2] + BR["bolt_travel"], 4)]
            e2["to"] = [e["to"][0], e["to"][1], round(e["to"][2] + BR["bolt_travel"], 4)]
            if "rotation" in e:
                r = dict(e["rotation"]); r["origin"] = [r["origin"][0], r["origin"][1], r["origin"][2] + BR["bolt_travel"]]
                e2["rotation"] = r
            out.append(e2)
        return out

    overrides = []
    for m in range(8):
        name = "bolt_rifle" if m == 0 else f"bolt_rifle_m{m}"
        fixed = parts["frame"] + br_barrel(bool(m & 4)) + (parts["scope"] if m & 1 else [])
        bolt = br_bolt(bool(m & 2))
        model(f"{name}_bolt", fixed + back(bolt), GUN_DISPLAY, group="bolt_rifle")
        if m:
            model(name, fixed + bolt, GUN_DISPLAY, group="bolt_rifle")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_bolt"})
    model("bolt_rifle", parts["frame"] + parts["barrel"] + parts["bolt"], GUN_DISPLAY, overrides, group="bolt_rifle")


# ============================================================================ escopeta de corredera
# Escopeta de corredera clásica (tier 2): cajón de inercita, cañón con banda ventilada, depósito tubular, corredera
# estriada que va hacia atrás (PS["pump_travel"]) y culata sintética. Módulos: 1 choke, 2 recortada, 4 cargador rápido
# (portacartuchos en el lado izquierdo del cajón). Bocas: -12.8 / recortada -4.6 / -0.7 con choke.
PS = {
    "bore": (8.0, 13.0), "front": -12.8, "front_sawed": -4.6, "choke": 0.7,
    "mag_y": 11.75, "pump_z": (-4.2, -0.6), "pump_travel": 2.5,
    "port_z": (3.4, 6.2),                 # ventana de expulsión (derecha)
    "load_z": (3.0, 7.0),                 # boca de carga (abajo)
    "shell_len": 2.4, "shell_r": 0.4,
}


def ps_frame():
    p = []
    p.append(box(7.3, 11.2, 2.0, 8.7, 13.8, 9.0, "inercita"))                    # cajón
    p.append(box(7.42, 13.8, 2.6, 8.58, 13.95, 8.6, "steel_dark"))               # lomo
    p.append(box(7.6, 13.95, 7.6, 8.4, 14.15, 8.2, "steel_dark"))                # alza de muesca
    z0, z1 = PS["port_z"]
    p.append(box(8.7, 12.4, z0, 8.74, 13.5, z1, "black"))                       # ventana de expulsión
    l0, l1 = PS["load_z"]
    p.append(box(7.5, 11.16, l0, 8.5, 11.2, l1, "black"))                       # boca de carga
    p.append(box(7.6, 10.95, l0 + .3, 8.4, 11.2, l0 + .6, "steel_hi"))            # elevador
    p.append(box(8.72, 12.0, 3.0, 8.82, 12.3, 3.8, "steel_hi"))                  # botón de desbloqueo
    p.append(box(7.75, 9.6, 7.2, 8.25, 9.9, 10.0, "steel_dark"))                 # guardamonte
    p.append(box(7.75, 9.6, 7.0, 8.25, 11.2, 7.3, "steel_dark"))
    p.append(box(7.75, 9.6, 9.8, 8.25, 11.2, 10.1, "steel_dark"))
    p.append(box(7.84, 9.95, 8.3, 8.16, 11.2, 8.65, "steel_hi"))                  # gatillo
    p.append(box(7.7, 11.6, 8.9, 8.3, 11.9, 9.3, "steel_hi"))                    # seguro
    # culata sintética con empuñadura recta
    p.append(box(7.3, 10.6, 9.0, 8.7, 13.4, 10.0, "graphite"))
    p.append(box(7.3, 10.3, 10.0, 8.7, 12.8, 13.2, "graphite"))                  # garganta
    p.append(box(7.15, 9.4, 13.2, 8.85, 12.75, 17.0, "graphite"))
    p.append(box(7.05, 8.5, 17.0, 8.95, 12.65, 21.6, "graphite"))
    for z in (10.8, 11.6, 12.4):                                                 # picado de la garganta
        p.append(box(7.26, 10.5, z, 8.74, 12.2, z + .4, "rubber"))
    p.append(box(6.95, 8.4, 21.6, 9.05, 12.75, 22.4, "rubber"))                  # cantonera de goma
    p.append(box(7.6, 8.9, 19.0, 8.4, 9.15, 19.8, "steel"))                      # anilla de la correa
    return p


def ps_barrel(sawed):
    bx, by = PS["bore"]
    front = PS["front_sawed"] if sawed else PS["front"]
    mag_front = front + .4
    p = octo(bx, by, front, 2.0, 0.5, "steel_dark", front="black")
    p += octo(bx, PS["mag_y"], mag_front, 2.0, 0.42, "steel")                   # depósito tubular
    p.append(box(7.55, PS["mag_y"] - .44, mag_front - .4, 8.45, PS["mag_y"] + .44, mag_front, "steel_dark"))  # tapón
    p.append(box(7.6, 11.95, mag_front + .1, 8.4, 12.8, mag_front + .6, "steel_dark"))   # abrazadera
    # banda ventilada
    p.append(box(7.75, 13.62, front + .3, 8.25, 13.78, 2.0, "steel_dark"))
    for k in range(int((2.0 - front - .6) // 1.2)):
        z = front + .5 + k * 1.2
        p.append(box(7.82, 13.48, z, 8.18, 13.62, z + .35, "steel_dark"))
    p.append(box(7.88, 13.78, front + .3, 8.12, 14.02, front + .6, "brass"))      # punto de mira de bola
    if sawed:                                                                    # corte a sierra
        p.append(box(7.6, 12.6, front, 8.4, 12.66, front + .05, "steel_hi"))
    return p


def ps_pump():
    z0, z1 = PS["pump_z"]
    y = PS["mag_y"]
    p = [box(7.25, y - .75, z0, 8.75, y + .62, z1, "graphite")]
    for k in range(5):                                                           # estrías
        z = z0 + .35 + k * .65
        p.append(box(7.21, y - .6, z, 8.79, y + .45, z + .3, "rubber"))
    p.append(box(7.55, y + .4, z1, 8.45, y + .7, z1 + 1.2, "steel"))              # barras de acción
    return p


def ps_choke(sawed):
    bx, by = PS["bore"]
    front = PS["front_sawed"] if sawed else PS["front"]
    return octo(bx, by, front - PS["choke"], front, 0.62, "copper", front="black")


def ps_loader():
    p = [box(6.98, 11.4, 2.6, 7.3, 13.2, 7.8, "rubber")]                         # placa del portacartuchos
    for k in range(4):
        z = 2.95 + k * 1.2
        p.append(box(6.55, 11.3, z, 7.0, 13.7, z + .85, "shell_red"))
        p.append(box(6.55, 11.0, z, 7.0, 11.3, z + .85, "brass"))
    return p


def ps_shell():
    """Cartucho a lo largo de Z, culote de latón detrás (en la ventana de expulsión, centrado en el ánima)."""
    bx, by = PS["bore"]
    r, z0 = PS["shell_r"], PS["port_z"][0] + .3
    return [box(bx - r, by - r, z0, bx + r, by + r, z0 + 1.8, "shell_red"),
            box(bx - r - .04, by - r - .04, z0 + 1.8, bx + r + .04, by + r + .04, z0 + 2.4, "brass")]


def pump_shotgun():
    parts = {"frame": ps_frame(), "barrel_long": ps_barrel(False), "barrel_short": ps_barrel(True), "pump": ps_pump(),
             "choke": ps_choke(False), "loader": ps_loader(), "shell": ps_shell()}
    for name, els in parts.items():
        model(f"fp/pump_shotgun_{name}", els, NONE_DISPLAY, group="pump_shotgun")

    def back(els, dz):
        out = []
        for e in els:
            e2 = dict(e)
            e2["from"] = [e["from"][0], e["from"][1], round(e["from"][2] + dz, 4)]
            e2["to"] = [e["to"][0], e["to"][1], round(e["to"][2] + dz, 4)]
            out.append(e2)
        return out

    overrides = []
    for m in range(8):
        name = "pump_shotgun" if m == 0 else f"pump_shotgun_m{m}"
        sawed = bool(m & 2)
        fixed = parts["frame"] + ps_barrel(sawed) + (ps_choke(sawed) if m & 1 else []) + (parts["loader"] if m & 4 else [])
        model(f"{name}_pumped", fixed + back(parts["pump"], PS["pump_travel"]), GUN_DISPLAY, group="pump_shotgun")
        if m:
            model(name, fixed + parts["pump"], GUN_DISPLAY, group="pump_shotgun")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_pumped"})
    model("pump_shotgun", parts["frame"] + parts["barrel_long"] + parts["pump"], GUN_DISPLAY, overrides, group="pump_shotgun")


# ============================================================================ rifle semiautomático
# Fusil de combate clásico (tier 2) con culata de madera y cargador recto de 10. La palanca de carga (derecha) salta
# atrás con cada disparo (SR["handle_travel"]). Módulos: 1 mira telescópica, 2 cerrojo pulido (palanca de latón),
# 4 cañón de inercita con freno de boca (boca -15.8 en vez de -14.6).
SR = {
    "bore": (8.0, 13.0), "front": -14.6, "front_heavy": -15.8,
    "handle": (8.75, 12.7, 4.6), "handle_travel": 2.6,
    "mag": (8.0, 10.0, 4.0),              # centro del cargador (arriba entra en el cajón a y 11.2)
}


def sr_frame():
    p = []
    p.append(box(7.35, 11.2, 0.6, 8.65, 13.7, 8.8, "inercita"))                  # cajón
    p.append(box(7.5, 13.7, 1.2, 8.5, 13.9, 6.6, "steel_dark"))                  # tapa
    p.append(box(8.65, 12.3, 2.6, 8.7, 13.4, 6.4, "black"))                      # ventana de expulsión
    p.append(box(8.65, 12.55, 6.4, 8.78, 12.85, 8.2, "steel_dark"))               # guía de la palanca
    # alza de diópter hueca (se apunta por el agujero: y 14.3)
    p.append(box(7.45, 13.9, 7.3, 7.85, 14.8, 8.2, "steel_dark"))
    p.append(box(8.15, 13.9, 7.3, 8.55, 14.8, 8.2, "steel_dark"))
    p.append(box(7.85, 14.55, 7.3, 8.15, 14.8, 8.2, "steel_dark"))
    p.append(box(7.85, 13.9, 7.3, 8.15, 14.05, 8.2, "steel_dark"))
    p.append(box(7.4, 10.9, 2.6, 8.6, 11.2, 5.4, "steel_dark"))                   # brocal del cargador
    p.append(box(7.75, 9.5, 6.9, 8.25, 9.8, 9.7, "steel_dark"))                   # guardamonte
    p.append(box(7.75, 9.5, 6.7, 8.25, 11.2, 7.0, "steel_dark"))
    p.append(box(7.75, 9.5, 9.5, 8.25, 11.2, 9.8, "steel_dark"))
    p.append(box(7.84, 9.85, 7.9, 8.16, 11.2, 8.25, "steel_hi"))                  # gatillo
    p.append(box(7.3, 11.25, 2.2, 7.36, 11.8, 2.9, "steel_hi"))                   # retén del cargador (izq.)
    # madera: guardamanos y culata
    p.append(box(7.15, 11.2, -9.0, 8.85, 12.75, 0.6, "wood"))
    p.append(box(7.45, 12.75, -7.6, 8.55, 13.55, 0.2, "wood_dark"))               # cubierta superior
    p.append(box(7.2, 11.2, -9.6, 8.8, 13.0, -9.0, "steel_dark"))                # abrazadera delantera
    p.append(box(7.25, 10.6, 8.8, 8.75, 12.9, 13.0, "wood"))                     # garganta
    p.append(box(7.15, 10.2, 8.8, 8.85, 11.2, 10.2, "wood"))
    p.append(box(7.1, 9.6, 13.0, 8.9, 12.75, 17.0, "wood"))
    p.append(box(7.0, 8.7, 17.0, 9.0, 12.6, 22.2, "wood"))
    p.append(box(6.95, 8.5, 22.2, 9.05, 12.7, 22.7, "steel_dark"))                # cantonera
    p.append(box(7.6, 9.0, 18.2, 8.4, 9.25, 19.0, "steel"))
    p.append(box(7.6, 10.95, -7.2, 8.4, 11.2, -6.4, "steel"))
    return p


def sr_barrel(heavy):
    bx, by = SR["bore"]
    front = SR["front"]
    p = octo(bx, by, front, 0.6, 0.44 if not heavy else 0.5, "inercita" if heavy else "steel_dark", front="black")
    p += octo(bx, 13.95, -9.6, -1.0, 0.22, "steel")                              # tubo de gas
    p.append(box(7.6, 13.0, -10.4, 8.4, 14.3, -9.6, "steel_dark"))              # bloque de gas
    p.append(box(7.6, 13.4, front + .3, 8.4, 13.95, front + .8, "steel_dark"))   # base del punto de mira
    p.append(box(7.93, 13.95, front + .4, 8.07, 14.32, front + .7, "steel_dark"))  # punto de mira (a la altura del alza)
    p.append(box(7.6, 13.95, front + .35, 7.72, 14.55, front + .75, "steel_dark"))  # orejas
    p.append(box(8.28, 13.95, front + .35, 8.4, 14.55, front + .75, "steel_dark"))
    if heavy:                                                                     # freno de boca
        f = SR["front_heavy"]
        p += octo(bx, by, f, front + .6, 0.62, "steel_hi", front="black")
        for z in (f + .25, f + .75):
            p.append(box(7.3, 12.9, z, 8.7, 13.1, z + .25, "black"))
    else:                                                                         # apagallamas
        p += octo(bx, by, front - .01, front + .7, 0.5, "steel", front="black")
    return p


def sr_handle(polished):
    x, y, z = SR["handle"]
    mat = "brass" if polished else "steel_hi"
    return [box(8.65, y - .12, z - .4, 8.95, y + .12, z + 2.2, mat),             # varilla
            box(8.95, y - .3, z - .4, 9.45, y + .3, z + .3, mat)]                # tirador


def sr_mag():
    x, y, z = SR["mag"]
    return [box(7.45, 8.0, 2.7, 8.55, 11.2, 5.3, "steel"),
            box(7.38, 7.75, 2.6, 8.62, 8.05, 5.4, "steel_dark"),                  # base
            box(7.6, 11.2, 2.9, 8.4, 11.45, 5.0, "brass"),                       # balas de arriba
            box(7.4, 9.0, 3.2, 7.45, 10.6, 4.8, "steel_dark"),                   # nervios
            box(8.55, 9.0, 3.2, 8.6, 10.6, 4.8, "steel_dark")]


def sr_case():
    """Vaina vacía en la ventana de expulsión."""
    return [box(7.78, 12.78, 3.6, 8.22, 13.22, 5.6, "brass")]


def sr_scope():
    p = []
    p += octo(8.0, 15.3, 0.4, 6.4, 0.5, "steel_dark")
    p += octo(8.0, 15.3, -1.2, 0.4, 0.72, "steel_dark", front="glass")
    p += octo(8.0, 15.3, 6.4, 7.6, 0.66, "steel_dark")
    p.append(box(7.7, 15.7, 2.8, 8.3, 16.05, 3.6, "steel"))
    p.append(box(8.35, 15.0, 2.8, 8.7, 15.6, 3.6, "steel"))
    for z in (1.3, 5.0):                                                         # anillas y base en el lado izq.
        p.append(box(7.35, 14.65, z, 8.65, 15.9, z + .6, "steel"))
    p.append(box(7.55, 13.9, 0.9, 8.45, 14.65, 6.0, "steel_dark"))
    return p


def semi_rifle():
    parts = {"frame": sr_frame(), "barrel": sr_barrel(False), "barrel_heavy": sr_barrel(True),
             "handle": sr_handle(False), "handle_polished": sr_handle(True), "mag": sr_mag(), "scope": sr_scope(),
             "case": sr_case()}
    for name, els in parts.items():
        model(f"fp/semi_rifle_{name}", els, NONE_DISPLAY, group="semi_rifle")
    overrides = []
    for m in range(8):
        name = "semi_rifle" if m == 0 else f"semi_rifle_m{m}"
        fixed = parts["frame"] + sr_barrel(bool(m & 4)) + sr_handle(bool(m & 2)) + (parts["scope"] if m & 1 else [])
        model(f"{name}_mag_out", fixed, GUN_DISPLAY, group="semi_rifle")
        if m:
            model(name, fixed + parts["mag"], GUN_DISPLAY, group="semi_rifle")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_mag_out"})
    model("semi_rifle", parts["frame"] + parts["barrel"] + parts["handle"] + parts["mag"], GUN_DISPLAY, overrides,
          group="semi_rifle")


# ============================================================================ subfusil
# Subfusil clásico (tier 2) de cajón de inercita, tubo de palanca de carga sobre el cañón (palanca a la izquierda),
# cargador curvo y culata retráctil. Módulos: 1 silenciador (boca -11.2 en vez de -6.2), 2 cargador de tambor,
# 4 empuñadura frontal.
SM = {
    "bore": (8.0, 13.0), "front": -6.2, "front_supp": -11.2,
    "cock": (7.05, 13.95, -3.6),          # tirador de la palanca (lado izquierdo); recorre "cock_travel" hacia +Z
    "cock_travel": 2.4,
    "grip": {"axis": "x", "angle": -22.5, "origin": [8, 11.0, 5.4]},
    "mag_tilt": {"axis": "x", "angle": 22.5, "origin": [8, 9.0, 1.8]},
}


def sm_frame():
    p = []
    p.append(box(7.3, 11.5, -1.0, 8.7, 13.6, 8.4, "inercita"))                  # cajón
    p += octo(8.0, 13.95, -5.4, 8.0, 0.36, "steel_dark")                         # tubo de la palanca
    p.append(box(8.7, 12.4, 0.6, 8.74, 13.3, 2.8, "black"))                      # ventana de expulsión
    p.append(box(7.26, 12.0, -0.6, 7.3, 12.5, 7.8, "steel_dark"))                # canal de la palanca (izq.)
    p.append(box(7.4, 10.9, 0.8, 8.6, 11.5, 2.8, "steel_dark"))                  # brocal del cargador
    p.append(box(7.55, 10.95, 2.9, 7.9, 11.4, 3.3, "steel_hi"))                   # retén
    # alza de tambor (hueca, se apunta a y 14.75)
    p.append(box(7.35, 14.3, 7.0, 7.8, 15.2, 7.9, "steel_dark"))
    p.append(box(8.2, 14.3, 7.0, 8.65, 15.2, 7.9, "steel_dark"))
    p.append(box(7.8, 15.0, 7.0, 8.2, 15.2, 7.9, "steel_dark"))
    p.append(box(7.8, 14.3, 7.0, 8.2, 14.55, 7.9, "steel_dark"))
    # guardamonte, gatillo, empuñadura de pistola
    p.append(box(7.75, 9.9, 3.2, 8.25, 10.2, 5.2, "steel_dark"))
    p.append(box(7.75, 9.9, 3.0, 8.25, 11.5, 3.3, "steel_dark"))
    p.append(box(7.84, 10.3, 3.9, 8.16, 11.5, 4.25, "steel_hi"))
    g = SM["grip"]
    p.append(box(7.25, 7.6, 4.9, 8.75, 11.5, 6.6, "graphite", rot=g))
    for y in (8.4, 9.3, 10.2):
        p.append(box(7.21, y, 4.86, 8.79, y + .35, 5.5, "rubber", rot=g))      # dedos
    p.append(box(7.35, 7.3, 5.0, 8.65, 7.6, 6.6, "rubber", rot=g))
    # culata retráctil: dos barras y cantonera
    for x0 in (7.0, 8.65):
        p.append(box(x0, 12.3, 8.4, x0 + .35, 12.75, 15.6, "steel_hi"))
    p.append(box(6.8, 10.4, 15.6, 9.2, 13.9, 16.3, "rubber"))
    p.append(box(7.1, 12.6, 8.4, 8.9, 13.3, 9.0, "steel_dark"))
    return p


def sm_barrel(supp):
    bx, by = SM["bore"]
    front = SM["front"]
    p = octo(bx, by, front, -1.0, 0.38, "steel_dark", front="black")
    p.append(box(7.2, 11.3, -5.2, 8.8, 13.55, -0.8, "graphite"))                # guardamanos
    for z in (-4.6, -3.6, -2.6, -1.6):
        p.append(box(7.16, 11.6, z, 8.84, 13.2, z + .4, "rubber"))
    p.append(box(7.6, 13.6, -6.0, 8.4, 14.3, -5.4, "steel_dark"))               # capucha del punto de mira
    p.append(box(7.4, 14.3, -6.0, 7.6, 15.2, -5.4, "steel_dark"))
    p.append(box(8.4, 14.3, -6.0, 8.6, 15.2, -5.4, "steel_dark"))
    p.append(box(7.4, 15.2, -6.0, 8.6, 15.4, -5.4, "steel_dark"))
    p.append(box(7.93, 14.3, -5.85, 8.07, 14.78, -5.55, "steel_hi"))             # punto de mira (a la altura del alza)
    if supp:                                                                     # silenciador
        p += octo(bx, by, SM["front_supp"], front + .5, 0.75, "graphite", front="black")
        p.append(box(7.2, 12.2, front + .5, 8.8, 13.8, front + 1.0, "steel"))
    else:                                                                        # tetones de la boca
        p += octo(bx, by, front - .01, front + .6, 0.48, "steel")
    return p


def sm_cock():
    x, y, z = SM["cock"]
    return [box(x - .55, y - .2, z - .25, x + .25, y + .2, z + .25, "steel"),      # tirador
            box(x - .75, y - .3, z - .35, x - .5, y + .3, z + .35, "steel_dark")]


def sm_mag():
    t = SM["mag_tilt"]
    return [box(7.45, 9.0, 1.0, 8.55, 11.5, 2.6, "steel"),
            box(7.45, 6.0, 1.0, 8.55, 9.0, 2.6, "steel", rot=t),
            box(7.38, 5.7, 0.9, 8.62, 6.0, 2.7, "steel_dark", rot=t),
            box(7.62, 11.5, 1.2, 8.38, 11.7, 2.3, "brass")]


def sm_drum():
    p = [box(7.45, 9.3, 0.9, 8.55, 11.5, 2.7, "steel")]                         # cuello
    p.append(box(7.0, 6.0, 0.2, 9.0, 9.3, 3.4, "graphite"))                     # tambor (dos cajas = octógono)
    p.append(box(7.0, 6.6, -0.4, 9.0, 8.7, 4.0, "graphite"))
    p.append(box(6.85, 7.15, 1.35, 9.15, 8.15, 2.25, "steel_dark"))              # tapa / llave de cuerda
    p.append(box(7.62, 11.5, 1.2, 8.38, 11.7, 2.3, "brass"))
    return p


def sm_foregrip():
    return [box(7.4, 11.0, -4.4, 8.6, 11.3, -2.6, "steel_dark"),
            box(7.45, 8.0, -4.2, 8.55, 11.0, -2.8, "rubber"),
            box(7.4, 7.7, -4.3, 8.6, 8.0, -2.7, "graphite")]


def sm_case():
    return [box(7.82, 12.82, 1.2, 8.18, 13.18, 2.4, "brass")]


def kinetic_smg():
    parts = {"frame": sm_frame(), "barrel": sm_barrel(False), "barrel_supp": sm_barrel(True), "cock": sm_cock(),
             "mag": sm_mag(), "drum": sm_drum(), "foregrip": sm_foregrip(), "case": sm_case()}
    for name, els in parts.items():
        model(f"fp/kinetic_smg_{name}", els, NONE_DISPLAY, group="kinetic_smg")
    overrides = []
    for m in range(8):
        name = "kinetic_smg" if m == 0 else f"kinetic_smg_m{m}"
        fixed = parts["frame"] + sm_barrel(bool(m & 1)) + parts["cock"] + (parts["foregrip"] if m & 4 else [])
        model(f"{name}_mag_out", fixed, GUN_DISPLAY, group="kinetic_smg")
        if m:
            model(name, fixed + (parts["drum"] if m & 2 else parts["mag"]), GUN_DISPLAY, group="kinetic_smg")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_mag_out"})
    model("kinetic_smg", parts["frame"] + parts["barrel"] + parts["cock"] + parts["mag"], GUN_DISPLAY, overrides,
          group="kinetic_smg")


# ============================================================================ lanzacohetes
# Lanzacohetes clásico de ojiva cónica (tier 3): tubo de acero con protector de madera, tobera acampanada, empuñadura
# de pistola y delantera, alza y mira óptica a la izquierda. La ojiva cargada asoma por la boca (punta en -13.5; la boca
# de efectos sigue en (8, 12.8, -13)). Módulos: 1 tubo doble (a la derecha, x RL["twin_x"]), 2 bandeja de carga (ojiva
# de repuesto en la culata), 4 ordenador de seguimiento.
RL = {
    "bore": (8.0, 12.8), "tube": (-9.0, 14.0), "twin_x": 10.15,
    "rocket_z": (-13.5, -8.2),            # punta de la ojiva .. final del cuello (dentro del tubo)
    "spare": (8.0, 9.9, 17.2),            # ojiva de repuesto en la bandeja: centro (y, z del punto medio), misma orientación
}


def rl_frame():
    bx, by = RL["bore"]
    z0, z1 = RL["tube"]
    p = octo(bx, by, z0, z1, 0.9, "steel_dark", front="black")
    p += octo(bx, by, z0 - .01, z0 + .6, 1.0, "steel")                           # brocal
    p += octo(bx, by, -1.6, 5.2, 1.08, "wood")                                   # protector térmico de madera
    for z in (-1.8, 5.0):
        p += octo(bx, by, z, z + .4, 1.14, "steel")                              # abrazaderas
    p += octo(bx, by, 14.0, 15.4, 1.2, "steel_dark")                             # tobera
    p += octo(bx, by, 15.4, 16.6, 1.45, "steel_dark", front="black")
    p.append(box(7.1, 11.2, 16.6, 8.9, 14.4, 16.65, "black"))                    # boca de la tobera
    # empuñadura de pistola con gatillo y guardamonte
    g = {"axis": "x", "angle": -22.5, "origin": [8, 11.6, 6.4]}
    p.append(box(7.6, 11.3, 5.4, 8.4, 11.95, 7.6, "steel_dark"))                 # bloque del disparador
    p.append(box(7.25, 8.0, 6.2, 8.75, 11.4, 7.7, "wood", rot=g))
    p.append(box(7.75, 9.8, 4.2, 8.25, 10.1, 6.1, "steel_dark"))                 # guardamonte
    p.append(box(7.75, 9.8, 4.0, 8.25, 11.4, 4.3, "steel_dark"))
    p.append(box(7.84, 10.3, 4.9, 8.16, 11.4, 5.25, "steel_hi"))                  # gatillo
    # empuñadura delantera
    p.append(box(7.6, 11.3, -1.0, 8.4, 11.75, 0.6, "steel_dark"))
    p.append(box(7.3, 8.4, -0.9, 8.7, 11.3, 0.5, "wood"))
    # alza y punto de mira plegables sobre el tubo (se apunta a y 14.6)
    p.append(box(7.55, 13.7, -6.6, 8.45, 14.0, -5.8, "steel_dark"))
    p.append(box(7.93, 14.0, -6.4, 8.07, 14.62, -6.0, "steel_dark"))
    p.append(box(7.55, 13.7, 7.0, 8.45, 14.0, 7.8, "steel_dark"))
    p.append(box(7.55, 14.0, 7.2, 7.85, 14.9, 7.6, "steel_dark"))
    p.append(box(8.15, 14.0, 7.2, 8.45, 14.9, 7.6, "steel_dark"))
    # mira óptica a la izquierda
    p.append(box(6.6, 12.6, 1.8, 7.12, 13.6, 4.4, "steel_dark"))                 # soporte
    p.append(box(5.7, 13.0, 0.6, 6.6, 14.3, 5.6, "graphite"))
    p.append(box(5.75, 13.15, 0.55, 6.55, 14.15, 0.6, "glass"))
    p.append(box(5.6, 12.9, 5.6, 6.7, 14.4, 6.4, "rubber"))                      # ocular
    p.append(box(7.6, 11.45, 9.0, 8.4, 11.9, 12.0, "steel"))                     # anilla de la correa
    return p


def rl_rocket(x=None):
    """Ojiva cargada: punta cónica (tres tramos), cuerpo y cuello que entra en el tubo."""
    bx, by = RL["bore"]
    bx = x if x is not None else bx
    t, n = RL["rocket_z"]
    p = octo(bx, by, t, t + .5, 0.3, "steel_hi")
    p += octo(bx, by, t + .5, t + 1.3, 0.62, "olive")
    p += octo(bx, by, t + 1.3, t + 3.6, 1.02, "olive")
    p += octo(bx, by, t + 2.1, t + 2.4, 1.06, "shell_red")                       # franja
    p += octo(bx, by, t + 3.6, t + 4.0, 0.7, "steel")
    p += octo(bx, by, t + 4.0, n, 0.5, "steel_dark")                            # cuello (entra en el tubo)
    return p


def rl_twin():
    x, (_, by) = RL["twin_x"], RL["bore"]
    p = octo(x, by, -8.0, 10.0, 0.7, "steel_dark", front="black")
    p += octo(x, by, -8.01, -7.5, 0.8, "steel")
    for z in (-3.0, 6.0):                                                        # abrazaderas al tubo principal
        p.append(box(8.6, 12.4, z, 9.5, 13.2, z + .5, "steel"))
    return p


def rl_tray():
    p = [box(7.4, 11.1, 15.0, 8.6, 11.35, 19.6, "steel"),                        # brazo de la bandeja
         box(7.1, 9.0, 15.4, 7.3, 10.9, 19.2, "steel_dark"), box(8.7, 9.0, 15.4, 8.9, 10.9, 19.2, "steel_dark")]
    # ojiva de repuesto (sin cuello), tumbada bajo la tobera
    sx, sy, sz = RL["spare"]
    for e in rl_rocket():
        e2 = dict(e)
        dz = sz - (-11.0)
        e2["from"] = [e["from"][0], e["from"][1] - (12.8 - sy), round(e["from"][2] + dz, 4)]
        e2["to"] = [e["to"][0], e["to"][1] - (12.8 - sy), round(e["to"][2] + dz, 4)]
        if "rotation" in e:
            r = dict(e["rotation"]); r["origin"] = [r["origin"][0], r["origin"][1] - (12.8 - sy), r["origin"][2] + dz]
            e2["rotation"] = r
        p.append(e2)
    return p


def rl_tracker():
    return [box(4.6, 12.8, 1.2, 5.7, 14.0, 3.8, "steel_dark"), box(4.55, 13.05, 1.4, 4.6, 13.8, 3.6, "glass"),
            box(5.0, 14.0, 2.9, 5.2, 15.3, 3.1, "steel_hi"), box(4.95, 15.3, 2.85, 5.25, 15.45, 3.15, "shell_red")]


def rocket_launcher():
    parts = {"frame": rl_frame(), "rocket": rl_rocket(), "twin": rl_twin(), "twin_rocket": rl_rocket(RL["twin_x"]),
             "tray": rl_tray(), "tracker": rl_tracker()}
    for name, els in parts.items():
        model(f"fp/rocket_launcher_{name}", els, NONE_DISPLAY, group="rocket_launcher")
    overrides = []
    for m in range(8):
        name = "rocket_launcher" if m == 0 else f"rocket_launcher_m{m}"
        fixed = parts["frame"] + (parts["twin"] if m & 1 else []) + (parts["tray"] if m & 2 else []) \
            + (parts["tracker"] if m & 4 else [])
        model(f"{name}_empty", fixed, GUN_DISPLAY, group="rocket_launcher")
        loaded = fixed + parts["rocket"] + (parts["twin_rocket"] if m & 1 else [])
        if m:
            model(name, loaded, GUN_DISPLAY, group="rocket_launcher")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_empty"})
    model("rocket_launcher", parts["frame"] + parts["rocket"], GUN_DISPLAY, overrides, group="rocket_launcher")


# ============================================================================ arpón neumático
# Elegido por el usuario (2026-12-29, diseño A): cañón corto, botella de aire de cobre debajo, manómetro, culata de madera.
# Sin carrete: el virote no lleva cable. El virote (pieza aparte) es también el modelo del proyectil en vuelo.
HG = {"bore": (8.0, 12.8), "muzzle_z": -6.6, "bolt_z": (-15.5, 0.0), "drum": (12.4, 1.6)}


def hg_frame():
    x, y = HG["bore"]
    p = octo(x, y, -6.5, 8.2, .85, "steel_dark", front="black") + octo(x, y, HG["muzzle_z"], -5.7, 1.02, "steel")
    p += octo(x, 10.55, -5.2, 2.6, .95, "copper") + octo(x, 10.55, -5.9, -5.2, .6, "brass") + octo(x, 10.55, 2.6, 3.3, .6, "brass")
    for z in (-4.4, 1.0):                                                        # abrazaderas de la botella
        p.append(box(7.0, 10.0, z, 9.0, 13.5, z + .6, "steel"))
    p += [box(7.2, 11.3, 2.8, 8.8, 13.8, 9.2, "steel_dark"), box(7.45, 13.8, 5.6, 8.55, 14.1, 6.8, "steel_dark"),
          box(7.55, 14.1, 6.0, 7.8, 14.8, 6.4, "steel_dark"), box(8.2, 14.1, 6.0, 8.45, 14.8, 6.4, "steel_dark"),   # alza
          box(7.93, 13.6, -6.2, 8.07, 14.6, -5.8, "steel_hi"),                    # punto de mira
          box(5.9, 12.2, 4.4, 7.2, 13.6, 5.8, "brass"), box(5.85, 12.4, 4.6, 5.9, 13.4, 5.6, "ceramic"),   # manómetro
          box(5.82, 12.85, 5.05, 5.86, 13.3, 5.15, "shell_red")]
    g = {"axis": "x", "angle": -22.5, "origin": [8, 11.4, 6.4]}
    p += [box(7.3, 7.6, 6.1, 8.7, 11.4, 7.8, "wood", rot=g), box(7.75, 9.6, 4.0, 8.25, 9.9, 6.2, "steel_dark"),
          box(7.75, 9.6, 3.8, 8.25, 11.4, 4.1, "steel_dark"), box(7.84, 10.1, 4.8, 8.16, 11.4, 5.15, "steel_hi")]
    p += [box(7.4, 11.4, 9.2, 8.6, 13.4, 15.6, "wood"), box(7.3, 9.6, 14.2, 8.7, 13.5, 16.4, "wood"),
          box(7.25, 9.5, 16.4, 8.75, 13.6, 16.9, "rubber")]                       # culata y cantonera
    return p


def hg_bolt():
    x, y = HG["bore"]
    t, n = HG["bolt_z"]
    p = octo(x, y, t, t + .8, .16, "steel_hi") + octo(x, y, t + .8, t + 1.9, .36, "steel_hi") + octo(x, y, t + 1.9, n, .24, "steel")
    for s in (-1, 1):                                                            # aletas
        a, b = (x, x + .22) if s > 0 else (x - .22, x)
        p.append(box(a, y - .14, t + 1.7, b, y + .14, t + 4.3, "steel_hi", rot={"axis": "y", "angle": 22.5 * s, "origin": [x, y, t + 1.7]}))
    p += octo(x, y, t + 5.0, t + 5.4, .4, "brass") + octo(x, y, n - .6, n, .36, "brass")
    return p


def octx(cy, cz, x0, x1, r, mat):
    """Como octo(), a lo largo de X."""
    h = r * math.tan(math.pi / 8)
    q = {"axis": "x", "angle": 45, "origin": [(x0 + x1) / 2, cy, cz]}
    return [box(x0, cy - r, cz - h, x1, cy + r, cz + h, mat), box(x0 + .012, cy - h, cz - r, x1 - .012, cy + h, cz + r, mat),
            box(x0 + .024, cy - r, cz - h, x1 - .024, cy + r, cz + h, mat, rot=q),
            box(x0 + .036, cy - h, cz - r, x1 - .036, cy + h, cz + r, mat, rot=q)]


def hg_reel():
    """Carrete de Arrastre (parte fija): soporte al cañón, cable hasta la boca y su guía."""
    y, z = HG["drum"]
    return [box(6.75, y - .45, z - .5, 7.3, y + .45, z + .5, "steel"), box(6.35, 13.3, -6.2, 7.3, 13.9, -5.8, "brass"),
            box(6.6, 13.5, -5.8, 6.75, 13.65, z, "steel_hi")]


def hg_drum():
    """Tambor del cable: gira sobre X al soltar y recoger."""
    y, z = HG["drum"]
    p = octx(y, z, 5.2, 5.5, 1.6, "steel") + octx(y, z, 5.5, 6.45, 1.2, "copper") + octx(y, z, 6.45, 6.75, 1.6, "steel")
    return p + octx(y, z, 5.0, 5.2, .45, "brass") + [box(4.7, y + .75, z - .2, 5.2, y + 1.15, z + .2, "wood")]       # manivela


def harpoon_gun():
    parts = {"frame": hg_frame(), "bolt": hg_bolt(), "reel": hg_reel(), "drum": hg_drum()}
    for name, els in parts.items():
        model(f"fp/harpoon_gun_{name}", els, NONE_DISPLAY, group="harpoon_gun")
    model("harpoon_gun_empty", parts["frame"], GUN_DISPLAY, group="harpoon_gun")
    model("harpoon_gun_reel", parts["frame"] + parts["reel"] + parts["drum"] + parts["bolt"], GUN_DISPLAY, group="harpoon_gun")
    model("harpoon_gun_reel_empty", parts["frame"] + parts["reel"] + parts["drum"], GUN_DISPLAY, group="harpoon_gun")
    model("harpoon_gun", parts["frame"] + parts["bolt"], GUN_DISPLAY,
          [{"predicate": {"tecnocinetico:reload": 1}, "model": "tecnocinetico:item/harpoon_gun_empty"},
           {"predicate": {"tecnocinetico:modules": 1}, "model": "tecnocinetico:item/harpoon_gun_reel"},
           {"predicate": {"tecnocinetico:modules": 1, "tecnocinetico:reload": 1}, "model": "tecnocinetico:item/harpoon_gun_reel_empty"}], group="harpoon_gun")


# ============================================================================ fusil de asalto
# Fusil de asalto moderno clásico (tier 3): cajón de dos piezas, raíl superior, guardamanos ventilado, palanca de carga
# en T, punto de mira triangular y alza plegable (línea de mira y 14.95), culata telescópica. Módulos: 1 mira
# holográfica, 2 compensador (boca -16 en vez de -15.7), 4 cargadores acoplados (segundo a la derecha).
AR = {
    "bore": (8.0, 13.0), "front": -15.0,
    "mag_tilt": {"axis": "x", "angle": 22.5, "origin": [8, 8.8, 1.6]},
    "grip": {"axis": "x", "angle": -22.5, "origin": [8, 10.6, 7.0]},
}


def ar_frame():
    p = []
    p.append(box(7.3, 12.2, -1.0, 8.7, 14.0, 7.5, "steel"))                      # cajón superior
    p.append(box(7.35, 10.6, 0.2, 8.65, 12.2, 6.8, "graphite"))                  # cajón inferior
    p.append(box(7.4, 10.0, 0.4, 8.6, 10.6, 2.8, "graphite"))                   # brocal
    p.append(box(8.7, 12.6, 1.5, 8.74, 13.5, 4.0, "black"))                      # ventana de expulsión
    p.append(box(8.74, 12.5, 1.4, 8.8, 12.6, 4.1, "steel"))                      # bisagra de la tapa
    p.append(box(8.7, 13.0, 4.8, 9.1, 13.6, 5.6, "steel"))                       # asistente de cierre
    p.append(box(7.2, 11.3, 3.2, 7.35, 12.0, 4.2, "steel_hi"))                   # retén del cerrojo (izq.)
    p.append(box(8.65, 11.3, 2.9, 8.75, 11.7, 3.4, "steel_hi"))                  # retén del cargador
    p.append(box(7.2, 11.4, 5.4, 7.35, 11.9, 6.0, "steel"))                      # selector
    # raíl superior
    p.append(box(7.55, 14.0, -9.5, 8.45, 14.3, 7.5, "steel_dark"))
    for k in range(13):
        z = -9.2 + k * 1.3
        p.append(box(7.5, 14.12, z, 8.5, 14.3, z + .5, "graphite"))
    # palanca de carga en T
    p.append(box(7.75, 13.5, 7.5, 8.25, 13.9, 8.2, "steel_dark"))
    p.append(box(7.1, 13.45, 8.0, 8.9, 13.95, 8.4, "steel_dark"))
    # guardamanos ventilado
    p += octo(8.0, 13.0, -9.6, -1.0, 1.0, "graphite")
    for z in (-8.6, -6.6, -4.6, -2.6):
        p.append(box(6.98, 12.6, z, 9.02, 13.4, z + 1.0, "black"))
    # alza plegable (hueca; se apunta a y 14.95)
    p.append(box(7.45, 14.3, 6.3, 7.85, 15.4, 6.9, "steel_dark"))
    p.append(box(8.15, 14.3, 6.3, 8.55, 15.4, 6.9, "steel_dark"))
    p.append(box(7.85, 15.2, 6.3, 8.15, 15.4, 6.9, "steel_dark"))
    p.append(box(7.85, 14.3, 6.3, 8.15, 14.7, 6.9, "steel_dark"))
    # guardamonte, gatillo, empuñadura
    p.append(box(7.75, 9.9, 4.2, 8.25, 10.2, 6.4, "graphite"))
    p.append(box(7.75, 9.9, 4.0, 8.25, 10.6, 4.3, "graphite"))
    p.append(box(7.84, 10.1, 4.9, 8.16, 10.6, 5.25, "steel_hi"))
    g = AR["grip"]
    p.append(box(7.3, 7.6, 6.4, 8.7, 10.6, 7.9, "graphite", rot=g))
    p.append(box(7.26, 8.2, 6.3, 8.74, 10.2, 6.6, "rubber", rot=g))
    # tubo del amortiguador y culata telescópica
    p += octo(8.0, 12.9, 7.5, 15.5, 0.5, "steel_dark")
    p.append(box(7.25, 10.3, 12.4, 8.75, 13.7, 17.2, "graphite"))
    p.append(box(7.35, 10.6, 11.4, 8.65, 11.0, 12.4, "graphite"))
    p.append(box(7.15, 10.1, 17.2, 8.85, 13.8, 17.7, "rubber"))
    p.append(box(7.6, 13.7, 13.4, 8.4, 14.0, 16.4, "graphite"))                  # carrillera
    return p


def ar_barrel(comp):
    bx, by = AR["bore"]
    front = AR["front"]
    p = octo(bx, by, front, -9.6, 0.36, "steel_dark", front="black")
    # punto de mira triangular (punta a y 14.95)
    p.append(box(7.55, 12.6, -11.6, 8.45, 13.7, -11.0, "steel_dark"))
    p.append(box(7.65, 13.7, -11.5, 8.35, 14.4, -11.1, "steel_dark"))
    p.append(box(7.55, 14.4, -11.55, 7.7, 15.3, -11.05, "steel_dark"))          # orejas
    p.append(box(8.3, 14.4, -11.55, 8.45, 15.3, -11.05, "steel_dark"))
    p.append(box(7.93, 14.4, -11.4, 8.07, 14.95, -11.2, "steel_hi"))             # poste
    p.append(box(7.75, 11.6, -11.4, 8.25, 12.6, -11.2, "steel_dark"))           # anilla
    if comp:                                                                      # compensador con lumbreras arriba
        p.append(box(7.25, 12.25, -16.0, 8.75, 13.75, front, "steel_dark", front="black"))
        for z in (-15.7, -15.1):
            p.append(box(7.5, 13.75, z, 8.5, 13.8, z + .3, "black"))
    else:                                                                         # apagallamas
        p += octo(bx, by, -15.7, front, 0.46, "steel", front="black")
        for z in (-15.5, -15.2):
            p.append(box(7.5, 12.5, z, 8.5, 12.55, z + .2, "black"))
    return p


def ar_mag(dx=0.0):
    t = dict(AR["mag_tilt"]); t["origin"] = [8 + dx, 8.8, 1.6]
    return [box(7.45 + dx, 8.8, 0.6, 8.55 + dx, 10.6, 2.6, "graphite"),
            box(7.45 + dx, 6.2, 0.6, 8.55 + dx, 8.8, 2.6, "graphite", rot=t),
            box(7.38 + dx, 5.9, 0.5, 8.62 + dx, 6.2, 2.7, "rubber", rot=t),
            box(7.62 + dx, 10.6, 0.8, 8.38 + dx, 10.8, 2.3, "brass")]


def ar_dual():
    p = ar_mag() + ar_mag(1.25)
    p.append(box(7.35, 7.9, 0.4, 9.4, 8.5, 2.8, "steel"))                       # abrazadera
    return p


def ar_holo():
    return [box(7.3, 14.3, 0.4, 8.7, 14.8, 3.2, "graphite"),                     # base
            box(7.2, 14.8, 0.6, 7.45, 16.4, 1.0, "steel_dark"), box(8.55, 14.8, 0.6, 8.8, 16.4, 1.0, "steel_dark"),
            box(7.2, 16.4, 0.6, 8.8, 16.65, 1.0, "steel_dark"),
            box(7.45, 14.8, 0.75, 8.55, 16.4, 0.8, "glass"),                     # ventana
            box(7.95, 15.55, 0.7, 8.05, 15.65, 0.75, "shell_red"),               # punto rojo
            box(8.7, 14.8, 1.8, 9.0, 15.3, 2.8, "steel")]                        # mando


def ar_case():
    return [box(7.82, 12.82, 2.0, 8.18, 13.18, 3.4, "brass")]


def assault_rifle():
    parts = {"frame": ar_frame(), "barrel": ar_barrel(False), "barrel_comp": ar_barrel(True), "mag": ar_mag(),
             "dual": ar_dual(), "holo": ar_holo(), "case": ar_case()}
    for name, els in parts.items():
        model(f"fp/assault_rifle_{name}", els, NONE_DISPLAY, group="assault_rifle")
    overrides = []
    for m in range(8):
        name = "assault_rifle" if m == 0 else f"assault_rifle_m{m}"
        fixed = parts["frame"] + ar_barrel(bool(m & 2)) + (parts["holo"] if m & 1 else [])
        model(f"{name}_mag_out", fixed, GUN_DISPLAY, group="assault_rifle")
        if m:
            model(name, fixed + (parts["dual"] if m & 4 else parts["mag"]), GUN_DISPLAY, group="assault_rifle")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_mag_out"})
    model("assault_rifle", parts["frame"] + parts["barrel"] + parts["mag"], GUN_DISPLAY, overrides, group="assault_rifle")


# ============================================================================ francotirador
# Rifle de precisión táctico (tier 2): chasis de aluminio verde oliva, cañón flotante, cargador de caja, culata
# esquelética con carrillera y monópode, bípode plegado y mira telescópica grande integrada (la que da el zoom).
# Módulos: 1 = freno de boca (boca en -16 en vez de -15), 2 = cerrojo rápido (pomo grande pulido),
# 4 = cañón perforante (inercita estriado). La recarga es bala a bala por la ventana, con el cerrojo atrás.
SN = {
    "bore": (8.0, 13.0), "front": -15.0, "front_brake": -16.0,
    "bolt_axis": (8.0, 13.3), "bolt_open_deg": 60, "bolt_travel": 3.6,
    "handle_z": 9.8, "handle_len": 1.9,
    "scope_axis": (8.0, 15.4), "eye_z": 10.9,
}


def sn_frame():
    p = []
    bx, by = SN["bore"]
    p += octo(bx, by, 1.6, 8.6, 0.72, "steel")                                    # cajón
    p.append(box(8.6, 12.8, 5.0, 8.78, 13.6, 7.6, "black"))                        # ventana de expulsión (derecha)
    p.append(box(7.55, 13.72, 1.0, 8.45, 13.95, 8.8, "steel_dark"))               # raíl superior
    for z in (1.6, 2.6, 3.6, 4.6, 5.6, 6.6, 7.6):
        p.append(box(7.5, 13.8, z, 8.5, 13.93, z + .35, "steel_dark"))
    # chasis: guardamanos en U alrededor del cañón flotante
    p.append(box(7.05, 11.1, -9.5, 8.95, 12.45, 1.8, "olive"))
    p.append(box(7.05, 12.45, -9.5, 7.3, 13.3, 1.8, "olive"))
    p.append(box(8.7, 12.45, -9.5, 8.95, 13.3, 1.8, "olive"))
    for z in (-8.2, -6.6, -5.0, -3.4):                                              # ventilación
        p.append(box(6.98, 11.9, z, 7.06, 12.9, z + .9, "black"))
        p.append(box(8.94, 11.9, z, 9.02, 12.9, z + .9, "black"))
    p.append(box(7.6, 10.85, -9.0, 8.4, 11.1, -1.0, "steel_dark"))               # raíl inferior
    # bípode plegado
    p.append(box(7.2, 10.4, -9.4, 8.8, 10.86, -8.4, "steel_dark"))
    for x in (7.25, 8.45):
        p.append(box(x, 10.5, -8.4, x + .3, 10.8, -2.6, "steel_dark"))
        p.append(box(x - .05, 10.45, -2.6, x + .35, 10.85, -2.15, "rubber"))
    # bajo el cajón, cargador de caja y guardamonte
    p.append(box(7.1, 10.6, 1.8, 8.9, 12.4, 9.0, "olive"))
    p.append(box(7.35, 8.9, 3.4, 8.65, 10.6, 5.8, "black"))
    p.append(box(7.3, 8.7, 3.3, 8.7, 8.9, 5.9, "steel_dark"))
    p.append(box(7.75, 10.2, 5.8, 8.25, 10.6, 6.2, "steel_dark"))                 # retén del cargador
    p.append(box(7.75, 9.6, 6.3, 8.25, 9.85, 8.6, "steel_dark"))                  # guardamonte
    p.append(box(7.75, 9.6, 6.3, 8.25, 10.6, 6.55, "steel_dark"))
    p.append(box(7.86, 9.9, 7.1, 8.14, 10.6, 7.4, "steel_hi"))                    # gatillo
    p.append(box(7.25, 7.2, 8.4, 8.75, 10.6, 9.9, "rubber",
                 rot={"axis": "x", "angle": -22.5, "origin": [8, 10.6, 9.0]}))   # empuñadura
    # culata esquelética
    p.append(box(7.3, 10.0, 9.9, 8.7, 11.6, 11.2, "olive"))
    p.append(box(7.2, 11.6, 9.0, 8.8, 12.6, 21.6, "olive"))
    p.append(box(7.25, 12.6, 13.0, 8.75, 13.5, 19.0, "graphite"))                 # carrillera
    p.append(box(7.25, 8.6, 15.0, 8.75, 9.6, 21.6, "olive"))
    p.append(box(7.3, 9.6, 15.0, 8.7, 11.6, 16.2, "olive"))
    p.append(box(7.8, 7.6, 19.6, 8.2, 8.6, 20.0, "steel_dark"))                   # monópode
    p.append(box(7.6, 7.35, 19.4, 8.4, 7.6, 20.2, "rubber"))
    p.append(box(7.0, 8.3, 21.6, 9.0, 13.0, 22.6, "rubber"))                      # cantonera
    # mira telescópica
    sx, sy = SN["scope_axis"]
    for z in (1.8, 6.0):
        p.append(box(7.5, 13.95, z, 8.5, 14.75, z + .6, "steel_dark"))
        p.append(box(7.3, 14.75, z, 8.7, 16.1, z + .6, "steel_dark"))
    p += octo(sx, sy, -0.2, 8.4, 0.5, "graphite")
    p += octo(sx, sy, -0.9, -0.2, 0.68, "graphite")
    p += octo(sx, sy, -2.8, -0.9, 0.85, "graphite", front="glass")
    p += octo(sx, sy, 8.4, 10.4, 0.72, "graphite")
    p += octo(sx, sy, 10.4, 10.86, 0.76, "rubber")
    p.append(box(7.5, 14.9, 10.86, 8.5, 15.9, 10.92, "glass"))
    p.append(box(7.6, 15.9, 3.6, 8.4, 16.5, 4.4, "steel"))                        # torretas
    p.append(box(8.5, 15.0, 3.6, 9.1, 15.8, 4.4, "steel"))
    p.append(box(6.9, 15.0, 3.6, 7.5, 15.8, 4.4, "steel"))
    return p


def sn_barrel(brake, piercing):
    bx, by = SN["bore"]
    p = []
    if piercing:                                                                 # inercita estriado, más grueso
        p += octo(bx, by, SN["front"], 1.6, 0.52, "inercita", front="black")
        for z0 in (-13.4, -6.6):
            p.append(box(7.9, 13.47, z0, 8.1, 13.56, z0 + 5.6, "black"))
            p.append(box(7.43, 12.9, z0, 7.5, 13.1, z0 + 5.6, "black"))
            p.append(box(8.5, 12.9, z0, 8.57, 13.1, z0 + 5.6, "black"))
    else:
        p += octo(bx, by, SN["front"], 1.6, 0.46, "steel_dark", front="black")
    if brake:
        f = SN["front_brake"]
        p.append(box(7.2, 12.3, f, 8.8, 13.7, SN["front"] + 0.6, "steel_hi", front="black"))
        for z in (f + .3, f + .9):
            p.append(box(7.14, 12.75, z, 8.86, 13.25, z + .3, "black"))
    else:
        p += octo(bx, by, SN["front"] - 0.02, SN["front"] + 0.6, 0.54, "steel", front="black")   # protector de rosca
    return p


def sn_bolt(fast):
    ax, ay = SN["bolt_axis"]
    hz, L = SN["handle_z"], SN["handle_len"]
    p = octo(ax, ay, 4.6, 10.4, 0.3, "steel_hi")
    p.append(box(7.6, 12.9, 10.4, 8.4, 13.7, 11.4, "steel_dark"))                 # tapa trasera
    p.append(box(ax, ay - .13, hz - .2, ax + L, ay + .13, hz + .2, "steel_hi" if fast else "steel_dark",
                 rot={"axis": "z", "angle": -45, "origin": [ax, ay, hz]}))
    k = L * math.cos(math.radians(45))
    r = .46 if fast else .34
    p.append(box(ax + k - r, ay - k - r, hz - r, ax + k + r, ay - k + r, hz + r, "steel_hi" if fast else "black"))
    return p


def sn_round():
    bx, by = SN["bore"]
    return [box(bx - .26, by - .26, 4.8, bx + .26, by + .26, 7.6, "brass"),
            box(bx - .18, by - .18, 4.0, bx + .18, by + .18, 4.8, "copper")]


def kinetic_sniper():
    parts = {"frame": sn_frame(), "barrel": sn_barrel(False, False), "bolt": sn_bolt(False), "round": sn_round()}
    for b in (False, True):
        for pc in (False, True):
            parts[f"barrel{'_brake' if b else ''}{'_piercing' if pc else ''}"] = sn_barrel(b, pc)
    parts["bolt_fast"] = sn_bolt(True)
    for name, els in parts.items():
        model(f"fp/kinetic_sniper_{name}", els, NONE_DISPLAY, group="kinetic_sniper")

    def back(els):
        out = []
        for e in els:
            e2 = dict(e)
            e2["from"] = [e["from"][0], e["from"][1], round(e["from"][2] + SN["bolt_travel"], 4)]
            e2["to"] = [e["to"][0], e["to"][1], round(e["to"][2] + SN["bolt_travel"], 4)]
            if "rotation" in e:
                r = dict(e["rotation"]); r["origin"] = [r["origin"][0], r["origin"][1], r["origin"][2] + SN["bolt_travel"]]
                e2["rotation"] = r
            out.append(e2)
        return out

    overrides = []
    for m in range(8):
        name = "kinetic_sniper" if m == 0 else f"kinetic_sniper_m{m}"
        fixed = parts["frame"] + sn_barrel(bool(m & 1), bool(m & 4))
        bolt = sn_bolt(bool(m & 2))
        model(f"{name}_bolt", fixed + back(bolt), GUN_DISPLAY, group="kinetic_sniper")
        if m:
            model(name, fixed + bolt, GUN_DISPLAY, group="kinetic_sniper")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_bolt"})
    model("kinetic_sniper", parts["frame"] + parts["barrel"] + parts["bolt"], GUN_DISPLAY, overrides, group="kinetic_sniper")


# ============================================================================ ametralladora ligera
# Ametralladora de cinta clásica (tier 2): cajón de chapa, tapa del alimentador con bisagra atrás, caja de munición
# colgada a la izquierda con la cinta subiendo a la bandeja, guardamanos, empuñadura y culata fija. Las vainas caen por
# debajo. Módulos: 1 = bípode plegado, 2 = cañón pesado, 4 = caja de cinta larga. Boca en -15.4.
LM = {
    "bore": (8.0, 13.0), "front": -15.4,
    "cover_pivot": (8.0, 13.95, 5.0),       # bisagra de la tapa (eje X)
    "case": (8.0, 10.9, 2.6),               # vaina al salir por abajo
}


def lm_frame():
    p = []
    p.append(box(7.0, 11.0, -1.0, 9.0, 13.6, 8.0, "steel_dark"))                   # cajón
    p.append(box(7.15, 13.6, 5.0, 8.85, 13.95, 8.0, "steel_dark"))                 # tapa trasera fija
    p.append(box(7.6, 13.95, 6.2, 8.4, 14.5, 6.9, "steel_dark"))                   # alza (hueca)
    p.append(box(7.6, 14.5, 6.2, 7.82, 14.75, 6.9, "steel_dark"))
    p.append(box(8.18, 14.5, 6.2, 8.4, 14.75, 6.9, "steel_dark"))
    p.append(box(6.9, 12.4, 0.4, 7.02, 13.3, 2.6, "black"))                        # boca de alimentación (izq.)
    p.append(box(8.98, 12.2, 3.0, 9.1, 12.8, 4.6, "steel"))                        # palanca de carga (der.)
    p.append(box(9.1, 12.25, 3.0, 9.6, 12.75, 3.4, "steel"))
    p.append(box(7.4, 10.9, 1.8, 8.6, 11.02, 3.6, "black"))                        # salida de vainas (abajo)
    for z in (0.4, 3.0, 5.6):                                                     # remaches de la chapa
        p.append(box(6.96, 11.4, z, 7.02, 11.6, z + .2, "steel"))
        p.append(box(8.98, 11.4, z, 9.04, 11.6, z + .2, "steel"))
    # guardamanos y tubo de gases
    p.append(box(7.05, 11.15, -7.6, 8.95, 12.55, -1.0, "olive"))
    for z in (-6.8, -5.4, -4.0, -2.6):
        p.append(box(6.98, 11.7, z, 7.07, 12.2, z + .8, "black"))
        p.append(box(8.93, 11.7, z, 9.02, 12.2, z + .8, "black"))
    p += octo(8.0, 12.15, -11.0, -7.6, 0.26, "steel_dark")
    p.append(box(7.55, 11.75, -11.6, 8.45, 13.45, -11.0, "steel_dark"))            # bloque de gases
    # empuñadura, guardamonte y gatillo
    p.append(box(7.25, 7.6, 6.4, 8.75, 10.9, 7.8, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.9, 7.0]}))
    p.append(box(7.75, 10.2, 4.6, 8.25, 10.45, 6.8, "steel_dark"))
    p.append(box(7.75, 10.2, 4.4, 8.25, 11.0, 4.65, "steel_dark"))
    p.append(box(7.86, 10.5, 5.4, 8.14, 11.0, 5.7, "steel_hi"))
    # culata fija
    p.append(box(7.15, 10.6, 8.0, 8.85, 13.0, 12.0, "olive"))
    p.append(box(7.1, 9.8, 12.0, 8.9, 13.0, 19.4, "olive"))
    p.append(box(7.25, 9.2, 15.0, 8.75, 9.8, 19.4, "olive"))
    p.append(box(7.04, 11.2, 13.4, 7.12, 12.2, 17.6, "black"))                     # rebajes laterales
    p.append(box(8.88, 11.2, 13.4, 8.96, 12.2, 17.6, "black"))
    p.append(box(7.0, 9.1, 19.4, 9.0, 13.2, 20.4, "rubber"))
    return p


def lm_barrel(heavy):
    bx, by = LM["bore"]
    f = LM["front"]
    p = octo(bx, by, f + 1.4, -1.0, 0.55 if heavy else 0.42, "graphite" if heavy else "steel_dark", front="black")
    p += octo(bx, by, f, f + 1.4, 0.55 if not heavy else 0.66, "steel", front="black")      # apagallamas
    for z in (f + .3, f + .8):
        p.append(box(7.42 if not heavy else 7.3, 12.9, z, 8.58 if not heavy else 8.7, 13.1, z + .3, "black"))
    p.append(box(7.9, 13.3, -13.8, 8.1, 14.75, -13.5, "steel_dark"))                 # punto de mira
    p.append(box(7.6, 13.3, -13.9, 8.4, 13.6, -13.4, "steel_dark"))
    if heavy:                                                                       # asa para cambiar el cañón
        p.append(box(8.55, 13.0, -6.0, 8.8, 13.3, -5.4, "steel_dark"))
        p.append(box(8.6, 13.3, -6.2, 9.4, 13.6, -2.6, "rubber"))
    return p


def lm_cover():
    p = [box(6.9, 13.6, -0.6, 9.1, 14.3, 5.0, "steel")]
    p.append(box(7.0, 14.3, 3.9, 9.0, 14.5, 4.9, "steel_dark"))                     # pestillo
    p.append(box(7.4, 14.3, 0.2, 8.6, 14.38, 3.4, "steel_dark"))                    # nervio
    return p


def lm_box(long):
    x0, x1 = (4.8, 7.6) if long else (5.2, 7.6)
    y0 = 7.0 if long else 8.0
    z0, z1 = (-0.5, 3.8) if long else (0.0, 3.2)
    p = [box(x0, y0, z0, x1, 11.0, z1, "olive"), box(x0 - .1, 10.6, z0 - .1, x1 + .1, 11.15, z1 + .1, "graphite"),
         box(x0 - .06, y0 + .6, z0 + .5, x0, 10.2, z1 - .5, "graphite")]
    # cinta: cuatro balas subiendo a la boca de alimentación
    for i, (x, y) in enumerate(((6.35, 11.35), (6.5, 11.85), (6.68, 12.35), (6.86, 12.85))):
        p.append(box(x - .15, y - .15, 0.9, x + .15, y + .15, 2.3, "brass"))
        p.append(box(x - .1, y - .1, 0.4, x + .1, y + .1, 0.9, "copper"))
        p.append(box(x - .18, y - .18, 2.3, x + .18, y + .18, 2.5, "steel_dark"))     # eslabón
    return p


def lm_bipod():
    p = [box(7.4, 11.3, -11.0, 8.6, 11.75, -10.2, "steel_dark")]
    for x in (7.0, 8.7):
        p.append(box(x, 11.4, -10.2, x + .3, 11.7, -4.4, "steel"))
        p.append(box(x - .05, 11.35, -4.4, x + .35, 11.75, -4.0, "rubber"))
    return p


def lm_case():
    cx, cy, cz = LM["case"]
    return [box(cx - .16, cy - .16, cz - .7, cx + .16, cy + .16, cz + .7, "brass")]


def light_machine_gun():
    parts = {"frame": lm_frame(), "barrel": lm_barrel(False), "barrel_heavy": lm_barrel(True), "cover": lm_cover(),
             "box": lm_box(False), "box_long": lm_box(True), "bipod": lm_bipod(), "case": lm_case()}
    for name, els in parts.items():
        model(f"fp/light_machine_gun_{name}", els, NONE_DISPLAY, group="light_machine_gun")
    overrides = []
    for m in range(8):
        name = "light_machine_gun" if m == 0 else f"light_machine_gun_m{m}"
        fixed = parts["frame"] + parts["cover"] + lm_barrel(bool(m & 2)) + (parts["bipod"] if m & 1 else [])
        model(f"{name}_mag_out", fixed, GUN_DISPLAY, group="light_machine_gun")
        if m:
            model(name, fixed + lm_box(bool(m & 4)), GUN_DISPLAY, group="light_machine_gun")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_mag_out"})
    model("light_machine_gun", parts["frame"] + parts["cover"] + parts["barrel"] + parts["box"], GUN_DISPLAY, overrides,
          group="light_machine_gun")


# ============================================================================ lanzallamas
# Lanzallamas clásico (tier 2): cuerpo verde oliva, depósito rojo horizontal al costado izquierdo (se desenrosca y se cambia),
# manguera de cobre al cañón, camisa de calor agujereada, boquilla con encendedor y llama piloto, manómetro arriba (la
# aguja marca el combustible), empuñadura delantera vertical con válvula, pistolete y culata tubular. Boca en -14.
FT = {
    "bore": (8.0, 13.0), "front": -14.0,
    "tank_axis": (5.85, 12.5), "tank_z": (-0.4, 5.4), "tank_r": 1.05,
    "gauge": (8.0, 15.05, 3.95),            # centro de la esfera del manómetro (la aguja gira en Z)
    "pilot": (8.0, 12.15, -14.3),           # llama piloto (bajo la boquilla)
}


def ft_frame():
    bx, by = FT["bore"]
    p = octo(bx, by, -12.2, -0.8, 0.45, "steel_dark")                                 # cañón
    p += octo(bx, by, -11.2, -3.6, 0.85, "graphite")                                  # camisa de calor
    for z in (-10.6, -9.2, -7.8, -6.4, -5.0):
        p.append(box(7.13, 12.7, z, 7.17, 13.3, z + .8, "black"))
        p.append(box(8.83, 12.7, z, 8.87, 13.3, z + .8, "black"))
        p.append(box(7.7, 13.83, z, 8.3, 13.87, z + .8, "black"))
    p += octo(bx, by, -12.6, -12.2, 0.6, "steel")
    p += octo(bx, by, -14.0, -12.6, 0.62, "copper", front="black")                      # boquilla
    p += octo(bx, by, -14.0, -13.6, 0.78, "brass", front="black")
    p.append(box(7.6, 11.75, -13.9, 8.4, 12.35, -12.2, "steel"))                       # encendedor
    p.append(box(7.85, 11.95, -14.25, 8.15, 12.25, -13.9, "copper"))
    p.append(box(7.92, 12.35, -12.9, 8.08, 12.55, -12.4, "copper"))
    # cuerpo
    p.append(box(7.0, 11.6, -0.8, 9.0, 13.9, 6.2, "olive"))
    p.append(box(6.95, 12.2, 0.4, 7.0, 13.4, 4.6, "graphite"))                          # placa lateral
    p.append(box(9.0, 12.2, 0.4, 9.05, 13.4, 4.6, "graphite"))
    for z in (0.7, 4.0):
        for x in (6.92, 9.03):
            p.append(box(x, 12.4, z, x + .05, 12.6, z + .2, "steel"))
    # manómetro
    gx, gy, gz = FT["gauge"]
    p.append(box(7.7, 13.9, 3.1, 8.3, 14.2, 3.7, "brass"))
    p.append(box(7.2, 14.25, 3.2, 8.8, 15.85, 3.9, "brass"))
    p.append(box(7.35, 14.4, 3.9, 8.65, 15.7, 3.93, "ceramic"))
    p.append(box(7.95, 14.45, 3.93, 8.05, 14.7, 3.95, "shell_red"))                    # marca de vacío
    # manguera del depósito al cañón
    p.append(box(5.7, 12.35, -1.3, 6.0, 12.65, -0.9, "copper"))
    p.append(box(6.0, 12.35, -1.3, 7.6, 12.65, -1.0, "copper"))
    p.append(box(6.2, 11.6, 0.6, 7.0, 11.9, 1.0, "steel_dark"))                       # abrazaderas del depósito
    p.append(box(6.2, 11.6, 3.8, 7.0, 11.9, 4.2, "steel_dark"))
    # empuñadura delantera vertical y válvula
    p.append(box(7.4, 11.0, -2.4, 8.6, 11.6, -1.4, "steel_dark"))
    p.append(box(7.35, 8.6, -2.3, 8.65, 11.0, -1.3, "rubber"))
    for y in (9.2, 9.9, 10.6):
        p.append(box(7.3, y, -2.35, 8.7, y + .15, -1.25, "graphite"))
    p.append(box(7.75, 10.4, -3.3, 8.25, 10.7, -2.3, "steel"))                         # palanca de la válvula
    p.append(box(7.7, 10.35, -3.6, 8.3, 10.75, -3.3, "shell_red"))
    # pistolete y gatillo
    p.append(box(7.25, 7.6, 6.4, 8.75, 10.9, 7.8, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.9, 7.0]}))
    p.append(box(7.75, 10.2, 4.6, 8.25, 10.45, 6.8, "steel_dark"))
    p.append(box(7.75, 10.2, 4.4, 8.25, 11.6, 4.65, "steel_dark"))
    p.append(box(7.86, 10.5, 5.4, 8.14, 11.6, 5.7, "steel_hi"))
    p.append(box(7.4, 10.9, 6.2, 8.6, 11.6, 8.0, "olive"))
    # culata tubular
    p.append(box(7.6, 12.6, 6.2, 8.4, 13.3, 15.6, "steel"))
    p.append(box(7.6, 10.2, 8.0, 8.4, 10.8, 15.6, "steel"))
    p.append(box(7.65, 10.8, 14.9, 8.35, 12.6, 15.5, "steel"))
    p.append(box(7.0, 9.8, 15.6, 9.0, 13.6, 16.6, "rubber"))
    return p


def ft_tank():
    tx, ty = FT["tank_axis"]
    z0, z1 = FT["tank_z"]
    r = FT["tank_r"]
    p = octo(tx, ty, z0 + .3, z1 - .3, r, "shell_red")
    p += octo(tx, ty, z0, z0 + .3, r * .8, "steel")
    p += octo(tx, ty, z1 - .3, z1, r * .8, "steel")
    p.append(box(tx - .15, ty + r - .05, 1.4, tx + .15, ty + r + .02, 3.6, "ceramic"))     # franja (se ve al girar)
    p.append(box(tx - r - .02, ty - .4, 1.8, tx - r + .05, ty + .4, 3.4, "ceramic"))      # etiqueta
    p.append(box(tx - r - .05, ty - .1, 2.2, tx - r + .02, ty + .1, 3.0, "shell_red"))
    p += octo(tx, ty, z0 - .5, z0, 0.35, "brass")                                         # boca roscada
    p.append(box(tx - .5, ty - .12, z1, tx + .5, ty + .12, z1 + .25, "steel"))            # asa trasera
    return p


def ft_needle():
    gx, gy, gz = FT["gauge"]
    return [box(gx - .06, gy - .05, gz, gx + .06, gy + .55, gz + .04, "black")]


def ft_pilot():
    px, py, pz = FT["pilot"]
    return [box(px - .14, py - .14, pz - .5, px + .14, py + .14, pz, "flame"),
            box(px - .08, py - .05, pz - .8, px + .08, py + .2, pz - .5, "flame")]


def flamethrower():
    parts = {"frame": ft_frame(), "tank": ft_tank(), "needle": ft_needle(), "pilot": ft_pilot()}
    for name, els in parts.items():
        model(f"fp/flamethrower_{name}", els, NONE_DISPLAY, group="flamethrower")
    fixed = parts["frame"] + parts["needle"]
    model("flamethrower_tank_out", fixed, GUN_DISPLAY, group="flamethrower")
    model("flamethrower", fixed + parts["tank"], GUN_DISPLAY,
          [{"predicate": {"tecnocinetico:reload": 1}, "model": "tecnocinetico:item/flamethrower_tank_out"}], group="flamethrower")


# ============================================================================ lanzagranadas
# Lanzagranadas de tambor (tier 3), estilo clásico: cañón grueso con aletas, puente superior, tambor que gira una recámara
# por disparo. Para cargar, el tambor sale hacia la izquierda sobre un brazo con bisagra (abajo a la izquierda, eje Z)
# y las granadas entran por detrás. Módulos: 1 = tubo largo, 2 = tambor de seis (si no, de cuatro),
# 4 = palanca de carga (muelle con llave en el costado derecho).
GL = {
    "bore_y": 12.9, "front": -10.0, "front_long": -14.0,
    "hinge": (6.2, 9.4),                    # bisagra del brazo del tambor (eje Z)
    "drum4": {"axis_y": 11.65, "pitch": 1.25, "cham": 0.62, "r": 2.05, "n": 4},
    "drum6": {"axis_y": 11.35, "pitch": 1.55, "cham": 0.55, "r": 2.35, "n": 6},
    "drum_z": (0.6, 5.6),
}


def gl_frame(spring):
    p = []
    p.append(box(5.9, 8.8, 5.6, 10.1, 14.2, 6.3, "steel_dark"))                       # escudo trasero del tambor
    p.append(box(7.0, 9.6, 6.3, 9.0, 13.8, 9.0, "olive"))                             # cajón
    p.append(box(7.3, 13.8, -3.0, 8.7, 14.3, 9.0, "steel_dark"))                      # puente superior
    p.append(box(7.55, 14.3, 7.4, 8.45, 15.0, 8.0, "steel_dark"))                     # alza
    p.append(box(7.55, 15.0, 7.4, 7.8, 15.3, 8.0, "steel_dark"))
    p.append(box(8.2, 15.0, 7.4, 8.45, 15.3, 8.0, "steel_dark"))
    p.append(box(7.9, 14.3, -2.6, 8.1, 15.3, -2.2, "steel_dark"))                     # punto de mira
    p.append(box(7.6, 14.3, -2.7, 8.4, 14.6, -2.1, "steel_dark"))
    p.append(box(5.9, 8.8, -0.2, 10.1, 9.6, 0.6, "steel_dark"))                       # travesaño delantero (bajo)
    p.append(box(8.6, 9.6, -0.2, 10.1, 14.2, 0.6, "steel_dark"))                      # montante derecho
    p.append(box(5.9, 9.6, 5.6, 6.6, 10.4, 6.3, "steel_hi"))                          # retén del brazo
    # pistolete, guardamonte, gatillo
    p.append(box(7.25, 6.4, 8.0, 8.75, 9.6, 9.4, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 9.6, 8.6]}))
    p.append(box(7.75, 8.9, 6.4, 8.25, 9.15, 8.4, "steel_dark"))
    p.append(box(7.75, 8.9, 6.3, 8.25, 9.6, 6.55, "steel_dark"))
    p.append(box(7.86, 9.1, 7.2, 8.14, 9.6, 7.5, "steel_hi"))
    # empuñadura delantera bajo el cañón
    p.append(box(7.4, 11.5, -6.4, 8.6, 11.9, -3.2, "steel_dark"))
    p.append(box(7.35, 8.8, -5.6, 8.65, 11.5, -4.3, "rubber"))
    for y in (9.4, 10.1, 10.8):
        p.append(box(7.3, y, -5.65, 8.7, y + .15, -4.25, "graphite"))
    # culata plegable (tubo y cantonera)
    p.append(box(7.55, 12.4, 9.0, 8.45, 13.2, 17.0, "steel"))
    p.append(box(7.55, 9.9, 9.0, 8.45, 10.5, 12.0, "steel"))
    p.append(box(7.6, 10.5, 11.4, 8.4, 12.4, 12.0, "steel"))
    p.append(box(7.0, 9.6, 17.0, 9.0, 13.6, 18.0, "rubber"))
    if spring:                                                                        # palanca de carga: muelle con llave
        p += octo(10.65, 11.6, 1.2, 4.8, 0.55, "copper")
        for z in (1.6, 2.4, 3.2, 4.0):
            p.append(box(11.15, 11.45, z, 11.25, 11.75, z + .3, "brass"))
        p.append(box(10.4, 11.3, 4.8, 11.2, 11.9, 5.6, "brass"))
    return p


def gl_barrel(long):
    by = GL["bore_y"]
    f = GL["front_long"] if long else GL["front"]
    p = octo(8.0, by, f + .6, 0.6, 1.0, "steel_dark", front="black")
    p += octo(8.0, by, f, f + .6, 1.15, "steel" if long else "steel_dark", front="black")
    for z in range(int(f) + 2, -1, 2):                                                # aletas
        p.append(box(6.95, by - .15, z, 7.05, by + .15, z + 1.0, "black"))
        p.append(box(8.95, by - .15, z, 9.05, by + .15, z + 1.0, "black"))
    return p


def gl_drum(six):
    d = GL["drum6" if six else "drum4"]
    ay, r, n, pc, ch = d["axis_y"], d["r"], d["n"], d["pitch"], d["cham"]
    z0, z1 = GL["drum_z"]
    p = octo(8.0, ay, z0, z1, r, "steel_dark")
    for k in range(n):
        a = math.pi / 2 + 2 * math.pi * k / n
        cx, cy = 8 + pc * math.cos(a), ay + pc * math.sin(a)
        p += octo(cx, cy, z0 - .03, z0, ch, "black")                                  # bocas delante
        p += octo(cx, cy, z1, z1 + .03, ch, "black")                                  # y detrás
    p += octo(8.0, ay, z0 - .2, z1 + .2, 0.35, "steel_hi")                             # eje
    if six:
        p += octo(8.0, ay, 2.9, 3.3, r + .08, "brass")                                  # banda de latón
    return p


def gl_crane(six):
    """Brazo del tambor: de la bisagra (abajo a la izquierda) al eje, delante del tambor."""
    ay = GL["drum6" if six else "drum4"]["axis_y"]
    hx, hy = GL["hinge"]
    p = octo(hx, hy, -0.2, 5.6, 0.3, "steel_hi")                                       # pasador de la bisagra
    p.append(box(hx - .3, hy, -0.15, 8.3, ay + .3, 0.35, "steel_dark",
                 rot={"axis": "z", "angle": 0, "origin": [hx, hy, 0]}))
    return p


def gl_round():
    by = GL["bore_y"]
    z0, z1 = GL["drum_z"]
    p = octo(8.0, by, z0 - .5, z0 + .1, 0.48, "olive")                                # ojiva asomando delante
    p += octo(8.0, by, z0 + .1, z1, 0.5, "brass")                                     # vaina
    p += octo(8.0, by, z1, z1 + .25, 0.56, "brass")                                   # culote
    p += octo(8.0, by, z1 + .25, z1 + .28, 0.15, "steel_hi")                          # pistón
    return p


def grenade_launcher():
    parts = {"frame": gl_frame(False), "frame_spring": gl_frame(True), "barrel": gl_barrel(False),
             "barrel_long": gl_barrel(True), "drum4": gl_drum(False), "drum6": gl_drum(True),
             "crane4": gl_crane(False), "crane6": gl_crane(True), "round": gl_round()}
    for name, els in parts.items():
        model(f"fp/grenade_launcher_{name}", els, NONE_DISPLAY, group="grenade_launcher")

    def swung(els, dx, dy):                                                          # tambor fuera (icono de recarga)
        out = []
        for e in els:
            e = dict(e)
            e["from"] = [e["from"][0] + dx, e["from"][1] + dy, e["from"][2]]
            e["to"] = [e["to"][0] + dx, e["to"][1] + dy, e["to"][2]]
            if "rotation" in e:
                r = dict(e["rotation"]); o = r["origin"]; r["origin"] = [o[0] + dx, o[1] + dy, o[2]]; e["rotation"] = r
            out.append(e)
        return out

    overrides = []
    for m in range(8):
        name = "grenade_launcher" if m == 0 else f"grenade_launcher_m{m}"
        six = bool(m & 2)
        fixed = gl_frame(bool(m & 4)) + gl_barrel(bool(m & 1))
        drum = gl_drum(six) + gl_crane(six)
        model(f"{name}_open", fixed + swung(drum, -3.6, -0.6), GUN_DISPLAY, group="grenade_launcher")
        if m:
            model(name, fixed + drum, GUN_DISPLAY, group="grenade_launcher")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_open"})
    model("grenade_launcher", gl_frame(False) + gl_barrel(False) + gl_drum(False) + gl_crane(False), GUN_DISPLAY, overrides,
          group="grenade_launcher")

# ============================================================================ minigun
# Ametralladora rotativa de mano (tier 3): seis cañones que giran alrededor del eje (8, 5.1) (bajo: se lleva colgada a la
# cadera), abrazaderas, carcasa del rotor, cajón, asa superior para llevarla, empuñadura lateral izquierda (mano izquierda)
# y empuñadura trasera con gatillo (derecha),
# caja de munición colgada a la izquierda con un canal de alimentación lleno de balas hasta el cajón y ventana de vainas a
# la derecha. Módulos: 1 = motor de arranque (al costado derecho), 2 = caja de munición grande, 4 = camisa de
# refrigeración (agujereada, alrededor de los cañones). Boca en -12.5.
MG = {"axis": (8.0, 5.1), "front": -12.5, "case": (9.9, 4.6, 3.6)}


def mg_barrels(phase=0.0):
    ax, ay = MG["axis"]
    f = MG["front"]
    p = []
    for k in range(6):
        a = math.radians(phase + 60 * k + 30)
        cx, cy = ax + 1.3 * math.cos(a), ay + 1.3 * math.sin(a)
        p += octo(cx, cy, f, -2.2, 0.36, "steel_dark", front="black")
    p += octo(ax, ay, -11.7, -11.1, 1.85, "steel")                                       # abrazadera delantera
    p += octo(ax, ay, -6.6, -6.1, 1.8, "steel")                                          # abrazadera central
    p += octo(ax, ay, f + .2, -2.2, 0.45, "steel_hi")                                    # eje central
    # marca en una abrazadera para que se note el giro
    a = math.radians(phase + 30)
    mx, my = ax + 1.75 * math.cos(a), ay + 1.75 * math.sin(a)
    p.append(box(mx - .2, my - .2, -11.8, mx + .2, my + .2, -11.0, "shell_red"))
    return p


def mg_frame():
    ax, ay = MG["axis"]
    p = octo(ax, ay, -2.2, 0.4, 2.0, "steel_dark")                                       # carcasa del rotor
    p += octo(ax, ay, -2.3, -2.2, 1.5, "black")
    p.append(box(6.2, 3.0, 0.4, 9.8, 7.2, 9.6, "graphite"))                              # cajón
    for z in (1.2, 3.4, 5.6, 7.8):
        p.append(box(6.14, 3.6, z, 6.2, 6.6, z + .3, "steel"))                           # nervios
        p.append(box(9.8, 3.6, z, 9.86, 6.6, z + .3, "steel"))
    p.append(box(9.8, 4.1, 2.8, 9.9, 5.1, 4.6, "black"))                                 # ventana de vainas (der.)
    p.append(box(6.0, 3.8, 1.8, 6.2, 5.6, 4.2, "steel_dark"))                            # entrada del canal (izq.)
    # asa superior
    for z in (1.6, 7.0):
        p.append(box(7.5, 7.2, z, 8.5, 8.9, z + .7, "steel"))
    p.append(box(7.35, 8.9, 1.2, 8.65, 9.7, 8.0, "rubber"))
    for z in (2.6, 3.6, 4.6, 5.6):
        p.append(box(7.3, 9.2, z, 8.7, 9.35, z + .3, "graphite"))
    # empuñadura lateral izquierda (mano izquierda): soporte y mango vertical delante del cajón
    p.append(box(4.8, 4.8, -0.9, 6.2, 5.4, -0.1, "steel_dark"))
    p.append(box(4.1, 2.2, -1.0, 5.1, 5.0, 0.0, "rubber"))
    for y in (2.8, 3.5, 4.2):
        p.append(box(4.05, y, -1.05, 5.15, y + .15, 0.05, "graphite"))
    # empuñadura trasera con gatillo
    p.append(box(7.0, 3.4, 9.6, 9.0, 6.6, 10.6, "graphite"))
    p.append(box(7.25, 0.4, 10.0, 8.75, 3.6, 11.4, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 3.6, 10.6]}))
    p.append(box(7.75, 2.9, 8.6, 8.25, 3.15, 10.2, "steel_dark"))
    p.append(box(7.75, 2.9, 8.4, 8.25, 3.4, 8.65, "steel_dark"))
    p.append(box(7.86, 3.0, 9.3, 8.14, 3.4, 9.6, "shell_red"))
    p.append(box(7.2, 6.6, 9.6, 8.8, 7.0, 11.0, "steel_dark"))                            # tapa trasera
    return p


def mg_motor():
    return octo(10.6, 5.1, 0.6, 4.2, 0.85, "copper") + [box(10.4, 6.0, 1.2, 10.8, 6.6, 3.6, "steel_hi"),
                                                          box(10.2, 3.6, 0.8, 11.0, 3.9, 4.0, "steel_dark")]


def mg_jacket():
    ax, ay = MG["axis"]
    p = octo(ax, ay, -10.8, -2.6, 2.1, "steel_dark")
    for z in (-10.0, -8.6, -7.2, -5.8, -4.4):
        p.append(box(5.85, 4.7, z, 5.92, 5.5, z + .8, "black"))
        p.append(box(10.08, 4.7, z, 10.15, 5.5, z + .8, "black"))
        p.append(box(7.6, 7.15, z, 8.4, 7.22, z + .8, "black"))
    return p


def mg_box(big):
    x0, y0, z0, z1 = (2.6, -0.8, 0.0, 6.4) if big else (3.4, 0.2, 0.6, 5.4)
    p = [box(x0, y0, z0, 5.8, 3.4, z1, "olive"), box(x0 - .1, 3.0, z0 - .1, 5.9, 3.55, z1 + .1, "graphite"),
         box(x0 - .06, y0 + .6, z0 + .6, x0, 2.6, z1 - .6, "graphite"),
         box(5.8, 1.0, z0 + 1.0, 5.86, 2.0, z0 + 2.0, "steel_hi")]                       # cierre
    # canal de alimentación: de la tapa de la caja a la entrada del cajón, con balas
    for i, (x, y) in enumerate(((5.2, 3.8), (5.6, 4.3), (5.95, 4.75))):
        p.append(box(x - .35, y - .3, 2.0, x + .35, y + .3, 4.0, "steel_dark"))
        p.append(box(x - .2, y + .3, 2.3, x + .2, y + .36, 3.7, "brass"))
    return p


def mg_case():
    cx, cy, cz = MG["case"]
    return [box(cx - .16, cy - .16, cz - .6, cx + .16, cy + .16, cz + .6, "brass")]


def minigun():
    parts = {"frame": mg_frame(), "barrels": mg_barrels(), "motor": mg_motor(), "jacket": mg_jacket(),
             "box": mg_box(False), "box_big": mg_box(True), "case": mg_case()}
    for name, els in parts.items():
        model(f"fp/minigun_{name}", els, NONE_DISPLAY, group="minigun")
    over = []
    for m in range(8):
        pre = "minigun" if m == 0 else f"minigun_m{m}"
        fixed = mg_frame() + (mg_motor() if m & 1 else []) + (mg_jacket() if m & 4 else [])
        box_ = mg_box(bool(m & 2))
        if m:
            model(pre, fixed + mg_barrels(0) + box_, GUN_DISPLAY, group="minigun")
            over.append({"predicate": {"tecnocinetico:modules": m}, "model": f"tecnocinetico:item/{pre}"})
        model(f"{pre}_s1", fixed + mg_barrels(20) + box_, GUN_DISPLAY, group="minigun")
        model(f"{pre}_s2", fixed + mg_barrels(40) + box_, GUN_DISPLAY, group="minigun")
        model(f"{pre}_box_out", fixed + mg_barrels(0), GUN_DISPLAY, group="minigun")
        pm = {"tecnocinetico:modules": m} if m else {}
        over += [{"predicate": {**pm, "tecnocinetico:spin": 0.5}, "model": f"tecnocinetico:item/{pre}_s1"},
                 {"predicate": {**pm, "tecnocinetico:spin": 1.0}, "model": f"tecnocinetico:item/{pre}_s2"},
                 {"predicate": {**pm, "tecnocinetico:reload": 1}, "model": f"tecnocinetico:item/{pre}_box_out"}]
    model("minigun", mg_frame() + mg_barrels(0) + mg_box(False), GUN_DISPLAY, over, group="minigun")


# ============================================================================ rifle de riel
# Rifle de Riel (tier 3): acelerador de dos raíles paralelos (a izquierda y derecha del eje (8, 13)) con franjas de
# cinetrita en la cara interior, abrazaderas aislantes de cerámica, bus inferior, cajón de inercita, banco de
# condensadores a la derecha, mira telescópica integrada, cargador de balas bajo el cajón y culata con carrillera.
# Al cargar se encienden segmentos de cinetrita a lo largo de los raíles (pieza "seg", movida por Java).
# Módulos: 1 = condensadores rápidos (segundo banco a la izquierda), 2 = bobinas de sobrecarga, 4 = raíles reforzados.
RR = {"front": -15.4, "seg_z": (-3.6, -1.6), "seg_step": 2.6, "segs": 6, "eye": (8.0, 15.3, 9.8)}


def rr_frame():
    p = []
    p.append(box(6.9, 10.2, -1.0, 9.1, 13.8, 8.2, "inercita"))                        # cajón
    p.append(box(6.85, 12.4, 0.0, 6.9, 13.2, 6.0, "graphite"))
    p.append(box(7.2, 11.0, -12.5, 8.8, 11.5, -1.0, "steel"))                          # bus inferior
    p.append(box(7.4, 10.4, -8.0, 8.6, 11.0, -2.0, "rubber"))                          # guardamanos bajo el bus
    # banco de condensadores (derecha)
    p.append(box(9.1, 10.6, -0.8, 10.5, 13.4, 6.4, "graphite"))
    for z in (-0.4, 1.8, 4.0):
        p.append(box(9.3, 10.8, z, 10.3, 13.0, z + 1.6, "copper"))
        p.append(box(9.25, 13.0, z - .1, 10.35, 13.35, z + 1.7, "ceramic"))
    # mira telescópica integrada
    for z in (3.6, 7.0):
        p.append(box(7.6, 13.8, z, 8.4, 14.8, z + .5, "steel"))
    p += octo(8.0, 15.3, 2.0, 9.0, 0.55, "graphite")
    p += octo(8.0, 15.3, 0.9, 2.0, 0.85, "steel", front="glass")
    p += octo(8.0, 15.3, 9.0, 9.8, 0.68, "rubber")
    p.append(box(7.7, 15.75, 5.2, 8.3, 16.25, 5.8, "steel_hi"))                        # torreta
    # pistolete, guardamonte, gatillo
    p.append(box(7.25, 6.8, 6.6, 8.75, 10.2, 8.0, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.2, 7.2]}))
    p.append(box(7.75, 9.5, 4.6, 8.25, 9.75, 6.8, "steel_dark"))
    p.append(box(7.75, 9.5, 4.4, 8.25, 10.2, 4.65, "steel_dark"))
    p.append(box(7.86, 9.8, 5.5, 8.14, 10.2, 5.8, "steel_hi"))
    # culata con carrillera
    p.append(box(7.1, 9.6, 8.2, 8.9, 13.4, 17.0, "inercita"))
    p.append(box(7.2, 13.4, 9.6, 8.8, 14.2, 14.0, "graphite"))
    p.append(box(7.04, 10.4, 10.6, 7.1, 12.6, 15.6, "black"))
    p.append(box(8.9, 10.4, 10.6, 8.96, 12.6, 15.6, "black"))
    p.append(box(7.0, 9.3, 17.0, 9.0, 13.6, 18.0, "rubber"))
    return p


def rr_rails(reinforced):
    f = RR["front"]
    mat = "steel_hi" if reinforced else "inercita"
    p = [box(6.4, 11.9, f, 7.0, 14.1, -1.0, mat), box(9.0, 11.9, f, 9.6, 14.1, -1.0, mat)]
    p.append(box(7.0, 12.5, f + .2, 7.06, 13.5, -1.2, "glass"))                        # cinetrita (apagada)
    p.append(box(8.94, 12.5, f + .2, 9.0, 13.5, -1.2, "glass"))
    p.append(box(6.55, 14.1, f + .2, 6.85, 14.14, -1.2, "glass"))                      # franja de arriba
    p.append(box(9.15, 14.1, f + .2, 9.45, 14.14, -1.2, "glass"))
    for z in ((-14.8,) if reinforced else ()) + (-12.0, -7.2, -2.4):
        p.append(box(6.35, 14.1, z, 9.65, 14.5, z + .65, "ceramic"))                   # abrazadera aislante
        p.append(box(6.35, 11.5, z, 9.65, 11.9, z + .65, "ceramic"))
    p.append(box(6.3, 11.8, f - .3, 9.7, 14.2, f, "steel_dark"))                       # placa de boca (con hueco)
    p.append(box(7.4, 12.4, f - .32, 8.6, 13.6, f - .3, "black"))
    return p


def rr_coils():
    p = []
    for z in (-14.2, -10.4, -5.2):
        p.append(box(6.1, 14.1, z, 9.9, 14.6, z + .5, "copper"))
        p.append(box(6.1, 11.4, z, 9.9, 11.9, z + .5, "copper"))
        p.append(box(6.1, 11.9, z, 6.4, 14.1, z + .5, "copper"))
        p.append(box(9.6, 11.9, z, 9.9, 14.1, z + .5, "copper"))
    return p


def rr_bank2():
    p = [box(5.5, 10.6, -0.8, 6.9, 13.4, 6.4, "graphite")]
    for z in (-0.4, 1.8, 4.0):
        p.append(box(5.7, 10.8, z, 6.7, 13.0, z + 1.6, "copper"))
        p.append(box(5.65, 13.0, z - .1, 6.75, 13.35, z + 1.7, "ceramic"))
    return p


def rr_mag():
    p = [box(7.35, 7.4, 3.4, 8.65, 10.2, 6.4, "graphite"), box(7.25, 7.1, 3.3, 8.75, 7.5, 6.5, "steel"),
         box(7.3, 7.8, 3.6, 7.36, 9.8, 6.2, "copper")]
    return p


def rr_seg():
    z0, z1 = RR["seg_z"]
    return [box(7.06, 12.6, z0, 7.16, 13.4, z1, "cyan"), box(8.84, 12.6, z0, 8.94, 13.4, z1, "cyan"),
            box(7.6, 12.85, z0, 8.4, 13.15, z1, "cyan"),                                 # chispa central
            box(6.55, 14.14, z0, 6.85, 14.2, z1, "cyan"), box(9.15, 14.14, z0, 9.45, 14.2, z1, "cyan")]


def rail_rifle():
    parts = {"frame": rr_frame(), "rails": rr_rails(False), "rails_reinforced": rr_rails(True), "coils": rr_coils(),
             "bank2": rr_bank2(), "mag": rr_mag(), "seg": rr_seg()}
    for name, els in parts.items():
        model(f"fp/rail_rifle_{name}", els, NONE_DISPLAY, group="rail_rifle")
    overrides = []
    for m in range(8):
        name = "rail_rifle" if m == 0 else f"rail_rifle_m{m}"
        fixed = rr_frame() + rr_rails(bool(m & 4)) + (rr_bank2() if m & 1 else []) + (rr_coils() if m & 2 else [])
        model(f"{name}_mag_out", fixed, GUN_DISPLAY, group="rail_rifle")
        if m:
            model(name, fixed + rr_mag(), GUN_DISPLAY, group="rail_rifle")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_mag_out"})
    model("rail_rifle", rr_frame() + rr_rails(False) + rr_mag(), GUN_DISPLAY, overrides, group="rail_rifle")


# ============================================================================ cañón de impulso
# Cañón de Impulso (tier 3): emisor de campana (tres anillos de cobre con radios de inercita alrededor de un canal de
# cerámica con núcleo de cinetrita), cuerpo de inercita con rejillas, célula de impulso tumbada en una bahía del COSTADO
# IZQUIERDO sujeta por una abrazadera con bisagra, empuñadura delantera vertical, pistolete, asa con alza y culata.
# Piezas: frame, clamp (abrazadera, gira alrededor de Z), cell / cell_spent (célula llena / gastada), core (núcleo que
# brilla), ring0..2 (destellos de los anillos al disparar) y los módulos: wide (campana ancha), lens (lente de enfoque),
# regulator (regulador de célula).
PC = {"axis": (8.0, 13.0), "rings": ((-12.4, 2.6), (-10.2, 2.15), (-8.0, 1.7)), "cell": (5.85, 12.3), "cell_z": (-0.6, 4.2),
      "clamp_pivot": (6.55, 14.15)}


def oct_ring(cx, cy, z0, z1, r, t, mat):
    """Anillo octogonal: 4 barras rectas y las mismas giradas 45° (radio exterior r, grosor t)."""
    h = r * math.tan(math.pi / 8)
    bars = [box(cx - h, cy + r - t, z0, cx + h, cy + r, z1, mat), box(cx - h, cy - r, z0, cx + h, cy - r + t, z1, mat),
            box(cx - r, cy - h, z0, cx - r + t, cy + h, z1, mat), box(cx + r - t, cy - h, z0, cx + r, cy + h, z1, mat)]
    e = 0.01
    rot = {"axis": "z", "angle": 45, "origin": [cx, cy, (z0 + z1) / 2]}
    bars += [box(cx - h, cy + r - t, z0 + e, cx + h, cy + r, z1 - e, mat, rot=rot),
             box(cx - h, cy - r, z0 + e, cx + h, cy - r + t, z1 - e, mat, rot=rot),
             box(cx - r, cy - h, z0 + 2 * e, cx - r + t, cy + h, z1 - 2 * e, mat, rot=rot),
             box(cx + r - t, cy - h, z0 + 2 * e, cx + r, cy + h, z1 - 2 * e, mat, rot=rot)]
    return bars


def pc_frame():
    cx, cy = PC["axis"]
    p = []
    for z, r in PC["rings"]:                                                           # anillos del emisor
        p += oct_ring(cx, cy, z, z + .6, r, .45, "copper")
    r0 = PC["rings"][0][1]
    for (x0, y0, x1, y1) in ((cx - .2, cy + 1.25, cx + .2, cy + r0 - .4), (cx - .2, cy - r0 + .4, cx + .2, cy - 1.25),
                             (cx - r0 + .4, cy - .2, cx - 1.25, cy + .2), (cx + 1.25, cy - .2, cx + r0 - .4, cy + .2)):
        p.append(box(x0, y0, -12.6, x1, y1, -7.2, "inercita"))                          # radios que unen los anillos
    p += octo(cx, cy, -12.0, -5.8, 0.85, "ceramic")                                    # canal de enfoque
    p.append(box(cx - .4, cy - .4, -12.05, cx + .4, cy + .4, -12.0, "glass"))           # núcleo visto por la boca
    p.append(box(6.6, 10.6, -6.0, 9.4, 14.6, 6.4, "inercita"))                          # cuerpo
    for z in (-5.0, -3.4, -1.8):
        p.append(box(6.8, 14.6, z, 9.2, 15.0, z + .7, "steel"))                         # rejillas arriba
    p.append(box(9.4, 11.0, -5.0, 9.5, 14.0, 5.4, "graphite"))                         # panel derecho
    for z in (-3.5, 0.0, 3.5):
        p.append(box(9.5, 11.6, z, 9.62, 13.4, z + .5, "black"))
    # bahía de la célula (costado izquierdo): cuna, topes y contactos de cobre
    p.append(box(5.0, 10.9, -1.0, 6.6, 11.25, 4.6, "steel_dark"))
    p.append(box(4.95, 11.25, -1.0, 5.25, 12.3, 4.6, "steel_dark"))
    p.append(box(5.0, 11.25, -1.3, 6.6, 13.7, -1.0, "steel"))
    p.append(box(5.0, 11.25, 4.6, 6.6, 13.7, 4.9, "steel"))
    p.append(box(5.5, 11.9, -1.0, 6.2, 12.7, -0.75, "copper"))
    p.append(box(6.55, 13.95, -1.0, 6.65, 14.35, 4.6, "steel_hi"))                     # bisagra de la abrazadera
    # asa con alza y punto
    p.append(box(7.6, 15.0, -4.4, 8.4, 15.5, 4.4, "steel_dark"))
    p.append(box(7.6, 14.6, 3.8, 8.4, 15.0, 4.4, "steel_dark"))
    p.append(box(7.55, 15.5, 3.4, 8.45, 16.3, 4.0, "steel_dark"))
    p.append(box(7.55, 16.3, 3.4, 7.8, 16.6, 4.0, "steel_dark"))
    p.append(box(8.2, 16.3, 3.4, 8.45, 16.6, 4.0, "steel_dark"))
    p.append(box(7.9, 15.5, -4.2, 8.1, 16.6, -3.8, "steel_dark"))
    # empuñadura delantera vertical
    p.append(box(7.3, 7.4, -4.6, 8.7, 10.6, -3.2, "rubber"))
    p.append(box(7.2, 10.3, -4.8, 8.8, 10.6, -3.0, "steel_dark"))
    # pistolete, guardamonte, gatillo
    p.append(box(7.25, 7.0, 6.8, 8.75, 10.6, 8.2, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.6, 7.4]}))
    p.append(box(7.75, 9.9, 4.8, 8.25, 10.15, 7.0, "steel_dark"))
    p.append(box(7.75, 9.9, 4.6, 8.25, 10.6, 4.85, "steel_dark"))
    p.append(box(7.86, 10.2, 5.7, 8.14, 10.6, 6.0, "steel_hi"))
    # disipadores de cobre detrás del cuerpo y culata
    for x0 in (6.8, 8.5):
        p += octo(x0 + .35, 12.6, 6.4, 9.0, 0.38, "copper")
    p.append(box(7.2, 10.8, 6.4, 8.8, 12.0, 16.0, "graphite"))
    p.append(box(7.2, 12.0, 9.0, 8.8, 13.6, 14.0, "graphite"))
    p.append(box(7.05, 10.4, 16.0, 8.95, 14.0, 17.0, "rubber"))
    return p


def pc_clamp():
    return [box(5.0, 13.95, -0.6, 6.6, 14.35, 4.2, "steel"), box(4.85, 12.9, 0.6, 5.15, 14.35, 3.0, "steel"),
            box(4.8, 13.4, 1.2, 4.9, 13.9, 2.4, "steel_hi")]


def pc_cell(spent):
    cx, cy = PC["cell"]
    z0, z1 = PC["cell_z"]
    p = octo(cx, cy, z0 + .4, z1 - .4, 0.8, "glass" if spent else "cyan")
    p += octo(cx, cy, z0, z0 + .4, 0.85, "steel")
    p += octo(cx, cy, z1 - .4, z1, 0.85, "steel")
    p.append(box(cx - .25, cy - .25, z0 - .2, cx + .25, cy + .25, z0, "copper"))
    return p


def pc_core():
    cx, cy = PC["axis"]
    return [box(cx - .35, cy - .35, -11.9, cx + .35, cy + .35, -6.0, "cyan"), box(cx - .45, cy - .45, -12.02, cx + .45, cy + .45, -11.98, "cyan")]


def pc_ring(i):
    cx, cy = PC["axis"]
    z, r = PC["rings"][i]
    return oct_ring(cx, cy, z - .05, z + .65, r - .42, .2, "cyan")


def pc_wide():
    cx, cy = PC["axis"]
    p = oct_ring(cx, cy, -13.2, -12.6, 3.25, .45, "copper")
    for (x0, y0, x1, y1) in ((cx - .3, cy + 2.4, cx + .3, cy + 3.0), (cx - .3, cy - 3.0, cx + .3, cy - 2.4),
                             (cx - 3.0, cy - .3, cx - 2.4, cy + .3), (cx + 2.4, cy - .3, cx + 3.0, cy + .3)):
        p.append(box(x0, y0, -13.0, x1, y1, -12.4, "inercita"))
    return p


def pc_lens():
    cx, cy = PC["axis"]
    return octo(cx, cy, -13.0, -12.75, 1.3, "glass", front="glass") + oct_ring(cx, cy, -13.1, -12.6, 1.55, .3, "steel")


def pc_regulator():
    return [box(5.0, 9.6, 0.4, 6.6, 10.9, 3.4, "steel"), box(5.2, 9.8, 0.7, 6.4, 10.7, 3.1, "copper"),
            box(4.9, 10.0, 1.5, 5.0, 10.5, 2.3, "ceramic")]


def pulse_cannon():
    parts = {"frame": pc_frame(), "clamp": pc_clamp(), "cell": pc_cell(False), "cell_spent": pc_cell(True), "core": pc_core(),
             "ring0": pc_ring(0), "ring1": pc_ring(1), "ring2": pc_ring(2), "wide": pc_wide(), "lens": pc_lens(),
             "regulator": pc_regulator()}
    for name, els in parts.items():
        model(f"fp/pulse_cannon_{name}", els, NONE_DISPLAY, group="pulse_cannon")
    overrides = []
    for m in range(8):
        name = "pulse_cannon" if m == 0 else f"pulse_cannon_m{m}"
        fixed = pc_frame() + pc_clamp() + (pc_wide() if m & 1 else []) + (pc_lens() if m & 2 else []) \
            + (pc_regulator() if m & 4 else [])
        model(f"{name}_cell_out", fixed, GUN_DISPLAY, group="pulse_cannon")
        if m:
            model(name, fixed + pc_cell(False), GUN_DISPLAY, group="pulse_cannon")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_cell_out"})
    model("pulse_cannon", pc_frame() + pc_clamp() + pc_cell(False), GUN_DISPLAY, overrides, group="pulse_cannon")


# ============================================================================ arco voltaico
# Arco Voltaico (tier 3): dos electrodos de cobre en horquilla (arriba y abajo de la boca) con aislantes de cerámica y
# puntas de cinetrita, cámara de bobina de vidrio con espiras de cobre dentro de una jaula de acero, cuerpo de inercita
# con aisladores y barra de cobre arriba, célula de impulso VERTICAL bajo el cuerpo (se cambia como un cargador),
# guardamanos bajo la cámara, pistolete y culata de esqueleto.
# Piezas: frame, cell / cell_spent, arc (chispa en zigzag entre los electrodos), coil (bobina encendida) y módulos:
# chain (Bobina de Cadena: espiras de latón), ionizer (Ionizador: tercer electrodo lateral), capacitor (Condensador de
# Descarga encima).
AC = {"axis": (8.0, 13.0), "coil_z": (-6.5, -5.2, -3.9, -2.6, -1.3), "cell": (7.1, 6.6, 1.5, 8.9, 10.4, 3.9)}


def ac_frame():
    cx, cy = AC["axis"]
    p = []
    for y0, y1, ty0, ty1 in ((14.2, 14.7, 13.6, 14.2), (11.3, 11.8, 11.8, 12.4)):        # electrodos en horquilla
        p.append(box(7.55, y0, -12.6, 8.45, y1, -7.0, "copper"))
        p.append(box(7.6, ty0, -12.9, 8.4, ty1, -12.3, "copper"))
        p.append(box(7.65, ty0 + .1, -13.1, 8.35, ty1 - .1, -12.9, "cyan"))
        p.append(box(7.3, y0 - .25, -8.6, 8.7, y1 + .25, -7.2, "ceramic"))
    p += octo(cx, cy, -7.0, 0.4, 1.05, "glass")                                         # cámara de la bobina
    for z in AC["coil_z"]:
        p += oct_ring(cx, cy, z, z + .3, 1.3, .25, "copper")
    for x in (6.55, 9.05):                                                             # jaula
        for y in (11.55, 14.05):
            p.append(box(x, y, -7.2, x + .4, y + .4, 0.6, "steel"))
    p.append(box(6.5, 11.5, -7.4, 9.5, 14.5, -7.0, "steel_dark"))                       # placa delantera de la jaula
    p.append(box(7.4, 12.4, -7.42, 8.6, 13.6, -7.4, "black"))
    p.append(box(6.7, 10.4, 0.4, 9.3, 14.4, 7.2, "inercita"))                           # cuerpo
    p.append(box(6.65, 10.9, 4.4, 6.7, 13.6, 6.8, "graphite"))
    for z in (1.0, 3.6):                                                               # aisladores y barra arriba (bajos:
        p.append(box(7.6, 14.4, z, 8.4, 14.75, z + .7, "ceramic"))                     # no tapan la mira)
        p.append(box(7.45, 14.75, z - .15, 8.55, 14.9, z + .85, "brass"))
    p.append(box(7.85, 14.9, 1.0, 8.15, 15.0, 4.45, "copper"))
    # alza y punto
    p.append(box(7.55, 14.4, 6.6, 8.45, 15.0, 7.2, "steel_dark"))
    p.append(box(7.55, 15.0, 6.6, 7.8, 15.4, 7.2, "steel_dark"))
    p.append(box(8.2, 15.0, 6.6, 8.45, 15.4, 7.2, "steel_dark"))
    p.append(box(7.9, 14.4, 0.0, 8.1, 15.4, 0.4, "steel_dark"))
    # brocal de la célula
    p.append(box(6.95, 10.0, 1.3, 9.05, 10.4, 4.1, "steel_dark"))
    # guardamanos bajo la cámara
    p.append(box(7.2, 10.2, -6.6, 8.8, 11.4, 0.4, "rubber"))
    # pistolete, guardamonte, gatillo
    p.append(box(7.25, 7.0, 7.6, 8.75, 10.4, 9.0, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.4, 8.2]}))
    p.append(box(7.75, 9.7, 5.4, 8.25, 9.95, 7.6, "steel_dark"))
    p.append(box(7.75, 9.7, 5.2, 8.25, 10.4, 5.45, "steel_dark"))
    p.append(box(7.86, 10.0, 6.4, 8.14, 10.4, 6.7, "steel_hi"))
    # culata de esqueleto
    p.append(box(7.3, 12.2, 7.2, 8.7, 13.0, 15.6, "steel_dark"))
    p.append(box(7.3, 10.2, 9.6, 8.7, 11.0, 15.6, "steel_dark"))
    p.append(box(7.1, 9.8, 15.6, 8.9, 14.2, 16.6, "rubber"))
    return p


def ac_cell(spent):
    x0, y0, z0, x1, y1, z1 = AC["cell"]
    win = "glass" if spent else "cyan"
    return [box(x0, y0, z0, x1, y1, z1, "graphite"), box(x0 - .05, y0 + .6, z0 + .5, x0, y1 - .5, z1 - .5, win),
            box(x1, y0 + .6, z0 + .5, x1 + .05, y1 - .5, z1 - .5, win), box(x0 - .1, y0 - .3, z0 - .1, x1 + .1, y0, z1 + .1, "steel"),
            box(x0 + .5, y0 + .6, z0 - .05, x1 - .5, y1 - .5, z0, win)]


def ac_arc():
    """Chispa en zigzag entre la punta de arriba (y 13.6) y la de abajo (y 12.4), delante de la boca."""
    pts = [(8.0, 13.6), (8.35, 13.3), (7.7, 13.05), (8.3, 12.8), (7.8, 12.6), (8.0, 12.4)]
    p = []
    for (xa, ya), (xb, yb) in zip(pts, pts[1:]):
        p.append(box(min(xa, xb) - .06, min(ya, yb), -13.0, max(xa, xb) + .06, max(ya, yb), -12.85, "cyan"))
    return p


def ac_coil():
    cx, cy = AC["axis"]
    return [box(cx - .2, cy - .2, -6.8, cx + .2, cy + .2, 0.2, "cyan")]


def ac_chain():
    cx, cy = AC["axis"]
    p = []
    for z in AC["coil_z"]:
        p += oct_ring(cx, cy, z + .55, z + .85, 1.4, .25, "brass")
    return p


def ac_ionizer():
    return [box(9.5, 12.75, -12.0, 9.95, 13.25, -6.8, "copper"), box(9.45, 12.7, -12.4, 10.0, 13.3, -12.0, "ceramic"),
            box(9.55, 12.8, -12.6, 9.9, 13.2, -12.4, "cyan"), box(9.3, 12.5, -7.0, 10.1, 13.5, -6.2, "ceramic")]


def ac_capacitor():
    """En el costado derecho del cuerpo (encima taparía la mira)."""
    return [box(9.3, 10.9, 1.0, 10.5, 13.9, 5.6, "graphite"), box(10.5, 11.3, 1.4, 10.8, 13.5, 2.6, "copper"),
            box(10.5, 11.3, 3.9, 10.8, 13.5, 5.1, "copper")]


def arc_caster():
    parts = {"frame": ac_frame(), "cell": ac_cell(False), "cell_spent": ac_cell(True), "arc": ac_arc(), "coil": ac_coil(),
             "chain": ac_chain(), "ionizer": ac_ionizer(), "capacitor": ac_capacitor()}
    for name, els in parts.items():
        model(f"fp/arc_caster_{name}", els, NONE_DISPLAY, group="arc_caster")
    overrides = []
    for m in range(8):
        name = "arc_caster" if m == 0 else f"arc_caster_m{m}"
        fixed = ac_frame() + (ac_chain() if m & 1 else []) + (ac_ionizer() if m & 2 else []) + (ac_capacitor() if m & 4 else [])
        model(f"{name}_cell_out", fixed, GUN_DISPLAY, group="arc_caster")
        if m:
            model(name, fixed + ac_cell(False), GUN_DISPLAY, group="arc_caster")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 1},
                          "model": f"tecnocinetico:item/{name}_cell_out"})
    model("arc_caster", ac_frame() + ac_cell(False), GUN_DISPLAY, overrides, group="arc_caster")


# ============================================================================ pistola cinética
# Pistola semiautomática de armazón de polímero (la primera arma del mod). Misma geometría base que la de
# pistol_gen.py (que ahora solo hace los iconos de los módulos). Corredera que retrocede al disparar y se queda
# abierta con el cargador vacío; cargador que cae por el eje de la empuñadura.
# Piezas: frame (armazón, empuñadura, cañón), slide (corredera con miras), mag, mag_ext, round (bala de arriba) y
# módulos: optic (+ optic_dot luminoso), comp_inercita (Cañón de Inercita), magwell (Acelerador de Recarga),
# seeker (+ seeker_lens).
KP = {"grip_rot": {"angle": -22.5, "axis": "x", "origin": [8, 11, 11]}, "slide_travel": 2.4}


def kp_frame(inercita=False):
    g = KP["grip_rot"]
    p = [box(7.45, 12.7, 1.35, 8.55, 13.8, 12.0, "steel"),                                  # cañón
         box(7.05, 11.0, 2.6, 8.95, 12.0, 12.6, "rubber"),                                  # armazón
         box(7.2, 11.05, 2.7, 8.8, 11.15, 5.6, "graphite"),                                 # riel bajo el armazón
         box(7.25, 11.1, 12.6, 8.75, 11.8, 13.6, "rubber"),                                 # cola de castor
         box(6.9, 11.65, 6.6, 7.05, 12.0, 8.6, "steel"),                                    # retén de corredera
         box(7.6, 9.6, 5.9, 8.4, 11.0, 6.35, "rubber"), box(7.6, 9.45, 5.9, 8.4, 9.85, 9.6, "rubber"),   # guardamonte
         box(7.85, 10.4, 8.0, 8.15, 11.0, 8.35, "steel_hi"), box(7.85, 9.95, 7.8, 8.15, 10.45, 8.15, "steel_hi"),  # gatillo
         box(7.0, 5.6, 9.1, 9.0, 11.0, 12.6, "rubber", rot=g),                              # empuñadura
         box(6.88, 6.4, 9.45, 7.0, 10.3, 12.25, "graphite", rot=g),                         # cachas texturizadas
         box(9.0, 6.4, 9.45, 9.12, 10.3, 12.25, "graphite", rot=g),
         box(7.05, 6.2, 12.6, 8.95, 10.6, 12.75, "graphite", rot=g)]                        # dorso
    if not inercita:
        p.append(box(7.15, 12.2, 0.4, 8.85, 14.3, 1.6, "steel_dark", front="black"))       # compensador
        p.append(box(7.75, 12.95, 0.35, 8.25, 13.55, 0.4, "black"))
    return p


def kp_slide():
    return [box(7.0, 12.0, 2.25, 9.0, 14.5, 13.0, "steel_dark"),
            box(7.15, 12.2, 1.6, 8.85, 14.3, 2.25, "steel", front="black"),
            box(7.3, 12.3, 13.0, 8.7, 14.2, 13.15, "steel"),
            box(8.95, 12.9, 4.0, 9.02, 13.9, 6.6, "black"),                                  # ventana de expulsión (dcha.)
            *[box(6.96, 12.3, z, 7.0, 14.2, z + .2, "black") for z in (10.6, 11.1, 11.6, 12.1)],   # estrías
            *[box(9.0, 12.3, z, 9.04, 14.2, z + .2, "black") for z in (10.6, 11.1, 11.6, 12.1)],
            box(7.05, 14.5, 12.1, 7.6, 15.0, 12.8, "steel_dark"), box(8.4, 14.5, 12.1, 8.95, 15.0, 12.8, "steel_dark"),
            box(7.4, 14.6, 12.08, 7.55, 14.75, 12.1, "brass"), box(8.45, 14.6, 12.08, 8.6, 14.75, 12.1, "brass"),
            box(7.75, 14.5, 2.6, 8.25, 14.95, 3.2, "steel_dark"), box(7.92, 14.65, 3.2, 8.08, 14.8, 3.22, "brass")]


def kp_mag(ext):
    g = KP["grip_rot"]
    p = [box(7.25, 5.65, 9.5, 8.75, 10.5, 12.0, "steel", rot=g)]
    if ext:
        p += [box(7.25, 2.9, 9.5, 8.75, 5.65, 12.0, "steel", rot=g), box(7.1, 2.3, 9.15, 8.9, 2.9, 12.65, "inercita", rot=g)]
    else:
        p.append(box(7.1, 5.0, 9.15, 8.9, 5.6, 12.65, "rubber", rot=g))
    return p


def kp_round():
    g = KP["grip_rot"]
    return [box(7.6, 10.5, 10.2, 8.4, 10.85, 11.4, "brass", rot=g), box(7.65, 10.52, 9.9, 8.35, 10.83, 10.2, "copper", rot=g)]


def kp_optic():
    return [box(7.35, 14.5, 8.6, 8.65, 14.75, 10.9, "steel"),
            box(7.15, 14.75, 8.9, 8.85, 15.0, 10.6, "steel_dark"), box(7.15, 16.1, 8.9, 8.85, 16.35, 10.6, "steel_dark"),
            box(7.15, 15.0, 8.9, 7.4, 16.1, 10.6, "steel_dark"), box(8.6, 15.0, 8.9, 8.85, 16.1, 10.6, "steel_dark"),
            box(7.4, 15.0, 10.55, 8.6, 15.15, 10.6, "graphite")]


def kp_optic_dot():
    return [box(7.96, 15.51, 8.96, 8.04, 15.59, 9.0, "shell_red")]


def kp_comp_inercita():
    return [box(7.1, 12.15, -1.8, 8.9, 14.35, 1.6, "inercita", front="black"),
            box(7.75, 12.95, -1.85, 8.25, 13.55, -1.8, "black"),
            *[box(7.05, 14.1, z, 8.95, 14.4, z + .4, "black") for z in (-1.2, -.4, .4)]]       # puertos del compensador


def kp_magwell():
    g = KP["grip_rot"]
    return [box(6.75, 5.15, 8.85, 9.25, 6.2, 12.95, "steel", rot=g), box(6.7, 5.1, 8.8, 9.3, 5.25, 13.0, "brass", rot=g)]


def kp_seeker():
    return [box(7.4, 10.75, 2.7, 8.6, 11.0, 5.5, "steel"), box(7.25, 9.85, 2.85, 8.75, 10.75, 5.3, "copper"),
            box(7.05, 10.05, 4.5, 7.25, 10.55, 5.2, "copper"), box(8.75, 10.05, 4.5, 8.95, 10.55, 5.2, "copper")]


def kp_seeker_lens():
    return [box(7.5, 10.0, 2.78, 8.5, 10.6, 2.85, "brass")]


def kinetic_pistol():
    parts = {"frame": kp_frame(), "frame_inercita": kp_frame(True), "slide": kp_slide(), "mag": kp_mag(False),
             "mag_ext": kp_mag(True), "round": kp_round(), "optic": kp_optic(), "optic_dot": kp_optic_dot(),
             "comp_inercita": kp_comp_inercita(), "magwell": kp_magwell(), "seeker": kp_seeker(), "seeker_lens": kp_seeker_lens()}
    for name, els in parts.items():
        model(f"fp/kinetic_pistol_{name}", els, NONE_DISPLAY, group="kinetic_pistol")
    back = KP["slide_travel"]
    overrides = []
    for m in range(32):                                   # OPTIC 1, EXTENDED_MAG 2, INERCITA_BARREL 4, QUICK_RELOAD 8, SEEKER 16
        name = "kinetic_pistol" if m == 0 else f"kinetic_pistol_m{m}"
        top = kp_slide() + (kp_optic() + kp_optic_dot() if m & 1 else [])
        fixed = kp_frame(bool(m & 4)) + (kp_comp_inercita() if m & 4 else []) + (kp_magwell() if m & 8 else []) \
            + (kp_seeker() + kp_seeker_lens() if m & 16 else [])
        model(f"{name}_open", fixed + move(top, 0, 0, back), GUN_DISPLAY, group="kinetic_pistol")
        if m:
            model(name, fixed + top + kp_mag(bool(m & 2)), GUN_DISPLAY, group="kinetic_pistol")
            overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": 0},
                              "model": f"tecnocinetico:item/{name}"})
        overrides.append({"predicate": {"tecnocinetico:modules": m, "tecnocinetico:reload": .01},
                          "model": f"tecnocinetico:item/{name}_open"})
    model("kinetic_pistol", kp_frame() + kp_slide() + kp_mag(False), GUN_DISPLAY, overrides, group="kinetic_pistol")


# ============================================================================ arco de poleas (solo primera persona)
# El modelo del objeto (inventario, tercera persona) sigue siendo el de compound_bow_gen.py (diagonal, como el arco de
# Minecraft). Aquí, las piezas para la primera persona: arco VERTICAL en el plano YZ (x = 8), flecha hacia -Z.
# Piezas: frame (cuerpo, palas, cables), cam / cam_copper (polea de arriba; la de abajo es la misma movida CB["cam_dy"]),
# line (tramo de cuerda de 1 bloque a lo largo de +Z: el animador lo estira y orienta), arrow (con la muesca en
# CB["nock"]), sight + sight_pins (Visor de Pines, puntas luminosas) y stabilizer.
CB = {"grip": (8, 7.8, 4.5), "nock": (8, 10.2, 7.05), "cam": (8, 20.4, 6.0), "cam_dy": -24.8, "sight": (8, 12.2, 1.5),
      "limb_deg": 22.5}


def cb_frame():
    a = CB["limb_deg"]
    cy, cz = CB["cam"][1], CB["cam"][2]
    cly = cy + CB["cam_dy"]
    up = {"axis": "x", "angle": a, "origin": [8, 15.7, 3.9]}
    lo = {"axis": "x", "angle": -a, "origin": [8, 0.3, 3.9]}
    return [box(7.3, 0.3, 3.0, 8.7, 6.0, 4.4, "steel", side="rust"),                          # cuerpo de abajo
            box(7.25, 6.0, 3.6, 8.75, 9.6, 5.4, "tape"),                                     # empuñadura con cinta
            box(7.2, 6.0, 3.55, 8.8, 6.3, 5.45, "leather"), box(7.2, 9.3, 3.55, 8.8, 9.6, 5.45, "leather"),
            box(7.3, 9.6, 3.0, 8.9, 9.95, 4.6, "steel_dark"),                                # repisa de la flecha
            box(7.75, 9.95, 3.4, 8.25, 10.06, 4.0, "brass"),                                 # apoyo
            box(8.45, 9.95, 3.0, 9.6, 15.5, 4.4, "steel", side="rust"),                      # cuerpo de arriba (ventana)
            box(7.3, 14.6, 3.0, 8.45, 15.5, 4.4, "steel"),
            box(7.2, 15.2, 2.9, 8.8, 16.2, 4.9, "steel_dark"), box(7.2, -0.4, 2.9, 8.8, 0.6, 4.9, "steel_dark"),   # bolsillos
            box(7.45, 15.6, 3.5, 8.55, 20.9, 4.3, "steel_dark", side="steel", rot=up),       # palas (ballestas)
            box(7.55, 15.9, 4.3, 8.45, 19.6, 4.5, "rust", rot=up),
            box(7.45, -4.9, 3.5, 8.55, 0.4, 4.3, "steel_dark", side="steel", rot=lo),
            box(7.55, -3.6, 4.3, 8.45, 0.1, 4.5, "rust", rot=lo),
            box(8.75, 11.4, 4.4, 9.05, 11.7, 8.4, "steel_hi"),                               # guía de cables
            box(8.55, 11.25, 7.9, 9.15, 11.85, 8.5, "graphite"),
            box(8.3, cly + .4, cz - .4, 8.42, cy - .4, cz - .26, "steel_dark"),              # cables entre poleas
            box(8.58, cly + .4, cz + .2, 8.7, cy - .4, cz + .34, "steel_dark")]


def cb_cam(mat):
    _, cy, cz = CB["cam"]
    r45 = {"axis": "x", "angle": 45, "origin": [8, cy, cz]}
    return [box(7.55, cy - 1.1, cz - 1.1, 8.45, cy + 1.1, cz + 1.1, mat),
            box(7.62, cy - 1.0, cz - 1.0, 8.38, cy + 1.0, cz + 1.0, mat, rot=r45),
            box(7.4, cy - .25, cz - .25, 8.6, cy + .25, cz + .25, "steel_hi"),
            box(7.45, cy + .5, cz - .2, 8.55, cy + .9, cz + .2, "steel_dark")]               # perno: marca el giro


def cb_line(mat="ceramic", t=.07):
    return [box(8 - t, 8 - t, 0, 8 + t, 8 + t, 16, mat)]


def cb_arrow():
    _, y, z = CB["nock"]
    return [box(7.86, y - .14, z - 20, 8.14, y + .14, z, "wood"),
            box(7.7, y - .3, z - 21.4, 8.3, y + .3, z - 20, "rust", side="steel_hi"),
            box(7.96, y - .08, z - 21.9, 8.04, y + .08, z - 21.4, "steel_hi"),
            box(7.95, y - .55, z - 2.4, 8.05, y + .55, z - .5, "shell_red"),               # plumas
            box(7.45, y - .05, z - 2.4, 8.55, y + .05, z - .5, "ceramic"),
            box(7.9, y - .18, z - .2, 8.1, y + .18, z + .05, "brass")]                      # culatín


def cb_sight():
    return [box(8.6, 13.6, 1.3, 9.2, 14.0, 3.0, "steel_dark"), box(8.6, 13.3, 1.3, 9.2, 13.6, 1.7, "steel_dark"),
            box(7.1, 13.0, 1.3, 8.9, 13.3, 1.7, "steel_dark"), box(7.1, 11.1, 1.3, 8.9, 11.4, 1.7, "steel_dark"),
            box(7.1, 11.4, 1.3, 7.4, 13.0, 1.7, "steel_dark"), box(8.6, 11.4, 1.3, 8.9, 13.0, 1.7, "steel_dark"),
            *[box(8.05, y - .05, 1.45, 8.6, y + .05, 1.55, "steel_hi") for y in (12.5, 12.2, 11.9)]]


def cb_sight_pins():
    return [box(7.95, 12.43, 1.43, 8.05, 12.57, 1.57, "brass"), box(7.95, 12.13, 1.43, 8.05, 12.27, 1.57, "shell_red"),
            box(7.95, 11.83, 1.43, 8.05, 11.97, 1.57, "olive")]


def cb_stabilizer():
    return [box(7.6, 4.4, 2.6, 8.4, 5.2, 3.0, "steel"), box(7.8, 4.6, -6.0, 8.2, 5.0, 2.6, "graphite"),
            box(7.5, 4.3, -7.4, 8.5, 5.3, -6.0, "steel_dark"), box(7.45, 4.25, -7.5, 8.55, 5.35, -7.4, "rust")]


def compound_bow_fp():
    parts = {"frame": cb_frame(), "cam": cb_cam("brass"), "cam_copper": cb_cam("copper"), "line": cb_line(), "arrow": cb_arrow(), "sight": cb_sight(), "sight_pins": cb_sight_pins(),
             "stabilizer": cb_stabilizer()}
    for name, els in parts.items():
        model(f"fp/compound_bow_{name}", els, NONE_DISPLAY, group="compound_bow_fp")


if __name__ == "__main__":
    revolver()
    pipe_shotgun()
    bolt_rifle()
    pump_shotgun()
    semi_rifle()
    kinetic_smg()
    rocket_launcher()
    harpoon_gun()
    assault_rifle()
    kinetic_sniper()
    light_machine_gun()
    flamethrower()
    grenade_launcher()
    minigun()
    rail_rifle()
    pulse_cannon()
    arc_caster()
    kinetic_pistol()
    compound_bow_fp()
    gunkit.flush()
    print("ok: armas por piezas (revólver, escopeta de caño, rifle de cerrojo, escopeta de corredera, rifle semiautomático, subfusil, lanzacohetes, fusil de asalto, francotirador, ametralladora ligera, lanzallamas, lanzagranadas, minigun, rifle de riel, cañón de impulso, arco voltaico, pistola cinética, arco de poleas en primera persona)")
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        import subprocess
        root = Path(__file__).resolve().parent.parent
        subprocess.run([sys.executable, str(root / "tools/render_model.py"), str(root / "src/main/resources/assets/tecnocinetico"),
                        str(root / "build/fp_guns.png"), "revolver", "revolver_open", "revolver@gui"], check=True)
