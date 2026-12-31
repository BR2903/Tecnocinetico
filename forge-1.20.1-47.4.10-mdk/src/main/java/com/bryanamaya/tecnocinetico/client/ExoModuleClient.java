package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.BioScan;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Cliente de los módulos de clase: teclas de habilidad, marcas del Escáner de Terreno a través de las
 * paredes, Computadora de Tiro (recuadro y distancia del objetivo al apuntar), indicador de sigilo, y la regla de no correr recargando (salvo con Recarga en carrera).
 * Todo el estado es del jugador local.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class ExoModuleClient {

    private static final int SCAN_SHOW_TICKS = 200;
    private static List<BlockPos> ores = List.of(), boxes = List.of();
    private static long scanUntil;
    private static boolean stealth;
    private static int targetId = -1;
    private static double targetDist;

    private ExoModuleClient() {}

    public static void onScan(List<BlockPos> o, List<BlockPos> b) {
        var mc = Minecraft.getInstance();
        ores = o;
        boxes = b;
        scanUntil = mc.level == null ? 0 : mc.level.getGameTime() + SCAN_SHOW_TICKS;
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("message.tecnocinetico.exo_scan", o.size(), b.size()), true);
        }
    }

    public static void setStealth(boolean on) {
        stealth = on;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stealth = false;
        ores = List.of();
        boxes = List.of();
        targetId = -1;
    }

    private static boolean has(LocalPlayer p, java.util.function.Supplier<? extends net.minecraft.world.item.Item> m) {
        return TacticalGear.hasModule(p, m);
    }

    // ------------------------------------------------------------------ teclas y tick

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        var mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        while (ModKeyBindings.EXO_ABILITY.consumeClick()) {
            if (p != null && mc.screen == null) {
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.ExoAbilityPacket(0));
            }
        }
        while (ModKeyBindings.EXO_STEALTH.consumeClick()) {
            if (p != null && mc.screen == null) {
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.ExoAbilityPacket(1));
            }
        }
        if (p == null) {
            return;
        }
        // recargando no se corre (salvo con Recarga en carrera)
        var held = p.getMainHandItem();
        if (p.isSprinting() && (LongGunItem.isLoading(held) || KineticPistolItem.isReloading(held))
                && !has(p, ModItems.SPRINT_RELOAD)) {
            p.setSprinting(false);
        }
        // Computadora de Tiro: el objetivo que miras al apuntar
        targetId = -1;
        if (GunAnimState.aim > 0.5F && has(p, ModItems.FIRE_COMPUTER)) {
            double range = 128;
            Vec3 eye = p.getEyePosition(), look = p.getViewVector(1.0F);
            HitResult block = p.pick(range, 1.0F, false);
            double max = block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(eye);
            Vec3 end = eye.add(look.scale(max));
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, end, p.getBoundingBox().expandTowards(look.scale(max)).inflate(1),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand), max * max);
            if (hit != null) {
                targetId = hit.getEntity().getId();
                targetDist = hit.getLocation().distanceTo(eye);
            }
        }
    }

    // ------------------------------------------------------------------ dibujo en el mundo

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        boolean scan = mc.level.getGameTime() < scanUntil;
        Entity target = targetId >= 0 ? mc.level.getEntity(targetId) : null;
        if (!scan && target == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buf.getBuffer(ExoRenderTypes.XRAY_LINES);
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        if (scan) {
            float fade = Math.min(1.0F, (scanUntil - mc.level.getGameTime()) / 40.0F);
            for (BlockPos b : ores) {
                LevelRenderer.renderLineBox(ps, lines, new AABB(b).deflate(0.02), 0.98F, 0.72F, 0.22F, 0.9F * fade);
            }
            for (BlockPos b : boxes) {
                LevelRenderer.renderLineBox(ps, lines, new AABB(b).deflate(0.02), 0.35F, 0.92F, 0.45F, 0.9F * fade);
            }
        }
        if (target != null) {
            float pt = event.getPartialTick();
            Vec3 at = target.getPosition(pt).subtract(target.position());
            LevelRenderer.renderLineBox(ps, lines, target.getBoundingBox().move(at).inflate(0.1), 1.0F, 0.6F, 0.15F, 1.0F);
        }
        ps.popPose();
        buf.endBatch(ExoRenderTypes.XRAY_LINES);
    }

    // ------------------------------------------------------------------ pantalla

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        var g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth(), h = event.getWindow().getGuiScaledHeight();
        if (targetId >= 0 && mc.level != null && mc.level.getEntity(targetId) instanceof LivingEntity t) {
            String txt = String.format("%.0f m", targetDist);
            g.drawString(mc.font, txt, w / 2 + 8, h / 2 + 8, 0xFFFFB347, true);
            if (BioScan.active(mc.player) && !(t instanceof Player) && !BioScanClient.showing(targetId)) {   // de cerca ya sale en la ficha
                g.drawString(mc.font, t.getDisplayName().getString() + "  " + Math.round(t.getHealth()) + "/" + Math.round(t.getMaxHealth()),
                        w / 2 + 8, h / 2 + 18, 0xFFE0E0E0, true);
            }
        }
        if (stealth) {
            String s = Component.translatable("gui.tecnocinetico.exo_stealth").getString();
            g.drawString(mc.font, s, w / 2 - mc.font.width(s) / 2, h - 72, 0xFF7FD68A, true);
        }
    }

    /** Usado por el apuntado: los Brazos Estabilizadores lo hacen más rápido. */
    public static float aimSpeedFactor(Player p) {
        return TacticalGear.hasModule(p, ModItems.STABILIZER_ARMS) ? 1.6F : 1.0F;
    }
}
