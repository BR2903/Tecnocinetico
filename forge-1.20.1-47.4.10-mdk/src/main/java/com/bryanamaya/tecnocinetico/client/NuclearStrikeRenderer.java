package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Misil Nuclear: marca roja (haz y cerco a la distancia que alcanza la onda), el misil subiendo o cayendo y el hongo de humo.
 * Todo sale del tiempo del ataque, sin estado: {@code tools/preview_nuke.py} dibuja lo mismo.
 */
public class NuclearStrikeRenderer extends EntityRenderer<NuclearStrikeEntity> {

    private static final ResourceLocation PUFF = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/nuclear_puff.png");
    private static final int CAP = 64, STEM = 30, BASE = 34;

    private ItemStack missile = ItemStack.EMPTY;

    public NuclearStrikeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NuclearStrikeEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.since() + pt;
        pose.pushPose();
        switch (e.state()) {
            case NuclearStrikeEntity.RISING -> {
                Vec3 at = NuclearClient.risePath(e, t), d = NuclearClient.risePath(e, t + .5F).subtract(at);
                pose.translate(at.x, at.y, at.z);
                missile(pose, buffers, light, (float) Math.toDegrees(Math.atan2(-d.x, -d.z)), (float) Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())), 1 + Math.min(1, t / 12));
            }
            case NuclearStrikeEntity.ARMING, NuclearStrikeEntity.INCOMING -> {
                if (e.shown()) {
                    float left = NuclearStrikeEntity.FLIGHT - t;
                    if (e.state() == NuclearStrikeEntity.INCOMING && left <= NuclearStrikeEntity.FALL && left > 0) {
                        pose.pushPose();
                        pose.translate(0, NuclearClient.fallHeight(left) + 1.5, 0);
                        missile(pose, buffers, light, t * 6, -90, 3);
                        pose.popPose();
                    }
                    mark(pose, buffers, t, e.state() == NuclearStrikeEntity.INCOMING);
                }
            }
            default -> {
                if (t < NuclearStrikeEntity.CLOUD) {
                    cloud(pose, buffers, e, t);
                }
            }
        }
        pose.popPose();
        super.render(e, yaw, pt, pose, buffers, light);
    }

    /** El modelo mira a -Z: {@code pitch} 90 apunta arriba. */
    private void missile(PoseStack pose, MultiBufferSource buffers, int light, float yaw, float pitch, float scale) {
        if (missile.isEmpty()) {
            missile = new ItemStack(ModItems.NUCLEAR_MISSILE.get());
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(missile, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, null, 0);
        pose.popPose();
    }

    private static void mark(PoseStack pose, MultiBufferSource buffers, float t, boolean incoming) {
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());                  // sin textura: color y transparencia
        var m = pose.last().pose();
        float beat = .5F + .5F * Mth.sin(t * (incoming ? .5F : .25F)), a = .25F + .3F * beat;
        for (int k = 0; k < 2; k++) {                                                   // haz
            float w = k == 0 ? .35F : .12F, x = w, z = w;
            for (int i = 0; i < 4; i++) {
                float nx = -z, nz = x;
                wall(out, m, x, z, nx, nz, 0, 110, 1, k == 0 ? .1F : .55F, k == 0 ? .05F : .4F, k == 0 ? a : .7F, 0);
                x = nx;
                z = nz;
            }
        }
        int n = 64;
        for (int i = 0; i < n; i++) {                                                   // cerco: hasta aquí llega la onda
            boolean dash = i % 4 != (int) (t / 4) % 4;
            if (!dash) {
                continue;
            }
            float r = (float) NuclearStrikeEntity.RADIUS, b = Mth.TWO_PI * i / n, c = Mth.TWO_PI * (i + 1) / n;
            wall(out, m, r * Mth.cos(b), r * Mth.sin(b), r * Mth.cos(c), r * Mth.sin(c), -8, 1.5F, 1, .12F, .05F, a, a);
            wall(out, m, r * Mth.cos(b), r * Mth.sin(b), r * Mth.cos(c), r * Mth.sin(c), 1.5F, 7, 1, .12F, .05F, a, 0);
        }
    }

    private static void wall(VertexConsumer out, org.joml.Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1, float r, float g, float b, float low, float high) {
        for (int side = 0; side < 2; side++) {                                          // por los dos lados
            float ax = side == 0 ? x0 : x1, az = side == 0 ? z0 : z1, bx = side == 0 ? x1 : x0, bz = side == 0 ? z1 : z0;
            out.vertex(m, ax, y0, az).color(r, g, b, low).endVertex();
            out.vertex(m, bx, y0, bz).color(r, g, b, low).endVertex();
            out.vertex(m, bx, y1, bz).color(r, g, b, high).endVertex();
            out.vertex(m, ax, y1, az).color(r, g, b, high).endVertex();
        }
    }

    // ------------------------------------------------------------------ hongo

    private void cloud(PoseStack pose, MultiBufferSource buffers, NuclearStrikeEntity e, float t) {
        var cam = entityRenderDispatcher.camera;
        Vector3f right = new Vector3f(cam.getLeftVector()).negate(), up = new Vector3f(cam.getUpVector());
        float h = 36 * (1 - (float) Math.exp(-t / 42)), g = 1 - (float) Math.exp(-t / 36), fade = Mth.clamp((NuclearStrikeEntity.CLOUD - t) / 120, 0, 1);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(PUFF));
        PoseStack.Pose m = pose.last();
        for (int i = 0; i < BASE; i++) {                                                // anillo de polvo que corre por el suelo
            float a = Mth.TWO_PI * i / BASE + hash(i) * .2F, r = 3 + 21 * (1 - (float) Math.exp(-t / 14)) * (.85F + .15F * hash(i + 50));
            puff(out, m, right, up, Mth.cos(a) * r, 1.6F + 1.5F * hash(i + 9) + g, Mth.sin(a) * r, 3.2F + 2 * g, t, i, fade * Mth.clamp((170 - t) / 90, 0, 1), .75F);
        }
        for (int i = 0; i < STEM; i++) {
            float k = (i + .5F) / STEM, a = hash(i + 100) * Mth.TWO_PI + t * .01F, r = (2 + 3 * (1 - k) * (1 - k)) * hash(i + 130);
            puff(out, m, right, up, Mth.cos(a) * r, k * h, Mth.sin(a) * r, 3.4F + 2 * (1 - k), t, i + 100, fade, .3F + .4F * k);
        }
        float big = 3.5F + 8.5F * g, tube = 2 + 3.2F * g;
        for (int i = 0; i < CAP; i++) {                                                 // el sombrero rueda sobre sí mismo
            float a = i * 2.39996F, b = hash(i + 200) * Mth.TWO_PI - t * .045F, r = big * (i % 4 == 0 ? .35F : 1) + tube * Mth.cos(b);
            puff(out, m, right, up, Mth.cos(a) * r, h + tube * .75F * Mth.sin(b) + (i % 4 == 0 ? 2 * g : 0), Mth.sin(a) * r, 3 + 2.6F * g + hash(i + 260), t, i + 200, fade, Mth.sin(b) < -.2F ? .1F : .55F);
        }
        if (t < 9) {                                                                    // bola de fuego
            float r = 2 + 13 * (1 - (1 - t / 9) * (1 - t / 9)), al = 1 - t / 9;
            out = buffers.getBuffer(RenderType.lightning());
            for (int i = 0; i < 8; i++) {
                for (int j = 0; j < 16; j++) {
                    for (int c = 0; c < 4; c++) {
                        float p = Mth.PI * (i + (c == 1 || c == 2 ? 1 : 0)) / 8 - Mth.HALF_PI, q = Mth.TWO_PI * (j + (c >= 2 ? 1 : 0)) / 16;
                        out.vertex(m.pose(), r * Mth.cos(p) * Mth.cos(q), r * Mth.sin(p) + 1, r * Mth.cos(p) * Mth.sin(q)).color(1, .93F, .72F, al).endVertex();
                    }
                }
            }
        }
    }

    private static float hash(int i) {
        return Mth.frac(Mth.sin(i * 12.9898F + 4.1F) * 43758.547F);
    }

    /** Bola de humo de cara a la cámara: blanca y luminosa al principio, naranja y luego gris parda. {@code cool}: cuánto antes se apaga. */
    private static void puff(VertexConsumer out, PoseStack.Pose m, Vector3f right, Vector3f up, float x, float y, float z, float size, float t, int id, float alpha, float cool) {
        if (alpha <= .01F) {
            return;
        }
        float heat = Mth.clamp(1.15F - t / (130 - 80 * cool) + .25F * hash(id + 400), 0, 1), dark = .82F + .3F * hash(id + 500), r, g, b;
        if (heat > .6F) {
            float k = (heat - .6F) / .4F;
            r = 1;
            g = Mth.lerp(k, .56F, .95F);
            b = Mth.lerp(k, .18F, .78F);
        } else {
            float k = heat / .6F;
            r = Mth.lerp(k, .54F * dark, 1);
            g = Mth.lerp(k, .50F * dark, .56F);
            b = Mth.lerp(k, .46F * dark, .18F);
        }
        float s = size / 2 * 1.5F, turn = hash(id + 600) * Mth.TWO_PI + t * .006F * (id % 2 == 0 ? 1 : -1), c = Mth.cos(turn) * s, n = Mth.sin(turn) * s;
        int light = heat > .15F ? LightTexture.FULL_BRIGHT : LightTexture.pack(4, 13);
        for (int k = 0; k < 4; k++) {
            float u = k == 1 || k == 2 ? 1 : 0, v = k < 2 ? 1 : 0, dx = (u * 2 - 1) * c - (1 - v * 2) * n, dy = (u * 2 - 1) * n + (1 - v * 2) * c;
            out.vertex(m.pose(), x + right.x * dx + up.x * dy, y + right.y * dx + up.y * dy, z + right.z * dx + up.z * dy).color(r, g, b, alpha).uv(u, v)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(m.normal(), 0, 1, 0).endVertex();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(NuclearStrikeEntity e) {
        return PUFF;
    }
}
