package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.ExoClass;
import com.bryanamaya.tecnocinetico.gear.ExoFrameItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Exoesqueleto en los brazos en primera persona: codo, barra y antebrazo del marco puesto (sin hombreras). Vale para
 * las armas y herramientas del mod (client/fp), la mano vacía y los mapas: todos dibujan el brazo con
 * {@link PlayerRenderer#renderRightHand} / renderLeftHand, que lanzan {@link RenderArmEvent}. Con pechera no se ve,
 * igual que en tercera persona ({@link GearLayer}).
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class ExoArmsClient {

    private static boolean drawing;                                           // el brazo que dibujamos nosotros vuelve a lanzar el evento

    private ExoArmsClient() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderArm(RenderArmEvent event) {
        var player = event.getPlayer();
        ItemStack frame = ExoClass.frame(player);
        if (drawing || !(frame.getItem() instanceof ExoFrameItem) || GearLayer.armored(player, EquipmentSlot.CHEST)
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        String id = GearLayer.frameId(frame);
        HumanoidModel<LivingEntity> model = Armor3DModels.get("exo_frame_" + id, EquipmentSlot.LEGS);
        if (model == null) {
            return;
        }
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        var pose = event.getPoseStack();
        var buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        event.setCanceled(true);
        drawing = true;
        try {                                                                 // primero el brazo: deja su postura en el modelo
            if (right) {
                renderer.renderRightHand(pose, buffers, light, player);
            } else {
                renderer.renderLeftHand(pose, buffers, light, player);
            }
        } finally {
            drawing = false;
        }
        ModelPart arm = right ? model.rightArm : model.leftArm;
        arm.copyFrom(right ? renderer.getModel().rightArm : renderer.getModel().leftArm);
        if ("slim".equals(player.getModelName())) {
            arm.xScale *= 0.8F;
        }
        arm.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(GearLayer.frameTexture(id, ""))), light, OverlayTexture.NO_OVERLAY);
    }
}
