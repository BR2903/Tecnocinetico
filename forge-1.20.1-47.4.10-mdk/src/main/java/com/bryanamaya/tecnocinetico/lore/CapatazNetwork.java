package com.bryanamaya.tecnocinetico.lore;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * La red del Capataz (usuario, 2026-12-23): unos pocos <b>nodos principales</b> con posición fija en el Overworld
 * (anillos concéntricos, como las fortalezas: {@code worldgen/structure_set/node_*}). Tres los guarda un jefe
 * (Instalación de la IA → Araña de Asedio, Antena → Vigía de la Red, Laboratorio → Matriarca) y se destruyen al
 * matarlo allí; tres Centros de Datos no tienen jefe y se destruyen rompiendo su Núcleo de la Red. Lo destruido no
 * vuelve. El séptimo del Overworld es el Astillero Sumergido (Draga, 2026-12-30). Otros dos están en el <b>Nether</b> (2026-12-27): la Fundición y la Excavación principales, que guardan el
 * Fundidor y el Devorador. El estado es del servidor entero (multijugador: progreso común) y lo usará la pelea final.
 * Si un nodo no llegó a generarse (p. ej. cayó en el mar), al cargar su chunk cuenta como perdido.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazNetwork {

    public enum Type {
        PRODUCTION("node_production", Level.OVERWORLD), RELAY("node_relay", Level.OVERWORLD), FARM("node_farm", Level.OVERWORLD),
        DATA("node_data", Level.OVERWORLD), FOUNDRY("node_foundry", Level.NETHER), EXCAVATION("node_excavation", Level.NETHER),
        SHIPYARD("node_shipyard", Level.OVERWORLD);

        public final String id;
        public final ResourceKey<Level> dimension;

        Type(String id, ResourceKey<Level> dimension) {
            this.id = id;
            this.dimension = dimension;
        }

        public ResourceKey<Structure> structure() {
            return ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
        }

        public ResourceKey<StructureSet> set() {
            return ResourceKey.create(Registries.STRUCTURE_SET, ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
        }
    }

    /** Un nodo: tipo, chunk donde se genera y si ya cayó. */
    public record Node(Type type, ChunkPos chunk, boolean destroyed) {
        public String key() {
            return type.id + "@" + chunk.x + "," + chunk.z;
        }

        public BlockPos center() {
            return chunk.getMiddleBlockPosition(64);
        }
    }

    static final double NEAR = 160.0D;

    private CapatazNetwork() {}

    // ------------------------------------------------------------------ datos guardados

    public static final class Data extends SavedData {
        final Set<String> destroyed = new HashSet<>();

        public Set<String> destroyedForTests() {
            setDirty();
            return destroyed;
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            for (Tag t : tag.getList("Destroyed", Tag.TAG_STRING)) {
                d.destroyed.add(t.getAsString());
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag l = new ListTag();
            destroyed.forEach(s -> l.add(StringTag.valueOf(s)));
            tag.put("Destroyed", l);
            return tag;
        }
    }

    public static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "tecnocinetico_capataz_network");
    }

    /** Todos los nodos principales (posiciones fijas por semilla, en su dimensión) con su estado. */
    public static List<Node> nodes(MinecraftServer server) {
        Data d = data(server);
        List<Node> out = new ArrayList<>();
        var sets = server.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        for (Type t : Type.values()) {
            StructureSet set = sets.get(t.set());
            ServerLevel level = server.getLevel(t.dimension);
            if (level == null || set == null || !(set.placement() instanceof ConcentricRingsStructurePlacement rings)) {
                continue;
            }
            List<ChunkPos> pos = level.getChunkSource().getGeneratorState().getRingPositionsFor(rings);
            if (pos == null) {
                continue;
            }
            for (ChunkPos c : pos) {
                Node n = new Node(t, c, false);
                out.add(new Node(t, c, d.destroyed.contains(n.key())));
            }
        }
        return out;
    }

    public static int alive(MinecraftServer server) {
        return (int) nodes(server).stream().filter(n -> !n.destroyed()).count();
    }

    public static int alive(MinecraftServer server, Type type) {
        return (int) nodes(server).stream().filter(n -> n.type() == type && !n.destroyed()).count();
    }

    /** El nodo vivo más cercano en esa dimensión (para los mapas del cartógrafo); null si no queda ninguno. */
    @Nullable
    public static Node nearestAlive(MinecraftServer server, ResourceKey<Level> dimension, BlockPos from) {
        Node best = null;
        double bd = Double.MAX_VALUE;
        for (Node n : nodes(server)) {
            double dist = n.center().distSqr(from);
            if (!n.destroyed() && n.type().dimension == dimension && dist < bd) {
                bd = dist;
                best = n;
            }
        }
        return best;
    }

    /**
     * Destruye el nodo de ese tipo que esté cerca de {@code pos} (en su dimensión). Devuelve true si había uno vivo.
     * El Capataz lo comenta a todos los jugadores, con menos seguridad cuantos menos le quedan.
     */
    public static boolean destroyNear(ServerLevel level, BlockPos pos, Type type, @Nullable ServerPlayer by) {
        if (level.dimension() != type.dimension) {
            return false;
        }
        for (Node n : nodes(level.getServer())) {
            if (n.type() == type && !n.destroyed() && horizontal(n.center(), pos) <= NEAR) {
                mark(level.getServer(), n, by, false);
                return true;
            }
        }
        return false;
    }

    static void mark(MinecraftServer server, Node n, @Nullable ServerPlayer by, boolean lost) {
        Data d = data(server);
        if (!d.destroyed.add(n.key())) {
            return;
        }
        d.setDirty();
        int left = alive(server), down = nodes(server).size() - left;
        String line = lost ? "network.lost" : left == 0 ? "network.none" : left <= 2 ? "network.few" : down > 1 ? "network.some" : "network.first";
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            CapatazVoice.say(p, line, String.valueOf(left));
            p.sendSystemMessage(Component.translatable("message.tecnocinetico.network_node_down",
                    Component.translatable("network.tecnocinetico.type." + n.type().id), left).withStyle(ChatFormatting.DARK_RED));
            if (!lost) {
                com.bryanamaya.tecnocinetico.map.MapEvents.award(p, "guide/network_node");       // cuenta para todo el servidor
            }
        }
        if (by != null) {
            CapatazVoice.add(by, CapatazVoice.NODES_DESTROYED);
        }
    }

    private static double horizontal(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ------------------------------------------------------------------ jefes que guardan un nodo

    @SubscribeEvent
    public static void bossDied(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (event.isCanceled() || !(e.level() instanceof ServerLevel level)) {
            return;
        }
        Type t = e instanceof com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity ? Type.PRODUCTION
                : e instanceof com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity g
                ? (g.getType() == com.bryanamaya.tecnocinetico.entity.ModEntities.NETWORK_WATCHER.get() ? Type.RELAY : Type.FARM)
                : e instanceof com.bryanamaya.tecnocinetico.nether.AbyssFoundryEntity ? Type.FOUNDRY
                : e instanceof com.bryanamaya.tecnocinetico.nether.SlagDevourerEntity ? Type.EXCAVATION
                : e instanceof com.bryanamaya.tecnocinetico.entity.boss.DredgerEntity ? Type.SHIPYARD : null;
        if (t == null || level.dimension() != t.dimension) {
            return;
        }
        BlockPos at = e instanceof com.bryanamaya.tecnocinetico.nether.NetherBossEntity n ? n.arena() : e.blockPosition();
        // Solo cuenta si cayó dentro de la estructura principal de ese nodo (no en una copia normal).
        var start = level.structureManager().getStructureWithPieceAt(at, t.structure());
        if (start.isValid() && destroyNear(level, at, t, event.getSource().getEntity() instanceof ServerPlayer p ? p : null) && (t.dimension == Level.NETHER || t == Type.SHIPYARD)) {
            shutDown(level, start.getBoundingBox());
        }
    }

    /** Los servidores del Capataz de esa arena se apagan: chispas y humo. */
    private static void shutDown(ServerLevel level, net.minecraft.world.level.levelgen.structure.BoundingBox bb) {
        boolean first = true;
        for (BlockPos p : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
            if (!level.getBlockState(p).is(com.bryanamaya.tecnocinetico.block.ModBlocks.SERVER_RACK.get())) {
                continue;
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 25, 0.6, 0.6, 0.6, 0.1);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
            if (first) {
                first = false;
                level.playSound(null, p, net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 4.0F, 0.6F);
            }
        }
    }

    // ------------------------------------------------------------------ nodos que no llegaron a generarse

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 400 != 0) {
            return;
        }
        var structures = event.getServer().registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Node n : nodes(event.getServer())) {
            ServerLevel level = event.getServer().getLevel(n.type().dimension);
            if (n.destroyed() || level == null || !level.hasChunk(n.chunk().x, n.chunk().z)) {
                continue;
            }
            Structure s = structures.get(n.type().structure());
            var chunk = level.getChunk(n.chunk().x, n.chunk().z, ChunkStatus.FULL, false);
            if (s != null && chunk != null) {
                var start = chunk.getStartForStructure(s);
                if (start == null || !start.isValid()) {
                    mark(event.getServer(), n, null, true);                 // el terreno no lo permitió: se perdió
                }
            }
        }
    }

    /** {@code /tecnocapataz red}: lista los nodos principales y su estado (operadores; para probar). */
    @SubscribeEvent
    public static void command(net.minecraftforge.event.RegisterCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("tecnocapataz").requires(s -> s.hasPermission(2))
                .then(net.minecraft.commands.Commands.literal("red").executes(ctx -> {
                    var src = ctx.getSource();
                    var list = nodes(src.getServer());
                    src.sendSuccess(() -> Component.translatable("message.tecnocinetico.network_status", alive(src.getServer()), list.size()), false);
                    for (Node n : list) {
                        BlockPos c = n.center();
                        src.sendSuccess(() -> Component.literal((n.destroyed() ? "  ✗ " : "  ● ") + (n.type().dimension == Level.NETHER ? "Nether " : "") + c.getX() + ", " + c.getZ() + "  ")
                                .append(Component.translatable("network.tecnocinetico.type." + n.type().id))
                                .withStyle(n.destroyed() ? ChatFormatting.DARK_GRAY : ChatFormatting.RED), false);
                    }
                    return list.size();
                })));
    }
}
