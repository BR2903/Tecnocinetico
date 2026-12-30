package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.boss.DredgerEntity;
import com.bryanamaya.tecnocinetico.entity.boss.DredgerPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** La Draga: modelo a escala 2 x {@link DredgerPose#SCALE} y luces rojas (se apagan aturdida, más fuertes al atacar). */
public class DredgerRenderer extends MobRenderer<DredgerEntity, DredgerModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/dredger.png");
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/dredger_glow.png"));

    public DredgerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DredgerModel(ctx.bakeLayer(DredgerModel.LAYER)), 2.0F * DredgerPose.SCALE);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, DredgerEntity e, float swing, float amount,
                               float partial, float age, float yaw, float pitch) {
                float b = e.exposed() ? (e.tickCount / 3 % 3 == 0 ? 0.6F : 0.1F) : e.attack() != 0 ? 1.0F : 0.7F + 0.1F * (float) Math.sin(age * 0.1F);
                getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOW), 15728640, OverlayTexture.NO_OVERLAY, b, b, b, 1.0F);
            }
        });
    }

    @Override
    protected void scale(DredgerEntity e, PoseStack pose, float partial) {
        float s = 2 * DredgerPose.SCALE;
        pose.scale(s, s, s);
    }

    /** Al morir no se tumba de lado: se queda sin fuerza (ver {@code DredgerPose.STUNNED}). */
    @Override
    protected float getFlipDegrees(DredgerEntity e) {
        return 0;
    }

    @Override
    public ResourceLocation getTextureLocation(DredgerEntity e) {
        return TEXTURE;
    }
}
