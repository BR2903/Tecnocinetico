package com.bryanamaya.tecnocinetico.entity.boss;

/**
 * Ataques del Supresor: cuánto duran, en qué tick pegan y sus poses. Generado por tools/suppressor_gen.py desde
 * suppressor_rig.py (no editar a mano). Clase común: la usan la entidad (servidor) y el modelo (cliente).
 */
public final class SuppressorPose {

    public static final int DRILL = 1, CLAW = 2, ECHO = 3, CHARGE = 4, RESEAL = 5, ROAR = 6;
    /** Por id de ataque (0 = ninguno). */
    public static final int[] DURATION = {0, 44, 36, 52, 66, 40, 58}, HIT = {0, 24, 18, 28, 28, 24, 34};
    public static final int BODY = 0, HEAD = 1, JAW = 2, ARM_RIGHT = 3, ARM_LEFT = 4, FOREARM_RIGHT = 5, FOREARM_LEFT = 6, LEG_RIGHT = 7, LEG_LEFT = 8, PARTS = 9;
    public static final float SCALE = 1.7F, DOOR = 118F;
    public static final float[][] OPEN = {{-12F, 0F, 0F}, {-14F, 0F, 5F}, {14F, 0F, 0F}, {4F, 0F, 8F}, {10F, 0F, -26F}, {0F, 0F, 0F}, {-8F, 0F, -14F}, {0F, 0F, 0F}, {0F, 0F, 0F}};
    public static final float[][] FALL = {{34F, 0F, 6F}, {22F, 0F, 8F}, {10F, 0F, 0F}, {-46F, 0F, -6F}, {-44F, 0F, 6F}, {16F, 0F, 0F}, {14F, 0F, 0F}, {0F, 0F, 0F}, {0F, 0F, 0F}};

    /** [ataque][hueso] = {tick, x, y, z, tick, x, y, z...} en grados; vacío si ese hueso no se mueve. */
    private static final float[][][] KEYS = {
            {},
            {{0F, 0F, 0F, 0F, 14F, -6F, 20F, 0F, 19F, -6F, 20F, 0F, 24F, 14F, -24F, 0F, 34F, 12F, -20F, 0F, 44F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 14F, 4F, -16F, 0F, 24F, -12F, 20F, 0F, 34F, -10F, 16F, 0F, 44F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 14F, 4F, 0F, 0F, 24F, 16F, 0F, 0F, 34F, 10F, 0F, 0F, 44F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 14F, 34F, 0F, 8F, 19F, 38F, 0F, 8F, 24F, -62F, 6F, -14F, 34F, -58F, 6F, -14F, 44F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 14F, -20F, 0F, -10F, 24F, 26F, 0F, -14F, 34F, 22F, 0F, -12F, 44F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 14F, -52F, 0F, 0F, 19F, -56F, 0F, 0F, 24F, 18F, 0F, 0F, 34F, 14F, 0F, 0F, 44F, 0F, 0F, 0F},
                    {},
                    {},
                    {}},
            {{0F, 0F, 0F, 0F, 12F, -8F, -24F, 0F, 15F, -8F, -26F, 0F, 20F, 14F, 28F, 0F, 27F, 12F, 24F, 0F, 36F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, 6F, 20F, 0F, 20F, -10F, -22F, 0F, 27F, -8F, -18F, 0F, 36F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, 2F, 0F, 0F, 20F, 18F, 0F, 0F, 27F, 8F, 0F, 0F, 36F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, 14F, 0F, 6F, 20F, 24F, 0F, 10F, 27F, 20F, 0F, 8F, 36F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -78F, -46F, -30F, 15F, -80F, -52F, -32F, 20F, -64F, 48F, 6F, 27F, -52F, 50F, 8F, 36F, 0F, 0F, 0F},
                    {},
                    {0F, 0F, 0F, 0F, 12F, -16F, 0F, 0F, 20F, 4F, 0F, 0F, 27F, 0F, 0F, 0F, 36F, 0F, 0F, 0F},
                    {},
                    {}},
            {{0F, 0F, 0F, 0F, 18F, -22F, 0F, 0F, 23F, -24F, 0F, 0F, 28F, 30F, 0F, 0F, 40F, 27F, 0F, 0F, 52F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 18F, -12F, 0F, 0F, 28F, -24F, 0F, 0F, 40F, -20F, 0F, 0F, 52F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 18F, 14F, 0F, 0F, 28F, 4F, 0F, 0F, 40F, 4F, 0F, 0F, 52F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 18F, -138F, 0F, -12F, 23F, -144F, 0F, -12F, 28F, -48F, 0F, -10F, 40F, -46F, 0F, -10F, 52F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 18F, -138F, 0F, 10F, 23F, -144F, 0F, 10F, 28F, -48F, 0F, 8F, 40F, -46F, 0F, 8F, 52F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 18F, -10F, 0F, 0F, 28F, 20F, 0F, 0F, 40F, 18F, 0F, 0F, 52F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 18F, -10F, 0F, 0F, 28F, 16F, 0F, 0F, 40F, 14F, 0F, 0F, 52F, 0F, 0F, 0F},
                    {},
                    {}},
            {{0F, 0F, 0F, 0F, 12F, 24F, 14F, 0F, 28F, 26F, 10F, 0F, 32F, 22F, -6F, 0F, 54F, 22F, -6F, 0F, 66F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -30F, -10F, 0F, 28F, -30F, -8F, 0F, 54F, -26F, 4F, 0F, 66F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 20F, 6F, 0F, 0F, 30F, 20F, 0F, 0F, 54F, 16F, 0F, 0F, 66F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, 10F, 0F, 4F, 24F, 16F, 0F, 4F, 30F, -66F, 0F, -12F, 54F, -66F, 0F, -12F, 66F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -36F, 0F, -8F, 30F, 36F, 0F, -18F, 54F, 36F, 0F, -18F, 66F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -30F, 0F, 0F, 30F, 14F, 0F, 0F, 54F, 14F, 0F, 0F, 66F, 0F, 0F, 0F},
                    {},
                    {},
                    {}},
            {{0F, 0F, 0F, 0F, 12F, -14F, 0F, 0F, 19F, -16F, 0F, 0F, 24F, 12F, 0F, 0F, 30F, 10F, 0F, 0F, 40F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -18F, 0F, 0F, 24F, 10F, 0F, 0F, 30F, 8F, 0F, 0F, 40F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, 20F, 0F, 0F, 24F, 0F, 0F, 0F, 40F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -20F, 0F, 52F, 19F, -20F, 0F, 58F, 24F, -34F, -30F, -12F, 30F, -34F, -30F, -12F, 40F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -20F, 0F, -52F, 19F, -20F, 0F, -58F, 24F, -34F, 30F, 12F, 30F, -34F, 30F, 12F, 40F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -10F, 0F, 0F, 24F, -44F, 0F, 0F, 30F, -44F, 0F, 0F, 40F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 12F, -10F, 0F, 0F, 24F, -44F, 0F, 0F, 30F, -44F, 0F, 0F, 40F, 0F, 0F, 0F},
                    {},
                    {}},
            {{0F, 0F, 0F, 0F, 20F, -16F, 0F, 0F, 29F, -18F, 0F, 0F, 34F, 14F, 0F, 0F, 48F, 14F, 0F, 0F, 58F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 20F, -26F, 0F, 0F, 29F, -28F, 0F, 0F, 34F, -12F, 0F, 0F, 48F, -12F, 0F, 0F, 58F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 20F, -8F, 0F, 0F, 29F, -10F, 0F, 0F, 34F, 34F, 0F, 0F, 48F, 32F, 0F, 0F, 58F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 20F, -14F, 0F, 10F, 34F, 34F, 0F, 18F, 48F, 32F, 0F, 18F, 58F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 20F, -14F, 0F, -10F, 34F, 34F, 0F, -20F, 48F, 32F, 0F, -20F, 58F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 34F, -16F, 0F, 0F, 48F, -16F, 0F, 0F, 58F, 0F, 0F, 0F},
                    {0F, 0F, 0F, 0F, 34F, -20F, 0F, 0F, 48F, -20F, 0F, 0F, 58F, 0F, 0F, 0F},
                    {},
                    {}},
    };

    private SuppressorPose() {}

    /** Giro añadido (grados) de un hueso en ese momento del ataque. */
    public static void sample(int attack, int part, float tick, float[] out) {
        out[0] = out[1] = out[2] = 0;
        if (attack <= 0 || attack >= KEYS.length) {
            return;
        }
        float[] k = KEYS[attack][part];
        for (int i = 0; i + 7 < k.length; i += 4) {
            if (tick >= k[i] && tick <= k[i + 4]) {
                float t = (tick - k[i]) / (k[i + 4] - k[i]);
                t = t * t * (3 - 2 * t);
                for (int a = 0; a < 3; a++) {
                    out[a] = k[i + 1 + a] + (k[i + 5 + a] - k[i + 1 + a]) * t;
                }
                return;
            }
        }
    }
}
