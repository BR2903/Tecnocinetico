"""Exoesqueleto (parte 1): retoca textures/gui/tactical_gear.png sobre lo que ya hay.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/exo_gui_gen.py [preview.png]
- Ranura del MARCO dentro de la ventana del personaje, abajo a la izquierda (31,104), con silueta de marco.
- Puerto de BRAZOS a la derecha de la muñeca derecha (134,106), con silueta de brazo.
- Hueco de la barra de batería del marco en el borde derecho de la ventana (x 88-91, y 20-114): la rellena la pantalla.
Las posiciones deben coincidir con menu/TacticalMenu.POS y client/TacticalScreen.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw
from tactical_gui_gen import slot, BG, GHOST, CYAN_DIM

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"
FRAME = (31, 104)
ARMS = (134, 106)
BAR = (88, 20, 91, 114)

FRAME_GHOST = ["................", "......####......", "......#..#......", "...##########...", "...#...##...#...",
               "...#...##...#...", "...#..####..#...", "......####......", "......#..#......", ".....##..##.....",
               ".....#....#.....", ".....#....#.....", ".....#....#.....", "....##....##....", "................",
               "................"]
ARM_GHOST = ["................", "..####..........", "..#####.........", "...#####........", "....##.##.......",
             ".....#..##......", ".....##..##.....", "......##..##....", ".......##..###..", "........##.####.",
             ".........#######", "..........######", "...........####.", "................", "................",
             "................"]


def ghost(d, x, y, rows):
    for yy, row in enumerate(rows):
        for xx, ch in enumerate(row):
            if ch == "#":
                d.point((x + xx, y + yy), fill=GHOST)


def build():
    path = A / "textures/gui/tactical_gear.png"
    im = Image.open(path).convert("RGBA")
    assert im.size == (256, 256)
    d = ImageDraw.Draw(im)
    slot(d, *FRAME, CYAN_DIM)
    ghost(d, *FRAME, FRAME_GHOST)
    d.rectangle((ARMS[0] - 2, ARMS[1] - 2, ARMS[0] + 17, ARMS[1] + 17), fill=BG + (255,))
    slot(d, *ARMS, CYAN_DIM)
    ghost(d, *ARMS, ARM_GHOST)
    x0, y0, x1, y1 = BAR
    d.rectangle((x0 - 1, y0 - 1, x1 + 1, y1 + 1), fill=(40, 44, 50, 255))
    d.rectangle((x0, y0, x1, y1), fill=(10, 11, 13, 255))
    return im, path


if __name__ == "__main__":
    im, path = build()
    im.save(path)
    if len(sys.argv) > 1:
        im.crop((0, 0, 176, 248)).resize((528, 744), Image.NEAREST).save(sys.argv[1])
    print("ok: interfaz del exoesqueleto")
