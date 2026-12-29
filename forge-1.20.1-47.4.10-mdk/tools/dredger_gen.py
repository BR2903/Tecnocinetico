"""Draga: modelo Java, textura y brillo a partir de tools/dredger_rig.py.
python tools/dredger_gen.py            genera DredgerModel.java y textures/entity/dredger{,_glow}.png
Las poses están en entity/boss/DredgerPose.java. Vista previa: tools/preview_dredger.py.
"""
import math
import random
from pathlib import Path
from PIL import Image
from dredger_rig import geometry, taper, PALETTE, SEGMENTS, TIPS
from nether_remodel_gen import pack, key, faces, number

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / 'src/main/resources/assets/tecnocinetico'
JAVA = ROOT / 'src/main/java/com/bryanamaya/tecnocinetico/entity/client/DredgerModel.java'
RUST = (126, 68, 38)


def pixel(mat, x, y, w, h, rng):
    c, k = PALETTE[mat], rng.uniform(.91, 1.07)
    if mat == 'red':
        return tuple(min(255, round(v * rng.uniform(.88, 1.05))) for v in c) + (255,)
    if mat == 'hazard' and ((x + y) // 2) % 2:
        c = (34, 32, 30)
    if mat in ('hull', 'hull2', 'keel', 'yellow', 'steel', 'edge') and rng.random() < .07:
        c = RUST
    if mat in ('hull', 'hull2') and w > 5 and h > 5 and x in (1, w - 2) and y % 3 == 1:
        k *= 1.35                                                     # remaches
    if w > 2 and h > 2:
        if y == 0 or x == 0:
            k *= 1.18
        if y == h - 1 or x == w - 1:
            k *= .7
    return tuple(max(0, min(255, round(v * k))) for v in c) + (255,)


def texture(uv):
    im, glow = Image.new('RGBA', (128, 128)), Image.new('RGBA', (128, 128))
    for spec, (u, v) in uv.items():
        rng = random.Random(str(spec) + 'draga')
        for rect in faces(u, v, *spec[1:]).values():
            x0, y0, x1, y1 = math.floor(rect[0]), math.floor(rect[1]), math.ceil(rect[2]), math.ceil(rect[3])
            for y in range(y0, y1):
                for x in range(x0, x1):
                    c = pixel(spec[0], x - x0, y - y0, x1 - x0, y1 - y0, rng)
                    im.putpixel((x, y), c)
                    if spec[0] == 'red':
                        glow.putpixel((x, y), c)
    im.save(A / 'textures/entity/dredger.png')
    glow.save(A / 'textures/entity/dredger_glow.png')


def java(rig, uv):
    o = ['package com.bryanamaya.tecnocinetico.entity.client;', '',
         'import com.bryanamaya.tecnocinetico.Tecnocinetico;', 'import com.bryanamaya.tecnocinetico.entity.boss.DredgerEntity;',
         'import com.bryanamaya.tecnocinetico.entity.boss.DredgerPose;', 'import com.mojang.blaze3d.vertex.PoseStack;',
         'import com.mojang.blaze3d.vertex.VertexConsumer;', 'import net.minecraft.client.model.EntityModel;',
         'import net.minecraft.client.model.geom.ModelLayerLocation;', 'import net.minecraft.client.model.geom.ModelPart;',
         'import net.minecraft.client.model.geom.PartPose;', 'import net.minecraft.client.model.geom.builders.*;',
         'import net.minecraft.resources.ResourceLocation;', 'import net.minecraft.util.Mth;', '',
         '/** Generado por tools/dredger_gen.py (no editar a mano). Las poses de los brazos vienen de {@link DredgerPose}. */',
         'public class DredgerModel extends EntityModel<DredgerEntity> {',
         '    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "dredger"), "main");',
         f'    private static final int[] FINGERS = {{{", ".join(str({"shear": 2, "hook": 0, "claw": 3}[t]) for t in TIPS)}}};',
         '    private final ModelPart root, pivot, mouth, screw, finLeft, finRight;',
         '    private final ModelPart[] jaws = new ModelPart[6], tips = new ModelPart[DredgerPose.ARMS];',
         '    private final ModelPart[][] arms = new ModelPart[DredgerPose.ARMS][DredgerPose.SEGMENTS], fingers = new ModelPart[DredgerPose.ARMS][];',
         '', '    public DredgerModel(ModelPart root) {', '        this.root = root;']
    parent = {p['name']: p['parent'] for p in rig.parts}

    def path(name):
        chain = []
        while name != 'root':
            chain.append(name)
            name = parent[name]
        return 'root' + ''.join(f'.getChild("{c}")' for c in reversed(chain))
    for field, name in (('pivot', 'pivot'), ('mouth', 'mouth'), ('screw', 'screw'), ('finLeft', 'fin_left'), ('finRight', 'fin_right')):
        o.append(f'        {field} = {path(name)};')
    for k in range(6):
        o.append(f'        jaws[{k}] = {path(f"jaw_{k}")};')
    o += ['        for (int i = 0; i < DredgerPose.ARMS; i++) {', '            ModelPart p = pivot;',
          '            for (int j = 0; j < DredgerPose.SEGMENTS; j++) {', '                p = arms[i][j] = p.getChild("arm_" + i + "_" + j);',
          '                ModelPart skin = p.getChild("skin_" + i + "_" + j);',
          f'                skin.xScale = skin.yScale = 1 - 0.5F * j / {SEGMENTS};', '            }',
          '            tips[i] = p.getChild("tip_" + i);', '            fingers[i] = new ModelPart[FINGERS[i]];', '        }']
    for i, t in enumerate(TIPS):
        for b in range({'shear': 2, 'hook': 0, 'claw': 3}[t]):
            full = path(f'finger_{i}_{b}')
            o.append(f'        fingers[{i}][{b}] = tips[{i}]' + full[full.index(f'"tip_{i}")') + len(f'"tip_{i}")'):] + ';')
    o += ['    }', '', '    public static LayerDefinition createBodyLayer() {', '        MeshDefinition mesh = new MeshDefinition();',
          '        PartDefinition root = mesh.getRoot();', '        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();',
          '        p.put("root", root);', '        body(p);']
    arms = [[] for _ in range(6)]
    body = []
    owner = {}
    for p in rig.parts:                                               # un método por brazo: Java limita el tamaño de cada método
        own = int(p['name'].split('_')[1]) if p['name'].startswith('arm_') else owner.get(p['parent'])
        owner[p['name']] = own
        b = 'CubeListBuilder.create()'
        for c in p['cubes']:
            u, v = uv[key(c)]
            b += f'.texOffs({u}, {v}).addBox(' + ', '.join(number(n) for n in (*c['xyz'], *c['size'])) + f', new CubeDeformation({number(-c["inset"])}))'
        pose = ', '.join(number(n) for n in (*p['at'], *p['rot']))
        (body if own is None else arms[own]).append(
            f'        p.put("{p["name"]}", p.get("{p["parent"]}").addOrReplaceChild("{p["name"]}", {b}, PartPose.offsetAndRotation({pose})));')
    o += [f'        arm{i}(p);' for i in range(6)] + ['        return LayerDefinition.create(mesh, 128, 128);', '    }']
    for name, lines in [('body', body)] + [(f'arm{i}', a) for i, a in enumerate(arms)]:
        o += ['', f'    private static void {name}(java.util.Map<String, PartDefinition> p) {{'] + lines + ['    }']
    o += ['''
    @Override
    public void setupAnim(DredgerEntity e, float swing, float amount, float age, float yaw, float pitch) {
        float partial = age - e.tickCount;
        int attack = e.attack();
        float t = e.windup();
        pivot.xRot = pitch * Mth.DEG_TO_RAD;
        pivot.zRot = Mth.sin(age * 0.05F) * 0.03F;
        for (int i = 0; i < DredgerPose.ARMS; i++) {
            boolean cut = e.armCut(i);
            for (int j = 0; j < DredgerPose.SEGMENTS; j++) {
                arms[i][j].yRot = e.poseAngle(i, 2 * j, partial) * Mth.DEG_TO_RAD;
                arms[i][j].xRot = e.poseAngle(i, 2 * j + 1, partial) * Mth.DEG_TO_RAD;
            }
            arms[i][1].visible = !cut;                                                // solo queda el muñón
            float open = i == e.activeArm() && attack == DredgerPose.HOLD ? -0.35F
                    : i == e.activeArm() && attack == DredgerPose.GRAB ? 0.35F : 0.1F * Mth.sin(age * 0.13F + i * 2);
            for (int b = 0; b < fingers[i].length; b++) {
                boolean shear = fingers[i].length == 2;
                fingers[i][b].xRot = shear ? (b == 0 ? -1 : 1) * (0.42F + open) : 0.66F + open;
            }
        }
        boolean stunned = e.exposed();
        float grind = stunned ? 0 : attack == DredgerPose.WHIRL || attack == DredgerPose.HOLD ? 0.7F : attack == DredgerPose.BITE ? 0.5F : 0.06F;
        mouth.zRot = age * grind % Mth.TWO_PI;
        float gape = attack == DredgerPose.WHIRL ? 0.55F : attack == DredgerPose.BITE ? (t < DredgerPose.HIT ? 0.6F * t / DredgerPose.HIT : -0.25F)
                : attack == DredgerPose.HOLD ? 0.35F : 0.05F * Mth.sin(age * 0.1F);
        for (ModelPart jaw : jaws) {
            jaw.xRot = 0.384F - gape;
        }
        screw.zRot = stunned ? 0 : age * 0.45F % Mth.TWO_PI;
        finLeft.zRot = Mth.sin(age * 0.09F) * 0.22F;
        finRight.zRot = -finLeft.zRot;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float alpha) {
        root.render(pose, buffer, light, overlay, r, g, b, alpha);
    }
}''']
    JAVA.write_text('\n'.join(o) + '\n', encoding='utf-8')


if __name__ == '__main__':
    rig = geometry()
    uv, specs = pack(rig)
    texture(uv)
    java(rig, uv)
    print(f'Draga: {len(rig.parts)} huesos, {sum(len(p["cubes"]) for p in rig.parts)} cubos, {len(specs)} redes UV en 128x128.')
