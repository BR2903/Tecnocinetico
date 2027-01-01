"""Lanzamisiles Pesado (tier 5), diseño "Silo portátil": cajón blindado con compuerta doble, ventana y tapa trasera de carga.

  models/item/heavy_launcher.json                                              vacío, con la compuerta abierta
  models/item/heavy_launcher_loaded.json                                       con el misil dentro (predicado "loaded")
  models/item/fp/heavy_launcher_{frame,door_l,door_r,cap,missile,light}.json   piezas de primera persona (HeavyLauncherFp)
  models/item/nuclear_missile.json                                             Misil Nuclear (munición; también el que vuela y cae)
  textures/entity/nuclear_puff.png                                             nube de la explosión (NuclearStrikeRenderer)

Uso: python tools/heavy_launcher_gen.py    (vista previa en build/heavy_launcher.png)
"""
import math
import random
import subprocess
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gunkit  # noqa: E402
from fp_guns_gen import GUN_DISPLAY, box, octo  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/tecnocinetico"
G = "heavy_launcher"


def emblem(x, y, z, s, d):
    """Trébol de radiación en un costado (d: hacia qué lado mira)."""
    def p(y0, z0, y1, z1, m, o):
        return box(min(x, x + d * o), y + y0 * s, z + z0 * s, max(x, x + d * o), y + y1 * s, z + z1 * s, m)
    return [p(-1.3, -.8, 1.3, .8, "crane", .1), p(-.8, -1.3, .8, 1.3, "crane", .11), p(-.2, -.2, .2, .2, "black", .2), p(.42, -.45, 1.1, .45, "black", .2),
            p(-.95, -1.0, -.35, -.5, "black", .2), p(-.55, -1.1, -.1, -.6, "black", .21), p(-.95, .5, -.35, 1.0, "black", .2), p(-.55, .6, -.1, 1.1, "black", .21)]


def missile(cx=8, cy=13.5, z0=-9.4, r=1.9, length=20):
    """Ojiva gorda y blanca con banda amarilla, cuerpo verde oliva y cuatro aletas. La punta va en z0 (mira a -Z)."""
    b, f = z0 + length - 5, r * 1.6
    e = octo(cx, cy, z0, z0 + .9, r * .4, "crane") + octo(cx, cy, z0 + .9, z0 + 2.1, r * .8, "ceramic") + octo(cx, cy, z0 + 2.1, z0 + 6.4, r * 1.25, "ceramic")
    e += octo(cx, cy, z0 + 6.4, z0 + 7.2, r * 1.15, "crane") + octo(cx, cy, z0 + 7.2, z0 + length - 2, r * .85, "olive")
    e += octo(cx, cy, z0 + length - 2, z0 + length - 1.3, r * .95, "steel") + octo(cx, cy, z0 + length - 1.3, z0 + length, r * .65, "steel_dark")
    e += [box(cx - .2, cy + r * .8, b, cx + .2, cy + f, b + 3.6, "steel"), box(cx - .2, cy - f, b, cx + .2, cy - r * .8, b + 3.6, "steel"),
          box(cx + r * .8, cy - .2, b, cx + f, cy + .2, b + 3.6, "steel"), box(cx - f, cy - .2, b, cx - r * .8, cy + .2, b + 3.6, "steel")]
    for d in (-1, 1):
        e += emblem(cx + d * r * 1.25, cy, z0 + 4.3, r * .5, d)
    return e


def frame():
    e = [box(4, 9, -10, 12, 10, 12, "olive"), box(4, 17, -10, 12, 18, 12, "olive"), box(4, 10, -10, 5, 17, -6, "olive"), box(11, 10, -10, 12, 17, -6, "olive"),
         box(4, 10, 6, 5, 17, 12, "olive"), box(11, 10, 6, 12, 17, 12, "olive"),
         box(3.6, 8.6, -11, 12.4, 9.6, -9.6, "hazard"), box(3.6, 17.4, -11, 12.4, 18.4, -9.6, "hazard")]
    for x in (3.8, 11.9):                                                               # marcos de la ventana
        e += [box(x, 10, -6.4, x + .3, 17, -5.8, "crane"), box(x, 10, 5.8, x + .3, 17, 6.4, "crane")]
    for x in (6.6, 8.8):                                                                # asa
        e += [box(x, 18, -2, x + .6, 20, -1.4, "steel"), box(x, 18, 3.8, x + .6, 20, 4.4, "steel")]
    e.append(box(6.6, 20, -2.6, 9.4, 20.8, 5, "rubber"))
    e += [box(7.25, 5, 7.4, 8.75, 9, 8.9, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 9, 8.1]}), box(7.75, 7.7, 5.2, 8.25, 7.95, 7.6, "steel_dark"),
          box(7.75, 7.7, 5.0, 8.25, 9, 5.25, "steel_dark"), box(7.86, 7.95, 6.1, 8.14, 9, 6.4, "steel_hi"), box(6.6, 8, -7, 9.4, 9, -3, "rubber")]
    e += [box(3.8, 18, 7.5, 7, 20.4, 8.7, "graphite")]                                  # pantalla
    return e


def door(side, opened):
    """Hoja de la compuerta: bisagra en x = 4 (izquierda, -1) o x = 12. Abierta, se dibuja ya girada 90° hacia fuera."""
    if opened:
        x0, x1 = (0, 3.98) if side < 0 else (12.02, 16)
        return [box(x0, 9.65, -11, x1, 17.35, -10.4, "hazard")]
    x0, x1 = (4, 7.97) if side < 0 else (8.03, 12)
    n = 7.1 if side < 0 else 8.3
    return [box(x0, 9.65, -11, x1, 17.35, -10.4, "hazard"), box(n, 12.4, -11.3, n + .6, 14.6, -11, "steel_dark")]


def cap():
    """Tapa trasera; bisagra abajo (y = 9, z = 12)."""
    return [box(4, 9, 12.02, 12, 18, 13.4, "steel_dark"), box(5.4, 10.4, 13.4, 10.6, 16.6, 15, "graphite"), box(7, 17.2, 13.4, 9, 17.8, 14, "crane")]


def light():
    return [box(4.2, 18.4, 8.7, 6.6, 20, 8.8, "flame"), box(7.5, 18, -9.2, 8.5, 18.6, -8.2, "flame")]


def puff():
    """Bola de humo de 32x32 por manchas, en gris claro (el color lo pone el dibujo)."""
    rnd = random.Random(5)
    im = Image.new("RGBA", (32, 32))
    blobs = [(16, 16, 10.5)] + [(16 + 8 * math.cos(a), 16 + 8 * math.sin(a), rnd.uniform(4.2, 6.4)) for a in (i * math.tau / 9 for i in range(9))]
    for y in range(32):
        for x in range(32):
            d = min(math.hypot(x + .5 - a, y + .5 - b) - r for a, b, r in blobs)
            if d < 0:
                shade = 1 - .34 * max(0, min(1, (x * .35 + y) / 42 + rnd.uniform(-.06, .06)))
                v = int(255 * (int(shade * 9) / 9))
                im.putpixel((x, y), (v, v, v, 235 if d < -2 else 170 if d < -1 else 95))
    im.save(A / "textures/entity/nuclear_puff.png")


def main():
    parts = {"frame": frame(), "door_l": door(-1, False), "door_r": door(1, False), "cap": cap(), "missile": missile(), "light": light()}
    for name, els in parts.items():
        gunkit.model(f"fp/{G}_{name}", els, {}, group=G)
    empty = frame() + door(-1, True) + door(1, True) + cap() + light()
    gunkit.model(G, empty, GUN_DISPLAY, [{"predicate": {"tecnocinetico:loaded": 1}, "model": f"tecnocinetico:item/{G}_loaded"}], group=G)
    gunkit.model(f"{G}_loaded", empty + missile(), GUN_DISPLAY, group=G)
    gunkit.model("nuclear_missile", missile(8, 8, -6, 1.9, 24), GUN_DISPLAY, group="nuclear_missile")
    gunkit.flush()
    puff()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(A), "y-125;x14;z12", G, f"{G}_loaded"], check=True)
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(A), "y-125;x14;z25", "nuclear_missile"], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(A), str(ROOT / "build/heavy_launcher.png"), f"{G}@gui", f"{G}_loaded@gui", "nuclear_missile@gui"], check=True)


if __name__ == "__main__":
    main()
