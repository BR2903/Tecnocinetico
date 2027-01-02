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
 * Módulo de clase del exoesqueleto: va en un puerto de clase ({@link TacticalGear#CLASS_PORTS}; 1 con el Mk I, 2 con
 * el Mk II, 3 con el Mk III) y solo funciona con un marco de su clase y con batería. Sus efectos están en
 * {@link ExoEvents} y {@link ExoModuleEvents}. Los del Combatiente y el Tirador ya no van en puertos: son piezas de su árbol ({@link ExoTree}).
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
        tooltip.add((exoClass.tree() ? Component.translatable("tooltip.tecnocinetico.exo_tree_part", Component.translatable("exo_class.tecnocinetico." + exoClass.id()))
                : Component.translatable("tooltip.tecnocinetico.gadget_slot.class")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
