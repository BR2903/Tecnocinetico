package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Daño de las armas a distancia. No es un golpe cuerpo a cuerpo (playerAttack): sin entidad directa, así la represalia
 * de la Piroxita no quema al tirador a 40 bloques. Las balas llevan la etiqueta is_projectile (la armadura de Inercita
 * y la de chatarra las reducen); las armas de energía (impulso, arco, lanza, lanzallamas) no.
 */
public final class WeaponDamage {

    public static final ResourceKey<DamageType> BULLET = key("bullet");
    public static final ResourceKey<DamageType> ENERGY = key("energy_weapon");

    /** Rifle de Antimateria: ignora armadura y encantamientos de protección (etiquetas bypasses_armor y bypasses_enchantments). */
    public static final ResourceKey<DamageType> ANTIMATTER = key("antimatter");

    /** Misil Nuclear: cuenta como explosión (etiqueta is_explosion). */
    public static final ResourceKey<DamageType> NUCLEAR = key("nuclear");

    private WeaponDamage() {}

    private static ResourceKey<DamageType> key(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
    }

    private static DamageSource of(Level level, ResourceKey<DamageType> type, Entity shooter) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), null, shooter);
    }

    public static DamageSource bullet(Level level, Entity shooter) {
        return of(level, BULLET, shooter);
    }

    public static DamageSource antimatter(Level level, Entity shooter) {
        return of(level, ANTIMATTER, shooter);
    }

    public static DamageSource nuclear(Level level, @javax.annotation.Nullable Entity shooter) {
        return of(level, NUCLEAR, shooter);
    }

    public static DamageSource energy(Level level, Entity shooter) {
        return of(level, ENERGY, shooter);
    }
}
