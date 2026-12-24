package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.menu.WeaponBenchMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Interfaz del Banco de Armas Cinético: el arma a la izquierda y un esquema con una ranura por módulo. */
public class WeaponBenchScreen extends AbstractContainerScreen<WeaponBenchMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/gui/weapon_bench.png");

    public WeaponBenchScreen(WeaponBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 190;
        this.inventoryLabelY = WeaponBenchMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        // El arma del banco en grande en el panel (su modelo 3D)
        ItemStack weapon = menu.getSlot(WeaponBenchMenu.WEAPON_SLOT).getItem();
        if (!weapon.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(leftPos + 103 - 36, topPos + 54 - 36, 0);
            graphics.pose().scale(4.5F, 4.5F, 4.5F);
            graphics.renderItem(weapon, 0, 0);
            graphics.pose().popPose();
        }
        // Marco de cada ranura de módulo activa y su módulo "fantasma" si está vacía
        for (WeaponModule module : WeaponModule.values()) {
            Slot slot = menu.getSlot(1 + module.ordinal());
            if (!slot.isActive()) {
                continue;
            }
            graphics.blit(TEXTURE, leftPos + slot.x - 3, topPos + slot.y - 3, 200, 0, 22, 22);
            if (!slot.hasItem()) {
                int x = leftPos + slot.x, y = topPos + slot.y;
                graphics.renderFakeItem(new ItemStack(ModItems.moduleItem(module)), x, y);
                graphics.fill(x, y, x + 16, y + 16, 300, 0xB0383C44); // velo oscuro encima
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderStats(graphics);

        // Ayuda al pasar el ratón por una ranura vacía
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            if (hoveredSlot instanceof WeaponBenchMenu.ModuleSlot ms) {
                List<Component> lines = List.of(
                        ms.getModule().displayName().copy().withStyle(ChatFormatting.AQUA),
                        ms.getModule().effectText().copy().withStyle(ChatFormatting.GRAY),
                        Component.translatable(menu.hasWeapon() ? "gui.tecnocinetico.bench.drop_module"
                                : "gui.tecnocinetico.bench.need_weapon").withStyle(ChatFormatting.DARK_GRAY));
                graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            } else if (hoveredSlot.index == WeaponBenchMenu.WEAPON_SLOT) {
                graphics.renderComponentTooltip(font, List.of(
                        Component.translatable("gui.tecnocinetico.bench.weapon_slot").withStyle(ChatFormatting.AQUA)),
                        mouseX, mouseY);
            }
        }
    }

    // ------------------------------------------------------------------ panel de estadísticas

    private static final int PANEL_W = 124;

    /**
     * Panel a la derecha: estadísticas del arma con sus módulos. Al pasar el ratón por una ranura de módulo vacía,
     * cada valor muestra cómo cambiaría con ese módulo (verde si mejora, rojo si empeora).
     */
    private void renderStats(GuiGraphics g) {
        ItemStack weapon = menu.getSlot(WeaponBenchMenu.WEAPON_SLOT).getItem();
        if (weapon.isEmpty()) {
            return;
        }
        List<WeaponStats.Row> now = WeaponStats.of(weapon);
        if (now.isEmpty()) {
            return;
        }
        List<WeaponStats.Row> preview = null;
        Component previewName = null;
        if (hoveredSlot instanceof WeaponBenchMenu.ModuleSlot ms && !ms.hasItem() && ms.isActive()) {
            ItemStack copy = weapon.copy();
            WeaponModule.install(copy, ms.getModule());
            preview = WeaponStats.of(copy);
            previewName = ms.getModule().displayName();
        }
        int x = leftPos + imageWidth + 4, y = topPos;
        if (x + PANEL_W > width) {                 // pantalla estrecha: el panel va a la izquierda
            x = leftPos - PANEL_W - 4;
        }
        int lines = now.size() + 2 + (previewName != null ? 1 : 0) + (WeaponStats.usesBullets(weapon) ? 2 : 0);
        int h = 8 + lines * 11;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(x, y, x + PANEL_W, y + h, 0xE0202428);
        g.fill(x, y, x + PANEL_W, y + 1, 0xFF6A6F78);
        g.fill(x, y + h - 1, x + PANEL_W, y + h, 0xFF101214);
        int ty = y + 5;
        g.drawString(font, Component.translatable("gui.tecnocinetico.bench.stats.title").withStyle(ChatFormatting.GOLD), x + 5, ty, 0xFFFFFF, false);
        ty += 13;
        for (int i = 0; i < now.size(); i++) {
            WeaponStats.Row r = now.get(i);
            g.drawString(font, Component.translatable("gui.tecnocinetico.bench.stats." + r.key()), x + 5, ty, 0xB8BCC4, false);
            Component val = r.text().equals("%explosion") ? Component.translatable("gui.tecnocinetico.bench.stats.explosion") : Component.literal(r.text());
            int color = 0xFFFFFF;
            if (preview != null && i < preview.size() && preview.get(i).key().equals(r.key())) {
                WeaponStats.Row p = preview.get(i);
                if (Math.abs(p.value() - r.value()) > 1e-4) {
                    boolean better = (p.value() > r.value()) == r.higherIsBetter();
                    color = better ? 0x6EE87A : 0xF06A5A;
                    val = p.text().equals("%explosion") ? val : Component.literal(p.text());
                }
            }
            g.drawString(font, val, x + PANEL_W - 5 - font.width(val), ty, color, false);
            ty += 11;
        }
        if (previewName != null) {
            ty += 2;
            g.drawString(font, Component.translatable("gui.tecnocinetico.bench.stats.with", previewName).withStyle(ChatFormatting.AQUA), x + 5, ty, 0xFFFFFF, false);
            ty += 11;
        }
        if (WeaponStats.usesBullets(weapon)) {
            ty += 2;
            g.drawString(font, Component.translatable("gui.tecnocinetico.bench.stats.ammo_flesh"), x + 5, ty, 0x9A9EA6, false);
            g.drawString(font, Component.translatable("gui.tecnocinetico.bench.stats.ammo_machine"), x + 5, ty + 10, 0x9A9EA6, false);
        }
        g.pose().popPose();
    }
}
