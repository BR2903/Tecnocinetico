package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.bastion.BastionGuardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Guardia del Bastión: pose de ballesta (cargando / apuntando) o de machete; una textura por tipo. */
public class BastionGuardRenderer extends HumanoidMobRenderer<BastionGuardEntity, BastionGuardModel> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "bastion_guard"), "main");

    public BastionGuardRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BastionGuardModel(ctx.bakeLayer(LAYER)), 0.5F);
    }

    @Override
    public void render(BastionGuardEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buf, int light) {
        HumanoidModel.ArmPose arm = HumanoidModel.ArmPose.ITEM;
        if (e.kind() == BastionGuardEntity.Kind.CROSSBOW) {
            arm = e.isCharging() ? HumanoidModel.ArmPose.CROSSBOW_CHARGE
                    : e.isAggressive() ? HumanoidModel.ArmPose.CROSSBOW_HOLD : HumanoidModel.ArmPose.ITEM;
        }
        model.rightArmPose = arm;
        model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        super.render(e, yaw, pt, pose, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BastionGuardEntity e) {
        return ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID,
                "textures/entity/bastion/guard_" + (e.kind() == BastionGuardEntity.Kind.CROSSBOW ? "crossbow" : "blade") + ".png");
    }
}
