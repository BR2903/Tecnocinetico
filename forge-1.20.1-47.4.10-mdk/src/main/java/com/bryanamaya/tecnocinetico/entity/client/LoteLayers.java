package com.bryanamaya.tecnocinetico.entity.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Generado por tools/lote_gen.py: relieve de los humanoides de Lote sobre el modelo de jugador. */
public final class LoteLayers {

    private LoteLayers() {}

    /** Piezas opcionales: {parte base, pieza}. */
    public static final String[][] OPTIONAL = {
            {"body", "collar"},
            {"head", "ear_tag"},
            {"body", "spine_port"},
            {"left_arm", "w_plate"},
            {"body", "w_pack"},
            {"body", "w_hose"},
            {"head", "k_helmet"},
            {"body", "k_battery"},
            {"body", "k_belt"},
            {"right_leg", "k_knee0"},
            {"left_leg", "k_knee1"},
            {"head", "p_faceplate"},
            {"body", "p_ribs"},
            {"left_arm", "p_arm"},
            {"left_arm", "p_shoulder"},
            {"head", "r_mask"},
            {"head", "r_hood"},
            {"head", "r_hood_back"},
            {"head", "r_hood_l"},
            {"head", "r_hood_r"},
            {"body", "r_bandolier"},
            {"right_leg", "r_coat_r"},
            {"left_leg", "r_coat_l"},
            {"right_arm", "r_pad"},
            {"head", "s_helmet"},
            {"head", "s_visor"},
            {"body", "s_vest"},
            {"right_arm", "s_pad0"},
            {"left_arm", "s_pad1"},
            {"right_leg", "s_knee0"},
            {"left_leg", "s_knee1"},
            {"head", "d_mask"},
            {"body", "d_tank0"},
            {"body", "d_tank1"},
            {"head", "d_hose"},
            {"head", "d_weed0"},
            {"head", "d_weed1"},
            {"right_arm", "d_weed2"},
            {"left_arm", "d_weed3"},
            {"body", "d_weed4"},
            {"head", "b_mask"},
            {"body", "b_pack"},
            {"right_arm", "b_pad0"},
            {"right_arm", "b_fist0"},
            {"left_arm", "b_pad1"},
            {"left_arm", "b_fist1"},
            {"head", "g_helm"},
            {"body", "g_vest"},
            {"body", "g_plate"},
            {"left_arm", "g_shield"},
            {"right_arm", "g_pad"}
    };

    /** Piezas visibles en cada variante (nombre de la piel). */
    public static final java.util.Map<String, java.util.Set<String>> VISIBLE = java.util.Map.of(
            "wanderer", java.util.Set.of("collar", "ear_tag", "spine_port", "w_hose", "w_pack", "w_plate"),
            "worker", java.util.Set.of("collar", "ear_tag", "k_battery", "k_belt", "k_helmet", "k_knee0", "k_knee1", "spine_port"),
            "crystal", java.util.Set.of("collar", "ear_tag", "p_arm", "p_faceplate", "p_ribs", "p_shoulder", "spine_port"),
            "raider", java.util.Set.of("collar", "ear_tag", "r_bandolier", "r_coat_l", "r_coat_r", "r_hood", "r_hood_back", "r_hood_l", "r_hood_r", "r_mask", "r_pad", "spine_port"),
            "soldier", java.util.Set.of("collar", "ear_tag", "s_helmet", "s_knee0", "s_knee1", "s_pad0", "s_pad1", "s_vest", "s_visor", "spine_port"),
            "drowned", java.util.Set.of("collar", "d_hose", "d_mask", "d_tank0", "d_tank1", "d_weed0", "d_weed1", "d_weed2", "d_weed3", "d_weed4", "ear_tag"),
            "breaker", java.util.Set.of("b_fist0", "b_fist1", "b_mask", "b_pack", "b_pad0", "b_pad1", "collar", "ear_tag"),
            "guard", java.util.Set.of("collar", "ear_tag", "g_helm", "g_pad", "g_plate", "g_shield", "g_vest", "spine_port"));

    public static LayerDefinition lote() {
        var mesh = net.minecraft.client.model.PlayerModel.createMesh(CubeDeformation.NONE, false);
        var root = mesh.getRoot();
        var body = root.getChild("body");
        var head = root.getChild("head");
        var left_arm = root.getChild("left_arm");
        var left_leg = root.getChild("left_leg");
        var right_arm = root.getChild("right_arm");
        var right_leg = root.getChild("right_leg");
        var collar = body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(64, 0).addBox(-4.400000F, -0.800000F, -2.400000F, 8.800000F, 1.600000F, 4.800000F).texOffs(96, 64).addBox(-0.800000F, -0.500000F, -2.800000F, 1.600000F, 1.000000F, 0.600000F).texOffs(0, 64).addBox(-1.500000F, -0.600000F, 2.200000F, 3.000000F, 1.200000F, 0.800000F), PartPose.offsetAndRotation(0.000000F, 0.500000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var ear_tag = head.addOrReplaceChild("ear_tag", CubeListBuilder.create().texOffs(64, 64).addBox(-0.300000F, -1.100000F, -0.900000F, 0.600000F, 2.200000F, 1.800000F).texOffs(64, 0).addBox(-0.100000F, -1.600000F, -0.300000F, 0.800000F, 0.600000F, 0.600000F), PartPose.offsetAndRotation(4.300000F, -3.200000F, 0.600000F, 0.000000F, 0.000000F, 0.000000F));
        var spine_port = body.addOrReplaceChild("spine_port", CubeListBuilder.create().texOffs(64, 0).addBox(-1.300000F, -1.500000F, -0.400000F, 2.600000F, 3.000000F, 0.800000F).texOffs(96, 64).addBox(-0.500000F, -0.500000F, 0.300000F, 1.000000F, 1.000000F, 0.400000F), PartPose.offsetAndRotation(0.000000F, 3.200000F, 2.400000F, 0.000000F, 0.000000F, 0.000000F));
        var w_plate = left_arm.addOrReplaceChild("w_plate", CubeListBuilder.create().texOffs(64, 0).addBox(-0.300000F, -1.500000F, -1.700000F, 0.600000F, 3.000000F, 3.400000F), PartPose.offsetAndRotation(3.250000F, 0.500000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var w_pack = body.addOrReplaceChild("w_pack", CubeListBuilder.create().texOffs(64, 32).addBox(-2.000000F, -2.200000F, -0.900000F, 4.000000F, 4.400000F, 1.800000F).texOffs(0, 64).addBox(-2.000000F, -2.400000F, -0.400000F, 4.000000F, 0.800000F, 2.200000F), PartPose.offsetAndRotation(0.800000F, 7.600000F, 2.900000F, 0.000000F, 0.000000F, 0.000000F));
        var w_hose = body.addOrReplaceChild("w_hose", CubeListBuilder.create().texOffs(0, 64).addBox(-0.400000F, -2.300000F, -0.400000F, 0.800000F, 4.600000F, 0.800000F), PartPose.offsetAndRotation(-1.400000F, 5.800000F, 2.600000F, 0.000000F, 0.000000F, 0.500000F));
        var k_helmet = head.addOrReplaceChild("k_helmet", CubeListBuilder.create().texOffs(64, 32).addBox(-4.400000F, -0.900000F, -4.400000F, 8.800000F, 1.800000F, 8.800000F).texOffs(64, 32).addBox(-4.800000F, 0.600000F, -5.400000F, 9.600000F, 0.600000F, 10.400000F).texOffs(64, 32).addBox(-1.000000F, -1.400000F, -4.400000F, 2.000000F, 0.800000F, 8.800000F).texOffs(64, 0).addBox(-1.200000F, -0.200000F, -5.000000F, 2.400000F, 1.600000F, 0.800000F).texOffs(96, 64).addBox(-0.700000F, 0.200000F, -5.400000F, 1.400000F, 0.800000F, 0.400000F), PartPose.offsetAndRotation(0.000000F, -8.200000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var k_battery = body.addOrReplaceChild("k_battery", CubeListBuilder.create().texOffs(64, 0).addBox(-3.200000F, -3.800000F, -1.500000F, 6.400000F, 7.600000F, 3.000000F).texOffs(96, 64).addBox(-2.600000F, -2.800000F, 1.500000F, 1.000000F, 5.600000F, 0.400000F).texOffs(0, 64).addBox(-2.200000F, -4.600000F, -1.000000F, 4.400000F, 1.000000F, 2.000000F).texOffs(64, 64).addBox(0.200000F, 1.600000F, 1.500000F, 2.200000F, 1.400000F, 0.300000F), PartPose.offsetAndRotation(0.000000F, 5.200000F, 3.600000F, 0.000000F, 0.000000F, 0.000000F));
        var k_belt = body.addOrReplaceChild("k_belt", CubeListBuilder.create().texOffs(64, 96).addBox(-4.400000F, -0.700000F, -2.400000F, 8.800000F, 1.400000F, 4.800000F).texOffs(64, 96).addBox(-4.600000F, 0.400000F, -3.000000F, 2.000000F, 2.400000F, 1.600000F).texOffs(64, 0).addBox(2.400000F, 0.200000F, -2.800000F, 1.000000F, 3.000000F, 1.000000F), PartPose.offsetAndRotation(0.000000F, 9.800000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var k_knee0 = right_leg.addOrReplaceChild("k_knee0", CubeListBuilder.create().texOffs(0, 64).addBox(-1.800000F, -1.300000F, -0.400000F, 3.600000F, 2.600000F, 0.800000F), PartPose.offsetAndRotation(0.000000F, 5.500000F, -2.300000F, 0.000000F, 0.000000F, 0.000000F));
        var k_knee1 = left_leg.addOrReplaceChild("k_knee1", CubeListBuilder.create().texOffs(0, 64).addBox(-1.800000F, -1.300000F, -0.400000F, 3.600000F, 2.600000F, 0.800000F), PartPose.offsetAndRotation(0.000000F, 5.500000F, -2.300000F, 0.000000F, 0.000000F, 0.000000F));
        var p_faceplate = head.addOrReplaceChild("p_faceplate", CubeListBuilder.create().texOffs(64, 0).addBox(-1.900000F, -2.700000F, -0.300000F, 3.800000F, 5.400000F, 0.600000F).texOffs(96, 64).addBox(-1.400000F, 0.600000F, -0.500000F, 1.600000F, 1.000000F, 0.400000F).texOffs(64, 0).addBox(-2.100000F, -2.700000F, 0.000000F, 0.800000F, 5.400000F, 8.200000F), PartPose.offsetAndRotation(-2.200000F, -4.600000F, -4.300000F, 0.000000F, 0.000000F, 0.000000F));
        var p_ribs = body.addOrReplaceChild("p_ribs", CubeListBuilder.create().texOffs(64, 0).addBox(-2.200000F, -3.500000F, -0.250000F, 4.400000F, 7.000000F, 0.500000F).texOffs(64, 0).addBox(-3.000000F, -2.600000F, -0.400000F, 6.000000F, 0.800000F, 0.600000F).texOffs(64, 0).addBox(-3.000000F, -0.400000F, -0.400000F, 6.000000F, 0.800000F, 0.600000F).texOffs(64, 0).addBox(-3.000000F, 1.800000F, -0.400000F, 6.000000F, 0.800000F, 0.600000F).texOffs(96, 64).addBox(-1.000000F, -0.600000F, -0.600000F, 2.000000F, 2.000000F, 0.600000F), PartPose.offsetAndRotation(0.000000F, 5.000000F, -2.250000F, 0.000000F, 0.000000F, 0.000000F));
        var p_arm = left_arm.addOrReplaceChild("p_arm", CubeListBuilder.create().texOffs(64, 0).addBox(-2.300000F, -3.000000F, -2.300000F, 4.600000F, 6.000000F, 4.600000F).texOffs(0, 64).addBox(2.400000F, -4.400000F, -1.800000F, 0.800000F, 6.000000F, 0.800000F).texOffs(0, 64).addBox(2.400000F, -4.400000F, 1.000000F, 0.800000F, 6.000000F, 0.800000F).texOffs(64, 0).addBox(-2.500000F, 2.600000F, -2.500000F, 5.000000F, 1.000000F, 5.000000F), PartPose.offsetAndRotation(1.000000F, 6.500000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var p_shoulder = left_arm.addOrReplaceChild("p_shoulder", CubeListBuilder.create().texOffs(64, 0).addBox(-2.500000F, -1.100000F, -2.500000F, 5.000000F, 2.200000F, 5.000000F), PartPose.offsetAndRotation(1.200000F, -1.600000F, 0.000000F, 0.000000F, 0.000000F, -0.150000F));
        var r_mask = head.addOrReplaceChild("r_mask", CubeListBuilder.create().texOffs(0, 64).addBox(-2.800000F, -1.500000F, -0.600000F, 5.600000F, 3.000000F, 1.200000F).texOffs(64, 0).addBox(-3.700000F, -0.200000F, -1.600000F, 2.200000F, 2.200000F, 1.600000F).texOffs(0, 64).addBox(-3.300000F, 0.200000F, -2.000000F, 1.400000F, 1.400000F, 0.400000F).texOffs(64, 0).addBox(1.500000F, -0.200000F, -1.600000F, 2.200000F, 2.200000F, 1.600000F).texOffs(0, 64).addBox(1.900000F, 0.200000F, -2.000000F, 1.400000F, 1.400000F, 0.400000F).texOffs(0, 64).addBox(-4.600000F, -0.600000F, 0.000000F, 9.200000F, 0.800000F, 8.600000F), PartPose.offsetAndRotation(0.000000F, -1.700000F, -4.400000F, 0.000000F, 0.000000F, 0.000000F));
        var r_hood = head.addOrReplaceChild("r_hood", CubeListBuilder.create().texOffs(64, 32).addBox(-4.500000F, -0.500000F, -4.200000F, 9.000000F, 1.000000F, 8.400000F), PartPose.offsetAndRotation(0.000000F, -8.500000F, 0.500000F, 0.000000F, 0.000000F, 0.000000F));
        var r_hood_back = head.addOrReplaceChild("r_hood_back", CubeListBuilder.create().texOffs(64, 32).addBox(-4.500000F, -4.000000F, -0.500000F, 9.000000F, 8.000000F, 1.000000F), PartPose.offsetAndRotation(0.000000F, -4.400000F, 4.500000F, 0.000000F, 0.000000F, 0.000000F));
        var r_hood_l = head.addOrReplaceChild("r_hood_l", CubeListBuilder.create().texOffs(64, 32).addBox(-0.500000F, -2.500000F, -3.800000F, 1.000000F, 5.000000F, 7.600000F), PartPose.offsetAndRotation(4.500000F, -5.600000F, 0.800000F, 0.000000F, 0.000000F, 0.000000F));
        var r_hood_r = head.addOrReplaceChild("r_hood_r", CubeListBuilder.create().texOffs(64, 32).addBox(-0.500000F, -2.500000F, -3.800000F, 1.000000F, 5.000000F, 7.600000F), PartPose.offsetAndRotation(-4.500000F, -5.600000F, 0.800000F, 0.000000F, 0.000000F, 0.000000F));
        var r_bandolier = body.addOrReplaceChild("r_bandolier", CubeListBuilder.create().texOffs(64, 96).addBox(-0.700000F, -6.700000F, -0.300000F, 1.400000F, 13.400000F, 0.600000F).texOffs(64, 64).addBox(-0.500000F, -5.000000F, -0.600000F, 1.000000F, 1.200000F, 0.400000F).texOffs(64, 64).addBox(-0.500000F, -2.800000F, -0.600000F, 1.000000F, 1.200000F, 0.400000F).texOffs(64, 64).addBox(-0.500000F, -0.600000F, -0.600000F, 1.000000F, 1.200000F, 0.400000F).texOffs(64, 64).addBox(-0.500000F, 1.600000F, -0.600000F, 1.000000F, 1.200000F, 0.400000F).texOffs(64, 64).addBox(-0.500000F, 3.800000F, -0.600000F, 1.000000F, 1.200000F, 0.400000F), PartPose.offsetAndRotation(0.000000F, 5.600000F, -2.300000F, 0.000000F, 0.000000F, 0.620000F));
        var r_coat_r = right_leg.addOrReplaceChild("r_coat_r", CubeListBuilder.create().texOffs(64, 32).addBox(-2.300000F, -3.200000F, -2.300000F, 4.600000F, 6.400000F, 4.600000F), PartPose.offsetAndRotation(0.000000F, 3.200000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var r_coat_l = left_leg.addOrReplaceChild("r_coat_l", CubeListBuilder.create().texOffs(64, 32).addBox(-2.300000F, -3.200000F, -2.300000F, 4.600000F, 6.400000F, 4.600000F), PartPose.offsetAndRotation(0.000000F, 3.200000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var r_pad = right_arm.addOrReplaceChild("r_pad", CubeListBuilder.create().texOffs(64, 0).addBox(-2.500000F, -1.000000F, -2.700000F, 5.000000F, 2.000000F, 5.400000F), PartPose.offsetAndRotation(-1.200000F, -2.400000F, 0.000000F, 0.000000F, 0.000000F, 0.150000F));
        var s_helmet = head.addOrReplaceChild("s_helmet", CubeListBuilder.create().texOffs(64, 32).addBox(-4.500000F, -1.200000F, -4.500000F, 9.000000F, 2.400000F, 9.000000F).texOffs(64, 32).addBox(-4.700000F, 0.600000F, -2.600000F, 9.400000F, 3.000000F, 7.600000F), PartPose.offsetAndRotation(0.000000F, -7.600000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var s_visor = head.addOrReplaceChild("s_visor", CubeListBuilder.create().texOffs(0, 64).addBox(-4.100000F, -0.900000F, -0.400000F, 8.200000F, 1.800000F, 0.800000F).texOffs(96, 64).addBox(-3.000000F, -0.300000F, -0.600000F, 6.000000F, 0.600000F, 0.400000F), PartPose.offsetAndRotation(0.000000F, -4.200000F, -4.500000F, 0.000000F, 0.000000F, 0.000000F));
        var s_vest = body.addOrReplaceChild("s_vest", CubeListBuilder.create().texOffs(64, 32).addBox(-4.400000F, -3.500000F, -2.400000F, 8.800000F, 7.000000F, 4.800000F).texOffs(64, 96).addBox(-3.900000F, 0.400000F, -3.400000F, 2.200000F, 2.800000F, 1.000000F).texOffs(64, 96).addBox(-1.100000F, 0.400000F, -3.400000F, 2.200000F, 2.800000F, 1.000000F).texOffs(64, 96).addBox(1.700000F, 0.400000F, -3.400000F, 2.200000F, 2.800000F, 1.000000F).texOffs(64, 64).addBox(-1.600000F, -2.800000F, -2.700000F, 3.200000F, 1.200000F, 0.300000F), PartPose.offsetAndRotation(0.000000F, 4.800000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var s_pad0 = right_arm.addOrReplaceChild("s_pad0", CubeListBuilder.create().texOffs(64, 0).addBox(-2.500000F, -1.100000F, -2.700000F, 5.000000F, 2.200000F, 5.400000F), PartPose.offsetAndRotation(-1.200000F, -2.200000F, 0.000000F, 0.000000F, 0.000000F, 0.150000F));
        var s_pad1 = left_arm.addOrReplaceChild("s_pad1", CubeListBuilder.create().texOffs(64, 0).addBox(-2.500000F, -1.100000F, -2.700000F, 5.000000F, 2.200000F, 5.400000F), PartPose.offsetAndRotation(1.200000F, -2.200000F, 0.000000F, 0.000000F, 0.000000F, -0.150000F));
        var s_knee0 = right_leg.addOrReplaceChild("s_knee0", CubeListBuilder.create().texOffs(0, 64).addBox(-1.800000F, -1.300000F, -0.400000F, 3.600000F, 2.600000F, 0.800000F), PartPose.offsetAndRotation(0.000000F, 5.500000F, -2.300000F, 0.000000F, 0.000000F, 0.000000F));
        var s_knee1 = left_leg.addOrReplaceChild("s_knee1", CubeListBuilder.create().texOffs(0, 64).addBox(-1.800000F, -1.300000F, -0.400000F, 3.600000F, 2.600000F, 0.800000F), PartPose.offsetAndRotation(0.000000F, 5.500000F, -2.300000F, 0.000000F, 0.000000F, 0.000000F));
        var d_mask = head.addOrReplaceChild("d_mask", CubeListBuilder.create().texOffs(0, 64).addBox(-2.300000F, -1.500000F, -0.600000F, 4.600000F, 3.000000F, 1.200000F).texOffs(64, 0).addBox(-1.000000F, 0.000000F, -1.200000F, 2.000000F, 1.600000F, 0.800000F), PartPose.offsetAndRotation(0.000000F, -2.600000F, -4.500000F, 0.000000F, 0.000000F, 0.000000F));
        var d_tank0 = body.addOrReplaceChild("d_tank0", CubeListBuilder.create().texOffs(64, 0).addBox(-1.400000F, -4.200000F, -1.400000F, 2.800000F, 8.400000F, 2.800000F).texOffs(0, 64).addBox(-0.900000F, -5.400000F, -0.900000F, 1.800000F, 1.200000F, 1.800000F), PartPose.offsetAndRotation(-1.700000F, 5.200000F, 3.600000F, 0.000000F, 0.000000F, 0.000000F));
        var d_tank1 = body.addOrReplaceChild("d_tank1", CubeListBuilder.create().texOffs(64, 0).addBox(-1.400000F, -4.200000F, -1.400000F, 2.800000F, 8.400000F, 2.800000F).texOffs(0, 64).addBox(-0.900000F, -5.400000F, -0.900000F, 1.800000F, 1.200000F, 1.800000F).texOffs(64, 64).addBox(-1.500000F, -1.000000F, -1.500000F, 3.000000F, 1.200000F, 3.000000F), PartPose.offsetAndRotation(1.700000F, 5.200000F, 3.600000F, 0.000000F, 0.000000F, 0.000000F));
        var d_hose = head.addOrReplaceChild("d_hose", CubeListBuilder.create().texOffs(0, 64).addBox(-0.400000F, -0.400000F, -3.000000F, 0.800000F, 0.800000F, 6.000000F), PartPose.offsetAndRotation(-3.600000F, -1.400000F, -1.200000F, 0.350000F, 0.000000F, 0.000000F));
        var d_weed0 = head.addOrReplaceChild("d_weed0", CubeListBuilder.create().texOffs(64, 96).addBox(-0.400000F, -1.500000F, -0.200000F, 0.800000F, 3.000000F, 0.400000F), PartPose.offsetAndRotation(-2.500000F, -0.200000F, -4.200000F, 0.000000F, 0.000000F, 0.000000F));
        var d_weed1 = head.addOrReplaceChild("d_weed1", CubeListBuilder.create().texOffs(64, 96).addBox(-0.400000F, -2.000000F, -0.200000F, 0.800000F, 4.000000F, 0.400000F), PartPose.offsetAndRotation(3.200000F, -0.600000F, 4.200000F, 0.000000F, 0.000000F, 0.000000F));
        var d_weed2 = right_arm.addOrReplaceChild("d_weed2", CubeListBuilder.create().texOffs(64, 96).addBox(-0.400000F, -2.500000F, -0.200000F, 0.800000F, 5.000000F, 0.400000F), PartPose.offsetAndRotation(-3.200000F, 2.500000F, 0.800000F, 0.000000F, 0.000000F, 0.000000F));
        var d_weed3 = left_arm.addOrReplaceChild("d_weed3", CubeListBuilder.create().texOffs(64, 96).addBox(-0.400000F, -2.000000F, -0.200000F, 0.800000F, 4.000000F, 0.400000F), PartPose.offsetAndRotation(3.200000F, 4.000000F, -1.000000F, 0.000000F, 0.000000F, 0.000000F));
        var d_weed4 = body.addOrReplaceChild("d_weed4", CubeListBuilder.create().texOffs(64, 96).addBox(-0.400000F, -2.000000F, -0.200000F, 0.800000F, 4.000000F, 0.400000F), PartPose.offsetAndRotation(-3.200000F, 9.500000F, -2.300000F, 0.000000F, 0.000000F, 0.000000F));
        var b_mask = head.addOrReplaceChild("b_mask", CubeListBuilder.create().texOffs(64, 32).addBox(-4.300000F, -3.800000F, -0.600000F, 8.600000F, 7.600000F, 1.200000F).texOffs(0, 64).addBox(-3.200000F, -2.000000F, -1.000000F, 6.400000F, 2.200000F, 0.600000F).texOffs(96, 64).addBox(-2.400000F, -1.200000F, -1.200000F, 4.800000F, 0.600000F, 0.400000F).texOffs(64, 32).addBox(-2.600000F, 2.800000F, -0.900000F, 5.200000F, 1.800000F, 1.400000F).texOffs(64, 96).addBox(-4.700000F, -2.400000F, 0.400000F, 9.400000F, 1.200000F, 8.400000F), PartPose.offsetAndRotation(0.000000F, -3.600000F, -4.600000F, 0.000000F, 0.000000F, 0.000000F));
        var b_pack = body.addOrReplaceChild("b_pack", CubeListBuilder.create().texOffs(64, 0).addBox(-3.300000F, -3.500000F, -1.600000F, 6.600000F, 7.000000F, 3.200000F).texOffs(64, 64).addBox(-3.000000F, -1.000000F, 1.600000F, 6.000000F, 1.000000F, 0.300000F).texOffs(96, 64).addBox(-0.700000F, 1.000000F, 1.600000F, 1.400000F, 1.400000F, 0.400000F).texOffs(0, 64).addBox(-3.000000F, -5.000000F, -0.800000F, 1.600000F, 2.000000F, 1.600000F).texOffs(0, 64).addBox(1.400000F, -5.000000F, -0.800000F, 1.600000F, 2.000000F, 1.600000F), PartPose.offsetAndRotation(0.000000F, 5.000000F, 3.700000F, 0.000000F, 0.000000F, 0.000000F));
        var b_pad0 = right_arm.addOrReplaceChild("b_pad0", CubeListBuilder.create().texOffs(64, 0).addBox(-2.500000F, -1.200000F, -2.700000F, 5.000000F, 2.400000F, 5.400000F).texOffs(64, 64).addBox(-2.600000F, 0.400000F, -2.800000F, 5.200000F, 0.700000F, 5.600000F), PartPose.offsetAndRotation(-1.300000F, -2.000000F, 0.000000F, 0.000000F, 0.000000F, -0.150000F));
        var b_fist0 = right_arm.addOrReplaceChild("b_fist0", CubeListBuilder.create().texOffs(64, 0).addBox(-2.800000F, -2.500000F, -2.900000F, 5.600000F, 5.000000F, 5.800000F).texOffs(0, 64).addBox(-3.000000F, -2.900000F, -3.000000F, 6.000000F, 1.000000F, 6.000000F).texOffs(64, 64).addBox(-2.900000F, 0.200000F, -3.000000F, 5.800000F, 0.800000F, 6.000000F).texOffs(0, 64).addBox(-2.300000F, 2.400000F, -2.300000F, 4.600000F, 1.400000F, 1.200000F).texOffs(0, 64).addBox(-2.300000F, 2.400000F, -0.600000F, 4.600000F, 1.400000F, 1.200000F).texOffs(0, 64).addBox(-2.300000F, 2.400000F, 1.100000F, 4.600000F, 1.400000F, 1.200000F).texOffs(0, 64).addBox(-2.900000F, -7.600000F, -2.000000F, 1.000000F, 5.400000F, 1.000000F).texOffs(0, 64).addBox(-2.900000F, -7.600000F, 1.000000F, 1.000000F, 5.400000F, 1.000000F).texOffs(96, 64).addBox(-3.150000F, -1.200000F, -0.600000F, 0.500000F, 1.200000F, 1.200000F), PartPose.offsetAndRotation(-1.000000F, 8.600000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var b_pad1 = left_arm.addOrReplaceChild("b_pad1", CubeListBuilder.create().texOffs(64, 0).addBox(-2.500000F, -1.200000F, -2.700000F, 5.000000F, 2.400000F, 5.400000F).texOffs(64, 64).addBox(-2.600000F, 0.400000F, -2.800000F, 5.200000F, 0.700000F, 5.600000F), PartPose.offsetAndRotation(1.300000F, -2.000000F, 0.000000F, 0.000000F, 0.000000F, 0.150000F));
        var b_fist1 = left_arm.addOrReplaceChild("b_fist1", CubeListBuilder.create().texOffs(64, 0).addBox(-2.800000F, -2.500000F, -2.900000F, 5.600000F, 5.000000F, 5.800000F).texOffs(0, 64).addBox(-3.000000F, -2.900000F, -3.000000F, 6.000000F, 1.000000F, 6.000000F).texOffs(64, 64).addBox(-2.900000F, 0.200000F, -3.000000F, 5.800000F, 0.800000F, 6.000000F).texOffs(0, 64).addBox(-2.300000F, 2.400000F, -2.300000F, 4.600000F, 1.400000F, 1.200000F).texOffs(0, 64).addBox(-2.300000F, 2.400000F, -0.600000F, 4.600000F, 1.400000F, 1.200000F).texOffs(0, 64).addBox(-2.300000F, 2.400000F, 1.100000F, 4.600000F, 1.400000F, 1.200000F).texOffs(0, 64).addBox(1.900000F, -7.600000F, -2.000000F, 1.000000F, 5.400000F, 1.000000F).texOffs(0, 64).addBox(1.900000F, -7.600000F, 1.000000F, 1.000000F, 5.400000F, 1.000000F).texOffs(96, 64).addBox(2.650000F, -1.200000F, -0.600000F, 0.500000F, 1.200000F, 1.200000F), PartPose.offsetAndRotation(1.000000F, 8.600000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var g_helm = head.addOrReplaceChild("g_helm", CubeListBuilder.create().texOffs(64, 0).addBox(-4.500000F, -1.100000F, -4.500000F, 9.000000F, 2.200000F, 9.000000F).texOffs(64, 0).addBox(-4.700000F, 0.800000F, -0.600000F, 9.400000F, 3.600000F, 5.400000F).texOffs(0, 64).addBox(-3.000000F, 1.000000F, -5.000000F, 0.800000F, 6.200000F, 0.600000F).texOffs(0, 64).addBox(-0.400000F, 1.000000F, -5.000000F, 0.800000F, 6.200000F, 0.600000F).texOffs(0, 64).addBox(2.200000F, 1.000000F, -5.000000F, 0.800000F, 6.200000F, 0.600000F).texOffs(0, 64).addBox(-3.800000F, 6.400000F, -5.100000F, 7.600000F, 0.800000F, 0.700000F), PartPose.offsetAndRotation(0.000000F, -7.800000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var g_vest = body.addOrReplaceChild("g_vest", CubeListBuilder.create().texOffs(64, 96).addBox(-4.500000F, -2.500000F, -2.600000F, 9.000000F, 5.000000F, 5.200000F), PartPose.offsetAndRotation(0.000000F, 4.500000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F));
        var g_plate = body.addOrReplaceChild("g_plate", CubeListBuilder.create().texOffs(64, 0).addBox(-3.000000F, -2.300000F, -0.400000F, 6.000000F, 4.600000F, 0.800000F), PartPose.offsetAndRotation(0.000000F, 4.400000F, -2.800000F, 0.000000F, 0.000000F, 0.000000F));
        var g_shield = left_arm.addOrReplaceChild("g_shield", CubeListBuilder.create().texOffs(64, 0).addBox(0.000000F, -8.000000F, -5.000000F, 1.000000F, 17.000000F, 10.000000F).texOffs(64, 64).addBox(0.900000F, -5.000000F, -4.000000F, 0.500000F, 5.000000F, 8.000000F).texOffs(0, 64).addBox(-0.300000F, -8.300000F, -5.300000F, 1.700000F, 17.600000F, 1.000000F).texOffs(0, 64).addBox(-0.300000F, -8.300000F, 4.300000F, 1.700000F, 17.600000F, 1.000000F).texOffs(96, 64).addBox(1.000000F, 4.000000F, -0.800000F, 0.600000F, 1.600000F, 1.600000F), PartPose.offsetAndRotation(3.600000F, 5.000000F, -0.600000F, 0.000000F, 0.000000F, 0.000000F));
        var g_pad = right_arm.addOrReplaceChild("g_pad", CubeListBuilder.create().texOffs(64, 0).addBox(-2.500000F, -1.000000F, -2.700000F, 5.000000F, 2.000000F, 5.400000F), PartPose.offsetAndRotation(-1.200000F, -2.200000F, 0.000000F, 0.000000F, 0.000000F, -0.150000F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
