package com.bryanamaya.tecnocinetico.nether;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Mandos de las arenas de los jefes (válvulas, cuadro de la perforadora, pisones): se usan en plena pelea, así que el
 * clic derecho funciona siempre, también con un arma en la mano (que si no, solo apunta) y agachado con objetos en las
 * manos (que si no, se salta el bloque).
 */
public interface ArenaControl {

    static boolean is(BlockState state) {
        return state.getBlock() instanceof ArenaControl;
    }

    @Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
    final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
            if (is(event.getLevel().getBlockState(event.getPos()))) {
                event.setUseBlock(Event.Result.ALLOW);
                event.setUseItem(Event.Result.DENY);
            }
        }
    }
}
