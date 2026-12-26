"""Visor de la mira telescópica: textures/gui/sniper_scope.png (256x256).

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/scope_gen.py [preview.png]
Solo la parte "óptica": negro fuera del círculo, sombra interior del tubo (borde difuminado), un tinte muy leve del
cristal y un reflejo arriba a la izquierda. La retícula y el telémetro se dibujan en código a resolución de pantalla
(client/PistolInputHandler.drawScope) para que las líneas salgan finas.
"""
import math
import sys
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico/textures/gui/sniper_scope.png"
N = 256


def build():
    im = Image.new("RGBA", (N, N))
    px = im.load()
    c = (N - 1) / 2
    R = 124.0
    for y in range(N):
        for x in range(N):
            dx, dy = x - c, y - c
            r = math.hypot(dx, dy) / R
            if r >= 1.0:
                px[x, y] = (0, 0, 0, 255)
                continue
            # sombra del tubo: el borde se oscurece de forma suave desde el 78 % del radio
            edge = max(0.0, (r - 0.78) / 0.22) ** 1.8
            a = int(255 * edge)
            col = (0, 0, 0)
            if a < 14:                                      # cristal: tinte frío muy leve
                col, a = (20, 28, 26), 14
            # reflejo en arco arriba a la izquierda
            ang = math.atan2(dy, dx)
            if 0.62 < r < 0.7 and -2.6 < ang < -1.9:
                col, a = (200, 215, 220), 12
            px[x, y] = (*col, a)
    return im


if __name__ == "__main__":
    im = build()
    im.save(OUT)
    if len(sys.argv) > 1:
        bg = Image.new("RGBA", (N, N), (110, 140, 90, 255))
        bg.alpha_composite(im)
        bg.resize((512, 512), Image.NEAREST).save(sys.argv[1])
    print("ok: visor de la mira telescópica")
