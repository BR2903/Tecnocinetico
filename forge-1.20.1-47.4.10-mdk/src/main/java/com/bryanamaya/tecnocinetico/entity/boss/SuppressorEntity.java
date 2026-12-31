package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity;
import com.bryanamaya.tecnocinetico.nether.NetherBossEntity;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import com.bryanamaya.tecnocinetico.util.Chase;
import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * El Supresor: el último Warden, modificado y encerrado por el Capataz. El jefe más duro de Overworld, Nether y End.
 * <ul>
 *   <li><b>Escudo</b> (coraza del pecho cerrada): solo recibe {@link #SHIELD_FACTOR} del daño. Lo alimentan cuatro
 *       {@link ContainmentAnchorEntity anclas}: late una cada vez, y hay que girar su volante para desviarla. Con
 *       {@link #NEEDED} seguidas cae; si se acaba el tiempo ({@link #sequenceTicks()}), se reinician en otro orden.</li>
 *   <li><b>Expuesto</b>: aturdido con el corazón al aire, recibe {@link #EXPOSED_MULTIPLIER}. Después usa el Anclaje
 *       Sónico ({@link SuppressorPose#RESEAL}) y el escudo vuelve.</li>
 *   <li><b>Ataques</b>: taladro (rompe la guardia de los escudos de mano), zarpazo, Pulso de Eco (onda por el suelo: se
 *       esquiva desde más alto o saltándola) y embestida.</li>
 *   <li><b>Furia</b> (bajo el 50 %): más rápido, encadena la embestida con el pulso y gana el rugido sónico, que
 *       atraviesa paredes y armadura.</li>
 * </ul>
 * En su mina ({@link ContainmentRig}) hay además una grúa: su carga lo aturde {@link #STUN_TICKS} y le deja la coraza
 * entreabierta. Las anclas no se guardan con el mundo: el jefe recuerda sus sitios ({@link #setAnchorSpots}) y las repone. Con el
 * huevo busca él mismo cuatro sitios a su alrededor.
 */
public class SuppressorEntity extends NetherBossEntity {

    public static final float TOUGHNESS = 2.0F, SHIELD_FACTOR = 0.12F, EXPOSED_MULTIPLIER = 1.5F;
    public static final float DRILL_DAMAGE = 38.0F, CLAW_DAMAGE = 28.0F, ECHO_DAMAGE = 30.0F, CHARGE_DAMAGE = 36.0F, ROAR_DAMAGE = 14.0F;
    /** Bajo la carga de la grúa: rato aturdido, golpe y daño que recibe con la coraza entreabierta. */
    public static final int STUN_TICKS = 120;
    public static final float CRUSH_DAMAGE = 120.0F, STUN_FACTOR = 0.5F;
    public static final int NEEDED = 3, EXPOSED_TICKS = 240, EXPOSED_TICKS_ENRAGED = 180;
    public static final double ECHO_RANGE = 17.0D, ROAR_RANGE = 24.0D;
    /** Ticks de la caída al morir. */
    public static final int DEATH_TICKS = 70;
    private static final int CHARGE_END = 54, ANCHOR_DISTANCE = 11;

    private static final EntityDataAccessor<Boolean> SHIELD = SynchedEntityData.defineId(SuppressorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> LINKED = SynchedEntityData.defineId(SuppressorEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> STUNNED = SynchedEntityData.defineId(SuppressorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.18F, 0.14F), 1.3F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.3F, 0.88F, 0.85F), 1.0F);

    // escudo
    private final ContainmentAnchorEntity[] anchors = new ContainmentAnchorEntity[4];
    private final List<BlockPos> spots = new ArrayList<>();
    private int[] order = {0, 1, 2, 3};
    private int step, sequenceLeft = -1, exposedLeft;
    // mina
    @Nullable
    private ContainmentRig rig;
    private boolean rigChecked;
    private int stunLeft;
    // ataques
    private float time;
    private int cooldown = 60, sequence;
    private Vec3 lock = Vec3.ZERO;
    private final Set<UUID> struck = new HashSet<>();
    /** Radio de la onda del Pulso de Eco; negativo: no hay. */
    private double wave = -1;
    private Vec3 waveCenter = Vec3.ZERO;
    private final Set<UUID> waved = new HashSet<>();
    private int lastClank;

    public SuppressorEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
        toughness = TOUGHNESS;
        xpReward = 1200;
        setMaxUpStep(1.5F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, CLAW_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.29D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SHIELD, true);
        entityData.define(LINKED, (byte) 0);
        entityData.define(STUNNED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected float baseToughness() {
        return TOUGHNESS;
    }

    @Override
    protected float exposedMultiplier() {
        return EXPOSED_MULTIPLIER;
    }

    @Override
    protected String defeatMessage() {
        return "message.tecnocinetico.suppressor_defeated";
    }

    public boolean shielded() {
        return entityData.get(SHIELD);
    }

    /** Luz de la coraza de esa ancla: encendida mientras lo alimente. */
    public boolean lightOn(int anchor) {
        return shielded() && (entityData.get(LINKED) & 1 << anchor) == 0;
    }

    // ------------------------------------------------------------------ mina

    /** La instalación de su mina, o null (con el huevo). */
    @Nullable
    public ContainmentRig rig() {
        return rig;
    }

    public boolean stunned() {
        return entityData.get(STUNNED);
    }

    @Override
    public void setConsole(BlockPos pos) {
        super.setConsole(pos);
        if (level() instanceof ServerLevel server) {
            restart(server);
            begin(server, SuppressorPose.RESEAL, null);                                    // despierta cerrando la coraza
        }
    }

    /** Le cae encima la carga de la grúa. Devuelve si lo ha aturdido (expuesto o cerrando la coraza, no). */
    boolean crush(ServerLevel server, Entity load) {
        if (!isAlive() || attack() == SuppressorPose.RESEAL) {
            return false;
        }
        boolean stun = exposedLeft <= 0;
        if (stun) {
            stunLeft = STUN_TICKS;
            entityData.set(STUNNED, true);
            setAttack(0, 0);
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            server.playSound(null, blockPosition(), SoundEvents.WARDEN_HURT, SoundSource.HOSTILE, 5.0F, 0.6F);
        }
        invulnerableTime = 0;
        hurt(damageSources().fallingBlock(load), CRUSH_DAMAGE);
        return stun;
    }

    void announce(String key) {
        tell(key, ChatFormatting.GOLD);
    }

    /** Aparta la carga de la grúa en vez de chocar con ella. */
    @Override
    public boolean canCollideWith(Entity other) {
        return !(other instanceof CraneLoadEntity) && super.canCollideWith(other);
    }

    // ------------------------------------------------------------------ anclas

    /** Sitios fijos de las anclas (la mina). Hay que llamarlo antes de su primer tick. */
    public void setAnchorSpots(List<BlockPos> at) {
        spots.clear();
        spots.addAll(at.subList(0, Math.min(4, at.size())));
    }

    @Nullable
    public ContainmentAnchorEntity anchor(int i) {
        return anchors[i];
    }

    /** Ancla que late ahora (la única que se puede desviar), o -1. */
    public int activeAnchor() {
        return shielded() && attack() != SuppressorPose.RESEAL ? order[Math.min(step, 3)] : -1;
    }

    boolean isLinked(int anchor) {
        return (entityData.get(LINKED) & 1 << anchor) != 0;
    }

    /** Tiempo para completar la secuencia: más si peleas en solitario, menos en furia. */
    public int sequenceTicks() {
        int base = toughness <= TOUGHNESS ? 800 : 600;
        return enraged() ? base * 3 / 4 : base;
    }

    private void findSpots(ServerLevel server) {
        for (int i = 0; i < 4; i++) {
            BlockPos found = null;
            for (int d = ANCHOR_DISTANCE; d >= 4 && found == null; d--) {
                double a = Math.PI / 4 + Math.PI / 2 * i;
                BlockPos at = BlockPos.containing(getX() + Math.cos(a) * d, getY(), getZ() + Math.sin(a) * d);
                for (int dy = 0; dy <= 5 && found == null; dy++) {
                    for (int s = dy == 0 ? 1 : -1; s <= 1 && found == null; s += 2) {
                        BlockPos p = at.above(dy * s);
                        AABB box = new AABB(p).inflate(0.1, 0, 0.1).expandTowards(0, 1.4, 0).move(0, 0.01, 0);
                        if (server.getBlockState(p.below()).isFaceSturdy(server, p.below(), net.minecraft.core.Direction.UP) && server.noCollision(box)) {
                            found = p;
                        }
                    }
                }
            }
            spots.add(found != null ? found : blockPosition());
        }
    }

    private void tickAnchors(ServerLevel server) {
        if (spots.size() < 4) {
            spots.clear();
            findSpots(server);
        }
        int active = activeAnchor();
        for (int i = 0; i < 4; i++) {
            ContainmentAnchorEntity a = anchors[i];
            if (a == null || a.isRemoved()) {
                BlockPos p = spots.get(i);
                if (!server.isLoaded(p)) {
                    continue;
                }
                a = anchors[i] = ModEntities.CONTAINMENT_ANCHOR.get().create(server);
                a.bind(this);
                Vec3 out = Vec3.atBottomCenterOf(p).subtract(position());
                a.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, (float) (Mth.atan2(out.z, out.x) * Mth.RAD_TO_DEG) + 90.0F, 0);   // volante hacia él
                server.addFreshEntity(a);
            }
            boolean linked = (entityData.get(LINKED) & 1 << i) != 0;
            a.setState(linked ? ContainmentAnchorEntity.LINKED : !shielded() ? ContainmentAnchorEntity.OFF
                    : i == active ? ContainmentAnchorEntity.PULSING : ContainmentAnchorEntity.FEEDING);
            if (shielded() && (tickCount + i * 5) % 20 == 0) {                             // el cable de energía hasta el pecho
                ParticleShapes.line(server, linked ? CYAN : RED, a.lamp(), linked ? a.lamp().add(0, 3, 0) : heart(), linked ? 8 : 22);
            }
        }
        if (stunLeft > 0) {
            return;                                                                  // aturdido: el reloj de las anclas se para
        }
        if (sequenceLeft > 0 && shielded() && --sequenceLeft == 0) {
            restart(server);
            tell("message.tecnocinetico.suppressor_reset", ChatFormatting.RED);
            server.playSound(null, blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 4.0F, 0.6F);
        } else if (sequenceLeft > 0 && sequenceLeft <= 200 && sequenceLeft % 20 == 0) {
            server.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.HOSTILE, 3.0F, sequenceLeft <= 100 ? 1.4F : 1.0F);
        }
    }

    /** Vuelve a alimentar todas las anclas, en otro orden. */
    private void restart(ServerLevel server) {
        entityData.set(LINKED, (byte) 0);
        step = 0;
        sequenceLeft = -1;
        for (int i = 3; i > 0; i--) {
            int j = random.nextInt(i + 1), k = order[i];
            order[i] = order[j];
            order[j] = k;
        }
        for (ContainmentAnchorEntity a : anchors) {
            if (a != null) {
                a.resetTurns();
            }
        }
    }

    /** Un jugador gira el volante de un ancla. Devuelve si le ha servido. */
    boolean turn(ContainmentAnchorEntity a, Player p) {
        if (!(level() instanceof ServerLevel server) || !isAlive() || activeAnchor() < 0) {
            return false;
        }
        int i = activeAnchor();
        if (anchors[i] != a) {                                                       // otra: descarga
            p.hurt(damageSources().lightningBolt(), 4.0F);
            ParticleShapes.jaggedLine(server, RED, a.lamp(), p.getEyePosition(), 8, 0.5F);
            p.displayClientMessage(Component.translatable("message.tecnocinetico.suppressor_wrong").withStyle(ChatFormatting.RED), true);
            return false;
        }
        fighters(p);
        if (sequenceLeft < 0) {
            sequenceLeft = sequenceTicks();
        }
        if (!a.addTurn()) {
            return true;
        }
        entityData.set(LINKED, (byte) (entityData.get(LINKED) | 1 << i));
        step++;
        server.playSound(null, a.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 3.0F, 0.7F + 0.2F * step);
        ParticleShapes.jaggedLine(server, CYAN, a.lamp(), heart(), 24, 0.8F);
        if (step >= NEEDED) {
            expose(server);
        } else {
            tell(Component.translatable("message.tecnocinetico.suppressor_link", step, NEEDED, sequenceLeft / 20).withStyle(ChatFormatting.AQUA));
        }
        return true;
    }

    private void fighters(Player p) {
        fought(damageSources().playerAttack(p));                                         // quien mueve anclas también cuenta para el botín
    }

    private void tell(String key, ChatFormatting color) {
        tell(Component.translatable(key).withStyle(color));
    }

    private void tell(Component text) {
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < ARENA * ARENA) {
                p.displayClientMessage(text, true);
            }
        }
    }

    /** Cae el escudo: la coraza se abre y queda aturdido con el corazón al aire. */
    private void expose(ServerLevel server) {
        entityData.set(SHIELD, false);
        setExposed(true);
        stunLeft = 0;
        entityData.set(STUNNED, false);
        exposedLeft = enraged() ? EXPOSED_TICKS_ENRAGED : EXPOSED_TICKS;
        sequenceLeft = -1;
        setAttack(0, 0);
        wave = -1;
        getNavigation().stop();
        tell("message.tecnocinetico.suppressor_open", ChatFormatting.GOLD);
        server.playSound(null, blockPosition(), SoundEvents.WARDEN_DEATH, SoundSource.HOSTILE, 4.0F, 0.7F);
        server.playSound(null, blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        Vec3 h = heart();
        server.sendParticles(ParticleTypes.EXPLOSION, h.x, h.y, h.z, 3, 0.8, 0.6, 0.8, 0);
        server.sendParticles(RED, h.x, h.y, h.z, 80, 1.2, 1.0, 1.2, 0);
    }

    // ------------------------------------------------------------------ geometría

    private Vec3 forward() {
        float a = yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(a), 0, Mth.cos(a));
    }

    /** El corazón, delante del pecho. */
    public Vec3 heart() {
        return position().add(forward().scale(1.0)).add(0, 3.5, 0);
    }

    private Vec3 mouth() {
        return position().add(forward().scale(1.6)).add(0, 4.8, 0);
    }

    private void face(Vec3 at, float speed) {
        float want = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        float yaw = Mth.approachDegrees(getYRot(), want, speed);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** El cuerpo mira siempre a donde gira: golpes y modelo coinciden en servidor y cliente. */
    @Override
    protected float tickHeadTurn(float yaw, float amount) {
        yBodyRot = getYRot();
        return amount;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4.0, 2.0, 4.0);                                   // brazos, chimeneas y rayos
    }

    // ------------------------------------------------------------------ combate

    @Override
    protected void bossTick(ServerLevel server) {
        if (!rigChecked) {
            rigChecked = true;
            rig = console == null ? null : ContainmentRig.at(server, console, this);
            if (rig != null) {
                setAnchorSpots(rig.anchorSpots());
            }
        }
        if (home == null) {                                                          // con el huevo: su arena es donde aparece
            home = blockPosition();
            long players = server.players().stream().filter(p -> !p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) < ARENA * ARENA).count();
            toughness = TOUGHNESS * Math.min(3.0F, 1.0F + 0.5F * Math.max(0, players - 1));
            restart(server);
            tell("message.tecnocinetico.suppressor_shield", ChatFormatting.RED);
        }
        tickAnchors(server);
        tickWave(server);
        if (rig != null) {
            rig.tick();
        }
        if (exposedLeft > 0) {
            getNavigation().stop();
            if (exposedLeft % 20 == 0) {
                server.playSound(null, blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 4.0F, 1.1F);
                Vec3 h = heart();
                server.sendParticles(RED, h.x, h.y, h.z, 12, 0.6, 0.6, 0.6, 0);
            }
            if (--exposedLeft == 0) {
                setExposed(false);
                begin(server, SuppressorPose.RESEAL, null);
            }
            return;
        }
        if (stunLeft > 0) {
            getNavigation().stop();
            if (stunLeft % 10 == 0) {
                Vec3 m = mouth();
                ParticleShapes.ring(server, ParticleTypes.CRIT, m.add(0, 1.2, 0), 1.2, 10);
            }
            if (--stunLeft == 0) {
                entityData.set(STUNNED, false);
                cooldown = 10;
            }
            return;
        }
        LivingEntity t = pickTarget();
        if (attack() != 0) {
            tickAttack(server, t);
            return;
        }
        if (t == null) {
            getNavigation().stop();
            return;
        }
        getLookControl().setLookAt(t, 20.0F, 20.0F);
        double dist = Math.sqrt(distanceToSqr(t.getX(), getY(), t.getZ()));
        if (dist > 4.2) {
            Chase.moveTo(this, t, enraged() ? 1.25D : 1.0D);
        } else {
            getNavigation().stop();
            face(t.position(), 12.0F);
        }
        if (--cooldown <= 0) {
            choose(server, t, dist);
        }
    }

    private void choose(ServerLevel server, LivingEntity t, double dist) {
        sequence++;
        if (t.getY() > getY() + 4) {                                                   // en la pasarela: se la tira abajo, o le ruge
            begin(server, enraged() && sequence % 2 == 0 && dist < ROAR_RANGE ? SuppressorPose.ROAR : SuppressorPose.CHARGE, t);
        } else if (sequence % 4 == 0 && dist < ECHO_RANGE) {
            begin(server, SuppressorPose.ECHO, t);
        } else if (dist < 6.0) {
            begin(server, random.nextBoolean() ? SuppressorPose.DRILL : SuppressorPose.CLAW, t);
        } else if (enraged() && dist < ROAR_RANGE && (random.nextInt(3) == 0 || !getSensing().hasLineOfSight(t))) {
            begin(server, SuppressorPose.ROAR, t);
        } else if (dist > 8.0 && dist < 26.0 && getSensing().hasLineOfSight(t)) {
            begin(server, SuppressorPose.CHARGE, t);
        } else {
            sequence--;                                                              // a media distancia: que se acerque
            cooldown = 8;
        }
    }

    public void begin(ServerLevel server, int attack, @Nullable LivingEntity t) {
        time = 0;
        struck.clear();
        setAttack(attack, SuppressorPose.DURATION[attack]);
        getNavigation().stop();
        lock = t != null ? t.position() : position().add(forward().scale(4));
        SoundEvent sound = switch (attack) {
            case SuppressorPose.DRILL -> ModSounds.DRILL_REV.get();
            case SuppressorPose.CLAW -> SoundEvents.WARDEN_ANGRY;
            case SuppressorPose.CHARGE -> SoundEvents.WARDEN_ROAR;
            case SuppressorPose.ROAR, SuppressorPose.RESEAL -> SoundEvents.WARDEN_SONIC_CHARGE;
            default -> SoundEvents.WARDEN_LISTENING_ANGRY;
        };
        server.playSound(null, blockPosition(), sound, SoundSource.HOSTILE, 3.5F, attack == SuppressorPose.CHARGE ? 1.2F : 0.8F);
    }

    /** Avanza el ataque; en furia, un 25 % más rápido (el modelo hace lo mismo). */
    private void tickAttack(ServerLevel server, @Nullable LivingEntity t) {
        int attack = attack();
        float before = time;
        time += speed();
        setWindupLeft(Math.max(0, Math.round(SuppressorPose.DURATION[attack] - time)));
        int hit = SuppressorPose.HIT[attack];
        getNavigation().stop();
        if (time < hit - 6 && t != null) {                                             // apunta hasta poco antes del golpe
            lock = t.position();
        }
        if (time < hit) {
            face(lock, attack == SuppressorPose.CHARGE ? 14.0F : 10.0F);
            warn(server, attack);
        }
        boolean now = before < hit && time >= hit;
        switch (attack) {
            case SuppressorPose.DRILL -> {
                if (now) {
                    drill(server);
                }
            }
            case SuppressorPose.CLAW -> {
                if (now) {
                    claw(server);
                }
            }
            case SuppressorPose.ECHO -> {
                if (now) {
                    startWave(server);
                }
            }
            case SuppressorPose.CHARGE -> {
                if (time >= hit && time < CHARGE_END) {
                    charge(server);
                }
            }
            case SuppressorPose.ROAR -> {
                if (now) {
                    roar(server);
                }
            }
            case SuppressorPose.RESEAL -> {
                if (now) {
                    reseal(server);
                }
            }
            default -> {}
        }
        if (time >= SuppressorPose.DURATION[attack]) {
            setAttack(0, 0);
            cooldown = enraged() ? 14 : 26;
            if (attack == SuppressorPose.CHARGE && enraged()) {                          // en furia encadena embestida y pulso
                begin(server, SuppressorPose.ECHO, t);
            }
        }
    }

    private float speed() {
        return enraged() ? 1.25F : 1.0F;
    }

    /** Marca en el suelo dónde va a pegar. */
    private void warn(ServerLevel server, int attack) {
        if (tickCount % 4 != 0) {
            return;
        }
        Vec3 dir = flat(lock.subtract(position())), ground = position().add(0, 0.15, 0);
        switch (attack) {
            case SuppressorPose.DRILL -> ParticleShapes.ring(server, RED, ground.add(dir.scale(3.6)), 2.2, 20);
            case SuppressorPose.CLAW -> ParticleShapes.fan(server, RED, ground, dir, 5, 15, 5.8, 6.0, 1, 1, 0, 0, 0, 0);
            case SuppressorPose.ECHO -> {
                ParticleShapes.ring(server, RED, ground, ECHO_RANGE, 90);
                ParticleShapes.ring(server, RED, ground, ECHO_RANGE / 2, 45);
            }
            case SuppressorPose.CHARGE -> {
                Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(1.8);
                ParticleShapes.line(server, RED, ground.add(side), ground.add(side).add(dir.scale(20)), 26);
                ParticleShapes.line(server, RED, ground.subtract(side), ground.subtract(side).add(dir.scale(20)), 26);
            }
            case SuppressorPose.ROAR -> ParticleShapes.line(server, RED, mouth(), roarEnd(), 40);
            default -> {}
        }
    }

    private List<LivingEntity> victims(AABB box) {
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive() && !(e instanceof NetherBossEntity)
                && !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
    }

    private void strike(LivingEntity e, DamageSource source, float damage, Vec3 push) {
        e.hurt(source, damage);
        e.push(push.x, push.y, push.z);
        e.hurtMarked = true;
    }

    private void drill(ServerLevel server) {
        Vec3 dir = forward(), c = position().add(dir.scale(3.6));
        server.playSound(null, blockPosition(), ModSounds.DRILL_BITE.get(), SoundSource.HOSTILE, 4.0F, 0.6F);
        dust(server, c, 40, 1.0);
        for (LivingEntity e : victims(new AABB(c, c).inflate(2.4, 0, 2.4).expandTowards(0, 4.5, 0).expandTowards(0, -1.5, 0))) {
            if (e.position().distanceToSqr(c.x, e.getY(), c.z) > 2.4 * 2.4) {
                continue;
            }
            if (e instanceof Player p && p.isBlocking()) {                                 // le rompe la guardia
                p.disableShield(true);
                p.stopUsingItem();
            }
            strike(e, damageSources().mobAttack(this), DRILL_DAMAGE, dir.scale(0.9).add(0, 0.25, 0));
        }
    }

    private void claw(ServerLevel server) {
        Vec3 dir = forward();
        server.playSound(null, blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 3.0F, 0.7F);
        ParticleShapes.fan(server, ParticleTypes.SWEEP_ATTACK, position().add(0, 1.6, 0), dir, 3, 24, 3.5, 5, 1.5, 1, 0, 0, 0, 0);
        for (LivingEntity e : victims(getBoundingBox().inflate(5.0, 0.5, 5.0))) {
            Vec3 to = e.position().subtract(position());
            double d = to.horizontalDistance();
            if (d > 6.2 || d > 1.5 && flat(to).dot(dir) < 0.2 || e.getY() > getY() + 5) {
                continue;
            }
            Vec3 side = new Vec3(-dir.z, 0, dir.x);                                      // barre de su izquierda a su derecha
            strike(e, damageSources().mobAttack(this), CLAW_DAMAGE, dir.scale(0.5).add(side.scale(0.9)).add(0, 0.35, 0));
        }
    }

    // ------------------------------------------------------------------ Pulso de Eco

    private void startWave(ServerLevel server) {
        wave = 1.5;
        waveCenter = position();
        waved.clear();
        server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.5F);
        server.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 0.6F);
        dust(server, position().add(forward().scale(2.5)), 70, 2.0);
    }

    private void tickWave(ServerLevel server) {
        if (wave < 0) {
            return;
        }
        double from = wave;
        wave += 0.8;
        Vec3 c = waveCenter.add(0, 0.2, 0);
        ParticleShapes.ring(server, RED, c, wave, (int) (wave * 7));
        ParticleShapes.ring(server, ParticleTypes.SCULK_SOUL, c.add(0, 0.3, 0), wave, (int) (wave * 2));
        for (LivingEntity e : victims(new AABB(waveCenter, waveCenter).inflate(wave + 1, 1.5, wave + 1))) {
            double d = e.position().subtract(waveCenter).horizontalDistance(), up = e.getY() - waveCenter.y;
            if (d > wave + 0.4 || d < from - 0.8 || up > 0.7 || up < -1.5 || !waved.add(e.getUUID())) {     // más alto o saltando: pasa por debajo
                continue;
            }
            strike(e, damageSources().mobAttack(this), ECHO_DAMAGE, flat(e.position().subtract(waveCenter)).scale(0.7).add(0, 0.55, 0));
        }
        if (wave >= ECHO_RANGE) {
            wave = -1;
        }
    }

    // ------------------------------------------------------------------ embestida, rugido y anclaje

    private void charge(ServerLevel server) {
        Vec3 dir = forward();
        double v = enraged() ? 1.05 : 0.9;
        if (horizontalCollision && time > SuppressorPose.HIT[SuppressorPose.CHARGE] + 3) {     // contra un muro: se para en seco
            time = CHARGE_END;
            setDeltaMovement(0, getDeltaMovement().y, 0);
            server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.6F);
            dust(server, position().add(dir.scale(2)), 60, 1.5);
            if (rig != null) {
                rig.collapse(position().add(dir.scale(2)));
            }
            return;
        }
        setDeltaMovement(dir.x * v, getDeltaMovement().y, dir.z * v);
        if (tickCount % 3 == 0) {
            server.playSound(null, blockPosition(), SoundEvents.WARDEN_STEP, SoundSource.HOSTILE, 4.0F, 0.6F);
            dust(server, position(), 12, 1.2);
        }
        for (LivingEntity e : victims(getBoundingBox().inflate(0.8, 0, 0.8).expandTowards(dir.scale(2)))) {
            if (struck.add(e.getUUID())) {
                strike(e, damageSources().mobAttack(this), CHARGE_DAMAGE, dir.scale(1.5).add(0, 0.6, 0));
            }
        }
    }

    private Vec3 roarEnd() {
        Vec3 from = mouth(), aim = new Vec3(lock.x, lock.y + 1.0, lock.z);
        return from.add(aim.subtract(from).normalize().scale(ROAR_RANGE));
    }

    /** Rayo sónico recto: atraviesa paredes y armadura, pero lo para la burbuja del Emisor de Vacío. */
    private void roar(ServerLevel server) {
        Vec3 from = mouth(), end = VoidBubbleEntity.stop(server, this, from, roarEnd());
        server.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 5.0F, 0.7F);
        ParticleShapes.line(server, ParticleTypes.SONIC_BOOM, from, end, Math.max(1, (int) (from.distanceTo(end) / 1.2)));
        Vec3 push = flat(end.subtract(from)).scale(1.2).add(0, 0.4, 0);
        for (LivingEntity e : victims(new AABB(from, end).inflate(2))) {
            AABB box = e.getBoundingBox().inflate(0.9);
            if (box.contains(from) || box.clip(from, end).isPresent()) {
                strike(e, damageSources().sonicBoom(this), ROAR_DAMAGE, push);
            }
        }
    }

    /** Anclaje Sónico: se cierra la coraza, vuelve el escudo y aparta a quien esté pegado. */
    private void reseal(ServerLevel server) {
        entityData.set(SHIELD, true);
        restart(server);
        server.playSound(null, blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 4.0F, 0.5F);
        server.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4.0F, 0.6F);
        ParticleShapes.ring(server, RED, position().add(0, 0.3, 0), 5, 50);
        for (LivingEntity e : victims(getBoundingBox().inflate(4.0, 0.5, 4.0))) {
            strike(e, damageSources().mobAttack(this), 6.0F, flat(e.position().subtract(position())).scale(1.6).add(0, 0.45, 0));
        }
        tell("message.tecnocinetico.suppressor_shield", ChatFormatting.RED);
    }

    private void dust(ServerLevel server, Vec3 c, int count, double spread) {
        BlockState floor = server.getBlockState(BlockPos.containing(c.x, getY() - 0.2, c.z));
        if (!floor.isAir()) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), c.x, c.y + 0.3, c.z, count, spread, 0.3, spread, 0.15);
        }
    }

    // ------------------------------------------------------------------ daño, muerte y botín

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!shielded() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        boolean hit = super.hurt(source, amount * (stunned() ? STUN_FACTOR : SHIELD_FACTOR));
        if (hit && level() instanceof ServerLevel server && tickCount - lastClank > 5) {        // se nota que rebota
            lastClank = tickCount;
            Vec3 h = heart();
            server.playSound(null, blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 0.8F, 1.5F);
            server.sendParticles(RED, h.x, h.y, h.z, 6, 0.7, 0.7, 0.7, 0);
        }
        return hit;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return false;                                                                // solo pega con sus ataques
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        setAttack(0, 0);
        wave = -1;
        removeAnchors();
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && level() instanceof ServerLevel server && !isRemoved()) {
            if (rig != null && dragAway(server)) {
                return;
            }
            server.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 2, getZ(), 40, 1.5, 1.5, 1.5, 0.05);
            remove(RemovalReason.KILLED);
        }
    }

    /** En la mina, el Capataz se lleva el cuerpo a rastras por el túnel de servicio. Devuelve si aún no ha terminado. */
    private boolean dragAway(ServerLevel server) {
        if (deathTime == DEATH_TICKS) {
            rig.openGate(true);
            setNoGravity(true);
            noPhysics = true;
        }
        Vec3 end = rig.tunnel(true), mouth = rig.tunnel(false), at = position();
        Vec3 to = (at.z > mouth.z + 0.5 ? mouth : end).subtract(at);
        if (to.length() < 0.6 && at.z < mouth.z - 1 || deathTime > DEATH_TICKS + 200) {
            rig.openGate(false);
            return false;
        }
        setDeltaMovement(Vec3.ZERO);
        Vec3 next = at.add(to.normalize().scale(Math.min(0.45, to.length())));
        setPos(next.x, next.y, next.z);
        if (deathTime % 4 == 0) {
            ParticleShapes.line(server, ParticleTypes.CRIT, next.add(0, 1.2, 0), end.add(0, 1.2, -2), 24);
            dust(server, next, 14, 1.4);
        }
        if (deathTime % 10 == 0) {
            server.playSound(null, blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.HOSTILE, 4.0F, 0.5F);
            server.playSound(null, blockPosition(), SoundEvents.ANVIL_STEP, SoundSource.HOSTILE, 2.0F, 0.5F);
        }
        return true;
    }

    /** El botín propio (Pieza de Singularidad, minerales y mapa) llega con la parte 5 de docs/PLAN_SUPRESOR.md. */
    @Override
    protected void loot(int players) {}

    private void removeAnchors() {
        for (ContainmentAnchorEntity a : anchors) {
            if (a != null) {
                a.discard();
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide) {
            removeAnchors();
            if (rig != null) {
                if (reason.shouldDestroy()) {
                    rig.reset();
                } else {
                    rig.discardLoad();
                }
                rig = null;
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return exposed() ? null : enraged() ? SoundEvents.WARDEN_ANGRY : SoundEvents.WARDEN_AGITATED;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return shielded() ? null : SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WARDEN_STEP, 3.0F, 0.7F);
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    // ------------------------------------------------------------------ guardado

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Shield", shielded());
        tag.putByte("Linked", entityData.get(LINKED));
        tag.putInt("Step", step);
        tag.putIntArray("Order", order);
        tag.putInt("SequenceLeft", sequenceLeft);
        tag.putInt("ExposedLeft", exposedLeft);
        ListTag list = new ListTag();
        spots.forEach(p -> list.add(NbtUtils.writeBlockPos(p)));
        tag.put("Anchors", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("Order")) {
            return;                                                                  // recién invocado
        }
        exposedLeft = tag.getInt("ExposedLeft");
        setExposed(exposedLeft > 0);
        entityData.set(SHIELD, tag.getBoolean("Shield") || exposedLeft <= 0);               // guardado a mitad del Anclaje Sónico: con escudo
        boolean whole = tag.getBoolean("Shield") || exposedLeft > 0;
        entityData.set(LINKED, whole ? tag.getByte("Linked") : 0);
        step = whole ? Mth.clamp(tag.getInt("Step"), 0, 3) : 0;
        sequenceLeft = whole ? tag.getInt("SequenceLeft") : -1;
        int[] o = tag.getIntArray("Order");
        if (o.length == 4 && java.util.Arrays.stream(o).sorted().boxed().toList().equals(List.of(0, 1, 2, 3))) {
            order = o.clone();
        }
        spots.clear();
        for (Tag t : tag.getList("Anchors", Tag.TAG_COMPOUND)) {
            spots.add(NbtUtils.readBlockPos((CompoundTag) t));
        }
    }

    // ------------------------------------------------------------------ animación (cliente)

    private float open, openOld, weight, weightOld, animTime, drill, drillOld;
    private int animAttack, lastAttack;

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            animate();
        }
    }

    private void animate() {
        openOld = open;
        open += ((exposed() ? 1 : stunned() ? 0.5F : 0) - open) * (exposed() ? 0.16F : 0.3F);
        weightOld = weight;
        int a = attack();
        if (a != 0) {
            if (a != lastAttack) {
                animAttack = a;
                animTime = SuppressorPose.DURATION[a] * windup();                             // 0, o por donde vaya si acaba de entrar
            } else {
                animTime = Math.min(SuppressorPose.DURATION[a], animTime + speed());
            }
            weight = 1;
        } else if (animAttack != 0) {                                                 // interrumpido: vuelve poco a poco
            weight = Math.max(0, weight - 0.15F);
            if (weight == 0) {
                animAttack = 0;
            }
        }
        lastAttack = a;
        drillOld = drill;
        drill += exposed() || stunned() || isDeadOrDying() ? 0.02F : a == SuppressorPose.DRILL || a == SuppressorPose.CHARGE ? 0.9F : 0.12F;
        if (isDeadOrDying()) {
            return;
        }
        Vec3 dir = forward(), side = new Vec3(-dir.z, 0, dir.x);
        for (int s = -1; s <= 1; s += 2) {                                             // humo de las dos chimeneas grandes
            if (random.nextInt(enraged() ? 2 : 4) == 0) {
                Vec3 p = position().add(dir.scale(-0.3)).add(side.scale(0.95 * s)).add(0, 6.9, 0);
                level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, p.x, p.y, p.z, 0, 0.05, 0);
                if (enraged()) {
                    level().addParticle(ParticleTypes.LAVA, p.x, p.y, p.z, 0, 0, 0);
                }
            }
        }
        if (random.nextInt(open > 0.5F ? 2 : 12) == 0) {                                   // gotea
            Vec3 h = heart();
            level().addParticle(RED, h.x + random.nextGaussian() * 0.3, h.y - 0.4, h.z + random.nextGaussian() * 0.3, 0, -0.1, 0);
        }
    }

    public float openAmount(float partial) {
        return Mth.lerp(partial, openOld, open);
    }

    public int animAttack() {
        return animAttack;
    }

    public float animWeight(float partial) {
        return animAttack == 0 ? 0 : Mth.lerp(partial, Math.min(weightOld, weight), weight);
    }

    public float animTime(float partial) {
        return animAttack == 0 ? 0 : Math.min(SuppressorPose.DURATION[animAttack], animTime + (attack() != 0 ? partial * speed() : 0));
    }

    public float drillAngle(float partial) {
        return Mth.lerp(partial, drillOld, drill) % Mth.TWO_PI;
    }

    /** 0 en pie, 1 vencido (suavizado). */
    public float fallAmount(float partial) {
        float t = Mth.clamp((deathTime + (deathTime > 0 ? partial : 0)) / 24.0F, 0, 1);
        return t * t * (3 - 2 * t);
    }

    // pruebas
    public void testCooldown(int ticks) {
        cooldown = ticks;
    }

    public void testSequenceLeft(int ticks) {
        sequenceLeft = ticks;
    }
}
