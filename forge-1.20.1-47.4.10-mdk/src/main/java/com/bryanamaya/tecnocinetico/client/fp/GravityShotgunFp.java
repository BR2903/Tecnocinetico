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
 * Escopeta de Gravedad en primera persona. La izquierda va en el agarre del yugo.
 * <ul>
 *   <li>Disparo: el aro de inercita retrocede de golpe con todo el yugo (y la mano); la izquierda lo empuja otra vez a su sitio
 *       y salta la vaina por la derecha.</li>
 *   <li>Recarga: el arma se ladea y la izquierda mete los Cartuchos de Inercita uno a uno por abajo; al acabar, si estaba
 *       vacía, tira del yugo para meter uno en la recámara.</li>
 *   <li>Piloto ámbar encendido mientras queda munición.</li>
 * </ul>
 * Piezas de tools/gravity_shotgun_gen.py; poses comprobadas con {@code tools/fp_preview.py gravity}.
 */
final class GravityShotgunFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("gravity_shotgun_frame"), YOKE = FpDraw.part("gravity_shotgun_yoke"),
            SHELL = FpDraw.part("gravity_shotgun_shell"), LIGHT = FpDraw.part("gravity_shotgun_light");
    private static final float TRAVEL = 2.7F;
    private static final Vector3f SHELL_C = new Vector3f(8, 12.2F, 5.2F), GRIP = new Vector3f(8, 9.4F, 8.6F), FORE = new Vector3f(8, 8.6F, -4.9F),
            SIGHT = new Vector3f(8, 15.7F, 8.2F);
    private static final Vector3f HIP = new Vector3f(.32F, -.44F, -.60F), AIM = new Vector3f(0F, 0F, -.34F), RELOAD = new Vector3f(.12F, -.40F, -.62F),
            SPRINT = new Vector3f(.24F, -.48F, -.40F), R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.24F, -1.12F, -.30F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, YOKE, SHELL, LIGHT);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        LongGunItem gun = (LongGunItem) d.stack.getItem();
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- yugo
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        float total = Mth.clamp(gun.cooldown(d.stack) - 2, 8, 16), back = 0, eject = -1;
        if (t >= 0 && t < total && !s.loading()) {
            back = t < 1.2F ? smooth(t / 1.2F) : t < total * .45F ? 1 : 1 - smooth((t - total * .45F) / (total * .5F));
            eject = t - 1.2F;
        }
        if (!s.loading() && s.loadEnd > s.loadStart && s.ammoAtStart == 0) {
            float r = (now - s.loadEnd - 2) / 9;
            if (r >= 0 && r < 1) {
                back = Math.max(back, r < .45F ? smooth(r / .4F) : 1 - smooth((r - .45F) / .5F));
            }
        }

        // ---------------------------------------------------------------- pose
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 14 * reload - 24 * sprint, yaw = 18 * reload + 42 * sprint + 5 * (1 - aim) * (1 - reload) * (1 - sprint);
        float roll = -36 * reload - 14 * sprint;
        if (t >= 0 && t < 16) {
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .4F)) * GunAnimState.kickStrength;
            pitch += 10 * kick;
            roll += 2.5F * GunAnimState.roll * kick;
            anchor.add(0, .02F * kick, .10F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(YOKE, new FpDraw.Part().move(0, 0, TRAVEL * back));
        if (LongGunItem.getAmmo(d.stack) > 0) {
            d.renderGlow(LIGHT, null);
        } else {
            d.render(LIGHT, new FpDraw.Part().move(0, -.13F, 0));                       // apagado: casi hundido en su base
        }
        if (eject >= 0 && eject < 6) {
            d.render(SHELL, new FpDraw.Part().move(1.3F + 1.4F * eject, 1.9F * eject - .45F * eject * eject, .8F * eject)
                    .rotZ(SHELL_C.x, SHELL_C.y, SHELL_C.z, -50 * eject));
        }

        // ---------------------------------------------------------------- manos
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z + TRAVEL * back), leftPalm = d.gunDir(0, 1, 0);
        if (s.loading()) {
            float p = LongGunItem.loadProgress(d.stack, pt), w = smooth((now - s.loadStart - 3) / 3);
            Vector3f pouch = new Vector3f(-5.0F, -7.0F, 4.0F), below = new Vector3f(0, -3.2F, 0), inPort = new Vector3f(0, -1.3F, 0), inTube = new Vector3f(0, -.6F, -1.6F);
            Vector3f off = p < .4F ? new Vector3f(pouch).lerp(below, smooth(p / .4F))
                    : p < .58F ? new Vector3f(below).lerp(inPort, smooth((p - .4F) / .18F))
                    : p < .8F ? new Vector3f(inPort).lerp(inTube, smooth((p - .58F) / .22F)) : new Vector3f(inTube).lerp(pouch, smooth((p - .8F) / .2F));
            if (p < .8F && w > 0) {
                d.render(SHELL, new FpDraw.Part().move(off.x, off.y, off.z));
            }
            left.lerp(d.gunPoint(SHELL_C.x + off.x, SHELL_C.y + off.y - 1.0F, SHELL_C.z + off.z + 1.4F), w);
            leftPalm.lerp(d.gunDir(0, 1, .3F), w).normalize();
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(d.gunPoint(8, 12.2F, -13)));
    }
}
