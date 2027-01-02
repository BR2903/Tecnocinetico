"""Vista previa de la primera persona de las armas animadas por piezas (sin abrir el juego).

Repite las cuentas de `client/fp/RevolverFp.java` (mismas poses, pivotes y brazos) y dibuja la escena con la
perspectiva del juego (FOV 70, 16:9): piezas del arma con el color medio de su textura y los brazos del jugador como
cajas (piel y manga). Sirve para ver poses y recorridos; los detalles finos solo se ven en el juego.

Uso: python tools/fp_preview.py   ->  build/fp_preview.png (una viñeta por estado de la animación)
Si cambias poses o pivotes en Java, cámbialos también aquí (constantes de arriba).
"""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/tecnocinetico"

# ---- constantes de RevolverFp.java
CYL = (8, 11.8, 3.8)
HINGE = (7.15, 10.55)
OPEN_DEG = 90
GRIP = np.array([8, 8.4, 6.6])
SIGHT = np.array([8, 14.0, 6.0])
HIP = np.array([.36, -.38, -.66])
AIM_SIGHT = np.array([0, -.048, -.48])
RELOAD = np.array([.12, -.30, -.52])
SPRINT = np.array([.28, -.52, -.52])
R_SHOULDER = np.array([.42, -.78, .12])
L_SHOULDER = np.array([-.34, -.82, .02])

W, H = 640, 360
FOV = 70


def smooth(x):
    x = min(1, max(0, x))
    return x * x * (3 - 2 * x)


def T(x, y, z):
    m = np.eye(4); m[:3, 3] = (x, y, z); return m


def R(axis, deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    m = np.eye(4)
    if axis == "x": m[1:3, 1:3] = [[c, -s], [s, c]]
    if axis == "y": m[0, 0], m[0, 2], m[2, 0], m[2, 2] = c, s, -s, c
    if axis == "z": m[0:2, 0:2] = [[c, -s], [s, c]]
    return m


def cen(p):   # píxeles del modelo -> centrado en bloques
    return np.array([p[0] / 16 - .5, p[1] / 16 - .5, p[2] / 16 - .5])


def rot_about(px, axis, deg):
    c = cen(px)
    return T(*c) @ R(axis, deg) @ T(*(-c))


def xf(m, p):
    v = m @ np.array([p[0], p[1], p[2], 1.0]); return v[:3]


_tex = {}


def load(name):
    j = json.loads((ASSETS / "models/item" / f"{name}.json").read_text(encoding="utf-8"))
    tex = j["textures"]["0"].split(":")[1]
    if tex not in _tex:
        _tex[tex] = Image.open(ASSETS / "textures" / f"{tex}.png").convert("RGBA")
    return j, _tex[tex]


def face_color(img, uv):
    s = img.width / 16
    box = (int(uv[0] * s), int(uv[1] * s), max(int(uv[2] * s), int(uv[0] * s) + 1), max(int(uv[3] * s), int(uv[1] * s) + 1))
    a = np.array(img.crop(box)).reshape(-1, 4)
    a = a[a[:, 3] > 0]
    return tuple(int(v) for v in a[:, :3].mean(0)) if len(a) else (255, 0, 255)


FACES = {"north": [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)], "south": [(0, 0, 1), (0, 1, 1), (1, 1, 1), (1, 0, 1)],
         "west": [(0, 0, 0), (0, 1, 0), (0, 1, 1), (0, 0, 1)], "east": [(1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)],
         "down": [(0, 0, 0), (0, 0, 1), (1, 0, 1), (1, 0, 0)], "up": [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)]}


def box_quads(fr, to, color_of, elem_m=np.eye(4)):
    out = []
    for f, cs in FACES.items():
        pts = [np.array([fr[i] if c[i] == 0 else to[i] for i in range(3)]) for c in cs]
        out.append((f, pts, color_of(f)))
    return out


def model_quads(name, M):
    j, img = load(name)
    quads = []
    for e in j["elements"]:
        em = np.eye(4)
        if "rotation" in e:
            r = e["rotation"]; o = np.array(r["origin"]) / 16
            em = T(*o) @ R(r["axis"], r["angle"]) @ T(*(-o))
        y0, y1 = e["from"][1], e["to"][1]
        n = max(1, int((y1 - y0) // 6)) if y1 - y0 > 24 else 1                # las piezas larguísimas, a trozos: las que cruzan la cámara no se pintan
        for k in range(n):
            lo = [e["from"][0], y0 + (y1 - y0) * k / n, e["from"][2]]; hi = [e["to"][0], y0 + (y1 - y0) * (k + 1) / n, e["to"][2]]
            for f, pts, col in box_quads(np.array(lo) / 16, np.array(hi) / 16, lambda f: face_color(img, e["faces"][f]["uv"])):
                quads.append([xf(M @ T(-.5, -.5, -.5) @ em, p) for p in pts] + [col])
    return quads


def arm_quads(right, hand, shoulder, palm, thin=1.):
    y = hand - shoulder; y = y / np.linalg.norm(y)
    x = palm * (1 if right else -1); x = x - y * x.dot(y); x = x / np.linalg.norm(x)
    z = np.cross(x, y)
    Q = np.eye(4); Q[:3, 0], Q[:3, 1], Q[:3, 2] = x, y, z
    hx, hy = (-6 if right else 6), 11.5
    M = T(*hand) @ Q @ np.diag([thin, 1, thin, 1]) @ T(-hx / 16, -hy / 16, 0)
    fr, to = (np.array([-8, 0, -2]) if right else np.array([4, 0, -2])) / 16, (np.array([-4, 12, 2]) if right else np.array([8, 12, 2])) / 16
    quads = []
    for f, pts, _ in box_quads(fr, to, lambda f: None):
        hand_end = all(p[1] * 16 > 8.5 for p in pts) or f == "up"
        col = (196, 150, 112) if hand_end else ((58, 150, 160) if right else (150, 70, 150))   # piel / manga (izq. morada)
        quads.append([xf(M, p) for p in pts] + [col])
    # mano: franja de piel en el último tercio
    for f, pts, _ in box_quads(fr + np.array([0, 8.5 / 16, 0]) - 0.001, to + 0.001, lambda f: None):
        quads.append([xf(M, p) for p in pts] + [(196, 150, 112)])
    return quads + exo_quads(right, M)


EXO = None                                                                    # p. ej. "melee_mk2": exo en los brazos


def exo_quads(right, M):
    """Piezas del exoesqueleto en el brazo (como client/ExoArmsClient)."""
    if EXO is None:
        return []
    data = json.loads((ASSETS / f"armor_models/exo_frame_{EXO}.json").read_text(encoding="utf-8"))
    img = Image.open(ASSETS / f"textures/entity/exo_frame/{EXO}.png").convert("RGBA")
    out = []
    for c in data["slots"]["legs"]:
        if (c["bone"] == "right_arm") != right:
            continue
        (u, v), (w, h, dd), i = c["uv"], c["size"], c["inflate"]
        f = np.array(c["from"]) + np.array([-5 if right else 5, 2, 0])
        reg = {"down": (u + dd, v, w, dd), "up": (u + dd + w, v, w, dd), "west": (u, v + dd, dd, h), "north": (u + dd, v + dd, w, h),
               "east": (u + dd + w, v + dd, dd, h), "south": (u + 2 * dd + w, v + dd, w, h)}

        def col(face):
            x, y, a, b = reg[face]
            return tuple(int(k) for k in np.array(img.crop((x, y, x + a, y + b))).reshape(-1, 4)[:, :3].mean(0))
        for _, pts, k in box_quads((f - i) / 16, (f + np.array(c["size"]) + i) / 16, col):
            out.append([xf(M, p) for p in pts] + [k])
    return out


def project(p):
    f = 1 / math.tan(math.radians(FOV / 2))
    z = -p[2]
    if z < 0.02: return None
    return (W / 2 + p[0] * f / z * H / 2, H / 2 - p[1] * f / z * H / 2)


def draw(quads, title):
    im = Image.new("RGB", (W, H), (120, 150, 190)); d = ImageDraw.Draw(im)
    d.rectangle([0, H * .55, W, H], fill=(84, 110, 62))
    items = []
    for q in quads:
        pts, col = q[:4], q[4]
        n = np.cross(pts[1] - pts[0], pts[2] - pts[0])
        c = sum(pts) / 4
        pr = [project(p) for p in pts]
        if None in pr: continue
        light = .55 + .45 * abs(n[1] / (np.linalg.norm(n) + 1e-9)) if np.linalg.norm(n) > 0 else 1
        items.append((np.linalg.norm(c), pr, tuple(int(v * light) for v in col)))
    for _, pr, col in sorted(items, key=lambda i: -i[0]):
        d.polygon(pr, fill=col)
    d.line([(W / 2 - 6, H / 2), (W / 2 + 6, H / 2)], fill="white"); d.line([(W / 2, H / 2 - 6), (W / 2, H / 2 + 6)], fill="white")
    d.text((6, 6), title, fill="white")
    return im


def revolver(aim=0., reload=0., sprint=0., open_=0., t=None, p=None, ammo=3, spin=0., target=0.):
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    aim_anchor = AIM_SIGHT + (GRIP - SIGHT) / 16
    anchor = HIP + (aim_anchor - HIP) * aim
    anchor = anchor + (RELOAD - anchor) * reload
    anchor = anchor + (SPRINT - anchor) * sprint
    pitch = 32 * reload - 38 * sprint
    yaw = 14 * reload + 28 * sprint
    roll = -45 * reload - 8 * sprint
    if t is not None and 0 <= t < 14:
        kick = (t if t < 1 else math.exp(-(t - 1) * .5)) * 1.3
        pitch += 13 * kick; anchor = anchor + np.array([0, .015 * kick, .055 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GRIP)))
    hammer = 32 * (1 - smooth(t / 1.5)) if t is not None and t < 1.5 else 0
    trigger = -20 * (1 if t < 1 else 1 - smooth((t - 1) / 4)) if t is not None and t < 5 else 0
    crane = rot_about((HINGE[0], HINGE[1], CYL[2]), "z", OPEN_DEG * open_)
    cyl = crane @ rot_about(CYL, "z", spin)
    q = []
    q += model_quads("fp/revolver_frame", root)
    q += model_quads("fp/revolver_hammer", root @ rot_about((8, 12.05, 6.0), "x", hammer))
    q += model_quads("fp/revolver_trigger", root @ rot_about((8, 10.3, 3.9), "x", trigger))
    q += model_quads("fp/revolver_crane", root @ crane)
    q += model_quads("fp/revolver_cylinder", root @ cyl)
    if open_ > .02:
        for k in range(ammo):
            q += model_quads("fp/revolver_round", root @ crane @ rot_about(CYL, "z", 150 + 60 * k + spin - target - 90))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    right = gp(*GRIP)
    left = gp(7.4, 7.9, 5.9) + (gp(4.6, 11.2, 3.6) - gp(7.4, 7.9, 5.9)) * reload
    lpalm = gd(1, 0, 0)
    if p is not None and open_ > .5:
        seat = xf(crane, cen((8, 12.6, CYL[2]))) ; seat = (seat + .5) * 16
        behind = seat + np.array([0, 0, 3.6]); pouch = np.array([3.2, 4.6, 9.5])
        if p < .45: rnd = pouch + (behind - pouch) * smooth(p / .45)
        elif p < .75: rnd = behind + (seat - behind) * smooth((p - .45) / .3)
        else: rnd = seat + (pouch - seat) * smooth((p - .75) / .25)
        if p >= .75: q += model_quads("fp/revolver_round", root @ crane)
        else:
            c = np.array([8, 12.6, 3.8]); q += model_quads("fp/revolver_round", root @ T(*((rnd - c) / 16)))
        left = gp(rnd[0], rnd[1] - .7, rnd[2] + 2.4); lpalm = gd(.4, 1, .3)
    q += arm_quads(True, right, R_SHOULDER, gd(-1, 0, 0))
    q += arm_quads(False, left, L_SHOULDER, lpalm)
    return q


def shotgun(aim=0., reload=0., sprint=0., open_=0., t=None, p=None, ammo=0, mods=0):
    GR = np.array([8, 10.9, 8.9]); SI = np.array([8, 14.15, 4.5])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.34, -.40]); aa = np.array([0, -.01, -.46]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.12, -.40, -.66]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.34]) - anchor) * sprint
    pitch, yaw, roll = 8 * reload - 24 * sprint, 20 * reload + 42 * sprint, 10 * reload - 14 * sprint
    if t is not None and t < 16:
        kick = (t if t < 1 else math.exp(-(t - 1) * .42)) * 1.3
        pitch += 11 * kick; anchor = anchor + np.array([0, .02 * kick, .09 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    bar = rot_about((8, 11.95, 3.1), "x", -32 * open_)
    q = model_quads("fp/pipe_shotgun_frame", root)
    if mods & 4: q += model_quads("fp/pipe_shotgun_loader", root)
    q += model_quads("fp/pipe_shotgun_trigger_front", root) + model_quads("fp/pipe_shotgun_trigger_rear", root)
    q += model_quads("fp/pipe_shotgun_barrels_short" if mods & 2 else "fp/pipe_shotgun_barrels_long", root @ bar)
    if open_ > .02:
        for k in range(min(2, ammo)): q += model_quads("fp/pipe_shotgun_shell", root @ bar @ T(0 if k == 0 else -1.16 / 16, 0, 0))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    ap = lambda m, x, y, z: (xf(m, cen((x, y, z))) + .5) * 16
    fore = ap(bar, 8, 11.35, -1.1); left = gp(*fore); lpalm = gd(0, 1, 0)
    if p is not None and open_ > .6:
        side = 0 if ammo == 0 else -1.16
        seat = ap(bar, 8.58 + side, 13.15, 1.7); behind = ap(bar, 8.58 + side, 13.15, 5.9)
        pouch = np.array([6.3, 11, 16.3]) if mods & 4 else np.array([3.8, 6.2, 8.0])
        if p < .42: sh = pouch + (behind - pouch) * smooth(p / .42)
        elif p < .72: sh = behind + (seat - behind) * smooth((p - .42) / .3)
        else: sh = seat + (pouch - seat) * smooth((p - .72) / .28)
        if p < .72: q += model_quads("fp/pipe_shotgun_shell", root @ T(*((sh - np.array([8.58, 13.15, 1.7])) / 16)) @ rot_about((8.58, 13.15, 1.7), "x", -32))
        left = gp(sh[0], sh[1] - .8, sh[2] + 2.2); lpalm = gd(.4, 1, .4)
    q += arm_quads(True, gp(*GR), np.array([.46, -.95, .20]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]), lpalm)
    return q


def rifle(aim=0., reload=0., sprint=0., lift=0., back=0., hob=0., t=None, p=None, mods=0, ammo=3):
    GR = np.array([8, 10.9, 11.4]); SI = np.array([8, 15.0, 9.0]) if mods & 1 else np.array([8, 14.25, 1.5])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.36, -.34]); aa = (np.array([0, 0, -.30]) if mods & 1 else np.array([0, -.012, -.24])) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.14, -.46, -.52]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = 12 * reload - 24 * sprint + 2 * hob * (1 - reload); yaw = 38 * reload + 42 * sprint
    roll = 34 * reload - 14 * sprint + 8 * hob * (1 - reload)
    if t is not None and t < 16:
        kick = (t if t < 1 else math.exp(-(t - 1) * .45)) * 1.3
        pitch += 9 * kick; anchor = anchor + np.array([0, .015 * kick, .08 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    bolt = T(0, 0, 3.4 * back / 16) @ rot_about((8, 13.3, 9.75), "z", 62 * lift)
    q = model_quads("fp/bolt_rifle_frame", root) + model_quads("fp/bolt_rifle_barrel_heavy" if mods & 4 else "fp/bolt_rifle_barrel", root)
    if mods & 1: q += model_quads("fp/bolt_rifle_scope", root)
    q += model_quads("fp/bolt_rifle_bolt_polished" if mods & 2 else "fp/bolt_rifle_bolt", root @ bolt)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    knob = (xf(bolt, cen((9.24, 12.06, 9.75))) + .5) * 16
    right = gp(*GR) + (gp(knob[0] + .2, knob[1] - .3, knob[2] + .3) - gp(*GR)) * hob
    rpalm = gd(-1, 0, 0) * (1 - hob) + gd(-.3, .2, -1) * hob
    if p is not None:
        RC = np.array([8, 13, 5.2]); pouch = np.array([12.5, 6.5, 10.5]); above = RC + np.array([.2, 3.2, 0]); seat = RC + np.array([0, -.35, 0])
        if p < .42: r = pouch + (above - pouch) * smooth(p / .42)
        elif p < .72: r = above + (seat - above) * smooth((p - .42) / .3)
        else: r = seat + (pouch - seat) * smooth((p - .72) / .28)
        if p < .72: q += model_quads("fp/bolt_rifle_round", root @ T(*((r - RC) / 16)))
        right = gp(r[0] + .6, r[1] + .5, r[2] + 1.6); rpalm = gd(-.3, -1, .2)
    q += arm_quads(True, right, np.array([.52, -1.10, .0]) + (np.array([.95, -1.05, -.25]) - np.array([.52, -1.10, .0])) * max(reload, .7 * hob), rpalm / np.linalg.norm(rpalm))
    q += arm_quads(False, gp(8, 11.15, -3.0) + (gp(8, 10.9, 1.0) - gp(8, 11.15, -3.0)) * reload, np.array([-.22, -1.10, -.30]), gd(0, 1, 0))
    return q


SNR = dict(a=(.25, -.26, -.95), p=10, y=-65, r=-20, sh=(1.0, -1.2, -.3))


def sniper(aim=0., reload=0., sprint=0., lift=0., back=0., hob=0., t=None, p=None, mods=0):
    GR = np.array([8, 9.4, 9.5]); SI = np.array([8, 15.4, 10.9])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.32, -.38, -.46]); aa = np.array([0, 0, -.26]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array(SNR['a']) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = SNR['p'] * reload - 24 * sprint + 2 * hob * (1 - reload); yaw = SNR['y'] * reload + 42 * sprint
    roll = SNR['r'] * reload - 14 * sprint + 8 * hob * (1 - reload)
    if t is not None and t < 16:
        kick = (t if t < 1 else math.exp(-(t - 1) * .45)) * 1.3
        pitch += 5 * kick; anchor = anchor + np.array([0, .012 * kick, .045 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    bolt = T(0, 0, 3.6 * back / 16) @ rot_about((8, 13.3, 9.8), "z", 60 * lift)
    bar = "fp/kinetic_sniper_barrel" + ("_brake" if mods & 1 else "") + ("_piercing" if mods & 4 else "")
    q = model_quads("fp/kinetic_sniper_frame", root) + model_quads(bar, root)
    q += model_quads("fp/kinetic_sniper_bolt_fast" if mods & 2 else "fp/kinetic_sniper_bolt", root @ bolt)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    knob = (xf(bolt, cen((9.34, 11.96, 9.8))) + .5) * 16
    right = gp(*GR) + (gp(knob[0] + .2, knob[1] - .3, knob[2] + .3) - gp(*GR)) * hob
    rpalm = gd(-1, 0, 0) * (1 - hob) + gd(-.3, .2, -1) * hob
    if p is not None:
        RC = np.array([8, 13, 5.8]); pouch = np.array([12.5, 6.5, 10.5]); above = RC + np.array([2.6, 1.0, 0]); seat = RC + np.array([0, -.35, 0])
        if p < .42: r = pouch + (above - pouch) * smooth(p / .42)
        elif p < .72: r = above + (seat - above) * smooth((p - .42) / .3)
        else: r = seat + (pouch - seat) * smooth((p - .72) / .28)
        if p < .72: q += model_quads("fp/kinetic_sniper_round", root @ T(*((r - RC) / 16)))
        right = gp(r[0] + .6, r[1] + .5, r[2] + 1.6); rpalm = gd(-.3, -1, .2)
    q += arm_quads(True, right, np.array([.52, -1.10, .0]) + (np.array(SNR['sh']) - np.array([.52, -1.10, .0])) * max(reload, .7 * hob), rpalm / np.linalg.norm(rpalm))
    q += arm_quads(False, gp(8, 11.0, -4.5) + (gp(8, 10.7, 0.6) - gp(8, 11.0, -4.5)) * reload, np.array([-.22, -1.10, -.30]), gd(0, 1, 0))
    return q


def lmg(aim=0., reload=0., sprint=0., t=None, cover=0., box=(0, 0, 0), hand=None, top=True, mods=0, rc=None):
    GR = np.array([8, 9.4, 7.3]); SI = np.array([8, 14.62, 6.6])
    rc = rc or dict(a=(-.02, -.32, -.85), p=0, y=70, r=25)
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.32, -.40, -.50]); aa = np.array([0, 0, -.32]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array(rc["a"]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.46, -.30]) - anchor) * sprint
    pitch = rc["p"] * reload - 24 * sprint; yaw = rc["y"] * reload + 40 * sprint; roll = rc["r"] * reload - 12 * sprint
    if t is not None and t < 8:
        kick = (t * 2 if t < .5 else math.exp(-(t - .5) * .9))
        pitch += 2.4 * kick; anchor = anchor + np.array([0, .006 * kick, .04 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/light_machine_gun_frame", root) + model_quads("fp/light_machine_gun_barrel_heavy" if mods & 2 else "fp/light_machine_gun_barrel", root)
    if mods & 1: q += model_quads("fp/light_machine_gun_bipod", root)
    q += model_quads("fp/light_machine_gun_cover", root @ rot_about((8, 13.95, 5.0), "x", 70 * cover))
    if box is not None: q += model_quads("fp/light_machine_gun_box_long" if mods & 4 else "fp/light_machine_gun_box", root @ T(*(np.array(box) / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 11.15, -4.0); lpalm = gd(0, 1, 0)
    if hand is not None:
        left = gp(hand[0] - .3, hand[1] + .4, hand[2]) if top else gp(hand[0] - .6, hand[1] - .4, hand[2]); lpalm = gd(.3, -1, 0) if top else gd(1, .3, 0)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]) + (np.array([-.60, -1.20, -.45]) - np.array([-.22, -1.10, -.30])) * reload, lpalm)
    return q


def lmg_edge(c):
    v = xf(rot_about((8, 13.95, 5.0), "x", 70 * c), cen((8, 14.3, .4)))
    return (v + .5) * 16


def flame(aim=0., reload=0., sprint=0., tank=(0, 0, 0), twist=0., hand=None, fuel=1., rc=None):
    GR = np.array([8, 9.4, 7.3]); SI = np.array([8, 17.6, 5.0]); FO = np.array([8, 9.9, -1.8])
    rc = rc or dict(a=(-.02, -.32, -.85), p=0, y=70, r=25)
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.40, -.50]); aa = np.array([0, 0, -.34]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array(rc["a"]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.46, -.30]) - anchor) * sprint
    pitch = rc["p"] * reload - 24 * sprint; yaw = rc["y"] * reload + 40 * sprint; roll = rc["r"] * reload - 12 * sprint
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/flamethrower_frame", root) + model_quads("fp/flamethrower_pilot", root)
    q += model_quads("fp/flamethrower_needle", root @ rot_about((8, 15.05, 3.95), "z", 120 - 240 * fuel))
    if tank is not None: q += model_quads("fp/flamethrower_tank", root @ T(*(np.array(tank) / 16)) @ rot_about((5.85, 12.5, 2.5), "z", twist))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(FO[0] - .3, FO[1], FO[2]); lpalm = gd(1, 0, 0)
    if hand is not None:
        left = gp(hand[0] - .3, hand[1], hand[2]); lpalm = gd(1, 0, 0)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]) + (np.array([-.55, -1.25, -.40]) - np.array([-.22, -1.10, -.30])) * reload, lpalm)
    return q


def gl(aim=0., reload=0., sprint=0., open_=0., ammo=0, mods=0, rnd=None, hand=False, rc=None):
    GR = np.array([8, 9.0, 8.6]); SI = np.array([8, 15.15, 7.7]); FO = np.array([8, 10.2, -4.95])
    rc = rc or dict(a=(.10, -.34, -.70), p=30, y=14, r=30)
    six = mods & 2; n = 6 if six else 4; step = 360 / n; ay = 11.35 if six else 11.65
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.40, -.56]); aa = np.array([0, 0, -.36]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array(rc["a"]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.46, -.34]) - anchor) * sprint
    pitch = rc["p"] * reload - 24 * sprint; yaw = rc["y"] * reload + 40 * sprint; roll = rc["r"] * reload - 12 * sprint
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    cr = rot_about((6.2, 9.4, 3.1), "z", 100 * open_)
    q = model_quads("fp/grenade_launcher_frame_spring" if mods & 4 else "fp/grenade_launcher_frame", root)
    q += model_quads("fp/grenade_launcher_barrel_long" if mods & 1 else "fp/grenade_launcher_barrel", root)
    q += model_quads("fp/grenade_launcher_crane6" if six else "fp/grenade_launcher_crane4", root @ cr)
    q += model_quads("fp/grenade_launcher_drum6" if six else "fp/grenade_launcher_drum4", root @ cr)
    if open_ > .02:
        for k in range(min(n, ammo)):
            q += model_quads("fp/grenade_launcher_round", root @ cr @ rot_about((8, ay, 3.1), "z", -step * (k + 1)))
    seat = (xf(cr, cen((8, 12.9, 0))) + .5) * 16
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    if rnd is not None:
        r_ = seat + np.array([0, 0, rnd])
        q += model_quads("fp/grenade_launcher_round", root @ T(*((r_ - np.array([8, 12.9, 0])) / 16)))
    left = gp(FO[0] - .3, FO[1], FO[2]); lpalm = gd(1, 0, 0)
    if hand and rnd is not None:
        left = gp(r_[0] - .2, r_[1] - .7, r_[2] + 6.2); lpalm = gd(.4, 1, .3)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]) + (np.array([-.40, -1.0, .10]) - np.array([-.22, -1.10, -.30])) * reload, lpalm)
    return q


def mg(aim=0., reload=0., sprint=0., box=(0, 0, 0), hand=None, mods=0, ang=0., rc=None, hip=None, ls=None):
    GR = np.array([8, 2.0, 10.7]); SI = np.array([8, 11.5, 6.0]); HA = np.array([4.6, 3.6, -0.5])
    rc = rc or dict(a=(.0, -.40, -.70), p=0, y=55, r=25)
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    hip = hip or dict(a=(.38, -.56, -.30), y=8, p=2)
    anchor = np.array(hip["a"]); aa = np.array([.06, .02, -.78]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array(rc["a"]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.74, -.30]) - anchor) * sprint
    k = (1 - aim) * (1 - reload) * (1 - sprint)
    pitch = rc["p"] * reload - 20 * sprint + hip["p"] * k; yaw = rc["y"] * reload + 35 * sprint + hip["y"] * k; roll = rc["r"] * reload - 10 * sprint
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/minigun_frame", root) + model_quads("fp/minigun_barrels", root @ rot_about((8, 5.1, -6), "z", -ang))
    if mods & 1: q += model_quads("fp/minigun_motor", root)
    if mods & 4: q += model_quads("fp/minigun_jacket", root)
    if box is not None: q += model_quads("fp/minigun_box_big" if mods & 2 else "fp/minigun_box", root @ T(*(np.array(box) / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(HA[0] - .3, HA[1], HA[2]); lpalm = gd(1, 0, 0)
    if hand is not None:
        left = gp(hand[0] - .5, hand[1], hand[2]); lpalm = gd(1, 0, 0)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .10]), gd(-1, 0, 0))
    L0 = np.array(ls or [-.15, -1.10, .20])
    q += arm_quads(False, left, L0 + (np.array([-.50, -1.10, -.35]) - L0) * reload, lpalm)
    return q


def rr(aim=0., reload=0., sprint=0., mag=(0, 0, 0), hand=None, mods=0, lit=0):
    GR = np.array([8, 9.2, 7.4]); EY = np.array([8, 15.3, 9.8]); FO = np.array([8, 10.4, -5.0])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.42, -.66]); aa = np.array([0, 0, -.26]) + (GR - EY) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.10, -.30, -.72]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = 10 * reload - 26 * sprint; yaw = 22 * reload + 40 * sprint + 6 * (1 - aim) * (1 - reload) * (1 - sprint); roll = -30 * reload - 12 * sprint
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/rail_rifle_frame", root) + model_quads("fp/rail_rifle_rails_reinforced" if mods & 4 else "fp/rail_rifle_rails", root)
    if mods & 1: q += model_quads("fp/rail_rifle_bank2", root)
    if mods & 2: q += model_quads("fp/rail_rifle_coils", root)
    for i in range(lit): q += model_quads("fp/rail_rifle_seg", root @ T(0, 0, -2.6 * i / 16))
    if mag is not None: q += model_quads("fp/rail_rifle_mag", root @ T(*(np.array(mag) / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(FO[0], FO[1] - .4, FO[2]); lpalm = gd(0, 1, 0)
    if hand is not None:
        left = gp(hand[0], hand[1] - .4, hand[2] + .5); lpalm = gd(0, 1, .25)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]), lpalm)
    return q


def pc(aim=0., reload=0., sprint=0., cell=(0, 0, 0), hand=None, mods=0, clamp=0., glow=True, rings=0):
    GR = np.array([8, 9.6, 7.5]); SI = np.array([8, 16.6, 3.7]); FO = np.array([8, 8.6, -3.9])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.32, -.46, -.68]); aa = np.array([0, 0, -.36]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([-.02, -.32, -.85]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.46, -.30]) - anchor) * sprint
    pitch = -24 * sprint; yaw = 70 * reload + 40 * sprint + 8 * (1 - aim) * (1 - reload) * (1 - sprint); roll = 25 * reload - 12 * sprint
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    pv = cen((6.55, 14.15, 2.0))
    q = model_quads("fp/pulse_cannon_frame", root) + model_quads("fp/pulse_cannon_clamp", root @ T(*pv) @ R("z", clamp) @ T(*(-pv)))
    for bit, nm in ((1, "wide"), (2, "lens"), (4, "regulator")):
        if mods & bit: q += model_quads("fp/pulse_cannon_" + nm, root)
    if cell is not None: q += model_quads("fp/pulse_cannon_cell", root @ T(*(np.array(cell) / 16)))
    if glow: q += model_quads("fp/pulse_cannon_core", root)
    for i in range(rings): q += model_quads(f"fp/pulse_cannon_ring{2 - i}", root)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(FO[0] - .3, FO[1], FO[2])
    if hand is not None: left = gp(hand[0] - .3, hand[1], hand[2])
    ls = np.array([-.22, -1.10, -.30]) + (np.array([-.55, -1.25, -.40]) - np.array([-.22, -1.10, -.30])) * reload
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, ls, gd(1, 0, 0))
    return q


def ac(aim=0., reload=0., sprint=0., cell=(0, 0, 0), hand=None, mods=0, arc=False):
    GR = np.array([8, 9.4, 8.5]); SI = np.array([8, 15.2, 6.9]); FO = np.array([8, 10.2, -3.5])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.34, -.44, -.74]); aa = np.array([0, 0, -.30]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.10, -.30, -.68]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = 10 * reload - 26 * sprint; yaw = 22 * reload + 40 * sprint + 3 * (1 - aim) * (1 - reload) * (1 - sprint); roll = -30 * reload - 12 * sprint
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/arc_caster_frame", root)
    for bit, nm in ((1, "chain"), (2, "ionizer"), (4, "capacitor")):
        if mods & bit: q += model_quads("fp/arc_caster_" + nm, root)
    if cell is not None: q += model_quads("fp/arc_caster_cell", root @ T(*(np.array(cell) / 16)))
    if arc: q += model_quads("fp/arc_caster_arc", root) + model_quads("fp/arc_caster_coil", root)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(FO[0], FO[1] - .4, FO[2]); lpalm = gd(0, 1, 0)
    if hand is not None:
        left = gp(hand[0], hand[1] - .4, hand[2] + .5); lpalm = gd(0, 1, .25)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]), lpalm)
    return q


def kp(aim=0., reload=0., sprint=0., mag=(0, 0, 0), hand=None, mods=0, slide=0., kick=0., magtype=1):
    GR = np.array([8, 8.4, 11.9]); SU = np.array([7.4, 7.9, 11.2])
    SI = np.array([8, 15.55, 9.8]) if mods & 1 else np.array([8, 15.0, 12.4])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.34, -.38, -.66]); aa = np.array([0, -.048, -.46]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.0, -.02, -.92]) - anchor) * reload
    anchor = anchor + (np.array([.28, -.52, -.52]) - anchor) * sprint
    pitch = 8 * reload - 38 * sprint + 12 * kick; yaw = 55 * reload + 28 * sprint; roll = -45 * reload - 8 * sprint
    anchor = anchor + np.array([0, .012, .04]) * kick
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    sl = root @ T(0, 0, 2.4 * slide / 16)
    q = model_quads("fp/kinetic_pistol_frame" + ("_inercita" if mods & 4 else ""), root) + model_quads("fp/kinetic_pistol_slide", sl)
    if mods & 1: q += model_quads("fp/kinetic_pistol_optic", sl) + model_quads("fp/kinetic_pistol_optic_dot", sl)
    for bit, nm in ((4, "comp_inercita"), (8, "magwell"), (16, "seeker")):
        if mods & bit: q += model_quads("fp/kinetic_pistol_" + nm, root)
    if magtype: q += model_quads("fp/kinetic_pistol_" + ("mag_ext" if magtype == 2 else "mag"), root @ T(*(np.array(mag) / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(*SU); lp = gd(1, 0, 0)
    if hand is not None: left = gp(*hand); lp = gd(.4, 1, 0)
    q += arm_quads(True, gp(*GR), np.array([.42, -.78, .12]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.34, -.82, .02]), lp)
    return q


CBP = dict(S=.84, ARM=1., HIP=(-.26, -.12, -1.15), HIP_ROT=(0, 30, 16), AIM=(0, 0, -1.25), AIM_ROT=(0, 8, 4), DRAW=8.0,
           SPRINT=(-.20, -.55, -.80), SPRINT_ROT=(-30, 35, 40), L_SH=(-.30, -.95, .05), R_SH=(.40, -.80, .20), R_SH_DRAW=(.62, -.32, .02),
           R_REST=(.30, -.42, -.55))


def seg(root, a, b, name="fp/compound_bow_line"):
    """Tramo de cuerda de a a b (píxeles): la pieza 'line' va de z=0 a 16 en x=y=8."""
    a, b = np.array(a, float), np.array(b, float)
    d = b - a; L = np.linalg.norm(d); z = d / L
    up = np.array([0, 1, 0]) if abs(z[1]) < .9 else np.array([1, 0, 0])
    x = np.cross(up, z); x /= np.linalg.norm(x); y = np.cross(z, x)
    Rm = np.eye(4); Rm[:3, 0], Rm[:3, 1], Rm[:3, 2] = x, y, z
    S = np.eye(4); S[2, 2] = L / 16
    return model_quads(name, root @ T(*cen(a)) @ Rm @ S @ T(0, 0, .5))


def cb(draw=0., sprint=0., mods=0, arrow=True, hand=None, nock_z=None):
    P = CBP; G = np.array([8, 7.8, 4.5]); SI = np.array([8, 12.2, 1.5]) if mods & 2 else np.array([8, 11.2, 1.5])
    aim = min(1, draw * 1.6); aim = aim * aim * (3 - 2 * aim)
    sprint = sprint * (1 - aim)
    aa = np.array(P["AIM"]) + (G - SI) * P["S"] / 16
    anchor = np.array(P["HIP"]) + (aa - np.array(P["HIP"])) * aim
    anchor = anchor + (np.array(P["SPRINT"]) - anchor) * sprint
    rot = np.array(P["HIP_ROT"]) + (np.array(P["AIM_ROT"]) - np.array(P["HIP_ROT"])) * aim
    rot = rot + (np.array(P["SPRINT_ROT"]) - rot) * sprint
    S = np.eye(4); S[:3, :3] *= P["S"]
    root = T(*anchor) @ R("y", rot[1]) @ R("x", rot[0]) @ R("z", rot[2]) @ S @ T(*(-cen(G)))
    cam = np.array([8, 20.4, 6.0]); dy = -24.8; turn = 200 * draw
    q = model_quads("fp/compound_bow_frame", root)
    cname = "fp/compound_bow_cam_copper" if mods & 1 else "fp/compound_bow_cam"
    q += model_quads(cname, root @ rot_about(cam, "x", -turn))
    q += model_quads(cname, root @ T(0, dy / 16, 0) @ rot_about(cam, "x", turn))
    if mods & 2: q += model_quads("fp/compound_bow_sight", root) + model_quads("fp/compound_bow_sight_pins", root)
    if mods & 4: q += model_quads("fp/compound_bow_stabilizer", root)
    nz = 7.05 + P["DRAW"] * draw if nock_z is None else nock_z
    nock = (8, 10.2, nz)
    q += seg(root, (8, cam[1] - .2, cam[2] + 1.05), nock) + seg(root, nock, (8, cam[1] + dy + .2, cam[2] + 1.05))
    if arrow: q += model_quads("fp/compound_bow_arrow", root @ T(0, 0, (nz - 7.05) / 16))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    on = min(1, draw * 4) if hand is None else 1      # la mano va a la cuerda al empezar a tensar
    rh = (gp(9.6, 9.0, nz + 1.0) if hand is None else gp(*hand)) * on + np.array(P["R_REST"]) * (1 - on)
    q += arm_quads(False, gp(7.6, 7.8, 4.6), np.array(P["L_SH"]), gd(1, 0, 0), P.get("ARM", 1))
    rs = np.array(P["R_SH"]) + (np.array(P["R_SH_DRAW"]) - np.array(P["R_SH"])) * aim   # codo alto al tensar
    q += arm_quads(True, rh, rs, gd(-1, 0, 0), P.get("ARM", 1))
    return q


GLV = {  # como GlovesFp.java (mano derecha; la izquierda es su espejo): t, mano x, y, z, giro de la palma (0 dentro, 1 abajo)
    "JAB": [(0, .36, -.36, -.72, 0), (.35, .07, -.13, -1.05, 1), (.5, .07, -.13, -1.03, 1), (1, .36, -.36, -.72, 0)],
    "PISTON": [(0, .36, -.36, -.72, 0), (.28, .50, -.30, -.52, .3), (.45, .02, -.08, -1.15, 1), (.65, .02, -.09, -1.12, 1), (1, .36, -.36, -.72, 0)],
    "RUN": (.40, -.50, -.62), "SH": (.46, -.95, .10), "SH_HIT": (.30, -1.05, -.10)}


def gloves(kind=None, t=0., sprint=0.):
    q = []
    for right in (True, False):
        keys = GLV["PISTON" if kind == "P" else "JAB"]; k = keys[0]
        if (kind in ("R", "P")) == right and kind:
            for a, b in zip(keys, keys[1:]):
                if t <= b[0]:
                    f = smooth((t - a[0]) / (b[0] - a[0])); k = [a[i] + (b[i] - a[i]) * f for i in range(5)]
                    break
        h = np.array(k[1:4]) + (np.array(GLV["RUN"]) - np.array(k[1:4])) * sprint
        sg = 1 if right else -1
        h = h * [sg, 1, 1]; sh = (np.array(GLV["SH"]) * (1 - k[4]) + np.array(GLV["SH_HIT"]) * k[4]) * [sg, 1, 1]
        palm = np.array([-sg * (1 - k[4]), -k[4], 0]); palm = palm / np.linalg.norm(palm)
        q += arm_quads(right, h, sh, palm)
        y = h - sh; y = y / np.linalg.norm(y); x = palm * sg; x = x - y * x.dot(y); x = x / np.linalg.norm(x)
        Q = np.eye(4); Q[:3, 0], Q[:3, 1], Q[:3, 2] = x, y, np.cross(x, y)
        q += model_quads("fp/kinetic_gloves_" + ("right" if right else "left"), T(*h) @ Q @ R("x", -90) @ R("y", 180))
    return q


def gravity(aim=0., reload=0., sprint=0., back=0., t=None, p=None):
    """Como GravityShotgunFp.java."""
    GR = np.array([8, 9.4, 8.6]); SI = np.array([8, 15.7, 8.2])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.32, -.44, -.60]); aa = np.array([0, 0, -.34]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.12, -.40, -.62]) - anchor) * reload
    anchor = anchor + (np.array([.24, -.48, -.40]) - anchor) * sprint
    pitch = 14 * reload - 24 * sprint; yaw = 18 * reload + 42 * sprint + 5 * (1 - aim) * (1 - reload) * (1 - sprint); roll = -36 * reload - 14 * sprint
    if t is not None:
        kick = (t if t < 1 else math.exp(-(t - 1) * .4)) * 1.3
        pitch += 10 * kick; anchor = anchor + np.array([0, .02 * kick, .10 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/gravity_shotgun_frame", root) + model_quads("fp/gravity_shotgun_yoke", root @ T(0, 0, 2.7 * back / 16)) + model_quads("fp/gravity_shotgun_light", root)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 8.6, -4.9 + 2.7 * back); lpalm = gd(0, 1, 0)
    if p is not None:
        pouch, below, inport, intube = np.array([-5., -7, 4]), np.array([0, -3.2, 0]), np.array([0, -1.3, 0]), np.array([0, -.6, -1.6])
        off = pouch + (below - pouch) * smooth(p / .4) if p < .4 else below + (inport - below) * smooth((p - .4) / .18) if p < .58 else inport + (intube - inport) * smooth((p - .58) / .22)
        q += model_quads("fp/gravity_shotgun_shell", root @ T(*(off / 16)))
        left = gp(8 + off[0], 11.2 + off[1], 6.6 + off[2]); lpalm = gd(0, 1, .3)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, 0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.24, -1.12, -.30]), lpalm)
    return q


def antimatter(aim=0., reload=0., sprint=0., back=0., hob=0., t=None, p=None, cage=True, core=True):
    """Como AntimatterRifleFp.java."""
    GR = np.array([8, 9.4, 10.0]); SI = np.array([8, 16.6, 10.6]); C = np.array([8, 12.65, 3.35]); KN = np.array([11.4, 12.55, 8.0 + 2.4 * back])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.32, -.42, -.50]); aa = np.array([0, 0, -.26]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.25, -.26, -.95]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = 10 * reload - 24 * sprint + 2 * hob * (1 - reload); yaw = -65 * reload + 42 * sprint; roll = -20 * reload - 14 * sprint + 7 * hob * (1 - reload)
    if t is not None:
        kick = (t if t < 1 else math.exp(-(t - 1) * .32)) * 1.3
        pitch += 7 * kick; anchor = anchor + np.array([0, .012 * kick, .08 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/antimatter_rifle_frame", root) + model_quads("fp/antimatter_rifle_bolt", root @ T(0, 0, 2.4 * back / 16))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    right = gp(*GR) + (gp(*KN) - gp(*GR)) * hob; rpalm = gd(-1, 0, 0) * (1 - hob) + gd(-.3, .2, -1) * hob
    off = np.zeros(3)
    if p is not None:
        pouch, beside = np.array([6.5, -7.5, 6.0]), np.array([3.4, 0, 0])
        off = pouch + (beside - pouch) * smooth((p - .1) / .4) if p < .5 else beside * (1 - smooth((p - .52) / .24))
        hold = gp(*(C + off + np.array([1.5, -1.2, 1.0]))); right = hold + (gp(*KN) - hold) * smooth((p - .78) / .2); rpalm = gd(-.4, 1, 0)
    if cage: q += model_quads("fp/antimatter_rifle_ampoule", root @ T(*(off / 16)))
    if core: q += model_quads("fp/antimatter_rifle_core", root @ T(*(off / 16)))
    q += arm_quads(True, right, np.array([.52, -1.10, 0]) + np.array([.48, -.1, -.3]) * max(reload, .7 * hob), rpalm / np.linalg.norm(rpalm))
    q += arm_quads(False, gp(8, 10.1, -4.5), np.array([-.22, -1.10, -.30]), gd(0, 1, 0))
    return q


def void(aim=0., reload=0., sprint=0., lift=0., sink=0., p=None):
    """Como VoidEmitterFp.java."""
    GR = np.array([8, 9.6, 8.4]); FO = np.array([8, 8.6, -2.4]); CAP = np.array([4.7, 12.4, 5.5])
    aim *= 1 - reload; sprint *= (1 - aim) * (1 - reload)
    anchor = np.array([.36, -.60, -.62]); anchor = anchor + (np.array([0, 0, -.62]) + (GR - np.array([8, 18.75, 8.4])) / 16 - anchor) * aim
    anchor = anchor + (np.array([.10, -.36, -1.20]) - anchor) * reload
    anchor = anchor + (np.array([.24, -.62, -.40]) - anchor) * sprint + np.array([-.08, .14, -.05]) * lift
    pitch = -24 * sprint + 5 * lift; yaw = 66 * reload + 40 * sprint + 3 * (1 - aim) * (1 - reload) * (1 - sprint) * (1 - lift); roll = 22 * reload - 12 * sprint
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    out, pouch = np.array([-1.6, .5, 0]), np.array([-2.0, -7.5, 4.0]); off = np.zeros(3); hand = FO
    if p is not None:
        off = out * smooth((p - .14) / .14) if p < .28 else pouch + (out - pouch) * smooth((p - .38) / .18) if p < .56 else out * (1 - smooth((p - .56) / .12))
        hand = CAP + off
    q = model_quads("fp/void_emitter_frame", root) + model_quads("fp/void_emitter_crystal", root @ T(0, 0, sink / 16)) + model_quads("fp/void_emitter_light", root)
    q += model_quads("fp/void_emitter_capsule", root @ T(*(off / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, 0]), gd(-1, 0, 0))
    q += arm_quads(False, gp(hand[0] - .3, hand[1], hand[2]), np.array([-.22, -1.10, -.30]) + (np.array([-.33, -.15, -.10])) * reload, gd(1, 0, 0))
    return q


def singularity(aim=0., reload=0., sprint=0., t=None, p=None, orb=True):
    """Como SingularityRifleFp.java."""
    GR = np.array([8, 9.3, 9.6]); FO = np.array([8, 8.5, -4.6]); OR = np.array([8, 12.4, 2.6]); SI = np.array([8, 16.8, 8.5])
    aim *= 1 - reload; sprint *= (1 - aim) * (1 - reload)
    anchor = np.array([.42, -.50, -.92]); anchor = anchor + (np.array([0, 0, -.36]) + (GR - SI) / 16 - anchor) * aim
    anchor = anchor + (np.array([.14, -.38, -1.00]) - anchor) * reload
    anchor = anchor + (np.array([.26, -.56, -.66]) - anchor) * sprint
    pitch = 4 * reload - 24 * sprint; yaw = 58 * reload + 42 * sprint + 3 * (1 - aim) * (1 - reload) * (1 - sprint); roll = 16 * reload - 12 * sprint
    off = np.zeros(3); hand = None
    if t is not None:
        kick = math.exp(-max(0, t - 2) * .3) if t >= 2 else 0
        pitch += 6 * kick; anchor = anchor + np.array([0, .01, .11]) * kick
        off = np.array([0, 0, -16.5]) * (min(1, t / 3) ** 2); orb = t < 3
    if p is not None:
        pouch, beside = np.array([-4.5, -8.0, 3.5]), np.array([-3.6, 0, 0])
        off = pouch + (beside - pouch) * smooth((p - .12) / .38) if p < .5 else beside * (1 - smooth((p - .54) / .2))
        hand = OR + off + np.array([-1.2, -1.5, 0])
        if p < .12: hand = FO + (hand - FO) * smooth(p / .12)
        if p > .76: hand = hand + (FO - hand) * smooth((p - .78) / .2)
        orb = p > .12
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/singularity_rifle_frame", root)
    for i in range(4): q += model_quads(f"fp/singularity_rifle_ring{i}", root)
    if orb: q += model_quads("fp/singularity_rifle_orb", root @ T(*(off / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, 0]), gd(-1, 0, 0))
    q += arm_quads(False, gp(*(FO if hand is None else hand)), np.array([-.24, -1.12, -.30]) + np.array([-.31, -.13, -.10]) * reload, gd(0, 1, 0) if hand is None else gd(.6, 1, 0))
    return q


def heavy(aim=0., reload=0., sprint=0., open_=0., t=None, p=None, loaded=True):
    """Como HeavyLauncherFp.java."""
    GR = np.array([8, 7.2, 8.6]); FO = np.array([8, 7.6, -5.0]); SI = np.array([8, 21.6, 8.6])
    aim *= 1 - reload; sprint *= (1 - aim) * (1 - reload)
    anchor = np.array([.50, -.84, -.98]); anchor = anchor + (np.array([0, 0, -.62]) + (GR - SI) / 16 - anchor) * aim
    anchor = anchor + (np.array([.34, -.66, -1.50]) - anchor) * reload
    anchor = anchor + (np.array([.34, -.94, -.80]) - anchor) * sprint
    pitch = 6 * reload - 20 * sprint; yaw = 50 * reload + 30 * sprint + 3 * (1 - aim) * (1 - reload) * (1 - sprint); roll = 8 * reload - 8 * sprint
    if t is not None:
        kick = math.exp(-t * .18); pitch += 9 * kick; anchor = anchor + np.array([0, .02, .2]) * kick; loaded = False
    off = np.zeros(3); hand = FO; cap = 0.
    if p is not None:
        cap = smooth(p / .14) * (1 - smooth((p - .84) / .12))
        pouch, behind = np.array([-3, -15, 20.0]), np.array([0, 0, 20.5])
        off = pouch + (behind - pouch) * smooth((p - .16) / .3) if p < .5 else behind * (1 - smooth((p - .5) / .28))
        push = np.array([8, 11.4, 2.0]) + off
        hand = FO + (push - FO) * smooth(p / .16) if p < .16 else push if p < .78 else push + (FO - push) * smooth((p - .8) / .18)
        loaded = p > .16
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/heavy_launcher_frame", root) + model_quads("fp/heavy_launcher_light", root)
    q += model_quads("fp/heavy_launcher_door_l", root @ rot_about((4, 13, -10.4), "y", 100 * open_)) + model_quads("fp/heavy_launcher_door_r", root @ rot_about((12, 13, -10.4), "y", -100 * open_))
    q += model_quads("fp/heavy_launcher_cap", root @ rot_about((8, 9, 12), "x", 105 * cap))
    if loaded: q += model_quads("fp/heavy_launcher_missile", root @ T(*(off / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    q += arm_quads(True, gp(*GR), np.array([.56, -1.35, 0]), gd(-1, 0, 0))
    q += arm_quads(False, gp(*hand), np.array([-.24, -1.25, -.30]), gd(0, 1, 0))
    return q


CLAW = {  # como DredgerClawFp.java: t, mano x, y, z, cierre
    "HIT": [(0, .52, -.62, -.72, .25), (.22, .60, -.66, -.60, -.1), (.42, .16, -.34, -1.02, .1), (.55, .12, -.36, -1.05, 1), (.7, .14, -.38, -1.0, 1), (1, .52, -.62, -.72, .25)],
    "THROW": [(0, .40, -.52, -.62, .55), (.3, .34, -.36, -1.12, -.4), (.6, .36, -.42, -1.0, -.4), (1, .52, -.62, -.72, .25)],
    "HELD": (0, .40, -.52, -.62, .55), "RUN": (0, .54, -.78, -.60, .25)}


def claw(keys="HIT", t=0.):
    ks = CLAW[keys]
    k = ks if not isinstance(ks, list) else ks[0]
    if isinstance(ks, list):
        for a, b in zip(ks, ks[1:]):
            if t <= b[0]:
                f = smooth((t - a[0]) / (b[0] - a[0])); k = [a[i] + (b[i] - a[i]) * f for i in range(5)]
                break
    h, sh, palm = np.array(k[1:4]), np.array((.62, -1.15, .25)), np.array((-1., 0, 0))
    q = arm_quads(True, h, sh, palm)
    y = h - sh; y = y / np.linalg.norm(y); x = palm - y * palm.dot(y); x = x / np.linalg.norm(x)
    Q = np.eye(4); Q[:3, 0], Q[:3, 1], Q[:3, 2] = x, y, np.cross(x, y)
    M = T(*h) @ Q @ R("x", -90) @ R("y", 180)
    q += model_quads("fp/dredger_claw_body", M)
    for n, py, s in (("top", 10.1, -1), ("low_right", 5.9, 1), ("low_left", 5.9, 1)):
        q += model_quads("fp/dredger_claw_" + n, M @ rot_about((8, py, 4.4), "x", s * 38 * k[4]))
    return q


MELEE = {  # mismos fotogramas que MeleeFp.java: t, mano x, y, z, cabeceo, guiñada, alabeo
    "slash": [(0, 0.4, -0.46, -0.62, -40, 10, 25), (0.14, 0.42, -0.24, -0.62, -5, -5, -35), (0.28, 0.24, -0.4, -0.8, -80, 0, 45), (0.42, -0.04, -0.62, -0.7, 40, 0, 125), (1, 0.4, -0.46, -0.62, -40, 10, 25)],
    "wave": [(0, 0.4, -0.46, -0.62, -40, 10, 25), (0.16, 0.36, -0.34, -0.72, 0, 25, -55), (0.5, -0.14, -0.34, -0.72, 0, 155, -55), (1, 0.4, -0.46, -0.62, -40, 10, 25)],
    "pike": [(0, .46, -.44, -.62, -78, 13, 0), (.25, .33, -.315, -1.19, -78, 13, 0), (.4, .33, -.315, -1.19, -78, 13, 0), (.75, .51, -.49, -.41, -78, 13, 0), (1, .46, -.44, -.62, -78, 13, 0)],
    "pike_run": [(0, .46, -.50, -.60, -22, 20, 12), (1, .46, -.50, -.60, -22, 20, 12)],
    "hammer": [(0, 0.42, -0.62, -0.85, -35, 15, 18), (0.24, 0.36, -0.22, -0.5, 55, 5, 6), (0.5, 0.14, -0.6, -0.9, -100, 5, 4), (1, 0.42, -0.62, -0.85, -35, 15, 18)],
}


def melee(model, style, t=0., hammer=False, grip_y=2.6):
    keys = MELEE[style]
    k = keys[-1]
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]:
            f = (t - a[0]) / max(1e-4, b[0] - a[0]); f = f * f * (3 - 2 * f)
            k = [a[i] + (b[i] - a[i]) * f for i in range(7)]
            break
    pike = style.startswith("pike")
    G = (8, 3.2, 8) if hammer else (8, grip_y, 8)
    root = T(k[1], k[2], k[3]) @ R("y", k[5]) @ R("x", k[4]) @ R("z", k[6]) @ T(*(-cen(G)))
    up = rot_about((8, 8, 8), "y", 90) if hammer else rot_about((8, 8, 8), "y", -90) @ rot_about((8, 8, 8), "z", 45)
    if pike: up = np.eye(4)
    q = model_quads(model, root @ up)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    q += arm_quads(True, np.array(k[1:4]), np.array([.42, -.80, .12]), gd(-1, 0, 0))
    if hammer: q += arm_quads(False, gp(8, 7.6, 8), np.array([-.34, -.82, .02]), gd(1, 0, 0))
    return q


SHIELD = {"rest": (-.50, -.50, -.66, 0, 38, 8), "guard": (-.25, -.36, -.62, 0, 6, 0)}                 # como ShieldFp.java


def shield(pose, push=0., needle=0.):
    k = SHIELD[pose]; hand = np.array([k[0], k[1], k[2] - .1 * push])
    root = T(*hand) @ R("y", k[4]) @ R("x", k[3]) @ R("z", k[5]) @ np.diag([.5, .5, .5, 1]) @ T(0, 0, -(13.1 / 16 - .5))
    q = model_quads("fp/hydraulic_shield_frame", root) + model_quads("fp/hydraulic_shield_plate", root @ T(0, 0, -3.7 * push / 16))
    q += model_quads("fp/hydraulic_shield_needle", root @ rot_about((8, 17.3, 13), "z", 55 * (1 - 2 * needle)))
    return q + arm_quads(False, hand, np.array([-.42, -.80, .12]), root[:3, :3] @ np.array([1., 0, 0]))


TOOLS = {  # como PoweredToolFp.java: agarre, palma dcha., mano izq., palma izq., tapa, cadera, giro
    "chainsaw": ((8, 10.85, 14.5), (0, -1, 0), (3.85, 13.2, 5.2), (1, 0, 0), (8.1, 15.8, 9.1), (.38, -.42, -.85), (2, 8, -8)),
    "combustion_drill": ((8, 9.6, 12.1), (-1, 0, 0), (4.5, 14.0, 3.1), (1, 0, 0), (5.4, 8.6, 7.3), (.36, -.50, -.80), (2, 8, 0)),
    "thermal_lance": ((8, 9.4, 12.4), (-1, 0, 0), (8, 8.3, -1.6), (0, 1, 0), (5.4, 7.6, 6.5), (.30, -.40, -.90), (1, 8, 0)),
}


def tool(name, reload=0., aim=0., sprint=0., hand=None, item=None, tilt=0.):
    G, rp, F, lp, cap, hip, hrot = TOOLS[name]
    SC = {"combustion_drill": .68, "thermal_lance": .8}.get(name, 1)
    G = np.array(G); aa = np.array([0, -.02, -.75]) + (G - np.array([8, 19.8, 10])) * SC / 16
    anchor = np.array(hip) + (aa - np.array(hip)) * aim
    anchor = anchor + (np.array([.10, -.30, -.95]) - anchor) * reload
    anchor = anchor + (np.array([.26, -.55, -.45]) - anchor) * sprint
    rot = np.array(hrot) * (1 - aim)
    rot = rot + (np.array([8, 45, 20]) - rot) * reload
    rot = rot + (np.array([-25, 35, -10]) - rot) * sprint
    root = T(*anchor) @ R("y", rot[1]) @ R("x", rot[0]) @ R("z", rot[2]) @ np.diag([SC, SC, SC, 1]) @ T(*(-cen(G)))
    q = model_quads(name, root)
    if item is not None:
        if name == "thermal_lance":
            pass                                   # la célula es un dibujo plano: la vista previa no lo pinta
        else:
            q += model_quads("fuel_canister", root @ T((item[0] - 8) / 16, (item[1] - 6) / 16, (item[2] - 8) / 16) @ rot_about((8, 6, 8), "z", -75 * tilt))
        hand = (item[0] - .8, item[1], item[2])
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(*F) if hand is None else gp(*hand)
    ls = np.array([-.34, -.82, .02]) + (np.array([-.50, -1.0, -.20]) - np.array([-.34, -.82, .02])) * reload
    q += arm_quads(True, gp(*G), np.array([.42, -.80, .12]), gd(*rp))
    q += arm_quads(False, left, ls, gd(*lp) if hand is None else gd(1, 0, 0))
    return q


GR = {"IDLE": (.36, -.46, -.66, 15, 10, 0), "READY": (.16, -.44, -.80, 15, 25, 0), "WIND": (.36, -.28, -.58, 22, 10, -15),
      "REL": (.22, -.30, -1.0, -40, 5, 0)}   # como GrenadeFp.java


def gren(name="grenade", pose="IDLE", reach=0., pull=0., body=True):
    k = GR[pose]; G = np.array([8, 1.6, 8]); RG = np.array([5.8, 8.7, 8])
    root = T(*k[:3]) @ R("y", k[4]) @ R("x", k[3]) @ R("z", k[5]) @ T(*(-cen(G)))
    q = model_quads(f"fp/{name}_body", root) if body else []
    ring_at = xf(root, cen(RG))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    q += arm_quads(True, np.array(k[:3]), np.array([.42, -.80, .12]), gd(-1, 0, 0))
    if pull == 0 and body:
        q += model_quads(f"fp/{name}_ring", root)
    if reach > 0:
        out, aim = np.array([-.45, -1.05, -.45]), np.array([-.30, -.36, -.88])
        left = out + (ring_at - out) * reach; left = left + (aim - left) * pull
        if pull > 0:
            q += model_quads(f"fp/{name}_ring", T(left[0] + .02, left[1] - .03, left[2]) @ R("z", -70) @ T(*(-cen(RG))))
        q += arm_quads(False, left, np.array([-.34, -.82, .02]), np.array([1, 0, -.3]) / np.linalg.norm([1, 0, -.3]))
    return q


def pump(aim=0., reload=0., sprint=0., pumpv=0., t=None, p=None, mods=0, ammo=3):
    GR = np.array([8, 11.0, 11.2]); SI = np.array([8, 14.1, 6.0])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.36, -.34]); aa = np.array([0, -.006, -.44]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.12, -.40, -.46]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = 14 * reload - 24 * sprint - 3 * pumpv * (1 - aim); yaw = 16 * reload + 42 * sprint
    roll = -38 * reload - 14 * sprint + 4 * pumpv
    if t is not None and t < 16:
        kick = (t if t < 1 else math.exp(-(t - 1) * .42)) * 1.3
        pitch += 11 * kick; anchor = anchor + np.array([0, .02 * kick, .09 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/pump_shotgun_frame", root) + model_quads("fp/pump_shotgun_barrel_short" if mods & 2 else "fp/pump_shotgun_barrel_long", root)
    if mods & 4: q += model_quads("fp/pump_shotgun_loader", root)
    q += model_quads("fp/pump_shotgun_pump", root @ T(0, 0, 2.5 * pumpv / 16))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 11.0, -2.4 + 2.5 * pumpv); lpalm = gd(0, 1, 0)
    if p is not None:
        SC = np.array([8, 13, 4.9])
        pouch = np.array([-1.22, -.5, -1.55 + 1.2 * (ammo % 4)]) if mods & 4 else np.array([-5.0, -7.0, 4.0])
        below = np.array([0, -2.7, .3]); inport = np.array([0, -1.25, .3]); intube = np.array([0, -1.25, -2.4])
        if p < .4: off = pouch + (below - pouch) * smooth(p / .4)
        elif p < .58: off = below + (inport - below) * smooth((p - .4) / .18)
        elif p < .8: off = inport + (intube - inport) * smooth((p - .58) / .22)
        else: off = intube + (pouch - intube) * smooth((p - .8) / .2)
        if p < .8: q += model_quads("fp/pump_shotgun_shell", root @ T(*(off / 16)))
        c = SC + off; left = gp(c[0], c[1] - 1.0, c[2] + 1.6); lpalm = gd(0, 1, .3)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]), lpalm)
    return q


def semi(aim=0., reload=0., sprint=0., handle=0., t=None, mag=(0, 0, 0), hand=None, over=False, mods=0):
    GR = np.array([8, 10.9, 11.0]); SI = np.array([8, 15.3, 7.6]) if mods & 1 else np.array([8, 14.3, 7.75])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.36, -.34]); aa = (np.array([0, 0, -.20]) if mods & 1 else np.array([0, 0, -.26])) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.10, -.30, -.52]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = 12 * reload - 24 * sprint; yaw = 24 * reload + 42 * sprint; roll = -32 * reload - 14 * sprint
    if t is not None and t < 14:
        kick = (t if t < 1 else math.exp(-(t - 1) * .5)) * 1.3
        pitch += 7 * kick; anchor = anchor + np.array([0, .012 * kick, .06 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/semi_rifle_frame", root) + model_quads("fp/semi_rifle_barrel_heavy" if mods & 4 else "fp/semi_rifle_barrel", root)
    if mods & 1: q += model_quads("fp/semi_rifle_scope", root)
    q += model_quads("fp/semi_rifle_handle_polished" if mods & 2 else "fp/semi_rifle_handle", root @ T(0, 0, 2.6 * handle / 16))
    if mag is not None: q += model_quads("fp/semi_rifle_mag", root @ T(*(np.array(mag) / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 11.2, -4.0); lpalm = gd(0, 1, 0)
    if hand is not None:
        left = gp(hand[0], hand[1] - .4, hand[2] + .5); lpalm = gd(.4, -1, 0) if over else gd(0, 1, .25)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]), lpalm)
    return q


def smg(aim=0., reload=0., sprint=0., cock=0., t=None, mag=(0, 0, 0), hand=None, oncock=False, mods=0):
    GR = np.array([8, 10.0, 6.2]); SI = np.array([8, 14.75, 7.45])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.36, -.54]); aa = np.array([0, 0, -.32]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.10, -.32, -.62]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.40, -.34]) - anchor) * sprint
    pitch = 10 * reload - 26 * sprint; yaw = 22 * reload + 40 * sprint; roll = -30 * reload - 12 * sprint
    if t is not None and t < 8:
        kick = (t * 2 if t < .5 else math.exp(-(t - .5) * .9)) * 1.0
        pitch += 3.2 * kick; anchor = anchor + np.array([0, .006 * kick, .045 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/kinetic_smg_frame", root) + model_quads("fp/kinetic_smg_barrel_supp" if mods & 1 else "fp/kinetic_smg_barrel", root)
    if mods & 4: q += model_quads("fp/kinetic_smg_foregrip", root)
    q += model_quads("fp/kinetic_smg_cock", root @ T(0, 0, 2.4 * cock / 16))
    if mag is not None: q += model_quads("fp/kinetic_smg_drum" if mods & 2 else "fp/kinetic_smg_mag", root @ T(*(np.array(mag) / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 9.6, -3.5) if mods & 4 else gp(8, 11.4, -3.0); lpalm = gd(1, 0, 0) if mods & 4 else gd(0, 1, 0)
    if hand is not None:
        left = gp(*hand) if oncock else gp(hand[0], hand[1] - .4, hand[2] + .5); lpalm = gd(1, -.3, 0) if oncock else gd(0, 1, .25)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]), lpalm)
    return q


def rocket(aim=0., reload=0., sprint=0., t=None, p=None, mods=0, ammo=1):
    GR = np.array([8, 10.0, 7.0]); SI = np.array([8, 14.55, 7.4])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.30, -.36]); aa = np.array([0, 0, -.26]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.66, -.40, -.78]) - anchor) * reload
    anchor = anchor + (np.array([.24, -.46, -.30]) - anchor) * sprint
    pitch = 8 * reload - 22 * sprint; yaw = 64 * reload + 38 * sprint; roll = 4 * reload - 12 * sprint
    if t is not None and t < 20:
        kick = (t if t < 1 else math.exp(-(t - 1) * .3)) * 1.3
        pitch += 7 * kick; anchor = anchor + np.array([0, .025 * kick, .05 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/rocket_launcher_frame", root)
    if mods & 1: q += model_quads("fp/rocket_launcher_twin", root)
    if mods & 2: q += model_quads("fp/rocket_launcher_tray", root)
    if mods & 4: q += model_quads("fp/rocket_launcher_tracker", root)
    if ammo >= 1 and p is None: q += model_quads("fp/rocket_launcher_rocket", root)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 9.8, -.2); lpalm = gd(1, 0, 0)
    if p is not None:
        pouch = np.array([0, -2.9, 28.05]) if mods & 2 else np.array([-6.0, -8.0, 9.0])
        front = np.array([0, 0, -6.5]); seat = np.zeros(3)
        if p < .45: off = pouch + (front - pouch) * smooth(p / .45)
        else: off = front + (seat - front) * smooth((p - .45) / .37)
        q += model_quads("fp/rocket_launcher_rocket", root @ T(*(off / 16)))
        c = np.array([8, 12.8, -10.9]) + off; left = gp(c[0] - .3, c[1] - 1.2, c[2] + 2.6); lpalm = gd(.7, .7, 0)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]) + (np.array([.12, -1.25, -.55]) - np.array([-.22, -1.10, -.30])) * reload, lpalm)
    return q


def harpoon(aim=0., reload=0., sprint=0., t=None, p=None, ammo=1, reel_on=False):
    GR = np.array([8, 10.0, 7.0]); SI = np.array([8, 14.6, 6.2])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.34, -.42]); aa = np.array([0, -.01, -.36]) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.66, -.40, -.78]) - anchor) * reload
    anchor = anchor + (np.array([.24, -.46, -.36]) - anchor) * sprint
    pitch = 8 * reload - 22 * sprint; yaw = 64 * reload + 38 * sprint; roll = 4 * reload - 12 * sprint
    if t is not None and t < 20:
        kick = (t if t < 1 else math.exp(-(t - 1) * .5)) * 1.3
        pitch += 4 * kick; anchor = anchor + np.array([0, .008 * kick, .06 * kick])
    yaw += 5 * (1 - aim) * (1 - reload) * (1 - sprint)
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/harpoon_gun_frame", root)
    if ammo >= 1 and (p is None): q += model_quads("fp/harpoon_gun_bolt", root)
    if reel_on: q += model_quads("fp/harpoon_gun_reel", root) + model_quads("fp/harpoon_gun_drum", root)
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 9.5, -1.8); lpalm = gd(1, 0, 0)
    if p is not None:
        pouch = np.array([-6.0, -8.0, 2.0]); front = np.array([0, 0, -7.2]); seat = np.zeros(3)
        off = pouch + (front - pouch) * smooth(p / .45) if p < .45 else front + (seat - front) * smooth((p - .45) / .37)
        q += model_quads("fp/harpoon_gun_bolt", root @ T(*(off / 16)))
        c = np.array([8, 12.8, -6.0]) + off; left = gp(c[0] - .3, c[1] - .9, min(c[2], -7.6)); lpalm = gd(.7, .7, 0)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]) + (np.array([.12, -1.25, -.55]) - np.array([-.22, -1.10, -.30])) * reload, lpalm)
    return q


def assault(aim=0., reload=0., sprint=0., t=None, mag=(0, 0, 0), hand=None, oncatch=False, mods=0):
    GR = np.array([8, 9.6, 7.6]); SI = np.array([8, 15.6, .78]) if mods & 1 else np.array([8, 14.95, 6.6])
    sprint = sprint * (1 - aim) * (1 - reload); aim *= 1 - reload
    anchor = np.array([.30, -.36, -.40]); aa = (np.array([0, 0, -.40]) if mods & 1 else np.array([0, 0, -.28])) + (GR - SI) / 16
    anchor = anchor + (aa - anchor) * aim
    anchor = anchor + (np.array([.10, -.30, -.56]) - anchor) * reload
    anchor = anchor + (np.array([.22, -.44, -.30]) - anchor) * sprint
    pitch = 10 * reload - 26 * sprint; yaw = 22 * reload + 40 * sprint; roll = -30 * reload - 12 * sprint
    if t is not None and t < 8:
        kick = (t * 2 if t < .5 else math.exp(-(t - .5) * .9))
        pitch += 2.6 * kick; anchor = anchor + np.array([0, .006 * kick, .045 * kick])
    root = T(*anchor) @ R("y", yaw) @ R("x", pitch) @ R("z", roll) @ T(*(-cen(GR)))
    q = model_quads("fp/assault_rifle_frame", root) + model_quads("fp/assault_rifle_barrel_comp" if mods & 2 else "fp/assault_rifle_barrel", root)
    if mods & 1: q += model_quads("fp/assault_rifle_holo", root)
    if mag is not None: q += model_quads("fp/assault_rifle_dual" if mods & 4 else "fp/assault_rifle_mag", root @ T(*(np.array(mag) / 16)))
    gp = lambda x, y, z: xf(root, cen((x, y, z)))
    gd = lambda x, y, z: (lambda v: v / np.linalg.norm(v))(root[:3, :3] @ np.array([x, y, z], float))
    left = gp(8, 11.9, -5.0); lpalm = gd(0, 1, 0)
    if hand is not None:
        left = gp(*hand) if oncatch else gp(hand[0], hand[1] - .4, hand[2] + .5); lpalm = gd(1, -.3, 0) if oncatch else gd(0, 1, .25)
    q += arm_quads(True, gp(*GR), np.array([.52, -1.10, .0]), gd(-1, 0, 0))
    q += arm_quads(False, left, np.array([-.22, -1.10, -.30]), lpalm)
    return q


if __name__ == "__main__":
    shots = [("cadera", revolver()), ("apuntando", revolver(aim=1)), ("disparo t=1", revolver(t=1)),
             ("disparo apuntando t=1", revolver(aim=1, t=1)), ("corriendo", revolver(sprint=1)),
             ("recarga: abriendo", revolver(reload=.6, open_=.5)), ("recarga: trae bala p=.3", revolver(reload=1, open_=1, p=.3)),
             ("recarga: mete bala p=.6", revolver(reload=1, open_=1, p=.6)), ("recarga: dentro p=.85", revolver(reload=1, open_=1, p=.85))]
    import sys
    if len(sys.argv) > 1 and sys.argv[1] == "assault":
        MG = np.array([8, 7.8, 1.2])
        shots = [("cadera", assault()), ("apuntando", assault(aim=1)), ("apuntando holo", assault(aim=1, mods=1)),
                 ("rafaga t=.5", assault(t=.5)), ("modulos", assault(mods=7)), ("recarga: saca", assault(reload=1, mag=(0, -3.4, .4), hand=MG + [0, -3.4, .4])),
                 ("recarga: cinturon", assault(reload=1, mag=(-3.5, -5, 6), hand=MG + [-3.5, -5, 6])), ("recarga: mete (dobles)", assault(reload=1, mag=(0, -1, .1), hand=MG + [0, -1, .1], mods=4)),
                 ("recarga: reten", assault(reload=1, hand=np.array([7.0, 11.65, 3.7]), oncatch=True))]
    if len(sys.argv) > 1 and sys.argv[1] == "harpoon":
        shots = [("cadera", harpoon()), ("apuntando", harpoon(aim=1)), ("disparo t=1", harpoon(t=1, ammo=0)), ("corriendo", harpoon(sprint=1)),
                 ("recarga p=.2", harpoon(reload=1, p=.2)), ("recarga p=.45", harpoon(reload=1, p=.45)), ("recarga p=.7", harpoon(reload=1, p=.7))]
    if len(sys.argv) > 1 and sys.argv[1] == "harpoon_reel":
        shots = [("cadera", harpoon(reel_on=True)), ("apuntando", harpoon(aim=1, reel_on=True)), ("disparado", harpoon(t=1, reel_on=True, ammo=0)),
                 ("recarga p=.45", harpoon(reload=1, p=.45, reel_on=True)), ("recarga p=.7", harpoon(reload=1, p=.7, reel_on=True))]
    if len(sys.argv) > 1 and sys.argv[1] == "rocket":
        shots = [("cadera", rocket()), ("apuntando", rocket(aim=1)), ("modulos", rocket(mods=7)),
                 ("disparo t=1", rocket(t=1, ammo=0)), ("corriendo", rocket(sprint=1)), ("recarga p=.2", rocket(reload=1, p=.2)),
                 ("recarga p=.5", rocket(reload=1, p=.5)), ("recarga p=.75", rocket(reload=1, p=.75)), ("recarga bandeja p=.25", rocket(reload=1, p=.25, mods=2))]
    if len(sys.argv) > 1 and sys.argv[1] == "smg":
        MG = np.array([8, 8.2, 1.4])
        shots = [("cadera", smg()), ("apuntando", smg(aim=1)), ("empunadura+silenc.+tambor", smg(mods=7)),
                 ("rafaga t=.5", smg(t=.5)), ("corriendo", smg(sprint=1)), ("recarga: saca", smg(reload=1, mag=(0, -3.4, .4), hand=MG + [0, -3.4, .4])),
                 ("recarga: cinturon", smg(reload=1, mag=(-3.5, -5, 6), hand=MG + [-3.5, -5, 6])), ("recarga: mete (tambor)", smg(reload=1, mag=(0, -1, .1), hand=MG + [0, -1, .1], mods=2)),
                 ("recarga: palanca", smg(reload=1, cock=1, hand=np.array([6.3, 14.15, -0.6]), oncock=True))]
    if len(sys.argv) > 1 and sys.argv[1] == "semi":
        MG = np.array([8, 8.6, 4.0])
        shots = [("cadera", semi()), ("apuntando", semi(aim=1)), ("apuntando con mira", semi(aim=.85, mods=1)),
                 ("disparo t=.6", semi(t=.6, handle=1)), ("corriendo", semi(sprint=1)), ("recarga: saca", semi(reload=1, mag=(0, -3.6, .6), hand=MG + [0, -3.6, .6])),
                 ("recarga: cinturon", semi(reload=1, mag=(-3.5, -6, 6), hand=MG + [-3.5, -6, 6])), ("recarga: mete", semi(reload=1, mag=(0, -1, .2), hand=MG + [0, -1, .2])),
                 ("recarga: palanca", semi(reload=1, handle=1, hand=np.array([9.6, 13.3, 7.55]), over=True, mods=6))]
    if len(sys.argv) > 1 and sys.argv[1] == "pump":
        shots = [("cadera", pump()), ("apuntando", pump(aim=1)), ("disparo t=1", pump(t=1)),
                 ("corredera atras", pump(pumpv=1)), ("corriendo", pump(sprint=1)), ("recortada+portac.", pump(mods=7)),
                 ("recarga p=.2", pump(reload=1, p=.2)), ("recarga p=.5", pump(reload=1, p=.5)), ("recarga p=.7 portac.", pump(reload=1, p=.7, mods=4))]
    if len(sys.argv) > 1 and sys.argv[1] == "rifle":
        shots = [("cadera", rifle()), ("apuntando", rifle(aim=1)), ("apuntando con mira", rifle(aim=.85, mods=1)),
                 ("disparo t=1", rifle(t=1)), ("cerrojo arriba", rifle(lift=1, hob=1)), ("cerrojo atras", rifle(lift=1, back=1, hob=1)),
                 ("corriendo", rifle(sprint=1)), ("recarga p=.3", rifle(reload=1, lift=1, back=1, p=.3)), ("recarga p=.6", rifle(reload=1, lift=1, back=1, p=.6, mods=7))]
    if len(sys.argv) > 1 and sys.argv[1] == "snr":
        shots = []
        for cfg in (dict(a=(.18, -.30, -.85), p=12, y=-55, r=-20, sh=(.9, -1.2, -.1)),
                    dict(a=(.25, -.26, -.95), p=10, y=-65, r=-20, sh=(1.0, -1.2, -.3)),
                    dict(a=(.12, -.34, -.90), p=16, y=-50, r=-28, sh=(.9, -1.25, -.2))):
            SNR.update(cfg)
            for pp in (.3, .6):
                shots.append((str(cfg["y"]) + "/" + str(cfg["r"]) + " p=" + str(pp), sniper(reload=1, lift=1, back=1, p=pp)))
            shots.append(("cerrojo", sniper(reload=1, lift=1, back=1)))
    if len(sys.argv) > 1 and sys.argv[1] == "mg":
        BG = np.array([3.2, 1.8, 3.0])
        shots = [("cadera", mg()), ("apuntando", mg(aim=1)), ("modulos", mg(mods=7, ang=25)),
                 ("cierre", mg(reload=1, hand=[5.9, 1.5, 1.4])), ("trae otra", mg(reload=1, box=(-1, -5, 3), hand=BG + [-1, -5, 3])),
                 ("engancha", mg(reload=1, box=(-1, -3.5, 0), hand=BG + [-1, -3.5, 0])), ("canal", mg(reload=1, hand=[5.6, 4.6, 3.0])),
                 ("caja grande", mg(mods=2)), ("corriendo", mg(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "mgh":
        shots = []
        for h, ls in ((dict(a=(.34, -.52, -.36), y=12, p=0), [-.10, -1.0, .10]), (dict(a=(.30, -.48, -.46), y=18, p=-3), [-.05, -1.05, .05]),
                      (dict(a=(.38, -.56, -.30), y=8, p=2), [-.15, -1.1, .2])):
            lab = "%s y%d" % (h["a"], h["y"])
            shots += [(lab, mg(hip=h, ls=ls)), (lab + " giro", mg(hip=h, ls=ls, mods=7, ang=30)), (lab + " grande", mg(hip=h, ls=ls, mods=2))]
    if len(sys.argv) > 1 and sys.argv[1] == "exo":                            # exo de cada clase en los brazos
        shots = []
        for e in ("shooter_mk3", "melee_mk3", "engineer_mk3", "explorer_mk3"):
            EXO = e
            shots += [(e + " rifle de riel", rr()), (e + " pistola", kp()), (e + " motosierra", tool("chainsaw"))]
        EXO = "melee_mk3"                                                     # el más voluminoso, apuntando
        shots += [("apunta pistola", kp(aim=1)), ("apunta rifle de riel", rr(aim=1)), ("arco tensado", cb(draw=1)),
                  ("apunta ametralladora", lmg(aim=1)), ("apunta escopeta", shotgun(aim=1)), ("granada", gren())]
    elif len(sys.argv) > 1 and sys.argv[1] == "gren":
        shots = [("reposo", gren()), ("agarra la anilla", gren(pose="READY", reach=1)), ("anilla fuera", gren(pose="READY", reach=1, pull=1)),
                 ("cargando", gren(pose="WIND", reach=1, pull=1)), ("suelta", gren(pose="REL", body=False)),
                 ("cinetica", gren("kinetic_grenade"))]
    elif len(sys.argv) > 1 and sys.argv[1] == "drillv":   # probar poses del taladro
        shots = []
        for h, r in ((((.36, -.40, -.85), (2, 8, 0))), ((.42, -.52, -.95), (2, 20, 0)), ((.46, -.56, -1.05), (4, 28, -6)),
                     ((.40, -.58, -1.0), (6, 18, 0)), ((.48, -.50, -1.1), (2, 32, -10)), ((.44, -.62, -1.05), (8, 24, -4))):
            g = list(TOOLS["combustion_drill"]); g[5], g[6] = h, r; TOOLS["combustion_drill"] = tuple(g)
            shots.append((str(h) + " " + str(r), tool("combustion_drill")))
    elif len(sys.argv) > 1 and sys.argv[1] == "tools":
        def ab(n): c = TOOLS[n][4]; return (c[0] - .5, c[1] + 3, c[2]) if n == "chainsaw" else (c[0] - 3, c[1] + 1.5, c[2])
        shots = [("motosierra", tool("chainsaw")), ("motosierra reposta", tool("chainsaw", 1, item=ab("chainsaw"), tilt=1)),
                 ("motosierra corre", tool("chainsaw", sprint=1)),
                 ("taladro", tool("combustion_drill")), ("taladro reposta", tool("combustion_drill", 1, item=ab("combustion_drill"), tilt=1)),
                 ("lanza", tool("thermal_lance")), ("lanza apunta", tool("thermal_lance", aim=1)),
                 ("lanza recarga", tool("thermal_lance", 1, item=ab("thermal_lance"))), ("lanza corre", tool("thermal_lance", sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "melee":
        shots = [("cuchilla guardia", melee("kinetic_blade", "slash", 0)), ("cuchilla arriba", melee("kinetic_blade", "slash", .14)),
                 ("cuchilla tajo", melee("kinetic_blade", "slash", .38)), ("onda: tendida", melee("kinetic_blade", "wave", .16)),
                 ("onda: barrido", melee("kinetic_blade", "wave", .33)), ("machete guardia", melee("scrap_machete", "slash", 0, grip_y=2.7)),
                 ("martillo", melee("kinetic_hammer_3d", "hammer", 0, True)), ("martillo arriba", melee("kinetic_hammer_3d", "hammer", .24, True)),
                 ("martillo golpe", melee("kinetic_hammer_3d", "hammer", .45, True))]
    if len(sys.argv) > 1 and sys.argv[1] == "pike":
        pk = lambda s, t=0: melee("rebar_pike_full", s, t, grip_y=7.3)
        shots = [("guardia", pk("pike")), ("sale", pk("pike", .12)), ("estocada", pk("pike", .3)), ("recoge", pk("pike", .75)), ("corriendo", pk("pike_run"))]
    if len(sys.argv) > 1 and sys.argv[1] == "shield":
        mac = lambda: melee("scrap_machete", "slash", 0, grip_y=2.7)
        shots = [("recogido", shield("rest") + mac()), ("cubriendo", shield("guard") + mac()), ("cubriendo, a tope", shield("guard", 0, 1) + mac()),
                 ("empujon", shield("guard", 1) + mac()), ("con la pica", shield("guard", 0, .5) + melee("rebar_pike_full", "pike", 0, grip_y=7.3))]
    if len(sys.argv) > 1 and sys.argv[1] == "cbv":                            # probar tamaños del arco y de los brazos
        shots = []
        for v in (dict(ARM=.85), dict(ARM=1.), dict(ARM=1., L_SH=(-.34, -1.25, -.35), R_SH_DRAW=(.52, -1.05, -.05))):
            CBP.update(v)
            shots += [("reposo", cb()), ("tensando", cb(draw=.4)), ("tensado", cb(draw=1, mods=2))]
    if len(sys.argv) > 1 and sys.argv[1] == "void":
        shots = [("cadera", void()), ("apuntando", void(aim=1)), ("disparo: se hunde", void(lift=.8, sink=2.2)), ("disparo: suelta", void(lift=1, sink=-.8)),
                 ("recarga: saca", void(reload=1, p=.28)), ("recarga: trae", void(reload=1, p=.48)), ("recarga: encaja", void(reload=1, p=.68)), ("corriendo", void(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "singularity":
        shots = [("cadera", singularity()), ("apuntando", singularity(aim=1)), ("disparo: la esfera sale", singularity(t=2)), ("disparo: retroceso", singularity(t=3.5)),
                 ("recarga: trae", singularity(reload=1, p=.34)), ("recarga: al lado", singularity(reload=1, p=.52)), ("recarga: dentro", singularity(reload=1, p=.75)),
                 ("recarga: vuelve", singularity(reload=.6, p=.93)), ("corriendo", singularity(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "heavy":
        shots = [("cadera", heavy()), ("armando", heavy(open_=1)), ("apuntando y armado", heavy(aim=1, open_=1)), ("disparo", heavy(open_=1, t=1)),
                 ("recarga: abre y trae", heavy(reload=1, p=.3)), ("recarga: detras", heavy(reload=1, p=.5)), ("recarga: entra", heavy(reload=1, p=.66)),
                 ("recarga: cierra", heavy(reload=1, p=.9)), ("corriendo", heavy(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "antimatter":
        shots = [("cadera", antimatter()), ("disparo", antimatter(t=1.2, core=False)), ("abre", antimatter(back=1, hob=1, cage=False, core=False)),
                 ("recarga: trae", antimatter(reload=1, back=1, p=.35)), ("recarga: al lado", antimatter(reload=1, back=1, p=.5)),
                 ("recarga: dentro", antimatter(reload=1, back=1, p=.77)), ("recarga: cierra", antimatter(reload=1, back=1, p=.98)), ("corriendo", antimatter(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "gravity":
        shots = [("cadera", gravity()), ("apuntando", gravity(aim=1)), ("disparo: aro atras", gravity(back=1, t=1.2)), ("aro vuelve", gravity(back=.5)),
                 ("recarga: trae", gravity(reload=1, p=.3)), ("recarga: mete", gravity(reload=1, p=.58)), ("corriendo", gravity(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "claw":
        shots = [("guardia", claw()), ("golpe: atras", claw(t=.22)), ("golpe: llega", claw(t=.42)), ("golpe: cierra", claw(t=.58)),
                 ("agarrando", claw("HELD")), ("lanza", claw("THROW", .3)), ("corriendo", claw("RUN"))]
    if len(sys.argv) > 1 and sys.argv[1] == "gloves":
        shots = [("guardia", gloves()), ("directo dcha. .2", gloves("R", .2)), ("directo dcha. .4", gloves("R", .4)), ("directo izq. .4", gloves("L", .4)),
                 ("piston: atras", gloves("P", .25)), ("piston: golpe", gloves("P", .5)), ("piston: vuelve", gloves("P", .8)), ("corriendo", gloves(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "cb":
        shots = [("reposo", cb()), ("tensando 40%", cb(draw=.4)), ("tensado", cb(draw=1)),
                 ("tensado + modulos", cb(draw=1, mods=7)), ("reposo + modulos", cb(mods=7)), ("suelta", cb(draw=.0, arrow=False)),
                 ("saca flecha", cb(arrow=False, hand=(10, -2, 14))), ("corriendo", cb(sprint=1)), ("visor tensado", cb(draw=1, mods=2))]
    if len(sys.argv) > 1 and sys.argv[1] == "kp":
        MB = np.array([8, 5.4, 12.3]); AX = np.array([0, -0.924, 0.383])
        shots = [("cadera", kp()), ("disparo", kp(kick=1, slide=1)), ("modulos", kp(mods=31, magtype=2)),
                 ("cae cargador", kp(reload=1, slide=1, mag=tuple(AX * 5 + [0, -3, 0]), hand=MB + [0, -1.5, -.6])),
                 ("trae otro", kp(reload=1, slide=1, mag=(4, -7, 6), hand=MB + [4, -7, 6])),
                 ("mete", kp(reload=1, slide=1, mag=tuple(AX * 3), hand=MB + AX * 3)),
                 ("apuntando", kp(aim=1)), ("apuntando mira", kp(aim=1, mods=1)), ("corriendo", kp(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "ac":
        CG = np.array([8, 7.2, 2.7])
        shots = [("cadera", ac()), ("disparo", ac(arc=True)), ("modulos", ac(mods=7)),
                 ("saca", ac(reload=1, cell=(0, -3.6, .4), hand=CG + [0, -3.6, .4])),
                 ("trae otra", ac(reload=1, cell=(-2, -4.5, 3), hand=CG + [-2, -4.5, 3])), ("mete", ac(reload=1, hand=CG)),
                 ("apuntando", ac(aim=1)), ("corriendo", ac(sprint=1)), ("cadera mods", ac(mods=5, arc=True))]
    if len(sys.argv) > 1 and sys.argv[1] == "pc":
        CG = np.array([4.6, 12.3, 1.8]); CL = np.array([4.7, 13.8, 1.8])
        shots = [("cadera", pc()), ("disparo (anillos)", pc(rings=3)), ("modulos", pc(mods=7)),
                 ("abre abrazadera", pc(reload=1, clamp=-110, cell=(-.5, .2, 0), hand=CG + [-.5, .2, 0], glow=False)),
                 ("saca celula", pc(reload=1, clamp=-110, cell=(-2.2, -.6, 0), hand=CG + [-2.2, -.6, 0], glow=False)),
                 ("trae otra", pc(reload=1, clamp=-110, cell=(-2.1, -4, 2), hand=CG + [-2.1, -4, 2], glow=False)),
                 ("cierra", pc(reload=1, clamp=-40, hand=CL)), ("apuntando", pc(aim=1)), ("corriendo", pc(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "rr":
        MG_ = np.array([8, 8.4, 4.9])
        shots = [("cadera", rr()), ("carga 50%", rr(lit=3)), ("carga llena", rr(lit=6)),
                 ("modulos", rr(mods=7, lit=4)), ("saca", rr(reload=1, mag=(0, -3.4, .4), hand=MG_ + [0, -3.4, .4])),
                 ("trae otro", rr(reload=1, mag=(-2, -4.5, 4), hand=MG_ + [-2, -4.5, 4])), ("mete", rr(reload=1, hand=MG_)),
                 ("apuntando (antes del visor)", rr(aim=.85)), ("corriendo", rr(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "gl":
        shots = [("cadera", gl()), ("apuntando", gl(aim=1)), ("modulos", gl(mods=7)),
                 ("abierto", gl(reload=1, open_=1, ammo=2)), ("detras", gl(reload=1, open_=1, ammo=2, rnd=6.5, hand=True)),
                 ("metiendo", gl(reload=1, open_=1, ammo=2, rnd=2.5, hand=True)), ("metida", gl(reload=1, open_=1, ammo=2, rnd=0, hand=True)),
                 ("seis, abierto", gl(reload=1, open_=1, ammo=5, mods=2)), ("corriendo", gl(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "flame":
        TG = np.array([4.8, 12.4, 2.5])
        shots = [("cadera", flame()), ("apuntando", flame(aim=1)), ("corriendo", flame(sprint=1)),
                 ("desenrosca", flame(reload=1, twist=-180, hand=TG, fuel=.4)), ("lo baja", flame(reload=1, tank=(-1.5, -2.5, 0), twist=-360, hand=TG + [-1.5, -2.5, 0], fuel=0)),
                 ("trae otro", flame(reload=1, tank=(-2, -6, 4), hand=TG + [-2, -6, 4], fuel=0)),
                 ("enrosca", flame(reload=1, twist=-200, hand=TG, fuel=.5)), ("vacio", flame(fuel=0)), ("lleno", flame(fuel=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "flr":
        TG = np.array([6.9, 10.0, 2.7]); shots = []
        for rc in (dict(a=(.0, -.18, -.95), p=0, y=70, r=-60), dict(a=(.0, -.14, -.95), p=10, y=60, r=-80),
                   dict(a=(.05, -.20, -.90), p=-10, y=50, r=-70)):
            lab = "%d/%d/%d" % (rc["p"], rc["y"], rc["r"])
            shots += [(lab + " desenrosca", flame(reload=1, twist=-180, hand=TG, rc=rc)),
                      (lab + " baja", flame(reload=1, tank=(0, -3, 0), hand=TG + [0, -3, 0], rc=rc)),
                      (lab + " trae", flame(reload=1, tank=(-2, -5, 3.5), hand=TG + [-2, -5, 3.5], rc=rc))]
    if len(sys.argv) > 1 and sys.argv[1] == "lmg":
        BG = np.array([6.4, 9.0, 1.6])
        shots = [("cadera", lmg()), ("apuntando", lmg(aim=1)), ("rafaga t=.5", lmg(t=.5)),
                 ("modulos", lmg(mods=7)), ("abre la tapa", lmg(reload=1, cover=.6, hand=lmg_edge(.6))),
                 ("coge la caja", lmg(reload=1, cover=1, hand=BG, top=False)),
                 ("trae otra", lmg(reload=1, cover=1, box=(-2, -4.5, 4), hand=BG + [-2, -4.5, 4], top=False)),
                 ("cinta en bandeja", lmg(reload=1, cover=1, hand=np.array([7.4, 13.8, 1.6]))),
                 ("corriendo", lmg(sprint=1))]
    if len(sys.argv) > 1 and sys.argv[1] == "lmr":
        BG = np.array([6.4, 9.0, 1.6]); shots = []
        for rc in (dict(a=(.05, -.34, -.80), p=0, y=70, r=-25), dict(a=(.05, -.34, -.80), p=0, y=70, r=25),
                   dict(a=(.10, -.30, -.85), p=-10, y=60, r=10)):
            lab = str(rc["y"]) + "/" + str(rc["r"])
            shots += [(lab + " tapa", lmg(reload=1, cover=.6, hand=lmg_edge(.6), rc=rc)),
                      (lab + " caja", lmg(reload=1, cover=1, box=(-2, -4.5, 4), hand=BG + [-2, -4.5, 4], top=False, rc=rc)),
                      (lab + " bandeja", lmg(reload=1, cover=1, hand=np.array([7.4, 13.8, 1.6]), rc=rc))]
    if len(sys.argv) > 1 and sys.argv[1] == "sniper":
        shots = [("cadera", sniper()), ("apuntando (antes del visor)", sniper(aim=.85)), ("disparo t=1", sniper(t=1)),
                 ("cerrojo arriba", sniper(lift=1, hob=1)), ("cerrojo atras", sniper(lift=1, back=1, hob=1)), ("corriendo", sniper(sprint=1)),
                 ("recarga p=.3", sniper(reload=1, lift=1, back=1, p=.3)), ("recarga p=.6", sniper(reload=1, lift=1, back=1, p=.6)),
                 ("modulos", sniper(mods=7))]
    if len(sys.argv) > 1 and sys.argv[1] == "shotgun":
        shots = [("cadera", shotgun()), ("apuntando", shotgun(aim=1)), ("disparo t=1", shotgun(t=1)),
                 ("corriendo", shotgun(sprint=1)), ("abriendo", shotgun(reload=.6, open_=.5)), ("trae cartucho p=.3", shotgun(reload=1, open_=1, p=.3)),
                 ("mete cartucho p=.6", shotgun(reload=1, open_=1, p=.6, ammo=1)), ("cargador rapido p=.2", shotgun(reload=1, open_=1, p=.2, mods=4)),
                 ("recortada + choke", shotgun(mods=3))]
    cols = 3
    sheet = Image.new("RGB", (W * cols, H * ((len(shots) + cols - 1) // cols)))
    for i, (name, q) in enumerate(shots):
        sheet.paste(draw(q, name), ((i % cols) * W, (i // cols) * H))
    out = ROOT / "build/fp_preview.png"
    sheet.save(out); print("ok", out)
