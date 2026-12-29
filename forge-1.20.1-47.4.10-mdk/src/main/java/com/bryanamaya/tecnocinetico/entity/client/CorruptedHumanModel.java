package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedGunnerEntity;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Monster;

/**
 * Modelo de los humanoides de Lote: modelo de jugador con el relieve de tools/lote_gen.py (piezas por variante).
 * Desarmados: brazos al frente como un zombi. Tiradores: apuntan con el arma (a dos manos si es larga).
 */
public class CorruptedHumanModel<T extends Monster> extends PlayerModel<T> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "corrupted"), "main");

    /** Piezas de relieve opcionales (LoteLayers.OPTIONAL), en el mismo orden. */
    private final ModelPart[] optional = new ModelPart[LoteLayers.OPTIONAL.length];

    public CorruptedHumanModel(ModelPart root) {
        super(root, false);
        for (int i = 0; i < optional.length; i++) {
            optional[i] = root.getChild(LoteLayers.OPTIONAL[i][0]).getChild(LoteLayers.OPTIONAL[i][1]);
        }
    }

    public static LayerDefinition createLayer() {
        return LoteLayers.lote();
    }

    /** Puños en guardia y golpe cargado (brazo atrás y arriba); con escudo, lo lleva delante del cuerpo. */
    private void brawler(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedBrawlerEntity b, float age) {
        boolean hitting = attackTime > 0;
        if (b.isGuard()) {
            if (b.hasShield() && b.isAggressive() && !hitting) {
                leftArm.xRot = -0.95F;
                leftArm.yRot = 0.75F;
                leftArm.zRot = 0;
            }
            return;
        }
        if (b.isAggressive() && !hitting) {
            rightArm.xRot = -1.0F + Mth.sin(age * 0.12F) * 0.06F;
            leftArm.xRot = -1.0F - Mth.sin(age * 0.12F) * 0.06F;
            rightArm.yRot = -0.25F;
            leftArm.yRot = 0.25F;
        }
        float c = b.charge(age - b.tickCount);
        if (c > 0) {
            float k = 1 - (1 - c) * (1 - c);
            rightArm.xRot = Mth.lerp(k, rightArm.xRot, -2.9F);
            rightArm.zRot = Mth.lerp(k, rightArm.zRot, 0.35F);
            body.yRot = 0.3F * k;
        }
    }

    @Override
    public void setupAnim(T e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, age, netHeadYaw, headPitch);
        String skin = e instanceof com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedSkin s ? s.skinName() : "wanderer";
        var visible = LoteLayers.VISIBLE.getOrDefault(skin, LoteLayers.VISIBLE.get("wanderer"));
        for (int i = 0; i < optional.length; i++) {
            String part = LoteLayers.OPTIONAL[i][1];
            optional[i].visible = visible.contains(part) && (!part.equals("g_shield")
                    || e instanceof com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedBrawlerEntity b && b.hasShield());
        }
        boolean armed = !e.getMainHandItem().isEmpty();
        if (e instanceof com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedBrawlerEntity b) {
            brawler(b, age);
        } else if (e instanceof CorruptedGunnerEntity && armed && e.isAggressive()) {
            if (e.getMainHandItem().getItem() instanceof LongGunItem) {
                AnimationUtils.animateCrossbowHold(rightArm, leftArm, head, true);       // a dos manos
            } else {
                rightArm.xRot = -Mth.HALF_PI + head.xRot;                               // pistola a una mano
                rightArm.yRot = -0.1F + head.yRot;
            }
        } else if (!armed) {
            AnimationUtils.animateZombieArms(leftArm, rightArm, e.isAggressive(), attackTime, age);
        }
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
    }
}
