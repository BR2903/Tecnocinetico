package com.bryanamaya.tecnocinetico.gear;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Marco del Exoesqueleto (Mk I / II / III). Va en la ranura {@link TacticalGear#FRAME} del exoesqueleto (tecla J) y se
 * lleva debajo de la armadura. Su tier abre bolsillos y puertos ({@link TacticalGear#unlocked}) y tiene la BATERÍA
 * común (FE, NBT "Energy") de la que tiran los módulos. Se carga en el Cargador (o en cualquier cargador de FE).
 */
public class ExoFrameItem extends Item {

    private static final String TAG = "Energy";
    private final int tier;
    private final int capacity;
    private final ExoClass exoClass;

    public ExoFrameItem(int tier, int capacity, ExoClass exoClass, Properties properties) {
        super(properties.stacksTo(1));
        this.tier = tier;
        this.capacity = capacity;
        this.exoClass = exoClass;
    }

    /** Clase del marco: decide los bonos ({@link ExoClass}). */
    public ExoClass exoClass() {
        return exoClass;
    }

    /** Clase del marco de esta pila, o null si no es un marco. */
    @Nullable
    public static ExoClass classOf(ItemStack s) {
        return s.getItem() instanceof ExoFrameItem f ? f.exoClass : null;
    }

    public int tier() {
        return tier;
    }

    public int capacity() {
        return capacity;
    }

    public static int energy(ItemStack s) {
        return s.getItem() instanceof ExoFrameItem f ? Mth.clamp(s.getTag() == null ? 0 : s.getTag().getInt(TAG), 0, f.capacity) : 0;
    }

    public static void setEnergy(ItemStack s, int fe) {
        if (s.getItem() instanceof ExoFrameItem f) {
            s.getOrCreateTag().putInt(TAG, Mth.clamp(fe, 0, f.capacity));
        }
    }

    /** Lo que los demás jugadores ven del marco: cuál es y si tiene batería (1 FE o 0), sin la carga exacta. */
    public static ItemStack look(ItemStack s) {
        if (!(s.getItem() instanceof ExoFrameItem)) {
            return ItemStack.EMPTY;
        }
        ItemStack out = new ItemStack(s.getItem());
        setEnergy(out, energy(s) > 0 ? 1 : 0);
        return out;
    }

    /** Marco lleno (creativo, receta y regalo a quien ya tenía gadgets). */
    public ItemStack full() {
        ItemStack s = new ItemStack(this);
        setEnergy(s, capacity);
        return s;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, net.minecraft.world.entity.player.Player player) {
        if (stack.getTag() == null || !stack.getTag().contains(TAG)) {
            setEnergy(stack, capacity / 4);                                         // sale con algo de carga
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * energy(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE8C547;                                                            // amarillo: electricidad
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_frame", tier).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_class." + exoClass.id()).withStyle(ChatFormatting.GOLD));
        int t = tier;
        switch (exoClass) {
            case SHOOTER -> {
                tooltip.add(bonus("shooter_1", pct(ExoClass.RELOAD[t]), pct(ExoClass.RECOIL[t]), pct(ExoClass.SPREAD[t])));
                tooltip.add(bonus("shooter_2", pct(ExoClass.HEAVY[t]), pct(ExoClass.SPEED[t])));
            }
            case MELEE -> {
                tooltip.add(bonus("melee_1", pct(ExoClass.MELEE_DMG[t])));
                tooltip.add(bonus("melee_2", pct(ExoClass.KNOCKBACK[t]), t * 10));
            }
            case EXPLORER -> {
                tooltip.add(bonus("explorer_1", pct(ExoClass.FALL[t]), pct(ExoClass.FIRE[t])));
                tooltip.add(bonus("explorer_2", pct(ExoClass.RUN[t]), pct(ExoClass.SWIM[t])));
            }
            case ENGINEER -> {
                tooltip.add(bonus("engineer_1", pct(ExoClass.MINING[t]), ExoClass.REACH[t]));
                tooltip.add(bonus("engineer_2", pct(ExoClass.SAVING[t])));
            }
        }
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_armor", exoClass.armor(t), exoClass.toughness(t), exoClass.health(t) / 2)
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_energy", energy(stack), capacity).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_pockets",
                TacticalGear.ammoPockets(tier), TacticalGear.foodPockets(tier)).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_frame_help").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static int pct(float f) {
        return Math.round(f * 100);
    }

    private static Component bonus(String key, Object... args) {
        return Component.translatable("tooltip.tecnocinetico.exo_bonus." + key, args).withStyle(ChatFormatting.GREEN);
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new ICapabilityProvider() {
            private final LazyOptional<IEnergyStorage> opt = LazyOptional.of(() -> new Battery(stack));

            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
                return cap == ForgeCapabilities.ENERGY ? opt.cast() : LazyOptional.empty();
            }
        };
    }

    /** Batería del marco vista como FE (para cargadores). Solo recibe: los módulos gastan con {@link TacticalGear#drain}. */
    private record Battery(ItemStack stack) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int max, boolean simulate) {
            int cap = ((ExoFrameItem) stack.getItem()).capacity, e = energy(stack);
            int in = Math.min(max, cap - e);
            if (!simulate && in > 0) {
                setEnergy(stack, e + in);
            }
            return Math.max(in, 0);
        }

        @Override
        public int extractEnergy(int max, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return energy(stack);
        }

        @Override
        public int getMaxEnergyStored() {
            return ((ExoFrameItem) stack.getItem()).capacity;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
