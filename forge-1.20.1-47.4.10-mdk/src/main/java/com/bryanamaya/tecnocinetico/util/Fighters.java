package com.bryanamaya.tecnocinetico.util;

import com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity;
import com.bryanamaya.tecnocinetico.item.armor.CapatazArmor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Quién cuenta como jugador para los enemigos: los de supervivencia vivos y el Maniquí de Práctica. Las máquinas y los
 * jefes que buscan objetivo por su cuenta (sin las metas de vanilla) deben usar esta clase.
 */
public final class Fighters {

    private Fighters() {}

    public static boolean valid(@Nullable LivingEntity e) {
        return e != null && e.isAlive() && (e instanceof PracticeDummyEntity || e instanceof Player p && !p.isCreative() && !p.isSpectator());
    }

    public static List<PracticeDummyEntity> dummies(Level level, AABB box) {
        return level.getEntitiesOfClass(PracticeDummyEntity.class, box);
    }

    /** ¿Hay alguien con quien pelear en la caja? */
    public static boolean anyone(Level level, AABB box) {
        return level.players().stream().anyMatch(p -> valid(p) && box.contains(p.position())) || !dummies(level, box).isEmpty();
    }

    public static int count(Level level, AABB box) {
        return (int) level.players().stream().filter(p -> valid(p) && box.contains(p.position())).count() + dummies(level, box).size();
    }

    /** El jugador válido más cercano (sin quien esté en tregua con la armadura del Capataz); si no hay ninguno, el maniquí más cercano. */
    @Nullable
    public static LivingEntity nearest(Mob seeker, double range, boolean mustSee) {
        LivingEntity best = null;
        double bestD = range * range;
        for (Player p : seeker.level().players()) {
            double d = p.distanceToSqr(seeker);
            if (d < bestD && valid(p) && !CapatazArmor.truce(seeker, p) && (!mustSee || seeker.getSensing().hasLineOfSight(p))) {
                best = p;
                bestD = d;
            }
        }
        if (best != null) {
            return best;
        }
        for (PracticeDummyEntity e : dummies(seeker.level(), seeker.getBoundingBox().inflate(range))) {
            double d = e.distanceToSqr(seeker);
            if (d < bestD && (!mustSee || seeker.getSensing().hasLineOfSight(e))) {
                best = e;
                bestD = d;
            }
        }
        return best;
    }
}
