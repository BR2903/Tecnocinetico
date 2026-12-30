package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Astillero Sumergido (arena de la Draga). Las copias normales piden mar de verdad; la principal ({@link #node}, un nodo de
 * la red y por tanto obligatoria) se genera <b>siempre</b>: si su anillo cae en tierra o en agua poco honda, excava su
 * propia dársena inundada (ver {@link ShipyardPiece}).
 */
public class ShipyardStructure extends Structure {

    public static final Codec<ShipyardStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i), Codec.BOOL.optionalFieldOf("node", false).forGetter(s -> s.node)).apply(i, ShipyardStructure::new));
    /** Agua mínima sobre el suelo del dique. */
    static final int DEPTH = 24;
    private static final int DEEPEST = 36;

    private final boolean node;

    public ShipyardStructure(StructureSettings settings, boolean node) {
        super(settings);
        this.node = node;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        var gen = ctx.chunkGenerator();
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ(), sea = gen.getSeaLevel();
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, r = ShipyardPiece.R;
        for (int dx = -r; dx <= r; dx += r) {
            for (int dz = -r; dz <= r; dz += r) {
                int bed = gen.getFirstOccupiedHeight(x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                low = Math.min(low, bed);
                high = Math.max(high, bed);
            }
        }
        if (!node && high > sea - 12) {
            return Optional.empty();
        }
        int floor = Math.max(sea - DEEPEST, Math.min(low, sea - DEPTH));
        BlockPos center = new BlockPos(x, floor, z);
        int top = Math.max(high, sea) + 16;
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new ShipyardPiece(center, sea, top, seed, node))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SHIPYARD.get();
    }
}
