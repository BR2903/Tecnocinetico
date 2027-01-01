package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** El secuestro de la Matriarca: agacharse no basta para salir, y nadie se guarda ni se desconecta estando dentro. */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class MatriarchGrabEvents {

    private MatriarchGrabEvents() {}

    /** Solo frena el agacharse: los teletransportes, la muerte o el cambio de dimensión sí lo sacan. */
    @SubscribeEvent
    public static void dismount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof OverworldGuardianEntity boss && boss.isAlive() && !boss.isRemoved()
                && event.getEntityMounting() instanceof Player p && p.isAlive() && p.isShiftKeyDown() && boss.holds(p)) {
            event.setCanceled(true);
        }
    }

    private static void free(Player p) {
        if (p.getVehicle() instanceof OverworldGuardianEntity boss) {
            boss.release();
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        free(event.getEntity());
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        event.getServer().getPlayerList().getPlayers().forEach(MatriarchGrabEvents::free);
    }
}
