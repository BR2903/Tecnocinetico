package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.client.GlowMask;
import com.bryanamaya.tecnocinetico.entity.boss.SuppressorEntity;
import com.bryanamaya.tecnocinetico.entity.boss.SuppressorPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** El Supresor: modelo a escala {@link SuppressorPose#SCALE} y luces que laten (más en furia o expuesto) y se apagan al morir. */
public class SuppressorRenderer extends MobRenderer<SuppressorEntity, SuppressorModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/suppressor.png");
    private static final RenderType GLOW = GlowMask.eyes(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/suppressor_glow.png"));

    public SuppressorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SuppressorModel(ctx.bakeLayer(SuppressorModel.LAYER)), 2.4F);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, SuppressorEntity e, float swing, float amount,
                               float partial, float age, float yaw, float pitch) {
                boolean hot = e.enraged() || e.exposed();
                float b = (hot ? 0.85F : 0.65F) + (hot ? 0.15F : 0.12F) * Mth.sin(age * (hot ? 0.36F : 0.14F));
                b *= 1 - e.fallAmount(partial);
                if (b > 0.02F) {
                    GlowMask.render(getParentModel(), GLOW, pose, buffers, b, b, b, 1.0F);
                }
            }
        });
    }

    @Override
    protected void scale(SuppressorEntity e, PoseStack pose, float partial) {
        pose.scale(SuppressorPose.SCALE, SuppressorPose.SCALE, SuppressorPose.SCALE);
    }

    /** Al morir no se tumba de lado: se desploma sobre sí mismo ({@link SuppressorPose#FALL}). */
    @Override
    protected float getFlipDegrees(SuppressorEntity e) {
        return 0;
    }

    @Override
    public ResourceLocation getTextureLocation(SuppressorEntity e) {
        return TEXTURE;
    }
}
