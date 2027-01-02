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
 * Árbol de mejoras del exoesqueleto (de momento, el del Combatiente): sustituye a los tiers. Un solo marco, tres filas
 * de pasivas (daño, resistencia, velocidad), dos ampliaciones (batería y bolsillos) y, al completar una fila, UNA
 * habilidad activa (tecla V). Se compra con materiales en el Taller de Exoesqueletos y se guarda en el NBT del marco,
 * así que viaja con él (se puede prestar, guardar en un cofre o soltar al morir).
 * <p>Los botones del Taller usan un número: 0-11 pasivas, {@link #BATTERY_BUTTON}, {@link #POCKETS_BUTTON} y desde
 * {@link #ACTIVE_BUTTON} las activas. {@link #buy} lo comprueba todo en el servidor.
 */
public final class ExoTree {

    private static final String NODES = "TreeNodes", ACTIVE = "TreeActive", BATTERY = "TreeBattery", POCKETS = "TreePockets";
    public static final int COLUMNS = 4, ROWS = 3, MAX_LEVEL = 2;
    public static final int BATTERY_BUTTON = 12, POCKETS_BUTTON = 13, ACTIVE_BUTTON = 14, BUTTONS = 17;
    private static final int[] CAPACITY = {20_000, 40_000, 80_000};

    /** Pasivas, por filas: cada una pide la anterior de su fila. */
    public enum Node {
        STRENGTH, FISTS, STREAK, PIERCE,
        ARMOR, PLATES, VITALITY, LEECH,
        LEGS, PISTONS, FOOTING, ADRENALINE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public int row() {
            return ordinal() / COLUMNS;
        }

        public int column() {
            return ordinal() % COLUMNS;
        }

        /** La protección del metal no necesita batería; lo demás sí. */
        public boolean needsPower() {
            return this != ARMOR && this != VITALITY;
        }
    }

    public enum Active {
        NONE, FURY, UNSTOPPABLE, METEOR;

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

    /** ¿Este marco usa el árbol? (los Mk II y Mk III antiguos no: se convierten con {@link #convert}). */
    public static boolean usesTree(ItemStack frame) {
        return frame.getItem() instanceof ExoFrameItem f && f.exoClass() == ExoClass.MELEE && f.tier() == 1;
    }

    private static int read(ItemStack frame, String key) {
        CompoundTag t = frame.getTag();
        return t == null || !usesTree(frame) ? 0 : t.getInt(key);
    }

    public static boolean owns(ItemStack frame, Node n) {
        return (read(frame, NODES) >> n.ordinal() & 1) != 0;
    }

    public static int count(ItemStack frame) {
        return Integer.bitCount(read(frame, NODES));
    }

    public static Active active(ItemStack frame) {
        int a = read(frame, ACTIVE);
        return a > 0 && a < Active.values().length ? Active.values()[a] : Active.NONE;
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
        return owns(ExoClass.frame(p), n) && (n.needsPower() ? ExoClass.MELEE.tier(p) : ExoClass.MELEE.wornTier(p)) > 0;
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
            Node n = Node.values()[button];
            return owns(frame, n) ? State.OWNED
                    : n.column() == 0 || owns(frame, Node.values()[button - 1]) ? State.AVAILABLE : State.LOCKED;
        }
        if (button == BATTERY_BUTTON || button == POCKETS_BUTTON) {
            return (button == BATTERY_BUTTON ? batteryLevel(frame) : pocketLevel(frame)) >= MAX_LEVEL ? State.OWNED : State.AVAILABLE;
        }
        return active(frame).ordinal() == button - ACTIVE_BUTTON + 1 ? State.OWNED : fullRow(frame) ? State.AVAILABLE : State.LOCKED;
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
            Item part = switch (Active.values()[button - ACTIVE_BUTTON + 1]) {
                case FURY -> ModItems.PIROXITE_INGOT.get();
                case UNSTOPPABLE -> ModItems.SLAG_ALLOY.get();
                default -> ModItems.CHARGE_RAM.get();                                // el Meteoro se construye con la Embestida
            };
            return List.of(Cost.of(ModItems.CORE_PROCESSOR.get(), 1), Cost.of(part, part == ModItems.CHARGE_RAM.get() ? 1 : 4));
        }
        return switch (Node.values()[button]) {
            case STRENGTH -> List.of(Cost.of(Items.IRON_INGOT, 8), Cost.of(Items.COPPER_INGOT, 8));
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
            grant(frame, Node.values()[button]);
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
        frame.getOrCreateTag().putInt(NODES, read(frame, NODES) | 1 << n.ordinal());
    }

    // ------------------------------------------------------------------ marcos y módulos de antes

    /** Pasiva que da un módulo antiguo del Combatiente (la Embestida no: es un material del Meteoro). */
    @Nullable
    public static Node nodeOf(Item module) {
        return module == ModItems.HYDRAULIC_FISTS.get() ? Node.FISTS : module == ModItems.ARMOR_PLATES.get() ? Node.PLATES
                : module == ModItems.ADRENALINE.get() ? Node.ADRENALINE : null;
    }

    public static boolean isOld(ItemStack frame) {
        return frame.getItem() instanceof ExoFrameItem f && f.exoClass() == ExoClass.MELEE && f.tier() > 1;
    }

    /**
     * Marco Mk II / Mk III antiguo -> marco único con lo equivalente: el Mk II, la primera columna; el Mk III, las tres
     * primeras; y la misma batería y bolsillos. Conserva la carga y el nombre.
     */
    public static ItemStack convert(ItemStack old) {
        if (!isOld(old)) {
            return old;
        }
        int tier = ((ExoFrameItem) old.getItem()).tier(), columns = tier == 2 ? 1 : 3;
        ItemStack out = new ItemStack(ModItems.EXO_FRAME_MELEE_MK1.get());
        if (old.getTag() != null) {
            out.setTag(old.getTag().copy());
        }
        out.getOrCreateTag().putInt(BATTERY, tier - 1);
        out.getOrCreateTag().putInt(POCKETS, tier - 1);
        for (Node n : Node.values()) {
            if (n.column() < columns) {
                grant(out, n);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ textos

    public static String id(int button) {
        return button < BATTERY_BUTTON ? Node.values()[button].id() : button == BATTERY_BUTTON ? "battery" : button == POCKETS_BUTTON ? "pockets"
                : Active.values()[button - ACTIVE_BUTTON + 1].id();
    }

    public static Component name(int button) {
        return Component.translatable("exo_tree.tecnocinetico." + id(button));
    }

    public static Component effect(int button) {
        return Component.translatable("exo_tree.tecnocinetico." + id(button) + ".effect");
    }
}
