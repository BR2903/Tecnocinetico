package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Teclas del mod (se pueden cambiar en Opciones > Controles > Tecnocinético). */
public final class ModKeyBindings {

    public static final KeyMapping RELOAD = new KeyMapping(
            "key.tecnocinetico.reload",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.tecnocinetico");

    public static final KeyMapping GEAR = new KeyMapping("key.tecnocinetico.gear", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.tecnocinetico");
    public static final KeyMapping DASH = new KeyMapping("key.tecnocinetico.dash", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.tecnocinetico");
    /** Habilidad del módulo de clase (Embestida, Escáner de Terreno). */
    public static final KeyMapping EXO_ABILITY = new KeyMapping("key.tecnocinetico.exo_ability", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.tecnocinetico");
    /** Bioescáner: ver o no el estado de los compañeros. */
    public static final KeyMapping BIO_PARTNERS = new KeyMapping("key.tecnocinetico.bio_partners", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.tecnocinetico");
    /** Campo de Sigilo (Explorador). */
    public static final KeyMapping EXO_STEALTH = new KeyMapping("key.tecnocinetico.exo_stealth", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.tecnocinetico");
    /** Habilidad de la armadura puesta (conjunto completo). */
    public static final KeyMapping ARMOR_ABILITY = new KeyMapping("key.tecnocinetico.armor_ability", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.tecnocinetico");
    public static final KeyMapping VISOR = new KeyMapping("key.tecnocinetico.visor", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.tecnocinetico");

    /** Abrir el mapa del Reloj de Navegación. */
    public static final KeyMapping MAP = new KeyMapping("key.tecnocinetico.map", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.tecnocinetico");

    /** Hackear la máquina a la que se mira (Intrusor de Red). */
    public static final KeyMapping OBJECTIVES = new KeyMapping("key.tecnocinetico.objectives", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.tecnocinetico");
    public static final KeyMapping HACK = new KeyMapping("key.tecnocinetico.hack", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.tecnocinetico");

    private ModKeyBindings() {}

    @Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Registration {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(RELOAD);
            event.register(GEAR);
            event.register(VISOR);
            event.register(DASH);
            event.register(MAP);
            event.register(HACK);
            event.register(OBJECTIVES);
            event.register(EXO_ABILITY);
            event.register(EXO_STEALTH);
            event.register(BIO_PARTNERS);
            event.register(ARMOR_ABILITY);
        }
    }

    @Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class Handler {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            while (GEAR.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    if (mc.player.getVehicle() instanceof com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity ship) {
                        if (ship.getControllingPassenger() == mc.player) {
                            mc.setScreen(new ShipJumpScreen());                // en la nave: motor de salto
                        } else {
                            mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.tecnocinetico.ship_pilot_only"), true);
                        }
                    } else {
                        ModNetwork.CHANNEL.sendToServer(new ModNetwork.OpenGearPacket());
                    }
                }
            }
            while (OBJECTIVES.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    mc.setScreen(new com.bryanamaya.tecnocinetico.client.guide.ObjectivesScreen());
                }
            }
            while (HACK.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.HackPacket());
                }
            }
            while (MAP.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    com.bryanamaya.tecnocinetico.client.map.ClientMapState.open();
                }
            }
            while (DASH.consumeClick()) {
                DashClient.tryDash();
            }
            while (BIO_PARTNERS.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.BioPartnersPacket());
                }
            }
            while (VISOR.consumeClick()) {
                if (mc.player != null) {
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.ToggleVisorPacket());
                }
            }
            while (RELOAD.consumeClick()) {
                if (mc.player == null) {
                    continue;
                }
                boolean holdingPistol = PistolInputHandler.holdingPistol(mc.player)
                        || mc.player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof KineticPistolItem
                        || mc.player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof KineticPistolItem;
                boolean holdingMag = mc.player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.MagazineItem
                        || mc.player.getOffhandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.MagazineItem;
                boolean holdingDrill = mc.player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem
                        || mc.player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.ChainsawItem
                        || mc.player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem;
                if (holdingPistol || holdingDrill) {
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.ReloadPistolPacket());
                } else if (holdingMag) {
                    // R llena el cargador con Bala Cinética; Mayús+R con Munición Guiada
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.FillMagazinePacket(mc.player.isShiftKeyDown()));
                }
            }
        }
    }
}
