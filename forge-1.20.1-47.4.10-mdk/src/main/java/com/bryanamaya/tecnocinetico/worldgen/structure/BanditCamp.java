package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.bandit.BanditEntity.Role;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Fortín de Saqueadores (43 x 43): muralla de chapa oxidada con postes y púas, portón al sur con un coche volcado de
 * barricada, cuatro torres de vigilancia con francotiradores, la chabola del Cabecilla al norte con su alijo, tiendas,
 * hoguera con bancos, montones de chatarra y barriles de botín. Lo defienden 7 saqueadores, 2 francotiradores y el
 * Cabecilla, todos atados al campamento.
 */
final class BanditCamp {

    private static final int S = 43, GATE = 21;

    private BanditCamp() {}

    static void build(WastelandSitePiece.Ctx c) {
        Block sheet = ModWorldBlocks.RUSTED_METAL_SHEET.get(), beam = ModWorldBlocks.RUSTED_METAL_BEAM.get();
        Block planks = ModWorldBlocks.DEAD_PLANKS.get(), log = ModWorldBlocks.DEAD_LOG.get();

        // terreno: suelo pisado y aire encima (cimientos donde el terreno baja)
        for (int x = 0; x <= S; x++) {
            for (int z = 0; z <= S; z++) {
                c.foundation(x, z, Blocks.DIRT);
                int r = c.roll(x, 0, z, 10);
                Block ground = r < 5 ? Blocks.COARSE_DIRT : r < 7 ? Blocks.DIRT_PATH : r < 9 ? Blocks.GRAVEL : Blocks.PACKED_MUD;
                c.put(x, 0, z, ground);
                c.fill(x, 1, z, x, 14, z, Blocks.AIR);
            }
        }

        // muralla con postes cada 5, púas arriba y algún boquete; portón al sur
        for (int i = 1; i < S; i++) {
            wallColumn(c, i, 1, sheet, beam);
            wallColumn(c, i, S - 1, sheet, beam);
            wallColumn(c, 1, i, sheet, beam);
            wallColumn(c, S - 1, i, sheet, beam);
        }
        for (int x = GATE - 2; x <= GATE + 2; x++) {
            c.fill(x, 1, S - 1, x, 4, S - 1, Blocks.AIR);
        }
        for (int x : new int[]{GATE - 3, GATE + 3}) {
            c.fill(x, 1, S - 1, x, 6, S - 1, beam);
            c.put(x, 7, S - 1, Blocks.LANTERN.defaultBlockState());
            c.put(x, 5, S, Blocks.CHAIN);
            c.put(x, 4, S, Blocks.SKELETON_SKULL);                              // aviso a quien llega
        }
        c.fill(GATE - 3, 6, S - 1, GATE + 3, 6, S - 1, beam);                 // dintel
        car(c, GATE - 5, S - 6);                                               // coche volcado de barricada

        // torres en las esquinas (las del noroeste y sureste con francotirador)
        tower(c, 2, 2, Direction.SOUTH, true);
        tower(c, S - 6, 2, Direction.SOUTH, false);
        tower(c, 2, S - 6, Direction.NORTH, false);
        tower(c, S - 6, S - 6, Direction.NORTH, true);

        shack(c, planks, sheet, log);

        // tiendas
        tent(c, 7, 20, Blocks.BROWN_WOOL, "bandit_camp");
        tent(c, 31, 20, Blocks.RED_WOOL, "bandit_camp");
        tent(c, 8, 30, Blocks.GREEN_WOOL, null);
        tent(c, 30, 30, Blocks.BROWN_WOOL, "bandit_camp");

        // hoguera con bancos de tronco
        int fx = 21, fz = 25;
        c.put(fx, 1, fz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        for (int[] b : new int[][]{{-3, -1}, {-3, 0}, {-3, 1}, {3, -1}, {3, 0}, {3, 1}}) {
            c.put(fx + b[0], 1, fz + b[1], log.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        c.put(fx, 1, fz + 3, log.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        c.put(fx - 1, 1, fz + 3, log.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));

        // botín suelto, chatarra y mesa de armas improvisada
        c.container(12, 1, 13, Blocks.BARREL, "bandit_camp");
        c.container(33, 1, 37, Blocks.BARREL, "bandit_camp");
        c.put(13, 1, 13, Blocks.BARREL);
        c.put(32, 1, 37, Blocks.BARREL);
        c.put(33, 2, 37, Blocks.BARREL);
        c.put(26, 1, 33, Blocks.SMITHING_TABLE);
        c.put(27, 1, 33, Blocks.GRINDSTONE);
        c.put(28, 1, 33, Blocks.CRAFTING_TABLE);
        for (int[] p : new int[][]{{5, 12}, {6, 12}, {5, 13}, {36, 14}, {37, 14}, {14, 37}, {15, 37}, {15, 36}, {36, 27}}) {
            c.put(p[0], 1, p[1], ModWorldBlocks.SCRAP_PILE.get());
        }
        for (int[] p : new int[][]{{12, 24}, {29, 13}, {16, 33}, {35, 23}}) {   // postes con farol
            c.fill(p[0], 1, p[1], p[0], 3, p[1], Blocks.OAK_FENCE);
            c.put(p[0], 4, p[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }

        // defensores: atados al centro del campamento
        BlockPos home = c.pos(S / 2, 1, S / 2);
        Role[] yard = {Role.RAIDER, Role.GUNNER, Role.GUNNER, Role.RAIDER, Role.GUNNER, Role.RAIDER, Role.GUNNER};
        int[][] spots = {{14, 19}, {28, 19}, {18, 28}, {25, 29}, {6, 36}, {36, 33}, {21, 35}};
        for (int i = 0; i < yard.length; i++) {
            Role role = yard[i];
            c.spawn(ModEntities.BANDIT.get(), spots[i][0] + 0.5, 1, spots[i][1] + 0.5, b -> {
                b.setRole(role);
                b.setHome(home, 22);
            });
        }
        c.spawn(ModEntities.BANDIT_CHIEF.get(), 21.5, 1, 17.5, b -> b.setHome(home, 18));
    }

    private static void wallColumn(WastelandSitePiece.Ctx c, int x, int z, Block sheet, Block beam) {
        boolean post = (x + z) % 5 == 0;
        int r = c.roll(x, 3, z, 23);
        int top = r == 0 ? 1 : r == 1 ? 2 : 3;                                // boquetes a trozos
        for (int y = 1; y <= top; y++) {
            c.put(x, y, z, post ? beam : c.roll(x, y, z, 9) == 0 ? ModWorldBlocks.RUSTED_GRATE.get() : sheet);
        }
        if (post && top == 3) {
            c.put(x, 4, z, beam);
            c.put(x, 5, z, Blocks.IRON_BARS);                                  // púa
        } else if (top == 3 && c.roll(x, 4, z, 3) == 0) {
            c.put(x, 4, z, Blocks.IRON_BARS);
        }
    }

    /** Torre de 4 x 4 con patas de tronco, plataforma a 6, parapeto de chapa, techo de chapa y escalera por dentro. */
    private static void tower(WastelandSitePiece.Ctx c, int x0, int z0, Direction ladderFacing, boolean sniper) {
        Block log = ModWorldBlocks.DEAD_LOG.get(), sheet = ModWorldBlocks.RUSTED_METAL_SHEET.get();
        for (int[] leg : new int[][]{{0, 0}, {3, 0}, {0, 3}, {3, 3}}) {
            c.fill(x0 + leg[0], 1, z0 + leg[1], x0 + leg[0], 9, z0 + leg[1], log);
        }
        c.fill(x0, 6, z0, x0 + 3, 6, z0 + 3, ModWorldBlocks.DEAD_PLANKS.get());
        for (int i = 0; i <= 3; i++) {
            for (int[] e : new int[][]{{i, 0}, {i, 3}, {0, i}, {3, i}}) {
                if (c.get(x0 + e[0], 7, z0 + e[1]).isAir()) {
                    c.put(x0 + e[0], 7, z0 + e[1], (i == 1 || i == 2) ? Blocks.IRON_BARS : sheet);
                }
            }
        }
        c.fill(x0, 10, z0, x0 + 3, 10, z0 + 3, sheet);
        // escalera: hueco en la plataforma junto a una pata
        int lx = x0 + 1, lz = ladderFacing == Direction.SOUTH ? z0 + 1 : z0 + 2;
        c.put(lx, 6, lz, Blocks.AIR);
        int wallZ = ladderFacing == Direction.SOUTH ? lz - 1 : lz + 1;
        c.fill(lx, 1, wallZ, lx, 5, wallZ, ModWorldBlocks.DEAD_PLANKS.get());
        c.ladder(lx, 1, 6, lz, ladderFacing);
        if (sniper) {
            BlockPos post = c.pos(x0 + 2, 7, z0 + 2);
            c.spawn(ModEntities.BANDIT.get(), x0 + 2.5, 7, z0 + 2.5, b -> {
                b.setRole(Role.SNIPER);
                b.setHome(post, 1);
            });
        } else {
            c.container(x0 + 2, 7, z0 + 2, Blocks.BARREL, "bandit_camp");
        }
    }

    /** Chabola del Cabecilla (14 x 10): tablones remendados con chapa, tejado a un agua, alijo y trastos. */
    private static void shack(WastelandSitePiece.Ctx c, Block planks, Block sheet, Block log) {
        int x0 = 14, x1 = 28, z0 = 4, z1 = 13;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                c.put(x, 0, z, planks);
                if (edge) {
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    for (int y = 1; y <= 4; y++) {
                        Block b = corner ? log : c.roll(x, y, z, 5) == 0 ? sheet : planks;
                        if (y == 2 && !corner && (x - x0) % 4 == 2 && z != z1) {
                            b = Blocks.IRON_BARS;                                // ventanas con rejas
                        }
                        c.put(x, y, z, b);
                    }
                }
                c.put(x, 5 + (z1 - z) / 5, z, sheet);                          // tejado inclinado
            }
        }
        for (int y = 1; y <= 3; y++) {                                         // puerta al sur
            c.put(21, y, z1, Blocks.AIR);
            c.put(22, y, z1, Blocks.AIR);
        }
        c.put(20, 4, z1 + 1, Blocks.LANTERN);
        c.put(23, 4, z1 + 1, Blocks.LANTERN);
        // dentro: alijo del Cabecilla, catre, mesa con mapas, armero
        c.container(16, 1, 5, Blocks.CHEST, "bandit_chief");
        c.container(27, 1, 5, Blocks.BARREL, "bandit_camp");
        c.put(26, 1, 5, Blocks.BARREL);
        c.put(16, 1, 9, Blocks.RED_WOOL);
        c.put(16, 1, 10, Blocks.RED_WOOL);
        c.put(16, 1, 11, Blocks.BROWN_CARPET);
        c.put(21, 1, 7, Blocks.CARTOGRAPHY_TABLE);
        c.put(22, 1, 7, ModWorldBlocks.DEAD_PLANKS.get());
        c.put(22, 2, 7, Blocks.LANTERN);
        c.put(20, 1, 7, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        c.put(27, 1, 9, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, SlabType.TOP));
        c.put(27, 2, 9, Blocks.SKELETON_SKULL);
        c.put(25, 1, 12, ModWorldBlocks.SCRAP_PILE.get());
        c.put(18, 4, 8, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        c.put(24, 4, 8, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Tienda en A de 5 x 5 (abierta por delante y por detrás). */
    private static void tent(WastelandSitePiece.Ctx c, int x0, int z0, Block wool, String loot) {
        for (int z = z0; z < z0 + 5; z++) {
            c.put(x0, 1, z, wool);
            c.put(x0 + 4, 1, z, wool);
            c.put(x0 + 1, 2, z, wool);
            c.put(x0 + 3, 2, z, wool);
            c.put(x0 + 2, 3, z, wool);
            c.put(x0 + 2, 0, z, Blocks.BROWN_CARPET);
        }
        c.put(x0 + 1, 1, z0 + 3, Blocks.BROWN_WOOL);                           // petate
        if (loot != null) {
            c.container(x0 + 3, 1, z0 + 3, Blocks.BARREL, loot);
        }
        c.put(x0 + 2, 1, z0 + 4, Blocks.AIR);
    }

    /** Coche volcado: carrocería de hormigón negro, ventanas de reja y capó de chapa. */
    private static void car(WastelandSitePiece.Ctx c, int x0, int z0) {
        Block body = Blocks.BLACK_CONCRETE, rust = ModWorldBlocks.RUSTED_METAL_SHEET.get();
        c.fill(x0, 1, z0, x0 + 4, 1, z0 + 2, body);
        c.fill(x0 + 1, 2, z0, x0 + 3, 2, z0 + 2, Blocks.IRON_BARS);
        c.put(x0 + 2, 2, z0 + 1, body);
        c.fill(x0 + 1, 3, z0, x0 + 3, 3, z0 + 2, body);
        c.fill(x0 + 4, 2, z0, x0 + 4, 2, z0 + 2, rust);
        c.put(x0, 2, z0 + 1, rust);
        c.put(x0 - 1, 1, z0, Blocks.COAL_BLOCK);                                // ruedas
        c.put(x0 - 1, 1, z0 + 2, Blocks.COAL_BLOCK);
    }
}
