package com.bryanamaya.tecnocinetico.entity.boss;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * Ancla de contención: alimenta el escudo del {@link SuppressorEntity}. Clic derecho en la que late gira su volante; con
 * {@link #TURNS} vueltas queda desviada. No se guarda con el mundo: la crea, la repone y la quita el jefe.
 */
public class ContainmentAnchorEntity extends Entity {

    public static final int FEEDING = 0, PULSING = 1, LINKED = 2, OFF = 3;
    public static final int TURNS = 3, TURN_TICKS = 10;

    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(ContainmentAnchorEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> TURN = SynchedEntityData.defineId(ContainmentAnchorEntity.class, EntityDataSerializers.BYTE);

    @Nullable
    private SuppressorEntity boss;
    private int nextTurn;
    private float wheel, wheelOld;

    public ContainmentAnchorEntity(EntityType<? extends ContainmentAnchorEntity> type, Level level) {
        super(type, level);
    }

    void bind(SuppressorEntity owner) {
        boss = owner;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(STATE, (byte) FEEDING);
        entityData.define(TURN, (byte) 0);
    }

    public int state() {
        return entityData.get(STATE);
    }

    void setState(int state) {
        entityData.set(STATE, (byte) state);
    }

    public int turns() {
        return entityData.get(TURN);
    }

    void resetTurns() {
        entityData.set(TURN, (byte) 0);
    }

    /** Una vuelta más; true si con ella queda desviada. */
    boolean addTurn() {
        entityData.set(TURN, (byte) Math.min(TURNS, turns() + 1));
        return turns() >= TURNS;
    }

    /** Centro de la lámpara. */
    public Vec3 lamp() {
        return position().add(0, 1.9, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            wheelOld = wheel;
            wheel += (turns() * Mth.HALF_PI - wheel) * 0.25F;
            return;
        }
        if (boss == null || boss.isRemoved() || boss.isDeadOrDying()) {
            discard();
            return;
        }
        if (state() == PULSING && level() instanceof ServerLevel server) {
            if (tickCount % 20 == 0) {                                                // late: se oye y se ve de lejos
                server.playSound(null, blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 3.0F, 1.4F);
            }
            if (tickCount % 4 == 0) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 2.6, getZ(), 3, 0.2, 0.5, 0.2, 0.05);
            }
        }
    }

    public float wheelAngle(float partial) {
        return Mth.lerp(partial, wheelOld, wheel);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (boss == null || tickCount < nextTurn) {
            return InteractionResult.CONSUME;
        }
        nextTurn = tickCount + TURN_TICKS;
        boolean turned = boss.turn(this, player);
        level().playSound(null, blockPosition(), turned ? SoundEvents.CHAIN_PLACE : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.5F, 0.6F + 0.2F * turns());
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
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
