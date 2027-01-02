package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.ExoClass;
import com.bryanamaya.tecnocinetico.gear.ExoFrameItem;
import com.bryanamaya.tecnocinetico.gear.ExoTree;
import com.bryanamaya.tecnocinetico.menu.ExoWorkshopMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Taller de Exoesqueletos: el árbol del marco puesto. Pasar el ratón explica cada mejora y lo que cuesta; clic la instala. */
public class ExoWorkshopScreen extends AbstractContainerScreen<ExoWorkshopMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/gui/exo_workshop.png");
    private static final int B = 22, NODE_X = 78, STEP_X = 29, ROW_Y = 30, STEP_Y = 34, ACTIVE_X = 206, SIDE_X = 14;
    private static final int[] ROW_COLOR = {0xFFD6603C, 0xFF6A94CC, 0xFFE2B240};
    private static final int ACTIVE_COLOR = 0xFFFFA53C, DARK_LINE = 0xFF4A4E56, SIDE_COLOR = 0xFFB0B6BE;

    public ExoWorkshopScreen(ExoWorkshopMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 238;
        imageHeight = 220;
        inventoryLabelX = ExoWorkshopMenu.INV_X;
        inventoryLabelY = ExoWorkshopMenu.INV_Y - 11;
    }

    private static int bx(int button) {
        return button < ExoTree.BATTERY_BUTTON ? NODE_X + button % ExoTree.COLUMNS * STEP_X : button < ExoTree.ACTIVE_BUTTON ? SIDE_X : ACTIVE_X;
    }

    private static int by(int button) {
        int row = button < ExoTree.BATTERY_BUTTON ? button / ExoTree.COLUMNS
                : button < ExoTree.ACTIVE_BUTTON ? button - ExoTree.BATTERY_BUTTON + 1 : button - ExoTree.ACTIVE_BUTTON;
        return ROW_Y + row * STEP_Y;
    }

    private static int color(int button) {
        return button < ExoTree.BATTERY_BUTTON ? ROW_COLOR[button / ExoTree.COLUMNS] : button < ExoTree.ACTIVE_BUTTON ? SIDE_COLOR : ACTIVE_COLOR;
    }

    private int hovered(double mx, double my) {
        if (ExoTree.usesTree(menu.frame())) {
            for (int i = 0; i < ExoTree.BUTTONS; i++) {
                if (isHovering(bx(i), by(i), B, B, mx, my)) {
                    return i;
                }
            }
        }
        return -1;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        ItemStack frame = menu.frame();
        if (!ExoTree.usesTree(frame)) {
            Component text = Component.translatable("gui.tecnocinetico.exo_workshop.no_frame");
            int y = topPos + 58;
            for (FormattedCharSequence line : font.split(text, 146)) {
                g.drawString(font, line, leftPos + NODE_X, y, 0xC8CCD2, false);
                y += 10;
            }
            return;
        }
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        int mid = B / 2;
        // líneas: del marco a cada fila, entre mejoras y de las filas a las activas
        g.fill(50, ROW_Y + mid - 1, 65, ROW_Y + mid + 1, SIDE_COLOR);
        g.fill(64, ROW_Y + mid - 1, 66, ROW_Y + 2 * STEP_Y + mid + 1, SIDE_COLOR);
        g.fill(198, ROW_Y + mid - 1, 200, ROW_Y + 2 * STEP_Y + mid + 1, DARK_LINE);
        for (int r = 0; r < ExoTree.ROWS; r++) {
            int y = ROW_Y + r * STEP_Y + mid;
            g.fill(66, y - 1, NODE_X, y + 1, ROW_COLOR[r]);
            for (int c = 0; c < ExoTree.COLUMNS; c++) {
                int from = NODE_X + c * STEP_X + B;
                boolean on = ExoTree.owns(frame, ExoTree.node(frame, r * ExoTree.COLUMNS + c));
                g.fill(from, y - 1, c == ExoTree.COLUMNS - 1 ? 199 : from + STEP_X - B, y + 1, on ? ROW_COLOR[r] : DARK_LINE);
            }
            g.fill(199, y - 1, ACTIVE_X, y + 1, ExoTree.active(frame) == ExoTree.activeOf(frame, ExoTree.ACTIVE_BUTTON + r) ? ACTIVE_COLOR : DARK_LINE);
        }
        int over = hovered(mouseX, mouseY);
        for (int i = 0; i < ExoTree.BUTTONS; i++) {
            int x = bx(i), y = by(i);
            ExoTree.State st = ExoTree.state(frame, i);
            boolean pay = st == ExoTree.State.AVAILABLE && ExoTree.canPay(minecraft.player, ExoTree.cost(frame, i));
            int edge = st == ExoTree.State.OWNED ? color(i) : pay ? 0xFFE8E8E8 : DARK_LINE;
            g.fill(x, y, x + B, y + B, 0xFF101114);
            g.fill(x + 1, y + 1, x + B - 1, y + B - 1, over == i ? 0xFFFFFFFF : edge);
            g.fill(x + 2, y + 2, x + B - 2, y + B - 2, st == ExoTree.State.OWNED ? 0xFF3A3128 : 0xFF24262B);
            g.blit(ExoAbilityHud.icon(ExoTree.id(frame, i)), x + 3, y + 3, 0, 0, 16, 16, 16, 16);
            if (st == ExoTree.State.LOCKED) {
                g.fill(x + 2, y + 2, x + B - 2, y + B - 2, 0xA024262B);
            } else if (st == ExoTree.State.AVAILABLE && !pay) {
                g.fill(x + 2, y + 2, x + B - 2, y + B - 2, 0x5024262B);
            }
        }
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, 0x3A3A3A, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x3A3A3A, false);
        ItemStack frame = menu.frame();
        if (!ExoTree.usesTree(frame)) {
            return;
        }
        String[] rows = switch (ExoFrameItem.classOf(frame)) {
            case SHOOTER -> new String[]{"damage", "reload", "control"};
            case PIONEER -> new String[]{"work", "movement", "survival"};
            default -> new String[]{"damage", "resistance", "speed"};
        };
        for (int r = 0; r < ExoTree.ROWS; r++) {
            g.drawString(font, Component.translatable("gui.tecnocinetico.exo_workshop." + rows[r]), NODE_X, ROW_Y + r * STEP_Y - 10, ROW_COLOR[r] & 0xFFFFFF, false);
        }
        Component a = Component.translatable("gui.tecnocinetico.exo_workshop.active");
        g.drawString(font, a, ACTIVE_X + B - font.width(a), ROW_Y - 10, ACTIVE_COLOR & 0xFFFFFF, false);
        g.drawString(font, ExoTree.batteryLevel(frame) + "/" + ExoTree.MAX_LEVEL, SIDE_X + B + 4, by(ExoTree.BATTERY_BUTTON) + 7, 0xC8CCD2, false);
        g.drawString(font, ExoTree.pocketLevel(frame) + "/" + ExoTree.MAX_LEVEL, SIDE_X + B + 4, by(ExoTree.POCKETS_BUTTON) + 7, 0xC8CCD2, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        int i = hovered(mouseX, mouseY);
        if (i >= 0 && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, info(i), mouseX, mouseY);
        }
    }

    private List<FormattedCharSequence> info(int i) {
        ItemStack frame = menu.frame();
        ExoTree.State st = ExoTree.state(frame, i);
        List<Component> lines = new ArrayList<>();
        int rgb = color(i) & 0xFFFFFF;
        lines.add(ExoTree.name(frame, i).copy().withStyle(s -> s.withColor(rgb)));
        lines.add(ExoTree.effect(frame, i).copy().withStyle(ChatFormatting.GRAY));
        if (st == ExoTree.State.OWNED) {
            lines.add(Component.translatable(i == ExoTree.BATTERY_BUTTON || i == ExoTree.POCKETS_BUTTON ? "gui.tecnocinetico.exo_workshop.max"
                    : "gui.tecnocinetico.exo_workshop.owned").withStyle(ChatFormatting.GREEN));
        } else {
            if (st == ExoTree.State.LOCKED) {
                lines.add(Component.translatable(i >= ExoTree.ACTIVE_BUTTON ? "gui.tecnocinetico.exo_workshop.need_row"
                        : "gui.tecnocinetico.exo_workshop.need_previous").withStyle(ChatFormatting.RED));
            }
            for (ExoTree.Cost c : ExoTree.cost(frame, i)) {
                int held = Math.min(c.held(minecraft.player), c.count());
                lines.add(Component.literal(held + "/" + c.count() + " ").append(c.icon().getHoverName())
                        .withStyle(held >= c.count() || minecraft.player.getAbilities().instabuild ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
            if (st == ExoTree.State.AVAILABLE && ExoTree.canPay(minecraft.player, ExoTree.cost(frame, i))) {
                lines.add(Component.translatable(i >= ExoTree.ACTIVE_BUTTON && ExoTree.active(frame) != ExoTree.Active.NONE
                        ? "gui.tecnocinetico.exo_workshop.change" : "gui.tecnocinetico.exo_workshop.install").withStyle(ChatFormatting.YELLOW));
            }
        }
        List<FormattedCharSequence> out = new ArrayList<>();
        lines.forEach(l -> out.addAll(font.split(l, 190)));
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = hovered(mx, my);
        if (button == 0 && i >= 0) {
            if (ExoTree.state(menu.frame(), i) == ExoTree.State.AVAILABLE && ExoTree.canPay(minecraft.player, ExoTree.cost(menu.frame(), i))) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
