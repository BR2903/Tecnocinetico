package com.bryanamaya.tecnocinetico.gear;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Impulsor de Nulita: va en el puerto del Impulsor de Esquiva, no usa batería y teletransporta en vez de empujar ({@link DashEvents}). */
public class BlinkThrusterItem extends GadgetItem {

    public BlinkThrusterItem(Properties properties) {
        super(TacticalGear.BELT, 2, "tooltip.tecnocinetico.blink_thruster", properties);     // la "batería" nunca se gasta
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tecnocinetico.blink_thruster", Component.keybind("key.tecnocinetico.dash")).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.no_battery").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.gadget_slot.belt").withStyle(ChatFormatting.DARK_GRAY));
    }
}
