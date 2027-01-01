package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.armor.ArmorAbilities;
import com.bryanamaya.tecnocinetico.item.armor.CapatazArmor;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Habilidad de armadura (tecla Z): la pide al servidor y dibuja un indicador a la derecha de la barra rápida (después de
 * las barras de {@link HazardHud}): lista = la tecla; activa = borde de su color y segundos; enfriando = oscuro y segundos.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class ArmorAbilityHud {

    /** Ticks que quedan de efecto y hasta poder usarla otra vez (del jugador local). */
    private static int active, ready;

    private ArmorAbilityHud() {}

    public static void set(int activeTicks, int readyTicks) {
        active = activeTicks;
        ready = readyTicks;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (ModKeyBindings.ARMOR_ABILITY.consumeClick()) {
            if (mc.player != null && mc.screen == null && ArmorAbilities.hasAbility(mc.player)) {
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.ArmorAbilityPacket());
            }
        }
        if (mc.player != null && !mc.isPaused()) {
            active = Math.max(0, active - 1);
            ready = Math.max(0, ready - 1);
        }
    }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type() || mc.player == null || mc.options.hideGui || mc.player.isSpectator()
                || !ArmorAbilities.hasAbility(mc.player)) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        boolean control = CapatazArmor.worn(mc.player);                            // celeste la del Capataz, violeta la de nulita
        int x = event.getWindow().getGuiScaledWidth() / 2 + 91 + 26, y = event.getWindow().getGuiScaledHeight() - 20;
        if (mc.player.getMainArm() == HumanoidArm.LEFT) {
            x += 28;
        }
        g.fill(x - 1, y - 1, x + 17, y + 17, active > 0 ? control ? 0xFF60E2F4 : 0xFFB070FF : ready > 0 ? 0xFF3A3A44 : control ? 0xFF5A9AA8 : 0xFF7A6AA8);
        g.fill(x, y, x + 16, y + 16, 0xFF15131C);
        g.renderItem(mc.player.getItemBySlot(EquipmentSlot.CHEST), x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);                                           // por delante del objeto
        String text;
        if (active > 0) {
            text = Integer.toString((active + 19) / 20);
        } else if (ready > 0) {
            int h = Math.min(16, (int) Math.ceil(16.0 * ready / ArmorAbilities.COOLDOWN));
            g.fill(x, y + 16 - h, x + 16, y + 16, 0xB0101014);
            text = Integer.toString((ready + 19) / 20);
        } else {
            text = ModKeyBindings.ARMOR_ABILITY.getTranslatedKeyMessage().getString();
            text = text.length() > 3 ? text.substring(0, 3) : text;
        }
        g.drawString(mc.font, text, x + 17 - mc.font.width(text), y + 9, active > 0 ? control ? 0xC8F8FF : 0xE0C0FF : ready > 0 ? 0xB0B0B8 : 0xFFFFFF, true);
        g.pose().popPose();
    }
}
