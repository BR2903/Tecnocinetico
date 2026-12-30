package com.bryanamaya.tecnocinetico.entity.boss;

/**
 * Poses de los seis brazos de la Draga, en matemáticas puras (sin clases de Minecraft): las usan el servidor (zonas de
 * golpe, barrido y agarre) y el modelo del cliente, así lo que se ve es lo que pega. También las lee la vista previa.
 * <p>Unidades del modelo: 1 = {@link #BLOCK} bloques (el renderer escala 2 x {@link #SCALE}), Y hacia abajo, frente -Z, origen en el centro del
 * casco ({@link #CENTER} bloques sobre los pies). Cada brazo son {@link #SEGMENTS} tramos de {@link #LENGTH}, con dos
 * ángulos por tramo (giro y cabeceo, en grados).
 */
public final class DredgerPose {

    public static final int ARMS = 6, SEGMENTS = 6;
    public static final float LENGTH = 8.5F, TIP = 9.0F;
    /** Tamaño respecto al diseño original (usuario, 2026-12-30: más grande). Lo siguen el dibujo, las zonas de golpe y los alcances. */
    public static final float SCALE = 1.5F;
    /** Bloques que mide una unidad del modelo. */
    public static final double BLOCK = SCALE / 8.0D;
    /** Altura del centro del casco sobre los pies, en bloques. */
    public static final double CENTER = 1.7D * SCALE;
    /** Boca (triturador), en unidades del modelo. */
    public static final float MOUTH_Z = -24.0F;

    /** Hombro de cada brazo. Pares = lado +X del modelo; 0-1 arriba, 2-3 en medio, 4-5 abajo. */
    public static final float[][] BASE = {{12, -8, -12.5F}, {-12, -8, -12.5F}, {13.5F, 2, -12.5F}, {-13.5F, 2, -12.5F}, {10, 10, -12.5F}, {-10, 10, -12.5F}};

    // ataques (los mismos números que DredgerEntity)
    public static final int NONE = 0, SWEEP = 1, GRAB = 2, WHIRL = 3, SCRAP = 4, BITE = 5, HOLD = 6, STUNNED = 7;
    /** Parte del ataque que es aviso; el resto es el golpe. */
    public static final float HIT = 0.7F;

    private DredgerPose() {}

    public static int side(int arm) {
        return arm % 2 == 0 ? 1 : -1;
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static float lerp(float k, float a, float b) {
        return a + (b - a) * k;
    }

    private static float[] idle(int arm, float age) {
        int d = side(arm), row = arm / 2;
        float[] a = new float[SEGMENTS * 2];
        for (int j = 0; j < SEGMENTS; j++) {
            float wave = (float) Math.sin(age * 0.07F + arm * 1.9F - j * 0.8F) * 3.0F;
            float yaw = row == 0 ? 11 : row == 1 ? 13 : 6;
            float pitch = row == 0 ? 13 : row == 1 ? (j < 2 ? 9 : -8) : (j < 1 ? 8 : -9);
            a[2 * j] = yaw * d + wave * 0.6F;
            a[2 * j + 1] = pitch + wave;
        }
        a[0] += (row == 0 ? -74 : row == 1 ? -88 : -62) * d;
        a[1] += row == 0 ? -46 : row == 1 ? -6 : 22;
        return a;
    }

    /** Todo el brazo recto hacia un giro y un cabeceo, con una curva pareja en cada tramo. */
    private static float[] straight(float yaw, float pitch, float bendYaw, float bendPitch) {
        float[] a = new float[SEGMENTS * 2];
        for (int j = 1; j < SEGMENTS; j++) {
            a[2 * j] = bendYaw;
            a[2 * j + 1] = bendPitch;
        }
        a[0] = yaw;
        a[1] = pitch;
        return a;
    }

    private static float[] mix(float k, float[] a, float[] b) {
        float[] r = new float[a.length];
        for (int i = 0; i < r.length; i++) {
            r[i] = lerp(k, a[i], b[i]);
        }
        return r;
    }

    /**
     * Pose que busca un brazo.
     *
     * @param t      avance del ataque (0 a 1; el golpe empieza en {@link #HIT})
     * @param active brazo que ataca (barrido y agarre)
     * @param aim    giro y cabeceo desde el hombro hasta el punto fijado (ver {@link #aim})
     */
    public static float[] target(int arm, int attack, float t, int active, float[] aim, float age) {
        int d = side(arm);
        float warn = smooth(t / HIT), hit = smooth((t - HIT) / (1 - HIT));
        float[] rest = idle(arm, age);
        switch (attack) {
            case SWEEP -> {
                if (arm != active) {
                    return rest;
                }
                float lag = t > HIT ? -7 * d * (1 - hit) : 0;                       // la punta se queda atrás al arrancar
                float level = (float) Math.toDegrees(Math.atan2(-BASE[arm][1], 50));   // la punta, a la altura del casco
                float swing = Math.max(0, (t - HIT) / (1 - HIT));
                return mix(warn, rest, straight(lerp(swing, -125, 65) * d, level, lag, 0));
            }
            case GRAB -> {
                if (arm != active) {
                    return rest;
                }
                float[] cocked = straight(aim[0] - 55 * d, aim[1] - 15, 0, 0);
                cocked[2] = 80 * d;                                                 // plegado en zigzag, listo para salir
                cocked[4] = -95 * d;
                cocked[6] = 95 * d;
                cocked[8] = -60 * d;
                return t < HIT ? mix(warn, rest, cocked) : straight(aim[0], aim[1], 0, 0);
            }
            case HOLD -> {
                if (arm != active) {
                    return rest;
                }
                // se enrosca hacia la boca: del brazo estirado al triturador
                float[] curl = straight(-78 * d, -BASE[arm][1] * 0.4F, 36 * d, 0);
                return mix(smooth(t / 0.85F), straight(aim[0], aim[1], 0, 0), curl);
            }
            case WHIRL -> {
                float wave = (float) Math.sin(age * 0.35F + arm) * 5;
                float[] open = straight((arm / 2 == 1 ? -98 : -80) * d, (arm / 2 - 1) * 38, -7 * d, wave);
                return mix(smooth(t / 0.3F), rest, open);
            }
            case SCRAP -> {
                float[] back = straight(-60 * d, -62 + arm / 2 * 22, 10 * d, -12);
                float[] thrown = straight(-22 * d, 6 - arm / 2 * 6, 2 * d, 3);
                return mix(hit, mix(warn, rest, back), thrown);
            }
            case BITE -> {
                float[] open = straight(-86 * d, (arm / 2 - 1) * 24, 5 * d, 0);
                float[] shut = straight(-38 * d, (arm / 2 - 1) * 16, 17 * d, 0);
                return mix(hit, mix(warn, rest, open), shut);
            }
            case STUNNED -> {
                float[] limp = straight(-70 * d, 30 - arm / 2 * 8, 4 * d, 9);
                return mix(0.9F, rest, limp);
            }
            default -> {
                return rest;
            }
        }
    }

    /** Lo rápido que el brazo sigue a su pose (por tick). */
    public static float follow(int attack, float t, boolean active) {
        if (active && attack == SWEEP && t > HIT) {
            return 0.85F;
        }
        return active && attack == GRAB && t > HIT || (attack == BITE || attack == SCRAP) && t > HIT ? 0.55F : 0.22F;
    }

    /** Articulaciones del brazo desde el hombro hasta la punta de la herramienta: {@link #SEGMENTS} + 2 puntos. */
    public static double[][] joints(int arm, float[] a) {
        double[][] out = new double[SEGMENTS + 2][];
        double[] p = {BASE[arm][0], BASE[arm][1], BASE[arm][2]};
        double[][] m = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        out[0] = p.clone();
        for (int j = 0; j < SEGMENTS; j++) {
            double w = Math.toRadians(a[2 * j]), q = Math.toRadians(a[2 * j + 1]);
            double cw = Math.cos(w), sw = Math.sin(w), cq = Math.cos(q), sq = Math.sin(q);
            double[][] r = {{cw, sw * sq, sw * cq}, {0, cq, -sq}, {-sw, cw * sq, cw * cq}};    // Ry * Rx, como ModelPart
            double[][] n = new double[3][3];
            for (int i = 0; i < 3; i++) {
                for (int k = 0; k < 3; k++) {
                    n[i][k] = m[i][0] * r[0][k] + m[i][1] * r[1][k] + m[i][2] * r[2][k];
                }
            }
            m = n;
            for (int i = 0; i < 3; i++) {
                p[i] -= m[i][2] * LENGTH;
            }
            out[j + 1] = p.clone();
        }
        out[SEGMENTS + 1] = new double[]{p[0] - m[0][2] * TIP, p[1] - m[1][2] * TIP, p[2] - m[2][2] * TIP};
        return out;
    }

    /** Giro y cabeceo desde el hombro del brazo hasta un punto del modelo. */
    public static float[] aim(int arm, double[] at) {
        double x = at[0] - BASE[arm][0], y = at[1] - BASE[arm][1], z = at[2] - BASE[arm][2];
        return new float[]{(float) Math.toDegrees(Math.atan2(-x, -z)), (float) Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)))};
    }

    /** Del modelo al mundo, relativo a los pies de la Draga (bloques). */
    public static double[] toWorld(double[] m, float yaw, float pitch) {
        double p = Math.toRadians(pitch), c = Math.cos(p), s = Math.sin(p);
        double y = m[1] * c - m[2] * s, x = -m[0] * BLOCK, z = (m[1] * s + m[2] * c) * BLOCK;
        double a = Math.toRadians(180 - yaw), ca = Math.cos(a), sa = Math.sin(a);
        return new double[]{x * ca + z * sa, CENTER - y * BLOCK, -x * sa + z * ca};
    }

    /** Del mundo (relativo a los pies) al modelo. */
    public static double[] toModel(double[] w, float yaw, float pitch) {
        double a = Math.toRadians(180 - yaw), ca = Math.cos(a), sa = Math.sin(a);
        double x = w[0] * ca - w[2] * sa, z = (w[0] * sa + w[2] * ca) / BLOCK, y = (CENTER - w[1]) / BLOCK;
        double p = Math.toRadians(pitch), c = Math.cos(p), s = Math.sin(p);
        return new double[]{-x / BLOCK, y * c + z * s, -y * s + z * c};
    }

    /** Distancia (en bloques) de un punto del modelo al brazo, sin contar el primer tramo. */
    public static double distance(double[][] joints, double[] p) {
        double best = Double.MAX_VALUE;
        for (int j = 1; j < joints.length - 1; j++) {
            double[] a = joints[j], b = joints[j + 1];
            double ab = 0, ap = 0;
            for (int i = 0; i < 3; i++) {
                ab += (b[i] - a[i]) * (b[i] - a[i]);
                ap += (p[i] - a[i]) * (b[i] - a[i]);
            }
            double k = Math.max(0, Math.min(1, ap / ab)), d = 0;
            for (int i = 0; i < 3; i++) {
                double e = p[i] - a[i] - (b[i] - a[i]) * k;
                d += e * e;
            }
            best = Math.min(best, d);
        }
        return Math.sqrt(best) * BLOCK;
    }
}
