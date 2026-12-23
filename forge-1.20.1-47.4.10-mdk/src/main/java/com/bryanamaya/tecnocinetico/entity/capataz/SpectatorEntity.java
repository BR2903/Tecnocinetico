package com.bryanamaya.tecnocinetico.entity.capataz;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * El Espectador: un ojo del Capataz. Aparece cerca de un jugador (ver {@code lore/CapatazSpectator}), lo sigue en
 * órbita a distancia sin atacar, mirándolo, y de vez en cuando lo "evalúa" con un haz rojo. Se va (sube y desaparece)
 * a los {@link #LIFE} ticks, si su jugador se desconecta, cambia de dimensión o lo pierde de vista un rato.
 * Romperlo no sirve de nada (y el Capataz lo comenta). Uno por jugador; todo en el servidor.
 */
public class SpectatorEntity extends PathfinderMob {

    public static final int LIFE = 3600, LOST_SIGHT_LIMIT = 300, SCAN_EVERY = 60;
    static final double ORBIT = 9.0D, HEIGHT = 4.5D, LEASH = 64.0D;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.12F, 0.08F), 0.7F);

    @Nullable
    private UUID owner;
    private int life, lostSight, leaving = -1;
    private final double phase;

    public SpectatorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        phase = random.nextDouble() * Math.PI * 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.FOLLOW_RANGE, LEASH)
                .add(Attributes.MOVEMENT_SPEED, 0.3D);
    }

    public void watch(UUID player) {
        owner = player;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public boolean isLeaving() {
        return leaving >= 0;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (owner == null) {                                                  // huevo o comando: mira al más cercano
            Player p = level.getNearestPlayer(this, 32.0D);
            if (p != null) {
                owner = p.getUUID();
            }
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        ServerPlayer p = owner == null ? null : ((ServerLevel) level()).getServer().getPlayerList().getPlayer(owner);
        if (leaving < 0) {
            boolean gone = p == null || p.level() != level() || !p.isAlive() || p.isSpectator() || distanceToSqr(p) > LEASH * LEASH;
            lostSight = p != null && !gone && hasLineOfSight(p) ? 0 : lostSight + 1;
            if (gone || ++life > LIFE || lostSight > LOST_SIGHT_LIMIT) {
                leaving = 0;
            }
        }
        if (leaving >= 0) {                                                   // se va: sube y desaparece
            setDeltaMovement(getDeltaMovement().scale(0.8D).add(0, 0.06D, 0));
            if (++leaving > 80) {
                discard();
            }
            return;
        }
        follow(p);
        lookAtPlayer(p);
        if (life % SCAN_EVERY == 0 && hasLineOfSight(p)) {
            scan(p);
        }
    }

    private void follow(Player p) {
        double a = phase + tickCount * 0.012D;
        Vec3 desired = p.position().add(Math.cos(a) * ORBIT, HEIGHT + Math.sin(tickCount * 0.05D) * 0.6D, Math.sin(a) * ORBIT);
        Vec3 to = desired.subtract(position());
        double dist = to.length();
        Vec3 want = dist > 1e-3 ? to.scale(Math.min(0.45D, dist * 0.08D) / dist) : Vec3.ZERO;
        Vec3 vel = getDeltaMovement();
        if (vel.lengthSqr() > 0.002D) {                                       // sube ante un obstáculo
            BlockPos ahead = BlockPos.containing(position().add(0, 0.3, 0).add(vel.normalize().scale(1.2)));
            if (!level().getBlockState(ahead).getCollisionShape(level(), ahead).isEmpty()) {
                want = want.add(0, 0.25D, 0);
            }
        }
        setDeltaMovement(vel.add(want.subtract(vel).scale(0.12D)));
    }

    private void lookAtPlayer(Player p) {
        Vec3 d = p.getEyePosition().subtract(getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        setYRot(Mth.approachDegrees(getYRot(), yaw, 15.0F));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        setXRot(Mth.approach(getXRot(), pitch, 10.0F));
    }

    /** Un haz rojo de puntos de la lente al jugador, y un zumbido bajo: "te está evaluando". */
    private void scan(Player p) {
        ServerLevel sl = (ServerLevel) level();
        Vec3 from = getEyePosition(), to = p.position().add(0, p.getBbHeight() * 0.6, 0);
        Vec3 step = to.subtract(from);
        int n = (int) Math.min(40, step.length() * 2);
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(step.scale(i / (double) n));
            sl.sendParticles(RED, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        sl.sendParticles(RED, to.x, to.y, to.z, 12, 0.3, 0.5, 0.3, 0);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 0.6F, 1.9F);
    }

    @Override
    public void travel(Vec3 input) {
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GENERIC_EXPLODE;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public float getVoicePitch() {
        return 1.8F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("Watching", owner);
        }
        tag.putInt("Life", life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Watching")) {
            owner = tag.getUUID("Watching");
        }
        life = tag.getInt("Life");
    }
}
