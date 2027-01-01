package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Esfera del Rifle de Singularidad. En vuelo, nulita con dos anillos de inercita que giran. Abierta, la esfera se oscurece, los
 * anillos se separan y aceleran y unas estelas caen hacia ella desde el borde de su alcance (es el aviso de hasta dónde llega);
 * los últimos ticks se encoge y, al implosionar, sale una onda. Textura de tools/singularity_rifle_gen.py (64x64: nulita, inercita, claro).
 */
public class SingularityRenderer extends EntityRenderer<SingularityEntity> {

    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/singularity.png"),
            VEIL = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/void_bubble.png");
    private static final int AROUND = 16, UP = 8, STREAKS = 56;

    public SingularityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SingularityEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt, t = e.since() + pt;
        pose.pushPose();
        if (e.state() == SingularityEntity.FLYING) {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN));
            sphere(out, pose, .27F, age * 6, 1, 1, .5F, .5F);
            ring(out, pose, .42F, .11F, age * 17, 24, 0);
            ring(out, pose, .55F, .11F, -age * 13, 78, 40);
        } else if (e.state() == SingularityEntity.OPEN) {
            float in = Mth.clamp(t / 8, 0, 1), end = Mth.clamp((t - (SingularityEntity.PULL - 7)) / 7, 0, 1), size = (1 - (1 - in) * (1 - in)) * (1 - end * end);
            float spin = t * 16 + t * t * .45F, beat = 1 + .05F * Mth.sin(t * 1.3F);
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN));
            sphere(out, pose, Mth.lerp(in, .27F, .62F) * (1 - end * .9F) * beat, age * 9, Mth.lerp(in, 1, .13F), 1, .5F, .5F);      // casi negra
            ring(out, pose, .42F + .78F * size, .2F, spin, 24, 0);
            ring(out, pose, .55F + 1.05F * size, .2F, -spin * .8F, 78, 40);
            ring(out, pose, .62F + 1.45F * size, .2F, spin * .6F, 50, 115);
            out = buffers.getBuffer(RenderType.entityTranslucentEmissive(VEIL, false));
            sphere(out, pose, .05F + .95F * size, -age * 14, 1, .8F, 2, 1);
            out = buffers.getBuffer(RenderType.entityTranslucentEmissive(SKIN, false));
            streaks(out, pose, e.getId(), t, in * (1 - end));
        } else {
            float k = Mth.clamp(t / SingularityEntity.FADE, 0, 1), r = 7 * (1 - (1 - k) * (1 - k));
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(VEIL, false));
            sphere(out, pose, r, age * 3, 1, .9F * (1 - k), 4, 2);
            if (k < .5F) {
                out = buffers.getBuffer(RenderType.entityTranslucentEmissive(SKIN, false));
                pose.pushPose();
                float flash = .2F + 2.2F * k;
                PoseStack.Pose m = pose.last();
                ball(out, m, flash, 1, 1 - 2 * k, .1F, .6F, .3F, .3F);
                pose.popPose();
            }
        }
        pose.popPose();
        super.render(e, yaw, pt, pose, buffers, light);
    }

    private static void sphere(VertexConsumer out, PoseStack pose, float r, float turn, float shade, float alpha, float us, float vs) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.XP.rotationDegrees(25));
        ball(out, pose.last(), r, shade, alpha, 0, 0, us, vs);
        pose.popPose();
    }

    private static void ball(VertexConsumer out, PoseStack.Pose m, float r, float shade, float alpha, float u, float v, float us, float vs) {
        for (int i = 0; i < UP; i++) {
            for (int j = 0; j < AROUND; j++) {
                for (int c = 0; c < 4; c++) {
                    int ii = i + (c == 1 || c == 2 ? 1 : 0), jj = j + (c >= 2 ? 1 : 0);
                    float a = Mth.PI * ii / UP - Mth.HALF_PI, b = Mth.TWO_PI * jj / AROUND;
                    float x = Mth.cos(a) * Mth.cos(b), y = Mth.sin(a), z = Mth.cos(a) * Mth.sin(b);
                    vertex(out, m, x * r, y * r, z * r, shade, alpha, u + us * jj / AROUND, v + vs * ii / UP, x, y, z);
                }
            }
        }
    }

    /** Aro de sección rectangular: {@code tilt} y {@code head} lo orientan y {@code spin} lo hace girar sobre sí mismo. */
    private static void ring(VertexConsumer out, PoseStack pose, float r, float w, float spin, float tilt, float head) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(head + spin * .35F));
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        PoseStack.Pose m = pose.last();
        float in = r - w * .55F, h = w / 2;
        for (int j = 0; j < AROUND; j++) {
            float a = Mth.TWO_PI * j / AROUND, b = Mth.TWO_PI * (j + 1) / AROUND, u0 = .5F + .5F * (j % 4) / 4, u1 = u0 + .125F;
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            quad(out, m, ca * r, -h, sa * r, ca * r, h, sa * r, cb * r, h, sb * r, cb * r, -h, sb * r, u0, u1, 0, .5F, 1, ca, 0, sa);
            quad(out, m, ca * in, -h, sa * in, ca * in, h, sa * in, cb * in, h, sb * in, cb * in, -h, sb * in, u0, u1, 0, .5F, .6F, -ca, 0, -sa);
            quad(out, m, ca * in, h, sa * in, ca * r, h, sa * r, cb * r, h, sb * r, cb * in, h, sb * in, u0, u1, .05F, .3F, .9F, 0, 1, 0);
            quad(out, m, ca * in, -h, sa * in, ca * r, -h, sa * r, cb * r, -h, sb * r, cb * in, -h, sb * in, u0, u1, .05F, .3F, .5F, 0, -1, 0);
        }
        pose.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose m, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float u0, float u1, float v0, float v1, float shade, float nx, float ny, float nz) {
        vertex(out, m, x0, y0, z0, shade, 1, u0, v1, nx, ny, nz);
        vertex(out, m, x1, y1, z1, shade, 1, u0, v0, nx, ny, nz);
        vertex(out, m, x2, y2, z2, shade, 1, u1, v0, nx, ny, nz);
        vertex(out, m, x3, y3, z3, shade, 1, u1, v1, nx, ny, nz);
    }

    /** Estelas que nacen en el borde del alcance y caen al centro cada vez más deprisa, curvándose. */
    private static void streaks(VertexConsumer out, PoseStack pose, int seed, float t, float alpha) {
        PoseStack.Pose m = pose.last();
        float max = (float) SingularityEntity.RADIUS;
        for (int i = 0; i < STREAKS; i++) {
            float h = Mth.frac(Mth.sin((i + 1) * 12.9898F + seed * .37F) * 43758.547F), g = Mth.frac(h * 97.13F), life = t * (.035F + .02F * g) + h;
            float f = Mth.frac(life), head = max * (1 - f * f), tail = Math.min(max, head + .35F + 1.5F * f), y = g * 2 - 1, flat = Mth.sqrt(1 - y * y), a = h * 40;
            if (head < .9F) {
                continue;
            }
            float show = alpha * Math.min(1, f * 4) * .85F, w = .035F + .02F * h;
            float ah = a + 1.6F / (head * .25F + 1), at = a + 1.6F / (tail * .25F + 1);
            float hx = Mth.cos(ah) * flat * head, hy = y * head, hz = Mth.sin(ah) * flat * head, tx = Mth.cos(at) * flat * tail, ty = y * tail, tz = Mth.sin(at) * flat * tail;
            float sx = -Mth.sin(ah) * w, sz = Mth.cos(ah) * w;
            vertex(out, m, hx - sx, hy, hz - sz, 1, show, .1F, .6F, 0, 1, 0);                  // dos cintas cruzadas: se ven desde cualquier lado
            vertex(out, m, hx + sx, hy, hz + sz, 1, show, .4F, .6F, 0, 1, 0);
            vertex(out, m, tx, ty, tz, 1, 0.02F, .4F, .9F, 0, 1, 0);
            vertex(out, m, tx, ty, tz, 1, 0.02F, .1F, .9F, 0, 1, 0);
            vertex(out, m, hx, hy - w, hz, 1, show, .1F, .6F, 0, 1, 0);
            vertex(out, m, hx, hy + w, hz, 1, show, .4F, .6F, 0, 1, 0);
            vertex(out, m, tx, ty, tz, 1, 0.02F, .4F, .9F, 0, 1, 0);
            vertex(out, m, tx, ty, tz, 1, 0.02F, .1F, .9F, 0, 1, 0);
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose m, float x, float y, float z, float shade, float alpha, float u, float v, float nx, float ny, float nz) {
        out.vertex(m.pose(), x, y, z).color(shade, shade, Math.min(1, shade * 1.15F), Mth.clamp(alpha, 0, 1)).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(m.normal(), nx, ny, nz).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(SingularityEntity e) {
        return SKIN;
    }
}
