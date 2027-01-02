package com.bryanamaya.tecnocinetico.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Pica de Varilla en tercera persona: el brazo la lleva tumbada hacia delante y, al golpear, da una estocada en lugar del
 * tajo de Minecraft. La pose se calcula antes que la animación de ataque del juego, así que aquí se le resta lo que esa
 * animación va a sumar. Vista previa: tools/preview_pike_tp.py.
 */
public class PikeClientExtensions implements IClientItemExtensions {

    public static final HumanoidModel.ArmPose PIKE = HumanoidModel.ArmPose.create("TECNOCINETICO_PIKE", false, PikeClientExtensions::pose);

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return hand == InteractionHand.MAIN_HAND ? PIKE : HumanoidModel.ArmPose.ITEM;
    }

    private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm side) {
        boolean right = side == HumanoidArm.RIGHT;
        var arm = right ? model.rightArm : model.leftArm;
        float s = right ? 1 : -1, t = Mth.clamp(model.attackTime, 0, 1);
        boolean hitting = t > 0 && entity.swingingArm == InteractionHand.MAIN_HAND;
        float stab = hitting ? stab(t) : 0;
        arm.xRot = -1.2F - .3F * stab + Mth.clamp(model.head.xRot, -1.0F, 1.0F) * .8F;
        arm.yRot = s * (-.12F - .1F * stab) + Mth.clamp(model.head.yRot, -.8F, .8F) * .6F;
        arm.zRot = 0;
        if (hitting) {                                                             // HumanoidModel.setupAttackAnimation, al revés
            float body = Mth.sin(Mth.sqrt(t) * Mth.TWO_PI) * .2F * s, f = 1 - (1 - t) * (1 - t) * (1 - t) * (1 - t);
            arm.xRot += Mth.sin(f * Mth.PI) * 1.2F + Mth.sin(t * Mth.PI) * -(model.head.xRot - .7F) * .75F;
            arm.yRot -= body * 3;
            arm.zRot += Mth.sin(t * Mth.PI) * .4F;
        }
    }

    private static float stab(float t) {
        return t < .3F ? Mth.sin(t / .3F * Mth.HALF_PI) : 1 - smooth((t - .3F) / .7F);
    }

    /** Predicado "stab" del modelo: lo que lleva avanzado la estocada (0-1); cada tramo desliza la pica hacia delante sin inclinarla. */
    public static float stab(LivingEntity e) {
        float t = e == null || e.swingingArm != InteractionHand.MAIN_HAND ? 0 : e.getAttackAnim(net.minecraft.client.Minecraft.getInstance().getFrameTime());
        return t > 0 ? stab(t) : 0;
    }

    private static float smooth(float x) {
        return x * x * (3 - 2 * x);
    }
}
