"""Texturas de los Bastiones (aldeanos libres): Guardia (ballesta / machete) y el pañuelo verde de los comerciantes.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/bastion_gen.py
Salida: textures/entity/bastion/guard_crossbow.png, guard_blade.png, scarf.png y vista previa build/bastion/bastion.png.

Mapa UV del guardia (64x64, BastionGuardModel): cabeza 8x10x8 en (0,0), nariz 2x4x2 en (40,13), casco 8x5x8 (+0.5) en
(32,0), cuerpo 8x12x6 en (16,20), chaleco 8x12x6 (+0.4) en (16,40), brazo 4x12x4 en (44,20) (el izquierdo en espejo),
pierna 4x12x4 en (0,20). El pañuelo usa el mapa del aldeano vanilla (la "túnica" 8x20x6 en (0,38)).
Colores: verde = los Bastiones (no cian, que es la cinetrita; no rojo, que es el Capataz).
"""
import random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/tecnocinetico/textures/entity/bastion"
SKIN = [(176, 128, 104), (189, 139, 114), (199, 150, 124)]
SKIN_DARK = (150, 104, 84)
BROW = (66, 44, 34)
ROBE = [(96, 66, 44), (106, 74, 50), (88, 60, 40)]
ROBE_DARK = (64, 44, 30)
LEATHER = [(122, 84, 52), (134, 94, 58), (110, 76, 48)]
GREEN = [(62, 132, 58), (74, 150, 66), (54, 116, 50)]
GREEN_DARK = (38, 84, 36)
STEEL = [(132, 136, 138), (146, 150, 150), (118, 122, 124)]
STEEL_DARK = (82, 86, 90)
RUST = [(142, 78, 44), (120, 64, 38)]
RIVET = (196, 198, 196)
TROUSERS = [(70, 60, 52), (78, 66, 56)]
BOOT = [(50, 38, 30), (58, 44, 34)]


def box_faces(u, v, w, h, d):
    """Rectángulos (x0, y0, ancho, alto) de cada cara de una caja de Minecraft."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}


class Painter:
    def __init__(self, seed):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.rnd = random.Random(seed)

    def px(self, x, y, c):
        self.img.putpixel((x, y), c if len(c) == 4 else c + (255,))

    def fill(self, rect, pal, noise=True):
        x0, y0, w, h = rect
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                self.px(x, y, self.rnd.choice(pal) if noise else pal[0])

    def faces(self, u, v, w, h, d, pal):
        for r in box_faces(u, v, w, h, d).values():
            self.fill(r, pal)

    def row(self, rect, y, pal):
        x0, y0, w, _ = rect
        for x in range(x0, x0 + w):
            self.px(x, y0 + y, self.rnd.choice(pal))


def guard(kind):
    p = Painter(41 if kind == "crossbow" else 42)
    # cabeza
    p.faces(0, 0, 8, 10, 8, SKIN)
    f = box_faces(0, 0, 8, 10, 8)["front"]
    for x in range(8):
        p.px(f[0] + x, f[1] + 4, BROW)                                  # ceja única de aldeano
    for x, c in ((1, (240, 240, 240)), (2, (34, 110, 52)), (5, (34, 110, 52)), (6, (240, 240, 240))):
        p.px(f[0] + x, f[1] + 5, c)
    for x in range(2, 6):
        p.px(f[0] + x, f[1] + 8, SKIN_DARK)                             # boca seria
    p.px(f[0] + 1, f[1] + 7, (150, 96, 80))                             # cicatriz
    p.px(f[0] + 1, f[1] + 6, (150, 96, 80))
    p.faces(40, 13, 2, 4, 2, [SKIN_DARK, (166, 116, 94)])
    # casco de chatarra con la franja verde del Bastión
    p.faces(32, 0, 8, 5, 8, STEEL)
    hf = box_faces(32, 0, 8, 5, 8)
    for name in ("front", "right", "left", "back"):
        r = hf[name]
        p.row(r, r[3] - 1, [STEEL_DARK])                                # ala del casco
        for x in range(r[0], r[0] + r[2], 3):
            p.px(x, r[1] + 1, RIVET)
        if p.rnd.random() < 0.7:
            p.px(r[0] + p.rnd.randrange(r[2]), r[1] + 2, p.rnd.choice(RUST))
    fr = hf["front"]
    for y in range(fr[1], fr[1] + fr[3] - 1):
        p.px(fr[0] + 3, y, GREEN[1])
        p.px(fr[0] + 4, y, GREEN[0])
    top = hf["top"]
    for i in range(8):
        p.px(top[0] + 3, top[1] + i, GREEN[0])
        p.px(top[0] + 4, top[1] + i, GREEN[2])
    # cuerpo: túnica de aldeano con cinturón
    p.faces(16, 20, 8, 12, 6, ROBE)
    for name in ("front", "back", "right", "left"):
        r = box_faces(16, 20, 8, 12, 6)[name]
        p.row(r, 7, [ROBE_DARK])
        p.row(r, 8, [LEATHER[0]])
    bf = box_faces(16, 20, 8, 12, 6)["front"]
    p.px(bf[0] + 3, bf[1] + 8, (180, 160, 90))                          # hebilla
    p.px(bf[0] + 4, bf[1] + 8, (180, 160, 90))
    # brazos: manga, brazalete verde y manos
    p.faces(44, 20, 4, 12, 4, ROBE)
    for name in ("front", "back", "right", "left"):
        r = box_faces(44, 20, 4, 12, 4)[name]
        p.row(r, 3, GREEN)
        p.row(r, 4, [GREEN_DARK])
        for y in range(9, 12):
            p.row(r, y, SKIN)
    p.fill(box_faces(44, 20, 4, 12, 4)["bottom"], SKIN)
    # piernas
    p.faces(0, 20, 4, 12, 4, TROUSERS)
    for name in ("front", "back", "right", "left"):
        r = box_faces(0, 20, 4, 12, 4)[name]
        for y in range(8, 12):
            p.row(r, y, BOOT)
        p.row(r, 8, [(36, 28, 22)])
    p.fill(box_faces(0, 20, 4, 12, 4)["bottom"], [(36, 28, 22)])
    # chaleco (capa exterior)
    vf = box_faces(16, 40, 8, 12, 6)
    if kind == "blade":
        # placas de chatarra remachadas delante y detrás, correas a los lados
        for name in ("front", "back"):
            r = vf[name]
            p.fill((r[0], r[1], r[2], 8), STEEL)
            p.row(r, 0, [STEEL_DARK])
            p.row(r, 7, [STEEL_DARK])
            for x in (0, 7):
                p.px(r[0] + x, r[1] + 1, RIVET)
                p.px(r[0] + x, r[1] + 6, RIVET)
            p.px(r[0] + p.rnd.randrange(1, 7), r[1] + p.rnd.randrange(2, 6), p.rnd.choice(RUST))
            p.px(r[0] + p.rnd.randrange(1, 7), r[1] + p.rnd.randrange(2, 6), p.rnd.choice(RUST))
        for name in ("right", "left"):
            r = vf[name]
            for y in (1, 5):
                p.row(r, y, LEATHER)
        p.fill(vf["top"], STEEL)
        # emblema del Bastión: una torre verde en el peto
        r = vf["front"]
        for (x, y) in ((3, 2), (4, 2), (3, 3), (4, 3), (3, 4), (4, 4), (2, 2), (5, 2), (3, 5), (4, 5)):
            p.px(r[0] + x, r[1] + y, GREEN[1] if (x + y) % 2 else GREEN[0])
    else:
        # chaleco de cuero, banda verde en diagonal y la correa del carcaj
        for name in ("front", "back", "right", "left"):
            r = vf[name]
            p.fill((r[0], r[1], r[2], 9), LEATHER)
        p.fill(vf["top"], LEATHER)
        r = vf["front"]
        for i in range(8):
            p.px(r[0] + i, r[1] + i, GREEN[1])
            p.px(r[0] + i, r[1] + i + 1, GREEN[2])
        r = vf["back"]
        for i in range(8):
            p.px(r[0] + 7 - i, r[1] + i, ROBE_DARK)                     # correa del carcaj
        for y in range(1, 7):                                           # carcaj con flechas
            p.px(r[0] + 2, r[1] + y, (92, 60, 36))
            p.px(r[0] + 3, r[1] + y, (104, 68, 40))
        p.px(r[0] + 2, r[1], (230, 230, 230))
        p.px(r[0] + 3, r[1], (200, 200, 200))
    return p.img


def scarf():
    """Pañuelo verde sobre la túnica del aldeano vanilla (8x20x6 en (0,38))."""
    p = Painter(7)
    f = box_faces(0, 38, 8, 20, 6)
    p.fill(f["top"], GREEN)
    for name in ("front", "back", "right", "left"):
        r = f[name]
        p.row(r, 0, GREEN)
        p.row(r, 1, GREEN)
        p.row(r, 2, [GREEN_DARK])
    r = f["front"]
    for y in range(3, 7):                                               # la punta del nudo
        p.px(r[0] + 5, r[1] + y, GREEN[0] if y < 6 else GREEN_DARK)
        if y < 5:
            p.px(r[0] + 6, r[1] + y, GREEN[2])
    return p.img


def preview(imgs):
    sheet = Image.new("RGBA", (64 * len(imgs) * 4, 64 * 4), (40, 40, 46, 255))
    for i, im in enumerate(imgs):
        sheet.alpha_composite(im.resize((256, 256), Image.NEAREST), (i * 256, 0))
    path = ROOT / "build/bastion/bastion.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(path)
    return path


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    imgs = []
    for kind in ("crossbow", "blade"):
        im = guard(kind)
        im.save(OUT / f"guard_{kind}.png")
        imgs.append(im)
    s = scarf()
    s.save(OUT / "scarf.png")
    imgs.append(s)
    print("ok:", preview(imgs))


if __name__ == "__main__":
    main()
