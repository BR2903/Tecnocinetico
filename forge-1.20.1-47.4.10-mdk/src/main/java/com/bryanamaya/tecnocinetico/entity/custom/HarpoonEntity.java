package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Virote de Arpón en vuelo. Bajo el agua va recto y rápido y hace todo el daño; fuera pesa mucho y hace el
 * {@link #DRY_DAMAGE}. Atraviesa el blindaje de las máquinas (no es una flecha que rebote). Tras dar a alguien cae y se
 * recoge, como los que se clavan en un bloque.
 */
public class HarpoonEntity extends AbstractArrow {

    public static final float DRY_DAMAGE = 0.6F;

    private float damage = 20.0F;
    private boolean spent;

    public HarpoonEntity(EntityType<? extends HarpoonEntity> type, Level level) {
        super(type, level);
    }

    public HarpoonEntity(Level level, LivingEntity shooter, float damage) {
        super(ModEntities.HARPOON.get(), shooter, level);
        this.damage = damage;
        setSoundEvent(SoundEvents.TRIDENT_HIT_GROUND);
    }

    @Override
    public void tick() {
        super.tick();
        if (inGround || spent) {
            return;
        }
        if (isInWater()) {
            setDeltaMovement(getDeltaMovement().add(0, 0.042, 0));               // casi no cae (la flecha normal baja 0,05)
            if (level().isClientSide) {
                level().addParticle(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 0, 0, 0);
            }
        } else {
            setDeltaMovement(getDeltaMovement().add(0, -0.03, 0));               // fuera del agua, pesado
        }
    }

    @Override
    protected float getWaterInertia() {
        return spent ? 0.8F : 0.99F;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return !spent && super.canHitEntity(e);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        spent = true;
        if (!level().isClientSide) {
            boolean wet = isInWater() || target.isInWater();
            target.invulnerableTime = 0;
            target.hurt(WeaponDamage.bullet(level(), getOwner()), damage * (wet ? 1.0F : DRY_DAMAGE));
        }
        setDeltaMovement(getDeltaMovement().multiply(-0.02, -0.1, -0.02));
        playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected ItemStack getPickupItem() {
        return new ItemStack(ModItems.HARPOON_BOLT.get());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("HarpoonDamage", damage);
        tag.putBoolean("Spent", spent);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HarpoonDamage")) {
            damage = tag.getFloat("HarpoonDamage");
        }
        spent = tag.getBoolean("Spent");
    }
}
