"""Matriarca del Enjambre (La Nodriza): modelo Java, atlas y brillos a partir de tools/matriarch_rig.py.
python tools/matriarch_gen.py      -> SwarmMatriarchModel.java, textures/entity/swarm_matriarch{,_glow,_rage,_charge}.png
python tools/preview_matriarch.py  para verla (reposo y posturas de combate) antes de probarla en el juego.
"""
import watcher_gen
from matriarch_rig import geometry, pixel
from siege_gen import J
from suppressor_gen import RENDER, finder, layer

SHARED = ('red', 'chrome', 'dark', 'cable', 'rust', 'amber', 'flesh', 'steel')
SINGLE, ARRAYS = ('upper', 'head', 'fetus', 'lining', 'cage', 'torn'), {'arm': 2, 'fore': 2, 'leg': 2, 'shin': 2, 'brood': 6}


def pack(rig):
    return watcher_gen.pack(rig, SHARED)


def java(rig, uv):
    path = finder(rig)
    o = ['package com.bryanamaya.tecnocinetico.entity.client;', '', 'import com.bryanamaya.tecnocinetico.Tecnocinetico;', 'import com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity;',
         'import com.mojang.blaze3d.vertex.PoseStack;', 'import com.mojang.blaze3d.vertex.VertexConsumer;', 'import net.minecraft.client.model.EntityModel;',
         'import net.minecraft.client.model.geom.ModelLayerLocation;', 'import net.minecraft.client.model.geom.ModelPart;', 'import net.minecraft.client.model.geom.PartPose;',
         'import net.minecraft.client.model.geom.builders.*;', 'import net.minecraft.resources.ResourceLocation;', 'import net.minecraft.util.Mth;', '', 'import java.util.HashMap;', 'import java.util.Map;', '',
         '/** Matriarca del Enjambre (La Nodriza). Generado por tools/matriarch_gen.py (no editar a mano). */', 'public class SwarmMatriarchModel extends EntityModel<OverworldGuardianEntity> {',
         '    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "swarm_matriarch"), "main");',
         '    private final ModelPart root, ' + ', '.join(SINGLE) + ';', '    private final ModelPart[] ' + ', '.join(f'{a} = new ModelPart[{n}]' for a, n in ARRAYS.items()) + ';',
         '', '    public SwarmMatriarchModel(ModelPart root) {', '        this.root = root;']
    o += [f'        {n} = {path(n)};' for n in SINGLE] + [f'        {a}[{i}] = {path(f"{a}{i}")};' for a, n in ARRAYS.items() for i in range(n)]
    o += ['    }', ''] + layer(rig, uv) + ["""
    @Override
    public void setupAnim(OverworldGuardianEntity e, float swing, float amount, float age, float yaw, float pitch) {
        upper.resetPose();
        head.resetPose();
        for (int i = 0; i < 2; i++) {
            arm[i].resetPose();
            fore[i].resetPose();
            leg[i].resetPose();
            shin[i].resetPose();
        }
        float partial = age - e.tickCount, rear = e.matriarchPose(0, partial), run = e.matriarchPose(1, partial), slam = e.matriarchPose(2, partial), dead = e.matriarchPose(3, partial),
                reach = e.matriarchPose(4, partial), grab = e.matriarchPose(5, partial), hold = e.matriarchPose(6, partial) * (1 - Math.min(1, amount * 2));
        amount = Math.min(1, amount);
        float lean = -0.16F * rear + 0.2F * run - 0.45F * slam + 0.5F * dead - 0.14F * reach + 0.14F * grab + Mth.sin(age * 0.06F) * 0.015F;
        upper.xRot += lean;
        upper.zRot += Mth.cos(swing * 0.45F) * 0.05F * amount;
        upper.y += -Math.abs(Mth.sin(swing * 0.45F)) * 1.2F * amount - 2 * run + 4 * dead;
        head.yRot += Mth.clamp(yaw, -50, 50) * Mth.DEG_TO_RAD;
        head.xRot += Mth.clamp(pitch, -30, 40) * Mth.DEG_TO_RAD - lean * (1 - dead);
        float beat = 1 + Mth.sin(age * 0.13F) * 0.05F;                                     // la cría del pecho late
        boolean full = e.isVehicle(), broken = e.cage() == 2;                              // con alguien dentro se aparta la cría
        fetus.visible = lining.visible = !full;
        cage.visible = !broken && (e.cage() != 1 || (e.tickCount / 3) % 3 != 0);          // a media vida parpadea
        torn.visible = broken;
        fetus.xScale = fetus.yScale = beat;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1, gait = Mth.cos(swing * 0.45F + i * Mth.PI) * amount * (0.55F + 0.35F * run);
            arm[i].xRot += -lean + gait - 2.35F * slam + rear * (-0.25F + Mth.sin(age * 0.5F + i * Mth.PI) * 0.22F) - 0.5F * dead - 0.75F * reach - 1.15F * grab - 0.12F * hold;
            arm[i].zRot += side * (0.16F * slam - 0.35F * dead - 0.75F * reach + 0.3F * grab - 0.24F * hold);
            fore[i].xRot += -0.45F * Math.max(0, -gait) - 0.3F * slam - 0.35F * rear - 0.3F * reach - 0.5F * grab - 0.3F * hold;
            leg[i].xRot += -gait * 0.8F;
            shin[i].xRot += Math.max(0, gait) * 0.7F;
        }
        for (int i = 0; i < brood.length; i++) {
            brood[i].visible = i >= e.broodOut();
        }
    }""", RENDER]
    (J / 'client/SwarmMatriarchModel.java').write_text('\n'.join(o) + '\n', encoding='utf-8')


def main():
    rig = geometry()
    uv, zones = pack(rig)
    watcher_gen.textures(uv, zones, 'swarm_matriarch', pixel)
    java(rig, uv)
    print('Matriarca:', sum(len(p['cubes']) for p in rig.parts), 'cubos')


if __name__ == '__main__':
    main()
