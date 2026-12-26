"""Iconos planos (32x32) del exoesqueleto: marco Mk I y Servos de Fuerza. + modelos item/generated.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/exo_items_gen.py [preview.png]
Acero oscuro con remaches, batería amarilla (electricidad) y pistones de latón. Sin cian (es solo de la cinetrita).
"""
import json
import sys
from pathlib import Path
from PIL import Image, ImageDraw

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"
O = (24, 24, 28, 255)          # contorno
S0, S1, S2, S3 = (58, 62, 70, 255), (92, 98, 108, 255), (132, 138, 148, 255), (178, 184, 192, 255)
Y0, Y1, Y2 = (150, 110, 20, 255), (214, 170, 48, 255), (246, 214, 110, 255)
B0, B1, B2 = (120, 84, 34, 255), (176, 128, 52, 255), (222, 182, 96, 255)
R0 = (40, 40, 44, 255)


def bar(d, x0, y0, x1, y1, dark, mid, hi):
    """Barra con contorno, cara media y brillo arriba-izquierda."""
    d.rectangle((x0, y0, x1, y1), fill=O)
    d.rectangle((x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill=mid)
    if x1 - x0 >= 3 and y1 - y0 >= 3:
        d.line((x0 + 1, y1 - 1, x1 - 1, y1 - 1), fill=dark)
        d.line((x1 - 1, y0 + 1, x1 - 1, y1 - 1), fill=dark)
        d.line((x0 + 1, y0 + 1, x1 - 2, y0 + 1), fill=hi)
        d.line((x0 + 1, y0 + 1, x0 + 1, y1 - 2), fill=hi)


def frame():
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # piernas (bajan desde la cadera) con rodilleras
    for x in (10, 18):
        bar(d, x, 17, x + 3, 30, S0, S1, S2)
        bar(d, x - 1, 22, x + 4, 24, S0, S2, S3)
        d.line((x - 1, 30, x + 5, 30), fill=O)
    # cadera
    bar(d, 8, 15, 23, 18, S0, S1, S3)
    # columna
    bar(d, 14, 4, 17, 16, S0, S2, S3)
    for y in (7, 10, 13):
        d.line((15, y, 16, y), fill=S0)
    # hombros y brazos
    bar(d, 5, 5, 26, 8, S0, S1, S3)
    for x in (3, 25):
        bar(d, x, 6, x + 3, 17, S0, S1, S2)
        d.point((x + 1, 12), fill=B2)
    # batería en la espalda (amarilla)
    bar(d, 12, 9, 19, 14, Y0, Y1, Y2)
    d.rectangle((14, 11, 17, 12), fill=Y0)
    # remaches
    for p in ((7, 6), (24, 6), (9, 16), (22, 16)):
        d.point(p, fill=S3)
    return im


def servos():
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # pistón en diagonal: cilindro de latón (arriba) y vástago de acero (abajo)
    d.line((7, 7, 25, 25), fill=O, width=7)
    d.line((8, 8, 15, 15), fill=B1, width=4)
    d.line((8, 7, 15, 14), fill=B2, width=1)
    d.line((16, 16, 24, 24), fill=S2, width=2)
    d.line((17, 16, 24, 23), fill=S3, width=1)
    # brazaletes en los extremos
    bar(d, 2, 2, 11, 9, S0, S1, S3)
    bar(d, 20, 21, 30, 29, S0, S1, S3)
    # motor del codo
    d.ellipse((12, 12, 20, 20), fill=O)
    d.ellipse((13, 13, 19, 19), fill=S1)
    d.rectangle((15, 15, 17, 17), fill=Y1)
    d.point((14, 14), fill=S3)
    # cable
    d.line((3, 10, 3, 18), fill=R0)
    d.line((3, 18, 12, 21), fill=R0)
    # LED de estado (verde = en marcha) y remaches
    d.point((27, 24), fill=(90, 220, 110, 255))
    for p in ((4, 4), (9, 4), (22, 23), (22, 27)):
        d.point(p, fill=S3)
    return im


def main():
    out = {}
    for name, fn in (("exo_frame_mk1", frame), ("power_servos", servos)):
        im = fn()
        im.save(A / f"textures/item/{name}.png")
        (A / f"models/item/{name}.json").write_text(json.dumps(
            {"parent": "minecraft:item/generated", "textures": {"layer0": f"tecnocinetico:item/{name}"}}, indent=2) + "\n")
        out[name] = im
    if len(sys.argv) > 1:
        sheet = Image.new("RGBA", (64 + 8, 32), (60, 60, 60, 255))
        sheet.alpha_composite(out["exo_frame_mk1"], (0, 0))
        sheet.alpha_composite(out["power_servos"], (40, 0))
        sheet.resize((72 * 8, 32 * 8), Image.NEAREST).save(sys.argv[1])
    print("ok: iconos del exoesqueleto")


if __name__ == "__main__":
    main()
