package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Lanzallamas en primera persona, a la cadera con la izquierda en la empuñadura delantera.
 * <ul>
 *   <li>Llama piloto siempre encendida bajo la boquilla (titila; más grande mientras dispara), a plena luz.</li>
 *   <li>Disparando: temblor continuo por la presión del gas (sin retroceso).</li>
 *   <li>Manómetro: la aguja marca el combustible que queda; al cambiar el depósito sube hasta lleno.</li>
 *   <li>Recarga (depósito entero): el arma se gira para enseñar el depósito; la izquierda lo desenrosca (gira sobre su
 *       eje), lo baja y lo suelta, trae otro del cinturón, lo sube, lo enrosca y vuelve a la empuñadura.</li>
 * </ul>
 * Datos de FT en fp_guns_gen.py.
 */
final class FlamethrowerFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("flamethrower_frame"), TANK = FpDraw.part("flamethrower_tank"),
            NEEDLE = FpDraw.part("flamethrower_needle"), PILOT = FpDraw.part("flamethrower_pilot");

    private static final Vector3f TANK_AXIS = new Vector3f(5.85F, 12.5F, 2.5F);
    private static final Vector3f GAUGE = new Vector3f(8, 15.05F, 3.95F);
    private static final Vector3f PILOT_AT = new Vector3f(8, 12.15F, -14.3F);
    private static final Vector3f TANK_GRIP = new Vector3f(4.8F, 12.4F, 2.5F);     // lado exterior del depósito
    private static final Vector3f GRIP = new Vector3f(8, 9.4F, 7.3F);
    private static final Vector3f FORE = new Vector3f(8, 9.9F, -1.8F);
    private static final Vector3f SIGHT = new Vector3f(8, 17.6F, 5.0F);
    /** Aguja: vacío a la izquierda, lleno a la derecha (grados alrededor de Z). */
    private static final float NEEDLE_EMPTY = 120, NEEDLE_FULL = -120;

    private static final Vector3f HIP = new Vector3f(.30F, -.40F, -.50F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.34F);
    private static final Vector3f RELOAD = new Vector3f(-.02F, -.32F, -.85F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.46F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            L_SHOULDER_RELOAD = new Vector3f(-.55F, -1.25F, -.40F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, TANK, NEEDLE, PILOT);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 7) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        boolean firing = t >= 0 && t < 3;

        int cap = d.stack.getItem() instanceof LongGunItem g ? g.stats().capacity() : 100;
        float fuel = Mth.clamp(LongGunItem.getAmmo(d.stack) / (float) cap, 0, 1);

        // ---------------------------------------------------------------- recarga: depósito y mano izquierda
        // Camino continuo: cada tramo empieza donde acabó el anterior.
        Vector3f tankOff = new Vector3f();
        float twist = 0;
        boolean tankShown = true, dropping = false;
        Vector3f hand = null;
        Vector3f pouch = new Vector3f(-2.0F, -7.0F, 5.0F), below = new Vector3f(-1.5F, -2.5F, 0);
        if (s.loading()) {
            if (p < .12F) {                                                   // a coger el depósito
                hand = new Vector3f(FORE).lerp(TANK_GRIP, smooth(p / .12F));
            } else if (p < .3F) {                                             // lo desenrosca
                twist = -360 * smooth((p - .12F) / .18F);
                hand = new Vector3f(TANK_GRIP);
            } else if (p < .38F) {                                            // lo baja
                twist = -360;
                tankOff.set(below).mul(smooth((p - .3F) / .08F));
                hand = new Vector3f(TANK_GRIP).add(tankOff);
            } else if (p < .46F) {                                            // lo suelta (cae) y va al cinturón
                dropping = true;
                float f = (p - .38F) / .08F;
                tankOff.set(below).add(-1.0F * f, -7 * f * f, .3F * f);
                tankShown = f < .95F;
                hand = new Vector3f(TANK_GRIP).add(below).lerp(new Vector3f(TANK_GRIP).add(pouch), smooth(f));
            } else if (p < .62F) {                                            // trae otro
                tankOff.set(pouch).lerp(below, smooth((p - .46F) / .16F));
                hand = new Vector3f(TANK_GRIP).add(tankOff);
                twist = -360;
            } else if (p < .7F) {                                             // lo sube
                twist = -360;
                tankOff.set(below).mul(1 - smooth((p - .62F) / .08F));
                hand = new Vector3f(TANK_GRIP).add(tankOff);
            } else if (p < .86F) {                                            // lo enrosca
                twist = -360 * (1 - smooth((p - .7F) / .16F));
                hand = new Vector3f(TANK_GRIP);
            } else {                                                          // vuelve a la empuñadura
                hand = new Vector3f(TANK_GRIP).lerp(FORE, smooth((p - .86F) / .14F));
            }
            // la aguja: cae a cero al quitar el depósito y sube a lleno al enroscar el nuevo
            fuel = p < .3F ? fuel : p < .38F ? fuel * (1 - smooth((p - .3F) / .08F)) : p < .7F ? 0 : smooth((p - .7F) / .16F);
        }

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        // recarga: cruzado delante con el costado izquierdo (el depósito) hacia la cámara
        float pitch = -24 * sprint;
        float yaw = 70 * reload + 40 * sprint;
        float roll = 25 * reload - 12 * sprint;
        if (dropping) {
            roll += 2 * (float) Math.sin((p - .38F) / .08F * Math.PI);
        }
        if (firing) {                                                         // presión del gas: temblor continuo
            pitch += Mth.sin(now * 7.3F) * .5F;
            yaw += Mth.cos(now * 9.1F) * .5F;
            anchor.add(0, 0, .01F);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(NEEDLE, new FpDraw.Part().rotZ(GAUGE.x, GAUGE.y, GAUGE.z, Mth.lerp(fuel, NEEDLE_EMPTY, NEEDLE_FULL)));
        if (tankShown) {
            d.render(TANK, new FpDraw.Part().move(tankOff.x, tankOff.y, tankOff.z)
                    .rotate(TANK_AXIS.x, TANK_AXIS.y, TANK_AXIS.z, Axis.ZP.rotationDegrees(twist)));
        }
        if (!s.loading() || p < .3F || p > .86F) {                            // sin depósito no hay piloto
            float flick = 1 + .18F * Mth.sin(now * 2.3F) + .12F * Mth.sin(now * 5.7F + 1.3F);
            float size = (firing ? 1.7F : 1.0F) * flick;
            d.renderGlow(PILOT, scaleAbout(PILOT_AT, size));
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f left = d.gunPoint(FORE.x - .3F, FORE.y, FORE.z);
        Vector3f leftPalm = d.gunDir(1, 0, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            float back = p > .86F ? smooth((p - .86F) / .14F) : 0;          // al volver, la misma posición que en la empuñadura
            Vector3f at = new Vector3f(hand.x - .3F, hand.y, hand.z);
            left.lerp(d.gunPoint(at.x, at.y, at.z), w);
            Vector3f palm = new Vector3f(1, 0, 0);
            leftPalm.lerp(d.gunDir(palm.x, palm.y, palm.z), w).normalize();
        }
        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), leftPalm);

        // ---------------------------------------------------------------- boquilla
        Vector3f m = d.gunPoint(8, 13, -14.2F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }

    /** Escala uniforme alrededor de un punto (píxeles). */
    private static FpDraw.Part scaleAbout(Vector3f c, float k) {
        FpDraw.Part part = new FpDraw.Part();
        part.m.translate(c.x / 16 - .5F, c.y / 16 - .5F, c.z / 16 - .5F).scale(k)
                .translate(-(c.x / 16 - .5F), -(c.y / 16 - .5F), -(c.z / 16 - .5F));
        return part;
    }
}
