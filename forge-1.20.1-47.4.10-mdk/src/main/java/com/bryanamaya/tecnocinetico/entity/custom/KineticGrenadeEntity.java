package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Granada Cinética (la dispara el Lanzagranadas): vuela en parábola, rebota en bloques perdiendo velocidad y
 * estalla al tocar a un ser vivo (solo la del lanzagranadas; la de mano rebota) o al agotarse la mecha (2,5 s). La explosión
 * hiere y empuja en un radio de 3 bloques, pero no rompe bloques.
 */
public class KineticGrenadeEntity extends ThrowableItemProjectile {

    public static final int FUSE = 50;

    /** Ticks de mecha restantes al lanzarla (a mano se descuenta lo que se "cocinó"). */
    private int fuse = FUSE;
    /** ¿Estalla al tocar a un ser vivo? (lanzagranadas sí; a mano no, rebota). */
    private boolean impact = true;

    public KineticGrenadeEntity(EntityType<? extends KineticGrenadeEntity> type, Level level) {
        super(type, level);
    }

    /** Granada Cinética (estallido cian, empuja más y sobrecarga máquinas) o de pólvora (fogonazo y humo). */
    private boolean kinetic = true;

    public KineticGrenadeEntity(Level level, LivingEntity shooter, boolean kinetic) {
        super(ModEntities.KINETIC_GRENADE.get(), shooter, level);
        this.kinetic = kinetic;
        setItem(new net.minecraft.world.item.ItemStack(kinetic ? ModItems.KINETIC_GRENADE.get() : ModItems.GRENADE.get()));
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Kinetic", kinetic);
        tag.putInt("Fuse", fuse);
        tag.putBoolean("Impact", impact);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kinetic = !tag.contains("Kinetic") || tag.getBoolean("Kinetic");
        if (tag.contains("Fuse")) {
            fuse = tag.getInt("Fuse");
            impact = tag.getBoolean("Impact");
        }
    }

    public void setFuse(int ticks) {
        this.fuse = Math.max(0, ticks);
    }

    public void setImpact(boolean impact) {
        this.impact = impact;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.KINETIC_GRENADE.get();
    }

    @Override
    protected float getGravity() {
        return 0.045F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (tickCount % 2 == 0) {
                server.sendParticles(kinetic ? ModParticles.KINETIC_SPARK.get() : ParticleTypes.SMOKE, getX(), getY(), getZ(), 1, 0, 0, 0, 0.01);
            }
            if (tickCount >= fuse) {
                explode();
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (hit.getEntity() == getOwner() && tickCount < 10) {
            return;
        }
        if (impact && hit.getEntity() instanceof LivingEntity && !level().isClientSide) {
            explode();
        } else if (!impact) {
            setDeltaMovement(getDeltaMovement().scale(-0.3));                 // la de mano rebota en el cuerpo
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        Vec3 v = getDeltaMovement();
        Vec3 bounced = switch (hit.getDirection().getAxis()) {
            case X -> new Vec3(-v.x, v.y, v.z);
            case Y -> new Vec3(v.x, -v.y, v.z);
            case Z -> new Vec3(v.x, v.y, -v.z);
        };
        bounced = bounced.scale(0.45);
        if (bounced.lengthSqr() < 0.004) {
            bounced = Vec3.ZERO;
        }
        setDeltaMovement(bounced);
        Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        setPos(hit.getLocation().add(n.scale(0.06)));
        if (v.lengthSqr() > 0.02) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_HIT, SoundSource.NEUTRAL, 0.6F, 1.4F);
        }
    }

    private void explode() {
        if (isRemoved()) {
            return;
        }
        level().explode(this, getX(), getY(0.0625), getZ(), 3.0F, com.bryanamaya.tecnocinetico.rules.WeaponTerrain.explosion(this));
        if (level() instanceof ServerLevel server) {
            if (kinetic) {
                server.sendParticles(ModParticles.KINETIC_SPARK.get(), getX(), getY(), getZ(), 40, 0.6, 0.6, 0.6, 0.4);
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 20, 0.8, 0.8, 0.8, 0.2);
                kineticBurst(server, position(), 3.5, 6.0F, getOwner());
            } else {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 14, 0.5, 0.4, 0.5, 0.03);
                server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 16, 0.4, 0.3, 0.4, 0.08);
                server.sendParticles(ModParticles.BULLET_SPARK.get(), getX(), getY(), getZ(), 20, 0.3, 0.3, 0.3, 0.35);   // metralla
            }
        }
        discard();
    }

    /**
     * Estallido cinético de los explosivos de cinetrita (granada y cohete cinéticos): empuja hacia fuera y hace daño
     * que atraviesa armadura a las máquinas de la IA del radio (sobrecarga sus circuitos). Respeta el fuego amigo.
     */
    public static void kineticBurst(ServerLevel level, Vec3 at, double radius, float machineDamage, @javax.annotation.Nullable net.minecraft.world.entity.Entity owner) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius),
                e -> e.isAlive() && !e.isSpectator() && e != owner)) {
            if (owner instanceof net.minecraft.world.entity.player.Player p && com.bryanamaya.tecnocinetico.rules.FriendlyFire.blocks(p, e)) {
                continue;
            }
            Vec3 d = e.position().subtract(at);
            double dist = d.length();
            if (dist > radius) {
                continue;
            }
            Vec3 push = new Vec3(d.x, 0, d.z);
            if (push.lengthSqr() > 1e-4) {
                push = push.normalize().scale(0.6 * (1 - dist / radius));
                e.push(push.x, 0.2, push.z);
                e.hurtMarked = true;
            }
            if (e.getType().is(com.bryanamaya.tecnocinetico.item.custom.KineticRounds.MACHINES)) {
                e.invulnerableTime = 0;
                e.hurt(new net.minecraft.world.damagesource.DamageSource(level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(com.bryanamaya.tecnocinetico.item.custom.KineticRounds.KINETIC_IMPACT), owner),
                        machineDamage * (float) (1 - dist / radius * 0.5));
            }
        }
        level.sendParticles(ModParticles.KINETIC_BURST.get(), at.x, at.y, at.z, 0, radius / 3.0, 0, 0, 1);
    }
}
