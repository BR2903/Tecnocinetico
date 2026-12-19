package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.lore.CapatazVoice;
import com.bryanamaya.tecnocinetico.lore.CorralRescue;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Corral del Capataz: liberar a un aldeano da reputación con los Bastiones, y esa reputación abarata los tratos. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class CorralGameTests {

    @GameTest(template = "empty")
    public static void freeingVillagerGivesReputation(GameTestHelper h) {
        Player p = new Player(h.getLevel(), h.absolutePos(BlockPos.ZERO), 0,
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
        var v = h.spawn(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        v.getPersistentData().putBoolean(CorralRescue.CORRAL, true);
        CorralRescue.free(p, v);
        h.assertTrue(CorralRescue.reputation(p) == 1 && CapatazVoice.count(p, CorralRescue.FREED) == 1,
                "Liberar no sumó reputación");
        h.assertTrue(!v.getPersistentData().getBoolean(CorralRescue.CORRAL) && v.getPersistentData().contains(CorralRescue.FLEEING),
                "El aldeano liberado no huye");
        h.assertTrue(CapatazVoice.said(p, CapatazVoice.Note.FREED) || CapatazVoice.pending(p, CapatazVoice.Note.FREED),
                "El Capataz no tomó nota");

        // otro aldeano cualquiera: al abrir el comercio, los Bastiones "hablan bien" del jugador
        var trader = h.spawn(EntityType.VILLAGER, new BlockPos(5, 1, 5));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(
                p, net.minecraft.world.InteractionHand.MAIN_HAND, trader));
        h.assertTrue(trader.getGossips().getReputation(p.getUUID(), g -> g == GossipType.MINOR_POSITIVE) > 0,
                "La reputación con los Bastiones no mejora los tratos");
        v.discard();
        trader.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void loteIgnoresPennedVillagers(GameTestHelper h) {
        BlockPos cell = new BlockPos(2, 1, 2);
        for (BlockPos side : new BlockPos[]{cell.north(), cell.south(), cell.east(), cell.west()}) {
            h.setBlock(side, Blocks.IRON_BARS);
        }
        var v = h.spawn(EntityType.VILLAGER, cell);
        v.getPersistentData().putBoolean(CorralRescue.CORRAL, true);
        var zombie = h.spawn(com.bryanamaya.tecnocinetico.entity.ModEntities.CORRUPTED.get(), new BlockPos(5, 1, 2));
        zombie.setTarget(v);
        h.assertTrue(zombie.getTarget() != v, "Un mob de Lote apunta a un aldeano del corral");
        h.assertTrue(CapatazVoice.confined(v), "Los barrotes no cuentan como celda");
        h.succeed();
    }
}
