package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Línea de ayuda en la munición: para qué enemigos sirve cada tipo (normal: carne; cinética: máquinas). */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class AmmoTooltips {

    private AmmoTooltips() {}

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var tier = com.bryanamaya.tecnocinetico.item.weapon.WeaponTiers.line(event.getItemStack());
        if (tier != null) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()), tier);             // justo debajo del nombre
            var needs = com.bryanamaya.tecnocinetico.item.weapon.WeaponTiers.required(event.getItemStack().getItem());
            if (needs != null) {
                event.getToolTip().add(Math.min(2, event.getToolTip().size()), net.minecraft.network.chat.Component.translatable(
                        "tooltip.tecnocinetico.weapon_needs_exo", net.minecraft.network.chat.Component.translatable("exo_class.tecnocinetico." + needs.id()))
                        .withStyle(net.minecraft.ChatFormatting.RED));
            }
        }
        Item item = event.getItemStack().getItem();
        String key = null;
        if (item == ModItems.STANDARD_ROUND.get() || item == ModItems.SHOTGUN_SHELL.get() || item == ModItems.RIFLE_ROUND.get()) {
            key = "tooltip.tecnocinetico.ammo_flesh";
        } else if (item == ModItems.KINETIC_ROUND.get() || item == ModItems.KINETIC_SHOTGUN_SHELL.get()
                || item == ModItems.KINETIC_RIFLE_ROUND.get()) {
            key = "tooltip.tecnocinetico.ammo_machine";
        } else if (item == ModItems.SCRAP_ARROW.get() || item == ModItems.COMPOUND_BOW.get()) {
            key = "tooltip.tecnocinetico.arrow_flesh";
        }
        if (key != null) {
            event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
    }
}
