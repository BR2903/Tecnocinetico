package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity;
import com.bryanamaya.tecnocinetico.rules.BossChests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Los cofres de jefe no se abren, rompen, vuelan ni vacían con tolvas hasta que el jefe muere. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class BossChestGameTests {

    private static RandomizableContainerBlockEntity chest(GameTestHelper h, BlockPos p, String loot) {
        h.getLevel().setBlock(p, Blocks.CHEST.defaultBlockState(), 3);
        RandomizableContainerBlockEntity.setLootTable(h.getLevel(), h.getLevel().random, p, ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "chests/" + loot));
        return (RandomizableContainerBlockEntity) h.getLevel().getBlockEntity(p);
    }

    private static boolean denied(GameTestHelper h, BlockPos p) {
        return ForgeHooks.onRightClickBlock(h.makeMockPlayer(), InteractionHand.MAIN_HAND, p,
                new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)).isCanceled();
    }

    @GameTest(template = "empty", batch = "cofres_jefe")
    public static void bossChestLockedUntilDeath(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos c = h.absolutePos(new BlockPos(1, 30, 1)), p = c.east(2), q = c.west(2), hop = p.below();
        try {
            level.setBlock(c, ModBlocks.CORE_CONSOLE.get().defaultBlockState(), 3);
            var console = (CoreConsoleBlockEntity) level.getBlockEntity(c);
            console.configureGuardian("network_watcher", c.south(7));
            var box = chest(h, p, "relay_antenna");
            var other = chest(h, q, "ruined_building");
            h.assertTrue(BossChests.seal(box) && !BossChests.seal(other), "Solo se cierran los cofres de jefe");
            box.load(box.saveWithoutMetadata());                                 // aguanta guardar y cargar el mundo
            h.assertTrue(denied(h, p) && !denied(h, q), "El cofre del jefe se abre, o uno normal no");
            level.setBlock(hop, Blocks.HOPPER.defaultBlockState(), 3);
            var hopper = (HopperBlockEntity) level.getBlockEntity(hop);
            HopperBlockEntity.suckInItems(level, hopper);
            h.assertTrue(hopper.isEmpty(), "Una tolva vacía el cofre cerrado");
            var boom = new net.minecraft.world.level.Explosion(level, null, p.getX(), p.getY(), p.getZ(), 3, List.of(p, q));
            net.minecraftforge.event.ForgeEventFactory.onExplosionDetonate(level, boom, List.of(), 6);
            h.assertTrue(!boom.getToBlow().contains(p) && boom.getToBlow().contains(q), "Una explosión rompe el cofre cerrado");
            console.reset();
            h.assertTrue(denied(h, p), "Abandonar el combate abre el cofre");
            console.defeated();
            h.assertTrue(!denied(h, p), "El jefe murió y el cofre sigue cerrado");
            box.unpackLootTable(null);
            h.assertTrue(!box.isEmpty(), "El cofre se abrió vacío");
            // un sitio vencido antes de esta versión: el cofre se cierra al cargar, pero se abre al usarlo
            var late = chest(h, p, "relay_antenna");
            BossChests.seal(late);
            h.assertTrue(!denied(h, p) && late.saveWithoutMetadata().contains("LootTable"), "Un jefe ya vencido deja el cofre cerrado");
        } finally {
            for (BlockPos b : List.of(p, q, hop, c)) {
                if (level.getBlockEntity(b) instanceof net.minecraft.world.Clearable x) {
                    if (x instanceof RandomizableContainerBlockEntity r) {
                        r.setLootTable(null, 0);
                    }
                    x.clearContent();
                }
                level.removeBlock(b, false);
            }
        }
        h.succeed();
    }

    /** Sin consola en el sitio (instalaciones antiguas) el cofre no puede quedarse cerrado para siempre. */
    @GameTest(template = "empty", batch = "cofres_jefe_sin_consola")
    public static void bossChestWithoutConsoleOpens(GameTestHelper h) {
        BlockPos p = h.absolutePos(new BlockPos(1, 34, 1));
        var box = chest(h, p, "swarm_laboratory");
        h.assertTrue(BossChests.seal(box) && !denied(h, p), "Sin consola, el cofre se queda cerrado");
        box.setLootTable(null, 0);
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }
}
