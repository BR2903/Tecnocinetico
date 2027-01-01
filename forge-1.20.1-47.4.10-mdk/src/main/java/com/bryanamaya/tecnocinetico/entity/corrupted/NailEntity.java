package com.bryanamaya.tecnocinetico.entity.corrupted;

import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.lore.CapatazAdaptation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Clavo de la clavadora del Armazón: se ve venir y se puede esquivar. No se recoge y no hiere a otros Lotes de su bando. */
public class NailEntity extends AbstractArrow {

    public static final float SPEED = 2.2F;

    public NailEntity(EntityType<? extends NailEntity> type, Level level) {
        super(type, level);
        pickup = Pickup.DISALLOWED;
    }

    public NailEntity(Level level, LivingEntity shooter) {
        super(ModEntities.NAIL.get(), shooter, level);
        pickup = Pickup.DISALLOWED;
        setBaseDamage(1.36D);                                                    // x velocidad 2,2 = 3 de daño
        setSoundEvent(SoundEvents.CHAIN_HIT);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof Mob m && CapatazAdaptation.isLote(m)
                && NetworkHack.hacked(m) == (getOwner() != null && NetworkHack.hacked(getOwner())));
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.CHAIN_HIT;
    }

    @Override
    protected void tickDespawn() {
        if (inGroundTime > 100) {                                                // clavado 5 s: no se acumulan
            discard();
        }
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }
}
