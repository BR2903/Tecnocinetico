package com.bryanamaya.tecnocinetico.entity.bandit;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.custom.GunAttackGoal;
import com.bryanamaya.tecnocinetico.entity.custom.KineticGrenadeEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Cabecilla de los saqueadores: minijefe del fortín. Escopeta de corredera (×1,6 de daño), lanza granadas cinéticas a
 * media distancia y, a media vida, toca la bocina y llegan 3 saqueadores de refuerzo (una sola vez). Barra de vida para
 * quien esté a menos de 32 bloques. Botín garantizado en entities/bandit_chief.
 */
public class BanditChiefEntity extends BanditEntity {

    private static final int GRENADE_EVERY = 160;
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
    private boolean calledHelp;
    private int grenadeCooldown = 80;

    public BanditChiefEntity(EntityType<? extends BanditChiefEntity> type, Level level) {
        super(type, level);
        this.xpReward = 40;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return BanditEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 160.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D);
    }

    @Override
    protected void addCombatGoals() {
        goalSelector.addGoal(2, new GunAttackGoal(this, this::weapon, BanditEntity.class).damage(1.6F));
    }

    @Override
    public Role role() {
        return Role.GUNNER;
    }

    @Override
    public String skinName() {
        return "chief";
    }

    @Override
    protected void equipFor(Role role, RandomSource r) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PUMP_SHOTGUN.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);                         // sale por su tabla de botín
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SCRAP_HELMET.get()));
        setDropChance(EquipmentSlot.HEAD, 0.0F);
    }

    private final com.bryanamaya.tecnocinetico.entity.boss.BossAnchor antiAir = new com.bryanamaya.tecnocinetico.entity.boss.BossAnchor(this, 0.75D);   // tira a quien vuele cerca

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        bar.setProgress(getHealth() / getMaxHealth());
        if (getTarget() != null) {
            antiAir.tick();                                                     // núcleo de inercita en la mochila
        }
        if (tickCount % 10 == 0) {                                              // barra solo para quien está cerca
            for (ServerPlayer p : java.util.List.copyOf(bar.getPlayers())) {
                if (!p.isAlive() || p.level() != level() || p.distanceToSqr(this) > 32 * 32) {
                    bar.removePlayer(p);
                }
            }
            for (ServerPlayer p : ((ServerLevel) level()).players()) {
                if (p.distanceToSqr(this) <= 32 * 32 && !p.isSpectator()) {
                    bar.addPlayer(p);
                }
            }
        }
        LivingEntity t = getTarget();
        if (t != null && t.isAlive() && --grenadeCooldown <= 0) {
            double dist = distanceTo(t);
            if (dist > 6 && dist < 20 && getSensing().hasLineOfSight(t)) {
                throwGrenade(t, dist);
                grenadeCooldown = GRENADE_EVERY + random.nextInt(40);
            } else {
                grenadeCooldown = 20;
            }
        }
        if (!calledHelp && getHealth() < getMaxHealth() * 0.5F) {
            calledHelp = true;
            callReinforcements();
        }
    }

    private void throwGrenade(LivingEntity t, double dist) {
        KineticGrenadeEntity g = new KineticGrenadeEntity(level(), this, false);   // granada de pólvora
        g.setImpact(false);
        g.setFuse(45);
        double dx = t.getX() - getX(), dz = t.getZ() - getZ(), dy = t.getY() - getEyeY();
        g.shoot(dx, dy + dist * 0.35, dz, (float) (0.55 + dist * 0.035), 3.0F);   // en parábola
        level().addFreshEntity(g);
        swing(net.minecraft.world.InteractionHand.OFF_HAND);
        playSound(SoundEvents.WITCH_THROW, 1.0F, 0.8F);
    }

    /** Bocina: 3 saqueadores aparecen alrededor (asaltante y dos tiradores) y defienden este sitio. */
    private void callReinforcements() {
        level().playSound(null, blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3.0F, 1.1F);
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        Role[] roles = {Role.RAIDER, Role.GUNNER, Role.GUNNER};
        for (int i = 0; i < roles.length; i++) {
            BanditEntity b = ModEntities.BANDIT.get().create(server);
            if (b == null) {
                continue;
            }
            double a = Math.PI * 2 * i / roles.length + random.nextDouble();
            var pos = standable(server, blockPosition().offset((int) (Math.cos(a) * 6), 0, (int) (Math.sin(a) * 6)));
            b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            b.setRole(roles[i]);
            b.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.REINFORCEMENT, null, null);
            b.setHome(blockPosition(), 24);
            b.setPersistenceRequired();
            if (getTarget() != null) {
                b.setTarget(getTarget());
            }
            server.addFreshEntity(b);
        }
    }

    /** Suelo libre cerca de {@code p} (busca 4 arriba y 6 abajo); si no hay, junto al Cabecilla. */
    private net.minecraft.core.BlockPos standable(ServerLevel level, net.minecraft.core.BlockPos p) {
        for (int dy = 4; dy >= -6; dy--) {
            var at = p.above(dy);
            if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)
                    && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                    && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
                return at;
            }
        }
        return blockPosition();
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("CalledHelp", calledHelp);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        calledHelp = tag.getBoolean("CalledHelp");
        bar.setName(getDisplayName());
    }
}
