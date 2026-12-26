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
 * Francotirador en primera persona: rifle de precisión con mira grande integrada (al apuntar del todo se ve por el
 * visor, ver PistolInputHandler.scoped).
 * <ul>
 *   <li>Disparo: retroceso fuerte; tras él la mano derecha sube la palanca, lleva el cerrojo atrás (la vaina sale
 *       despedida a la derecha), lo vuelve a cerrar y regresa a la empuñadura (más deprisa con el Cerrojo Rápido).</li>
 *   <li>Recarga (bala a bala): el arma se ladea, se abre el cerrojo y la mano derecha mete cada bala por la ventana de
 *       expulsión, de lado (la mira tapa la de arriba); al terminar cierra el cerrojo.</li>
 * </ul>
 * Módulos: freno de boca, cerrojo rápido (pomo grande pulido) y cañón perforante (inercita estriado). Datos de SN en
 * fp_guns_gen.py.
 */
final class SniperFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("kinetic_sniper_frame"),
            BARREL = FpDraw.part("kinetic_sniper_barrel"), BARREL_BRAKE = FpDraw.part("kinetic_sniper_barrel_brake"),
            BARREL_PIERCING = FpDraw.part("kinetic_sniper_barrel_piercing"),
            BARREL_BRAKE_PIERCING = FpDraw.part("kinetic_sniper_barrel_brake_piercing"),
            BOLT = FpDraw.part("kinetic_sniper_bolt"), BOLT_FAST = FpDraw.part("kinetic_sniper_bolt_fast"),
            ROUND = FpDraw.part("kinetic_sniper_round");

    private static final float AXIS_X = 8, AXIS_Y = 13.3F, OPEN_DEG = 60, TRAVEL = 3.6F;
    private static final float KNOB_X = 9.34F, KNOB_Y = 11.96F, KNOB_Z = 9.8F;
    private static final Vector3f ROUND_C = new Vector3f(8, 13, 5.8F);          // centro de la bala en el modelo
    private static final Vector3f GRIP = new Vector3f(8, 9.4F, 9.5F);
    private static final Vector3f FORE = new Vector3f(8, 11.0F, -4.5F);
    private static final Vector3f GLASS = new Vector3f(8, 15.4F, 10.9F);

    private static final Vector3f HIP = new Vector3f(.32F, -.38F, -.46F);
    private static final Vector3f AIM_GLASS = new Vector3f(0F, 0F, -.26F);
    private static final Vector3f RELOAD = new Vector3f(.25F, -.26F, -.95F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.44F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            R_SHOULDER_RELOAD = new Vector3f(1.0F, -1.2F, -.3F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, BARREL, BARREL_BRAKE, BARREL_PIERCING, BARREL_BRAKE_PIERCING, BOLT, BOLT_FAST, ROUND);
    }

    /** Pose del cerrojo para un ciclo completo u (0..1): giro de la palanca y recorrido hacia atrás. */
    private static float[] cycle(float u) {
        float lift = u < .15F ? smooth(u / .15F) : u < .82F ? 1 : 1 - smooth((u - .82F) / .18F);
        float back = u < .15F ? 0 : u < .4F ? smooth((u - .15F) / .25F) : u < .55F ? 1 : u < .82F ? 1 - smooth((u - .55F) / .27F) : 0;
        return new float[]{lift, back};
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean brake = (mods & 1) != 0, fast = (mods & 2) != 0, piercing = (mods & 4) != 0;
        LongGunItem gun = (LongGunItem) d.stack.getItem();
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- cerrojo
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        float cycleTicks = Math.max(8, gun.cooldown(d.stack) - 3);           // empieza tras 3 ticks de retroceso
        float u = t >= 3 && t < 3 + cycleTicks ? (t - 3) / cycleTicks : -1;
        float lift = 0, back = 0, handOnBolt = 0;
        if (u >= 0 && !s.loading()) {
            float[] c = cycle(u);
            lift = c[0];
            back = c[1];
            handOnBolt = u < .1F ? smooth(u / .1F) : u > .9F ? 1 - smooth((u - .9F) / .1F) : 1;
        }
        // recarga: abrir al empezar, cerrar al terminar
        if (s.loading() || s.loadEnd > s.loadStart && now - s.loadEnd < 8) {
            float o = s.loading() ? (now - s.loadStart) / 6 : 1 - (now - s.loadEnd) / 8;
            float[] c = cycle(Mth.clamp(o, 0, 1) * .4F);                       // la primera mitad del ciclo = abrir
            lift = c[0];
            back = c[1];
            float h = s.loading() ? smooth((now - s.loadStart) / 2) : smooth((8 - (now - s.loadEnd)) / 2);
            handOnBolt = Math.max(handOnBolt, h);
        }

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM_GLASS).add(new Vector3f(GRIP).sub(GLASS).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        // recarga: girado a la derecha para enseñar la ventana de expulsión (la mira tapa el cerrojo por arriba)
        float pitch = 10 * reload - 24 * sprint + 2 * handOnBolt * (1 - reload);
        float yaw = -65 * reload + 42 * sprint;
        float roll = -20 * reload - 14 * sprint + 8 * handOnBolt * (1 - reload);
        if (t >= 0 && t < 16) {
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .45F)) * GunAnimState.kickStrength;
            pitch += 8 * kick;
            roll += 2 * GunAnimState.roll * kick;
            anchor.add(0, .012F * kick, .045F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        FpDraw.Part bolt = new FpDraw.Part().move(0, 0, TRAVEL * back).rotZ(AXIS_X, AXIS_Y, KNOB_Z, OPEN_DEG * lift);
        d.render(FRAME, null);
        d.render(brake ? (piercing ? BARREL_BRAKE_PIERCING : BARREL_BRAKE) : piercing ? BARREL_PIERCING : BARREL, null);
        d.render(fast ? BOLT_FAST : BOLT, bolt);
        // con el cerrojo atrás se ve la bala de arriba del depósito
        if (back > .6F && s.ammo > 0) {
            d.render(ROUND, new FpDraw.Part().move(0, -.35F, 0));
        }
        // vaina despedida a la derecha al llevar el cerrojo atrás tras un disparo
        if (u >= .38F && u < .9F && !s.loading()) {
            float e = (u - .38F) * cycleTicks;
            d.render(ROUND, new FpDraw.Part().move(1.6F * e, 1.9F * e - .5F * e * e, 1.2F * e).rotZ(ROUND_C.x, ROUND_C.y, ROUND_C.z, -50 * e));
        }

        // ---------------------------------------------------------------- manos
        Vector3f knob = bolt.apply(KNOB_X, KNOB_Y, KNOB_Z);
        Vector3f right = new Vector3f(d.gunPoint(GRIP.x, GRIP.y, GRIP.z)).lerp(d.gunPoint(knob.x + .2F, knob.y - .3F, knob.z + .3F), handOnBolt);
        Vector3f rightPalm = d.gunDir(-1, 0, 0).lerp(d.gunDir(-.3F, .2F, -1), handOnBolt).normalize();
        // al recargar, la mano izquierda sujeta el rifle bajo el mecanismo (si no, el brazo cruza la pantalla)
        Vector3f left = new Vector3f(d.gunPoint(FORE.x, FORE.y, FORE.z)).lerp(d.gunPoint(8, 10.7F, 0.6F), reload);

        if (s.loading() && back > .9F) {
            float p = LongGunItem.loadProgress(d.stack, pt);
            float w = smooth((now - s.loadStart - 5) / 3);
            Vector3f pouch = new Vector3f(12.5F, 6.5F, 10.5F);              // cartuchera del cinturón (derecha)
            Vector3f above = new Vector3f(ROUND_C).add(2.6F, 1.0F, 0);              // de lado: la mira tapa la de arriba
            Vector3f seat = new Vector3f(ROUND_C).add(0, -.35F, 0);
            Vector3f r;
            boolean inHand = p < .72F;
            if (p < .42F) {
                r = new Vector3f(pouch).lerp(above, smooth(p / .42F));
            } else if (p < .72F) {
                r = new Vector3f(above).lerp(seat, smooth((p - .42F) / .3F));
            } else {
                r = new Vector3f(seat).lerp(pouch, smooth((p - .72F) / .28F));
            }
            if (inHand && w > 0) {
                d.render(ROUND, new FpDraw.Part().move(r.x - ROUND_C.x, r.y - ROUND_C.y, r.z - ROUND_C.z));
            }
            right.lerp(d.gunPoint(r.x + .6F, r.y + .5F, r.z + 1.6F), w);
            rightPalm.lerp(d.gunDir(-.3F, -1, .2F), w).normalize();
        }

        // al recargar el hombro derecho se abre a un lado para que el brazo no tape el mecanismo
        d.arm(true, right, new Vector3f(R_SHOULDER).lerp(R_SHOULDER_RELOAD, Math.max(reload, .7F * handOnBolt)), rightPalm);
        d.arm(false, left, L_SHOULDER, d.gunDir(0, 1, 0));

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 13, brake ? -16 : -15.0F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
