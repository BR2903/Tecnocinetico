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
 * Lanzagranadas de tambor en primera persona, a la cadera con la izquierda en la empuñadura delantera.
 * <ul>
 *   <li>Disparo: golpe fuerte hacia arriba y atrás; el tambor gira una recámara.</li>
 *   <li>Recarga (granada a granada): el arma se inclina con la boca hacia arriba, el tambor sale hacia la izquierda sobre
 *       su brazo y deja ver por detrás las granadas cargadas; la izquierda trae cada granada del cinturón, la mete por
 *       detrás en la recámara de arriba y el tambor gira. Al terminar, el tambor vuelve de un golpe de muñeca.</li>
 * </ul>
 * Módulos: tubo largo, tambor de seis (si no, de cuatro) y palanca de carga (muelle). Datos de GL en fp_guns_gen.py.
 */
final class GrenadeLauncherFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("grenade_launcher_frame"),
            FRAME_SPRING = FpDraw.part("grenade_launcher_frame_spring"), BARREL = FpDraw.part("grenade_launcher_barrel"),
            BARREL_LONG = FpDraw.part("grenade_launcher_barrel_long"), DRUM4 = FpDraw.part("grenade_launcher_drum4"),
            DRUM6 = FpDraw.part("grenade_launcher_drum6"), CRANE4 = FpDraw.part("grenade_launcher_crane4"),
            CRANE6 = FpDraw.part("grenade_launcher_crane6"), ROUND = FpDraw.part("grenade_launcher_round");

    private static final float BORE_Y = 12.9F, DRUM_Z = 3.1F;
    private static final float AXIS4 = 11.65F, AXIS6 = 11.35F;
    private static final float HINGE_X = 6.2F, HINGE_Y = 9.4F, OPEN_DEG = 100;
    private static final Vector3f GRIP = new Vector3f(8, 9.0F, 8.6F);
    private static final Vector3f FORE = new Vector3f(8, 10.2F, -4.95F);
    private static final Vector3f SIGHT = new Vector3f(8, 15.15F, 7.7F);

    private static final Vector3f HIP = new Vector3f(.30F, -.40F, -.56F);
    private static final Vector3f AIM = new Vector3f(0F, 0F, -.36F);
    private static final Vector3f RELOAD = new Vector3f(.10F, -.34F, -.70F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.46F, -.34F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            L_SHOULDER_RELOAD = new Vector3f(-.40F, -1.0F, .10F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, FRAME_SPRING, BARREL, BARREL_LONG, DRUM4, DRUM6, CRANE4, CRANE6, ROUND);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean longTube = (mods & 1) != 0, six = (mods & 2) != 0, spring = (mods & 4) != 0;
        int n = six ? 6 : 4;
        float step = 360F / n, axisY = six ? AXIS6 : AXIS4;

        float aim = smooth(GunAnimState.aim(pt));
        float open = s.open(now, 4, 4);
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        // recarga: boca arriba e inclinada, para ver la parte de atrás del tambor abierto
        float pitch = 30 * reload - 24 * sprint;
        float yaw = 14 * reload + 40 * sprint;
        float roll = 30 * reload - 12 * sprint;
        if (!s.loading() && s.loadEnd > s.loadStart) {                       // golpe de muñeca al cerrar
            float c = now - s.loadEnd;
            if (c < 6) {
                roll -= 14 * (float) Math.sin(Mth.clamp(c / 6, 0, 1) * Math.PI);
            }
        }
        if (t >= 0 && t < 14) {                                               // retroceso: golpe fuerte y vuelve
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .45F)) * GunAnimState.kickStrength;
            pitch += 11 * kick;
            roll += 2.5F * GunAnimState.roll * kick;
            anchor.add(0, .012F * kick, .07F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        FpDraw.Part crane = new FpDraw.Part().rotZ(HINGE_X, HINGE_Y, DRUM_Z, OPEN_DEG * open);
        float drumTurn = -(s.spin / 60F) * step;                              // una recámara por bala que sale o entra
        d.render(spring ? FRAME_SPRING : FRAME, null);
        d.render(longTube ? BARREL_LONG : BARREL, null);
        d.render(six ? CRANE6 : CRANE4, crane);
        d.render(six ? DRUM6 : DRUM4, crane.copy().rotZ(8, axisY, DRUM_Z, drumTurn));

        // granadas en el tambor (se ven con el tambor fuera): la última que entró, una recámara después de la de carga
        float lag = -(s.spin - s.spinTarget) / 60F * step;                    // lo que le falta girar al tambor
        if (open > .02F) {
            int count = Math.min(n, s.ammo);
            for (int k = 0; k < count; k++) {
                d.render(ROUND, crane.copy().rotZ(8, axisY, DRUM_Z, -step * (k + 1) + lag));
            }
        }

        // ---------------------------------------------------------------- mano izquierda: granada a granada
        Vector3f left = d.gunPoint(FORE.x - .3F, FORE.y, FORE.z);
        Vector3f leftPalm = d.gunDir(1, 0, 0);
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 1;
        Vector3f seat = crane.apply(8, BORE_Y, 0);                            // recámara de carga (desplazamiento del modelo)
        Vector3f behind = new Vector3f(seat).add(0, 0, 6.5F);
        Vector3f pouch = new Vector3f(2.5F, 5.0F, 12.0F);
        Vector3f round = new Vector3f(pouch);
        Vector3f ref = new Vector3f(8, BORE_Y, 0);
        if (s.loading()) {
            boolean inHand = p < .7F;
            if (p < .45F) {
                round.set(pouch).lerp(behind, smooth(p / .45F));
            } else if (p < .7F) {
                round.set(behind).lerp(seat, smooth((p - .45F) / .25F));
            } else {
                round.set(seat).lerp(pouch, smooth((p - .7F) / .3F));
                if (s.ammo < n) {                                             // ya dentro, en la recámara de carga
                    d.render(ROUND, crane.copy().rotZ(8, axisY, DRUM_Z, lag));
                }
            }
            if (inHand && open > .5F) {
                d.render(ROUND, new FpDraw.Part().move(round.x - ref.x, round.y - ref.y, round.z - ref.z));
            }
        }
        float w = s.loading() ? smooth((now - s.loadStart - 2) / 3) : reload;  // al terminar vuelve desde el cinturón
        if (w > 0) {
            left.lerp(d.gunPoint(round.x - .2F, round.y - .7F, round.z + 6.2F), w);
            leftPalm.lerp(d.gunDir(.4F, 1, .3F), w).normalize();
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f muzzle = d.gunPoint(8, BORE_Y, longTube ? -14 : -10);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(muzzle));
    }
}
