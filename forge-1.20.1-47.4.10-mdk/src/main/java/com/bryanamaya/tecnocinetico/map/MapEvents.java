package com.bryanamaya.tecnocinetico.map;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Servidor del Reloj de Navegación: sincroniza el satélite, los marcadores y las estructuras; el satélite detecta solo
 * las estructuras importantes cerca de quien lleva el reloj ({@link #SCAN_RADIUS} chunks cada {@link #SCAN_EVERY}
 * ticks) y busca una estructura concreta cuando se le pide (como /locate, con espera de {@link #LOCATE_COOLDOWN}).
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class MapEvents {

    public static final int SCAN_EVERY = 100, SCAN_RADIUS = 8, LOCATE_RADIUS = 100, LOCATE_COOLDOWN = 100, OTHER_COOLDOWN = 40;
    /** Estás "en" una estructura si su inicio queda a menos de estos bloques; y lo máximo que puede tardar en buscar otra. */
    private static final int HERE = 96, OTHER_BUDGET_MS = 1000;
    private static final String NEXT_LOCATE = "TecnoNextLocate", SHOWN = "TecnoMapShown";

    private MapEvents() {}

    // ------------------------------------------------------------------ requisitos

    /** ¿Lleva el reloj puesto en la muñeca (encendido) o en la mano? */
    public static boolean hasWatch(Player p) {
        if (p.getMainHandItem().is(ModItems.WRIST_MAP.get()) || p.getOffhandItem().is(ModItems.WRIST_MAP.get())) {
            return true;
        }
        return TacticalGear.of(p).map(g -> g.active(TacticalGear.WRIST).is(ModItems.WRIST_MAP.get())
                || g.active(TacticalGear.WRIST_RIGHT).is(ModItems.WRIST_MAP.get())).orElse(false);
    }

    // ------------------------------------------------------------------ sincronización

    public static void sync(ServerPlayer p) {
        NavigationData d = NavigationData.get(p.server);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new MapPackets.Sync(d.satellite(), d.visibleTo(p.getUUID()), d.beamsOff(p.getUUID()), List.copyOf(d.found())));
    }

    public static void syncAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(MapEvents::sync);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            sync(p);
        }
    }

    // ------------------------------------------------------------------ satélite

    /** Concede entero un logro del mod (los de criterio imposible, que decide el código). */
    public static void award(ServerPlayer p, String id) {
        var adv = p.server.getAdvancements().getAdvancement(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
        if (adv != null) {
            for (String c : p.getAdvancements().getOrStartProgress(adv).getRemainingCriteria()) {
                p.getAdvancements().award(adv, c);
            }
        }
    }

    /** Despliega el satélite (lo llama el objeto ya comprobada la altura). */
    public static void deploy(ServerPlayer p) {
        NavigationData d = NavigationData.get(p.server);
        d.deploy(p.getGameProfile().getName());
        award(p, "satellite_deployed");                                               // logro + paso de la guía
        award(p, "guide/satellite");
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.tecnocinetico.satellite.deployed",
                p.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        syncAll(p.server);
    }

    // ------------------------------------------------------------------ detección automática

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % SCAN_EVERY != 0
                || !hasWatch(p) || !NavigationData.get(p.server).satellite()) {
            return;
        }
        if (scan(p.serverLevel(), p.chunkPosition().x, p.chunkPosition().z) > 0) {
            syncAll(p.server);
        }
    }

    /** Busca comienzos de estructuras importantes en los chunks cargados alrededor. Devuelve cuántas nuevas. */
    public static int scan(ServerLevel level, int cx, int cz) {
        NavigationData d = NavigationData.get(level.getServer());
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        String dim = level.dimension().location().toString();
        int added = 0;
        for (int x = cx - SCAN_RADIUS; x <= cx + SCAN_RADIUS; x++) {
            for (int z = cz - SCAN_RADIUS; z <= cz + SCAN_RADIUS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (var e : chunk.getAllStarts().entrySet()) {
                    if (!e.getValue().isValid()) {
                        continue;
                    }
                    ResourceLocation id = registry.getKey(e.getKey());
                    MapCatalog.Entry entry = id == null ? null : MapCatalog.byStructure(id);
                    if (entry != null) {
                        BlockPos c = e.getValue().getBoundingBox().getCenter();
                        if (d.addFound(new NavigationData.Found(entry.key(), dim, c.getX(), c.getZ()))) {
                            added++;
                        }
                    }
                }
            }
        }
        return added;
    }

    // ------------------------------------------------------------------ acciones del cliente

    public static void action(ServerPlayer p, MapPackets.Action a) {
        NavigationData d = NavigationData.get(p.server);
        if (!d.satellite() || !hasWatch(p)) {
            return;
        }
        switch (a.op()) {
            case MapPackets.Action.ADD -> {
                String name = a.text().isBlank() ? Component.translatable("map.tecnocinetico.marker.default").getString() : a.text().trim();
                if (name.length() > NavigationData.MAX_NAME) {
                    name = name.substring(0, NavigationData.MAX_NAME);
                }
                var m = new NavigationData.Marker(UUID.randomUUID(), p.getUUID(), p.getGameProfile().getName(), name,
                        p.level().dimension().location().toString(), a.x(), a.y(), a.z(), a.color() & 0xFFFFFF, a.shared());
                if (!d.addMarker(m)) {
                    p.displayClientMessage(Component.translatable("map.tecnocinetico.marker.full", NavigationData.MAX_MARKERS_PER_PLAYER)
                            .withStyle(ChatFormatting.RED), true);
                    return;
                }
                if (m.shared()) {
                    syncAll(p.server);
                } else {
                    sync(p);
                }
            }
            case MapPackets.Action.REMOVE -> {
                if (d.removeMarker(a.id(), p.getUUID())) {
                    syncAll(p.server);
                }
            }
            case MapPackets.Action.BEAM -> {
                if (d.setBeam(a.id(), p.getUUID(), a.shared())) {
                    sync(p);
                }
            }
            case MapPackets.Action.LOCATE -> locate(p, a.text(), false);
            case MapPackets.Action.LOCATE_OTHER -> locate(p, a.text(), true);
            default -> {}
        }
    }

    /**
     * Busca la estructura más cercana de ese tipo en la dimensión del jugador y la apunta para todos. Con {@code other},
     * la siguiente: salta las que ya le enseñó en esta búsqueda y aquella en la que está. Si no quedan más, la próxima vez
     * vuelve a empezar.
     */
    public static void locate(ServerPlayer p, String key, boolean other) {
        MapCatalog.Entry entry = MapCatalog.byKey(key);
        ServerLevel level = p.serverLevel();
        if (entry == null) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = p.getPersistentData();
        long wait = data.getLong(NEXT_LOCATE) - now;
        if (wait > 0 && wait <= LOCATE_COOLDOWN) {
            p.displayClientMessage(Component.translatable("map.tecnocinetico.locate.busy").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        data.putLong(NEXT_LOCATE, now + (other ? OTHER_COOLDOWN : LOCATE_COOLDOWN));
        if (!entry.dimension().equals(level.dimension())) {
            p.displayClientMessage(Component.translatable("map.tecnocinetico.locate.other_dimension").withStyle(ChatFormatting.YELLOW), true);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new MapPackets.LocateResult(key, false, 0, 0));
            return;
        }
        BlockPos here = p.blockPosition();
        CompoundTag shown = data.getCompound(SHOWN);
        if (!other || !shown.getString("Key").equals(key) || BlockPos.of(shown.getLong("From")).distSqr(here) > 256 * 256) {
            shown = new CompoundTag();                                                // búsqueda nueva (u otro tipo, o ya se movió)
            shown.putString("Key", key);
            shown.putLong("From", here.asLong());
        }
        LongOpenHashSet skip = new LongOpenHashSet(shown.getLongArray("Chunks"));
        if (other) {                                                                  // dentro de una muy grande, aunque su inicio quede lejos
            for (Holder<Structure> h : holders(level, entry)) {
                var in = level.structureManager().getStructureAt(here, h.value());
                if (in.isValid()) {
                    skip.add(in.getChunkPos().toLong());
                }
            }
        }
        Optional<BlockPos> pos = other
                ? find(level, entry, here, c -> skip.contains(c.toLong())
                        || c.getMiddleBlockPosition(here.getY()).distSqr(here) < HERE * HERE, OTHER_BUDGET_MS)
                : find(level, entry, here);
        if (pos.isEmpty()) {
            data.remove(SHOWN);
            p.displayClientMessage(Component.translatable(other ? "map.tecnocinetico.locate.no_other" : "map.tecnocinetico.locate.none",
                    Component.translatable(entry.langKey())).withStyle(ChatFormatting.YELLOW), true);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new MapPackets.LocateResult(key, false, 0, 0));
            return;
        }
        BlockPos b = pos.get();
        skip.add(new ChunkPos(b).toLong());
        shown.putLongArray("Chunks", skip.toLongArray());
        data.put(SHOWN, shown);
        NavigationData.get(p.server).addFound(new NavigationData.Found(key, level.dimension().location().toString(), b.getX(), b.getZ()));
        syncAll(p.server);
        int dist = (int) Math.sqrt(p.distanceToSqr(b.getX() + 0.5, p.getY(), b.getZ() + 0.5));
        p.displayClientMessage(Component.translatable("map.tecnocinetico.locate.found", Component.translatable(entry.langKey()), dist)
                .withStyle(ChatFormatting.GREEN), true);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new MapPackets.LocateResult(key, true, b.getX(), b.getZ()));
    }

    /** La más cercana de cualquiera de los ids de la entrada (como /locate). */
    public static Optional<BlockPos> find(ServerLevel level, MapCatalog.Entry entry, BlockPos from) {
        List<Holder<Structure>> holders = holders(level, entry);
        if (holders.isEmpty()) {
            return Optional.empty();
        }
        Pair<BlockPos, Holder<Structure>> r = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holders), from, LOCATE_RADIUS, false);
        return r == null ? Optional.empty() : Optional.of(r.getFirst());
    }

    private static List<Holder<Structure>> holders(ServerLevel level, MapCatalog.Entry entry) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<Holder<Structure>> holders = new ArrayList<>();
        for (ResourceLocation id : entry.ids()) {
            registry.getHolder(ResourceKey.create(Registries.STRUCTURE, id)).ifPresent(holders::add);
        }
        return holders;
    }

    /**
     * Igual, pero saltando los chunks de {@code skip}. El /locate de Minecraft no sabe hacerlo sin marcar las estructuras
     * como visitadas para todo el mundo. Se rinde a los {@code budgetMs}: el servidor no puede quedarse parado buscando.
     */
    public static Optional<BlockPos> find(ServerLevel level, MapCatalog.Entry entry, BlockPos from, Predicate<ChunkPos> skip, long budgetMs) {
        var state = level.getChunkSource().getGeneratorState();
        Map<StructurePlacement, List<Holder<Structure>>> spread = new LinkedHashMap<>();
        Nearest best = new Nearest(level, from, skip);
        for (Holder<Structure> h : holders(level, entry)) {
            for (StructurePlacement placement : state.getPlacementsForStructure(h)) {
                if (placement instanceof ConcentricRingsStructurePlacement rings) {
                    List<ChunkPos> at = state.getRingPositionsFor(rings);
                    if (at != null) {
                        at.forEach(c -> best.look(c, placement, List.of(h)));
                    }
                } else if (placement instanceof RandomSpreadStructurePlacement) {
                    spread.computeIfAbsent(placement, k -> new ArrayList<>()).add(h);
                }
            }
        }
        long end = System.nanoTime() + budgetMs * 1_000_000L;
        int cx = SectionPos.blockToSectionCoord(from.getX()), cz = SectionPos.blockToSectionCoord(from.getZ()), last = LOCATE_RADIUS;
        for (int ring = 0; ring <= last && !spread.isEmpty(); ring++) {
            for (var e : spread.entrySet()) {
                var placement = (RandomSpreadStructurePlacement) e.getKey();
                for (int x = -ring; x <= ring; x++) {
                    for (int z = -ring; z <= ring; z += Math.abs(x) == ring ? 1 : Math.max(1, 2 * ring)) {   // solo el borde
                        if (System.nanoTime() > end) {
                            return Optional.ofNullable(best.pos);
                        }
                        best.look(placement.getPotentialStructureChunk(state.getLevelSeed(), cx + x * placement.spacing(), cz + z * placement.spacing()),
                                placement, e.getValue());
                    }
                }
            }
            if (best.pos != null && last == LOCATE_RADIUS) {
                last = Math.min(last, ring + 1);                                      // una vuelta más: puede haber otra más cerca
            }
        }
        return Optional.ofNullable(best.pos);
    }

    /** La mejor candidata hasta ahora; solo comprueba (lo caro) las que están más cerca que ella. */
    private static final class Nearest {
        private final ServerLevel level;
        private final BlockPos from;
        private final Predicate<ChunkPos> skip;
        private BlockPos pos;
        private double dist = Double.MAX_VALUE;

        private Nearest(ServerLevel level, BlockPos from, Predicate<ChunkPos> skip) {
            this.level = level;
            this.from = from;
            this.skip = skip;
        }

        private void look(ChunkPos c, StructurePlacement placement, List<Holder<Structure>> holders) {
            BlockPos at = placement.getLocatePos(c);
            double dx = at.getX() - from.getX(), dz = at.getZ() - from.getZ(), d = dx * dx + dz * dz;
            if (d >= dist || skip.test(c) || skip.test(new ChunkPos(at))) {
                return;
            }
            for (Holder<Structure> h : holders) {
                var found = level.structureManager().checkStructurePresence(c, h.value(), false);
                boolean yes = found == StructureCheckResult.START_PRESENT;
                if (found == StructureCheckResult.CHUNK_LOAD_NEEDED) {
                    var chunk = level.getChunk(c.x, c.z, ChunkStatus.STRUCTURE_STARTS);
                    var start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), h.value(), chunk);
                    yes = start != null && start.isValid();
                }
                if (yes) {
                    pos = at;
                    dist = d;
                    return;
                }
            }
        }
    }
}
