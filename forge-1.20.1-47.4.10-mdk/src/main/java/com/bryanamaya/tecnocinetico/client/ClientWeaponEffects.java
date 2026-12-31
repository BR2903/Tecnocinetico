package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponMuzzles;
import com.bryanamaya.tecnocinetico.network.WeaponEffectPacket;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Solo presentación. El servidor sigue decidiendo impactos, daño y cuándo se dispara. */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class ClientWeaponEffects {
    private static Matrix4f inverseWorldProjection;
    private static ClientLevel capturedLevel;
    private static Item capturedItem;
    private static Vec3 cameraOffset;
    private static long captureTick;

    private ClientWeaponEffects() {}

    @SubscribeEvent
    public static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        // estado de cliente que no debe pasar de un mundo/servidor a otro
        com.bryanamaya.tecnocinetico.item.custom.GunAnimState.reset();
        com.bryanamaya.tecnocinetico.client.fp.FirstPersonGuns.reset();
        DashClient.reset();
        com.bryanamaya.tecnocinetico.nether.ClientHazardData.reset();
    }

    // ---- estela del jugador local: sale de donde estaba el cañón AL APRETAR el gatillo, antes de que el retroceso suba la cámara
    /** Boca del cañón en reposo (espacio de la vista) y cámara del último fotograma. */
    private static Vector3f restView;
    private static Vec3 frameEye, shotMuzzle;
    private static org.joml.Matrix3f frameRotation;
    private static long shotTick;

    /** Llamar justo antes de aplicar el retroceso de un disparo. */
    public static void markShot() {
        Minecraft mc = Minecraft.getInstance();
        shotMuzzle = null;
        if (mc.level == null || mc.player == null || restView == null || frameRotation == null || capturedLevel != mc.level
                || capturedItem != mc.player.getMainHandItem().getItem() || mc.level.getGameTime() - captureTick > 2) {
            return;
        }
        Vector3f v = frameRotation.transform(new Vector3f(restView));
        shotMuzzle = frameEye.add(v.x, v.y, v.z);
        shotTick = mc.level.getGameTime();
    }

    /** Boca del cañón en el mundo en el momento del último disparo, o null si no hay uno reciente. */
    static Vec3 shotMuzzle() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getGameTime() - shotTick <= 20 ? shotMuzzle : null;
    }

    private static void clear() {
        HandMuzzleEffects.clear();
        restView = null; frameEye = null; frameRotation = null; shotMuzzle = null;
        capturedLevel = null; capturedItem = null; cameraOffset = null; inverseWorldProjection = null; captureTick = 0;
    }

    @SubscribeEvent
    public static void projection(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            if (capturedLevel != null && capturedLevel != Minecraft.getInstance().level) clear();
            inverseWorldProjection = new Matrix4f(event.getProjectionMatrix()).invert();
        }
    }

    /** Captura después de apuntado, retroceso, vibración y recarga; aplica el display del modelo real. */
    public static void capture(PoseStack pose, ItemStack stack, HumanoidArm arm) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || inverseWorldProjection == null || arm != mc.player.getMainArm()
                || stack != mc.player.getMainHandItem()) return;
        var model = mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
        boolean left = arm == HumanoidArm.LEFT;
        Vec3 raw = WeaponMuzzles.modelPoint(stack);
        Vector3f hand = HandMuzzleGeometry.tip(pose.last().pose(), model.getTransforms().getTransform(
                left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND), left, raw);
        captureView(stack, hand);
    }

    /** Igual que {@link #capture}, con la boca del cañón ya en el espacio de la vista (armas animadas por piezas). */
    public static void captureView(ItemStack stack, Vector3f hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || inverseWorldProjection == null || stack != mc.player.getMainHandItem()) return;
        HandMuzzleEffects.render(stack, hand, inverseWorldProjection);
        Vector3f view = MuzzleProjection.toWorldView(hand, RenderSystem.getProjectionMatrix(), inverseWorldProjection);
        float since = com.bryanamaya.tecnocinetico.item.custom.GunAnimState.ticksSinceShot(mc.level.getGameTime(), mc.getFrameTime());
        if (restView == null || capturedItem != stack.getItem() || since < .1F || since > 14) {
            restView = new Vector3f(view);
        }
        frameRotation = new org.joml.Matrix3f(RenderSystem.getInverseViewRotationMatrix());
        frameEye = mc.gameRenderer.getMainCamera().getPosition();
        RenderSystem.getInverseViewRotationMatrix().transform(view);
        cameraOffset = new Vec3(view.x, view.y, view.z);
        capturedLevel = mc.level; capturedItem = stack.getItem(); captureTick = mc.level.getGameTime();
    }

    /**
     * Boca del arma del jugador local en el mundo, capturada al dibujarla en primera persona (armas animadas por piezas),
     * o null si no hay una reciente de ese objeto. La usa el rayo de la Lanza Térmica.
     */
    public static Vec3 capturedMuzzle(Item item) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || cameraOffset == null || capturedLevel != mc.level || capturedItem != item
                || mc.level.getGameTime() - captureTick > 2 || !mc.options.getCameraType().isFirstPerson()) {
            return null;
        }
        return mc.gameRenderer.getMainCamera().getPosition().add(cameraOffset);
    }

    public static void receive(WeaponEffectPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.player == null) return;
        if (packet.kind() != WeaponEffectPacket.GRAVITY && HandMuzzleEffects.queue(packet)) return;
        Vec3 muzzle = packet.origin();
        if (packet.owner() == mc.player.getId() && capturedLevel == level && cameraOffset != null
                && capturedItem == Item.byId(packet.item()) && mc.player.getMainHandItem().is(capturedItem)
                && level.getGameTime() - captureTick <= 2 && mc.options.getCameraType().isFirstPerson()
                && !PistolInputHandler.scoped()) {
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
            muzzle = packet.kind() != WeaponEffectPacket.FLAME && shotMuzzle() != null ? shotMuzzle() : eye.add(cameraOffset);
            var wall = level.clip(new ClipContext(eye, muzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (wall.getType() != HitResult.Type.MISS) muzzle = wall.getLocation().subtract(mc.player.getLookAngle().scale(.04));
        }
        // por la mira telescópica solo se ve el tramo lejano, recto hacia la cruz: el principio, pegado al ojo, saldría enorme y de lado
        boolean scope = packet.owner() == mc.player.getId() && PistolInputHandler.scoped();
        if (scope) {
            Vec3 line = packet.end().subtract(muzzle);
            muzzle = muzzle.add(line.scale(Math.min(.3, 8 / Math.max(1, line.length()))));
        }
        boolean flash = packet.flash() && !scope;
        var random = level.random;
        if (packet.kind() == WeaponEffectPacket.ANTIMATTER) {
            Vec3 line = packet.end().subtract(muzzle);
            int n = (int) Math.min(400, line.length() * 2.5);
            for (int i = 1; i <= n; i++) {
                Vec3 at = muzzle.add(line.scale(i / (double) n));
                level.addParticle(ModParticles.ANTIMATTER_TRAIL.get(), true, at.x, at.y, at.z, 0, 0, 0);
            }
            if (packet.flash()) {                                               // lo de alrededor se precipita hacia el punto
                Vec3 end = packet.end().subtract(line.normalize().scale(.15));
                level.addParticle(ModParticles.ANTIMATTER_FLASH.get(), true, end.x, end.y, end.z, 0, 0, 0);
                for (int i = 0; i < 26; i++) {
                    Vec3 r = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(1.2 + random.nextDouble() * .6);
                    level.addParticle(ModParticles.ANTIMATTER_TRAIL.get(), true, end.x + r.x, end.y + r.y, end.z + r.z, -r.x / 9, -r.y / 9, -r.z / 9);
                }
            }
            return;
        }
        if (packet.kind() == WeaponEffectPacket.GRAVITY) {                      // tres anillos seguidos, cada uno más lento
            Vec3 v = packet.end().subtract(muzzle).scale(1 / 11.0);
            for (int i = 0; i < 3; i++) {
                double k = 1 - i * .22;
                level.addParticle(ModParticles.GRAVITY_RING.get(), true, muzzle.x, muzzle.y, muzzle.z, v.x * k, v.y * k, v.z * k);
            }
            return;
        }
        if (packet.kind() == WeaponEffectPacket.FLAME) {
            var shooter = level.getEntity(packet.owner());
            Vec3 velocity = shooter == null ? Vec3.ZERO : shooter.getDeltaMovement();
            for (int i = 0; i < 9; i++) {
                Vec3 v = packet.end().scale(.72 + random.nextDouble() * .16)
                        .add(random.nextGaussian() * .045, random.nextGaussian() * .045, random.nextGaussian() * .045).add(velocity);
                level.addParticle(ModParticles.FLAME_STREAM.get(), muzzle.x, muzzle.y, muzzle.z, v.x, v.y, v.z);
            }
            return;
        }
        boolean powder = packet.kind() == WeaponEffectPacket.TRACER || packet.kind() == WeaponEffectPacket.POWDER_FLASH;            // bala corriente: pólvora, no cinetrita
        if (flash && powder) {
            level.addParticle(ModParticles.MUZZLE_FLASH.get(), muzzle.x, muzzle.y, muzzle.z, .5, 0, 0);
            for (int i = 0; i < 3; i++) level.addParticle(ModParticles.BULLET_SPARK.get(), muzzle.x, muzzle.y, muzzle.z,
                    random.nextGaussian() * .04, .02 + random.nextDouble() * .03, random.nextGaussian() * .04);
            for (int i = 0; i < 4; i++) level.addParticle(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z,
                    random.nextGaussian() * .02, .02, random.nextGaussian() * .02);
        } else if (flash) {
            level.addParticle(ModParticles.KINETIC_BURST.get(), muzzle.x, muzzle.y, muzzle.z, .45, 0, 0);
            for (int i = 0; i < 4; i++) level.addParticle(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z,
                    random.nextGaussian() * .02, .02, random.nextGaussian() * .02);
        }
        if (packet.kind() == WeaponEffectPacket.FLASH || packet.kind() == WeaponEffectPacket.POWDER_FLASH) return;
        Vec3 path = packet.end().subtract(muzzle);
        if (packet.kind() == WeaponEffectPacket.PULSE) {
            Vec3 axis = path.normalize();
            Vec3 reference = Math.abs(axis.y) > .95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 right = axis.cross(reference).normalize(), up = right.cross(axis).normalize();
            for (double distance = .2; distance <= path.length(); distance += .8) {
                double radius = distance * Math.tan(Math.toRadians(30));
                for (int i = 0; i < 10; i++) {
                    double angle = i * Math.PI / 5 + distance;
                    Vec3 at = muzzle.add(axis.scale(distance)).add(right.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
                    level.addParticle(ModParticles.KINETIC_SPARK.get(), at.x, at.y, at.z, 0, 0, 0);
                }
            }
            return;
        }
        int steps = Math.min(512, Math.max(1, (int) (path.length() * 2)));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = muzzle.add(path.scale(i / (double) steps));
            level.addParticle(powder ? ModParticles.BULLET_TRACER.get() : ModParticles.KINETIC_TRACER.get(), at.x, at.y, at.z, 0, 0, 0);
            if (packet.kind() == WeaponEffectPacket.ARC && i > 0 && i < steps) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z,
                        random.nextGaussian() * .03, random.nextGaussian() * .03, random.nextGaussian() * .03);
            }
        }
    }
}
