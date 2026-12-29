package com.bryanamaya.tecnocinetico.item.custom;

import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Envase de combustible, lleno o vacío ({@link FuelContainers}). Vacío: en cualquier inventario, clic derecho con los
 * envases sobre el cubo (o con el cubo sobre los envases) los rellena; el cubo queda vacío. El depósito también se
 * llena así con Combustible Improvisado.
 */
public class FuelContainerItem extends Item {

    /** Combustible Improvisado que lleva un depósito. */
    public static final int IMPROVISED_PER_CANISTER = 2;
    @Nullable
    private final String tooltip;

    public FuelContainerItem(@Nullable String tooltip, Properties properties) {
        super(properties);
        this.tooltip = tooltip;
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new FuelContainers.Handler(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (tooltip != null) {
            lines.add(Component.translatable("tooltip.tecnocinetico." + tooltip).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack held, Slot slot, ClickAction action, Player player) {
        return action == ClickAction.SECONDARY && slot.allowModification(player) && refill(player, held, slot.getItem(), slot::set);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack mine, ItemStack held, Slot slot, ClickAction action, Player player, SlotAccess cursor) {
        return action == ClickAction.SECONDARY && slot.allowModification(player) && refill(player, mine, held, cursor::set);
    }

    /** Rellena los envases que se puedan; {@code left} recibe lo que queda del cubo o del combustible. */
    private static boolean refill(Player player, ItemStack empties, ItemStack fuel, Consumer<ItemStack> left) {
        if (player.getAbilities().instabuild || empties.isEmpty() || fuel.isEmpty()) {
            return false;                                                        // creativo: su inventario solo existe en el cliente
        }
        if (empties.is(ModItems.EMPTY_FUEL_CANISTER.get()) && fuel.is(ModItems.IMPROVISED_FUEL.get())) {
            int n = Math.min(empties.getCount(), fuel.getCount() / IMPROVISED_PER_CANISTER);
            if (n > 0) {
                fuel.shrink(n * IMPROVISED_PER_CANISTER);
                left.accept(fuel);
                give(player, empties, ModItems.FUEL_CANISTER.get(), n);
            }
            return n > 0;
        }
        for (FuelContainers.Kind k : FuelContainers.KINDS) {
            if (empties.is(k.empty().get()) && fuel.is(k.bucket().get())) {
                left.accept(new ItemStack(Items.BUCKET));
                give(player, empties, k.full().get(), Math.min(empties.getCount(), 1000 / k.mb()));
                return true;
            }
        }
        return false;
    }

    private static void give(Player player, ItemStack empties, Item full, int n) {
        empties.shrink(n);
        if (!player.level().isClientSide) {
            player.getInventory().placeItemBackInInventory(new ItemStack(full, n));
        }
        player.playSound(SoundEvents.BUCKET_EMPTY, 0.7F, 1.3F);
    }
}
