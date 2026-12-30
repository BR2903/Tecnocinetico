package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

/**
 * Astillero Sumergido: el dique donde la Draga cortaba barcos para el Capataz. Todo lo que hay sale de ese trabajo: un barco
 * partido en dos (la popa al oeste, colgando aún de la grúa; la proa al este), los montones de chapa que le iba quitando, la
 * grúa pórtico que los traía (asoma del agua: se ve desde lejos), la cabina del operario con su consola y las campanas de
 * buceo de los obreros, con aire dentro. El centro queda libre para pelear.
 * <p>Coordenadas locales: (0, 0) el centro, {@code y} = 0 el suelo. Lo que hace cada columna depende solo de ella misma, así
 * que da igual en qué orden se generen los chunks.
 */
public class ShipyardPiece extends StructurePiece {

    static final int R = 30;
    private static final String LOOT = "sunken_shipyard";

    private final int cx, cz, floor, sea;
    private final long seed;
    private final boolean node;

    ShipyardPiece(BlockPos center, int sea, int top, long seed, boolean node) {
        super(ModStructures.SHIPYARD_PIECE.get(), 0, new BoundingBox(center.getX() - R, center.getY() - 3, center.getZ() - R,
                center.getX() + R, top, center.getZ() + R));
        cx = center.getX();
        cz = center.getZ();
        floor = center.getY();
        this.sea = sea;
        this.seed = seed;
        this.node = node;
        setOrientation(null);
    }

    public ShipyardPiece(CompoundTag tag) {
        super(ModStructures.SHIPYARD_PIECE.get(), tag);
        cx = tag.getInt("X");
        cz = tag.getInt("Z");
        floor = tag.getInt("Floor");
        sea = tag.getInt("Sea");
        seed = tag.getLong("Seed");
        node = tag.getBoolean("Node");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("X", cx);
        tag.putInt("Z", cz);
        tag.putInt("Floor", floor);
        tag.putInt("Sea", sea);
        tag.putLong("Seed", seed);
        tag.putBoolean("Node", node);
    }

    // ------------------------------------------------------------------ utilidades

    private WorldGenLevel l;
    private BoundingBox b;

    private BlockPos pos(int x, int y, int z) {
        return new BlockPos(cx + x, floor + y, cz + z);
    }

    /** Pone un bloque; los que admiten agua la llevan si están por debajo del nivel del mar. */
    private void put(int x, int y, int z, BlockState s) {
        BlockPos p = pos(x, y, z);
        if (b.isInside(p)) {
            if (s.hasProperty(BlockStateProperties.WATERLOGGED)) {
                s = s.setValue(BlockStateProperties.WATERLOGGED, p.getY() < sea);
            }
            l.setBlock(p, s, 2);
        }
    }

    private void put(int x, int y, int z, Block s) {
        put(x, y, z, s.defaultBlockState());
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block s) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    put(x, y, z, s);
                }
            }
        }
    }

    private int roll(int x, int y, int z, int n) {
        long h = seed ^ x * 73856093L ^ y * 19349663L ^ z * 83492791L;
        h = (h ^ h >>> 33) * 0xff51afd7ed558ccdL;
        return (int) Math.floorMod(h ^ h >>> 33, (long) n);
    }

    private void chest(int x, int y, int z, Direction facing, boolean wet) {
        BlockPos p = pos(x, y, z);
        if (!b.isInside(p)) {
            return;
        }
        l.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing).setValue(ChestBlock.WATERLOGGED, wet), 2);
        RandomizableContainerBlockEntity.setLootTable(l, RandomSource.create(seed ^ p.asLong()), p,
                ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "chests/" + LOOT));
    }

    // ------------------------------------------------------------------ obra

    @Override
    public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource ignored, BoundingBox box, ChunkPos cp, BlockPos pivot) {
        l = level;
        b = box;
        basin();
        stern();
        bow();
        heap(-17, 17, 5);
        heap(17, -19, 5);
        heap(-10, -25, 3);
        crane();
        bell(-25, 24);
        bell(25, -26);
        bell(9, -26);
        cabin();
        l = null;
        b = null;
    }

    /** El dique: suelo de hormigón, agua hasta el nivel del mar y muros solo donde hay terreno que contener. */
    private void basin() {
        int depth = sea - floor;
        for (int x = Math.max(-R, b.minX() - cx); x <= Math.min(R, b.maxX() - cx); x++) {
            for (int z = Math.max(-R, b.minZ() - cz); z <= Math.min(R, b.maxZ() - cz); z++) {
                int top = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx + x, cz + z) - floor;
                boolean edge = Math.abs(x) == R || Math.abs(z) == R;
                for (int y = -2; y <= 0; y++) {
                    put(x, y, z, roll(x, y, z, 6) == 0 ? ModWorldBlocks.CRACKED_CONCRETE.get() : ModWorldBlocks.CONCRETE.get());
                }
                // zona de trabajo: rayas de peligro con focos
                if (Math.abs(x) == 13 && Math.abs(z) <= 18 || Math.abs(z) == 18 && Math.abs(x) <= 13) {
                    put(x, 0, z, Math.floorMod(x + z, 8) == 0 ? Blocks.SEA_LANTERN : (x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                } else if (Math.abs(x) < 13 && Math.abs(z) < 18 && z % 6 == 0) {
                    put(x, 0, z, ModWorldBlocks.RUSTED_GRATE.get());
                }
                for (int y = 1; y < depth; y++) {
                    if (!edge) {
                        put(x, y, z, Blocks.WATER);
                    } else if (b.isInside(pos(x, y, z)) && !l.getFluidState(pos(x, y, z)).is(FluidTags.WATER)) {
                        put(x, y, z, roll(x, y, z, 6) == 0 ? ModWorldBlocks.MOSSY_CONCRETE.get() : ModWorldBlocks.CONCRETE.get());
                    }
                }
                for (int y = depth; !edge && y <= top; y++) {
                    put(x, y, z, Blocks.AIR);
                }
            }
        }
        // en tierra, una escalera a cada lado para salir del dique
        for (int side = -1; side <= 1; side += 2) {
            int x = side * (R - 1);
            if (!b.isInside(pos(x, 1, 0))) {
                continue;
            }
            int top = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx + side * R, cz) - floor;
            for (int y = depth - 3; top > depth && y < top; y++) {
                put(side * R, y, 0, ModWorldBlocks.CONCRETE.get());
                put(x, y, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, side > 0 ? Direction.WEST : Direction.EAST));
            }
        }
    }

    /** Media anchura del casco a esa altura. */
    private static int half(int y, int max) {
        return Math.min(max, 1 + (y + 1) / 2 + (y > 1 ? 1 : 0));
    }

    /** Un tramo de barco: chapa por fuera, cuadernas cada 4, cubierta con agujeros; {@code cut} = el extremo por donde se partió. */
    private void hull(int x0, int z, int max, boolean rib, boolean closed, int height) {
        for (int y = 0; y <= height; y++) {
            int w = half(y, max);
            for (int dx = -w; dx <= w; dx++) {
                boolean shell = Math.abs(dx) == w || y == 0 || dx != 0 && Math.abs(dx) > half(y - 1, max);
                boolean deck = y == height;
                if (!shell && !deck && !closed) {
                    continue;
                }
                if (!rib && roll(x0 + dx, y, z, deck ? 6 : 11) == 0) {
                    continue;                                                          // ya le faltan chapas
                }
                put(x0 + dx, y + 1, z, rib && (shell || deck) ? ModWorldBlocks.RUSTED_METAL_BEAM.get()
                        : deck ? ModWorldBlocks.RUSTED_GRATE.get() : ModWorldBlocks.RUSTED_METAL_SHEET.get());
            }
        }
    }

    /** La mitad de popa, al oeste, con el puente y la chimenea: la estaban bajando con la grúa. */
    private void stern() {
        int x = -22;
        for (int z = -21; z <= 5; z++) {
            if (z > 1 && roll(x, 40, z, 3) == 0) {
                continue;                                                              // el corte, a mordiscos
            }
            hull(x, z, 4, Math.floorMod(z, 4) == 0, z == -21, 7);
        }
        for (int y = 9; y <= 12; y++) {                                                // puente de mando
            for (int dx = -3; dx <= 3; dx++) {
                for (int z = -19; z <= -13; z++) {
                    boolean wall = Math.abs(dx) == 3 || z == -19 || z == -13;
                    if (y == 12 || wall) {
                        boolean door = z == -13 && dx == 0 && y < 11;
                        put(x + dx, y, z, door ? Blocks.WATER : y == 10 && Math.abs(dx) < 3 ? Blocks.GLASS : Blocks.WHITE_CONCRETE);
                    }
                }
            }
        }
        fill(x, 13, -17, x + 1, 15, -16, Blocks.RED_CONCRETE);
        put(x, 16, -17, ModWorldBlocks.RUSTED_GRATE.get());
        put(x, 16, -16, ModWorldBlocks.RUSTED_GRATE.get());
        put(x, 11, -16, Blocks.SEA_LANTERN);
        chest(x, 2, -17, Direction.SOUTH, true);
    }

    /** La mitad de proa, al este: se afila hacia el norte... al revés que la popa, para que se vea que es el mismo barco. */
    private void bow() {
        int x = 22;
        for (int z = -7; z <= 21; z++) {
            if (z < -3 && roll(x, 40, z, 3) == 0) {
                continue;
            }
            int w = z > 12 ? Math.max(1, 4 - (z - 12) / 2) : 4;
            hull(x, z, w, Math.floorMod(z, 4) == 0, z == 21, z > 16 ? 9 : z > 12 ? 8 : 7);
        }
        fill(x, 9, 4, x, 15, 4, ModWorldBlocks.RUSTED_METAL_BEAM.get());                // mástil con su foco
        fill(x - 2, 14, 4, x + 2, 14, 4, ModWorldBlocks.RUSTED_METAL_BEAM.get());
        put(x, 16, 4, Blocks.SEA_LANTERN);
        for (int y = 2; y <= 9; y++) {
            put(x - 2, y, 18, Blocks.CHAIN);                                           // cadena del ancla
        }
        chest(x, 2, 12, Direction.NORTH, true);
    }

    /** Montón de chapa y vigas cortadas. */
    private void heap(int x0, int z0, int r) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int h = (int) Math.round((r - Math.sqrt(x * x + z * z)) * 0.75) + roll(x0 + x, 50, z0 + z, 2);
                for (int y = 1; y <= h; y++) {
                    int k = roll(x0 + x, y, z0 + z, 8);
                    put(x0 + x, y, z0 + z, y == h && k < 5 ? ModWorldBlocks.SCRAP_PILE.get() : k < 4 ? ModWorldBlocks.RUSTED_METAL_SHEET.get()
                            : k < 6 ? ModWorldBlocks.RUSTED_GRATE.get() : ModWorldBlocks.RUSTED_METAL_BEAM.get());
                }
            }
        }
    }

    /** Grúa pórtico amarilla: dos patas y un puente sobre el agua; la cadena aún sujeta la popa. */
    private void crane() {
        int deck = sea - floor + 10, z = -7;
        for (int side = -1; side <= 1; side += 2) {
            for (int dz = -2; dz <= 2; dz += 4) {
                for (int y = 1; y <= deck; y++) {
                    put(side * 28, y, z + dz, y % 6 == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE);
                }
            }
            for (int y = 4; y < deck; y += 5) {
                fill(side * 28, y, z - 1, side * 28, y, z + 1, ModWorldBlocks.RUSTED_METAL_BEAM.get());
            }
            for (int y = sea - floor - 3; y <= deck; y++) {
                put(side * 27, y, z + 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, side > 0 ? Direction.WEST : Direction.EAST));
            }
        }
        for (int x = -29; x <= 29; x++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rail = Math.abs(dz) == 2;
                if (!(rail && Math.abs(x) == 27 && dz == 2)) {                          // el hueco de la escalera
                    put(x, deck, z + dz, rail ? x % 6 == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE : ModWorldBlocks.RUSTED_GRATE.get());
                }
            }
        }
        fill(-24, deck + 1, z - 1, -20, deck + 2, z + 1, ModWorldBlocks.RUSTED_METAL_SHEET.get());      // el carro con el cabrestante
        put(-22, deck + 3, z, Blocks.REDSTONE_LAMP);
        for (int y = 9; y < deck; y++) {
            put(-22, y, z, Blocks.CHAIN);
        }
    }

    /** Campana de buceo: aire dentro y el fondo abierto (el agua no sube). */
    private void bell(int x0, int z0) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean ring = Math.abs(x) == 2 || Math.abs(z) == 2, corner = Math.abs(x) == 2 && Math.abs(z) == 2;
                if (corner) {
                    fill(x0 + x, 1, z0 + z, x0 + x, 3, z0 + z, ModWorldBlocks.RUSTED_METAL_BEAM.get());
                }
                for (int y = 4; y <= 6; y++) {
                    put(x0 + x, y, z0 + z, ring ? y == 5 && !corner ? Blocks.GLASS : Blocks.WAXED_CUT_COPPER : y == 4 ? Blocks.WATER : Blocks.AIR);
                }
                put(x0 + x, 7, z0 + z, x == 0 && z == 0 ? Blocks.SEA_LANTERN : Blocks.WAXED_CUT_COPPER);
            }
        }
    }

    /** Cabina del operario: sobre patas, con aire, se entra buceando por el hueco del suelo. */
    private void cabin() {
        for (int x : new int[]{-5, 5}) {
            for (int z : new int[]{20, 28}) {
                fill(x, 1, z, x, 4, z, ModWorldBlocks.RUSTED_METAL_BEAM.get());
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = 20; z <= 28; z++) {
                boolean wall = Math.abs(x) == 5 || z == 20 || z == 28;
                boolean hatch = (x == 0 || x == 1) && (z == 25 || z == 26);
                put(x, 5, z, hatch ? Blocks.WATER : wall ? ModWorldBlocks.RUSTED_METAL_BEAM.get() : ModWorldBlocks.RUSTED_METAL_SHEET.get());
                for (int y = 6; y <= 9; y++) {
                    boolean window = y >= 7 && y <= 8 && (z == 20 && Math.abs(x) < 5 || Math.abs(x) == 5 && z > 21 && z < 24);
                    put(x, y, z, !wall ? Blocks.AIR : window ? Blocks.GLASS : ModWorldBlocks.RUSTED_METAL_SHEET.get());
                }
                put(x, 10, z, Math.abs(x) == 3 && z == 24 ? Blocks.SEA_LANTERN : ModWorldBlocks.RUSTED_METAL_SHEET.get());
            }
        }
        // en la copia principal, los servidores del Capataz (es un nodo de su red); en las demás, los armarios vacíos
        BlockState rack = node ? ModBlocks.SERVER_RACK.get().defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (int side = -1; side <= 1; side += 2) {
            BlockState s = rack.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                    ? rack.setValue(BlockStateProperties.HORIZONTAL_FACING, side > 0 ? Direction.WEST : Direction.EAST) : rack;
            for (int z = 24; z <= 27; z++) {
                put(side * 4, 6, z, s);
                put(side * 4, 7, z, s);
            }
        }
        chest(-2, 6, 27, Direction.NORTH, false);
        BlockPos p = pos(0, 6, 21);
        if (b.isInside(p)) {
            put(0, 6, 21, ModBlocks.CORE_CONSOLE.get());
            if (l.getBlockEntity(p) instanceof CoreConsoleBlockEntity c) {
                c.configureGuardian("dredger", pos(0, 7, -4));
                c.setSeal(List.of());                                                  // mar abierto: no hay salida que cerrar
            }
        }
    }
}
