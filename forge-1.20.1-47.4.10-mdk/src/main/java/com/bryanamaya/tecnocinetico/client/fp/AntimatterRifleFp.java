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
 * Rifle de Antimateria en primera persona. La antimateria flota y late entre los dos imanes mientras está cargado.
 * <ul>
 *   <li>Disparo: se apaga de golpe, retroceso muy fuerte; la mano derecha abre el cerrojo y la jaula vacía salta a la derecha.
 *       El cerrojo se queda atrás hasta recargar.</li>
 *   <li>Recarga: el arma gira para enseñar la trampa, la mano mete otra ampolla de lado y cierra el cerrojo.</li>
 * </ul>
 * Piezas de tools/antimatter_rifle_gen.py; poses comprobadas con {@code tools/fp_preview.py antimatter}.
 */
final class AntimatterRifleFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("antimatter_rifle_frame"), BOLT = FpDraw.part("antimatter_rifle_bolt"),
            AMPOULE = FpDraw.part("antimatter_rifle_ampoule"), CORE = FpDraw.part("antimatter_rifle_core");
    private static final float TRAVEL = 2.4F, OPEN_AT = 8, OPEN_TICKS = 4;
    private static final Vector3f C = new Vector3f(8, 12.65F, 3.35F), KNOB = new Vector3f(11.2F, 12.85F, 7.7F), GRIP = new Vector3f(8, 9.4F, 10.0F),
            FORE = new Vector3f(8, 10.1F, -4.5F), GLASS = new Vector3f(8, 16.6F, 10.6F);
    private static final Vector3f HIP = new Vector3f(.32F, -.42F, -.50F), AIM = new Vector3f(0F, 0F, -.26F), RELOAD = new Vector3f(.25F, -.26F, -.95F),
            SPRINT = new Vector3f(.22F, -.44F, -.30F), R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.22F, -1.10F, -.30F),
            R_SHOULDER_RELOAD = new Vector3f(1.0F, -1.2F, -.3F);

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, BOLT, AMPOULE, CORE);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        LongGunItem gun = (LongGunItem) d.stack.getItem();
        var player = Minecraft.getInstance().player;
        boolean endless = player != null && player.getAbilities().instabuild;           // en creativo no se vacía: se repone solo
        float aim = smooth(GunAnimState.aim(pt));
        float reload = s.loading() ? smooth((now - s.loadStart) / 6) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd - 4) / 8) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        aim *= 1 - reload;

        // ---------------------------------------------------------------- cerrojo y trampa
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        float total = gun.cooldown(d.stack);
        boolean firing = t >= 0 && t < total && !s.loading();
        boolean full = endless || LongGunItem.getAmmo(d.stack) > 0;
        float back = full ? 0 : 1, hand = 0;
        if (firing) {
            float open = smooth((t - OPEN_AT) / OPEN_TICKS), close = full ? smooth((t - total + 5) / 4) : 0;
            back = open * (1 - close);
            hand = smooth((t - OPEN_AT + 3) / 3) * (1 - smooth((t - (full ? total - 1 : OPEN_AT + OPEN_TICKS + 2)) / 3));
        }
        float closing = !s.loading() && s.loadEnd > s.loadStart ? (now - s.loadEnd) / 4 : 9;
        if (closing < 2) {                                                              // recién cargado: cierra
            back = 1 - smooth(closing);
            hand = 1 - smooth(closing - 1);
        } else if (s.loading()) {
            back = 1;
        }
        boolean cage = firing ? t < OPEN_AT + OPEN_TICKS * .6F || full && t > total - 6 : full && !s.loading();
        boolean lit = firing ? full && t > total - 4 : full && !s.loading();

        // ---------------------------------------------------------------- pose
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(GLASS).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 10 * reload - 24 * sprint + 2 * hand * (1 - reload), yaw = -65 * reload + 42 * sprint;
        float roll = -20 * reload - 14 * sprint + 7 * hand * (1 - reload);
        if (t >= 0 && t < 20) {
            float kick = (t < 1 ? t : (float) Math.exp(-(t - 1) * .32F)) * GunAnimState.kickStrength;
            pitch += 12 * kick;
            roll += 3 * GunAnimState.roll * kick;
            anchor.add(0, .02F * kick, .12F * kick);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        d.render(BOLT, new FpDraw.Part().move(0, 0, TRAVEL * back));
        if (cage) {
            d.render(AMPOULE, null);
        }
        if (lit) {
            core(d, now, 0, 0, 0);
        }
        float e = t - OPEN_AT - OPEN_TICKS * .6F;
        if (firing && e >= 0 && e < 7) {                                                // jaula vacía despedida
            d.render(AMPOULE, new FpDraw.Part().move(1.7F * e, 1.7F * e - .45F * e * e, .9F * e).rotZ(C.x, C.y, C.z, -45 * e));
        }

        // ---------------------------------------------------------------- manos
        Vector3f right = d.gunPoint(GRIP.x, GRIP.y, GRIP.z).lerp(d.gunPoint(KNOB.x + .2F, KNOB.y - .3F, KNOB.z + TRAVEL * back + .3F), hand);
        Vector3f rightPalm = d.gunDir(-1, 0, 0).lerp(d.gunDir(-.3F, .2F, -1), hand).normalize();
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z);
        if (s.loading()) {
            float p = LongGunItem.loadProgress(d.stack, pt), w = smooth((now - s.loadStart - 3) / 4);
            Vector3f pouch = new Vector3f(6.5F, -7.5F, 6.0F), beside = new Vector3f(3.4F, 0, 0);
            Vector3f off = p < .5F ? new Vector3f(pouch).lerp(beside, smooth((p - .1F) / .4F))
                    : p < .78F ? new Vector3f(beside).lerp(new Vector3f(), smooth((p - .52F) / .24F)) : new Vector3f();
            if (w > 0) {
                d.render(AMPOULE, new FpDraw.Part().move(off.x, off.y, off.z));
                core(d, now, off.x, off.y, off.z);
            }
            float toKnob = smooth((p - .78F) / .2F);                                    // y de ahí al cerrojo
            Vector3f hold = d.gunPoint(C.x + off.x + 1.5F, C.y + off.y - 1.2F, C.z + off.z + 1.0F)
                    .lerp(d.gunPoint(KNOB.x + .2F, KNOB.y - .3F, KNOB.z + TRAVEL + .3F), toKnob);
            right.lerp(hold, w);
            rightPalm.lerp(d.gunDir(-.4F, 1, 0), w).normalize();
        }
        d.arm(true, right, new Vector3f(R_SHOULDER).lerp(R_SHOULDER_RELOAD, Math.max(reload, .7F * hand)), rightPalm);
        d.arm(false, left, L_SHOULDER, d.gunDir(0, 1, 0));
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(d.gunPoint(8, 12.4F, -15.7F)));
    }

    /** La antimateria: sube, baja y gira despacio sin tocar la jaula. */
    private static void core(FpDraw d, float now, float x, float y, float z) {
        d.renderGlow(CORE, new FpDraw.Part().move(x, y + .1F * Mth.sin(now * .22F), z + .12F * Mth.sin(now * .13F)).rotZ(C.x, C.y, C.z, now * 5 % 360));
    }
}
