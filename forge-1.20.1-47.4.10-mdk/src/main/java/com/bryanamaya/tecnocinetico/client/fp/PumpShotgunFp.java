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
 * Escopeta de Corredera en primera persona, al hombro con la mano izquierda en la corredera.
 * <ul>
 *   <li>Disparo: salto del arma y, tras el retroceso, la mano izquierda lleva la corredera atrás (la vaina sale por la
 *       ventana de la derecha) y adelante.</li>
 *   <li>Recarga (cartucho a cartucho): el arma se ladea para enseñar la boca de carga de abajo; la mano izquierda trae
 *       cada cartucho del cinturón (o del portacartuchos del cajón con el Cargador Rápido) y lo empuja dentro del
 *       depósito. Si estaba vacía, al terminar se acciona la corredera para meter uno en la recámara.</li>
 * </ul>
 * Módulos: choke, recortada y cargador rápido (portacartuchos). Pivotes de PS en fp_guns_gen.py.
 */
final class PumpShotgunFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("pump_shotgun_frame"), LONG = FpDraw.part("pump_shotgun_barrel_long"),
            SHORT = FpDraw.part("pump_shotgun_barrel_short"), PUMP = FpDraw.part("pump_shotgun_pump"),
            CHOKE = FpDraw.part("pump_shotgun_choke"), LOADER = FpDraw.part("pump_shotgun_loader"),
            SHELL = FpDraw.part("pump_shotgun_shell");

    private static final float FRONT = -12.8F, FRONT_SAWED = -4.6F, CHOKE_LEN = .7F, TRAVEL = 2.5F;
    /** Centro del cartucho del modelo SHELL (en la ventana de expulsión). */
    private static final Vector3f SHELL_C = new Vector3f(8, 13, 4.9F);
    private static final Vector3f GRIP = new Vector3f(8, 11.0F, 11.2F);
    private static final Vector3f FORE = new Vector3f(8, 11.0F, -2.4F);
    private static final Vector3f SIGHT = new Vector3f(8, 14.1F, 6.0F);

    private static final Vector3f HIP = new Vector3f(.30F, -.36F, -.34F);
    private static final Vector3f AIM = new Vector3f(0F, -.006F, -.44F);
    private static final Vector3f RELOAD = new Vector3f(.12F, -.40F, -.46F);
    private static final Vector3f SPRINT = new Vector3f(.22F, -.44F, -.30F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, LONG, SHORT, PUMP, CHOKE, LOADER, SHELL);
    }

    /** Corredera: atrás (0..1) en un ciclo u (0..1). */
    private static float stroke(float u) {
        return u < .4F ? smooth(u / .4F) : u < .55F ? 1 : 1 - smooth((u - .55F) / .45F);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean choke = (mods & 1) != 0, sawed = (mods & 2) != 0, loader = (mods & 4) != 0;
        LongGunItem gun = (LongGunItem) d.stack.getItem();
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 7) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- corredera
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        float cycleTicks = Mth.clamp(gun.cooldown(d.stack) - 4, 6, 10);
        float u = t >= 3 && t < 3 + cycleTicks && !s.loading() ? (t - 3) / cycleTicks : -1;
        float pump = u >= 0 ? stroke(u) : 0;
        // tras cargar con el arma vacía: corredera para meter un cartucho en la recámara
        float rackU = -1;
        if (!s.loading() && s.loadEnd > s.loadStart && s.ammoAtStart == 0) {
            float r = (now - s.loadEnd - 2) / 8;
            if (r >= 0 && r < 1) {
                rackU = r;
                pump = Math.max(pump, stroke(r));
            }
        }

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 14 * reload - 24 * sprint - 3 * pump * (1 - aim);
        float yaw = 16 * reload + 42 * sprint;
        float roll = -38 * reload - 14 * sprint + 4 * pump;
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
        float front = sawed ? FRONT_SAWED : FRONT;
        d.render(FRAME, null);
        d.render(sawed ? SHORT : LONG, null);
        if (choke) {
            d.render(CHOKE, new FpDraw.Part().move(0, 0, front - FRONT));
        }
        if (loader) {
            d.render(LOADER, null);
        }
        d.render(PUMP, new FpDraw.Part().move(0, 0, TRAVEL * pump));
        // vaina despedida por la ventana de la derecha (tras disparar o al meter el primero en la recámara)
        float eu = u >= 0 ? u : rackU;
        if (eu >= .38F && eu < .95F) {
            float e = (eu - .38F) * cycleTicks;
            boolean spent = u >= 0;
            if (spent) {
                d.render(SHELL, new FpDraw.Part().move(1.5F * e, 2.1F * e - .5F * e * e, .9F * e)
                        .rotZ(SHELL_C.x, SHELL_C.y, SHELL_C.z, -55 * e));
            }
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z + TRAVEL * pump);
        Vector3f leftPalm = d.gunDir(0, 1, 0);

        if (s.loading()) {
            float p = LongGunItem.loadProgress(d.stack, pt);
            float w = smooth((now - s.loadStart - 3) / 3);
            // desplazamientos del modelo SHELL: cinturón / portacartuchos -> bajo la boca de carga -> dentro del depósito
            Vector3f pouch = loader ? new Vector3f(-1.22F, -.5F, -1.95F + 1.2F * (s.ammo % 4) + .4F) : new Vector3f(-5.0F, -7.0F, 4.0F);
            Vector3f below = new Vector3f(0, -2.7F, .3F);
            Vector3f inPort = new Vector3f(0, -1.25F, .3F);
            Vector3f inTube = new Vector3f(0, -1.25F, -2.4F);
            Vector3f off;
            boolean inHand = p < .8F;
            if (p < .4F) {
                off = new Vector3f(pouch).lerp(below, smooth(p / .4F));
            } else if (p < .58F) {
                off = new Vector3f(below).lerp(inPort, smooth((p - .4F) / .18F));
            } else if (p < .8F) {
                off = new Vector3f(inPort).lerp(inTube, smooth((p - .58F) / .22F));
            } else {
                off = new Vector3f(inTube).lerp(pouch, smooth((p - .8F) / .2F));
            }
            if (inHand && w > 0) {
                d.render(SHELL, new FpDraw.Part().move(off.x, off.y, off.z));
            }
            Vector3f c = new Vector3f(SHELL_C).add(off);
            // la mano por debajo del cartucho; al empujarlo dentro, el pulgar queda detrás
            Vector3f handAt = d.gunPoint(c.x, c.y - 1.0F, c.z + 1.6F);
            left.lerp(handAt, w);
            leftPalm.lerp(d.gunDir(0, 1, .3F), w).normalize();
        }

        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 13, front - (choke ? CHOKE_LEN : 0));
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
