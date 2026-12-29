package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.client.fp.FpDraw;
import com.bryanamaya.tecnocinetico.entity.custom.HarpoonEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** El virote en vuelo es la misma pieza 3D que se ve cargada en el arma (punta hacia -Z del modelo). */
public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {

    private static final ResourceLocation BOLT = FpDraw.part("harpoon_gun_bolt");

    public HarpoonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HarpoonEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(pt, e.yRotO, e.getYRot()) + 180));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pt, e.xRotO, e.getXRot())));
        pose.translate(0, (8 - 12.8F) / 16F, (8 + 13.5F) / 16F);                // la punta, un poco por delante del centro de la entidad
        var mc = Minecraft.getInstance();
        mc.getItemRenderer().render(new ItemStack(ModItems.HARPOON_BOLT.get()),
                ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, mc.getModelManager().getModel(BOLT));
        pose.popPose();
        super.render(e, yaw, pt, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
