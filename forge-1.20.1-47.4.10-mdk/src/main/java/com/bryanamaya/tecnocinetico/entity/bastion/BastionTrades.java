package com.bryanamaya.tecnocinetico.entity.bastion;

import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.lore.BastionReputation.Rank;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Ofertas de los comerciantes del Bastión. Moneda: esmeraldas (es una ciudad de aldeanos). Cada oferta pide un rango
 * mínimo de reputación; las que el jugador no alcanza no aparecen (el comerciante le dice qué rango hace falta).
 * Los mapas del cartógrafo se crean aparte ({@link BastionMerchantEntity}) porque buscan la estructura.
 */
public final class BastionTrades {

    public record Entry(Rank min, Supplier<MerchantOffer> offer) {}

    private BastionTrades() {}

    private static ItemStack s(Item item, int n) {
        return new ItemStack(item, n);
    }

    private static ItemStack em(int n) {
        return new ItemStack(Items.EMERALD, n);
    }

    /** El jugador vende {@code give} y recibe esmeraldas. */
    private static Entry buys(Rank r, Supplier<ItemStack> give, int emeralds, int uses) {
        return new Entry(r, () -> new MerchantOffer(give.get(), em(emeralds), uses, 2, 0.0F));
    }

    /** El jugador compra {@code get} pagando esmeraldas (y opcionalmente otro objeto). */
    private static Entry sells(Rank r, int emeralds, Supplier<ItemStack> extra, Supplier<ItemStack> get, int uses) {
        return new Entry(r, () -> {
            ItemStack x = extra == null ? ItemStack.EMPTY : extra.get();
            return x.isEmpty() ? new MerchantOffer(em(emeralds), get.get(), uses, 4, 0.0F)
                    : new MerchantOffer(em(emeralds), x, get.get(), uses, 6, 0.0F);
        });
    }

    private static Entry sells(Rank r, int emeralds, Supplier<ItemStack> get, int uses) {
        return sells(r, emeralds, null, get, uses);
    }

    private static ItemStack potion(net.minecraft.world.item.alchemy.Potion p, Item kind) {
        return PotionUtils.setPotion(new ItemStack(kind), p);
    }

    public static List<Entry> forRole(BastionMerchantEntity.Role role) {
        List<Entry> o = new ArrayList<>();
        Rank U = Rank.REPUDIATED, A = Rank.ALLY, P = Rank.PROTECTOR, H = Rank.HERO;   // U: para todos
        switch (role) {
            case ARMORER -> {                                       // Armero: munición y armas
                o.add(buys(U, () -> s(ModItems.SCRAP_METAL.get(), 16), 1, 16));
                o.add(buys(U, () -> s(Items.GUNPOWDER, 8), 1, 12));
                o.add(sells(U, 1, () -> s(ModItems.STANDARD_ROUND.get(), 10), 12));
                o.add(sells(U, 2, () -> s(ModItems.SHOTGUN_SHELL.get(), 8), 10));
                o.add(sells(A, 2, () -> s(ModItems.RIFLE_ROUND.get(), 8), 10));
                o.add(sells(A, 3, () -> s(ModItems.GRENADE.get(), 2), 6));
                o.add(sells(A, 4, () -> s(ModItems.KINETIC_ROUND.get(), 8), 6));
                o.add(sells(P, 6, () -> s(ModItems.GUIDED_ROUND.get(), 1), 4));
                o.add(sells(P, 8, () -> s(ModItems.SEEKER_RIFLE_ROUND.get(), 1), 3));
                o.add(sells(P, 12, () -> s(ModItems.MODULE_EXTENDED_MAG.get(), 1), 1));
                o.add(sells(H, 24, () -> s(ModItems.SEEKER_ROCKET.get(), 2), 2));
                o.add(sells(H, 32, () -> s(ModItems.MODULE_SEEKER.get(), 1), 1));
            }
            case ENGINEER -> {                                      // Ingeniero: piezas y equipo
                o.add(buys(U, () -> s(Items.COPPER_INGOT, 10), 1, 16));
                o.add(buys(U, () -> s(Items.REDSTONE, 12), 1, 12));
                o.add(sells(U, 2, () -> s(Items.IRON_INGOT, 3), 12));
                o.add(sells(U, 4, () -> s(ModItems.PIEZO_TRANSDUCER.get(), 1), 4));
                o.add(sells(A, 6, () -> s(ModItems.CRUDE_KINETIC_COUPLER.get(), 1), 4));
                o.add(sells(A, 6, () -> s(ModItems.FIRING_MECHANISM.get(), 1), 3));
                o.add(sells(P, 10, () -> s(ModItems.KINETIC_SERVO.get(), 1), 3));
                o.add(sells(P, 12, () -> s(ModItems.PRECISION_MECHANISM.get(), 1), 2));
                o.add(sells(H, 24, () -> s(ModItems.CORE_PROCESSOR.get(), 1), 1));
                o.add(sells(H, 30, () -> s(ModItems.DASH_THRUSTER.get(), 1), 1));
            }
            case MEDIC -> {                                         // Médico: curación y comida
                o.add(buys(U, () -> s(Items.WHEAT, 20), 1, 16));
                o.add(buys(U, () -> s(Items.ROTTEN_FLESH, 24), 1, 12));
                o.add(sells(U, 1, () -> s(Items.BREAD, 4), 16));
                o.add(sells(U, 2, () -> s(Items.COOKED_BEEF, 4), 12));
                o.add(sells(A, 3, () -> potion(Potions.HEALING, Items.POTION), 4));
                o.add(sells(A, 4, () -> potion(Potions.REGENERATION, Items.POTION), 3));
                o.add(sells(P, 5, () -> potion(Potions.STRONG_HEALING, Items.SPLASH_POTION), 4));
                o.add(sells(P, 8, () -> s(Items.GOLDEN_APPLE, 1), 3));
                o.add(sells(H, 20, () -> s(Items.TOTEM_OF_UNDYING, 1), 1));
            }
            case CARTOGRAPHER -> {                                  // Cartógrafo: papel y brújulas (los mapas van aparte)
                o.add(buys(U, () -> s(Items.PAPER, 24), 1, 12));
                o.add(sells(U, 2, () -> s(Items.COMPASS, 1), 4));
                o.add(sells(U, 1, () -> s(Items.MAP, 1), 8));
                o.add(sells(A, 4, () -> s(Items.SPYGLASS, 1), 2));
            }
        }
        return o;
    }
}
