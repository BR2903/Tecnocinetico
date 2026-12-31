package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.nether.NetherBossEntity;
import com.bryanamaya.tecnocinetico.rules.WaterBallistics;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * La Draga: calamar mecánico con el que el Capataz desguazaba barcos. Guarda el nodo del Astillero Sumergido y es
 * el jefe más duro del Overworld (usuario, 2026-12-30): {@link #TOUGHNESS} divide todo el daño que recibe. Pelea directa:
 * <ul>
 *   <li>Seis brazos con vida propia ({@link #ARM_HEALTH}). Cortar uno le quita {@link #CUT_DAMAGE} de la vida y la aturde;
 *       con menos brazos tiene menos ataques, pero va más rápido. No se la puede tener aturdida cortando uno tras otro:
 *       entre aturdimientos pasan al menos {@link #STUN_REST} ticks.</li>
 *   <li>Enfadada (bajo la mitad) encadena dos barridos (tres con menos de un cuarto de la vida) y lanza chatarra en pleno remolino.</li>
 *   <li>{@link DredgerPose#SWEEP Barrido}: pega lo que toca el brazo (se esquiva subiendo o bajando).
 *       {@link DredgerPose#GRAB Agarre}: te lleva a la boca salvo que alguien le haga {@link #FREE_DAMAGE} al brazo.
 *       {@link DredgerPose#WHIRL Remolino}: aspira a quien ve. {@link DredgerPose#SCRAP Chatarra} y
 *       {@link DredgerPose#BITE mordisco}.</li>
 *   <li>Las poses ({@link DredgerPose}) se calculan igual en cliente y servidor: las zonas de golpe siguen al dibujo.
 *       El tirón del remolino y del agarre lo aplica cada cliente a su jugador (si lo mandara el servidor le borraría su
 *       propio impulso al nadar); el daño siempre lo decide el servidor.</li>
 * </ul>
 */
public class DredgerEntity extends NetherBossEntity {

    public static final float ARM_HEALTH = 85.0F, CUT_DAMAGE = 40.0F, FREE_DAMAGE = 16.0F, TOUGHNESS = 1.75F;
    /** Tamaño: todos los alcances de abajo están medidos con el diseño original y se multiplican por esto. */
    private static final double K = DredgerPose.SCALE;
    public static final double WHIRL_RANGE = 24.0D;
    private static final int PARTS_PER_ARM = 4, LEASH = 28, STUN = 26, STUN_REST = 140;

    private static final EntityDataAccessor<Byte> CUT = SynchedEntityData.defineId(DredgerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> ACTIVE = SynchedEntityData.defineId(DredgerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> LOCK = SynchedEntityData.defineId(DredgerEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(DredgerEntity.class, EntityDataSerializers.INT);

    private final DredgerPart[] parts = new DredgerPart[DredgerPose.ARMS * PARTS_PER_ARM + 2];
    /** Pose actual y del tick anterior de cada brazo (en los dos lados). */
    private final float[][] pose = new float[DredgerPose.ARMS][], poseOld = new float[DredgerPose.ARMS][];

    private final float[] armHealth = new float[DredgerPose.ARMS];
    private final int[] blastTick = new int[DredgerPose.ARMS];
    private final Set<UUID> struck = new HashSet<>();
    private int cooldown = 40, sequence, stun, last, detour, stunnedAt = -STUN_REST;
    /** Barridos seguidos que lleva ya, sin contar el primero. */
    private int combo;
    private float freed;

    public DredgerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
        xpReward = 1500;
        toughness = TOUGHNESS;
        setNoGravity(true);
        java.util.Arrays.fill(armHealth, ARM_HEALTH);
        for (int i = 0; i < DredgerPose.ARMS; i++) {
            pose[i] = DredgerPose.target(i, 0, 0, -1, new float[2], 0);
            poseOld[i] = pose[i].clone();
            for (int k = 0; k < PARTS_PER_ARM; k++) {
                parts[i * PARTS_PER_ARM + k] = new DredgerPart(this, i, 1.7F * DredgerPose.SCALE);
            }
        }
        parts[parts.length - 2] = new DredgerPart(this, -1, 2.4F * DredgerPose.SCALE);                      // boca
        parts[parts.length - 1] = new DredgerPart(this, -1, 2.6F * DredgerPose.SCALE);                      // popa
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);                          // las zonas llevan los números siguientes
        lookControl = new LookControl(this) {
            @Override
            public void tick() {}                                                       // el cabeceo lo lleva bossTick
        };
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CUT, (byte) 0);
        entityData.define(ACTIVE, (byte) -1);
        entityData.define(LOCK, new Vector3f());
        entityData.define(HELD, -1);
    }

    @Override
    protected void registerGoals() {}

    // ------------------------------------------------------------------ zonas de golpe

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) {
            for (int i = 0; i < parts.length; i++) {
                if (parts[i] != null) {
                    parts[i].setId(id + i + 1);
                }
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    /** Zona {@code k} (0 = junto al hombro) de un brazo. */
    public DredgerPart armPart(int arm, int k) {
        return parts[arm * PARTS_PER_ARM + k];
    }

    // ------------------------------------------------------------------ contrato con el modelo

    public boolean armCut(int arm) {
        return (entityData.get(CUT) >> arm & 1) != 0;
    }

    public int armsLeft() {
        return DredgerPose.ARMS - Integer.bitCount(entityData.get(CUT) & 63);
    }

    /** Brazo que barre o agarra (-1 = ninguno). */
    public int activeArm() {
        return entityData.get(ACTIVE);
    }

    @Nullable
    public Entity held() {
        int id = entityData.get(HELD);
        return id < 0 ? null : level().getEntity(id);
    }

    public float poseAngle(int arm, int k, float partial) {
        return Mth.lerp(partial, poseOld[arm][k], pose[arm][k]);
    }

    private Vec3 world(double[] model) {
        double[] w = DredgerPose.toWorld(model, getYRot(), getXRot());
        return position().add(w[0], w[1], w[2]);
    }

    private double[] model(Vec3 at) {
        Vec3 r = at.subtract(position());
        return DredgerPose.toModel(new double[]{r.x, r.y, r.z}, getYRot(), getXRot());
    }

    public Vec3 mouth() {
        return world(new double[]{0, 0, DredgerPose.MOUTH_Z});
    }

    /** Punta de la herramienta de un brazo. */
    public Vec3 tip(int arm) {
        return world(DredgerPose.joints(arm, pose[arm])[DredgerPose.SEGMENTS + 1]);
    }

    private void tickPose() {
        int attack = exposed() || !isAlive() ? DredgerPose.STUNNED : attack(), active = activeArm();
        float t = windup(), age = level().getGameTime() % 72000L;
        Vector3f l = entityData.get(LOCK);
        double[] lock = model(new Vec3(l.x, l.y, l.z));
        for (int i = 0; i < DredgerPose.ARMS; i++) {
            float[] want = DredgerPose.target(i, attack, t, active, DredgerPose.aim(i, lock), age);
            float k = DredgerPose.follow(attack, t, i == active);
            poseOld[i] = pose[i].clone();
            for (int a = 0; a < want.length; a++) {
                pose[i][a] += (want[a] - pose[i][a]) * k;
            }
            double[][] j = DredgerPose.joints(i, pose[i]);
            for (int p = 0; p < PARTS_PER_ARM; p++) {
                double at = 1.2 + p * 1.75;                                             // articulaciones 1,2 · 2,95 · 4,7 · 6,45
                int n = (int) at;
                double f = at - n;
                double[] a = j[n], b = j[n + 1];
                armPart(i, p).place(world(new double[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f}));
            }
        }
        parts[parts.length - 2].place(world(new double[]{0, 0, -17}));
        parts[parts.length - 1].place(world(new double[]{0, 0, 20}));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(9.0D * K);
    }

    // ------------------------------------------------------------------ movimiento (nada; fuera del agua cae)

    @Override
    public void tick() {
        super.tick();
        tickPose();
        if (level().isClientSide) {
            pullLocalPlayer();
        }
    }

    @Override
    protected float tickHeadTurn(float yaw, float amount) {
        yBodyRot = yHeadRot = getYRot();
        return amount;
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) {
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(isInWater() ? getDeltaMovement().scale(0.9) : getDeltaMovement().multiply(0.8, 0.98, 0.8).add(0, -0.06, 0));
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    private void turnTo(Vec3 at, float speed) {
        Vec3 d = at.subtract(position().add(0, DredgerPose.CENTER, 0));
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        setYRot(Mth.approachDegrees(getYRot(), yaw, speed));
        setXRot(Mth.approach(getXRot(), Mth.clamp(pitch, -40, 40), speed * 0.6F));
    }

    /** Se desliza hacia un punto sin salir del agua ni alejarse de su arena. */
    private void swimTo(Vec3 to, double speed) {
        if (home != null) {
            Vec3 c = Vec3.atCenterOf(home), off = to.subtract(c);
            if (off.length() > LEASH) {
                to = c.add(off.normalize().scale(LEASH));
            }
        }
        Vec3 d = to.subtract(position());
        Vec3 want = d.length() < 0.5 ? Vec3.ZERO : d.normalize().scale(speed * Math.min(1, d.length() / 3));
        if (detour > 0) {
            detour--;
            want = want.add(0, speed, 0);                                              // un casco en medio: lo pasa por encima
        } else if (horizontalCollision) {
            detour = 25;
        }
        if (want.y > 0 && !WaterBallistics.inWater(level(), position().add(0, getBbHeight() + 0.6, 0))) {
            want = new Vec3(want.x, 0, want.z);                                        // la superficie es su techo
        }
        if (isInWater()) {
            setDeltaMovement(getDeltaMovement().lerp(want, 0.12));
        }
    }

    private double speed() {
        return 0.24 + 0.02 * (DredgerPose.ARMS - armsLeft()) + (enraged() ? 0.04 : 0);
    }

    // ------------------------------------------------------------------ combate

    @Override
    protected void bossTick(ServerLevel server) {
        if (stun > 0) {
            if (--stun == 0) {
                setExposed(false);
                cooldown = 8;                                                          // se revuelve enseguida
            } else if (stun % 4 == 0) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 2, getZ(), 6, 1.4, 1.0, 1.4, 0.2);
            }
            setDeltaMovement(getDeltaMovement().add(0, isInWater() ? -0.004 : 0, 0));   // se hunde un poco, sin fuerza
            return;
        }
        LivingEntity t = pickTarget();
        if (attack() != 0) {
            tickAttack(server, t);
            return;
        }
        if (t == null) {
            if (home != null) {
                Vec3 h = Vec3.atBottomCenterOf(home);
                swimTo(h, 0.1);
                if (h.distanceTo(position()) > 3) {
                    turnTo(h, 2);
                }
            }
            return;
        }
        Vec3 prey = t.getBoundingBox().getCenter();
        turnTo(prey, 5);
        double keep = (armsLeft() == 0 ? 3.5 : 6.5) * K;                                     // sin brazos tiene que acercarse
        Vec3 away = position().subtract(t.position());
        swimTo(prey.add(flat(away).scale(keep)).add(0, -DredgerPose.CENTER, 0), speed());
        if (--cooldown <= 0) {
            choose(server, t);
        }
    }

    private void choose(ServerLevel server, LivingEntity t) {
        Vec3 prey = t.getBoundingBox().getCenter();
        double dist = prey.distanceTo(position().add(0, DredgerPose.CENTER, 0)) / K;
        sequence++;
        List<Integer> options = new ArrayList<>();
        if (dist < 7.5) {                                                              // la boca va 3 bloques por delante y embiste
            options.add(DredgerPose.BITE);
        }
        if (armsLeft() > 0 && dist < 9.0) {
            options.add(DredgerPose.SWEEP);
            if (dist > 3.0) {
                options.add(DredgerPose.GRAB);
            }
        }
        if (dist > 7.0 || !t.isInWater()) {
            options.add(DredgerPose.SCRAP);
        }
        if (sequence % (enraged() ? 3 : 4) == 0 && t.isInWater() && dist * K < WHIRL_RANGE) {
            options = List.of(DredgerPose.WHIRL);
        } else if (options.size() > 1) {
            options.remove((Integer) last);
        }
        if (options.isEmpty()) {
            options = List.of(DredgerPose.SCRAP);
        }
        begin(server, options.get(random.nextInt(options.size())), t);
    }

    /** Empieza un ataque (también lo usan las pruebas). */
    public void begin(ServerLevel server, int attack, LivingEntity t) {
        last = attack;
        struck.clear();
        Vec3 prey = t.getBoundingBox().getCenter();
        int arm = attack == DredgerPose.SWEEP || attack == DredgerPose.GRAB ? pickArm(attack, prey) : -1;
        if (arm < 0 && (attack == DredgerPose.SWEEP || attack == DredgerPose.GRAB)) {
            attack = DredgerPose.BITE;                                                 // ya no le quedan
        }
        int total = switch (attack) {
            case DredgerPose.SWEEP -> 40;
            case DredgerPose.GRAB -> 36;
            case DredgerPose.WHIRL -> 90;
            case DredgerPose.SCRAP -> 44;
            default -> 34;
        };
        if (attack != DredgerPose.WHIRL) {
            total = Math.round(total * (1 - 0.04F * (DredgerPose.ARMS - armsLeft())) * (enraged() ? 0.88F : 1));
        }
        entityData.set(ACTIVE, (byte) arm);
        lock(prey);
        setAttack(attack, total);
        SoundEvent sound = attack == DredgerPose.WHIRL ? SoundEvents.ELDER_GUARDIAN_CURSE : attack == DredgerPose.BITE ? ModSounds.SIEGE_ROAR.get()
                : SoundEvents.PISTON_EXTEND;
        server.playSound(null, blockPosition(), sound, SoundSource.HOSTILE, attack == DredgerPose.WHIRL ? 2.0F : 3.0F, 0.6F);
    }

    /** El brazo sano más cercano al objetivo; en el barrido, uno al azar. */
    private int pickArm(int attack, Vec3 prey) {
        int best = -1;
        double score = Double.MAX_VALUE;
        double[] p = model(prey);
        for (int i = 0; i < DredgerPose.ARMS; i++) {
            if (armCut(i)) {
                continue;
            }
            float[] b = DredgerPose.BASE[i];
            double s = attack == DredgerPose.SWEEP ? random.nextDouble() : Math.abs(p[0] - b[0]) + Math.abs(p[1] - b[1]);
            if (s < score) {
                score = s;
                best = i;
            }
        }
        return best;
    }

    private void lock(Vec3 at) {
        entityData.set(LOCK, at.toVector3f());
    }

    private void tickAttack(ServerLevel server, @Nullable LivingEntity t) {
        int left = windupLeft() - 1;
        setWindupLeft(left);
        float p = windup();
        int attack = attack();
        boolean warning = p < DredgerPose.HIT;
        if (t != null && (attack == DredgerPose.HOLD || attack == DredgerPose.WHIRL || p < 0.55F)) {
            Vec3 prey = t.getBoundingBox().getCenter();
            if (attack != DredgerPose.HOLD) {
                turnTo(prey, attack == DredgerPose.WHIRL ? 1.2F : 6);
                lock(prey);
            }
            if (attack == DredgerPose.SWEEP || attack == DredgerPose.GRAB) {            // se coloca a su alcance
                swimTo(prey.add(flat(position().subtract(prey)).scale(6.0 * K)).add(0, -DredgerPose.CENTER, 0), speed());
            }
        }
        Vector3f l = entityData.get(LOCK);
        Vec3 lock = new Vec3(l.x, l.y, l.z);
        switch (attack) {
            case DredgerPose.SWEEP -> {
                if (warning) {
                    lamp(server, left);
                } else {
                    sweep(server);
                }
            }
            case DredgerPose.GRAB -> {
                if (warning) {
                    lamp(server, left);
                    if (left % 4 == 0) {
                        ParticleShapes.ring(server, ParticleTypes.ELECTRIC_SPARK, lock, 0.9, 10);
                    }
                } else {
                    grab(server);
                }
            }
            case DredgerPose.HOLD -> hold(server, left);
            case DredgerPose.WHIRL -> {
                whirl(server, p, left);
                if (enraged() && t != null) {                                          // y chatarra a quien nada en contra
                    if (left > 34 && left <= 50 && left % 5 == 0) {
                        ParticleShapes.ring(server, ParticleTypes.ELECTRIC_SPARK, lock, DredgerScrapEntity.RADIUS, 16);
                    } else if (left == 34) {
                        throwScrap(server, lock);
                    }
                }
            }
            case DredgerPose.SCRAP -> {
                if (warning && left % 5 == 0) {
                    ParticleShapes.ring(server, ParticleTypes.ELECTRIC_SPARK, lock, DredgerScrapEntity.RADIUS, 16);
                } else if (!warning && struck.isEmpty()) {
                    struck.add(getUUID());                                             // una sola tanda
                    throwScrap(server, lock);
                }
            }
            case DredgerPose.BITE -> {
                if (warning) {
                    if (left % 3 == 0) {
                        Vec3 m = mouth();
                        server.sendParticles(ParticleTypes.BUBBLE, m.x, m.y, m.z, 12, 1.2, 1.2, 1.2, 0.1);
                    }
                } else {
                    if (isInWater() && p < 0.9F) {
                        setDeltaMovement(lock.subtract(mouth()).scale(0.25).add(getDeltaMovement().scale(0.5)));
                        if (getDeltaMovement().length() > 0.7 * K) {
                            setDeltaMovement(getDeltaMovement().normalize().scale(0.7 * K));
                        }
                    }
                    for (LivingEntity e : victims(mouth(), 2.1 * K)) {
                        if (struck.add(e.getUUID())) {
                            strike(e, 34.0F, 1.1);
                        }
                    }
                }
            }
            default -> {}
        }
        if (left <= 0 && attack() == attack) {
            finish();
            int chain = !enraged() ? 0 : getHealth() < getMaxHealth() / 4 ? 2 : 1;
            combo = attack == DredgerPose.SWEEP && combo < chain && t != null && armsLeft() > 1 ? combo + 1 : 0;
            if (combo > 0) {
                begin(server, DredgerPose.SWEEP, t);                                   // otro brazo, con su propio aviso
            }
        }
    }

    private void finish() {
        release();
        setAttack(0, 0);
        entityData.set(ACTIVE, (byte) -1);
        cooldown = Math.max(8, 26 - 2 * (DredgerPose.ARMS - armsLeft()) - (enraged() ? 6 : 0));
    }

    /** El aviso del brazo: chispas rojas en la punta. */
    private void lamp(ServerLevel server, int left) {
        if (left % 2 == 0) {
            Vec3 at = tip(activeArm());
            server.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new Vector3f(1.0F, 0.17F, 0.12F), 1.6F), at.x, at.y, at.z, 4, 0.3, 0.3, 0.3, 0);
        }
    }

    private boolean valid(LivingEntity e) {
        return e != this && e.isAlive() && !(e instanceof NetherBossEntity) && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    private List<LivingEntity> victims(Vec3 c, double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(radius + 1), e -> valid(e)
                && e.getBoundingBox().distanceToSqr(c) < radius * radius);
    }

    private void strike(LivingEntity e, float damage, double push) {
        if (e.hurt(damageSources().mobAttack(this), damage) && push > 0) {
            Vec3 d = e.position().subtract(position()).normalize().scale(push);
            e.push(d.x, d.y * 0.5 + 0.1, d.z);
            e.hurtMarked = true;
        }
    }

    private void sweep(ServerLevel server) {
        int arm = activeArm();
        if (struck.isEmpty() && struck.add(getUUID())) {
            server.playSound(null, blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.HOSTILE, 3.0F, 0.6F);
        }
        List<LivingEntity> near = victims(position().add(0, DredgerPose.CENTER, 0), 10.5 * K);
        for (int s = 1; s <= 3; s++) {                                                 // tres pasos por tick: la punta va muy rápida
            float[] a = new float[pose[arm].length];
            for (int i = 0; i < a.length; i++) {
                a[i] = Mth.lerp(s / 3F, poseOld[arm][i], pose[arm][i]);
            }
            double[][] j = DredgerPose.joints(arm, a);
            for (LivingEntity e : near) {
                if (DredgerPose.distance(j, model(e.getBoundingBox().getCenter())) < 1.25 * K && struck.add(e.getUUID())) {
                    strike(e, 26.0F, 1.0);
                }
            }
        }
        Vec3 at = tip(arm);
        server.sendParticles(isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.CLOUD, at.x, at.y, at.z, 10, 0.5, 0.5, 0.5, 0.05);
    }

    private void grab(ServerLevel server) {
        int arm = activeArm();
        double[][] j = DredgerPose.joints(arm, pose[arm]);
        for (LivingEntity e : victims(tip(arm), 5 * K)) {
            if ((e instanceof Player || e instanceof com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity) && DredgerPose.distance(j, model(e.getBoundingBox().getCenter())) < 1.1 * K) {
                freed = 0;
                entityData.set(HELD, e.getId());
                setAttack(DredgerPose.HOLD, 80);
                server.playSound(null, e.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 2.0F, 0.5F);
                strike(e, 6.0F, 0);
                return;
            }
        }
    }

    private void hold(ServerLevel server, int left) {
        Entity e = held();
        if (!(e instanceof LivingEntity prey) || !valid(prey) || armCut(activeArm()) || prey.distanceTo(this) > 16 * K) {
            finish();
            return;
        }
        if (left > 0) {
            if (left % 20 == 0) {
                strike(prey, 7.0F, 0);
                server.playSound(null, prey.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8F, 1.6F);
            }
            return;
        }
        entityData.set(HELD, -1);
        prey.invulnerableTime = 0;
        strike(prey, 32.0F, 1.2);                                                      // el triturador, y la escupe
        server.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    private void release() {
        entityData.set(HELD, -1);
    }

    private boolean whirlReaches(LivingEntity e) {
        Vec3 m = mouth(), c = e.getBoundingBox().getCenter();
        return e.isInWater() && c.distanceTo(m) < WHIRL_RANGE
                && level().clip(new ClipContext(m, c, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void whirl(ServerLevel server, float p, int left) {
        Vec3 m = mouth();
        if (left % 2 == 0) {
            Vec3 out = Vec3.directionFromRotation(getXRot(), getYRot());
            for (int i = 0; i < 10; i++) {                                             // cono de burbujas que se cierra en la boca
                double d = 2 + random.nextDouble() * 16, a = tickCount * 0.35 + d * 0.8 + i * 0.63, r = d * 0.35;
                Vec3 side = out.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(out);
                Vec3 at = m.add(out.scale(d)).add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
                Vec3 v = m.subtract(at).normalize().scale(0.5);
                server.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 0, v.x, v.y, v.z, 1);
            }
        }
        if (p < 0.3F) {
            return;
        }
        if (left % 10 == 0) {
            server.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 1.6F, 0.5F);
            for (LivingEntity e : victims(m, 2.3 * K)) {
                strike(e, 11.0F, 0);
            }
        }
        for (LivingEntity e : victims(m, WHIRL_RANGE)) {                               // a los jugadores los mueve su cliente
            if (!(e instanceof Player) && whirlReaches(e)) {
                e.setDeltaMovement(e.getDeltaMovement().add(m.subtract(e.position()).normalize().scale(0.03)));
            }
        }
    }

    /** Solo en el cliente: el tirón del remolino y el del agarre sobre el jugador de esta pantalla. */
    private void pullLocalPlayer() {
        int attack = attack();
        if (attack != DredgerPose.WHIRL && attack != DredgerPose.HOLD) {
            return;
        }
        for (Player p : level().players()) {
            if (!p.isLocalPlayer() || !valid(p)) {
                continue;
            }
            Vec3 c = p.getBoundingBox().getCenter();
            if (attack == DredgerPose.HOLD) {
                if (entityData.get(HELD) == p.getId() && activeArm() >= 0) {
                    Vec3 d = tip(activeArm()).subtract(c).scale(0.4);
                    p.setDeltaMovement(d.length() > 1.3 ? d.normalize().scale(1.3) : d);
                }
            } else if (windup() > 0.3F && whirlReaches(p)) {
                Vec3 d = mouth().subtract(c);
                double pull = 0.031 - 0.0007 * d.length();                              // nadando deprisa se sale; parado, no
                p.setDeltaMovement(p.getDeltaMovement().add(d.normalize().scale(d.length() < 1 ? 0 : pull)));
            }
        }
    }

    private void throwScrap(ServerLevel server, Vec3 lock) {
        Vec3 from = mouth().add(0, 1.2 * K, 0);
        int pieces = enraged() ? 5 : 3;
        for (int i = 0; i < pieces; i++) {
            double a = i * Math.PI * 2 / pieces, r = i == 0 ? 0 : 3.2;
            Vec3 to = lock.add(Math.cos(a) * r, i == 0 ? 0 : 0.8, Math.sin(a) * r);
            server.addFreshEntity(new DredgerScrapEntity(this, from, to, 24 + 3 * i));
        }
        server.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    /** Un trozo de chatarra revienta en {@code at}. */
    void scrapBurst(Vec3 at) {
        if (!(level() instanceof ServerLevel server) || !isAlive()) {
            return;
        }
        for (LivingEntity e : victims(at, DredgerScrapEntity.RADIUS)) {
            strike(e, 21.0F, 0.5);
        }
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState()), at.x, at.y, at.z, 24, 0.6, 0.6, 0.6, 0.1);
        server.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        server.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    // ------------------------------------------------------------------ daño

    @Override
    protected float baseToughness() {
        return TOUGHNESS;
    }

    @Override
    protected float exposedMultiplier() {
        return 1.5F;
    }

    /** Golpe en una zona: el casco es el cuerpo; un brazo gasta su propia vida. */
    boolean hurtPart(DredgerPart part, DamageSource source, float amount) {
        if (part.arm < 0) {
            return hurt(source, amount);
        }
        if (level().isClientSide || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.getEntity() == this) {
            return false;
        }
        int arm = part.arm;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {                                  // una explosión alcanza varias zonas del mismo brazo
            if (blastTick[arm] == tickCount) {
                return false;
            }
            blastTick[arm] = tickCount;
        }
        fought(source);
        float dealt = amount / toughness;
        armHealth[arm] -= dealt;
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, part.getX(), part.getY(0.5), part.getZ(), 6, 0.4, 0.4, 0.4, 0.2);
            server.playSound(null, part.blockPosition(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 1.2F, 1.3F);
            if (armHealth[arm] <= 0) {
                cut(server, arm, source);
            } else if (attack() == DredgerPose.HOLD && arm == activeArm() && (freed += dealt) >= FREE_DAMAGE / toughness) {
                server.playSound(null, part.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
                finish();
            }
        }
        return true;
    }

    private void cut(ServerLevel server, int arm, DamageSource source) {
        for (int k = 0; k < PARTS_PER_ARM; k++) {
            DredgerPart p = armPart(arm, k);
            server.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY(0.5), p.getZ(), 1, 0, 0, 0, 0);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.YELLOW_CONCRETE.defaultBlockState()), p.getX(), p.getY(0.5), p.getZ(), 18, 0.6, 0.6, 0.6, 0.1);
        }
        Vec3 at = armPart(arm, 1).position();
        entityData.set(CUT, (byte) (entityData.get(CUT) | 1 << arm));
        net.minecraft.world.entity.item.ItemEntity scrap = new net.minecraft.world.entity.item.ItemEntity(level(), at.x, at.y, at.z,
                new ItemStack(ModItems.SCRAP_METAL.get(), 3 + random.nextInt(3)));
        level().addFreshEntity(scrap);
        server.playSound(null, blockPosition(), SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 3.0F, 0.6F);
        server.playSound(null, blockPosition(), ModSounds.SIEGE_ROAR.get(), SoundSource.HOSTILE, 3.0F, 1.3F);
        boolean stuns = stun == 0 && tickCount - stunnedAt >= STUN_REST;
        if (stuns || arm == activeArm()) {
            finish();
        }
        // la herida: siempre la misma parte de su vida, sin armadura; si la mata, muere por quien cortó
        if (getHealth() - CUT_DAMAGE <= 0) {
            setHealth(1.0F);
            invulnerableTime = 0;
            hurt(source, 1000.0F);
            return;
        }
        setHealth(getHealth() - CUT_DAMAGE);
        if (stuns) {
            stun = STUN;
            stunnedAt = tickCount;
            setExposed(true);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && getTarget() == null && source.getEntity() instanceof Player p && valid(p)) {
            setTarget(p);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        release();
        super.die(source);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + DredgerPose.CENTER, getZ(), 4, 2.5, 1.0, 2.5, 0);
            server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.6F);
        }
    }

    @Override
    protected String defeatMessage() {
        return "message.tecnocinetico.dredger_defeated";
    }

    /** Un Casco Presurizado (pieza del Caza) y una Garra de la Draga por jugador que luchó; el resto, más y mejores piezas que los otros jefes del Overworld. Sin titanio (va después del Nether). */
    @Override
    protected void loot(int players) {
        for (int i = 0; i < players; i++) {
            drop(new ItemStack(ModItems.PRESSURE_HULL.get()));
            drop(new ItemStack(ModItems.DREDGER_CLAW.get()));
        }
        drop(new ItemStack(ModItems.CORE_PROCESSOR.get(), 2 + 2 * players));
        drop(new ItemStack(ModItems.KINETIC_SERVO.get(), 4 + 2 * players));
        drop(new ItemStack(ModItems.PRECISION_MECHANISM.get(), 4 + 2 * players));
        drop(new ItemStack(ModItems.INERCITA_PLATE.get(), 20 + random.nextInt(9)));
        drop(new ItemStack(Items.DIAMOND, 10 + random.nextInt(6)));
        drop(new ItemStack(ModItems.CINETRITE_INGOT.get(), 10 + random.nextInt(7)));
        drop(new ItemStack(ModItems.HARPOON_BOLT.get(), 16));
        drop(new ItemStack(ModItems.SCRAP_METAL.get(), 24 + random.nextInt(9)));
        drop(new ItemStack(Items.IRON_INGOT, 24 + random.nextInt(9)));
        drop(new ItemStack(Items.COPPER_INGOT, 24 + random.nextInt(9)));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SIEGE_ROAR.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("CutArms", entityData.get(CUT));
        for (int i = 0; i < armHealth.length; i++) {
            tag.putFloat("Arm" + i, armHealth[i]);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(CUT, tag.getByte("CutArms"));
        for (int i = 0; i < armHealth.length; i++) {
            if (tag.contains("Arm" + i)) {
                armHealth[i] = tag.getFloat("Arm" + i);
            }
        }
    }
}
