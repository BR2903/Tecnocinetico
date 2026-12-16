"""Saqueadores (bandidos) y su Cabecilla: pieles, relieve sobre el esqueleto humano, capa Java y vista previa.

Salida:
  textures/entity/bandit/{raider,raider_b,gunner,gunner_b,sniper,chief}.png   (128x128: piel 64x64 arriba a la
      izquierda + materiales del relieve abajo)
  src/main/java/.../entity/client/BanditLayers.java                           (LayerDefinition del modelo)
  build/bandit/bandidos.png                                                   (vista previa de todos)

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/bandit_gen.py
Estilo: humanos del yermo, ropa remendada, chatarra atornillada; rojo desteñido de banda, cuero, lona oliva.
Nada de cian (es de la cinetrita) ni magenta (IA/End).
"""
import copy
import random
import sys
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFont, ImageOps

sys.path.insert(0, str(Path(__file__).resolve().parent))
from guardian_rig import ROOT, UV, Rig, java_parts, preview  # noqa: E402
from mob_remodel_rigs import panel  # noqa: E402
from survivor_skin_gen import (Skin, ramp_of, banded, head, legs, arms, HEAD, HAT, BODY, JACKET,  # noqa: E402
                               R_ARM, R_SLEEVE, L_ARM, L_SLEEVE, BOOT, LEATHER, HAIR)

TEX = ROOT / "src/main/resources/assets/tecnocinetico/textures/entity/bandit"
JAVA = ROOT / "src/main/java/com/bryanamaya/tecnocinetico/entity/client/BanditLayers.java"
OUT = ROOT / "build/bandit"

# materiales del relieve: (u, v) y su región (ancho, alto) en el atlas 128x128
REGIONS = {"b_skin_head": ((0, 0), None), "b_skin_body": ((16, 16), None), "b_skin_arm": ((40, 16), None),
           "b_skin_leg": ((0, 16), None),
           "b_metal": ((0, 64), (64, 32)), "b_leather": ((64, 64), (32, 32)), "b_red": ((96, 64), (32, 32)),
           "b_canvas": ((0, 96), (64, 32)), "b_dark": ((64, 96), (64, 32)), "b_steel": ((64, 0), (64, 64)),
           # solo para la vista previa: capa exterior de la piel (en el juego la pone el PlayerModel)
           "b_hat": ((32, 0), None), "b_jacket": ((16, 32), None), "b_rsleeve": ((40, 32), None),
           "b_lsleeve": ((48, 48), None), "b_rpants": ((0, 32), None), "b_lpants": ((0, 48), None)}
UV.update({k: v[0] for k, v in REGIONS.items()})
BASE = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"}

RED = [(92, 36, 30), (128, 50, 40), (156, 66, 52), (176, 84, 66)]
OLIVE = (86, 88, 58)
DENIM = (52, 58, 70)
TAN = (148, 128, 94)
DARK_SKIN = [(104, 68, 50), (128, 86, 62), (150, 104, 76), (170, 122, 90)]
PALE_SKIN = [(170, 120, 96), (198, 146, 118), (218, 168, 138), (232, 186, 156)]


# --------------------------------------------------------------------------- pieles 64x64

def bandana(s, color, rows=(5, 7)):
    """Pañuelo sobre la boca (capa exterior de la cabeza) y anudado detrás."""
    r = ramp_of(color)

    def fn(face, x, y, w, h):
        if face in ("front", "left", "right") and rows[0] <= y <= rows[1]:
            return r[2] if y == rows[0] else r[1] if (x + y) % 3 else r[0]
        if face == "back" and rows[0] <= y <= rows[1]:
            return r[1]
        return None
    s.paint(*HAT, fn)


def vest(s, base, shirt, pouch=True, strap=None):
    vr, sr = ramp_of(base), ramp_of(shirt)

    def fn(face, x, y, w, h):
        if y == 9:
            return LEATHER[0] if not (face == "front" and x in (3, 4)) else (150, 140, 120)   # cinturón con hebilla
        if y >= 10:
            return ramp_of(DENIM)[1]
        if face == "front" and x in (3, 4):
            return sr[1] if y > 1 else sr[2]                                   # camisa por la abertura
        if strap and face in ("front", "back") and (x + (0 if face == "front" else 1)) % 8 == y % 8:
            return strap                                                       # bandolera en diagonal
        if pouch and face == "front" and y in (5, 6) and x in (1, 6):
            return LEATHER[0]
        return banded(vr, face, y, 9)
    s.paint(*BODY, fn)


def coat_layer(s, color):
    """Capa exterior del torso: solapas del abrigo (relieve leve)."""
    cr = ramp_of(color)

    def fn(face, x, y, w, h):
        if face == "front" and x in (2, 5) and y < 9:
            return cr[0]
        return None
    s.paint(*JACKET, fn)


def wraps(s, color):
    """Vendas en antebrazos (capa exterior de los brazos)."""
    def fn(face, x, y, w, h):
        if face not in ("top", "bottom") and y in (7, 9, 10):
            return color if y != 10 else tuple(int(c * 0.8) for c in color)
        return None
    s.paint(*R_SLEEVE, fn)
    s.paint(*L_SLEEVE, fn)


def raider(variant):
    s = Skin()
    skin = DARK_SKIN if variant else None
    head(s, hair_rows=1 if variant else 2, skin=skin or [(150, 98, 70), (178, 122, 90), (200, 144, 108), (220, 166, 128)])
    bandana(s, (84, 92, 60) if variant else RED[1])
    vest(s, TAN if variant else LEATHER[1], (70, 66, 60), strap=LEATHER[0])
    arms(s, (70, 66, 60), hand=skin or [(150, 98, 70), (178, 122, 90), (200, 144, 108), (220, 166, 128)], sleeve_rows=3)
    wraps(s, (196, 186, 160))
    legs(s, DENIM if not variant else (74, 66, 56), knee_patch=RED[1])
    return s.img


def gunner(variant):
    s = Skin()
    head(s, hair_rows=2, beard=not variant, skin=PALE_SKIN if variant else [(150, 98, 70), (178, 122, 90), (200, 144, 108), (220, 166, 128)])
    bandana(s, (96, 96, 92) if variant else RED[1], rows=(5, 7))
    jacket = LEATHER[1] if variant else OLIVE
    vest(s, jacket, (110, 104, 92), pouch=True, strap=RED[0] if not variant else None)
    coat_layer(s, jacket)
    arms(s, jacket, sleeve_rows=11, glove=[(40, 36, 32), (58, 52, 46)])
    legs(s, (60, 62, 56))
    return s.img


def sniper(_variant):
    s = Skin()
    head(s, hair_rows=2, skin=DARK_SKIN)
    bandana(s, (110, 100, 76))
    vest(s, (102, 96, 70), (80, 84, 62), pouch=True)
    arms(s, (96, 92, 66), hand=DARK_SKIN, sleeve_rows=11, glove=[(52, 46, 38), (70, 62, 50)])
    legs(s, (90, 86, 64), knee_patch=(70, 66, 50))
    return s.img


def chief(_variant):
    s = Skin()
    head(s, hair_rows=1, beard=True, skin=[(140, 92, 66), (166, 114, 84), (188, 134, 100), (206, 152, 116)])
    coat = (44, 40, 38)
    vest(s, coat, RED[1], pouch=False, strap=RED[2])
    coat_layer(s, coat)
    arms(s, coat, sleeve_rows=11, glove=[(34, 30, 28), (52, 46, 42)], cuff=RED[1])
    legs(s, (48, 46, 44), boot_rows=4)
    return s.img


SKINS = {"raider": (raider, 0), "raider_b": (raider, 1), "gunner": (gunner, 0), "gunner_b": (gunner, 1),
         "sniper": (sniper, 0), "chief": (chief, 0)}


# --------------------------------------------------------------------------- materiales del relieve

def atlas(skin):
    rnd = random.Random(7)
    im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    im.paste(skin, (0, 0))
    px = im.load()
    for y in range(0, 64):                                                     # acero gris soldado (máscara)
        for x in range(64, 128):
            n = rnd.random()
            c = (104, 106, 104) if n < 0.6 else (124, 126, 122) if n < 0.85 else (84, 86, 86)
            if y % 7 == 3:
                c = (146, 132, 104)                                            # cordón de soldadura
            elif n > 0.96:
                c = (120, 80, 52)                                              # óxido
            px[x, y] = (*c, 255)
    for y in range(64, 128):
        for x in range(128):
            n = rnd.random()
            if y < 96 and x < 64:                                              # chapa oxidada atornillada
                c = (118, 76, 48) if n < 0.55 else (142, 92, 56) if n < 0.85 else (92, 60, 40)
                if (x % 8 == 1 and y % 8 == 1):
                    c = (170, 160, 140)                                        # remaches
                elif y % 8 == 0 or x % 16 == 0:
                    c = (78, 52, 36)
                elif n > 0.97:
                    c = (120, 116, 104)                                        # metal desnudo
            elif y < 96 and x < 96:                                            # cuero
                c = LEATHER[1] if n < 0.6 else LEATHER[2] if n < 0.8 else LEATHER[0]
                if y % 6 == 0 and x % 2 == 0:
                    c = LEATHER[0]                                             # costura
            elif y < 96:                                                       # tela roja desteñida
                c = RED[1] if n < 0.6 else RED[2] if n < 0.8 else RED[0]
                if (x + y) % 5 == 0:
                    c = RED[0]
            elif x < 64:                                                       # lona oliva
                c = ramp_of(OLIVE)[1] if n < 0.6 else ramp_of(OLIVE)[2] if n < 0.8 else ramp_of(OLIVE)[0]
                if (x * 3 + y) % 7 == 0:
                    c = (110, 104, 72)                                         # tiras de camuflaje
            else:                                                              # tejido oscuro / piel de abrigo
                c = (46, 42, 40) if n < 0.6 else (60, 54, 50) if n < 0.85 else (32, 30, 28)
            px[x, y] = (*c, 255)
    return im


# --------------------------------------------------------------------------- relieve (rig)

def rig():
    r = Rig()
    for name, at in [("head", (0, 0, 0)), ("body", (0, 0, 0)), ("right_arm", (-5, 2, 0)), ("left_arm", (5, 2, 0)),
                     ("right_leg", (-1.9, 12, 0)), ("left_leg", (1.9, 12, 0))]:
        r.part(name, "root", at)
        if name == "head":
            r.cube(name, "b_skin_head", (-4, -8, -4), (8, 8, 8))
        elif name == "body":
            r.cube(name, "b_skin_body", (-4, 0, -2), (8, 12, 4))
        elif "arm" in name:
            r.cube(name, "b_skin_arm", (-1 if name == "left_arm" else -3, -2, -2), (4, 12, 4))
        else:
            r.cube(name, "b_skin_leg", (-2, 0, -2), (4, 12, 4))
    # comunes
    panel(r, "scrap_pad", "right_arm", (-1.2, -2.6, 0), (5, 2, 5.4), (0, 0, 0.15), "b_metal")
    panel(r, "knife_sheath", "body", (-3.4, 10.5, -1.8), (1.4, 4, 1.4), (0.25, 0, 0), "b_leather")
    panel(r, "bandana_knot", "head", (0, -2.2, 4.4), (2, 2, 1), material="b_red")
    # asaltante B: cresta
    panel(r, "mohawk", "head", (0, -8.6, 0.5), (1, 1.6, 7), material="b_dark")
    # tirador: capucha y chaleco de bolsillos
    panel(r, "hood_top", "head", (0, -8.5, 0.5), (9, 1, 8.4), material="b_canvas")
    panel(r, "hood_back", "head", (0, -4, 4.5), (9, 8, 1), material="b_canvas")
    panel(r, "hood_left", "head", (4.5, -5, 0.8), (1, 6, 7.6), material="b_canvas")
    panel(r, "hood_right", "head", (-4.5, -5, 0.8), (1, 6, 7.6), material="b_canvas")
    rig_ = panel(r, "chest_rig", "body", (0, 5.5, -2.6), (7, 4, 1.2), material="b_canvas")
    for x in (-2.4, 0, 2.4):
        r.cube(rig_, "b_leather", (x - 0.9, -1.2, -1.8), (1.8, 2.4, 1.2))
    # tirador B: gorra
    panel(r, "cap", "head", (0, -8.3, 0), (8.4, 1.2, 8.4), material="b_canvas")
    panel(r, "cap_brim", "head", (0, -7.8, -5.2), (8, 0.6, 3), material="b_canvas")
    # francotirador: sombrero de ala y poncho con jirones
    hat = panel(r, "boonie", "head", (0, -8.3, 0), (8.6, 2, 8.6), material="b_canvas")
    r.cube(hat, "b_canvas", (-5.5, 0.6, -5.5), (11, 0.6, 11))
    poncho = panel(r, "poncho", "body", (0, 2.5, 0), (9, 5, 5), material="b_canvas")
    for i, x in enumerate((-3.5, -1.2, 1.2, 3.5)):
        r.cube(poncho, "b_canvas", (x - 0.6, 2.5, -2.8 + (i % 2) * 0.2), (1.2, 3 + i % 2, 0.6))
        r.cube(poncho, "b_canvas", (x - 0.6, 2.5, 2.2), (1.2, 4 - i % 2, 0.6))
    # cabecilla: máscara soldada, cuello de piel, hombreras a los dos lados, faja roja, faldones del abrigo
    mask = panel(r, "chief_mask", "head", (0, -3.6, -4.6), (7, 5, 1), material="b_steel")
    r.cube(mask, "b_dark", (-2.6, -1.4, -0.7), (5.2, 0.8, 0.4))                # ranura de los ojos
    panel(r, "chief_collar", "body", (0, 0.4, 0), (10, 2, 6), material="b_dark")
    panel(r, "chief_pad_l", "left_arm", (1.2, -2.6, 0), (5, 2.4, 5.6), (0, 0, -0.18), "b_metal")
    panel(r, "chief_pad_r", "right_arm", (-1.2, -2.6, 0), (5, 2.4, 5.6), (0, 0, 0.18), "b_metal")
    panel(r, "chief_sash", "body", (0, 6, -2.3), (1.4, 13, 0.6), (0, 0, 0.62), "b_red")
    panel(r, "coat_r", "right_leg", (0, 3.5, 0), (4.6, 7, 4.6), material="b_dark")
    panel(r, "coat_l", "left_leg", (0, 3.5, 0), (4.6, 7, 4.6), material="b_dark")
    return r


VISIBLE = {
    "raider": {"scrap_pad", "knife_sheath", "bandana_knot"},
    "raider_b": {"scrap_pad", "knife_sheath", "mohawk"},
    "gunner": {"hood_top", "hood_back", "hood_left", "hood_right", "chest_rig"},
    "gunner_b": {"cap", "cap_brim", "chest_rig", "knife_sheath"},
    "sniper": {"boonie", "poncho"},
    "chief": {"chief_mask", "chief_collar", "chief_pad_l", "chief_pad_r", "chief_sash", "coat_r", "coat_l"},
}
OPTIONAL = sorted({p for v in VISIBLE.values() for p in v})


def validate(r):
    known = {"root"}
    for p in r.parts:
        if p["parent"] not in known or p["name"] in known:
            raise ValueError("Jerarquía inválida: " + p["name"])
        known.add(p["name"])
        for material, xyz, size in p["cubes"]:
            (u, v), region = REGIONS[material]
            w, h, d = size
            need_w, need_h = 2 * (w + d), d + h
            if region and (need_w > region[0] or need_h > region[1]):
                raise ValueError(f"{p['name']}: {size} no cabe en {material} {region}")


def selected(r, visible):
    r = copy.deepcopy(r)
    r.parts = [p for p in r.parts if p["name"] not in OPTIONAL or p["name"] in visible]
    return r


def write_java(r):
    body = copy.deepcopy(r)
    body.parts = [p for p in body.parts if p["name"] not in BASE]
    bindings = "\n".join(f'        var {p} = root.getChild("{p}");' for p in sorted(BASE))
    JAVA.write_text(f'''package com.bryanamaya.tecnocinetico.entity.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Generado por tools/bandit_gen.py: relieve de los saqueadores sobre el modelo de jugador (piezas por variante). */
public final class BanditLayers {{

    private BanditLayers() {{}}

    public static LayerDefinition bandit() {{
        var mesh = net.minecraft.client.model.PlayerModel.createMesh(CubeDeformation.NONE, false);
        var root = mesh.getRoot();
{bindings}
{java_parts(body)}
        return LayerDefinition.create(mesh, 128, 128);
    }}
}}
''', encoding="utf-8")


def flattened(name):
    """Textura solo para la vista previa: la capa exterior pegada sobre la base (el render no dibuja esa capa)."""
    from survivor_skin_gen import R_PANTS, L_PANTS, R_LEG, L_LEG
    im = Image.open(TEX / f"{name}.png").convert("RGBA")
    s = Skin()
    for base, over in ((HEAD, HAT), (BODY, JACKET), (R_ARM, R_SLEEVE), (L_ARM, L_SLEEVE), (R_LEG, R_PANTS), (L_LEG, L_PANTS)):
        fb, fo = s.faces(*base), s.faces(*over)
        for face in fb:
            x0, y0, w, h = fo[face]
            crop = im.crop((x0, y0, x0 + w, y0 + h))
            im.alpha_composite(crop, (fb[face][0], fb[face][1]))
    # el renderizador de vistas previas (render_zbuffer) dibuja las caras de los modelos de entidad invertidas en
    # vertical y con arriba/abajo cambiados: se compensa aquí (solo en la vista previa, no en la textura del juego)
    src = im.copy()
    for base in (HEAD, BODY, R_ARM, L_ARM, R_LEG, L_LEG):
        f = s.faces(*base)
        for face, (x0, y0, w, h) in f.items():
            src_face = {"top": "bottom", "bottom": "top"}.get(face, face)
            sx, sy, sw, sh = f[src_face]
            crop = src.crop((sx, sy, sx + sw, sy + sh)).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
            im.paste(crop, (x0, y0))
    out = OUT / "tex" / f"{name}.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    im.save(out)
    return out


def sheet(names):
    import render_zbuffer
    from render_zbuffer import render
    import json
    original = render_zbuffer.tex_path
    flat = {f"tecnocinetico:entity/bandit/{n}": flattened(n) for n in names}
    render_zbuffer.tex_path = lambda ref, textures: flat.get(textures.get(ref[1:], ref) if ref.startswith("#") else ref) or original(ref, textures)
    try:
        font = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 19)
    except OSError:
        font = ImageFont.load_default()
    labels = {"raider": "Asaltante", "raider_b": "Asaltante B", "gunner": "Tirador", "gunner_b": "Tirador B",
              "sniper": "Francotirador", "chief": "Cabecilla"}
    tiles = []
    for name in names:
        model = json.loads((ROOT / f"build/guardian_previews/bandit/{name}.json").read_text(encoding="utf-8"))
        for yaw in (205, 25):
            pic = render(model, yaw, 18, 9)
            bounds = ImageChops.difference(pic, Image.new("RGB", pic.size, (63, 63, 63))).getbbox()
            if bounds:
                pic = ImageOps.expand(pic.crop(bounds), border=8, fill=(63, 63, 63))
            f = min(200 / pic.width, 300 / pic.height)
            pic = pic.resize((int(pic.width * f), int(pic.height * f)), Image.Resampling.LANCZOS)
            tile = Image.new("RGB", (220, 350), (34, 39, 45))
            tile.paste(pic, ((220 - pic.width) // 2, 40 + (300 - pic.height) // 2))
            ImageDraw.Draw(tile).text((10, 8), labels[name] + (" (espalda)" if yaw == 25 else ""), font=font, fill="#dbe4e5")
            tiles.append(tile)
    out = Image.new("RGB", (220 * 6, 350 * 2), (34, 39, 45))
    for i, t in enumerate(tiles):
        out.paste(t, ((i % 6) * 220, (i // 6) * 350))
    OUT.mkdir(parents=True, exist_ok=True)
    out.save(OUT / "bandidos.png")
    render_zbuffer.tex_path = original
    return OUT / "bandidos.png"


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    r = rig()
    validate(r)
    write_java(r)
    for name, (fn, variant) in SKINS.items():
        atlas(fn(variant)).save(TEX / f"{name}.png")
        preview(selected(r, VISIBLE[name]), f"bandit/{name}")
    print(sheet(list(SKINS)))


if __name__ == "__main__":
    main()
