"""Rifle de Singularidad (tier 4), diseño "Acelerador": la esfera de nulita en una cámara abierta y un cañón hecho solo de anillos.

  models/item/singularity_rifle.json                                     entero
  models/item/fp/singularity_rifle_{frame,orb,ring0..3}.json             piezas de primera persona (SingularityRifleFp)
  textures/item/singularity_sphere.png + modelo                          Esfera de Singularidad (munición, arte plano)
  textures/entity/singularity.png                                        esfera, anillos y estelas en vuelo (SingularityRenderer)

Uso: python tools/singularity_rifle_gen.py    (vista previa en build/singularity_rifle.png)
"""
import json
import math
import random
import subprocess
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gunkit  # noqa: E402
from fp_guns_gen import GUN_DISPLAY, box, oct_ring  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/tecnocinetico"
G = "singularity_rifle"
C = (8, 12.4)
ORB = (8, 12.4, 2.6)
RINGS = ((-3.4, 2.2), (-6.4, 2.6), (-9.6, 3.1), (-13.0, 3.7))                            # z y radio: cada vez mayores


def frame():
    e = [box(6.6, 10.4, 6.4, 9.4, 14.6, 11, "inercita"), box(6.6, 10.4, -1.6, 9.4, 14.6, -.6, "inercita"),
         box(6.5, 9.6, -1.6, 9.5, 10.4, 11, "inercita"), box(7.1, 14.6, -1.4, 8.9, 15.2, 10.4, "steel_dark"),
         # empuñadura, gatillo y culata
         box(7.25, 6.7, 8.8, 8.75, 10.8, 10.3, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.8, 9.5]}),
         box(7.75, 9.35, 6.6, 8.25, 9.6, 9.0, "steel_dark"), box(7.75, 8.3, 6.4, 8.25, 9.6, 6.65, "steel_dark"),
         box(7.75, 8.3, 6.65, 8.25, 8.55, 8.6, "steel_dark"), box(7.86, 8.55, 7.5, 8.14, 9.35, 7.8, "steel_hi"),
         box(7.2, 10.9, 11, 8.8, 13.6, 14, "graphite"), box(7, 9.2, 14, 9, 14, 19.4, "inercita"),
         box(7.2, 14, 14.6, 8.8, 14.6, 18.4, "rubber"), box(6.9, 8.9, 19.4, 9.1, 14.2, 20.5, "rubber"),
         # guardamano y varillas del cañón
         box(7.2, 8.3, -8, 8.8, 10.3, -2.4, "rubber"), box(7.52, 14.02, -13, 8.48, 14.5, -1.6, "steel"), box(7.52, 10.3, -13, 8.48, 10.78, -1.6, "steel"),
         # miras: muesca atrás, punto sobre el último anillo
         box(7.35, 15.2, 2.2, 7.62, 17.0, 2.6, "steel_dark"), box(8.38, 15.2, 2.2, 8.65, 17.0, 2.6, "steel_dark"), box(7.62, 15.2, 2.24, 8.38, 16.2, 2.56, "steel_dark"),
         box(7.8, 15.95, -13.2, 8.2, 16.95, -12.8, "steel_hi")]
    for x in (5.95, 9.55):
        e.append(box(x, 12.05, -13, x + .5, 12.75, -1.6, "steel_dark"))
    e += oct_ring(*C, -.6, -.1, 1.9, .5, "brass") + oct_ring(*C, 5.9, 6.4, 1.9, .5, "brass")        # bobinas que la sostienen
    for z, r in RINGS:
        e += oct_ring(*C, z - .6, z + .6, r, .95, "inercita")
    return e


def orb():
    x, y, z = ORB
    r = 1.75
    s, k, q = r * .62, r * .84, r * .5
    return [box(x - a, y - b, z - c, x + a, y + b, z + c, "nullite")
            for a, b, c in ((s, s, r), (r, s, s), (s, r, s), (k, k, q), (k, q, k), (q, k, k))]


def light(i):
    z, r = RINGS[i]
    return oct_ring(*C, z - .74, z - .58, r - .3, .3, "nullite")


# ---------------------------------------------------------------- arte plano y textura de la entidad
NUL = ((61, 44, 98), (92, 70, 137), (127, 102, 180), (162, 136, 218), (196, 176, 244), (236, 226, 255))
INE = ((38, 44, 58), (62, 70, 88), (88, 98, 120), (128, 140, 164))


def item():
    """Esfera de nulita con un anillo de inercita inclinado que la cruza por delante y se esconde detrás."""
    im = Image.new("RGBA", (16, 16))
    cx, cy, r = 7.5, 7.5, 5.0
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                k = -((x - cx) * .6 + (y - cy) * .8) / r                                  # luz de arriba a la izquierda
                im.putpixel((x, y), (24, 20, 34, 255) if d > r - .62 else NUL[max(0, min(5, int(2.6 + k * 2.9)))] + (255,))
    im.putpixel((5, 4), NUL[5] + (255,))
    a = math.radians(-28)
    for t in range(0, 360, 2):
        u, v = 7.6 * math.cos(math.radians(t)), 2.3 * math.sin(math.radians(t))
        x, y = round(cx + u * math.cos(a) - v * math.sin(a)), round(cy + u * math.sin(a) + v * math.cos(a))
        if not (0 <= x < 16 and 0 <= y < 16) or v < 0 and math.hypot(x - cx, y - cy) <= r:
            continue
        im.putpixel((x, y), INE[3 if -3 < u < 1 and v > 0 else 2 if v > 0 else 1] + (255,))
    im.save(A / "textures/item/singularity_sphere.png")
    (A / "models/item/singularity_sphere.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "tecnocinetico:item/singularity_sphere"}}, indent=2) + "\n", encoding="utf-8")


def skin():
    """64x64: arriba a la izquierda nulita facetada, a la derecha placas de inercita, abajo blanco violáceo para las estelas."""
    rnd = random.Random(11)
    im = Image.new("RGBA", (64, 64), NUL[5] + (255,))
    pts = [(rnd.uniform(0, 32), rnd.uniform(0, 32), rnd.randrange(1, 5)) for _ in range(26)]
    for y in range(32):
        for x in range(32):
            d = sorted((math.hypot(min(abs(x - px), 32 - abs(x - px)), min(abs(y - py), 32 - abs(y - py))), tone) for px, py, tone in pts)
            im.putpixel((x, y), NUL[5 if d[1][0] - d[0][0] < .55 and d[0][1] > 2 else d[0][1]] + (255,))
            tone = 3 if y in (0, 31) else 0 if x % 16 == 0 else 1 if y in (1, 30) or rnd.random() < .14 else 2
            im.putpixel((32 + x, y), INE[tone] + (255,))
    im.save(A / "textures/entity/singularity.png")


def main():
    parts = {"frame": frame(), "orb": orb(), **{f"ring{i}": light(i) for i in range(4)}}
    for name, els in parts.items():
        gunkit.model(f"fp/{G}_{name}", els, {}, group=G)
    gunkit.model(G, [b for els in parts.values() for b in els], GUN_DISPLAY, group=G)
    gunkit.flush()
    item()
    skin()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(A), "y-125;x14;z12", G], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(A), str(ROOT / "build/singularity_rifle.png"), G, f"{G}@gui"], check=True)


if __name__ == "__main__":
    main()
