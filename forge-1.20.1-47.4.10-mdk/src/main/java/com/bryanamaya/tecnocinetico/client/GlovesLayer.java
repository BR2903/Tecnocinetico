package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.client.fp.FpDraw;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * El segundo Guante Cinético en tercera persona: el de la mano principal lo dibuja Minecraft (es el objeto que se lleva) y
 * este pone el de la otra, si está libre.
 */
public class GlovesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public GlovesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.KINETIC_GLOVES.get()) || !player.getOffhandItem().isEmpty() || player.isInvisible()) {
            return;
        }
        boolean right = player.getMainArm() == HumanoidArm.LEFT;                        // la mano contraria a la principal
        var mc = Minecraft.getInstance();
        pose.pushPose();
        (right ? getParentModel().rightArm : getParentModel().leftArm).translateAndRotate(pose);
        pose.translate((right ? -1 : 1) / 16F, 9.5F / 16F, 0);
        FpDraw.gloveToArm(pose);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                mc.getModelManager().getModel(FpDraw.part(right ? "kinetic_gloves_right" : "kinetic_gloves_left")));
        pose.popPose();
    }
}
