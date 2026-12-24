package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Arco de Poleas: al tensar se acerca la vista como el arco normal (más con el Visor de Pines). */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class BowSightFov {

    private BowSightFov() {}

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        Player p = event.getPlayer();
        ItemStack use = p.getUseItem();
        if (!p.isUsingItem() || !(use.getItem() instanceof CompoundBowItem)) {
            return;
        }
        float pull = CompoundBowItem.pull(use, p.getTicksUsingItem());
        float zoom = WeaponModule.has(use, WeaponModule.PIN_SIGHT) ? 0.3F : 0.15F;
        event.setNewFovModifier(event.getNewFovModifier() * (1.0F - pull * pull * zoom));
    }
}
