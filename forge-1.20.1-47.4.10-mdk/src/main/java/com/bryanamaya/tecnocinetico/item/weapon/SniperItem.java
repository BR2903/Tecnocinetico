package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Francotirador (tier 2): cerrojo, 5 balas de rifle, mucho daño a gran distancia y mira telescópica integrada (visor al
 * apuntar, zoom x6,5). Con Balas de Rifle Perseguidoras en el peine (se disparan primero), la bala corrige su
 * trayectoria hacia el enemigo más alineado con la mira (cono de 12°) si lo ve.
 */
public class SniperItem extends LongGunItem {

    private static final double SEEKER_CONE = 12.0D;
    private static final DustParticleOptions SEEKER_TRAIL = new DustParticleOptions(new Vector3f(0.85F, 0.42F, 1.0F), 0.8F);

    public SniperItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.SNIPER, Action.BOLT, stats, properties);
    }

    @Override
    protected boolean integratedScope() {
        return true;
    }

    @Override
    protected boolean seeksFromMagazine() {
        return true;
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        int seekers = seekerLoaded(gun);
        if (seekers > 0) {
            setSeekerLoaded(gun, seekers - 1);
            Vec3 eye = player.getEyePosition();
            LivingEntity t = KineticRounds.seekTarget(level, player, eye, player.getLookAngle(), range(gun), SEEKER_CONE);
            if (t != null) {
                Vec3 to = t.getBoundingBox().getCenter().subtract(eye);
                firePellet(level, player, gun, eye, to.normalize(), aiming, true);
                if (level instanceof ServerLevel server) {                        // estela morada de la corrección
                    int n = (int) Math.min(40, to.length() / 1.5);
                    for (int i = 1; i <= n; i++) {
                        Vec3 p = eye.add(to.scale(i / (double) n));
                        server.sendParticles(SEEKER_TRAIL, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
                return;
            }
        }
        super.shoot(level, player, gun, aiming, charge);
    }
}
