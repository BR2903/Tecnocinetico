"""Rig único para el modelo Java y sus vistas: evita divergencias entre la previsualización y el juego."""
import json
import math
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parent.parent
UV = {"armor": (0, 0), "dark": (64, 40), "copper": (0, 64), "glow": (96, 64),
      "ceramic": (0, 88), "fiber": (64, 88)}


class Rig:
    def __init__(self):
        self.parts = []

    def part(self, name, parent="body", at=(0, 0, 0), rot=(0, 0, 0)):
        self.parts.append({"name": name, "parent": parent, "at": at, "rot": rot, "cubes": []})
        return name

    def cube(self, part, material, xyz, size):
        next(p for p in self.parts if p["name"] == part)["cubes"].append((material, xyz, size))


def f(n): return f"{float(n):.6f}F"


def java_parts(r):
    lines = []
    for p in r.parts:
        builder = "CubeListBuilder.create()"
        for material, xyz, size in p["cubes"]:
            u, v = UV[material]
            builder += f".texOffs({u}, {v}).addBox(" + ", ".join(f(n) for n in (*xyz, *size)) + ")"
        pose = "PartPose.offsetAndRotation(" + ", ".join(f(n) for n in (*p["at"], *p["rot"])) + ")"
        lines.append(f'        var {p["name"]} = {p["parent"]}.addOrReplaceChild("{p["name"]}", {builder}, {pose});')
    return "\n".join(lines)


def preview(r, name):
    import render_zbuffer
    transforms = {"root": np.eye(4)}
    elements = []
    for p in r.parts:
        x, y, z = p["rot"]
        cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
        rx = np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
        ry = np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])
        rz = np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
        m = np.eye(4); m[:3,:3] = rz @ ry @ rx; m[:3,3] = p["at"]
        m = transforms[p["parent"]] @ m
        transforms[p["name"]] = m
        for material, xyz, size in p["cubes"]:
            u, v = UV[material]; w, h, d = size
            faces = {"west": [u,v+d,u+d,v+d+h], "north": [u+d,v+d,u+d+w,v+d+h],
                     "east": [u+d+w,v+d,u+2*d+w,v+d+h], "south": [u+2*d+w,v+d,u+2*d+2*w,v+d+h],
                     "up": [u+d,v,u+d+w,v+d], "down": [u+d+w,v,u+d+2*w,v+d]}
            end = [a+b for a,b in zip(xyz, size)]
            verts = {}
            for face in faces:
                verts[face] = []
                for vertex in render_zbuffer.corners(xyz, end, face):
                    pworld = m @ np.array([*vertex, 1])
                    verts[face].append([float(pworld[0])+8, 24-float(pworld[1]), float(pworld[2])+8])
            pts = [p for face in verts.values() for p in face]
            elements.append({"from": np.min(pts,0).tolist(), "to": np.max(pts,0).tolist(), "preview_vertices": verts,
                             "faces": {face: {"texture": "#all", "uv": [n/8 for n in uv]} for face,uv in faces.items()}})
    out = ROOT / "build/guardian_previews"; out.mkdir(parents=True, exist_ok=True)
    target = out / f"{name}.json"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps({"textures": {"all": f"tecnocinetico:entity/{name}"}, "elements": elements}), encoding="utf-8")
