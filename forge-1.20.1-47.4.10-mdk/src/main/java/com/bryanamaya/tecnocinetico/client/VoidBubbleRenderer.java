package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Burbuja del Emisor de Vacío: esfera facetada con una piel que gira despacio. Desde dentro casi no se ve, para no estorbar. */
public class VoidBubbleRenderer extends EntityRenderer<VoidBubbleEntity> {

    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/void_bubble.png");
    private static final int AROUND = 24, UP = 12;

    public VoidBubbleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(VoidBubbleEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt, open = Mth.clamp(age / 7, 0, 1), close = e.closing() ? Mth.clamp((e.closingTicks + pt) / VoidBubbleEntity.FADE, 0, 1) : 0;
        float over = 1 - (1 - open) * (1 - open);
        float r = (float) VoidBubbleEntity.RADIUS * over * (1 - close * close * .35F);
        boolean inside = entityRenderDispatcher.camera.getPosition().distanceTo(e.position()) < r;
        float alpha = (inside ? .30F : .80F) * (1 - close) * (1 + .5F * (1 - open));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(SKIN, false));
        var m = pose.last();
        float spin = age * .0035F;
        for (int i = 0; i < UP; i++) {
            for (int j = 0; j < AROUND; j++) {
                vertex(out, m, r, i, j, spin, alpha);
                vertex(out, m, r, i + 1, j, spin, alpha);
                vertex(out, m, r, i + 1, j + 1, spin, alpha);
                vertex(out, m, r, i, j + 1, spin, alpha);
            }
        }
        super.render(e, yaw, pt, pose, buffers, light);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose m, float r, int i, int j, float spin, float alpha) {
        float a = Mth.PI * i / UP - Mth.HALF_PI, b = Mth.TWO_PI * j / AROUND + spin * 6;
        float x = Mth.cos(a) * Mth.cos(b), y = Mth.sin(a), z = Mth.cos(a) * Mth.sin(b);
        out.vertex(m.pose(), x * r, y * r, z * r).color(1, 1, 1, Math.min(1, alpha)).uv(4F * j / AROUND, 2F * i / UP)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(m.normal(), x, y, z).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(VoidBubbleEntity e) {
        return SKIN;
    }
}
