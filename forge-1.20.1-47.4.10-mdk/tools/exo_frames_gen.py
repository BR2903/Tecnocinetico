"""Exoesqueleto puesto, visible en el jugador: un modelo por clase y tier (4 x 3 = 12).

python tools/exo_frames_gen.py [hoja.png]      (desde forge-1.20.1-47.4.10-mdk)

Reutiliza las piezas de armor3d_gen.py (mismo formato y mismas coordenadas: y hacia abajo, frente -z). Escribe
armor_models/exo_frame_<clase>_mk<n>.json y textures/entity/exo_frame/<clase>_mk<n>.png (+ _glow, solo las luces);
no van en models/armor/3d porque esa carpeta entra entera en el atlas de bloques. Los dibuja client/GearLayer. "Ranuras" del JSON (no son las de una armadura):
  chest = cuerpo, brazos y piernas (cada parte se oculta con su pieza de armadura); head = mochila de la espalda
  (visible también con armadura; se oculta con un gadget de espalda o élitros); feet = pies (botas o gadget de pies);
  legs = copia de las piezas del antebrazo y el codo, para los brazos en primera persona (sin hombreras: taparían la vista).
Colores: acero oscuro y latón; batería ámbar (electricidad); color de clase: Tirador oliva, Combatiente naranja,
Ingeniero amarillo, Explorador caqui. Mk II añade placas de inercita; Mk III, refuerzos de nulita. Sin cian.
Con [hoja.png] dibuja las 12 variantes de frente y de espaldas.
"""
import json
import sys

from PIL import Image, ImageDraw

import armor3d_gen as a3

CLASSES = ("shooter", "melee", "engineer", "explorer")
ES = dict(shooter="Tirador", melee="Combatiente", engineer="Ingeniero", explorer="Explorador")
COL = dict(shooter=(98, 112, 62), melee=(212, 108, 34), engineer=(222, 176, 44), explorer=(168, 140, 90))
PAL = dict(steel=(96, 101, 111), dark=(52, 55, 62), brass=(184, 134, 56), rod=(186, 192, 200), batt=(206, 158, 40), glow=(255, 190, 70),
           lens=(150, 40, 30), pouch=(96, 74, 50), rubber=(34, 34, 37), iner=(58, 66, 84), nul=(116, 88, 170), cloth=(120, 98, 66))
KIND = dict(glow="glow", pouch="pouch", rubber="strap", lens="visor", cloth="fabric", vent="vent")
R = -0.2                                                                          # barras algo más finas que 1 px


def frame(cls, mk):
    pal = dict(PAL, c=COL[cls], vent=(74, 78, 86))
    s = a3.Set(f"exo_frame_{cls}_mk{mk}", pal, KIND)
    B = lambda f, z, m, i=0.0, **k: s.add("chest", "body", f, z, m, i, **k)
    A = lambda f, z, m, i=0.0, **k: s.add("chest", "right_arm", f, z, m, i, **k)      # y su reflejo
    L = lambda f, z, m, i=0.0, **k: s.add("chest", "right_leg", f, z, m, i, **k)
    K = lambda f, z, m, i=0.0, **k: s.add("head", "body", f, z, m, i, **k)            # mochila
    F = lambda f, z, m, i=0.0, **k: s.add("feet", "right_leg", f, z, m, i, **k)

    def one(bone, f, z, m, i=0.0, **k):                                               # solo en un lado
        s.slots["chest"].append(a3.Cube(bone, f, z, m, i, k))

    heavy, light = cls == "melee", cls == "explorer"
    # ---------------------------------------------------------------- esqueleto común
    for y in (0.5, 3.0, 5.5, 8.0):                                                    # vértebras
        B((-1, y, 2.1), (2, 2, 1), "steel")
    B((-0.5, 0.5, 2.6), (1, 10, 1), "rod", R)
    B((-4.6, 9.6, -2.6), (9, 2, 5), "dark", 0.1)                                      # cinturón
    B((-1.5, 9.4, -3.2), (3, 2, 1), "c")
    for x in (-3.6, 2.6):                                                             # arneses
        B((x, -0.6, -2.7), (1, 10, 1), "rubber", R)
        B((x, -0.7, -2.5), (1, 1, 5), "rubber", R)
    B((-3.5, 2.6, -2.9), (7, 1, 1), "steel", R)
    # brazos: barra exterior, codo y muñeca
    A((-4.2, -1.0, -0.5), (1, 10, 1), "steel")
    A((-4.6, 3.0, -1.0), (1, 2, 2), "brass", 0.1)
    A((-3.4, 7.2, -2.4), (5, 1, 5), "dark", 0.0)                                      # brazalete
    # piernas: barra, rodilla y tobillo
    L((-3.2, -0.6, -0.5), (1, 11, 1), "steel")
    L((-3.6, 4.4, -1.0), (1, 2, 2), "brass", 0.1)
    L((-2.4, 2.0, -2.4), (5, 1, 5), "dark", -0.05)                                    # correa del muslo
    if not light:
        L((-2.0, 4.6, -3.0), (4, 2, 1), "steel")                                      # rodillera
    F((-2.6, 11.0, -3.2), (5, 1, 6), "dark", 0.1)
    F((-3.2, 9.4, -0.5), (1, 2, 1), "steel", 0.1)
    # batería: crece con el tier
    if cls != "engineer":
        w = 2 + 2 * (mk > 1)
        K((-w / 2, 2.0, 3.2), (w, 5, 2), "batt", 0.0, back="batt")
        band = "dark" if light else "c"                                               # franjas de clase: se ven con armadura
        K((-w / 2, 1.4, 3.2), (w, 1, 2), band, 0.15)
        K((-w / 2, 6.6, 3.2), (w, 1, 2), band, 0.15)
        K((-0.5, 3.0, 4.5), (1, 1 + mk, 1), "glow")
    # ---------------------------------------------------------------- por clase
    if cls == "shooter":
        A((-3.8, -2.7, -2.5), (4, 2, 5), "c")                                         # hombreras ligeras
        A((-3.9, 4.6, -3.0), (2, 4, 1), "c")                                          # antebrazo
        A((-4.9, 4.8, -1.4), (1, 4, 1), "brass", R)                                   # pistón estabilizador
        A((-4.9, 7.4, -1.4), (1, 2, 1), "rod", -0.3)
        for x in (-3.4, -1.0, 1.4):                                                   # cargadores en el pecho
            B((x, 5.4, -3.6), (2, 3, 1), "pouch")
        one("body", (4.8, -4.6, -1.6), (2, 2, 4), "dark")                             # telémetro del hombro izquierdo
        one("body", (5.3, -4.1, -2.2), (1, 1, 1), "lens")
        if mk > 1:                                                                    # brazo de apoyo del arma
            one("body", (-5.2, 8.4, -4.4), (1, 1, 5), "steel")
            one("body", (-5.4, 5.6, -5.0), (1, 3, 1), "brass")
            one("body", (-5.8, 4.8, -5.4), (2, 1, 2), "rubber")
        if mk > 2:
            one("body", (4.8, -5.4, -1.2), (2, 1, 3), "c")
            one("body", (5.6, -9.0, 1.4), (1, 5, 1), "rod", -0.3)                     # antena
    elif heavy:
        A((-4.8, -3.4, -3.0), (5, 3, 6), "steel")                                     # hombreras grandes
        A((-5.0, -1.0, -3.0), (2, 1, 6), "c", 0.1)
        A((-4.0, 4.4, -3.0), (5, 4, 1), "steel")                                      # antebrazos gruesos
        A((-4.8, 4.4, -2.4), (1, 4, 5), "steel")
        A((-4.0, 7.8, -3.2), (5, 1, 1), "c", 0.1)
        A((-3.4, 9.2, -2.9), (4, 1, 1), "dark", 0.1)                                  # nudillera
        B((-3.0, 0.8, -3.6), (6, 3, 1), "steel")                                      # peto
        B((-2.0, 4.0, -3.4), (4, 3, 1), "dark")
        B((-1.0, 1.8, -4.0), (2, 1, 1), "c")
        L((-2.4, 7.0, -3.0), (5, 3, 1), "steel")                                      # espinillera
        if mk > 1:
            A((-5.4, -4.2, -2.0), (3, 1, 4), "iner")
            L((-2.4, 0.4, -3.0), (4, 3, 1), "iner")
            B((-4.4, 4.2, -3.1), (2, 4, 1), "iner"); B((2.4, 4.2, -3.1), (2, 4, 1), "iner")
        if mk > 2:                                                                    # gorguera
            B((-4.0, -1.8, 2.2), (8, 2, 1), "steel")
            B((-4.6, -1.8, -1.6), (1, 2, 4), "steel"); B((3.6, -1.8, -1.6), (1, 2, 4), "steel")
    elif cls == "engineer":
        K((-3.0, 0.8, 3.2), (6, 7, 2), "batt")                                        # batería grande
        K((-3.4, 0.4, 3.2), (1, 8, 2), "dark", 0.15); K((2.4, 0.4, 3.2), (1, 8, 2), "dark", 0.15)
        K((-1.0, 2.0, 4.6), (2, 1 + mk, 1), "glow")
        A((-3.8, -2.7, -2.0), (4, 1, 4), "c")
        A((-4.9, -0.6, -1.5), (1, 4, 1), "brass", R)                                  # servos del brazo
        A((-4.9, 2.4, -1.5), (1, 3, 1), "rod", -0.3)
        for x in (-4.6, 2.6):                                                         # bolsas de herramientas
            B((x, 10.4, -3.4), (2, 3, 1), "pouch")
        # brazo de herramientas plegado sobre el hombro derecho
        one("body", (-6.0, 0.6, 2.4), (4, 2, 2), "dark")                              # soporte en la espalda
        one("body", (-6.3, -5.6, 2.8), (1, 7, 1), "c")
        one("body", (-6.8, -6.6, 2.3), (2, 2, 2), "brass", R)
        one("body", (-6.3, -6.1, -2.8), (1, 1, 6), "c")
        one("body", (-6.8, -6.6, -4.0), (2, 2, 2), "brass", R)
        one("body", (-6.3, -5.0, -3.6), (1, 2, 1), "steel")
        one("body", (-6.9, -3.4, -3.6), (1, 2, 1), "rod", R); one("body", (-5.7, -3.4, -3.6), (1, 2, 1), "rod", R)
        if mk > 1:
            B((-3.0, 3.8, -3.2), (6, 3, 1), "iner"); B((1.0, 4.4, -3.7), (1, 1, 1), "glow", R)
            K((-4.4, 5.0, 3.0), (1, 4, 1), "brass"); K((3.4, 5.0, 3.0), (1, 4, 1), "brass")
        if mk > 2:                                                                    # segundo brazo
            one("body", (2.0, 0.6, 2.4), (4, 2, 2), "dark")
            one("body", (5.3, -4.6, 2.8), (1, 6, 1), "c")
            one("body", (4.8, -5.6, 2.3), (2, 2, 2), "brass", R)
            one("body", (5.3, -5.1, -1.8), (1, 1, 5), "c")
            one("body", (4.8, -5.6, -3.0), (2, 2, 2), "dark")                         # foco
            one("body", (5.3, -5.1, -3.4), (1, 1, 1), "glow", 0.2)
    else:
        A((-3.8, -2.7, -2.0), (4, 1, 4), "c")
        for y in (3.4, 5.0, 6.6):                                                     # muelles de rodilla
            L((-2.4, y, -3.1), (5, 1, 1), "brass", -0.1)
        L((-2.0, 4.2, -2.8), (4, 3, 1), "dark", R)
        F((-1.0, 8.0, 2.4), (2, 3, 1), "brass", R)                                    # ballesta del talón
        F((-1.0, 10.6, 2.4), (2, 1, 2), "rod", R)
        K((-4.0, -1.2, 3.0), (8, 2, 2), "cloth")                                      # petate enrollado
        K((-3.0, -1.2, 3.0), (1, 2, 2), "rubber", 0.12); K((2.0, -1.2, 3.0), (1, 2, 2), "rubber", 0.12)
        one("body", (2.8, 9.8, -4.0), (2, 2, 1), "brass"); one("body", (3.3, 10.2, -4.4), (1, 1, 1), "glow")   # farol
        B((-3.8, 10.4, -3.2), (2, 2, 1), "pouch")
        if mk > 1:
            A((-4.0, 5.0, -3.0), (2, 3, 1), "iner")
            one("body", (4.4, -7.0, 2.8), (1, 10, 1), "rod", -0.3)                     # antena
            A((-3.4, 8.4, -3.4), (1, 2, 1), "rod", R); A((-1.4, 8.4, -3.4), (1, 2, 1), "rod", R)   # garras
        if mk > 2:
            K((-4.4, 2.0, 3.0), (2, 5, 2), "c"); K((2.4, 2.0, 3.0), (2, 5, 2), "c")   # alforjas
    # ---------------------------------------------------------------- por tier
    if mk > 1 and not heavy:
        L((-2.0, 0.2, -2.9), (4, 3, 1), "iner", R)
        L((-2.0, 7.2, -2.9), (4, 3, 1), "iner", R)
    if mk > 2:
        A((-5.0, 2.8, -0.5), (1, 2, 1), "nul", 0.15)                                  # nulita en las articulaciones
        L((-4.0, 4.4, -0.5), (1, 2, 1), "nul", 0.1)
        for y in (2.2, 7.4):
            B((-1.5, y, 2.4), (3, 1, 1), "nul", 0.05)
        B((-3.0, 2.4, -3.1), (6, 1, 1), "nul", R)
    return s


OUT = a3.ROOT / "textures/entity/exo_frame"


def write(s, cls, mk):
    """Como a3.write, con la textura en su carpeta, la capa luminosa y sin parpadeos entre ranuras ni con la armadura."""
    cubes = [c for sl in s.slots.values() for c in sl]
    for c in cubes:
        c.inflate = round(c.inflate + 0.06, 3)                                        # nunca a ras de las armaduras
    a3.fix_zfight(cubes)
    a3.write(s)
    path = a3.ROOT / f"armor_models/{s.name}.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    data["slots"]["legs"] = [c for c in data["slots"]["chest"] if c["bone"].endswith("_arm") and c["from"][1] + c["size"][1] > 2]
    path.write_text(json.dumps(data, indent=1) + "\n", encoding="utf-8")
    OUT.mkdir(parents=True, exist_ok=True)
    tex = a3.ROOT / f"textures/models/armor/3d/{s.name}.png"
    img = Image.open(tex).convert("RGBA")
    img.load()
    tex.unlink()
    img.save(OUT / f"{cls}_mk{mk}.png")
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    for c in cubes:
        if c.mat == "glow" and not c.mirror:
            for x, y, w, h in a3.regions(c).values():
                glow.paste(img.crop((x, y, x + w, y + h)), (x, y))
    glow.save(OUT / f"{cls}_mk{mk}_glow.png")
    return cubes


def preview(s, cls, mk, cubes):
    m = a3.preview_model(s, cubes)
    m["textures"]["0"] = f"tecnocinetico:entity/exo_frame/{cls}_mk{mk}"
    return m


def main():
    from render_zbuffer import render
    sheet = Image.new("RGB", (6 * 300, 4 * 400), (58, 62, 70)) if len(sys.argv) > 1 else None
    for r, cls in enumerate(CLASSES):
        for mk in (1, 2, 3):
            s = frame(cls, mk)
            cubes = write(s, cls, mk)
            if sheet:
                m = preview(s, cls, mk, cubes)
                for b, yaw in enumerate(VIEWS):
                    im = render(m, yaw, 12, SCALE, 400).convert("RGBA").crop((50, 0, 350, 400))
                    x = (mk - 1) * 600 + b * 300
                    sheet.paste(im, (x, r * 400), im)
                ImageDraw.Draw(sheet).text(((mk - 1) * 600 + 8, r * 400 + 6), f"{ES[cls]} Mk {'I' * mk}", fill="white", font_size=22)
    if sheet:
        sheet.save(sys.argv[1])
        with_armor(sys.argv[1].replace(".png", "_armadura.png"))
    print("ok: 12 marcos de exoesqueleto")


def with_armor(out):
    """Con la armadura Militar Mk II encima: solo se ve la mochila."""
    from render_zbuffer import render
    armor = a3.combat(2)
    for c in armor.slots.values():
        a3.fix_zfight(c)
    ac = [c for sl in armor.slots.values() for c in sl]
    a3.pack(ac)
    am = a3.preview_model(armor, ac)
    sheet = Image.new("RGB", (8 * 230, 400), (58, 62, 70))
    for i, cls in enumerate(CLASSES):
        s = frame(cls, 2)
        cubes = write(s, cls, 2)
        fm = preview(s, cls, 2, cubes)
        for e in fm["elements"]:
            for f in e["faces"].values():
                f["texture"] = "#1"
        back = {"elements": a3.preview_model(s, s.slots["head"])["elements"]}
        for e in back["elements"]:
            for f in e["faces"].values():
                f["texture"] = "#1"
        for row, els in enumerate((back["elements"][6:],)):
            m = {"textures": {**am["textures"], "1": fm["textures"]["0"]}, "elements": am["elements"] + els}
            for b, yaw in enumerate(VIEWS):
                im = render(m, yaw, 12, SCALE, 400).crop((85, 0, 315, 400))
                sheet.paste(im, ((i * 2 + b) * 230, row * 400))
            ImageDraw.Draw(sheet).text((i * 460 + 8, row * 400 + 4), f"{ES[cls]} Mk II", fill="white", font_size=20)
    sheet.save(out)


VIEWS, SCALE = (215, 35), 10

if __name__ == "__main__":
    main()
