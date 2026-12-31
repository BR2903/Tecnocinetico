package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** Maniquí de Práctica: saco de lona con diana sobre un armazón de palos, y el informe de daño encima. */
public class PracticeDummyRenderer extends HumanoidMobRenderer<PracticeDummyEntity, PracticeDummyRenderer.Model> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "practice_dummy"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/practice_dummy.png");

    public PracticeDummyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(LAYER)), 0.4F);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }

    /** Medidas y texturas: las mismas que tools/dummy_gen.py. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4)
                .texOffs(0, 32).addBox(-6, 23, -6, 12, 1, 12), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-2, -2, -1, 2, 12, 2), PartPose.offset(-5, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).addBox(0, -2, -1, 2, 12, 2), PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(48, 16).addBox(-1, 0, -1, 2, 11, 2), PartPose.offset(-1.9F, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(48, 16).addBox(-1, 0, -1, 2, 11, 2), PartPose.offset(1.9F, 12, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static class Model extends HumanoidModel<PracticeDummyEntity> {
        public Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(PracticeDummyEntity e, float swing, float amount, float age, float yaw, float pitch) {
            float shake = Math.max(0, e.hurtTime - (age - e.tickCount)) / 10F;
            head.xRot = -0.25F * shake;
            head.yRot = 0;
            head.zRot = 0.06F;                                                              // la cabeza cuelga un poco
            rightArm.zRot = 0.5F + 0.4F * shake;
            leftArm.zRot = -0.5F - 0.4F * shake;
        }
    }

    /** Se balancea sobre la base al recibir un golpe. */
    @Override
    protected void setupRotations(PracticeDummyEntity e, PoseStack pose, float age, float bodyYaw, float partial) {
        super.setupRotations(e, pose, age, bodyYaw, partial);
        float t = e.hurtTime - partial;
        if (t > 0) {
            pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 0.9F) * t * 1.1F));
        }
    }

    @Override
    public void render(PracticeDummyEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        List<Component> lines = new ArrayList<>();
        if (e.hits() > 0) {
            lines.add(e.raw() - e.last() > 0.05F
                    ? Component.translatable("hud.tecnocinetico.dummy.last_armor", number(e.last()), number(e.raw())).withStyle(ChatFormatting.GOLD)
                    : Component.translatable("hud.tecnocinetico.dummy.last", number(e.last())).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("hud.tecnocinetico.dummy.dps", number(e.dps()), number(e.total()), e.hits()));
            lines.add(Component.translatable("hud.tecnocinetico.dummy.from", e.from()).withStyle(ChatFormatting.GRAY));
        }
        if (!e.effects().getString().isEmpty()) {
            lines.add(Component.translatable("hud.tecnocinetico.dummy.effects", e.effects()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        for (int i = 0; i < lines.size(); i++) {
            pose.pushPose();
            pose.translate(0, 0.26 * (lines.size() - 1 - i), 0);
            renderNameTag(e, lines.get(i), pose, buffers, light);
            pose.popPose();
        }
    }

    private static String number(float v) {
        return v >= 100 ? String.valueOf(Math.round(v)) : String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    @Override
    public ResourceLocation getTextureLocation(PracticeDummyEntity e) {
        return TEXTURE;
    }
}
