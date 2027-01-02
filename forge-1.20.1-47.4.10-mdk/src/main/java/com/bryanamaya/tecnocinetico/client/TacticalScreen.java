package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.menu.TacticalMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pantalla del Exoesqueleto (tecla J): puertos a la izquierda, el personaje en el centro con el marco y su batería,
 * munición y comida a la derecha (bolsillos cerrados velados con candado), inventario abajo. Pestañas arriba para volver al inventario normal (ver {@link GearTabs}).
 */
public class TacticalScreen extends AbstractContainerScreen<TacticalMenu> {

    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/gui/tactical_gear.png");

    public TacticalScreen(TacticalMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 248;
        inventoryLabelY = TacticalMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        GearTabs.add(this, this::addRenderableWidget, false);
        int[][] pos = {{TacticalGear.FACE, 8, 18}, {TacticalGear.BACK, 8, 40}, {TacticalGear.FEET, 8, 62}, {TacticalGear.BELT, 8, 84},
                {TacticalGear.WRIST, 8, 106}};
        for (int[] s : pos) {
            addRenderableWidget(new GadgetToggle(leftPos + s[1] + 19, topPos + s[2] + 2, s[0]));
        }
        addRenderableWidget(new GadgetToggle(leftPos + 101, topPos + 92, TacticalGear.WRIST_RIGHT));   // encima de su ranura
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        // personaje en la ventana central
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, leftPos + 61, topPos + 112, 40,
                leftPos + 61 - mouseX, topPos + 45 - mouseY, minecraft.player);
        // batería del marco (de abajo arriba)
        ItemStack frame = menu.getSlot(TacticalGear.FRAME).getItem();
        if (frame.getItem() instanceof com.bryanamaya.tecnocinetico.gear.ExoFrameItem) {
            int h = Math.round(95.0F * com.bryanamaya.tecnocinetico.gear.ExoFrameItem.energy(frame) / com.bryanamaya.tecnocinetico.gear.ExoFrameItem.capacity(frame));
            g.fill(leftPos + 88, topPos + 115 - h, leftPos + 92, topPos + 115, 0xFFE8C547);
        }
        // huecos cerrados por el marco: velados, con un candado
        for (int i = 0; i < TacticalGear.SIZE; i++) {
            if (TacticalGear.isClassPort(i) && !menu.getSlot(i).hasItem()) {             // puertos de módulos de antes: fuera de la vista
                int x = leftPos + TacticalMenu.POS[i][0] - 1, y = topPos + TacticalMenu.POS[i][1] - 1;
                g.fill(x, y, x + 18, y + 18, 0xFFC6C6C6);
            } else if (!TacticalGear.unlocked(menu.gear(), i)) {
                int x = leftPos + TacticalMenu.POS[i][0], y = topPos + TacticalMenu.POS[i][1];
                g.fill(x, y, x + 16, y + 16, 0xA0303236);
                g.fill(x + 5, y + 8, x + 11, y + 13, 0xFF8A8F96);                    // candado
                g.fill(x + 6, y + 4, x + 7, y + 8, 0xFF8A8F96);
                g.fill(x + 9, y + 4, x + 10, y + 8, 0xFF8A8F96);
                g.fill(x + 6, y + 4, x + 10, y + 5, 0xFF8A8F96);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // a la izquierda y sin pasar de la columna de munición (x 98), que empieza a la misma altura
        g.drawString(font, font.plainSubstrByWidth(title.getString(), 86), 8, 7, 0x3A3A3A, false);
        g.drawString(font, Component.translatable("gui.tecnocinetico.gear.ammo"), 98, 7, 0x3A3A3A, false);
        g.drawString(font, Component.translatable("gui.tecnocinetico.gear.food"), 8, 124, 0x3A3A3A, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x3A3A3A, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        // ayuda al pasar por una ranura vacía del equipo
        var slot = getSlotUnderMouse();
        if (slot != null && slot.index < TacticalGear.SIZE && !slot.hasItem() && menu.getCarried().isEmpty()) {
            String key = !TacticalGear.unlocked(menu.gear(), slot.index) ? (slot.index >= TacticalGear.FACE
                    ? "gui.tecnocinetico.gear.hint.locked_port" : "gui.tecnocinetico.gear.hint.locked")
                    : slot.index < TacticalGear.FOOD_START ? "gui.tecnocinetico.gear.hint.ammo"
                    : slot.index < TacticalGear.FACE ? "gui.tecnocinetico.gear.hint.food"
                    : "tooltip.tecnocinetico.gadget_slot." + TacticalGear.slotName(slot.index);
            g.renderTooltip(font, Component.translatable(key), mouseX, mouseY);
        }
    }

    /** Icono de la pestaña del equipo. */
    static ItemStack tabIcon() {
        return new ItemStack(ModItems.EXO_FRAME_EXPLORER_MK1.get());
    }

    static ItemStack inventoryIcon() {
        return new ItemStack(Items.CHEST);
    }

    /** Interruptor de una ranura de gadget: verde = encendido, rojo = apagado. */
    private class GadgetToggle extends net.minecraft.client.gui.components.AbstractButton {
        private final int slot;

        GadgetToggle(int x, int y, int slot) {
            super(x, y, 10, 12, Component.empty());
            this.slot = slot;
        }

        private boolean on() {
            return minecraft == null || minecraft.player == null
                    || TacticalGear.of(minecraft.player).map(g -> g.switchedOn(slot)).orElse(true);
        }

        @Override
        public void onPress() {
            com.bryanamaya.tecnocinetico.network.ModNetwork.CHANNEL.sendToServer(new com.bryanamaya.tecnocinetico.network.ModNetwork.ToggleGadgetPacket(slot));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            boolean on = on();
            g.fill(getX(), getY(), getX() + width, getY() + height, 0xFF202326);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, isHovered() ? 0xFF3A3F45 : 0xFF2B2F33);
            int led = on ? 0xFF4CE07A : 0xFFE04A3C;
            g.fill(getX() + 3, getY() + 3, getX() + width - 3, getY() + 6, led);           // luz
            g.fill(getX() + 3, getY() + (on ? 7 : 8), getX() + width - 3, getY() + (on ? 9 : 10), 0xFFB8BEC4);   // palanca
            if (isHovered()) {
                setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(
                        on ? "gui.tecnocinetico.gadget_on" : "gui.tecnocinetico.gadget_off")));
            }
        }

        @Override
        protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
