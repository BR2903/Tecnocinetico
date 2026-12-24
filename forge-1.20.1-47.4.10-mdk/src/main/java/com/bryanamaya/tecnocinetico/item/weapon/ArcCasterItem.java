package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;

import com.bryanamaya.tecnocinetico.particle.ModParticles;
import com.bryanamaya.tecnocinetico.skill.PlayerSkills;
import com.bryanamaya.tecnocinetico.skill.Skill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Arco Voltaico (tier 3): rayo de cinetrita contra el primer ser vivo en la mira (24 bloques) que salta en cadena
 * a otros 4 cercanos (6 bloques), con un 20 % menos de daño en cada salto. Usa Células de Impulso como el Cañón
 * de Impulso (12 descargas por célula; devuelve la célula vacía).
 */
public class ArcCasterItem extends PulseCannonItem {

    private static final double JUMP = 6.0D;
    private static final int CHAIN = 4;

    public ArcCasterItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.ARC, stats, properties);
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(range(gun)));
        int chain = WeaponModule.has(gun, WeaponModule.CHAIN_COIL) ? 7 : CHAIN;               // Bobina de Cadena
        double jump = WeaponModule.has(gun, WeaponModule.IONIZER) ? 10.0D : JUMP;             // Ionizador
        var block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, new AABB(eye, end).inflate(1.0),
                e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable() && !player.isPassengerOfSameVehicle(e) && !e.hasPassenger(player), 0.6F);
        Vec3 from = WeaponEffects.muzzle(player, gun, aiming);
        if (hit == null) {
            WeaponEffects.send(player, gun, aiming, com.bryanamaya.tecnocinetico.network.WeaponEffectPacket.ARC, end, true);
            return;
        }
        List<Entity> struck = new ArrayList<>();
        Entity cur = hit.getEntity();
        float dmg = damage(gun);
        for (int i = 0; i <= chain && cur != null; i++) {
            Vec3 at = cur.getBoundingBox().getCenter();
            if (i == 0) WeaponEffects.send(player, gun, aiming, com.bryanamaya.tecnocinetico.network.WeaponEffectPacket.ARC, at, true);
            else bolt(level, from, at);
            cur.invulnerableTime = 0;
            if (cur.hurt(WeaponDamage.energy(level, player), dmg) && cur instanceof Enemy) {
                PlayerSkills.addXp(player, Skill.WEAPON_HANDLING, 1 + (cur.isAlive() ? 0 : 4));
            }
            struck.add(cur);
            dmg *= 0.8F;
            from = at;
            Vec3 fromF = from;
            cur = level.getEntitiesOfClass(LivingEntity.class, cur.getBoundingBox().inflate(jump),
                            e -> e != player && e.isAlive() && !struck.contains(e) && !e.isSpectator()
                                    && chainTarget(player, e) && clearPath(level, fromF, e))
                    .stream().min(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().distanceToSqr(fromF))).orElse(null);
        }
        if (!struck.isEmpty()) {                                                  // chasquido en el último alcanzado
            Entity last = struck.get(struck.size() - 1);
            level.playSound(null, last.getX(), last.getY(), last.getZ(), com.bryanamaya.tecnocinetico.sound.ModSounds.ARC_FIRE.get(),
                    SoundSource.PLAYERS, 0.6F, 1.3F);
        }
    }

    /** El arco solo salta a enemigos (no a aldeanos, mascotas ni compañeros con el fuego amigo apagado). */
    private static boolean chainTarget(net.minecraft.world.entity.player.Player player, LivingEntity e) {
        if (e instanceof net.minecraft.world.entity.npc.AbstractVillager || e instanceof net.minecraft.world.entity.TamableAnimal tame && tame.isTame()
                || e instanceof net.minecraft.world.entity.animal.IronGolem golem && golem.isPlayerCreated()) {
            return false;
        }
        return !com.bryanamaya.tecnocinetico.rules.FriendlyFire.blocks(player, e)
                && (e instanceof Enemy || e instanceof net.minecraft.world.entity.player.Player || e == player.getLastHurtMob());
    }

    /** Sin paredes entre el último alcanzado y el siguiente. */
    private static boolean clearPath(Level level, Vec3 from, Entity to) {
        return level.clip(new net.minecraft.world.level.ClipContext(from, to.getBoundingBox().getCenter(), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, to)).getType() == HitResult.Type.MISS;
    }

    /** Rayo quebrado entre dos puntos. */
    private static void bolt(Level level, Vec3 a, Vec3 b) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        Vec3 path = b.subtract(a);
        int steps = Math.max(2, (int) (path.length() * 3));
        com.bryanamaya.tecnocinetico.util.ParticleShapes.jaggedLine(server, ParticleTypes.ELECTRIC_SPARK, a, b, steps, 0.25F);         // un paquete por rayo
        com.bryanamaya.tecnocinetico.util.ParticleShapes.line(server, ModParticles.KINETIC_TRACER.get(), a, b, Math.max(1, steps / 3));
        server.sendParticles(ModParticles.KINETIC_SPARK.get(), b.x, b.y, b.z, 6, 0.1, 0.1, 0.1, 0.2);
    }
}
