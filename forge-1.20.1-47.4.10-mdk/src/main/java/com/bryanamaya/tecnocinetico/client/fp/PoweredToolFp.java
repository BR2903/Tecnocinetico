package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ClientWeaponEffects;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.ChainsawItem;
import com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem;
import com.bryanamaya.tecnocinetico.item.custom.GunAnimState;
import com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Herramientas con motor en primera persona, a dos manos: Motosierra, Taladro de Combustión y Lanza Térmica.
 * Se dibuja el modelo entero del objeto (sus fotogramas ya muestran la cadena en marcha, la broca girando o el rayo y
 * el sobrecalentamiento de la Lanza) con los brazos y el movimiento:
 * <ul>
 *   <li>Motor en marcha (hay gasolina): vibración fina. Cortando o picando: empuje hacia delante y vibración fuerte.
 *       Golpear: estocada corta. Lanza: se apunta con clic derecho; disparando, vibra; sobrecalentada, baja un poco.</li>
 *   <li>Repostar / recargar (tecla R): la herramienta se gira para enseñar el costado; la izquierda trae un Depósito de
 *       Combustible y lo vierte en la tapa (motosierra, taladro) o mete una Célula de Plasma en el depósito (Lanza).</li>
 * </ul>
 * Puntos en píxeles del modelo de cada objeto (ver tools/petroleum_art.py, combustion_drill_gen.py, thermal_lance_gen.py).
 */
final class PoweredToolFp implements FirstPersonGuns.Animator {

    enum Kind { CHAINSAW, DRILL, LANCE }

    private final Kind kind;
    private final Vector3f grip, fore, rightPalm, leftPalm, cap, hip, hipRot;
    private float scale = 1;                                                  // el modelo entero es grande
    private ItemStack canister;
    private float active;                                                     // 0..1, suavizado

    private static final Vector3f RELOAD = new Vector3f(.10F, -.30F, -.95F), RELOAD_ROT = new Vector3f(8, 45, 20);
    private static final Vector3f SPRINT = new Vector3f(.26F, -.55F, -.45F), SPRINT_ROT = new Vector3f(-25, 35, -10);
    private static final Vector3f AIM = new Vector3f(0, -.02F, -.75F), LANCE_SIGHT = new Vector3f(8, 19.8F, 10);   // apunta por encima del cuerpo
    private static final Vector3f R_SHOULDER = new Vector3f(.42F, -.80F, .12F), L_SHOULDER = new Vector3f(-.34F, -.82F, .02F),
            L_SHOULDER_RELOAD = new Vector3f(-.50F, -1.0F, -.20F);

    private PoweredToolFp(Kind kind, Vector3f grip, Vector3f rightPalm, Vector3f fore, Vector3f leftPalm, Vector3f cap,
                          Vector3f hip, Vector3f hipRot) {
        this.kind = kind;
        this.grip = grip;
        this.rightPalm = rightPalm;
        this.fore = fore;
        this.leftPalm = leftPalm;
        this.cap = cap;
        this.hip = hip;
        this.hipRot = hipRot;
    }

    static PoweredToolFp chainsaw() {           // asa trasera (de arriba) y lateral izquierdo del asa envolvente; tapa arriba
        return new PoweredToolFp(Kind.CHAINSAW, new Vector3f(8, 10.85F, 14.5F), new Vector3f(0, -1, 0),
                new Vector3f(3.85F, 13.2F, 5.2F), new Vector3f(1, 0, 0), new Vector3f(8.1F, 15.8F, 9.1F),
                new Vector3f(.38F, -.42F, -.85F), new Vector3f(2, 8, -8));
    }

    static PoweredToolFp drill() {              // empuñadura de pistola y lateral izquierdo del asa; depósito por la izquierda
        PoweredToolFp t = new PoweredToolFp(Kind.DRILL, new Vector3f(8, 9.6F, 12.1F), new Vector3f(-1, 0, 0),
                new Vector3f(4.5F, 14.0F, 3.1F), new Vector3f(1, 0, 0), new Vector3f(5.4F, 8.6F, 7.3F),
                new Vector3f(.36F, -.50F, -.80F), new Vector3f(2, 8, 0));
        t.scale = .68F;                         // el motor alto tapaba la broca
        return t;
    }

    static PoweredToolFp lance() {              // empuñadura y asa delantera de abajo; depósito de plasma por la izquierda
        PoweredToolFp t = new PoweredToolFp(Kind.LANCE, new Vector3f(8, 9.4F, 12.4F), new Vector3f(-1, 0, 0),
                new Vector3f(8, 8.3F, -1.6F), new Vector3f(0, 1, 0), new Vector3f(5.4F, 7.6F, 6.5F),
                new Vector3f(.30F, -.40F, -.90F), new Vector3f(1, 8, 0));
        t.scale = .8F;
        return t;
    }

    @Override
    public List<ResourceLocation> models() {
        return List.of();
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack st = d.stack;
        boolean local = d.player == mc.player;
        float attack = d.player.getAttackAnim(pt);
        boolean mining = local && mc.gameMode != null && mc.gameMode.isDestroying();
        float p;
        boolean engine, working, overheated = false;
        switch (kind) {
            case CHAINSAW -> {
                p = ChainsawItem.refuelProgress(st, now);
                engine = ChainsawItem.hasFuel(st) && p < 0;
                working = engine && (mining || attack > 0);
            }
            case DRILL -> {
                p = CombustionDrillItem.refuelProgress(st, now);
                engine = CombustionDrillItem.hasFuel(st) && p < 0;
                working = engine && (mining || attack > 0);
            }
            default -> {
                p = ThermalLanceItem.reloadProgress(st, now);
                working = ThermalLanceItem.firing(st);
                overheated = ThermalLanceItem.overheated(st);
                engine = working;
            }
        }
        active += ((working ? 1 : 0) - active) * .25F;
        float reload = p < 0 ? 0 : smooth(Math.min(1, Math.min(p / .12F, (1 - p) / .1F)));
        float aim = kind == Kind.LANCE ? smooth(GunAnimState.aim(pt)) * (1 - reload) : 0;
        float sprint = smooth(s.sprint) * (1 - aim) * (1 - reload) * (1 - active);

        // ---------------------------------------------------------------- pose
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(grip).sub(LANCE_SIGHT).mul(scale / 16));
        Vector3f anchor = new Vector3f(hip).lerp(aimAnchor, aim).lerp(RELOAD, reload).lerp(SPRINT, sprint);
        Vector3f rot = new Vector3f(hipRot).lerp(new Vector3f(), aim).lerp(RELOAD_ROT, reload).lerp(SPRINT_ROT, sprint);
        float amp = (engine ? .0025F : 0) + .009F * active;                   // vibración del motor / del rayo
        anchor.add(Mth.sin(now * 37) * amp, Mth.sin(now * 53 + 1) * amp, 0);
        rot.x += Mth.sin(now * 41 + 2) * amp * 60;
        if (kind != Kind.LANCE) {
            anchor.z -= .05F * active;                                        // empuja contra el bloque
            float thrust = Mth.sin(attack * Mth.PI);
            anchor.z -= .10F * thrust;
            rot.x -= 6 * thrust;
        } else {
            anchor.z += .012F * active;                                       // el rayo empuja un poco hacia atrás
            if (overheated) {
                rot.x -= 8;
                anchor.y -= .03F;
            }
        }
        anchor.y += -.6F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(rot.y)).rotate(Axis.XP.rotationDegrees(rot.x)).rotate(Axis.ZP.rotationDegrees(rot.z))
                .scale(scale).translate(-(grip.x / 16 - .5F), -(grip.y / 16 - .5F), -(grip.z / 16 - .5F));
        d.renderItem(null);

        // ---------------------------------------------------------------- recarga: la izquierda trae el depósito o la célula
        Vector3f hand = null;
        if (p >= 0) {
            Vector3f pouch = new Vector3f(cap).add(-6, -10, 6);
            Vector3f above = new Vector3f(cap).add(kind == Kind.CHAINSAW ? new Vector3f(-.5F, 3.0F, 0) : new Vector3f(-3.0F, 1.5F, 0));
            Vector3f item = null;
            float tilt = 0;
            if (p < .15F) {
                hand = new Vector3f(fore).lerp(pouch, smooth(p / .15F));
            } else if (p < .35F) {
                item = new Vector3f(pouch).lerp(above, smooth((p - .15F) / .2F));
            } else if (kind == Kind.LANCE) {
                if (p < .5F) {                                                // mete la célula en el depósito
                    item = new Vector3f(above).lerp(new Vector3f(cap).add(1.5F, 0, 0), smooth((p - .35F) / .15F));
                } else {
                    hand = new Vector3f(cap).lerp(fore, smooth((p - .5F) / .4F));
                }
            } else if (p < .8F) {                                             // vierte
                item = new Vector3f(above).add(0, Mth.sin((p - .35F) * 40) * .15F, 0);
                tilt = smooth((p - .35F) / .08F) * (1 - smooth((p - .72F) / .08F));
            } else if (p < .92F) {
                item = new Vector3f(above).lerp(pouch, smooth((p - .8F) / .12F));
            } else {
                hand = new Vector3f(pouch).lerp(fore, smooth((p - .92F) / .08F));
            }
            if (item != null) {
                renderCanister(d, item, tilt);
                hand = new Vector3f(item).add(-.8F, 0, 0);
            }
        }

        // ---------------------------------------------------------------- brazos
        Vector3f left = d.gunPoint(fore.x, fore.y, fore.z);
        Vector3f lPalm = d.gunDir(leftPalm.x, leftPalm.y, leftPalm.z);
        if (hand != null) {
            left.lerp(d.gunPoint(hand.x, hand.y, hand.z), reload);
            lPalm.lerp(d.gunDir(1, 0, 0), reload).normalize();
        }
        d.arm(true, d.gunPoint(grip.x, grip.y, grip.z), R_SHOULDER, d.gunDir(rightPalm.x, rightPalm.y, rightPalm.z));
        d.arm(false, left, new Vector3f(L_SHOULDER).lerp(L_SHOULDER_RELOAD, reload), lPalm);

        if (kind == Kind.LANCE) {                                             // boca: el rayo sale de aquí
            Vector3f m = d.gunPoint(8, 13, -14.2F);
            ClientWeaponEffects.captureView(st, d.pose.last().pose().transformPosition(m));
        }
    }

    /** Depósito (3D, centro en 8,6,8 de su modelo) o célula de plasma (dibujo plano, reducido) con su centro en `at`. */
    private void renderCanister(FpDraw d, Vector3f at, float tilt) {
        if (canister == null) {
            canister = new ItemStack(kind == Kind.LANCE ? ModItems.PLASMA_CELL.get() : ModItems.FUEL_CANISTER.get());
        }
        FpDraw.Part part = new FpDraw.Part();
        if (kind == Kind.LANCE) {
            part.move(at.x - 8, at.y - 8, at.z - 8).rotY(8, 8, 8, 90);
            part.m.scale(.4F);                                                // el centro del modelo es el origen
        } else {
            part.move(at.x - 8, at.y - 6, at.z - 8).rotZ(8, 6, 8, -75 * tilt);   // inclinado: la boca hacia la tapa
        }
        d.renderItem(canister, part);
    }
}
