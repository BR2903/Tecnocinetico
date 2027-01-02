package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.ExoFrameItem;
import com.bryanamaya.tecnocinetico.gear.JetpackItem;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;

/**
 * Dibuja sobre el jugador los gadgets que lleva en el Equipo Táctico: visor en la cara, jetpack en la espalda
 * (con las piezas de su nivel) y propulsores en los tobillos. También el marco del exoesqueleto, distinto por clase y tier:
 * la armadura tapa la parte que cubre y la mochila se ve siempre (decisión del usuario). Las lentes y toberas brillan (capa _glow).
 * El equipo de otros jugadores llega con WornGadgetsPacket.
 */
public class GearLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/worn_gear.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/worn_gear_glow.png");

    private final WornGearModel model;
    private final ModelPart oxygenTank;

    public GearLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        this.model = new WornGearModel(models.bakeLayer(WornGearModel.LAYER));
        this.oxygenTank = models.bakeLayer(OxygenTankModel.LAYER);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        TacticalGear.of(player).ifPresent(gear -> {
            int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
            PlayerModel<AbstractClientPlayer> m = getParentModel();
            ItemStack face = gear.get(TacticalGear.FACE), back = gear.get(TacticalGear.BACK), feet = gear.get(TacticalGear.FEET);

            drawFrame(pose, buffers, player, gear.get(TacticalGear.FRAME), !back.isEmpty(), !feet.isEmpty(), light, overlay);

            // equipo de preparación del Nether
            if (face.is(ModItems.ASH_FILTER.get())) {
                draw(pose, buffers, m.head, com.bryanamaya.tecnocinetico.gear.NetherGadgetItem.level(face) >= 2 ? model.filter_mk2 : model.filter, light, overlay);
            }
            if (back.is(ModItems.THERMAL_COOLER.get())) {
                draw(pose, buffers, m.body, com.bryanamaya.tecnocinetico.gear.NetherGadgetItem.level(back) >= 2 ? model.cooler_mk2 : model.cooler, light, overlay);
            }
            if (feet.is(ModItems.ANCHOR_BOOTS.get())) {
                var boot = com.bryanamaya.tecnocinetico.gear.NetherGadgetItem.level(feet) >= 2 ? model.anchor_mk2 : model.anchor;
                draw(pose, buffers, m.rightLeg, boot, light, overlay);
                draw(pose, buffers, m.leftLeg, boot, light, overlay);
            }
            if (face.is(ModItems.NIGHT_VISION_VISOR.get())) {
                draw(pose, buffers, m.head, model.visor, light, overlay);
            }
            if (back.is(ModItems.OXYGEN_TANK.get())) {
                pose.pushPose();
                m.body.translateAndRotate(pose);
                oxygenTank.getChild("tank").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(OxygenTankModel.TEXTURE)), light, overlay);
                pose.popPose();
                if (!face.is(ModItems.ASH_FILTER.get())) {                                  // el filtro ya tapa la boca
                    pose.pushPose();
                    m.head.translateAndRotate(pose);
                    oxygenTank.getChild("mouth").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(OxygenTankModel.TEXTURE)), light, overlay);
                    pose.popPose();
                }
            }
            if (back.is(ModItems.JETPACK.get())) {
                int lvl = JetpackItem.level(back);
                draw(pose, buffers, m.body, model.jetpack, light, overlay);
                if (lvl >= 2) {
                    draw(pose, buffers, m.body, model.jetpackMk2, light, overlay);
                }
                if (lvl >= 3) {
                    draw(pose, buffers, m.body, model.jetpackMk3, light, overlay);
                }
            }
            // gadgets de muñeca: la izquierda en el brazo izquierdo y la derecha en el derecho (reloj o intrusor)
            boolean slim = "slim".equals(player.getModelName());
            for (int slot : new int[]{TacticalGear.WRIST, TacticalGear.WRIST_RIGHT}) {
                ItemStack w = gear.get(slot);
                boolean right = slot == TacticalGear.WRIST_RIGHT;
                ModelPart piece = w.is(ModItems.WRIST_MAP.get()) ? (right ? model.wristMapRight : model.wristMap)
                        : w.is(ModItems.NETWORK_INTRUDER.get()) ? (right ? model.intruderRight : model.intruder) : null;
                if (piece != null) {
                    piece.xScale = slim ? 0.8F : 1.0F;
                    piece.x = slim ? (right ? 0.2F : -0.2F) : 0.0F;
                    draw(pose, buffers, right ? m.rightArm : m.leftArm, piece, light, overlay);
                }
            }
            if (feet.is(ModItems.AQUA_PROPULSOR.get())) {
                draw(pose, buffers, m.rightLeg, model.propulsor, light, overlay);
                draw(pose, buffers, m.leftLeg, model.propulsor, light, overlay);
            }
        });
    }

    /**
     * Marco del exoesqueleto (modelos de tools/exo_frames_gen.py). Cada pieza de armadura oculta lo que tapa: pechera,
     * torso y brazos; pantalones, piernas; botas (o un gadget de pies), pies. La mochila solo se oculta con un gadget de
     * espalda o unos élitros. Las luces solo brillan si el marco tiene batería.
     */
    private void drawFrame(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, ItemStack frame,
                           boolean hideBack, boolean hideFeet, int light, int overlay) {
        if (!(frame.getItem() instanceof ExoFrameItem)) {
            return;
        }
        String id = frameId(frame);
        ResourceLocation tex = frameTexture(id, ""), glow = frameTexture(id, "_glow");
        hideBack |= player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ElytraItem;
        boolean chest = armored(player, EquipmentSlot.CHEST), legs = armored(player, EquipmentSlot.LEGS);
        hideFeet |= armored(player, EquipmentSlot.FEET);
        boolean lit = ExoFrameItem.energy(frame) > 0, slim = "slim".equals(player.getModelName());
        for (EquipmentSlot part : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.FEET}) {
            if (part == EquipmentSlot.HEAD && hideBack || part == EquipmentSlot.FEET && hideFeet
                    || part == EquipmentSlot.CHEST && chest && legs) {
                continue;
            }
            HumanoidModel<LivingEntity> m = Armor3DModels.get("exo_frame_" + id, part);
            if (m == null) {
                continue;
            }
            PlayerModel<AbstractClientPlayer> p = getParentModel();
            m.body.copyFrom(p.body);
            m.rightArm.copyFrom(p.rightArm);
            m.leftArm.copyFrom(p.leftArm);
            m.rightLeg.copyFrom(p.rightLeg);
            m.leftLeg.copyFrom(p.leftLeg);
            if (slim) {                                                                 // brazos de 3 px: pegado al brazo
                m.rightArm.xScale *= 0.8F;
                m.leftArm.xScale *= 0.8F;
            }
            if (part == EquipmentSlot.CHEST) {
                m.body.visible = m.rightArm.visible = m.leftArm.visible = !chest;
                m.rightLeg.visible = m.leftLeg.visible = !legs;
            }
            ModelPart[] bones = {m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
            for (ModelPart b : bones) {
                b.render(pose, vc, light, overlay);
            }
            if (lit) {
                vc = buffers.getBuffer(RenderType.eyes(glow));
                for (ModelPart b : bones) {
                    b.render(pose, vc, 15728880, overlay);
                }
            }
        }
    }

    static String frameId(ItemStack frame) {
        return ((ExoFrameItem) frame.getItem()).exoClass().id() + "_mk" + ExoFrameItem.lookTier(frame);
    }

    static ResourceLocation frameTexture(String id, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/entity/exo_frame/" + id + suffix + ".png");
    }

    static boolean armored(AbstractClientPlayer player, EquipmentSlot slot) {
        return player.getItemBySlot(slot).getItem() instanceof ArmorItem;
    }

    /**
     * Pieza enganchada a un hueso del jugador; después, la misma pieza con la textura luminosa a brillo máximo.
     * OJO: el VertexConsumer se pide de nuevo en cada pasada. Al pedir otro tipo de render, el anterior se cierra:
     * reutilizar uno viejo hacía que el jetpack y las botas se dibujaran con la textura luminosa (casi invisibles).
     */
    private static void draw(PoseStack pose, MultiBufferSource buffers, ModelPart bone, ModelPart part,
                             int light, int overlay) {
        pose.pushPose();
        bone.translateAndRotate(pose);
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, overlay);
        part.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), 15728880, overlay);
        pose.popPose();
    }
}
