"""Garra de la Draga (arma única, premio de la Draga): guantelete de celosía de grúa con garra de tres dedos.

Mismo espacio que los guantes (gloves_gen.py): el puño en (8, 8, 8), los dedos hacia -Z y el pulgar hacia +Y.
  models/item/dredger_claw.json, dredger_claw_shut.json      entera, abierta y cerrada (predicado tecnocinetico:grip)
  models/item/fp/dredger_claw_{body,top,low_right,low_left}.json   piezas para primera persona (los dedos se mueven)

Uso: python tools/dredger_claw_gen.py    (vista previa en build/dredger_claw.png)
"""
import math
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gunkit  # noqa: E402
from fp_guns_gen import box  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/tecnocinetico"
GROUP = "dredger_claw"
PIVOT_Z = 4.4                                             # eje de los dedos (igual en DredgerClawFp)
FINGERS = {"top": (8.0, 10.1, 1), "low_right": (9.75, 5.9, -1), "low_left": (6.25, 5.9, -1)}


def rot(axis, angle, o):
    return {"axis": axis, "angle": angle, "origin": list(o)}


def body():
    e = []
    r = 2.95
    for sx in (-1, 1):
        for sy in (-1, 1):                                                       # largueros
            x, y = 8 + sx * r, 8 + sy * r
            e.append(box(x - .5, y - .5, 8, x + .5, y + .5, 15.6, "crane"))
    half = math.hypot(2 * r, 2 * r) / 2 - .55
    for s in (-1, 1):                                                            # aspas de la celosía en los cuatro lados
        for k, a in enumerate((45, -45)):
            t = .32 - .04 * k
            c = (8 + s * r, 8, 11.8)
            e.append(box(c[0] - t, c[1] - .35, c[2] - half, c[0] + t, c[1] + .35, c[2] + half, "crane", rot=rot("x", a, c)))
            c = (8, 8 + s * r, 11.8)
            e.append(box(c[0] - .35, c[1] - t, c[2] - half, c[0] + .35, c[1] + t, c[2] + half, "crane", rot=rot("y", a, c)))
    e += [box(4.4, 4.4, 6.9, 11.6, 11.6, 8.2, "graphite"),                       # aros
          box(4.4, 4.4, 15.4, 11.6, 11.6, 16.7, "graphite"),
          box(5.2, 5.2, 8.2, 10.8, 10.8, 8.7, "rubber"),
          box(6.6, 11.4, 9.6, 9.4, 13.3, 15.0, "copper"),                        # motor hidráulico
          box(6.4, 11.3, 13.4, 9.6, 13.5, 14.2, "steel_dark"),
          box(7.4, 13.3, 10.2, 8.6, 13.6, 11.4, "shell_red"),                    # piloto
          box(7.55, 11.75, 5.0, 8.45, 12.65, 9.6, "steel_hi"),                   # vástago
          box(7.0, 11.2, 4.2, 9.0, 12.9, 5.2, "steel"),
          box(11.45, 7.3, 8.9, 12.0, 7.9, 14.6, "rubber"),                       # manguera
          box(5.5, 5.5, 3.6, 10.5, 10.5, 6.9, "steel_dark"),                     # muñeca
          box(5.0, 5.0, 4.9, 11.0, 11.0, 6.1, "copper"),
          box(6.9, 6.9, 3.2, 9.1, 9.1, 3.6, "shell_red")]                        # ojo
    return e


def finger(name, a, b):
    """Dedo: falange amarilla con inclinación {@code a} (hacia fuera) y uña de acero con {@code b} (hacia dentro)."""
    x, y, s = FINGERS[name]
    o = (x, y, PIVOT_Z)
    l1, l2 = 6.3, 6.2
    ra = math.radians(a)
    k = (x, y + s * math.sin(ra) * (l1 - .4), PIVOT_Z - math.cos(ra) * (l1 - .4))
    w = .95 if name == "top" else .9
    return [box(x - w - .25, y - .95, PIVOT_Z - 1.0, x + w + .25, y + .95, PIVOT_Z + 1.0, "graphite"),
            box(x - w, y - .75, PIVOT_Z - l1, x + w, y + .75, PIVOT_Z, "crane", rot=rot("x", s * a, o)),
            box(x - w - .15, k[1] - .55, k[2] - .55, x + w + .15, k[1] + .55, k[2] + .55, "steel_dark", rot=rot("x", s * a, k)),
            box(x - .7, k[1] - .6, k[2] - l2, x + .7, k[1] + .6, k[2], "steel_hi", rot=rot("x", -s * b, k)),
            box(x - .45, k[1] - .35, k[2] - l2 - 1.2, x + .45, k[1] + .35, k[2] - l2, "edge", rot=rot("x", -s * b, k))]


def main():
    hand = {k: {"translation": [0, -2, 0.5]} for k in ("thirdperson_righthand", "thirdperson_lefthand")}
    show = {**hand, "ground": {"translation": [0, 2, 0], "scale": [.6, .6, .6]}, "fixed": {"rotation": [0, 90, 0], "scale": [.7, .7, .7]}}
    openf = [e for n in FINGERS for e in finger(n, 45, 22.5)]
    shut = [e for n in FINGERS for e in finger(n, 0, 45)]
    gunkit.model("dredger_claw", body() + openf, show, group=GROUP,
                 overrides=[{"predicate": {"tecnocinetico:grip": 1}, "model": "tecnocinetico:item/dredger_claw_shut"}])
    gunkit.model("dredger_claw_shut", body() + shut, show, group=GROUP)
    gunkit.model("fp/dredger_claw_body", body(), {}, group=GROUP)
    for n in FINGERS:
        gunkit.model(f"fp/dredger_claw_{n}", finger(n, 45, 22.5), {}, group=GROUP)
    gunkit.flush()
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(ASSETS), "y145;x25", "dredger_claw", "dredger_claw_shut"], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(ASSETS), str(ROOT / "build/dredger_claw.png"),
                    "dredger_claw", "dredger_claw_shut", "dredger_claw@gui"], check=True)


if __name__ == "__main__":
    main()
