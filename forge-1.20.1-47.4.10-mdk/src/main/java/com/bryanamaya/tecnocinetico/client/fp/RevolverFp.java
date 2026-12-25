package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Revólver de seis tiros en primera persona, sujeto con las dos manos.
 * <ul>
 *   <li>Disparo: el gatillo se aprieta, el martillo cae, el tambor gira una recámara y el arma salta hacia arriba.</li>
 *   <li>Recarga (una bala cada vez): el arma se inclina con la boca hacia arriba, el tambor sale hacia la izquierda,
 *       la mano izquierda trae cada bala desde abajo y la mete en la recámara de arriba; el tambor gira y, al
 *       terminar, se cierra de un golpe de muñeca.</li>
 *   <li>Apuntar: las miras quedan centradas. Corriendo: el arma baja.</li>
 * </ul>
 * Coordenadas del arma en píxeles del modelo; los pivotes son los de {@code tools/fp_guns_gen.py} (REV).
 */
final class RevolverFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("revolver_frame"), CYLINDER = FpDraw.part("revolver_cylinder"),
            CRANE = FpDraw.part("revolver_crane"), HAMMER = FpDraw.part("revolver_hammer"),
            TRIGGER = FpDraw.part("revolver_trigger"), ROUND = FpDraw.part("revolver_round");

    // pivotes (REV en fp_guns_gen.py)
    private static final float CYL_X = 8, CYL_Y = 11.8F, CYL_Z = 3.8F;
    private static final float HINGE_X = 7.15F, HINGE_Y = 10.55F;
    private static final float OPEN_DEG = 90;
    private static final Vector3f GRIP = new Vector3f(8, 8.4F, 6.6F);           // donde cierra la mano derecha
    private static final Vector3f SIGHT = new Vector3f(8, 14.0F, 6.0F);         // alza
    private static final Vector3f MUZZLE = new Vector3f(8, 12.6F, -5.0F);

    // poses (espacio local, bloques): posición del punto de agarre y giros en grados (cabeceo, guiñada, alabeo)
    private static final Vector3f HIP = new Vector3f(.40F, -.40F, -.66F);
    private static final Vector3f AIM_SIGHT = new Vector3f(0F, -.048F, -.48F);
    private static final Vector3f RELOAD = new Vector3f(.12F, -.30F, -.52F);
    private static final Vector3f SPRINT = new Vector3f(.28F, -.52F, -.52F);
    private static final Vector3f R_SHOULDER = new Vector3f(.42F, -.78F, .12F), L_SHOULDER = new Vector3f(-.34F, -.82F, .02F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, CYLINDER, CRANE, HAMMER, TRIGGER, ROUND);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        float aim = smooth(GunAnimState.aim(pt));
        float open = s.open(now, 4, 5);
        float reload = s.loading() ? smooth((now - s.loadStart) / 5) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 6) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM_SIGHT).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 32 * reload - 38 * sprint;
        float yaw = Mth.lerp(aim, 17, 0) + 14 * reload + 28 * sprint;
        float roll = Mth.lerp(aim, 4, 0) + 28 * reload - 8 * sprint;

        // cierre de muñeca al terminar la recarga
        if (!s.loading() && s.loadEnd > s.loadStart) {
            float c = now - s.loadEnd;
            if (c < 6) {
                roll -= 14 * (float) Math.sin(Mth.clamp(c / 6, 0, 1) * Math.PI);
            }
        }
        // retroceso: salta hacia arriba y atrás y vuelve
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        float kick = 0;
        if (t >= 0 && t < 14) {
            kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .5F)) * GunAnimState.kickStrength;
            pitch += 13 * kick;
            roll += 3 * GunAnimState.roll * kick;
            anchor.add(0, .015F * kick, .055F * kick);
        }
        anchor.y += -.6F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);   // al sacarla y respiración

        Matrix4f root = d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        float hammer = t >= 0 && t < 1.5F ? 32 * (1 - smooth(t / 1.5F)) : 0;
        float trigger = t >= 0 && t < 5 ? -20 * (t < 1 ? 1 : 1 - smooth((t - 1) / 4)) : 0;
        FpDraw.Part crane = new FpDraw.Part().rotZ(HINGE_X, HINGE_Y, CYL_Z, OPEN_DEG * open);
        FpDraw.Part cylinder = crane.copy().rotZ(CYL_X, CYL_Y, CYL_Z, s.spin);
        d.render(FRAME, null);
        d.render(HAMMER, new FpDraw.Part().rotX(8, 12.05F, 6.0F, hammer));
        d.render(TRIGGER, new FpDraw.Part().rotX(8, 10.3F, 3.9F, trigger));
        d.render(CRANE, crane);
        d.render(CYLINDER, cylinder);

        // balas en el tambor (solo se ven abierto): la última que entró, una recámara más allá de la de carga
        if (open > 0.02F) {
            int n = Math.min(6, s.ammo);
            for (int k = 0; k < n; k++) {
                float world = 150 + 60 * k + (s.spin - s.spinTarget);
                d.render(ROUND, crane.copy().rotZ(CYL_X, CYL_Y, CYL_Z, world - 90));
            }
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f leftSupport = d.gunPoint(7.4F, 7.9F, 5.9F);
        Vector3f leftPush = d.gunPoint(4.6F, 11.2F, 3.6F);           // pulgar empujando el tambor hacia fuera
        Vector3f left = new Vector3f(leftSupport).lerp(leftPush, reload);
        Vector3f leftPalm = d.gunDir(1, 0, 0);

        if (s.loading() && open > .5F) {
            float p = LongGunItem.loadProgress(d.stack, pt);
            float w = smooth((now - s.loadStart - 2) / 3);           // la primera bala empieza tras abrir
            // recámara de carga = la de arriba del tambor ya girado hacia fuera
            Vector3f seat = crane.apply(8, 12.6F, CYL_Z);
            Vector3f behind = new Vector3f(seat).add(0, 0, 3.6F);
            Vector3f pouch = new Vector3f(3.2F, 4.6F, 9.5F);
            Vector3f round;
            boolean inHand = p < .75F;
            if (p < .45F) {
                round = new Vector3f(pouch).lerp(behind, smooth(p / .45F));
            } else if (p < .75F) {
                round = new Vector3f(behind).lerp(seat, smooth((p - .45F) / .3F));
            } else {
                round = new Vector3f(seat).lerp(pouch, smooth((p - .75F) / .25F));
            }
            if (p >= .75F && s.ammo < 6) {                          // ya dentro: queda en la recámara de carga
                d.render(ROUND, crane.copy().move(0, 0, 0));
            }
            if (inHand && w > 0) {
                Vector3f c = new Vector3f(8, 12.6F, 3.8F);
                d.render(ROUND, new FpDraw.Part().move(round.x - c.x, round.y - c.y, round.z - c.z));
            }
            Vector3f handAt = d.gunPoint(round.x, round.y - .7F, round.z + 2.4F);
            left.lerp(handAt, w);
            leftPalm.lerp(d.gunDir(0.4F, 1, 0.3F), w).normalize();
        }

        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca del cañón para fogonazos y estelas
        Vector3f muzzle = d.gunPoint(MUZZLE.x, MUZZLE.y, MUZZLE.z);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(muzzle));
    }
}
