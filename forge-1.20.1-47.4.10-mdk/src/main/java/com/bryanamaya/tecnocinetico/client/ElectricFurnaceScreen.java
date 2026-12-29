package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.machine.ElectricFurnaceBlockEntity;
import com.bryanamaya.tecnocinetico.menu.MachineMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Horno Eléctrico: silueta de cada mejora en su hueco vacío y, en la franja, segundos y FE/t con las mejoras puestas. */
public class ElectricFurnaceScreen extends MachineScreen {

    public ElectricFurnaceScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private static ItemStack upgrade(int slot) {
        return new ItemStack(slot == ElectricFurnaceBlockEntity.COIL_SLOT ? ModItems.FURNACE_COIL.get() : ModItems.FURNACE_INSULATION.get());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        super.renderBg(g, partialTick, mouseX, mouseY);
        for (int i = ElectricFurnaceBlockEntity.COIL_SLOT; i <= ElectricFurnaceBlockEntity.INSULATION_SLOT; i++) {
            Slot s = menu.getSlot(i);
            if (!s.hasItem()) {
                int x = leftPos + s.x, y = topPos + s.y;
                g.renderFakeItem(upgrade(i), x, y);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);                                       // por delante del objeto
                g.fill(x, y, x + 16, y + 16, 0xB08B8B8B);
                g.pose().popPose();
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        int coils = menu.getSlot(ElectricFurnaceBlockEntity.COIL_SLOT).getItem().getCount();
        int insulation = menu.getSlot(ElectricFurnaceBlockEntity.INSULATION_SLOT).getItem().getCount();
        String s = String.format(java.util.Locale.ROOT, "%.1f s · %d FE/t", ElectricFurnaceBlockEntity.ticks(coils) / 20.0F,
                ElectricFurnaceBlockEntity.perTick(coils, insulation));
        g.drawString(font, s, 165 - font.width(s), 74, 0xFFB060, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int x, int y) {
        super.renderTooltip(g, x, y);
        if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()
                && (hoveredSlot.index == ElectricFurnaceBlockEntity.COIL_SLOT || hoveredSlot.index == ElectricFurnaceBlockEntity.INSULATION_SLOT)) {
            ItemStack up = upgrade(hoveredSlot.index);
            g.renderComponentTooltip(font, List.of(up.getHoverName(),
                    Component.translatable("tooltip." + up.getDescriptionId().substring("item.".length())).withStyle(ChatFormatting.GRAY)), x, y);
        }
    }
}
