"""El Supresor y sus anclas: modelos Java, texturas y brillos a partir de tools/suppressor_rig.py.
python tools/suppressor_gen.py    -> SuppressorModel.java, ContainmentAnchorModel.java, SuppressorPose.java,
                                     textures/entity/{suppressor,containment_anchor}{,_glow}.png y build/supresor/comparativa.png
"""
import math
import random
from pathlib import Path

from PIL import Image

from nether_remodel_gen import faces, key, number
from suppressor_rig import ATTACKS, DOOR, FALL, OPEN, PALETTE, POSES, SCALE, anchor, geometry

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / 'src/main/resources/assets/tecnocinetico'
J = ROOT / 'src/main/java/com/bryanamaya/tecnocinetico/entity'


SHARED = ('sculk', 'red', 'glow', 'dark', 'steel', 'bone', 'hot', 'flesh', 'talon', 'metal', 'verdisc', 'rusty', 'hose', 'muscle', 'heart', 'cloth', 'blood')                 # sin bordes: todos sus cubos usan la misma zona


def pack_boxes(specs):
    """Rectángulos máximos con muchos órdenes al azar (semilla fija): aprovecha más el atlas que el empaquetado común."""
    rng = random.Random(1)
    order = sorted(specs, key=lambda k: -specs[k][0] * specs[k][1])
    for attempt in range(4000):
        free, out = [(0, 0, 128, 128)], {}
        for k in order:
            w, h = specs[k]
            fits = [(min(fw - w, fh - h), max(fw - w, fh - h), x, y) for x, y, fw, fh in free if w <= fw and h <= fh]
            if not fits:
                break
            _, _, x, y = min(fits)
            out[k] = (x, y)
            cut = []
            for a, b, fw, fh in free:
                if x >= a + fw or x + w <= a or y >= b + fh or y + h <= b:
                    cut.append((a, b, fw, fh))
                    continue
                cut += [q for q in ((a, b, x - a, fh), (x + w, b, a + fw - x - w, fh), (a, b, fw, y - b), (a, y + h, fw, b + fh - y - h)) if q[2] > 0 and q[3] > 0]
            free = [q for q in set(cut) if not any(o != q and o[0] <= q[0] and o[1] <= q[1] and o[0] + o[2] >= q[0] + q[2] and o[1] + o[3] >= q[1] + q[3] for o in cut)]
        else:
            return out
        order.sort(key=lambda k: -specs[k][0] * specs[k][1] * rng.uniform(.4, 1.6))
    raise ValueError(f'No cabe el atlas: {sum(w * h for w, h in specs.values())}/16384')


def pack(rig):
    """{clave del cubo: (u, v)}, {material compartido: (u, v, ancho, alto)}."""
    cubes = {key(c): c for p in rig.parts for c in p['cubes']}
    boxes = [c for k, c in cubes.items() if k[0] not in SHARED]
    zones = {}
    for m in SHARED:
        sizes = [k[1:] for k in cubes if k[0] == m]
        if sizes:
            zones[m] = (max(math.ceil(2 * (w + d)) for w, _, d in sizes), max(math.ceil(h + d) for _, h, d in sizes))
            boxes.append({'material': m, 'zone': m, 'size': (zones[m][0] / 2, zones[m][1], 0)})      # red de ese ancho y alto
    uv = pack_boxes({key(c): (math.ceil(2 * (c['size'][0] + c['size'][2])) + 1, math.ceil(c['size'][1] + c['size'][2]) + 1) for c in boxes})
    out, area = {}, {}
    for m, (w, h) in zones.items():
        area[m] = (*uv[key({'material': m, 'size': (w / 2, h, 0)})], w, h)
    for k in cubes:
        out[k] = area[k[0]][:2] if k[0] in SHARED else uv[k]
    return out, area


def pixel(mat, x, y, w, h, rng):
    c, k = PALETTE[mat], rng.uniform(.92, 1.07)
    if mat in ('red', 'glow', 'hot'):
        return tuple(min(255, round(v * rng.uniform(.84, 1.05))) for v in c) + (255,)
    if mat == 'sculk':                                                    # parches del Warden, con algún punto de luz y sangre seca
        blot = math.sin(x * .8 + 1.3 * math.sin(y * .5)) + math.sin(y * .9 + 1.7 * math.sin(x * .37))
        v = rng.random()
        c = (70, 214, 206) if v < .012 else (88, 22, 30) if v < .045 and blot > .2 else (26, 96, 102) if blot > 1.1 else (6, 30, 40) if blot < -.6 else c
    elif mat == 'flesh':
        blot = math.sin(x * 1.1 + 1.5 * math.sin(y * .8)) + math.sin(y * 1.2)
        c = (206, 38, 36) if rng.random() < .05 else (138, 34, 40) if blot > .9 else (52, 10, 18) if blot < -.6 else c
    elif mat == 'bone':
        c = (166, 146, 108) if math.sin(x * 2.3) + math.sin(y * .7 + x) < -1 else (228, 214, 176) if rng.random() < .15 else c
    elif mat == 'steel':
        c = (84, 82, 84) if rng.random() < .3 else (126, 90, 70) if rng.random() < .12 else c
    elif mat == 'metal':
        blot = math.sin(x * .6 + 1.2 * math.sin(y * .4)) + math.sin(y * .7)
        c = (134, 88, 62) if blot > .9 else (104, 92, 86) if blot < -.8 else c
    elif mat == 'talon':
        c = (112, 26, 32) if rng.random() < .12 else c
    elif mat == 'verdisc':                                                # sculk endurecido, con costra de óxido
        blot = math.sin(x * .9 + 1.4 * math.sin(y * .6)) + math.sin(y * .8)
        c = (124, 72, 54) if blot < -1.1 else (74, 166, 158) if blot > 1 else c
    elif mat == 'rusty':
        c = (146, 78, 54) if rng.random() < .3 else (78, 40, 38) if rng.random() < .3 else c
    elif mat == 'hose':
        c = (92, 20, 26) if y % 3 == 0 else c
    elif mat == 'muscle':                                                 # fibras a lo largo
        c = (112, 44, 46) if (x * 7) % 5 < 2 else (190, 142, 126) if rng.random() < .2 else c
    elif mat in ('bandage', 'cloth'):                                     # vueltas de tela sucia; en la cara, dos manchas de sangre
        c = (150, 134, 108) if y % 3 == 2 else (206, 194, 168) if rng.random() < .15 else c
        if mat == 'cloth' and rng.random() < .2:
            c = (126, 40, 38)
        for cx in (w * .26, w * .73) if mat == 'bandage' and w > 14 else ():
            far = math.hypot((x + .5 - cx) / 3, (y + .5 - h * .6) / 1.9) + rng.uniform(-.2, .2)
            c = (112, 10, 16) if far < .75 else (150, 34, 34) if far < 1.15 else c
    elif mat == 'blood':
        c = (156, 20, 24) if rng.random() < .25 else c
    elif mat == 'heart':
        blot = math.sin(x * 1.2 + 1.6 * math.sin(y * .9)) + math.sin(y * 1.1)
        c = (246, 72, 56) if blot > 1 else (122, 10, 20) if blot < -.9 else c
    elif mat in ('plate', 'verd', 'bronze', 'pipe', 'number', 'hazard'):   # chapa vieja: óxido, cardenillo, bordes gastados y remaches
        blot = math.sin(x * .9 + w * 1.7) + math.sin(y * .8 + h * 2.3) + math.sin((x + y) * .6 + w)
        if mat == 'number' and w >= 8 and h >= 6:                          # 01 estarcido
            digits = ('111 010', '101 110', '101 010', '101 010', '111 111')
            row, col = y - (h - 5) // 2, x - (w - 7) // 2
            if 0 <= row < 5 and 0 <= col < 7 and digits[row][col] == '1':
                return (214, 214, 200, 255)
        if mat == 'hazard' and (x + y) % 6 < 3:
            c = (34, 30, 30)
        high, low = {'plate': ((158, 98, 62), (56, 62, 80)), 'verd': ((150, 88, 54), (74, 128, 116)), 'bronze': ((158, 110, 62), (80, 52, 42)),
                     'pipe': ((130, 76, 54), (58, 40, 40)), 'number': ((142, 86, 58), (70, 80, 84)), 'hazard': ((130, 78, 48), c)}[mat]
        c = high if blot > (1.9 if mat in ('plate', 'number', 'hazard') else 1.2) else low if blot < -1 else c
        if w > 7 and h > 1 and x in (1, w - 2) and y == h // 2:
            return (178, 164, 148, 255)
        if y == 0 or x == 0:
            k *= 1.2
        elif y == h - 1 or x == w - 1:
            k *= .68
    return tuple(max(0, min(255, round(v * k))) for v in c) + (255,)


def texture(uv, area, name='suppressor'):
    im, glow = Image.new('RGBA', (128, 128)), Image.new('RGBA', (128, 128))
    for m, (u, v, w, h) in area.items():
        rng = random.Random(m + 'supresor')
        for y in range(v, v + h):
            for x in range(u, u + w):
                c = pixel(m, x - u, y - v, 99, 99, rng)
                im.putpixel((x, y), c)
                if m in ('red', 'glow', 'hot') or m == 'heart' and c[0] > 170 or m == 'sculk' and c[1] > 150:
                    glow.putpixel((x, y), c)
    for spec, (u, v) in uv.items():
        if spec[0] in SHARED:
            continue
        rng = random.Random(str(spec) + 'supresor')
        for face, rect in faces(u, v, *spec[1:]).items():
            xs, ys = sorted((rect[0], rect[2])), sorted((rect[1], rect[3]))
            x0, y0, x1, y1 = math.floor(xs[0]), math.floor(ys[0]), math.ceil(xs[1]), math.ceil(ys[1])
            for y in range(y0, y1):
                for x in range(x0, x1):
                    c = pixel(spec[0], x - x0, y - y0, x1 - x0, y1 - y0, rng)
                    im.putpixel((x, y), c)
    im.save(A / f'textures/entity/{name}.png')
    glow.save(A / f'textures/entity/{name}_glow.png')


MOVING = ('body', 'head', 'jaw', 'arm_right', 'arm_left', 'forearm_right', 'forearm_left', 'leg_right', 'leg_left')      # orden de SuppressorPose


def layer(rig, uv, chunk=60):
    """createBodyLayer partido en métodos: Java limita el tamaño de cada uno."""
    rows = []
    for p in rig.parts:
        b = 'CubeListBuilder.create()'
        for c in p['cubes']:
            u, v = uv[key(c)]
            b += f'.texOffs({u}, {v}).addBox(' + ', '.join(number(n) for n in (*c['xyz'], *c['size'])) + f', new CubeDeformation({number(-c["inset"])}))'
        at = ', '.join(number(n) for n in (*p['at'], *p['rot']))
        rows.append(f'        p.put("{p["name"]}", p.get("{p["parent"]}").addOrReplaceChild("{p["name"]}", {b}, PartPose.offsetAndRotation({at})));')
    parts = [rows[k:k + chunk] for k in range(0, len(rows), chunk)]
    o = ['    public static LayerDefinition createBodyLayer() {', '        MeshDefinition mesh = new MeshDefinition();',
         '        Map<String, PartDefinition> p = new HashMap<>();', '        p.put("root", mesh.getRoot());']
    o += [f'        parts{k}(p);' for k in range(len(parts))] + ['        return LayerDefinition.create(mesh, 128, 128);', '    }']
    for k, lines in enumerate(parts):
        o += ['', f'    private static void parts{k}(Map<String, PartDefinition> p) {{'] + lines + ['    }']
    return o


def finder(rig):
    parent = {p['name']: p['parent'] for p in rig.parts}

    def path(name):
        chain = []
        while name != 'root':
            chain.append(name)
            name = parent[name]
        return 'root' + ''.join(f'.getChild("{c}")' for c in reversed(chain))
    return path


def head(cls, entity, layer_name, doc):
    return ['package com.bryanamaya.tecnocinetico.entity.client;', '', 'import com.bryanamaya.tecnocinetico.Tecnocinetico;',
            f'import com.bryanamaya.tecnocinetico.entity.boss.{entity};', 'import com.bryanamaya.tecnocinetico.entity.boss.SuppressorPose;',
            'import com.mojang.blaze3d.vertex.PoseStack;', 'import com.mojang.blaze3d.vertex.VertexConsumer;', 'import net.minecraft.client.model.EntityModel;',
            'import net.minecraft.client.model.geom.ModelLayerLocation;', 'import net.minecraft.client.model.geom.ModelPart;', 'import net.minecraft.client.model.geom.PartPose;',
            'import net.minecraft.client.model.geom.builders.*;', 'import net.minecraft.resources.ResourceLocation;', 'import net.minecraft.util.Mth;', '',
            'import java.util.HashMap;', 'import java.util.Map;', '', f'/** {doc} Generado por tools/suppressor_gen.py (no editar a mano). */',
            f'public class {cls} extends EntityModel<{entity}> {{',
            f'    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "{layer_name}"), "main");']


RENDER = """
    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float alpha) {
        root.render(pose, buffer, light, overlay, r, g, b, alpha);
    }
}"""


def java_boss(rig, uv):
    path = finder(rig)
    o = head('SuppressorModel', 'SuppressorEntity', 'suppressor', 'El Supresor. Las poses de los ataques vienen de {@link SuppressorPose}.')
    o += ['    private final ModelPart root, heart, drill, shieldLeft, shieldRight, hornLeft, hornRight;',
          f'    private final ModelPart[] moving = new ModelPart[{len(MOVING)}], lights = new ModelPart[4], claws = new ModelPart[5], growths = new ModelPart[6];',
          '    private final float[] sample = new float[3];', '', '    public SuppressorModel(ModelPart root) {', '        this.root = root;']
    o += [f'        {f} = {path(n)};' for f, n in (('heart', 'heart'), ('drill', 'drill'), ('shieldLeft', 'shield_left'), ('shieldRight', 'shield_right'), ('hornLeft', 'horn_left'), ('hornRight', 'horn_right'))]
    o += [f'        moving[{k}] = {path(n)};' for k, n in enumerate(MOVING)]
    for arr, stem, count in (('lights', 'shield_light', 4), ('claws', 'claw', 5), ('growths', 'growth', 6)):
        o += [f'        {arr}[{k}] = {path(f"{stem}_{k}")};' for k in range(count)]
    o += ['    }', ''] + layer(rig, uv) + ["""
    private void add(int part, float[] deg, float amount) {
        moving[part].xRot += deg[0] * amount * Mth.DEG_TO_RAD;
        moving[part].yRot += deg[1] * amount * Mth.DEG_TO_RAD;
        moving[part].zRot += deg[2] * amount * Mth.DEG_TO_RAD;
    }

    @Override
    public void setupAnim(SuppressorEntity e, float swing, float amount, float age, float yaw, float pitch) {
        float partial = age - e.tickCount, open = e.openAmount(partial), attack = e.animWeight(partial), dead = e.fallAmount(partial);
        for (ModelPart p : moving) {
            p.resetPose();
        }
        heart.resetPose();
        shieldLeft.resetPose();
        shieldRight.resetPose();
        hornLeft.resetPose();
        hornRight.resetPose();
        float alive = 1 - dead, calm = alive * (1 - open);
        for (int k = 0; k < SuppressorPose.PARTS; k++) {
            add(k, SuppressorPose.OPEN[k], open * alive);
            add(k, SuppressorPose.FALL[k], dead);
            if (attack > 0) {
                SuppressorPose.sample(e.animAttack(), k, e.animTime(partial), sample);
                add(k, sample, attack * alive);
            }
        }
        // andar: pesado, con balanceo del tronco
        amount = Math.min(1, amount) * alive;
        float step = Mth.cos(swing * 0.42F) * amount;
        moving[SuppressorPose.LEG_RIGHT].xRot += step * 0.75F;
        moving[SuppressorPose.LEG_LEFT].xRot -= step * 0.75F;
        moving[SuppressorPose.BODY].zRot += Mth.sin(swing * 0.42F) * amount * 0.07F;
        float loose = 1 - attack;
        moving[SuppressorPose.ARM_RIGHT].xRot -= step * 0.35F * loose;
        moving[SuppressorPose.ARM_LEFT].xRot += step * 0.45F * loose;
        // respirar, y temblar al quedar expuesto
        float breath = Mth.sin(age * (e.enraged() ? 0.13F : 0.07F));
        moving[SuppressorPose.BODY].xRot += (breath * 0.025F + open * Mth.sin(age * 1.7F) * 0.012F) * alive;
        moving[SuppressorPose.JAW].xRot += (breath * 0.05F + 0.04F) * alive;
        moving[SuppressorPose.ARM_LEFT].zRot -= breath * 0.03F * alive;
        moving[SuppressorPose.ARM_RIGHT].zRot += breath * 0.03F * alive;
        moving[SuppressorPose.HEAD].yRot += Mth.clamp(yaw, -40, 40) * Mth.DEG_TO_RAD * calm * (1 - 0.6F * attack);
        moving[SuppressorPose.HEAD].xRot += Mth.clamp(pitch, -25, 25) * Mth.DEG_TO_RAD * calm * (1 - 0.6F * attack);
        moving[SuppressorPose.HEAD].zRot += Mth.sin(age * 0.31F) * Mth.sin(age * 0.047F) * 0.07F * alive;      // tic nervioso
        hornLeft.zRot += Mth.sin(age * 0.09F) * 0.05F;
        hornRight.zRot -= Mth.sin(age * 0.09F + 0.6F) * 0.05F;
        for (int k = 0; k < claws.length; k++) {
            claws[k].resetPose();
            claws[k].xRot += (Mth.sin(age * 0.11F + k * 0.8F) * 0.09F - 0.1F * open) * alive;
        }
        drill.yRot = e.drillAngle(partial);
        // escudo y corazón
        shieldLeft.yRot -= SuppressorPose.DOOR * open * Mth.DEG_TO_RAD;
        shieldRight.yRot += SuppressorPose.DOOR * open * Mth.DEG_TO_RAD;
        for (int k = 0; k < lights.length; k++) {
            lights[k].visible = dead == 0 && e.lightOn(k);
        }
        float beat = age * (open > 0.5F ? 0.5F : e.enraged() ? 0.36F : 0.22F) % Mth.TWO_PI;
        float pulse = dead > 0 ? 0.9F : 1 + 0.13F * Math.max(0, Mth.sin(beat)) + 0.07F * Math.max(0, Mth.sin(beat - 1.1F));
        heart.xScale = heart.yScale = heart.zScale = pulse;
        float grown = dead > 0 ? 0 : Math.max(open, e.enraged() ? 0.75F : 0);
        for (int k = 0; k < growths.length; k++) {
            boolean bolt = k < 4;                                                         // rayos: a golpes; carne: crece y se retuerce
            growths[k].visible = grown > 0.05F && (!bolt || (e.tickCount * 7 + k * 5) / 9 % 5 < (open > 0.5F ? 3 : 1));
            growths[k].xScale = growths[k].yScale = growths[k].zScale = bolt ? 1 : grown;
            growths[k].zRot = bolt ? (e.tickCount / 3 * 37 + k * 11) % 9 * 0.05F - 0.2F : Mth.sin(age * 0.17F + k) * 0.12F;
        }
    }""", RENDER]
    (J / 'client/SuppressorModel.java').write_text('\n'.join(o) + '\n', encoding='utf-8')


def java_anchor(rig, uv):
    path = finder(rig)
    o = head('ContainmentAnchorModel', 'ContainmentAnchorEntity', 'containment_anchor', 'Ancla de contención del Supresor.')
    o = [x for x in o if 'SuppressorPose' not in x]
    o += ['    private final ModelPart root, wheel, red, cyan;', '    private final ModelPart[] turns = new ModelPart[3];', '',
          '    public ContainmentAnchorModel(ModelPart root) {', '        this.root = root;'] + [f'        {f} = {path(n)};' for f, n in (('wheel', 'wheel'), ('red', 'lamp_red'), ('cyan', 'lamp_cyan'))]
    o += [f'        turns[{k}] = {path(f"turn_{k}")};' for k in range(3)] + ['    }', ''] + layer(rig, uv) + ["""
    @Override
    public void setupAnim(ContainmentAnchorEntity e, float swing, float amount, float age, float yaw, float pitch) {
        int state = e.state();
        wheel.zRot = e.wheelAngle(age - e.tickCount);
        red.visible = state == ContainmentAnchorEntity.FEEDING || state == ContainmentAnchorEntity.PULSING;
        cyan.visible = state == ContainmentAnchorEntity.LINKED;
        for (int k = 0; k < turns.length; k++) {
            turns[k].visible = state == ContainmentAnchorEntity.LINKED || state == ContainmentAnchorEntity.PULSING && k < e.turns();
        }
    }""", RENDER]
    (J / 'client/ContainmentAnchorModel.java').write_text('\n'.join(o) + '\n', encoding='utf-8')


def java_pose():
    f = lambda v: f'{v:g}F'
    row = lambda d: '{' + ', '.join('{' + ', '.join(f(x) for x in d.get(p, (0, 0, 0))) + '}' for p in MOVING) + '}'
    by_id = {i: (n, d, h) for n, (i, d, h) in ATTACKS.items()}
    o = ['package com.bryanamaya.tecnocinetico.entity.boss;', '', '/**', ' * Ataques del Supresor: cuánto duran, en qué tick pegan y sus poses. Generado por tools/suppressor_gen.py desde',
         ' * suppressor_rig.py (no editar a mano). Clase común: la usan la entidad (servidor) y el modelo (cliente).', ' */', 'public final class SuppressorPose {', '',
         '    public static final int ' + ', '.join(f'{n} = {i}' for n, (i, _, _) in ATTACKS.items()) + ';',
         '    /** Por id de ataque (0 = ninguno). */',
         '    public static final int[] DURATION = {0, ' + ', '.join(str(by_id[i][1]) for i in sorted(by_id)) + '}, HIT = {0, ' + ', '.join(str(by_id[i][2]) for i in sorted(by_id)) + '};',
         '    public static final int ' + ', '.join(f'{n.upper()} = {k}' for k, n in enumerate(MOVING)) + f', PARTS = {len(MOVING)};',
         f'    public static final float SCALE = {f(SCALE)}, DOOR = {f(DOOR)};',
         f'    public static final float[][] OPEN = {row(OPEN)};', f'    public static final float[][] FALL = {row(FALL)};', '',
         '    /** [ataque][hueso] = {tick, x, y, z, tick, x, y, z...} en grados; vacío si ese hueso no se mueve. */', '    private static final float[][][] KEYS = {', '            {},']
    for i in sorted(by_id):
        rows = []
        for part in MOVING:
            keys = POSES[by_id[i][0]].get(part)
            keys = [(0, 0, 0, 0)] + keys + [(by_id[i][1], 0, 0, 0)] if keys else []
            rows.append('{' + ', '.join(f(v) for q in keys for v in q) + '}')
        o.append('            {' + ',\n                    '.join(rows) + '},')
    o += ['    };', '', '    private SuppressorPose() {}', '', """    /** Giro añadido (grados) de un hueso en ese momento del ataque. */
    public static void sample(int attack, int part, float tick, float[] out) {
        out[0] = out[1] = out[2] = 0;
        if (attack <= 0 || attack >= KEYS.length) {
            return;
        }
        float[] k = KEYS[attack][part];
        for (int i = 0; i + 7 < k.length; i += 4) {
            if (tick >= k[i] && tick <= k[i + 4]) {
                float t = (tick - k[i]) / (k[i + 4] - k[i]);
                t = t * t * (3 - 2 * t);
                for (int a = 0; a < 3; a++) {
                    out[a] = k[i + 1 + a] + (k[i + 5 + a] - k[i + 1 + a]) * t;
                }
                return;
            }
        }
    }
}"""]
    (J / 'boss/SuppressorPose.java').write_text('\n'.join(o) + '\n', encoding='utf-8')


if __name__ == '__main__':
    rig = geometry()
    uv, area = pack(rig)
    texture(uv, area)
    java_boss(rig, uv)
    java_pose()
    print(f'Supresor: {len(rig.parts)} huesos, {sum(len(p["cubes"]) for p in rig.parts)} cubos, {len(uv)} redes UV en 128x128.')
    post = anchor()
    uv, area = pack(post)
    texture(uv, area, 'containment_anchor')
    java_anchor(post, uv)
    import preview_suppressor
    preview_suppressor.main()
