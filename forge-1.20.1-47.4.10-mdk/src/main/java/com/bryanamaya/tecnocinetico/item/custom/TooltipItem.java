package com.bryanamaya.tecnocinetico.item.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Objeto sencillo con una línea de ayuda: tooltip.tecnocinetico.&lt;key&gt;. */
public class TooltipItem extends Item {

    private final String key;

    public TooltipItem(String key, Properties properties) {
        super(properties);
        this.key = key;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tecnocinetico." + key).withStyle(ChatFormatting.GRAY));
    }
}
