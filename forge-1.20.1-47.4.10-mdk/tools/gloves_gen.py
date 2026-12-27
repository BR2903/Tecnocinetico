"""Guantes Cinéticos (arma cuerpo a cuerpo, tier 2): un guante de cuero blindado por mano con pistón en el dorso.

Cada guante se construye con los nudillos hacia -Z, el centro del puño en (8, 8, 8) y la palma hacia -X (el derecho; el
izquierdo es su espejo). Así lo colocan sobre el brazo `FpDraw.gloved` (primera persona), `GlovesLayer` (la otra mano en
tercera persona) y la vista `thirdperson` de aquí. En inventario, suelo y marcos se ve el par.
  models/item/fp/kinetic_gloves_{right,left}[_lit].json    un guante; _lit = la ventana del pistón encendida (carga llena)
  models/item/kinetic_gloves_pair.json, kinetic_gloves.json

Uso: python tools/gloves_gen.py    (escribe, ajusta la vista de inventario y deja la vista previa en build/gloves.png)
"""
import json
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gunkit  # noqa: E402
from fp_guns_gen import box, move, octo  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/tecnocinetico"
GROUP = "kinetic_gloves"


def glove():
    return [box(5.6, 5.6, 7.35, 10.4, 10.4, 12.4, "leather"),                            # guante
            box(5.45, 5.45, 12.4, 10.55, 10.55, 14.2, "rubber"),                         # puño del guante
            box(5.35, 5.35, 12.9, 10.65, 10.65, 13.5, "leather"),                        # correa
            box(8.6, 10.65, 12.75, 9.6, 10.85, 13.65, "brass"),                          # hebilla
            box(5.5, 5.5, 6.3, 10.5, 10.5, 7.7, "steel", front="steel_dark"),            # placa de nudillos
            *[box(8.0, y, 5.6, 10.3, y + .85, 6.3, "steel_hi") for y in (5.75, 6.95, 8.15, 9.35)],   # nudillos
            box(5.8, 10.4, 7.9, 7.7, 11.2, 10.6, "leather"),                             # pulgar
            box(8.0, 10.4, 7.9, 10.1, 10.75, 11.9, "inercita"),                          # placa de arriba
            box(10.4, 6.0, 7.9, 10.8, 10.0, 12.1, "inercita"),                           # placa del dorso
            *octo(11.55, 8.0, 8.2, 12.6, .8, "steel_dark"),                              # cilindro del pistón
            box(11.2, 7.65, 6.2, 11.9, 8.35, 8.2, "steel_hi"),                           # vástago
            box(10.45, 7.3, 5.9, 12.3, 8.7, 6.5, "steel"),                               # cabeza que empuja los nudillos
            box(11.25, 8.8, 9.3, 11.85, 8.95, 11.5, "glass"),                            # ventana de carga
            box(10.75, 9.0, 11.3, 11.15, 9.4, 13.9, "copper")]                           # tubo


def lit():
    return [box(11.2, 8.82, 9.25, 11.9, 9.02, 11.55, "cyan")]


def mirror(elements):
    out = []
    for e in elements:
        e = dict(e)
        f, t = e["from"], e["to"]
        e["from"], e["to"] = [round(16 - t[0], 4), f[1], f[2]], [round(16 - f[0], 4), t[1], t[2]]
        if "rotation" in e:
            r = dict(e["rotation"])
            r["origin"] = [16 - r["origin"][0], r["origin"][1], r["origin"][2]]
            if r["axis"] != "x":
                r["angle"] = -r["angle"]
            e["rotation"] = r
        out.append(e)
    return out


def main():
    hand = {k: {"translation": [0, -2, 0.5]} for k in ("thirdperson_righthand", "thirdperson_lefthand")}
    for side, f in (("right", lambda e: e), ("left", mirror)):
        gunkit.model(f"fp/kinetic_gloves_{side}", f(glove()), hand, group=GROUP)
        gunkit.model(f"fp/kinetic_gloves_{side}_lit", f(lit()), {}, group=GROUP)
    pair = move(glove(), 3.4, 0, 0) + move(mirror(glove()), -3.4, 0, 0)
    gunkit.model("kinetic_gloves_pair", pair, {"ground": {"translation": [0, 1, 0], "scale": [.5, .5, .5]},
                                               "fixed": {"rotation": [-90, 0, 0], "scale": [.8, .8, .8]}}, group=GROUP)
    gunkit.flush()
    (ASSETS / "models/item/kinetic_gloves.json").write_text(json.dumps({
        "loader": "forge:separate_transforms", "gui_light": "side", "base": {"parent": "tecnocinetico:item/kinetic_gloves_pair"},
        "perspectives": {f"thirdperson_{s}hand": {"parent": f"tecnocinetico:item/fp/kinetic_gloves_{s}"} for s in ("right", "left")}},
        indent=1), encoding="utf-8")
    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/gui_fit.py"), str(ASSETS), "y155;x35", "kinetic_gloves_pair"], check=True)
    subprocess.run([py, str(ROOT / "tools/render_model.py"), str(ASSETS), str(ROOT / "build/gloves.png"),
                    "fp/kinetic_gloves_right", "fp/kinetic_gloves_left", "kinetic_gloves_pair", "kinetic_gloves_pair@gui"], check=True)


if __name__ == "__main__":
    main()
