package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import com.bryanamaya.tecnocinetico.gear.ExoClass;
import net.minecraft.world.entity.player.Player;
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
                    ModItems.HARPOON_GUN.get(), ModItems.SCRAP_MACHETE.get(), ModItems.REBAR_PIKE.get());
            case 2 -> List.of(ModItems.KINETIC_PISTOL.get(), ModItems.KINETIC_SMG.get(), ModItems.PUMP_SHOTGUN.get(), ModItems.SEMI_RIFLE.get(),
                    ModItems.LIGHT_MACHINE_GUN.get(), ModItems.KINETIC_SNIPER.get(), ModItems.FLAMETHROWER.get(), ModItems.CHAINSAW.get(),
                    ModItems.KINETIC_BLADE.get(), ModItems.KINETIC_GLOVES.get());
            case 3 -> List.of(ModItems.ASSAULT_RIFLE.get(), ModItems.RAIL_RIFLE.get(), ModItems.GRENADE_LAUNCHER.get(), ModItems.PULSE_CANNON.get(), ModItems.GRAVITY_SHOTGUN.get(),
                    ModItems.ROCKET_LAUNCHER.get(), ModItems.ARC_CASTER.get(), ModItems.MINIGUN.get(), ModItems.THERMAL_LANCE.get(),
                    ModItems.COMBUSTION_DRILL.get(), ModItems.HYDRAULIC_SHIELD.get());
            case 4 -> List.of(ModItems.ANTIMATTER_RIFLE.get(), ModItems.VOID_EMITTER.get(), ModItems.SINGULARITY_RIFLE.get());                         // sin receta hasta que exista su dimensión
            case 5 -> List.of(ModItems.HEAVY_LAUNCHER.get());                           // igual: sin receta
            default -> List.of();
        };
    }

    /**
     * Armas cuerpo a cuerpo: mismos tiers, otra medida (usuario, 2027-01-01): a cuántos enemigos encima aguantas y qué te deja
     * hacer el arma. 1 Pelea, 2 Técnica, 3 Dominio, 4 Quiebre, 5 Ejecución.
     */
    public static boolean melee(ItemStack s) {
        return s.is(ModItems.SCRAP_MACHETE.get()) || s.is(ModItems.REBAR_PIKE.get()) || s.is(ModItems.KINETIC_BLADE.get())
                || s.is(ModItems.KINETIC_GLOVES.get()) || s.is(ModItems.CHAINSAW.get())
                || s.is(ModItems.HYDRAULIC_SHIELD.get());
    }

    /** Armas únicas: las suelta un jefe y no se fabrican. */
    public static List<Item> unique() {
        return List.of(ModItems.DREDGER_CLAW.get());
    }

    /** Clase de exoesqueleto que pide (usuario, 2027-01-01): hasta el tier 3, ninguna; desde el 4, la suya. Todas las de ahora son del Tirador. */
    @Nullable
    public static ExoClass required(Item item) {
        return of(4).contains(item) || of(5).contains(item) ? ExoClass.SHOOTER : null;
    }

    /** ¿Puede usarla? Basta con llevar puesto un marco de su clase; en creativo, siempre. */
    public static boolean canUse(Player p, Item item) {
        ExoClass c = required(item);
        return c == null || p.getAbilities().instabuild || c.wornTier(p) > 0;
    }

    public static Component needs(ExoClass c) {
        return Component.translatable("message.tecnocinetico.weapon_needs_exo", Component.translatable("exo_class.tecnocinetico." + c.id()));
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
                return Component.translatable("tooltip.tecnocinetico.weapon_tier", t, Component.translatable((melee(stack) ? "tooltip.tecnocinetico.melee_tier." : "tooltip.tecnocinetico.weapon_tier.") + t)).withStyle(color);
            }
        }
        return null;
    }
}
