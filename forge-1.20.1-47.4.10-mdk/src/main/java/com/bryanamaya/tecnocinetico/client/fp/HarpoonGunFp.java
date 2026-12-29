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
 * Arpón Neumático en primera persona: la derecha en la empuñadura y la izquierda bajo la botella de aire.
 * <ul>
 *   <li>Disparo: golpe seco y corto (aire, no pólvora); el virote desaparece de la boca (es la entidad).</li>
 *   <li>Recarga: el arma se cruza, la izquierda saca un virote del cinturón y lo mete por la boca hasta el fondo.</li>
 * </ul>
 * Módulo Cargador Doble: segundo tubo a la derecha con su virote (se carga después y sale antes). Datos de HG en fp_guns_gen.py.
 */
final class HarpoonGunFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("harpoon_gun_frame"), BOLT = FpDraw.part("harpoon_gun_bolt"), TWIN = FpDraw.part("harpoon_gun_twin");
    /** Separación del segundo tubo (HG["twin"] en fp_guns_gen.py). */
    private static final float TWIN_X = 2.1F;

    /** Punto por donde la mano coge el virote en el modelo. */
    private static final Vector3f BOLT_C = new Vector3f(8, 12.8F, -6.0F);
    private static final Vector3f GRIP = new Vector3f(8, 10.0F, 7.0F);
    private static final Vector3f FORE = new Vector3f(8, 9.5F, -1.8F);
    private static final Vector3f SIGHT = new Vector3f(8, 14.6F, 6.2F);

    private static final Vector3f HIP = new Vector3f(.30F, -.34F, -.42F);
    private static final Vector3f AIM = new Vector3f(0F, -.01F, -.36F);
    private static final Vector3f RELOAD = new Vector3f(.66F, -.40F, -.78F);
    private static final Vector3f SPRINT = new Vector3f(.24F, -.46F, -.36F);
    private static final Vector3f R_SHOULDER = new Vector3f(.52F, -1.10F, .0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            L_SHOULDER_RELOAD = new Vector3f(.12F, -1.25F, -.55F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, BOLT, TWIN);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 7) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- pose del arma
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 8 * reload - 22 * sprint;
        float yaw = 64 * reload + 38 * sprint + 5 * (1 - aim) * (1 - reload) * (1 - sprint);
        float roll = 4 * reload - 12 * sprint;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        if (t >= 0 && t < 20) {
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .5F)) * GunAnimState.kickStrength;
            pitch += 4 * kick;
            roll += 3 * GunAnimState.roll * kick;
            anchor.add(0, .008F * kick, .06F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .06F) * .004F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        if (WeaponModule.has(d.stack, WeaponModule.TWIN_BOLT)) {
            d.render(TWIN, null);
            if (s.ammo >= 2) {
                d.render(BOLT, new FpDraw.Part().move(TWIN_X, 0, 0));
            }
        }
        if (s.ammo >= 1) {
            d.render(BOLT, null);
        }

        // ---------------------------------------------------------------- manos
        Vector3f rightHand = d.gunPoint(GRIP.x, GRIP.y, GRIP.z);
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z);
        Vector3f leftPalm = d.gunDir(1, 0, 0);
        if (s.loading()) {
            float p = LongGunItem.loadProgress(d.stack, pt);
            float w = smooth((now - s.loadStart - 3) / 4);
            Vector3f pouch = new Vector3f(-6.0F, -8.0F, 2.0F);
            float side = s.ammo >= 1 ? TWIN_X : 0;                          // el segundo va al otro tubo
            Vector3f front = new Vector3f(side, 0, -7.2F);                     // la cola del virote, justo delante de la boca
            Vector3f seat = new Vector3f(side, 0, 0);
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
                d.render(BOLT, new FpDraw.Part().move(off.x, off.y, off.z));
            } else if (p >= .82F) {                                          // ya dentro, hasta que cuente
                d.render(BOLT, new FpDraw.Part().move(side, 0, 0));
            }
            Vector3f c = new Vector3f(BOLT_C).add(off);
            left.lerp(d.gunPoint(c.x - .3F, c.y - .9F, Math.min(c.z, -7.6F)), w);           // nunca dentro del cañón
            leftPalm.lerp(d.gunDir(.7F, .7F, 0), w).normalize();
        }
        d.arm(true, rightHand, R_SHOULDER, d.gunDir(-1, 0, 0));
        // al recargar el brazo sube desde abajo (si viniera de la izquierda taparía el virote)
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), leftPalm);

        // ---------------------------------------------------------------- boca del cañón
        Vector3f m = d.gunPoint(8, 12.8F, -6.6F);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(m));
    }
}
