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
 * Rifle Semiautomático en primera persona, al hombro con la izquierda en el guardamanos.
 * <ul>
 *   <li>Disparo: salto del arma; la palanca de carga va atrás y vuelve sola, y la vaina sale despedida a la derecha.</li>
 *   <li>Recarga (cargador entero, {@link LongGunItem#loadProgress} = toda la recarga): el arma se ladea, la izquierda
 *       saca el cargador y lo suelta (cae), trae otro del cinturón, lo mete de un golpe y, si el arma estaba vacía,
 *       pasa por encima del cajón y tira de la palanca de carga.</li>
 * </ul>
 * Módulos: mira telescópica, cerrojo pulido (palanca de latón) y cañón de inercita con freno de boca. Datos de SR en fp_guns_gen.py.
 */
final class SemiRifleFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("semi_rifle_frame"), BARREL = FpDraw.part("semi_rifle_barrel"),
            BARREL_HEAVY = FpDraw.part("semi_rifle_barrel_heavy"), HANDLE = FpDraw.part("semi_rifle_handle"),
            HANDLE_POLISHED = FpDraw.part("semi_rifle_handle_polished"), MAG = FpDraw.part("semi_rifle_mag"),
            SCOPE = FpDraw.part("semi_rifle_scope"), CASE = FpDraw.part("semi_rifle_case");

    private static final float TRAVEL = 2.6F;
    private static final Vector3f HANDLE_KNOB = new Vector3f(9.2F, 12.7F, 4.55F);
    private static final Vector3f MAG_GRIP = new Vector3f(8.0F, 8.6F, 4.0F);    // donde la mano coge el cargador
    private static final Vector3f CASE_C = new Vector3f(8, 13, 4.6F);
    private static final Vector3f GRIP = new Vector3f(8, 10.9F, 11.0F);
    private static final Vector3f FORE = new Vector3f(8, 11.2F, -4.0F);
    private static final Vector3f IRON = new Vector3f(8, 14.3F, 7.75F), GLASS = new Vector3f(8, 15.3F, 7.6F);

    private static final Vector3f HIP = new Vector3f(.30F, -.36F, -.34F);
    private static final Vector3f AIM_IRON = new Vector3f(0F, 0F, -.26F), AIM_GLASS = new Vector3f(0F, 0F, -.20F);
    private static final Vector3f RELOAD = new Vector3f(.10F, -.30F, -.52F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.44F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, BARREL, BARREL_HEAVY, HANDLE, HANDLE_POLISHED, MAG, SCOPE, CASE);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean scope = (mods & 1) != 0, polished = (mods & 2) != 0, heavy = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        boolean wasEmpty = s.ammoAtStart == 0;

        // ---------------------------------------------------------------- palanca de carga
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        float handle = 0;
        if (t >= 0 && t < 3 && !s.loading()) {
            handle = t < .6F ? t / .6F : 1 - smooth((t - .6F) / 2.4F);
        }
        // al final de la recarga, si estaba vacía: tirón de la palanca
        float charge = wasEmpty && p > .78F ? (p < .88F ? smooth((p - .78F) / .1F) : 1 - smooth((p - .88F) / .06F)) : 0;
        handle = Math.max(handle, charge);

        // ---------------------------------------------------------------- pose del arma
        Vector3f sight = scope ? GLASS : IRON;
        Vector3f aimAnchor = new Vector3f(scope ? AIM_GLASS : AIM_IRON).add(new Vector3f(GRIP).sub(sight).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 12 * reload - 24 * sprint;
        float yaw = 24 * reload + 42 * sprint;
        float roll = -32 * reload - 14 * sprint;
        // golpe del cargador al entrar
        if (p > .6F && p < .72F) {
            pitch += 4 * (float) Math.sin((p - .6F) / .12F * Math.PI);
        }
        if (t >= 0 && t < 14) {
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .5F)) * GunAnimState.kickStrength;
            pitch += 7 * kick;
            roll += 2 * GunAnimState.roll * kick;
            anchor.add(0, .012F * kick, .06F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(heavy ? BARREL_HEAVY : BARREL, null);
        if (scope) {
            d.render(SCOPE, null);
        }
        d.render(polished ? HANDLE_POLISHED : HANDLE, new FpDraw.Part().move(0, 0, TRAVEL * handle));
        // vaina despedida
        if (t >= .5F && t < 8 && !s.loading()) {
            float e = t - .5F;
            d.render(CASE, new FpDraw.Part().move(1.7F * e, 1.6F * e - .35F * e * e, .7F * e).rotZ(CASE_C.x, CASE_C.y, CASE_C.z, -60 * e));
        }

        // cargador: en su sitio / sale con la mano / cae / el nuevo sube
        Vector3f pouch = new Vector3f(-3.5F, -6.0F, 6.0F);                     // cinturón, desde el cargador puesto
        Vector3f below = new Vector3f(0, -3.6F, .6F);
        Vector3f magOff = null;
        Vector3f hand = null;                                                 // posición de la mano izquierda (px)
        if (!s.loading()) {
            magOff = new Vector3f();
        } else if (p < .12F) {
            magOff = new Vector3f();
            hand = new Vector3f(MAG_GRIP).lerp(new Vector3f(FORE), 1 - smooth(p / .12F));
        } else if (p < .22F) {
            magOff = new Vector3f(below).mul(smooth((p - .12F) / .1F));
            hand = new Vector3f(MAG_GRIP).add(magOff);
        } else if (p < .3F) {                                                 // lo suelta: cae
            float f = (p - .22F) * 40;
            d.render(MAG, new FpDraw.Part().move(.2F * f, below.y - .9F * f * f, below.z + .4F * f));
            hand = new Vector3f(MAG_GRIP).add(below).lerp(new Vector3f(MAG_GRIP).add(pouch), smooth((p - .22F) / .08F));
        } else if (p < .5F) {
            magOff = new Vector3f(pouch).lerp(below, smooth((p - .3F) / .2F));
            hand = new Vector3f(MAG_GRIP).add(magOff);
        } else if (p < .64F) {
            magOff = new Vector3f(below).mul(1 - smooth((p - .5F) / .14F));
            hand = new Vector3f(MAG_GRIP).add(magOff);
        } else {
            magOff = new Vector3f();
            if (wasEmpty && p > .7F) {                                        // por encima del cajón, a la palanca
                Vector3f knob = new Vector3f(HANDLE_KNOB).add(0, 0, TRAVEL * handle);
                Vector3f at = new Vector3f(knob.x + .4F, knob.y + .6F, knob.z + .4F);
                float g = p < .78F ? smooth((p - .7F) / .08F) : p < .95F ? 1 : 1 - smooth((p - .95F) / .05F);
                hand = new Vector3f(MAG_GRIP).lerp(at, g);
            } else {
                hand = new Vector3f(MAG_GRIP).lerp(new Vector3f(FORE), smooth((p - .64F) / .14F));
            }
        }
        if (magOff != null) {
            d.render(MAG, new FpDraw.Part().move(magOff.x, magOff.y, magOff.z));
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z);
        Vector3f leftPalm = d.gunDir(0, 1, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            left.lerp(d.gunPoint(hand.x, hand.y - .4F, hand.z + .5F), w);
            boolean overTop = wasEmpty && p > .7F;
            leftPalm.lerp(overTop ? d.gunDir(.4F, -1, 0) : d.gunDir(0, 1, .25F), w).normalize();
        }
        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 13, heavy ? -15.8F : -14.6F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
