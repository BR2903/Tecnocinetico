package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.client.GlowMask;
import com.bryanamaya.tecnocinetico.entity.boss.ContainmentAnchorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Ancla de contención: la lámpara late con fuerza en la que toca desviar. */
public class ContainmentAnchorRenderer extends EntityRenderer<ContainmentAnchorEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/containment_anchor.png");
    private static final RenderType GLOW = GlowMask.eyes(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/containment_anchor_glow.png"));

    private final ContainmentAnchorModel model;

    public ContainmentAnchorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        model = new ContainmentAnchorModel(ctx.bakeLayer(ContainmentAnchorModel.LAYER));
        shadowRadius = 0.6F;
    }

    @Override
    public void render(ContainmentAnchorEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        float age = e.tickCount + partial;
        model.setupAnim(e, 0, 0, age, 0, 0);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        float b = e.state() == ContainmentAnchorEntity.PULSING ? 0.55F + 0.45F * Mth.sin(age * 0.32F) : e.state() == ContainmentAnchorEntity.FEEDING ? 0.35F : 0.8F;
        GlowMask.render(model, GLOW, pose, buffers, b, b, b, 1.0F);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ContainmentAnchorEntity e) {
        return TEXTURE;
    }
}
