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
 * Lanzacohetes en primera persona, al hombro con la derecha en la empuñadura y la izquierda en la delantera.
 * <ul>
 *   <li>Disparo: golpe fuerte hacia atrás y arriba; la ojiva desaparece de la boca (el cohete es la entidad).</li>
 *   <li>Recarga (ojiva a ojiva): el arma baja con la boca hacia arriba y a la izquierda; la izquierda trae una ojiva del
 *       cinturón (o de la bandeja de carga) y la mete por la boca. Con tubo doble, la segunda va al tubo de la derecha.</li>
 * </ul>
 * Módulos: tubo doble, bandeja de carga y ordenador de seguimiento. Datos de RL en fp_guns_gen.py.
 */
final class RocketLauncherFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("rocket_launcher_frame"), ROCKET = FpDraw.part("rocket_launcher_rocket"),
            TWIN = FpDraw.part("rocket_launcher_twin"), TWIN_ROCKET = FpDraw.part("rocket_launcher_twin_rocket"),
            TRAY = FpDraw.part("rocket_launcher_tray"), TRACKER = FpDraw.part("rocket_launcher_tracker");

    private static final float TWIN_DX = 10.15F - 8;
    /** Centro de la ojiva cargada en el modelo. */
    private static final Vector3f ROCKET_C = new Vector3f(8, 12.8F, -10.9F);
    private static final Vector3f GRIP = new Vector3f(8, 10.0F, 7.0F);
    private static final Vector3f FORE = new Vector3f(8, 9.8F, -0.2F);
    private static final Vector3f SIGHT = new Vector3f(8, 14.55F, 7.4F);

    private static final Vector3f HIP = new Vector3f(.30F, -.30F, -.36F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.26F);
    private static final Vector3f RELOAD = new Vector3f(.66F, -.40F, -.78F);
    private static final Vector3f SPRINT = new Vector3f(.24F, -.46F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            L_SHOULDER_RELOAD = new Vector3f(.12F, -1.25F, -.55F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, ROCKET, TWIN, TWIN_ROCKET, TRAY, TRACKER);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean twin = (mods & 1) != 0, tray = (mods & 2) != 0, tracker = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 7) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 8 * reload - 22 * sprint;
        float yaw = 64 * reload + 38 * sprint;
        float roll = 4 * reload - 12 * sprint;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        if (t >= 0 && t < 20) {
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .3F)) * GunAnimState.kickStrength;
            pitch += 7 * kick;
            roll += 3 * GunAnimState.roll * kick;
            anchor.add(0, .025F * kick, .05F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .06F) * .004F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        if (twin) {
            d.render(TWIN, null);
        }
        if (tray) {
            d.render(TRAY, null);
        }
        if (tracker) {
            d.render(TRACKER, null);
        }
        if (s.ammo >= 1) {
            d.render(ROCKET, null);
        }
        if (twin && s.ammo >= 2) {
            d.render(TWIN_ROCKET, null);
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z);
        Vector3f leftPalm = d.gunDir(1, 0, 0);
        if (s.loading()) {
            float p = LongGunItem.loadProgress(d.stack, pt);
            float w = smooth((now - s.loadStart - 3) / 4);
            boolean second = twin && s.ammo >= 1;                             // la segunda ojiva va al tubo doble
            float dx = second ? TWIN_DX : 0;
            Vector3f pouch = tray ? new Vector3f(0, -2.9F, 28.05F) : new Vector3f(-6.0F, -8.0F, 9.0F);
            Vector3f front = new Vector3f(dx, 0, -6.5F);
            Vector3f seat = new Vector3f(dx, 0, 0);
            Vector3f off;
            boolean inHand = p < .82F;
            if (p < .45F) {
                off = new Vector3f(pouch).lerp(front, smooth(p / .45F));
            } else if (p < .82F) {
                off = new Vector3f(front).lerp(seat, smooth((p - .45F) / .37F));
            } else {
                off = new Vector3f(seat).lerp(pouch, smooth((p - .82F) / .18F));
            }
            if (inHand && w > 0) {
                d.render(ROCKET, new FpDraw.Part().move(off.x, off.y, off.z));
            } else if (p >= .82F) {                                          // ya dentro, hasta que cuente
                d.render(second ? TWIN_ROCKET : ROCKET, null);
            }
            Vector3f c = new Vector3f(ROCKET_C).add(off);
            left.lerp(d.gunPoint(c.x - .3F, c.y - 1.2F, c.z + 2.6F), w);           // por el cuello: se ve la punta
            leftPalm.lerp(d.gunDir(.7F, .7F, 0), w).normalize();
        }
        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        // al recargar el brazo sube desde abajo (si viniera de la izquierda taparía la ojiva)
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 12.8F, -13);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
