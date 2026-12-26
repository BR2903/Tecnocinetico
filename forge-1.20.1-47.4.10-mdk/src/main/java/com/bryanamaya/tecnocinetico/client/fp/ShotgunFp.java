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
 * Escopeta de Caño (dos cañones paralelos, basculante) en primera persona, al hombro.
 * <ul>
 *   <li>Disparo: se aprieta el gatillo de ese cañón (delantero el primero, trasero el segundo) y la escopeta salta.</li>
 *   <li>Recarga (cartucho a cartucho): el arma baja y gira, los cañones caen sobre la bisagra y las vainas gastadas
 *       salen despedidas; la mano izquierda trae cada cartucho (de abajo o, con el Cargador Rápido, de la canana de la
 *       culata) y lo mete en su recámara; al terminar, los cañones suben de golpe.</li>
 * </ul>
 * Módulos: choke (bocas de cobre), recortada (cañones cortos), cargador rápido (canana). Pivotes de SG en fp_guns_gen.py.
 */
final class ShotgunFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("pipe_shotgun_frame"), LOADER = FpDraw.part("pipe_shotgun_loader"),
            LONG = FpDraw.part("pipe_shotgun_barrels_long"), SHORT = FpDraw.part("pipe_shotgun_barrels_short"),
            CHOKE = FpDraw.part("pipe_shotgun_choke"), TRIGGER_F = FpDraw.part("pipe_shotgun_trigger_front"),
            TRIGGER_R = FpDraw.part("pipe_shotgun_trigger_rear"), SHELL = FpDraw.part("pipe_shotgun_shell");

    private static final float HINGE_Y = 11.95F, HINGE_Z = 3.1F, OPEN_DEG = -32;
    private static final float BORE_Y = 13.15F, BORE_R = 8.58F, BORE_L = 7.42F;
    private static final float FRONT = -12.6F, FRONT_SAWED = -4.8F, CHOKE_LEN = .6F;
    private static final float SHELL_Z = 1.7F;                                   // centro del cartucho en la recámara
    private static final Vector3f GRIP = new Vector3f(8, 10.9F, 8.9F);
    private static final Vector3f SIGHT = new Vector3f(8, 14.15F, 4.5F);

    private static final Vector3f HIP = new Vector3f(.30F, -.34F, -.40F);
    private static final Vector3f AIM_SIGHT = new Vector3f(0F, -.01F, -.46F);
    private static final Vector3f RELOAD = new Vector3f(.12F, -.40F, -.66F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.44F, -.34F);
    private static final Vector3f R_SHOULDER = new Vector3f(.46F, -.95F, .20F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, LOADER, LONG, SHORT, CHOKE, TRIGGER_F, TRIGGER_R, SHELL);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean choke = (mods & 1) != 0, sawed = (mods & 2) != 0, loader = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float open = s.open(now, 5, 4);
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM_SIGHT).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 8 * reload - 24 * sprint;
        float yaw = 20 * reload + 42 * sprint;
        float roll = 10 * reload - 14 * sprint;
        if (!s.loading() && s.loadEnd > s.loadStart) {                // cierre: golpe hacia arriba
            float c = now - s.loadEnd;
            if (c < 7) {
                pitch += 9 * (float) Math.sin(Mth.clamp(c / 7, 0, 1) * Math.PI);
            }
        }
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        if (t >= 0 && t < 16) {
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .42F)) * GunAnimState.kickStrength;
            pitch += 11 * kick;
            roll += 2.5F * GunAnimState.roll * kick;
            anchor.add(0, .02F * kick, .09F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        boolean secondShot = s.ammo == 0;                             // el segundo disparo es del gatillo trasero
        float pull = t >= 0 && t < 5 ? -22 * (t < 1 ? 1 : 1 - smooth((t - 1) / 4)) : 0;
        FpDraw.Part barrels = new FpDraw.Part().rotX(8, HINGE_Y, HINGE_Z, OPEN_DEG * open);
        d.render(FRAME, null);
        if (loader) {
            d.render(LOADER, null);
        }
        d.render(TRIGGER_F, new FpDraw.Part().rotX(8, 10.6F, 5.1F, secondShot ? 0 : pull));
        d.render(TRIGGER_R, new FpDraw.Part().rotX(8, 10.6F, 6.2F, secondShot ? pull : 0));
        d.render(sawed ? SHORT : LONG, barrels);
        if (choke) {
            d.render(CHOKE, barrels.copy().move(0, 0, sawed ? FRONT_SAWED - FRONT : 0));
        }
        // cartuchos en las recámaras (se ven con los cañones abiertos)
        if (open > .02F) {
            for (int k = 0; k < Math.min(2, s.ammo); k++) {
                d.render(SHELL, barrels.copy().move(k == 0 ? 0 : BORE_L - BORE_R, 0, 0));
            }
            // vainas gastadas que salen despedidas al abrir
            float e = s.loading() ? now - s.loadStart - 2.5F : -1;
            if (e >= 0 && e < 12) {
                for (int k = s.ammoAtStart; k < 2; k++) {
                    float side = k == 0 ? 0 : BORE_L - BORE_R;
                    Vector3f at = barrels.apply(BORE_R + side, BORE_Y, SHELL_Z);
                    Vector3f fly = new Vector3f((k == 0 ? .5F : -.5F) * e, 2.6F * e - .55F * e * e, 4.2F * e);
                    d.render(SHELL, new FpDraw.Part().move(at.x - BORE_R + fly.x, at.y - BORE_Y + fly.y, at.z - SHELL_Z + fly.z)
                            .rotX(BORE_R, BORE_Y, SHELL_Z, -38 * e));
                }
            }
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f fore = barrels.apply(8, 11.35F, -1.1F);
        Vector3f left = d.gunPoint(fore.x, fore.y, fore.z);
        Vector3f leftPalm = d.gunDir(0, 1, 0);

        if (s.loading() && open > .6F) {
            float p = LongGunItem.loadProgress(d.stack, pt);
            float w = smooth((now - s.loadStart - 3) / 3);
            int k = Math.min(1, s.ammo);                                // recámara que se carga
            float side = k == 0 ? 0 : BORE_L - BORE_R;
            Vector3f seat = barrels.apply(BORE_R + side, BORE_Y, SHELL_Z);
            Vector3f behind = barrels.apply(BORE_R + side, BORE_Y, SHELL_Z + 4.2F);
            Vector3f pouch = loader ? new Vector3f(6.3F, 11.0F, 16.3F) : new Vector3f(3.8F, 6.2F, 8.0F);
            Vector3f shell;
            boolean inHand = p < .72F;
            if (p < .42F) {
                shell = new Vector3f(pouch).lerp(behind, smooth(p / .42F));
            } else if (p < .72F) {
                shell = new Vector3f(behind).lerp(seat, smooth((p - .42F) / .3F));
            } else {
                shell = new Vector3f(seat).lerp(pouch, smooth((p - .72F) / .28F));
            }
            if (p >= .72F && s.ammo < 2) {                              // ya dentro, hasta que cuente
                d.render(SHELL, barrels.copy().move(side, 0, 0));
            }
            if (inHand && w > 0) {
                d.render(SHELL, new FpDraw.Part().move(shell.x - BORE_R, shell.y - BORE_Y, shell.z - SHELL_Z)
                        .then(new FpDraw.Part().rotX(BORE_R, BORE_Y, SHELL_Z, OPEN_DEG * open)));
            }
            Vector3f handAt = d.gunPoint(shell.x, shell.y - .8F, shell.z + 2.2F);
            left.lerp(handAt, w);
            leftPalm.lerp(d.gunDir(.4F, 1, .4F), w).normalize();
        }

        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        float front = (sawed ? FRONT_SAWED : FRONT) - (choke ? CHOKE_LEN : 0);
        Vector3f m = barrels.apply(8, BORE_Y, front);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(d.gunPoint(m.x, m.y, m.z)));
    }
}
