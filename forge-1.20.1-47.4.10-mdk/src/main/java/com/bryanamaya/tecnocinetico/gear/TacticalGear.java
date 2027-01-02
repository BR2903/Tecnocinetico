package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.MagazineItem;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.HoneyBottleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SuspiciousStewItem;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Exoesqueleto del jugador (antes "Equipo Táctico"; pestaña extra del inventario, tecla J): bolsillos de munición y
 * comida, el MARCO ({@link ExoFrameItem}) y los puertos de gadgets y módulos.
 * <p>
 * Sin marco solo hay un cinturón básico ({@link #ammoPockets}/{@link #foodPockets} del tier 0) y ningún puerto. Cada
 * marco abre más bolsillos; los puertos se abren con el Mk I. Lo que haya en un hueco cerrado no funciona ni se puede
 * meter, pero se puede sacar (ver {@link #unlocked}). La batería del marco es común para los módulos ({@link #drain}).
 * Se guarda como capacidad de Forge en el jugador y se sincroniza al cliente con {@code SyncGearPacket}.
 *
 * Ranuras: 0-15 suministros (munición, cargadores, granadas, cohetes, células, combustible y baterías: {@link #isSupply}),
 * 16-24 comida (se come sola), 25 cara, 26 espalda, 27 pies, 28 cinturón, 29 muñeca izquierda, 30 muñeca derecha,
 * 31 marco, 32 brazos. (Hasta el exoesqueleto eran 31 ranuras y todo estaba abierto; {@link #load} regala un marco Mk I
 * a quien ya tenía algo fuera del cinturón básico.)
 * (Hasta la v1 había 6 de munición: 0-5, 6-14, 15-19; {@link #load} recoloca los equipos guardados.)
 * (Hasta el 2026-11-07 eran 10 ranuras: 0-3, 4-6, 7, 8, 9; {@link #load} migra los equipos guardados.)
 */
public class TacticalGear {

    public static final int AMMO_START = 0, AMMO_COUNT = 16;
    public static final int FOOD_START = 16, FOOD_COUNT = 9;
    public static final int FACE = 25, BACK = 26, FEET = 27, BELT = 28, WRIST = 29, WRIST_RIGHT = 30, FRAME = 31, ARMS = 32;
    /**
     * Puertos de clase: ARMS (el antiguo puerto de brazos) abre con el Mk I, CLASS_2 con el Mk II y CLASS_3 con el Mk III.
     * Solo admiten módulos de la clase del marco puesto ({@link ExoModuleItem#exoClass()}), sin repetir.
     */
    public static final int CLASS_2 = 33, CLASS_3 = 34;
    public static final int[] CLASS_PORTS = {ARMS, CLASS_2, CLASS_3};
    /** Ranuras de munición del formato anterior (v1): 6. */
    private static final int OLD_AMMO = 6;
    /** Última ranura de gadget (los gadgets van de FACE a LAST_GADGET). */
    public static final int LAST_GADGET = ARMS;
    public static final int SIZE = 35;
    /** Tamaño con el exoesqueleto antes de los puertos de clase (33): quien venía de ahí ya tuvo su marco de regalo. */
    private static final int PRE_CLASS_SIZE = 33;
    /** Tamaño antes del exoesqueleto. */
    private static final int PRE_EXO_SIZE = 31;
    /** Bolsillos abiertos por tier del marco (0 = sin marco). */
    private static final int[] AMMO_BY_TIER = {4, 8, 12, 16}, FOOD_BY_TIER = {3, 5, 7, 9};
    /** Suministros extra que caben en las ranuras de munición (los mods o packs pueden añadir más). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SUPPLIES = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.bryanamaya.tecnocinetico.Tecnocinetico.MOD_ID, "tactical_supplies"));
    /** Nombre de cada ranura de gadget (textos "tooltip.tecnocinetico.gadget_slot.<nombre>"). */
    public static String slotName(int slot) {
        return slot == FACE ? "face" : slot == BACK ? "back" : slot == FEET ? "feet" : slot == BELT ? "belt"
                : slot == WRIST ? "wrist" : slot == WRIST_RIGHT ? "wrist_right" : slot == FRAME ? "frame" : "class";
    }

    public static boolean isClassPort(int slot) {
        return slot == ARMS || slot == CLASS_2 || slot == CLASS_3;
    }

    public static final Capability<TacticalGear> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(slot, stack) && unlocked(this, slot) && fits(this, slot, stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };
    /** Encendido de cada puerto (de FACE a ARMS; el del marco no se usa). Apagado no funciona ni gasta. */
    private final boolean[] enabled = {true, true, true, true, true, true, true, true};
    private boolean dirty = true;
    /** Estado de las habilidades de los módulos de clase (no se guarda; cada jugador tiene el suyo). */
    public long scanCooldownUntil, adrenalineReadyAt;
    /** Habilidad activa ({@link ExoMeleeEvents}, {@link ExoShooterEvents}): hasta cuándo dura, cuándo se puede repetir, daño guardado y vuelo del Meteoro (-1 = no). */
    public long abilityUntil, abilityReadyAt;
    /** La habilidad que está en marcha (cambiar de marco o de habilidad a medias la corta). */
    public ExoTree.Active abilityKind = ExoTree.Active.NONE;
    /** Tirador ({@link ExoShooterEvents}): enemigos del Marcado y misiles de la Salva en el aire o por salir. */
    public final java.util.Set<java.util.UUID> marked = new java.util.HashSet<>();
    public final List<ExoShooterEvents.Missile> missiles = new ArrayList<>();
    public float absorbed;
    public int meteorTicks = -1;
    /** Racha: golpes seguidos, cuándo caduca y el tick del último. */
    public int streak;
    public long streakUntil, streakAt;
    public boolean stealth;
    /** Recargador Automático: ticks acumulados por hueco de la barra rápida. */
    public final int[] autoLoad = new int[9];
    /** Dinamo Cinética: distancia andada aún sin convertir en energía, y última posición. */
    public double dynamoDist, lastX, lastZ;
    /** Lo que otros ven puesto (gadget y nivel de cara, espalda y pies) la última vez que se envió; no se guarda. */
    private int wornSignature = Integer.MIN_VALUE;

    public ItemStackHandler items() {
        return items;
    }

    public ItemStack get(int slot) {
        return items.getStackInSlot(slot);
    }

    /** Encendido y con el puerto abierto (lo que no es puerto: siempre). */
    public boolean enabled(int slot) {
        if (slot > LAST_GADGET) {
            return slot < SIZE && (!isClassPort(slot) || unlocked(items, slot));
        }
        return slot < FACE || enabled[slot - FACE] && unlocked(items, slot);
    }

    /** Interruptor del puerto (aunque esté cerrado). */
    public boolean switchedOn(int slot) {
        return slot < FACE || slot > LAST_GADGET || enabled[slot - FACE];
    }

    // ------------------------------------------------------------------ marco, bolsillos y batería

    public static int ammoPockets(int tier) {
        return AMMO_BY_TIER[Math.max(0, Math.min(tier, 3))];
    }

    public static int foodPockets(int tier) {
        return FOOD_BY_TIER[Math.max(0, Math.min(tier, 3))];
    }

    /** Tier del marco puesto en este inventario (0 = ninguno). Sirve también para la copia del cliente del menú. */
    public static int tier(net.minecraftforge.items.IItemHandler h) {
        return h.getSlots() > FRAME && h.getStackInSlot(FRAME).getItem() instanceof ExoFrameItem f ? f.tier() : 0;
    }

    public int tier() {
        return tier(items);
    }

    /** Nivel de bolsillos (0 = sin marco). */
    private static int pockets(net.minecraftforge.items.IItemHandler h) {
        return h.getSlots() > FRAME ? ExoFrameItem.pockets(h.getStackInSlot(FRAME)) : 0;
    }

    /** ¿Está abierto este hueco con el marco que hay en {@code h}? */
    public static boolean unlocked(net.minecraftforge.items.IItemHandler h, int slot) {
        if (slot == FRAME) {
            return true;
        }
        int tier = tier(h);
        if (slot < FOOD_START) {
            return slot - AMMO_START < ammoPockets(pockets(h));
        }
        if (slot < FACE) {
            return slot - FOOD_START < foodPockets(pockets(h));
        }
        ExoClass cls = ExoFrameItem.classOf(h.getStackInSlot(FRAME));
        if (isClassPort(slot) && cls != null && cls.tree()) {
            return false;                                                            // Combatiente y Tirador no usan módulos: tienen su árbol
        }
        if (slot == CLASS_2) {
            return tier >= 2;
        }
        if (slot == CLASS_3) {
            return tier >= 3;
        }
        return tier >= 1;                                                            // puertos: desde el Mk I
    }

    public boolean unlocked(int slot) {
        return unlocked(items, slot);
    }

    /** Energía (FE) de la batería del marco. */
    public int energy() {
        return ExoFrameItem.energy(get(FRAME));
    }

    /** Gasta batería del marco; false si no había bastante (entonces no gasta). */
    public boolean drain(int fe) {
        ItemStack frame = get(FRAME);
        int e = ExoFrameItem.energy(frame);
        if (frame.getItem() instanceof ExoFrameItem f && f.exoClass() == ExoClass.ENGINEER && fe > 1) {
            fe = Math.max(1, Math.round(fe * (1 - ExoClass.SAVING[f.tier()])));          // Ingeniero: gasta menos
        }
        if (frame.isEmpty() || e < fe) {
            return false;
        }
        ExoFrameItem.setEnergy(frame, e - fe);
        dirty = true;
        return true;
    }

    /** Carga la batería del marco (Dinamo Cinética); devuelve lo que entró. */
    public int charge(int fe) {
        ItemStack frame = get(FRAME);
        if (!(frame.getItem() instanceof ExoFrameItem) || fe <= 0) {
            return 0;
        }
        int e = ExoFrameItem.energy(frame), in = Math.min(fe, ExoFrameItem.capacity(frame) - e);
        if (in > 0) {
            ExoFrameItem.setEnergy(frame, e + in);
            dirty = true;
        }
        return in;
    }

    public void setEnabled(int slot, boolean on) {
        if (slot >= FACE && slot <= LAST_GADGET) {
            enabled[slot - FACE] = on;
            dirty = true;
        }
    }

    /** El gadget de la ranura si está encendido; si está apagado, vacío (para aplicar efectos). */
    public ItemStack active(int slot) {
        return enabled(slot) ? get(slot) : ItemStack.EMPTY;
    }

    /**
     * Como {@link #active(int)} pero con el Pulso EMP: si el jugador lo sufre, los gadgets no funcionan salvo los
     * Mk III (apantallados). Úsalo siempre que haya jugador.
     */
    public ItemStack active(net.minecraft.world.entity.player.Player p, int slot) {
        ItemStack s = active(slot);
        return jammed(p, s) ? ItemStack.EMPTY : s;
    }

    /** ¿El EMP apaga este gadget? */
    public static boolean jammed(net.minecraft.world.entity.player.Player p, ItemStack gadget) {
        return !gadget.isEmpty() && p.hasEffect(com.bryanamaya.tecnocinetico.effect.ModEffects.EMP.get())
                && !(gadget.getItem() instanceof NetherGadgetItem && NetherGadgetItem.level(gadget) >= 3);
    }

    /** Bioescáner: ¿mostrar también el estado de los otros jugadores? (tecla K). */
    private boolean scanPartners = true;

    public boolean scanPartners() {
        return scanPartners;
    }

    public void setScanPartners(boolean on) {
        scanPartners = on;
        dirty = true;
    }

    /** El visor se enciende/apaga como su ranura (tecla N o el botón del Equipo Táctico). */
    public boolean visorOn() {
        return enabled(FACE);
    }

    public void setVisorOn(boolean on) {
        setEnabled(FACE, on);
    }

    /**
     * ¿Cambió lo que los demás ven puesto (no la batería)? Así el paquete de gadgets visibles no se manda a todos los que
     * te ven cada vez que se gasta batería (el jetpack la gasta cada 2 ticks).
     */
    public boolean takeWornChanged() {
        int sig = 1;
        for (int slot : new int[]{FACE, BACK, FEET, WRIST, WRIST_RIGHT}) {
            ItemStack s = get(slot);
            sig = sig * 31 + (s.isEmpty() ? 0 : net.minecraft.world.item.Item.getId(s.getItem()));
            sig = sig * 31 + (s.getTag() == null ? 0 : s.getTag().getInt("Level"));
        }
        ItemStack frame = get(FRAME);                                                    // marco: cuál es y si tiene luz
        sig = sig * 31 + (frame.isEmpty() ? 0 : net.minecraft.world.item.Item.getId(frame.getItem()));
        sig = sig * 31 + (ExoFrameItem.energy(frame) > 0 ? 1 : 0);
        sig = sig * 31 + ExoFrameItem.lookTier(frame);
        boolean changed = sig != wornSignature;
        wornSignature = sig;
        return changed;
    }

    /** Hay que reenviar el equipo al cliente (lo consume el tick del servidor). */
    public boolean takeDirty() {
        boolean d = dirty;
        dirty = false;
        return d;
    }

    public void setChanged() {
        dirty = true;
    }

    // ------------------------------------------------------------------ qué cabe en cada ranura

    public static boolean isAmmo(ItemStack s) {
        return s.getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem || s.getItem() instanceof MagazineItem;
    }

    /** ¿Cabe en una ranura de munición? Munición y cargadores, recargas de gadgets (baterías, combustible) y la etiqueta {@link #SUPPLIES}. */
    public static boolean isSupply(ItemStack s) {
        return isAmmo(s) || s.getItem() instanceof RechargeItem || s.is(SUPPLIES);
    }

    public static boolean isAutoFood(ItemStack s) {
        return s.isEdible() && !(s.getItem() instanceof BowlFoodItem) && !(s.getItem() instanceof SuspiciousStewItem)
                && !(s.getItem() instanceof HoneyBottleItem);
    }

    public static boolean accepts(int slot, ItemStack s) {
        if (slot < FOOD_START) {
            return isSupply(s);
        }
        if (slot < FACE) {
            return isAutoFood(s);
        }
        if (slot == FRAME) {
            return s.getItem() instanceof ExoFrameItem;
        }
        if (s.getItem() instanceof ExoModuleItem) {
            return isClassPort(slot);
        }
        // los gadgets de muñeca van en cualquiera de las dos
        return s.getItem() instanceof GadgetItem g && (g.slot() == slot || g.slot() == WRIST && slot == WRIST_RIGHT);
    }

    /**
     * Además de {@link #accepts}: un módulo de clase solo entra si es de la clase del marco puesto en {@code h} y no está
     * ya en otro puerto de clase.
     */
    public static boolean fits(net.minecraftforge.items.IItemHandler h, int slot, ItemStack s) {
        if (!(s.getItem() instanceof ExoModuleItem m)) {
            return true;
        }
        if (h.getSlots() <= CLASS_3 || ExoFrameItem.classOf(h.getStackInSlot(FRAME)) != m.exoClass()) {
            return false;
        }
        for (int port : CLASS_PORTS) {
            if (port != slot && h.getStackInSlot(port).is(s.getItem())) {
                return false;
            }
        }
        return true;
    }

    /** ¿Lleva este módulo de clase funcionando? (puerto abierto, marco de su clase con batería y sin EMP). */
    public boolean hasModule(Player p, net.minecraft.world.item.Item module) {
        if (!(module instanceof ExoModuleItem m) || m.exoClass().tier(p) <= 0) {
            return false;
        }
        if (m.exoClass().tree()) {                                        // sus módulos ahora son mejoras del árbol
            ExoTree.Node n = ExoTree.nodeOf(module);
            return n != null && ExoTree.owns(get(FRAME), n);
        }
        for (int port : CLASS_PORTS) {
            if (unlocked(port) && get(port).is(module)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasModule(Player p, java.util.function.Supplier<? extends net.minecraft.world.item.Item> module) {
        return of(p).map(g -> g.hasModule(p, module.get())).orElse(false);
    }

    // ------------------------------------------------------------------ acceso

    public static Optional<TacticalGear> of(Player player) {
        return player.getCapability(CAPABILITY).resolve();
    }

    /**
     * Pilas donde buscar munición: primero las ranuras de munición del equipo y luego el inventario.
     * Son las pilas reales (se pueden encoger); tras usarlas, llama a {@link #setChanged()}.
     */
    public static List<ItemStack> ammoSources(Player player) {
        List<ItemStack> out = new ArrayList<>();
        of(player).ifPresent(g -> {
            for (int i = AMMO_START; i < AMMO_START + AMMO_COUNT; i++) {
                if (g.unlocked(i)) {
                    out.add(g.items.getStackInSlot(i));
                }
            }
        });
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            out.add(player.getInventory().getItem(i));
        }
        return out;
    }

    /** Devuelve un cargador (u otra munición) al jugador: primero a una ranura de munición libre, si no al inventario. */
    public static void giveBackAmmo(Player player, ItemStack stack) {
        Optional<TacticalGear> gear = of(player);
        if (gear.isPresent()) {
            ItemStackHandler h = gear.get().items;
            for (int i = AMMO_START; i < AMMO_START + AMMO_COUNT && !stack.isEmpty(); i++) {
                stack = h.insertItem(i, stack, false);                               // insertItem respeta los bolsillos cerrados
            }
        }
        if (!stack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(stack);
        }
    }

    // ------------------------------------------------------------------ guardado

    public CompoundTag save() {
        CompoundTag tag = items.serializeNBT();
        byte bits = 0;
        for (int i = 0; i < enabled.length; i++) {
            if (enabled[i]) {
                bits |= (byte) (1 << i);
            }
        }
        tag.putByte("Enabled", bits);
        tag.putBoolean("ScanPartners", scanPartners);
        return tag;
    }

    public void load(CompoundTag tag) {
        scanPartners = !tag.contains("ScanPartners") || tag.getBoolean("ScanPartners");
        int savedSize = tag.contains("Size") ? tag.getInt("Size") : SIZE;
        if (savedSize == 10) {
            // formato antiguo (4 munición, 3 comida, cara, espalda, pies): se recolocan en las ranuras nuevas
            ItemStackHandler old = new ItemStackHandler(10);
            old.deserializeNBT(tag);
            int[] map = {0, 1, 2, 3, FOOD_START, FOOD_START + 1, FOOD_START + 2, FACE, BACK, FEET};
            items.setSize(SIZE);
            for (int i = 0; i < 10; i++) {
                items.setStackInSlot(map[i], old.getStackInSlot(i));
            }
        } else if (savedSize != SIZE) {
            // formatos anteriores (18-20 ranuras, con 6 de munición): la munición se queda y lo demás baja 10 huecos
            ItemStackHandler old = new ItemStackHandler(savedSize);
            old.deserializeNBT(tag);
            items.setSize(SIZE);
            boolean oldAmmo = savedSize <= 20;                                       // v1: 6 de munición
            for (int i = 0; i < savedSize; i++) {
                int to = !oldAmmo || i < OLD_AMMO ? i : i + (AMMO_COUNT - OLD_AMMO);
                if (to < SIZE) {
                    items.setStackInSlot(to, old.getStackInSlot(i));
                }
            }
        } else {
            items.deserializeNBT(tag);
        }
        if (tag.contains("Enabled")) {
            byte bits = tag.getByte("Enabled");
            int known = savedSize >= PRE_EXO_SIZE ? savedSize - FACE : savedSize <= 20 ? 4 : 5;   // puertos que ya existían
            for (int i = 0; i < enabled.length; i++) {
                enabled[i] = (bits & (1 << i)) != 0 || i >= known;                     // puertos nuevos: encendidos
            }
        } else {                                                                     // formato antiguo: solo el visor
            java.util.Arrays.fill(enabled, true);
            enabled[0] = !tag.contains("VisorOn") || tag.getBoolean("VisorOn");
        }
        if (ExoTree.isOld(items.getStackInSlot(FRAME))) {
            items.setStackInSlot(FRAME, ExoTree.convert(items.getStackInSlot(FRAME)));
        }
        if (savedSize < PRE_CLASS_SIZE && items.getStackInSlot(FRAME).isEmpty() && usedBeyondBelt()) {
            // llegó el exoesqueleto: quien ya usaba gadgets o más bolsillos recibe un marco Mk I cargado
            items.setStackInSlot(FRAME, ((ExoFrameItem) com.bryanamaya.tecnocinetico.item.ModItems.EXO_FRAME_MK1.get()).full());
        }
        dirty = true;
    }

    /** ¿Hay algo en un hueco que el cinturón básico (sin marco) no tiene? */
    private boolean usedBeyondBelt() {
        for (int i = 0; i < SIZE; i++) {
            if (i != FRAME && !items.getStackInSlot(i).isEmpty() && !unlocked(items, i)) {
                return true;
            }
        }
        return false;
    }

    /** Proveedor que se engancha a cada jugador (ver GearEvents). */
    public static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final TacticalGear gear = new TacticalGear();
        private final LazyOptional<TacticalGear> opt = LazyOptional.of(() -> gear);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return cap == CAPABILITY ? opt.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return gear.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            gear.load(tag);
        }
    }
}
