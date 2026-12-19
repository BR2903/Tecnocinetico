"""Paleta del Capataz (lore de 2026-12-18): lo que fabrica la IA ya no brilla en cian (el cian es solo de la cinetrita).

- Luces e indicadores: rojo LED industrial (CAPATAZ_RED).
- Piel de los humanoides de Lote: gris ceniza neutro (antes gris azulado).
- Humanoides de Lote: crotal amarillo de ganado en las dos orejas y un código de lote en el pecho.

Es idempotente (volver a aplicarlo no cambia nada). corrupted_skin_gen.py lo aplica a las pieles fuente
(textures/entity/corrupted/); remodel_mobs.py y overworld_guardians_gen.py ya generan sus atlas en rojo.

python tools/capataz_palette.py      (recolorea las pieles fuente de los humanoides de Lote)
"""
import colorsys
from pathlib import Path
from PIL import Image

CAPATAZ_RED = (235, 44, 36)
TAG = (232, 196, 40)
TAG_SHADE = (150, 120, 24)
INK = (30, 30, 32)
ROOT = Path(__file__).resolve().parent.parent
CORRUPTED = ROOT / "src/main/resources/assets/tecnocinetico/textures/entity/corrupted"


def recolor(im, humanoid=False):
    """Cian/verde-azulado saturado -> rojo LED (conserva la luz); piel gris azulada -> ceniza (solo humanoides)."""
    ah, _, asat = colorsys.rgb_to_hls(*(c / 255 for c in CAPATAZ_RED))
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if not a:
                continue
            hh, ll, ss = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            if 0.36 < hh < 0.58 and ss > 0.35 and ll > 0.25:
                nr, ng, nb = colorsys.hls_to_rgb(ah, min(0.85, ll * 0.95), max(asat * 0.9, ss))
            elif humanoid and ss < 0.35 and 0.38 < hh < 0.62:
                nr, ng, nb = colorsys.hls_to_rgb(0.08, min(1.0, ll * 1.05), ss * 0.25)
            else:
                continue
            px[x, y] = (round(nr * 255), round(ng * 255), round(nb * 255), a)
    return im


def tag(im):
    """Crotal en las caras laterales de la cabeza (piel de jugador 64x64) y código de lote en el pecho."""
    px = im.load()
    for x0, y0 in ((1, 11), (21, 11)):
        for dx in range(2):
            for dy in range(3):
                px[x0 + dx, y0 + dy] = (*(TAG if dy < 2 else TAG_SHADE), 255)
    for i, x in enumerate(range(21, 27)):
        if i % 3 != 2:
            px[x, 21] = (*INK, 255)
            if i % 2:
                px[x, 22] = (*INK, 255)
    return im


def skins():
    for p in sorted(CORRUPTED.glob("*.png")):
        im = recolor(Image.open(p).convert("RGBA"), humanoid=not p.stem.endswith("_glow"))
        if not p.stem.endswith("_glow"):
            tag(im)
        im.save(p)


if __name__ == "__main__":
    skins()
    print("Paleta del Capataz aplicada a", CORRUPTED)
