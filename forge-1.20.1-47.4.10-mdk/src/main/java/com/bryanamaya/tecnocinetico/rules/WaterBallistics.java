package com.bryanamaya.tecnocinetico.rules;

import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * El agua frena las balas (jugadores y enemigos): cuenta el agua que cruza el disparo, no dónde está el tirador. Hasta
 * {@link Loss#safe} bloques de agua el daño es completo; luego baja y en {@link Loss#stop} la bala se para.
 */
public final class WaterBallistics {

    /** Cuánta agua aguanta un proyectil (en bloques). */
    public record Loss(double safe, double stop) {
        public Loss times(double k) {
            return new Loss(safe * k, stop * k);
        }
    }

    public static final Loss BULLET = new Loss(6, 16), SHOTGUN = new Loss(2, 5), CANNON = new Loss(10, 28), RAIL = new Loss(20, 120);
    /** La munición cinética empuja la bala: el doble de alcance bajo el agua. */
    public static final double KINETIC = 2.0D;
    private static final double STEP = 0.5D;

    private WaterBallistics() {}

    public static boolean inWater(BlockGetter level, Vec3 p) {
        BlockPos pos = BlockPos.containing(p);
        var fluid = level.getFluidState(pos);
        return fluid.is(FluidTags.WATER) && p.y < pos.getY() + fluid.getHeight(level, pos);
    }

    /** Bloques de agua entre dos puntos. */
    public static double water(BlockGetter level, Vec3 from, Vec3 to) {
        double len = to.distanceTo(from), wet = 0;
        for (double d = STEP / 2; d < len; d += STEP) {
            if (inWater(level, from.lerp(to, d / len))) {
                wet += Math.min(STEP, len - d + STEP / 2);
            }
        }
        return wet;
    }

    /** Fracción del daño que le queda al disparo al llegar a {@code at}. */
    public static float factor(BlockGetter level, Vec3 from, Vec3 at, Loss loss) {
        return (float) Math.max(0, Math.min(1, (loss.stop - water(level, from, at)) / (loss.stop - loss.safe)));
    }

    /** Punto donde el agua para la bala, o el mismo {@code to} si llega. */
    public static Vec3 stop(BlockGetter level, Vec3 from, Vec3 to, Loss loss) {
        double len = to.distanceTo(from), wet = 0;
        for (double d = STEP / 2; d < len; d += STEP) {
            Vec3 p = from.lerp(to, d / len);
            if (inWater(level, p) && (wet += STEP) >= loss.stop) {
                return p;
            }
        }
        return to;
    }

    /** Primer punto con agua del recorrido, o null. */
    @javax.annotation.Nullable
    public static Vec3 entry(BlockGetter level, Vec3 from, Vec3 to) {
        double len = to.distanceTo(from);
        for (double d = 0; d < len; d += STEP) {
            Vec3 p = from.lerp(to, d / len);
            if (inWater(level, p)) {
                return p;
            }
        }
        return null;
    }

    /** Rastro de burbujas del tramo bajo el agua (un solo paquete). */
    public static void bubbles(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 a = entry(level, from, to), b = a == null ? null : entry(level, to, from);
        if (b != null) {
            ParticleShapes.line(level, ParticleTypes.BUBBLE, a, b, Math.max(1, (int) (a.distanceTo(b) * 2)));
        }
    }
}
