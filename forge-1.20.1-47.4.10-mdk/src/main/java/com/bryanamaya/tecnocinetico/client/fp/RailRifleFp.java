package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.client.PistolInputHandler;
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
 * Rifle de Riel en primera persona, al hombro con la izquierda bajo el bus de los raíles.
 * <ul>
 *   <li>Carga (mantener el clic): los segmentos de cinetrita de los raíles se encienden de atrás hacia delante (el
 *       siguiente parpadea), el arma tiembla cada vez más y se recoge un poco hacia el hombro.</li>
 *   <li>Disparo: golpe fuerte hacia arriba y atrás; los raíles destellan enteros y se apagan.</li>
 *   <li>Recarga (cargador entero): el arma se ladea, la izquierda saca el cargador, lo suelta, trae otro y lo mete;
 *       los condensadores se rearman (los raíles hacen una pasada de luz) y la mano vuelve al bus.</li>
 * </ul>
 * La mira es integrada: al apuntar del todo se ve el visor (no se dibuja el arma). Datos de RR en fp_guns_gen.py.
 */
final class RailRifleFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("rail_rifle_frame"), RAILS = FpDraw.part("rail_rifle_rails"),
            RAILS_REINFORCED = FpDraw.part("rail_rifle_rails_reinforced"), COILS = FpDraw.part("rail_rifle_coils"),
            BANK2 = FpDraw.part("rail_rifle_bank2"), MAG = FpDraw.part("rail_rifle_mag"), SEG = FpDraw.part("rail_rifle_seg");

    private static final int SEGS = 6;
    private static final float SEG_STEP = 2.6F;
    private static final Vector3f MAG_GRIP = new Vector3f(8, 8.4F, 4.9F);
    private static final Vector3f GRIP = new Vector3f(8, 9.2F, 7.4F);
    private static final Vector3f FORE = new Vector3f(8, 10.4F, -5.0F);
    private static final Vector3f EYE = new Vector3f(8, 15.3F, 9.8F);

    private static final Vector3f HIP = new Vector3f(.30F, -.42F, -.66F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.26F);
    private static final Vector3f RELOAD = new Vector3f(.10F, -.30F, -.72F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.44F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, RAILS, RAILS_REINFORCED, COILS, BANK2, MAG, SEG);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean bank2 = (mods & 1) != 0, coils = (mods & 2) != 0, reinforced = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        float charge = s.loading() ? 0 : PistolInputHandler.railCharge();
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(EYE).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 10 * reload - 26 * sprint;
        float yaw = 22 * reload + 40 * sprint + 6 * (1 - aim) * (1 - reload) * (1 - sprint);   // a la cadera, algo cruzado
        float roll = -30 * reload - 12 * sprint;
        if (p > .56F && p < .68F) {                                           // golpe del cargador al entrar
            pitch += 4 * (float) Math.sin((p - .56F) / .12F * Math.PI);
        }
        if (charge > 0) {                                                     // cargando: tiembla cada vez más
            float c = charge * charge;
            pitch += Mth.sin(now * 8.3F) * .5F * c;
            yaw += Mth.cos(now * 10.1F) * .5F * c;
            anchor.add(0, 0, .03F * charge);
        }
        if (t >= 0 && t < 12) {                                               // retroceso fuerte
            float kick = (t < .8F ? t / .8F : (float) Math.exp(-(t - .8F) * .55F)) * GunAnimState.kickStrength;
            pitch += 7 * kick;
            roll += 2 * GunAnimState.roll * kick;
            anchor.add(0, .01F * kick, .07F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(reinforced ? RAILS_REINFORCED : RAILS, null);
        if (bank2) {
            d.render(BANK2, null);
        }
        if (coils) {
            d.render(COILS, null);
        }

        // segmentos de cinetrita encendidos: carga, destello del disparo o pasada al rearmarse tras recargar
        float lit = charge * SEGS;
        if (t >= 0 && t < 4) {
            lit = Math.max(lit, SEGS * (1 - t / 4));                          // destello que se apaga
        }
        if (s.loading() && p > .62F && p < .82F) {                            // rearme: una pasada de atrás a delante
            lit = Math.max(lit, SEGS * smooth((p - .62F) / .2F));
        }
        int full = Math.min(SEGS, (int) lit);
        for (int i = 0; i < full; i++) {
            d.renderGlow(SEG, new FpDraw.Part().move(0, 0, -SEG_STEP * i));
        }
        if (full < SEGS && lit - full > .2F && Mth.sin(now * 5.1F) > 0) {      // el siguiente parpadea
            d.renderGlow(SEG, new FpDraw.Part().move(0, 0, -SEG_STEP * full));
        }

        // cargador (camino continuo de la mano)
        Vector3f pouch = new Vector3f(-3.5F, -5.0F, 6.0F);
        Vector3f below = new Vector3f(0, -3.4F, .4F);
        Vector3f magOff = new Vector3f();
        Vector3f hand = null;
        boolean magShown = true;
        if (s.loading()) {
            if (p < .12F) {
                hand = new Vector3f(FORE).lerp(MAG_GRIP, smooth(p / .12F));
            } else if (p < .22F) {
                magOff.set(below).mul(smooth((p - .12F) / .1F));
                hand = new Vector3f(MAG_GRIP).add(magOff);
            } else if (p < .3F) {                                             // lo suelta: cae
                magShown = false;
                float f = (p - .22F) * 40;
                d.render(MAG, new FpDraw.Part().move(.2F * f, below.y - .9F * f * f, below.z + .4F * f));
                hand = new Vector3f(MAG_GRIP).add(below).lerp(new Vector3f(MAG_GRIP).add(pouch), smooth((p - .22F) / .08F));
            } else if (p < .48F) {
                magOff.set(pouch).lerp(below, smooth((p - .3F) / .18F));
                hand = new Vector3f(MAG_GRIP).add(magOff);
            } else if (p < .6F) {
                magOff.set(below).mul(1 - smooth((p - .48F) / .12F));
                hand = new Vector3f(MAG_GRIP).add(magOff);
            } else {
                hand = new Vector3f(MAG_GRIP).lerp(FORE, smooth((p - .6F) / .2F));
            }
        }
        if (magShown) {
            d.render(MAG, new FpDraw.Part().move(magOff.x, magOff.y, magOff.z));
        }

        // ---------------------------------------------------------------- manos
        Vector3f left = d.gunPoint(FORE.x, FORE.y - .4F, FORE.z);
        Vector3f leftPalm = d.gunDir(0, 1, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            float onMag = p < .12F ? smooth(p / .12F) : p < .6F ? 1 : 1 - smooth((p - .6F) / .2F);
            Vector3f at = new Vector3f(hand.x, hand.y - .4F, hand.z + .5F * onMag);
            left.lerp(d.gunPoint(at.x, at.y, at.z), w);
            leftPalm.lerp(d.gunDir(0, 1, .25F * onMag), w).normalize();
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca
        Vector3f m = d.gunPoint(8, 13, -15.8F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
