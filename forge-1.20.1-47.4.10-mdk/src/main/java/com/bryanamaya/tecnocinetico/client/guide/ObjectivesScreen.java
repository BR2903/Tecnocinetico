package com.bryanamaya.tecnocinetico.client.guide;

import com.bryanamaya.tecnocinetico.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.fml.ModList;

import java.util.List;

/**
 * Terminal de objetivos (pestaña "Objetivos" del inventario / Equipo Táctico, o tecla O): la ruta de progresión del mod
 * por etapas, con el estado de cada paso (los logros del árbol Tecnocinético) y, para el paso elegido, qué hacer,
 * dónde se consigue y para qué sirve. Solo lee datos del cliente: no manda nada al servidor.
 */
public class ObjectivesScreen extends Screen {

    // misma paleta que el terminal del mapa
    private static final int BG = 0xF206080A, PANEL_BG = 0xE00E1215, AMBER = 0xFFF0B030, AMBER_DIM = 0xFF8A6418,
            AMBER_LOW = 0xFF4A3A1A, TEXT = 0xFFEBDDB8, DIM = 0xFF9A8A6A, OK = 0xFF7CD860, LOCKED = 0xFF5A5242;
    private static final int PAD = 8, TOP = 26, STAGE_W = 132, ROW = 22, STAGE_ROW = 24;

    private int stage, step, scroll;
    private Button recipeButton;
    private final long opened = System.currentTimeMillis();

    public ObjectivesScreen() {
        super(Component.translatable("guide.tecnocinetico.title"));
    }

    @Override
    protected void init() {
        GuideData.invalidate();                                                  // se relee (recargas de recursos incluidas)
        stage = GuideData.currentStage();
        selectNext();
        addRenderableWidget(new TechButton(PAD, height - 22, 80, 16, Component.translatable("gui.tecnocinetico.tab.inventory"), b -> {
            if (minecraft != null && minecraft.player != null) {
                minecraft.setScreen(new InventoryScreen(minecraft.player));
            }
        }));
        addRenderableWidget(new TechButton(PAD + 84, height - 22, 80, 16, Component.translatable("gui.tecnocinetico.tab.gear"), b -> {
            onClose();
            ModNetwork.CHANNEL.sendToServer(new ModNetwork.OpenGearPacket());
        }));
        recipeButton = addRenderableWidget(new TechButton(0, 0, 90, 16, Component.translatable("guide.tecnocinetico.recipe"), b -> {
            var s = selected();
            if (s != null && ModList.get().isLoaded("jei")) {
                com.bryanamaya.tecnocinetico.compat.jei.JeiBridge.showRecipes(s.icon());
            }
        }));
    }

    private void selectNext() {
        var stages = GuideData.stages();
        if (stages.isEmpty()) {
            return;
        }
        int next = GuideData.nextStep(stages.get(stage));
        step = Math.max(0, next);
        scroll = Math.max(0, step - 2);
    }

    private GuideData.Step selected() {
        var stages = GuideData.stages();
        if (stages.isEmpty() || stages.get(stage).steps().isEmpty()) {
            return null;
        }
        return stages.get(stage).steps().get(Math.min(step, stages.get(stage).steps().size() - 1));
    }

    // ------------------------------------------------------------------ geometría

    private int listX0() {
        return PAD + STAGE_W + 6;
    }

    private int listX1() {
        return listX0() + Math.max(150, (width - listX0() - PAD) * 45 / 100);
    }

    private int detailX0() {
        return listX1() + 6;
    }

    private int bottom() {
        return height - 28;
    }

    private int visibleRows() {
        return Math.max(1, (bottom() - TOP - 18) / ROW);
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, BG);
        var stages = GuideData.stages();
        header(g, stages);
        if (stages.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("guide.tecnocinetico.empty"), width / 2, height / 2, DIM);
            super.render(g, mouseX, mouseY, partial);
            return;
        }
        stageList(g, stages, mouseX, mouseY);
        stepList(g, stages.get(stage), mouseX, mouseY);
        detail(g);
        super.render(g, mouseX, mouseY, partial);
        // descripción de la etapa al pasar por encima
        if (mouseX >= PAD && mouseX < PAD + STAGE_W && mouseY >= TOP + 16) {
            int i = (mouseY - TOP - 16) / STAGE_ROW;
            if (i >= 0 && i < stages.size()) {
                g.renderTooltip(font, font.split(Component.translatable("guide.tecnocinetico.stage." + stages.get(i).id() + ".desc"), 180),
                        mouseX, mouseY);
            }
        }
    }

    private void header(GuiGraphics g, List<GuideData.Stage> stages) {
        g.fill(0, 0, width, 20, PANEL_BG);
        g.fill(0, 20, width, 21, AMBER_LOW);
        g.drawString(font, "■ " + title.getString().toUpperCase(), PAD, 6, AMBER, false);
        int done = 0, total = 0;
        for (var s : stages) {
            for (var p : s.steps()) {
                total++;
                if (GuideData.progress(p) >= 1) {
                    done++;
                }
            }
        }
        String right = Component.translatable("guide.tecnocinetico.total", total == 0 ? 0 : done * 100 / total, done, total).getString();
        g.drawString(font, right, width - PAD - font.width(right), 6, DIM, false);
        // parpadeo de cursor de terminal tras el título
        if ((System.currentTimeMillis() - opened) / 500 % 2 == 0) {
            int x = PAD + font.width("■ " + title.getString().toUpperCase()) + 3;
            g.fill(x, 6, x + 5, 14, AMBER);
        }
    }

    private void stageList(GuiGraphics g, List<GuideData.Stage> stages, int mouseX, int mouseY) {
        int x0 = PAD, x1 = PAD + STAGE_W;
        section(g, x0, TOP, x1, bottom(), Component.translatable("guide.tecnocinetico.stages"));
        int current = GuideData.currentStage();
        for (int i = 0; i < stages.size(); i++) {
            var s = stages.get(i);
            int y = TOP + 16 + i * STAGE_ROW;
            if (y + STAGE_ROW > bottom()) {
                break;
            }
            float p = GuideData.stageProgress(s);
            boolean sel = i == stage, hover = mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + STAGE_ROW - 2;
            boolean locked = i > current;
            if (sel || hover) {
                g.fill(x0 + 2, y, x1 - 2, y + STAGE_ROW - 2, sel ? 0x60F0B030 : 0x30F0B030);
            }
            g.renderItem(s.icon(), x0 + 4, y + 2);
            int color = p >= 1 ? OK : locked ? LOCKED : sel ? 0xFFFFE6B0 : AMBER;
            String name = font.plainSubstrByWidth(Component.translatable("guide.tecnocinetico.stage." + s.id()).getString(), x1 - x0 - 30);
            g.drawString(font, name, x0 + 23, y + 2, color, false);
            bar(g, x0 + 23, y + 13, x1 - 6, p, p >= 1 ? OK : AMBER_DIM);
            if (i == current && p < 1) {
                g.drawString(font, "▶", x0 - 6 + 2, y + 6, AMBER, false);
            }
        }
    }

    private void stepList(GuiGraphics g, GuideData.Stage s, int mouseX, int mouseY) {
        int x0 = listX0(), x1 = listX1();
        section(g, x0, TOP, x1, bottom(), Component.translatable("guide.tecnocinetico.stage." + s.id()));
        int next = GuideData.nextStep(s);
        int rows = visibleRows();
        scroll = Math.max(0, Math.min(scroll, s.steps().size() - rows));
        for (int i = scroll; i < Math.min(s.steps().size(), scroll + rows); i++) {
            var st = s.steps().get(i);
            int y = TOP + 16 + (i - scroll) * ROW;
            float p = GuideData.progress(st);
            boolean sel = i == step, hover = mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + ROW - 2;
            if (sel || hover) {
                g.fill(x0 + 2, y, x1 - 2, y + ROW - 2, sel ? 0x60F0B030 : 0x30F0B030);
            }
            String mark = p >= 1 ? "✔" : i == next ? "▶" : "·";
            g.drawString(font, mark, x0 + 5, y + 6, p >= 1 ? OK : i == next ? AMBER : LOCKED, false);
            g.renderItem(st.icon(), x0 + 14, y + 2);
            int color = p >= 1 ? OK : i == next ? 0xFFFFE6B0 : p < 0 ? LOCKED : TEXT;
            String name = font.plainSubstrByWidth(Component.translatable("advancements.tecnocinetico.guide." + st.key() + ".title").getString(),
                    x1 - x0 - 40);
            g.drawString(font, name, x0 + 33, y + 3, color, false);
            if (p > 0 && p < 1) {
                bar(g, x0 + 33, y + 14, x1 - 8, p, AMBER_DIM);
            }
        }
        if (s.steps().size() > rows) {                                          // barra de desplazamiento
            int track = bottom() - TOP - 20, h = Math.max(10, track * rows / s.steps().size());
            int y = TOP + 16 + (track - h) * scroll / Math.max(1, s.steps().size() - rows);
            g.fill(x1 - 4, y, x1 - 2, y + h, AMBER_DIM);
        }
    }

    private void detail(GuiGraphics g) {
        int x0 = detailX0(), x1 = width - PAD, y1 = bottom();
        var st = selected();
        section(g, x0, TOP, x1, y1, Component.translatable("guide.tecnocinetico.detail"));
        recipeButton.visible = false;
        if (st == null) {
            return;
        }
        int y = TOP + 18, w = x1 - x0 - 12;
        g.renderItem(st.icon(), x0 + 6, y);
        float p = GuideData.progress(st);
        var titleText = Component.translatable("advancements.tecnocinetico.guide." + st.key() + ".title");
        for (FormattedCharSequence line : font.split(titleText, w - 22)) {
            g.drawString(font, line, x0 + 26, y + 4, p >= 1 ? OK : 0xFFFFE6B0, false);
            y += 10;
        }
        y = Math.max(y, TOP + 18 + 18) + 2;
        String status = p >= 1 ? Component.translatable("guide.tecnocinetico.done").getString()
                : p < 0 ? Component.translatable("guide.tecnocinetico.ahead").getString()
                : Component.translatable("guide.tecnocinetico.pending").getString();
        String counter = GuideData.counter(st);
        g.drawString(font, status + (counter != null ? "  " + counter : ""), x0 + 6, y, p >= 1 ? OK : DIM, false);
        y += 13;
        y = paragraph(g, x0 + 6, y, w, null, Component.translatable("advancements.tecnocinetico.guide." + st.key() + ".description"), TEXT);
        y = paragraph(g, x0 + 6, y + 4, w, Component.translatable("guide.tecnocinetico.where"),
                Component.translatable("guide.tecnocinetico." + st.key() + ".where"), TEXT);
        y = paragraph(g, x0 + 6, y + 4, w, Component.translatable("guide.tecnocinetico.use"),
                Component.translatable("guide.tecnocinetico." + st.key() + ".use"), TEXT);
        if (st.recipe() && ModList.get().isLoaded("jei") && y + 22 < y1) {
            recipeButton.setX(x0 + 6);
            recipeButton.setY(Math.min(y1 - 22, y + 6));
            recipeButton.visible = true;
        }
    }

    /** Párrafo con cabecera opcional en ámbar; devuelve la y siguiente. */
    private int paragraph(GuiGraphics g, int x, int y, int w, Component head, Component body, int color) {
        if (head != null) {
            g.drawString(font, head.copy().withStyle(ChatFormatting.BOLD), x, y, AMBER, false);
            y += 11;
        }
        for (FormattedCharSequence line : font.split(body, w)) {
            if (y > bottom() - 12) {
                break;
            }
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private void section(GuiGraphics g, int x0, int y0, int x1, int y1, Component head) {
        g.fill(x0, y0, x1, y1, PANEL_BG);
        outline(g, x0, y0, x1, y1, AMBER_LOW);
        g.fill(x0, y0, x1, y0 + 12, 0xC0201A0E);
        g.fill(x0, y0 + 12, x1, y0 + 13, AMBER_LOW);
        String t = font.plainSubstrByWidth(head.getString().toUpperCase(), x1 - x0 - 10);
        g.drawString(font, t, x0 + 5, y0 + 2, AMBER, false);
        // esquinas de visor
        int c = AMBER_DIM, len = 5;
        g.fill(x0, y1 - 2, x0 + len, y1, c);
        g.fill(x0, y1 - len, x0 + 2, y1, c);
        g.fill(x1 - len, y1 - 2, x1, y1, c);
        g.fill(x1 - 2, y1 - len, x1, y1, c);
    }

    private static void outline(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
    }

    private static void bar(GuiGraphics g, int x0, int y, int x1, float p, int color) {
        g.fill(x0, y, x1, y + 3, 0xFF1C1A14);
        g.fill(x0, y, x0 + Math.round((x1 - x0) * Math.max(0, Math.min(1, p))), y + 3, color);
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        var stages = GuideData.stages();
        if (stages.isEmpty()) {
            return false;
        }
        if (mx >= PAD && mx < PAD + STAGE_W) {
            int i = (int) ((my - TOP - 16) / STAGE_ROW);
            if (my >= TOP + 16 && i >= 0 && i < stages.size()) {
                stage = i;
                selectNext();
                click();
                return true;
            }
        } else if (mx >= listX0() && mx < listX1()) {
            int i = scroll + (int) ((my - TOP - 16) / ROW);
            if (my >= TOP + 16 && i >= 0 && i < stages.get(stage).steps().size()) {
                step = i;
                click();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx >= listX0() && mx < listX1()) {
            scroll -= (int) Math.signum(delta);
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (com.bryanamaya.tecnocinetico.client.ModKeyBindings.OBJECTIVES.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.25F));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Botón plano con contorno ámbar, como los del terminal del mapa. */
    static class TechButton extends Button {
        TechButton(int x, int y, int w, int h, Component msg, OnPress press) {
            super(x, y, w, h, msg, press, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            boolean hot = isHoveredOrFocused() && active;
            int x0 = getX(), y0 = getY(), x1 = x0 + width, y1 = y0 + height;
            g.fill(x0, y0, x1, y1, hot ? 0xF0322610 : 0xE0161A1E);
            outline(g, x0, y0, x1, y1, hot ? AMBER : AMBER_DIM);
            var font = Minecraft.getInstance().font;
            String text = font.plainSubstrByWidth(getMessage().getString(), width - 4);
            g.drawString(font, text, x0 + (width - font.width(text)) / 2, y0 + (height - 8) / 2, hot ? 0xFFFFE6B0 : AMBER, false);
        }
    }
}
