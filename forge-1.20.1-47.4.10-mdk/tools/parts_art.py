"""Arte plano (16x16, estilo vanilla) de componentes y materiales pequeños: cinetrita (en bruto, cristal refinado y
fragmento), Resistencia 330 Ω y Transductor Piezo-Cúprico. La cinetrita es un CRISTAL, no un metal: nada de lingotes. El usuario prefiere arte normal (no 3D) en estos objetos.

python tools/parts_art.py      (desde forge-1.20.1-47.4.10-mdk)
"""
import json
from pathlib import Path

from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"


def draw(rows, pal):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), pal[ch] + (255,))
    return img


# fragmento de cinetrita: cristal facetado en diagonal (como la esquirla de amatista), cian con brillo
SHARD = [
    "................",
    ".............o..",
    "............oWo.",
    "...........oWho.",
    "..........oWhmo.",
    ".........oWhmo..",
    "...o....oWhmo...",
    "..oWo..oWhmdo...",
    "..oWho.oWhmdo...",
    "..ohmdohhmdo....",
    "...omdhhmdo.....",
    "...ommhmdo......",
    "....ommdo.......",
    ".....odo........",
    "......o.........",
    "................",
]
SHARD_PAL = {"o": (14, 70, 86), "W": (230, 255, 255), "h": (150, 240, 252), "m": (70, 200, 228), "d": (34, 130, 160)}

# cinetrita en bruto (elegida por el usuario, 2026-12-29): roca con cristales gruesos, borde de su mismo color, como en Minecraft
RAW_CINETRITE = [
    "................",
    "......OOO.......",
    ".....O445O..OO..",
    "....O44532OO45O.",
    "....O43321O1432O",
    "...OO43321O1321O",
    "..O4O3221O24321O",
    ".O452O21KO23211O",
    ".O4321KgGKO211Ok",
    ".O3221gGggKKKKgk",
    ".OO21KggKgGGgKgk",
    ".kKKggGgKKggggkk",
    ".kgGggggkOOKggk.",
    "..kkggKkO43Okk..",
    "....kkkkO21Ok...",
    ".........OO.....",
]
RAW_CINETRITE_PAL = {"o": (22, 63, 87), "O": (34, 98, 127), "1": (43, 132, 166), "2": (63, 169, 204), "3": (104, 203, 228), "4": (158, 231, 244), "5": (226, 251, 255), "k": (61, 61, 66), "K": (90, 90, 94), "g": (119, 119, 122), "G": (148, 148, 150)}

# cristal de cinetrita (procesado): cristal tallado, prisma hexagonal con dos puntas, facetas y destello
CINETRITE_CRYSTAL = [
    "................",
    ".......o........",
    "......oWo...+...",
    ".....oWWho.+*+..",
    "....oWWhhmo.+...",
    "....oWhhmdo.....",
    "....oWhmmdo.....",
    "....oWhmmdo.....",
    "....oWhmmdo.....",
    "....oWhmmdo.....",
    "....ohhmmdo.....",
    "....ohmmddo.....",
    ".....ohmdo......",
    "......omo.......",
    ".......o........",
    "................",
]
CINETRITE_CRYSTAL_PAL = dict(SHARD_PAL, **{"+": (120, 230, 250), "*": (240, 255, 255)})

# resistencia de 330 Ω (dibujada por cálculo): cuerpo beige en diagonal con extremos abombados, bandas
# naranja-naranja-marrón-dorado bien marcadas y patas de alambre
def resistor_img():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    body, band = (226, 206, 160), {-3: (230, 128, 30), -1: (230, 128, 30), 1: (110, 58, 28), 3: (220, 180, 60)}
    cells = {}
    for y in range(16):
        for x in range(16):
            a, t = x - y, x + y - 15                                     # a = a lo largo, t = a lo ancho
            half = 2 if abs(a) in (5, 6) else 1                           # extremos abombados
            if abs(a) <= 6 and abs(t) <= half:
                c = band.get(a, body) if abs(t) <= 1 else body
                if t == -half or (abs(a) in (5, 6) and t == -2):
                    c = tuple(min(255, int(v * 1.12)) for v in c)         # luz
                elif t == half:
                    c = tuple(int(v * 0.75) for v in c)                  # sombra
                cells[(x, y)] = c
            elif 7 <= abs(a) <= 14 and t in (0, 1) and (x + y) % 2 == 1:
                cells[(x, y)] = (190, 192, 198)                           # patas
    for (x, y), c in cells.items():
        img.putpixel((x, y), c + (255,))
    for (x, y) in list(cells):                                            # contorno del cuerpo
        if abs(x - y) <= 6:
            for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in cells:
                    img.putpixel((nx, ny), (70, 54, 36, 255))
    return img


# transductor piezo-cúprico: disco de cobre con la cerámica blanca, electrodo plateado, punto de cinetrita y dos cables
PIEZO = [
    "................",
    ".....oooooo.....",
    "...ooccccccoo...",
    "..occCCCCCCcco..",
    "..ocCwwwwwwCco..",
    ".ocCwwssssswCco.",
    ".ocCwssssssswCo.",
    ".ocCwssskssswCo.",
    ".ocCwsssssswCco.",
    ".ocCwwssssswCco.",
    "..ocCwwwwwwCco..",
    "..occCCCCCCcco..",
    "...ooccccccRR...",
    ".....oooooo.RR..",
    "......KK.....RR.",
    ".......KK.......",
]
PIEZO_PAL = {"o": (86, 46, 24), "c": (176, 100, 56), "C": (214, 140, 84), "w": (232, 230, 220), "s": (180, 186, 196),
             "k": (90, 225, 245), "R": (200, 40, 34), "K": (30, 30, 32)}


# Pila de Uranio: cilindro de plomo con tapas, ventana verde (pastilla dentro) y franja amarilla de aviso
URANIUM_CELL = [
    "................",
    "......oooo......",
    ".....otTTso.....",
    "....oooooooo....",
    "...oLlllmmdko...",
    "...olllmmmdko...",
    "...oyYyYyYyyo...",
    "...olokkkkoko...",
    "...olkGgguklo...",
    "...olkGgguklo...",
    "...olkggUuklo...",
    "...olokkkkoko...",
    "...oyYyYyYyyo...",
    "...olllmmmdko...",
    "....oddddkko....",
    ".....oooooo.....",
]
URANIUM_CELL_PAL = {"o": (30, 33, 43), "L": (163, 174, 196), "l": (113, 123, 146), "m": (91, 98, 114), "d": (69, 75, 90), "k": (43, 48, 60),
                    "t": (185, 197, 210), "T": (240, 246, 250), "s": (108, 120, 136), "y": (214, 168, 44), "Y": (60, 50, 26),
                    "G": (220, 247, 176), "g": (169, 221, 108), "U": (124, 184, 74), "u": (85, 140, 54)}


# Virote de Arpón: punta con dos aletas, asta de acero y anillas de latón, en diagonal
HARPOON_BOLT = [
    "............ooo.",
    "...........oWWo.",
    "......ooooohWdo.",
    "......ohhhWhdo..",
    ".......oohWdho..",
    "........oWdoho..",
    ".......omdoooho.",
    "......omdo..oho.",
    ".....oybo....o..",
    "....omdo........",
    "...omdo.........",
    "..omdo..........",
    ".oybo...........",
    ".obo............",
    "..o.............",
    "................",
]
HARPOON_BOLT_PAL = {"o": (34, 37, 46), "W": (240, 244, 248), "h": (196, 204, 214), "m": (150, 158, 172), "d": (98, 106, 122),
                    "y": (226, 184, 88), "b": (160, 112, 44)}


def main():
    for name, img in (("raw_cinetrite", draw(RAW_CINETRITE, RAW_CINETRITE_PAL)),
                      ("cinetrite_ingot", draw(CINETRITE_CRYSTAL, CINETRITE_CRYSTAL_PAL)),   # id antiguo; es el Cristal de Cinetrita
                      ("cinetrite_shard", draw(SHARD, SHARD_PAL)), ("resistor_330_ohm", resistor_img()),
                      ("piezo_transducer", draw(PIEZO, PIEZO_PAL)), ("harpoon_bolt", draw(HARPOON_BOLT, HARPOON_BOLT_PAL)), ("uranium_cell", draw(URANIUM_CELL, URANIUM_CELL_PAL))):
        img.save(A / f"textures/item/{name}.png")
        (A / f"models/item/{name}.json").write_text(json.dumps(
            {"parent": "minecraft:item/generated", "textures": {"layer0": f"tecnocinetico:item/{name}"}}, indent=2) + "\n", encoding="utf-8")
    print("ok: arte plano de componentes")


if __name__ == "__main__":
    main()
