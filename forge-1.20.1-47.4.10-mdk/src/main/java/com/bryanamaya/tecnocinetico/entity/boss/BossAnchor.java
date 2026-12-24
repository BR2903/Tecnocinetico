package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.effect.ModEffects;
import com.bryanamaya.tecnocinetico.entity.custom.AnchorEntity;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Antiaéreo de los jefes (decisión del usuario 2026-12-15: el jetpack hacía fáciles a los jefes). Igual que el
 * Anclador: si un jugador vuela a menos de {@link #RANGE} bloques y el núcleo del jefe lo ve, carga 1 s con un haz de
 * aviso y le pone Lastre de Inercia 3 s (cae y el jetpack se apaga) más un golpe pequeño. Se esquiva cortando la línea
 * de visión o bajando a tiempo. Funciona aparte de los ataques del jefe (no le quita turnos).
 * <p>Lo llevan la Araña de Asedio, la Matriarca, el Fundidor del Abismo, el Devorador de Escoria y el Cabecilla de los
 * Saqueadores. No lo llevan el Vigía de la Red ni el Dragón Corrompido (son peleas en las que hay que volar).
 * <p>Un objeto por jefe (no estático): sigue a un jugador cada vez; en multijugador alterna entre los que vuelan.
 */
public final class BossAnchor {

    public static final double RANGE = 28.0D;
    private static final int CHARGE = 20, COOLDOWN = 80;
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(1.0F, 0.22F, 0.16F), 1.1F);
    private static final DustParticleOptions BEAM_CORE = new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.7F), 0.8F);

    private final Mob boss;
    private final double emitterHeight;
    private Player locked;
    private int charge, cooldown = 40;

    /** @param emitterHeight fracción de la altura del jefe de la que sale el haz (1 = la parte de arriba). */
    public BossAnchor(Mob boss, double emitterHeight) {
        this.boss = boss;
        this.emitterHeight = emitterHeight;
    }

    public boolean charging() {
        return charge > 0;
    }

    private Vec3 emitter() {
        return boss.position().add(0, boss.getBbHeight() * emitterHeight + 0.2D, 0);
    }

    private boolean sees(Player p) {
        Vec3 to = p.position().add(0, p.getBbHeight() * 0.5D, 0);
        return boss.level().clip(new ClipContext(emitter(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss))
                .getType() == HitResult.Type.MISS;
    }

    private static boolean valid(Player p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    /** Llamar en cada tick del servidor mientras el jefe esté activo. */
    public void tick() {
        if (!(boss.level() instanceof ServerLevel server) || !boss.isAlive()) {
            return;
        }
        if (charge > 0) {
            Player p = locked;
            if (p == null || p.isRemoved() || p.level() != boss.level() || !valid(p) || p.distanceTo(boss) > RANGE + 6) {
                reset();
                return;
            }
            charge++;
            Vec3 to = p.position().add(0, p.getBbHeight() * 0.5D, 0);
            if (charge % 2 == 0) {
                ParticleShapes.line(server, BEAM, emitter(), to, (int) (to.distanceTo(emitter()) * 2));
            }
            if (charge >= CHARGE) {
                if (sees(p)) {
                    ParticleShapes.line(server, BEAM_CORE, emitter(), to, (int) (to.distanceTo(emitter()) * 4));
                    server.sendParticles(BEAM, to.x, to.y, to.z, 30, 0.4, 0.6, 0.4, 0.0);
                    p.addEffect(new MobEffectInstance(ModEffects.INERTIA_ANCHOR.get(), 60, 0), boss);
                    p.hurt(com.bryanamaya.tecnocinetico.effect.HazardDamage.of(boss.level(), com.bryanamaya.tecnocinetico.effect.HazardDamage.INERTIA_BEAM, boss), 3.0F);
                    server.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.ANCHOR_PULL.get(), boss.getSoundSource(), 1.6F, 0.9F);
                }
                reset();
            }
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (boss.tickCount % 5 != 0) {
            return;
        }
        Player best = null;
        double bestDist = Double.MAX_VALUE;
        for (Player p : server.getEntitiesOfClass(Player.class, boss.getBoundingBox().inflate(RANGE))) {
            double d = p.distanceTo(boss);
            if (d < RANGE && d < bestDist && valid(p) && !p.hasEffect(ModEffects.INERTIA_ANCHOR.get())
                    && AnchorEntity.airborne(p) && sees(p)) {
                best = p;
                bestDist = d;
            }
        }
        if (best != null) {
            locked = best;
            charge = 1;
            boss.playSound(ModSounds.ANCHOR_CHARGE.get(), 2.2F, 0.8F);
        }
    }

    private void reset() {
        charge = 0;
        locked = null;
        cooldown = COOLDOWN;
    }
}
