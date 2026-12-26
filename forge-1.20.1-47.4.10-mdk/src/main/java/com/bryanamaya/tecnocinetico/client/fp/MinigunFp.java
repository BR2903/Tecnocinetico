package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.bryanamaya.tecnocinetico.item.weapon.MinigunItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Minigun en primera persona, colgada a la cadera: la derecha en la empuñadura trasera, la izquierda en la empuñadura
 * lateral (costado izquierdo, delante del cajón: así el brazo no tapa el arma).
 * <ul>
 *   <li>Los seis cañones giran de verdad: aceleran al apretar el gatillo (con el giro del arma) y se frenan al soltarlo.</li>
 *   <li>Disparando: vibración continua y una vaina por disparo saliendo por la derecha (últimas 10 recordadas).</li>
 *   <li>Recarga (caja entera): el arma se gira con el costado izquierdo hacia la cámara; la izquierda suelta el cierre,
 *       la caja vacía cae, trae otra del cinturón, la engancha, mete el canal de balas en el cajón y vuelve a la empuñadura.</li>
 * </ul>
 * Módulos: motor de arranque, caja grande y camisa de refrigeración. Datos de MG en fp_guns_gen.py.
 */
final class MinigunFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("minigun_frame"), BARRELS = FpDraw.part("minigun_barrels"),
            MOTOR = FpDraw.part("minigun_motor"), JACKET = FpDraw.part("minigun_jacket"), BOX = FpDraw.part("minigun_box"),
            BOX_BIG = FpDraw.part("minigun_box_big"), CASE = FpDraw.part("minigun_case");

    private static final float AX = 8, AY = 5.1F;
    private static final Vector3f CASE_C = new Vector3f(9.9F, 4.6F, 3.6F);
    private static final Vector3f BOX_GRIP = new Vector3f(3.2F, 1.8F, 3.0F);     // costado de la caja
    private static final Vector3f LATCH = new Vector3f(5.9F, 1.5F, 1.4F);        // cierre de la caja
    private static final Vector3f FEED = new Vector3f(5.6F, 4.6F, 3.0F);         // entrada del canal en el cajón
    private static final Vector3f GRIP = new Vector3f(8, 2.0F, 10.7F);
    private static final Vector3f HANDLE = new Vector3f(4.6F, 3.6F, -0.5F);     // empuñadura lateral
    private static final Vector3f SIGHT = new Vector3f(8, 11.5F, 6.0F);

    private static final Vector3f HIP = new Vector3f(.38F, -.56F, -.30F);
    private static final Vector3f AIM = new Vector3f(.06F, .02F, -.78F);
    private static final Vector3f RELOAD = new Vector3f(.0F, -.40F, -.70F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.74F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .10F), L_SHOULDER = new Vector3f(-.15F, -1.10F, .20F),
            L_SHOULDER_RELOAD = new Vector3f(-.50F, -1.10F, -.35F);

    // estado de cliente (solo el jugador local): ángulo de los cañones y vainas en el aire
    private float barrelAngle, lastNow = -1;
    private final long[] shots = new long[10];
    private int shotIndex;
    private long lastSeen = -1;

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, BARRELS, MOTOR, JACKET, BOX, BOX_BIG, CASE);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean motor = (mods & 1) != 0, bigBox = (mods & 2) != 0, jacket = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 8) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 10) : 0;
        float spin = MinigunItem.spin(d.stack);
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload) * (1 - spin);   // girando o disparando: no se baja
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;

        // giro de los cañones: hasta 50° por tick a plena velocidad
        float dt = lastNow < 0 ? 0 : Mth.clamp(now - lastNow, 0, 5);
        lastNow = now;
        barrelAngle = (barrelAngle + dt * 50 * spin * spin) % 360;

        long shotTick = GunAnimState.lastShotTick;
        if (shotTick != lastSeen) {
            lastSeen = shotTick;
            shots[shotIndex] = shotTick;
            shotIndex = (shotIndex + 1) % shots.length;
        }
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        boolean firing = t >= 0 && t < 2;

        // ---------------------------------------------------------------- recarga: caja y mano izquierda (camino continuo)
        Vector3f boxOff = new Vector3f();
        boolean boxShown = true, dropping = false;
        Vector3f hand = null;
        Vector3f pouch = new Vector3f(-1.0F, -7.0F, 6.0F), below = new Vector3f(-1.0F, -3.5F, 0);
        if (s.loading()) {
            if (p < .12F) {                                                   // al cierre de la caja
                hand = new Vector3f(HANDLE).lerp(LATCH, smooth(p / .12F));
            } else if (p < .2F) {                                             // lo suelta: la caja baja un poco
                boxOff.set(0, -.6F * smooth((p - .12F) / .08F), 0);
                hand = new Vector3f(LATCH).lerp(BOX_GRIP, smooth((p - .12F) / .08F)).add(boxOff);
            } else if (p < .3F) {                                             // la suelta (cae) y va al cinturón
                dropping = true;
                float f = (p - .2F) / .1F;
                boxOff.set(-1.2F * f, -.6F - 8 * f * f, .3F * f);
                boxShown = f < .95F;
                hand = new Vector3f(BOX_GRIP).add(0, -.6F, 0).lerp(new Vector3f(BOX_GRIP).add(pouch), smooth(f));
            } else if (p < .5F) {                                             // trae otra
                boxOff.set(pouch).lerp(below, smooth((p - .3F) / .2F));
                hand = new Vector3f(BOX_GRIP).add(boxOff);
            } else if (p < .6F) {                                             // la engancha
                boxOff.set(below).mul(1 - smooth((p - .5F) / .1F));
                hand = new Vector3f(BOX_GRIP).add(boxOff);
            } else if (p < .74F) {                                            // mete el canal en el cajón
                hand = new Vector3f(BOX_GRIP).lerp(FEED, smooth((p - .6F) / .14F));
            } else if (p < .82F) {                                            // lo asienta (empuja)
                float f = (float) Math.sin((p - .74F) / .08F * Math.PI);
                hand = new Vector3f(FEED).add(.4F * f, 0, 0);
            } else {                                                          // vuelve al asa
                hand = new Vector3f(FEED).lerp(HANDLE, smooth((p - .82F) / .18F));
            }
        }

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float hip = (1 - aim) * (1 - reload) * (1 - sprint);
        float pitch = -20 * sprint + 2 * hip;
        float yaw = 55 * reload + 35 * sprint + 8 * hip;
        float roll = 25 * reload - 10 * sprint;
        if (dropping) {
            roll += 2 * (float) Math.sin((p - .2F) / .1F * Math.PI);
        }
        if (spin > 0) {                                                       // vibración mientras giran los cañones
            float v = spin * (firing ? 1 : .35F);
            pitch += Mth.sin(now * 9.1F) * .6F * v;
            yaw += Mth.cos(now * 11.7F) * .6F * v;
            anchor.add(0, 0, (firing ? .03F : .005F) * spin + Mth.sin(now * 13.3F) * .003F * v);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(BARRELS, new FpDraw.Part().rotZ(AX, AY, -6, -barrelAngle));
        if (motor) {
            d.render(MOTOR, null);
        }
        if (jacket) {
            d.render(JACKET, null);
        }
        if (boxShown) {
            d.render(bigBox ? BOX_BIG : BOX, new FpDraw.Part().move(boxOff.x, boxOff.y, boxOff.z));
        }
        if (!s.loading()) {                                                   // vainas por la derecha, cayendo
            for (long shot : shots) {
                float e = now - shot - .1F;
                if (shot != 0 && e >= 0 && e < 6) {
                    float side = Mth.sin(shot * 1.7F) * .3F;
                    d.render(CASE, new FpDraw.Part().move(1.6F * e, .4F * e - .55F * e * e, (.3F + side) * e)
                            .rotZ(CASE_C.x, CASE_C.y, CASE_C.z, -70 * e));
                }
            }
        }

        // ---------------------------------------------------------------- manos
        Vector3f left = d.gunPoint(HANDLE.x - .3F, HANDLE.y, HANDLE.z);
        Vector3f leftPalm = d.gunDir(1, 0, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            float back = p > .82F ? smooth((p - .82F) / .18F) : 0;
            Vector3f at = new Vector3f(hand.x - .5F + .2F * back, hand.y, hand.z);  // al final, igual que en la empuñadura
            left.lerp(d.gunPoint(at.x, at.y, at.z), w);
            leftPalm.lerp(d.gunDir(1, 0, 0), w).normalize();
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), leftPalm);

        // ---------------------------------------------------------------- boca de los cañones
        Vector3f m = d.gunPoint(AX, AY, -12.6F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
