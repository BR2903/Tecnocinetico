package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Mina de Contención, la cárcel del {@link com.bryanamaya.tecnocinetico.entity.boss.SuppressorEntity Supresor}. Una sola por
 * mundo (su structure_set la pone en un anillo). Está a la profundidad de la pizarra y su única entrada es una compuerta
 * enterrada: en la superficie no se ve nada.
 */
public class ContainmentMineStructure extends Structure {

    public static final Codec<ContainmentMineStructure> CODEC = simpleCodec(ContainmentMineStructure::new);
    /** Bloques del suelo de la cámara al fondo del mundo. */
    private static final int ABOVE_BOTTOM = 20;

    public ContainmentMineStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        int floor = ctx.heightAccessor().getMinBuildHeight() + ABOVE_BOTTOM;
        int ground = ctx.chunkGenerator().getFirstOccupiedHeight(x, z + ContainmentMinePiece.SHAFT_Z, Heightmap.Types.OCEAN_FLOOR_WG,
                ctx.heightAccessor(), ctx.randomState());
        if (ground - floor < 40) {
            return Optional.empty();
        }
        BlockPos center = new BlockPos(x, floor, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(center.atY(ground), b -> b.addPiece(new ContainmentMinePiece(center, ground, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CONTAINMENT_MINE.get();
    }
}
