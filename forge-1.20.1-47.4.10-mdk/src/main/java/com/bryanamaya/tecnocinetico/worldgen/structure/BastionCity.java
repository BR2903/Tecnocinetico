package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.bastion.BastionGuardEntity;
import com.bryanamaya.tecnocinetico.entity.bastion.BastionMerchantEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Bastión (63 x 63): ciudad de aldeanos libres. Muralla de piedra y hormigón remendada con chapa, almenas y paseo de
 * ronda; cuatro torres en las esquinas y dos en el portón (sur) con ballesteros; plaza con pozo y campana; mercado con
 * los cuatro comerciantes del Bastión (armero, ingeniero, médico, cartógrafo) en puestos con toldo verde; la Casa del
 * Consejo al norte; seis casas con cama y aldeanos; dos campos de trigo y una herrería junto al portón. Guardias con
 * machete patrullan las calles. Aquí "llegan" los aldeanos que se liberan de los Corrales del Capataz.
 */
final class BastionCity {

    static final int S = 63, MID = 31;
    private static final int WALL_H = 6, TOWER_H = 10;

    private BastionCity() {}

    static void build(WastelandSitePiece.Ctx c) {
        Block stone = Blocks.STONE_BRICKS, mossy = Blocks.MOSSY_STONE_BRICKS, cracked = Blocks.CRACKED_STONE_BRICKS;
        Block concrete = ModWorldBlocks.CONCRETE.get(), sheet = ModWorldBlocks.RUSTED_METAL_SHEET.get();

        // terreno: tierra pisada (sin hierba ni tierra normal: así la jungla no planta árboles dentro), caminos de grava
        // y la plaza empedrada
        for (int x = 0; x <= S; x++) {
            for (int z = 0; z <= S; z++) {
                c.foundation(x, z, Blocks.PACKED_MUD);
                boolean street = Math.abs(x - MID) <= 1 || Math.abs(z - MID) <= 1;
                boolean plaza = Math.abs(x - MID) <= 6 && Math.abs(z - MID) <= 6;
                int r = c.roll(x, 0, z, 10);
                Block g = plaza ? (r < 7 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE)
                        : street ? (r < 6 ? Blocks.DIRT_PATH : Blocks.COBBLESTONE)
                        : (r < 5 ? Blocks.DIRT_PATH : r < 8 ? Blocks.PACKED_MUD : Blocks.ANDESITE);
                c.put(x, 0, z, g);
                c.fill(x, 1, z, x, 14, z, Blocks.AIR);
            }
        }

        // muralla (2 de grueso) con remiendos de chapa y hormigón, almenas y paseo de ronda
        for (int i = 2; i <= S - 2; i++) {
            for (int[] p : new int[][]{{i, 2}, {i, S - 2}, {2, i}, {S - 2, i}}) {
                wallColumn(c, p[0], p[1], stone, mossy, cracked, concrete, sheet);
            }
            for (int[] p : new int[][]{{i, 3}, {i, S - 3}, {3, i}, {S - 3, i}}) {
                if (p[0] >= 3 && p[0] <= S - 3 && p[1] >= 3 && p[1] <= S - 3) {
                    c.fill(p[0], 1, p[1], p[0], WALL_H - 1, p[1], stone);
                    c.put(p[0], WALL_H, p[1], Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
        // portón sur
        for (int x = MID - 2; x <= MID + 2; x++) {
            c.fill(x, 1, S - 3, x, 4, S - 2, Blocks.AIR);
            c.put(x, 0, S - 2, Blocks.DIRT_PATH);
            c.put(x, 0, S - 3, Blocks.DIRT_PATH);
            for (int z = S - 1; z <= S; z++) {
                c.put(x, 0, z, Blocks.DIRT_PATH);
            }
        }
        c.fill(MID - 2, 5, S - 2, MID + 2, 5, S - 2, Blocks.SPRUCE_PLANKS);
        // puerta trasera (norte), estrecha
        c.fill(MID, 1, 2, MID, 2, 3, Blocks.AIR);
        door(c, MID, 1, 2, Direction.NORTH, Blocks.SPRUCE_DOOR);

        // torres: esquinas y a los lados del portón
        int t = S - 6;
        tower(c, 0, 0);
        tower(c, t, 0);
        tower(c, 0, t);
        tower(c, t, t);
        tower(c, MID - 9, S - 5);
        tower(c, MID + 3, S - 5);

        plaza(c);
        stall(c, MID - 9, MID - 9, BastionMerchantEntity.Role.ARMORER, Blocks.SMITHING_TABLE);
        stall(c, MID + 7, MID - 9, BastionMerchantEntity.Role.ENGINEER, Blocks.CRAFTING_TABLE);
        stall(c, MID - 9, MID + 7, BastionMerchantEntity.Role.MEDIC, Blocks.BREWING_STAND);
        stall(c, MID + 7, MID + 7, BastionMerchantEntity.Role.CARTOGRAPHER, Blocks.CARTOGRAPHY_TABLE);
        council(c);
        int[][] houses = {{7, 10}, {7, 22}, {7, 38}, {49, 10}, {49, 22}, {49, 38}};
        for (int i = 0; i < houses.length; i++) {
            house(c, houses[i][0], houses[i][1], i);
        }
        field(c, 8, 49);
        field(c, 45, 49);
        smithy(c, MID + 6, S - 12);

        // patrulla de las calles
        BlockPos center = c.pos(MID, 1, MID);
        for (double[] p : new double[][]{{MID + 0.5, MID - 4.5}, {MID - 4.5, MID + 0.5}, {MID + 5.5, MID + 0.5}, {MID + 0.5, S - 8.5}}) {
            c.spawn(ModEntities.BASTION_GUARD.get(), p[0], 1, p[1], g -> g.setup(BastionGuardEntity.Kind.BLADE, center, 26));
        }
    }

    private static void wallColumn(WastelandSitePiece.Ctx c, int x, int z, Block stone, Block mossy, Block cracked, Block concrete, Block sheet) {
        for (int y = 1; y <= WALL_H; y++) {
            int r = c.roll(x, y, z, 20);
            c.put(x, y, z, r < 2 ? sheet : r < 4 ? concrete : r < 6 ? mossy : r < 7 ? cracked : stone);
        }
        if ((x + z) % 2 == 0) {
            c.put(x, WALL_H + 1, z, stone);                                       // almena
        }
        if ((x + z) % 12 == 0) {
            c.put(x, WALL_H + 1, z, Blocks.LANTERN.defaultBlockState());
        }
    }

    private static void tower(WastelandSitePiece.Ctx c, int x0, int z0) {
        for (int x = x0; x <= x0 + 6; x++) {
            for (int z = z0; z <= z0 + 6; z++) {
                boolean edge = x == x0 || x == x0 + 6 || z == z0 || z == z0 + 6;
                boolean corner = (x == x0 || x == x0 + 6) && (z == z0 || z == z0 + 6);
                for (int y = 1; y < TOWER_H; y++) {
                    c.put(x, y, z, edge ? (corner ? Blocks.SPRUCE_LOG : y % 4 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS) : Blocks.AIR);
                }
                c.put(x, TOWER_H, z, Blocks.SPRUCE_PLANKS);
                if (edge) {
                    c.put(x, TOWER_H + 1, z, corner ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.SPRUCE_FENCE.defaultBlockState());
                }
                if (corner) {
                    c.put(x, TOWER_H + 2, z, Blocks.LANTERN.defaultBlockState());
                }
            }
        }
        // saeteras, escalera interior hasta la plataforma (trampilla) y la entrada a pie de calle, hacia dentro
        c.put(x0 + 3, 6, z0, Blocks.AIR);
        c.put(x0 + 3, 6, z0 + 6, Blocks.AIR);
        c.put(x0, 6, z0 + 3, Blocks.AIR);
        c.put(x0 + 6, 6, z0 + 3, Blocks.AIR);
        c.ladder(x0 + 1, 1, TOWER_H - 1, z0 + 1, Direction.SOUTH);
        c.put(x0 + 1, TOWER_H, z0 + 1, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        boolean gate = z0 >= S - 6 && x0 > 6 && x0 < S - 12;
        if (gate) {
            door(c, x0 + 3, 1, z0, Direction.NORTH, Blocks.SPRUCE_DOOR);           // torres del portón: por el norte
            banner(c, x0 + 3, 6, z0 + 5, Direction.SOUTH);
        } else {
            int ex = x0 < MID ? x0 + 6 : x0, ez = z0 < MID ? z0 + 5 : z0 + 1;
            door(c, ex, 1, ez, x0 < MID ? Direction.EAST : Direction.WEST, Blocks.SPRUCE_DOOR);
        }
        BlockPos post = c.pos(x0 + 3, TOWER_H + 1, z0 + 3);
        c.spawn(ModEntities.BASTION_GUARD.get(), x0 + 3.5, TOWER_H + 1, z0 + 3.5, g -> g.setup(BastionGuardEntity.Kind.CROSSBOW, post, 2));
    }

    private static void plaza(WastelandSitePiece.Ctx c) {
        // pozo con tejadillo
        for (int x = MID - 1; x <= MID + 1; x++) {
            for (int z = MID - 1; z <= MID + 1; z++) {
                boolean rim = x != MID || z != MID;
                c.put(x, 0, z, Blocks.COBBLESTONE);
                c.put(x, -1, z, Blocks.COBBLESTONE);
                if (rim) {
                    c.put(x, 1, z, Blocks.COBBLESTONE_WALL);
                } else {
                    c.put(x, 0, z, Blocks.WATER);
                    c.put(x, -1, z, Blocks.WATER);
                }
            }
        }
        for (int[] p : new int[][]{{MID - 1, MID - 1}, {MID + 1, MID - 1}, {MID - 1, MID + 1}, {MID + 1, MID + 1}}) {
            c.fill(p[0], 2, p[1], p[0], 3, p[1], Blocks.SPRUCE_FENCE);
        }
        c.fill(MID - 1, 4, MID - 1, MID + 1, 4, MID + 1, Blocks.SPRUCE_SLAB);
        c.put(MID, 3, MID, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // campana de alarma
        c.put(MID + 4, 1, MID - 4, Blocks.SPRUCE_FENCE);
        c.put(MID + 4, 2, MID - 4, Blocks.SPRUCE_FENCE);
        c.put(MID + 4, 3, MID - 4, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR)
                .setValue(BellBlock.FACING, Direction.SOUTH));
        // bancos
        for (int[] b : new int[][]{{MID - 5, MID + 3}, {MID - 5, MID + 4}, {MID + 5, MID + 3}, {MID + 5, MID + 4}}) {
            c.put(b[0], 1, b[1], Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, b[0] < MID ? Direction.WEST : Direction.EAST));
        }
        for (int[] l : new int[][]{{MID - 6, MID - 6}, {MID + 6, MID - 6}, {MID - 6, MID + 6}, {MID + 6, MID + 6}}) {
            c.fill(l[0], 1, l[1], l[0], 3, l[1], Blocks.SPRUCE_FENCE);
            c.put(l[0], 4, l[1], Blocks.LANTERN.defaultBlockState());
        }
    }

    /** Puesto de mercado 3x3 con toldo verde y blanco, mostrador y su comerciante. */
    private static void stall(WastelandSitePiece.Ctx c, int x0, int z0, BastionMerchantEntity.Role role, Block station) {
        for (int x = x0; x <= x0 + 2; x++) {
            for (int z = z0; z <= z0 + 2; z++) {
                c.put(x, 0, z, Blocks.SPRUCE_PLANKS);
                c.put(x, 4, z, (x + z) % 2 == 0 ? Blocks.GREEN_WOOL : Blocks.WHITE_WOOL);
            }
        }
        for (int[] p : new int[][]{{x0, z0}, {x0 + 2, z0}, {x0, z0 + 2}, {x0 + 2, z0 + 2}}) {
            c.fill(p[0], 1, p[1], p[0], 3, p[1], Blocks.SPRUCE_FENCE);
        }
        int front = z0 < MID ? z0 + 2 : z0;                                       // el mostrador mira a la plaza
        c.put(x0 + 1, 1, front, Blocks.BARREL);
        c.put(x0 + 1, 1, front == z0 ? z0 + 2 : z0, station);
        c.spawn(ModEntities.BASTION_MERCHANT.get(), x0 + 1.5, 1, z0 + 1.5, m -> m.setup(role, c.pos(x0 + 1, 1, z0 + 1)));
    }

    /** Casa del Consejo: sala de piedra con mesa larga, atril, estandartes y el cofre del Consejo. */
    private static void council(WastelandSitePiece.Ctx c) {
        int x0 = MID - 7, x1 = MID + 7, z0 = 6, z1 = 16;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
                c.put(x, 0, z, Blocks.POLISHED_ANDESITE);
                for (int y = 1; y <= 5; y++) {
                    boolean pillar = (x - x0) % 7 == 0 && (z == z0 || z == z1) || (z - z0) % 5 == 0 && (x == x0 || x == x1);
                    c.put(x, y, z, wall ? (pillar ? Blocks.SPRUCE_LOG : y == 3 && (x + z) % 3 == 0 ? Blocks.GLASS_PANE : Blocks.STONE_BRICKS) : Blocks.AIR);
                }
                c.put(x, 6, z, Blocks.SPRUCE_PLANKS);
                if (wall) {
                    c.put(x, 7, z, (x + z) % 2 == 0 ? Blocks.STONE_BRICK_WALL : Blocks.AIR);
                }
            }
        }
        // puerta (sur) y escalones
        door(c, MID, 1, z1, Direction.SOUTH, Blocks.SPRUCE_DOOR);
        // mesa del Consejo
        for (int x = MID - 3; x <= MID + 3; x++) {
            c.put(x, 1, 10, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            c.put(x, 1, 9, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            c.put(x, 1, 11, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        }
        c.put(MID, 1, z0 + 1, Blocks.LECTERN);
        c.container(MID - 5, 1, z0 + 1, Blocks.CHEST, "bastion_council");
        c.put(MID + 5, 1, z0 + 1, Blocks.CARTOGRAPHY_TABLE);
        for (int x : new int[]{MID - 3, MID + 3}) {
            banner(c, x, 4, z0 + 1, Direction.SOUTH);
        }
        for (int x = MID - 4; x <= MID + 4; x += 4) {
            c.put(x, 5, 10, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        c.spawn(EntityType.VILLAGER, MID + 0.5, 1, 13.5, v -> v.setVillagerData(v.getVillagerData()
                .setProfession(net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN).setLevel(3)));
    }

    /** Casa 7x7 de piedra y madera con cama, mesa de trabajo de su oficio y un aldeano. */
    private static void house(WastelandSitePiece.Ctx c, int x0, int z0, int i) {
        Block[] jobs = {Blocks.COMPOSTER, Blocks.LOOM, Blocks.FLETCHING_TABLE, Blocks.SMOKER, Blocks.STONECUTTER, Blocks.BARREL};
        boolean west = x0 < MID;
        for (int x = x0; x <= x0 + 6; x++) {
            for (int z = z0; z <= z0 + 6; z++) {
                boolean wall = x == x0 || x == x0 + 6 || z == z0 || z == z0 + 6;
                boolean corner = (x == x0 || x == x0 + 6) && (z == z0 || z == z0 + 6);
                c.put(x, 0, z, Blocks.SPRUCE_PLANKS);
                for (int y = 1; y <= 3; y++) {
                    c.put(x, y, z, wall ? (corner ? Blocks.SPRUCE_LOG : y == 2 && (x == x0 + 3 || z == z0 + 3) ? Blocks.GLASS_PANE
                            : y == 1 ? Blocks.COBBLESTONE : Blocks.SPRUCE_PLANKS) : Blocks.AIR);
                }
            }
        }
        // tejado a dos aguas (escalones) de norte a sur
        for (int k = 0; k <= 3; k++) {
            for (int z = z0 - 1; z <= z0 + 7; z++) {
                c.put(x0 + k, 4 + k, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                c.put(x0 + 6 - k, 4 + k, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
            if (k < 3) {
                c.fill(x0 + k + 1, 4 + k, z0, x0 + 5 - k, 4 + k, z0, Blocks.SPRUCE_PLANKS);
                c.fill(x0 + k + 1, 4 + k, z0 + 6, x0 + 5 - k, 4 + k, z0 + 6, Blocks.SPRUCE_PLANKS);
            }
        }
        c.fill(x0 + 3, 7, z0 - 1, x0 + 3, 7, z0 + 7, Blocks.SPRUCE_SLAB);
        // puerta hacia la calle central
        int dx = west ? x0 + 6 : x0;
        door(c, dx, 1, z0 + 3, west ? Direction.EAST : Direction.WEST, Blocks.SPRUCE_DOOR);
        // cama, oficio, luz
        int bx = west ? x0 + 1 : x0 + 5;
        bed(c, bx, z0 + 1, Direction.SOUTH);
        c.put(west ? x0 + 1 : x0 + 5, 1, z0 + 5, jobs[i % jobs.length]);
        c.put(x0 + 3, 3, z0 + 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        c.put(west ? x0 + 4 : x0 + 2, 1, z0 + 1, Blocks.CHEST);
        c.spawn(EntityType.VILLAGER, x0 + 3.5, 1, z0 + 3.5, v -> {});
    }

    private static void field(WastelandSitePiece.Ctx c, int x0, int z0) {
        for (int x = x0; x <= x0 + 10; x++) {
            for (int z = z0; z <= z0 + 6; z++) {
                boolean border = x == x0 || x == x0 + 10 || z == z0 || z == z0 + 6;
                if (border) {
                    c.put(x, 0, z, Blocks.SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                            z == z0 || z == z0 + 6 ? Direction.Axis.X : Direction.Axis.Z));
                } else if (z == z0 + 3) {
                    c.put(x, 0, z, Blocks.WATER);
                } else {
                    c.put(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
                    Block crop = c.roll(x, 1, z, 5) == 0 ? Blocks.CARROTS : c.roll(x, 2, z, 5) == 0 ? Blocks.POTATOES : Blocks.WHEAT;
                    c.put(x, 1, z, crop.defaultBlockState().setValue(CropBlock.AGE, c.roll(x, 3, z, 8)));
                }
            }
        }
        c.put(x0, 1, z0, Blocks.COMPOSTER);
    }

    /** Herrería junto al portón: yunque, horno, fuego de forja y barriles. */
    private static void smithy(WastelandSitePiece.Ctx c, int x0, int z0) {
        for (int x = x0; x <= x0 + 5; x++) {
            for (int z = z0; z <= z0 + 4; z++) {
                c.put(x, 0, z, Blocks.STONE_BRICKS);
                c.put(x, 4, z, Blocks.SPRUCE_SLAB);
            }
        }
        for (int[] p : new int[][]{{x0, z0}, {x0 + 5, z0}, {x0, z0 + 4}, {x0 + 5, z0 + 4}}) {
            c.fill(p[0], 1, p[1], p[0], 3, p[1], Blocks.SPRUCE_LOG);
        }
        c.fill(x0 + 1, 1, z0, x0 + 4, 2, z0, Blocks.COBBLESTONE);
        c.put(x0 + 1, 1, z0 + 1, Blocks.BLAST_FURNACE);
        c.put(x0 + 2, 1, z0 + 1, Blocks.ANVIL);
        c.put(x0 + 3, 1, z0 + 1, Blocks.GRINDSTONE);
        c.put(x0 + 4, 1, z0 + 1, Blocks.CAMPFIRE);
        c.container(x0 + 4, 1, z0 + 3, Blocks.BARREL, "bastion_council");
    }

    private static void door(WastelandSitePiece.Ctx c, int x, int y, int z, Direction facing, Block door) {
        BlockState s = door.defaultBlockState().setValue(DoorBlock.FACING, facing);
        c.put(x, y, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        c.put(x, y + 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void bed(WastelandSitePiece.Ctx c, int x, int z, Direction facing) {
        BlockState s = Blocks.GREEN_BED.defaultBlockState().setValue(BedBlock.FACING, facing);
        c.put(x, 1, z, s.setValue(BedBlock.PART, BedPart.FOOT));
        c.put(x + facing.getStepX(), 1, z + facing.getStepZ(), s.setValue(BedBlock.PART, BedPart.HEAD));
    }

    /** Estandarte verde del Bastión colgado de una pared. */
    private static void banner(WastelandSitePiece.Ctx c, int x, int y, int z, Direction facing) {
        c.put(x, y, z, Blocks.GREEN_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, facing));
    }
}
