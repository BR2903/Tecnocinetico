"""Icono del Casco Presurizado (pieza del Caza que suelta la Draga): sección de casco con su ojo de buey y remaches.
Uso: python tools/pressure_hull_gen.py"""
import json
from pathlib import Path
from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"


def main():
    im = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(im)
    # cuaderna curva por detrás y chapa amarilla de la Draga encima
    d.polygon([(6, 3), (25, 3), (29, 9), (29, 22), (25, 28), (6, 28), (2, 22), (2, 9)], fill="#2b2d31", outline="#17181b")
    d.polygon([(7, 5), (24, 5), (27, 10), (27, 21), (24, 26), (7, 26), (4, 21), (4, 10)], fill="#c98f1c")
    d.polygon([(7, 5), (24, 5), (27, 10), (4, 10)], fill="#e6b02c")
    d.line((8, 5, 23, 5), fill="#f7d465")
    d.polygon([(4, 21), (27, 21), (24, 26), (7, 26)], fill="#9a6a15")
    for x, y in ((8, 7), (15, 7), (22, 7), (5, 12), (5, 19), (26, 12), (26, 19), (8, 24), (15, 24), (22, 24)):
        d.point((x, y), fill="#fbe39a")
        d.point((x + 1, y + 1), fill="#6d4a10")
    for x, y in ((11, 5), (12, 6), (25, 22), (24, 23), (6, 22), (7, 23)):
        d.point((x, y), fill="#8b4a26")                                   # óxido
    # ojo de buey: aro de acero, junta y cristal oscuro con reflejo
    d.ellipse((8, 8, 23, 23), fill="#8d9299", outline="#2b2d31")
    d.arc((9, 9, 22, 22), 180, 300, fill="#c9cdd2")
    d.ellipse((11, 11, 20, 20), fill="#1b2a33", outline="#3b3f45")
    d.line((13, 17, 17, 13), fill="#86a4b2")
    d.line((13, 15, 15, 13), fill="#b9d0da")
    d.line((16, 18, 18, 16), fill="#4f6d7c")
    for x, y in ((15, 9), (15, 22), (9, 15), (22, 15)):
        d.point((x, y), fill="#3b3f45")
    im.save(ASSETS / "textures/item/pressure_hull.png")
    (ASSETS / "models/item/pressure_hull.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "tecnocinetico:item/pressure_hull"}}), encoding="utf-8")


if __name__ == "__main__":
    main()
