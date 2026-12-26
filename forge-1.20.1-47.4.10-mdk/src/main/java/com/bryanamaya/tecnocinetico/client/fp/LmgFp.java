package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Ametralladora ligera en primera persona, a la cadera/hombro con la izquierda en el guardamanos.
 * <ul>
 *   <li>Ráfaga: temblor por disparo y una vaina cayendo por debajo del cajón por disparo (últimos 8 recordados).</li>
 *   <li>Recarga (caja entera): el arma se ladea a la izquierda; la mano izquierda abre la tapa del alimentador, quita la
 *       caja vacía (cae), trae otra del cinturón, coloca la cinta en la bandeja y cierra la tapa de un golpe.</li>
 * </ul>
 * Módulos: bípode plegado, cañón pesado (con asa) y caja de cinta larga. Datos de LM en fp_guns_gen.py.
 */
final class LmgFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("light_machine_gun_frame"),
            BARREL = FpDraw.part("light_machine_gun_barrel"), BARREL_HEAVY = FpDraw.part("light_machine_gun_barrel_heavy"),
            COVER = FpDraw.part("light_machine_gun_cover"), BOX = FpDraw.part("light_machine_gun_box"),
            BOX_LONG = FpDraw.part("light_machine_gun_box_long"), BIPOD = FpDraw.part("light_machine_gun_bipod"),
            CASE = FpDraw.part("light_machine_gun_case");

    static final Vector3f COVER_PIVOT = new Vector3f(8, 13.95F, 5.0F);
    static final float COVER_OPEN = 70;
    private static final Vector3f LATCH = new Vector3f(8, 14.5F, 4.4F);          // pestillo de la tapa
    private static final Vector3f TRAY = new Vector3f(7.4F, 13.8F, 1.6F);        // bandeja (al colocar la cinta)
    private static final Vector3f BOX_GRIP = new Vector3f(6.4F, 9.0F, 1.6F);     // por donde se coge la caja
    private static final Vector3f CASE_C = new Vector3f(8, 10.9F, 2.6F);
    private static final Vector3f GRIP = new Vector3f(8, 9.4F, 7.3F);
    private static final Vector3f FORE = new Vector3f(8, 11.15F, -4.0F);
    private static final Vector3f SIGHT = new Vector3f(8, 14.62F, 6.6F);

    private static final Vector3f HIP = new Vector3f(.32F, -.40F, -.50F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.32F);
    private static final Vector3f RELOAD = new Vector3f(-.02F, -.32F, -.85F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.46F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            L_SHOULDER_RELOAD = new Vector3f(-.60F, -1.20F, -.45F);

    // vainas en el aire (solo el jugador local: estado de cliente)
    private final long[] shots = new long[8];
    private int shotIndex;
    private long lastSeen = -1;

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, BARREL, BARREL_HEAVY, COVER, BOX, BOX_LONG, BIPOD, CASE);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean bipod = (mods & 1) != 0, heavy = (mods & 2) != 0, longBox = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 7) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;

        long shotTick = GunAnimState.lastShotTick;
        if (shotTick != lastSeen) {
            lastSeen = shotTick;
            shots[shotIndex] = shotTick;
            shotIndex = (shotIndex + 1) % shots.length;
        }
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));

        // ---------------------------------------------------------------- recarga: tapa, caja y mano izquierda
        float cover = 0;
        Vector3f boxOff = new Vector3f();
        boolean boxShown = true, boxDropping = false;
        Vector3f hand = null;
        Vector3f pouch = new Vector3f(-3.0F, -5.5F, 6.0F), below = new Vector3f(-1.2F, -3.0F, 0);
        float slap = 0;
        if (s.loading()) {
            if (p < .12F) {                                                   // al pestillo
                hand = new Vector3f(FORE).lerp(LATCH, smooth(p / .12F));
            } else if (p < .22F) {                                            // abre la tapa
                cover = smooth((p - .12F) / .1F);
                hand = coverEdge(cover);
            } else if (p < .3F) {                                             // a la caja
                cover = 1;
                hand = coverEdge(1).lerp(BOX_GRIP, smooth((p - .22F) / .08F));
            } else if (p < .4F) {                                             // la suelta: cae
                cover = 1;
                boxDropping = true;
                float f = (p - .3F) / .1F;
                boxOff.set(-1.5F * f, -6 * f * f - .5F * f, .3F * f);
                hand = new Vector3f(BOX_GRIP).add(pouch.x * f * .5F, pouch.y * f * .5F, pouch.z * f * .5F);
            } else if (p < .58F) {                                            // trae otra del cinturón
                cover = 1;
                float f = smooth((p - .4F) / .18F);
                boxOff.set(pouch).lerp(below, f);
                hand = new Vector3f(BOX_GRIP).add(boxOff);
            } else if (p < .66F) {                                            // la engancha
                cover = 1;
                boxOff.set(below).mul(1 - smooth((p - .58F) / .08F));
                hand = new Vector3f(BOX_GRIP).add(boxOff);
            } else if (p < .76F) {                                            // pone la cinta en la bandeja
                cover = 1;
                hand = new Vector3f(BOX_GRIP).lerp(TRAY, smooth((p - .66F) / .1F));
            } else if (p < .86F) {                                            // cierra la tapa de un golpe
                float f = (p - .76F) / .1F;
                cover = 1 - f * f;
                hand = coverEdge(cover).add(0, .6F, 0);
            } else {                                                          // vuelve al guardamanos
                slap = p < .9F ? (float) Math.sin((p - .86F) / .04F * Math.PI) : 0;
                hand = coverEdge(0).add(0, .6F, 0).lerp(FORE, smooth((p - .86F) / .14F));
            }
        }

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        // recarga: cruzada delante, con la tapa y la caja (izquierda) hacia la cámara
        float pitch = -24 * sprint;
        float yaw = 70 * reload + 40 * sprint;
        float roll = 25 * reload - 12 * sprint - 4 * slap;
        if (boxDropping) {
            roll += 2 * (float) Math.sin((p - .3F) / .1F * Math.PI);
        }
        if (t >= 0 && t < 8) {
            float kick = (t < .5F ? t * 2 : (float) Math.exp(-(t - .5F) * .9F)) * GunAnimState.kickStrength;
            float shake = Mth.sin((float) shotTick * 2.39F);
            pitch += 2.4F * kick;
            yaw += 1.4F * shake * kick;
            roll += 1.6F * GunAnimState.roll * kick;
            anchor.add(.005F * shake * kick, .006F * kick, .04F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(heavy ? BARREL_HEAVY : BARREL, null);
        if (bipod) {
            d.render(BIPOD, null);
        }
        d.render(COVER, new FpDraw.Part().rotX(COVER_PIVOT.x, COVER_PIVOT.y, COVER_PIVOT.z, COVER_OPEN * cover));
        if (boxShown) {
            d.render(longBox ? BOX_LONG : BOX, new FpDraw.Part().move(boxOff.x, boxOff.y, boxOff.z));
        }
        // vainas cayendo por debajo
        if (!s.loading()) {
            for (long shot : shots) {
                float e = now - shot - .2F;
                if (shot != 0 && e >= 0 && e < 6) {
                    float side = Mth.sin(shot * 1.7F) * .4F;
                    d.render(CASE, new FpDraw.Part().move(side * e, -1.2F * e - .5F * e * e, .4F * e)
                            .rotX(CASE_C.x, CASE_C.y, CASE_C.z, 60 * e));
                }
            }
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z);
        Vector3f leftPalm = d.gunDir(0, 1, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            boolean top = p < .3F || p >= .66F;                                // tapa y bandeja: mano por arriba
            left.lerp(top ? d.gunPoint(hand.x - .3F, hand.y + .4F, hand.z) : d.gunPoint(hand.x - .6F, hand.y - .4F, hand.z), w);
            leftPalm.lerp(top ? d.gunDir(.3F, -1, 0) : d.gunDir(1, .3F, 0), w).normalize();
        }
        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 13, -15.4F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }

    /** Borde delantero de la tapa (donde la empuja la mano) con la tapa abierta una fracción {@code open}. */
    private static Vector3f coverEdge(float open) {
        return new FpDraw.Part().rotX(COVER_PIVOT.x, COVER_PIVOT.y, COVER_PIVOT.z, COVER_OPEN * open).apply(8, 14.3F, 0.4F);
    }
}
