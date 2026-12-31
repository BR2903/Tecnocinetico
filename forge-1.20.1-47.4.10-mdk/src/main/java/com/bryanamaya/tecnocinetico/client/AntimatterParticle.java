package com.bryanamaya.tecnocinetico.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Antimateria, siempre blanca: la estela del disparo y el fogonazo de la aniquilación (crece de golpe y se cierra en un punto). */
public class AntimatterParticle extends TextureSheetParticle {

    private final boolean flash;
    private final float size;

    protected AntimatterParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, boolean flash) {
        super(level, x, y, z);
        this.flash = flash;
        xd = dx;
        yd = dy;
        zd = dz;
        gravity = 0;
        friction = 1;
        hasPhysics = false;
        lifetime = flash ? 9 : 9 + random.nextInt(6);
        size = flash ? 1.5F : 0.09F;
        roll = oRoll = flash ? random.nextFloat() * Mth.HALF_PI : 0;
        pickSprite(sprites);
    }

    @Override
    public float getQuadSize(float pt) {
        float t = Math.min(1, (age + pt) / lifetime);
        return size * (flash ? t < .2F ? t / .2F : 1 - (t - .2F) / .8F : 1 - t * t);
    }

    @Override
    protected int getLightColor(float pt) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites, boolean flash) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new AntimatterParticle(level, x, y, z, dx, dy, dz, sprites, flash);
        }
    }
}
