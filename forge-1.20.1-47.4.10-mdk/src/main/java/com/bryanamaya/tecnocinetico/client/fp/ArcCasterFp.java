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
 * Arco Voltaico en primera persona, al hombro con la izquierda en el guardamanos bajo la cámara de la bobina.
 * <ul>
 *   <li>Con carga: la bobina brilla tenue y de vez en cuando salta una chispa entre los electrodos.</li>
 *   <li>Disparo: la chispa entre los electrodos y la bobina encendidas (parpadean) y un golpe seco.</li>
 *   <li>Recarga (célula entera): la izquierda baja la célula gastada (oscura), la suelta, trae otra (cian) del cinturón,
 *       la mete de un golpe y vuelve; al encajar, la bobina se enciende y salta una chispa.</li>
 * </ul>
 * Datos de AC en fp_guns_gen.py.
 */
final class ArcCasterFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("arc_caster_frame"), CELL = FpDraw.part("arc_caster_cell"),
            CELL_SPENT = FpDraw.part("arc_caster_cell_spent"), ARC = FpDraw.part("arc_caster_arc"), COIL = FpDraw.part("arc_caster_coil"),
            CHAIN = FpDraw.part("arc_caster_chain"), IONIZER = FpDraw.part("arc_caster_ionizer"), CAPACITOR = FpDraw.part("arc_caster_capacitor");

    private static final Vector3f CELL_GRIP = new Vector3f(8, 7.2F, 2.7F);
    private static final Vector3f GRIP = new Vector3f(8, 9.4F, 8.5F);
    private static final Vector3f FORE = new Vector3f(8, 10.2F, -3.5F);
    private static final Vector3f SIGHT = new Vector3f(8, 15.2F, 6.9F);

    private static final Vector3f HIP = new Vector3f(.34F, -.44F, -.74F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.30F);
    private static final Vector3f RELOAD = new Vector3f(.10F, -.30F, -.68F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.44F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, CELL, CELL_SPENT, ARC, COIL, CHAIN, IONIZER, CAPACITOR);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        boolean charged = LongGunItem.getAmmo(d.stack) > 0;
        boolean firing = t >= 0 && t < 4;

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 10 * reload - 26 * sprint;
        float yaw = 22 * reload + 40 * sprint + 13 * (1 - aim) * (1 - reload) * (1 - sprint);   // a la cadera, cruzado: se ven la bobina y los electrodos
        float roll = -30 * reload - 12 * sprint;
        if (p > .56F && p < .68F) {                                           // la célula encaja: golpe
            pitch += 4 * (float) Math.sin((p - .56F) / .12F * Math.PI);
        }
        if (t >= 0 && t < 8) {                                                // golpe seco, poco retroceso
            float kick = (t < .5F ? t * 2 : (float) Math.exp(-(t - .5F) * .8F)) * GunAnimState.kickStrength;
            pitch += 3.5F * kick;
            yaw += Mth.sin(now * 13.7F) * .6F * kick;                         // la descarga sacude
            anchor.add(0, .005F * kick, .05F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        if ((mods & 1) != 0) {
            d.render(CHAIN, null);
        }
        if ((mods & 2) != 0) {
            d.render(IONIZER, null);
        }
        if ((mods & 4) != 0) {
            d.render(CAPACITOR, null);
        }

        // célula (camino continuo de la mano)
        Vector3f pouch = new Vector3f(-3.5F, -5.0F, 6.0F);
        Vector3f below = new Vector3f(0, -3.6F, .4F);
        Vector3f cellOff = new Vector3f();
        Vector3f hand = null;
        boolean shown = true, spent = !charged;
        if (s.loading()) {
            spent = p < .3F;
            if (p < .12F) {
                hand = new Vector3f(FORE).lerp(CELL_GRIP, smooth(p / .12F));
            } else if (p < .22F) {
                cellOff.set(below).mul(smooth((p - .12F) / .1F));
                hand = new Vector3f(CELL_GRIP).add(cellOff);
            } else if (p < .3F) {                                             // la suelta: cae
                shown = false;
                float f = (p - .22F) * 40;
                d.render(CELL_SPENT, new FpDraw.Part().move(.2F * f, below.y - .9F * f * f, below.z + .4F * f));
                hand = new Vector3f(CELL_GRIP).add(below).lerp(new Vector3f(CELL_GRIP).add(pouch), smooth((p - .22F) / .08F));
            } else if (p < .48F) {
                cellOff.set(pouch).lerp(below, smooth((p - .3F) / .18F));
                hand = new Vector3f(CELL_GRIP).add(cellOff);
            } else if (p < .6F) {
                cellOff.set(below).mul(1 - smooth((p - .48F) / .12F));
                hand = new Vector3f(CELL_GRIP).add(cellOff);
            } else {
                hand = new Vector3f(CELL_GRIP).lerp(FORE, smooth((p - .6F) / .2F));
            }
        }
        if (shown) {
            FpDraw.Part cp = new FpDraw.Part().move(cellOff.x, cellOff.y, cellOff.z);
            if (spent) {
                d.render(CELL_SPENT, cp);
            } else {
                d.renderGlow(CELL, cp);
            }
        }

        // bobina y chispa: disparando parpadean; con carga, una chispa de vez en cuando; al encajar la célula, encendido
        boolean rearm = s.loading() && p > .6F && p < .72F;
        boolean idleSpark = charged && !s.loading() && Mth.sin(now * .9F) > .985F;
        if (firing && Mth.sin(now * 9.0F) > -.3F || rearm) {
            d.renderGlow(COIL, null);
        } else if (charged && !s.loading() && Mth.sin(now * .35F) > 0) {
            d.renderGlow(COIL, null);                                         // zumbido: la bobina late despacio
        }
        if (firing && Mth.sin(now * 11.0F) > -.5F || idleSpark || rearm && Mth.sin(now * 7.0F) > 0) {
            boolean flip = Mth.sin(now * 5.3F) > 0;                           // la chispa cambia de forma
            d.renderGlow(ARC, flip ? null : new FpDraw.Part().rotZ(8, 13, -12.9F, 180));
        }

        // ---------------------------------------------------------------- manos
        Vector3f left = d.gunPoint(FORE.x, FORE.y - .4F, FORE.z);
        Vector3f leftPalm = d.gunDir(0, 1, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            float onCell = p < .12F ? smooth(p / .12F) : p < .6F ? 1 : 1 - smooth((p - .6F) / .2F);
            left.lerp(d.gunPoint(hand.x, hand.y - .4F, hand.z + .5F * onCell), w);
            leftPalm.lerp(d.gunDir(0, 1, .25F * onCell), w).normalize();
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca (entre los electrodos)
        Vector3f m = d.gunPoint(8, 13, -13.1F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
