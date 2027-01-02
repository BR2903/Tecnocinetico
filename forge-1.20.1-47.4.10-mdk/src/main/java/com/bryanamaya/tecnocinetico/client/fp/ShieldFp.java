package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.client.ShieldClientExtensions;
import com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

/**
 * Escudo Hidráulico en la mano izquierda, en primera persona: recogido a un lado; al cubrirse se pone delante sin tapar la mira, y al
 * soltar la placa sale por los pistones. La aguja del manómetro marca la presión guardada. Vista previa: tools/fp_preview.py shield.
 */
final class ShieldFp {

    private static final ResourceLocation FRAME = FpDraw.part("hydraulic_shield_frame"), PLATE = FpDraw.part("hydraulic_shield_plate"),
            NEEDLE = FpDraw.part("hydraulic_shield_needle");
    static final List<ResourceLocation> MODELS = List.of(FRAME, PLATE, NEEDLE);
    /** Mano x, y, z, cabeceo, guiñada, alabeo. Igual que SHIELD en tools/fp_preview.py. */
    private static final float[] REST = {-.50F, -.50F, -.66F, 0, 38, 8}, GUARD = {-.25F, -.36F, -.62F, 0, 6, 0};
    private static final Vector3f SHOULDER = new Vector3f(-.42F, -.80F, .12F);
    private static final float SCALE = .5F, TRAVEL = 3.7F, GAUGE_X = 8, GAUGE_Y = 17.3F, NEEDLE_ARC = 55;

    private static float guard, needle, last;

    private ShieldFp() {}

    static void render(FpDraw d, float now, float equip) {
        float dt = Mth.clamp(now - last, 0, 5), push = ShieldClientExtensions.push(d.stack, d.player);
        boolean up = d.player.isUsingItem() && d.player.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND || push > 0;
        guard += ((up ? 1 : 0) - guard) * (1 - (float) Math.exp(-dt * .7F));
        needle += (HydraulicShieldItem.pressure(d.stack) / HydraulicShieldItem.MAX_PRESSURE - needle) * (1 - (float) Math.exp(-dt * .5F));
        last = now;
        float[] k = new float[6];
        for (int i = 0; i < 6; i++) {
            k[i] = Mth.lerp(guard, REST[i], GUARD[i]);
        }
        Vector3f hand = new Vector3f(k[0], k[1] - .6F * equip + Mth.sin(now * .07F) * .003F, k[2] - .1F * push);
        d.root.identity().translate(hand)
                .rotate(Axis.YP.rotationDegrees(k[4])).rotate(Axis.XP.rotationDegrees(k[3])).rotate(Axis.ZP.rotationDegrees(k[5]))
                .scale(SCALE).translate(0, 0, -(13.1F / 16 - .5F));                     // el asa, en la mano
        d.render(FRAME, null);
        d.render(PLATE, new FpDraw.Part().move(0, 0, -TRAVEL * push));
        d.render(NEEDLE, new FpDraw.Part().rotZ(GAUGE_X, GAUGE_Y, 13, NEEDLE_ARC * (1 - 2 * Mth.clamp(needle, 0, 1))));
        d.arm(false, hand, SHOULDER, d.gunDir(1, 0, 0));
    }
}
