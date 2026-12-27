package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.item.weapon.KineticGrenadeItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Granadas de mano en primera persona (Granada y Granada Cinética), con brazos:
 * <ul>
 *   <li>En reposo: en la mano derecha, con la anilla hacia la izquierda.</li>
 *   <li>Al mantener el clic derecho: la izquierda sube, agarra la anilla y tira de ella; se queda delante señalando
 *       el blanco, con la anilla colgando. La derecha se echa atrás y arriba según la fuerza (1 s).</li>
 *   <li>Último segundo de mecha: tiembla.</li>
 *   <li>Al soltar: lanzamiento por encima del hombro; la mano sale por abajo y vuelve con otra granada. Va con la
 *       espera del objeto (20 ticks), que manda el servidor al lanzar.</li>
 * </ul>
 * Piezas de tools/grenade_fp_gen.py: cuerpo y anilla (mismo espacio que el modelo del objeto, centro en 8, 5.5, 8).
 */
final class GrenadeFp implements FirstPersonGuns.Animator {

    private final ResourceLocation body, ring;
    private static final Vector3f GRIP = new Vector3f(8, 1.6F, 8), RING = new Vector3f(5.8F, 8.7F, 8);
    private static final Vector3f R_SHOULDER = new Vector3f(.42F, -.80F, .12F), L_SHOULDER = new Vector3f(-.34F, -.82F, .02F);
    private static final Vector3f L_OUT = new Vector3f(-.45F, -1.05F, -.45F), L_AIM = new Vector3f(-.30F, -.36F, -.88F);

    // poses de la derecha: t, mano (x, y, z), cabeceo, guiñada, alabeo
    private static final float[] IDLE = {0, .36F, -.46F, -.66F, 15, 10, 0};
    private static final float[] READY = {0, .16F, -.44F, -.80F, 15, 25, 0};       // acercada para quitar la anilla
    private static final float[] WIND = {0,  .36F, -.28F, -.58F, 22, 10, -15};     // atrás y arriba
    private static final float[] SPRINT = {0, .36F, -.62F, -.50F, 20, 30, 0};
    private static final float[][] THROW = {
            {0,  .36F, -.28F, -.58F, 22, 10, -15},
            {.12F, .22F, -.30F, -1.0F, -40, 5, 0},
            {.30F, .12F, -.85F, -.80F, -80, 0, 0},
            {.55F, .42F, -1.25F, -.62F, -20, 10, 0},
            {1, .36F, -.46F, -.66F, 15, 10, 0}};

    private GrenadeFp(String name) {
        body = FpDraw.part(name + "_body");
        ring = FpDraw.part(name + "_ring");
    }

    static GrenadeFp grenade() {
        return new GrenadeFp("grenade");
    }

    static GrenadeFp kinetic() {
        return new GrenadeFp("kinetic_grenade");
    }

    @Override
    public List<ResourceLocation> models() {
        return List.of(body, ring);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        boolean using = d.player.isUsingItem() && d.player.getUseItem() == d.stack;
        float held = using ? KineticGrenadeItem.heldTicks(d.stack, d.player.getUseItemRemainingTicks()) + pt : -1;
        float cd = d.player.getCooldowns().getCooldownPercent(d.stack.getItem(), pt);
        float throwT = !using && cd > 0 ? 1 - cd : -1;                       // 0..1 desde que se lanzó

        // ---------------------------------------------------------------- mano derecha
        float[] k;
        if (throwT >= 0) {
            k = sample(THROW, throwT);
        } else if (using) {
            float ready = smooth(Math.min(1, held / 3));
            float wind = smooth(Mth.clamp((held - 8) / 14, 0, 1));
            k = mix(mix(IDLE, READY, ready), WIND, wind);
            float danger = Mth.clamp((held - (KineticGrenadeItem.FUSE - 20)) / 20, 0, 1);
            k[1] += Mth.sin(now * 2.7F) * .012F * danger;
            k[2] += Mth.cos(now * 3.3F) * .012F * danger;
        } else {
            k = mix(IDLE, SPRINT, smooth(s.sprint));
        }
        Vector3f hand = new Vector3f(k[1], k[2] - .6F * equip + Mth.sin(now * .07F) * .003F, k[3]);
        d.root.identity().translate(hand)
                .rotate(Axis.YP.rotationDegrees(k[5])).rotate(Axis.XP.rotationDegrees(k[4])).rotate(Axis.ZP.rotationDegrees(k[6]))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));
        Matrix4f grenadeRoot = new Matrix4f(d.root);
        boolean inHand = throwT < 0 || throwT < .12F || throwT > .55F;          // suelta en .12; vuelve otra en .55
        float pull = using ? smooth(Mth.clamp((held - 3) / 5, 0, 1)) : throwT >= 0 && throwT < .55F ? 1 : 0;
        if (inHand) {
            d.render(body, new FpDraw.Part());
            if (pull == 0 || throwT > .55F) {
                d.render(ring, new FpDraw.Part());
            }
        }
        Vector3f ringAt = d.gunPoint(RING.x, RING.y, RING.z);
        d.arm(true, hand, R_SHOULDER, d.gunDir(-1, 0, 0));

        // ---------------------------------------------------------------- mano izquierda y anilla
        Vector3f left = null;
        if (using) {
            float reach = smooth(Math.min(1, held / 3));
            left = new Vector3f(L_OUT).lerp(ringAt, reach).lerp(L_AIM, pull);
            left.y += Mth.sin(now * .09F) * .004F * pull;
        } else if (throwT >= 0 && throwT < .55F) {
            left = new Vector3f(L_AIM).lerp(L_OUT, smooth(throwT / .4F));
        }
        if (left != null) {
            if (pull > 0 && (throwT < 0 || throwT < .55F)) {                // la anilla cuelga de la mano izquierda
                d.root.identity().translate(left.x + .02F, left.y - .03F, left.z)
                        .rotate(Axis.ZP.rotationDegrees(-70 + 10 * Mth.sin(now * .2F)))
                        .translate(-(RING.x / 16 - .5F), -(RING.y / 16 - .5F), -(RING.z / 16 - .5F));
                d.render(ring, new FpDraw.Part());
            }
            d.root.set(grenadeRoot);
            d.arm(false, left, L_SHOULDER, new Vector3f(1, 0, -.3F).normalize());
        }
    }

    private static float[] mix(float[] a, float[] b, float f) {
        float[] out = new float[7];
        for (int j = 0; j < 7; j++) {
            out[j] = Mth.lerp(f, a[j], b[j]);
        }
        return out;
    }

    private static float[] sample(float[][] keys, float t) {
        for (int i = 0; i < keys.length - 1; i++) {
            float[] a = keys[i], b = keys[i + 1];
            if (t <= b[0]) {
                return mix(a, b, smooth((t - a[0]) / Math.max(1e-4F, b[0] - a[0])));
            }
        }
        return keys[keys.length - 1].clone();
    }
}
