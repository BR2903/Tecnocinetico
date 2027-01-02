"""Pica de Varilla (tier 1, cuerpo a cuerpo): haz de tres varillas de obra atado con alambre, la larga afilada, y un trozo
de hormigón de contrapeso (diseño "Encofrado", elegido por el usuario el 2027-01-01).

El modelo va de pie: punta hacia +Y. `MeleeFp.pike` (primera persona) y `PikeClientExtensions` (tercera) lo tumban hacia
delante. En el inventario se usa `rebar_pike_gui`, más corto y grueso: entero quedaría como un hilo.

Uso: python tools/rebar_pike_gen.py    (escribe los modelos y deja vistas en build/rebar_pike*.png)
"""
import json
import math
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gunkit  # noqa: E402
from gunkit import P, PAINTERS, mix, rgba, shade  # noqa: E402
from fp_guns_gen import box  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/tecnocinetico"
GROUP = "rebar_pike"
P["concrete"] = ((88, 86, 82), (122, 120, 114), (146, 144, 137), (172, 170, 162))


def p_rebar(f, x, y, rnd):
    """Varilla corrugada: nervios en diagonal, acero oscuro con óxido a manchas."""
    a, b = f.along(x, y)
    r, s = P["rust"], P["steel"]
    base = mix(r[1], s[1], .5 if math.sin(a * .35 + f.w) > .2 else .12)
    c = mix(base, r[3], .45) if (a + b) % 4 == 0 else mix(base, r[0], .5) if (a + b) % 4 == 1 else base
    return rgba(c, (1.08 if f.name in ("north", "west") else .9) * (1 + rnd.uniform(-.05, .05)))


def p_concrete(f, x, y, rnd):
    q = rnd.random()
    c = shade(P["concrete"], f, x, y, rnd, .06, bevel=False)
    return rgba(P["concrete"][0], .9) if q < .1 else rgba(P["concrete"][3]) if q < .17 else c


PAINTERS.update(rebar=p_rebar, concrete=p_concrete)


def rod(x, z, y0, y1, r, mat="rebar"):
    """Barra vertical de ocho lados: dos cajas, una girada 45°."""
    k = r * .72
    return [box(x - k, y0, z - k, x + k, y1, z + k, mat),
            box(x - k, y0 + .02, z - k, x + k, y1 - .02, z + k, mat, rot={"axis": "y", "angle": 45, "origin": [x, 8, z]})]


def rz(a, x, y):
    return {"axis": "z", "angle": a, "origin": [x, y, 8]}


def pike(wire_ends=True):
    e = rod(8, 7.55, -14, 26, .55) + rod(7.45, 8.4, -15, 17.5, .5) + rod(8.6, 8.4, -13, 12.5, .5)
    for y in (-3.5, 3.2, 11.2, 16.2):                                            # ataduras de alambre
        e += [box(6.75, y, 6.85, 9.25, y + .35, 9.05, "steel_hi"), box(6.8, y + .5, 6.9, 9.2, y + .8, 9, "steel")]
    if wire_ends:
        e += [box(9.2, 3.3, 7.6, 10.1, 3.6, 7.9, "steel_hi", rot=rz(22.5, 9.2, 3.4)),
              box(9.2, 11.3, 8, 10, 11.6, 8.3, "steel_hi", rot=rz(-22.5, 9.2, 11.4))]
    return e + [
        box(6.9, 4.6, 6.95, 9.1, 10, 8.95, "tape"),                              # agarre de cinta
        box(7.55, 25.8, 7.1, 8.45, 27.6, 8, "steel"), box(7.68, 27.6, 7.22, 8.32, 29.2, 7.88, "steel_hi"),      # punta
        box(7.8, 29.2, 7.36, 8.2, 30.6, 7.74, "edge"), box(7.9, 30.6, 7.46, 8.1, 31.6, 7.64, "edge"),
        box(6, -13, 6.2, 10, -8.6, 9.9, "concrete"), box(6.5, -14.6, 6.6, 9.8, -13, 9.4, "concrete"),           # hormigón
        box(6.9, -8.6, 6.8, 9.3, -7.3, 9.2, "concrete"), box(5.6, -11.6, 6.9, 6, -9.6, 9, "concrete"),
        box(10, -12.2, 6.8, 10.5, -10.4, 8.8, "concrete")]


def stretched(els, kxz, ky):
    """Más gruesa y más corta, para la casilla del inventario."""
    k = (kxz, ky, kxz)
    out = []
    for e in els:
        e = dict(e)
        for a in ("from", "to"):
            e[a] = [round(8 + (v - 8) * k[i], 4) for i, v in enumerate(e[a])]
        if "rotation" in e:
            e["rotation"] = dict(e["rotation"], origin=[round(8 + (v - 8) * k[i], 4) for i, v in enumerate(e["rotation"]["origin"])])
        out.append(e)
    return out


DISPLAY = {"thirdperson_righthand": {"rotation": [-74, 0, 0], "translation": [0, 0, 0.5], "scale": [.9, .9, .9]},
           "thirdperson_lefthand": {"rotation": [-74, 0, 0], "translation": [0, 0, 0.5], "scale": [.9, .9, .9]},
           "firstperson_righthand": {"rotation": [-75, 0, 0], "translation": [0, 3, -5], "scale": [.68, .68, .68]},
           "firstperson_lefthand": {"rotation": [-75, 0, 0], "translation": [0, 3, -5], "scale": [.68, .68, .68]},
           "ground": {"rotation": [0, 0, 90], "translation": [0, 1, 0], "scale": [.5, .5, .5]},
           "fixed": {"rotation": [0, 180, 45], "scale": [.6, .6, .6]}}


STAB_STEPS = 6


def main():
    gunkit.model("rebar_pike_full", pike(), DISPLAY, group=GROUP)
    gunkit.model("rebar_pike_gui", stretched(pike(False), 1.25, .6), {}, group=GROUP + "_gui")
    gunkit.flush()
    # estocada en tercera persona: el brazo sube 17° y cada tramo desliza la pica y le quita esa inclinación (predicado "stab")
    gui = {"parent": "tecnocinetico:item/rebar_pike_gui"}
    def write(name, base, third, **extra):
        hands = {f"thirdperson_{s}hand": {"parent": base, "display": {f"thirdperson_{s}hand": third}} for s in ("right", "left")} if third else {}
        (ASSETS / f"models/item/{name}.json").write_text(json.dumps({"loader": "forge:separate_transforms", "gui_light": "side",
            "base": {"parent": base}, "perspectives": {"gui": gui, **hands}, **extra}, indent=1), encoding="utf-8")
    full, over = "tecnocinetico:item/rebar_pike_full", []
    for n in range(1, STAB_STEPS + 1):
        s = n / STAB_STEPS
        write(f"rebar_pike_stab{n}", full, {"rotation": [round(-74 - 17.2 * s, 2), 0, 0], "translation": [0, 0, round(.5 - 9 * s, 2)], "scale": [.9, .9, .9]})
        over.append({"predicate": {"tecnocinetico:stab": round(s - .5 / STAB_STEPS, 3)}, "model": f"tecnocinetico:item/rebar_pike_stab{n}"})
    write("rebar_pike", full, None, overrides=over)
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(ASSETS), "y25;z-45", "rebar_pike_gui"], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(ASSETS), str(ROOT / "build/rebar_pike.png"), "rebar_pike_gui@gui"], check=True)


if __name__ == "__main__":
    main()
