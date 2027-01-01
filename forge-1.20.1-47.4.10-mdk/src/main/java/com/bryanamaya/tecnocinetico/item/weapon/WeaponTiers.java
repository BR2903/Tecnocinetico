package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Tier de cada arma (usuario, 2026-12-30; tabla completa en docs/DISENO.md): 1 Defensa, 2 Combate, 3 Asalto, 4 Devastación,
 * 5 Destrucción masiva. Las únicas (botín de un jefe, sin receta) van aparte. Es la única lista: la usan la descripción de las
 * armas y la pestaña creativa.
 */
public final class WeaponTiers {

    public static final int MAX = 5;

    private WeaponTiers() {}

    /** Armas de ese tier, en el orden en que se enseñan. */
    public static List<Item> of(int tier) {
        return switch (tier) {
            case 1 -> List.of(ModItems.REVOLVER.get(), ModItems.PIPE_SHOTGUN.get(), ModItems.BOLT_RIFLE.get(), ModItems.COMPOUND_BOW.get(),
                    ModItems.HARPOON_GUN.get(), ModItems.SCRAP_MACHETE.get());
            case 2 -> List.of(ModItems.KINETIC_PISTOL.get(), ModItems.KINETIC_SMG.get(), ModItems.PUMP_SHOTGUN.get(), ModItems.SEMI_RIFLE.get(),
                    ModItems.LIGHT_MACHINE_GUN.get(), ModItems.KINETIC_SNIPER.get(), ModItems.FLAMETHROWER.get(), ModItems.CHAINSAW.get(),
                    ModItems.KINETIC_BLADE.get(), ModItems.KINETIC_GLOVES.get());
            case 3 -> List.of(ModItems.ASSAULT_RIFLE.get(), ModItems.RAIL_RIFLE.get(), ModItems.GRENADE_LAUNCHER.get(), ModItems.PULSE_CANNON.get(), ModItems.GRAVITY_SHOTGUN.get(),
                    ModItems.ROCKET_LAUNCHER.get(), ModItems.ARC_CASTER.get(), ModItems.MINIGUN.get(), ModItems.THERMAL_LANCE.get(),
                    ModItems.COMBUSTION_DRILL.get());
            case 4 -> List.of(ModItems.ANTIMATTER_RIFLE.get(), ModItems.VOID_EMITTER.get(), ModItems.SINGULARITY_RIFLE.get());                         // sin receta hasta que exista su dimensión
            case 5 -> List.of(ModItems.HEAVY_LAUNCHER.get());                           // igual: sin receta
            default -> List.of();
        };
    }

    /** Armas únicas: las suelta un jefe y no se fabrican. */
    public static List<Item> unique() {
        return List.of(ModItems.DREDGER_CLAW.get());
    }

    /** Línea de la descripción, o null si no es un arma. */
    @Nullable
    public static Component line(ItemStack stack) {
        if (unique().stream().anyMatch(stack::is)) {
            return Component.translatable("tooltip.tecnocinetico.weapon_unique").withStyle(ChatFormatting.LIGHT_PURPLE);
        }
        for (int t = 1; t <= MAX; t++) {
            if (of(t).stream().anyMatch(stack::is)) {
                ChatFormatting color = switch (t) {
                    case 1 -> ChatFormatting.WHITE;
                    case 2 -> ChatFormatting.GREEN;
                    case 3 -> ChatFormatting.BLUE;
                    case 4 -> ChatFormatting.GOLD;
                    default -> ChatFormatting.RED;
                };
                return Component.translatable("tooltip.tecnocinetico.weapon_tier", t, Component.translatable("tooltip.tecnocinetico.weapon_tier." + t)).withStyle(color);
            }
        }
        return null;
    }
}
