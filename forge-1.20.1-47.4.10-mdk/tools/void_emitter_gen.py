"""Emisor de Vacío (tier 4), diseño "Plato": reflector cóncavo de inercita con un cristal de nulita en el foco.

  models/item/void_emitter.json                                          entero
  models/item/fp/void_emitter_{frame,crystal,capsule,light}.json         piezas de primera persona (VoidEmitterFp)
  textures/item/nullite_capsule.png + modelo                             Cápsula de Nulita (arte plano)
  textures/entity/void_bubble.png                                        piel de la burbuja (VoidBubbleRenderer)

Uso: python tools/void_emitter_gen.py    (vista previa en build/void_emitter.png)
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
from fp_guns_gen import GUN_DISPLAY, box, octo, oct_ring  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/tecnocinetico"
G = "void_emitter"
C = (8, 12.4)


def frame():
    e = [box(6.5, 10.6, 1.0, 9.5, 14.4, 10.4, "inercita"), box(7.0, 14.4, 2.0, 9.0, 14.9, 9.4, "steel_dark"),
         box(6.6, 10.4, 10.4, 9.4, 14.0, 11.6, "rubber"), box(9.5, 11.2, 2.2, 9.7, 13.6, 8.8, "graphite"),
         box(6.3, 11.2, 2.2, 6.5, 11.6, 8.8, "graphite"), box(6.3, 13.2, 2.2, 6.5, 13.6, 8.8, "graphite"),     # guías de la cápsula
         box(6.44, 11.6, 3.0, 6.5, 13.2, 8.0, "black"),
         box(7.0, 7.6, -3.4, 9.0, 10.02, -1.4, "rubber"), box(7.2, 10.02, -3.2, 8.8, 11.2, 1.0, "steel_dark"),
         box(7.25, 6.9, 7.6, 8.75, 10.8, 9.1, "rubber", rot={"axis": "x", "angle": -22.5, "origin": [8, 10.8, 8.3]}),
         box(7.75, 9.8, 5.4, 8.25, 10.05, 7.8, "steel_dark"), box(7.75, 9.8, 5.2, 8.25, 10.6, 5.45, "steel_dark"),
         box(7.86, 10.05, 6.3, 8.14, 10.6, 6.6, "steel_hi")]
    e += octo(*C, -1.6, 1.0, 1.4, "steel_dark")
    for z, r in ((-2.6, 2.4), (-3.6, 3.6), (-4.6, 4.7), (-5.6, 5.6)):                    # plato por escalones
        e += oct_ring(*C, z, z + 1.0, r, 1.3, "inercita")
    e += oct_ring(*C, -6.0, -5.6, 5.75, .5, "brass")
    e.append(box(7.8, 18.0, -6.0, 8.2, 18.85, -5.6, "steel_hi"))                             # punto de mira sobre el plato
    # trípode que sujeta el cristal delante
    for x0, x1 in ((3.0, 3.5), (12.5, 13.0)):
        e.append(box(x0, 12.15, -9.3, x1, 12.65, -6.0, "steel"))
    e += [box(3.0, 12.15, -9.8, 7.05, 12.65, -9.3, "steel"), box(8.95, 12.15, -9.8, 13.0, 12.65, -9.3, "steel"),
          box(7.75, 17.0, -9.3, 8.25, 17.5, -6.0, "steel"), box(7.75, 13.35, -9.8, 8.25, 17.5, -9.3, "steel")]
    return e + octo(*C, -11.2, -10.6, 1.1, "steel_dark")


def crystal():
    return octo(*C, -10.6, -7.6, .85, "nullite") + octo(*C, -7.6, -6.9, .45, "nullite")


def capsule():
    """Cápsula en el costado izquierdo, centrada en (5.6, 12.4, 5.5)."""
    return [box(4.9, 11.7, 4.0, 6.3, 13.1, 7.0, "nullite"), box(4.8, 11.6, 3.3, 6.42, 13.18, 4.0, "steel_dark"),
            box(4.8, 11.6, 7.0, 6.42, 13.18, 7.7, "steel_dark")]


def light():
    return [box(7.78, 14.9, 3.0, 8.22, 15.06, 4.2, "flame")]


ITEM = ["................", "..........ooo...", ".........okkko..", "........okhkko..", ".......opkhkko..", "......oWpPkko...",
        ".....oWppPdo....", "....oWppPdo.....", "...oWppPdo......", "...oppPdo.......", "..okpPdo........", "..okkdo.........",
        "..okhko.........", "...okko.........", "....oo..........", "................"]
PAL = {"o": (24, 20, 34), "k": (62, 65, 72), "h": (124, 128, 134), "W": (236, 226, 255), "p": (196, 176, 244), "P": (127, 102, 180), "d": (92, 70, 137)}


def item():
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ITEM):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x, y), PAL[c] + (255,))
    im.save(A / "textures/item/nullite_capsule.png")
    (A / "models/item/nullite_capsule.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "tecnocinetico:item/nullite_capsule"}}, indent=2) + "\n", encoding="utf-8")


def skin():
    """Piel de la burbuja, repetible: velo muy tenue con vetas de cristal."""
    n, r = 64, random.Random(7)
    pts = [((i + .5 + r.uniform(-.3, .3)) * n / 4, (j + .5 + r.uniform(-.3, .3)) * n / 4) for i in range(4) for j in range(4)]   # repartidos: sin manchas
    im = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            d = sorted(math.hypot(min(abs(x - px), n - abs(x - px)), min(abs(y - py), n - abs(y - py))) for px, py in pts)
            edge = d[1] - d[0]                                                           # junta entre facetas
            a = 205 if edge < 1.0 else 105 if edge < 2.2 else int(34 + 14 * math.sin(d[0] * .6))
            c = (236, 226, 255) if edge < 1.0 else (196, 176, 244) if edge < 2.2 else (150, 124, 208)
            im.putpixel((x, y), c + (a,))
    im.save(A / "textures/entity/void_bubble.png")


def main():
    for name, els in (("frame", frame()), ("crystal", crystal()), ("capsule", capsule()), ("light", light())):
        gunkit.model(f"fp/{G}_{name}", els, {}, group=G)
    gunkit.model(G, frame() + crystal() + capsule() + light(), GUN_DISPLAY, group=G)
    gunkit.flush()
    item()
    skin()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(A), "y-125;x14;z12", G], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(A), str(ROOT / "build/void_emitter.png"), G, f"{G}@gui"], check=True)


if __name__ == "__main__":
    main()
