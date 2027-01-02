package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Escudo Hidráulico en tercera persona: brazo adelantado al cubrirse y durante el empujón. Las vistas del modelo están calculadas para
 * esta pose en tools/hydraulic_shield_gen.py (arm_matrix): si cambia una, cambia la otra.
 */
public class ShieldClientExtensions implements IClientItemExtensions {

    public static final HumanoidModel.ArmPose BRACE = HumanoidModel.ArmPose.create("TECNOCINETICO_SHIELD", false, ShieldClientExtensions::pose);

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return raised(stack, entity) ? BRACE : HumanoidModel.ArmPose.ITEM;
    }

    /** ¿Está cubriéndose o dando el empujón? */
    public static boolean raised(ItemStack stack, LivingEntity e) {
        return e != null && (e.isUsingItem() && e.getItemInHand(e.getUsedItemHand()) == stack || push(stack, e) > 0);
    }

    /** Recorrido de los pistones (0-1): sale de golpe y vuelve despacio. */
    public static float push(ItemStack stack, LivingEntity e) {
        float t = e == null ? 1000 : HydraulicShieldItem.sincePush(stack, e.level(), Minecraft.getInstance().getFrameTime()) / HydraulicShieldItem.PUSH_TICKS;
        return t >= 1 ? 0 : t < .2F ? Mth.sin((t + .02F) / .22F * Mth.HALF_PI) : 1 - Mth.square((t - .2F) / .8F);
    }

    private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm side) {
        boolean right = side == HumanoidArm.RIGHT;
        var arm = right ? model.rightArm : model.leftArm;
        ItemStack held = entity.getMainArm() == side ? entity.getMainHandItem() : entity.getOffhandItem();
        arm.xRot = -1.25F - .2F * push(held, entity) + Mth.clamp(model.head.xRot, -1.0F, 1.0F) * .6F;
        arm.yRot = (right ? -.35F : .35F) + Mth.clamp(model.head.yRot, -.8F, .8F) * .5F;
        arm.zRot = 0;
    }
}
