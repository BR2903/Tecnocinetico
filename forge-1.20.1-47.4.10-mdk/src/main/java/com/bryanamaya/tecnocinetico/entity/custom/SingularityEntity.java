package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.bandit.BanditChiefEntity;
import com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity;
import com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity;
import com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem;
import com.bryanamaya.tecnocinetico.item.weapon.GravityShotgunItem;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage;
import com.bryanamaya.tecnocinetico.nether.NetherBossEntity;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Esfera del Rifle de Singularidad. Vuela recta y despacio; se abre al chocar, al final de su alcance o cuando quien la disparó
 * vuelve a hacer clic ({@link #open}). Abierta, arrastra {@link #PULL} ticks a los enemigos y proyectiles enemigos que tiene a la
 * vista en {@link #RADIUS} bloques y luego implosiona: daño a todos los atrapados, sin tocar bloques. No afecta a jefes, jugadores,
 * mascotas, máquinas controladas ni animales pacíficos; torretas y demás anclados no se mueven, pero sí reciben el daño.
 */
@EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public class SingularityEntity extends Projectile {

    public static final double RADIUS = 10.0D, SPEED = 0.9D;
    public static final int FLIGHT = 70, PULL = 50, FADE = 8, MAX_TARGETS = 40;
    public static final int FLYING = 0, OPEN = 1, IMPLODED = 2;
    private static final double EAT = 1.3D;
    private static final String PULLED = "TecnoSingularityPull";
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SingularityEntity.class, EntityDataSerializers.INT);

    private float damage;
    /** Ticks en el estado actual (en los dos lados: el cliente lo usa para dibujar). */
    private int since;
    private final Set<UUID> caught = new HashSet<>();

    public SingularityEntity(EntityType<? extends SingularityEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public SingularityEntity(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 dir, float damage) {
        this(ModEntities.SINGULARITY.get(), level);
        setOwner(shooter);
        setPos(from);
        setDeltaMovement(dir.normalize().scale(SPEED));
        this.damage = damage;
    }

    public int state() {
        return entityData.get(STATE);
    }

    public int since() {
        return since;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            since = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        since++;
        if (!(level() instanceof ServerLevel server)) {
            if (state() == FLYING) {
                setPos(position().add(getDeltaMovement()));
            }
            return;
        }
        switch (state()) {
            case FLYING -> fly(server);
            case OPEN -> {
                if (since >= PULL) {
                    implode(server);
                } else {
                    pull(server);
                }
            }
            default -> {
                if (since >= FADE) {
                    discard();
                }
            }
        }
    }

    // ------------------------------------------------------------------ vuelo

    private void fly(ServerLevel server) {
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit instanceof EntityHitResult e && hit.getType() == HitResult.Type.ENTITY) {
            open(e.getEntity().getBoundingBox().getCenter());
        } else if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
            // separada de la pared o del suelo, para que los enemigos puedan juntarse a su alrededor
            Vec3 at = b.getLocation(), n = Vec3.atLowerCornerOf(b.getDirection().getNormal()), out = at.add(n.scale(0.05));
            HitResult back = server.clip(new ClipContext(out, at.add(n.scale(3)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            open(at.add(n.scale(Math.min(1.5D, back.getLocation().distanceTo(at) / 2))));
        } else {
            setPos(position().add(getDeltaMovement()));
            if (since >= FLIGHT || !server.hasChunk(blockPosition().getX() >> 4, blockPosition().getZ() >> 4)) {
                open(position());
            }
        }
    }

    /** Atraviesa a los que no son un blanco (jugadores, mascotas, máquinas propias). Con un jefe sí choca, aunque no le haga nada. */
    @Override
    protected boolean canHitEntity(Entity e) {
        return e instanceof LivingEntity && !(e instanceof Player) && !ally(e) && super.canHitEntity(e);
    }

    /** La abre donde está. Devuelve false si ya estaba abierta. */
    public boolean open() {
        return open(position());
    }

    private boolean open(Vec3 at) {
        if (state() != FLYING || isRemoved() || !(level() instanceof ServerLevel server)) {
            return false;
        }
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
        entityData.set(STATE, OPEN);
        server.playSound(null, at.x, at.y, at.z, ModSounds.SINGULARITY_PULL.get(), SoundSource.PLAYERS, 2.5F, 1.0F);
        return true;
    }

    // ------------------------------------------------------------------ succión

    private void pull(ServerLevel server) {
        AABB area = new AABB(position(), position()).inflate(RADIUS);
        for (Mob m : server.getEntitiesOfClass(Mob.class, area, LivingEntity::isAlive)) {
            if (!caught.contains(m.getUUID())) {
                if (caught.size() >= MAX_TARGETS || !affects(m) || !inRange(m) || !sees(server, m)) {
                    continue;
                }
                caught.add(m.getUUID());
            }
            if (ally(m)) {                                                              // hackeada mientras la arrastraba
                caught.remove(m.getUUID());
            } else if (!GravityShotgunItem.unmovable(m) && m.getBbWidth() <= 3) {
                drag(server, m);
            }
        }
        long now = server.getGameTime();
        for (Projectile p : server.getEntitiesOfClass(Projectile.class, area, p -> p.isAlive() && !(p instanceof SingularityEntity) && VoidBubbleEntity.hostile(p.getOwner()))) {
            Vec3 d = position().subtract(p.position());
            double dist = d.length();
            if (dist > RADIUS) {
                continue;
            }
            if (dist < EAT) {
                server.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY(), p.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
                p.discard();
                continue;
            }
            p.getPersistentData().putLong(PULLED, now + 2);
            p.setDeltaMovement(d.scale(Math.min(1.1D, dist) / dist));
            p.hasImpulse = true;
            p.hurtMarked = true;
        }
    }

    /** Hacia un hueco propio alrededor del centro (si fueran todos al mismo punto se asfixiarían entre ellos), girando al acercarse. */
    private void drag(ServerLevel server, Mob m) {
        if (m.isPassenger()) {
            m.stopRiding();
        }
        long h = m.getUUID().getLeastSignificantBits();
        double a = (h & 1023) / 1023.0 * Math.PI * 2, y = (h >> 10 & 1023) / 1023.0 * 2 - 1, r = Math.sqrt(1 - y * y);
        Vec3 slot = new Vec3(Math.cos(a) * r, y * 0.7, Math.sin(a) * r).scale(1.5D);
        Vec3 d = position().add(slot).subtract(m.getBoundingBox().getCenter());
        double dist = d.length(), speed = Math.min(Math.min(0.3D + since * 0.03D, 0.95D), dist * 0.5D);
        Vec3 v = dist < 1.0E-3 ? Vec3.ZERO : d.scale(speed / dist);
        if (dist > 2) {
            v = v.add(new Vec3(-d.z, 0, d.x).scale(0.22D * speed / dist));
        }
        m.setDeltaMovement(m.getDeltaMovement().lerp(v, 0.5D));
        m.fallDistance = 0;
        m.setOnGround(false);
        m.getNavigation().stop();
        m.hurtMarked = true;
        DredgerClawItem.pin(m, server.getGameTime() + 3);                               // arrastrado no puede atacar
    }

    private void implode(ServerLevel server) {
        Vec3 c = position();
        Entity owner = getOwner();
        int hits = 0;
        for (UUID id : caught) {
            if (!(server.getEntity(id) instanceof Mob m) || !m.isAlive() || ally(m) || !inRange(m)) {
                continue;
            }
            float dmg = (float) (damage * (1 - 0.5 * Math.min(1, m.getBoundingBox().getCenter().distanceTo(c) / RADIUS)));
            m.invulnerableTime = 0;
            if (m.hurt(WeaponDamage.energy(server, owner), dmg)) {
                hits++;
            }
        }
        if (hits > 0 && owner instanceof ServerPlayer p) {
            p.playNotifySound(ModSounds.PISTOL_HIT.get(), SoundSource.PLAYERS, 0.7F, 0.6F);
        }
        server.playSound(null, c.x, c.y, c.z, ModSounds.SINGULARITY_IMPLODE.get(), SoundSource.PLAYERS, 4.0F, 1.0F);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            server.sendParticles(ModParticles.GRAVITY_RING.get(), c.x, c.y, c.z, 0, Math.cos(a), i % 2 == 0 ? 0.5 : -0.5, Math.sin(a), 0.5);
        }
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 80, 0.3, 0.3, 0.3, 0.5);
        caught.clear();
        entityData.set(STATE, IMPLODED);
    }

    // ------------------------------------------------------------------ a quién

    /** De los jugadores: mascotas, máquinas controladas y monturas ocupadas por un jugador. */
    private static boolean ally(Entity e) {
        return NetworkHack.hacked(e) || e instanceof TamableAnimal t && t.isTame() || e.hasPassenger(p -> p instanceof Player);
    }

    /** Jefes: no los mueve ni los hiere (el maniquí de práctica no cuenta como jefe). */
    public static boolean boss(LivingEntity t) {
        return t instanceof OverworldGuardianEntity || t instanceof SiegeSpiderEntity || t instanceof NetherBossEntity || t instanceof BanditChiefEntity
                || !t.canChangeDimensions() && !(t instanceof PracticeDummyEntity);
    }

    private static boolean affects(Mob m) {
        return (m instanceof Enemy || m.getTarget() instanceof Player) && !ally(m) && !boss(m);
    }

    private boolean inRange(Mob m) {
        return m.getBoundingBox().getCenter().distanceTo(position()) <= RADIUS;
    }

    private boolean sees(ServerLevel server, Mob m) {
        for (Vec3 to : new Vec3[]{m.getBoundingBox().getCenter(), m.getEyePosition()}) {
            if (server.clip(new ClipContext(position(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    /** Un proyectil arrastrado ya no choca con nada: va derecho al centro y desaparece. */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        Projectile p = event.getProjectile();
        if (!p.level().isClientSide && p.getPersistentData().getLong(PULLED) >= p.level().getGameTime()) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ entidad

    @Override
    protected void defineSynchedData() {
        entityData.define(STATE, FLYING);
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
