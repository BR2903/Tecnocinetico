"""Escopeta de Gravedad (tier 3), diseño "Yugo": un aro macizo de inercita delante del cañón que retrocede al disparar.

  models/item/gravity_shotgun.json                                       entera
  models/item/fp/gravity_shotgun_{frame,yoke,shell,light}.json           piezas de primera persona (GravityShotgunFp)
  textures/item/inercita_shell.png + modelo                              Cartucho de Inercita (arte plano)
  textures/particle/gravity_ring.png, particles/gravity_ring.json        anillo de aire deformado (GravityRingParticle)

Uso: python tools/gravity_shotgun_gen.py    (vista previa en build/gravity_shotgun.png)
"""
import json
import math
import subprocess
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gunkit  # noqa: E402
from fp_guns_gen import GUN_DISPLAY, box, octo, oct_ring  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/tecnocinetico"
G = "gravity_shotgun"
BORE = (8, 12.2)


def frame():
    e = [box(6.9, 10.6, 2.0, 9.1, 14.0, 9.8, "inercita"),                                # cajón
         box(7.2, 14.0, 3.0, 8.8, 14.4, 9.0, "steel_dark"),
         box(9.1, 11.6, 3.4, 9.25, 13.2, 7.4, "black"),                                  # ventana de expulsión
         box(7.5, 10.5, 3.2, 8.5, 10.6, 6.6, "black"),                                   # boca de carga
         box(7.6, 14.4, 7.9, 8.4, 14.75, 8.5, "steel_dark"),                             # alza
         box(7.7, 14.4, 4.0, 8.3, 14.6, 5.4, "steel_dark"),                              # base del piloto
         box(7.25, 6.9, 7.6, 8.75, 10.8, 9.1, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.8, 8.3]}),
         box(7.75, 9.8, 5.4, 8.25, 10.05, 7.8, "steel_dark"), box(7.75, 9.8, 5.2, 8.25, 10.6, 5.45, "steel_dark"),
         box(7.86, 10.05, 6.3, 8.14, 10.6, 6.6, "steel_hi"),
         box(7.3, 10.8, 9.8, 8.7, 13.2, 13.0, "graphite"), box(7.1, 9.6, 13.0, 8.9, 13.3, 19.4, "graphite"),
         box(7.0, 9.2, 19.4, 9.0, 13.5, 20.4, "rubber")]
    return e + octo(*BORE, -7.5, 2.0, 1.15, "steel_dark", front="black")


def yoke():
    """Aro, brazos y agarre delantero: se mueven juntos."""
    e = oct_ring(*BORE, -12.6, -10.0, 4.0, 1.3, "inercita") + oct_ring(*BORE, -12.9, -12.6, 3.5, .35, "brass")
    return e + [box(7.5, 14.2, -10.4, 8.5, 15.0, -1.2, "steel"), box(7.5, 9.4, -10.4, 8.5, 10.2, -1.2, "steel"),
                box(4.9, 11.7, -10.4, 5.7, 12.7, -3.6, "steel"), box(10.3, 11.7, -10.4, 11.1, 12.7, -3.6, "steel"),
                box(4.7, 11.6, -4.0, 11.3, 12.8, -2.6, "steel_dark"), box(7.4, 9.2, -2.4, 8.6, 15.2, -1.0, "steel_dark"),
                box(7.0, 8.2, -7.2, 9.0, 9.4, -2.6, "graphite"), box(7.8, 15.0, -9.6, 8.2, 15.7, -9.2, "brass")]


def shell():
    """Cartucho de Inercita a lo largo de Z, centrado en (8, 12.2, 5.2)."""
    return [box(7.5, 11.7, 3.9, 8.5, 12.7, 5.8, "inercita"), box(7.44, 11.64, 5.8, 8.56, 12.76, 6.5, "brass"),
            box(7.6, 11.8, 3.75, 8.4, 12.6, 3.9, "steel_dark")]


def light():
    return [box(7.78, 14.55, 4.15, 8.22, 14.72, 5.25, "flame")]


SHELL = ["................", ".........oooo...", "........oLlloo..", ".......oLllmddo.", "......oLllmddko.", ".....oLllmddko..",
         "....oLllmddko...", "...oyllmddko....", "..oyYymddko.....", "..oyyYydko......", "..oYyyYyo.......", "...oYyyyo.......",
         "....oYyo........", ".....oo.........", "................", "................"]
PAL = {"o": (30, 34, 44), "L": (150, 164, 192), "l": (112, 124, 150), "m": (88, 98, 120), "d": (66, 74, 94), "k": (48, 54, 70),
       "y": (226, 184, 92), "Y": (166, 124, 54)}


def item():
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(SHELL):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x, y), PAL[c] + (255,))
    im.save(A / "textures/item/inercita_shell.png")
    (A / "models/item/inercita_shell.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "tecnocinetico:item/inercita_shell"}}, indent=2) + "\n", encoding="utf-8")


def ring():
    """Anillo pálido de borde afilado por fuera y difuso por dentro, con ondas: parece aire apretado, no energía."""
    n = 64
    im = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            dx, dy = x + .5 - n / 2, y + .5 - n / 2
            r, a = math.hypot(dx, dy) / (n / 2), math.atan2(dy, dx)
            edge = .93 + .025 * math.sin(a * 9) + .015 * math.sin(a * 23 + 1)
            if r > edge or r < .5:
                continue
            k = (r - .5) / (edge - .5)
            v = k ** 2.2 * (.8 + .2 * math.sin(a * 14 + r * 30))
            c = int(205 + 45 * k ** 6)
            im.putpixel((x, y), (c, c, min(255, c + 6), int(max(0, min(1, v)) * 215)))
    im.save(A / "textures/particle/gravity_ring.png")
    (A / "particles/gravity_ring.json").write_text(json.dumps({"textures": ["tecnocinetico:gravity_ring"]}, indent=2) + "\n", encoding="utf-8")


def main():
    for name, els in (("frame", frame()), ("yoke", yoke()), ("shell", shell()), ("light", light())):
        gunkit.model(f"fp/{G}_{name}", els, {}, group=G)
    gunkit.model(G, frame() + yoke() + light(), GUN_DISPLAY, group=G)
    gunkit.flush()
    item()
    ring()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(A), "y-125;x12;z14", G], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(A), str(ROOT / "build/gravity_shotgun.png"), G, f"{G}@gui"], check=True)


if __name__ == "__main__":
    main()
