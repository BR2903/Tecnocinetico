package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.item.weapon.KineticGlovesItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Guantes Cinéticos en primera persona: los dos puños en guardia. Cada golpe lanza un directo, alternando derecha e
 * izquierda (cada mano con su propio reloj: a ritmo rápido una vuelve mientras sale la otra). Golpe de Pistón (la carga
 * pasa de llena a 0): la derecha se echa atrás y sale con todo. Con la carga llena brilla la ventana de los pistones.
 * Poses de la mano derecha: {t, x, y, z, giro de la palma (0 hacia dentro, 1 hacia abajo)}; la izquierda es su espejo.
 */
final class GlovesFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation[] GLOVE = {FpDraw.part("kinetic_gloves_right"), FpDraw.part("kinetic_gloves_left")},
            LIT = {FpDraw.part("kinetic_gloves_right_lit"), FpDraw.part("kinetic_gloves_left_lit")};

    private static final float[][] JAB = {
            {0, .36F, -.36F, -.72F, 0},
            {.35F, .07F, -.13F, -1.05F, 1},
            {.5F, .07F, -.13F, -1.03F, 1},
            {1, .36F, -.36F, -.72F, 0}};
    private static final float[][] PISTON = {
            {0, .36F, -.36F, -.72F, 0},
            {.28F, .50F, -.30F, -.52F, .3F},
            {.45F, .02F, -.08F, -1.15F, 1},
            {.65F, .02F, -.09F, -1.12F, 1},
            {1, .36F, -.36F, -.72F, 0}};
    private static final Vector3f RUN = new Vector3f(.40F, -.50F, -.62F), SHOULDER = new Vector3f(.46F, -.95F, .10F),
            SHOULDER_HIT = new Vector3f(.30F, -1.05F, -.10F);
    private static final float JAB_TICKS = 7, PISTON_TICKS = 11;

    private final float[] punchAt = {-1000, -1000};                                  // derecha, izquierda
    private float pistonAt = -1000, lastSwing;
    private int next, lastCharge = -1;

    @Override
    public List<ResourceLocation> models() {
        return List.of(GLOVE[0], GLOVE[1], LIT[0], LIT[1]);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int charge = KineticGlovesItem.charge(d.stack);
        float swing = d.player.getAttackAnim(pt);
        if (lastCharge == KineticGlovesItem.MAX_CHARGE && charge == 0) {
            pistonAt = now;
            punchAt[0] = punchAt[1] = -1000;
            next = 1;
        } else if (swing > 0 && (lastSwing <= 0 || swing < lastSwing - .05F) && !within(now - pistonAt, PISTON_TICKS)) {
            punchAt[next] = now;                                                    // empieza otro golpe: con la otra mano
            next = 1 - next;
        }
        lastSwing = swing;
        lastCharge = charge;

        boolean piston = within(now - pistonAt, PISTON_TICKS);
        boolean busy = piston || within(now - punchAt[0], JAB_TICKS + 6) || within(now - punchAt[1], JAB_TICKS + 6);
        float sprint = busy ? 0 : smooth(s.sprint);
        // al golpear, Minecraft baja el arma mientras se recupera el ataque: en guardia no; solo al cambiar de objeto
        float down = busy ? 0 : equip * .6F;
        for (int i = 0; i < 2; i++) {
            float[] k = JAB[0];
            if (piston && i == 0) {
                k = sample(PISTON, (now - pistonAt) / PISTON_TICKS);
            } else if (within(now - punchAt[i], JAB_TICKS)) {
                k = sample(JAB, (now - punchAt[i]) / JAB_TICKS);
            }
            float side = i == 0 ? 1 : -1, turn = k[4];
            Vector3f hand = new Vector3f(k[1], k[2], k[3]).lerp(RUN, sprint);
            hand.y += Mth.sin(now * .09F + i * 1.3F) * .006F - down;
            hand.x *= side;
            Vector3f shoulder = new Vector3f(SHOULDER).lerp(SHOULDER_HIT, turn);
            shoulder.x *= side;
            Vector3f palm = new Vector3f(-side * (1 - turn), -turn, 0).normalize();
            d.gloved(i == 0, hand, shoulder, palm, GLOVE[i], charge >= KineticGlovesItem.MAX_CHARGE ? LIT[i] : null);
        }
    }

    private static boolean within(float since, float ticks) {
        return since >= 0 && since < ticks;
    }

    private static float[] sample(float[][] keys, float t) {
        for (int i = 0; i < keys.length - 1; i++) {
            float[] a = keys[i], b = keys[i + 1];
            if (t <= b[0]) {
                float f = smooth((t - a[0]) / (b[0] - a[0]));
                float[] out = new float[5];
                for (int j = 0; j < 5; j++) {
                    out[j] = Mth.lerp(f, a[j], b[j]);
                }
                return out;
            }
        }
        return keys[keys.length - 1];
    }
}
