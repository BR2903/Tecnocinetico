package com.bryanamaya.tecnocinetico.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

/** Zona de golpe de la Draga: un trozo de brazo ({@link #arm} 0-5, con su propia vida) o del casco (-1: cuenta como el cuerpo). */
public class DredgerPart extends PartEntity<DredgerEntity> {

    public final int arm;
    private final EntityDimensions size;

    public DredgerPart(DredgerEntity parent, int arm, float size) {
        super(parent);
        this.arm = arm;
        this.size = EntityDimensions.scalable(size, size);
        refreshDimensions();
    }

    /** Coloca el centro de la zona en {@code c}. */
    void place(Vec3 c) {
        xo = xOld = getX();
        yo = yOld = getY();
        zo = zOld = getZ();
        setPos(c.x, c.y - size.height / 2, c.z);
    }

    @Override
    public boolean isPickable() {
        return getParent().isAlive() && (arm < 0 || !getParent().armCut(arm));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return isPickable() && !isInvulnerableTo(source) && getParent().hurtPart(this, source, amount);
    }

    @Override
    public boolean is(Entity e) {
        return this == e || getParent() == e;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
