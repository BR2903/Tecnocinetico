package com.bryanamaya.tecnocinetico.lore;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;

/**
 * Reputación de cada jugador con los Bastiones (ciudades de aldeanos libres). Se guarda en los datos del Capataz del
 * jugador ({@link CapatazVoice#data}), así sobrevive a la muerte y sirve para el final (tres finales según el rango,
 * decisión del usuario 2026-12-19).
 * <p>
 * Decisión del usuario: la reputación baja NO cierra el Bastión ni hace que las torres disparen; solo encarece los
 * tratos, oculta los comerciantes de rango y los guardias dejan de ayudarte.
 */
public final class BastionReputation {

    public static final String REP = "BastionRep";
    /** Cambios: liberar un aldeano, matar un aldeano, matar a alguien del Bastión, comerciar con un encerrado. */
    public static final int FREE_VILLAGER = 1, KILL_VILLAGER = -2, KILL_BASTION = -5, CONFINED_TRADE = -1;
    static final int GOSSIP_PER_POINT = 12, GOSSIP_MAX = 200;

    public enum Rank {
        REPUDIATED("repudiated", Integer.MIN_VALUE, ChatFormatting.DARK_RED),
        SUSPECT("suspect", -9, ChatFormatting.RED),
        UNKNOWN("unknown", 0, ChatFormatting.GRAY),
        ALLY("ally", 3, ChatFormatting.GREEN),
        PROTECTOR("protector", 10, ChatFormatting.AQUA),
        HERO("hero", 25, ChatFormatting.GOLD);

        public final String id;
        public final int min;
        public final ChatFormatting color;

        Rank(String id, int min, ChatFormatting color) {
            this.id = id;
            this.min = min;
            this.color = color;
        }

        public static Rank of(int rep) {
            Rank r = REPUDIATED;
            for (Rank k : values()) {
                if (rep >= k.min) {
                    r = k;
                }
            }
            return r;
        }

        public boolean atLeast(Rank other) {
            return ordinal() >= other.ordinal();
        }

        public Component title() {
            return Component.translatable("rank.tecnocinetico.bastion." + id).withStyle(color);
        }
    }

    private BastionReputation() {}

    public static int get(Player player) {
        return CapatazVoice.count(player, REP);
    }

    public static Rank rank(Player player) {
        return Rank.of(get(player));
    }

    /** Suma (o resta) reputación; avisa en la barra y, si cambia de rango, en el chat. Devuelve la nueva. */
    public static int add(Player player, int delta, String reason) {
        CompoundTag data = CapatazVoice.data(player);
        int before = data.getInt(REP), after = before + delta;
        data.putInt(REP, after);
        Rank was = Rank.of(before), now = Rank.of(after);
        player.displayClientMessage(Component.translatable("message.tecnocinetico.rep." + reason,
                        (delta > 0 ? "+" : "") + delta, after)
                .withStyle(delta > 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        if (was != now) {
            player.sendSystemMessage(Component.translatable("message.tecnocinetico.rep.rank", now.title())
                    .withStyle(ChatFormatting.YELLOW));
            if (now == Rank.HERO) {
                CapatazVoice.observe(player, CapatazVoice.Note.HERO);
            }
        }
        return after;
    }

    /** Los aldeanos "han oído hablar" del jugador: rumor positivo o negativo según su reputación. */
    public static void spreadGossip(Player player, Villager v) {
        int rep = get(player);
        var id = player.getUUID();
        GossipType type = rep >= 0 ? GossipType.MINOR_POSITIVE : GossipType.MINOR_NEGATIVE;
        GossipType other = rep >= 0 ? GossipType.MINOR_NEGATIVE : GossipType.MINOR_POSITIVE;
        v.getGossips().remove(id, other);
        int want = Math.min(GOSSIP_MAX, Math.abs(rep) * GOSSIP_PER_POINT);
        int have = v.getGossips().getReputation(id, g -> g == type) / Math.max(1, Math.abs(type.weight));
        if (want > have) {
            v.getGossips().add(id, type, want - have);
        }
    }

    /** Ajuste de precio de los comerciantes del Bastión: -1 % por punto (hasta -30 %), +5 % por punto en negativo (hasta +60 %). */
    public static float priceFactor(int rep) {
        return rep >= 0 ? -Math.min(0.30F, rep * 0.01F) : Math.min(0.60F, -rep * 0.05F);
    }
}
