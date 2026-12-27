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
 * vuelve. El estado es del servidor entero (multijugador: progreso común) y lo usará la pelea final.
 * Si un nodo no llegó a generarse (p. ej. cayó en el mar), al cargar su chunk cuenta como perdido.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazNetwork {

    public enum Type {
        PRODUCTION("node_production"), RELAY("node_relay"), FARM("node_farm"), DATA("node_data");

        public final String id;

        Type(String id) {
            this.id = id;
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

    /** Todos los nodos principales del Overworld (posiciones fijas por semilla) con su estado. */
    public static List<Node> nodes(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        Data d = data(server);
        List<Node> out = new ArrayList<>();
        var sets = ow.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        for (Type t : Type.values()) {
            StructureSet set = sets.get(t.set());
            if (set == null || !(set.placement() instanceof ConcentricRingsStructurePlacement rings)) {
                continue;
            }
            List<ChunkPos> pos = ow.getChunkSource().getGeneratorState().getRingPositionsFor(rings);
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

    /** El nodo vivo más cercano (para los mapas del cartógrafo); null si no queda ninguno. */
    @Nullable
    public static Node nearestAlive(MinecraftServer server, BlockPos from) {
        Node best = null;
        double bd = Double.MAX_VALUE;
        for (Node n : nodes(server)) {
            double dist = n.center().distSqr(from);
            if (!n.destroyed() && dist < bd) {
                bd = dist;
                best = n;
            }
        }
        return best;
    }

    /**
     * Destruye el nodo de ese tipo que esté cerca de {@code pos} (en el Overworld). Devuelve true si había uno vivo.
     * El Capataz lo comenta a todos los jugadores, con menos seguridad cuantos menos le quedan.
     */
    public static boolean destroyNear(ServerLevel level, BlockPos pos, Type type, @Nullable ServerPlayer by) {
        if (level.dimension() != Level.OVERWORLD) {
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
        int left = alive(server);
        String line = lost ? "network.lost" : left == 0 ? "network.none" : left <= 2 ? "network.few" : left <= 4 ? "network.some" : "network.first";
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
        if (event.isCanceled() || !(e.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Type t = e instanceof com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity ? Type.PRODUCTION
                : e instanceof com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity g
                ? (g.getType() == com.bryanamaya.tecnocinetico.entity.ModEntities.NETWORK_WATCHER.get() ? Type.RELAY : Type.FARM) : null;
        if (t == null) {
            return;
        }
        // Solo cuenta si cayó dentro de la estructura principal de ese nodo (no en una copia normal).
        var start = level.structureManager().getStructureWithPieceAt(e.blockPosition(), t.structure());
        if (start.isValid()) {
            destroyNear(level, e.blockPosition(), t, event.getSource().getEntity() instanceof ServerPlayer p ? p : null);
        }
    }

    // ------------------------------------------------------------------ nodos que no llegaron a generarse

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 400 != 0) {
            return;
        }
        ServerLevel ow = event.getServer().overworld();
        var structures = ow.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Node n : nodes(event.getServer())) {
            if (n.destroyed() || !ow.hasChunk(n.chunk().x, n.chunk().z)) {
                continue;
            }
            Structure s = structures.get(n.type().structure());
            var chunk = ow.getChunk(n.chunk().x, n.chunk().z, ChunkStatus.FULL, false);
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
                        src.sendSuccess(() -> Component.literal((n.destroyed() ? "  ✗ " : "  ● ") + c.getX() + ", " + c.getZ() + "  ")
                                .append(Component.translatable("network.tecnocinetico.type." + n.type().id))
                                .withStyle(n.destroyed() ? ChatFormatting.DARK_GRAY : ChatFormatting.RED), false);
                    }
                    return list.size();
                })));
    }
}
