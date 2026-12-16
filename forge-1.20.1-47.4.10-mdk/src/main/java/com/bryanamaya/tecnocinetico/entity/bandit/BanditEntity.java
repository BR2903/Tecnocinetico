package com.bryanamaya.tecnocinetico.entity.bandit;

import com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedGunnerEntity.Weapon;
import com.bryanamaya.tecnocinetico.entity.custom.GunAttackGoal;
import com.bryanamaya.tecnocinetico.entity.custom.SurvivorEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

/**
 * Saqueador: humano hostil (no corrupto) que vive en los fortines de bandidos. Tres papeles:
 * - ASALTANTE: machete, corre hacia ti;
 * - TIRADOR: pistola, escopeta de caño o revólver (la IA de {@link GunAttackGoal});
 * - FRANCOTIRADOR: rifle de cerrojo, no se mueve de su torre.
 * Defienden su campamento: se quedan cerca de su "hogar" (guardado en NBT). Las armas son solo visuales y no se sueltan
 * (no regalan progresión); su botín sale de la tabla entities/bandit.
 */
public class BanditEntity extends Monster {

    public enum Role { RAIDER, GUNNER, SNIPER }

    private static final EntityDataAccessor<Byte> ROLE = SynchedEntityData.defineId(BanditEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> LOOK = SynchedEntityData.defineId(BanditEntity.class, EntityDataSerializers.BYTE);
    /** Variantes de aspecto por papel (texturas textures/entity/bandit/<nombre>.png). */
    private static final String[][] SKINS = {{"raider", "raider_b"}, {"gunner", "gunner_b"}, {"sniper"}};

    @Nullable
    private BlockPos home;
    private int homeRadius = 20;
    private boolean roleChosen;

    public BanditEntity(EntityType<? extends BanditEntity> type, Level level) {
        super(type, level);
        this.xpReward = 9;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.ARMOR, 3.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0D));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, BanditEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SurvivorEntity.class, true));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    /** Las metas de combate dependen del papel: se añaden al fijarlo (al aparecer o al cargar del disco). */
    protected void addCombatGoals() {
        switch (role()) {
            case RAIDER -> goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, false));
            case GUNNER -> goalSelector.addGoal(2, new GunAttackGoal(this, this::weapon, BanditEntity.class));
            case SNIPER -> goalSelector.addGoal(2, new GunAttackGoal(this, this::weapon, BanditEntity.class).damage(1.2F).holdPosition());
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE, (byte) Role.GUNNER.ordinal());
        entityData.define(LOOK, (byte) 0);
    }

    public Role role() {
        return Role.values()[Math.floorMod(entityData.get(ROLE), Role.values().length)];
    }

    /** Fija el papel (antes de aparecer en el mundo): armas, metas y aspecto. */
    public void setRole(Role role) {
        entityData.set(ROLE, (byte) role.ordinal());
        entityData.set(LOOK, (byte) random.nextInt(SKINS[role.ordinal()].length));
        if (!roleChosen) {
            roleChosen = true;
            addCombatGoals();
        }
        equipFor(role, random);
    }

    public String skinName() {
        String[] looks = SKINS[role().ordinal()];
        return looks[Math.floorMod(entityData.get(LOOK), looks.length)];
    }

    /** Campamento que defiende: no se aleja más de {@code radius} bloques salvo persiguiendo. */
    public void setHome(BlockPos pos, int radius) {
        this.home = pos;
        this.homeRadius = radius;
        restrictTo(pos, radius);
    }

    public Weapon weapon() {
        Item held = getMainHandItem().getItem();
        if (held == ModItems.PIPE_SHOTGUN.get() || held == ModItems.PUMP_SHOTGUN.get()) {
            return Weapon.SHOTGUN;
        }
        if (held == ModItems.BOLT_RIFLE.get()) {
            return Weapon.RIFLE;
        }
        return Weapon.PISTOL;
    }

    protected void equipFor(Role role, RandomSource r) {
        Item weapon = switch (role) {
            case RAIDER -> ModItems.SCRAP_MACHETE.get();
            case SNIPER -> ModItems.BOLT_RIFLE.get();
            case GUNNER -> {
                float w = r.nextFloat();
                yield w < 0.5F ? ModItems.KINETIC_PISTOL.get() : w < 0.82F ? ModItems.PIPE_SHOTGUN.get() : ModItems.REVOLVER.get();
            }
        };
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        setDropChance(EquipmentSlot.MAINHAND, role == Role.RAIDER ? 0.06F : 0.0F);   // el machete a veces; las armas nunca
        if (r.nextFloat() < 0.3F) {
            Item armor = r.nextBoolean() ? ModItems.SCRAP_CHESTPLATE.get() : ModItems.SCRAP_HELMET.get();
            EquipmentSlot slot = armor == ModItems.SCRAP_HELMET.get() ? EquipmentSlot.HEAD : EquipmentSlot.CHEST;
            setItemSlot(slot, new ItemStack(armor));
            setDropChance(slot, 0.05F);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (!roleChosen) {                                                     // huevo o /summon: papel al azar
            float r = random.nextFloat();
            setRole(r < 0.35F ? Role.RAIDER : r < 0.85F ? Role.GUNNER : Role.SNIPER);
        }
        return out;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource r, DifficultyInstance difficulty) {
        // el equipo depende del papel (setRole)
    }

    @Override
    protected void populateDefaultEquipmentEnchantments(RandomSource r, DifficultyInstance difficulty) {
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return home == null && super.removeWhenFarAway(distanceSqr);
    }

    // ------------------------------------------------------------------ sonidos: voz humana

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }

    // ------------------------------------------------------------------ guardado

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Role", entityData.get(ROLE));
        tag.putByte("Look", entityData.get(LOOK));
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
            tag.putInt("HomeRadius", homeRadius);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ROLE, tag.getByte("Role"));
        entityData.set(LOOK, tag.getByte("Look"));
        if (!roleChosen) {
            roleChosen = true;
            addCombatGoals();
        }
        if (tag.contains("Home")) {
            setHome(NbtUtils.readBlockPos(tag.getCompound("Home")), tag.getInt("HomeRadius"));
        }
    }
}
