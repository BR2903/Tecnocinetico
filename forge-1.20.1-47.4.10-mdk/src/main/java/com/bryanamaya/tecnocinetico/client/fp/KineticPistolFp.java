package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Pistola Cinética en primera persona, sujeta con las dos manos.
 * <ul>
 *   <li>Disparo: la corredera retrocede y vuelve, el arma salta hacia arriba. Con el cargador vacío la corredera se
 *       queda abierta.</li>
 *   <li>Recarga: el arma se inclina, el cargador viejo cae por el eje de la empuñadura, la izquierda trae uno nuevo
 *       del cinturón y lo mete de un golpe de palma; si estaba vacía, el pulgar suelta el retén y la corredera vuelve
 *       de golpe (sonidos del servidor al 50 % y al 72 %).</li>
 *   <li>Apuntar: las miras (o la ventana de la mira roja) quedan centradas.</li>
 * </ul>
 * Datos de KP en fp_guns_gen.py.
 */
final class KineticPistolFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("kinetic_pistol_frame"),
            FRAME_INERCITA = FpDraw.part("kinetic_pistol_frame_inercita"), SLIDE = FpDraw.part("kinetic_pistol_slide"),
            MAG = FpDraw.part("kinetic_pistol_mag"), MAG_EXT = FpDraw.part("kinetic_pistol_mag_ext"),
            ROUND = FpDraw.part("kinetic_pistol_round"), OPTIC = FpDraw.part("kinetic_pistol_optic"),
            OPTIC_DOT = FpDraw.part("kinetic_pistol_optic_dot"), COMP = FpDraw.part("kinetic_pistol_comp_inercita"),
            MAGWELL = FpDraw.part("kinetic_pistol_magwell"), SEEKER = FpDraw.part("kinetic_pistol_seeker"),
            SEEKER_LENS = FpDraw.part("kinetic_pistol_seeker_lens");

    private static final float TRAVEL = 2.4F;                                   // recorrido de la corredera (KP)
    /** Eje de la empuñadura hacia abajo (girada -22,5°): por ahí sale y entra el cargador. */
    private static final Vector3f MAG_AXIS = new Vector3f(0, -0.924F, 0.383F);
    private static final Vector3f GRIP = new Vector3f(8, 8.4F, 11.9F);
    private static final Vector3f SUPPORT = new Vector3f(7.4F, 7.9F, 11.2F);
    private static final Vector3f MAG_BASE = new Vector3f(8, 5.4F, 12.3F);    // base del cargador (donde lo coge la mano)
    private static final Vector3f SIGHT = new Vector3f(8, 15.0F, 12.4F), SIGHT_OPTIC = new Vector3f(8, 15.55F, 9.8F);

    private static final Vector3f HIP = new Vector3f(.34F, -.38F, -.66F);
    private static final Vector3f AIM_SIGHT = new Vector3f(0F, -.048F, -.46F);
    private static final Vector3f RELOAD = new Vector3f(.0F, -.02F, -.92F);
    private static final Vector3f SPRINT = new Vector3f(.28F, -.52F, -.52F);
    private static final Vector3f R_SHOULDER = new Vector3f(.42F, -.78F, .12F), L_SHOULDER = new Vector3f(-.34F, -.82F, .02F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, FRAME_INERCITA, SLIDE, MAG, MAG_EXT, ROUND, OPTIC, OPTIC_DOT, COMP, MAGWELL, SEEKER, SEEKER_LENS);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean optic = (mods & 1) != 0, inercita = (mods & 4) != 0;
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 4) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 6) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;
        float p = s.loading() ? KineticPistolItem.getReloadProgress(d.stack, pt) : 0;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));

        // ---------------------------------------------------------------- pose del arma
        Vector3f sight = optic ? SIGHT_OPTIC : SIGHT;
        Vector3f aimAnchor = new Vector3f(AIM_SIGHT).add(new Vector3f(GRIP).sub(sight).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 8 * reload - 38 * sprint;
        float yaw = 55 * reload + 28 * sprint;                              // recarga: de lado, se ve la empuñadura
        float roll = -45 * reload - 8 * sprint;                             // inclinada: el cargador sale junto al brazo
        if (s.loading()) {
            pitch += 5 * bump(p, .5F, .05F);                                   // golpe de palma al meter el cargador
            roll -= 5 * bump(p, .73F, .04F);                                   // la corredera vuelve de golpe
        }
        float kick = 0;
        if (t >= 0 && t < 14) {
            kick = (t < .8F ? t / .8F : (float) (Math.exp(-(t - .8F) * .55F) * Math.cos((t - .8F) * .45F))) * GunAnimState.kickStrength;
            pitch += 12 * kick;
            roll += 3 * GunAnimState.roll * kick;
            anchor.add(0, .012F * kick, .04F * kick);
        }
        anchor.y += -.6F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- corredera
        float slide;
        if (s.loading()) {
            boolean locked = s.ammoAtStart == 0;
            // abierta (vacía) hasta que el pulgar baja el retén al 72 %: vuelve de golpe
            slide = p < .72F ? (locked ? 1 : 0) : locked ? 1 - smooth((p - .72F) / .03F) : 0;
        } else if (s.ammo == 0) {
            slide = 1;                                                          // vacía: queda abierta
        } else {
            slide = t >= 0 && t < 2.5F ? (t < .5F ? t / .5F : 1 - smooth((t - .5F) / 2)) : 0;
        }
        FpDraw.Part slidePart = new FpDraw.Part().move(0, 0, TRAVEL * slide);
        d.render(inercita ? FRAME_INERCITA : FRAME, null);
        d.render(SLIDE, slidePart);
        if (optic) {
            d.render(OPTIC, slidePart);
            d.renderGlow(OPTIC_DOT, slidePart);
        }
        if (inercita) {
            d.render(COMP, null);
        }
        if ((mods & 8) != 0) {
            d.render(MAGWELL, null);
        }
        if ((mods & 16) != 0) {
            d.render(SEEKER, null);
            d.renderGlow(SEEKER_LENS, null);
        }

        // ---------------------------------------------------------------- cargador y mano izquierda (camino continuo)
        int magNow = KineticPistolItem.getMagType(d.stack);
        int magType = magNow;
        float out = 0;                                                          // píxeles fuera, a lo largo del eje
        Vector3f fall = new Vector3f();
        Vector3f hand = null;
        Vector3f pouch = new Vector3f(4.0F, -7.0F, 6.0F);                       // cinturón, relativo a la base del cargador
        Vector3f below = new Vector3f(MAG_AXIS).mul(5.5F);
        boolean magInHand = false;
        if (s.loading()) {
            int pending = KineticPistolItem.pendingMagType(d.stack);
            Vector3f under = new Vector3f(MAG_BASE).add(0, -1.5F, -.6F);
            if (p < .2F) {                                                      // cae el viejo; la mano baja a recibir
                if (magNow != 0 && p > .04F) {
                    float f = (p - .04F) / .16F;
                    out = 5 * smooth(Math.min(1, f * 2));
                    fall.set(0, -14 * f * f, 0);
                }
                if (p > .18F) {
                    magType = 0;
                }
                hand = new Vector3f(SUPPORT).lerp(under, smooth(p / .2F));
            } else if (p < .34F) {                                              // al cinturón
                magType = 0;
                hand = new Vector3f(under).lerp(new Vector3f(MAG_BASE).add(pouch), smooth((p - .2F) / .14F));
            } else if (p < .46F) {                                              // trae el nuevo bajo la empuñadura
                magType = pending;
                magInHand = true;
                Vector3f off = new Vector3f(pouch).lerp(below, smooth((p - .34F) / .12F));
                fall.set(off);
                hand = new Vector3f(MAG_BASE).add(off);
            } else if (p < .52F) {                                              // lo mete de un golpe
                magType = pending;
                magInHand = true;
                fall.set(below).mul(1 - smooth((p - .46F) / .06F));
                hand = new Vector3f(MAG_BASE).add(fall);
            } else {                                                            // vuelve a sujetar
                magType = pending;
                hand = new Vector3f(MAG_BASE).lerp(SUPPORT, smooth((p - .52F) / .16F));
            }
        }
        if (magType != 0) {
            Vector3f off = new Vector3f(MAG_AXIS).mul(out).add(fall);
            FpDraw.Part mp = new FpDraw.Part().move(off.x, off.y, off.z);
            d.render(magType == 2 ? MAG_EXT : MAG, mp);
            if (magInHand || s.ammo > 0) {
                d.render(ROUND, mp);
            }
        }

        // ---------------------------------------------------------------- manos
        Vector3f left = d.gunPoint(SUPPORT.x, SUPPORT.y, SUPPORT.z);
        Vector3f leftPalm = d.gunDir(1, 0, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            left.lerp(d.gunPoint(hand.x, hand.y, hand.z), w);
            leftPalm.lerp(d.gunDir(.4F, 1, 0), w).normalize();
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, L_SHOULDER, leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 13.25F, inercita ? -1.9F : .3F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }

    private static float bump(float x, float c, float w) {
        float k = Math.abs(x - c) / w;
        return k >= 1 ? 0 : (float) Math.cos(k * Math.PI / 2);
    }
}
