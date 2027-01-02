package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.effect.ModEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Clase del exoesqueleto: la decide el marco puesto ({@link ExoFrameItem#exoClass()}). Cada clase da
 * unos bonos de base que crecen con las mejoras de su árbol ({@link ExoTree}). Los bonos de rendimiento necesitan batería en el marco y gastan unos pocos FE
 * por uso; la protección (armadura) se mantiene aunque la batería esté vacía. El Pulso EMP apaga los bonos.
 * <ul>
 *   <li>{@link #SHOOTER Tirador}: recarga, retroceso y dispersión menores, las armas pesadas frenan menos y algo más de
 *       velocidad. </li>
 *   <li>{@link #MELEE Combatiente}: cuerpo a cuerpo. La única con vida extra.</li>
 *   <li>{@link #PIONEER Pionero} (une a los antiguos Ingeniero y Explorador): pica más rápido, llega más lejos, gasta menos
 *       batería, aguanta caídas y fuego, corre, salta y nada más, y mejora el arco.</li>
 * </ul>
 * Solo lee el equipo (sincronizado al cliente), así que vale en los dos lados. Sin estado propio: multijugador seguro.
 */
public enum ExoClass {
    SHOOTER("shooter"), MELEE("melee"), PIONEER("explorer");           // el id "explorer" se conserva: nombra modelos y texturas



    /** Armadura de un marco con árbol recién hecho. */
    private static final int TREE_ARMOR = 2;

    /** FE por recarga (Tirador), por golpe (Combatiente) y por flecha o bloque (Pionero). */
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
    public int armor(ItemStack frame) {
        return !(frame.getItem() instanceof ExoFrameItem) ? 0 : TREE_ARMOR + (ExoTree.owns(frame, ExoTree.Node.ARMOR) ? 4 : ExoTree.owns(frame, ExoTree.Node.HARNESS) || ExoTree.owns(frame, ExoTree.Node.INSULATION) ? 2 : 0);
    }

    /** Vida extra (Combatiente con Vitalidad). */
    public int health(ItemStack frame) {
        return ExoTree.owns(frame, ExoTree.Node.VITALITY) ? 8 : 0;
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

    // ------------------------------------------------------------------ Tirador: lo que da su marco según las mejoras

    private static float with(ItemStack frame, float base, ExoTree.Node n, float extra) {
        return base + (ExoTree.owns(frame, n) ? extra : 0);
    }

    /** Recarga más rápida. */
    public static float reload(ItemStack frame) {
        return with(frame, .10F, ExoTree.Node.QUICK_HANDS, .20F);
    }

    /** Menos retroceso y menos dispersión. */
    public static float steady(ItemStack frame) {
        return with(frame, .10F, ExoTree.Node.STABILITY, .20F);
    }

    /** Las armas pesadas frenan menos. */
    public static float heavy(ItemStack frame) {
        return with(frame, .25F, ExoTree.Node.HARNESS, .40F);
    }

    /** Velocidad al andar. */
    public static float speed(ItemStack frame) {
        return with(frame, .05F, ExoTree.Node.HARNESS, .05F);
    }

    // ------------------------------------------------------------------ Pionero

    /** Picar, talar y cavar más rápido. */
    public static float mining(ItemStack frame) {
        return with(frame, .15F, ExoTree.Node.DRILLING, .30F);
    }

    /** Alcance para construir. */
    public static float reach(ItemStack frame) {
        return with(frame, .5F, ExoTree.Node.DRILLING, 1.0F);
    }

    /** Los gadgets y mejoras gastan menos batería. */
    public static float saving(ItemStack frame) {
        return with(frame, .10F, ExoTree.Node.EFFICIENCY, .20F);
    }

    /** Menos daño de caída (los Amortiguadores quitan además los primeros bloques). */
    public static float fall(ItemStack frame) {
        return .25F;
    }

    /** Menos daño de fuego y lava. */
    public static float fire(ItemStack frame) {
        return with(frame, .15F, ExoTree.Node.INSULATION, .30F);
    }

    public static float swim(ItemStack frame) {
        return with(frame, .15F, ExoTree.Node.INSULATION, .30F);
    }

    public static float run(ItemStack frame) {
        return with(frame, .10F, ExoTree.Node.STRIDE, .10F);
    }

    /** Impulso extra al saltar. */
    public static float jump(ItemStack frame) {
        return with(frame, .06F, ExoTree.Node.STRIDE, .08F);
    }

    /** Daño de flechas. */
    public static float bow(ItemStack frame) {
        return with(frame, .10F, ExoTree.Node.ARCHERY, .20F);
    }

    // ------------------------------------------------------------------ multiplicadores para las armas

    private static float less(Player p, java.util.function.Function<ItemStack, Float> bonus) {
        return SHOOTER.tier(p) > 0 ? 1.0F - bonus.apply(frame(p)) : 1.0F;
    }

    /** Multiplicador de los ticks de recarga (Tirador). */
    public static float reloadFactor(Player p) {
        return less(p, ExoClass::reload);
    }

    /** Multiplicador del retroceso (Tirador). Lo usa el cliente. */
    public static float recoilFactor(Player p) {
        return less(p, ExoClass::steady) * (ExoTree.has(p, ExoTree.Node.STABILIZERS) ? 0.7F : 1.0F);
    }

    /** Multiplicador de la dispersión (Tirador). */
    public static float spreadFactor(Player p) {
        return less(p, ExoClass::steady);
    }

    /** Multiplicador del freno de las armas pesadas (Tirador). */
    public static float heavyFactor(Player p) {
        return less(p, ExoClass::heavy);
    }
}
