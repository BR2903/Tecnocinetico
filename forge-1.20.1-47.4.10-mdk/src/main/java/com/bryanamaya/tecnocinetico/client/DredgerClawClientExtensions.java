package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Garra de la Draga: con un mob agarrado, el brazo se levanta hacia delante. */
public class DredgerClawClientExtensions implements IClientItemExtensions {

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return DredgerClawItem.holding(stack) ? HumanoidModel.ArmPose.BLOCK : HumanoidModel.ArmPose.ITEM;
    }
}
