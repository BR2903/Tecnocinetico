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
import java.util.stream.IntStream;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Rifle de Singularidad en primera persona.
 * <ul>
 *   <li>La esfera flota y gira en su cámara entre las dos bobinas; con carga, el primer anillo está encendido.</li>
 *   <li>Disparo: la esfera acelera por dentro del cañón y cada anillo se enciende a su paso; el retroceso llega cuando sale.</li>
 *   <li>Recarga: se gira para enseñar la cámara abierta y la izquierda mete otra esfera de lado.</li>
 * </ul>
 * Piezas de tools/singularity_rifle_gen.py; poses comprobadas con {@code tools/fp_preview.py singularity}.
 */
final class SingularityRifleFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("singularity_rifle_frame"), ORB = FpDraw.part("singularity_rifle_orb");
    private static final ResourceLocation[] RINGS = IntStream.range(0, 4).mapToObj(i -> FpDraw.part("singularity_rifle_ring" + i)).toArray(ResourceLocation[]::new);
    private static final Vector3f GRIP = new Vector3f(8, 9.3F, 9.6F), FORE = new Vector3f(8, 8.5F, -4.6F), CORE = new Vector3f(8, 12.4F, 2.6F),
            SIGHT = new Vector3f(8, 16.8F, 8.5F), HOLD = new Vector3f(-1.2F, -1.5F, 0);
    private static final Vector3f HIP = new Vector3f(.42F, -.50F, -.92F), AIM = new Vector3f(0, 0, -.36F), RELOAD = new Vector3f(.14F, -.38F, -1.00F),
            SPRINT = new Vector3f(.26F, -.56F, -.66F), R_SHOULDER = new Vector3f(.52F, -1.10F, 0F), L_SHOULDER = new Vector3f(-.24F, -1.12F, -.30F),
            L_SHOULDER_RELOAD = new Vector3f(-.55F, -1.25F, -.40F);
    /** Ticks que tarda la esfera en recorrer el cañón. */
    private static final float TRAVEL = 3;

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, ORB, RINGS[0], RINGS[1], RINGS[2], RINGS[3]);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        float reload = s.loading() ? smooth((now - s.loadStart) / 7) : s.loadEnd > s.loadStart ? 1 - smooth((now - s.loadEnd) / 8) : 0;
        float aim = smooth(GunAnimState.aim(pt)) * (1 - reload), sprint = smooth(s.sprint) * (1 - aim) * (1 - reload);
        float p = s.loading() ? LongGunItem.loadProgress(d.stack, pt) : 0;
        float t = GunAnimState.ticksSinceShot((long) Math.floor(now), now - (float) Math.floor(now));
        boolean firing = t >= 0 && t < 14 && !s.loading();
        var player = Minecraft.getInstance().player;
        boolean endless = player != null && player.getAbilities().instabuild;
        boolean ready = LongGunItem.getAmmo(d.stack) > 0 && !(firing && !endless) || endless && player.getCooldowns().getCooldownPercent(d.stack.getItem(), pt) < .25F;

        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(SIGHT).div(16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        float pitch = 4 * reload - 24 * sprint, yaw = 58 * reload + 42 * sprint + 13 * (1 - aim) * (1 - reload) * (1 - sprint), roll = 16 * reload - 12 * sprint;
        if (t >= 2 && t < 22) {
            float kick = (float) Math.exp(-(t - 2) * .3F);
            pitch += 6 * kick * (1 - aim * .5F);
            anchor.add(0, .01F * kick, .11F * kick);
        }
        if (s.loading() && p > .7F && p < .8F) {                                        // encaja en el campo de las bobinas
            pitch += 2.5F * Mth.sin((p - .7F) / .1F * Mth.PI);
        }
        anchor.y += -.7F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(yaw)).rotate(Axis.XP.rotationDegrees(pitch)).rotate(Axis.ZP.rotationDegrees(roll))
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- piezas
        d.render(FRAME, null);
        for (int i = 0; i < RINGS.length; i++) {
            float pass = TRAVEL * (float) Math.sqrt((i + .8F) / 4);
            if (firing && t >= pass && t < pass + 4 + 2 * i || !firing && ready && i == 0) {
                d.renderGlow(RINGS[i], null);
            } else {
                d.render(RINGS[i], null);
            }
        }
        // ---------------------------------------------------------------- esfera y mano izquierda
        Vector3f off = new Vector3f(), pouch = new Vector3f(-4.5F, -8.0F, 3.5F), beside = new Vector3f(-3.6F, 0, 0), hand = null;
        boolean shown = ready;
        if (firing && t < TRAVEL) {
            off.z = -16.5F * (t / TRAVEL) * (t / TRAVEL);
            shown = true;
        } else if (s.loading()) {
            if (p < .5F) {
                off.set(pouch).lerp(beside, smooth((p - .12F) / .38F));
            } else {
                off.set(beside).mul(1 - smooth((p - .54F) / .2F));
            }
            hand = new Vector3f(CORE).add(off).add(HOLD);
            if (p < .12F) {
                hand = new Vector3f(FORE).lerp(hand, smooth(p / .12F));
            } else if (p > .76F) {
                hand.lerp(FORE, smooth((p - .78F) / .2F));
            }
            shown = p > .12F;
        }
        if (shown) {
            boolean floating = !s.loading() || p > .76F;
            float bob = floating && !firing ? .12F * Mth.sin(now * .11F) : 0, spin = floating ? now * (firing ? 30 : 3) % 360 : 0;
            d.renderGlow(ORB, new FpDraw.Part().move(off.x, off.y + bob, off.z).rotY(CORE.x, CORE.y, CORE.z, spin));
        }
        Vector3f left = d.gunPoint(FORE.x, FORE.y, FORE.z), palm = d.gunDir(0, 1, 0);
        if (hand != null) {
            float w = smooth(reload * 1.5F);
            left.lerp(d.gunPoint(hand.x, hand.y, hand.z), w);
            palm.lerp(d.gunDir(.6F, 1, 0), w * (1 - smooth((p - .78F) / .2F))).normalize();
        }
        d.arm(true, d.gunPoint(GRIP.x, GRIP.y, GRIP.z), R_SHOULDER, d.gunDir(-1, 0, 0));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), palm);
        ClientWeaponEffects.captureView(d.stack, d.pose.last().pose().transformPosition(d.gunPoint(8, 12.4F, -13.6F)));
    }
}
