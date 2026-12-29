package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;

/** Tanque de Oxígeno puesto: "tank" en la espalda (hueso del torso) y "mouth", la boquilla (hueso de la cabeza). GENERADO por tools/oxygen_tank_gen.py. */
public final class OxygenTankModel {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "oxygen_tank"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/oxygen_tank.png");

    private OxygenTankModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("tank", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3F, 1F, 2F, 6, 8, 1)
                .texOffs(16, 0).addBox(-3.6F, 0.5F, 3F, 3, 9, 3)
                .texOffs(16, 0).addBox(0.6F, 0.5F, 3F, 3, 9, 3)
                .texOffs(30, 0).addBox(-3.1F, -0.5F, 3.5F, 2, 1, 2)
                .texOffs(30, 0).addBox(1.1F, -0.5F, 3.5F, 2, 1, 2)
                .texOffs(30, 4).addBox(-3.1F, 9.5F, 3.5F, 2, 1, 2)
                .texOffs(30, 4).addBox(1.1F, 9.5F, 3.5F, 2, 1, 2)
                .texOffs(40, 0).addBox(-2.5F, -1.5F, 4F, 5, 1, 1)
                .texOffs(40, 4).addBox(-1F, -2F, 5F, 2, 2, 1)
                .texOffs(30, 10).addBox(-4F, 2.5F, 2.7F, 8, 1, 4)
                .texOffs(30, 10).addBox(-4F, 6.5F, 2.7F, 8, 1, 4),
                PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("mouth", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-1.5F, -3F, -6F, 3, 2, 2)
                .texOffs(12, 16).addBox(-1F, -3F, -7F, 2, 2, 1)
                .texOffs(0, 21).addBox(-5.55F, -2.5F, -5.55F, 4, 1, 1)
                .texOffs(0, 21).addBox(1.55F, -2.5F, -5.55F, 4, 1, 1)
                .texOffs(20, 16).addBox(-5.55F, -2.5F, -4.55F, 1, 1, 9)
                .texOffs(20, 16).addBox(4.55F, -2.5F, -4.55F, 1, 1, 9)
                .texOffs(0, 24).addBox(-5.55F, -2.5F, 4.45F, 4, 1, 1)
                .texOffs(0, 24).addBox(1.55F, -2.5F, 4.45F, 4, 1, 1),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }
}
