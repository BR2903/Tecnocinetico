package com.bryanamaya.tecnocinetico.lore;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Aldeanos del Corral del Capataz y reputación con los Bastiones (decisión del usuario, 2026-12-19: al liberarlos se
 * van y dan reputación).
 * <ul>
 * <li>Los aldeanos de las celdas llevan {@link #CORRAL}: los mobs de la IA no los atacan (son su existencia).</li>
 * <li>Si dejan de estar encerrados (el jugador rompe los barrotes) con un jugador cerca, ese jugador los libera: el
 * aldeano huye "hacia el Bastión más cercano" y desaparece cuando nadie lo ve; el jugador gana un punto de
 * {@link #REP} y el Capataz toma nota.</li>
 * <li>La reputación abarata los tratos con CUALQUIER aldeano: al abrir el comercio se le pone un rumor positivo de ese
 * jugador (MINOR_POSITIVE, {@link #REP_GOSSIP} por punto, hasta 200).</li>
 * </ul>
 * Todo por entidad y por jugador (datos persistentes): nada estático, funciona en multijugador.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CorralRescue {

    public static final String CORRAL = "TecnocineticoCorral", FLEEING = "TecnocineticoFleeing", REP = "BastionRep",
            FREED = "Freed";
    static final int REP_GOSSIP = 12, FLEE_TICKS = 400;
    private static final double RESCUER_RANGE = 12.0D;

    private CorralRescue() {}

    public static int reputation(Player player) {
        return CapatazVoice.count(player, REP);
    }

    // ------------------------------------------------------------------ celdas

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof AbstractVillager v) || !(v.level() instanceof ServerLevel level) || v.tickCount % 20 != 0) {
            return;
        }
        CompoundTag tag = v.getPersistentData();
        if (tag.getBoolean(CORRAL)) {
            if (CapatazVoice.confined(v)) {
                return;
            }
            Player rescuer = level.getNearestPlayer(v, RESCUER_RANGE);
            if (rescuer != null && !rescuer.isSpectator()) {
                free(rescuer, v);
            }
        } else if (tag.contains(FLEEING)) {
            flee(level, v, tag);
        }
    }

    /** El aldeano sale de su celda: huye y el jugador gana reputación con los Bastiones. */
    public static void free(Player player, AbstractVillager v) {
        CompoundTag tag = v.getPersistentData();
        tag.remove(CORRAL);
        tag.putInt(FLEEING, 0);
        Vec3 away = v.position().subtract(player.position());
        away = new Vec3(away.x, 0, away.z);
        away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
        tag.putDouble("FleeX", v.getX() + away.x * 48);
        tag.putDouble("FleeZ", v.getZ() + away.z * 48);
        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, FLEE_TICKS, 1, false, false));
        CompoundTag data = CapatazVoice.data(player);
        int rep = data.getInt(REP) + 1;
        data.putInt(REP, rep);
        data.putInt(FREED, data.getInt(FREED) + 1);
        player.displayClientMessage(Component.translatable("message.tecnocinetico.villager_freed", rep)
                .withStyle(ChatFormatting.GREEN), true);
        v.level().playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        ((ServerLevel) v.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.2, v.getZ(), 8, 0.4, 0.4, 0.4, 0);
        CapatazVoice.observe(player, CapatazVoice.Note.FREED);
    }

    private static void flee(ServerLevel level, AbstractVillager v, CompoundTag tag) {
        int t = tag.getInt(FLEEING) + 20;
        tag.putInt(FLEEING, t);
        var goal = net.minecraft.core.BlockPos.containing(tag.getDouble("FleeX"), v.getY(), tag.getDouble("FleeZ"));
        // el aldeano anda con su "cerebro": se le da el destino como memoria (si no, la rutina lo pisa)
        v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET,
                new net.minecraft.world.entity.ai.memory.WalkTarget(goal, 0.7F, 3));
        if (t >= FLEE_TICKS && level.getNearestPlayer(v, 24) == null) {
            v.discard();                                                     // llegó al Bastión (ya no lo ve nadie)
        }
    }

    /** Los mobs de la IA no tocan su existencia: ni aldeanos encerrados en el Corral ni los que huyen. */
    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        LivingEntity t = event.getNewTarget();
        if (t instanceof AbstractVillager && t.getPersistentData().getBoolean(CORRAL) && event.getEntity() instanceof Enemy) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ reputación

    @SubscribeEvent
    public static void trade(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || !(event.getTarget() instanceof Villager v)) {
            return;
        }
        int want = Math.min(200, reputation(event.getEntity()) * REP_GOSSIP);
        if (want <= 0) {
            return;
        }
        var id = event.getEntity().getUUID();
        int have = v.getGossips().getReputation(id, g -> g == GossipType.MINOR_POSITIVE);
        if (have < want) {
            v.getGossips().add(id, GossipType.MINOR_POSITIVE, want - have);   // los Bastiones hablan bien de ti
        }
    }
}
