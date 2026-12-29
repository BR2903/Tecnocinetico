package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.client.fp.FpDraw;
import com.bryanamaya.tecnocinetico.entity.custom.HarpoonEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** El virote en vuelo es la misma pieza 3D que se ve cargada en el arma (punta hacia -Z del modelo). */
public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {

    private static final ResourceLocation BOLT = FpDraw.part("harpoon_gun_bolt");

    private static float cableLength;
    private static long cableTick = -100;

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
        if (e.cabled() && e.getOwner() instanceof Player owner) {
            cable(e, owner, pt, pose, buffers, light);
        }
        super.render(e, yaw, pt, pose, buffers, light);
    }

    @Override
    public boolean shouldRender(HarpoonEntity e, Frustum frustum, double x, double y, double z) {
        return e.cabled() || super.shouldRender(e, frustum, x, y, z);            // el cable se ve aunque el virote no
    }

    /** Cable del Carrete de Arrastre, del virote a la boca del arma: cinta fina que mira a la cámara; flojo en vuelo, tenso al tirar. */
    private void cable(HarpoonEntity e, Player owner, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 at = e.getPosition(pt), muzzle = owner == mc.player ? ClientWeaponEffects.capturedMuzzle(ModItems.HARPOON_GUN.get()) : null;
        if (muzzle == null) {
            muzzle = WeaponEffects.muzzle(owner, owner.getMainHandItem(), false).subtract(owner.position()).add(owner.getPosition(pt));
        }
        Vec3 rope = muzzle.subtract(at), eye = entityRenderDispatcher.camera.getPosition().subtract(at);
        double length = rope.length();
        if (length < 0.1) {
            return;
        }
        if (owner == mc.player) {
            cableLength = (float) length;
            cableTick = owner.level().getGameTime();
        }
        double sag = e.hooked() != null ? 0 : Math.min(0.6, length * 0.03);
        VertexConsumer vc = buffers.getBuffer(RenderType.leash());
        var m = pose.last().pose();
        int steps = 16;
        for (int i = 0; i <= steps; i++) {
            double f = i / (double) steps;
            Vec3 p = rope.scale(f).add(0, -4 * sag * f * (1 - f), 0);
            Vec3 side = rope.cross(eye.subtract(p)).normalize().scale(Math.min(0.018, 0.004 + eye.distanceTo(p) * 0.006));
            float c = i % 2 == 0 ? 0.30F : 0.22F;                                  // trenzado
            vc.vertex(m, (float) (p.x + side.x), (float) (p.y + side.y), (float) (p.z + side.z)).color(c, c, c * 1.05F, 1).uv2(light).endVertex();
            vc.vertex(m, (float) (p.x - side.x), (float) (p.y - side.y), (float) (p.z - side.z)).color(c, c, c * 1.05F, 1).uv2(light).endVertex();
        }
    }

    /** Largo del cable del jugador local, o -1 si no hay: gira el tambor del arma en primera persona. */
    public static float localCable() {
        var level = Minecraft.getInstance().level;
        return level != null && Math.abs(level.getGameTime() - cableTick) <= 2 ? cableLength : -1;
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
