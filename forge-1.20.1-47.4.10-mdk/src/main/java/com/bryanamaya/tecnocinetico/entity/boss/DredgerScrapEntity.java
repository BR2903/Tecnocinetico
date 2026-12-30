package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Trozo de barco que lanza la Draga: avanza despacio (también bajo el agua) y revienta al dar en algo. */
public class DredgerScrapEntity extends ThrowableItemProjectile {

    private static final double GRAVITY = 0.012D;
    public static final double RADIUS = 2.2D;

    public DredgerScrapEntity(EntityType<? extends DredgerScrapEntity> type, Level level) {
        super(type, level);
    }

    /** Lo lanza para que llegue a {@code to} en {@code ticks}. */
    public DredgerScrapEntity(DredgerEntity owner, Vec3 from, Vec3 to, int ticks) {
        super(ModEntities.DREDGER_SCRAP.get(), from.x, from.y, from.z, owner.level());
        setOwner(owner);
        setDeltaMovement(to.subtract(from).scale(1.12 / ticks).add(0, GRAVITY * ticks * 0.5, 0));
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SCRAP_METAL.get();
    }

    @Override
    protected float getGravity() {
        return (float) GRAVITY;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof DredgerPart) && !(e instanceof DredgerEntity);
    }

    @Override
    public void tick() {
        super.tick();
        boolean wet = isInWater();                                                  // ya al día: es lo que miró super.tick() para frenarla
        if (wet) {
            setDeltaMovement(getDeltaMovement().scale(0.99 / 0.8));                    // pesa: el agua no la frena como a una flecha
        }
        if (level() instanceof ServerLevel server) {
            server.sendParticles(wet ? ParticleTypes.BUBBLE : ParticleTypes.SMOKE, getX(), getY() + 0.4, getZ(), 2, 0.25, 0.25, 0.25, 0.01);
            if (tickCount > 100) {
                burst();
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        burst();
    }

    private void burst() {
        if (level().isClientSide || isRemoved()) {
            return;
        }
        if (getOwner() instanceof DredgerEntity boss) {
            boss.scrapBurst(position().add(0, 0.4, 0));
        }
        discard();
    }
}
