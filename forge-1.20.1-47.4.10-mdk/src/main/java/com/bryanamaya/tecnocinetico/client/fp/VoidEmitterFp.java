package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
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
 * Emisor de Vacío en primera persona, bajo para que el plato no tape la vista; al apuntar se mira por encima del plato.
 * <ul>
 *   <li>El cristal gira despacio en el foco; durante la espera entre usos se queda parado y apagado.</li>
 *   <li>Disparo: el emisor se levanta, el cristal se hunde hacia el plato encendido y sale empujado; luego vuelve a su sitio.</li>
 *   <li>Recarga: se gira para enseñar el costado izquierdo; la izquierda tira la cápsula gastada y encaja otra.</li>
 * </ul>
 * Piezas de tools/void_emitter_gen.py; poses comprobadas con {@code tools/fp_preview.py void}.
 */
final class VoidEmitterFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("void_emitter_frame"), CRYSTAL = FpDraw.part("void_emitter_crystal"),
            CAPSULE = FpDraw.part("void_emitter_capsule"), LIGHT = FpDraw.part("void_emitter_light");
    private static final Vector3f GRIP = new Vector3f(8, 9.6F, 8.4F), FORE = new Vector3f(8, 8.6F, -2.4F), CAP = new Vector3f(4.7F, 12.4F, 5.5F);
    private static final Vector3f HIP = new Vector3f(.36F, -.60F, -.62F), RELOAD = new Vector3f(.10F, -.36F, -1.20F), SPRINT = new Vector3f(.24F, -.62F, -.40F),
            SIGHT = new Vector3f(8, 18.75F, 8.4F), AIM = new Vector3f(0, 0, -.62F),
            R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F), L_SHOULDER_RELOAD = new Vector3f(-.55F, -1.25F, -.40F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, CRYSTAL, CAPSULE, LIGHT);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        float reload = s.loading() ? smooth((now - s.loadStart) / 7) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float aim = smooth(GunAnimState.aim(pt)) * (1 - reload), sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        var player = Minecraft.getInstance().player;
        boolean endless = player != null && player.getAbilities().instabuild;
        boolean ready = (endless || LongGunItem.getAmmo(d.stack) > 0) && player != null && !player.getCooldowns().isOnCooldown(d.stack.getItem());

        // disparo: 0-5 se levanta y el cristal se hunde, 5-8 lo suelta, hasta 22 vuelve
        float lift = t >= 0 && t < 22 ? smooth(t / 4) * (1 - smooth((t - 9) / 12)) : 0;
        float sink = t >= 0 && t < 14 ? smooth(t / 3) * (1 - smooth((t - 3) / 2)) * 2.2F - smooth((t - 4) / 2) * (1 - smooth((t - 6) / 7)) * .8F : 0;

        Vector3f anchor = new Vector3f(HIP).lerp(new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16)), aim).lerp(RELOAD, reload).lerp(SPRINT, sprint)
                .add(-.08F * lift * (1 - aim), .14F * lift * (1 - aim), -.05F * lift);
        float pitch = -24 * sprint + 5 * lift * (1 - aim), yaw = 66 * reload + 40 * sprint + 3 * (1 - aim) * (1 - reload) * (1 - sprint) * (1 - lift), roll = 22 * reload - 12 * sprint;
        if (t >= 4 && t < 16) {                                                         // empujón al soltarla
            float kick = (float) Math.exp(-(t - 4) * .4F);
            pitch += 5 * kick;
            anchor.add(0, 0, .09F * kick);
        }
        if (s.loading() && p > .62F && p < .7F) {
            pitch += 3 * Mth.sin((p - .62F) / .08F * Mth.PI);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        boolean lit = ready || t >= 0 && t < 14;
        FpDraw.Part crystal = new FpDraw.Part().move(0, 0, sink).rotZ(8, 12.4F, 0, lit ? now * (t >= 0 && t < 14 ? 40 : 4) % 360 : 0);
        if (lit) {
            d.renderGlow(CRYSTAL, crystal);
        } else {
            d.render(CRYSTAL, crystal);
        }
        if (ready) {
            d.renderGlow(LIGHT, null);
        } else {
            d.render(LIGHT, new FpDraw.Part().move(0, -.12F, 0));
        }
        // ---------------------------------------------------------------- cápsula y mano izquierda
        Vector3f off = new Vector3f(), out = new Vector3f(-1.6F, .5F, 0), pouch = new Vector3f(-2.0F, -7.5F, 4.0F), hand = null;
        boolean shown = true;
        if (s.loading()) {
            if (p < .14F) {
                hand = new Vector3f(FORE).lerp(CAP, smooth(p / .14F));
            } else if (p < .28F) {
                off.lerp(out, smooth((p - .14F) / .14F));
                hand = new Vector3f(CAP).add(off);
            } else if (p < .38F) {                                                      // la suelta y va al cinturón
                float f = (p - .28F) / .1F;
                off.set(out).add(-.8F * f, -8 * f * f, .3F * f);
                shown = f < .95F;
                hand = new Vector3f(CAP).add(out).lerp(new Vector3f(CAP).add(pouch), smooth(f));
            } else if (p < .56F) {
                off.set(pouch).lerp(out, smooth((p - .38F) / .18F));
                hand = new Vector3f(CAP).add(off);
            } else if (p < .68F) {
                off.set(out).mul(1 - smooth((p - .56F) / .12F));
                hand = new Vector3f(CAP).add(off);
            } else {
                hand = new Vector3f(CAP).lerp(FORE, smooth((p - .72F) / .26F));
            }
        }
        if (shown) {
            FpDraw.Part cp = new FpDraw.Part().move(off.x, off.y, off.z);
            boolean fresh = s.loading() ? p > .38F : endless || LongGunItem.getAmmo(d.stack) > 0;
            if (fresh) {
                d.renderGlow(CAPSULE, cp);
            } else {
                d.render(CAPSULE, cp);
            }
        }
        Vector3f left = d.gunPoint(FORE.x - .3F, FORE.y, FORE.z);
        if (hand != null) {
            left.lerp(d.gunPoint(hand.x - .3F, hand.y, hand.z), smooth(reload * 1.5F));
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), d.gunDir(1, 0, 0));
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(d.gunPoint(8, 12.4F, -11.2F)));
    }
}
