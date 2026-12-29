package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.client.GlowMask;
import com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedFrameEntity;
import com.bryanamaya.tecnocinetico.entity.corrupted.NailEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Armazón de Lote: modelo propio de huesos y servos (tools/lote_frame_gen.py); roto, solo el torso junto al suelo. */
public class CorruptedFrameRenderer extends MobRenderer<CorruptedFrameEntity, CorruptedFrameRenderer.Model> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "corrupted_frame"), "main");
    private static final ResourceLocation TEXTURE = SwarmWaspRenderer.tex("remodel/corrupted/armature");
    private static final RenderType GLOW = GlowMask.eyes(SwarmWaspRenderer.tex("remodel/corrupted/armature_glow"));

    public CorruptedFrameRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(LAYER)), 0.4F);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, CorruptedFrameEntity e, float limbSwing, float limbSwingAmount,
                               float partialTick, float age, float headYaw, float headPitch) {
                if (!e.isInvisible()) {
                    GlowMask.render(getParentModel(), GLOW, pose, buffers, 1.0F, 1.0F, 1.0F, 1.0F);
                }
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(CorruptedFrameEntity e) {
        return TEXTURE;
    }

    public static class Model extends HumanoidModel<CorruptedFrameEntity> {
        private final ModelPart nailer;

        public Model(ModelPart root) {
            super(root);
            this.nailer = rightArm.getChild("nailer");
        }

        @Override
        public void setupAnim(CorruptedFrameEntity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            float recoil = attackTime;
            attackTime = 0;                                                      // sin manotazo: el disparo es el retroceso
            super.setupAnim(e, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            attackTime = recoil;
            boolean broken = e.isBroken();
            rightLeg.visible = leftLeg.visible = !broken;
            if (e.isAggressive() || broken) {
                rightArm.xRot = -Mth.HALF_PI + head.xRot;
                rightArm.yRot = -0.05F + head.yRot;
                rightArm.zRot = 0;
            }
            nailer.y = nailer.getInitialPose().y - 1.6F * Mth.sin(recoil * Mth.PI);
            if (broken) {
                for (ModelPart p : new ModelPart[]{head, hat, body, rightArm, leftArm}) {
                    p.y += 12.3F;
                }
                body.xRot = 0.2F;
                leftArm.xRot = -0.7F + Mth.cos(limbSwing * 1.2F) * 0.6F * limbSwingAmount;   // se arrastra con el otro brazo
                leftArm.zRot = -0.45F;
            }
        }
    }

    /** Clavo en vuelo. */
    public static class Nail extends ArrowRenderer<NailEntity> {
        private static final ResourceLocation NAIL = SwarmWaspRenderer.tex("remodel/nail");

        public Nail(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(NailEntity e) {
            return NAIL;
        }
    }
}
