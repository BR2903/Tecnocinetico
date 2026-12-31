package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.util.Fighters;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Maniquí de Práctica (solo creativo): inmortal, no se mueve y cuenta como un jugador de supervivencia para los
 * enemigos (ver {@link Fighters}), así los jefes pelean con él y no se reinician por falta de jugadores.
 * Encima de la cabeza muestra el último golpe (con su armadura y sin ella), el daño por segundo, el total, quién le pegó
 * y sus efectos. Tras {@link #IDLE} ticks sin golpes, el siguiente empieza una cuenta nueva.
 * <p>En creativo: clic derecho con una armadura se la pone (una copia); con la mano vacía le quita la pieza a la que
 * apuntas o, si ahí no lleva nada, pone la cuenta a cero; agachado y con la mano vacía, lo retira.
 */
@EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class PracticeDummyEntity extends Mob implements Enemy {

    public static final int IDLE = 100;
    private static final double CALL_RANGE = 40.0D;
    private static final EntityDataAccessor<Float> LAST = SynchedEntityData.defineId(PracticeDummyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RAW = SynchedEntityData.defineId(PracticeDummyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TOTAL = SynchedEntityData.defineId(PracticeDummyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DPS = SynchedEntityData.defineId(PracticeDummyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(PracticeDummyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Component> FROM = SynchedEntityData.defineId(PracticeDummyEntity.class, EntityDataSerializers.COMPONENT);
    private static final EntityDataAccessor<Component> EFFECTS = SynchedEntityData.defineId(PracticeDummyEntity.class, EntityDataSerializers.COMPONENT);

    private int firstHit, lastHit;
    private float pendingRaw;

    public PracticeDummyEntity(EntityType<? extends PracticeDummyEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        for (EquipmentSlot s : EquipmentSlot.values()) {
            setDropChance(s, 0);
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.MOVEMENT_SPEED, 0.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LAST, 0F);
        entityData.define(RAW, 0F);
        entityData.define(TOTAL, 0F);
        entityData.define(DPS, 0F);
        entityData.define(HITS, 0);
        entityData.define(FROM, CommonComponents.EMPTY);
        entityData.define(EFFECTS, CommonComponents.EMPTY);
    }

    // ------------------------------------------------------------------ medir el daño

    /** Lo que llega antes de la armadura (con las mejoras y puntos débiles que aplican las armas). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeArmor(LivingHurtEvent event) {
        if (event.getEntity() instanceof PracticeDummyEntity d) {
            d.pendingRaw = event.getAmount();
        }
    }

    /** El daño final: se apunta y no se aplica, así aguanta cualquier cosa. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void afterArmor(LivingDamageEvent event) {
        if (event.getEntity() instanceof PracticeDummyEntity d && !d.level().isClientSide) {
            d.record(event.getSource(), event.getAmount());
            event.setCanceled(true);
        }
    }

    private void record(DamageSource source, float amount) {
        if (hits() == 0 || tickCount - lastHit > IDLE) {
            clearCount();
            firstHit = tickCount;
        }
        lastHit = tickCount;
        entityData.set(HITS, hits() + 1);
        entityData.set(LAST, amount);
        entityData.set(RAW, pendingRaw);
        entityData.set(TOTAL, total() + amount);
        entityData.set(DPS, total() * 20 / Math.max(20, lastHit - firstHit));             // menos de un segundo cuenta como uno
        Entity by = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        entityData.set(FROM, by != null ? by.getDisplayName() : Component.literal(source.getMsgId()));
    }

    private void clearCount() {
        entityData.set(HITS, 0);
        entityData.set(LAST, 0F);
        entityData.set(RAW, 0F);
        entityData.set(TOTAL, 0F);
        entityData.set(DPS, 0F);
    }

    public int hits() { return entityData.get(HITS); }
    public float last() { return entityData.get(LAST); }
    public float raw() { return entityData.get(RAW); }
    public float total() { return entityData.get(TOTAL); }
    public float dps() { return entityData.get(DPS); }
    public Component from() { return entityData.get(FROM); }
    public Component effects() { return entityData.get(EFFECTS); }

    // ------------------------------------------------------------------ inmortal

    @Override
    public void setHealth(float health) {
        super.setHealth(getMaxHealth());
    }

    @Override
    public void die(DamageSource source) {}

    /** /kill sí lo quita. */
    @Override
    public void kill() {
        discard();
    }

    @Override
    protected void onBelowWorld() {
        discard();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    // ------------------------------------------------------------------ clavado en el sitio

    /** Solo cae; ni empujones, ni agua, ni atracciones lo mueven. */
    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        super.travel(Vec3.ZERO);
    }

    @Override
    public void push(double x, double y, double z) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {}

    @Override
    public boolean isPushedByFluid(net.minecraftforge.fluids.FluidType type) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    // ------------------------------------------------------------------ hace de jugador

    @Override
    public void tick() {
        super.tick();
        yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = getYRot();
        if (level().isClientSide || tickCount % 10 != 0) {
            return;
        }
        callEnemies();
        MutableComponent list = Component.empty();
        for (MobEffectInstance e : getActiveEffects()) {
            if (!list.getSiblings().isEmpty()) {
                list.append(", ");
            }
            list.append(e.getEffect().getDisplayName());
            if (e.getAmplifier() > 0) {
                list.append(" " + (e.getAmplifier() + 1));
            }
        }
        entityData.set(EFFECTS, list);
    }

    /** Los enemigos que lo ven y no tienen a nadie a quien atacar van a por él, como harían con un jugador. */
    private void callEnemies() {
        for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(CALL_RANGE), m -> m instanceof Enemy && !(m instanceof PracticeDummyEntity))) {
            LivingEntity now = m.getTarget();
            boolean busy = now != null && now.isAlive() && (!(now instanceof Player) || Fighters.valid(now));
            if (!busy && !(m instanceof NeutralMob) && !m.isNoAi() && !NetworkHack.hacked(m) && !m.isAlliedTo(this)
                    && m.distanceTo(this) <= m.getAttributeValue(Attributes.FOLLOW_RANGE) && m.getSensing().hasLineOfSight(this)) {
                m.setTarget(this);
            }
        }
    }

    // ------------------------------------------------------------------ manejo (solo creativo)

    @Override
    public InteractionResult interactAt(Player player, Vec3 at, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !player.getAbilities().instabuild || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (!held.isEmpty()) {
            EquipmentSlot slot = Mob.getEquipmentSlotForItem(held);
            if (!slot.isArmor()) {
                return InteractionResult.PASS;                                               // con un arma, el clic derecho es apuntar
            }
            if (!level().isClientSide) {
                setItemSlot(slot, held.copyWithCount(1));
            }
        } else if (player.isShiftKeyDown()) {
            if (!level().isClientSide) {
                playSound(SoundEvents.ARMOR_STAND_BREAK, 1, 1);
                discard();
            }
        } else if (!level().isClientSide) {
            EquipmentSlot slot = at.y > 1.4 ? EquipmentSlot.HEAD : at.y > 0.8 ? EquipmentSlot.CHEST : at.y > 0.35 ? EquipmentSlot.LEGS : EquipmentSlot.FEET;
            if (getItemBySlot(slot).isEmpty()) {
                clearCount();
            } else {
                setItemSlot(slot, ItemStack.EMPTY);
                playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 1, 0.8F);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(com.bryanamaya.tecnocinetico.item.ModItems.PRACTICE_DUMMY.get());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }
}
