package com.bryanamaya.tecnocinetico.item.custom;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Munición normal y su versión cinética, en TODOS los calibres: Bala Normal / Balas Cinéticas (pistola, subfusil,
 * revólver), Balas de Rifle / Balas de Rifle Cinéticas, Cartuchos / Cartuchos Cinéticos y Cinta de Rifle / Cinta
 * Cinética ({@link #kineticOf}). La cinética lleva un núcleo de cinetrita que libera su energía al impactar:
 * <b>Impacto cinético</b> = además del daño normal, {@link #PIERCE} de ese daño atraviesa la armadura
 * (daño {@code tecnocinetico:kinetic_impact}) y empuja al objetivo, con el estallido cian. Contra <b>máquinas</b> de la IA
 * (etiqueta {@code tecnocinetico:machines}) suma además {@link #MACHINE_BONUS}: sobrecarga sus circuitos.
 * <p>
 * Un cargador (o el arma, si carga bala a bala) lleva un solo tipo: la marca {@link #TAG} dice si son cinéticas. Al
 * llenar un cargador vacío se usan cinéticas si hay; si ya tiene balas, sigue con el mismo tipo.
 */
public final class KineticRounds {

    public static final String TAG = "KineticRounds";
    /** Fracción del daño que el impacto cinético añade atravesando la armadura. */
    public static final float PIERCE = 0.35F;
    public static final double PUSH = 0.45D;
    /** Daño extra (fracción del disparo) contra máquinas de la IA: la cinetrita sobrecarga sus circuitos. */
    public static final float MACHINE_BONUS = 0.5F;
    /** Entidades que cuentan como máquinas (drones, torretas, Enjambre, jefes mecánicos). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> MACHINES = net.minecraft.tags.TagKey.create(
            Registries.ENTITY_TYPE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "machines"));
    public static final ResourceKey<DamageType> KINETIC_IMPACT = ResourceKey.create(Registries.DAMAGE_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "kinetic_impact"));

    private KineticRounds() {}

    public static boolean is(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(TAG);
    }

    public static void set(ItemStack stack, boolean kinetic) {
        if (kinetic) {
            stack.getOrCreateTag().putBoolean(TAG, true);
        } else if (stack.getTag() != null) {
            stack.removeTagKey(TAG);
            if (stack.getTag() != null && stack.getTag().isEmpty()) {
                stack.setTag(null);
            }
        }
    }

    /** Versión cinética de una munición normal, o null si no tiene. */
    @javax.annotation.Nullable
    public static Item kineticOf(Item normal) {
        if (normal == ModItems.STANDARD_ROUND.get()) {
            return ModItems.KINETIC_ROUND.get();
        }
        if (normal == ModItems.RIFLE_ROUND.get()) {
            return ModItems.KINETIC_RIFLE_ROUND.get();
        }
        if (normal == ModItems.SHOTGUN_SHELL.get()) {
            return ModItems.KINETIC_SHOTGUN_SHELL.get();
        }
        if (normal == ModItems.RIFLE_BELT.get()) {
            return ModItems.KINETIC_RIFLE_BELT.get();
        }
        if (normal == ModItems.GRENADE.get()) {
            return ModItems.KINETIC_GRENADE.get();
        }
        if (normal == ModItems.GUIDED_ROCKET.get()) {
            return ModItems.KINETIC_ROCKET.get();
        }
        if (normal == ModItems.FUEL_CANISTER.get()) {
            return ModItems.KINETIC_FUEL_CANISTER.get();
        }
        return null;
    }

    // ------------------------------------------------------------------ munición perseguidora

    /** Marca del arma (lanzacohetes) que lleva cargada munición perseguidora. */
    public static final String SEEKER_TAG = "SeekerRounds";

    /**
     * Versión perseguidora de una munición normal (pistola: Balas Perseguidoras; francotirador: Balas de Rifle
     * Perseguidoras; lanzacohetes: Cohete Perseguidor), o null. Traen su propio circuito: no necesitan módulo.
     */
    @javax.annotation.Nullable
    public static Item seekerOf(Item normal) {
        if (normal == ModItems.STANDARD_ROUND.get()) {
            return ModItems.GUIDED_ROUND.get();
        }
        if (normal == ModItems.RIFLE_ROUND.get()) {
            return ModItems.SEEKER_RIFLE_ROUND.get();
        }
        if (normal == ModItems.GUIDED_ROCKET.get()) {
            return ModItems.SEEKER_ROCKET.get();
        }
        return null;
    }

    public static boolean isSeeker(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(SEEKER_TAG);
    }

    public static void setSeeker(ItemStack stack, boolean seeker) {
        if (seeker) {
            stack.getOrCreateTag().putBoolean(SEEKER_TAG, true);
        } else if (stack.getTag() != null) {
            stack.removeTagKey(SEEKER_TAG);
        }
    }

    /**
     * Objetivo de una munición perseguidora: el mob HOSTIL más alineado con la mira dentro del cono, al alcance y con
     * línea de visión (nunca supervivientes, animales ni mascotas). Null si no hay: entonces va recta.
     */
    @javax.annotation.Nullable
    public static LivingEntity seekTarget(net.minecraft.world.level.Level level, Player player, Vec3 eye, Vec3 look,
                                          double range, double coneDeg) {
        double minCos = Math.cos(Math.toRadians(coneDeg));
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && e.isAlive() && e instanceof net.minecraft.world.entity.monster.Enemy && !e.isSpectator())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 1e-3) {
                continue;
            }
            double cos = to.scale(1.0D / dist).dot(look);
            if (cos < minCos) {
                continue;
            }
            if (level.clip(new net.minecraft.world.level.ClipContext(eye, e.getBoundingBox().getCenter(),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player))
                    .getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                continue;
            }
            double score = (1.0D - cos) * 60.0D + dist * 0.05D;       // prioriza lo que está en la mira
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    public static boolean hasKinetic(Item normal) {
        return kineticOf(normal) != null;
    }

    /** El paquete a usar de esa munición: el cinético o el normal. */
    public static Item pack(Item normal, boolean kinetic) {
        Item k = kineticOf(normal);
        return kinetic && k != null ? k : normal;
    }

    /** ¿Es un paquete de esa munición, normal o cinética? */
    public static boolean isPackOf(ItemStack s, Item normal) {
        Item k = kineticOf(normal);
        return s.is(normal) || k != null && s.is(k);
    }

    /** Tipo a cargar en un arma o cargador VACÍO de esa munición: cinéticas si hay alguna, si no normales. */
    public static boolean chooseFor(Player player, Item normal) {
        Item k = kineticOf(normal);
        return k != null && (player.getAbilities().instabuild || AmmoPackItem.available(player, k) > 0);
    }

    /** Paquete de munición de pistola de ese tipo. */
    public static Item pack(boolean kinetic) {
        return kinetic ? ModItems.KINETIC_ROUND.get() : ModItems.STANDARD_ROUND.get();
    }

    /** ¿Es un paquete de bala de pistola (normal o cinética)? */
    public static boolean isPistolPack(ItemStack s) {
        return s.is(ModItems.STANDARD_ROUND.get()) || s.is(ModItems.KINETIC_ROUND.get());
    }

    /**
     * Tipo a cargar en un arma o cargador VACÍO: cinéticas si hay alguna en el inventario, si no normales.
     */
    public static boolean chooseFor(Player player) {
        return player.getAbilities().instabuild || AmmoPackItem.available(player, ModItems.KINETIC_ROUND.get()) > 0;
    }

    /** Balas normales contra máquinas: rebotan en el blindaje. */
    public static final float NORMAL_VS_MACHINE = 0.5F;
    /** Balas cinéticas contra carne: la atraviesan sin frenarse y dejan menos daño. */
    public static final float KINETIC_VS_FLESH = 0.6F;

    /**
     * Daño del disparo según la munición y el objetivo: las normales son para la carne (Lote, saqueadores, mobs) y
     * las cinéticas para las máquinas de la IA (etiqueta {@link #MACHINES}).
     */
    public static float bulletDamage(Entity target, float damage, boolean kinetic) {
        boolean machine = target.getType().is(MACHINES);
        return damage * (machine ? (kinetic ? 1.0F : NORMAL_VS_MACHINE) : (kinetic ? KINETIC_VS_FLESH : 1.0F));
    }

    /** Impacto cinético: daño extra que atraviesa la armadura, empuje en la dirección del disparo y estallido cian. */
    public static void onHit(ServerLevel level, Player shooter, Entity target, float baseDamage, Vec3 dir) {
        if (target instanceof com.bryanamaya.tecnocinetico.entity.boss.DredgerPart part) {   // brazo de la Draga: el mismo extra que a las máquinas
            part.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(KINETIC_IMPACT),
                    shooter), baseDamage * (PIERCE + MACHINE_BONUS));
            return;
        }
        if (!(target instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        living.invulnerableTime = 0;
        boolean machine = living.getType().is(MACHINES);
        if (machine) {   // contra la carne solo empuja: el daño extra es para los circuitos
            living.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(KINETIC_IMPACT),
                    shooter), baseDamage * (PIERCE + MACHINE_BONUS));
        }
        Vec3 d = new Vec3(dir.x, 0, dir.z);
        if (d.lengthSqr() > 1e-6) {
            d = d.normalize().scale(PUSH);
            living.push(d.x, 0.12, d.z);
            living.hurtMarked = true;
        }
        Vec3 c = living.getBoundingBox().getCenter();
        level.sendParticles(ModParticles.KINETIC_BURST.get(), c.x, c.y, c.z, 0, 0.8, 0, 0, 1);
        level.sendParticles(ModParticles.KINETIC_SPARK.get(), c.x, c.y, c.z, machine ? 22 : 8, 0.1, 0.1, 0.1, machine ? 0.35 : 0.2);
        if (machine) {   // cortocircuito: chisporroteo eléctrico
            level.playSound(null, c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.PLAYERS, 0.6F, 1.8F);
        }
        level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.7F, 1.6F);
    }
}
