package com.bryanamaya.tecnocinetico.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

/**
 * La carga colgada de la grúa durante la pelea (fuera de ella son bloques). Servidor y cliente calculan su altura con el
 * mismo reloj a partir del estado: así cae suave sin mandar posiciones. No se guarda: la crea {@link ContainmentRig}.
 */
public class CraneLoadEntity extends Entity {

    public static final int UP = 0, FALLING = 1, DOWN = 2, RAISING = 3;
    /** Ticks de la caída y de la subida; bloques que recorre. */
    public static final int FALL_TICKS = 12, RAISE_TICKS = 80, LIFT = 9;

    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(CraneLoadEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> GROUND = SynchedEntityData.defineId(CraneLoadEntity.class, EntityDataSerializers.INT);

    private int timer;

    public CraneLoadEntity(EntityType<? extends CraneLoadEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void place(double x, int ground, double z) {
        entityData.set(GROUND, ground);
        setPos(x, ground + LIFT, z);
        xo = xOld = x;
        yo = yOld = getY();
        zo = zOld = z;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(STATE, (byte) UP);
        entityData.define(GROUND, 0);
    }

    public int state() {
        return entityData.get(STATE);
    }

    public int ground() {
        return entityData.get(GROUND);
    }

    void setState(int state) {
        entityData.set(STATE, (byte) state);
        timer = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && level().isClientSide) {
            timer = 0;
        }
    }

    @Override
    public void tick() {
        baseTick();
        timer++;
        float t = switch (state()) {
            case FALLING -> 1 - Math.min(1, timer * timer / (float) (FALL_TICKS * FALL_TICKS));
            case DOWN -> 0;
            case RAISING -> Math.min(1, timer / (float) RAISE_TICKS);
            default -> 1;
        };
        setPos(getX(), ground() + LIFT * t, getZ());
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {}

    /** Quieta hace de obstáculo (el jefe la aparta, ver {@link SuppressorEntity#canCollideWith}). */
    @Override
    public boolean canBeCollidedWith() {
        return state() == DOWN || state() == UP;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, LIFT + 3, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
