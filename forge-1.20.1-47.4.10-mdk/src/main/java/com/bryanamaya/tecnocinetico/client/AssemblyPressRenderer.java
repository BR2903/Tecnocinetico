package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.block.custom.KineticAssemblyPressBlock;
import com.bryanamaya.tecnocinetico.block.entity.KineticAssemblyPressBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Prensa de Ensamblaje manual: los materiales cargados se ven tumbados ARRIBA del bloque, donde se golpea con el
 * martillo (la caja superior del modelo, y = 16), uno al lado del otro.
 */
public class AssemblyPressRenderer implements BlockEntityRenderer<KineticAssemblyPressBlockEntity> {

    /** Cara de arriba de la caja superior (16/16; ocupa x 1..15, z 5..16 del modelo) y centro de esa cara. */
    private static final double TOP = 1.0, ROW_Z = 10.5 / 16.0;
    private static final double[] SLOT_X = {4.3 / 16.0, 8.0 / 16.0, 11.7 / 16.0};

    public AssemblyPressRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(KineticAssemblyPressBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var level = be.getLevel();
        if (level == null) {
            return;
        }
        var mc = Minecraft.getInstance();
        var inv = be.getItemHandler();
        // el modelo del bloque gira con su orientación (estado facing, como en el blockstate)
        float yaw = switch (be.getBlockState().getValue(KineticAssemblyPressBlock.FACING)) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        for (int i = 0; i < KineticAssemblyPressBlockEntity.SLOTS; i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.translate(SLOT_X[i] - 0.5, TOP + 0.01 + i * 0.002, ROW_Z - 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.mulPose(Axis.ZP.rotationDegrees(i * 25 - 25));
            pose.scale(0.36F, 0.36F, 0.36F);
            mc.getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, (int) be.getBlockPos().asLong() + i);
            pose.popPose();
        }
    }
}
