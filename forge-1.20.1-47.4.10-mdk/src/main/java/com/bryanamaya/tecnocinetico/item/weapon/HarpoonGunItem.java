package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.entity.custom.HarpoonEntity;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.rules.WaterBallistics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Arpón Neumático: un virote cada vez, empujado por aire a presión (por eso funciona bajo el agua). Es el arma de alcance
 * del mar: donde las balas se frenan, el virote va recto y con todo su daño; en tierra cae pronto y pega menos.
 */
public class HarpoonGunItem extends LongGunItem {

    public HarpoonGunItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.HARPOON, Action.DRUM, stats, properties);
    }

    @Override
    protected SoundEvent fireSound() {
        return SoundEvents.TRIDENT_THROW;
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        Vec3 look = player.getLookAngle(), from = WeaponEffects.muzzle(player, gun, aiming);
        Vec3 dir = player.getEyePosition().add(look.scale(24)).subtract(from);            // de la boca al centro de la mira
        boolean wet = WaterBallistics.inWater(level, from);
        HarpoonEntity h = new HarpoonEntity(level, player, damage(gun));
        if (WeaponModule.has(gun, WeaponModule.HARPOON_REEL)) {
            h.attachCable();
        }
        h.setPos(from);
        h.shoot(dir.x, dir.y, dir.z, wet ? 2.8F : 2.2F, spread(gun, aiming));
        if (player.getAbilities().instabuild) {
            h.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        }
        level.addFreshEntity(h);
        if (level instanceof ServerLevel server) {                                        // escape de aire
            server.sendParticles(wet ? ParticleTypes.BUBBLE : ParticleTypes.CLOUD, from.x, from.y, from.z, wet ? 14 : 4, 0.08, 0.08, 0.08, 0.04);
        }
    }
}
