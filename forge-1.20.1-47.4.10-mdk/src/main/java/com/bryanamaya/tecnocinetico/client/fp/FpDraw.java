package com.bryanamaya.tecnocinetico.client.fp;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Dibujo de un arma por piezas y de los brazos del jugador en primera persona.
 *
 * <p>Espacios: "local" es el de la cámara tras el balanceo de la vista (x derecha, y arriba, -z delante; en bloques).
 * "Arma" es el del modelo JSON en píxeles (0..16, cañón hacia -Z). {@link #root} lleva del espacio del arma al local.
 */
public final class FpDraw {

    final PoseStack pose;
    final MultiBufferSource buffers;
    final int light;
    final ItemStack stack;
    final AbstractClientPlayer player;
    /** Del espacio del arma (ya en bloques y centrado: p/16 - 0.5) al local. */
    public final Matrix4f root = new Matrix4f();

    FpDraw(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, AbstractClientPlayer player) {
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        this.stack = stack;
        this.player = player;
    }

    public static ResourceLocation part(String name) {
        return ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "item/fp/" + name);
    }

    /** Punto del arma (en píxeles del modelo) en el espacio local. */
    public Vector3f gunPoint(float x, float y, float z) {
        return root.transformPosition(new Vector3f(x / 16F - .5F, y / 16F - .5F, z / 16F - .5F));
    }

    /** Dirección del arma en el espacio local (normalizada). */
    public Vector3f gunDir(float x, float y, float z) {
        return root.transformDirection(new Vector3f(x, y, z)).normalize();
    }

    /** Transformación de una pieza: giro alrededor de un pivote (píxeles) y desplazamiento (píxeles). */
    public static final class Part {
        final Matrix4f m = new Matrix4f();

        public Part rotate(float px, float py, float pz, Quaternionf q) {
            Matrix4f r = new Matrix4f().translate(px / 16F - .5F, py / 16F - .5F, pz / 16F - .5F).rotate(q)
                    .translate(-(px / 16F - .5F), -(py / 16F - .5F), -(pz / 16F - .5F));
            m.mul(r);
            return this;
        }

        public Part rotX(float px, float py, float pz, float deg) {
            return rotate(px, py, pz, Axis.XP.rotationDegrees(deg));
        }

        public Part rotY(float px, float py, float pz, float deg) {
            return rotate(px, py, pz, Axis.YP.rotationDegrees(deg));
        }

        public Part rotZ(float px, float py, float pz, float deg) {
            return rotate(px, py, pz, Axis.ZP.rotationDegrees(deg));
        }

        public Part move(float dx, float dy, float dz) {
            m.translate(dx / 16F, dy / 16F, dz / 16F);
            return this;
        }

        public Part then(Part other) {
            m.mul(other.m);
            return this;
        }

        public Part copy() {
            Part p = new Part();
            p.m.set(m);
            return p;
        }

        /** Punto del modelo (píxeles) tras esta transformación, otra vez en píxeles. */
        public Vector3f apply(float x, float y, float z) {
            Vector3f v = m.transformPosition(new Vector3f(x / 16F - .5F, y / 16F - .5F, z / 16F - .5F));
            return v.set((v.x + .5F) * 16F, (v.y + .5F) * 16F, (v.z + .5F) * 16F);
        }
    }

    /** Dibuja una pieza del arma (modelo adicional {@code item/fp/<name>}) con su transformación. */
    public void render(ResourceLocation model, Part part) {
        render(model, part, light);
    }

    /** Como {@link #render(ResourceLocation, Part)} pero a plena luz (llamas, pilotos): se ve igual de noche. */
    public void renderGlow(ResourceLocation model, Part part) {
        render(model, part, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
    }

    /** Dibuja el modelo entero del objeto (con sus overrides) como una pieza más: armas cuerpo a cuerpo. */
    public void renderItem(Part part) {
        var mc = Minecraft.getInstance();
        render(mc.getItemRenderer().getModel(stack, player.level(), player, 0), part, light);
    }

    /** Dibuja otro objeto (un depósito, una célula) en el espacio del arma: lo que la mano trae al recargar. */
    public void renderItem(ItemStack other, Part part) {
        var mc = Minecraft.getInstance();
        render(other, mc.getItemRenderer().getModel(other, player.level(), player, 0), part, light);
    }

    private void render(ResourceLocation model, Part part, int light) {
        render(Minecraft.getInstance().getModelManager().getModel(model), part, light);
    }

    private void render(net.minecraft.client.resources.model.BakedModel baked, Part part, int light) {
        render(stack, baked, part, light);
    }

    private void render(ItemStack what, net.minecraft.client.resources.model.BakedModel baked, Part part, int light) {
        var mc = Minecraft.getInstance();
        pose.pushPose();
        pose.mulPoseMatrix(root);                          // render() resta 0.5: los vértices quedan en root·(p/16 - 0.5)
        if (part != null) {
            pose.mulPoseMatrix(part.m);
        }
        mc.getItemRenderer().render(what, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, baked);
        pose.popPose();
    }

    /**
     * Brazo del jugador (con su piel y su manga) cuya mano queda en {@code hand} (local), que viene desde
     * {@code shoulder} y con la palma mirando a {@code palm}.
     */
    public void arm(boolean right, Vector3f hand, Vector3f shoulder, Vector3f palm) {
        arm(right, hand, shoulder, palm, 1);
    }

    /** Como {@link #arm(boolean, Vector3f, Vector3f, Vector3f)} con el grosor del brazo ({@code width} = 1, el normal). */
    public void arm(boolean right, Vector3f hand, Vector3f shoulder, Vector3f palm, float width) {
        arm(right, hand, shoulder, palm, width, null, null, false);
    }

    /**
     * Brazo con un guante puesto: {@code glove} es un modelo con los nudillos hacia -Z y el puño en (8, 8, 8), del lado que
     * toque; {@code glow} (o null) es una pieza suya que brilla a plena luz.
     */
    public void gloved(boolean right, Vector3f hand, Vector3f shoulder, Vector3f palm, ResourceLocation glove, ResourceLocation glow) {
        arm(right, hand, shoulder, palm, 1, new ResourceLocation[]{glove}, null, false);
        if (glow != null) {
            arm(right, hand, shoulder, palm, 1, new ResourceLocation[]{glow}, null, true);
        }
    }

    /** Brazo con un guantelete de varias piezas, cada una con su movimiento (o null) en el espacio del guante. */
    public void geared(boolean right, Vector3f hand, Vector3f shoulder, Vector3f palm, ResourceLocation[] pieces, Part[] moves) {
        arm(right, hand, shoulder, palm, 1, pieces, moves, false);
    }

    /** Del espacio del modelo del guante al del brazo (el brazo cuelga hacia +Y): lo usa también la tercera persona. */
    public static void gloveToArm(PoseStack pose) {
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
    }

    private void arm(boolean right, Vector3f hand, Vector3f shoulder, Vector3f palm, float width,
                     ResourceLocation[] gear, Part[] moves, boolean onlyGlow) {
        var mc = Minecraft.getInstance();
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        Vector3f y = new Vector3f(hand).sub(shoulder).normalize();            // del hombro a la mano = +Y del brazo
        Vector3f x = new Vector3f(palm).mul(right ? 1 : -1);                  // palma: +X del brazo derecho, -X del izquierdo
        x.sub(new Vector3f(y).mul(x.dot(y))).normalize();
        Vector3f z = new Vector3f(x).cross(y);
        Quaternionf q = new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
        boolean slim = "slim".equals(player.getModelName());
        // punto de agarre en el modelo del brazo (en 1/16): pivote del hombro + centro de la mano
        float hx = right ? (slim ? -5.5F : -6F) : (slim ? 5.5F : 6F), hy = (slim ? 2.5F : 2F) + 9.5F;
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(q);
        for (int i = 0; gear != null && i < gear.length; i++) {
            pose.pushPose();
            gloveToArm(pose);
            if (moves != null && moves[i] != null) {
                pose.mulPoseMatrix(moves[i].m);
            }
            mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers,
                    onlyGlow ? net.minecraft.client.renderer.LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY,
                    mc.getModelManager().getModel(gear[i]));
            pose.popPose();
        }
        if (onlyGlow) {
            pose.popPose();
            return;
        }
        if (width != 1) {
            pose.scale(width, 1, width);
        }
        pose.translate(-hx / 16F, -hy / 16F, 0);
        if (right) {
            renderer.renderRightHand(pose, buffers, light, player);
        } else {
            renderer.renderLeftHand(pose, buffers, light, player);
        }
        pose.popPose();
    }
}
