package com.bryanamaya.tecnocinetico.lore;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * La voz del Capataz (primera capa del final): comenta, una sola vez y con desprecio, cuando el jugador hace algo de
 * Constructor, cuando muere y, en multijugador, cuando dos jugadores juegan de forma opuesta. Tono (usuario,
 * 2026-12-22): arrogante, condescendiente y retorcido; se cree el mejor jugador que ha existido, ve a los humanos como
 * ratas y nunca es amable. Llega por la red inalámbrica: está en todas partes. Además lleva la cuenta de lo que hace
 * cada jugador para leérsela al final (tercera capa).
 *
 * Todo es por jugador y vive en sus datos persistentes (sobrevive a la muerte); nada estático. Habla como mucho una
 * vez cada {@link #GAP} ticks: lo que ocurra mientras tanto queda pendiente y se dice después.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazVoice {

    /** Observaciones, en el orden en que suelen ocurrir. La clave de texto es capataz.tecnocinetico.&lt;id&gt;. */
    public enum Note {
        BRED("bred"), HELPLESS("helpless"), MINED("mined"), CONFINED("confined"), VILLAGER("villager"),
        GOLEM("golem"), NETHER("nether"), REACTOR("reactor"), BOSS("boss"), FREED("freed"), HERO("hero"),
        DEATH("death"), DEATH_AGAIN("death_again"), RIVAL_GOOD("rival_good"), RIVAL_BAD("rival_bad"),
        SPECTATOR("spectator"), SPECTATOR_BROKEN("spectator_broken"),
        BED("bed"), LOTE("lote"), SURVIVOR("survivor"), SCULK("sculk"),
        COPIED_RANGED("copied_ranged"), COPIED_MELEE("copied_melee"), COPIED_EXPLOSIVE("copied_explosive"), COPIED_FLIGHT("copied_flight");

        public final String id;

        Note(String id) {
            this.id = id;
        }
    }

    /** Contadores para el final (lo que el Capataz le leerá a cada jugador). */
    public static final String KILLS = "Kills", HELPLESS_KILLS = "HelplessKills", BRED_COUNT = "Bred", BRED_KILLED = "BredKilled",
            VILLAGERS_KILLED = "VillagersKilled", CONFINED_TRADES = "ConfinedTrades", MINED_COUNT = "Mined", LOTE_KILLS = "LoteKills",
            NODES_DESTROYED = "NodesDestroyed";

    static final int GAP = 6000;                                   // 5 minutos entre frases
    static final int HELPLESS_NEEDED = 10, BRED_NEEDED = 25, MINED_NEEDED = 10_000, LOTE_NEEDED = 50;
    private static final int ENV_HURT_WINDOW = 200;                // muerte "regalada": daño del entorno en los últimos 10 s
    private static final String ROOT = "TecnocineticoCapataz", SAID = "Said", PENDING = "Pending", LAST = "LastSpoke",
            ENV_HURT = "TecnocineticoEnvHurt", BRED_BY = "TecnocineticoBredBy", REP_TRADED = "TecnocineticoRepTraded",
            ARGS = "Args", LAST_DEATH = "LastDeath", LAST_DEATH_DIM = "LastDeathDim";
    /** Muerte "en el mismo sitio": a menos de este radio de la anterior, en la misma dimensión. */
    static final double SAME_PLACE = 12.0D;

    private CapatazVoice() {}

    // ------------------------------------------------------------------ estado por jugador

    /** Datos del Capataz de este jugador (en PERSISTED_NBT_TAG: se conservan al morir). */
    public static CompoundTag data(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        persisted.put(ROOT, root);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return root;
    }

    public static int count(Player player, String key) {
        return data(player).getInt(key);
    }

    public static int add(Player player, String key) {
        CompoundTag d = data(player);
        int n = d.getInt(key) + 1;
        d.putInt(key, n);
        return n;
    }

    public static boolean said(Player player, Note note) {
        return data(player).getCompound(SAID).getBoolean(note.id);
    }

    public static boolean pending(Player player, Note note) {
        for (Tag t : data(player).getList(PENDING, Tag.TAG_STRING)) {
            if (t.getAsString().equals(note.id)) {
                return true;
            }
        }
        return false;
    }

    /** El jugador hizo algo de Constructor: si es la primera vez, el Capataz lo dirá (ahora o en cuanto pueda). */
    public static void observe(Player player, Note note, String... args) {
        if (player.level().isClientSide || player.isCreative() || player.isSpectator() || said(player, note) || pending(player, note)) {
            return;
        }
        CompoundTag d = data(player);
        if (args.length > 0) {                                             // nombres o cifras que irán en la frase
            ListTag a = new ListTag();
            for (String s : args) {
                a.add(StringTag.valueOf(s));
            }
            CompoundTag all = d.getCompound(ARGS);
            all.put(note.id, a);
            d.put(ARGS, all);
        }
        ListTag list = d.getList(PENDING, Tag.TAG_STRING);
        list.add(StringTag.valueOf(note.id));
        d.put(PENDING, list);
        speakIfReady(player);
    }

    /**
     * Habla YA, sin esperar turno (los juegos del Capataz, que ocurren en el momento). Las observaciones pendientes
     * esperan otro intervalo completo para no amontonarse.
     */
    public static void say(Player player, String id, Object... args) {
        data(player).putLong(LAST, player.level().getGameTime());
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("capataz.tecnocinetico.name").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                    .append(Component.literal(" ")).append(Component.translatable("capataz.tecnocinetico." + id, args)
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
            sp.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.5F, 0.6F);
        }
    }

    /** Dice la primera frase pendiente si ya pasó el tiempo desde la última. Devuelve true si habló. */
    static boolean speakIfReady(Player player) {
        CompoundTag d = data(player);
        ListTag list = d.getList(PENDING, Tag.TAG_STRING);
        long now = player.level().getGameTime();
        if (list.isEmpty() || !player.isAlive() || d.contains(LAST) && now - d.getLong(LAST) < GAP && now >= d.getLong(LAST)) {
            return false;                                                  // muerto: lo dirá al reaparecer
        }
        String id = list.remove(0).getAsString();
        d.put(PENDING, list);
        CompoundTag said = d.getCompound(SAID);
        said.putBoolean(id, true);
        d.put(SAID, said);
        d.putLong(LAST, now);
        ListTag a = d.getCompound(ARGS).getList(id, Tag.TAG_STRING);
        Object[] args = new Object[a.size()];
        for (int i = 0; i < args.length; i++) {
            args[i] = a.getString(i);
        }
        d.getCompound(ARGS).remove(id);
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("capataz.tecnocinetico.name").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                    .append(Component.literal(" ")).append(Component.translatable("capataz.tecnocinetico." + id, args)
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
            sp.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.5F, 0.6F);   // un zumbido que se apaga
        }
        return true;
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp && sp.tickCount % 100 == 0) {
            speakIfReady(sp);
            if (sp.tickCount % 1200 == 0 && sp.server.getPlayerCount() > 1) {      // cada minuto, con compañía
                compare(sp.server.getPlayerList().getPlayers());
            }
        }
    }

    /** Daño sin atacante (caída, cactus, ahogo, lava, aplastamiento): la víctima queda marcada un rato. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hurt(LivingHurtEvent event) {
        if (!event.getEntity().level().isClientSide && event.getSource().getEntity() == null && event.getAmount() > 0) {
            event.getEntity().getPersistentData().putLong(ENV_HURT, event.getEntity().level().getGameTime());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer dead) {
            died(dead);
        }
        if (event.isCanceled() || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim instanceof Player) {
            return;
        }
        add(player, KILLS);
        var tag = victim.getPersistentData();
        if (tag.contains(ENV_HURT) && victim.level().getGameTime() - tag.getLong(ENV_HURT) <= ENV_HURT_WINDOW) {
            if (add(player, HELPLESS_KILLS) >= HELPLESS_NEEDED) {
                observe(player, Note.HELPLESS);                         // la granja de mobs: tú solo das el último golpe
            }
        }
        if (tag.hasUUID(BRED_BY) && tag.getUUID(BRED_BY).equals(player.getUUID())) {
            add(player, BRED_KILLED);
        }
        if (victim instanceof com.bryanamaya.tecnocinetico.entity.bastion.BastionMember) {
            add(player, VILLAGERS_KILLED);
            BastionReputation.add(player, BastionReputation.KILL_BASTION, "killed_bastion");
            observe(player, Note.VILLAGER);
        } else if (victim instanceof AbstractVillager) {
            add(player, VILLAGERS_KILLED);
            BastionReputation.add(player, BastionReputation.KILL_VILLAGER, "killed_villager");
            observe(player, Note.VILLAGER);
        } else if (victim instanceof net.minecraft.world.entity.Mob m && CapatazAdaptation.isLote(m)) {
            int n = add(player, LOTE_KILLS);
            if (n >= LOTE_NEEDED) {
                observe(player, Note.LOTE, String.valueOf(n));             // eran Constructores
            }
        } else if (victim instanceof IronGolem) {
            observe(player, Note.GOLEM);
        } else if (victim instanceof com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity
                || victim instanceof com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity) {
            observe(player, Note.BOSS);
        }
    }

    /** El jugador muere: la primera vez, y la primera vez que vuelve a morir en el mismo sitio. */
    public static void died(Player player) {
        CompoundTag d = data(player);
        String dim = player.level().dimension().location().toString();
        BlockPos pos = player.blockPosition();
        if (d.contains(LAST_DEATH) && dim.equals(d.getString(LAST_DEATH_DIM))
                && BlockPos.of(d.getLong(LAST_DEATH)).distSqr(pos) <= SAME_PLACE * SAME_PLACE) {
            observe(player, Note.DEATH_AGAIN);
        }
        observe(player, Note.DEATH);
        d.putLong(LAST_DEATH, pos.asLong());
        d.putString(LAST_DEATH_DIM, dim);
    }

    /**
     * Multijugador: si entre los jugadores conectados hay uno de reputación baja (Sospechoso o peor) y otro Aliado o
     * más, el Capataz los compara: al "bueno" le echa en cara al otro, y al "malo" le dice que le cae mejor.
     */
    public static void compare(java.util.List<? extends Player> players) {
        for (Player bad : players) {
            if (BastionReputation.get(bad) >= 0) {
                continue;
            }
            for (Player good : players) {
                if (good != bad && BastionReputation.rank(good).atLeast(BastionReputation.Rank.ALLY)) {
                    int harmed = count(bad, VILLAGERS_KILLED) + count(bad, CONFINED_TRADES);
                    observe(good, Note.RIVAL_GOOD, bad.getGameProfile().getName(), String.valueOf(harmed),
                            String.valueOf(count(good, CorralRescue.FREED)));
                    observe(bad, Note.RIVAL_BAD, good.getGameProfile().getName());
                }
            }
        }
    }

    @SubscribeEvent
    public static void bred(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer player && event.getChild() != null) {
            event.getChild().getPersistentData().putUUID(BRED_BY, player.getUUID());
            if (add(player, BRED_COUNT) >= BRED_NEEDED) {
                observe(player, Note.BRED);
            }
        }
    }

    /** Comerciar con un aldeano que no puede moverse (celda de un bloque): la sala de comercio. */
    @SubscribeEvent
    public static void trade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getAbstractVillager() instanceof com.bryanamaya.tecnocinetico.entity.custom.SurvivorEntity) {
            observe(p, Note.SURVIVOR);                                     // un Constructor que se le escapó
        }
        if (event.getEntity() instanceof ServerPlayer player && confined(event.getAbstractVillager())) {
            add(player, CONFINED_TRADES);
            observe(player, Note.CONFINED);
            var tag = event.getAbstractVillager().getPersistentData();
            if (!tag.contains(REP_TRADED)) {                                // una vez por aldeano (y por mundo)
                tag.putBoolean(REP_TRADED, true);
                BastionReputation.add(player, BastionReputation.CONFINED_TRADE, "confined");
            }
        }
    }

    /** ¿Está encerrado? Bloques sólidos en los cuatro lados, a la altura de los pies. */
    public static boolean confined(LivingEntity mob) {
        Level level = mob.level();
        BlockPos feet = mob.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = feet.relative(d);
            if (level.getBlockState(side).getCollisionShape(level, side).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mined(BlockEvent.BreakEvent event) {
        if (!event.isCanceled() && event.getPlayer() instanceof ServerPlayer player && !player.isCreative()
                && add(player, MINED_COUNT) >= MINED_NEEDED) {
            observe(player, Note.MINED);
        }
    }

    /** La primera vez que fija su cama (o un ancla): el Capataz sabe dónde reaparecerá. */
    @SubscribeEvent
    public static void spawnSet(net.minecraftforge.event.entity.player.PlayerSetSpawnEvent event) {
        BlockPos at = event.getNewSpawn();
        if (at != null && !event.isForced() && event.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            observe(player, Note.BED, String.valueOf(at.getX()), String.valueOf(at.getZ()));
        }
    }

    @SubscribeEvent
    public static void travel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getDimension() == Level.NETHER) {
            observe(player, Note.NETHER);
        }
    }
}
