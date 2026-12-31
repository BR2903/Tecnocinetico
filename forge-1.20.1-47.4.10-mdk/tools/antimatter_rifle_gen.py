"""Rifle de Antimateria (tier 4), diseño "Trampa": fusil pesado de cerrojo con la antimateria flotando entre dos imanes.

  models/item/antimatter_rifle.json                                      entero
  models/item/fp/antimatter_rifle_{frame,bolt,ampoule,core}.json         piezas de primera persona (AntimatterRifleFp)
  textures/item/antimatter_ampoule.png + modelo                          Ampolla de Antimateria (arte plano)
  textures/particle/antimatter_flash.png, particles/antimatter_*.json    fogonazo y estela blancos (AntimatterParticle)

Uso: python tools/antimatter_rifle_gen.py    (vista previa en build/antimatter_rifle.png)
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
G = "antimatter_rifle"
BORE, TRAP = (8, 12.4), (8, 12.65)


def frame():
    e = [box(6.7, 10.8, 6.6, 9.3, 14.4, 11.0, "inercita"), box(6.7, 10.8, -1.6, 9.3, 14.4, .2, "inercita"),    # cajón, con la trampa al aire
         box(6.7, 10.8, .2, 9.3, 11.4, 6.6, "inercita"), box(6.7, 13.9, .2, 9.3, 14.4, 6.6, "inercita"),
         box(7.1, 14.4, -1.0, 8.9, 15.1, 10.4, "steel_dark"), box(9.3, 12.55, 7.2, 9.34, 13.25, 10.7, "black")]    # riel y ranura del cerrojo
    e += oct_ring(*TRAP, .5, 1.5, 1.2, .4, "copper") + oct_ring(*TRAP, 5.2, 6.2, 1.2, .4, "copper")               # imanes
    # empuñadura
    e += [box(7.25, 6.9, 9.0, 8.75, 10.8, 10.5, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.8, 9.7]}),
          box(7.75, 9.8, 6.8, 8.25, 10.05, 9.2, "steel_dark"), box(7.75, 9.8, 6.6, 8.25, 10.8, 6.85, "steel_dark"),
          box(7.86, 10.05, 7.7, 8.14, 10.8, 8.0, "steel_hi")]
    # mira
    e += [box(7.6, 15.1, 2.8, 8.4, 16.1, 3.4, "steel"), box(7.6, 15.1, 8.2, 8.4, 16.1, 8.8, "steel")]
    e += octo(8, 16.6, 2.4, 9.6, .6, "graphite") + octo(8, 16.6, 1.2, 2.4, 1.0, "steel", front="glass") + octo(8, 16.6, 9.6, 10.6, .75, "rubber")
    e += [box(7.7, 17.2, 5.9, 8.3, 17.7, 6.5, "steel_hi")]
    # cañón, guardamanos y freno de boca
    e += octo(*BORE, -12.4, -1.6, .95, "steel") + octo(*BORE, -6, -1.6, 1.35, "steel_dark")
    e += [box(7.2, 9.9, -7.4, 8.8, 11.2, -1.7, "rubber"),
          box(6.3, 11.3, -15.6, 9.7, 13.5, -12.4, "steel_dark"), box(6.2, 11.7, -14.9, 9.8, 13.1, -14.2, "black"),
          box(6.2, 11.7, -13.7, 9.8, 13.1, -13.0, "black"), box(7.5, 11.9, -15.65, 8.5, 12.9, -15.6, "black")]
    # bípode plegado
    e += [box(6.9, 10.5, -9.0, 9.1, 11.5, -8.0, "steel_dark"), box(6.5, 9.9, -8.9, 7.1, 10.7, -1.8, "steel"), box(8.9, 9.9, -8.9, 9.5, 10.7, -1.8, "steel")]
    # culata
    return e + [box(7.2, 10.9, 11.0, 8.8, 13.6, 14.0, "graphite"), box(7.0, 9.3, 14.0, 9.0, 14.0, 20.6, "inercita"),
                box(7.2, 14.0, 14.6, 8.8, 14.7, 19, "rubber"), box(6.9, 9.0, 20.6, 9.1, 14.2, 21.8, "rubber")]


def bolt():
    return [box(9.2, 12.6, 7.4, 11.0, 13.2, 8.0, "steel_hi"), box(10.8, 12.3, 7.2, 11.6, 13.4, 8.2, "steel_dark")]


def ampoule():
    """Jaula de la ampolla, centrada en (8, 12.65, 3.35): dos tapas y tres varillas; dentro no toca nada."""
    e = [box(7.35, 12.0, 1.55, 8.65, 13.3, 2.0, "ceramic"), box(7.35, 12.0, 4.7, 8.65, 13.3, 5.15, "ceramic"),
         box(7.6, 12.25, 2.0, 8.4, 13.05, 2.2, "brass"), box(7.6, 12.25, 4.5, 8.4, 13.05, 4.7, "brass")]
    return e + [box(x, y, 2.0, x + .16, y + .16, 4.7, "steel_hi") for x, y in ((7.4, 12.05), (8.44, 12.05), (7.92, 13.1))]


def core():
    return [box(7.62, 12.27, 2.97, 8.38, 13.03, 3.73, "antimatter"), box(7.84, 12.49, 2.5, 8.16, 12.81, 4.2, "antimatter")]


ITEM = ["................", "..........ooo...", ".........oCcco..", "........oCccdco.", "........occddyo.", ".......osoodyo..",
        "......os..sooo..", ".....os.WW.so...", "....os.WWWWs....", "...oooWWWWso....", "..oyo.sWWso.....", ".oyCcos.so......",
        ".oCccdooo.......", "..occddo........", "...occo.........", "....oo.........."]
PAL = {"o": (30, 34, 44), "C": (242, 238, 228), "c": (212, 206, 192), "d": (166, 158, 142), "y": (216, 182, 102), "s": (140, 146, 156), "W": (255, 255, 255)}


def item():
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ITEM):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x, y), PAL[c] + (255,))
    im.save(A / "textures/item/antimatter_ampoule.png")
    (A / "models/item/antimatter_ampoule.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "tecnocinetico:item/antimatter_ampoule"}}, indent=2) + "\n", encoding="utf-8")


def flash():
    """Bola blanca de borde quebrado."""
    n = 32
    im = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            dx, dy = x + .5 - n / 2, y + .5 - n / 2
            r, a = math.hypot(dx, dy) / (n / 2), math.atan2(dy, dx)
            edge = .78 + .07 * math.sin(a * 5 + 1) + .06 * math.sin(a * 11)
            v = max(0, min(1, (edge - r) / .28))
            if v > 0:
                w = int(225 + 30 * min(1, v * 1.4))
                im.putpixel((x, y), (w, w, 255, int(255 * v ** .8)))
    im.save(A / "textures/particle/antimatter_flash.png")
    for name, tex in (("antimatter_flash", "antimatter_flash"), ("antimatter_trail", "kinetic_glow")):
        (A / f"particles/{name}.json").write_text(json.dumps({"textures": [f"tecnocinetico:{tex}"]}, indent=2) + "\n", encoding="utf-8")


def main():
    for name, els in (("frame", frame()), ("bolt", bolt()), ("ampoule", ampoule()), ("core", core())):
        gunkit.model(f"fp/{G}_{name}", els, {}, group=G)
    gunkit.model(G, frame() + bolt() + ampoule() + core(), GUN_DISPLAY, group=G)
    gunkit.flush()
    item()
    flash()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(A), "y-115;x12;z18", G], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(A), str(ROOT / "build/antimatter_rifle.png"), G, f"{G}@gui"], check=True)


if __name__ == "__main__":
    main()
