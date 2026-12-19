package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.RocketLauncherItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Cohete del Lanzacohetes: acelera hasta 2,2 bloques/tick y estalla al tocar algo (potencia 4, no rompe bloques) o a
 * los 8 s. Normal y Cinético: mientras su dueño lleve el lanzacohetes en la mano, giran hacia el punto que mira (guía
 * láser, 128 bloques); el cinético suma un estallido cinético. Perseguidor: sigue al objetivo fijado al disparar (sin
 * objetivo, va recto).
 */
public class GuidedRocketEntity extends ThrowableItemProjectile {

    private static final double MAX_SPEED = 2.2D;

    public GuidedRocketEntity(EntityType<? extends GuidedRocketEntity> type, Level level) {
        super(type, level);
    }

    public enum Kind { NORMAL, KINETIC, SEEKER }

    private Kind kind = Kind.NORMAL;
    @javax.annotation.Nullable
    private java.util.UUID targetId;

    public GuidedRocketEntity(Level level, LivingEntity owner, Kind kind) {
        super(ModEntities.GUIDED_ROCKET.get(), owner, level);
        this.kind = kind;
        setItem(new net.minecraft.world.item.ItemStack(switch (kind) {
            case NORMAL -> ModItems.GUIDED_ROCKET.get();
            case KINETIC -> ModItems.KINETIC_ROCKET.get();
            case SEEKER -> ModItems.SEEKER_ROCKET.get();
        }));
    }

    public Kind kind() {
        return kind;
    }

    /** Perseguidor: objetivo fijado al disparar (null = va recto). */
    public void lockOn(@javax.annotation.Nullable LivingEntity target) {
        targetId = target == null ? null : target.getUUID();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kind.name());
        if (targetId != null) {
            tag.putUUID("Target", targetId);
        }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        try {
            kind = Kind.valueOf(tag.getString("Kind"));
        } catch (IllegalArgumentException e) {
            kind = Kind.NORMAL;
        }
        targetId = tag.hasUUID("Target") ? tag.getUUID("Target") : null;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.GUIDED_ROCKET.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        Vec3 v = getDeltaMovement();
        double sp = Math.min(MAX_SPEED, v.length() + 0.12);
        Vec3 dir = v.lengthSqr() > 1e-6 ? v.normalize() : Vec3.directionFromRotation(getXRot(), getYRot());
        if (kind == Kind.SEEKER) {
            if (!level().isClientSide && targetId != null && tickCount > 2
                    && ((ServerLevel) level()).getEntity(targetId) instanceof LivingEntity t && t.isAlive()) {
                dir = dir.lerp(t.getBoundingBox().getCenter().subtract(position()).normalize(), 0.25).normalize();   // persigue
            }
        } else if (!level().isClientSide && getOwner() instanceof Player p && p.isAlive()
                && p.getMainHandItem().getItem() instanceof RocketLauncherItem && tickCount > 2) {
            Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(128));
            HitResult aim = level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 target = aim.getType() == HitResult.Type.MISS ? end : aim.getLocation();
            dir = dir.lerp(target.subtract(position()).normalize(), 0.2).normalize();      // guía láser
        }
        setDeltaMovement(dir.scale(sp));
        super.tick();
        if (level() instanceof ServerLevel server) {
            server.sendParticles(com.bryanamaya.tecnocinetico.particle.ModParticles.MUZZLE_FLASH.get(), xo, yo, zo, 0, 0.45, 0, 0, 1);   // llama del motor
            server.sendParticles(com.bryanamaya.tecnocinetico.particle.ModParticles.BULLET_SPARK.get(), xo, yo, zo, 1, 0.03, 0.03, 0.03, 0.04);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, xo, yo, zo, 1, 0.05, 0.05, 0.05, 0.0);
            if (tickCount > 160) {
                explode();
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof GuidedRocketEntity);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) {
            explode();
        }
    }

    private void explode() {
        if (isRemoved()) {
            return;
        }
        level().explode(this, getX(), getY(), getZ(), 4.0F, Level.ExplosionInteraction.NONE);
        if (kind == Kind.KINETIC && level() instanceof ServerLevel server) {
            server.sendParticles(com.bryanamaya.tecnocinetico.particle.ModParticles.KINETIC_SPARK.get(), getX(), getY(), getZ(), 50, 0.8, 0.8, 0.8, 0.5);
            KineticGrenadeEntity.kineticBurst(server, position(), 5.0, 12.0F, getOwner());
        }
        discard();
    }
}
