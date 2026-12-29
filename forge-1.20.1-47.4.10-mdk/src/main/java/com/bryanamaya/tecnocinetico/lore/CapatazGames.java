package com.bryanamaya.tecnocinetico.lore;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Los juegos del Capataz (usuario, 2026-12-22): de vez en cuando "juega" con un jugador.
 * <ul>
 * <li><b>La cacería</b> (oleada): aguantar {@link #HUNT_TICKS} con tres oleadas de Lote cada vez mayores (se adaptan
 * al estilo del jugador). Si aguanta, a veces cae una caja de suministros corrientes y a veces solo una burla.</li>
 * <li><b>El regalo</b> (cebo): una caja a 35-60 bloques, con sus coordenadas y una columna de
 * partículas rojas. Al acercarse, emboscada. A veces la caja trae suministros y a veces
 * solo un papel ({@link #GIFTS}): el Capataz no ayuda, juega (usuario, 2026-12-29).</li>
 * </ul>
 * A cada jugador en supervivencia, al aire libre y en el Overworld: el primero a los 30 min, luego cada 40-70 min
 * (turno en los datos del Capataz del jugador). Estado del juego en esos mismos datos ({@code Game}); la barra de jefe
 * se guarda por UUID y se borra al acabar o al desconectarse. {@code /tecnocapataz juego cacería|regalo} para probar.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazGames {

    public enum Type { HUNT, BAIT }

    static final String NEXT = "NextGame", GAME = "Game", TAG = "TecnocineticoGame";
    static final int FIRST = 36000, MIN_GAP = 48000, EXTRA_GAP = 36000;
    public static final int HUNT_TICKS = 2400, WAVE_EVERY = 800, BAIT_TICKS = 12000, BAIT_RADIUS = 6;
    /** Probabilidad de que un juego dé algo de verdad. */
    public static final float GIFTS = 0.55F;
    private static final int MOCKS = 3;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.12F, 0.08F), 1.6F);
    /** Barras de la cacería por jugador (solo mientras dura; se limpian al acabar o al salir). */
    private static final Map<UUID, ServerBossEvent> BARS = new ConcurrentHashMap<>();

    private CapatazGames() {}

    @Nullable
    public static CompoundTag game(ServerPlayer p) {
        CompoundTag d = CapatazVoice.data(p);
        return d.contains(GAME) ? d.getCompound(GAME) : null;
    }

    // ------------------------------------------------------------------ turno

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp) || sp.tickCount % 20 != 0) {
            return;
        }
        long now = sp.level().getGameTime();
        if (game(sp) != null) {
            step(sp, now);
            return;
        }
        if (sp.tickCount % 200 != 0 || sp.isCreative() || sp.isSpectator() || !sp.isAlive()
                || sp.level().dimension() != Level.OVERWORLD || sp.level().getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        CompoundTag d = CapatazVoice.data(sp);
        if (!d.contains(NEXT) || d.getLong(NEXT) - now > MIN_GAP + EXTRA_GAP) {
            d.putLong(NEXT, now + FIRST);
            return;
        }
        if (now >= d.getLong(NEXT) && sp.level().canSeeSky(sp.blockPosition().above())
                && start(sp, sp.getRandom().nextBoolean() ? Type.HUNT : Type.BAIT)) {
            d.putLong(NEXT, now + MIN_GAP + sp.getRandom().nextInt(EXTRA_GAP));
        }
    }

    /** Empieza un juego. Devuelve false si no pudo (p. ej. no hay sitio para la caja). */
    public static boolean start(ServerPlayer p, Type type) {
        if (game(p) != null) {
            return false;
        }
        long now = p.level().getGameTime();
        CompoundTag g = new CompoundTag();
        g.putString("Type", type.name());
        g.putLong("Start", now);
        if (type == Type.HUNT) {
            g.putLong("End", now + HUNT_TICKS);
            g.putInt("Wave", 0);
            CapatazVoice.data(p).put(GAME, g);
            CapatazVoice.say(p, "game.hunt_start");
            bar(p).setProgress(1.0F);
        } else {
            BlockPos crate = crateSpot(p.serverLevel(), p.blockPosition(), p.getRandom());
            if (crate == null) {
                return false;
            }
            startBait(p, crate);
        }
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.4F, 1.6F);
        return true;
    }

    /** El regalo en un sitio concreto (lo usa {@link #start} y las pruebas). */
    public static void startBait(ServerPlayer p, BlockPos crate) {
        long now = p.level().getGameTime();
        CompoundTag g = new CompoundTag();
        g.putString("Type", Type.BAIT.name());
        g.putLong("Start", now);
        g.putLong("Crate", crate.asLong());
        g.putLong("End", now + BAIT_TICKS);
        placeCrate(p.serverLevel(), crate, "capataz_bait");
        if (p.getRandom().nextFloat() >= GIFTS) {
            joke(p.serverLevel(), crate, p.getRandom());
        }
        CapatazVoice.data(p).put(GAME, g);
        CapatazVoice.say(p, "game.bait_start", crate.getX(), crate.getZ());
    }

    /** Avanza el juego en curso (cada segundo). */
    public static void step(ServerPlayer p, long now) {
        CompoundTag g = game(p);
        if (g == null) {
            return;
        }
        ServerLevel level = p.serverLevel();
        if (Type.valueOf(g.getString("Type")) == Type.HUNT) {
            long start = g.getLong("Start"), end = g.getLong("End");
            int due = (int) Math.min(2, (now - start) / WAVE_EVERY);         // oleadas 0, 1, 2
            for (int w = g.getInt("Wave"); w <= due; w++) {
                wave(level, p, w);
                g.putInt("Wave", w + 1);
            }
            bar(p).setProgress(Math.max(0.0F, (end - now) / (float) HUNT_TICKS));
            if (now >= end) {
                finish(p);
                if (p.getRandom().nextFloat() >= GIFTS) {
                    CapatazVoice.say(p, "game.hunt_mock." + p.getRandom().nextInt(MOCKS));   // ni premio ni experiencia
                    return;
                }
                BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset(2, 0, 0));
                if (level.getBlockState(at).canBeReplaced()) {
                    placeCrate(level, at, "capataz_reward");
                }
                level.addFreshEntity(new ExperienceOrb(level, p.getX(), p.getY(), p.getZ(), 30));
                CapatazVoice.say(p, "game.hunt_win");
            }
        } else {
            BlockPos crate = BlockPos.of(g.getLong("Crate"));
            {                                                                  // columna roja para encontrarla (cada segundo)
                for (int i = 0; i < 24; i++) {
                    level.sendParticles(RED, crate.getX() + 0.5, crate.getY() + 1.5 + i, crate.getZ() + 0.5, 1, 0.1, 0.2, 0.1, 0);
                }
            }
            if (p.level() == level && p.blockPosition().closerThan(crate, BAIT_RADIUS)) {
                finish(p);
                ambush(level, p, crate);
                CapatazVoice.say(p, "game.bait_trap");
            } else if (now >= g.getLong("End")) {
                finish(p);
                CapatazVoice.say(p, "game.bait_expired");
            }
        }
    }

    private static void finish(ServerPlayer p) {
        CapatazVoice.data(p).remove(GAME);
        ServerBossEvent b = BARS.remove(p.getUUID());
        if (b != null) {
            b.removeAllPlayers();
        }
    }

    private static ServerBossEvent bar(ServerPlayer p) {
        return BARS.computeIfAbsent(p.getUUID(), id -> {
            ServerBossEvent b = new ServerBossEvent(Component.translatable("capataz.tecnocinetico.game.hunt_bar"),
                    BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
            b.addPlayer(p);
            return b;
        });
    }

    // ------------------------------------------------------------------ oleadas y emboscadas

    private static void wave(ServerLevel level, ServerPlayer p, int w) {
        int n = 3 + w * 2 + (level.getDifficulty() == Difficulty.HARD ? 1 : 0);
        spawnRing(level, p, p.blockPosition(), n, 12, 20);
        if (w == 2) {
            drone(level, p, p.blockPosition());                                  // la última la supervisa un dron
        }
        p.displayClientMessage(Component.translatable("capataz.tecnocinetico.game.hunt_wave", w + 1).withStyle(net.minecraft.ChatFormatting.RED), true);
    }

    private static void ambush(ServerLevel level, ServerPlayer p, BlockPos crate) {
        int n = 5 + (level.getDifficulty() == Difficulty.HARD ? 3 : level.getDifficulty() == Difficulty.NORMAL ? 1 : 0);
        spawnRing(level, p, crate, n, 6, 11);
        if (level.getDifficulty() == Difficulty.HARD) {
            drone(level, p, crate);
        }
    }

    private static void drone(ServerLevel level, ServerPlayer p, BlockPos center) {
        for (int i = 0; i < 12; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                    center.offset((int) (Math.cos(a) * 14), 0, (int) (Math.sin(a) * 14))).above(5);
            Mob m = level.isLoaded(at) && level.getBlockState(at).isAir() ? ModEntities.DRONE.get().create(level) : null;
            if (m != null) {
                enter(level, p, m, at);
                return;
            }
        }
    }

    /** Los Constructores transformados mandan: los tres primeros de cada grupo son uno de cada clase. */
    public static EntityType<? extends Mob> pick(int index, RandomSource r) {
        int roll = index < 3 ? new int[]{0, 3, 5}[index] : r.nextInt(10);
        return roll < 3 ? ModEntities.CORRUPTED_BRAWLER.get() : roll < 5 ? ModEntities.CORRUPTED_FRAME.get()
                : roll < 7 ? ModEntities.CORRUPTED_GUNNER.get() : roll < 8 ? ModEntities.CORRUPTED.get()
                : roll < 9 ? ModEntities.CORRUPTED_SPIDER.get() : ModEntities.CORRUPTED_CREEPER.get();
    }

    private static void enter(ServerLevel level, ServerPlayer p, Mob m, BlockPos at) {
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getRandom().nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        m.getPersistentData().putBoolean(TAG, true);
        level.addFreshEntity(m);
        m.setTarget(p);
        level.sendParticles(RED, m.getX(), m.getY() + 1, m.getZ(), 10, 0.3, 0.6, 0.3, 0);
    }

    /** Lote en un anillo alrededor de {@code center}, en la superficie, ya con el jugador como objetivo. */
    static int spawnRing(ServerLevel level, ServerPlayer p, BlockPos center, int n, int rMin, int rMax) {
        RandomSource r = p.getRandom();
        int made = 0;
        for (int i = 0; i < n * 24 && made < n; i++) {
            // si el anillo está lleno de obstáculos (bosque, ruinas), la segunda mitad de intentos busca más cerca
            int lo = i < n * 12 ? rMin : Math.max(3, rMin / 3), hi = i < n * 12 ? rMax : rMin;
            double a = r.nextDouble() * Math.PI * 2, d = lo + r.nextDouble() * (hi - lo);
            int x = (int) Math.floor(center.getX() + Math.cos(a) * d), z = (int) Math.floor(center.getZ() + Math.sin(a) * d);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (!level.isLoaded(at) || !level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) {
                continue;
            }
            boolean water = !level.getFluidState(at.below()).isEmpty();          // en el agua salen ahogados
            if (water) {
                at = at.below();
            }
            EntityType<? extends Mob> type = water ? ModEntities.CORRUPTED_DROWNED.get()
                    : pick(made, r);
            Mob m = type.create(level);
            if (m == null) {
                continue;
            }
            enter(level, p, m, at);
            made++;
        }
        return made;
    }

    // ------------------------------------------------------------------ cajas

    /** Un sitio al aire libre a 35-60 bloques, sobre terreno natural (no sobre construcciones). */
    @Nullable
    static BlockPos crateSpot(ServerLevel level, BlockPos from, RandomSource r) {
        for (int i = 0; i < 16; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 35 + r.nextDouble() * 25;
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos((int) (from.getX() + Math.cos(a) * d), 0, (int) (from.getZ() + Math.sin(a) * d)));
            BlockState below = level.getBlockState(at.below());
            if (level.isLoaded(at) && level.getBlockState(at).canBeReplaced() && level.getFluidState(at).isEmpty()
                    && (below.is(BlockTags.DIRT) || below.is(BlockTags.SAND) || below.is(BlockTags.BASE_STONE_OVERWORLD)
                    || below.is(Blocks.GRAVEL) || below.is(BlockTags.SNOW) || below.is(BlockTags.TERRACOTTA))) {
                return at;
            }
        }
        return null;
    }

    static void placeCrate(ServerLevel level, BlockPos at, String loot) {
        level.setBlock(at, Blocks.BARREL.defaultBlockState(), 3);
        RandomizableContainerBlockEntity.setLootTable(level, level.getRandom(), at,
                ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "chests/" + loot));
        if (level.getBlockState(at.above()).canBeReplaced()) {
            level.setBlock(at.above(), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true), 2);
        }
    }

    /** Cambia el contenido de la caja por un papel con una burla. */
    public static void joke(ServerLevel level, BlockPos crate, RandomSource r) {
        if (level.getBlockEntity(crate) instanceof RandomizableContainerBlockEntity box) {
            box.setLootTable(null, 0L);
            box.setItem(13, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER)
                    .setHoverName(Component.translatable("capataz.tecnocinetico.game.bait_note." + r.nextInt(MOCKS))));
        }
    }

    // ------------------------------------------------------------------ fin por muerte o salida

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            CompoundTag g = game(p);
            if (g != null) {
                boolean hunt = Type.valueOf(g.getString("Type")) == Type.HUNT;
                finish(p);
                CapatazVoice.say(p, hunt ? "game.hunt_lose" : "game.bait_lose");
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && game(p) != null) {
            finish(p);                                                         // se rindió: no hay premio
        }
    }

    @SubscribeEvent
    public static void command(net.minecraftforge.event.RegisterCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("tecnocapataz")
                .requires(s -> s.hasPermission(2))
                .then(net.minecraft.commands.Commands.literal("juego")
                        .then(net.minecraft.commands.Commands.literal("caceria").executes(ctx -> run(ctx.getSource(), Type.HUNT)))
                        .then(net.minecraft.commands.Commands.literal("regalo").executes(ctx -> run(ctx.getSource(), Type.BAIT)))));
    }

    private static int run(net.minecraft.commands.CommandSourceStack src, Type type) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!start(p, type)) {
            src.sendFailure(Component.literal("Ya hay un juego en curso o no hay sitio para la caja."));
            return 0;
        }
        return 1;
    }
}
