"""Piezas de primera persona de las granadas: cuerpo (con la palanca) y anilla con el pasador, separadas del modelo
del objeto para que la mano izquierda quite la anilla. Lee models/item/grenade.json y kinetic_grenade.json (los
5 últimos elementos son el pasador y la anilla) y escribe models/item/fp/<granada>_body.json y _ring.json.
Si se rehace el modelo de la granada, volver a ejecutar este script."""
import json
import sys
from pathlib import Path

ITEM = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tecnocinetico/models/item"
RING = 5

for name in ("grenade", "kinetic_grenade"):
    src = json.loads((ITEM / f"{name}.json").read_text(encoding="utf-8"))
    els = src["elements"]
    assert len(els) == 22, (name, len(els))
    for part, sub in (("body", els[:-RING]), ("ring", els[-RING:])):
        out = {"textures": src["textures"], "elements": sub}
        if "texture_size" in src:
            out["texture_size"] = src["texture_size"]
        (ITEM / "fp").mkdir(exist_ok=True)
        (ITEM / "fp" / f"{name}_{part}.json").write_text(json.dumps(out, indent=1), encoding="utf-8")
print("granadas: cuerpo + anilla")
