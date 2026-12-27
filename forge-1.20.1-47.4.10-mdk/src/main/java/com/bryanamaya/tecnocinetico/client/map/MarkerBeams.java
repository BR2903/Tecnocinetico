package com.bryanamaya.tecnocinetico.client.map;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.map.MapEvents;
import com.bryanamaya.tecnocinetico.map.NavigationData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Rayo de luz (como el de un faro) en cada marcador del Reloj de Navegación con el rayo encendido, del color del marcador.
 * Se ve a cualquier distancia: los que están más allá del terreno cargado se dibujan en su dirección, más cerca, y todos
 * engordan con la distancia para no quedarse en un hilo. Al mirar hacia uno, su nombre y a cuántos bloques está.
 * Hace falta lo mismo que para abrir el mapa: satélite en órbita y el reloj en la muñeca o en la mano.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class MarkerBeams {

    private static final double LABEL_DISTANCE = 10, LABEL_ANGLE = 8;

    private MarkerBeams() {}

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        boolean beams = event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (!beams && event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientMapState.satellite || ClientMapState.markers.isEmpty()
                || !beams && mc.options.hideGui || !MapEvents.hasWatch(mc.player)) {
            return;
        }
        String dim = mc.level.dimension().location().toString();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        if (beams) {
            buffers.endBatch();                                                      // lo pendiente, con su niebla
            RenderSystem.setShaderFogStart(1.0E6F);                                  // el rayo atraviesa la niebla (Nether, lejos)
            RenderSystem.setShaderFogEnd(2.0E6F);
        }
        for (NavigationData.Marker m : ClientMapState.markers) {
            if (!m.dim().equals(dim) || !ClientMapState.beam(m)) {
                continue;
            }
            double dx = m.x() + 0.5 - cam.x, dz = m.z() + 0.5 - cam.z, dist = Math.sqrt(dx * dx + dz * dz);
            if (beams) {
                beam(mc, pose, buffers, m, dx, dz, dist, cam.y, event.getPartialTick());
            } else {
                label(mc, pose, buffers, m, dx, dz, dist, event);
            }
        }
        buffers.endBatch();
        if (beams) {
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
        }
    }

    private static void beam(Minecraft mc, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, NavigationData.Marker m,
                             double dx, double dz, double dist, double camY, float partial) {
        double limit = mc.options.getEffectiveRenderDistance() * 16 * 1.5;           // dentro de lo que dibuja la cámara
        double k = dist > limit ? limit / dist : 1;
        float wide = (float) Math.max(1, Math.min(dist, limit) / 64);
        int bottom = mc.level.getMinBuildHeight();
        float[] rgb = {(m.color() >> 16 & 255) / 255F, (m.color() >> 8 & 255) / 255F, (m.color() & 255) / 255F};
        pose.pushPose();
        pose.translate(dx * k - 0.5, bottom - camY, dz * k - 0.5);                   // renderBeaconBeam suma 0,5 en X y Z
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, 1.0F, mc.level.getGameTime(), 0,
                BeaconRenderer.MAX_RENDER_Y, rgb, 0.2F * wide, 0.25F * wide);
        pose.popPose();
    }

    /** Nombre y distancia sobre el rayo, a la altura de la mirada, solo si se mira hacia él. */
    private static void label(Minecraft mc, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, NavigationData.Marker m,
                              double dx, double dz, double dist, RenderLevelStageEvent event) {
        if (dist < 3) {
            return;
        }
        var camera = event.getCamera();
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        if (Math.abs(Mth.wrapDegrees(yaw - camera.getYRot())) > LABEL_ANGLE) {
            return;
        }
        double near = Math.min(dist, LABEL_DISTANCE), k = near / dist;
        double pitch = Math.toRadians(Mth.clamp(camera.getXRot(), -50F, 50F));
        double y = -Math.tan(pitch) * near + near * 0.09;                            // un poco por encima de la mira
        Component name = Component.literal(m.name());
        Component meters = Component.translatable("map.tecnocinetico.distance", (int) dist);
        float s = 0.0028F * (float) Math.sqrt(near * near + y * y);                  // mismo tamaño en pantalla siempre
        pose.pushPose();
        pose.translate(dx * k, y, dz * k);
        pose.mulPose(camera.rotation());
        pose.scale(-s, -s, s);
        var matrix = pose.last().pose();
        Font font = mc.font;
        font.drawInBatch(name, -font.width(name) / 2F, -10, 0xFF000000 | m.color(), false, matrix, buffers, Font.DisplayMode.SEE_THROUGH,
                0x70000000, LightTexture.FULL_BRIGHT);
        font.drawInBatch(meters, -font.width(meters) / 2F, 0, 0xFFEBDDB8, false, matrix, buffers, Font.DisplayMode.SEE_THROUGH,
                0x70000000, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
