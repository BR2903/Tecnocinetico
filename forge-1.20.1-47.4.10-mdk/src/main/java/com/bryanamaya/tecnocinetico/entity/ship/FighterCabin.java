package com.bryanamaya.tecnocinetico.entity.ship;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Cabina presurizada del Caza (Casco Presurizado de la Draga): los dos asientos tienen aire bajo el agua. */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class FighterCabin {

    private FighterCabin() {}

    @SubscribeEvent
    public static void breathe(LivingBreatheEvent event) {
        if (!event.canBreathe() && event.getEntity().getVehicle() instanceof CoreFighterEntity) {
            event.setCanBreathe(true);
            event.setCanRefillAir(true);
        }
    }
}
