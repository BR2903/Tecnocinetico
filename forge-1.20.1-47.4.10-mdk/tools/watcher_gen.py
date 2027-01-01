"""Vigía de la Red: modelo Java, atlas y brillos a partir de tools/watcher_rig.py.
python tools/watcher_gen.py      -> NetworkWatcherModel.java, textures/entity/network_watcher{,_glow,_rage,_charge}.png
python tools/preview_watcher.py  para verlo (reposo y posturas de combate) antes de probarlo en el juego.
"""
import math
import random
import re
from pathlib import Path

from PIL import Image

from nether_remodel_gen import faces, key
from siege_gen import CHARGE, J, RAGE, TEX
from suppressor_gen import RENDER, finder, layer, pack_boxes
from watcher_rig import BODY_Y, CAPACITOR, GUN, geometry, pixel

SHARED = ('red', 'hot', 'glass', 'chrome', 'black', 'dark', 'cable', 'rust')
MOVING = ('body', 'eye', 'radar', 'ring', 'nerve', 'lid0', 'lid1', 'gun0', 'gun1')


def pack(rig, SHARED=SHARED):
    cubes = list(dict.fromkeys(key(c) for p in rig.parts for c in p['cubes']))
    net = lambda w, h, d: (math.ceil(2 * (w + d)) + 1, math.ceil(h + d) + 1)
    specs = {k: net(*k[1:]) for k in cubes if k[0] not in SHARED}
    for m in SHARED:
        sizes = [net(*k[1:]) for k in cubes if k[0] == m]
        specs[m] = (max(a for a, _ in sizes), max(b for _, b in sizes))
    at = pack_boxes(specs)
    return {k: at[k[0] if k[0] in SHARED else k] for k in cubes}, {m: (*at[m], *specs[m]) for m in SHARED}


def textures(uv, zones, name='network_watcher', pixel=pixel):
    base, glow = Image.new('RGBA', (128, 128)), {n: Image.new('RGBA', (128, 128)) for n in ('glow', 'rage', 'charge')}

    def put(mat, x, y, c):
        base.putpixel((x, y), (*c, 255))
        if mat in ('red', 'hot'):
            shade = c[0] / 255
            glow['glow'].putpixel((x, y), (*c, 255))
            glow['rage'].putpixel((x, y), (*(round(v * shade) for v in RAGE), 255))
            glow['charge'].putpixel((x, y), (*(round(v * shade) for v in CHARGE), 255))
        elif mat == 'glass':                                                       # enfurecido se enciende toda la lente
            glow['rage'].putpixel((x, y), (190, 26, 24, 255))

    for m, (u, v, w, h) in zones.items():
        rng = random.Random(m)
        for y in range(h):
            for x in range(w):
                put(m, u + x, v + y, pixel(m, x, y, 99, 99, rng))
    for k, (u, v) in uv.items():
        if k[0] in zones:
            continue
        rng = random.Random(str(k))
        for a in faces(u, v, *k[1:]).values():
            x0, x1, y0, y1 = math.floor(min(a[0], a[2])), math.ceil(max(a[0], a[2])), math.floor(min(a[1], a[3])), math.ceil(max(a[1], a[3]))
            for y in range(y0, y1):
                for x in range(x0, x1):
                    put(k[0], x, y, pixel(k[0], x - x0, y - y0, x1 - x0, y1 - y0, rng))
    base.save(TEX / f'{name}.png')
    for n, im in glow.items():
        im.save(TEX / f'{name}_{n}.png')


def check_server():
    """Las bocas y los condensadores que calcula el servidor deben ser los que se dibujan."""
    java = (J / 'boss/OverworldGuardianEntity.java').read_text(encoding='utf-8')
    for name, (x, y, z) in (('WATCHER_GUN', GUN), ('WATCHER_CAPACITOR', CAPACITOR)):
        got = [float(v) for v in re.search(name + r' = new Vec3\(([^)]*)\)', java).group(1).split(',')]
        assert all(abs(a - b) < 1e-6 for a, b in zip(got, (x, y + BODY_Y, z))), f'{name} no coincide con watcher_rig.py: {got}'


def java(rig, uv):
    path = finder(rig)
    fields = {'eye': 'eye', 'body': 'body', 'radar': 'radar', 'ring': 'ring', 'nerve': 'nerve'}
    o = ['package com.bryanamaya.tecnocinetico.entity.client;', '', 'import com.bryanamaya.tecnocinetico.Tecnocinetico;', 'import com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity;',
         'import com.mojang.blaze3d.vertex.PoseStack;', 'import com.mojang.blaze3d.vertex.VertexConsumer;', 'import net.minecraft.client.model.EntityModel;',
         'import net.minecraft.client.model.geom.ModelLayerLocation;', 'import net.minecraft.client.model.geom.ModelPart;', 'import net.minecraft.client.model.geom.PartPose;',
         'import net.minecraft.client.model.geom.builders.*;', 'import net.minecraft.resources.ResourceLocation;', 'import net.minecraft.util.Mth;', '', 'import java.util.HashMap;', 'import java.util.Map;', '',
         '/** Vigía de la Red (El Ojo). Generado por tools/watcher_gen.py (no editar a mano). */', 'public class NetworkWatcherModel extends EntityModel<OverworldGuardianEntity> {',
         '    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "network_watcher"), "main");',
         '    private final ModelPart root, ' + ', '.join(fields) + ';', '    private final ModelPart[] lids = new ModelPart[2], guns = new ModelPart[2], capacitors = new ModelPart[2], stumps = new ModelPart[2];',
         '    private final ModelPart[] moving;', '', '    public NetworkWatcherModel(ModelPart root) {', '        this.root = root;']
    o += [f'        {n} = {path(n)};' for n in fields]
    o += [f'        {a}s[{i}] = {path(f"{a}{i}")};' for a in ('lid', 'gun', 'capacitor', 'stump') for i in range(2)]
    o += ['        moving = new ModelPart[]{' + ', '.join(re.sub(r'(\w+?)(\d)$', r'\1s[\2]', n) for n in MOVING) + '};', '    }', ''] + layer(rig, uv) + ["""
    @Override
    public void setupAnim(OverworldGuardianEntity e, float swing, float amount, float age, float yaw, float pitch) {
        for (ModelPart p : moving) {
            p.resetPose();
        }
        float partial = age - e.tickCount, down = e.watcherPower(partial), lid = e.watcherLids(partial);
        down = 1 - down;                                                                   // 0 volando, 1 sin fuerza en el anillo
        float speed = (float) Math.min(0.6, e.getDeltaMovement().horizontalDistance());
        int lean = (e.capacitorBroken(0) ? 1 : 0) - (e.capacitorBroken(1) ? 1 : 0);          // se vence hacia el lado del condensador roto

        body.y += Mth.sin(age * 0.09F) * 0.6F * (1 - down) - 4F * down;                                    // en el suelo se apoya, no se hunde
        body.xRot += 0.2F * speed + 0.22F * down + 0.35F * e.watcherDive(partial);        // en el picado baja el morro
        body.zRot += lean * 0.13F + 0.2F * down + Mth.sin(age * 0.8F) * 0.04F * down;
        ring.yRot = e.watcherSpin(partial);
        eye.yRot += Mth.clamp(yaw, -16, 16) * Mth.DEG_TO_RAD * (1 - down);
        eye.xRot += Mth.clamp(pitch, -30, 45) * Mth.DEG_TO_RAD * (1 - down) + 0.35F * down;
        lids[0].xRot += 0.68F * lid;
        lids[1].xRot -= 0.77F * lid;
        radar.yRot += age * 0.05F * (e.mode() == 3 ? 0 : 1);
        nerve.xRot += 0.5F * speed + 0.5F * down + Mth.sin(age * 0.07F) * 0.07F;
        nerve.zRot += Mth.sin(age * 0.05F + 1) * 0.06F;
        for (int i = 0; i < 2; i++) {
            guns[i].xRot += Mth.clamp(pitch, -40, 60) * Mth.DEG_TO_RAD * (1 - down) - 0.15F * down - body.xRot * (1 - down);
            guns[i].yRot += Mth.clamp(yaw, -40, 40) * Mth.DEG_TO_RAD * (1 - down);
            boolean broken = e.capacitorBroken(i);
            capacitors[i].visible = !broken && (!e.capacitorDamaged(i) || (e.tickCount / 3) % 3 != 0);   // a media vida parpadea
            stumps[i].visible = broken;
        }
    }""", RENDER]
    (J / 'client/NetworkWatcherModel.java').write_text('\n'.join(o) + '\n', encoding='utf-8')


def main():
    rig = geometry()
    check_server()
    uv, zones = pack(rig)
    textures(uv, zones)
    java(rig, uv)
    print('Vigía de la Red:', sum(len(p['cubes']) for p in rig.parts), 'cubos')


if __name__ == '__main__':
    main()
