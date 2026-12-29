package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.bryanamaya.tecnocinetico.end.NetworkBlocks;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.lore.CorralRescue;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;

/**
 * Corral del Capataz (40 x 40): la sala de comercio que la IA montó copiando a los Constructores. Nave de hormigón y
 * chapa con doce aldeanos en celdas de un bloque (barrotes a la altura de los pies, su puesto de trabajo en la pared del
 * fondo y un piloto rojo encima), una línea de "producción" de tolvas hasta el cofre de salida, dos terminales con los
 * registros del Capataz y una valla de barrotes con portón al oeste. La vigilan zombis y tiradores de Lote, dos
 * torretas en el portón y un dron.
 * <p>
 * Los aldeanos llevan la marca {@link CorralRescue#CORRAL}: los mobs de la IA no los atacan (son su "existencia") y,
 * si el jugador rompe los barrotes, el aldeano huye hacia los Bastiones y el jugador gana reputación (ver CorralRescue).
 */
public final class CapatazCorral {

    static final int S = 40;
    /** Hall: x 6..34, z 10..26 (paredes incluidas). */
    private static final int X0 = 6, X1 = 34, Z0 = 10, Z1 = 26, H = 7, MID = 18;
    public static final int[] CELLS = {9, 13, 17, 21, 25, 29};

    private CapatazCorral() {}

    static void build(WastelandSitePiece.Ctx c) {
        Block concrete = ModWorldBlocks.CONCRETE.get(), cracked = ModWorldBlocks.CRACKED_CONCRETE.get();
        Block sheet = ModWorldBlocks.RUSTED_METAL_SHEET.get(), beam = ModWorldBlocks.RUSTED_METAL_BEAM.get();
        Block grate = ModWorldBlocks.RUSTED_GRATE.get();

        // explanada de hormigón y aire encima
        for (int x = 0; x <= S; x++) {
            for (int z = 0; z <= S; z++) {
                c.foundation(x, z, Blocks.STONE);
                int r = c.roll(x, 0, z, 12);
                c.put(x, 0, z, r < 2 ? cracked : r < 3 ? ModWorldBlocks.RUBBLE.get() : concrete);
                c.fill(x, 1, z, x, 12, z, Blocks.AIR);
            }
        }

        // valla de barrotes con postes de hormigón; portón al oeste con franjas de peligro
        for (int i = 1; i < S; i++) {
            fence(c, i, 1);
            fence(c, i, S - 1);
            fence(c, 1, i);
            fence(c, S - 1, i);
        }
        for (int z = MID - 2; z <= MID + 2; z++) {
            c.fill(1, 1, z, 1, 3, z, Blocks.AIR);
            for (int x = 0; x <= 5; x++) {
                c.put(x, 0, z, (x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            }
        }
        for (int z : new int[]{MID - 3, MID + 3}) {
            c.fill(1, 1, z, 1, 5, z, beam);
        }
        c.fill(1, 5, MID - 2, 1, 5, MID + 2, beam);
        c.put(1, 6, MID, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));   // piloto del portón
        c.put(1, 7, MID, Blocks.REDSTONE_BLOCK);

        // nave: paredes de hormigón con zócalo de chapa, techo de chapa con lámparas encendidas
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                boolean wall = x == X0 || x == X1 || z == Z0 || z == Z1;
                c.put(x, 0, z, z == MID && x > X0 && x < X1 ? grate : Blocks.POLISHED_DEEPSLATE);
                if (wall) {
                    for (int y = 1; y <= H; y++) {
                        boolean pillar = (x - X0) % 7 == 0 && (z == Z0 || z == Z1) || (z - Z0) % 8 == 0 && (x == X0 || x == X1);
                        c.put(x, y, z, pillar ? beam : y == 1 ? sheet : c.roll(x, y, z, 9) == 0 ? cracked : concrete);
                    }
                }
                c.put(x, H + 1, z, sheet);
            }
        }
        for (int x = X0 + 4; x < X1; x += 6) {
            for (int z : new int[]{14, 22}) {
                c.put(x, H, z, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));
                c.put(x, H + 1, z, Blocks.REDSTONE_BLOCK);                          // las alimenta: siempre encendidas
            }
        }
        // ventanas altas con barrotes
        for (int x = X0 + 3; x < X1; x += 7) {
            c.put(x, 5, Z0, Blocks.IRON_BARS);
            c.put(x, 5, Z1, Blocks.IRON_BARS);
        }
        // puertas: oeste (al portón) y este
        for (int z = MID - 1; z <= MID + 1; z++) {
            c.fill(X0, 1, z, X0, 3, z, Blocks.AIR);
            c.fill(X1, 1, z, X1, 2, z, Blocks.AIR);
        }
        c.fill(X0, 4, MID - 1, X0, 4, MID + 1, Blocks.YELLOW_CONCRETE);

        // celdas: fila norte (fondo z = 11, celda 12, barrotes 13) y fila sur (fondo 25, celda 24, barrotes 23)
        VillagerProfession[] north = {VillagerProfession.LIBRARIAN, VillagerProfession.TOOLSMITH, VillagerProfession.ARMORER,
                VillagerProfession.CLERIC, VillagerProfession.WEAPONSMITH, VillagerProfession.CARTOGRAPHER};
        VillagerProfession[] south = {VillagerProfession.FARMER, VillagerProfession.FLETCHER, VillagerProfession.MASON,
                VillagerProfession.BUTCHER, VillagerProfession.LIBRARIAN, VillagerProfession.SHEPHERD};
        cellRow(c, 11, 1, north);
        cellRow(c, Z1 - 1, -1, south);

        // línea de producción: tolvas encadenadas por el pasillo hasta el cofre de salida
        for (int x = 11; x <= 28; x++) {
            if (x % 6 == 2) {
                c.put(x, 1, MID, Blocks.BARREL);                                     // estación de "empaquetado"
            } else {
                c.put(x, 1, MID, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
            }
        }
        c.container(29, 1, MID, Blocks.CHEST, "capataz_corral");
        c.container(31, 1, 12, Blocks.BARREL, "capataz_corral");
        c.put(30, 1, 12, Blocks.ANVIL);

        // terminales del Capataz: registro de la sala (este) y nota de inventario (junto a la puerta)
        c.put(32, 1, MID + 2, ModBlocks.NETWORK_TERMINAL.get().defaultBlockState()
                .setValue(NetworkBlocks.Facing.FACING, Direction.WEST).setValue(NetworkBlocks.Terminal.ENTRY, 8));
        c.put(8, 1, MID - 3, ModBlocks.NETWORK_TERMINAL.get().defaultBlockState()
                .setValue(NetworkBlocks.Facing.FACING, Direction.EAST).setValue(NetworkBlocks.Terminal.ENTRY, 9));

        // fuera: chatarra, contenedores y bidones
        for (int[] p : new int[][]{{5, 5}, {33, 4}, {35, 33}, {6, 34}, {20, 35}}) {
            c.put(p[0], 1, p[1], ModWorldBlocks.SCRAP_PILE.get());
            if (c.roll(p[0], 1, p[1], 2) == 0) {
                c.put(p[0] + 1, 1, p[1], ModWorldBlocks.SCRAP_PILE.get());
            }
        }
        container(c, 24, 31, sheet);
        container(c, 10, 31, sheet);
        c.container(13, 1, 32, Blocks.BARREL, "capataz_corral");

        guards(c);
    }

    private static void fence(WastelandSitePiece.Ctx c, int x, int z) {
        boolean post = (x + z) % 6 == 0;
        Block b = post ? ModWorldBlocks.CONCRETE.get() : Blocks.IRON_BARS;
        c.fill(x, 1, z, x, 3, z, b);
        if (post) {
            c.put(x, 4, z, ModWorldBlocks.CONCRETE_WALL.get());
        }
    }

    /** Seis celdas de un bloque. {@code back} = z de la pared del fondo; {@code dir} = hacia el pasillo. */
    private static void cellRow(WastelandSitePiece.Ctx c, int back, int dir, VillagerProfession[] jobs) {
        Block concrete = ModWorldBlocks.CONCRETE.get();
        int cell = back + dir, front = back + 2 * dir;
        for (int x = 8; x <= 30; x++) {                                             // bloque de celdas macizo
            c.fill(x, 1, Math.min(back, front), x, 4, Math.max(back, front), concrete);
        }
        for (int i = 0; i < CELLS.length; i++) {
            int x = CELLS[i];
            c.put(x, 1, back, workstation(jobs[i]));
            c.put(x, 1, cell, Blocks.AIR);
            c.put(x, 2, cell, Blocks.AIR);
            c.put(x, 1, front, Blocks.IRON_BARS);                                    // barrotes a los pies
            c.put(x, 2, front, Blocks.AIR);                                          // hueco para comerciar
            c.put(x, 3, front + dir, Blocks.REDSTONE_WALL_TORCH.defaultBlockState()
                    .setValue(RedstoneWallTorchBlock.FACING, dir > 0 ? Direction.SOUTH : Direction.NORTH));   // piloto rojo
            VillagerProfession job = jobs[i];
            c.spawn(EntityType.VILLAGER, x + 0.5, 1, cell + 0.5, v -> {
                // el cartógrafo, a nivel 1: el mapa del nivel 2 busca un monumento y daría un tirón al cargar el corral
                boolean maps = job == VillagerProfession.CARTOGRAPHER;
                v.setVillagerData(v.getVillagerData().setProfession(job).setLevel(maps ? 1 : 2));
                v.setVillagerXp(maps ? 1 : 10);
                v.getPersistentData().putBoolean(CorralRescue.CORRAL, true);
            });
        }
    }

    private static Block workstation(VillagerProfession job) {
        if (job == VillagerProfession.LIBRARIAN) return Blocks.LECTERN;
        if (job == VillagerProfession.TOOLSMITH) return Blocks.SMITHING_TABLE;
        if (job == VillagerProfession.ARMORER) return Blocks.BLAST_FURNACE;
        if (job == VillagerProfession.CLERIC) return Blocks.BREWING_STAND;
        if (job == VillagerProfession.WEAPONSMITH) return Blocks.GRINDSTONE;
        if (job == VillagerProfession.CARTOGRAPHER) return Blocks.CARTOGRAPHY_TABLE;
        if (job == VillagerProfession.FARMER) return Blocks.COMPOSTER;
        if (job == VillagerProfession.FLETCHER) return Blocks.FLETCHING_TABLE;
        if (job == VillagerProfession.MASON) return Blocks.STONECUTTER;
        if (job == VillagerProfession.BUTCHER) return Blocks.SMOKER;
        if (job == VillagerProfession.SHEPHERD) return Blocks.LOOM;
        return Blocks.BARREL;
    }

    /** Contenedor de transporte tumbado (5 x 3 x 3) con una puerta abierta. */
    private static void container(WastelandSitePiece.Ctx c, int x0, int z0, Block sheet) {
        for (int x = x0; x <= x0 + 4; x++) {
            for (int z = z0; z <= z0 + 2; z++) {
                c.fill(x, 1, z, x, 3, z, x == x0 || x == x0 + 4 || z == z0 || z == z0 + 2 ? sheet : Blocks.AIR);
                c.put(x, 3, z, sheet);
            }
        }
        c.fill(x0, 1, z0 + 1, x0, 2, z0 + 1, Blocks.AIR);
    }

    private static void guards(WastelandSitePiece.Ctx c) {
        net.minecraft.core.BlockPos home = c.pos(20, 1, MID);
        for (double[] p : new double[][]{{12.5, 16.5}, {27.5, 20.5}}) {
            c.spawn(ModEntities.CORRUPTED_BRAWLER.get(), p[0], 1, p[1], m -> m.restrictTo(home, 14));
        }
        for (double[] p : new double[][]{{20.5, 15.5}, {16.5, 20.5}}) {
            c.spawn(ModEntities.CORRUPTED.get(), p[0], 1, p[1], m -> m.restrictTo(home, 14));
        }
        for (double[] p : new double[][]{{9.5, 6.5}, {31.5, 30.5}}) {
            c.spawn(ModEntities.CORRUPTED_GUNNER.get(), p[0], 1, p[1], m -> m.restrictTo(home, 22));
        }
        c.spawn(ModEntities.SENTRY_TURRET.get(), 3.5, 1, MID - 4.5, m -> {});
        c.spawn(ModEntities.SENTRY_TURRET.get(), 3.5, 1, MID + 5.5, m -> {});
        c.spawn(ModEntities.DRONE.get(), 20.5, 10, 30.5, m -> {});
    }
}
