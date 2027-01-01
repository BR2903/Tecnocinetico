package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.client.PistolInputHandler;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Lanzamisiles Pesado en primera persona.
 * <ul>
 *   <li>Armar (mantener el clic): la compuerta se abre y las luces parpadean cada vez más deprisa; armado, quedan fijas.</li>
 *   <li>Disparo: el misil sale, el silo da un golpe largo hacia atrás y la compuerta se cierra.</li>
 *   <li>Recarga: se gira, baja la tapa trasera y la izquierda empuja dentro el misil nuevo.</li>
 * </ul>
 * Piezas de tools/heavy_launcher_gen.py; poses comprobadas con {@code tools/fp_preview.py heavy}.
 */
final class HeavyLauncherFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("heavy_launcher_frame"), DOOR_L = FpDraw.part("heavy_launcher_door_l"), DOOR_R = FpDraw.part("heavy_launcher_door_r"),
            CAP = FpDraw.part("heavy_launcher_cap"), MISSILE = FpDraw.part("heavy_launcher_missile"), LIGHT = FpDraw.part("heavy_launcher_light");
    private static final Vector3f GRIP = new Vector3f(8, 7.2F, 8.6F), FORE = new Vector3f(8, 7.6F, -5.0F), SIGHT = new Vector3f(8, 21.6F, 8.6F), PUSH = new Vector3f(8, 11.4F, 2);
    private static final Vector3f HIP = new Vector3f(.50F, -.84F, -.98F), AIM = new Vector3f(0, 0, -.62F), RELOAD = new Vector3f(.34F, -.66F, -1.50F), SPRINT = new Vector3f(.34F, -.94F, -.80F),
            R_SHOULDER = new Vector3f(.56F, -1.35F, 0), L_SHOULDER = new Vector3f(-.24F, -1.25F, -.30F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, DOOR_L, DOOR_R, CAP, MISSILE, LIGHT);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        float reload = s.loading() ? smooth((now - s.loadStart) / 8) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 9) : 0;
        float aim = smooth(GunAnimState.aim(pt)) * (1 - reload), sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0, charge = PistolInputHandler.railCharge();
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        var player = Minecraft.getInstance().player;
        boolean endless = player != null && player.getAbilities().instabuild, fired = t >= 0 && t < 30 && !s.loading();

        Vector3f anchor = new Vector3f(HIP).lerp(new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16)), aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 6 * reload - 20 * sprint, yaw = 50 * reload + 30 * sprint + 3 * (1 - aim) * (1 - reload) * (1 - sprint), roll = 8 * reload - 8 * sprint;
        if (fired) {
            float kick = (float) Math.exp(-t * .18F);
            pitch += 9 * kick * (1 - aim * .5F);
            anchor.add(0, .02F * kick, .2F * kick);
        }
        if (charge > 0) {                                                               // el giróscopo del misil coge velocidad
            float shake = .0035F * charge;
            anchor.add(shake * Mth.sin(now * 2.7F), shake * Mth.sin(now * 3.4F + 1), 0);
        }
        if (s.loading() && p > .74F && p < .84F) {
            anchor.z -= .05F * Mth.sin((p - .74F) / .1F * Mth.PI);
        }
        anchor.y += -.9F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        float open = 100 * Math.max(smooth(charge * 3.5F), fired ? 1 - smooth((t - 12) / 10) : 0);
        float cap = s.loading() ? 105 * smooth(p / .14F) * (1 - smooth((p - .84F) / .12F)) : 0;
        d.render(FRAME, null);
        d.render(DOOR_L, new FpDraw.Part().rotY(4, 13, -10.4F, open));
        d.render(DOOR_R, new FpDraw.Part().rotY(12, 13, -10.4F, -open));
        d.render(CAP, new FpDraw.Part().rotX(8, 9, 12, cap));
        boolean loaded = LongGunItem.getAmmo(d.stack) > 0 || endless;
        boolean lit = charge >= 1 || charge > 0 && Mth.sin(now * (.5F + 1.3F * charge)) > 0 || charge <= 0 && loaded && !fired && now % 40 < 4;
        if (lit) {
            d.renderGlow(LIGHT, null);
        } else {
            d.render(LIGHT, null);
        }
        // ---------------------------------------------------------------- misil y mano izquierda
        Vector3f off = new Vector3f(), hand = new Vector3f(FORE);
        boolean shown = loaded && !fired;
        if (fired && t < 3) {
            off.z = -3.5F * t * t - 4 * t;
            shown = true;
        } else if (s.loading()) {
            Vector3f pouch = new Vector3f(-3, -15, 20), behind = new Vector3f(0, 0, 20.5F);
            if (p < .5F) {
                off.set(pouch).lerp(behind, smooth((p - .16F) / .3F));
            } else {
                off.set(behind).mul(1 - smooth((p - .5F) / .28F));
            }
            Vector3f push = new Vector3f(PUSH).add(off);
            hand = p < .16F ? new Vector3f(FORE).lerp(push, smooth(p / .16F)) : p < .78F ? push : push.lerp(FORE, smooth((p - .8F) / .18F));
            shown = p > .16F;
        }
        if (shown) {
            d.render(MISSILE, new FpDraw.Part().move(off.x, off.y, off.z));
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, d.gunPoint(FORE.x, FORE.y, FORE.z).lerp(d.gunPoint(hand.x, hand.y, hand.z), smooth(reload * 1.5F)), L_SHOULDER, d.gunDir(0, 1, 0));
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(d.gunPoint(8, 13.5F, -11)));
    }
}
