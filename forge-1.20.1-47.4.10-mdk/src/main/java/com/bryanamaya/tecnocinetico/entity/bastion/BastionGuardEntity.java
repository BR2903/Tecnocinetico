package com.bryanamaya.tecnocinetico.entity.bastion;

import com.bryanamaya.tecnocinetico.lore.BastionReputation;
import com.bryanamaya.tecnocinetico.lore.BastionReputation.Rank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/**
 * Guardia del Bastión: aldeano armado (ballesta en las torres, machete en las calles). Defiende su ciudad de todo lo
 * que sea {@link Enemy}. Reputación (por jugador): con rango Protector o más, también defiende al jugador cerca de él;
 * con Protector se le puede contratar (16 esmeraldas, clic derecho) y te acompaña hasta que lo despides (Mayús + clic)
 * o tu rango baja de Aliado. La reputación baja NO lo vuelve hostil (decisión del usuario): solo deja de ayudarte.
 * Si le pegas, se defiende (como cualquiera).
 */
public class BastionGuardEntity extends PathfinderMob implements BastionMember {

    public enum Kind { CROSSBOW, BLADE }

    public static final int HIRE_COST = 16;
    private static final int CHARGE_TICKS = 25, SHOT_COOLDOWN = 30;
    private static final double SHOOT_RANGE = 18.0D;
    private static final EntityDataAccessor<Boolean> RANGED = SynchedEntityData.defineId(BastionGuardEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(BastionGuardEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private BlockPos post;
    private int postRadius = 20;
    @Nullable
    private UUID owner;

    public BastionGuardEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RANGED, true);
        entityData.define(CHARGING, false);
    }

    public Kind kind() {
        return entityData.get(RANGED) ? Kind.CROSSBOW : Kind.BLADE;
    }

    public boolean isCharging() {
        return entityData.get(CHARGING);
    }

    public void setup(Kind kind, BlockPos post, int radius) {
        entityData.set(RANGED, kind == Kind.CROSSBOW);
        this.post = post.immutable();
        postRadius = radius;
        restrictTo(this.post, radius);
        equip();
    }

    private void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(kind() == Kind.CROSSBOW ? Items.CROSSBOW : Items.IRON_SWORD));
        for (EquipmentSlot s : EquipmentSlot.values()) {
            setDropChance(s, 0.0F);
        }
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    @Nullable
    public Player ownerPlayer() {
        return owner == null ? null : level().getPlayerByUUID(owner);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (post == null) {
            setup(random.nextBoolean() ? Kind.CROSSBOW : Kind.BLADE, blockPosition(), 20);
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ShootGoal());
        goalSelector.addGoal(2, new BladeGoal());
        goalSelector.addGoal(3, new EscortGoal());
        goalSelector.addGoal(4, new OpenDoorGoal(this, true));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8D));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, BastionMember.class));
        targetSelector.addGoal(2, new DefendGoal());
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                m -> m instanceof Enemy && !(m instanceof Creeper && kind() == Kind.BLADE)));
    }

    // ------------------------------------------------------------------ contratar

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide || hand != InteractionHand.MAIN_HAND) {
            return super.mobInteract(player, hand);
        }
        if (player.getUUID().equals(owner) && player.isShiftKeyDown()) {
            dismiss();
            player.displayClientMessage(Component.translatable("message.tecnocinetico.guard.dismissed"), true);
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (owner == null && held.is(Items.EMERALD)) {
            Rank rank = BastionReputation.rank(player);
            if (!rank.atLeast(Rank.PROTECTOR)) {
                player.displayClientMessage(Component.translatable("message.tecnocinetico.guard.refuse", Rank.PROTECTOR.title())
                        .withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.SUCCESS;
            }
            if (held.getCount() < HIRE_COST && !player.getAbilities().instabuild) {
                player.displayClientMessage(Component.translatable("message.tecnocinetico.guard.cost", HIRE_COST), true);
                return InteractionResult.SUCCESS;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(HIRE_COST);
            }
            hire(player);
            player.displayClientMessage(Component.translatable("message.tecnocinetico.guard.hired").withStyle(ChatFormatting.GREEN), true);
            playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
            return InteractionResult.SUCCESS;
        }
        if (owner == null) {
            player.displayClientMessage(Component.translatable("message.tecnocinetico.guard.offer", HIRE_COST), true);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    public void hire(Player player) {
        owner = player.getUUID();
        clearRestriction();
    }

    private void dismiss() {
        owner = null;
        post = blockPosition();
        restrictTo(post, postRadius);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && owner != null && tickCount % 40 == 0) {
            Player p = ownerPlayer();
            if (p != null && !BastionReputation.rank(p).atLeast(Rank.ALLY)) {     // ya no confía en ti
                p.displayClientMessage(Component.translatable("message.tecnocinetico.guard.leaves").withStyle(ChatFormatting.RED), true);
                dismiss();
            }
        }
    }

    // ------------------------------------------------------------------ objetivos

    /** Defiende al dueño (contratado) o a los jugadores Protector o más que estén cerca. */
    private class DefendGoal extends TargetGoal {
        @Nullable
        private LivingEntity foe;

        DefendGoal() {
            super(BastionGuardEntity.this, false);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            foe = null;
            if (owner != null) {
                Player p = ownerPlayer();
                if (p != null) {
                    foe = threat(p);
                }
            } else if (tickCount % 10 == 0) {
                for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(24.0D))) {
                    if (!p.isSpectator() && BastionReputation.rank(p).atLeast(Rank.PROTECTOR) && (foe = threat(p)) != null) {
                        break;
                    }
                }
            }
            return foe != null && foe.isAlive() && !(foe instanceof BastionMember) && !(foe instanceof Player);
        }

        @Nullable
        private LivingEntity threat(Player p) {
            LivingEntity hurtBy = p.getLastHurtByMob();
            if (hurtBy instanceof Enemy && p.tickCount - p.getLastHurtByMobTimestamp() < 200) {
                return hurtBy;
            }
            LivingEntity hit = p.getLastHurtMob();
            if (hit instanceof Enemy && p.tickCount - p.getLastHurtMobTimestamp() < 200) {
                return hit;
            }
            return null;
        }

        @Override
        public void start() {
            mob.setTarget(foe);
            super.start();
        }
    }

    // ------------------------------------------------------------------ combate

    private class ShootGoal extends Goal {
        private int charge, cooldown;

        ShootGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return kind() == Kind.CROSSBOW && t != null && t.isAlive();
        }

        @Override
        public void stop() {
            charge = 0;
            entityData.set(CHARGING, false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) {
                return;
            }
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            double d = distanceToSqr(t);
            boolean sees = getSensing().hasLineOfSight(t);
            if (d > SHOOT_RANGE * SHOOT_RANGE || !sees) {
                getNavigation().moveTo(t, 0.9D);
            } else {
                getNavigation().stop();
            }
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            if (sees && d <= SHOOT_RANGE * SHOOT_RANGE) {
                entityData.set(CHARGING, true);
                if (++charge >= CHARGE_TICKS) {
                    shoot(t);
                    charge = 0;
                    cooldown = SHOT_COOLDOWN;
                    entityData.set(CHARGING, false);
                }
            }
        }
    }

    private void shoot(LivingEntity t) {
        Arrow arrow = new Arrow(level(), this);
        double dx = t.getX() - getX(), dz = t.getZ() - getZ();
        double dy = t.getY(0.33D) - arrow.getY();
        double flat = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + flat * 0.12D, dz, 3.0F, 2.0F);
        arrow.setBaseDamage(4.0D);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        level().addFreshEntity(arrow);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    private class BladeGoal extends MeleeAttackGoal {
        BladeGoal() {
            super(BastionGuardEntity.this, 1.0D, true);
        }

        @Override
        public boolean canUse() {
            return kind() == Kind.BLADE && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return kind() == Kind.BLADE && super.canContinueToUse();
        }
    }

    /** Acompaña al dueño; si se aleja mucho (o cambia de dimensión y vuelve), se le acerca. */
    private class EscortGoal extends Goal {
        EscortGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player p = ownerPlayer();
            return p != null && getTarget() == null && distanceToSqr(p) > 36.0D;
        }

        @Override
        public void tick() {
            Player p = ownerPlayer();
            if (p == null) {
                return;
            }
            if (distanceToSqr(p) > 32 * 32 && p.onGround()) {
                moveTo(p.getX(), p.getY(), p.getZ(), getYRot(), getXRot());
                getNavigation().stop();
            } else {
                getNavigation().moveTo(p, 1.0D);
            }
        }
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof BastionMember || target.getUUID().equals(owner)) {
            return false;
        }
        return super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return other instanceof BastionMember || super.isAlliedTo(other);
    }

    // ------------------------------------------------------------------ sonidos y guardado

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return random.nextInt(4) == 0 ? SoundEvents.VILLAGER_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Ranged", entityData.get(RANGED));
        tag.putInt("PostRadius", postRadius);
        if (post != null) {
            tag.put("Post", NbtUtils.writeBlockPos(post));
        }
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(RANGED, tag.getBoolean("Ranged"));
        postRadius = tag.contains("PostRadius") ? tag.getInt("PostRadius") : 20;
        if (tag.hasUUID("Owner")) {
            owner = tag.getUUID("Owner");
        }
        if (tag.contains("Post")) {
            post = NbtUtils.readBlockPos(tag.getCompound("Post"));
            if (owner == null) {
                restrictTo(post, postRadius);
            }
        }
    }
}
