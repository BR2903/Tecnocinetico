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
 * Cañón de Impulso en primera persona, a la cadera con la izquierda en la empuñadura delantera.
 * <ul>
 *   <li>Núcleo de cinetrita encendido (a plena luz) mientras la célula tiene carga; con la célula gastada, apagado.</li>
 *   <li>Disparo: golpe muy fuerte hacia atrás y arriba; los tres anillos del emisor destellan de atrás hacia delante.</li>
 *   <li>Recarga (célula entera): el arma se gira para enseñar el costado izquierdo; la izquierda levanta la abrazadera,
 *       saca la célula gastada (oscura) y la suelta, trae una nueva (cian) del cinturón, la mete, cierra la abrazadera y
 *       el emisor hace una pasada de carga antes de volver a la empuñadura.</li>
 * </ul>
 * Datos de PC en fp_guns_gen.py.
 */
final class PulseCannonFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("pulse_cannon_frame"), CLAMP = FpDraw.part("pulse_cannon_clamp"),
            CELL = FpDraw.part("pulse_cannon_cell"), CELL_SPENT = FpDraw.part("pulse_cannon_cell_spent"),
            CORE = FpDraw.part("pulse_cannon_core"), WIDE = FpDraw.part("pulse_cannon_wide"), LENS = FpDraw.part("pulse_cannon_lens"),
            REGULATOR = FpDraw.part("pulse_cannon_regulator");
    private static final ResourceLocation[] RINGS = {FpDraw.part("pulse_cannon_ring0"), FpDraw.part("pulse_cannon_ring1"),
            FpDraw.part("pulse_cannon_ring2")};

    private static final Vector3f CLAMP_PIVOT = new Vector3f(6.55F, 14.15F, 2.0F);
    private static final Vector3f CELL_GRIP = new Vector3f(4.6F, 12.3F, 1.8F);     // lado exterior de la célula
    private static final Vector3f CLAMP_GRIP = new Vector3f(4.7F, 13.8F, 1.8F);
    private static final Vector3f GRIP = new Vector3f(8, 9.6F, 7.5F);
    private static final Vector3f FORE = new Vector3f(8, 8.6F, -3.9F);
    private static final Vector3f SIGHT = new Vector3f(8, 16.6F, 3.7F);
    private static final float CLAMP_OPEN = -110;

    private static final Vector3f HIP = new Vector3f(.32F, -.46F, -.68F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.36F);
    private static final Vector3f RELOAD = new Vector3f(-.02F, -.32F, -.85F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.46F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            L_SHOULDER_RELOAD = new Vector3f(-.55F, -1.25F, -.40F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, CLAMP, CELL, CELL_SPENT, CORE, WIDE, LENS, REGULATOR, RINGS[0], RINGS[1], RINGS[2]);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 7) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        boolean charged = LongGunItem.getAmmo(d.stack) > 0;

        // ---------------------------------------------------------------- recarga: abrazadera, célula y mano izquierda
        // Camino continuo: cada tramo empieza donde acabó el anterior.
        float clamp = 0;
        Vector3f cellOff = new Vector3f();
        boolean cellShown = true, spent = !charged, dropping = false, sweep = false;
        float sweepK = 0;
        Vector3f hand = null;
        Vector3f out = new Vector3f(-2.2F, -0.6F, 0), pouch = new Vector3f(-2.0F, -7.0F, 4.0F);
        if (s.loading()) {
            spent = true;
            if (p < .1F) {                                                    // a la abrazadera
                hand = new Vector3f(FORE).lerp(CLAMP_GRIP, smooth(p / .1F));
            } else if (p < .2F) {                                             // la levanta; la célula asoma
                float f = smooth((p - .1F) / .1F);
                clamp = CLAMP_OPEN * f;
                cellOff.set(-.5F * f, .2F * f, 0);
                hand = new Vector3f(CLAMP_GRIP).lerp(new Vector3f(CLAMP_GRIP).add(-1.2F, 1.6F, 0), f)
                        .lerp(new Vector3f(CELL_GRIP).add(cellOff), smooth(Math.max(0, (p - .16F) / .04F)));
            } else if (p < .3F) {                                             // saca la célula
                clamp = CLAMP_OPEN;
                cellOff.set(-.5F, .2F, 0).lerp(out, smooth((p - .2F) / .1F));
                hand = new Vector3f(CELL_GRIP).add(cellOff);
            } else if (p < .38F) {                                            // la suelta (cae) y va al cinturón
                clamp = CLAMP_OPEN;
                dropping = true;
                float f = (p - .3F) / .08F;
                cellOff.set(out).add(-.8F * f, -7 * f * f, .3F * f);
                cellShown = f < .95F;
                hand = new Vector3f(CELL_GRIP).add(out).lerp(new Vector3f(CELL_GRIP).add(pouch), smooth(f));
            } else if (p < .56F) {                                            // trae una nueva
                clamp = CLAMP_OPEN;
                spent = false;
                cellOff.set(pouch).lerp(out, smooth((p - .38F) / .18F));
                hand = new Vector3f(CELL_GRIP).add(cellOff);
            } else if (p < .66F) {                                            // la mete
                clamp = CLAMP_OPEN;
                spent = false;
                cellOff.set(out).mul(1 - smooth((p - .56F) / .1F));
                hand = new Vector3f(CELL_GRIP).add(cellOff);
            } else if (p < .76F) {                                            // cierra la abrazadera
                spent = false;
                float f = smooth((p - .66F) / .1F);
                clamp = CLAMP_OPEN * (1 - f);
                Vector3f open = new Vector3f(CLAMP_GRIP).add(-1.2F, 1.6F, 0);
                hand = new Vector3f(CELL_GRIP).lerp(open, smooth(Math.min(1, (p - .66F) / .04F))).lerp(CLAMP_GRIP, f);
            } else {                                                          // pasada de carga y vuelve a la empuñadura
                spent = false;
                sweep = p > .78F && p < .94F;
                sweepK = (p - .78F) / .16F;
                hand = new Vector3f(CLAMP_GRIP).lerp(FORE, smooth((p - .76F) / .24F));
            }
        }

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = -24 * sprint;
        float yaw = 70 * reload + 40 * sprint + 8 * (1 - aim) * (1 - reload) * (1 - sprint);   // a la cadera, algo cruzado
        float roll = 25 * reload - 12 * sprint;
        if (dropping) {
            roll += 2 * (float) Math.sin((p - .3F) / .08F * Math.PI);
        }
        if (s.loading() && p > .62F && p < .7F) {                             // la célula encaja: golpe
            pitch += 3 * (float) Math.sin((p - .62F) / .08F * Math.PI);
        }
        if (t >= 0 && t < 14) {                                               // retroceso muy fuerte
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .45F)) * GunAnimState.kickStrength;
            pitch += 11 * kick;
            roll += 2.5F * GunAnimState.roll * kick;
            anchor.add(0, .02F * kick, .12F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(CLAMP, new FpDraw.Part().rotZ(CLAMP_PIVOT.x, CLAMP_PIVOT.y, CLAMP_PIVOT.z, clamp));
        if ((mods & 1) != 0) {
            d.render(WIDE, null);
        }
        if ((mods & 2) != 0) {
            d.render(LENS, null);
        }
        if ((mods & 4) != 0) {
            d.render(REGULATOR, null);
        }
        if (cellShown) {
            FpDraw.Part cp = new FpDraw.Part().move(cellOff.x, cellOff.y, cellOff.z);
            if (spent) {
                d.render(CELL_SPENT, cp);
            } else {
                d.renderGlow(CELL, cp);
            }
        }
        boolean coreOn = !s.loading() ? charged : p > .76F;
        if (coreOn && Mth.sin(now * 1.7F) > -0.97F) {                          // zumbido: algún parpadeo
            d.renderGlow(CORE, null);
        }
        for (int i = 0; i < 3; i++) {
            // disparo: de atrás (anillo 2) hacia delante (anillo 0); recarga: la misma pasada, más lenta
            int k = 2 - i;
            boolean on = t >= 0 && t >= k * .7F && t < k * .7F + 2.5F
                    || sweep && sweepK >= k / 3.0F && sweepK < k / 3.0F + .45F;
            if (on) {
                d.renderGlow(RINGS[i], null);
            }
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f left = d.gunPoint(FORE.x - .3F, FORE.y, FORE.z);
        Vector3f leftPalm = d.gunDir(1, 0, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            left.lerp(d.gunPoint(hand.x - .3F, hand.y, hand.z), w);
            leftPalm.lerp(d.gunDir(1, 0, 0), w).normalize();
        }
        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), leftPalm);

        // ---------------------------------------------------------------- boca del emisor
        Vector3f m = d.gunPoint(8, 13, (mods & 1) != 0 ? -13.3F : -12.8F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
