package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.client.GlowMask;
import com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** El Espectador: la lente, los pilotos y la punta de la antena brillan en rojo (más fuerte cuando escanea). */
public class SpectatorRenderer extends MobRenderer<SpectatorEntity, SpectatorModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/capataz/spectator.png");
    private static final RenderType GLOW = GlowMask.eyes(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/capataz/spectator_glow.png"));

    public SpectatorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SpectatorModel(ctx.bakeLayer(SpectatorModel.LAYER)), 0.25F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, SpectatorEntity e, float limbSwing, float limbAmount,
                               float pt, float age, float headYaw, float headPitch) {
                float pulse = 0.7F + 0.3F * (float) Math.sin(age * 0.2F);   // respira
                GlowMask.render(getParentModel(), GLOW, pose, buffers, pulse, pulse, pulse, 1.0F);
            }

            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(SpectatorEntity e) {
        return TEXTURE;
    }
}
