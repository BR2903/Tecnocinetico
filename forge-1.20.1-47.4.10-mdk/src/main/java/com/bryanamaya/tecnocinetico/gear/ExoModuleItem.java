package com.bryanamaya.tecnocinetico.gear;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Módulo de mejora del exoesqueleto: va en un puerto ({@link TacticalGear}) y gasta la batería del marco.
 * Tier 1: Servos de Fuerza (puerto de brazos) → {@link ExoEvents}.
 */
public class ExoModuleItem extends Item {

    private final int port;
    private final String effectKey;

    public ExoModuleItem(int port, String effectKey, Properties properties) {
        super(properties.stacksTo(1));
        this.port = port;
        this.effectKey = effectKey;
    }

    public int port() {
        return port;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(effectKey).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.gadget_slot." + TacticalGear.slotName(port)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
