package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.block.custom.ContainmentConduitBlock.Flow;
import com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity;
import com.bryanamaya.tecnocinetico.entity.boss.ContainmentRig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.List;

/**
 * La Mina de Contención. De arriba abajo: compuerta enterrada, pozo con escalera, vestíbulo con las cuatro celdas vacías de
 * los otros Warden, y la cámara (plataforma central, anclas en las esquinas, andenes con los mandos de la grúa, pasarela
 * alta y túnel de servicio al norte). Todo dentro de un forro de pizarra profunda reforzada.
 * <p>Coordenadas locales como en {@link ContainmentRig}, que pone la maquinaria. Cada bloque depende solo de su posición:
 * da igual en qué orden se generen los chunks.
 */
public class ContainmentMinePiece extends StructurePiece {

    /** Pozo de entrada, al sur de la cámara. */
    public static final int SHAFT_Z = 40;
    /** Profundidad de la compuerta: la altura calculada del terreno puede fallar por un par de bloques. */
    public static final int BURIED = 6;
    private static final int R = ContainmentRig.R, SHELL = R + 4, TOP = 15, NORTH = ContainmentRig.TUNNEL_END - 3, SOUTH = 45;
    private static final String LOOT = "containment_mine";

    private final int cx, cz, floor, ground;
    private final long seed;

    public ContainmentMinePiece(BlockPos center, int ground, long seed) {
        super(ModStructures.CONTAINMENT_MINE_PIECE.get(), 0, new BoundingBox(center.getX() - SHELL, center.getY() - 3, center.getZ() + NORTH,
                center.getX() + SHELL, ground, center.getZ() + SOUTH));
        cx = center.getX();
        cz = center.getZ();
        floor = center.getY();
        this.ground = ground;
        this.seed = seed;
        setOrientation(null);
    }

    public ContainmentMinePiece(CompoundTag tag) {
        super(ModStructures.CONTAINMENT_MINE_PIECE.get(), tag);
        cx = tag.getInt("X");
        cz = tag.getInt("Z");
        floor = tag.getInt("Floor");
        ground = tag.getInt("Ground");
        seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("X", cx);
        tag.putInt("Z", cz);
        tag.putInt("Floor", floor);
        tag.putInt("Ground", ground);
        tag.putLong("Seed", seed);
    }

    // ------------------------------------------------------------------ utilidades

    private WorldGenLevel l;
    private BoundingBox b;

    private BlockPos pos(int x, int y, int z) {
        return new BlockPos(cx + x, floor + y, cz + z);
    }

    private void put(int x, int y, int z, BlockState s) {
        BlockPos p = pos(x, y, z);
        if (b.isInside(p)) {
            l.setBlock(p, s, 2);
        }
    }

    private void put(int x, int y, int z, Block s) {
        put(x, y, z, s.defaultBlockState());
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block s) {
        for (int x = Math.max(x0, b.minX() - cx); x <= Math.min(x1, b.maxX() - cx); x++) {
            for (int z = Math.max(z0, b.minZ() - cz); z <= Math.min(z1, b.maxZ() - cz); z++) {
                for (int y = y0; y <= y1; y++) {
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

    /** Roca de la mina: pizarra picada, algo de inercita a la vista y las manchas de sculk que dejaron los Warden. */
    private Block rock(int x, int y, int z) {
        if (roll(x >> 1, y >> 1, z >> 1, 16) == 0 && roll(x, y, z, 4) != 0) {
            return Blocks.SCULK;
        }
        int k = roll(x, y, z, 60);
        return k == 0 ? ModBlocks.DEEPSLATE_INERCITA_ORE.get() : k < 14 ? Blocks.TUFF : k < 34 ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE;
    }

    /** Una sala excavada con su roca alrededor y, por fuera, el forro reforzado. Las medidas son del hueco. */
    private void room(int x0, int y0, int z0, int x1, int y1, int z1, int rock) {
        int o = rock + 1;
        for (int x = Math.max(x0 - o, b.minX() - cx); x <= Math.min(x1 + o, b.maxX() - cx); x++) {
            for (int z = Math.max(z0 - o, b.minZ() - cz); z <= Math.min(z1 + o, b.maxZ() - cz); z++) {
                for (int y = y0 - Math.min(o, 3); y <= y1 + o; y++) {
                    int d = Math.max(Math.max(Math.max(x0 - x, x - x1), Math.max(z0 - z, z - z1)), Math.max(y0 - y, y - y1));
                    boolean shell = d == o || y == y0 - 3;
                    put(x, y, z, d <= 0 ? Blocks.AIR : shell ? Blocks.REINFORCED_DEEPSLATE : rock(x, y, z));
                }
            }
        }
    }

    private void chest(int x, int y, int z, Direction facing) {
        BlockPos p = pos(x, y, z);
        if (b.isInside(p)) {
            l.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
            RandomizableContainerBlockEntity.setLootTable(l, RandomSource.create(seed ^ p.asLong()), p,
                    ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "chests/" + LOOT));
        }
    }

    private static BlockState beam(Direction.Axis axis) {
        return ModWorldBlocks.RUSTED_METAL_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    // ------------------------------------------------------------------ obra

    @Override
    public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource ignored, BoundingBox box, ChunkPos cp, BlockPos pivot) {
        l = level;
        b = box;
        // primero todas las salas, luego los pasos entre ellas: el forro de una no tapa el hueco de otra
        room(-R, 1, -R, R, TOP, R, 3);
        room(-2, 1, ContainmentRig.TUNNEL_END, 2, 7, -R - 5, 1);
        room(-1, 1, R + 5, 1, 4, 27, 1);
        room(-8, 1, 30, 8, 6, 42, 1);
        shaft();
        fill(-2, 1, -R - 5, 2, 7, -R - 1, Blocks.AIR);
        fill(-1, 1, R + 1, 1, 4, 29, Blocks.AIR);
        chamber();
        docks();
        crane();
        tunnel();
        lobby();
        ContainmentRig.catwalk().forEach((p, s) -> put(p.getX(), p.getY(), p.getZ(), s));
        ContainmentRig.gate().forEach((p, s) -> put(p.getX(), p.getY(), p.getZ(), s));
        ContainmentRig.panels().forEach((p, s) -> put(p.getX(), p.getY(), p.getZ(), s));
        ContainmentRig.hanging().forEach((p, s) -> put(p.getX(), p.getY(), p.getZ(), s));
        for (int i = 0; i < 4; i++) {
            ContainmentRig.conduit(i, Flow.OFF).forEach((p, s) -> put(p.getX(), p.getY(), p.getZ(), s));
        }
        console();
        l = null;
        b = null;
    }

    /** Suelo, vigas y luces de emergencia de la cámara. */
    private void chamber() {
        for (int x = Math.max(-R - 1, b.minX() - cx); x <= Math.min(R + 1, b.maxX() - cx); x++) {
            for (int z = Math.max(-R - 1, b.minZ() - cz); z <= Math.min(R + 1, b.maxZ() - cz); z++) {
                int m = Math.max(Math.abs(x), Math.abs(z)), side = Math.abs(x) == m ? z : x;
                if (m == R + 1) {                                                       // paredes: entramado cada 7, faja de aviso y luces
                    boolean door = z < 0 && Math.abs(x) <= 2, exit = z > 0 && Math.abs(x) <= 1;
                    for (int y = 1; y <= TOP; y++) {
                        if (door && y <= 7 || exit && y <= 4) {
                            continue;
                        }
                        if (Math.floorMod(side, 7) == 3) {
                            put(x, y, z, beam(Direction.Axis.Y));
                        } else if ((y == 7 || y == 13) && Math.abs(side) != 9) {                      // las vigas no sujetan escaleras
                            put(x, y, z, beam(Math.abs(x) == m ? Direction.Axis.Z : Direction.Axis.X));
                        } else if (Math.floorMod(side, 7) == 0 && (y == 5 || y == 11)) {
                            put(x, y, z, ModBlocks.EMERGENCY_LIGHT.get());
                        } else if (door && y == 8 || exit && y == 5) {
                            put(x, y, z, side % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                        }
                    }
                    continue;
                }
                int k = roll(x, 0, z, 12);
                Block f = k < 5 ? Blocks.COBBLED_DEEPSLATE : k < 9 ? Blocks.DEEPSLATE_TILES : k < 11 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.TUFF;
                if (roll(x >> 1, 0, z >> 1, 24) == 0) {
                    f = Blocks.SCULK;
                }
                if (m <= 4) {                                                         // plataforma: zona de caída de la grúa
                    f = m == 4 ? Blocks.POLISHED_DEEPSLATE : m == 3 ? side % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE
                            : m == 2 ? Blocks.POLISHED_DEEPSLATE : Blocks.CRACKED_DEEPSLATE_TILES;
                } else if (Math.max(Math.abs(Math.abs(x) - 14), Math.abs(Math.abs(z) - 14)) == 1) {
                    f = Blocks.POLISHED_DEEPSLATE;                                        // la base de cada ancla
                }
                put(x, 0, z, f);
                if (m <= R - 3 && Math.floorMod(x, 9) == 0 && Math.floorMod(z, 9) == 0 && m > 1) {
                    put(x, TOP + 1, z, ModBlocks.EMERGENCY_LIGHT.get());
                } else if (Math.floorMod(x, 7) == 3) {
                    put(x, TOP + 1, z, beam(Direction.Axis.Z));
                }
            }
        }
        for (int x : new int[]{-R + 1, R - 1}) {                                          // puntales de la pasarela
            for (int z : new int[]{-R + 1, R - 1}) {
                for (int y = 1; y < ContainmentRig.CATWALK; y++) {
                    put(x, y, z, beam(Direction.Axis.Y));
                }
            }
        }
    }

    /** Un andén de carga: un bloque de alto (el Pulso de Eco pasa por debajo). */
    private void dock(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                put(x, 1, z, !rim ? ModWorldBlocks.RUSTED_GRATE.get() : Math.floorMod(x + z, 2) == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            }
        }
    }

    private void docks() {
        dock(-2, 15, 2, 17);
        dock(-17, -2, -15, 2);
        dock(15, -2, 17, 2);
        dock(-10, -17, -6, -15);                                                         // al norte, dos: el túnel queda libre
        dock(6, -17, 10, -15);
        for (int y = 1; y <= 4; y++) {                                                    // postes de los mandos
            put(0, y, 18, beam(Direction.Axis.Y));
            put(-18, y, 0, beam(Direction.Axis.Y));
            put(18, y, 0, beam(Direction.Axis.Y));
        }
        // mineral sin cargar, en los dos andenes del norte
        for (int side = -1; side <= 1; side += 2) {
            put(side * 8, 2, -17, ModBlocks.DEEPSLATE_INERCITA_ORE.get());
            put(side * 9, 2, -17, Blocks.COBBLED_DEEPSLATE);
            put(side * 9, 2, -16, ModBlocks.DEEPSLATE_INERCITA_ORE.get());
        }
    }

    /** Puente grúa de pared a pared, con el carro en el centro. */
    private void crane() {
        int y = ContainmentRig.TROLLEY + 1;
        for (int x = -R; x <= R; x++) {
            for (int z = -1; z <= 1; z++) {
                put(x, y, z, z == 0 ? ModWorldBlocks.RUSTED_GRATE.get() : Math.floorMod(x, 6) < 3 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            }
        }
        fill(-1, ContainmentRig.TROLLEY, -1, 1, ContainmentRig.TROLLEY, 1, ModWorldBlocks.RUSTED_METAL_SHEET.get());
    }

    /** Túnel de servicio: por aquí se llevan (y devuelven) al Supresor. */
    private void tunnel() {
        for (int z = ContainmentRig.TUNNEL_END; z <= -R; z++) {
            put(0, 1, z, Blocks.RAIL);
            for (int x = -2; x <= 2; x++) {
                put(x, 0, z, x == 0 || Math.floorMod(z, 3) == 0 ? beam(x == 0 ? Direction.Axis.Z : Direction.Axis.X) : Blocks.GRAVEL.defaultBlockState());
            }
        }
        for (int x = -2; x <= 2; x++) {                                                    // el fondo, una puerta que no se abre
            for (int y = 1; y <= 7; y++) {
                put(x, y, ContainmentRig.TUNNEL_END, Math.abs(x) == 2 || y == 7 ? Blocks.BLACK_CONCRETE.defaultBlockState()
                        : y % 3 == 0 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : beam(Direction.Axis.X));
            }
        }
        for (int z : new int[]{-31, -26}) {
            put(-3, 5, z, ModBlocks.EMERGENCY_LIGHT.get());
            put(3, 5, z, ModBlocks.EMERGENCY_LIGHT.get());
        }
    }

    /** Vestíbulo: las celdas de los otros cuatro Warden, abiertas y vacías, y las taquillas de los obreros. */
    private void lobby() {
        for (int x = -8; x <= 8; x++) {
            for (int z = 22; z <= 42; z++) {
                boolean hall = Math.abs(x) <= 1 || z >= 30;
                if (hall) {
                    int k = roll(x, 0, z, 10);
                    put(x, 0, z, k < 5 ? Blocks.DEEPSLATE_TILES : k < 7 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE);
                }
            }
        }
        // las paredes de las celdas: columnas entre celda y celda, y una reja rota delante
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 30; z <= 42; z++) {
                boolean post = z == 30 || z == 34 || z >= 38;
                for (int y = 1; y <= 6; y++) {
                    if (post) {
                        fill(side > 0 ? 4 : -8, y, z, side > 0 ? 8 : -4, y, z, y == 6 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS);
                    } else if (y == 6 || roll(side, y, z, 3) == 0) {                         // barrotes que quedan
                        put(side * 4, y, z, y == 6 ? beam(Direction.Axis.Z) : Blocks.IRON_BARS.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH, true).setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH, true));
                    }
                }
                if (!post) {
                    for (int x = 5; x <= 8; x++) {
                        put(side * x, 0, z, roll(x, 1, z, 3) == 0 ? Blocks.DEEPSLATE_TILES : Blocks.SCULK);
                    }
                }
            }
            for (int z : new int[]{32, 36}) {                                              // cadenas y grilletes vacíos
                for (int y = 4; y <= 6; y++) {
                    put(side * 7, y, z - 1, Blocks.CHAIN);
                    put(side * 7, y, z + 1, Blocks.CHAIN);
                }
                put(side * 9, 4, z, ModBlocks.EMERGENCY_LIGHT.get());
            }
            chest(side * 3, 1, 42, Direction.NORTH);
            put(side * 2, 1, 42, Blocks.BARREL);
        }
        put(0, 7, 33, ModBlocks.EMERGENCY_LIGHT.get());
        put(0, 7, 37, ModBlocks.EMERGENCY_LIGHT.get());
        put(0, 5, 26, ModBlocks.EMERGENCY_LIGHT.get());
    }

    /** Pozo de 3×3 con escalera y, enterrada, la compuerta (con dos capas de tierra encima pase lo que pase). */
    private void shaft() {
        int hatch = ground - BURIED - floor;
        for (int x = -3; x <= 3; x++) {
            for (int z = SHAFT_Z - 3; z <= SHAFT_Z + 3; z++) {
                int d = Math.max(Math.abs(x), Math.abs(z - SHAFT_Z));
                for (int y = 7; y <= hatch; y++) {
                    if (d <= 1) {
                        put(x, y, z, y == hatch ? ModBlocks.CONTAINMENT_HATCH.get() : Blocks.AIR);
                    } else if (d == 3 || y == hatch) {
                        put(x, y, z, Blocks.REINFORCED_DEEPSLATE);
                    } else if (y % 12 == 0 && z == SHAFT_Z) {
                        put(x, y, z, ModBlocks.EMERGENCY_LIGHT.get());
                    } else {
                        put(x, y, z, y % 6 == 0 && x != 0 ? ModWorldBlocks.RUSTED_METAL_BEAM.get() : ModWorldBlocks.CONCRETE.get());
                    }
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = SHAFT_Z - 3; z <= SHAFT_Z + 3; z++) {
                for (int y = hatch + 1; y <= hatch + 2; y++) {
                    if (b.isInside(pos(x, y, z)) && !l.getBlockState(pos(x, y, z)).isSolid()) {
                        put(x, y, z, Blocks.COARSE_DIRT);
                    }
                }
            }
        }
        for (int y = 1; y < hatch; y++) {                                                  // la escalera, y su apoyo dentro del vestíbulo
            put(0, y, SHAFT_Z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
            if (y < 7) {
                put(0, y, SHAFT_Z + 2, Blocks.DEEPSLATE_BRICKS);
            }
        }
    }

    private void console() {
        BlockPos c = ContainmentRig.CONSOLE;
        BlockPos p = pos(c.getX(), c.getY(), c.getZ());
        if (!b.isInside(p)) {
            return;
        }
        l.setBlock(p, ModBlocks.CORE_CONSOLE.get().defaultBlockState(), 2);
        if (l.getBlockEntity(p) instanceof CoreConsoleBlockEntity be) {
            be.configureGuardian("suppressor", pos(0, 1, 0));
            List<BlockPos> seal = new ArrayList<>();
            for (int x = -1; x <= 1; x++) {
                for (int y = 1; y <= 4; y++) {
                    seal.add(pos(x, y, R + 1));
                }
            }
            be.setSeal(seal);
        }
    }
}
