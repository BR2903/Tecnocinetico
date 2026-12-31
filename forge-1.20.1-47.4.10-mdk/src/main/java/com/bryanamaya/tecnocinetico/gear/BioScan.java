package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Lectura del Bioescáner. El cliente no sabe qué efectos tiene otra criatura ni a quién ataca: lo mira el servidor cada
 * {@link #EVERY} ticks y se lo manda solo a quien lleva el gadget encendido. La vida, la armadura, el fuego, etc. ya los
 * conoce el cliente. De los otros jugadores no se manda nada si se apagó con la tecla ({@link TacticalGear#scanPartners}).
 */
public final class BioScan {

    public static final int RANGE = 20, EVERY = 10;
    private static final int MAX_ENTITIES = 24, MAX_EFFECTS = 12;

    private BioScan() {}

    /** Actitud de la criatura con quien mira. El orden viaja por la red. */
    public enum Mood {
        ATTACKS_YOU(0xFF4B3A), ATTACKS_OTHER(0xFF9A3C), HOSTILE(0xE8705C), NEUTRAL(0xF0CF55), PASSIVE(0x7FD68A),
        YOURS(0x7FD68A), TAMED(0xA9D8B0), HACKED(0x7DD861), PARTNER(0xFFFFFF);

        public final int color;

        Mood(int color) {
            this.color = color;
        }

        public String key() {
            return "hud.tecnocinetico.bio." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** {@code ticks} = -1 si no se acaba. */
    public record Effect(MobEffect effect, int level, int ticks) {}

    /** {@code target}: id de a quién ataca (-1 nadie). {@code damage}: golpe cuerpo a cuerpo (0 si no pega). {@code food}: -1 si no es un jugador. */
    public record Entry(int id, Mood mood, int target, float damage, int food, List<Effect> effects) {

        public void encode(FriendlyByteBuf b) {
            b.writeVarInt(id);
            b.writeEnum(mood);
            b.writeVarInt(target + 1);
            b.writeFloat(damage);
            b.writeByte(food);
            b.writeCollection(effects, (o, e) -> {
                o.writeId(BuiltInRegistries.MOB_EFFECT, e.effect);
                o.writeVarInt(e.level);
                o.writeVarInt(e.ticks + 1);
            });
        }

        public static Entry decode(FriendlyByteBuf b) {
            return new Entry(b.readVarInt(), b.readEnum(Mood.class), b.readVarInt() - 1, b.readFloat(), b.readByte(),
                    b.readList(o -> new Effect(o.readById(BuiltInRegistries.MOB_EFFECT), o.readVarInt(), o.readVarInt() - 1)));
        }
    }

    /** ¿Lleva el Bioescáner en una muñeca, encendido, con batería y sin EMP? */
    public static boolean active(Player p) {
        return TacticalGear.of(p).map(g -> {
            for (int slot : new int[]{TacticalGear.WRIST, TacticalGear.WRIST_RIGHT}) {
                ItemStack s = g.active(p, slot);
                if (s.is(ModItems.BIO_SCANNER.get()) && GadgetItem.hasCharge(s)) {
                    return true;
                }
            }
            return false;
        }).orElse(false);
    }

    /** Solo servidor. */
    public static void tick(ServerPlayer p) {
        if (p.tickCount % EVERY == 0 && active(p)) {
            List<Entry> found = scan(p, TacticalGear.of(p).map(TacticalGear::scanPartners).orElse(false));
            if (!found.isEmpty()) {
                send(p, found);
            }
        }
    }

    private static void send(ServerPlayer p, List<Entry> found) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ModNetwork.BioScanPacket(found));
    }

    /** Tecla de compañeros: cambia si se ve su estado. Devuelve null si no lleva el gadget. */
    @javax.annotation.Nullable
    public static Boolean togglePartners(ServerPlayer p) {
        TacticalGear g = TacticalGear.of(p).orElse(null);
        if (g == null || !g.get(TacticalGear.WRIST).is(ModItems.BIO_SCANNER.get()) && !g.get(TacticalGear.WRIST_RIGHT).is(ModItems.BIO_SCANNER.get())) {
            return null;
        }
        g.setScanPartners(!g.scanPartners());
        if (active(p)) {
            send(p, scan(p, g.scanPartners()));                                       // que se note al momento
        }
        return g.scanPartners();
    }

    /** Lo que se puede leer alrededor, lo más cercano primero. */
    public static List<Entry> scan(Player viewer, boolean partners) {
        List<LivingEntity> near = viewer.level().getEntitiesOfClass(LivingEntity.class, viewer.getBoundingBox().inflate(RANGE),
                e -> readable(viewer, e) && (partners || !(e instanceof Player)));
        near.sort(Comparator.comparingDouble(viewer::distanceToSqr));
        List<Entry> out = new ArrayList<>();
        for (LivingEntity e : near.subList(0, Math.min(MAX_ENTITIES, near.size()))) {
            out.add(read(viewer, e));
        }
        return out;
    }

    /** Vale en los dos lados. Los invisibles no se leen: el Bioescáner no delata a quien se esconde. */
    public static boolean readable(Player viewer, LivingEntity e) {
        return e != viewer && e.isAlive() && !e.isInvisible() && !e.isSpectator() && !(e instanceof ArmorStand)
                && e.distanceToSqr(viewer) <= RANGE * RANGE;
    }

    public static Entry read(Player viewer, LivingEntity e) {
        LivingEntity target = e instanceof Mob m && m.getTarget() != null && m.getTarget().isAlive() ? m.getTarget() : null;
        List<Effect> effects = e.getActiveEffects().stream()
                .sorted(Comparator.comparing((MobEffectInstance i) -> i.getEffect().isBeneficial()).thenComparing(MobEffectInstance::getDescriptionId))
                .limit(MAX_EFFECTS)
                .map(i -> new Effect(i.getEffect(), i.getAmplifier() + 1, i.isInfiniteDuration() ? -1 : i.getDuration())).toList();
        boolean hits = e instanceof Mob && !(e instanceof PracticeDummyEntity) && e.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE);
        return new Entry(e.getId(), mood(viewer, e, target), target == null ? -1 : target.getId(),
                hits ? (float) e.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0,
                e instanceof Player p ? p.getFoodData().getFoodLevel() : -1, effects);
    }

    private static Mood mood(Player viewer, LivingEntity e, @javax.annotation.Nullable LivingEntity target) {
        if (e instanceof Player) {
            return Mood.PARTNER;
        }
        if (target != null) {
            return target == viewer ? Mood.ATTACKS_YOU : Mood.ATTACKS_OTHER;
        }
        if (NetworkHack.hacked(e)) {
            return Mood.HACKED;
        }
        if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) {
            return o.getOwnerUUID().equals(viewer.getUUID()) ? Mood.YOURS : Mood.TAMED;
        }
        if (e instanceof PracticeDummyEntity) {
            return Mood.PASSIVE;
        }
        if (e instanceof NeutralMob || e instanceof Goat) {
            return Mood.NEUTRAL;
        }
        if (e instanceof Enemy) {
            boolean calm = (e.getType() == EntityType.SPIDER || e.getType() == EntityType.CAVE_SPIDER) && e.getLightLevelDependentMagicValue() >= 0.5F
                    || e.getType() == EntityType.PIGLIN && PiglinAi.isWearingGold(viewer);
            return calm ? Mood.NEUTRAL : Mood.HOSTILE;
        }
        // las demás: neutral si devuelve el golpe (guardias de Bastión, llamas, pandas...)
        return e instanceof Mob m && m.targetSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof HurtByTargetGoal)
                ? Mood.NEUTRAL : Mood.PASSIVE;
    }
}
