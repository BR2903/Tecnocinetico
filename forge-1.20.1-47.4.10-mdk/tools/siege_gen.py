"""Araña de Asedio: modelo Java, atlas y brillos a partir de tools/siege_rig.py.
python tools/siege_gen.py    -> SiegeSpiderModel.java, textures/entity/siege_spider{,_glow,_rage,_charge}.png
python tools/preview_siege.py  para verla (reposo y poses de combate) antes de probarla en el juego.
"""
import math
import random
import re
from pathlib import Path

from PIL import Image

from nether_remodel_gen import faces, key
from siege_rig import FEMUR, LIFT, geometry, pixel
from suppressor_gen import RENDER, finder, layer, pack_boxes

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / 'src/main/resources/assets/tecnocinetico/textures/entity'
J = ROOT / 'src/main/java/com/bryanamaya/tecnocinetico/entity'
SHARED = ('red', 'chrome', 'black', 'dark', 'crimson')                                                         # sin bordes: todos sus cubos usan la misma zona
CHARGE, RAGE = (255, 205, 70), (255, 240, 220)                                     # luces del Capataz: carga amarilla, furia al rojo blanco


def pack(rig):
    cubes = [k for k in {key(c): 0 for p in rig.parts for c in p['cubes']}]
    net = lambda w, h, d: (math.ceil(2 * (w + d)) + 1, math.ceil(h + d) + 1)
    specs = {k: net(*k[1:]) for k in cubes if k[0] not in SHARED}
    for m in SHARED:
        sizes = [net(*k[1:]) for k in cubes if k[0] == m]
        specs[m] = (max(a for a, _ in sizes), max(b for _, b in sizes))
    at = pack_boxes(specs)
    return {k: at[k[0] if k[0] in SHARED else k] for k in cubes}, {m: (*at[m], *specs[m]) for m in SHARED}


def textures(uv, zones):
    base, glow = Image.new('RGBA', (128, 128)), {n: Image.new('RGBA', (128, 128)) for n in ('glow', 'rage', 'charge')}

    def put(mat, x, y, c):
        base.putpixel((x, y), (*c, 255))
        if mat == 'red':
            shade = c[0] / 255
            glow['glow'].putpixel((x, y), (*c, 255))
            glow['rage'].putpixel((x, y), (*(round(v * shade) for v in RAGE), 255))
            glow['charge'].putpixel((x, y), (*(round(v * shade) for v in CHARGE), 255))
        elif mat == 'crimson':                                                     # enfurecida se encienden también las juntas de las patas
            glow['rage'].putpixel((x, y), (min(255, c[0] * 2), 40, 32, 255))

    for m, (u, v, w, h) in zones.items():
        rng = random.Random(m)
        for y in range(h):
            for x in range(w):
                put(m, u + x, v + y, pixel(m, x, y, 99, 99, rng))
    for k, (u, v) in uv.items():
        if k[0] in SHARED:
            continue
        rng = random.Random(str(k))
        for a in faces(u, v, *k[1:]).values():
            x0, x1, y0, y1 = math.floor(min(a[0], a[2])), math.ceil(max(a[0], a[2])), math.floor(min(a[1], a[3])), math.ceil(max(a[1], a[3]))
            for y in range(y0, y1):
                for x in range(x0, x1):
                    put(k[0], x, y, pixel(k[0], x - x0, y - y0, x1 - x0, y1 - y0, rng))
    base.save(TEX / 'siege_spider.png')
    for n, im in glow.items():
        im.save(TEX / f'siege_spider_{n}.png')


def check_knees(rig):
    """La rodilla que calcula el servidor debe ser la que se dibuja."""
    java = (J / 'boss/SiegeSpiderEntity.java').read_text(encoding='utf-8')
    row = re.search(r'LEG_ANCHORS = \{(.*?)\};', java, re.S).group(1)
    anchors = [[float(v.strip().rstrip('F')) for v in q.split(',')] for q in re.findall(r'\{([^{}]*)\}', row)]
    femur = [float(v.strip().rstrip('F')) for v in re.search(r'LEG_FEMUR = \{(.*?)\}', java).group(1).split(',')]
    lift, high = (float(re.search(rf'{n} = ([\d.]+)F', java).group(1)) for n in ('LEG_LIFT', 'LEG_Y'))
    parts = {p['name']: p for p in rig.parts}
    assert abs(lift - math.radians(LIFT)) < 1e-3 and femur == list(FEMUR), 'LEG_LIFT o LEG_FEMUR no coinciden con siege_rig.py'
    for i, (x, z, yaw) in enumerate(anchors):
        hip = parts[f'hip{i}']
        assert all(abs(a - b) < 1e-3 for a, b in zip((x, high, z, yaw), (*hip['at'], hip['rot'][1]))), f'LEG_ANCHORS[{i}] no coincide: {hip["at"]} {hip["rot"][1]:.4f}'


MOVING = ('body', 'abdomen', 'head', 'jaw0', 'jaw1', 'gun0', 'gun1') + tuple(f'{n}{i}' for n in ('hip', 'leg', 'shin') for i in range(6))


def java(rig, uv):
    path = finder(rig)
    o = ['package com.bryanamaya.tecnocinetico.entity.client;', '', 'import com.bryanamaya.tecnocinetico.Tecnocinetico;', 'import com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity;',
         'import com.mojang.blaze3d.vertex.PoseStack;', 'import com.mojang.blaze3d.vertex.VertexConsumer;', 'import net.minecraft.client.model.EntityModel;',
         'import net.minecraft.client.model.geom.ModelLayerLocation;', 'import net.minecraft.client.model.geom.ModelPart;', 'import net.minecraft.client.model.geom.PartPose;',
         'import net.minecraft.client.model.geom.builders.*;', 'import net.minecraft.resources.ResourceLocation;', 'import net.minecraft.util.Mth;', '', 'import java.util.HashMap;', 'import java.util.Map;', '',
         '/** Araña de Asedio (viuda negra). Generado por tools/siege_gen.py (no editar a mano). */', 'public class SiegeSpiderModel extends EntityModel<SiegeSpiderEntity> {',
         '    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "siege_spider"), "main");',
         '    private final ModelPart root, body, abdomen, head;', '    private final ModelPart[] jaws = new ModelPart[2], guns = new ModelPart[2], hips = new ModelPart[6], legs = new ModelPart[6], shins = new ModelPart[6], lamps = new ModelPart[6], stumps = new ModelPart[6];',
         f'    private final ModelPart[] moving;', '', '    public SiegeSpiderModel(ModelPart root) {', '        this.root = root;']
    o += [f'        {n} = {path(n)};' for n in ('body', 'abdomen', 'head')]
    o += [f'        {a}[{i}] = {path(f"{n}{i}")};' for a, n, c in (('jaws', 'jaw', 2), ('guns', 'gun', 2), ('hips', 'hip', 6), ('legs', 'leg', 6), ('shins', 'shin', 6), ('lamps', 'lamp', 6), ('stumps', 'stump', 6)) for i in range(c)]
    o += ['        moving = new ModelPart[]{' + ', '.join(re.sub(r'(\w+?)(\d)$', r'\1s[\2]', n) for n in MOVING) + '};', '    }', ''] + layer(rig, uv) + ["""
    @Override
    public void setupAnim(SiegeSpiderEntity e, float swing, float amount, float age, float yaw, float pitch) {
        for (ModelPart p : moving) {
            p.resetPose();
        }
        float partial = age - e.tickCount, dead = Mth.clamp((e.deathTime + (e.deathTime > 0 ? partial : 0)) / 14F, 0, 1);
        float alive = 1 - dead, down = Math.max(dead, e.poseAmount(4, partial));
        float charge = e.poseAmount(1, partial) * alive, rear = e.poseAmount(2, partial) * alive, pull = e.poseAmount(3, partial) * alive;
        amount = Math.min(1, amount) * (1 - down);
        float aim = 1 - down, low = Math.max(down, e.sag(partial));
        int lean = 0;                                                                     // hacia el lado con más patas rotas
        for (int i = 0; i < 6; i++) {
            lean += e.legBroken(i) ? (i < 3 ? 1 : -1) : 0;
        }

        body.y += Mth.sin(age * 0.07F) * 0.35F * alive + 4.5F * low - 2F * rear + charge;
        body.xRot += 0.1F * pull - 0.3F * rear;                                            // pisotón: se encabrita y cae
        body.zRot += lean * 0.05F * (1 - 0.5F * low) + Mth.sin(swing * 0.5F) * 0.03F * amount * e.brokenLegs() / 3F;   // cojea
        abdomen.xRot += Mth.sin(age * 0.05F) * 0.03F * alive + 0.7F * pull + 0.35F * rear - 0.3F * low;   // arrastre: levanta las hileras
        abdomen.yRot += Mth.sin(swing * 0.35F) * 0.08F * amount;
        head.yRot += Mth.clamp(yaw, -35, 35) * Mth.DEG_TO_RAD * aim;
        head.xRot += Mth.clamp(pitch, -20, 25) * Mth.DEG_TO_RAD * aim - 0.2F * down;
        for (int s = 0; s < 2; s++) {
            guns[s].yRot += Mth.clamp(yaw, -50, 50) * Mth.DEG_TO_RAD * aim;
            guns[s].xRot += Mth.clamp(pitch, -30, 30) * Mth.DEG_TO_RAD * aim + 0.3F * down - body.xRot * aim;
            guns[s].z += Mth.sin(age * 3.1F + s * 2) * 0.3F * charge;
            jaws[s].xRot += Mth.sin(age * 0.13F + s * 0.9F) * 0.07F * alive - 0.9F * low - 0.45F * Math.max(0, Math.max(rear, charge * 0.6F));
            jaws[s].zRot += (s == 0 ? 1 : -1) * (0.25F * rear + 0.12F * charge);
        }
        for (int i = 0; i < 6; i++) {
            int side = i < 3 ? 1 : -1;
            boolean broken = e.legBroken(i), front = i % 3 == 0;
            // trípodes: 0, 2 y 4 a la vez; la pata va hacia delante mientras está en el aire
            float ph = swing * 0.5F + (i % 2) * Mth.PI;
            float lift = Math.max(0, Mth.sin(ph)) * 0.3F * amount + (front ? 0.35F * rear : 0);
            hips[i].yRot -= side * Mth.cos(ph) * 0.24F * amount;
            legs[i].zRot -= side * lift;
            shins[i].zRot += side * lift * (front ? 1 - 0.6F * rear : 1);
            hips[i].y += 6F * low;                                                       // desplomada: baja la cadera y abre la canilla (los pies no se hunden)
            shins[i].zRot -= side * 0.4F * low * alive;
            if (broken) {                                                                // muñón caído, con espasmos
                legs[i].zRot += side * (SiegeSpiderEntity.STUMP_DROP + Mth.sin(age * 0.9F + i * 2) * Mth.sin(age * 0.13F + i) * 0.06F * alive);
            }
            shins[i].visible = !broken;
            stumps[i].visible = broken;
            legs[i].zRot -= side * 0.2F * dead;                                           // muerta: encoge las patas
            shins[i].zRot += side * 1.0F * dead;
            lamps[i].visible = !e.legDamaged(i) || (e.tickCount / 3) % 2 == 0;
        }
    }""", RENDER]
    (J / 'client/SiegeSpiderModel.java').write_text('\n'.join(o) + '\n', encoding='utf-8')


def main():
    rig = geometry()
    check_knees(rig)
    uv, zones = pack(rig)
    textures(uv, zones)
    java(rig, uv)
    print('Araña de Asedio:', sum(len(p['cubes']) for p in rig.parts), 'cubos')


if __name__ == '__main__':
    main()
