package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Virote de Arpón en vuelo. Bajo el agua va recto y rápido y hace todo el daño; fuera pesa mucho y hace el
 * {@link #DRY_DAMAGE}. Atraviesa el blindaje de las máquinas (no es una flecha que rebote). Tras dar a alguien cae y se
 * recoge, como los que se clavan en un bloque.
 * <p>
 * Con el Carrete de Arrastre lleva cable: si da a alguien que se pueda mover, se queda clavado y lo trae hasta quien
 * disparó. Lo suelta al llegar, si muere, si se atasca {@link #MAX_PULL} ticks o si el tirador cambia de arma.
 */
public class HarpoonEntity extends AbstractArrow {

    public static final float DRY_DAMAGE = 0.6F;

    /** Cable: alcance, distancia a la que suelta, velocidad de arrastre y tope de tiempo. */
    public static final double CABLE = 40, RELEASE = 2.6, PULL = 0.75;
    public static final int MAX_PULL = 80;
    private static final EntityDataAccessor<Boolean> REEL = SynchedEntityData.defineId(HarpoonEntity.class, EntityDataSerializers.BOOLEAN);
    /** Id de la entidad clavada + 1 (0 = nadie). */
    private static final EntityDataAccessor<Integer> HOOKED = SynchedEntityData.defineId(HarpoonEntity.class, EntityDataSerializers.INT);

    private int pulled;
    private float damage = 20.0F;
    private boolean spent;

    public HarpoonEntity(EntityType<? extends HarpoonEntity> type, Level level) {
        super(type, level);
    }

    public HarpoonEntity(Level level, LivingEntity shooter, float damage) {
        super(ModEntities.HARPOON.get(), shooter, level);
        this.damage = damage;
        setSoundEvent(SoundEvents.TRIDENT_HIT_GROUND);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(REEL, false);
        entityData.define(HOOKED, 0);
    }

    public void attachCable() {
        entityData.set(REEL, true);
    }

    /** ¿Sigue unido al arma por el cable? */
    public boolean cabled() {
        return entityData.get(REEL);
    }

    public Entity hooked() {
        int id = entityData.get(HOOKED);
        return id == 0 ? null : level().getEntity(id - 1);
    }

    /** Jefes y máquinas ancladas (no retroceden con nada) no se arrastran. */
    private static boolean draggable(Entity e) {
        return e instanceof LivingEntity l && l.isAlive() && l.canChangeDimensions() && l.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1.0D;
    }

    private void release() {
        entityData.set(HOOKED, 0);
        entityData.set(REEL, false);
        setDeltaMovement(Vec3.ZERO);
    }

    private boolean holdsReel(Entity owner) {
        return owner instanceof LivingEntity l && l.isAlive() && l.level() == level()
                && WeaponModule.has(l.getMainHandItem(), WeaponModule.HARPOON_REEL);
    }

    /** Clavado y con el cable recogiendo: el virote va con su presa y el servidor tira de ella. */
    private void reelIn(Entity prey) {
        baseTick();
        setPos(prey.getX(), prey.getY(0.55), prey.getZ());
        if (level().isClientSide) {
            return;
        }
        Entity owner = getOwner();
        if (!holdsReel(owner) || !draggable(prey) || ++pulled > MAX_PULL) {
            release();
            return;
        }
        Vec3 to = owner.position().add(0, owner.getBbHeight() * 0.4, 0).subtract(prey.position().add(0, prey.getBbHeight() * 0.4, 0));
        double dist = to.length();
        if (dist < RELEASE + prey.getBbWidth() / 2 || dist > CABLE + 8) {
            prey.setDeltaMovement(prey.getDeltaMovement().scale(0.2));
            prey.hurtMarked = true;
            release();
            return;
        }
        Vec3 v = to.scale(Math.min(PULL, dist) / dist);
        prey.setDeltaMovement(prey.horizontalCollision ? new Vec3(v.x, Math.max(v.y, 0.42), v.z) : v);       // sube los escalones
        prey.fallDistance = 0;
        prey.hurtMarked = true;
        if (pulled % 4 == 1) {
            level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.8F, 1.5F);
        }
    }

    @Override
    public void tick() {
        Entity prey = hooked();
        if (prey != null) {
            reelIn(prey);
            return;
        }
        if (!level().isClientSide && entityData.get(REEL)) {
            Entity owner = getOwner();
            if (entityData.get(HOOKED) != 0 || inGround || spent || !holdsReel(owner) || distanceToSqr(owner) > CABLE * CABLE) {
                release();
            }
        }
        super.tick();
        if (inGround || spent) {
            return;
        }
        if (isInWater()) {
            setDeltaMovement(getDeltaMovement().add(0, 0.042, 0));               // casi no cae (la flecha normal baja 0,05)
            if (level().isClientSide) {
                level().addParticle(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 0, 0, 0);
            }
        } else {
            setDeltaMovement(getDeltaMovement().add(0, -0.03, 0));               // fuera del agua, pesado
        }
    }

    @Override
    protected float getWaterInertia() {
        return spent ? 0.8F : 0.99F;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return !spent && super.canHitEntity(e);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        spent = true;
        if (!level().isClientSide) {
            boolean wet = isInWater() || target.isInWater();
            target.invulnerableTime = 0;
            boolean hurt = target.hurt(WeaponDamage.bullet(level(), getOwner()), damage * (wet ? 1.0F : DRY_DAMAGE));
            if (hurt && cabled() && draggable(target)) {                         // a un jugador, solo si el fuego amigo lo permite
                target.stopRiding();
                entityData.set(HOOKED, target.getId() + 1);
            }
        }
        setDeltaMovement(getDeltaMovement().multiply(-0.02, -0.1, -0.02));
        playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected ItemStack getPickupItem() {
        return new ItemStack(ModItems.HARPOON_BOLT.get());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("HarpoonDamage", damage);
        tag.putBoolean("Spent", spent);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HarpoonDamage")) {
            damage = tag.getFloat("HarpoonDamage");
        }
        spent = tag.getBoolean("Spent");
    }
}
