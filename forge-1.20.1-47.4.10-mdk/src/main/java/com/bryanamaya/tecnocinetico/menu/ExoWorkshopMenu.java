package com.bryanamaya.tecnocinetico.menu;

import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.gear.ExoClassEvents;
import com.bryanamaya.tecnocinetico.gear.ExoFrameItem;
import com.bryanamaya.tecnocinetico.gear.ExoTree;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Taller de Exoesqueletos. El único hueco es el del marco PUESTO (la misma ranura de la pantalla J), así que no hay que
 * quitárselo ni hay nada que devolver al cerrar. Los botones del árbol llegan por {@link #clickMenuButton} con los
 * números de {@link ExoTree}; el servidor comprueba y cobra.
 * Las posiciones deben coincidir con gui/exo_workshop.png (tools/exo_workshop_gen.py).
 */
public class ExoWorkshopMenu extends AbstractContainerMenu {

    public static final int FRAME_X = 27, FRAME_Y = 31, INV_X = 38, INV_Y = 138;

    private final ContainerLevelAccess access;

    /** Cliente. */
    public ExoWorkshopMenu(int id, Inventory inv) {
        this(id, inv, new ItemStackHandler(TacticalGear.SIZE), ContainerLevelAccess.NULL);
    }

    public ExoWorkshopMenu(int id, Inventory inv, IItemHandler gear, ContainerLevelAccess access) {
        super(ModMenus.EXO_WORKSHOP.get(), id);
        this.access = access;
        addSlot(new SavingSlot(gear, TacticalGear.FRAME, FRAME_X, FRAME_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ExoFrameItem;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, 9 + row * 9 + col, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, INV_X + col * 18, INV_Y + 58));
        }
    }

    public ItemStack frame() {
        return slots.get(0).getItem();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!ExoTree.buy(player, frame(), button)) {
            return false;
        }
        slots.get(0).setChanged();
        ExoClassEvents.apply(player);
        access.execute((level, pos) -> {
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, .9F);
            level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, .5F, 1.4F);
        });
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem(), copy = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, 37, true)
                : stack.getItem() instanceof ExoFrameItem && moveItemStackTo(stack, 0, 1, false)
                || (index < 28 ? moveItemStackTo(stack, 28, 37, false) : moveItemStackTo(stack, 1, 28, false));
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.set(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.EXO_WORKSHOP.get());
    }
}
