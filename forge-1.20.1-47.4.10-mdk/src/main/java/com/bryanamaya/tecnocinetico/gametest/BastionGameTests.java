package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.bastion.BastionGuardEntity;
import com.bryanamaya.tecnocinetico.entity.bastion.BastionMerchantEntity;
import com.bryanamaya.tecnocinetico.entity.bastion.BastionTrades;
import com.bryanamaya.tecnocinetico.lore.BastionReputation;
import com.bryanamaya.tecnocinetico.lore.BastionReputation.Rank;
import com.bryanamaya.tecnocinetico.lore.CapatazVoice;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Reputación con los Bastiones: rangos, precios y ofertas por rango, contratar guardias y lo que la baja. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class BastionGameTests {

    private static Player player(GameTestHelper h) {
        return new Player(h.getLevel(), h.absolutePos(BlockPos.ZERO), 0,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "constructor")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
    }

    private static void setRep(Player p, int rep) {
        CapatazVoice.data(p).putInt(BastionReputation.REP, rep);
    }

    @GameTest(template = "empty")
    public static void bastionRanksAndPrices(GameTestHelper h) {
        h.assertTrue(Rank.of(-10) == Rank.REPUDIATED && Rank.of(-1) == Rank.SUSPECT && Rank.of(0) == Rank.UNKNOWN
                && Rank.of(3) == Rank.ALLY && Rank.of(10) == Rank.PROTECTOR && Rank.of(25) == Rank.HERO, "Rangos mal ordenados");
        h.assertTrue(BastionReputation.priceFactor(25) < 0 && BastionReputation.priceFactor(-5) > 0 && BastionReputation.priceFactor(0) == 0,
                "La reputación no cambia los precios");

        BastionMerchantEntity m = h.spawn(ModEntities.BASTION_MERCHANT.get(), new BlockPos(2, 1, 2));
        m.setup(BastionMerchantEntity.Role.ARMORER, h.absolutePos(new BlockPos(2, 1, 2)));
        Player p = player(h);
        int all = BastionTrades.forRole(BastionMerchantEntity.Role.ARMORER).size();
        int locked = m.offersFor(p);
        int seen = m.getOffers().size();
        h.assertTrue(locked > 0 && seen + locked == all, "Un desconocido ve ofertas de rango: " + seen + "/" + all);
        setRep(p, -5);
        m.offersFor(p);
        int dear = m.getOffers().get(0).getCostA().getCount();
        setRep(p, 30);
        h.assertTrue(m.offersFor(p) == 0 && m.getOffers().size() == all, "Un Héroe no ve todo el catálogo");
        int cheap = m.getOffers().get(0).getCostA().getCount();
        h.assertTrue(dear > cheap, "La reputación no abarata ni encarece: " + dear + " vs " + cheap);
        m.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bastionGuardHiredByProtectorOnly(GameTestHelper h) {
        BastionGuardEntity g = h.spawn(ModEntities.BASTION_GUARD.get(), new BlockPos(2, 1, 2));
        g.setup(BastionGuardEntity.Kind.BLADE, h.absolutePos(new BlockPos(2, 1, 2)), 10);
        Player p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 32));
        g.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(g.owner() == null && p.getMainHandItem().getCount() == 32, "Un desconocido contrató a un guardia");
        setRep(p, BastionReputation.Rank.PROTECTOR.min);
        g.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getUUID().equals(g.owner()) && p.getMainHandItem().getCount() == 32 - BastionGuardEntity.HIRE_COST,
                "Un Protector no pudo contratar al guardia");
        h.assertFalse(g.canAttack(p), "El guardia contratado puede atacar a su dueño");
        g.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void killingVillagersCostsReputation(GameTestHelper h) {
        var killer = net.minecraftforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "verdugo"));
        var v = h.spawn(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        v.hurt(h.getLevel().damageSources().playerAttack(killer), 1000.0F);
        h.assertTrue(BastionReputation.get(killer) == BastionReputation.KILL_VILLAGER, "Matar un aldeano no bajó la reputación: "
                + BastionReputation.get(killer));
        BastionMerchantEntity m = h.spawn(ModEntities.BASTION_MERCHANT.get(), new BlockPos(4, 1, 4));
        m.hurt(h.getLevel().damageSources().playerAttack(killer), 1000.0F);
        h.assertTrue(BastionReputation.get(killer) == BastionReputation.KILL_VILLAGER + BastionReputation.KILL_BASTION,
                "Matar a alguien del Bastión no bajó la reputación");
        h.assertTrue(BastionReputation.rank(killer) == Rank.SUSPECT, "Rango tras matar: " + BastionReputation.rank(killer));
        h.succeed();
    }
}
