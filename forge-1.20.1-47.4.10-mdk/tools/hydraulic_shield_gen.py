"""Escudo Hidráulico (tier 3, cuerpo a cuerpo, en la otra mano): placa de inercita con alas, bastidor con cuatro pistones y manómetro.
Genera las piezas de primera persona (fp/hydraulic_shield_frame, _plate, _needle), los modelos de tercera persona (en reposo, en guardia
y tres tramos del empujón, con las vistas calculadas aquí) y el del inventario.
Uso: python tools/hydraulic_shield_gen.py   -> build/hydraulic_shield_tp.png (tercera persona) y build/hydraulic_shield.png (inventario)"""
import json, math, subprocess, sys
from pathlib import Path
import numpy as np
import gunkit
from gunkit import P, PAINTERS, mix, rgba
from fp_guns_gen import box, octo
from preview_pike_tp import T, R, quad

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/tecnocinetico"
NAME, GROUP = "hydraulic_shield", "hydraulic_shield"
TRAVEL = 3.7                                                                   # recorrido de los pistones (px); igual en ShieldFp.java
GAUGE = (8, 17.3)                                                              # centro del manómetro; igual en ShieldFp.java
PUSH_STEPS = 3
SCALE = .68                                                                    # tamaño en tercera persona


def p_slab(f, x, y, rnd):
    """Inercita lisa: sin degradado por pieza, para que las filas de la silueta se lean como una sola chapa."""
    r = P["inercita"]
    c = r[2] if f.name == "up" else r[0] if f.name == "down" else r[1]
    if rnd.random() < .05: c = mix(c, r[3], .35)
    elif rnd.random() < .05: c = mix(c, r[0], .5)
    return rgba(c, 1 + rnd.uniform(-.03, .03))


PAINTERS["slab"] = p_slab
PAINTERS["needle"] = lambda f, x, y, rnd: rgba((176, 34, 26), 1 + rnd.uniform(-.05, .05))


def rot(ax, a, *o):
    return {"axis": ax, "angle": a, "origin": list(o)}


PISTONS = [(5, 2), (11, 2), (5, 13.6), (11, 13.6)]


def plate(d=0.):
    """Lo que sale disparado: cuerpo, alas y vástagos."""
    rows = [(18.4, 20, 3.6), (16.6, 18.4, 4.6), (-1.4, 16.6, 5), (-3.2, -1.4, 4.4), (-4.8, -3.2, 3.4)]
    e = [box(8 - w, y0, 6.2 + d, 8 + w, y1, 7.6 + d, "slab") for y0, y1, w in rows]
    e += [box(4.2, 19.7, 5.9 + d, 11.8, 20.5, 7.9 + d, "steel"), box(4.4, -5.4, 5.9 + d, 11.6, -4.6, 7.9 + d, "steel")]
    for s in (-1, 1):
        o = (8 + s * 5, 8, 6.9 + d)
        for y0, y1, w in ((15, 17.2, 2.8), (1.2, 15, 4.6), (-1.4, 1.2, 3)):
            a, b = sorted((8 + s * 4.9, 8 + s * (5 + w))); e.append(box(a, y0, 6.3 + d, b, y1, 7.5 + d, "slab", rot=rot("y", -22.5 * s, *o)))
            a, b = sorted((8 + s * (4.9 + w), 8 + s * (5.9 + w))); e.append(box(a, y0 - .02, 6 + d, b, y1 + .3, 7.8 + d, "steel", rot=rot("y", -22.5 * s, *o)))
        a, b = sorted((8 + s * 5.6, 8 + s * 9)); e.append(box(a, 2.2, 5.95 + d, b, 4.4, 6.35 + d, "hazard", rot=rot("y", -22.5 * s, *o)))
        a, b = sorted((8 + s * 4.5, 8 + s * 5.5)); e.append(box(a, -3, 5.7 + d, b, 17.8, 7.9 + d, "steel_dark"))
        for y in (-1.5, 5, 11.4, 16.6): e.append(box(8 + s * 5 - .45, y - .45, 5.4 + d, 8 + s * 5 + .45, y + .45, 5.9 + d, "steel_hi"))
    e += [box(3.9, 12.4, 5.7 + d, 12.1, 15.8, 6.4 + d, "steel"), box(4.7, 13.2, 5.5 + d, 11.3, 15, 5.9 + d, "black")]
    e += [box(x, 13, 5.35 + d, x + .5, 15.2, 5.7 + d, "steel_hi") for x in (6.5, 9)] + [box(6.2, 13.3, 7.5 + d, 9.8, 14.9, 7.75 + d, "black")]
    for y in (1, 4.2, 7.4): e.append(box(4.6, y, 5.85 + d, 11.4, y + 1.2, 6.25 + d, "steel_dark"))
    for x, y in PISTONS: e += octo(x, y, 7.5 + d, 12.9 + d, .55, "steel_hi")
    return e


def frame():
    """Lo que se queda en el brazo: cilindros, bastidor, asa y manómetro."""
    e = []
    for x, y in PISTONS: e += octo(x, y, 9.2, 13, 1.05, "steel_dark") + octo(x, y, 9, 9.4, 1.25, "brass")
    for x in (5, 11): e.append(box(x - .8, .6, 11.6, x + .8, 15, 12.6, "graphite"))
    e += [box(5, 7, 11.4, 11, 8.6, 12.4, "graphite"), box(7.4, 5, 12.5, 8.6, 11, 13.7, "rubber"), box(7.2, 4.4, 10.3, 8.8, 5, 13.9, "steel_dark"), box(7.2, 11, 10.3, 8.8, 11.6, 13.9, "steel_dark")]
    gx, gy = GAUGE
    e += [box(5.2, 14.6, 11.7, 10.8, 15.6, 12.3, "graphite")] + octo(gx, gy, 11.2, 12.8, 2.2, "brass") + octo(gx, gy, 12.7, 12.95, 1.8, "ceramic")
    for a in (-45, 0, 45): e.append(box(gx - .12, gy + 1.15, 12.9, gx + .12, gy + 1.65, 13.02, "black", rot=rot("z", a, gx, gy, 12.9)))
    return e


def needle():
    """Aguja hacia arriba (presión a la mitad): se gira alrededor del centro del manómetro."""
    gx, gy = GAUGE
    return [box(gx - .16, gy - .3, 13.05, gx + .16, gy + 1.4, 13.2, "needle"), box(gx - .35, gy - .35, 13, gx + .35, gy + .35, 13.3, "steel_dark")]


# ---- tercera persona: se resuelve la vista para que el escudo quede donde se quiere. Se calcula en el brazo derecho; el juego la refleja.
def arm_matrix(block, push=0.):
    """El brazo como en client/ShieldClientExtensions (reflejado al derecho)."""
    x, y = (-1.25 - .2 * push, -.35) if block else (0., 0.)
    return T(-5, 2, 0) @ R("y", y, True) @ R("x", x, True)


def view(block, push=0.):
    M0 = arm_matrix(block, push) @ R("x", -90) @ R("y", 180) @ T(1, 2, -10)
    if block:
        D = R("z", 180)                                                        # de frente y de pie
        hand = (arm_matrix(True, push) @ np.array([-1, 9, 0, 1]))[:3]; pos = hand + np.array([2.2, -.5, -4.6])
    else:
        D = np.eye(4); D[:3, 0], D[:3, 1], D[:3, 2] = (0, 0, 1), (0, -1, 0), (1, 0, 0)       # mira hacia fuera
        D = D @ R("z", 0); pos = np.array([-8.3 - 5 * SCALE, 8.5, 0])
    Q = np.linalg.inv(M0[:3, :3]) @ D[:3, :3]; t = np.linalg.inv(M0) @ np.array([*pos, 1])
    y = math.asin(max(-1, min(1, Q[0, 2]))); x = math.atan2(-Q[1, 2], Q[2, 2]); z = math.atan2(-Q[0, 1], Q[0, 0])      # Q = Rx·Ry·Rz
    return {"rotation": [round(math.degrees(v), 2) for v in (x, y, z)], "translation": [round(float(v), 2) for v in t[:3]], "scale": [SCALE] * 3}


def figure(block, push=0.):
    W = R("z", 180) @ T(0, -24, 0); els = []
    skin, cloth, dark = ("minecraft:block/" + n for n in ("white_terracotta", "gray_concrete", "blue_terracotta"))
    def part(M, b, t):
        for f in ("north", "south", "east", "west", "up", "down"): els.append(quad(W @ M, b[:3], b[3:], f, [0, 0, 16, 16], t))
    E = np.eye(4)
    part(E, [-4, -8, -4, 4, 0, 4], skin); part(E, [-4, 0, -2, 4, 12, 2], cloth); part(E, [-3.9, 12, -2, 0, 24, 2], dark); part(E, [0, 12, -2, 3.9, 24, 2], dark)
    A = arm_matrix(block, push); part(A, [-3, -2, -2, 1, 10, 2], skin); part(T(5, 2, 0), [-1, -2, -2, 3, 10, 2], skin)
    d = view(block, push); k = SCALE; r = d["rotation"]
    I = A @ R("x", -90) @ R("y", 180) @ T(1, 2, -10) @ T(*d["translation"]) @ R("x", r[0]) @ R("y", r[1]) @ R("z", r[2]) @ np.diag([k, k, k, 1]) @ T(-8, -8, -8)
    m = json.loads((ASSETS / f"models/item/{NAME}{'_push%d' % round(push * PUSH_STEPS) if push else '_full'}.json").read_text(encoding="utf-8"))
    for e in m["elements"]:
        for f, q in e["faces"].items(): els.append(quad(W @ I, e["from"], e["to"], f, q["uv"], m["textures"]["0"], e.get("rotation")))
    return {"textures": {}, "elements": els + [{"from": [-30, -6, -34], "to": [30, 40, 26], "faces": {}}]}


def preview(out):
    import render_zbuffer as rz
    from PIL import Image, ImageDraw
    orig = rz.tex_path; tmp = ROOT / "build"; cols = {"white_terracotta": (196, 150, 120), "gray_concrete": (70, 76, 84), "blue_terracotta": (58, 62, 92)}
    for n, c in cols.items(): Image.new("RGB", (16, 16), c).save(tmp / f"_{n}.png")
    rz.tex_path = lambda r, t: tmp / f"_{r.split('/')[-1]}.png" if r.startswith("minecraft:") else orig(r, t)
    im = Image.new("RGB", (1500, 1000)); d = ImageDraw.Draw(im)
    for i, (n, b, p) in enumerate((("reposo", False, 0), ("guardia", True, 0), ("empujon", True, 1))):
        for r, yaw in enumerate((150, 75)): im.paste(rz.render(figure(b, p), yaw, 10, 11, size=500), (i * 500, r * 500))
        d.text((i * 500 + 12, 10), n + " (reflejado: en el juego va a la izquierda)", fill="white")
    for n in cols: (tmp / f"_{n}.png").unlink()
    im.save(out)


def main():
    still = frame() + needle_low()
    idle, guard = view(False), view(True)
    both = lambda v: {"thirdperson_righthand": v, "thirdperson_lefthand": v}
    flat = {"firstperson_righthand": {"rotation": [0, 0, 0], "translation": [2, 1, -2], "scale": [.5] * 3},          # solo con la mano principal zurda
            "firstperson_lefthand": {"rotation": [0, 0, 0], "translation": [2, 1, -2], "scale": [.5] * 3},
            "ground": {"translation": [0, 2, 0], "scale": [.4] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [.6] * 3}}
    gunkit.model("fp/hydraulic_shield_frame", frame(), {}, group=GROUP)
    gunkit.model("fp/hydraulic_shield_plate", plate(), {}, group=GROUP)
    gunkit.model("fp/hydraulic_shield_needle", needle(), {}, group=GROUP)
    gunkit.model(NAME + "_full", plate() + still, {**flat, **both(idle)}, group=GROUP)
    gunkit.model(NAME + "_block", plate() + still, {**flat, **both(guard)}, group=GROUP)
    for n in range(1, PUSH_STEPS + 1):
        s = n / PUSH_STEPS
        gunkit.model(f"{NAME}_push{n}", plate(-TRAVEL * s) + still, {**flat, **both(view(True, s))}, group=GROUP)
    gunkit.flush()
    item = "tecnocinetico:item/" + NAME
    over = [{"predicate": {"tecnocinetico:blocking": 1}, "model": item + "_block"}]
    over += [{"predicate": {"tecnocinetico:push": round((n - .5) / PUSH_STEPS, 3)}, "model": f"{item}_push{n}"} for n in range(1, PUSH_STEPS + 1)]
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(ASSETS), "y205;x-12", NAME + "_full"], check=True)
    gui = json.loads((ASSETS / f"models/item/{NAME}_full.json").read_text(encoding="utf-8"))["display"]["gui"]
    for n in ["_block"] + [f"_push{k}" for k in range(1, PUSH_STEPS + 1)]:     # que la casilla no cambie al cubrirse
        p = ASSETS / f"models/item/{NAME}{n}.json"; m = json.loads(p.read_text(encoding="utf-8")); m["display"]["gui"] = gui
        p.write_text(json.dumps(m), encoding="utf-8")
    (ASSETS / f"models/item/{NAME}.json").write_text(json.dumps({"parent": item + "_full", "overrides": over}, indent=1), encoding="utf-8")
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(ASSETS), str(ROOT / "build/hydraulic_shield.png"), NAME + "_full@gui"], check=True)
    preview(ROOT / "build/hydraulic_shield_tp.png")


def needle_low():
    """La aguja de los modelos enteros: en reposo (sin presión)."""
    return [dict(e, rotation=rot("z", 45, *GAUGE, 13)) for e in needle()]


if __name__ == "__main__":
    main()
