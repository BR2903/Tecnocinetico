package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.bandit.BanditChiefEntity;
import com.bryanamaya.tecnocinetico.entity.bandit.BanditEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Saqueadores y Cabecilla (un poco más grande): textura por aspecto en textures/entity/bandit/, armadura y arma en mano. */
public class BanditRenderer extends HumanoidMobRenderer<BanditEntity, BanditModel> {

    private static final Map<String, ResourceLocation> TEX = new HashMap<>();

    public BanditRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BanditModel(ctx.bakeLayer(BanditModel.LAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(BanditEntity e) {
        return TEX.computeIfAbsent(e.skinName(), n -> ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID,
                "textures/entity/bandit/" + n + ".png"));
    }

    @Override
    protected void scale(BanditEntity e, PoseStack pose, float partialTick) {
        if (e instanceof BanditChiefEntity) {
            pose.scale(1.12F, 1.12F, 1.12F);
        }
    }
}
