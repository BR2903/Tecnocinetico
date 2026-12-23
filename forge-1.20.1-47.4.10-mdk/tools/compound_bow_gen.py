"""Arco de Poleas (tier 1) y Flecha de Chatarra.

Modelo 3D (gunkit) colocado como el arco de Minecraft: en el plano XY, con las palas en la diagonal
abajo-izquierda / arriba-derecha y la flecha apuntando arriba-izquierda, para que la vista en la mano del
arco normal (copiada abajo) lo sostenga bien. Cuatro estados: reposo y tres de tensado (predicados pull/pulling).
La cuerda forma una V con ángulos de 22,5° o 45° (los únicos que permite Minecraft).
Flecha de Chatarra: icono plano 16x16 (objeto pequeño).

Uso: python tools/compound_bow_gen.py   (luego gui_fit y vista previa en build/compound_bow_preview.png)
"""
import math
import subprocess
import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import gunkit
from gunkit import el

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/tecnocinetico"

C = (8.0, 8.0)
# Como la textura del arco de Minecraft: palas de abajo-izquierda a arriba-derecha y la flecha hacia arriba-izquierda
# (en la mano, esa diagonal apunta hacia delante, al centro de la pantalla). La cuerda queda abajo-derecha.
L = (1 / math.sqrt(2), 1 / math.sqrt(2))       # hacia la pala de arriba
F = (-1 / math.sqrt(2), 1 / math.sqrt(2))      # hacia donde vuela la flecha
ZC = 8.0


def at(a, b):
    return (C[0] + a * L[0] + b * F[0], C[1] + a * L[1] + b * F[1])


def bar(p, q, thick, depth, mat, side=None):
    """Barra recta de p a q (puntos XY) con grosor `thick` y fondo `depth` centrada en Z=8.
    El ángulo debe ser múltiplo de 22,5°: se usa una caja en X o en Y con una sola rotación."""
    dx, dy = q[0] - p[0], q[1] - p[1]
    length = math.hypot(dx, dy)
    ang = math.degrees(math.atan2(dy, dx))
    ang = (ang + 90) % 180 - 90                  # (-90, 90]
    if ang <= -90 + 1e-6:
        ang += 180
    cx, cy = (p[0] + q[0]) / 2, (p[1] + q[1]) / 2
    if abs(ang) <= 45 + 1e-6:
        rot, half = ang, (length / 2, thick / 2)
    else:
        rot, half = ang - 90 if ang > 0 else ang + 90, (thick / 2, length / 2)
    snapped = round(rot / 22.5) * 22.5
    assert abs(snapped - rot) < 0.01, f"ángulo no permitido {ang}"
    z0, z1 = ZC - depth / 2, ZC + depth / 2
    r = {"axis": "z", "angle": snapped, "origin": [round(cx, 4), round(cy, 4), ZC]} if snapped else None
    return el([cx - half[0], cy - half[1], z0], [cx + half[0], cy + half[1], z1], mat, side=side, rot=r)


def limb_tip(sign):
    """Punta de la pala: sale del extremo del cuerpo inclinada 22,5° hacia la cuerda."""
    s = 3.3
    ca, sa = math.cos(math.radians(22.5)), math.sin(math.radians(22.5))
    return (sign * (s + 3.2 * ca), 0.1 - 3.2 * sa)


def bow(stage):
    parts = []
    # cuerpo: tubo de chatarra con la empuñadura envuelta en cinta
    parts.append(bar(at(-3.5, 0.3), at(3.5, 0.3), 1.0, 1.3, "steel", side="rust"))
    parts.append(bar(at(-1.3, -0.35), at(1.3, -0.35), 1.5, 1.6, "tape"))
    parts.append(bar(at(-1.5, -0.35), at(-1.25, -0.35), 1.7, 1.75, "leather"))
    parts.append(bar(at(1.25, -0.35), at(1.5, -0.35), 1.7, 1.75, "leather"))
    parts.append(bar(at(0.4, 0.95), at(1.2, 0.95), 0.35, 0.5, "brass"))                 # apoyo de la flecha
    parts.append(bar(at(-3.1, 0.3), at(-2.5, 0.3), 1.15, 1.45, "steel_dark"))            # abrazaderas
    parts.append(bar(at(2.5, 0.3), at(3.1, 0.3), 1.15, 1.45, "steel_dark"))
    tips = {}
    for sign in (1, -1):
        start = (sign * 3.3, 0.1)
        tip = limb_tip(sign)
        # palas: ballestas de coche recortadas, dos láminas
        parts.append(bar(at(*start), at(*tip), 0.55, 1.1, "steel_dark", side="steel"))
        mid = ((start[0] + tip[0]) / 2, (start[1] + tip[1]) / 2 + 0.3)
        parts.append(bar(at(start[0], start[1] + 0.3), at(mid[0], mid[1]), 0.35, 0.9, "rust"))
        # polea: dos cuadrados girados (octógono) de latón con eje
        cx, cy = at(*tip)
        for rr, dz in ((0, .32), (45, .26)):      # grosores distintos: si no, sus caras coinciden y parpadean
            r = {"axis": "z", "angle": rr, "origin": [round(cx, 4), round(cy, 4), ZC]} if rr else None
            parts.append(el([cx - .85, cy - .85, ZC - dz], [cx + .85, cy + .85, ZC + dz], "brass", rot=r))
        parts.append(el([cx - .28, cy - .28, ZC - .6], [cx + .28, cy + .28, ZC + .6], "steel_hi"))
        tips[sign] = tip
    # cuerda: de la parte trasera de cada polea
    back = 0.8
    a_up = (tips[1][0], tips[1][1] - back)
    a_lo = (tips[-1][0], tips[-1][1] - back)
    half = a_up[0]
    if stage == "rest":
        parts.append(bar(at(*a_up), at(*a_lo), 0.14, 0.14, "ceramic"))
        return parts
    if stage == "p0":
        phi, h = 22.5, half
    elif stage == "p1":
        phi, h = 45, half - 1.0
    else:
        phi, h = 45, half
    depth = h * math.tan(math.radians(phi))
    nock = (0.0, a_up[1] - depth)
    up_pt, lo_pt = (h, a_up[1]), (-h, a_up[1])
    parts.append(bar(at(*up_pt), at(*nock), 0.14, 0.14, "ceramic"))
    parts.append(bar(at(*nock), at(*lo_pt), 0.12, 0.11, "ceramic"))   # algo más fina: en la muesca no coincide con la otra
    if h < half:   # tramo hasta la polea por su borde interior
        parts.append(bar(at(h, a_up[1]), at(half, a_up[1]), 0.13, 0.125, "ceramic"))       # grosor intermedio: sin caras
        parts.append(bar(at(-half, a_up[1]), at(-h, a_up[1]), 0.13, 0.125, "ceramic"))     # coincidentes en las uniones
    # flecha de chatarra montada
    n = nock[1]
    parts.append(bar(at(0, n), at(0, n + 9.0), 0.28, 0.28, "wood"))
    parts.append(bar(at(0, n + 9.0), at(0, n + 10.4), 0.7, 0.3, "rust", side="steel_hi"))
    parts.append(bar(at(0, n + 0.3), at(0, n + 1.9), 0.8, 0.12, "shell_red"))
    parts.append(bar(at(0, n + 0.3), at(0, n + 1.9), 0.12, 0.8, "ceramic"))
    return parts


# vista en la mano del arco de Minecraft (models/item/bow.json) agrandada ~40 % (el usuario lo quiere más grande)
DISPLAY = {
    "thirdperson_righthand": {"rotation": [-80, 260, -40], "translation": [-1, -2, 2.5], "scale": [1.25, 1.25, 1.25]},
    "thirdperson_lefthand": {"rotation": [-80, -280, 40], "translation": [-1, -2, 2.5], "scale": [1.25, 1.25, 1.25]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.95, 0.95, 0.95]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.95, 0.95, 0.95]},
    "ground": {"translation": [0, 2, 0], "scale": [0.7, 0.7, 0.7]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7]},
    "fixed": {"rotation": [0, 180, 0]},
}


def scrap_arrow_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    wood = [(92, 60, 36), (120, 82, 50), (146, 104, 66)]
    for i in range(3, 12):              # astil en diagonal (abajo-izquierda a arriba-derecha)
        x, y = i, 15 - i
        img.putpixel((x, y), wood[1] + (255,))
        img.putpixel((x + 1, y), wood[0] + (255,)) if i % 3 == 0 else None
    tip = {(11, 4): (150, 84, 44), (12, 3): (182, 116, 66), (13, 2): (210, 213, 216), (12, 4): (116, 60, 32),
           (11, 3): (204, 208, 212), (13, 3): (124, 128, 134), (12, 2): (226, 229, 232), (14, 1): (246, 248, 250),
           (10, 4): (78, 40, 22), (12, 5): (78, 40, 22)}
    for p, c in tip.items():
        img.putpixel(p, c + (255,))
    fl = {(1, 13): (182, 52, 40), (2, 14): (146, 34, 28), (2, 12): (214, 92, 72), (3, 13): (182, 52, 40),
          (1, 12): (220, 214, 200), (3, 14): (220, 214, 200), (4, 12): (146, 34, 28), (2, 11): (192, 184, 168),
          (4, 13): (100, 22, 18), (3, 11): (146, 34, 28)}
    for p, c in fl.items():
        img.putpixel(p, c + (255,))
    img.putpixel((0, 15), (72, 46, 28, 255))
    img.putpixel((1, 14), (106, 70, 40, 255))
    img.putpixel((2, 13), (106, 70, 40, 255))
    img.save(ASSETS / "textures/item/scrap_arrow.png")
    (ASSETS / "models/item/scrap_arrow.json").write_text(
        '{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "tecnocinetico:item/scrap_arrow"\n  }\n}\n',
        encoding="utf-8")


def main():
    pulls = [({"pulling": 1}, "p0"), ({"pulling": 1, "pull": 0.65}, "p1"), ({"pulling": 1, "pull": 0.9}, "p2")]
    for _, st in pulls:
        gunkit.model(f"compound_bow_{st}", bow(st), DISPLAY, group="compound_bow")
    gunkit.model("compound_bow", bow("rest"), DISPLAY,
                 [{"predicate": p, "model": f"tecnocinetico:item/compound_bow_{st}"} for p, st in pulls], group="compound_bow")
    gunkit.flush()
    scrap_arrow_icon()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(ASSETS), "0,0,0", "compound_bow",
                    "compound_bow_p0", "compound_bow_p1", "compound_bow_p2"], check=True)
    (ROOT / "build").mkdir(exist_ok=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(ASSETS), str(ROOT / "build/compound_bow_preview.png"),
                    "compound_bow", "compound_bow_p0", "compound_bow_p1", "compound_bow_p2"], check=True)


if __name__ == "__main__":
    main()
