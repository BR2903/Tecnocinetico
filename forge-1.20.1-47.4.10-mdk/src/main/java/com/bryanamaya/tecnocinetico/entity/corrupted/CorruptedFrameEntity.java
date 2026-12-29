package com.bryanamaya.tecnocinetico.entity.corrupted;

import com.bryanamaya.tecnocinetico.util.Chase;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Armazón de Lote: huesos con servos y una clavadora en el brazo derecho (sustituye a esqueletos y strays en el
 * Overworld). Series de 3 clavos con un aviso antes. La primera vez que cae, a veces ({@link #BREAK_CHANCE}) solo pierde
 * las piernas: el torso sigue vivo, lento y pegado al suelo, sin dejar de disparar. El botín sale una vez, al final.
 * Hereda de Skeleton para que los generadores de mazmorra cuenten a los que ya hay.
 */
public class CorruptedFrameEntity extends Skeleton implements CorruptedSkin {

    public static final float BREAK_CHANCE = 0.35F, BROKEN_HEALTH = 8.0F;
    private static final EntityDataAccessor<Boolean> BROKEN = SynchedEntityData.defineId(CorruptedFrameEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDimensions TORSO = EntityDimensions.scalable(0.7F, 1.05F);
    private static final UUID CRAWL = UUID.fromString("a1c7e2f4-55d0-4c0f-9a52-7f0e6b1d2c31");

    public CorruptedFrameEntity(EntityType<? extends Skeleton> type, Level level) {
        super(type, level);
        this.xpReward = 7;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSkeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.ARMOR, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new NailGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    public void reassessWeaponGoal() {
        // sin arco: dispara NailGoal
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BROKEN, false);
    }

    @Override
    public String skinName() {
        return "armature";
    }

    @Override
    public boolean wearsScrap() {
        return false;
    }

    // ------------------------------------------------------------------ torso roto

    public boolean isBroken() {
        return entityData.get(BROKEN);
    }

    /** Pierde las piernas y sigue vivo. */
    public void breakLegs() {
        setBroken();
        setHealth(BROKEN_HEALTH);
        getNavigation().stop();
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()),
                    getX(), getY() + 0.4, getZ(), 24, 0.25, 0.3, 0.25, 0.1);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.7, getZ(), 12, 0.2, 0.1, 0.2, 0.3);
            playSound(SoundEvents.ITEM_BREAK, 1.0F, 0.6F);
        }
    }

    private void setBroken() {
        entityData.set(BROKEN, true);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(CRAWL) == null) {
            speed.addTransientModifier(new AttributeModifier(CRAWL, "Sin piernas", -0.65D, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isRemoved() && !isBroken() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(DamageTypeTags.IS_EXPLOSION) && random.nextFloat() < BREAK_CHANCE) {
            breakLegs();
            return;
        }
        super.die(source);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BROKEN.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isBroken() ? TORSO : super.getDimensions(pose);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return isBroken() ? 0.8F : super.getStandingEyeHeight(pose, size);
    }

    // ------------------------------------------------------------------ equipo, sonidos y guardado

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
        setCanPickUpLoot(false);                                                 // no tiene manos para otra arma
        return out;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource r, DifficultyInstance difficulty) {
    }

    @Override
    protected void populateDefaultEquipmentEnchantments(RandomSource r, DifficultyInstance difficulty) {
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    protected void doFreezeConversion() {
        // no se convierte en stray
    }

    @Override
    public boolean isShaking() {
        return false;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Broken", isBroken());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Broken")) {
            setBroken();
        }
    }

    // ------------------------------------------------------------------ clavadora

    /** Dispara un clavo a ese objetivo. */
    public void shootNail(LivingEntity target) {
        NailEntity nail = new NailEntity(level(), this);
        Vec3 right = Vec3.directionFromRotation(0, yBodyRot + 90).scale(0.32);
        Vec3 from = getEyePosition().add(right).subtract(0, 0.3, 0).add(Vec3.directionFromRotation(0, getYRot()).scale(0.5));
        nail.setPos(from.x, from.y, from.z);
        Vec3 d = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(from);
        double flat = d.horizontalDistanceSqr();
        nail.shoot(d.x, d.y + flat * 0.0055, d.z, NailEntity.SPEED, 3.0F);        // compensa la caída
        level().addFreshEntity(nail);
        playSound(SoundEvents.CROSSBOW_SHOOT, 0.9F, 1.7F);
        playSound(SoundEvents.PISTON_EXTEND, 0.4F, 2.0F);
        swing(InteractionHand.MAIN_HAND);
    }

    private class NailGoal extends Goal {
        private static final double RANGE = 16.0D;
        private int cooldown = 20, warn, nails, seen;

        NailGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            setAggressive(true);
        }

        @Override
        public void stop() {
            setAggressive(false);
            warn = nails = 0;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) {
                return;
            }
            boolean see = getSensing().hasLineOfSight(t);
            double dist = distanceTo(t);
            seen = see ? seen + 1 : 0;
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (!see || dist > RANGE * 0.8D) {
                Chase.moveTo(CorruptedFrameEntity.this, t, 1.0D);
            } else {
                getNavigation().stop();
                lookAt(t, 30.0F, 30.0F);
                if (dist < 5 && !isBroken()) {
                    getMoveControl().strafe(-0.5F, 0.0F);
                }
            }
            if (nails > 0) {
                if (--warn <= 0) {
                    shootNail(t);
                    nails--;
                    warn = 10;
                }
            } else if (cooldown > 0) {
                cooldown--;
            } else if (seen > 5 && dist < RANGE) {
                nails = 3;                                                       // aviso: el servo carga medio segundo
                warn = 12;
                cooldown = 35;
                playSound(SoundEvents.PISTON_CONTRACT, 0.7F, 1.8F);
            }
        }
    }
}
