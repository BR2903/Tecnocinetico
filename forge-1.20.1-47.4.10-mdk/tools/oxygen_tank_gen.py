"""Tanque de Oxígeno (premio de la Draga): dos botellas amarillas, el color de los brazos que se le cortan.
python tools/oxygen_tank_gen.py [vista_previa.png]
Las mismas cajas dan el modelo puesto (client/OxygenTankModel.java, coordenadas del torso: y hacia abajo, espalda en z = +2),
el del inventario (models/item/oxygen_tank.json) y la textura de los dos (64x32; sin capa luminosa).
"""
import json
import random
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/tecnocinetico"
JAVA = ROOT / "src/main/java/com/bryanamaya/tecnocinetico/client/OxygenTankModel.java"
# material, uv, origen, tamaño
BOXES = [("plate", (0, 0), (-3, 1, 2), (6, 8, 1)),
         ("tank", (16, 0), (-3.6, 0.5, 3), (3, 9, 3)), ("tank", (16, 0), (0.6, 0.5, 3), (3, 9, 3)),
         ("cap", (30, 0), (-3.1, -0.5, 3.5), (2, 1, 2)), ("cap", (30, 0), (1.1, -0.5, 3.5), (2, 1, 2)),
         ("cap", (30, 4), (-3.1, 9.5, 3.5), (2, 1, 2)), ("cap", (30, 4), (1.1, 9.5, 3.5), (2, 1, 2)),
         ("pipe", (40, 0), (-2.5, -1.5, 4), (5, 1, 1)),
         ("dial", (40, 4), (-1, -2, 5), (2, 2, 1)),
         ("strap", (30, 10), (-4, 2.5, 2.7), (8, 1, 4)), ("strap", (30, 10), (-4, 6.5, 2.7), (8, 1, 4))]
# boquilla, en coordenadas de la cabeza (cara en z = -4): regulador con válvula amarilla y dos mangueras hasta las botellas.
# Las mangueras van a 4,55 px para asomar también por fuera de un casco.
MOUTH = [("rubber", (0, 16), (-1.5, -3, -6), (3, 2, 2)), ("valve", (12, 16), (-1, -3, -7), (2, 2, 1)),
         ("hose", (0, 21), (-5.55, -2.5, -5.55), (4, 1, 1)), ("hose", (0, 21), (1.55, -2.5, -5.55), (4, 1, 1)),
         ("hose", (20, 16), (-5.55, -2.5, -4.55), (1, 1, 9)), ("hose", (20, 16), (4.55, -2.5, -4.55), (1, 1, 9)),
         ("hose", (0, 24), (-5.55, -2.5, 4.45), (4, 1, 1)), ("hose", (0, 24), (1.55, -2.5, 4.45), (4, 1, 1))]
COL = {"rubber": (40, 42, 44), "valve": (196, 150, 44), "hose": (52, 54, 56), "plate": (62, 66, 72), "tank": (196, 150, 44), "cap": (104, 108, 114), "pipe": (150, 96, 56), "dial": (92, 96, 102), "strap": (46, 44, 40)}
RUST = (126, 68, 38)


def regions(u, v, w, h, d):
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "west": (u, v + d, d, h), "north": (u + d, v + d, w, h),
            "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def texture():
    im, r = Image.new("RGBA", (64, 32)), random.Random(7)
    for mat, (u, v), _, size in BOXES + MOUTH:
        for face, (x0, y0, w, h) in regions(u, v, *size).items():
            for y in range(h):
                for x in range(w):
                    c, k = COL[mat], r.uniform(.94, 1.05)
                    if mat == "tank" and face not in ("up", "down"):
                        if y == 0:
                            c = (222, 218, 204)                                     # hombro blanco: botella de oxígeno
                        elif r.random() < .08:
                            c = RUST
                        k *= (1.16, 1.0, .78)[x]
                    elif mat == "dial" and face == "south":
                        c = (226, 220, 200) if (x, y) != (1, 0) else (176, 44, 34)  # esfera y aguja
                    elif mat == "plate" and (x in (0, w - 1) or y in (0, h - 1)):
                        k *= .75
                    elif mat == "hose" and (x if w > h else y) % 2:
                        k *= .7                                                     # anillos de la manguera
                    elif mat == "valve" and face == "north" and (x, y) == (0, 0):
                        k *= 1.25
                    elif mat == "strap" and face == "south" and x in (3, 4):
                        c = (150, 150, 146)                                         # hebilla
                    im.putpixel((x0 + x, y0 + y), tuple(min(255, round(q * k)) for q in c) + (255,))
    return im


def java():
    lines, mouth = ("\n".join("                .texOffs(%d, %d).addBox(%sF, %sF, %sF, %d, %d, %d)" % (*uv, *o, *s) for _, uv, o, s in b) for b in (BOXES, MOUTH))
    JAVA.write_text(f'''package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;

/** Tanque de Oxígeno puesto: "tank" en la espalda (hueso del torso) y "mouth", la boquilla (hueso de la cabeza). GENERADO por tools/oxygen_tank_gen.py. */
public final class OxygenTankModel {{

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "oxygen_tank"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/oxygen_tank.png");

    private OxygenTankModel() {{}}

    public static LayerDefinition createLayer() {{
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("tank", CubeListBuilder.create()
{lines},
                PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("mouth", CubeListBuilder.create()
{mouth},
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }}
}}
''', encoding="utf-8")


def item():
    k, els = 1.15, []
    for _, uv, o, s in BOXES:
        x, y, z = o
        fr = [8 + x * k, 8 - (y + s[1] - 4.3) * k, 8 + (z - 4.2) * k]
        to = [8 + (x + s[0]) * k, 8 - (y - 4.3) * k, 8 + (z + s[2] - 4.2) * k]
        els.append({"from": [round(q, 3) for q in fr], "to": [round(q, 3) for q in to],
                    "faces": {f: {"uv": [a / 4, b / 2, (a + w) / 4, (b + h) / 2], "texture": "#0"} for f, (a, b, w, h) in regions(*uv, *s).items()}})
    display = json.loads((A / "models/item/thermal_cooler.json").read_text(encoding="utf-8"))["display"]
    (A / "models/item/oxygen_tank.json").write_text(json.dumps({"credit": "Tecnocinetico - oxygen_tank_gen.py", "texture_size": [64, 32],
        "textures": {"0": "tecnocinetico:item/oxygen_tank", "particle": "tecnocinetico:item/oxygen_tank"}, "elements": els, "display": display}, indent=1) + "\n", encoding="utf-8")


def main():
    im = texture()
    im.save(A / "textures/entity/oxygen_tank.png")
    im.save(A / "textures/item/oxygen_tank.png")
    java()
    item()
    print("ok: tanque de oxígeno")


if __name__ == "__main__":
    main()
