package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.rules.WaterBallistics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lanzallamas (tier 2): mientras se mantiene el clic suelta un chorro de fuego en cono (7 bloques) que quema y
 * hiere a lo que alcance (atraviesa enemigos, no paredes). Con Combustible Cinético hace +30 % de daño (+80 % a máquinas). Usa un Depósito de Combustible por recarga (100
 * unidades, 1 por disparo, 10 disparos/s). No prende bloques.
 */
public class FlamethrowerItem extends LongGunItem {

    private static final double RANGE = 7.0D, CONE_COS = Math.cos(Math.toRadians(14));

    public FlamethrowerItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.HEAVY, Action.AUTO, stats, properties);
    }

    @Override
    protected boolean canReloadNow(ItemStack gun) {
        return getAmmo(gun) <= stats().capacity() / 2;                             // el depósito solo se cambia medio vacío
    }

    @Override
    protected int boxRefill(Player player, ItemStack gun) {
        if (getAmmo(gun) > stats().capacity() / 2 && !player.getAbilities().instabuild) {
            return 0;                                                            // solo se cambia el depósito medio vacío
        }
        return player.getAbilities().instabuild || take(player) ? stats().capacity() - getAmmo(gun) : 0;
    }

    /** Bajo el agua no enciende: solo burbujas, y no gasta combustible. */
    @Override
    protected boolean readyToFire(ServerPlayer player, ItemStack gun) {
        Vec3 muzzle = player.getEyePosition().add(player.getLookAngle());
        if (!WaterBallistics.inWater(player.level(), muzzle)) {
            return true;
        }
        if (player.tickCount % 4 == 0) {
            player.serverLevel().sendParticles(ParticleTypes.BUBBLE, muzzle.x, muzzle.y - 0.2, muzzle.z, 8, 0.15, 0.15, 0.15, 0.1);
        }
        if (player.tickCount % 12 == 0) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4F, 0.7F);
        }
        return false;
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
                t -> t != player && t.isAlive() && !t.isSpectator())) {
            Vec3 to = t.getBoundingBox().getCenter().subtract(eye);
            if (WaterBallistics.water(level, eye, eye.add(to)) >= 1.0) {
                continue;                                                      // el agua apaga el chorro
            }
            if (to.length() > RANGE + 0.5 || to.normalize().dot(look) < CONE_COS) {
                continue;
            }
            if (level.clip(new ClipContext(eye, eye.add(to), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                    .getType() != HitResult.Type.MISS) {
                continue;
            }
            if (com.bryanamaya.tecnocinetico.rules.FriendlyFire.blocks(player, t)) {                // sin fuego amigo: no quema a compañeros
                continue;
            }
            t.invulnerableTime = 0;
            boolean kinetic = com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun);   // Combustible Cinético
            float dmg = damage(gun) * (kinetic ? (t.getType().is(com.bryanamaya.tecnocinetico.item.custom.KineticRounds.MACHINES) ? 1.8F : 1.3F) : 1.0F);
            t.hurt(WeaponDamage.energy(level, player), dmg);
            t.setSecondsOnFire(6);
        }
        if (level instanceof ServerLevel server && player.tickCount % 4 == 0) {
            com.bryanamaya.tecnocinetico.rules.WeaponTerrain.ignite(server, player, eye, look, RANGE);   // quema el terreno
        }
        if (level instanceof ServerLevel server) {
            // chorro: gotas ardiendo con la velocidad de la boquilla (count 0 = velocidad exacta), algo de dispersión
            Vec3 muzzle = WeaponEffects.muzzle(player, gun, aiming);
            var r = player.getRandom();
            WeaponEffects.send(player, gun, aiming, com.bryanamaya.tecnocinetico.network.WeaponEffectPacket.FLAME, look, false);
            if (com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun)) {   // polvo de cinetrita en el chorro
                Vec3 sp = muzzle.add(look.scale(1.5 + r.nextDouble() * 5));
                server.sendParticles(com.bryanamaya.tecnocinetico.particle.ModParticles.KINETIC_SPARK.get(), sp.x, sp.y, sp.z, 2, 0.3, 0.3, 0.3, 0.05);
            }
            if (r.nextFloat() < 0.4F) {                                          // humo negro del combustible
                Vec3 sm = muzzle.add(look.scale(4 + r.nextDouble() * 3));
                server.sendParticles(ParticleTypes.LARGE_SMOKE, sm.x, sm.y + 0.5, sm.z, 1, 0.3, 0.2, 0.3, 0.01);
            }
        }
        if (player.tickCount % 6 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), com.bryanamaya.tecnocinetico.sound.ModSounds.FLAMETHROWER.get(),
                    SoundSource.PLAYERS, 0.9F, 0.9F + player.getRandom().nextFloat() * 0.15F);
        }
    }
}
