package com.bryanamaya.tecnocinetico.entity.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Generado por tools/bandit_gen.py: relieve de los saqueadores sobre el modelo de jugador (piezas por variante). */
public final class BanditLayers {

    private BanditLayers() {}

    public static LayerDefinition bandit() {
        var mesh = net.minecraft.client.model.PlayerModel.createMesh(CubeDeformation.NONE, false);
        var root = mesh.getRoot();
        var body = root.getChild("body");
        var head = root.getChild("head");
        var left_arm = root.getChild("left_arm");
        var left_leg = root.getChild("left_leg");
        var right_arm = root.getChild("right_arm");
        var right_leg = root.getChild("right_leg");
        var scrap_pad = right_arm.addOrReplaceChild("scrap_pad", CubeListBuilder.create().texOffs(0, 64).addBox(-2.500000F, -1.000000F, -2.700000F, 5.000000F, 2.000000F, 5.400000F), PartPose.offsetAndRotation(-1.200000F, -2.600000F, 0.000000F, 0.000000F, 0.000000F, 0.150000F));
        var knife_sheath = body.addOrReplaceChild("knife_sheath", CubeListBuilder.create().texOffs(64, 64).addBox(-0.700000F, -2.000000F, -0.700000F, 1.400000F, 4.000000F, 1.400000F), PartPose.offsetAndRotation(-3.400000F, 10.500000F, -1.800000F, 0.250000F, 0.000000F, 0.000000F));
        var bandana_knot = head.addOrReplaceChild("bandana_knot", CubeListBuilder.create().texOffs(96, 64).addBox(-1.000000F, -1.000000F, -0.500000F, 2.000000F, 2.000000F, 1.000000F), PartPose.offsetAndRotation(0.000000F, -2.200000F, 4.400000F, 0.000000F, 0.000000F, 0.000000F));
        var mohawk = head.addOrReplaceChild("mohawk", CubeListBuilder.create().texOffs(64, 96).addBox(-0.500000F, -0.800000F, -3.500000F, 1.000000F, 1.600000F, 7.000000F), PartPose.offsetAndRotation(0.000000F, -8.600000F, 0.500000F, 0.000000F, 0.000000F, 0.000000F));
        var hood_top = head.addOrReplaceChild("hood_top", CubeListBuilder.create().texOffs(0, 96).addBox(-4.500000F, -0.500000F, -4.200000F, 9.000000F, 1.000000F, 8.400000F), PartPose.offsetAndRotation(0.000000F, -8.500000F, 0.500000F, 0.000000F, 0.000000F, 0.000000F));
        var hood_back = head.addOrReplaceChild("hood_back", CubeListBuilder.create().texOffs(0, 96).addBox(-4.500000F, -4.000000F, -0.500000F, 9.000000F, 8.000000F, 1.000000F), PartPose.offsetAndRotation(0.000000F, -4.000000F, 4.500000F, 0.000000F, 0.000000F, 0.000000F));
        var hood_left = head.addOrReplaceChild("hood_left", CubeListBuilder.create().texOffs(0, 96).addBox(-0.500000F, -3.000000F, -3.800000F, 1.000000F, 6.000000F, 7.600000F), PartPose.offsetAndRotation(4.500000F, -5.000000F, 0.800000F, 0.000000F, 0.000000F, 0.000000F));
        var hood_right = head.addOrReplaceChild("hood_right", CubeListBuilder.create().texOffs(0, 96).addBox(-0.500000F, -3.000000F, -3.800000F, 1.000000F, 6.000000F, 7.600000F), PartPose.offsetAndRotation(-4.500000F, -5.000000F, 0.800000F, 0.000000F, 0.000000F, 0.000000F));
        var chest_rig = body.addOrReplaceChild("chest_rig", CubeListBuilder.create().texOffs(0, 96).addBox(-3.500000F, -2.000000F, -0.600000F, 7.000000F, 4.000000F, 1.200000F).texOffs(64, 64).addBox(-3.300000F, -1.200000F, -1.800000F, 1.800000F, 2.400000F, 1.200000F).texOffs(64, 64).addBox(-0.900000F, -1.200000F, -1.800000F, 1.800000F, 2.400000F, 1.200000F).texOffs(64, 64).addBox(1.500000F, -1.200000F, -1.800000F, 1.800000F, 2.400000F, 1.200000F), PartPose.offsetAndRotation(0.000000F, 5.500000F, -2.600000F, 0.000000F, 0.000000F, 0.000000F));
        var cap = head.addOrReplaceChild("cap", CubeListBuilder.create().texOffs(0, 96).addBox(-4.200000F, -0.600000F, -4.200000F, 8.400000F, 1.200000F, 8.400000F), PartPose.offsetAndRotation(0.000000F, -8.300000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var cap_brim = head.addOrReplaceChild("cap_brim", CubeListBuilder.create().texOffs(0, 96).addBox(-4.000000F, -0.300000F, -1.500000F, 8.000000F, 0.600000F, 3.000000F), PartPose.offsetAndRotation(0.000000F, -7.800000F, -5.200000F, 0.000000F, 0.000000F, 0.000000F));
        var boonie = head.addOrReplaceChild("boonie", CubeListBuilder.create().texOffs(0, 96).addBox(-4.300000F, -1.000000F, -4.300000F, 8.600000F, 2.000000F, 8.600000F).texOffs(0, 96).addBox(-5.500000F, 0.600000F, -5.500000F, 11.000000F, 0.600000F, 11.000000F), PartPose.offsetAndRotation(0.000000F, -8.300000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var poncho = body.addOrReplaceChild("poncho", CubeListBuilder.create().texOffs(0, 96).addBox(-4.500000F, -2.500000F, -2.500000F, 9.000000F, 5.000000F, 5.000000F).texOffs(0, 96).addBox(-4.100000F, 2.500000F, -2.800000F, 1.200000F, 3.000000F, 0.600000F).texOffs(0, 96).addBox(-4.100000F, 2.500000F, 2.200000F, 1.200000F, 4.000000F, 0.600000F).texOffs(0, 96).addBox(-1.800000F, 2.500000F, -2.600000F, 1.200000F, 4.000000F, 0.600000F).texOffs(0, 96).addBox(-1.800000F, 2.500000F, 2.200000F, 1.200000F, 3.000000F, 0.600000F).texOffs(0, 96).addBox(0.600000F, 2.500000F, -2.800000F, 1.200000F, 3.000000F, 0.600000F).texOffs(0, 96).addBox(0.600000F, 2.500000F, 2.200000F, 1.200000F, 4.000000F, 0.600000F).texOffs(0, 96).addBox(2.900000F, 2.500000F, -2.600000F, 1.200000F, 4.000000F, 0.600000F).texOffs(0, 96).addBox(2.900000F, 2.500000F, 2.200000F, 1.200000F, 3.000000F, 0.600000F), PartPose.offsetAndRotation(0.000000F, 2.500000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var chief_mask = head.addOrReplaceChild("chief_mask", CubeListBuilder.create().texOffs(64, 0).addBox(-3.500000F, -2.500000F, -0.500000F, 7.000000F, 5.000000F, 1.000000F).texOffs(64, 96).addBox(-2.600000F, -1.400000F, -0.700000F, 5.200000F, 0.800000F, 0.400000F), PartPose.offsetAndRotation(0.000000F, -3.600000F, -4.600000F, 0.000000F, 0.000000F, 0.000000F));
        var chief_collar = body.addOrReplaceChild("chief_collar", CubeListBuilder.create().texOffs(64, 96).addBox(-5.000000F, -1.000000F, -3.000000F, 10.000000F, 2.000000F, 6.000000F), PartPose.offsetAndRotation(0.000000F, 0.400000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var chief_pad_l = left_arm.addOrReplaceChild("chief_pad_l", CubeListBuilder.create().texOffs(0, 64).addBox(-2.500000F, -1.200000F, -2.800000F, 5.000000F, 2.400000F, 5.600000F), PartPose.offsetAndRotation(1.200000F, -2.600000F, 0.000000F, 0.000000F, 0.000000F, -0.180000F));
        var chief_pad_r = right_arm.addOrReplaceChild("chief_pad_r", CubeListBuilder.create().texOffs(0, 64).addBox(-2.500000F, -1.200000F, -2.800000F, 5.000000F, 2.400000F, 5.600000F), PartPose.offsetAndRotation(-1.200000F, -2.600000F, 0.000000F, 0.000000F, 0.000000F, 0.180000F));
        var chief_sash = body.addOrReplaceChild("chief_sash", CubeListBuilder.create().texOffs(96, 64).addBox(-0.700000F, -6.500000F, -0.300000F, 1.400000F, 13.000000F, 0.600000F), PartPose.offsetAndRotation(0.000000F, 6.000000F, -2.300000F, 0.000000F, 0.000000F, 0.620000F));
        var coat_r = right_leg.addOrReplaceChild("coat_r", CubeListBuilder.create().texOffs(64, 96).addBox(-2.300000F, -3.500000F, -2.300000F, 4.600000F, 7.000000F, 4.600000F), PartPose.offsetAndRotation(0.000000F, 3.500000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var coat_l = left_leg.addOrReplaceChild("coat_l", CubeListBuilder.create().texOffs(64, 96).addBox(-2.300000F, -3.500000F, -2.300000F, 4.600000F, 7.000000F, 4.600000F), PartPose.offsetAndRotation(0.000000F, 3.500000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
