"""Iconos planos (32x32) de los módulos de clase del exoesqueleto, del Bioescáner y de los marcos Mk II / Mk III.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/exo_modules_gen.py [preview.png]
- Módulo: placa de acero con remaches, franja del color de su clase (Tirador oliva, Combatiente naranja, Explorador
  caqui, Ingeniero amarillo) y un símbolo propio en una pantalla oscura.
- Marcos Mk II / Mk III: el icono del Mk I de su clase con placas de tier (Mk II acero claro, Mk III latón) y marcas.
Sin cian (solo cinetrita). Escribe texturas y modelos item/generated.
"""
import json
import sys
from pathlib import Path
from PIL import Image, ImageDraw
import exo_items_gen as base

A = base.A
O, S0, S1, S2, S3 = base.O, base.S0, base.S1, base.S2, base.S3
CLASS = {"shooter": base.G1, "melee": base.H1, "explorer": base.K1, "engineer": base.Y1}
SCREEN = (30, 33, 38, 255)
SYM = (238, 226, 196, 255)
ACC = (240, 170, 70, 255)

# símbolos 14x14 ('#' = claro, '+' = acento)
SYMBOLS = {
    "exo_stabilizer_arms": [
        "..............", ".##........##.", ".##........##.", ".##+......+##.", ".##.+....+.##.", ".##..+..+..##.",
        ".##...++...##.", ".##...++...##.", ".##..+..+..##.", ".##.+....+.##.", ".##+......+##.", ".##........##.",
        ".##........##.", ".............."],
    "exo_fire_computer": [
        "......##......", "....######....", "...#..##..#...", "..#...##...#..", ".#....##....#.", ".#..........#.",
        "####..++..####", "####..++..####", ".#..........#.", ".#....##....#.", "..#...##...#..", "...#..##..#...",
        "....######....", "......##......"],
    "exo_auto_loader": [
        "..............", "....+++++.....", "...+.....+....", "..+...##..+...", "..+..####.+...", ".....####.....",
        ".....####.....", ".....####.....", ".....####...+.", ".....####..+..", "...+.####.+...", "....+++++.....",
        "..............", ".............."],
    "exo_sprint_reload": [
        "..............", "..##..........", ".####...+.....", ".####....+....", ".####.....+...", ".####...+..+..",
        ".####....+..+.", ".####....+..+.", ".####...+..+..", ".####.....+...", ".####....+....", ".####...+.....",
        "..............", ".............."],
    "exo_armor_plates": [
        "..............", "..##########..", ".############.", ".##++####++##.", ".############.", ".############.",
        ".############.", "..##########..", "..##########..", "...########...", "....######....", ".....####.....",
        "......##......", ".............."],
    "exo_charge_ram": [
        "..............", "+.......##....", ".+......###...", "..+.....####..", "+...########..", ".+..#########.",
        "..+.##########", "..+.##########", ".+..#########.", "+...########..", "..+.....####..", ".+......###...",
        "+.......##....", ".............."],
    "exo_hydraulic_fists": [
        "..............", "...##.##.##...", "..###.##.###..", "..##########..", "..###########.", "..###########.",
        "..##########..", "..#########...", "...########...", "....++++++....", "....+####+....", "....+####+....",
        "....++++++....", ".............."],
    "exo_adrenaline": [
        "..............", "..###....###..", ".#####..#####.", "##############", "##############", "+++##+########",
        "...+.+.+++++++", "...#+#+#######", ".#######+####.", "..##########..", "...########...", "....######....",
        ".....####.....", "......##......"],
    "exo_climbing_claws": [
        "..............", "..#...#...#...", ".##..##..##...", ".#...#...#....", ".#...#...#....", ".##..##..##...",
        "..##..##..##..", "...##..##..##.", "..++++++++++..", "..+########+..", "..+########+..", "..++++++++++..",
        "..............", ".............."],
    "exo_terrain_scanner": [
        "..............", "..+........+..", ".+..+....+..+.", "+..+..##..+..+", "+.+..####..+.+", "+.+..####..+.+",
        "+..+..##..+..+", ".+..+.##.+..+.", "..+...##...+..", "......##......", ".....####.....", "....######....",
        "..............", ".............."],
    "exo_shock_absorbers": [
        "..##########..", "..##########..", "....++++++....", "...+......+...", "....++++++....", "...+......+...",
        "....++++++....", "...+......+...", "....++++++....", "...+......+...", "....++++++....", "..##########..",
        "..##########..", ".............."],
    "exo_stealth_field": [
        "..............", "+.............", ".+............", "..+.######....", ".##+.....###..", "##..+.##...##.",
        "#...#+###...##", "##..##.+#..##.", ".##..##.+.##..", "..###....+#...", "....######+...", "...........+..",
        "............+.", ".............."],
    "exo_magnetic_arm": [
        "..............", "...########...", "..##########..", ".###......###.", ".##........##.", ".##........##.",
        ".##........##.", ".##........##.", ".##........##.", ".++........++.", ".++........++.", ".++........++.",
        "..............", ".............."],
    "exo_kinetic_dynamo": [
        "..............", "....#.##.#....", "...########...", "..###....###..", ".###..+...###.", "..##..++..##..",
        ".###.++++.###.", ".###..++..###.", "..##...+..##..", ".###...+..###.", "..###....###..", "...########...",
        "....#.##.#....", ".............."],
    "exo_field_welder": [
        "..............", "..........+.+.", "...........+..", ".........+.+.+", "........##+...", ".......###....",
        "......###.....", ".....###......", "....###.......", "...####.......", "..#####.......", ".#####........",
        ".###..........", ".............."],
}
MODULES = {
    "exo_stabilizer_arms": "shooter", "exo_fire_computer": "shooter", "exo_auto_loader": "shooter", "exo_sprint_reload": "shooter",
    "exo_armor_plates": "melee", "exo_charge_ram": "melee", "exo_hydraulic_fists": "melee", "exo_adrenaline": "melee",
    "exo_climbing_claws": "explorer", "exo_terrain_scanner": "explorer", "exo_shock_absorbers": "explorer", "exo_stealth_field": "explorer",
    "exo_magnetic_arm": "explorer", "exo_kinetic_dynamo": "explorer", "exo_field_welder": "explorer",
}


def module(name, cls):
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    base.bar(d, 2, 3, 29, 28, S0, S1, S3)                     # placa
    d.rectangle((3, 24, 28, 26), fill=CLASS[cls])             # franja de clase
    d.rectangle((6, 6, 25, 23), fill=O)                       # pantalla
    d.rectangle((7, 7, 24, 22), fill=SCREEN)
    for p in ((4, 5), (27, 5), (4, 26), (27, 26)):
        d.point(p, fill=S3)
    for y, row in enumerate(SYMBOLS[name]):
        for x, ch in enumerate(row):
            if ch != ".":
                d.point((9 + x, 8 + y), fill=SYM if ch == "#" else ACC)
    return im


def bio_scanner():
    """Brazalete con una pantalla de pulso (gadget de muñeca)."""
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    base.bar(d, 3, 9, 28, 22, S0, S1, S3)                     # brazalete
    d.rectangle((3, 13, 28, 18), fill=base.R0)
    base.bar(d, 8, 6, 23, 25, S0, S2, S3)                     # carcasa
    d.rectangle((10, 9, 21, 22), fill=O)
    d.rectangle((11, 10, 20, 21), fill=SCREEN)
    pts = [(11, 16), (13, 16), (14, 13), (15, 19), (16, 11), (17, 17), (18, 16), (20, 16)]
    d.line(pts, fill=(110, 220, 120, 255))                   # pulso verde
    d.point((19, 11), fill=(224, 86, 60, 255))
    return im


def tiered(img, tier):
    im = img.copy()
    d = ImageDraw.Draw(im)
    col = (S2, S3) if tier == 2 else (base.B1, base.B2)
    for k in range(tier):                                    # marcas de tier en la cadera
        x = 13 + k * 3 - (tier - 2)
        d.rectangle((x, 16, x + 1, 17), fill=col[1])
    base.bar(d, 0, 0, 6, 6, base.O, col[0], col[1])          # placa de tier arriba a la izquierda
    d.rectangle((2, 2, 4, 4), fill=col[1] if tier == 2 else base.Y2)
    return im


def save(name, im):
    im.save(A / f"textures/item/{name}.png")
    (A / f"models/item/{name}.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": f"tecnocinetico:item/{name}"}}, indent=2) + "\n")


def main():
    out = {}
    for name, cls in MODULES.items():
        out[name] = module(name, cls)
    out["bio_scanner"] = bio_scanner()
    frames = {"shooter": base.frame_shooter, "melee": base.frame_melee, "explorer": base.frame_explorer, "engineer": base.frame}
    for cls, fn in frames.items():
        for t in (2, 3):
            out[f"exo_frame_{cls}_mk{t}"] = tiered(fn(), t)
    for name, im in out.items():
        save(name, im)
    if len(sys.argv) > 1:
        cols = 8
        sheet = Image.new("RGBA", (36 * cols, 36 * ((len(out) + cols - 1) // cols)), (60, 60, 60, 255))
        for i, im in enumerate(out.values()):
            sheet.alpha_composite(im, (36 * (i % cols) + 2, 36 * (i // cols) + 2))
        sheet.resize((sheet.width * 4, sheet.height * 4), Image.NEAREST).save(sys.argv[1])
    print(f"ok: {len(out)} iconos de módulos, bioescáner y marcos")


if __name__ == "__main__":
    main()
