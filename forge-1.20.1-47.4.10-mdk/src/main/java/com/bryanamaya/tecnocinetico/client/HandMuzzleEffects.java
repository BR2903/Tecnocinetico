package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.network.WeaponEffectPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.Set;

/** Efectos del tirador sujetos al cañón del fotograma actual, durante el retroceso de armas lentas. */
public final class HandMuzzleEffects {
    private static final Set<String> WEAPONS = Set.of("pipe_shotgun", "pump_shotgun", "bolt_rifle", "semi_rifle",
            "rail_rifle", "kinetic_sniper", "revolver", "grenade_launcher", "rocket_launcher");
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(
            Tecnocinetico.MOD_ID, "textures/particle/kinetic_glow.png"), false);
    // El anillo necesita alfa real: el modo aditivo de ojos muestra el RGB de texeles transparentes.
    private static final RenderType RING = RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(
            Tecnocinetico.MOD_ID, "textures/particle/kinetic_ring.png"), false);
    private static final float BURST_TICKS = 7, TRACER_TICKS = 6;
    /** {@code start}: boca del cañón en el mundo al dibujar el disparo por primera vez (la estela queda fija ahí). */
    private static final class Shot {
        final WeaponEffectPacket packet;
        final double received;
        net.minecraft.world.phys.Vec3 start;

        Shot(WeaponEffectPacket packet, double received) {
            this.packet = packet;
            this.received = received;
        }
    }
    private static final ArrayList<Shot> shots = new ArrayList<>();

    /** Boca del cañón (espacio de las manos) del último fotograma sin retroceso: de ahí sale la estela. */
    private static Vector3f restMuzzle;
    private static Item restItem;

    private HandMuzzleEffects() {}
    public static void clear() { shots.clear(); restMuzzle = null; restItem = null; }

    /** Solo cambia la presentación local de las armas reportadas. Otros jugadores usan los efectos del mundo. */
    public static boolean queue(WeaponEffectPacket packet) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || packet.owner() != mc.player.getId()
                || !mc.options.getCameraType().isFirstPerson() || mc.options.hideGui || PistolInputHandler.scoped()
                || !mc.player.getMainHandItem().is(Item.byId(packet.item()))) return false;
        var id = ForgeRegistries.ITEMS.getKey(Item.byId(packet.item()));
        if (id == null || !WEAPONS.contains(id.getPath())) return false;
        if (shots.size() >= 64) shots.remove(0);
        shots.add(new Shot(packet, mc.level.getGameTime() + mc.getFrameTime()));
        return true;
    }

    /** La posición recibida ya incluye la pose y el display que también van a dibujar el arma. */
    public static void render(ItemStack stack, Vector3f muzzle, Matrix4f inverseWorldProjection) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        // El disparo llega del servidor cuando el arma ya saltó por el retroceso: si la estela saliera de la boca de
        // ese momento, en las armas de mucho retroceso parecería salir de arriba. Se guarda la boca en reposo.
        float sinceShot = com.bryanamaya.tecnocinetico.item.custom.GunAnimState.ticksSinceShot(mc.level.getGameTime(), mc.getFrameTime());
        if (restItem != stack.getItem() || sinceShot < .1F || sinceShot > 14) {
            restMuzzle = new Vector3f(muzzle);
            restItem = stack.getItem();
        }
        if (shots.isEmpty()) return;
        double now = mc.level.getGameTime() + mc.getFrameTime();
        shots.removeIf(s -> now-s.received >= (s.packet.flash() ? BURST_TICKS : TRACER_TICKS)
                || now<s.received-1 || Item.byId(s.packet.item()) != stack.getItem());
        if (shots.isEmpty() || muzzle.z >= -.05F) return;
        Matrix4f worldProjection = new Matrix4f(inverseWorldProjection).invert();
        Matrix4f inverseHandProjection = new Matrix4f(RenderSystem.getProjectionMatrix()).invert();
        Matrix3f worldToView = new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).invert();
        var camera = mc.gameRenderer.getMainCamera().getPosition();
        for (Shot shot : shots) {
            float age = (float)Math.max(0, now-shot.received);
            boolean powder = shot.packet.kind() == WeaponEffectPacket.TRACER || shot.packet.kind() == WeaponEffectPacket.POWDER_FLASH;
            if (shot.packet.flash() && powder) {
                // Igual que la partícula MUZZLE_FLASH: destello naranja que encoge y se apaga.
                float t = Math.min(1, age/3F);
                if (t < 1) billboard(mc.renderBuffers().bufferSource().getBuffer(GLOW), muzzle, (.42F + (.12F-.42F)*t)*.5F,
                        1, .78F - .33F*t, .38F - .26F*t, .95F*(1-t*t));
            } else if (shot.packet.flash()) {
                // Mismo tamaño, color y expansión que KineticParticle.Kind.BURST (escala .45).
                float t = Math.min(1, age/BURST_TICKS);
                float radius = (.12F + (.9F-.12F)*t)*.45F;
                var ring = mc.renderBuffers().bufferSource().getBuffer(RING);
                billboard(ring, muzzle, radius, .30F, .88F, 1, .95F*(1-t*t));
            }
            if (shot.packet.kind() == WeaponEffectPacket.FLASH || shot.packet.kind() == WeaponEffectPacket.POWDER_FLASH || age>=TRACER_TICKS) continue;
            float t = age/TRACER_TICKS;
            float fade = .95F*(1-t*t);
            float radius = .09F+(.02F-.09F)*t;
            // La estela va de la boca en el momento del disparo al impacto, las dos fijas en el mundo: si se calculara
            // desde la boca de cada fotograma, al girar la cámara se estiraría como un chicle.
            if (shot.start == null) shot.start = ClientWeaponEffects.shotMuzzle();
            if (shot.start == null) {
                Vector3f view = MuzzleProjection.toWorldView(new Vector3f(restMuzzle), RenderSystem.getProjectionMatrix(), inverseWorldProjection);
                RenderSystem.getInverseViewRotationMatrix().transform(view);
                shot.start = camera.add(view.x, view.y, view.z);
            }
            Vector3f from = toHand(shot.start.subtract(camera), worldToView, worldProjection, inverseHandProjection);
            Vector3f target = toHand(shot.packet.end().subtract(camera), worldToView, worldProjection, inverseHandProjection);
            if (target.z < -.05F && from.z < -.05F) {
                var tracer = mc.renderBuffers().bufferSource().getBuffer(GLOW);
                if (powder) trail(tracer, from, target, radius*.6F, fade, 1, .86F, .52F);
                else trail(tracer, from, target, radius*(shot.packet.kind()==WeaponEffectPacket.ARC ? 1.3F : 1), fade, .30F, .88F, 1);
            }
        }
    }

    private static Vector3f toHand(net.minecraft.world.phys.Vec3 relative, Matrix3f worldToView, Matrix4f worldProjection, Matrix4f inverseHandProjection) {
        Vector3f v = worldToView.transform(new Vector3f((float) relative.x, (float) relative.y, (float) relative.z));
        return MuzzleProjection.toHandView(v, worldProjection, inverseHandProjection);
    }

    private static void billboard(VertexConsumer out, Vector3f p, float radius, float r, float g, float b, float alpha) {
        var points = HandMuzzleGeometry.flash(p,radius);
        for (int i=0;i<4;i++) vertex(out,points[i].x,points[i].y,points[i].z,
                i==1||i==2?1:0,i<2?1:0,r,g,b,alpha);
    }

    private static void trail(VertexConsumer out, Vector3f start, Vector3f end, float radius, float alpha, float r, float g, float b) {
        // Igual que las trazadoras del mundo: partículas separadas, no una textura estirada a todo el rayo.
        for (Vector3f point : HandMuzzleGeometry.trail(start,end))
            billboard(out,point,radius,r,g,b,alpha);
    }

    private static void vertex(VertexConsumer out,float x,float y,float z,float u,float v,float r,float g,float b,float a) {
        out.vertex(x,y,z).color(r,g,b,a).uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728640).normal(0,0,1).endVertex();
    }
}
