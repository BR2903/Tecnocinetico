package com.bryanamaya.tecnocinetico.nether;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Los disparos y demás ruidos fuertes de los jugadores atraen al Devorador; con silenciador no llegan al volumen mínimo. */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class DevourerHearing {

    private static final float LOUD = 0.9F;

    private DevourerHearing() {}

    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.NETHER || event.getSource() != SoundSource.PLAYERS
                || event.getNewVolume() < LOUD) {
            return;
        }
        Vec3 at = event.getPosition();
        var near = level.getEntitiesOfClass(SlagDevourerEntity.class, new AABB(at, at).inflate(SlagDevourerEntity.SHOT));
        if (near.isEmpty()) {
            return;
        }
        Player p = level.getNearestPlayer(at.x, at.y, at.z, 2.5, false);              // no el impacto: quien dispara
        if (p != null && !p.isCreative() && !p.isSpectator()) {
            near.forEach(d -> d.hearShot(p.position()));
        }
    }
}
