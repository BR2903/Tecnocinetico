package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Garra de la Draga: guantelete en el brazo derecho. Los tres dedos son piezas sueltas (tools/dredger_claw_gen.py): se abren al
 * echar el brazo atrás, se cierran con el golpe y quedan cerrados mientras sujeta a alguien. Poses comprobadas con
 * {@code tools/fp_preview.py claw}.
 */
final class DredgerClawFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation[] PARTS = {FpDraw.part("dredger_claw_body"), FpDraw.part("dredger_claw_top"),
            FpDraw.part("dredger_claw_low_right"), FpDraw.part("dredger_claw_low_left")};
    private static final float PIVOT_Z = 4.4F, SHUT = 38;
    private static final float[] PIVOT_Y = {0, 10.1F, 5.9F, 5.9F};

    /** t, mano x, y, z, cierre de los dedos (0 abierta, 1 cerrada, negativo = más abierta). */
    private static final float[][] HIT = {
            {0, .52F, -.62F, -.72F, .25F},
            {.22F, .60F, -.66F, -.60F, -.1F},
            {.42F, .16F, -.34F, -1.02F, .1F},
            {.55F, .12F, -.36F, -1.05F, 1},
            {.7F, .14F, -.38F, -1.0F, 1},
            {1, .52F, -.62F, -.72F, .25F}};
    private static final float[][] THROW = {
            {0, .40F, -.52F, -.62F, .55F},
            {.3F, .34F, -.36F, -1.12F, -.4F},
            {.6F, .36F, -.42F, -1.0F, -.4F},
            {1, .52F, -.62F, -.72F, .25F}};
    private static final Vector3f HELD = new Vector3f(.40F, -.52F, -.62F), RUN = new Vector3f(.54F, -.78F, -.60F), SHOULDER = new Vector3f(.62F, -1.15F, .25F);
    private static final float HIT_TICKS = 13, THROW_TICKS = 12;

    private float hitAt = -1000, throwAt = -1000, lastSwing, held, last;
    private boolean wasHolding;

    @Override
    public List<ResourceLocation> models() {
        return List.of(PARTS);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        boolean holding = DredgerClawItem.holding(d.stack);
        float swing = d.player.getAttackAnim(pt);
        if (wasHolding && !holding) {
            throwAt = now;
            hitAt = -1000;
        } else if (!holding && swing > 0 && (lastSwing <= 0 || swing < lastSwing - .05F) && !within(now - throwAt, THROW_TICKS)) {
            hitAt = now;
        }
        lastSwing = swing;
        wasHolding = holding;
        float dt = Mth.clamp(now - last, 0, 5);
        last = now;
        held += ((holding ? 1 : 0) - held) * (1 - (float) Math.exp(-dt * .5F));

        boolean hit = within(now - hitAt, HIT_TICKS), thrown = within(now - throwAt, THROW_TICKS);
        float[] k = thrown ? sample(THROW, (now - throwAt) / THROW_TICKS) : hit ? sample(HIT, (now - hitAt) / HIT_TICKS) : HIT[0];
        float grip = k[4];
        Vector3f hand = new Vector3f(k[1], k[2], k[3]);
        if (!hit && !thrown) {
            hand.lerp(RUN, smooth(s.sprint) * (1 - held));
            hand.y -= equip * .6F * (1 - held);
        }
        if (!thrown) {
            hand.lerp(HELD, held);
            grip = Mth.lerp(held, grip, .55F);
        }
        hand.y += Mth.sin(now * .08F) * .006F;
        if (holding) {
            hand.x += Mth.sin(now * 1.9F) * .004F;                                    // el agarrado se revuelve
        }
        FpDraw.Part[] parts = new FpDraw.Part[PARTS.length];
        for (int i = 1; i < parts.length; i++) {
            parts[i] = new FpDraw.Part().rotX(8, PIVOT_Y[i], PIVOT_Z, (i == 1 ? -1 : 1) * SHUT * grip);
        }
        d.geared(true, hand, SHOULDER, new Vector3f(-1, 0, 0), PARTS, parts);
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
