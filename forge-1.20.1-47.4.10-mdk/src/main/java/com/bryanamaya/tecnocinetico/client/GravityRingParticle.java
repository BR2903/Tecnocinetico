package com.bryanamaya.tecnocinetico.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Anillo de gravedad de la Escopeta de Gravedad: un aro de aire deformado, perpendicular a su avance, que se abre conforme se
 * aleja. La velocidad da la dirección y el tamaño (el radio final sale de lo que recorre).
 */
public class GravityRingParticle extends TextureSheetParticle {

    private static final int LIFE = 11;
    private static final float OPEN = 0.40F;                                            // tangente del cono de 22°

    private final Quaternionf facing;
    private final float speed;

    protected GravityRingParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = dx;
        yd = dy;
        zd = dz;
        speed = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        facing = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), speed < 1.0E-4F ? new Vector3f(0, -1, 0)
                : new Vector3f((float) dx, (float) dy, (float) dz).normalize());
        lifetime = LIFE;
        gravity = 0;
        friction = 1;
        hasPhysics = false;
        quadSize = 0.3F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
        } else {
            setPos(x + xd, y + yd, z + zd);
        }
    }

    @Override
    public void render(VertexConsumer out, Camera camera, float pt) {
        float t = Math.min(LIFE, age + pt), size = 0.3F + t * speed * OPEN, u0 = getU0(), u1 = getU1(), v0 = getV0(), v1 = getV1();
        float a = 0.85F * (1 - (t / LIFE) * (t / LIFE));
        int light = getLightColor(pt);
        var cam = camera.getPosition();
        float px = (float) (Mth.lerp(pt, xo, x) - cam.x), py = (float) (Mth.lerp(pt, yo, y) - cam.y), pz = (float) (Mth.lerp(pt, zo, z) - cam.z);
        float[][] corners = {{-1, -1, u1, v1}, {-1, 1, u1, v0}, {1, 1, u0, v0}, {1, -1, u0, v1}};
        for (int side = 0; side < 2; side++) {                                          // por las dos caras
            for (int i = 0; i < 4; i++) {
                float[] c = corners[side == 0 ? i : 3 - i];
                Vector3f v = facing.transform(new Vector3f(c[0] * size, c[1] * size, 0));
                out.vertex(px + v.x, py + v.y, pz + v.z).uv(c[2], c[3]).color(1, 1, 1, a).uv2(light).endVertex();
            }
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBox() {
        double r = 0.5 + LIFE * speed * OPEN;                                           // que no lo oculte el recorte de cámara
        return new net.minecraft.world.phys.AABB(x - r, y - r, z - r, x + r, y + r, z + r);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new GravityRingParticle(level, x, y, z, dx, dy, dz, sprites);
        }
    }
}
