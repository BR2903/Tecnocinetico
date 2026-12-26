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
 * Subfusil en primera persona, al hombro con la izquierda en el guardamanos (o en la empuñadura frontal).
 * <ul>
 *   <li>Ráfaga: temblor del arma con cada disparo y una vaina por disparo que sale a la derecha (se recuerdan los
 *       últimos disparos para que las vainas en el aire no desaparezcan al llegar la siguiente).</li>
 *   <li>Recarga (cargador entero): el arma se ladea, la izquierda saca el cargador y lo suelta, trae otro y lo mete; si
 *       estaba vacía, tira de la palanca de carga (encima, a la izquierda) y la suelta de un golpe.</li>
 * </ul>
 * Módulos: silenciador, cargador de tambor y empuñadura frontal. Datos de SM en fp_guns_gen.py.
 */
final class SmgFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("kinetic_smg_frame"), BARREL = FpDraw.part("kinetic_smg_barrel"),
            BARREL_SUPP = FpDraw.part("kinetic_smg_barrel_supp"), COCK = FpDraw.part("kinetic_smg_cock"),
            MAG = FpDraw.part("kinetic_smg_mag"), DRUM = FpDraw.part("kinetic_smg_drum"),
            FOREGRIP = FpDraw.part("kinetic_smg_foregrip"), CASE = FpDraw.part("kinetic_smg_case");

    private static final float COCK_TRAVEL = 2.4F;
    private static final Vector3f COCK_KNOB = new Vector3f(6.6F, 13.95F, -3.6F);
    private static final Vector3f MAG_GRIP = new Vector3f(8.0F, 8.2F, 1.4F);
    private static final Vector3f CASE_C = new Vector3f(8, 13, 1.8F);
    private static final Vector3f GRIP = new Vector3f(8, 10.0F, 6.2F);
    private static final Vector3f FORE = new Vector3f(8, 11.4F, -3.0F), FOREGRIP_AT = new Vector3f(8, 9.6F, -3.5F);
    private static final Vector3f SIGHT = new Vector3f(8, 14.75F, 7.45F);

    private static final Vector3f HIP = new Vector3f(.30F, -.36F, -.54F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.32F);
    private static final Vector3f RELOAD = new Vector3f(.10F, -.32F, -.62F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.40F, -.34F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F);

    /** Últimos disparos del jugador local (ticks), para las vainas en el aire. Solo cliente y solo el jugador local. */
    private final long[] shots = new long[6];
    private int shotIndex;
    private long lastSeen = Long.MIN_VALUE;

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, BARREL, BARREL_SUPP, COCK, MAG, DRUM, FOREGRIP, CASE);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean supp = (mods & 1) != 0, drum = (mods & 2) != 0, foregrip = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        boolean wasEmpty = s.ammoAtStart == 0;

        long shotTick = GunAnimState.lastShotTick;
        if (shotTick != lastSeen) {
            lastSeen = shotTick;
            shots[shotIndex] = shotTick;
            shotIndex = (shotIndex + 1) % shots.length;
        }
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));

        // palanca: atrás y suelta de golpe al final de la recarga si estaba vacía
        float cock = wasEmpty && p > .74F ? (p < .86F ? smooth((p - .74F) / .12F) : p < .9F ? 1 : 1 - Mth.clamp((p - .9F) / .02F, 0, 1)) : 0;

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 10 * reload - 26 * sprint;
        float yaw = 22 * reload + 40 * sprint;
        float roll = -30 * reload - 12 * sprint;
        if (p > .56F && p < .68F) {                                         // golpe del cargador al entrar
            pitch += 4 * (float) Math.sin((p - .56F) / .12F * Math.PI);
        }
        if (cock > 0 && p > .9F && p < .96F) {                              // golpe al soltar la palanca
            roll -= 5 * (float) Math.sin((p - .9F) / .06F * Math.PI);
        }
        if (t >= 0 && t < 8) {
            float kick = (t < .5F ? t * 2 : (float) Math.exp(-(t - .5F) * .9F)) * GunAnimState.kickStrength;
            float shake = Mth.sin((float) shotTick * 2.39F);                 // cada disparo tiembla hacia un lado
            pitch += 3.2F * kick;
            yaw += 1.2F * shake * kick;
            roll += 1.5F * GunAnimState.roll * kick;
            anchor.add(.004F * shake * kick, .006F * kick, .045F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(supp ? BARREL_SUPP : BARREL, null);
        if (foregrip) {
            d.render(FOREGRIP, null);
        }
        d.render(COCK, new FpDraw.Part().move(0, 0, COCK_TRAVEL * cock));
        // vainas en el aire
        if (!s.loading()) {
            for (long shot : shots) {
                float e = now - shot - .3F;
                if (shot != 0 && e >= 0 && e < 7) {
                    float side = Mth.sin(shot * 1.7F) * .3F;
                    d.render(CASE, new FpDraw.Part().move((1.8F + side) * e, 1.5F * e - .38F * e * e, (.5F + side) * e)
                            .rotZ(CASE_C.x, CASE_C.y, CASE_C.z, -70 * e));
                }
            }
        }

        // cargador
        ResourceLocation magModel = drum ? DRUM : MAG;
        Vector3f pouch = new Vector3f(-3.5F, -5.0F, 6.0F);
        Vector3f below = new Vector3f(0, -3.4F, .4F);
        Vector3f magOff = null;
        Vector3f hand = null;
        if (!s.loading()) {
            magOff = new Vector3f();
        } else if (p < .12F) {
            magOff = new Vector3f();
            hand = new Vector3f(MAG_GRIP).lerp(foregrip ? FOREGRIP_AT : FORE, 1 - smooth(p / .12F));
        } else if (p < .22F) {
            magOff = new Vector3f(below).mul(smooth((p - .12F) / .1F));
            hand = new Vector3f(MAG_GRIP).add(magOff);
        } else if (p < .3F) {
            float f = (p - .22F) * 40;
            d.render(magModel, new FpDraw.Part().move(.2F * f, below.y - .9F * f * f, below.z + .4F * f));
            hand = new Vector3f(MAG_GRIP).add(below).lerp(new Vector3f(MAG_GRIP).add(pouch), smooth((p - .22F) / .08F));
        } else if (p < .48F) {
            magOff = new Vector3f(pouch).lerp(below, smooth((p - .3F) / .18F));
            hand = new Vector3f(MAG_GRIP).add(magOff);
        } else if (p < .6F) {
            magOff = new Vector3f(below).mul(1 - smooth((p - .48F) / .12F));
            hand = new Vector3f(MAG_GRIP).add(magOff);
        } else {
            magOff = new Vector3f();
            if (wasEmpty && p > .64F) {                                       // a la palanca (arriba a la izquierda)
                Vector3f knob = new Vector3f(COCK_KNOB).add(0, 0, COCK_TRAVEL * cock);
                Vector3f at = new Vector3f(knob.x - .3F, knob.y + .2F, knob.z + .6F);
                float g = p < .74F ? smooth((p - .64F) / .1F) : p < .92F ? 1 : 1 - smooth((p - .92F) / .08F);
                hand = new Vector3f(MAG_GRIP).lerp(at, g);
            } else {
                hand = new Vector3f(MAG_GRIP).lerp(foregrip ? FOREGRIP_AT : FORE, smooth((p - .6F) / .14F));
            }
        }
        if (magOff != null) {
            d.render(magModel, new FpDraw.Part().move(magOff.x, magOff.y, magOff.z));
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f rest = foregrip ? FOREGRIP_AT : FORE;
        Vector3f left = d.gunPoint(rest.x, rest.y, rest.z);
        Vector3f leftPalm = foregrip ? d.gunDir(1, 0, 0) : d.gunDir(0, 1, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            boolean onCock = wasEmpty && p > .64F;
            left.lerp(onCock ? d.gunPoint(hand.x, hand.y, hand.z) : d.gunPoint(hand.x, hand.y - .4F, hand.z + .5F), w);
            leftPalm.lerp(onCock ? d.gunDir(1, -.3F, 0) : d.gunDir(0, 1, .25F), w).normalize();
        }
        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 13, supp ? -11.2F : -6.2F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
