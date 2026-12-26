"""Exoesqueleto por clases: retoca textures/gui/tactical_gear.png con los 3 PUERTOS DE CLASE.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/exo_class_gui_gen.py [preview.png]
- Puertos de clase en la fila de la muñeca derecha: (116,106) Mk I (el antiguo puerto de brazos), (134,106) Mk II y
  (152,106) Mk III, con borde ámbar y marcas I / II / III de fondo.
- El interruptor de la muñeca derecha pasa encima de su ranura (lo dibuja la pantalla).
Las posiciones deben coincidir con menu/TacticalMenu.POS y client/TacticalScreen. Ejecutar después de exo_gui_gen.py.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw
from tactical_gui_gen import slot, BG, GHOST, CYAN_DIM

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"
PORTS = [(116, 106), (134, 106), (152, 106)]
AMBER = (196, 146, 52)


def main():
    p = A / "textures/gui/tactical_gear.png"
    img = Image.open(p).convert("RGBA")
    d = ImageDraw.Draw(img)
    d.rectangle((114, 103, 171, 124), fill=BG + (255,))                 # borra el puerto de brazos antiguo
    for i, (x, y) in enumerate(PORTS):
        slot(d, x, y, AMBER)
        n = i + 1                                                       # marcas I, II, III
        w = n * 2 + (n - 1)
        x0 = x + 8 - w // 2
        for k in range(n):
            d.rectangle((x0 + k * 3, y + 4, x0 + k * 3 + 1, y + 11), fill=GHOST)
    d.rectangle((96, 104, 115, 123), outline=CYAN_DIM)               # borde de la muñeca derecha (compartido)
    img.save(p)
    if len(sys.argv) > 1:
        img.crop((0, 0, 176, 166)).resize((176 * 4, 166 * 4), Image.NEAREST).save(sys.argv[1])
    print("ok: puertos de clase en la pantalla del exoesqueleto")


if __name__ == "__main__":
    main()
