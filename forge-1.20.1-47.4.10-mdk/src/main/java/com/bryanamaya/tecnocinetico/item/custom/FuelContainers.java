package com.bryanamaya.tecnocinetico.item.custom;

import com.bryanamaya.tecnocinetico.fluid.ModFluids;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Envases de combustible que no se pierden: al gastar el contenido vuelve el envase vacío ({@link #giveEmpties}) y se
 * rellena en la mesa, en el inventario (clic derecho sobre el cubo, {@link FuelContainerItem}) o con cualquier máquina que
 * llene recipientes ({@link Handler}). Siempre lleno o vacío, sin medias cargas.
 */
public final class FuelContainers {

    public record Kind(Supplier<Item> full, Supplier<Item> empty, Supplier<? extends Fluid> fluid, Supplier<Item> bucket, int mb) {}

    public static final List<Kind> KINDS = List.of(
            new Kind(ModItems.FUEL_CANISTER, ModItems.EMPTY_FUEL_CANISTER, () -> ModFluids.GASOLINE.get(), () -> ModFluids.GASOLINE.bucket.get(), 250),
            new Kind(ModItems.KINETIC_FUEL_CELL, ModItems.EMPTY_FUEL_CELL, () -> ModFluids.KINETIC_FUEL.get(), () -> ModFluids.KINETIC_FUEL.bucket.get(), 500),
            new Kind(ModItems.PLASMA_CELL, ModItems.EMPTY_FUEL_CELL, () -> ModFluids.IGNEOUS_PLASMA.get(), () -> ModFluids.IGNEOUS_PLASMA.bucket.get(), 500));

    private FuelContainers() {}

    /** Envase que queda al gastar ese combustible, o null si no deja ninguno. */
    @Nullable
    public static Item emptyOf(Item full) {
        if (full == ModItems.KINETIC_FUEL_CANISTER.get()) {
            return ModItems.EMPTY_FUEL_CANISTER.get();
        }
        for (Kind k : KINDS) {
            if (full == k.full().get()) {
                return k.empty().get();
            }
        }
        return null;
    }

    /** Devuelve al jugador los envases de lo que acaba de gastar (servidor). */
    public static void giveEmpties(Player player, Item spent, int count) {
        Item empty = emptyOf(spent);
        if (empty != null && count > 0 && !player.level().isClientSide && !player.getAbilities().instabuild) {
            player.getInventory().placeItemBackInInventory(new ItemStack(empty, count));
        }
    }

    /** El objeto visto como recipiente de líquido. Trabaja con un solo envase (como los cubos). */
    static final class Handler implements IFluidHandlerItem, ICapabilityProvider {
        private ItemStack stack;
        private final LazyOptional<IFluidHandlerItem> self = LazyOptional.of(() -> this);

        Handler(ItemStack stack) {
            this.stack = stack;
        }

        @Nullable
        private Kind content() {
            for (Kind k : KINDS) {
                if (stack.is(k.full().get())) {
                    return k;
                }
            }
            return null;
        }

        @Override
        public @NotNull ItemStack getContainer() {
            return stack;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            Kind k = content();
            return k == null ? FluidStack.EMPTY : new FluidStack(k.fluid().get(), k.mb());
        }

        @Override
        public int getTankCapacity(int tank) {
            for (Kind k : KINDS) {
                if (stack.is(k.full().get()) || stack.is(k.empty().get())) {
                    return k.mb();
                }
            }
            return 0;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack fluid) {
            return KINDS.stream().anyMatch(k -> stack.is(k.empty().get()) && fluid.getFluid() == k.fluid().get());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            for (Kind k : KINDS) {
                if (stack.getCount() == 1 && stack.is(k.empty().get()) && resource.getFluid() == k.fluid().get() && resource.getAmount() >= k.mb()) {
                    if (action.execute()) {
                        stack = new ItemStack(k.full().get());
                    }
                    return k.mb();
                }
            }
            return 0;
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return resource.isFluidEqual(getFluidInTank(0)) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            Kind k = content();
            if (k == null || stack.getCount() != 1 || maxDrain < k.mb()) {
                return FluidStack.EMPTY;
            }
            FluidStack out = getFluidInTank(0);
            if (action.execute()) {
                stack = new ItemStack(k.empty().get());
            }
            return out;
        }

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, self);
        }
    }
}
