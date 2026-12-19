package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.lore.CapatazVoice;
import com.bryanamaya.tecnocinetico.lore.CapatazVoice.Note;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** La voz del Capataz: una frase por observación, espaciadas, recordadas por jugador; y la detección de celdas. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class CapatazGameTests {

    private static Player survivor(GameTestHelper h) {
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

    @GameTest(template = "empty")
    public static void capatazSpeaksOnceAndSpacesOut(GameTestHelper h) {
        Player p = survivor(h);
        CapatazVoice.observe(p, Note.NETHER);
        h.assertTrue(CapatazVoice.said(p, Note.NETHER), "La primera observación no se dijo");
        CapatazVoice.observe(p, Note.REACTOR);
        h.assertTrue(!CapatazVoice.said(p, Note.REACTOR) && CapatazVoice.pending(p, Note.REACTOR),
                "La segunda frase debía esperar (una cada 5 minutos)");
        CapatazVoice.observe(p, Note.NETHER);
        CapatazVoice.observe(p, Note.REACTOR);
        h.assertTrue(CapatazVoice.data(p).getList("Pending", 8).size() == 1, "Una observación se repitió");
        CapatazVoice.data(p).putLong("LastSpoke", p.level().getGameTime() - 6001);   // pasan 5 minutos
        CapatazVoice.observe(p, Note.BOSS);
        h.assertTrue(CapatazVoice.said(p, Note.REACTOR) && !CapatazVoice.said(p, Note.BOSS),
                "Tras la espera debía decir la pendiente, en orden");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void capatazSpotsConfinedVillagers(GameTestHelper h) {
        BlockPos cell = new BlockPos(2, 1, 2), open = new BlockPos(5, 1, 5);
        for (BlockPos side : new BlockPos[]{cell.north(), cell.south(), cell.east(), cell.west()}) {
            h.setBlock(side, Blocks.STONE);
        }
        var caged = h.spawn(EntityType.VILLAGER, cell);
        var free = h.spawn(EntityType.VILLAGER, open);
        caged.setNoAi(true);
        free.setNoAi(true);
        h.assertTrue(CapatazVoice.confined(caged), "No detectó al aldeano en la celda");
        h.assertTrue(!CapatazVoice.confined(free), "Tomó por encerrado a un aldeano libre");
        h.succeed();
    }
}
