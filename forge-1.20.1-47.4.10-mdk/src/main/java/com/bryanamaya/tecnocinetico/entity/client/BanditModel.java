package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.bandit.BanditEntity;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.Set;

/**
 * Saqueadores: modelo de jugador con el relieve de tools/bandit_gen.py (BanditLayers); cada aspecto enseña sus piezas.
 * Con arma de fuego apuntan (a dos manos si es larga); el asaltante corre con el machete.
 */
public class BanditModel extends PlayerModel<BanditEntity> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "bandit"), "main");

    /** Piezas opcionales y en qué aspecto se ven (igual que VISIBLE en tools/bandit_gen.py). */
    private static final Map<String, Set<String>> VISIBLE = Map.of(
            "raider", Set.of("scrap_pad", "knife_sheath", "bandana_knot"),
            "raider_b", Set.of("scrap_pad", "knife_sheath", "mohawk"),
            "gunner", Set.of("hood_top", "hood_back", "hood_left", "hood_right", "chest_rig"),
            "gunner_b", Set.of("cap", "cap_brim", "chest_rig", "knife_sheath"),
            "sniper", Set.of("boonie", "poncho"),
            "chief", Set.of("chief_mask", "chief_collar", "chief_pad_l", "chief_pad_r", "chief_sash", "coat_r", "coat_l"));
    private final Map<String, ModelPart> optional = new java.util.HashMap<>();

    public BanditModel(ModelPart root) {
        super(root, false);
        Set<String> all = new java.util.HashSet<>();
        VISIBLE.values().forEach(all::addAll);
        for (String name : all) {
            for (ModelPart parent : new ModelPart[]{head, body, rightArm, leftArm, rightLeg, leftLeg}) {
                if (parent.hasChild(name)) {
                    optional.put(name, parent.getChild(name));
                }
            }
        }
    }

    public static LayerDefinition createLayer() {
        return BanditLayers.bandit();
    }

    @Override
    public void setupAnim(BanditEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, age, netHeadYaw, headPitch);
        Set<String> show = VISIBLE.getOrDefault(e.skinName(), Set.of());
        optional.forEach((name, part) -> part.visible = show.contains(name));
        boolean gun = !e.getMainHandItem().isEmpty() && e.role() != BanditEntity.Role.RAIDER;
        if (gun && e.isAggressive()) {
            if (e.getMainHandItem().getItem() instanceof LongGunItem) {
                AnimationUtils.animateCrossbowHold(rightArm, leftArm, head, true);
            } else {
                rightArm.xRot = -Mth.HALF_PI + head.xRot;
                rightArm.yRot = -0.1F + head.yRot;
            }
        }
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
    }
}
