package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.lore.CapatazAdaptation;
import com.bryanamaya.tecnocinetico.lore.CapatazAdaptation.Style;
import com.bryanamaya.tecnocinetico.lore.CapatazVoice;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** El Espectador (vuela, se va sin su jugador) y la adaptación de los mobs de Lote al estilo del jugador. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class CapatazWatchGameTests {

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

    /** Sin su jugador conectado, el Espectador sube y desaparece (no se queda flotando para siempre). */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void spectatorLeavesWithoutItsPlayer(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos col = h.absolutePos(new BlockPos(1, 0, 1));
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, col.getX(), col.getZ());
        SpectatorEntity s = ModEntities.SPECTATOR.get().create(level);
        s.watch(java.util.UUID.randomUUID());
        s.moveTo(col.getX() + 0.5, top + 3, col.getZ() + 0.5, 0, 0);
        level.addFreshEntity(s);
        double y0 = s.getY();
        h.runAfterDelay(20, () -> h.assertTrue(s.isLeaving() && s.getY() > y0 && s.isNoGravity(), "El Espectador no se va sin su jugador"));
        h.runAfterDelay(120, () -> {
            h.assertTrue(s.isRemoved(), "El Espectador sigue ahí tras irse");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void loteAdaptsToPlayerStyle(GameTestHelper h) {
        Player gunner = player(h), brawler = player(h);
        CapatazVoice.data(gunner).putInt(Style.RANGED.key, Style.RANGED.level2);
        CapatazVoice.data(gunner).putInt(Style.MELEE.key, 5);
        CapatazVoice.data(brawler).putInt(Style.MELEE.key, Style.MELEE.level1);
        CapatazVoice.data(brawler).putInt(Style.RANGED.key, 500);                  // dispara mucho más: lo cuerpo a cuerpo es minoría
        h.assertTrue(CapatazAdaptation.level(gunner, Style.RANGED) == 2 && CapatazAdaptation.level(gunner, Style.MELEE) == 0,
                "Niveles mal calculados para el tirador");
        h.assertTrue(CapatazAdaptation.level(brawler, Style.MELEE) == 0, "Un estilo minoritario no debería adaptarse");

        var zombie = h.spawn(ModEntities.CORRUPTED.get(), new BlockPos(2, 1, 2));
        double armor = zombie.getAttributeValue(Attributes.ARMOR);
        CapatazAdaptation.apply(zombie, gunner);
        h.assertTrue(zombie.getAttributeValue(Attributes.ARMOR) >= armor + 6
                        && zombie.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SCRAP_HELMET.get()),
                "El Lote no se blindó contra el tirador");
        zombie.discard();
        h.succeed();
    }
}
