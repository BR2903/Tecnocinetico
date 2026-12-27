package com.bryanamaya.tecnocinetico.nether;

import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * De dónde sale el refrigerante de las válvulas: un tanque elevado sobre las vigas del centro de la fundición (da
 * presión por gravedad, como una torre de agua; mismo aspecto que los de los Depósitos de Refrigeración) y una tubería
 * que baja de él a cada válvula por su pilar. Las posiciones son relativas a donde despierta el Fundidor.
 */
public final class CoolantSystem {

    /** Un tramo de tubería que siempre existe: sirve para saber si ya está montado. */
    private static final BlockPos PROBE = new BlockPos(-4, 2, -1);

    private CoolantSystem() {}

    public static Map<BlockPos, BlockState> layout() {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        // tanque octogonal de 5x5 y 5 de alto, apoyado en el cruce de las vigas (altura 9 de la nave)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                    continue;
                }
                boolean side = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                for (int y = 9; y <= 13; y++) {
                    boolean lid = y == 9 || y == 13, window = side && !lid && (dx == 0 || dz == 0);
                    Block b = window ? Blocks.LIGHT_BLUE_STAINED_GLASS : side || lid ? ModWorldBlocks.INFERNAL_CASING.get() : Blocks.BLUE_ICE;
                    out.put(new BlockPos(dx, y, 5 + dz), b.defaultBlockState());
                }
                out.put(new BlockPos(dx, 14, 5 + dz), Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState());
            }
        }
        // tuberías: de cada válvula sube por el pilar y va por encima de las vigas hasta el tanque
        Set<BlockPos> pipes = new HashSet<>(), ends = new HashSet<>();
        for (int x : new int[]{-4, 5}) {
            for (int z : new int[]{-1, 11}) {
                int in = z < 5 ? 4 : 6, step = z < 5 ? 1 : -1;
                for (int y = 2; y <= 9; y++) {
                    pipes.add(new BlockPos(x, y, z));
                }
                for (int k = z; k != in + step; k += step) {
                    pipes.add(new BlockPos(x, 9, k));
                }
                for (int k = x; Math.abs(k) > 2; k -= Integer.signum(x)) {
                    pipes.add(new BlockPos(k, 9, in));
                }
                ends.add(new BlockPos(x, 1, z));                                      // la válvula
                ends.add(new BlockPos(2 * Integer.signum(x), 9, in));                 // la pared del tanque
            }
        }
        for (BlockPos p : pipes) {
            BlockState s = ModBlocks.COOLANT_PIPE.get().defaultBlockState();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), pipes.contains(n) || ends.contains(n));
            }
            out.put(p, s);
        }
        return out;
    }

    /** Lo monta en una fundición generada antes de que existiera (solo donde haya aire). */
    public static void addTo(ServerLevel level, BlockPos home) {
        if (level.getBlockState(home.offset(PROBE)).is(ModBlocks.COOLANT_PIPE.get())) {
            return;
        }
        layout().forEach((off, state) -> {
            BlockPos p = home.offset(off);
            if (level.getBlockState(p).canBeReplaced()) {
                level.setBlock(p, state, 2);
            }
        });
    }
}
