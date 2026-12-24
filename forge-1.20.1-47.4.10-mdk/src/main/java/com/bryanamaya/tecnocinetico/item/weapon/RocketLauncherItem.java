package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.entity.custom.GuidedRocketEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Lanzacohetes (tier 3): un cohete cada vez. Cohete normal: mientras tengas el lanzacohetes en la mano sigue el punto
 * al que apuntas (guía láser). Cinético: igual, con estallido cinético (empuja y sobrecarga máquinas). Perseguidor
 * (Mayús+R para cargarlo): fija al enemigo más alineado con la mira al disparar y lo sigue solo. Explosión grande que
 * no rompe bloques.
 */
public class RocketLauncherItem extends LongGunItem {

    public static final double SEEKER_RANGE = 96.0D, SEEKER_CONE = 20.0D;

    public RocketLauncherItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.ROCKET, Action.DRUM, stats, properties);
    }

    @Override
    protected Item seekerAmmo() {
        return ModItems.SEEKER_ROCKET.get();
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        Vec3 look = player.getLookAngle();
        GuidedRocketEntity.Kind kind = KineticRounds.isSeeker(gun) ? GuidedRocketEntity.Kind.SEEKER
                : KineticRounds.is(gun) ? GuidedRocketEntity.Kind.KINETIC : GuidedRocketEntity.Kind.NORMAL;
        GuidedRocketEntity r = new GuidedRocketEntity(level, player, kind);
        if (kind == GuidedRocketEntity.Kind.SEEKER) {
            boolean tracking = WeaponModule.has(gun, WeaponModule.TRACKING_COMPUTER);              // Ordenador de Seguimiento
            r.lockOn(KineticRounds.seekTarget(level, player, player.getEyePosition(), look,
                    tracking ? 140.0D : SEEKER_RANGE, tracking ? SEEKER_CONE * 2 : SEEKER_CONE));
        }
        Vec3 from = WeaponEffects.muzzle(player, gun, aiming);
        r.setPos(from.x, from.y, from.z);
        r.setDeltaMovement(look.scale(0.9));
        level.addFreshEntity(r);
        if (level instanceof ServerLevel server) {
            Vec3 back = player.getEyePosition().subtract(look.scale(1.0));
            server.sendParticles(ParticleTypes.LARGE_SMOKE, back.x, back.y, back.z, 10, 0.2, 0.2, 0.2, 0.05);   // rebufo
            WeaponEffects.send(player, gun, aiming, com.bryanamaya.tecnocinetico.network.WeaponEffectPacket.POWDER_FLASH, from, true);
        }
    }
}
