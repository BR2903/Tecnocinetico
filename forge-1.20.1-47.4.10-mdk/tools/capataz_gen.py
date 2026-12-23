"""Texturas de las máquinas propias del Capataz: el Espectador (textures/entity/capataz/spectator.png + _glow).

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/capataz_gen.py
Vista previa 3D: build/capataz/spectator3d.png (con tools/render_model.py).

Mapa UV del Espectador (32x32, SpectatorModel): núcleo 6x5x6 en (0,0), tapas 4x1x4 en (0,11), aro de la lente 4x4x1
en (16,11), lente 2x2x1 en (26,11), brazo 3x1x1 en (0,16), rotor 4x0x4 en (8,16), antena 1x3x1 en (24,16).
Estilo del Capataz: grafito, acero, LED rojo industrial (nada cian).
"""
import json
import random
import shutil
import subprocess
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/tecnocinetico/textures/entity/capataz"
GRAPHITE = [(44, 46, 51), (50, 52, 58), (40, 42, 47)]
SEAM = (24, 25, 28)
STEEL = [(112, 116, 122), (126, 130, 136), (98, 102, 108)]
RIVET = (160, 164, 170)
RED = (255, 52, 36)
RED_HOT = (255, 170, 140)
RED_DARK = (120, 18, 14)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}


def main():
    rnd = random.Random(5)
    base = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    glow = Image.new("RGBA", (32, 32), (0, 0, 0, 0))

    def fill(r, pal):
        x0, y0, w, h = r
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                base.putpixel((x, y), rnd.choice(pal) + (255,))

    def px(img, x, y, c):
        img.putpixel((x, y), c + (255,))

    # núcleo: placas de grafito con juntas, remaches y una franja de pilotos rojos a cada lado
    core = faces(0, 0, 6, 5, 6)
    for name, r in core.items():
        fill(r, GRAPHITE)
        x0, y0, w, h = r
        if name in ("right", "left", "back", "front"):
            for x in range(x0, x0 + w):
                px(base, x, y0 + 2, SEAM)                                  # junta del ecuador
            px(base, x0, y0, RIVET)
            px(base, x0 + w - 1, y0, RIVET)
            px(base, x0, y0 + h - 1, RIVET)
            px(base, x0 + w - 1, y0 + h - 1, RIVET)
        if name in ("right", "left", "back"):
            for x in (x0 + 2, x0 + 3):
                px(base, x, y0 + 3, RED_DARK)
                px(glow, x, y0 + 3, RED)                                   # pilotos
        if name == "back":
            for x in range(x0 + 1, x0 + w - 1, 2):
                px(base, x, y0 + 1, SEAM)                                  # rejilla de ventilación
        if name in ("top", "bottom"):
            for i in range(w):
                px(base, x0 + i, y0 + i % h, SEAM) if i < h else None
    caps = faces(0, 11, 4, 1, 4)
    for r in caps.values():
        fill(r, STEEL)
    # aro de la lente y lente
    for name, r in faces(16, 11, 4, 4, 1).items():
        fill(r, [SEAM, (32, 33, 37)])
    for name, r in faces(26, 11, 2, 2, 1).items():
        x0, y0, w, h = r
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                px(base, x, y, RED_DARK)
                px(glow, x, y, RED)
        if name == "front":
            px(base, x0, y0, RED_HOT)
            px(glow, x0, y0, RED_HOT)                                      # brillo de la lente
    # brazos, rotores (aspas en cruz: el resto transparente) y antena con piloto
    for r in faces(0, 16, 3, 1, 1).values():
        fill(r, STEEL)
    for key in ("top", "bottom"):
        x0, y0, w, h = faces(8, 16, 4, 0, 4)[key]
        for i in range(4):
            px(base, x0 + i, y0 + i, (88, 92, 98))
            px(base, x0 + 3 - i, y0 + i, (88, 92, 98))
    for name, r in faces(24, 16, 1, 3, 1).items():
        fill(r, STEEL)
    tx, ty, _, _ = faces(24, 16, 1, 3, 1)["top"]
    px(base, tx, ty, RED_DARK)
    px(glow, tx, ty, RED)
    for name in ("front", "back", "left", "right"):
        x0, y0, _, _ = faces(24, 16, 1, 3, 1)[name]
        px(base, x0, y0, RED_DARK)
        px(glow, x0, y0, RED)

    OUT.mkdir(parents=True, exist_ok=True)
    base.save(OUT / "spectator.png")
    glow.save(OUT / "spectator_glow.png")
    preview(base)


def preview(base):
    """Modelo JSON equivalente (escala x1, centrado) para tools/render_model.py."""
    tmp = ROOT / "build/capataz/preview"
    (tmp / "models/item").mkdir(parents=True, exist_ok=True)
    (tmp / "textures/entity").mkdir(parents=True, exist_ok=True)
    base.save(tmp / "textures/entity/spectator.png")
    boxes = [(0, 0, 6, 5, 6, -3, -2.5, -3), (0, 11, 4, 1, 4, -2, -3.5, -2), (0, 11, 4, 1, 4, -2, 2.5, -2),
             (16, 11, 4, 4, 1, -2, -2, -4), (26, 11, 2, 2, 1, -1, -1, -4.6), (24, 16, 1, 3, 1, -0.5, -6.5, 1),
             (0, 16, 3, 1, 1, 3, -1.5, -0.5), (0, 16, 3, 1, 1, -6, -1.5, -0.5),
             (8, 16, 4, 0.01, 4, 4, -1.6, -2), (8, 16, 4, 0.01, 4, -8, -1.6, -2)]
    K = 1.0

    def uv(r):
        x, y, w, h = r
        return [x / 2, y / 2, (x + w) / 2, (y + h) / 2]
    els = []
    for (u, v, w, h, d, x, y, z) in boxes:
        f = faces(u, v, w, int(round(h)), d)
        els.append({"from": [8 - (x + w) * K, 8 - (y + h) * K, 8 + z * K], "to": [8 - x * K, 8 - y * K, 8 + (z + d) * K],
                    "faces": {"north": {"uv": uv(f["front"]), "texture": "#0"}, "south": {"uv": uv(f["back"]), "texture": "#0"},
                              "east": {"uv": uv(f["right"]), "texture": "#0"}, "west": {"uv": uv(f["left"]), "texture": "#0"},
                              "up": {"uv": uv(f["top"]), "texture": "#0"}, "down": {"uv": uv(f["bottom"]), "texture": "#0"}}})
    (tmp / "models/item/spectator.json").write_text(json.dumps({"textures": {"0": "x:entity/spectator"}, "elements": els}))
    out = ROOT / "build/capataz/spectator3d.png"
    subprocess.run([sys.executable, str(ROOT / "tools/render_model.py"), str(tmp), str(out), "spectator"], check=True)


if __name__ == "__main__":
    main()
