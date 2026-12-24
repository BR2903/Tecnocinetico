package com.bryanamaya.tecnocinetico.effect;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Daños propios que antes usaban el daño "mágico" de Minecraft (y su mensaje "murió por magia"): ácido, haz de inercia
 * de las anclas y pulso electromagnético. Ignoran la armadura igual que antes (etiqueta minecraft:bypasses_armor).
 */
public final class HazardDamage {

    public static final ResourceKey<DamageType> ACID = key("acid");
    public static final ResourceKey<DamageType> INERTIA_BEAM = key("inertia_beam");
    public static final ResourceKey<DamageType> EMP = key("emp");

    private HazardDamage() {}

    private static ResourceKey<DamageType> key(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
    }

    public static DamageSource of(Level level, ResourceKey<DamageType> type, @Nullable Entity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), attacker, attacker);
    }
}
