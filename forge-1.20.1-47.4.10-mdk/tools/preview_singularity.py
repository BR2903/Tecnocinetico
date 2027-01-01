"""Vista previa de la esfera del Rifle de Singularidad (misma geometría que client/SingularityRenderer.java) en build/singularity.png.

Uso: python tools/preview_singularity.py
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / "src/main/resources/assets/tecnocinetico/textures/entity"
SKIN, VEIL = (np.array(Image.open(TEX / n).convert("RGBA")).astype(float) for n in ("singularity.png", "void_bubble.png"))
W = H = 420
AROUND, UP, STREAKS, RADIUS, PULL, FADE = 16, 8, 56, 10, 50, 8


def rot(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]] if axis == "x" else [[c, 0, s], [0, 1, 0], [-s, 0, c]])


class View:
    def __init__(self, dist):
        self.im = np.zeros((H, W, 3)) + (112, 128, 150)
        self.im[H // 2 + 40:] = (92, 100, 84)
        self.z = np.full((H, W), 1e9)
        self.cam, self.dist = rot("x", 18) @ rot("y", 30), dist

    def quad(self, pts, uvs, tex, shade, alphas, write=True):
        v = (self.cam @ np.array(pts).T).T
        v[:, 2] = self.dist - v[:, 2]
        if (v[:, 2] < .1).any():
            return
        f = H / 2 / math.tan(math.radians(35))
        s = np.stack([W / 2 + v[:, 0] * f / v[:, 2], H / 2 - v[:, 1] * f / v[:, 2]], 1)
        for t in ((0, 1, 2), (0, 2, 3)):
            a, b, c = s[list(t)]
            area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
            x0, x1 = max(0, int(min(a[0], b[0], c[0]))), min(W, int(max(a[0], b[0], c[0])) + 2)
            y0, y1 = max(0, int(min(a[1], b[1], c[1]))), min(H, int(max(a[1], b[1], c[1])) + 2)
            if abs(area) < 1e-6 or x0 >= x1 or y0 >= y1:
                continue
            X, Y = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
            l2 = ((b[0] - a[0]) * (Y - a[1]) - (b[1] - a[1]) * (X - a[0])) / area
            l1 = ((X - a[0]) * (c[1] - a[1]) - (Y - a[1]) * (c[0] - a[0])) / area
            L = np.stack([1 - l1 - l2, l1, l2], -1)
            z = L @ v[list(t), 2]
            uv = L @ np.array(uvs)[list(t)]
            n = tex.shape[0]
            px = tex[(uv[..., 1] * n).astype(int) % n, (uv[..., 0] * n).astype(int) % n]
            al = (px[..., 3] / 255 * np.clip(L @ np.array(alphas, float)[list(t)], 0, 1))[..., None]
            ok = ((L >= -1e-6).all(-1) & (z < self.z[y0:y1, x0:x1]))[..., None]
            reg = self.im[y0:y1, x0:x1]
            self.im[y0:y1, x0:x1] = np.where(ok, reg * (1 - al) + np.clip(px[..., :3] * np.array([shade, shade, min(1, shade * 1.15)]), 0, 255) * al, reg)
            if write:
                self.z[y0:y1, x0:x1] = np.where(ok[..., 0], z, self.z[y0:y1, x0:x1])


def sphere(V, r, turn, shade, alpha, us, vs, tex=SKIN, write=True):
    M = rot("y", turn) @ rot("x", 25)
    for i in range(UP):
        for j in range(AROUND):
            pts, uvs = [], []
            for ii, jj in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)):
                a, b = math.pi * ii / UP - math.pi / 2, math.tau * jj / AROUND
                pts.append(M @ np.array([math.cos(a) * math.cos(b), math.sin(a), math.cos(a) * math.sin(b)]) * r)
                uvs.append((us * jj / AROUND, vs * ii / UP))
            V.quad(pts, uvs, tex, shade, [alpha] * 4, write)


def ring(V, r, w, spin, tilt, head):
    M = rot("y", head + spin * .35) @ rot("x", tilt) @ rot("y", spin)
    n, h = r - w * .55, w / 2
    for j in range(AROUND):
        a, b, u0 = math.tau * j / AROUND, math.tau * (j + 1) / AROUND, .5 + .5 * (j % 4) / 4
        p = lambda ang, rad, y: M @ np.array([math.cos(ang) * rad, y, math.sin(ang) * rad])
        for (r0, y0), (r1, y1), v0, v1, sh in (((r, -h), (r, h), 0, .5, 1), ((n, -h), (n, h), 0, .5, .6), ((n, h), (r, h), .05, .3, .9), ((n, -h), (r, -h), .05, .3, .5)):
            V.quad([p(a, r0, y0), p(a, r1, y1), p(b, r1, y1), p(b, r0, y0)], [(u0, v1 - .01), (u0, v0), (u0 + .12, v0), (u0 + .12, v1 - .01)], SKIN, sh, [1] * 4)


def streaks(V, seed, t, alpha):
    frac = lambda x: x - math.floor(x)
    for i in range(STREAKS):
        h = frac(math.sin((i + 1) * 12.9898 + seed * .37) * 43758.547)
        g = frac(h * 97.13)
        f = frac(t * (.035 + .02 * g) + h)
        head = RADIUS * (1 - f * f)
        tail = min(RADIUS, head + .35 + 1.5 * f)
        y = g * 2 - 1
        flat, a = math.sqrt(1 - y * y), h * 40
        if head < .9:
            continue
        show, w = alpha * min(1, f * 4) * .85, .035 + .02 * h
        ah, at = a + 1.6 / (head * .25 + 1), a + 1.6 / (tail * .25 + 1)
        p, q = np.array([math.cos(ah) * flat, y, math.sin(ah) * flat]) * head, np.array([math.cos(at) * flat, y, math.sin(at) * flat]) * tail
        for s in (np.array([-math.sin(ah) * w, 0, math.cos(ah) * w]), np.array([0, w, 0])):
            V.quad([p - s, p + s, q, q], [(.1, .6), (.4, .6), (.4, .9), (.1, .9)], SKIN, 1, [show, show, .02, .02], False)


def flying(t, dist):
    V = View(dist)
    sphere(V, .27, t * 6, 1, 1, .5, .5)
    ring(V, .42, .11, t * 17, 24, 0)
    ring(V, .55, .11, -t * 13, 78, 40)
    return V


def opened(t, dist):
    V = View(dist)
    lerp = lambda k, a, b: a + (b - a) * k
    i, e = min(1, t / 8), min(1, max(0, (t - (PULL - 7)) / 7))
    size, spin = (1 - (1 - i) ** 2) * (1 - e * e), t * 16 + t * t * .45
    sphere(V, lerp(i, .27, .62) * (1 - e * .9) * (1 + .05 * math.sin(t * 1.3)), t * 9, lerp(i, 1, .13), 1, .5, .5)
    ring(V, .42 + .78 * size, .2, spin, 24, 0)
    ring(V, .55 + 1.05 * size, .2, -spin * .8, 78, 40)
    ring(V, .62 + 1.45 * size, .2, spin * .6, 50, 115)
    sphere(V, .05 + .95 * size, -t * 14, 1, .8, 2, 1, VEIL)
    streaks(V, 3, t, i * (1 - e))
    return V


def imploded(t, dist):
    V = View(dist)
    k = t / FADE
    sphere(V, 7 * (1 - (1 - k) ** 2), t * 3, 1, .9 * (1 - k), 4, 2, VEIL)
    return V


if __name__ == "__main__":
    shots = [("en vuelo", flying(6, 2.6)), ("se abre (3 ticks)", opened(3, 6)), ("succiona (25)", opened(25, 6)),
             ("succiona, desde 14 bloques", opened(30, 14)), ("se encoge (47)", opened(47, 6)), ("implosion (2)", imploded(2, 14))]
    im = Image.new("RGB", (W * 3, H * 2))
    for k, (t, v) in enumerate(shots):
        one = Image.fromarray(v.im.clip(0, 255).astype("uint8"))
        ImageDraw.Draw(one).text((8, 8), t, fill="white")
        im.paste(one, (k % 3 * W, k // 3 * H))
    im.save(ROOT / "build/singularity.png")
