package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lo que el Misil Nuclear hace en la pantalla de cada jugador: humo del motor, destello, temblor y ceniza que cae en la zona. */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class NuclearClient {

    private static float flash, flashOld, quake;

    private NuclearClient() {}

    public static void tick(NuclearStrikeEntity s) {
        var level = s.level();
        RandomSource r = level.random;
        int t = s.since();
        switch (s.state()) {
            case NuclearStrikeEntity.RISING -> {
                Vec3 at = risePath(s, t).add(s.position());
                for (int i = 0; i < 4; i++) {
                    level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, at.x + r.nextGaussian() * .2, at.y - 1 + r.nextGaussian() * .3, at.z + r.nextGaussian() * .2, 0, -.03, 0);
                }
                level.addAlwaysVisibleParticle(ParticleTypes.FLAME, true, at.x, at.y - 1, at.z, 0, -.3, 0);
            }
            case NuclearStrikeEntity.INCOMING -> {
                int left = NuclearStrikeEntity.FLIGHT - t;
                if (left <= NuclearStrikeEntity.FALL && left > 0) {
                    double y = s.getY() + fallHeight(left) + 3;
                    level.addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE, true, s.getX(), y, s.getZ(), 0, .05, 0);
                    level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, s.getX(), y + 1, s.getZ(), 0, .02, 0);
                }
            }
            case NuclearStrikeEntity.BLAST -> {
                var me = Minecraft.getInstance().player;
                if (me == null) {
                    return;
                }
                double d = me.distanceTo(s);
                if (t <= 8) {
                    flash = Math.max(flash, (float) Mth.clamp(1.25 - d / 190, 0, 1));
                }
                if (t <= 60) {
                    quake = Math.max(quake, (float) (Mth.clamp(1.2 - d / 130, 0, 1) * (1 - t / 70.0)));
                }
                if (d < NuclearStrikeEntity.HOT + 10 && t > 30) {                         // ceniza: la zona sigue caliente
                    for (int i = 0; i < 3; i++) {
                        level.addParticle(ParticleTypes.WHITE_ASH, s.getX() + (r.nextDouble() - .5) * 40, s.getY() + r.nextDouble() * 12, s.getZ() + (r.nextDouble() - .5) * 40, 0, -.02, 0);
                    }
                }
            }
            default -> {}
        }
    }

    /** Altura del misil sobre el blanco cuando le quedan esos ticks. */
    static float fallHeight(float left) {
        return 2.6F * left;
    }

    /** Recorrido al salir del silo: recto hacia delante y luego hacia arriba, cada vez más rápido. */
    static Vec3 risePath(NuclearStrikeEntity s, float t) {
        Vec3 look = Vec3.directionFromRotation(Math.min(s.getXRot(), -10), s.getYRot());
        return look.scale(7 * (1 - Math.exp(-t / 9))).add(0, .055 * t * t, 0);
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            boolean world = Minecraft.getInstance().level != null;
            flashOld = world ? flash : 0;
            flash = world ? Math.max(0, flash - .03F) : 0;
            quake = world ? Math.max(0, quake - .02F) : 0;
        }
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        var me = Minecraft.getInstance().player;
        if (quake <= 0 || me == null) {
            return;
        }
        double t = event.getPartialTick() + me.tickCount;
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 2.9) * 1.7 * quake));
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 3.5 + 1) * 1.3 * quake));
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 2.1 + 2) * 2 * quake));
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post event) {
        float a = Mth.lerp(event.getPartialTick(), flashOld, flash);
        if (a > .01F && event.getOverlay() == VanillaGuiOverlay.VIGNETTE.type()) {
            int alpha = (int) (Mth.clamp(a, 0, 1) * 250);
            event.getGuiGraphics().fill(0, 0, event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), alpha << 24 | 0xFFF6E0);
        }
    }
}
