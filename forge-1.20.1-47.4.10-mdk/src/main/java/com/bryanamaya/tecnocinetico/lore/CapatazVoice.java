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
 * La voz del Capataz (lore de 2026-12-18, primera capa del final): toma nota, con pocas frases frías, la primera vez
 * que el jugador hace algo de Constructor (lo mismo que la IA aprendió de ellos). No explica nada: el jugador debe
 * darse cuenta solo. Además lleva la cuenta de lo que hace cada jugador para leérsela al final (tercera capa).
 *
 * Todo es por jugador y vive en sus datos persistentes (sobrevive a la muerte); nada estático. Habla como mucho una
 * vez cada {@link #GAP} ticks: lo que ocurra mientras tanto queda pendiente y se dice después.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazVoice {

    /** Observaciones, en el orden en que suelen ocurrir. La clave de texto es capataz.tecnocinetico.&lt;id&gt;. */
    public enum Note {
        BRED("bred"), HELPLESS("helpless"), MINED("mined"), CONFINED("confined"), VILLAGER("villager"),
        GOLEM("golem"), NETHER("nether"), REACTOR("reactor"), BOSS("boss"), FREED("freed"), HERO("hero");

        public final String id;

        Note(String id) {
            this.id = id;
        }
    }

    /** Contadores para el final (lo que el Capataz le leerá a cada jugador). */
    public static final String KILLS = "Kills", HELPLESS_KILLS = "HelplessKills", BRED_COUNT = "Bred", BRED_KILLED = "BredKilled",
            VILLAGERS_KILLED = "VillagersKilled", CONFINED_TRADES = "ConfinedTrades", MINED_COUNT = "Mined";

    static final int GAP = 6000;                                   // 5 minutos entre frases
    static final int HELPLESS_NEEDED = 10, BRED_NEEDED = 25, MINED_NEEDED = 10_000;
    private static final int ENV_HURT_WINDOW = 200;                // muerte "regalada": daño del entorno en los últimos 10 s
    private static final String ROOT = "TecnocineticoCapataz", SAID = "Said", PENDING = "Pending", LAST = "LastSpoke",
            ENV_HURT = "TecnocineticoEnvHurt", BRED_BY = "TecnocineticoBredBy", REP_TRADED = "TecnocineticoRepTraded";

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

    private static int add(Player player, String key) {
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
    public static void observe(Player player, Note note) {
        if (player.level().isClientSide || player.isCreative() || player.isSpectator() || said(player, note) || pending(player, note)) {
            return;
        }
        CompoundTag d = data(player);
        ListTag list = d.getList(PENDING, Tag.TAG_STRING);
        list.add(StringTag.valueOf(note.id));
        d.put(PENDING, list);
        speakIfReady(player);
    }

    /** Dice la primera frase pendiente si ya pasó el tiempo desde la última. Devuelve true si habló. */
    static boolean speakIfReady(Player player) {
        CompoundTag d = data(player);
        ListTag list = d.getList(PENDING, Tag.TAG_STRING);
        long now = player.level().getGameTime();
        if (list.isEmpty() || d.contains(LAST) && now - d.getLong(LAST) < GAP && now >= d.getLong(LAST)) {
            return false;
        }
        String id = list.remove(0).getAsString();
        d.put(PENDING, list);
        CompoundTag said = d.getCompound(SAID);
        said.putBoolean(id, true);
        d.put(SAID, said);
        d.putLong(LAST, now);
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("capataz.tecnocinetico.name").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                    .append(Component.literal(" ")).append(Component.translatable("capataz.tecnocinetico." + id)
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
        } else if (victim instanceof IronGolem) {
            observe(player, Note.GOLEM);
        } else if (victim instanceof com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity
                || victim instanceof com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity) {
            observe(player, Note.BOSS);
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

    @SubscribeEvent
    public static void travel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getDimension() == Level.NETHER) {
            observe(player, Note.NETHER);
        }
    }
}
