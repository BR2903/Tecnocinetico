package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.custom.CoreShots;
import com.bryanamaya.tecnocinetico.entity.custom.DroneEntity;
import com.bryanamaya.tecnocinetico.entity.custom.SwarmBodyEntity;
import com.bryanamaya.tecnocinetico.entity.swarm.HiveNodeEntity;
import com.bryanamaya.tecnocinetico.entity.swarm.SwarmWaspEntity;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** Guardianes locales, no la IA final. Vigía aéreo (rayos/pulsos) y Matriarca terrestre (embestidas/bombardeo). */
public class OverworldGuardianEntity extends Monster {
    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(OverworldGuardianEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> BROKEN = SynchedEntityData.defineId(OverworldGuardianEntity.class, EntityDataSerializers.BYTE);
    private final ServerBossEvent bar;
    @Nullable private BlockPos console;
    @Nullable private BlockPos home;
    private int cooldown = 40, charge, attacks, lonely, stun, rushing, volley, volleyTimer;
    private int retreatTicks, summonCooldown = 80;
    private final java.util.Set<java.util.UUID> minions = new java.util.HashSet<>();
    private final float[] capacitorDamage = new float[2];
    private final java.util.Set<java.util.UUID> rushed = new java.util.HashSet<>();
    private Vec3 lock = Vec3.ZERO;

    /** Vigía: vida propia de cada condensador, tope por golpe y lo que tarda en volver a volar tras perder uno. */
    public static final int CAPACITOR_HEALTH = 60, CAPACITOR_MAX_HIT = 25, WATCHER_STUN = 100;
    /** Tras el pulso EMP sigue con los párpados cerrados (no ve ni gira): la ocasión de ponerse detrás. */
    private static final int WATCHER_BLIND = 50, MODE_BLIND = 6, MODE_DIVE = 7;
    /** Orden de sus ataques: 0 ráfaga, 1 bombardeo, 2 barrido, 3 EMP, 4 picado. */
    private static final int[] WATCHER_CYCLE = {0, 4, 1, 2, 4, 3};
    private static final int DIVE_TICKS = 60;
    private Vec3 diveDir = Vec3.ZERO;
    private boolean climbing;
    /** Boca (eje del cañón) y centro del condensador en el modelo; tools/watcher_gen.py comprueba que coinciden con el dibujo. */
    private static final Vec3 WATCHER_GUN = new Vec3(10, 23.4, -4), WATCHER_CAPACITOR = new Vec3(7.6, 4.2, 16.6);
    private int blind;

    public OverworldGuardianEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
        xpReward = 400;
        setPersistenceRequired();
        setMaxUpStep(1.5F);
        setNoGravity(isWatcher());
    }

    public boolean isWatcher() { return getType() == ModEntities.NETWORK_WATCHER.get(); }
    /** Matriarca: modos propios para el dibujo (embistiendo y bajando los puños) y crías fuera (cápsulas vacías en la espalda). */
    private static final int MODE_RUSH = 8, MODE_SLAM = 9;
    private static final EntityDataAccessor<Byte> BROOD = SynchedEntityData.defineId(OverworldGuardianEntity.class, EntityDataSerializers.BYTE);
    /** El secuestro: 10 abre los brazos, 11 se lanza a agarrar. La reja de la incubadora: 0 entera, 1 dañada, 2 rota (sin ella no agarra). */
    private static final int MODE_REACH = 10, MODE_GRAB = 11;
    public static final int CAGE_HEALTH = 60, CAGE_MAX_HIT = 12, HOLD_TICKS = 160, CAGE_REPAIR = 600, CAGE_STUN = 80;
    private static final EntityDataAccessor<Byte> CAGE = SynchedEntityData.defineId(OverworldGuardianEntity.class, EntityDataSerializers.BYTE);
    /** Orden de sus ataques: 0 embestida, 1 golpe al suelo, 2 secuestro. */
    private static final int[] MATRIARCH_CYCLE = {0, 1, 2, 1};
    @Nullable private LivingEntity held;
    private int holdTicks, cageRepair, matriarchKind;
    private float cageDamage;
    public int cage() { return entityData.get(CAGE); }
    public boolean holds(Entity e) { return held == e && e.getVehicle() == this; }
    public int broodOut() { return entityData.get(BROOD); }
    public int mode() { return entityData.get(MODE); }
    public boolean capacitorBroken(int i) { return (entityData.get(BROKEN) & (1 << i)) != 0; }
    /** Le queda menos de la mitad de vida: parpadea. */
    public boolean capacitorDamaged(int i) { return (entityData.get(BROKEN) & (4 << i)) != 0; }
    private int brokenCapacitors() { return (capacitorBroken(0) ? 1 : 0) + (capacitorBroken(1) ? 1 : 0); }
    public boolean stunned() { return stun > 0; }
    public boolean ownsMinion(java.util.UUID id) { return minions.contains(id); }
    public int phase() { return getHealth() > getMaxHealth() * .6F ? 1 : getHealth() > getMaxHealth() * .3F ? 2 : 3; }
    public void setConsole(BlockPos p) { console = p; home = blockPosition(); }

    public static AttributeSupplier.Builder attributes(boolean watcher) {
        // v2: por debajo de los jefes del Nether (antes armadura 22/12 y golpes de 28: más duros que lo que viene después)
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, watcher ? 700 : 1000).add(Attributes.ARMOR, watcher ? 15 : 16)
                .add(Attributes.ARMOR_TOUGHNESS, watcher ? 6 : 8)
                .add(Attributes.ATTACK_DAMAGE, watcher ? 18 : 22).add(Attributes.MOVEMENT_SPEED, watcher ? .3 : .36)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 40));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData(); entityData.define(MODE, (byte) 0); entityData.define(BROKEN, (byte) 0); entityData.define(BROOD, (byte) 0); entityData.define(CAGE, (byte) 0);
    }
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bar.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bar.removePlayer(p); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean causeFallDamage(float distance, float mult, DamageSource source) { return false; }

    @Override public boolean isAlliedTo(Entity other) {
        if (com.bryanamaya.tecnocinetico.end.NetworkHack.hacked(this) || com.bryanamaya.tecnocinetico.end.NetworkHack.hacked(other)) return false;                    // hackeada: ya no es del Enjambre
        return other instanceof OverworldGuardianEntity || other instanceof SiegeSpiderEntity || other instanceof DroneEntity
                || other instanceof SwarmBodyEntity || other instanceof SwarmWaspEntity || other instanceof HiveNodeEntity || super.isAlliedTo(other);
    }
    @Override public void setTarget(@Nullable LivingEntity t) {
        if (t == null || !isAlliedTo(t)) super.setTarget(t);
    }
    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && isAlliedTo(source.getEntity())) return false;
        if (held != null && !level().isClientSide && amount > 0) hitCage(source, amount);
        int capacitor = isWatcher() && !stunned() ? capacitorHit(source) : -1;
        boolean hurt = super.hurt(source, stunned() ? amount * 1.5F : amount);
        if (hurt && isWatcher() && !stunned() && source.getEntity() instanceof Player player && enemy(player)) {
            setTarget(player);
            if (distanceTo(player) < 6) { retreatTicks = 50; cooldown = Math.min(cooldown, 10); }
        }
        if (hurt && capacitor >= 0 && isAlive()) {
            capacitorDamage[capacitor] += Math.min(CAPACITOR_MAX_HIT, amount);
            if (capacitorDamage[capacitor] >= CAPACITOR_HEALTH / 2F) entityData.set(BROKEN, (byte) (entityData.get(BROKEN) | (4 << capacitor)));
            if (capacitorDamage[capacitor] < CAPACITOR_HEALTH) {
                if (level() instanceof ServerLevel server) {
                    Vec3 p = capacitorPosition(capacitor);
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 8, .3, .3, .3, .1);
                }
            } else {
                entityData.set(BROKEN, (byte) (entityData.get(BROKEN) | (1 << capacitor)));
                stun = WATCHER_STUN; charge = 0; volley = 0; rushing = 0; blind = 0;
                entityData.set(MODE, (byte) 3);
                cooldown = isWatcher() ? 12 : 32;
                if (level() instanceof ServerLevel server) {
                    Vec3 p = capacitorPosition(capacitor);
                    server.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 24, .25, .25, .25, .1);
                }
                playSound(ModSounds.ANCHOR_STOMP.get(), 3, .8F);
            }
        }
        return hurt;
    }

    /** Punto del modelo del Vigía (x2, girado con el cuerpo) en el mundo. */
    private Vec3 watcherPoint(double x, double y, double z) {
        double k = 2.0 / 16, a = Math.toRadians(180 - yBodyRot);
        x *= -k; z *= k;
        return position().add(x * Math.cos(a) + z * Math.sin(a), (24 - y) * k, -x * Math.sin(a) + z * Math.cos(a));
    }
    /** Centros de los dos condensadores traseros. */
    public Vec3 capacitorPosition(int i) {
        return watcherPoint(i == 0 ? -WATCHER_CAPACITOR.x : WATCHER_CAPACITOR.x, WATCHER_CAPACITOR.y, WATCHER_CAPACITOR.z);
    }
    /** Boca del cañón {@code i} apuntando a {@code aim}. */
    private Vec3 watcherMuzzle(int i, Vec3 aim) {
        Vec3 pivot = watcherPoint(i == 0 ? -WATCHER_GUN.x : WATCHER_GUN.x, WATCHER_GUN.y, WATCHER_GUN.z);
        return pivot.add(aim.subtract(pivot).normalize().scale(2));
    }

    private int capacitorHit(DamageSource source) {
        if (!(source.getEntity() instanceof Player player)) return -1;
        Entity direct = source.getDirectEntity();
        Vec3 impact = direct != null && direct != player ? direct.position() : null;
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        // El blindaje frontal tapa los condensadores: hay que flanquear de verdad, no acertar a través del casco.
        Vec3 rear = capacitorPosition(0).add(capacitorPosition(1)).scale(.5).subtract(position()).multiply(1, 0, 1).normalize();
        Vec3 incoming = (impact != null ? impact : eye).subtract(position()).multiply(1, 0, 1).normalize();
        if (rear.dot(incoming) < .25) return -1;
        int best = -1;
        double distance = .85;
        for (int i = 0; i < 2; i++) {
            if (capacitorBroken(i)) continue;
            Vec3 p = capacitorPosition(i);
            double d = impact != null ? impact.distanceTo(p)
                    : eye.add(look.scale(Math.max(0, p.subtract(eye).dot(look)))).distanceTo(p);
            if (d < distance) { distance = d; best = i; }
        }
        return best;
    }

    private boolean enemy(LivingEntity e) {
        return e != this && e != held && e.isAlive() && !isAlliedTo(e) && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    private final com.bryanamaya.tecnocinetico.entity.boss.BossAnchor antiAir = new com.bryanamaya.tecnocinetico.entity.boss.BossAnchor(this, 0.85D);   // tira a quien vuele cerca
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) return;
        if (home == null) home = blockPosition();
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setColor(phase() == 3 ? BossEvent.BossBarColor.RED : isWatcher() ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.GREEN);
        boolean players = com.bryanamaya.tecnocinetico.util.Fighters.anyone(level(), new net.minecraft.world.phys.AABB(home).inflate(48));
        lonely = players ? 0 : lonely + 1;
        if (lonely > 1200) { discard(); return; }
        if (!isWatcher()) tickCage(server);
        LivingEntity t = getTarget();
        if (held != null && (t == null || t == held)) {                          // con alguien dentro va a por los demás; si no hay nadie, aprieta
            t = server.players().stream().filter(p -> enemy(p) && p.distanceToSqr(this) < 32 * 32)
                    .min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(this))).orElse(null);
            setTarget(t);
        }
        if (t != null && (!enemy(t) || t.distanceToSqr(Vec3.atCenterOf(home)) > 40 * 40)) {
            setTarget(null); t = null;
        }
        if (stun > 0) {
            stun--; entityData.set(MODE, (byte) (stun > 0 ? 3 : 0));
            getNavigation().stop();
            // sin el condensador el anillo se para y cae a plomo: en el suelo se le puede pegar
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x * .5, Math.max(-.6, v.y - .05), v.z * .5);
            if (tickCount % 4 == 0) server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), 3, .3, .3, .3, .02);
            return;
        }
        if (!isWatcher()) antiAir.tick();                                       // el Vigía no: es una pelea aérea
        if (t == null) {
            charge = 0; rushing = 0; volley = 0; blind = 0;
            entityData.set(MODE, (byte) 0);
            getNavigation().stop();
            if (isWatcher()) watcherFlight(null);
            return;
        }
        if (isWatcher()) {
            boolean closed = mode() == 5 || mode() == MODE_BLIND;
            if (closed) setDeltaMovement(getDeltaMovement().scale(.85));                   // con el ojo cerrado se queda donde está
            else if (rushing == 0) {
                getLookControl().setLookAt(t, 25, 60);
                watcherTurn(t);
                watcherFlight(t);
            }
            if (rushing == 0) bladeRing();
            watcherCombat(server, t);
            return;
        }
        getLookControl().setLookAt(t, 25, 25);
        tickMinions(server);
        boolean special = matriarchKind == 1;
        if (rushing > 0) {
            rushing--;
            if (matriarchKind == 2) {
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(.9), this::grabbable))
                    if (getSensing().hasLineOfSight(e) && grab(e)) return;
            } else for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(.8), this::enemy))
                if (rushed.add(e.getUUID())) e.hurt(damageSources().mobAttack(this), 24 + phase() * 3);
            if (rushing == 0 || horizontalCollision) {
                rushing = 0; setDeltaMovement(Vec3.ZERO); finishAttack();
            }
            return;
        }
        if (charge > 0) {
            charge++;
            getNavigation().stop();
            int preparation = 24 - phase() * 2;
            if (charge <= preparation - 10) lock = CoreShots.aimPoint(t);
            if (matriarchKind == 2) {
                if (charge % 2 == 0) ring(server, new Vec3(lock.x, t.getY(), lock.z), 1.8, ParticleTypes.CRIT);
            } else if (!special) CoreShots.laser(this, getEyePosition(), lock);
            else if (charge % 2 == 0) {
                for (Vec3 p : bombardmentCenters()) ring(server, p, 5.5, ParticleTypes.ELECTRIC_SPARK);
            }
            if (special && charge == preparation - 3) entityData.set(MODE, (byte) MODE_SLAM);   // los puños llegan al suelo con el impacto
            if (charge >= preparation) {
                if (special) {
                    // Tres impactos simultáneos, cada uno marcado durante la preparación.
                    for (Vec3 p : bombardmentCenters()) {
                        ring(server, p, 5.5, ParticleTypes.EXPLOSION);
                        areaDamage(p, 5.5, 20 + phase() * 3);
                    }
                    finishAttack();
                } else {
                    Vec3 dir = lock.subtract(position()).multiply(1, 0, 1).normalize();
                    boolean grab = matriarchKind == 2;
                    setDeltaMovement(dir.scale(grab ? 1.25 : 1.5).add(0, .1, 0));
                    rushed.clear(); rushing = grab ? 11 : 14; charge = 0; entityData.set(MODE, (byte) (grab ? MODE_GRAB : MODE_RUSH));
                }
                playSound(ModSounds.ANCHOR_STOMP.get(), 2.5F, .65F);
            }
            return;
        }
        if (cooldown > 0) cooldown--;
        if (distanceTo(t) > 4) com.bryanamaya.tecnocinetico.util.Chase.moveTo(this, t, 1.25);
        else getNavigation().stop();
        if (cooldown <= 0 && getSensing().hasLineOfSight(t) && distanceTo(t) < 20) {
            charge = 1; lock = CoreShots.aimPoint(t);
            matriarchKind = MATRIARCH_CYCLE[Math.floorMod(attacks, MATRIARCH_CYCLE.length)];
            if (matriarchKind == 2 && (held != null || cage() == 2 || !grabbable(t) || distanceTo(t) > 12)) matriarchKind = 0;
            entityData.set(MODE, (byte) (matriarchKind == 2 ? MODE_REACH : matriarchKind == 1 ? 2 : 1));
            playSound(ModSounds.SENTRY_TURRET_CHARGE.get(), 2, .65F);
        }
    }

    /** Mira siempre a su objetivo; mientras prepara o dispara gira mucho más despacio. (Volando, el juego no gira el cuerpo solo.) */
    private void watcherTurn(LivingEntity t) {
        float want = (float) (Math.toDegrees(Math.atan2(t.getZ() - getZ(), t.getX() - getX())) - 90);
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), want, charge > 0 || volley > 0 ? 3 : 8));
        yBodyRot = getYRot();
    }

    /** El anillo de cuchillas corta a quien se acerque volando; parado (aturdido) no. */
    private void bladeRing() {
        if (tickCount % 10 != 0) return;
        Vec3 c = position().add(0, 1.1, 0);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.2, .8, 3.2), this::enemy)) {
            if (e.getBoundingBox().getCenter().subtract(c).horizontalDistance() < 3.2 && e.hurt(damageSources().mobAttack(this), 8))
                e.knockback(1.2, getX() - e.getX(), getZ() - e.getZ());
        }
    }

    /** Mantiene altura y separación también durante cargas y salvas: nunca se queda a esperar junto al jugador. */
    private void watcherFlight(@Nullable LivingEntity target) {
        Vec3 anchor = Vec3.atCenterOf(home);
        double floor = home.getY() - (console == null ? 0 : 4);
        Vec3 want;
        int broken = brokenCapacitors();                                                 // con menos corriente vuela más bajo y más lento
        if (target == null) {
            want = new Vec3(anchor.x, floor + 8, anchor.z);
        } else {
            if (retreatTicks > 0) retreatTicks--;
            Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
            double angle = away.lengthSqr() < .1 ? tickCount * .04 : Math.atan2(away.z, away.x) + .3;      // lo rodea sin parar
            double radius = retreatTicks > 0 || away.lengthSqr() < 49 ? 13 : 9;
            Vec3 horizontal = target.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius)
                    .subtract(anchor).multiply(1, 0, 1);
            if (horizontal.length() > 28) horizontal = horizontal.normalize().scale(28);
            want = new Vec3(anchor.x + horizontal.x, Math.max(floor + 8, target.getY() + 7 + (broken == 0 ? .5 : 0)) - broken + Math.sin(tickCount * .06),
                    anchor.z + horizontal.z);
        }
        Vec3 delta = want.subtract(position());
        Vec3 velocity = delta.lengthSqr() < .01 ? Vec3.ZERO : delta.normalize().scale(Math.min(.85 - .15 * broken, delta.length() * .15));
        if (!level().noCollision(this, getBoundingBox().move(velocity.scale(3)))) {
            Vec3 evade = new Vec3(-velocity.z, .55, velocity.x);
            velocity = level().noCollision(this, getBoundingBox().move(evade.scale(3))) ? evade
                    : new Vec3(velocity.z, .55, -velocity.x);
        }
        setDeltaMovement(getDeltaMovement().lerp(velocity, .25));
    }

    /** Ciclo visible de cuatro ataques distintos; los objetivos se fijan antes de impactar para poder esquivarlos. */
    private void watcherCombat(ServerLevel server, LivingEntity target) {
        if (blind > 0) {
            if (--blind == 0) entityData.set(MODE, (byte) 0);
            return;
        }
        if (rushing > 0) { dive(server, target); return; }
        int kind = WATCHER_CYCLE[Math.floorMod(attacks, WATCHER_CYCLE.length)];
        if (kind == 3 && brokenCapacitors() == 2) { attacks++; return; }                  // sin condensadores no hay pulso
        if (volley > 0) {
            if (kind == 0 && volleyTimer > 5) lock = CoreShots.aimPoint(target);
            Vec3 aim = kind == 2 ? sweepPoint() : lock;
            if (tickCount % 2 == 0) CoreShots.laser(this, getEyePosition(), aim);
            if (--volleyTimer <= 0) {
                Vec3 mouth = watcherMuzzle(volley % 2, aim);                              // un cañón cada vez
                CoreShots.fire(this, mouth, aim.subtract(mouth), 56, 14 + phase() * 2, 0,
                        OverworldGuardianEntity.class, true);
                playSound(ModSounds.PISTOL_FIRE.get(), 2, kind == 2 ? 1.3F : .7F);
                volley--; volleyTimer = kind == 2 ? 3 : 9 - phase();
                if (volley == 0) finishAttack();
            }
            return;
        }
        if (charge > 0) {
            charge++;
            int preparation = kind == 3 ? 28 : 22 - phase() * 2;
            if (kind != 3 && charge <= (kind == 1 ? 6 : preparation - 8)) lock = CoreShots.aimPoint(target);
            if (tickCount % 2 == 0) {
                if (kind == 4) ring(server, lock.add(0, -.8, 0), 3.2, ParticleTypes.CRIT);
                else if (kind == 0 || kind == 2) {
                    CoreShots.laser(this, getEyePosition(), lock);
                    if (kind == 2) for (int side : new int[]{-1, 1})
                        CoreShots.laser(this, getEyePosition(), getEyePosition().add(lock.subtract(getEyePosition()).yRot(side * .52F)));
                } else if (kind == 1) {
                    for (Vec3 p : watcherBombardment()) ring(server, p, 3, ParticleTypes.FLAME);
                } else ring(server, lock, 6, ParticleTypes.ELECTRIC_SPARK);
            }
            if (charge >= preparation) {
                if (kind == 0 || kind == 2) {
                    volley = kind == 2 ? (phase() == 3 ? 9 : 7) : 3 + phase();
                    volleyTimer = 6; charge = 0;
                } else if (kind == 4) {
                    diveDir = lock.add(0, -1.2, 0).subtract(position()).normalize();
                    rushing = DIVE_TICKS; climbing = false; charge = 0; rushed.clear();
                    playSound(ModSounds.SIEGE_ROAR.get(), 2, 1.7F);
                } else {
                    if (kind == 1) for (Vec3 p : watcherBombardment()) {
                        ring(server, p, 3, ParticleTypes.EXPLOSION);
                        areaDamage(p, 3, 18 + phase() * 2);
                    }
                    else {
                        ring(server, lock, 6, ParticleTypes.EXPLOSION);
                        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(lock, lock).inflate(6), this::enemy))
                            if (e.distanceToSqr(lock) < 36 && getSensing().hasLineOfSight(e)
                                    && e.hurt(damageSources().mobAttack(this), 16 + phase() * 2))
                                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                        com.bryanamaya.tecnocinetico.effect.ModEffects.INERTIA_ANCHOR.get(), 40), this);
                    }
                    playSound(ModSounds.ANCHOR_STOMP.get(), 3, kind == 3 ? 1.4F : .8F);
                    finishAttack();
                    if (kind == 3) { blind = WATCHER_BLIND; entityData.set(MODE, (byte) MODE_BLIND); }
                }
            }
            return;
        }
        if (cooldown > 0) cooldown--;
        if (cooldown <= 0 && getSensing().hasLineOfSight(target)) {
            charge = 1; lock = CoreShots.aimPoint(target);
            entityData.set(MODE, (byte) (kind == 0 ? 1 : kind == 1 ? 2 : kind == 2 ? 4 : kind == 3 ? 5 : MODE_DIVE));
            playSound(ModSounds.SENTRY_TURRET_CHARGE.get(), 2, kind == 3 ? .6F : 1.1F);
        }
    }
    /** Picado: baja en línea recta al punto fijado cortando con el anillo, pasa de largo y vuelve a subir. */
    private void dive(ServerLevel server, LivingEntity target) {
        rushing--;
        double speed = 1.15 - .15 * brokenCapacitors();
        if (!climbing) {
            setDeltaMovement(diveDir.scale(speed));
            Vec3 left = lock.subtract(position()).multiply(1, 0, 1);
            if (DIVE_TICKS - rushing > 3 && (verticalCollision || horizontalCollision)
                    || left.dot(diveDir.multiply(1, 0, 1)) <= 0 && getY() <= lock.y || DIVE_TICKS - rushing > 30) climbing = true;
        } else {
            Vec3 flat = diveDir.multiply(1, 0, 1);
            flat = flat.lengthSqr() < .01 ? Vec3.ZERO : flat.normalize().scale(horizontalCollision ? -.4 : .55);
            setDeltaMovement(getDeltaMovement().lerp(new Vec3(flat.x, .75, flat.z), .3));
        }
        Vec3 c = position().add(0, 1.1, 0);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.2, 1.8, 3.2), this::enemy)) {
            if (e.getBoundingBox().getCenter().subtract(c).horizontalDistance() < 3.2 && getSensing().hasLineOfSight(e) && rushed.add(e.getUUID())
                    && e.hurt(damageSources().mobAttack(this), 18 + phase() * 2))
                e.knockback(1.5, getX() - e.getX(), getZ() - e.getZ());
        }
        if (tickCount % 2 == 0) server.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 3, 1.8, .2, 1.8, 0);
        if (rushing == 0 || climbing && getY() > target.getY() + 6) { rushing = 0; finishAttack(); }
    }
    private Vec3 sweepPoint() {
        int total = phase() == 3 ? 9 : 7;
        float angle = -.52F + 1.04F * (total - volley) / (total - 1);
        return getEyePosition().add(lock.subtract(getEyePosition()).yRot(angle));          // a la distancia del objetivo: ahí se cruzan los dos cañones
    }
    private java.util.List<Vec3> watcherBombardment() {
        return java.util.List.of(lock.add(-3, 0, -2), lock.add(3, 0, -2), lock.add(0, 0, 3));
    }

    // ---- el secuestro de la Matriarca: encierra a uno en la incubadora del pecho, le quita vida y se cura hasta que rompen la reja
    private boolean grabbable(LivingEntity e) {
        return enemy(e) && !e.isPassenger() && !e.isVehicle() && e.getBbWidth() <= 1 && e.getBbHeight() <= 2.3F;
    }
    private boolean grab(LivingEntity e) {
        held = e;
        if (!e.startRiding(this, true)) { held = null; return false; }
        holdTicks = HOLD_TICKS; cageDamage = 0; rushing = 0;
        setDeltaMovement(Vec3.ZERO);
        e.hurt(damageSources().mobAttack(this), 6);
        playSound(net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE, 3, .6F);
        finishAttack();
        return true;
    }
    private void tickCage(ServerLevel server) {
        if (cageRepair > 0 && --cageRepair == 0) entityData.set(CAGE, (byte) 0);
        if (held == null) { if (isVehicle()) ejectPassengers(); return; }         // tras recargar el mundo no queda nadie dentro
        if (!held.isAlive() || held.getVehicle() != this || held instanceof Player p && (p.isCreative() || p.isSpectator())) { release(); return; }
        if (holdTicks % 20 == 10) {
            held.hurt(damageSources().mobAttack(this), 3 + phase());
            heal(10);
            server.sendParticles(ParticleTypes.DAMAGE_INDICATOR, held.getX(), held.getY(.6), held.getZ(), 4, .2, .2, .2, .1);
        }
        if (held instanceof ServerPlayer p && holdTicks % 5 == 0)
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.tecnocinetico.matriarch_caught",
                    Math.max(0, Math.round(100 - cageDamage * 100 / CAGE_HEALTH))).withStyle(net.minecraft.ChatFormatting.RED), true);
        if (--holdTicks <= 0) release();                                         // se cansa y lo escupe
    }
    /** Cuentan los golpes de quien está dentro y los que le den por delante desde fuera, aunque sean a la vez. */
    private void hitCage(DamageSource source, float amount) {
        if (!(source.getEntity() instanceof LivingEntity by)) return;
        if (by != held) {
            Vec3 from = (source.getDirectEntity() != null ? source.getDirectEntity() : by).position().subtract(position()).multiply(1, 0, 1);
            double a = Math.toRadians(yBodyRot);
            if (from.x * -Math.sin(a) + from.z * Math.cos(a) <= 0) return;
        }
        cageDamage += Math.min(CAGE_MAX_HIT, amount);
        playSound(net.minecraft.sounds.SoundEvents.ANVIL_LAND, .6F, 1.6F);
        if (cageDamage >= CAGE_HEALTH / 2F) entityData.set(CAGE, (byte) 1);
        if (cageDamage < CAGE_HEALTH) return;
        release();
        entityData.set(CAGE, (byte) 2);
        cageRepair = CAGE_REPAIR; stun = CAGE_STUN; charge = 0; rushing = 0; cooldown = 20;
        entityData.set(MODE, (byte) 3);
        if (level() instanceof ServerLevel server) {
            Vec3 p = womb();
            server.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 24, .5, .6, .5, .2);
        }
        playSound(net.minecraft.sounds.SoundEvents.GLASS_BREAK, 3, .6F);
        playSound(ModSounds.ANCHOR_STOMP.get(), 3, .8F);
    }
    /** Suelta al que esté dentro (también al desconectarse, al parar el servidor y al morir ella). */
    public void release() {
        LivingEntity e = held;
        held = null;
        if (cage() == 1) entityData.set(CAGE, (byte) 0);
        if (e != null && e.getVehicle() == this) e.stopRiding();
    }
    private Vec3 womb() {
        double a = Math.toRadians(yBodyRot);
        return position().add(-Math.sin(a) * .9, 3.1, Math.cos(a) * .9);
    }
    @Override protected void positionRider(Entity rider, Entity.MoveFunction move) {
        if (!hasPassenger(rider)) return;
        Vec3 p = womb();
        move.accept(rider, p.x, getY() + 2.2, p.z);
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        double a = Math.toRadians(yBodyRot);
        for (double r = 3; r > 0; r -= 1) for (int up = 0; up <= 1; up++) {
            Vec3 p = position().add(-Math.sin(a) * r, up, Math.cos(a) * r);
            if (level().noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(p))) return p;
        }
        return position();
    }
    @Override public boolean shouldRiderSit() { return false; }
    /** Quien está dentro puede golpearla. */
    @Override public boolean canRiderInteract() { return true; }
    /** No es una montura: nadie la dirige ni se la lleva al desconectarse. */
    @Override @Nullable public LivingEntity getControllingPassenger() { return null; }
    @Override public boolean hasExactlyOnePlayerPassenger() { return false; }

    private void tickMinions(ServerLevel server) {
        minions.removeIf(id -> !(server.getEntity(id) instanceof MatriarchMinionEntity m) || !m.isAlive());
        entityData.set(BROOD, (byte) minions.size());
        if (--summonCooldown > 0) {
            if (summonCooldown <= 20 && summonCooldown % 4 == 0) {     // aviso: las cápsulas de la espalda sueltan vapor
                double a = Math.toRadians(yBodyRot);
                server.sendParticles(ParticleTypes.CLOUD, getX() + Math.sin(a) * 1.8, getY() + 3.4, getZ() - Math.cos(a) * 1.8, 8, .8, .6, .8, .05);
            }
            return;
        }
        int remaining = Math.min(phase() + 1, 6 - minions.size());
        for (int attempt = 0; attempt < 32 && remaining > 0; attempt++) {
            // salen por la espalda, donde están las cápsulas; si no hay sitio, cada vez más a los lados
            double angle = Math.toRadians(yBodyRot - 90) + (attempt % 2 == 0 ? 1 : -1) * ((attempt + 1) / 2) * Math.PI / 8 + random.nextDouble() * .2;
            int x = (int) Math.floor(getX() + Math.cos(angle) * 4), z = (int) Math.floor(getZ() + Math.sin(angle) * 4);
            for (int dy : new int[]{0, 1, -1, 2, -2}) {
                BlockPos p = new BlockPos(x, (int) Math.floor(getY()) + dy, z);
                if (!level().hasChunkAt(p) || !level().getWorldBorder().isWithinBounds(p)
                        || !level().getBlockState(p.below()).isFaceSturdy(level(), p.below(), net.minecraft.core.Direction.UP)) continue;
                var minion = ModEntities.MATRIARCH_MINION.get().create(level());
                if (minion == null) continue;
                minion.moveTo(x + .5, p.getY(), z + .5, random.nextFloat() * 360, 0);
                if (!level().noCollision(minion) || !level().getEntities(minion, minion.getBoundingBox(), e -> e.isAlive()
                        && !(e instanceof net.minecraft.world.entity.item.ItemEntity)
                        && !(e instanceof net.minecraft.world.entity.ExperienceOrb)).isEmpty()) continue;
                minion.finalizeSpawn(server, server.getCurrentDifficultyAt(p), net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, null, null);
                minion.bind(this);
                if (server.addFreshEntity(minion)) {
                    minions.add(minion.getUUID()); remaining--; entityData.set(BROOD, (byte) minions.size());
                    server.sendParticles(ParticleTypes.SMOKE, x + .5, p.getY() + .3, z + .5, 12, .3, .3, .3, .04);
                }
                break;
            }
        }
        summonCooldown = 280 - phase() * 40; // 12 / 10 / 8 s, sin tocar los ataques actuales de la Matriarca
        playSound(ModSounds.SWARM_BODY_AMBIENT.get(), 2, 1.4F);
    }
    private void clearMinions() {
        if (level() instanceof ServerLevel server) for (var id : minions) {
            Entity e = server.getEntity(id);
            if (e instanceof MatriarchMinionEntity) e.discard();
        }
        minions.clear();
    }

    private void finishAttack() {
        charge = 0; attacks++;
        cooldown = isWatcher() ? 26 - phase() * 6 : 40 - phase() * 8;
        entityData.set(MODE, (byte) 0);
    }
    private java.util.List<Vec3> bombardmentCenters() {
        return java.util.List.of(lock, lock.add(5, 0, 0), lock.add(-5, 0, 0));
    }
    private void areaDamage(Vec3 center, double radius, float damage) {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius), this::enemy)) {
            if (e.distanceToSqr(center) < radius * radius && getSensing().hasLineOfSight(e)) e.hurt(damageSources().mobAttack(this), damage);
        }
    }
    private void ring(ServerLevel server, Vec3 center, double r, net.minecraft.core.particles.SimpleParticleType particle) {
        com.bryanamaya.tecnocinetico.util.ParticleShapes.ring(server, particle, center.add(0, .1, 0), r, 40);
    }
    @Override public void travel(Vec3 input) {
        if (!isWatcher()) { super.travel(input); return; }
        if (isDeadOrDying()) setDeltaMovement(getDeltaMovement().add(0, -.06, 0));         // muerto, cae
        move(MoverType.SELF, getDeltaMovement());
    }
    /** El ojo del Vigía está en el centro de la esfera. */
    @Override protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions size) {
        return isWatcher() ? 1.7F : 4.5F;                                                 // la visera de la Matriarca
    }

    // ---- solo dibujo del Vigía (cliente): párpados, giro del anillo y fuerza con la que gira
    private float lids = 1, lidsOld = 1, spin, spinOld, power = 1, powerOld = 1, dive, diveOld;
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (!isWatcher()) { tickMatriarchPose(); return; }
        lidsOld = lids; spinOld = spin; powerOld = power; diveOld = dive;
        int m = mode();
        boolean off = m == 3 || isDeadOrDying();
        float want = m == 5 || m == MODE_BLIND || isDeadOrDying() || (tickCount + getId()) % 97 < 4 ? 1 : off ? .75F : m == 1 || m == 4 || m == MODE_DIVE ? .35F : .05F;
        lids = net.minecraft.util.Mth.approach(lids, want, .2F);
        power = net.minecraft.util.Mth.approach(power, off ? 0 : 1, .08F);
        dive = net.minecraft.util.Mth.approach(dive, m == MODE_DIVE ? 1 : 0, .1F);
        spin += power * (m == 0 ? .3F : m == MODE_DIVE ? .75F : .42F) * (1 - .25F * brokenCapacitors());
        for (int i = 0; i < 2; i++) if (capacitorBroken(i) && random.nextInt(3) == 0) {
            Vec3 p = capacitorPosition(i);
            level().addParticle(random.nextInt(4) == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 0, .03, 0);
        }
    }
    // ---- solo dibujo de la Matriarca (cliente): prepara la embestida, embiste, puños en alto y cae de rodillas
    private final float[] pose = new float[7], poseOld = new float[7];          // 4 abre los brazos, 5 se lanza a agarrar, 6 sujeta al que lleva dentro
    private void tickMatriarchPose() {
        int m = mode();
        for (int i = 0; i < pose.length; i++) {
            poseOld[i] = pose[i];
            float want = i == 3 ? isDeadOrDying() ? 1 : m == 3 ? .75F : 0
                    : !isDeadOrDying() && (i == 0 ? m == 1 : i == 1 ? m == MODE_RUSH : i == 2 ? m == 2 : i == 4 ? m == MODE_REACH : i == 5 ? m == MODE_GRAB : isVehicle() && m == 0) ? 1 : 0;
            float up = i == 1 || i == 5 ? .25F : i == 3 ? .08F : .1F, down = i == 2 ? .34F : i == 4 ? .25F : .15F;
            pose[i] = net.minecraft.util.Mth.approach(pose[i], want, want > pose[i] ? up : down);
        }
    }
    public float matriarchPose(int i, float partial) { return net.minecraft.util.Mth.lerp(partial, poseOld[i], pose[i]); }
    public float watcherLids(float partial) { return net.minecraft.util.Mth.lerp(partial, lidsOld, lids); }
    public float watcherSpin(float partial) { return net.minecraft.util.Mth.lerp(partial, spinOld, spin); }
    public float watcherDive(float partial) { return net.minecraft.util.Mth.lerp(partial, diveOld, dive); }
    public float watcherPower(float partial) { return net.minecraft.util.Mth.lerp(partial, powerOld, power); }
    @Override public void die(DamageSource source) {
        clearMinions();
        release();
        super.die(source);
        if (!level().isClientSide && console != null && level().getBlockEntity(console) instanceof CoreConsoleBlockEntity c) c.defeated();
    }
    @Override public void remove(RemovalReason reason) {
        if (reason == RemovalReason.DISCARDED || reason == RemovalReason.KILLED) clearMinions();
        if (reason == RemovalReason.DISCARDED && !level().isClientSide && console != null
                && level().getBlockEntity(console) instanceof CoreConsoleBlockEntity c && c.isActive()) c.reset();
        super.remove(reason);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (console != null) tag.put("Console", NbtUtils.writeBlockPos(console));
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        tag.putInt("Attacks", attacks);
        tag.putByte("BrokenCapacitors", entityData.get(BROKEN));
        tag.putFloat("Capacitor0", capacitorDamage[0]); tag.putFloat("Capacitor1", capacitorDamage[1]);
        tag.putInt("Stun", stun);
        tag.putInt("GuardianBalance", 3);
        tag.putInt("SummonCooldown", summonCooldown);
        tag.putInt("MinionCount", minions.size());
        int i = 0;
        for (var id : minions) tag.putUUID("Minion" + i++, id);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getInt("GuardianBalance") < 3) {
            // jefes guardados con valores viejos: pasan a los actuales de attributes() (la v2 los dejaba en los viejos)
            float fraction = getHealth() / getMaxHealth();
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(isWatcher() ? 700 : 1000);
            getAttribute(Attributes.ARMOR).setBaseValue(isWatcher() ? 15 : 16);
            getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(isWatcher() ? 6 : 8);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(isWatcher() ? 18 : 22);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(isWatcher() ? .3 : .36);
            getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64);
            setHealth(getMaxHealth() * fraction);
        }
        if (tag.contains("Console")) console = NbtUtils.readBlockPos(tag.getCompound("Console"));
        if (tag.contains("Home")) home = NbtUtils.readBlockPos(tag.getCompound("Home"));
        attacks = tag.getInt("Attacks");
        summonCooldown = tag.contains("SummonCooldown") ? Math.max(1, Math.min(240, tag.getInt("SummonCooldown"))) : 80;
        minions.clear();
        for (int i = 0; i < Math.min(6, tag.getInt("MinionCount")); i++)
            if (tag.hasUUID("Minion" + i)) minions.add(tag.getUUID("Minion" + i));
        entityData.set(BROKEN, isWatcher() ? tag.getByte("BrokenCapacitors") : 0);
        capacitorDamage[0] = tag.getFloat("Capacitor0"); capacitorDamage[1] = tag.getFloat("Capacitor1");
        stun = isWatcher() ? Math.max(0, Math.min(WATCHER_STUN, tag.getInt("Stun"))) : 0;
        bar.setName(getDisplayName());
    }
}
