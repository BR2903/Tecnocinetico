package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.function.Consumer;

/**
 * Pieza única de los sitios del yermo: coordenadas locales desde la esquina (x, z = 0..size, y = 0 el suelo). Se
 * construye chunk a chunk (solo lo que cae en la caja de cada chunk); ningún aleatorio depende del orden de generación
 * (todo sale de {@link Ctx#hash}). Los mobs se crean cuando se genera el chunk donde están, así no se duplican.
 */
public class WastelandSitePiece extends StructurePiece {

    private final int ox, oy, oz, site;
    private final long seed;

    public static int size(int site) {
        return switch (site) {
            case 0 -> 43;                                                      // fortín de saqueadores
            case 1 -> CapatazCorral.S;                                         // corral del Capataz
            case 2 -> BastionCity.S;                                           // Bastión
            default -> 40;
        };
    }

    public WastelandSitePiece(BlockPos origin, int site, long seed) {
        super(ModStructures.WASTELAND_SITE_PIECE.get(), 0, new BoundingBox(origin.getX(), origin.getY() - 8, origin.getZ(),
                origin.getX() + size(site), origin.getY() + 16, origin.getZ() + size(site)));
        ox = origin.getX();
        oy = origin.getY();
        oz = origin.getZ();
        this.site = site;
        this.seed = seed;
        setOrientation(null);
    }

    public WastelandSitePiece(CompoundTag tag) {
        super(ModStructures.WASTELAND_SITE_PIECE.get(), tag);
        ox = tag.getInt("X");
        oy = tag.getInt("Y");
        oz = tag.getInt("Z");
        site = tag.getInt("Site");
        seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("X", ox);
        tag.putInt("Y", oy);
        tag.putInt("Z", oz);
        tag.putInt("Site", site);
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource ignored,
                            BoundingBox box, ChunkPos cp, BlockPos pivot) {
        Ctx c = new Ctx(level, box);
        switch (site) {
            case 0 -> BanditCamp.build(c);
            case 1 -> CapatazCorral.build(c);
            case 2 -> BastionCity.build(c);
            default -> throw new IllegalStateException("Sitio del yermo desconocido: " + site);
        }
    }

    /** Herramientas de construcción en coordenadas locales, recortadas a la caja del chunk actual. */
    public final class Ctx {
        public final WorldGenLevel level;
        public final BoundingBox box;

        Ctx(WorldGenLevel level, BoundingBox box) {
            this.level = level;
            this.box = box;
        }

        public int size() {
            return WastelandSitePiece.size(site);
        }

        public BlockPos pos(int x, int y, int z) {
            return new BlockPos(ox + x, oy + y, oz + z);
        }

        public boolean inside(int x, int y, int z) {
            return box.isInside(pos(x, y, z));
        }

        public void put(int x, int y, int z, BlockState s) {
            BlockPos p = pos(x, y, z);
            if (box.isInside(p)) {
                level.setBlock(p, s, 2);
            }
        }

        public void put(int x, int y, int z, Block b) {
            put(x, y, z, b.defaultBlockState());
        }

        public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        put(x, y, z, b);
                    }
                }
            }
        }

        public BlockState get(int x, int y, int z) {
            return level.getBlockState(pos(x, y, z));
        }

        /** Aleatorio estable por posición (no depende del orden de los chunks). */
        public long hash(int x, int y, int z) {
            return seed ^ x * 73856093L ^ y * 19349663L ^ z * 83492791L;
        }

        public int roll(int x, int y, int z, int bound) {
            return (int) Math.floorMod(hash(x, y, z), (long) bound);
        }

        /** Rellena hacia abajo desde y-1 hasta tocar suelo (cimientos sin huecos). */
        public void foundation(int x, int z, Block b) {
            for (int y = -1; y >= -8; y--) {
                BlockPos p = pos(x, y, z);
                if (!box.isInside(p)) {
                    return;
                }
                BlockState s = level.getBlockState(p);
                if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced()) {
                    return;
                }
                level.setBlock(p, b.defaultBlockState(), 2);
            }
        }

        public void container(int x, int y, int z, Block block, String loot) {
            BlockPos p = pos(x, y, z);
            if (!box.isInside(p)) {
                return;
            }
            level.setBlock(p, block.defaultBlockState(), 2);
            RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(hash(x, y, z)), p,
                    ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "chests/" + loot));
        }

        public void ladder(int x, int y0, int y1, int z, Direction facing) {
            for (int y = y0; y <= y1; y++) {
                put(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing));
            }
        }

        /** Crea un mob persistente en (x, y, z) si ese punto está en este chunk; {@code setup} lo configura antes. */
        public <T extends Mob> void spawn(net.minecraft.world.entity.EntityType<T> type, double x, int y, double z, Consumer<T> setup) {
            BlockPos p = pos((int) Math.floor(x), y, (int) Math.floor(z));
            if (!box.isInside(p)) {
                return;
            }
            T mob = type.create(level.getLevel());
            if (mob == null) {
                return;
            }
            mob.moveTo(ox + x, oy + y, oz + z, (float) Math.floorMod(hash((int) x, y, (int) z), 360L), 0);
            setup.accept(mob);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null, null);
            mob.setPersistenceRequired();
            // Al generar el terreno el mob se guarda en el acto, y un aldeano calcula entonces sus ofertas: el mapa del
            // cartógrafo busca un monumento desde este hilo y congela la partida. Vacías no se guardan, y las calcula
            // en el hilo del servidor cuando el chunk ya está cargado.
            if (mob instanceof net.minecraft.world.entity.npc.Villager villager
                    && !(level instanceof net.minecraft.server.level.ServerLevel)) {
                villager.setOffers(new net.minecraft.world.item.trading.MerchantOffers());
            }
            level.addFreshEntityWithPassengers(mob);
        }
    }
}
