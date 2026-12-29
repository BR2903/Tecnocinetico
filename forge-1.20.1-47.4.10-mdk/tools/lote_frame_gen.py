"""Armazón de Lote (esqueleto con servos y clavadora): textura, malla Java, clavo y vista previa (build/lote/armazon.png).
Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/lote_frame_gen.py        (los Luchadores están en lote_gen.py)
"""
import copy
import json
import random
import sys
from pathlib import Path
from PIL import Image, ImageChops

sys.path.insert(0, str(Path(__file__).resolve().parent))
import lote_gen as L  # noqa: E402
from lote_gen import HEAD, INK, LSkin, STEEL, TEX, shade  # noqa: E402
from guardian_rig import ROOT, Rig, preview  # noqa: E402
from mob_remodel_rigs import panel  # noqa: E402

OUT = ROOT / "build/lote"
JAVA = ROOT / "src/main/java/com/bryanamaya/tecnocinetico/entity/client/FrameLayers.java"
BONE = [(134, 126, 104), (184, 176, 150), (212, 205, 180), (232, 227, 206)]
COPPER = [(96, 54, 32), (150, 88, 50), (190, 118, 70)]


# ------------------------------------------------------------------ Armazón
def frame_skin():
    s = LSkin(71)
    dark = (30, 25, 24)

    def fn(face, x, y, w, h):
        c = shade(BONE, face, x, y, w, h, s.r, 0.3)
        if face == "front":
            if y in (3, 4) and x in (1, 2, 5, 6):
                return dark                                            # cuencas
            if y == 5 and x in (3, 4):
                return dark                                            # nariz
            if y == 2 and x in (1, 2, 5, 6):
                return BONE[1]
            if y == 6:
                return BONE[3] if 1 <= x <= 6 else BONE[0]
            if y == 7:
                return BONE[3] if x in (1, 3, 5) else (70, 62, 52)     # dientes
        if face in ("left", "right") and 4 <= y <= 5 and 3 <= x <= 4:
            return BONE[0]                                             # sien hundida
        if face == "back" and y == 6 and 2 <= x <= 5:
            return INK if x != 4 else BONE[2]                          # código de lote
        if (face, x, y) in (("front", 6, 0), ("front", 5, 1), ("right", 2, 1), ("right", 3, 2), ("back", 2, 2), ("back", 3, 3)):
            return BONE[0]                                             # grietas
        return c
    s.put(HEAD, fn)
    return s


def frame_materials(im, glow):
    L.MATS["armature"] = {"main": (150, 88, 50), "accent": (96, 54, 32), "kind": "canvas"}
    L.materials(im, glow, "armature")
    r = random.Random(5)
    for y in range(96, 128):                                           # hueso (hueco de la tela)
        for x in range(64):
            n = r.random()
            c = BONE[2] if n < .45 else BONE[1] if n < .9 else BONE[3] if n < .96 else BONE[0]
            if (y - 96) % 9 == 8:
                c = BONE[0]
            im.putpixel((x, y), c + (255,))
    for y in range(96, 128):                                           # cable de cobre trenzado
        for x in range(64, 128):
            im.putpixel((x, y), COPPER[(x + y) % 3] + (255,))


def frame_rig():
    r = Rig()
    B, S, D, G, T, C = "l_cloth", "l_steel", "l_dark", "l_led", "l_tag", "l_accent"
    for n, at in (("head", (0, 0, 0)), ("body", (0, 0, 0)), ("right_arm", (-5, 2, 0)), ("left_arm", (5, 2, 0)),
                  ("right_leg", (-1.9, 12, 0)), ("left_leg", (1.9, 12, 0))):
        r.part(n, "root", at)
    # cabeza: cráneo, ojo de cámara, placa atornillada, mandíbula con bisagra, crotal
    r.cube("head", "l_skin_head", (-4, -8, -4), (8, 8, 8))
    eye = panel(r, "eye", "head", (-2, -4.1, -4.3), (2.8, 2.8, 1), material=S)
    r.cube(eye, G, (-.8, -.8, -.8), (1.6, 1.6, .5))
    r.cube("head", G, (1.5, -4.6, -4.2), (1, 1, .4))
    plate = panel(r, "plate", "head", (2.4, -7.6, -.6), (3.8, 1.4, 6), material=S)
    r.cube(plate, D, (-.4, -3.4, 1.4), (.6, 2.8, .6))                   # antena
    r.cube(plate, G, (-.6, -4.1, 1.2), (1, .8, 1))
    for x in (-4.4, 3.6):
        r.cube("head", S, (x, -2.4, -1), (.8, 2, 2))                    # bisagras
    tag = panel(r, "tag", "head", (4.4, -4.6, 2.2), (.6, 2.4, 1.8), material=T)
    r.cube(tag, S, (-.1, -1.6, -.3), (.8, .6, .6))
    # torso: columna, costillas huecas, batería dentro, hombros y pelvis
    r.cube("body", S, (-.8, 0, .4), (1.6, 11, 1.4))
    for y in (1.2, 3.4, 5.6, 7.8, 9.4):
        r.cube("body", B, (-1.3, y, .9), (2.6, 1, 1.5))                 # vértebras
    r.cube("body", S, (-4.6, -.2, -.9), (9.2, 1.2, 1.8))                # barra de hombros
    for i, (y, w) in enumerate(((1.4, 7), (3.3, 7.6), (5.2, 7.2), (7.1, 6))):
        for s in (-1, 1):
            x = s * w / 2
            r.cube("body", B, (min(x, x - s), y, -2.2), (1, 1, 4))
            r.cube("body", B, (min(s * .9, x - s * .1), y + .2, -2.6), (w / 2 - 1, .9, .9))
            r.cube("body", B, (min(s * 1.1, x - s * .1), y - .2, 1.5), (w / 2 - 1.2, .9, .8))
    r.cube("body", B, (-.8, 1.2, -2.8), (1.6, 6.4, .9))                 # esternón
    core = panel(r, "core", "body", (0, 4.6, -.7), (3.4, 4.4, 2), material=D)
    for s in (-1, 1):
        r.cube(core, G, (s * 1.35 - .35, -1.6, -1.25), (.7, 3.2, .5))
    r.cube("body", C, (-2.2, 6.6, -.6), (.7, 4, .7))                    # cables a la cadera
    r.cube("body", C, (1.5, 6.6, -.4), (.7, 4, .7))
    r.cube("body", B, (-3, 10, -1.4), (6, 1.8, 2.8))                    # pelvis
    r.cube("body", S, (-3.4, 10.6, -.8), (6.8, 1, 1.6))
    # brazos: servo, húmero, codo y antebrazo; el derecho acaba en clavadora
    for n, s in (("right_arm", -1), ("left_arm", 1)):
        x = s
        r.cube(n, S, (x - 1.5, -2, -1.5), (3, 3, 3))
        r.cube(n, D, (x + (1.3 if s > 0 else -1.9), -1.1, -.7), (.6, 1.4, 1.4))
        r.cube(n, B, (x - .8, 1, -.8), (1.6, 3.6, 1.6))
        r.cube(n, C, (x - .4, .8, .9), (.6, 4.4, .6))
        r.cube(n, S, (x - 1.2, 4, -1.2), (2.4, 2, 2.4))
        r.cube(n, B, (x - .8, 6, -.8), (1.6, 3.4, 1.6))
    gun = r.part("nailer", "right_arm", (-1, 8, 0))
    r.cube(gun, S, (-1.7, -1.4, -1.9), (3.4, 4, 3.8))
    r.cube(gun, T, (-1.9, -.4, -2.1), (3.8, .9, 4.2))                   # franja amarilla
    r.cube(gun, D, (-.8, 2.6, -.8), (1.6, 2.6, 1.6))                    # boca
    r.cube(gun, S, (-.3, 5, -.3), (.6, 1.2, .6))                        # clavo asomando
    r.cube(gun, D, (-.7, -.6, 1.8), (1.4, 5, 2))                        # peine de clavos
    for k in range(4):
        r.cube(gun, S, (-.9, -.2 + k * 1.15, 2.6), (1.8, .5, .5))
    r.cube(gun, G, (-.4, -1, -2.3), (.8, .8, .4))
    r.cube("left_arm", S, (0, 8.8, -1), (2, 1.2, 2))                    # pinza
    for z in (-1.2, .5):
        r.cube("left_arm", D, (-.1, 9.8, z), (.7, 2.2, .7))
        r.cube("left_arm", D, (1.4, 9.8, z), (.7, 2.2, .7))
    # piernas
    for n in ("right_leg", "left_leg"):
        r.cube(n, S, (-1.35, -.45, -1.6), (2.7, 2.05, 3.2))      # sin caras en el plano de la pelvis
        r.cube(n, B, (-.9, 1.4, -.9), (1.8, 3.4, 1.8))
        r.cube(n, S, (-1.3, 4.6, -1.4), (2.6, 2.2, 2.6))
        r.cube(n, D, (-.7, 5, -1.8), (1.4, 1.4, .6))
        r.cube(n, B, (-.8, 6.8, -.8), (1.6, 3.6, 1.6))
        r.cube(n, D, (-.4, 6.4, .9), (.8, 3.8, .8))                     # pistón
        r.cube(n, S, (-1.5, 10.6, -2.8), (3, 1.4, 4.4))
    return r


# ------------------------------------------------------------------ vista previa
def posed(r, pose):
    r = copy.deepcopy(r)
    p = {x["name"]: x for x in r.parts}
    if pose == "aim":
        p["right_arm"]["rot"] = (-1.35, .1, 0)
        p["left_arm"]["rot"] = (-.25, 0, -.1)
    elif pose == "crawl":
        r.parts = [x for x in r.parts if "leg" not in x["name"]]
        for n in ("head", "body", "right_arm", "left_arm"):
            x, y, z = p[n]["at"]
            p[n]["at"] = (x, y + 12.5, z)
        p["body"]["rot"] = (.25, 0, 0)
        p["right_arm"]["rot"] = (-1.4, .1, 0)
        p["left_arm"]["rot"] = (-.5, 0, -.5)
    return r


def write_java(r):
    from guardian_rig import java_parts
    JAVA.write_text(f"""package com.bryanamaya.tecnocinetico.entity.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** Generado por tools/lote_frame_gen.py: Armazón de Lote (huesos, servos y clavadora). */
public final class FrameLayers {{

    private FrameLayers() {{}}

    public static LayerDefinition create() {{
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
{java_parts(r)}
        return LayerDefinition.create(mesh, 128, 128);
    }}
}}
""", encoding="utf-8")


def nail():
    """Clavo en vuelo, con el despiece de la textura de flecha (32x32)."""
    im = Image.new("RGBA", (32, 32))
    for x in range(3, 13):
        im.putpixel((x, 2), (STEEL[3] if x % 3 else (170, 176, 182)) + (255,))
    im.putpixel((13, 2), (206, 210, 214, 255))
    for y in (1, 2, 3):
        im.putpixel((2, y), (150, 154, 160, 255))
    for x in range(1, 4):
        for y in range(6, 9):
            im.putpixel((x, y), (STEEL[3] if (x, y) == (2, 7) else STEEL[2]) + (255,))
    im.save(TEX.parent / "nail.png")


def main():
    import render_zbuffer
    r = frame_rig()
    write_java(r)
    s = frame_skin()
    im, glow = (Image.new("RGBA", (128, 128)) for _ in range(2))
    im.paste(s.img, (0, 0))
    glow.paste(s.glow, (0, 0))
    frame_materials(im, glow)
    im.save(TEX / "armature.png")
    glow.save(TEX / "armature_glow.png")
    nail()
    original = render_zbuffer.tex_path
    flat = L.flattened("armature")
    render_zbuffer.tex_path = lambda ref, t: flat if "armature" in (t.get(ref[1:], ref) if ref.startswith("#") else ref) else original(ref, t)
    out = Image.new("RGB", (380 * 3, 520), (34, 39, 45))
    for i, (yaw, pose) in enumerate(((205, "aim"), (25, None), (215, "crawl"))):
        preview(posed(r, pose), f"lote_new/armature{i}")
        pic = render_zbuffer.render(json.loads((ROOT / f"build/guardian_previews/lote_new/armature{i}.json").read_text(encoding="utf-8")), yaw, 14, 14)
        pic = pic.crop(ImageChops.difference(pic, Image.new("RGB", pic.size, (63, 63, 63))).getbbox())
        pic.thumbnail((356, 500))
        out.paste(pic, (i * 380 + 12, 10))
    out.save(OUT / "armazon.png")
    print("ok", OUT / "armazon.png")


if __name__ == "__main__":
    main()
