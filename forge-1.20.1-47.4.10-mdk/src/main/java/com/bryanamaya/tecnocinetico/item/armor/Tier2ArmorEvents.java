package com.bryanamaya.tecnocinetico.item.armor;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Bonos de set de las armaduras tier 2 (ver {@link Tier2ArmorItem}). */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class Tier2ArmorEvents {

    /** Inercita completa: lo que pasa de balas y explosiones, y del resto de golpes que la armadura puede parar. */
    public static final float INERCITA_BONUS = 0.65F, INERCITA_MELEE = 0.8F;
    /** Inercita, por pieza: altura e impulso que pierde el salto. Con las 4 se saltan 1,05 bloques: subir uno siempre se puede. */
    public static final double INERCITA_JUMP = 0.025D, INERCITA_LEAP = 0.06D;
    public static final float EXO_MAX_CHARGE = 20.0F, EXO_LEAP_COST = 6.0F;
    private static final String TAG_CHARGE = "TecnoExoCharge", TAG_LEAP = "TecnoExoLeap";
    private static final UUID TACTICAL_SPEED = UUID.fromString("0c1d7e52-8f3a-4b2e-b6a1-2d9e4f7a5c10");
    private static final UUID NULLITE_SPEED = UUID.fromString("0c1d7e52-8f3a-4b2e-b6a1-2d9e4f7a5c11");

    private Tier2ArmorEvents() {}

    public static float exoCharge(Player p) {
        return p.getPersistentData().getFloat(TAG_CHARGE);
    }

    private static void setCharge(Player p, float v) {
        p.getPersistentData().putFloat(TAG_CHARGE, Math.max(0.0F, Math.min(EXO_MAX_CHARGE, v)));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity e = event.getEntity();
        var src = event.getSource();
        // Inercita: blindaje contra balas y explosiones, y algo menos contra lo demás (no contra caídas, hambre o veneno)
        if (Tier2ArmorItem.hasFullSet(e, Kind.INERCITA)) {
            if (src.is(DamageTypeTags.IS_PROJECTILE) || src.is(DamageTypeTags.IS_EXPLOSION)) {
                event.setAmount(event.getAmount() * INERCITA_BONUS);
            } else if (!src.is(DamageTypeTags.BYPASSES_ARMOR)) {
                event.setAmount(event.getAmount() * INERCITA_MELEE);
            }
        }
        // Exoesqueleto: acumula la energía de los golpes; con la carga llena, un golpe cuerpo a cuerpo suelta la onda
        if (e instanceof ServerPlayer p && Tier2ArmorItem.hasFullSet(p, Kind.EXO) && !src.is(DamageTypeTags.IS_FALL)) {
            float charge = exoCharge(p);
            if (charge >= EXO_MAX_CHARGE && src.getEntity() instanceof LivingEntity attacker && attacker.distanceTo(p) < 5.0F) {
                shockwave(p);
                setCharge(p, 0.0F);
            } else {
                setCharge(p, charge + event.getAmount() * 1.5F);
            }
            showCharge(p);
        }
    }

    private static void shockwave(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4.5D),
                t -> t != p && t.isAlive() && (t instanceof Enemy || t == p.getLastHurtByMob()))) {
            Vec3 away = t.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            t.hurt(p.damageSources().playerAttack(p), 4.0F);
            t.knockback(1.6D, -away.x, -away.z);
            t.push(0, 0.35D, 0);
        }
        com.bryanamaya.tecnocinetico.util.ParticleShapes.disk(level, ModParticles.KINETIC_SPARK.get(), new net.minecraft.world.phys.Vec3(p.getX(), p.getY() + 0.3, p.getZ()),
                1.5, 1.5, 1.0, 24, 2, 0.1, 0.05, 0.1, 0.25);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    private static void showCharge(ServerPlayer p) {
        int bars = Math.round(exoCharge(p) / EXO_MAX_CHARGE * 10);
        p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_charge")
                .append(Component.literal(" " + "■".repeat(bars)).withStyle(ChatFormatting.GOLD))
                .append(Component.literal("■".repeat(10 - bars)).withStyle(ChatFormatting.DARK_GRAY)), true);
    }

    /** Salto cinético (el cliente lo pide al saltar agachado con el exoesqueleto completo). */
    public static void leap(ServerPlayer p) {
        if (!Tier2ArmorItem.hasFullSet(p, Kind.EXO) || exoCharge(p) < EXO_LEAP_COST) {
            return;
        }
        // el servidor no se fía del cliente: un salto cada 1,5 s y no estando ya cayendo (sin encadenar saltos en el aire)
        if (p.level().getGameTime() - p.getPersistentData().getLong(TAG_LEAP) < 30 || p.fallDistance > 1.5F
                || p.isFallFlying() || p.isPassenger()) {
            return;
        }
        setCharge(p, exoCharge(p) - EXO_LEAP_COST);
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        p.setDeltaMovement(look.x * 1.1D, 1.05D, look.z * 1.1D);
        p.hurtMarked = true;                                                    // manda la velocidad al cliente
        p.getPersistentData().putLong(TAG_LEAP, p.level().getGameTime());
        p.serverLevel().sendParticles(ModParticles.KINETIC_SPARK.get(), p.getX(), p.getY() + 0.1, p.getZ(), 16, 0.3, 0.05, 0.3, 0.2);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.8F, 1.4F);
        showCharge(p);
    }

    /** Inercita: salto más bajo y más corto por pieza (el salto lo calcula el cliente del propio jugador; el servidor lo acepta). */
    @SubscribeEvent
    public static void onHeavyJump(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player p) {
            int n = Tier2ArmorItem.pieces(p, Kind.INERCITA);
            if (n > 0) {
                double far = 1 - INERCITA_LEAP * n;
                p.setDeltaMovement(p.getDeltaMovement().multiply(far, 1 - INERCITA_JUMP * n, far));
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player p) || !Tier2ArmorItem.hasFullSet(p, Kind.EXO)) {
            return;
        }
        if (p.level().getGameTime() - p.getPersistentData().getLong(TAG_LEAP) < 120) {   // aterrizaje del salto: sin daño
            p.getPersistentData().remove(TAG_LEAP);
            event.setCanceled(true);
            return;
        }
        event.setDamageMultiplier(event.getDamageMultiplier() * 0.5F);
    }

    // ------------------------------------------------------------------ tier 3

    /** Piroxita: inmune al fuego. Nulita: perlas sin daño (el desfase está en ArmorAbilities). (Antes de que el golpe cuente.) */
    @SubscribeEvent
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        LivingEntity e = event.getEntity();
        var src = event.getSource();
        if (src.is(DamageTypeTags.IS_FIRE) && Tier2ArmorItem.hasPiroxiteSet(e)) {
            event.setCanceled(true);
            e.clearFire();
            return;
        }
        if (!Tier2ArmorItem.hasFullSet(e, Kind.NULLITE) || e.level().isClientSide) {
            return;
        }
        if (src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.ThrownEnderpearl) {
            event.setCanceled(true);
        }
    }

    /** Nulita: los enderman no se enfadan al mirarlos. */
    @SubscribeEvent
    public static void onEndermanAnger(net.minecraftforge.event.entity.living.EnderManAngerEvent event) {
        if (Tier2ArmorItem.hasFullSet(event.getPlayer(), Kind.NULLITE)) {
            event.setCanceled(true);
        }
    }

    /** Piroxita: quien golpea cuerpo a cuerpo arde. */
    @SubscribeEvent
    public static void onHurtT3(LivingHurtEvent event) {
        LivingEntity e = event.getEntity();
        var src = event.getSource();
        if (src.getEntity() instanceof LivingEntity attacker && src.getDirectEntity() == attacker
                && Tier2ArmorItem.hasPiroxiteSet(e)) {
            attacker.setSecondsOnFire(4);
        }
    }

    /** Táctica (+15 %) y Nulita (+10 %) de velocidad con el set completo (modificador temporal). */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || event.player.tickCount % 10 != 0) {
            return;
        }
        Player p = event.player;
        if (Tier2ArmorItem.hasPiroxiteSet(p) && p.isOnFire()) {
            p.clearFire();
        }
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        bonus(speed, TACTICAL_SPEED, "Armadura táctica", 0.15D, Tier2ArmorItem.hasFullSet(p, Kind.TACTICAL));
        bonus(speed, NULLITE_SPEED, "Armadura de nulita", 0.10D, Tier2ArmorItem.hasFullSet(p, Kind.NULLITE));
    }

    private static void bonus(AttributeInstance speed, UUID id, String name, double amount, boolean want) {
        boolean has = speed.getModifier(id) != null;
        if (want && !has) {
            speed.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
        } else if (!want && has) {
            speed.removeModifier(id);
        }
    }
}
