package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Instalaciones del Nether industrial ({@code site}: 0 = Fundición del Abismo (jefe), 2 = Depósito de Refrigeración,
 * 3 = Puesto de Vigilancia, 1 = Excavación de Escoria (segundo jefe)). Se colocan en una caverna real: busca, en la columna del
 * centro del chunk, un suelo sólido entre Y 34 y 95 con al menos {@link #HEADROOM} bloques de aire encima (nunca sobre
 * el techo de lecho de roca ni en lava).
 */
public class InfernalSiteStructure extends Structure {

    public static final Codec<InfernalSiteStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i),
            Codec.intRange(0, 3).fieldOf("site").forGetter(s -> s.site),
            Codec.BOOL.optionalFieldOf("node", false).forGetter(s -> s.node)
    ).apply(i, InfernalSiteStructure::new));


    public static final int FOUNDRY = 0, EXCAVATION = 1, DEPOT = 2, WATCHPOST = 3;
    private static final int HEADROOM = 14, MIN_Y = 34, MAX_Y = 95;

    /** Distancia entre las columnas que prueba un nodo y altura a la que excava si no hay ninguna caverna cerca. */
    private static final int STEP = 16, RINGS = 3, BURIED_Y = 48;

    private final int site;
    /** Nodo principal de la red del Capataz (structure_set node_*): se genera siempre, y lleva sus servidores. */
    private final boolean node;

    public InfernalSiteStructure(StructureSettings settings, int site, boolean node) {
        super(settings);
        this.site = site;
        this.node = node;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int cx = ctx.chunkPos().getMiddleBlockX(), cz = ctx.chunkPos().getMiddleBlockZ();
        int y = floor(ctx, cx, cz), x = cx, z = cz;
        if (node) {                                                                  // busca una caverna alrededor, de cerca a lejos
            for (int ring = 1; ring <= RINGS && y < 0; ring++) {
                for (int dx = -ring; dx <= ring && y < 0; dx++) {
                    for (int dz = -ring; dz <= ring && y < 0; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == ring) {
                            x = cx + dx * STEP;
                            z = cz + dz * STEP;
                            y = floor(ctx, x, z);
                        }
                    }
                }
            }
            if (y < 0) {                                                             // roca maciza: su sala la excava la propia pieza
                x = cx;
                z = cz;
                y = BURIED_Y;
            }
        }
        if (y < 0) {
            return Optional.empty();
        }
        int half = InfernalSitePiece.size(site) / 2;
        BlockPos origin = new BlockPos(x - half, y, z - half);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(origin, b -> b.addPiece(new InfernalSitePiece(origin, site, seed, node))));
    }

    /** Altura del suelo de una caverna con sitio en esa columna, o -1. */
    private int floor(GenerationContext ctx, int x, int z) {
        var column = ctx.chunkGenerator().getBaseColumn(x, z, ctx.heightAccessor(), ctx.randomState());
        int headroom = site == WATCHPOST ? 20 : site == FOUNDRY || site == EXCAVATION ? 10 : HEADROOM;   // estas excavan su espacio
        for (int y = MAX_Y; y >= MIN_Y; y--) {
            var floor = column.getBlock(y);
            if (!floor.isSolid() || !floor.getFluidState().isEmpty()) {
                continue;
            }
            boolean clear = true;
            for (int h = 1; h <= headroom; h++) {
                if (!column.getBlock(y + h).isAir()) {
                    clear = false;
                    break;
                }
            }
            if (!clear) {
                continue;
            }
            return y;
        }
        return -1;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.INFERNAL_SITE.get();
    }
}
