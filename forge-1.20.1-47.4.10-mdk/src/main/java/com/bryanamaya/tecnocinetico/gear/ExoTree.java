package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Árbol de mejoras del exoesqueleto (Combatiente, Tirador y Pionero): sustituye a los tiers. Un solo
 * marco por clase, tres filas de pasivas, dos ampliaciones (batería y bolsillos) y, al completar una fila, UNA
 * habilidad activa (tecla V). Se compra con materiales en el Taller de Exoesqueletos y se guarda en el NBT del marco,
 * así que viaja con él (se puede prestar, guardar en un cofre o soltar al morir).
 * <p>Los botones del Taller usan un número: 0-11 pasivas, {@link #BATTERY_BUTTON}, {@link #POCKETS_BUTTON} y desde
 * {@link #ACTIVE_BUTTON} las activas. {@link #buy} lo comprueba todo en el servidor.
 */
public final class ExoTree {

    private static final String NODES = "TreeNodes", ACTIVE = "TreeActive", BATTERY = "TreeBattery", POCKETS = "TreePockets";
    public static final int COLUMNS = 4, ROWS = 3, MAX_LEVEL = 2;
    public static final int BATTERY_BUTTON = 12, POCKETS_BUTTON = 13, ACTIVE_BUTTON = 14, BUTTONS = 17, NODES_PER_CLASS = 12, ACTIVES_PER_CLASS = 3;
    /** Orden de las clases en {@link Node} y {@link Active}. */
    private static final ExoClass[] TREES = {ExoClass.MELEE, ExoClass.SHOOTER, ExoClass.PIONEER};
    private static final int[] CAPACITY = {20_000, 40_000, 80_000};

    /** Pasivas, por filas: cada una pide la anterior de su fila. */
    public enum Node {
        STRENGTH, FISTS, STREAK, PIERCE,
        ARMOR, PLATES, VITALITY, LEECH,
        LEGS, PISTONS, FOOTING, ADRENALINE,
        // Tirador: daño, recarga y control
        CALIBER, FIRE_COMPUTER, HEADSHOT, ARMOR_PIERCING,
        QUICK_HANDS, SPRINT_RELOAD, AUTO_LOADER, SAVER,
        STABILITY, STABILIZERS, HARNESS, TRIGGER,
        // Pionero: trabajo, movimiento y supervivencia
        DRILLING, SERVOS, MAGNET, PROSPECTING,
        STRIDE, CLAWS, INSULATION, ABSORBERS,
        ARCHERY, WELDER, DYNAMO, EFFICIENCY;

        private static final Node[] ALL = values();

        public ExoClass exoClass() {
            return TREES[ordinal() / NODES_PER_CLASS];
        }

        /** Su número dentro del árbol de su clase (0-11): el del botón y el del bit guardado. */
        public int index() {
            return ordinal() % NODES_PER_CLASS;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public int row() {
            return index() / COLUMNS;
        }

        public int column() {
            return index() % COLUMNS;
        }

        /** La protección del metal no necesita batería; lo demás sí. */
        public boolean needsPower() {
            return this != ARMOR && this != VITALITY;
        }
    }

    public enum Active {
        NONE(0), FURY(1200), UNSTOPPABLE(1200), METEOR(400),
        BARRAGE(1200), MARK(1200), SALVO(600),
        TUNNEL(600), SCANNER(300), STEALTH(1200);

        /** Ticks de espera (desde que termina, si dura). */
        public final int cooldown;

        Active(int cooldown) {
            this.cooldown = cooldown;
        }

        @Nullable
        public ExoClass exoClass() {
            return this == NONE ? null : TREES[(ordinal() - 1) / ACTIVES_PER_CLASS];
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Material de una mejora. */
    public record Cost(Ingredient what, int count) {
        static Cost of(ItemLike item, int count) {
            return new Cost(Ingredient.of(item), count);
        }

        public ItemStack icon() {
            ItemStack[] all = what.getItems();
            return all.length == 0 ? ItemStack.EMPTY : all[0];
        }

        /** Cuántos lleva el jugador en el inventario. */
        public int held(Player p) {
            int n = 0;
            for (ItemStack s : p.getInventory().items) {
                if (what.test(s)) {
                    n += s.getCount();
                }
            }
            return n;
        }
    }

    public enum State { OWNED, LOCKED, AVAILABLE }

    private ExoTree() {}

    // ------------------------------------------------------------------ lectura del marco

    /** ¿Este marco usa el árbol? (los antiguos no: se convierten con {@link #convert}). */
    public static boolean usesTree(ItemStack frame) {
        return frame.getItem() instanceof ExoFrameItem && !isOld(frame);
    }

    /** Puesto de la clase del marco en las listas de {@link Node} y {@link Active}. */
    private static int set(ItemStack frame) {
        ExoClass c = ExoFrameItem.classOf(frame);
        return c == ExoClass.SHOOTER ? 1 : c == ExoClass.PIONEER ? 2 : 0;
    }

    /** Pasiva de ese botón (0-11) en el árbol de este marco. */
    public static Node node(ItemStack frame, int button) {
        return Node.ALL[set(frame) * NODES_PER_CLASS + button];
    }

    /** Habilidad de ese botón ({@link #ACTIVE_BUTTON}...) en el árbol de este marco. */
    public static Active activeOf(ItemStack frame, int button) {
        return Active.values()[set(frame) * ACTIVES_PER_CLASS + button - ACTIVE_BUTTON + 1];
    }

    private static int read(ItemStack frame, String key) {
        CompoundTag t = frame.getTag();
        return t == null || !usesTree(frame) ? 0 : t.getInt(key);
    }

    public static boolean owns(ItemStack frame, Node n) {
        return ExoFrameItem.classOf(frame) == n.exoClass() && (read(frame, NODES) >> n.index() & 1) != 0;
    }

    public static int count(ItemStack frame) {
        return Integer.bitCount(read(frame, NODES));
    }

    public static Active active(ItemStack frame) {
        int a = read(frame, ACTIVE);
        return a > 0 && a <= ACTIVES_PER_CLASS ? activeOf(frame, ACTIVE_BUTTON + a - 1) : Active.NONE;
    }

    public static int batteryLevel(ItemStack frame) {
        return Math.max(0, Math.min(MAX_LEVEL, read(frame, BATTERY)));
    }

    public static int pocketLevel(ItemStack frame) {
        return Math.max(0, Math.min(MAX_LEVEL, read(frame, POCKETS)));
    }

    public static int capacity(ItemStack frame) {
        return CAPACITY[batteryLevel(frame)];
    }

    /** Aspecto (1-3): el marco se ve más blindado según las mejoras que lleva. */
    public static int look(ItemStack frame) {
        int n = count(frame);
        return n >= 9 ? 3 : n >= 4 ? 2 : 1;
    }

    /** ¿Le funciona esta mejora al jugador? (marco puesto y, si hace falta, con batería y sin EMP). */
    public static boolean has(Player p, Node n) {
        return owns(ExoClass.frame(p), n) && (n.needsPower() ? n.exoClass().tier(p) : n.exoClass().wornTier(p)) > 0;
    }

    // ------------------------------------------------------------------ compra

    private static boolean fullRow(ItemStack frame) {
        int nodes = read(frame, NODES);
        for (int r = 0; r < ROWS; r++) {
            if ((nodes >> r * COLUMNS & 15) == 15) {
                return true;
            }
        }
        return false;
    }

    public static State state(ItemStack frame, int button) {
        if (button < BATTERY_BUTTON) {
            Node n = node(frame, button);
            return owns(frame, n) ? State.OWNED
                    : n.column() == 0 || owns(frame, node(frame, button - 1)) ? State.AVAILABLE : State.LOCKED;
        }
        if (button == BATTERY_BUTTON || button == POCKETS_BUTTON) {
            return (button == BATTERY_BUTTON ? batteryLevel(frame) : pocketLevel(frame)) >= MAX_LEVEL ? State.OWNED : State.AVAILABLE;
        }
        return active(frame) == activeOf(frame, button) ? State.OWNED : fullRow(frame) ? State.AVAILABLE : State.LOCKED;
    }

    /** Lo que cuesta ese botón con el marco como está. Columnas: hierro y cobre, inercita, Nether y End. */
    public static List<Cost> cost(ItemStack frame, int button) {
        if (button == BATTERY_BUTTON) {
            return batteryLevel(frame) == 0 ? List.of(Cost.of(Items.COPPER_INGOT, 8), Cost.of(Items.REDSTONE_BLOCK, 2))
                    : List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 2), Cost.of(Items.REDSTONE_BLOCK, 4));
        }
        if (button == POCKETS_BUTTON) {
            return pocketLevel(frame) == 0 ? List.of(new Cost(Ingredient.of(ModItems.CANVAS_OR_LEATHER), 6), Cost.of(ModItems.INERCITA_PLATE.get(), 2))
                    : List.of(Cost.of(ModItems.BALLISTIC_FABRIC.get(), 4), Cost.of(ModItems.SLAG_ALLOY.get(), 2));
        }
        if (button >= ACTIVE_BUTTON) {
            if (active(frame) != Active.NONE) {                                      // cambiar de habilidad: barato
                return List.of(Cost.of(ModItems.KINETIC_SERVO.get(), 2), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            }
            Item part = switch (activeOf(frame, button)) {
                case FURY, BARRAGE, TUNNEL -> ModItems.PIROXITE_INGOT.get();
                case MARK -> ModItems.NULLITE_INGOT.get();
                case UNSTOPPABLE, SALVO -> ModItems.SLAG_ALLOY.get();
                case SCANNER -> ModItems.TERRAIN_SCANNER.get();
                case STEALTH -> ModItems.STEALTH_FIELD.get();
                default -> ModItems.CHARGE_RAM.get();                                // el Meteoro se construye con la Embestida
            };
            return List.of(Cost.of(ModItems.CORE_PROCESSOR.get(), 1), Cost.of(part, part instanceof ExoModuleItem ? 1 : 4));
        }
        return switch (node(frame, button)) {
            case STRENGTH, CALIBER -> List.of(Cost.of(Items.IRON_INGOT, 8), Cost.of(Items.COPPER_INGOT, 8));
            case ARMOR -> List.of(Cost.of(Items.IRON_INGOT, 16));
            case LEGS -> List.of(Cost.of(Items.IRON_INGOT, 6), Cost.of(Items.PISTON, 2));
            case FISTS -> List.of(Cost.of(ModItems.HYDRAULIC_FISTS.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case PLATES -> List.of(Cost.of(ModItems.ARMOR_PLATES.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case PISTONS -> List.of(Cost.of(ModItems.KINETIC_SERVO.get(), 2), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case STREAK -> List.of(Cost.of(ModItems.PIROXITE_INGOT.get(), 4), Cost.of(ModItems.KINETIC_SERVO.get(), 2));
            case VITALITY -> List.of(Cost.of(ModItems.SLAG_ALLOY.get(), 3), Cost.of(ModItems.BALLISTIC_FABRIC.get(), 2));
            case FOOTING -> List.of(Cost.of(ModItems.SLAG_ALLOY.get(), 3), Cost.of(ModItems.INERCITA_PLATE.get(), 4));
            case PIERCE -> List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 4), Cost.of(ModItems.PIROXITE_INGOT.get(), 2));
            case LEECH -> List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 4), Cost.of(Items.GLISTERING_MELON_SLICE, 4));
            case ADRENALINE -> List.of(Cost.of(ModItems.ADRENALINE.get(), 1), Cost.of(ModItems.NULLITE_INGOT.get(), 3));
            case QUICK_HANDS -> List.of(Cost.of(Items.IRON_INGOT, 8), Cost.of(Items.REDSTONE, 8));
            case STABILITY -> List.of(Cost.of(Items.IRON_INGOT, 12), Cost.of(Items.COPPER_INGOT, 4));
            case FIRE_COMPUTER -> List.of(Cost.of(ModItems.FIRE_COMPUTER.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case SPRINT_RELOAD -> List.of(Cost.of(ModItems.SPRINT_RELOAD.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case STABILIZERS -> List.of(Cost.of(ModItems.STABILIZER_ARMS.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case HEADSHOT -> List.of(Cost.of(ModItems.PIROXITE_INGOT.get(), 4), Cost.of(ModItems.PRECISION_MECHANISM.get(), 2));
            case AUTO_LOADER -> List.of(Cost.of(ModItems.AUTO_LOADER.get(), 1), Cost.of(ModItems.SLAG_ALLOY.get(), 3));
            case HARNESS -> List.of(Cost.of(ModItems.SLAG_ALLOY.get(), 3), Cost.of(ModItems.BALLISTIC_FABRIC.get(), 2));
            case ARMOR_PIERCING -> List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 4), Cost.of(ModItems.PIROXITE_INGOT.get(), 2));
            case SAVER -> List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 4), Cost.of(ModItems.FIRING_MECHANISM.get(), 2));
            case DRILLING -> List.of(Cost.of(Items.IRON_INGOT, 8), Cost.of(Items.FLINT, 4));
            case STRIDE -> List.of(Cost.of(Items.IRON_INGOT, 6), Cost.of(Items.PISTON, 2));
            case ARCHERY -> List.of(Cost.of(Items.IRON_INGOT, 6), Cost.of(Items.STRING, 8));
            case SERVOS -> List.of(Cost.of(ModItems.POWER_SERVOS.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case CLAWS -> List.of(Cost.of(ModItems.CLIMBING_CLAWS.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case WELDER -> List.of(Cost.of(ModItems.FIELD_WELDER.get(), 1), Cost.of(ModItems.INERCITA_PLATE.get(), 2));
            case MAGNET -> List.of(Cost.of(ModItems.MAGNETIC_ARM.get(), 1), Cost.of(ModItems.SLAG_ALLOY.get(), 3));
            case INSULATION -> List.of(Cost.of(ModItems.SLAG_ALLOY.get(), 3), Cost.of(ModItems.BALLISTIC_FABRIC.get(), 2));
            case DYNAMO -> List.of(Cost.of(ModItems.KINETIC_DYNAMO.get(), 1), Cost.of(ModItems.PIROXITE_INGOT.get(), 3));
            case PROSPECTING -> List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 4), Cost.of(ModItems.PRECISION_MECHANISM.get(), 2));
            case ABSORBERS -> List.of(Cost.of(ModItems.SHOCK_ABSORBERS.get(), 1), Cost.of(ModItems.NULLITE_INGOT.get(), 3));
            case EFFICIENCY -> List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 4), Cost.of(Items.REDSTONE_BLOCK, 4));
            case TRIGGER -> List.of(Cost.of(ModItems.NULLITE_INGOT.get(), 3), Cost.of(ModItems.FIRING_MECHANISM.get(), 2));
        };
    }

    public static boolean canPay(Player p, List<Cost> costs) {
        return p.getAbilities().instabuild || costs.stream().allMatch(c -> c.held(p) >= c.count());
    }

    /** Compra en el servidor: comprueba que toca y que hay materiales, los gasta y mejora el marco. */
    public static boolean buy(Player p, ItemStack frame, int button) {
        if (p.level().isClientSide || button < 0 || button >= BUTTONS || !usesTree(frame) || state(frame, button) != State.AVAILABLE) {
            return false;
        }
        List<Cost> costs = cost(frame, button);
        if (!canPay(p, costs)) {
            return false;
        }
        if (!p.getAbilities().instabuild) {
            for (Cost c : costs) {
                int left = c.count();
                for (ItemStack s : p.getInventory().items) {
                    if (left > 0 && c.what().test(s)) {
                        int n = Math.min(left, s.getCount());
                        s.shrink(n);
                        left -= n;
                    }
                }
            }
            p.getInventory().setChanged();
        }
        CompoundTag t = frame.getOrCreateTag();
        if (button < BATTERY_BUTTON) {
            grant(frame, node(frame, button));
        } else if (button == BATTERY_BUTTON) {
            t.putInt(BATTERY, batteryLevel(frame) + 1);
        } else if (button == POCKETS_BUTTON) {
            t.putInt(POCKETS, pocketLevel(frame) + 1);
        } else {
            t.putInt(ACTIVE, button - ACTIVE_BUTTON + 1);
        }
        return true;
    }

    /** Abre una pasiva sin pagar (conversión de módulos y marcos antiguos). */
    public static void grant(ItemStack frame, Node n) {
        frame.getOrCreateTag().putInt(NODES, read(frame, NODES) | 1 << n.index());
    }

    // ------------------------------------------------------------------ marcos y módulos de antes

    /** Pasiva que da un módulo (null los de las habilidades activas: Embestida, Escáner de Terreno y Campo de Sigilo). */
    @Nullable
    public static Node nodeOf(Item module) {
        return module == ModItems.HYDRAULIC_FISTS.get() ? Node.FISTS : module == ModItems.ARMOR_PLATES.get() ? Node.PLATES
                : module == ModItems.ADRENALINE.get() ? Node.ADRENALINE
                : module == ModItems.FIRE_COMPUTER.get() ? Node.FIRE_COMPUTER : module == ModItems.SPRINT_RELOAD.get() ? Node.SPRINT_RELOAD
                : module == ModItems.AUTO_LOADER.get() ? Node.AUTO_LOADER : module == ModItems.STABILIZER_ARMS.get() ? Node.STABILIZERS
                : module == ModItems.POWER_SERVOS.get() ? Node.SERVOS : module == ModItems.MAGNETIC_ARM.get() ? Node.MAGNET
                : module == ModItems.CLIMBING_CLAWS.get() ? Node.CLAWS : module == ModItems.SHOCK_ABSORBERS.get() ? Node.ABSORBERS
                : module == ModItems.FIELD_WELDER.get() ? Node.WELDER : module == ModItems.KINETIC_DYNAMO.get() ? Node.DYNAMO : null;
    }

    /** Instala en un marco de Pionero un módulo antiguo de habilidad como su activa, si aún no tiene. */
    static boolean grantActive(ItemStack frame, Item module) {
        Active a = module == ModItems.TERRAIN_SCANNER.get() ? Active.SCANNER : module == ModItems.STEALTH_FIELD.get() ? Active.STEALTH : Active.NONE;
        if (a == Active.NONE || ExoFrameItem.classOf(frame) != a.exoClass() || active(frame) != Active.NONE) {
            return false;
        }
        frame.getOrCreateTag().putInt(ACTIVE, (a.ordinal() - 1) % ACTIVES_PER_CLASS + 1);
        return true;
    }

    /** Marcos de antes del árbol: los Mk II y III, y el Mk I de Ingeniero (ahora Pionero). */
    public static boolean isOld(ItemStack frame) {
        return frame.getItem() instanceof ExoFrameItem f && (f.tier() > 1 || f == ModItems.EXO_FRAME_MK1.get());
    }

    /**
     * Marco antiguo -> marco único con lo equivalente: el Mk II, la primera columna; el Mk III, las tres
     * primeras; y la misma batería y bolsillos. Conserva la carga y el nombre.
     */
    public static ItemStack convert(ItemStack old) {
        if (!isOld(old)) {
            return old;
        }
        int tier = ((ExoFrameItem) old.getItem()).tier(), columns = tier == 1 ? 0 : tier == 2 ? 1 : 3;
        ItemStack out = new ItemStack(switch (((ExoFrameItem) old.getItem()).exoClass()) {
            case SHOOTER -> ModItems.EXO_FRAME_SHOOTER_MK1.get();
            case MELEE -> ModItems.EXO_FRAME_MELEE_MK1.get();
            case PIONEER -> ModItems.EXO_FRAME_EXPLORER_MK1.get();
        });
        if (old.getTag() != null) {
            out.setTag(old.getTag().copy());
        }
        out.getOrCreateTag().putInt(BATTERY, tier - 1);
        out.getOrCreateTag().putInt(POCKETS, tier - 1);
        for (int i = 0; i < NODES_PER_CLASS; i++) {
            if (i % COLUMNS < columns) {
                grant(out, node(out, i));
            }
        }
        if (old.is(ModItems.EXO_FRAME_ENGINEER_MK3.get())) {                             // lo que su Mk III ya daba y aquí es de la última columna
            grant(out, Node.EFFICIENCY);
        } else if (old.is(ModItems.EXO_FRAME_EXPLORER_MK3.get())) {
            grant(out, Node.ABSORBERS);
        }
        return out;
    }

    // ------------------------------------------------------------------ textos

    public static String id(ItemStack frame, int button) {
        return button < BATTERY_BUTTON ? node(frame, button).id() : button == BATTERY_BUTTON ? "battery" : button == POCKETS_BUTTON ? "pockets"
                : activeOf(frame, button).id();
    }

    public static Component name(ItemStack frame, int button) {
        return Component.translatable("exo_tree.tecnocinetico." + id(frame, button));
    }

    public static Component effect(ItemStack frame, int button) {
        return Component.translatable("exo_tree.tecnocinetico." + id(frame, button) + ".effect");
    }
}
