package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Armaduras en 3D (como las de Techguns): cada set tiene un modelo por pieza (casco, pecho+brazos, pantalones,
 * botas) hecho de cubos que sobresalen del cuerpo, descrito en assets/tecnocinetico/armor_models/<set>.json y con
 * su textura textures/models/armor/3d/<set>.png (las dos las genera tools/armor3d_gen.py). Se cargan la primera
 * vez que se dibujan y se vacían al recargar recursos.
 * <p>Un cubo puede ir girado ("at" + "rot" en grados), brillar a oscuras ("glow") y ser de la espalda ("back": se esconde
 * si el jugador lleva mochila de exoesqueleto o un gadget detrás).
 */
public final class Armor3DModels {

    private static final Map<String, HumanoidModel<LivingEntity>> CACHE = new HashMap<>();
    private static final String[] BONES = {"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"};
    private static final String[] GROUPS = {"tilted", "glow", "back"};
    private static final Map<String, PartPose> POSES = Map.of(
            "head", PartPose.ZERO, "hat", PartPose.ZERO, "body", PartPose.ZERO,
            "right_arm", PartPose.offset(-5.0F, 2.0F, 0.0F), "left_arm", PartPose.offset(5.0F, 2.0F, 0.0F),
            "right_leg", PartPose.offset(-1.9F, 12.0F, 0.0F), "left_leg", PartPose.offset(1.9F, 12.0F, 0.0F));

    private Armor3DModels() {}

    public static void clear() {
        CACHE.clear();
    }

    public static ResourceLocation texture(String set) {
        return ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "textures/models/armor/3d/" + set + ".png");
    }

    private static String slotKey(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "head";
            case CHEST -> "chest";
            case LEGS -> "legs";
            default -> "feet";
        };
    }

    /** Modelo de la pieza `slot` del set (o null si no hay datos: entonces se usa el plano de siempre). */
    public static HumanoidModel<LivingEntity> get(String set, EquipmentSlot slot) {
        String key = set + "/" + slotKey(slot);
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }
        HumanoidModel<LivingEntity> model = null;
        try {
            var res = Minecraft.getInstance().getResourceManager()
                    .getResource(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "armor_models/" + set + ".json"));
            if (res.isPresent()) {
                try (var reader = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    model = build(json, slotKey(slot));
                }
            }
        } catch (Exception e) {
            Tecnocinetico.LOGGER.error("No se pudo cargar la armadura 3D {}", key, e);
        }
        CACHE.put(key, model);
        return model;
    }

    private static HumanoidModel<LivingEntity> build(JsonObject json, String slot) {
        JsonArray size = json.getAsJsonArray("texture");
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Map<String, CubeListBuilder> builders = new HashMap<>();
        for (String b : BONES) {
            builders.put(b, CubeListBuilder.create());
        }
        List<Extra> extras = new ArrayList<>();
        JsonArray cubes = json.getAsJsonObject("slots").getAsJsonArray(slot);
        if (cubes != null) {
            for (JsonElement el : cubes) {
                JsonObject c = el.getAsJsonObject();
                CubeListBuilder cb = builders.get(c.get("bone").getAsString());
                JsonArray uv = c.getAsJsonArray("uv"), from = c.getAsJsonArray("from"), dim = c.getAsJsonArray("size");
                CubeListBuilder target = cb;
                boolean glow = c.has("glow") && c.get("glow").getAsBoolean(), back = c.has("back") && c.get("back").getAsBoolean();
                if (glow || back || c.has("rot")) {
                    target = CubeListBuilder.create();
                    extras.add(new Extra(c.get("bone").getAsString(), glow ? "glow" : back ? "back" : "tilted", target, pose(c)));
                }
                cb = target;
                cb.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt());
                cb.mirror(c.has("mirror") && c.get("mirror").getAsBoolean());
                float inflate = c.has("inflate") ? c.get("inflate").getAsFloat() : 0.0F;
                cb.addBox(from.get(0).getAsFloat(), from.get(1).getAsFloat(), from.get(2).getAsFloat(),
                        dim.get(0).getAsFloat(), dim.get(1).getAsFloat(), dim.get(2).getAsFloat(), new CubeDeformation(inflate));
            }
        }
        for (String b : BONES) {
            PartDefinition bone = root.addOrReplaceChild(b, builders.get(b), POSES.get(b));
            for (String group : GROUPS) {
                PartDefinition g = bone.addOrReplaceChild(group, CubeListBuilder.create(), PartPose.ZERO);
                for (int i = 0; i < extras.size(); i++) {
                    Extra e = extras.get(i);
                    if (e.bone.equals(b) && e.group.equals(group)) {
                        g.addOrReplaceChild("c" + i, e.cubes, e.pose);
                    }
                }
            }
        }
        ModelPart part = LayerDefinition.create(mesh, size.get(0).getAsInt(), size.get(1).getAsInt()).bakeRoot();
        return extras.stream().anyMatch(e -> e.group.equals("glow")) ? new GlowingArmor(part) : new HumanoidModel<>(part);
    }

    private static PartPose pose(JsonObject c) {
        if (!c.has("rot")) {
            return PartPose.ZERO;
        }
        JsonArray at = c.getAsJsonArray("at"), rot = c.getAsJsonArray("rot");
        return PartPose.offsetAndRotation(at.get(0).getAsFloat(), at.get(1).getAsFloat(), at.get(2).getAsFloat(),
                rot.get(0).getAsFloat() * Mth.DEG_TO_RAD, rot.get(1).getAsFloat() * Mth.DEG_TO_RAD, rot.get(2).getAsFloat() * Mth.DEG_TO_RAD);
    }

    /** Esconde las piezas de la espalda si ahí ya hay una mochila o un gadget. Se llama cada vez que se va a dibujar el peto. */
    public static void fitBack(HumanoidModel<?> model, LivingEntity wearer) {
        boolean busy = wearer instanceof Player p && TacticalGear.of(p)
                .map(g -> !g.get(TacticalGear.BACK).isEmpty() || !g.get(TacticalGear.FRAME).isEmpty()).orElse(false);
        model.body.getChild("back").visible = !busy;
    }

    private record Extra(String bone, String group, CubeListBuilder cubes, PartPose pose) {}

    /** Dibuja dos veces: primero todo menos las luces y luego solo las luces, a plena luz. */
    private static final class GlowingArmor extends HumanoidModel<LivingEntity> {

        private final ModelPart[] bones = {head, hat, body, rightArm, leftArm, rightLeg, leftLeg};

        GlowingArmor(ModelPart root) {
            super(root);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
            boolean back = body.getChild("back").visible;
            show(false, back);
            super.renderToBuffer(pose, vc, light, overlay, r, g, b, a);
            show(true, false);
            super.renderToBuffer(pose, vc, LightTexture.FULL_BRIGHT, overlay, r, g, b, a);
            show(false, back);
        }

        private void show(boolean glow, boolean back) {
            for (ModelPart bone : bones) {
                bone.skipDraw = glow;
                bone.getChild("tilted").visible = !glow;
                bone.getChild("glow").visible = glow;
            }
            body.getChild("back").visible = back;
        }
    }
}
