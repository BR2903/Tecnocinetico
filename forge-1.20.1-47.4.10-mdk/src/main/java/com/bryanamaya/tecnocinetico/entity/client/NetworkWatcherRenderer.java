package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.client.GlowMask;
import com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Vigía de la Red: modelo x2. Luces rojas; amarillas al cargar un ataque, al rojo blanco en la última fase y a parpadeos cuando está derribado. */
public class NetworkWatcherRenderer extends MobRenderer<OverworldGuardianEntity, NetworkWatcherModel> {

    private static final ResourceLocation TEXTURE = SwarmWaspRenderer.tex("network_watcher");
    private static final RenderType GLOW = GlowMask.eyes(SwarmWaspRenderer.tex("network_watcher_glow"));
    private static final RenderType GLOW_RAGE = GlowMask.eyes(SwarmWaspRenderer.tex("network_watcher_rage"));
    private static final RenderType GLOW_CHARGE = GlowMask.eyes(SwarmWaspRenderer.tex("network_watcher_charge"));

    public NetworkWatcherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NetworkWatcherModel(ctx.bakeLayer(NetworkWatcherModel.LAYER)), 2.4F);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, OverworldGuardianEntity e, float limbSwing,
                               float limbSwingAmount, float pt, float age, float headYaw, float headPitch) {
                int m = e.mode();
                if ((m == 3 || e.isDeadOrDying()) && e.tickCount % 7 > 1) {
                    return;
                }
                RenderType rt = (m == 1 || m == 2 || m == 4 || m == 5 || m == 7) && (e.tickCount / 2) % 2 == 0 ? GLOW_CHARGE : e.phase() == 3 ? GLOW_RAGE : GLOW;
                GlowMask.render(getParentModel(), rt, pose, buffers, 1.0F, 1.0F, 1.0F, 1.0F);
            }
        });
    }

    @Override
    protected void scale(OverworldGuardianEntity e, PoseStack pose, float pt) {
        pose.scale(2.0F, 2.0F, 2.0F);
    }

    @Override
    protected float getFlipDegrees(OverworldGuardianEntity e) {
        return 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(OverworldGuardianEntity e) {
        return TEXTURE;
    }
}
