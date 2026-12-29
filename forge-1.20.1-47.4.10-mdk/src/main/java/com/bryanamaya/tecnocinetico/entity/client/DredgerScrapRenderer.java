package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.entity.boss.DredgerScrapEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** Trozo de casco oxidado que gira mientras cae (la misma plancha que se ve en las ruinas). */
public class DredgerScrapRenderer extends EntityRenderer<DredgerScrapEntity> {

    public DredgerScrapRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(DredgerScrapEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + partial + e.getId() * 7;
        pose.pushPose();
        pose.translate(0, 0.45, 0);
        pose.mulPose(Axis.YP.rotationDegrees(age * 7));
        pose.mulPose(Axis.XP.rotationDegrees(age * 11));
        pose.scale(1.1F, 1.1F, 1.1F);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(ModWorldBlocks.RUSTED_METAL_SHEET.get().defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DredgerScrapEntity e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
