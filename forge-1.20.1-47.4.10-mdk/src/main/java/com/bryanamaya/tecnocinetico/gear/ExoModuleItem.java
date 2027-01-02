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
 * Módulo de una clase de exoesqueleto: pieza con la que se paga una mejora o una habilidad de su árbol ({@link ExoTree}).
 * Lo que hace cada mejora está en {@link ExoEvents}, {@link ExoModuleEvents} y el cliente.
 */
public class ExoModuleItem extends Item {

    private final ExoClass exoClass;
    private final String effectKey;

    public ExoModuleItem(ExoClass exoClass, String effectKey, Properties properties) {
        super(properties.stacksTo(1));
        this.exoClass = exoClass;
        this.effectKey = effectKey;
    }

    public ExoClass exoClass() {
        return exoClass;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_class." + exoClass.id()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(effectKey).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.tecnocinetico.exo_tree_part", Component.translatable("exo_class.tecnocinetico." + exoClass.id())).withStyle(ChatFormatting.DARK_GRAY));
    }
}
