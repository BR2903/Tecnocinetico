package com.bryanamaya.tecnocinetico.item.armor;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind;
import com.bryanamaya.tecnocinetico.lore.CapatazAdaptation;
import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * Armadura del Capataz (tier 5, conjunto completo): te pones en su lugar.
 * <ul>
 * <li><b>Escudo</b>: {@link #SHIELD} puntos de absorción que vuelven solos tras {@link #SHIELD_WAIT} ticks sin recibir daño.</li>
 * <li><b>Límite por golpe</b>: ninguno quita más de un tercio de la vida máxima (sí el vacío y /kill).</li>
 * <li><b>Tregua</b>: las máquinas de la IA y los Lote no atacan a quien la lleva. Si golpea a uno (o a un jefe de la IA),
 * todos vuelven a tratarlo como enemigo hasta que pase {@link #PROVOKED} ticks sin golpearlos. Los jefes no la respetan.</li>
 * <li><b>Toma de control</b> (tecla Z, ver {@link ArmorAbilities}): hasta {@link #MAX} de ellos a {@link #RANGE} bloques
 * luchan para el jugador y al acabar se apagan. Usa el mismo sistema que el Intrusor de Red ({@link NetworkHack}).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazArmor {

    public static final int MAX = 8, CONTROL = 400, PROVOKED = 600, SHIELD_WAIT = 160;
    public static final double RANGE = 20.0D;
    public static final float SHIELD = 20.0F, MAX_HIT = 1.0F / 3.0F;
    private static final String TAG_HURT = "TecnoCoreHurt", TAG_PROVOKED = "TecnoCoreProvoked", TAG_SHIELD = "TecnoCoreShield";
    private static final TagKey<EntityType<?>> MACHINES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "machines"));
    private static final DustParticleOptions SIGNAL = new DustParticleOptions(new Vector3f(0.38F, 0.89F, 0.96F), 0.9F);

    private CapatazArmor() {}

    public static boolean worn(LivingEntity e) {
        return Tier2ArmorItem.hasFullSet(e, Kind.CORE);
    }

    /** Máquinas de la IA y Lote que se pueden controlar (sin jefes ni nodos). */
    public static boolean controllable(Entity e) {
        return e instanceof Mob m && (m.getType().is(NetworkHack.HACKABLE) || CapatazAdaptation.isLote(m));
    }

    // ------------------------------------------------------------------ tregua

    /** ¿Este enemigo no debe atacar a este jugador? */
    public static boolean truce(@Nullable Entity mob, @Nullable Entity target) {
        return mob != null && target instanceof Player p && (controllable(mob) || mob.getType() == ModEntities.HIVE_NODE.get()) && worn(p)
                && p.level().getGameTime() >= p.getPersistentData().getLong(TAG_PROVOKED);
    }

    /** Que no lo elijan, y que puedan elegir a otro jugador que esté más lejos. */
    @SubscribeEvent
    public static void visibility(LivingEvent.LivingVisibilityEvent event) {
        if (truce(event.getLookingEntity(), event.getEntity())) {
            event.modifyVisibility(0);
        }
    }

    @SubscribeEvent
    public static void changeTarget(LivingChangeTargetEvent event) {
        if (truce(event.getEntity(), event.getNewTarget())) {
            event.setCanceled(true);
        }
    }

    /** Golpear a uno rompe la tregua. Va antes de que el herido busque venganza; si otra regla anuló el golpe, no cuenta. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void provoke(LivingAttackEvent event) {
        LivingEntity hit = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer p && worn(p)
                && (controllable(hit) || hit.getType().is(MACHINES)) && !NetworkHack.hacked(hit)) {
            p.getPersistentData().putLong(TAG_PROVOKED, p.level().getGameTime() + PROVOKED);
        }
    }

    // ------------------------------------------------------------------ toma de control

    /** Toma el control de los más cercanos. Devuelve cuántos. */
    static int takeControl(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Mob> near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(RANGE),
                m -> m.isAlive() && controllable(m) && !NetworkHack.hacked(m) && m.distanceToSqr(p) <= RANGE * RANGE);
        near.sort(Comparator.comparingDouble(m -> m.distanceToSqr(p)));
        near = near.subList(0, Math.min(MAX, near.size()));
        Vec3 from = p.position().add(0, p.getBbHeight() * 0.75, 0);
        for (Mob m : near) {
            NetworkHack.control(level, m, p, CONTROL);
            Vec3 to = m.getBoundingBox().getCenter();
            ParticleShapes.line(level, SIGNAL, from, to, Math.max(4, (int) (from.distanceTo(to) * 2)));
        }
        if (near.isEmpty()) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.control.none", (int) RANGE), true);
        } else {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.control.done", near.size(), CONTROL / 20), true);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
        return near.size();
    }

    // ------------------------------------------------------------------ escudo y límite por golpe

    /** Lo que llega a la vida (ya sin armadura ni escudo). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void capHit(LivingDamageEvent event) {
        LivingEntity e = event.getEntity();
        float cap = e.getMaxHealth() * MAX_HIT;
        if (event.getAmount() > cap && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && worn(e)) {
            event.setAmount(cap);
        }
    }

    @SubscribeEvent
    public static void hurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (event.getEntity() instanceof Player p) {
            p.getPersistentData().putLong(TAG_HURT, p.level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 10 != 0) {
            return;
        }
        var data = p.getPersistentData();
        if (!worn(p)) {
            if (data.contains(TAG_SHIELD)) {                                        // se la quitó: el escudo se va con ella
                data.remove(TAG_SHIELD);
                if (!p.hasEffect(MobEffects.ABSORPTION)) {
                    p.setAbsorptionAmount(0);
                }
            }
            return;
        }
        if (p.tickCount % 20 == 0) {
            shield(p);
        }
        for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40), m -> m.getTarget() == p && truce(m, p))) {
            m.setTarget(null);                                                      // ya lo perseguían antes de la tregua
        }
    }

    private static void shield(ServerPlayer p) {
        long since = p.level().getGameTime() - p.getPersistentData().getLong(TAG_HURT);
        if (since < SHIELD_WAIT || p.getAbsorptionAmount() >= SHIELD) {
            return;
        }
        boolean empty = p.getAbsorptionAmount() <= 0;
        p.setAbsorptionAmount(Math.min(SHIELD, p.getAbsorptionAmount() + 2.0F));
        p.getPersistentData().putBoolean(TAG_SHIELD, true);
        if (empty) {
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4F, 1.8F);
        }
    }
}
