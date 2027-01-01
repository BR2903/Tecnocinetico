"""Vista previa del hongo del Misil Nuclear: mismas fórmulas que client/NuclearStrikeRenderer.cloud().

Uso: python tools/preview_nuke.py    (build/nuke_preview.png; cámara a 75 bloques)
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
TEX = Image.open(ROOT / "src/main/resources/assets/tecnocinetico/textures/entity/nuclear_puff.png").convert("RGBA")
W, H, F, CAM, EYE, LIFE = 480, 400, 400, 75, 6, 320
TAU = math.tau


def hsh(i):
    v = math.sin(i * 12.9898 + 4.1) * 43758.547
    return v - math.floor(v)


def clamp(v):
    return max(0., min(1., v))


def lerp(k, a, b):
    return a + (b - a) * k


def color(t, i, cool):
    heat, dark = clamp(1.15 - t / (130 - 80 * cool) + .25 * hsh(i + 400)), .82 + .3 * hsh(i + 500)
    if heat > .6:
        k = (heat - .6) / .4
        return 1, lerp(k, .56, .95), lerp(k, .18, .78)
    k = heat / .6
    c = lerp(k, .54 * dark, 1), lerp(k, .50 * dark, .56), lerp(k, .46 * dark, .18)
    return c if heat > .15 else tuple(v * .85 for v in c)


def puffs(t):
    h, g, fade = 36 * (1 - math.exp(-t / 42)), 1 - math.exp(-t / 36), clamp((LIFE - t) / 120)
    out = []
    for i in range(34):
        a, r = TAU * i / 34 + hsh(i) * .2, 3 + 21 * (1 - math.exp(-t / 14)) * (.85 + .15 * hsh(i + 50))
        out.append((math.cos(a) * r, 1.6 + 1.5 * hsh(i + 9) + g, math.sin(a) * r, 3.2 + 2 * g, i, fade * clamp((170 - t) / 90), .75))
    for i in range(30):
        k = (i + .5) / 30
        a, r = hsh(i + 100) * TAU + t * .01, (2 + 3 * (1 - k) ** 2) * hsh(i + 130)
        out.append((math.cos(a) * r, k * h, math.sin(a) * r, 3.4 + 2 * (1 - k), i + 100, fade, .3 + .4 * k))
    big, tube = 3.5 + 8.5 * g, 2 + 3.2 * g
    for i in range(64):
        a, b, q = i * 2.39996, hsh(i + 200) * TAU - t * .045, i % 4 == 0
        r = big * (.35 if q else 1) + tube * math.cos(b)
        out.append((math.cos(a) * r, h + tube * .75 * math.sin(b) + (2 * g if q else 0), math.sin(a) * r, 3 + 2.6 * g + hsh(i + 260), i + 200, fade, .1 if math.sin(b) < -.2 else .55))
    return out


def frame(t):
    im = Image.new("RGBA", (W, H), (126, 160, 205, 255))
    d = ImageDraw.Draw(im)
    ground = H - 70
    d.rectangle((0, ground, W, H), fill=(86, 122, 62, 255))
    for x, y, z, size, i, alpha, cool in sorted(puffs(t), key=lambda p: p[2]):          # cámara en +Z
        if alpha <= .01:
            continue
        k = F / (CAM - z)
        px = max(2, int(size * 1.5 * k))
        tile = TEX.resize((px, px), Image.NEAREST).rotate(math.degrees(hsh(i + 600) * TAU))
        a = np.asarray(tile).astype(float) * np.array([*color(t, i, cool), alpha])
        im.alpha_composite(Image.fromarray(a.clip(0, 255).astype("uint8")), (max(0, int(W / 2 + x * k - px / 2)), max(0, int(ground - (y - EYE) * k - px / 2))))
    d.text((8, 8), f"{t / 20:.1f} s", fill="white")
    return im


times = (6, 20, 45, 90, 160, 260)
sheet = Image.new("RGB", (W * 3, H * 2))
for n, t in enumerate(times):
    sheet.paste(frame(t).convert("RGB"), (n % 3 * W, n // 3 * H))
sheet.save(ROOT / "build/nuke_preview.png")
