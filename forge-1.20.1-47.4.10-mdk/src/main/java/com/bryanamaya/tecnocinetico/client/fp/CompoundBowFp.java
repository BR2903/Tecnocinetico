package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.smooth;

/**
 * Arco de Poleas en primera persona: el arco vertical en la mano izquierda y la derecha en la cuerda.
 * <ul>
 *   <li>Tensar (mantener clic derecho): el arco sube a la línea de tiro, la cuerda y la flecha vienen hacia atrás y
 *       las poleas giran; el codo derecho sube.</li>
 *   <li>Soltar: la cuerda salta hacia delante, la flecha sale, el arco da un respingo y la mano derecha saca otra
 *       flecha del carcaj y la monta en la cuerda (si quedan flechas). Soltar sin tensar casi nada (no dispara) devuelve
 *       la cuerda despacio.</li>
 *   <li>Módulos visibles: Poleas de Leva (cobre), Visor de Pines (puntas luminosas) y Estabilizador.</li>
 * </ul>
 * La cuerda son tramos de una pieza fina estirada entre las poleas y la muesca. Datos de CB en fp_guns_gen.py.
 * El estado (tensado anterior, momento de la suelta) es del jugador local, en esta instancia (solo cliente).
 */
final class CompoundBowFp implements FirstPersonGuns.Animator {

    private static final ResourceLocation FRAME = FpDraw.part("compound_bow_frame"), CAM = FpDraw.part("compound_bow_cam"),
            CAM_COPPER = FpDraw.part("compound_bow_cam_copper"), LINE = FpDraw.part("compound_bow_line"),
            ARROW = FpDraw.part("compound_bow_arrow"), SIGHT = FpDraw.part("compound_bow_sight"),
            SIGHT_PINS = FpDraw.part("compound_bow_sight_pins"), STABILIZER = FpDraw.part("compound_bow_stabilizer");

    private static final float S = .84F;                                         // escala del arco
    private static final float ARM = .9F;                                        // un pelín más finos; lo que despeja la mira son los hombros bajos
    private static final Vector3f GRIP = new Vector3f(8, 7.8F, 4.5F);
    private static final Vector3f SIGHT_PIN = new Vector3f(8, 12.2F, 1.5F), ARROW_LINE = new Vector3f(8, 11.2F, 1.5F);
    private static final float NOCK_Y = 10.2F, NOCK_Z = 7.05F, DRAW = 8;         // muesca en reposo y recorrido
    private static final float CAM_Y = 20.4F, CAM_Z = 6.0F, CAM_DY = -24.8F;
    private static final Vector3f QUIVER = new Vector3f(15, -4, 17);             // carcaj (en píxeles del arco)

    private static final Vector3f HIP = new Vector3f(-.26F, -.12F, -1.15F), HIP_ROT = new Vector3f(0, 30, 16);
    private static final Vector3f AIM = new Vector3f(0, 0, -1.25F), AIM_ROT = new Vector3f(0, 8, 4);
    private static final Vector3f SPRINT = new Vector3f(-.20F, -.55F, -.80F), SPRINT_ROT = new Vector3f(-30, 35, 40);
    private static final Vector3f L_SHOULDER = new Vector3f(-.22F, -1.25F, -.45F), R_SHOULDER = new Vector3f(.40F, -.80F, .20F),
            R_SHOULDER_DRAW = new Vector3f(.42F, -.95F, -.05F), R_REST = new Vector3f(.30F, -.42F, -.55F);

    private boolean wasDrawing;
    private float lastDraw, releaseAt = -1000, releasedFrom;
    private boolean shot;

    @Override
    public List<ResourceLocation> models() {
        return List.of(FRAME, CAM, CAM_COPPER, LINE, ARROW, SIGHT, SIGHT_PINS, STABILIZER);
    }

    @Override
    public void render(FpDraw d, FirstPersonGuns.State s, float now, float pt, float equip) {
        int mods = WeaponModule.localMask(d.stack);
        boolean sight = (mods & 2) != 0;
        boolean drawing = d.player.isUsingItem() && d.player.getUseItem() == d.stack;
        float draw = 0;
        if (drawing) {
            float ticks = d.stack.getUseDuration() - d.player.getUseItemRemainingTicks() + pt;
            draw = Mth.clamp(ticks / CompoundBowItem.fullDraw(d.stack), 0, 1);
        }
        if (wasDrawing && !drawing) {                                         // acaba de soltar
            releaseAt = now;
            releasedFrom = lastDraw;
            shot = lastDraw >= .15F;
        }
        if (drawing && !wasDrawing && now - releaseAt < 1) {
            releaseAt = -1000;                                                // (mismo fotograma) sin suelta fantasma
        }
        wasDrawing = drawing;
        if (drawing) {
            lastDraw = draw;
        }
        float since = now - releaseAt;
        if (since < 0 || since > 200) {
            since = 200;
        }
        boolean hasArrow = !d.player.getProjectile(d.stack).isEmpty();

        // tensión de la cuerda (la muesca) y pose: al soltar, la cuerda salta en ~1 tick; la pose vuelve despacio
        float nock = draw, pose = draw;
        if (!drawing) {
            nock = releasedFrom * (1 - smooth(since / (shot ? 1.2F : 5)));
            pose = releasedFrom * (1 - smooth(since / 9));
        }
        float aim = smooth(Math.min(1, pose * 1.6F));
        float sprint = smooth(s.sprint) * (1 - aim);

        // ---------------------------------------------------------------- pose del arco
        Vector3f aimPoint = sight ? SIGHT_PIN : ARROW_LINE;
        Vector3f aimAnchor = new Vector3f(AIM).add(new Vector3f(GRIP).sub(aimPoint).mul(S / 16));
        Vector3f anchor = new Vector3f(HIP).lerp(aimAnchor, aim).lerp(SPRINT, sprint);
        Vector3f rot = new Vector3f(HIP_ROT).lerp(AIM_ROT, aim).lerp(SPRINT_ROT, sprint);
        if (drawing && draw >= 1) {                                           // a tope: un ligero temblor
            rot.x += Mth.sin(now * 1.3F) * .25F;
            rot.y += Mth.sin(now * .9F + 1) * .25F;
        }
        if (shot && since < 10) {                                             // respingo del arco al soltar
            float k = since < 1 ? since : (float) Math.exp(-(since - 1) * .5F);
            anchor.z -= .035F * k;
            rot.z -= 7 * k;
            rot.x += 3 * k;
        }
        anchor.y += -.6F * equip + Mth.sin(now * .07F) * .003F * (1 - aim * .7F);
        d.root.identity().translate(anchor)
                .rotate(Axis.YP.rotationDegrees(rot.y)).rotate(Axis.XP.rotationDegrees(rot.x)).rotate(Axis.ZP.rotationDegrees(rot.z))
                .scale(S)
                .translate(-(GRIP.x / 16 - .5F), -(GRIP.y / 16 - .5F), -(GRIP.z / 16 - .5F));

        // ---------------------------------------------------------------- arco, poleas, módulos
        d.render(FRAME, null);
        ResourceLocation cam = (mods & 1) != 0 ? CAM_COPPER : CAM;
        float turn = 200 * nock;
        d.render(cam, new FpDraw.Part().rotX(8, CAM_Y, CAM_Z, -turn));
        d.render(cam, new FpDraw.Part().move(0, CAM_DY, 0).rotX(8, CAM_Y, CAM_Z, turn));
        if (sight) {
            d.render(SIGHT, null);
            d.renderGlow(SIGHT_PINS, null);
        }
        if ((mods & 4) != 0) {
            d.render(STABILIZER, null);
        }

        // ---------------------------------------------------------------- cuerda
        float nz = NOCK_Z + DRAW * nock;
        Vector3f n = new Vector3f(8, NOCK_Y, nz);
        line(d, new Vector3f(8, CAM_Y - .2F, CAM_Z + 1.05F), n);
        line(d, n, new Vector3f(8, CAM_Y + CAM_DY + .2F, CAM_Z + 1.05F));

        // ---------------------------------------------------------------- flecha y mano derecha
        // Tras disparar: 0-2 la mano sigue hacia atrás; 2-8 va al carcaj; 8-14 trae la flecha a la cuerda; 14-19 a reposo.
        Vector3f onString = new Vector3f(9.0F, 9.0F, nz + 1.0F);
        Vector3f hand = null;                                                 // en píxeles del arco (null = reposo)
        float handOn = drawing ? smooth(Math.min(1, draw * 4)) : 0;
        boolean arrowOnBow = hasArrow;
        Vector3f arrowAt = null;
        if (!drawing && shot && since < 19) {
            Vector3f follow = new Vector3f(onString).add(3, -1, 4);
            Vector3f nocked = new Vector3f(9.0F, 9.0F, NOCK_Z + 1.0F);
            if (since < 2) {
                hand = new Vector3f(9.0F, 9.0F, NOCK_Z + DRAW * releasedFrom + 1).lerp(follow, smooth(since / 2));
            } else if (since < 8) {
                hand = new Vector3f(follow).lerp(QUIVER, smooth((since - 2) / 6));
            } else if (since < 14) {
                float f = smooth((since - 8) / 6);
                hand = new Vector3f(QUIVER).lerp(nocked, f);
                if (hasArrow) {
                    arrowAt = new Vector3f(hand).sub(nocked);                 // la flecha va con la mano
                }
            } else {
                hand = nocked;
            }
            handOn = since < 14 ? 1 : 1 - smooth((since - 14) / 5);
            arrowOnBow = hasArrow && since >= 14;
        } else if (!drawing && since < 6) {
            handOn = 1 - smooth(since / 6);                                   // soltó sin disparar: la mano se aparta
            hand = new Vector3f(onString);
        }
        if (drawing) {
            hand = onString;
        }
        if (arrowOnBow) {
            d.render(ARROW, new FpDraw.Part().move(0, 0, nz - NOCK_Z));
        } else if (arrowAt != null) {
            d.render(ARROW, new FpDraw.Part().move(arrowAt.x, arrowAt.y, arrowAt.z));
        }

        Vector3f right = new Vector3f(R_REST);
        if (hand != null && handOn > 0) {
            right.lerp(d.gunPoint(hand.x, hand.y, hand.z), handOn);
        }
        Vector3f rShoulder = new Vector3f(R_SHOULDER).lerp(R_SHOULDER_DRAW, aim);
        d.arm(true, right, rShoulder, d.gunDir(-1, 0, 0), ARM);
        d.arm(false, d.gunPoint(7.6F, 7.8F, 4.6F), L_SHOULDER, d.gunDir(1, 0, 0), ARM);
    }

    /** Tramo de cuerda de a a b (píxeles del arco): la pieza 'line' (de z = 0 a 16 en x = y = 8) estirada y girada. */
    private static void line(FpDraw d, Vector3f a, Vector3f b) {
        Vector3f dir = new Vector3f(b).sub(a);
        float len = dir.length();
        if (len < 1e-3F) {
            return;
        }
        FpDraw.Part p = new FpDraw.Part();
        p.m.translate(a.x / 16 - .5F, a.y / 16 - .5F, a.z / 16 - .5F)
                .rotate(new Quaternionf().rotationTo(0, 0, 1, dir.x, dir.y, dir.z))
                .scale(1, 1, len / 16)
                .translate(0, 0, .5F);
        d.render(LINE, p);
    }
}
