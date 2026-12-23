package com.bryanamaya.tecnocinetico.lore;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * Cuándo aparece el Espectador: a cada jugador en supervivencia, al aire libre, la primera vez a los 10 minutos y
 * luego cada 15-30 minutos. El turno se guarda en los datos del Capataz del jugador (nada estático). Si no hay sitio
 * libre o el jugador está bajo techo, lo vuelve a intentar a los 10 s.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class CapatazSpectator {

    static final String NEXT = "NextSpectator";
    static final int FIRST = 12000, MIN_GAP = 18000, EXTRA_GAP = 18000;

    private CapatazSpectator() {}

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp) || sp.tickCount % 200 != 0
                || sp.isCreative() || sp.isSpectator() || !sp.isAlive()) {
            return;
        }
        CompoundTag d = CapatazVoice.data(sp);
        long now = sp.level().getGameTime();
        if (!d.contains(NEXT) || d.getLong(NEXT) - now > MIN_GAP + EXTRA_GAP) {   // primera vez (o reloj del mundo cambiado)
            d.putLong(NEXT, now + FIRST);
            return;
        }
        if (now >= d.getLong(NEXT) && sp.level().canSeeSky(sp.blockPosition().above()) && spawnFor(sp) != null) {
            d.putLong(NEXT, now + MIN_GAP + sp.getRandom().nextInt(EXTRA_GAP));
        }
    }

    /** Crea un Espectador para este jugador (si no tiene ya uno) en un punto libre del cielo cercano. */
    @Nullable
    public static SpectatorEntity spawnFor(ServerPlayer sp) {
        ServerLevel level = sp.serverLevel();
        if (!level.getEntitiesOfClass(SpectatorEntity.class, sp.getBoundingBox().inflate(96.0D),
                s -> sp.getUUID().equals(s.owner())).isEmpty()) {
            return null;
        }
        for (int attempt = 0; attempt < 6; attempt++) {
            double a = sp.getRandom().nextDouble() * Math.PI * 2;
            int x = (int) Math.floor(sp.getX() + Math.cos(a) * 14), z = (int) Math.floor(sp.getZ() + Math.sin(a) * 14);
            int y = Math.max((int) sp.getY() + 6, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 3);
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
                continue;
            }
            SpectatorEntity s = ModEntities.SPECTATOR.get().create(level);
            if (s == null) {
                return null;
            }
            s.watch(sp.getUUID());
            s.moveTo(x + 0.5, y, z + 0.5, 0, 0);
            s.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(s);
            CapatazVoice.observe(sp, CapatazVoice.Note.SPECTATOR);
            return s;
        }
        return null;
    }

    @SubscribeEvent
    public static void broken(LivingDeathEvent event) {
        if (event.getEntity() instanceof SpectatorEntity && event.getSource().getEntity() instanceof ServerPlayer p) {
            CapatazVoice.observe(p, CapatazVoice.Note.SPECTATOR_BROKEN);
        }
    }
}
