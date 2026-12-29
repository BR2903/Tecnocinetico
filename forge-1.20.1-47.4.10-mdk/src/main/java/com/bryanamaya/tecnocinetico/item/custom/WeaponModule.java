package com.bryanamaya.tecnocinetico.item.custom;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Módulos de mejora para armas. Cada uno ocupa su propia ranura, así que se pueden combinar todos (salvo
 * los que chocan entre sí, ver {@link #conflictsWith}). Cada módulo es de una familia de arma (pistola,
 * escopeta, rifle) y solo se instala en esa. Se guardan en el NBT del arma como una máscara de bits
 * ("Modules"; bit = 1 << ordinal, así que los nuevos se AÑADEN AL FINAL para no cambiar los guardados).
 */
public enum WeaponModule {
    /** Mira de Puntería Cinética: zoom y retícula al apuntar (no corrige la trayectoria). */
    OPTIC("optic", Family.PISTOL),
    /** Cargador Ampliado: más balas por cargador. */
    EXTENDED_MAG("extended_mag", Family.PISTOL),
    /** Cañón de Inercita: más daño y alcance. */
    INERCITA_BARREL("inercita_barrel", Family.PISTOL),
    /** Acelerador de Recarga: recarga más rápida. */
    QUICK_RELOAD("quick_reload", Family.PISTOL),
    /**
     * Guía de Enjambre: trayectoria automática; la bala busca al mob más cercano al rayo. Se fabrica con
     * Núcleos de Enjambre (Nodos de Colmena) y es, a propósito, el módulo más caro del mod.
     */
    SEEKER("seeker", Family.PISTOL),

    // ---- Escopeta de Caño
    /** Estrangulador: -40 % de dispersión. No se combina con los cañones recortados. */
    CHOKE("choke", Family.SHOTGUN),
    /** Cañones Recortados: +25 % de daño por perdigón, +50 % de dispersión, -30 % de alcance. */
    SAWED_OFF("sawed_off", Family.SHOTGUN),
    /** Cartuchera Rápida: carga los cartuchos un 40 % más rápido. */
    SPEED_LOADER("speed_loader", Family.SHOTGUN),

    // ---- Rifle de Cerrojo
    /** Mira Telescópica: zoom fuerte y visor a pantalla completa al apuntar. */
    SCOPE("scope", Family.RIFLE),
    /** Cerrojo Pulido: un 35 % más de cadencia. */
    POLISHED_BOLT("polished_bolt", Family.RIFLE),
    /** Cañón de Inercita (rifle): +6 de daño y +20 bloques de alcance. */
    RIFLE_BARREL("rifle_barrel", Family.RIFLE),

    // ---- Subfusil
    /** Silenciador: disparo apagado (se oye poco y sin fogonazo), -15 % de alcance. */
    SUPPRESSOR("suppressor", Family.SMG),
    /** Cargador de Tambor: 35 balas (vacía dos cargadores al recargar), recarga un 40 % más lenta. */
    DRUM_MAG("drum_mag", Family.SMG),
    /** Empuñadura Frontal: -40 % de retroceso y la ráfaga abre la mitad el grupo. */
    FOREGRIP("foregrip", Family.SMG),

    // ---- Francotirador
    /** Freno de Boca: -50 % de retroceso. */
    MUZZLE_BRAKE("muzzle_brake", Family.SNIPER),
    /** Cerrojo Rápido: un 30 % más de cadencia. */
    FAST_BOLT("fast_bolt", Family.SNIPER),
    /** Cañón Perforante: la bala atraviesa hasta 2 enemigos más (-25 % de daño por cada uno). */
    PIERCING_BARREL("piercing_barrel", Family.SNIPER),

    // ---- Arco de Poleas
    /** Poleas de Leva: tensado completo en 0,5 s (antes 0,7 s). */
    CAM_PULLEYS("cam_pulleys", Family.BOW),
    /** Visor de Pines: flechas mucho más precisas y algo de zoom al tensar. */
    PIN_SIGHT("pin_sight", Family.BOW),
    /** Estabilizador: +1,5 de daño base en los tiros con el arco tensado del todo. */
    STABILIZER("stabilizer", Family.BOW),

    // ---- Ametralladora ligera
    /** Bípode: agachado, -65 % de dispersión y -70 % de retroceso. */
    BIPOD("bipod", Family.LMG),
    /** Cañón Pesado: +25 % de daño y la ráfaga abre la mitad el grupo. */
    HEAVY_BARREL("heavy_barrel", Family.LMG),
    /** Caja de Cinta Larga: 100 balas (vacía dos cajas al recargar), recarga un 30 % más lenta. */
    BELT_BOX("belt_box", Family.LMG),

    // ---- Tier 3: fusil de asalto, rifle de riel, lanzagranadas, cañón de impulso, arco voltaico, lanzacohetes, minigun
    /** Mira Holográfica: apuntando, la mitad de dispersión. */
    HOLO_SIGHT("holo_sight", Family.ASSAULT),
    /** Compensador: -40 % de retroceso. */
    COMPENSATOR("compensator", Family.ASSAULT),
    /** Cargadores Acoplados: 50 balas (vacía dos cargadores), recarga un 30 % más lenta. */
    DUAL_MAG("dual_mag", Family.ASSAULT),
    /** Condensadores Rápidos: carga completa en 1 s (antes 1,5 s). */
    QUICK_CAPACITORS("quick_capacitors", Family.RAIL),
    /** Bobinas de Sobrecarga: +25 % de daño. */
    OVERCHARGE_COIL("overcharge_coil", Family.RAIL),
    /** Raíles Reforzados: atraviesa 7 enemigos y 12 bloques blandos (antes 4 y 6). */
    REINFORCED_RAILS("reinforced_rails", Family.RAIL),
    /** Tubo Largo: la granada sale un 40 % más rápida (llega más lejos). */
    LONG_TUBE("long_tube", Family.GRENADE),
    /** Tambor de Seis: 6 granadas (antes 4). */
    BIG_DRUM("big_drum", Family.GRENADE),
    /** Palanca de Carga: carga las granadas un 40 % más rápido. */
    QUICK_DRUM("quick_drum", Family.GRENADE),
    /** Campana Ancha: cono de 50° (antes 35°). No se combina con la Lente de Enfoque. */
    WIDE_EMITTER("wide_emitter", Family.PULSE),
    /** Lente de Enfoque: 12 bloques de alcance y cono de 25°. No se combina con la Campana Ancha. */
    FOCUS_LENS("focus_lens", Family.PULSE),
    /** Regulador de Célula: 9 disparos por Célula de Impulso (antes 6). */
    CELL_REGULATOR("cell_regulator", Family.PULSE),
    /** Bobina de Cadena: el rayo salta a 7 objetivos (antes 4). */
    CHAIN_COIL("chain_coil", Family.ARC),
    /** Ionizador: el rayo salta hasta 10 bloques entre objetivos (antes 6). */
    IONIZER("ionizer", Family.ARC),
    /** Condensador de Descarga: +30 % de daño. */
    DISCHARGE_CAPACITOR("discharge_capacitor", Family.ARC),
    /** Tubo Doble: 2 cohetes cargados (antes 1). */
    TWIN_TUBE("twin_tube", Family.ROCKET),
    /** Bandeja de Carga: carga los cohetes un 40 % más rápido. */
    ROCKET_LOADER("rocket_loader", Family.ROCKET),
    /** Ordenador de Seguimiento: el Cohete Perseguidor fija desde 140 bloques y en un cono el doble de ancho. */
    TRACKING_COMPUTER("tracking_computer", Family.ROCKET),
    /** Motor de Arranque: los cañones giran a tope en 0,5 s (antes 1 s). */
    SPIN_MOTOR("spin_motor", Family.MINIGUN),
    /** Caja de Munición Grande: 300 balas (vacía dos cajas al recargar). */
    BIG_AMMO_BOX("big_ammo_box", Family.MINIGUN),
    /** Camisa de Refrigeración: la ráfaga abre la mitad el grupo. */
    COOLING_JACKET("cooling_jacket", Family.MINIGUN),
    /** Carrete de Arrastre: el virote lleva cable y trae a quien le da. Solo lo suelta la Draga. */
    HARPOON_REEL("harpoon_reel", Family.HARPOON);

    /** Tipo de arma al que pertenece cada módulo (los nuevos van al final; no se guardan). */
    public enum Family { PISTOL, SHOTGUN, RIFLE, SMG, HEAVY, SNIPER, LMG, BOW, ASSAULT, RAIL, GRENADE, PULSE, ARC, ROCKET, MINIGUN, HARPOON }

    private static final String TAG = "Modules";

    private final String id;
    private final Family family;

    WeaponModule(String id, Family family) {
        this.id = id;
        this.family = family;
    }

    public Family family() {
        return family;
    }

    /** Familia del arma (null si no es un arma con módulos). */
    @org.jetbrains.annotations.Nullable
    public static Family familyOf(ItemStack weapon) {
        if (weapon.getItem() instanceof KineticPistolItem) {
            return Family.PISTOL;
        }
        if (weapon.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem g) {
            return g.family();
        }
        if (weapon.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem) {
            return Family.BOW;
        }
        return null;
    }

    public boolean appliesTo(ItemStack weapon) {
        return familyOf(weapon) == family;
    }

    /** Módulos incompatibles entre sí (no pueden instalarse a la vez). */
    public boolean conflictsWith(WeaponModule other) {
        return (this == CHOKE && other == SAWED_OFF) || (this == SAWED_OFF && other == CHOKE)
                || (this == WIDE_EMITTER && other == FOCUS_LENS) || (this == FOCUS_LENS && other == WIDE_EMITTER);
    }

    /**
     * Máscara "local" de 0..7 con los módulos de la familia del arma, en orden (la usa el modelo del arma
     * para elegir la combinación: bit 0 = primer módulo de la familia, etc.).
     */
    public static int localMask(ItemStack weapon) {
        Family f = familyOf(weapon);
        int out = 0, i = 0;
        for (WeaponModule m : values()) {
            if (m.family == f) {
                if (has(weapon, m)) {
                    out |= 1 << i;
                }
                i++;
            }
        }
        return out;
    }

    public String id() {
        return id;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public Component displayName() {
        return Component.translatable("item.tecnocinetico.module_" + id);
    }

    public Component effectText() {
        return Component.translatable("tooltip.tecnocinetico.module_" + id);
    }

    // ------------------------------------------------------------------ NBT del arma

    public static int getMask(ItemStack weapon) {
        CompoundTag tag = weapon.getTag();
        return tag == null ? 0 : tag.getInt(TAG);
    }

    /**
     * ¿Lleva este módulo? Comprueba también la familia: hay más de 32 módulos y los bits se repiten entre armas distintas
     * (el Carrete de Arrastre del arpón comparte bit con el tambor del subfusil).
     */
    public static boolean has(ItemStack weapon, WeaponModule module) {
        return (getMask(weapon) & module.bit()) != 0 && module.appliesTo(weapon);
    }

    public static void install(ItemStack weapon, WeaponModule module) {
        setMask(weapon, getMask(weapon) | module.bit());
    }

    public static void setMask(ItemStack weapon, int mask) {
        weapon.getOrCreateTag().putInt(TAG, mask);
    }
}
