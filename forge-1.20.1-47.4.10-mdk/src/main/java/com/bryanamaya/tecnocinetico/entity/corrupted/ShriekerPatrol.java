package com.bryanamaya.tecnocinetico.entity.corrupted;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.lore.CapatazVoice;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import com.bryanamaya.tecnocinetico.util.Fighters;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.warden.WardenSpawnTracker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Patrulla del Lote que acude al aviso máximo de un chillador de sculk, en lugar del Warden (ver {@link CorruptionSpawns#noWardens}):
 * el Capataz ocupó las ciudades antiguas tras exterminarlos. Cuatro enemigos, dos más por cada otro jugador cerca (hasta ocho).
 * <p>
 * No es una granja: no llega otra mientras quede alguno vivo cerca ni antes de {@link #COOLDOWN} ticks, y los avisos vuelven a cero.
 */
public final class ShriekerPatrol {

    public static final int RANGE = 48, COOLDOWN = 3600, BASE = 4, PER_PLAYER = 2, MAX = 8;
    private static final double MIN_DISTANCE = 7;
    private static final String MEMBER = "TecnocineticoShriekerPatrol", NEXT = "TecnocineticoNextShriekerPatrol";

    private ShriekerPatrol() {}

    public static boolean member(Mob m) {
        return m.getPersistentData().getBoolean(MEMBER);
    }

    /** La hace aparecer alrededor del sitio donde iba a salir el Warden. Devuelve los enemigos creados. */
    public static List<Mob> summon(ServerLevel level, Vec3 at) {
        List<Mob> out = new ArrayList<>();
        List<ServerPlayer> players = level.getPlayers(p -> Fighters.valid(p) && p.distanceToSqr(at) < RANGE * RANGE);
        long now = level.getGameTime();
        if (players.isEmpty() || level.getDifficulty() == Difficulty.PEACEFUL || players.stream().anyMatch(p -> now < p.getPersistentData().getLong(NEXT))
                || !level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(RANGE), ShriekerPatrol::member).isEmpty()) {
            return out;
        }
        List<EntityType<? extends Mob>> squad = List.of(ModEntities.CORRUPTED_BRAWLER.get(), ModEntities.CORRUPTED_GUNNER.get(),
                ModEntities.CORRUPTED.get(), ModEntities.CORRUPTED_FRAME.get());
        int size = Math.min(MAX, BASE + PER_PLAYER * (players.size() - 1));
        for (int i = 0; i < size; i++) {
            Mob mob = squad.get(i % squad.size()).create(level);
            if (mob == null || !place(level, mob, at, players)) {
                continue;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
            mob.getPersistentData().putBoolean(MEMBER, true);
            if (!level.addFreshEntity(mob)) {
                continue;
            }
            mob.setTarget(players.stream().min(java.util.Comparator.comparingDouble(mob::distanceToSqr)).orElseThrow());
            level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1, mob.getZ(), 12, .3, .6, .3, .02);
            out.add(mob);
        }
        if (!out.isEmpty()) {
            level.playSound(null, at.x, at.y, at.z, ModSounds.DRONE_ALERT.get(), SoundSource.HOSTILE, 3.0F, 0.6F);
            for (ServerPlayer p : players) {
                p.getPersistentData().putLong(NEXT, now + COOLDOWN);
                p.getWardenSpawnTracker().ifPresent(WardenSpawnTracker::reset);
                p.displayClientMessage(Component.translatable("message.tecnocinetico.shrieker_patrol").withStyle(ChatFormatting.RED), true);
                CapatazVoice.observe(p, CapatazVoice.Note.SCULK);
            }
        }
        return out;
    }

    /** Un hueco con suelo cerca, pero no encima de nadie. Si no lo hay, donde iba a salir el Warden. */
    private static boolean place(ServerLevel level, Mob mob, Vec3 at, List<ServerPlayer> players) {
        for (int tries = 0; tries < 40; tries++) {
            BlockPos.MutableBlockPos p = BlockPos.containing(at).offset(level.random.nextInt(21) - 10, 4, level.random.nextInt(21) - 10).mutable();
            for (int dy = 0; dy < 10; dy++, p.move(0, -1, 0)) {
                BlockPos below = p.below();
                if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP) || !level.getFluidState(p).isEmpty()) {
                    continue;
                }
                mob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, level.random.nextFloat() * 360, 0);
                if (level.noCollision(mob) && players.stream().allMatch(e -> e.distanceTo(mob) >= MIN_DISTANCE)) {
                    return true;
                }
            }
        }
        mob.moveTo(at.x, at.y, at.z, 0, 0);
        return level.noCollision(mob);
    }
}
