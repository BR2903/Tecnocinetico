"""Iconos planos (32x32) del exoesqueleto: marcos Mk I (Ingeniero, Tirador, Combatiente) y Servos de Fuerza. + modelos item/generated.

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


G0, G1, G2 = (62, 72, 42, 255), (92, 106, 60, 255), (128, 144, 86, 255)        # oliva (Tirador)
H0, H1, H2 = (150, 70, 20, 255), (206, 110, 34, 255), (238, 156, 70, 255)     # naranja de peligro (Combatiente)


def frame_shooter():
    """Tirador: hombreras y antebrazos oliva, estabilizadores de latón en los brazos y una mira en el pecho."""
    im = frame()
    d = ImageDraw.Draw(im)
    bar(d, 5, 5, 26, 8, G0, G1, G2)
    for x in (3, 25):
        bar(d, x, 6, x + 3, 17, G0, G1, G2)
        bar(d, x, 13, x + 3, 15, B0, B1, B2)                # estabilizador
    d.rectangle((15, 2, 16, 3), fill=O)                       # retícula sobre la columna
    for q in ((14, 2), (17, 2), (15, 1), (16, 1)):
        d.point(q, fill=B2)
    return im


def frame_melee():
    """Combatiente: hombreras grandes con borde naranja, antebrazos gruesos y placa en el pecho."""
    im = frame()
    d = ImageDraw.Draw(im)
    for x0, x1 in ((1, 9), (22, 30)):
        bar(d, x0, 3, x1, 9, S0, S2, S3)                     # hombrera
        d.line((x0 + 1, 8, x1 - 1, 8), fill=H1)
    for x in (2, 25):
        bar(d, x, 10, x + 4, 18, S0, S1, S2)                 # antebrazo grueso
        d.line((x + 1, 16, x + 3, 16), fill=H2)
    bar(d, 11, 9, 20, 14, S0, S2, S3)                        # placa de pecho (encima de la batería)
    d.rectangle((14, 11, 17, 12), fill=Y1)                   # se ve el indicador de la batería
    return im


K0, K1, K2 = (100, 82, 50, 255), (146, 122, 78, 255), (190, 166, 116, 255)   # caqui (Explorador)


def frame_explorer():
    """Explorador: hombreras y cadera caqui, gafas arriba y muelles de latón en las rodillas (amortiguan caídas)."""
    im = frame()
    d = ImageDraw.Draw(im)
    bar(d, 5, 5, 26, 8, K0, K1, K2)
    bar(d, 8, 15, 23, 18, K0, K1, K2)
    for x in (10, 18):                                       # muelles de rodilla
        for y in (21, 23, 25):
            d.line((x - 1, y, x + 4, y), fill=B1)
        d.line((x - 1, 22, x + 4, 22), fill=O)
        d.line((x - 1, 24, x + 4, 24), fill=O)
    d.rectangle((12, 1, 19, 3), fill=O)                      # gafas
    d.rectangle((13, 2, 14, 2), fill=Y2)
    d.rectangle((17, 2, 18, 2), fill=Y2)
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
    for name, fn in (("exo_frame_mk1", frame), ("exo_frame_shooter_mk1", frame_shooter),
                     ("exo_frame_melee_mk1", frame_melee), ("exo_frame_explorer_mk1", frame_explorer), ("power_servos", servos)):
        im = fn()
        im.save(A / f"textures/item/{name}.png")
        (A / f"models/item/{name}.json").write_text(json.dumps(
            {"parent": "minecraft:item/generated", "textures": {"layer0": f"tecnocinetico:item/{name}"}}, indent=2) + "\n")
        out[name] = im
    if len(sys.argv) > 1:
        sheet = Image.new("RGBA", (40 * len(out), 32), (60, 60, 60, 255))
        for i, im in enumerate(out.values()):
            sheet.alpha_composite(im, (40 * i, 0))
        sheet.resize((sheet.width * 6, 32 * 6), Image.NEAREST).save(sys.argv[1])
    print("ok: iconos del exoesqueleto")


if __name__ == "__main__":
    main()
