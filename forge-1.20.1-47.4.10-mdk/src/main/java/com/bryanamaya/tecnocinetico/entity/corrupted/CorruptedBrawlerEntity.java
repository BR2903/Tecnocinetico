package com.bryanamaya.tecnocinetico.entity.corrupted;

import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.lore.CapatazAdaptation;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Luchador de Lote: Constructor transformado para pelear de cerca. Dos versiones:
 * <ul>
 * <li><b>Puños</b> (breaker): lento y duro. Carga un golpe {@link #WINDUP} ticks (aviso) que empuja a todos los que tenga
 *     delante y baja el escudo del jugador; se esquiva saliendo de su frente.</li>
 * <li><b>Escudo</b> (guard): machete y escudo de chapa. El escudo para lo que venga de frente hasta gastar
 *     {@link #SHIELD_HEALTH}; al atacar lo baja un momento. Por la espalda no protege; un hacha lo rompe el doble de rápido.</li>
 * </ul>
 */
public class CorruptedBrawlerEntity extends Monster implements CorruptedSkin {

    public static final int WINDUP = 18, SMASH_COOLDOWN = 90, OPEN = 14;
    public static final float SHIELD_HEALTH = 24.0F, SMASH_DAMAGE = 10.0F;
    private static final EntityDataAccessor<Boolean> GUARD = SynchedEntityData.defineId(CorruptedBrawlerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SHIELD = SynchedEntityData.defineId(CorruptedBrawlerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(CorruptedBrawlerEntity.class, EntityDataSerializers.BOOLEAN);

    private float shieldHealth;
    private int openTicks, smashCooldown = 30;
    /** Cliente: ticks cargando el golpe (para la animación). */
    private int chargeTicks;

    public CorruptedBrawlerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 32.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D)
                .add(Attributes.FOLLOW_RANGE, 36.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SmashGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1D, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(GUARD, false);
        entityData.define(SHIELD, false);
        entityData.define(CHARGING, false);
    }

    public boolean isGuard() {
        return entityData.get(GUARD);
    }

    public boolean hasShield() {
        return entityData.get(SHIELD);
    }

    @Override
    public String skinName() {
        return isGuard() ? "guard" : "breaker";
    }

    @Override
    public boolean wearsScrap() {
        return false;
    }

    /** Elige versión: atributos y equipo. */
    public void setup(boolean guard) {
        entityData.set(GUARD, guard);
        entityData.set(SHIELD, guard);
        shieldHealth = guard ? SHIELD_HEALTH : 0;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(guard ? 26 : 32);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(guard ? 2 : 5);      // el machete suma 5
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(guard ? 0.27 : 0.24);
        setItemSlot(EquipmentSlot.MAINHAND, guard ? new ItemStack(ModItems.SCRAP_MACHETE.get()) : ItemStack.EMPTY);
        setDropChance(EquipmentSlot.MAINHAND, 0.04F);
        setHealth(getMaxHealth());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
        setup(random.nextBoolean());
        return out;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            chargeTicks = entityData.get(CHARGING) ? chargeTicks + 1 : 0;
        } else {
            openTicks = Math.max(0, openTicks - 1);
            smashCooldown = Math.max(0, smashCooldown - 1);
        }
    }

    /** Cliente: 0-1, cuánto lleva cargado el golpe. */
    public float charge(float partial) {
        return chargeTicks == 0 ? 0 : Math.min(1, (chargeTicks + partial) / WINDUP);
    }

    // ------------------------------------------------------------------ escudo

    @Override
    public boolean doHurtTarget(Entity target) {
        openTicks = OPEN;                                                        // al atacar baja el escudo
        return super.doHurtTarget(target);
    }

    private boolean fromFront(DamageSource source) {
        Entity from = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        Vec3 at = source.getSourcePosition() != null ? source.getSourcePosition() : from == null ? null : from.position();
        if (at == null) {
            return false;                                                        // fuego, veneno, caída...
        }
        Vec3 dir = at.subtract(position()).multiply(1, 0, 1);
        return dir.lengthSqr() > 1.0E-4 && dir.normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) > 0.35;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && amount > 0 && hasShield() && openTicks == 0 && isAlive() && !isInvulnerableTo(source)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.BYPASSES_SHIELD) && fromFront(source)) {
            boolean axe = source.getDirectEntity() instanceof LivingEntity e && e.getMainHandItem().getItem() instanceof AxeItem;
            shieldHealth -= axe ? amount * 2 : amount;
            if (source.getEntity() instanceof LivingEntity attacker) {
                setLastHurtByMob(attacker);                                      // aunque no le duela, sabe quién fue
            }
            if (shieldHealth > 0) {
                playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.7F);
            } else {
                entityData.set(SHIELD, false);
                playSound(SoundEvents.SHIELD_BREAK, 1.2F, 0.7F);
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.SCRAP_METAL.get())),
                            getX(), getY() + 1.1, getZ(), 20, 0.3, 0.4, 0.3, 0.12);
                }
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    // ------------------------------------------------------------------ golpe cargado

    /** Golpea a todo lo que tenga delante (no a otros Lotes de su bando). */
    public void smash() {
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.0, 1.0, 3.0),
                e -> e != this && e.isAlive() && !(e instanceof Mob m && CapatazAdaptation.isLote(m) && NetworkHack.hacked(m) == NetworkHack.hacked(this)))) {
            Vec3 d = e.position().subtract(position()).multiply(1, 0, 1);
            if (d.length() > 3.4 + e.getBbWidth() / 2 || d.lengthSqr() > 0.01 && d.normalize().dot(look) < 0.4 || !hasLineOfSight(e)) {
                continue;
            }
            float damage = SMASH_DAMAGE;
            if (e instanceof Player p && p.isBlocking()) {
                p.disableShield(true);                                           // rompe la guardia, pero pega la mitad
                damage /= 2;
            }
            if (e.hurt(damageSources().mobAttack(this), damage)) {
                e.knockback(1.3, -look.x, -look.z);
                e.hurtMarked = true;
            }
        }
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX() + look.x * 1.6, getY() + 0.8, getZ() + look.z * 1.6, 10, 0.4, 0.3, 0.4, 0.05);
        }
        playSound(SoundEvents.ANVIL_LAND, 0.6F, 0.7F);
        swing(InteractionHand.MAIN_HAND);
        smashCooldown = SMASH_COOLDOWN;
    }

    private class SmashGoal extends Goal {
        private int time;

        SmashGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return !isGuard() && smashCooldown == 0 && t != null && t.isAlive() && distanceToSqr(t) < 9 && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return time < WINDUP && getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            getNavigation().stop();
            entityData.set(CHARGING, true);
            playSound(SoundEvents.PISTON_CONTRACT, 1.2F, 0.6F);
        }

        @Override
        public void stop() {
            entityData.set(CHARGING, false);
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t != null && time < WINDUP - 6) {                                // los últimos ticks ya no te sigue
                getLookControl().setLookAt(t, 30.0F, 30.0F);
                lookAt(t, 30.0F, 30.0F);
            }
            if (++time % 4 == 0 && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.4, getZ(), 2, 0.3, 0.2, 0.3, 0.02);
            }
            if (time >= WINDUP) {
                smash();
            }
        }
    }

    // ------------------------------------------------------------------ sonidos y guardado

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ZOMBIE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (isGuard() ? 0.85F : 0.65F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Guard", isGuard());
        tag.putFloat("Shield", hasShield() ? shieldHealth : 0);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(GUARD, tag.getBoolean("Guard"));
        shieldHealth = tag.getFloat("Shield");
        entityData.set(SHIELD, shieldHealth > 0);
    }
}
