package com.bryanamaya.tecnocinetico.item.custom;

/**
 * Estado del último disparo del jugador local, para la animación de retroceso en primera persona
 * y el retroceso de la corredera. Solo datos (sin clases del cliente): se escribe desde
 * KineticPistolItem en el lado cliente.
 */
public final class GunAnimState {

    /** Ticks que la corredera se queda atrás tras un disparo. */
    public static final int SLIDE_BACK_TICKS = 2;
    /** Ticks que dura la animación de retroceso. */
    public static final int RECOIL_TICKS = 10;

    public static long lastShotTick = Long.MIN_VALUE / 2;
    public static float kickStrength = 1.0F;
    /** Giro lateral de este disparo (-1..1), distinto en cada tiro. */
    public static float roll = 0.0F;

    /** Progreso de apuntar con la mira (0 = cadera, 1 = apuntando) en este tick y en el anterior (para suavizar). */
    public static float aim = 0.0F;
    public static float prevAim = 0.0F;

    private GunAnimState() {}

    public static float aim(float partialTick) {
        return prevAim + (aim - prevAim) * partialTick;
    }

    public static void onShot(long gameTime, float strength, float randomRoll) {
        lastShotTick = gameTime;
        kickStrength = strength;
        roll = randomRoll;
    }

    /** Ticks (con fracción) desde el último disparo. Si el reloj va por detrás (otro mundo), como si hiciera mucho. */
    public static float ticksSinceShot(long gameTime, float partialTick) {
        if (gameTime < lastShotTick) {
            lastShotTick = Long.MIN_VALUE / 2;
        }
        return (gameTime - lastShotTick) + partialTick;
    }

    /** Al salir del mundo: nada de retroceso ni puntería pendientes. */
    public static void reset() {
        lastShotTick = Long.MIN_VALUE / 2;
        kickStrength = 1.0F;
        roll = 0.0F;
        aim = 0.0F;
        prevAim = 0.0F;
    }
}
