package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.ship.ShipMissileEntity;
import com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem;
import com.bryanamaya.tecnocinetico.item.weapon.GravityShotgunItem;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Burbuja del Emisor de Vacío: no se mueve. Los proyectiles que no son de jugadores se quedan clavados al entrar (flechas y
 * objetos lanzados) o se deshacen (los que llevan motor propio), y los disparos instantáneos de las máquinas se paran en la
 * piel ({@link #stop}). Los enemigos flotan {@link #FLOAT} ticks sin poder atacar y luego caen: esa burbuja no los vuelve a
 * levantar. Jefes y máquinas ancladas no flotan. No se guarda con el mundo.
 */
@EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class VoidBubbleEntity extends Entity {

    public static final double RADIUS = 5.0;
    public static final int LIFE = 160, FLOAT = 100, FADE = 10;
    private static final double RISE = 1.4;
    private static final String FROZEN = "TecnoVoidFrozen";
    private static final EntityDataAccessor<Boolean> CLOSING = SynchedEntityData.defineId(VoidBubbleEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID owner;
    private final Map<Projectile, Vec3> frozen = new HashMap<>();
    /** Enemigo → tick en que entró y altura desde la que flota. */
    private final Map<UUID, double[]> floated = new HashMap<>();
    /** Cliente: ticks desde que se empezó a cerrar. */
    public int closingTicks;

    public VoidBubbleEntity(EntityType<? extends VoidBubbleEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public VoidBubbleEntity(ServerLevel level, Vec3 center, UUID owner) {
        this(ModEntities.VOID_BUBBLE.get(), level);
        this.owner = owner;
        setPos(center);
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public boolean closing() {
        return entityData.get(CLOSING);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            closingTicks = closing() ? closingTicks + 1 : 0;
            return;
        }
        if (tickCount == 1) {
            server.playSound(null, getX(), getY(), getZ(), com.bryanamaya.tecnocinetico.sound.ModSounds.VOID_OPEN.get(), SoundSource.PLAYERS, 1.6F, 1.0F);
        }
        if (tickCount >= LIFE) {
            discard();
            return;
        }
        if (tickCount == LIFE - FADE) {
            entityData.set(CLOSING, true);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        }
        AABB area = new AABB(position(), position()).inflate(RADIUS + 8);
        for (Projectile p : server.getEntitiesOfClass(Projectile.class, area, p -> p.isAlive() && !frozen.containsKey(p) && hostile(p.getOwner()))) {
            Vec3 in = enters(p.position(), p.position().add(p.getDeltaMovement()));
            if (in != null) {
                catchProjectile(server, p, in);
            }
        }
        frozen.entrySet().removeIf(e -> !e.getKey().isAlive());
        frozen.forEach(this::hold);
        for (Mob m : server.getEntitiesOfClass(Mob.class, area, this::floats)) {
            hover(server, m);
        }
    }

    /** Quien no es un jugador (ni una máquina hackeada por uno). Un proyectil sin dueño también se para. */
    private static boolean hostile(@Nullable Entity shooter) {
        return !(shooter instanceof Player) && (shooter == null || !NetworkHack.hacked(shooter));
    }

    private boolean contains(Vec3 p) {
        return p.distanceToSqr(position()) <= RADIUS * RADIUS;
    }

    /** Primer punto del tramo dentro de la burbuja (el propio origen si ya está dentro), o null. */
    @Nullable
    private Vec3 enters(Vec3 from, Vec3 to) {
        if (contains(from)) {
            return from;
        }
        Vec3 d = to.subtract(from), f = from.subtract(position());
        double a = d.lengthSqr(), b = f.dot(d), disc = b * b - a * (f.lengthSqr() - RADIUS * RADIUS);
        if (a < 1.0E-9 || disc < 0) {
            return null;
        }
        double t = (-b - Math.sqrt(disc)) / a;
        return t < 0 || t > 1 ? null : from.add(d.scale(t));
    }

    private void ripple(ServerLevel server, Vec3 at) {
        Vec3 out = at.subtract(position());
        out = out.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : out.normalize();
        server.sendParticles(ModParticles.GRAVITY_RING.get(), at.x, at.y, at.z, 0, out.x, out.y, out.z, 0.06);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.7F, 0.6F + random.nextFloat() * 0.2F);
    }

    private void catchProjectile(ServerLevel server, Projectile p, Vec3 at) {
        ripple(server, at);
        boolean engine = p instanceof GuidedRocketEntity || p instanceof ShipMissileEntity || p instanceof KineticGrenadeEntity
                || !(p instanceof AbstractArrow || p instanceof ThrowableProjectile);
        if (engine) {                                                                   // cohetes, bolas de fuego...: se deshacen
            server.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.02);
            p.discard();
            return;
        }
        p.setNoGravity(true);
        p.getPersistentData().putBoolean(FROZEN, true);
        frozen.put(p, at);
        hold(p, at);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    /** Quieto, conservando una pizca de velocidad para que no pierda la orientación. */
    private void hold(Projectile p, Vec3 at) {
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.lengthSqr() < 1.0E-10 ? Vec3.ZERO : v.normalize().scale(0.001));
        p.setPos(at);
    }

    private boolean floats(Mob m) {
        if (!m.isAlive() || !(m instanceof Enemy) && !(m.getTarget() instanceof Player) || NetworkHack.hacked(m) || GravityShotgunItem.unmovable(m)
                || m.isPassenger() || m.getBbWidth() > 3 || m.isNoAi()) {
            return false;
        }
        return contains(m.getBoundingBox().getCenter());
    }

    private void hover(ServerLevel server, Mob m) {
        double[] s = floated.computeIfAbsent(m.getUUID(), id -> new double[]{tickCount, m.getY()});
        double age = tickCount - s[0];
        if (age >= FLOAT) {
            return;
        }
        double want = s[1] + RISE * Math.min(1, age / 12) + 0.15 * Math.sin(age * 0.12);
        Vec3 v = m.getDeltaMovement();
        m.setDeltaMovement(v.x * 0.5, Mth.clamp((want - m.getY()) * 0.25, -0.25, 0.25), v.z * 0.5);
        m.fallDistance = 0;
        m.setOnGround(false);
        m.setTarget(null);
        m.getNavigation().stop();
        m.hurtMarked = true;
        DredgerClawItem.pin(m, server.getGameTime() + 3);                               // no puede atacar a nadie
        if (tickCount % 8 == 0) {
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, m.getX(), m.getY(0.2), m.getZ(), 3, m.getBbWidth() * 0.4, 0.1, m.getBbWidth() * 0.4, 0.01);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            frozen.keySet().forEach(p -> {
                ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, p.getX(), p.getY(), p.getZ(), 2, 0.05, 0.05, 0.05, 0.01);
                p.discard();
            });
        }
        super.remove(reason);
    }

    // ------------------------------------------------------------------ disparos instantáneos y daño

    /** Dónde se para un disparo instantáneo de un mob: en la primera burbuja del camino, o en {@code end} si no hay. */
    public static Vec3 stop(Level level, Entity shooter, Vec3 from, Vec3 end) {
        if (!(level instanceof ServerLevel server) || !hostile(shooter)) {
            return end;
        }
        for (VoidBubbleEntity b : server.getEntitiesOfClass(VoidBubbleEntity.class, new AABB(from, end).inflate(RADIUS + 1))) {
            Vec3 in = b.enters(from, end);
            if (in != null) {
                end = in;
                b.ripple(server, in);
            }
        }
        return end;
    }

    /** Último seguro: a quien está dentro no le llega ningún proyectil enemigo, aunque naciera dentro de la burbuja. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity t = event.getEntity();
        if (t.level() instanceof ServerLevel server && !(t instanceof Enemy) && event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                && event.getSource().getEntity() != null && hostile(event.getSource().getEntity())
                && !server.getEntitiesOfClass(VoidBubbleEntity.class, t.getBoundingBox().inflate(RADIUS + 1), b -> b.contains(t.getBoundingBox().getCenter())).isEmpty()) {
            event.setCanceled(true);
        }
    }

    /** Un proyectil congelado que se guardó con el mundo (burbuja descargada) no vuelve. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof Projectile p && p.getPersistentData().getBoolean(FROZEN)) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ entidad

    @Override
    protected void defineSynchedData() {
        entityData.define(CLOSING, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(position(), position()).inflate(RADIUS);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
