package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Gadget del Equipo Táctico. Va en su ranura (cara, espalda o pies) y gasta BATERÍA (la durabilidad del
 * objeto) mientras funciona; sin batería deja de funcionar pero no se rompe. Se recarga con su objeto propio
 * (Batería de Visor, Cartucho de Propelente, Célula de Propulsión): clic derecho con él o en la mesa.
 */
public class GadgetItem extends Item {

    private final int slot;
    private final String effectKey;

    public GadgetItem(int slot, int battery, String effectKey, Properties properties) {
        super(properties.durability(battery));
        this.slot = slot;
        this.effectKey = effectKey;
    }

    /** Ranura del Equipo Táctico donde va (TacticalGear.FACE / BACK / FEET). */
    public int slot() {
        return slot;
    }

    /** NBT del gadget que lleva dentro una Pila de Uranio: su batería no se gasta nunca. */
    private static final String URANIUM_CELL = "UraniumCell";

    /** Gadgets que admiten la Pila de Uranio (los que gastan mientras están encendidos; no los de moverse por el aire). */
    public static boolean acceptsUraniumCell(ItemStack s) {
        return s.is(ModItems.NIGHT_VISION_VISOR.get()) || s.is(ModItems.BIO_SCANNER.get()) || s.is(ModItems.AQUA_PROPULSOR.get());
    }

    public static boolean hasUraniumCell(ItemStack s) {
        return s.getTag() != null && s.getTag().getBoolean(URANIUM_CELL);
    }

    /** Copia del gadget con la pila puesta y la carga llena. */
    public static ItemStack withUraniumCell(ItemStack s) {
        ItemStack out = s.copyWithCount(1);
        out.setDamageValue(0);
        out.getOrCreateTag().putBoolean(URANIUM_CELL, true);
        return out;
    }

    public static boolean hasCharge(ItemStack s) {
        return !s.isEmpty() && s.getDamageValue() < s.getMaxDamage() - 1;
    }

    /** Gasta batería sin romper el objeto. */
    public static void drain(ItemStack s, int amount) {
        if (!s.isEmpty() && !hasUraniumCell(s)) {
            s.setDamageValue(Math.min(s.getMaxDamage() - 1, s.getDamageValue() + amount));
        }
    }

    /** Ya no se repara en el yunque: cada gadget tiene su propio objeto de recarga (RechargeItem). */
    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return false;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    /** Tampoco con libros en el yunque: la durabilidad es la batería (con Reparación se cargaría con experiencia). */
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return GadgetFuel.usesFuel(this) ? 0xF0A030 : 0x46E3F5;                       // naranja = combustible
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(effectKey).withStyle(ChatFormatting.GRAY));
        if (hasUraniumCell(stack)) {
            tooltip.add(Component.translatable("tooltip.tecnocinetico.uranium_cell_inside").withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.translatable("tooltip.tecnocinetico.gadget_slot." + TacticalGear.slotName(slot)).withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        int pct = Math.round(100.0F * (stack.getMaxDamage() - 1 - stack.getDamageValue()) / (stack.getMaxDamage() - 1));
        boolean fuel = GadgetFuel.usesFuel(this);
        tooltip.add(Component.translatable(fuel ? "tooltip.tecnocinetico.fuel_level" : "tooltip.tecnocinetico.battery", pct)
                .withStyle(pct > 0 ? (fuel ? ChatFormatting.GOLD : ChatFormatting.AQUA) : ChatFormatting.RED));
        if (fuel) {
            var names = GadgetFuel.fuels(this).stream().filter(f -> f.amount() != GadgetFuel.FULL || GadgetFuel.fuels(this).size() == 1)
                    .map(f -> f.item().get().getDescription().getString()).toList();
            tooltip.add(Component.translatable("tooltip.tecnocinetico.fuel_uses", String.join(", ", names)).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.tecnocinetico.gadget_slot." + TacticalGear.slotName(slot))
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
