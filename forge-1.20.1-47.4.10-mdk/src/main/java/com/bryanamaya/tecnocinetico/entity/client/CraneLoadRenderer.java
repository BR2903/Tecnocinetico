package com.bryanamaya.tecnocinetico.entity.client;

import com.bryanamaya.tecnocinetico.entity.boss.ContainmentRig;
import com.bryanamaya.tecnocinetico.entity.boss.CraneLoadEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/** La carga de la grúa: los mismos bloques que cuelgan fuera de la pelea, y la cadena hasta el carro. */
public class CraneLoadRenderer extends EntityRenderer<CraneLoadEntity> {

    private final BlockRenderDispatcher blocks;

    public CraneLoadRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        blocks = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(CraneLoadEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        double y = Mth.lerp(partial, e.yOld, e.getY());
        int around = LevelRenderer.getLightColor(e.level(), BlockPos.containing(e.getX(), y + ContainmentRig.LOAD_HEIGHT + 0.5, e.getZ()));
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        ContainmentRig.load().forEach((off, state) -> {
            pose.pushPose();
            pose.translate(off.getX(), off.getY(), off.getZ());
            blocks.renderSingleBlock(state, pose, buffers, around, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        });
        double top = e.ground() + ContainmentRig.TROLLEY - 1 - y;                              // del carro hacia abajo, hasta tocar la carga
        for (double c = top - 1; c > ContainmentRig.LOAD_HEIGHT - 1; c--) {
            pose.pushPose();
            pose.translate(0, c, 0);
            blocks.renderSingleBlock(Blocks.CHAIN.defaultBlockState(), pose, buffers, around, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(CraneLoadEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
