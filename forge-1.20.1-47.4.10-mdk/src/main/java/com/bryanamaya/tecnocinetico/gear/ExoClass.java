package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.effect.ModEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Clase del exoesqueleto: la decide el marco puesto ({@link ExoFrameItem#exoClass()}). Cada clase da bonos que crecen
 * con el tier del marco (Mk I/II/III). Los bonos de rendimiento necesitan batería en el marco y gastan unos pocos FE
 * por uso; la protección (armadura) se mantiene aunque la batería esté vacía. El Pulso EMP apaga los bonos.
 * <ul>
 *   <li>{@link #SHOOTER Tirador}: recarga, retroceso y dispersión menores, las armas pesadas frenan menos, algo más de
 *       velocidad y armadura ligera.</li>
 *   <li>{@link #MELEE Combatiente}: más daño cuerpo a cuerpo y con el arco (tensa más rápido), resistencia al empuje y
 *       más armadura.</li>
 *   <li>{@link #ENGINEER Ingeniero}: pica, tala y cava más rápido, más alcance para construir y los gadgets y módulos
 *       gastan menos batería.</li>
 *   <li>{@link #EXPLORER Explorador}: menos daño de caída y de fuego, salta más, corre y nada más rápido.</li>
 * </ul>
 * Solo lee el equipo (sincronizado al cliente), así que vale en los dos lados. Sin estado propio: multijugador seguro.
 */
public enum ExoClass {
    SHOOTER("shooter"), MELEE("melee"), ENGINEER("engineer"), EXPLORER("explorer");

    // por tier del marco (índice 0 sin usar)
    public static final float[] RELOAD = {0, .10F, .20F, .30F};          // recarga más rápida (Tirador)
    public static final float[] RECOIL = {0, .10F, .20F, .30F};          // menos retroceso (Tirador)
    public static final float[] SPREAD = {0, .10F, .20F, .30F};          // menos dispersión (Tirador)
    public static final float[] HEAVY = {0, .25F, .45F, .65F};           // las armas pesadas frenan menos (Tirador)
    public static final float[] SPEED = {0, .05F, .075F, .10F};          // velocidad (Tirador)
    public static final float[] MELEE_DMG = {0, .10F, .20F, .30F};       // daño cuerpo a cuerpo y flechas (Combatiente)
    public static final float[] KNOCKBACK = {0, .10F, .20F, .30F};       // resistencia al empuje (Combatiente)
    public static final float[] MINING = {0, .15F, .30F, .45F};          // picar/talar/cavar (Ingeniero)
    public static final float[] REACH = {0, .5F, 1F, 1.5F};             // alcance de bloques (Ingeniero)
    public static final float[] SAVING = {0, .10F, .20F, .30F};          // gadgets y módulos gastan menos (Ingeniero)
    public static final float[] FALL = {0, .25F, .50F, .75F};            // menos daño de caída (Explorador)
    public static final float[] FIRE = {0, .15F, .30F, .45F};            // menos daño de fuego y lava (Explorador)
    public static final float[] JUMP = {0, .06F, .10F, .14F};            // impulso extra al saltar (Explorador; ~+1/2 bloque en Mk III)
    public static final float[] RUN = {0, .10F, .15F, .20F};             // velocidad (Explorador)
    public static final float[] SWIM = {0, .15F, .30F, .45F};            // nado (Explorador)

    /** FE por recarga (Tirador), por golpe o flecha (Combatiente) y por bloque (Ingeniero). */
    public static final int USE_FE = 3;
    /** FE por segundo mientras los bonos pasivos (velocidad, empuje, alcance) están activos. */
    public static final int IDLE_FE = 1;

    private final String id;

    ExoClass(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** Armadura extra del marco (no necesita batería). */
    public int armor(int tier) {
        return tier <= 0 ? 0 : this == MELEE ? 2 * tier : tier;
    }

    /** Dureza de armadura extra (Combatiente). */
    public int toughness(int tier) {
        return this == MELEE ? Math.max(0, tier - 1) : 0;
    }

    /** Vida extra (Combatiente Mk III). */
    public int health(int tier) {
        return this == MELEE && tier >= 3 ? 4 : 0;
    }

    // ------------------------------------------------------------------ consultas

    /** Marco puesto (o vacío). */
    public static ItemStack frame(Player p) {
        return TacticalGear.of(p).map(g -> g.get(TacticalGear.FRAME)).orElse(ItemStack.EMPTY);
    }

    /** Tier del marco de esta clase que lleva el jugador, aunque no tenga batería (0 si lleva otra clase o ninguno). */
    public int wornTier(Player p) {
        return frame(p).getItem() instanceof ExoFrameItem f && f.exoClass() == this && !p.isSpectator() ? f.tier() : 0;
    }

    /** Tier si los bonos de esta clase están en marcha: marco de esta clase, con batería y sin EMP; si no, 0. */
    public int tier(Player p) {
        ItemStack frame = frame(p);
        if (!(frame.getItem() instanceof ExoFrameItem f) || f.exoClass() != this || p.isSpectator()
                || ExoFrameItem.energy(frame) <= 0 || p.hasEffect(ModEffects.EMP.get())) {
            return 0;
        }
        return f.tier();
    }

    /** Gasta batería por usar un bono (solo servidor; no hace nada en el cliente ni en creativo). */
    public static void use(Player p, int fe) {
        if (!p.level().isClientSide && !p.getAbilities().instabuild) {
            TacticalGear.of(p).ifPresent(g -> g.drain(Math.min(fe, g.energy())));
        }
    }

    // ------------------------------------------------------------------ multiplicadores para las armas

    /** Multiplicador de los ticks de recarga (Tirador). */
    public static float reloadFactor(Player p) {
        return 1.0F - RELOAD[SHOOTER.tier(p)];
    }

    /** Multiplicador del retroceso (Tirador). Lo usa el cliente. */
    public static float recoilFactor(Player p) {
        return (1.0F - RECOIL[SHOOTER.tier(p)])
                * (TacticalGear.hasModule(p, com.bryanamaya.tecnocinetico.item.ModItems.STABILIZER_ARMS) ? 0.7F : 1.0F);   // Brazos Estabilizadores
    }

    /** Multiplicador de la dispersión (Tirador). */
    public static float spreadFactor(Player p) {
        return 1.0F - SPREAD[SHOOTER.tier(p)];
    }

    /** Multiplicador del freno de las armas pesadas (Tirador). */
    public static float heavyFactor(Player p) {
        return 1.0F - HEAVY[SHOOTER.tier(p)];
    }
}
