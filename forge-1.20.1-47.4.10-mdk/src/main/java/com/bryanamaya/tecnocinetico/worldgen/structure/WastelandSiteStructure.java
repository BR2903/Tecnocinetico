package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Sitios del yermo con enemigos y botín (salen en cualquier tipo de mundo): 0 = Fortín de Saqueadores, 1 = Corral del
 * Capataz, 2 = Bastión. Más adelante: base militar, avión de carga, barcos de la IA. Cada sitio sabe su tamaño y si va en tierra o en mar.
 */
public class WastelandSiteStructure extends Structure {

    public static final Codec<WastelandSiteStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i), Codec.intRange(0, 4).fieldOf("site").forGetter(s -> s.site)
    ).apply(i, WastelandSiteStructure::new));

    private final int site;

    public WastelandSiteStructure(StructureSettings settings, int site) {
        super(settings);
        this.site = site;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        var gen = ctx.chunkGenerator();
        int size = WastelandSitePiece.size(site);
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        int x0 = x - size / 2, z0 = z - size / 2;
        int center = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (center < gen.getSeaLevel()) {
            return Optional.empty();
        }
        // en tierra y casi llano: las 4 esquinas y el centro sin agua y con poca diferencia de altura
        int low = center, high = center;
        for (int[] c : new int[][]{{0, 0}, {size, 0}, {0, size}, {size, size}, {size / 2, 0}, {0, size / 2}, {size, size / 2}, {size / 2, size}}) {
            int px = x0 + c[0], pz = z0 + c[1];
            int h = gen.getFirstOccupiedHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            int floor = gen.getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            if (h != floor || h < gen.getSeaLevel()) {
                return Optional.empty();                                       // agua en la huella
            }
            low = Math.min(low, h);
            high = Math.max(high, h);
        }
        if (high - low > 7 || center + 30 >= ctx.heightAccessor().getMaxBuildHeight()) {
            return Optional.empty();
        }
        int floor = Math.round((center + low + high) / 3.0F);
        long seed = ctx.random().nextLong();
        BlockPos origin = new BlockPos(x0, floor, z0);
        return Optional.of(new GenerationStub(new BlockPos(x, floor, z),
                b -> b.addPiece(new WastelandSitePiece(origin, site, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.WASTELAND_SITE.get();
    }
}
