package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.bastion.BastionMerchantEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Comerciante del Bastión: aldeano (modelo y piel vanilla) con la ropa del oficio vanilla más parecido y el pañuelo
 * verde de los Bastiones encima (textures/entity/bastion/scarf.png, de tools/bastion_gen.py).
 */
public class BastionMerchantRenderer extends MobRenderer<BastionMerchantEntity, VillagerModel<BastionMerchantEntity>> {

    private static final ResourceLocation SKIN = ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");
    private static final ResourceLocation TYPE = ResourceLocation.withDefaultNamespace("textures/entity/villager/type/plains.png");
    private static final ResourceLocation SCARF = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/bastion/scarf.png");

    public BastionMerchantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new VillagerModel<>(ctx.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        addLayer(new CustomHeadLayer<>(this, ctx.getModelSet(), ctx.getItemInHandRenderer()));
        addLayer(new Overlay(this, e -> TYPE));
        addLayer(new Overlay(this, e -> ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/" + profession(e) + ".png")));
        addLayer(new Overlay(this, e -> SCARF));
        addLayer(new CrossedArmsItemLayer<>(this, ctx.getItemInHandRenderer()));
    }

    private static String profession(BastionMerchantEntity e) {
        return switch (e.getRole()) {
            case ARMORER -> "weaponsmith";
            case ENGINEER -> "toolsmith";
            case MEDIC -> "cleric";
            case CARTOGRAPHER -> "cartographer";
        };
    }

    @Override
    public ResourceLocation getTextureLocation(BastionMerchantEntity e) {
        return SKIN;
    }

    @Override
    protected void scale(BastionMerchantEntity e, PoseStack pose, float pt) {
        pose.scale(0.9375F, 0.9375F, 0.9375F);
    }

    private static class Overlay extends RenderLayer<BastionMerchantEntity, VillagerModel<BastionMerchantEntity>> {
        private final java.util.function.Function<BastionMerchantEntity, ResourceLocation> tex;

        Overlay(RenderLayerParent<BastionMerchantEntity, VillagerModel<BastionMerchantEntity>> parent,
                java.util.function.Function<BastionMerchantEntity, ResourceLocation> tex) {
            super(parent);
            this.tex = tex;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buf, int light, BastionMerchantEntity e, float limb, float limbAmount,
                           float pt, float age, float yaw, float pitch) {
            if (e.isInvisible()) {
                return;
            }
            getParentModel().renderToBuffer(pose, buf.getBuffer(RenderType.entityCutoutNoCull(tex.apply(e))), light,
                    LivingEntityRenderer.getOverlayCoords(e, 0.0F), 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
