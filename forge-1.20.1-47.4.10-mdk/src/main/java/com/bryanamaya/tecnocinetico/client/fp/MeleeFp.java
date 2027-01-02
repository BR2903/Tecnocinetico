package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.item.weapon.KineticBladeItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Armas cuerpo a cuerpo en primera persona (Cuchilla Cinética, Machete, Martillo Cinético): el modelo entero del objeto
 * enderezado (mango abajo, a lo largo de +Y, filo o cara de golpe hacia -Z) y los brazos.
 * <ul>
 *   <li>Hojas, a una mano: en guardia; al golpear (o picar), tajo en diagonal de arriba a la derecha hacia abajo a la
 *       izquierda. Cuchilla Cinética: al soltar el tajo de onda (la carga pasa de llena a 0), barrido horizontal amplio.</li>
 *   <li>Pica, a una mano: tumbada hacia delante; al golpear, estocada recta.</li>
 *   <li>Martillo, a dos manos: apoyado; al golpear (o picar), lo levanta por encima del hombro y lo deja caer.</li>
 * </ul>
 * El golpe sigue la animación de ataque de Minecraft ({@code getAttackAnim}); la recuperación del ataque ya baja el arma
 * a través de {@code equip}. Poses: {mano x, y, z (bloques, espacio local), cabeceo, guiñada, alabeo} en fotogramas clave.
 */
final class MeleeFp implements FirstPersonGuns.Animator {

    enum Style { SLASH, HAMMER, PIKE }

    private final Style style;
    /** Lleva el modelo del objeto a la orientación común (mango abajo, filo hacia -Z). */
    private final FpDraw.Part upright;
    private final Vector3f grip, leftGrip;

    // fotogramas clave: t, mano (x, y, z), cabeceo, guiñada, alabeo
    private static final float[][] SLASH_SWING = {
            {0, 0.4F, -0.46F, -0.62F, -40, 10, 25},
            {0.14F, 0.42F, -0.24F, -0.62F, -5, -5, -35},
            {0.28F, 0.24F, -0.4F, -0.8F, -80, 0, 45},
            {0.42F, -0.04F, -0.62F, -0.7F, 40, 0, 125},
            {1, 0.4F, -0.46F, -0.62F, -40, 10, 25}};
    private static final float[][] WAVE_SWING = {
            {0, 0.4F, -0.46F, -0.62F, -40, 10, 25},
            {0.16F, 0.36F, -0.34F, -0.72F, 0, 25, -55},
            {0.5F, -0.14F, -0.34F, -0.72F, 0, 155, -55},
            {1, 0.4F, -0.46F, -0.62F, -40, 10, 25}};
    private static final float[][] HAMMER_SWING = {
            {0, 0.42F, -0.62F, -0.85F, -35, 15, 18},
            {0.24F, 0.36F, -0.22F, -0.5F, 55, 5, 6},
            {0.5F, 0.14F, -0.6F, -0.9F, -100, 5, 4},
            {1, 0.42F, -0.62F, -0.85F, -35, 15, 18}};
    /** Pica: avanza y vuelve sobre su propio eje, sin girar (si gira, parece un golpe hacia abajo); la punta acaba en la mira. */
    private static final float[][] PIKE_STAB = {
            {0, .46F, -.44F, -.62F, -78, 13, 0},
            {.25F, .33F, -.315F, -1.19F, -78, 13, 0},
            {.4F, .33F, -.315F, -1.19F, -78, 13, 0},
            {.75F, .51F, -.49F, -.41F, -78, 13, 0},
            {1, .46F, -.44F, -.62F, -78, 13, 0}};
    private static final float[] PIKE_SPRINT = {0, .46F, -.50F, -.60F, -22, 20, 12};
    private static final float[] SLASH_SPRINT = {0, .34F, -.62F, -.48F, 10, 35, 55};
    private static final float[] HAMMER_SPRINT = {0, .30F, -.66F, -.50F, 30, 40, 45};
    private static final Vector3f R_SHOULDER = new Vector3f(.42F, -.80F, .12F), L_SHOULDER = new Vector3f(-.34F, -.82F, .02F);
    private static final float WAVE_TICKS = 10;

    private int lastCharge = -1;
    private float waveAt = -1000;

    private MeleeFp(Style style, FpDraw.Part upright, Vector3f grip, Vector3f leftGrip) {
        this.style = style;
        this.upright = upright;
        this.grip = grip;
        this.leftGrip = leftGrip;
    }

    /** Hojas construidas en vertical y giradas -45° en Z (weapon_blueprints DIAGONAL); el filo mira a -X. */
    static MeleeFp blade(float gripY) {
        return new MeleeFp(Style.SLASH, new FpDraw.Part().rotY(8, 8, 8, -90).rotZ(8, 8, 8, 45), new Vector3f(8, gripY, 8), null);
    }

    /** Martillo vertical con la cabeza a lo ancho (X): se gira para que una cara de golpe mire a -Z. */
    static MeleeFp hammer() {
        return new MeleeFp(Style.HAMMER, new FpDraw.Part().rotY(8, 8, 8, 90), new Vector3f(8, 3.2F, 8), new Vector3f(8, 7.6F, 8));
    }

    /** Pica de pie con la punta hacia +Y, cogida con una mano por la cinta: el hormigón de atrás hace de contrapeso. */
    static MeleeFp pike() {
        return new MeleeFp(Style.PIKE, new FpDraw.Part(), new Vector3f(8, 7.3F, 8), null);
    }

    @Override
    public List<ResourceLocation> models() {
        return List.of();                                                     // usa el modelo del propio objeto
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        // tajo de onda de la Cuchilla: la carga pasa de llena a 0
        if (d.stack.getItem() instanceof KineticBladeItem) {
            int c = KineticBladeItem.charge(d.stack);
            if (lastCharge == KineticBladeItem.MAX_CHARGE && c == 0) {
                waveAt = now;
            }
            lastCharge = c;
        }
        float a = d.player.getAttackAnim(pt);
        float[][] swing = style == Style.HAMMER ? HAMMER_SWING : style == Style.PIKE ? PIKE_STAB : SLASH_SWING;
        float sinceWave = now - waveAt;
        if (sinceWave >= 0 && sinceWave < WAVE_TICKS) {
            swing = WAVE_SWING;
            a = sinceWave / WAVE_TICKS;
        }
        float[] k = sample(swing, a);
        float sprint = smooth(s.sprint) * (a > 0 ? 0 : 1);
        float[] run = style == Style.HAMMER ? HAMMER_SPRINT : style == Style.PIKE ? PIKE_SPRINT : SLASH_SPRINT;
        for (int i = 1; i < 7; i++) {
            k[i] = Mth.lerp(sprint, k[i], run[i]);
        }
        Vector3f hand = new Vector3f(k[1], k[2] - .6F * equip + Mth.sin(now * .07F) * .003F, k[3]);
        d.root.identity().translate(hand)
                .rotate(Axis.YP.rotationDegrees(k[5])).rotate(Axis.XP.rotationDegrees(k[4])).rotate(Axis.ZP.rotationDegrees(k[6]))
                .translate(-(grip.x / 16 - .5F), -(grip.y / 16 - .5F), -(grip.z / 16 - .5F));

        d.renderItem(upright);
        d.arm(true, hand, R_SHOULDER, d.gunDir(-1, 0, 0));
        if (leftGrip != null) {
            d.arm(false, d.gunPoint(leftGrip.x, leftGrip.y, leftGrip.z), L_SHOULDER, d.gunDir(1, 0, 0));
        }
    }

    /** Pose interpolada (suave) entre los fotogramas clave en el instante t (0..1). */
    private static float[] sample(float[][] keys, float t) {
        for (int i = 0; i < keys.length - 1; i++) {
            float[] a = keys[i], b = keys[i + 1];
            if (t <= b[0]) {
                float f = smooth((t - a[0]) / Math.max(1e-4F, b[0] - a[0]));
                float[] out = new float[7];
                for (int j = 0; j < 7; j++) {
                    out[j] = Mth.lerp(f, a[j], b[j]);
                }
                return out;
            }
        }
        return keys[keys.length - 1].clone();
    }
}
