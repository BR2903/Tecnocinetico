package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.ExoClass;
import com.bryanamaya.tecnocinetico.gear.ExoMeleeEvents;
import com.bryanamaya.tecnocinetico.gear.ExoTree;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Habilidad activa del exoesqueleto (tecla V) junto a la de la armadura (ver {@link ArmorAbilityHud}), y la Racha del
 * Combatiente: cinco marcas bajo la mira que se llenan con los golpes seguidos.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class ExoAbilityHud {

    private static int active, ready, streak, streakTicks;

    private ExoAbilityHud() {}

    public static void set(int activeTicks, int readyTicks, int hits) {
        active = activeTicks;
        ready = readyTicks;
        streak = hits;
        streakTicks = ExoMeleeEvents.STREAK_TICKS;
    }

    static ResourceLocation icon(String id) {
        return ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/gui/exo_tree/" + id + ".png");
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && Minecraft.getInstance().player != null && !Minecraft.getInstance().isPaused()) {
            active = Math.max(0, active - 1);
            ready = Math.max(0, ready - 1);
            if (streakTicks > 0 && --streakTicks == 0) {
                streak = 0;
            }
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        active = ready = streak = streakTicks = 0;
    }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean hotbar = event.getOverlay() == VanillaGuiOverlay.HOTBAR.type();
        if (!hotbar && event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type() || mc.player == null || mc.options.hideGui || mc.player.isSpectator()) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth(), h = event.getWindow().getGuiScaledHeight();
        if (!hotbar) {
            if (streak > 0 && mc.options.getCameraType().isFirstPerson()) {
                for (int i = 0; i < ExoMeleeEvents.STREAK_MAX; i++) {
                    int x = w / 2 - 10 + i * 4;
                    g.fill(x, h / 2 + 19, x + 3, h / 2 + 22, i < streak ? streak == ExoMeleeEvents.STREAK_MAX ? 0xFFFF7A2E : 0xFFE8B45A : 0x80202020);
                }
            }
            return;
        }
        ExoTree.Active a = ExoTree.active(ExoClass.frame(mc.player));
        if (a == ExoTree.Active.NONE) {
            return;
        }
        int x = w / 2 + 91 + 46, y = h - 20;
        if (mc.player.getMainArm() == HumanoidArm.LEFT) {
            x += 28;
        }
        boolean powered = ExoClass.MELEE.tier(mc.player) > 0;
        g.fill(x - 1, y - 1, x + 17, y + 17, active > 0 ? 0xFFFF9A3C : ready > 0 || !powered ? 0xFF3A3A44 : 0xFFA8743A);
        g.fill(x, y, x + 16, y + 16, 0xFF1C1813);
        g.blit(icon(a.id()), x, y, 0, 0, 16, 16, 16, 16);
        String text;
        if (active > 0) {
            text = Integer.toString((active + 19) / 20);
        } else if (ready > 0) {
            int total = a == ExoTree.Active.METEOR ? ExoMeleeEvents.METEOR_COOLDOWN : ExoMeleeEvents.FURY_COOLDOWN;
            int f = Math.min(16, (int) Math.ceil(16.0 * ready / total));
            g.fill(x, y + 16 - f, x + 16, y + 16, 0xB0101014);
            text = Integer.toString((ready + 19) / 20);
        } else {
            text = ModKeyBindings.EXO_ABILITY.getTranslatedKeyMessage().getString();
            text = text.length() > 3 ? text.substring(0, 3) : text;
        }
        g.drawString(mc.font, text, x + 17 - mc.font.width(text), y + 9, active > 0 ? 0xFFE0B0 : ready > 0 || !powered ? 0xB0B0B8 : 0xFFFFFF, true);
    }
}
