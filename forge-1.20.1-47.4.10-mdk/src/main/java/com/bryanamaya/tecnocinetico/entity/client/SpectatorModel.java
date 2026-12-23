package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * El Espectador: núcleo de grafito con una lente roja grande al frente, dos brazos con rotores que giran y una antena
 * con piloto rojo. El cuerpo se inclina hacia el jugador (cabeceo) y se mece un poco. Textura 32x32 de
 * tools/capataz_gen.py (mapa UV allí).
 */
public class SpectatorModel extends HierarchicalModel<SpectatorEntity> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "capataz_spectator"), "main");

    private final ModelPart root, body, rotorLeft, rotorRight;

    public SpectatorModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        rotorLeft = body.getChild("rotor_left");
        rotorRight = body.getChild("rotor_right");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -3.0F, 6, 5, 6)
                        .texOffs(0, 11).addBox(-2.0F, -3.5F, -2.0F, 4, 1, 4)
                        .texOffs(0, 11).addBox(-2.0F, 2.5F, -2.0F, 4, 1, 4)
                        .texOffs(16, 11).addBox(-2.0F, -2.0F, -4.0F, 4, 4, 1)
                        .texOffs(26, 11).addBox(-1.0F, -1.0F, -4.6F, 2, 2, 1)
                        .texOffs(24, 16).addBox(-0.5F, -6.5F, 1.0F, 1, 3, 1),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        body.addOrReplaceChild("arm_left", CubeListBuilder.create().texOffs(0, 16).addBox(0.0F, -0.5F, -0.5F, 3, 1, 1),
                PartPose.offset(3.0F, -1.0F, 0.0F));
        body.addOrReplaceChild("arm_right", CubeListBuilder.create().mirror().texOffs(0, 16).addBox(-3.0F, -0.5F, -0.5F, 3, 1, 1),
                PartPose.offset(-3.0F, -1.0F, 0.0F));
        body.addOrReplaceChild("rotor_left", CubeListBuilder.create().texOffs(8, 16).addBox(-2.0F, 0.0F, -2.0F, 4, 0, 4),
                PartPose.offset(6.0F, -1.6F, 0.0F));
        body.addOrReplaceChild("rotor_right", CubeListBuilder.create().texOffs(8, 16).addBox(-2.0F, 0.0F, -2.0F, 4, 0, 4),
                PartPose.offset(-6.0F, -1.6F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SpectatorEntity e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        body.xRot = headPitch * Mth.DEG_TO_RAD;
        body.zRot = Mth.sin(age * 0.08F) * 0.06F;
        body.y = 18.0F + Mth.sin(age * 0.11F) * 0.5F;
        rotorLeft.yRot = age * 1.1F;
        rotorRight.yRot = -age * 1.1F;
    }
}
