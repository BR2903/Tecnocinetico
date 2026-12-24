"""Arco de Poleas (tier 1) y Flecha de Chatarra.

Modelo 3D (gunkit) colocado como el arco de Minecraft: en el plano XY, con las palas en la diagonal
abajo-izquierda / arriba-derecha y la flecha apuntando arriba-izquierda, para que la vista en la mano del
arco normal (copiada abajo) lo sostenga bien. Siete estados: reposo y seis de tensado (predicados pull/pulling) en los que la muesca solo retrocede y las
poleas giran. Cada mitad de la cuerda es uno o dos tramos con ángulos múltiplos de 22,5° (lo que permite Minecraft).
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


FRAMES = 6          # pasos de tensado (además del reposo)


def string_half(p, n, depths, mat="ceramic"):
    """Tramo de cuerda de p a n (coordenadas a, b). Minecraft solo gira de 22,5 en 22,5 grados: si el ángulo real
    cae entre dos permitidos, se hace con dos tramos (uno de cada ángulo) que llegan justo al punto."""
    da, db = n[0] - p[0], n[1] - p[1]
    ang = math.degrees(math.atan2(db, da))
    lo = math.floor(ang / 22.5 + 1e-9) * 22.5
    if abs(ang - lo) < 1e-6:
        return [bar(at(*p), at(*n), depths[0], depths[0], mat)]
    hi = lo + 22.5
    u1 = (math.cos(math.radians(lo)), math.sin(math.radians(lo)))
    u2 = (math.cos(math.radians(hi)), math.sin(math.radians(hi)))
    det = u1[0] * u2[1] - u1[1] * u2[0]
    l1 = (da * u2[1] - db * u2[0]) / det
    l2 = (u1[0] * db - u1[1] * da) / det
    m = (p[0] + u1[0] * l1, p[1] + u1[1] * l1)
    return [bar(at(*p), at(*m), depths[0], depths[0], mat), bar(at(*m), at(*n), depths[1], depths[1], mat)]


CAM, SIGHT, STAB = 1, 2, 4      # máscara local de módulos (orden de WeaponModule: CAM_PULLEYS, PIN_SIGHT, STABILIZER)


def bow(k, mods=0):
    """k = 0: reposo; 1..FRAMES: tensado progresivo (la muesca solo retrocede y las poleas giran 22,5° por paso).
    mods: Poleas de Leva (cobre), Visor de Pines (sobre el apoyo de la flecha) y Estabilizador (varilla al frente)."""
    parts = []
    if mods & SIGHT:
        parts.append(bar(at(2.0, 0.7), at(2.0, 1.9), 0.3, 0.4, "steel_dark"))             # soporte
        parts.append(bar(at(1.6, 2.1), at(2.6, 2.1), 0.5, 1.0, "steel_dark"))             # caja del visor
        for a in (1.8, 2.1, 2.4):
            parts.append(bar(at(a, 2.3), at(a, 2.6), 0.12, 0.12, "brass"))                # pines
    if mods & STAB:
        parts.append(bar(at(-1.0, 0.6), at(-1.0, 5.0), 0.4, 0.4, "graphite"))
        parts.append(bar(at(-1.0, 5.0), at(-1.0, 6.2), 0.9, 0.9, "steel_dark"))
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
        # polea: octógono de latón (dos cuadrados de grosor distinto, si no parpadean) que gira al tensar
        cx, cy = at(*tip)
        turn = sign * k * 22.5
        for base, dz in ((0, .32), (45, .26)):
            rr = (base + turn + 45) % 90 - 45
            r = {"axis": "z", "angle": rr, "origin": [round(cx, 4), round(cy, 4), ZC]} if rr else None
            parts.append(el([cx - .85, cy - .85, ZC - dz], [cx + .85, cy + .85, ZC + dz],
                            "copper" if mods & CAM else "brass", rot=r))
        # radio y perno del cable: marcan el giro
        th = math.radians(turn + 90)
        e1 = (cx + math.cos(th) * .7, cy + math.sin(th) * .7)
        e2 = (cx - math.cos(th) * .7, cy - math.sin(th) * .7)
        parts.append(bar(e2, e1, 0.3, 0.78, "steel_dark"))
        parts.append(el([e1[0] - .2, e1[1] - .2, ZC - .48], [e1[0] + .2, e1[1] + .2, ZC + .48], "steel_hi"))
        parts.append(el([cx - .28, cy - .28, ZC - .6], [cx + .28, cy + .28, ZC + .6], "steel_hi"))
        tips[sign] = tip
    # cuerda: sale de la parte trasera de cada polea
    back = 0.8
    a_up = (tips[1][0], tips[1][1] - back)
    a_lo = (tips[-1][0], tips[-1][1] - back)
    half = a_up[0]
    if k == 0:
        parts.append(bar(at(*a_up), at(*a_lo), 0.14, 0.14, "ceramic"))
        return parts
    depth = half * k / FRAMES                       # a tope, la V forma 45° con las palas
    nock = (0.0, a_up[1] - depth)
    parts += string_half(a_up, nock, (0.14, 0.12))
    parts += string_half(a_lo, nock, (0.13, 0.11))  # grosores distintos: sin caras coincidentes en las uniones
    # flecha de chatarra montada
    n = nock[1]
    parts.append(bar(at(0, n), at(0, n + 9.0), 0.28, 0.28, "wood"))
    parts.append(bar(at(0, n + 9.0), at(0, n + 10.4), 0.7, 0.3, "rust", side="steel_hi"))
    parts.append(bar(at(0, n + 0.3), at(0, n + 1.9), 0.8, 0.1, "shell_red"))
    parts.append(bar(at(0, n + 0.3), at(0, n + 1.9), 0.1, 0.8, "ceramic"))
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
    for old in (ASSETS / "models/item").glob("compound_bow_p[0-9].json"):      # estados de la versión anterior
        old.unlink()
    # 8 combinaciones de módulos x (reposo + FRAMES). Minecraft usa el ÚLTIMO override que encaja (>=):
    # se ordenan por máscara y luego por tensado.
    overrides, names = [], []
    for m in range(8):
        pre = "compound_bow" if m == 0 else f"compound_bow_m{m}"
        if m:
            gunkit.model(pre, bow(0, m), DISPLAY, group="compound_bow")
            names.append(pre)
            overrides.append({"predicate": {"tecnocinetico:modules": m}, "model": f"tecnocinetico:item/{pre}"})
        for k in range(1, FRAMES + 1):
            name = f"{pre}_pull{k}"
            gunkit.model(name, bow(k, m), DISPLAY, group="compound_bow")
            names.append(name)
            pred = {"tecnocinetico:modules": m} if m else {}
            pred.update({"pulling": 1} if k == 1 else {"pulling": 1, "pull": round((k - 1) / FRAMES, 3)})
            overrides.append({"predicate": pred, "model": f"tecnocinetico:item/{name}"})
    gunkit.model("compound_bow", bow(0), DISPLAY, overrides, group="compound_bow")
    gunkit.flush()
    scrap_arrow_icon()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(ASSETS), "0,0,0", "compound_bow", *names], check=True)
    (ROOT / "build").mkdir(exist_ok=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(ASSETS), str(ROOT / "build/compound_bow_preview.png"),
                    "compound_bow", "compound_bow_pull6", "compound_bow_m7", "compound_bow_m7_pull6"], check=True)


if __name__ == "__main__":
    main()
