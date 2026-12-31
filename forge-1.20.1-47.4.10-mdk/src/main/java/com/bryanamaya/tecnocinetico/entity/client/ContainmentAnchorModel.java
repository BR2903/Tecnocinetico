package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.boss.ContainmentAnchorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Ancla de contención del Supresor. Generado por tools/suppressor_gen.py (no editar a mano). */
public class ContainmentAnchorModel extends EntityModel<ContainmentAnchorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "containment_anchor"), "main");
    private final ModelPart root, wheel, red, cyan;
    private final ModelPart[] turns = new ModelPart[3];

    public ContainmentAnchorModel(ModelPart root) {
        this.root = root;
        wheel = root.getChild("post").getChild("wheel");
        red = root.getChild("post").getChild("lamp_red");
        cyan = root.getChild("post").getChild("lamp_cyan");
        turns[0] = root.getChild("post").getChild("turn_0");
        turns[1] = root.getChild("post").getChild("turn_1");
        turns[2] = root.getChild("post").getChild("turn_2");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> p = new HashMap<>();
        p.put("root", mesh.getRoot());
        parts0(p);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void parts0(Map<String, PartDefinition> p) {
        p.put("post", p.get("root").addOrReplaceChild("post", CubeListBuilder.create().texOffs(0, 0).addBox(-8.000000F, 21.000000F, -8.000000F, 16.000000F, 3.000000F, 16.000000F, new CubeDeformation(-0.000180F)).texOffs(103, 0).addBox(-6.600000F, 20.000000F, -6.600000F, 1.600000F, 1.400000F, 1.600000F, new CubeDeformation(-0.000360F)).texOffs(103, 0).addBox(-6.600000F, 20.000000F, 5.000000F, 1.600000F, 1.400000F, 1.600000F, new CubeDeformation(-0.000540F)).texOffs(103, 0).addBox(5.000000F, 20.000000F, -6.600000F, 1.600000F, 1.400000F, 1.600000F, new CubeDeformation(-0.000720F)).texOffs(103, 0).addBox(5.000000F, 20.000000F, 5.000000F, 1.600000F, 1.400000F, 1.600000F, new CubeDeformation(-0.000900F)).texOffs(65, 0).addBox(-4.600000F, 3.000000F, -4.600000F, 9.200000F, 18.200000F, 9.200000F, new CubeDeformation(-0.001080F)).texOffs(0, 38).addBox(-5.200000F, 16.000000F, -5.200000F, 10.400000F, 2.000000F, 10.400000F, new CubeDeformation(-0.001260F)).texOffs(0, 38).addBox(-5.200000F, 4.400000F, -5.200000F, 10.400000F, 2.000000F, 10.400000F, new CubeDeformation(-0.001440F)).texOffs(0, 20).addBox(-6.000000F, -1.000000F, -6.000000F, 12.000000F, 4.200000F, 12.000000F, new CubeDeformation(-0.001620F)).texOffs(71, 43).addBox(-2.000000F, -11.000000F, -2.000000F, 4.000000F, 10.200000F, 4.000000F, new CubeDeformation(-0.001800F)).texOffs(49, 29).addBox(-5.400000F, -13.000000F, -5.400000F, 10.800000F, 2.200000F, 10.800000F, new CubeDeformation(-0.001980F)).texOffs(71, 43).addBox(-3.900000F, 0.200000F, -6.700000F, 2.400000F, 2.000000F, 0.900000F, new CubeDeformation(-0.002160F)).texOffs(71, 43).addBox(-1.200000F, 0.200000F, -6.700000F, 2.400000F, 2.000000F, 0.900000F, new CubeDeformation(-0.002340F)).texOffs(71, 43).addBox(1.500000F, 0.200000F, -6.700000F, 2.400000F, 2.000000F, 0.900000F, new CubeDeformation(-0.002520F)), PartPose.offsetAndRotation(0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("x1", p.get("post").addOrReplaceChild("x1", CubeListBuilder.create().texOffs(103, 0).addBox(-0.550000F, -0.200000F, -0.550000F, 1.100000F, 10.800000F, 1.100000F, new CubeDeformation(-0.002700F)), PartPose.offsetAndRotation(-4.400000F, -11.000000F, -4.400000F, 0.000000F, 0.000000F, -0.000000F)));
        p.put("x2", p.get("post").addOrReplaceChild("x2", CubeListBuilder.create().texOffs(103, 0).addBox(-0.550000F, -0.200000F, -0.550000F, 1.100000F, 10.800000F, 1.100000F, new CubeDeformation(-0.002880F)), PartPose.offsetAndRotation(-4.400000F, -11.000000F, 4.400000F, 0.000000F, 0.000000F, -0.000000F)));
        p.put("x3", p.get("post").addOrReplaceChild("x3", CubeListBuilder.create().texOffs(103, 0).addBox(-0.550000F, -0.200000F, -0.550000F, 1.100000F, 10.800000F, 1.100000F, new CubeDeformation(-0.003060F)), PartPose.offsetAndRotation(4.400000F, -11.000000F, -4.400000F, 0.000000F, 0.000000F, -0.000000F)));
        p.put("x4", p.get("post").addOrReplaceChild("x4", CubeListBuilder.create().texOffs(103, 0).addBox(-0.550000F, -0.200000F, -0.550000F, 1.100000F, 10.800000F, 1.100000F, new CubeDeformation(-0.003240F)), PartPose.offsetAndRotation(4.400000F, -11.000000F, 4.400000F, 0.000000F, 0.000000F, -0.000000F)));
        p.put("x5", p.get("post").addOrReplaceChild("x5", CubeListBuilder.create().texOffs(103, 0).addBox(-0.800000F, -0.200000F, -0.800000F, 1.600000F, 3.800000F, 1.600000F, new CubeDeformation(-0.003420F)), PartPose.offsetAndRotation(0.000000F, -16.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("x6", p.get("post").addOrReplaceChild("x6", CubeListBuilder.create().texOffs(103, 13).addBox(-0.850000F, -0.200000F, -0.850000F, 1.700000F, 6.528621F, 1.700000F, new CubeDeformation(-0.003600F)), PartPose.offsetAndRotation(-4.600000F, 8.000000F, 0.000000F, 0.163902F, 0.000000F, 0.597177F)));
        p.put("x7", p.get("post").addOrReplaceChild("x7", CubeListBuilder.create().texOffs(103, 13).addBox(-0.850000F, -0.200000F, -0.850000F, 1.700000F, 8.918216F, 1.700000F, new CubeDeformation(-0.003780F)), PartPose.offsetAndRotation(-8.000000F, 13.000000F, 1.000000F, 0.117667F, 0.000000F, -0.118490F)));
        p.put("x8", p.get("post").addOrReplaceChild("x8", CubeListBuilder.create().texOffs(103, 13).addBox(-0.850000F, -0.200000F, -0.850000F, 1.700000F, 7.368501F, 1.700000F, new CubeDeformation(-0.003960F)), PartPose.offsetAndRotation(4.600000F, 8.000000F, 0.000000F, -0.144000F, 0.000000F, -0.515549F)));
        p.put("x9", p.get("post").addOrReplaceChild("x9", CubeListBuilder.create().texOffs(103, 13).addBox(-0.850000F, -0.200000F, -0.850000F, 1.700000F, 7.963068F, 1.700000F, new CubeDeformation(-0.004140F)), PartPose.offsetAndRotation(8.000000F, 14.000000F, -1.000000F, -0.132610F, 0.000000F, 0.160763F)));
        p.put("lamp_red", p.get("post").addOrReplaceChild("lamp_red", CubeListBuilder.create().texOffs(94, 29).addBox(-3.300000F, -9.800000F, -3.300000F, 6.600000F, 7.800000F, 6.600000F, new CubeDeformation(-0.004320F)), PartPose.offsetAndRotation(0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("lamp_cyan", p.get("post").addOrReplaceChild("lamp_cyan", CubeListBuilder.create().texOffs(43, 43).addBox(-3.300000F, -9.800000F, -3.300000F, 6.600000F, 7.800000F, 6.600000F, new CubeDeformation(-0.004500F)), PartPose.offsetAndRotation(0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("turn_0", p.get("post").addOrReplaceChild("turn_0", CubeListBuilder.create().texOffs(43, 43).addBox(-3.400000F, 0.600000F, -7.000000F, 1.400000F, 1.200000F, 0.800000F, new CubeDeformation(-0.004680F)), PartPose.offsetAndRotation(0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("turn_1", p.get("post").addOrReplaceChild("turn_1", CubeListBuilder.create().texOffs(43, 43).addBox(-0.700000F, 0.600000F, -7.000000F, 1.400000F, 1.200000F, 0.800000F, new CubeDeformation(-0.004860F)), PartPose.offsetAndRotation(0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("turn_2", p.get("post").addOrReplaceChild("turn_2", CubeListBuilder.create().texOffs(43, 43).addBox(2.000000F, 0.600000F, -7.000000F, 1.400000F, 1.200000F, 0.800000F, new CubeDeformation(-0.005040F)), PartPose.offsetAndRotation(0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("wheel", p.get("post").addOrReplaceChild("wheel", CubeListBuilder.create().texOffs(49, 20).addBox(-1.500000F, -1.500000F, -1.200000F, 3.000000F, 3.000000F, 3.400000F, new CubeDeformation(-0.005220F)), PartPose.offsetAndRotation(0.000000F, 11.000000F, -6.400000F, 0.000000F, 0.000000F, 0.000000F)));
        p.put("x10", p.get("wheel").addOrReplaceChild("x10", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.005400F)), PartPose.offsetAndRotation(4.434622F, 1.836880F, 0.000000F, 0.000000F, 0.000000F, 0.785398F)));
        p.put("x11", p.get("wheel").addOrReplaceChild("x11", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.005580F)), PartPose.offsetAndRotation(1.836880F, 4.434622F, 0.000000F, 0.000000F, 0.000000F, 1.570796F)));
        p.put("x12", p.get("wheel").addOrReplaceChild("x12", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.005760F)), PartPose.offsetAndRotation(-1.836880F, 4.434622F, 0.000000F, 0.000000F, 0.000000F, 2.356194F)));
        p.put("x13", p.get("wheel").addOrReplaceChild("x13", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.005940F)), PartPose.offsetAndRotation(-4.434622F, 1.836880F, 0.000000F, 0.000000F, 0.000000F, -3.141593F)));
        p.put("x14", p.get("wheel").addOrReplaceChild("x14", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.006120F)), PartPose.offsetAndRotation(-4.434622F, -1.836880F, 0.000000F, 0.000000F, 0.000000F, -2.356194F)));
        p.put("x15", p.get("wheel").addOrReplaceChild("x15", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.006300F)), PartPose.offsetAndRotation(-1.836880F, -4.434622F, 0.000000F, 0.000000F, 0.000000F, -1.570796F)));
        p.put("x16", p.get("wheel").addOrReplaceChild("x16", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.006480F)), PartPose.offsetAndRotation(1.836880F, -4.434622F, 0.000000F, 0.000000F, 0.000000F, -0.785398F)));
        p.put("x17", p.get("wheel").addOrReplaceChild("x17", CubeListBuilder.create().texOffs(103, 13).addBox(-0.600000F, -0.200000F, -0.600000F, 1.200000F, 4.073761F, 1.200000F, new CubeDeformation(-0.006660F)), PartPose.offsetAndRotation(4.434622F, -1.836880F, 0.000000F, 0.000000F, 0.000000F, -0.000000F)));
        p.put("x18", p.get("wheel").addOrReplaceChild("x18", CubeListBuilder.create().texOffs(103, 0).addBox(-0.450000F, -0.200000F, -0.450000F, 0.900000F, 3.800000F, 0.900000F, new CubeDeformation(-0.006840F)), PartPose.offsetAndRotation(1.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, -1.570796F)));
        p.put("x19", p.get("wheel").addOrReplaceChild("x19", CubeListBuilder.create().texOffs(103, 0).addBox(-0.450000F, -0.200000F, -0.450000F, 0.900000F, 3.800000F, 0.900000F, new CubeDeformation(-0.007020F)), PartPose.offsetAndRotation(0.000000F, 1.000000F, 0.000000F, 0.000000F, 0.000000F, -0.000000F)));
        p.put("x20", p.get("wheel").addOrReplaceChild("x20", CubeListBuilder.create().texOffs(103, 0).addBox(-0.450000F, -0.200000F, -0.450000F, 0.900000F, 3.800000F, 0.900000F, new CubeDeformation(-0.007200F)), PartPose.offsetAndRotation(-1.000000F, 0.000000F, 0.000000F, 0.000000F, 0.000000F, 1.570796F)));
        p.put("x21", p.get("wheel").addOrReplaceChild("x21", CubeListBuilder.create().texOffs(103, 0).addBox(-0.450000F, -0.200000F, -0.450000F, 0.900000F, 3.800000F, 0.900000F, new CubeDeformation(-0.007380F)), PartPose.offsetAndRotation(-0.000000F, -1.000000F, 0.000000F, 0.000000F, 0.000000F, 3.141593F)));
    }

    @Override
    public void setupAnim(ContainmentAnchorEntity e, float swing, float amount, float age, float yaw, float pitch) {
        int state = e.state();
        wheel.zRot = e.wheelAngle(age - e.tickCount);
        red.visible = state == ContainmentAnchorEntity.FEEDING || state == ContainmentAnchorEntity.PULSING;
        cyan.visible = state == ContainmentAnchorEntity.LINKED;
        for (int k = 0; k < turns.length; k++) {
            turns[k].visible = state == ContainmentAnchorEntity.LINKED || state == ContainmentAnchorEntity.PULSING && k < e.turns();
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float alpha) {
        root.render(pose, buffer, light, overlay, r, g, b, alpha);
    }
}
