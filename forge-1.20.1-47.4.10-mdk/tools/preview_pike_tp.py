"""Pica de Varilla en tercera persona: repite la pose de client/PikeClientExtensions y la vista thirdperson del modelo.
Uso: python tools/preview_pike_tp.py <salida.png>"""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
import render_zbuffer as rz
A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico"


def T(*v):
    m = np.eye(4); m[:3, 3] = v; return m


def R(ax, a, rad=False):
    a = a if rad else math.radians(a); c, s = math.cos(a), math.sin(a); m = np.eye(4); i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[ax]
    m[i, i] = m[j, j] = c; m[i, j] = -s; m[j, i] = s; return m


def quad(M, fr, to, face, uv, tex, rot=None):
    E = np.eye(4)
    if rot: o = rot["origin"]; E = T(*o) @ R(rot["axis"], rot["angle"]) @ T(*[-v for v in o])
    return {"from": fr, "to": to, "faces": {face: {"uv": uv, "texture": tex}}, "preview_vertices": {face: [list((M @ E @ np.array([*p, 1.]))[:3]) for p in rz.corners(fr, to, face)]}}


def pose(stab):
    """(brazo de la pica, el otro): xRot, yRot, zRot como en PikeClientExtensions; stab 0..1."""
    return (-1.2 - .3 * stab, -.12 - .1 * stab, 0), (-.35 + .5 * stab, .1, -.12)


def figure(stab):
    n = round(stab * 6)
    W = R("z", 180) @ T(0, -24, 0); els = []                                # espacio del modelo (y hacia abajo) -> mundo
    skin = "minecraft:block/white_terracotta"; cloth = "minecraft:block/gray_concrete"; dark = "minecraft:block/blue_terracotta"
    body = .2 * stab
    def part(M, b, t):
        for f in ("north", "south", "east", "west", "up", "down"): els.append(quad(W @ M, b[:3], b[3:], f, [0, 0, 16, 16], t))
    part(np.eye(4), [-4, -8, -4, 4, 0, 4], skin); part(R("y", body, True), [-4, 0, -2, 4, 12, 2], cloth)
    part(np.eye(4), [-3.9, 12, -2, 0, 24, 2], dark); part(np.eye(4), [0, 12, -2, 3.9, 24, 2], dark)
    right, left = pose(stab)
    def arm(s, r):
        return T(s * 5 * math.cos(body), 2, -s * 5 * math.sin(body)) @ R("z", r[2], True) @ R("y", r[1], True) @ R("x", r[0], True)
    AR = arm(-1, right); part(AR, [-3, -2, -2, 1, 10, 2], skin); part(arm(1, left), [-1, -2, -2, 3, 10, 2], skin)
    m = json.loads((A / "models/item/rebar_pike_full.json").read_text(encoding="utf-8")); d = m["display"]["thirdperson_righthand"] if not n else json.loads((A / f"models/item/rebar_pike_stab{n}.json").read_text(encoding="utf-8"))["perspectives"]["thirdperson_righthand"]["display"]["thirdperson_righthand"]; k = d["scale"][0]
    I = AR @ R("x", -90) @ R("y", 180) @ T(1, 2, -10) @ T(*d["translation"]) @ R("x", d["rotation"][0]) @ R("y", d["rotation"][1]) @ R("z", d["rotation"][2]) @ np.diag([k, k, k, 1]) @ T(-8, -8, -8)
    for e in m["elements"]:
        for f, q in e["faces"].items(): els.append(quad(W @ I, e["from"], e["to"], f, q["uv"], m["textures"]["0"], e.get("rotation")))
    return {"textures": {}, "elements": els + [{"from": [-45, -10, -60], "to": [45, 45, 40], "faces": {}}]}


if __name__ == "__main__":
    orig = rz.tex_path; mc = Path(__file__).resolve().parent.parent / "build"; cols = {"white_terracotta": (196, 150, 120), "gray_concrete": (70, 76, 84), "blue_terracotta": (58, 62, 92)}
    for n, c in cols.items(): Image.new("RGB", (16, 16), c).save(mc / f"_{n}.png")
    rz.tex_path = lambda r, t: mc / f"_{r.split('/')[-1]}.png" if r.startswith("minecraft:") else orig(r, t)
    im = Image.new("RGB", (1400, 1100)); d = ImageDraw.Draw(im)
    for i, (n, s) in enumerate((("guardia", 0), ("estocada", 1))):
        for r, yaw in enumerate((90, 35)): im.paste(rz.render(figure(s), yaw, 10, 8.5, size=700).crop((0, 75, 700, 625)), (i * 700, r * 550))
        d.text((i * 700 + 12, 10), n, fill="white")
    for n in cols: (mc / f"_{n}.png").unlink()
    im.save(sys.argv[1]); print("ok")
