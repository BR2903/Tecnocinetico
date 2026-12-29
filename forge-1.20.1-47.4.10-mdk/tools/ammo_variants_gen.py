"""Variantes de munición (2026-12-19): normal / cinética / perseguidora para toda la munición física.

python tools/ammo_variants_gen.py   (desde forge-1.20.1-47.4.10-mdk)

Misma geometría, UV y vistas que la munición de origen (modelos aprobados); solo cambia el color de las piezas
que marcan el tipo: cian = cinetrita (cinética), morado = circuito perseguidor, latón/oliva = pólvora (normal).
Escribe textures/item/gun/<nuevo>.png y models/item/<nuevo>.json, y una vista previa en build/municion_variantes.png.
"""
import colorsys
import json
import subprocess
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/tecnocinetico"


def hue_of(c):
    h, l, s = colorsys.rgb_to_hls(*(v / 255 for v in c[:3]))
    return h, l, s


def shift(c, hue, sat=None, light=1.0):
    """Cambia el tono conservando la luz (y el sombreado) del píxel."""
    h, l, s = hue_of(c)
    r, g, b = colorsys.hls_to_rgb(hue, min(1.0, l * light), s if sat is None else sat)
    return (round(r * 255), round(g * 255), round(b * 255), c[3])


def is_cyan(c):
    h, l, s = hue_of(c)
    return c[3] and 0.42 <= h <= 0.58 and s > 0.35 and l > 0.2


def is_red(c):
    h, l, s = hue_of(c)
    return c[3] and (h <= 0.04 or h >= 0.95) and s > 0.4 and l > 0.15


PURPLE, CYAN, BRASS = 0.80, 0.52, 0.11

# (origen, nuevo, regla por píxel)
VARIANTS = [
    ("kinetic_grenade", "grenade", lambda c: shift(c, BRASS, 0.45, 0.9) if is_cyan(c) else c),           # bandas de latón
    ("guided_rocket", "kinetic_rocket", lambda c: shift(c, CYAN, 0.7, 1.05) if is_red(c) else c),        # ojiva de cinetrita
    ("guided_rocket", "seeker_rocket", lambda c: shift(c, PURPLE, 0.6, 1.1) if is_red(c) else c),        # ojiva con buscador
    ("kinetic_rifle_round", "seeker_rifle_round", lambda c: shift(c, PURPLE, 0.75, 1.05) if is_cyan(c) else c),
    ("dash_thruster", "blink_thruster", lambda c: shift(c, PURPLE, 0.6, 1.1) if is_cyan(c) else shift(c, PURPLE, 0.22, 1.25)),   # carcasa de nulita
    ("fuel_canister", "kinetic_fuel_canister", lambda c: shift(c, CYAN, 0.55, 0.75) if is_red(c) else c),  # depósito teñido
]


def main():
    made = []
    for src, dst, rule in VARIANTS:
        im = Image.open(A / f"textures/item/gun/{src}.png").convert("RGBA")
        out = Image.new("RGBA", im.size)
        changed = 0
        for y in range(im.height):
            for x in range(im.width):
                c = im.getpixel((x, y))
                n = rule(c)
                changed += n != c
                out.putpixel((x, y), n)
        assert changed > 0, f"{dst}: no cambió ningún píxel"
        out.save(A / f"textures/item/gun/{dst}.png")
        model = json.loads((A / f"models/item/{src}.json").read_text(encoding="utf-8"))
        ref = f"tecnocinetico:item/gun/{src}"
        model["textures"] = {k: (f"tecnocinetico:item/gun/{dst}" if v == ref else v) for k, v in model["textures"].items()}
        (A / f"models/item/{dst}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
        print(f"{dst}: {changed} píxeles recoloreados")
        made += [src + "@gui", dst + "@gui"]
    out = ROOT / "build/municion_variantes.png"
    subprocess.run([sys.executable, str(ROOT / "tools/render_model.py"), str(A), str(out), *made], check=True)


if __name__ == "__main__":
    main()
