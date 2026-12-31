"""Texturas de los bloques de la arena de la Araña de Asedio: core_console_top.png / core_console_side.png (16x16) y
core_barrier.png (16x16, translúcida). La araña se genera con tools/siege_gen.py.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/siege_spider_texture.py [preview.png]
"""
import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from turret_texture import ROOT, COPPER, HAZARD  # noqa: E402

BLOCKS = ROOT.parent / "block"
INER = [(40, 46, 60), (64, 72, 90), (88, 98, 120), (118, 130, 154)]
GRAPH = [(24, 26, 30), (38, 40, 46), (54, 57, 64), (74, 78, 88)]
CYAN = [(30, 130, 146), (70, 210, 226), (180, 248, 255)]


def blocks():
    top = Image.new("RGBA", (16, 16), (*GRAPH[1], 255))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                top.putpixel((x, y), (*INER[0], 255))
            elif 3 <= x <= 12 and 3 <= y <= 12:
                c = CYAN[2] if (x, y) in ((6, 6), (9, 9)) else CYAN[1] if (x + y) % 4 == 0 else CYAN[0]
                top.putpixel((x, y), (*c, 255))                               # pantalla
            elif (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
                top.putpixel((x, y), (*COPPER[1], 255))
    side = Image.new("RGBA", (16, 16), (*INER[1], 255))
    for y in range(16):
        for x in range(16):
            if y in (0, 15) or x in (0, 15):
                side.putpixel((x, y), (*INER[0], 255))
            elif y == 13:
                side.putpixel((x, y), (*HAZARD[(x // 2) % 2], 255))
            elif 4 <= y <= 9 and 3 <= x <= 12:
                side.putpixel((x, y), (*(GRAPH[0] if y in (4, 9) or x in (3, 12) else CYAN[0] if (x + y) % 3 else CYAN[1]), 255))
            elif y == 2:
                side.putpixel((x, y), (*INER[3], 255))
    barrier = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            grid = (x + y) % 4 == 0 or (x - y) % 4 == 0
            a = 200 if edge else 140 if grid else 70
            c = CYAN[2] if edge else CYAN[1] if grid else CYAN[0]
            barrier.putpixel((x, y), (*c, a))
    return top, side, barrier


if __name__ == "__main__":
    top, side, barrier = blocks()
    top.save(BLOCKS / "core_console_top.png")
    side.save(BLOCKS / "core_console_side.png")
    barrier.save(BLOCKS / "core_barrier.png")
    if len(sys.argv) > 1:
        prev = Image.new("RGBA", (3 * 72, 64), (48, 50, 56, 255))
        for i, t in enumerate((top, side, barrier)):
            prev.alpha_composite(t.resize((64, 64), Image.NEAREST), (i * 72, 0))
        prev.save(sys.argv[1])
    print("ok: bloques de la arena")
