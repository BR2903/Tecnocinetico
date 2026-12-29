"""Óptica Térmica (la suelta solo el Centinela de Ceniza; base del Ensamblador Industrial): textura plana 16x16 y modelo.
Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/thermal_optic_gen.py [vista_previa.png]
"""
import json
import sys
from pathlib import Path
from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"
# aro de metal quemado con tres garras y lente ámbar (el color del ojo del Centinela)
SHAPE = ["................",
         "......kkkk......",
         ".....klllmk.....",
         "...kkkmmmmkkk...",
         "..klmkaaaakmdk..",
         "..kmkabbbbakdk..",
         ".kkkabccbbbakkk.",
         ".klkbcwwcbbakdk.",
         ".kmkbcwccbbakdk.",
         ".kkkbbccbbbakkk.",
         "..kmkbbbbbakdk..",
         "..kmmkaaaakddk..",
         "...kkkmmddkkk...",
         ".....kmddk......",
         "......kkkk......",
         "................"]
COL = {"k": (30, 26, 28), "l": (138, 132, 130), "m": (92, 86, 86), "d": (62, 56, 58),
       "a": (150, 52, 16), "b": (232, 112, 24), "c": (255, 186, 64), "w": (255, 244, 200)}


def main():
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(SHAPE):
        for x, k in enumerate(row):
            if k != ".":
                im.putpixel((x, y), COL[k] + (255,))
    im.save(A / "textures/item/thermal_optic.png")
    (A / "models/item/thermal_optic.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "tecnocinetico:item/thermal_optic"}}, indent=2) + "\n", encoding="utf-8")
    if len(sys.argv) > 1:                                                     # al lado de otros materiales, ampliada
        names = ["thermal_optic", "slag_alloy", "abyssal_component", "core_processor", "swarm_core"]
        out = Image.new("RGBA", (len(names) * 180 + 20, 200), (139, 139, 139, 255))
        for i, n in enumerate(names):
            t = Image.open(A / f"textures/item/{n}.png").convert("RGBA").resize((160, 160), Image.NEAREST)
            out.paste(t, (20 + i * 180, 20), t)
        out.save(sys.argv[1])
    print("ok: óptica térmica")


if __name__ == "__main__":
    main()
