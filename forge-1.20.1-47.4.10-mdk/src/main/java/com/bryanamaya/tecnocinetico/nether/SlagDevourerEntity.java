package com.bryanamaya.tecnocinetico.nether;

import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Devorador de Escoria: segundo jefe del Nether. Gusano biomecánico segmentado, con mandíbulas y placas, que vive en
 * su excavación (guardián "slag_devourer"). Lo común (consola, multijugador, reinicio, barra, escoria) está en
 * {@link NetherBossEntity}. Todos los ataques avisan:
 * <ul>
 *   <li><b>Mordisco</b> (cerca): abre las mandíbulas y muerde delante.</li>
 *   <li><b>Embestida</b>: se encoge apuntando y carga en línea recta arrasando; si choca contra una pared queda
 *       aturdido y <b>expuesto</b>.</li>
 *   <li><b>Escupe escoria</b>: 3 (5 enfadado) bolas de escoria en arco que dejan charcos.</li>
 *   <li><b>Excava y emerge</b> (cada 4.º ataque): se hunde (invulnerable bajo tierra), el suelo tiembla y echa escoria
 *       bajo el objetivo, y sale de golpe ahí lanzando por el aire; después queda expuesto un momento.</li>
 *   <li><b>Invoca ácaros</b> (enfadado, cada 5.º): suelta Ácaros de Escoria de sus segmentos (máx. {@link #MAX_MITES} en la arena).</li>
 * </ul>
 * <b>Caza a ciegas</b> (en su excavación, si está la perforadora: {@link MineRig}): no ve; va hacia el ruido más fuerte
 * ({@link #hear}): pasos, carreras, disparos sin silenciador, pisones y, sobre todo, la perforadora en marcha. Agachado
 * no se le oye. Sus {@link #PLATES} placas dejan pasar solo {@link #PLATED_FACTOR} del daño; si embiste la broca en
 * marcha pierde una y queda expuesto {@link #TORN_TICKS} ticks. Sin placas ya no excava: pelea fuera, más rápido, y va
 * directo a por los jugadores. Con el huevo (sin mina) pelea como siempre, viendo.
 * <p>
 * Suelta un Núcleo de Forja por jugador que luchó (máx. 4) para el arma de tier 3 del Nether.
 * <p>
 * Contrato con el modelo: {@link #attack()} ({@link #BITE}, {@link #CHARGE} aviso, {@link #RUSH} cargando,
 * {@link #SPIT}, {@link #BURROW} hundiéndose, {@link #EMERGE} saliendo, {@link #SUMMON}), {@link #windup()},
 * {@link #burrowed()} (bajo tierra: no se dibuja), {@link #exposed()}, {@link #enraged()}.
 */
public class SlagDevourerEntity extends NetherBossEntity {

    public static final int BITE = 1, CHARGE = 2, RUSH = 3, SPIT = 4, BURROW = 5, EMERGE = 6, SUMMON = 7;
    public static final float BASE_HEALTH = 1000.0F;
    public static final int MAX_MITES = 6, EXPOSED_TICKS = 50, RUSH_TICKS = 16, UNDERGROUND_TICKS = 34;
    public static final float EXPOSED_MULTIPLIER = 1.5F;

    private static final EntityDataAccessor<Boolean> BURROWED = SynchedEntityData.defineId(SlagDevourerEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int PLATES = 3, TORN_TICKS = 130;
    public static final float PLATED_FACTOR = 0.35F;
    /** Hasta cuántos bloques se oye cada ruido. */
    public static final double WALK = 11, SPRINT = 18, SHOT = 28, TAMPER = 34, DRILL = 40;

    private enum Noise { PLAYER, TAMPER, DRILL }

    /** Placas que le quedan; -1 = no se usa (sin mina): se dibuja entero. */
    private static final EntityDataAccessor<Integer> PLATES_LEFT = SynchedEntityData.defineId(SlagDevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LISTENING = SynchedEntityData.defineId(SlagDevourerEntity.class, EntityDataSerializers.BOOLEAN);

    @javax.annotation.Nullable
    private MineRig rig;
    private boolean rigChecked, torn;
    /** Lo último que oyó, cuánto le interesa (baja con el tiempo) y ticks que lo recuerda. */
    @javax.annotation.Nullable
    private Vec3 heard;
    private Noise noise = Noise.PLAYER;
    private double heardScore;
    private int heardLeft;
    /** Sin poder llegar andando al ruido: dónde estaba, cuánto lleva y a dónde irá por debajo de la tierra. */
    @javax.annotation.Nullable
    private Vec3 stuckAt, tunnelTo;
    private int stuckTicks;
    private final java.util.Map<UUID, Vec3> lastSteps = new java.util.HashMap<>();

    private int cooldown = 40, sequence, exposedLeft, rushLeft;
    private Vec3 lock = Vec3.ZERO, rushDir = Vec3.ZERO;
    private final Set<UUID> rushHit = new HashSet<>();

    public SlagDevourerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
        xpReward = 900;
        setMaxUpStep(1.5F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BASE_HEALTH)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BURROWED, false);
        entityData.define(PLATES_LEFT, -1);
        entityData.define(LISTENING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
    }

    public boolean burrowed() {
        return entityData.get(BURROWED);
    }

    private void setBurrowed(boolean on) {
        entityData.set(BURROWED, on);
        noPhysics = on;
        setNoGravity(on);
        setInvisible(on);
    }

    public int platesLeft() {
        return entityData.get(PLATES_LEFT);
    }

    /** Placas arrancadas (0 a {@link #PLATES}), para el modelo. */
    public int platesLost() {
        return platesLeft() < 0 ? 0 : PLATES - platesLeft();
    }

    /** Quieto o rondando, con la cabeza alta: no oye a nadie. */
    public boolean listening() {
        return entityData.get(LISTENING);
    }

    @javax.annotation.Nullable
    public MineRig rig() {
        return rig;
    }

    /** ¿Caza a ciegas? (en la mina y con placas). */
    private boolean hunting() {
        return rig != null && platesLeft() > 0;
    }

    @Override
    protected float exposedMultiplier() {
        return EXPOSED_MULTIPLIER;
    }

    @Override
    protected String defeatMessage() {
        return "message.tecnocinetico.devourer_defeated";
    }

    // ------------------------------------------------------------------ combate

    @Override
    protected void bossTick(ServerLevel server) {
        tickMine(server);
        if (exposedLeft > 0) {                                                       // aturdido: ni ataca ni anda
            getNavigation().stop();
            if (--exposedLeft == 0) {
                setExposed(false);
                torn = false;
            } else if (exposedLeft % 5 == 0) {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 2, 0.8, 0.3, 0.8, 0.02);
            }
            return;
        }
        LivingEntity t = pickTarget();
        if (rushLeft > 0) {
            tickRush(server);
            return;
        }
        if (t == null && !hunting()) {
            if (burrowed()) {
                emerge(server);                                                      // sin objetivo: sale donde está
            }
            setAttack(0, 0);
            return;
        }
        if (attack() != 0) {
            tickWindup(server, aim(t));
            return;
        }
        if (hunting()) {
            hunt(server);
            return;
        }
        getLookControl().setLookAt(t, 30.0F, 30.0F);
        double dist = distanceTo(t);
        if (dist > 3.5) {
            com.bryanamaya.tecnocinetico.util.Chase.moveTo(this, t, platesLeft() == 0 ? 1.3D : 1.0D);
        } else {
            getNavigation().stop();
        }
        if (--cooldown > 0) {
            return;
        }
        choose(server, t.position(), dist, platesLeft() != 0);                       // sin placas ya no se esconde
    }

    private void choose(ServerLevel server, Vec3 at, double dist, boolean canBurrow) {
        sequence++;
        long mites = level().getEntitiesOfClass(InfernalEntity.class, getBoundingBox().inflate(ARENA), InfernalEntity::mite).size();
        int attack;
        if (sequence % 4 == 0 && canBurrow) {
            attack = BURROW;
        } else if (enraged() && sequence % 5 == 0 && mites < MAX_MITES) {
            attack = SUMMON;
        } else if (dist < 5.0) {
            attack = BITE;
        } else {
            attack = dist < 22.0 && random.nextBoolean() ? CHARGE : SPIT;
        }
        begin(server, attack, at, dist);
    }

    private void begin(ServerLevel server, int attack, Vec3 at, double dist) {
        int windup = switch (attack) {
            case BITE -> 16;
            case CHARGE -> 24;
            case BURROW, SUMMON -> 20;
            default -> 22;
        };
        if (enraged()) {
            windup = Math.round(windup * 0.75F);
        }
        setAttack(attack, windup);
        getNavigation().stop();
        Vec3 dir = flat(at.subtract(position()));
        lock = attack == BITE ? position().add(dir.scale(Math.min(dist, 3.0))) : at;
        rushDir = dir;
        server.playSound(null, blockPosition(), attack == BURROW ? SoundEvents.RAVAGER_ROAR : SoundEvents.RAVAGER_STUNNED,
                SoundSource.HOSTILE, 3.0F, 0.6F);
    }

    private void tickWindup(ServerLevel server, Vec3 prey) {
        int left = windupLeft() - 1;
        setWindupLeft(left);
        getNavigation().stop();
        if (attack() == EMERGE) {                                                    // bajo tierra: sigue al objetivo
            if (left > 10) {
                lock = prey;
            }
            if (left % 2 == 0) {
                rumble(server, lock);
            }
        } else if (left % 3 == 0) {
            switch (attack()) {
                case BITE -> ring(server, lock, 2.5, ParticleTypes.FLAME);
                case CHARGE -> line(server, rushDir);
                case SPIT -> ring(server, lock, 2.0, ParticleTypes.LAVA);
                case BURROW -> rumble(server, position());
                default -> {}
            }
        }
        if (left > 0) {
            return;
        }
        switch (attack()) {
            case BITE -> {
                server.playSound(null, blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 2.5F, 0.5F);
                hurtArea(server, lock, 2.5, 28.0F, 1.0, 0);
                if (rig != null) {
                    rig.bite(server, lock);
                }
                finish();
            }
            case CHARGE -> {
                setAttack(RUSH, RUSH_TICKS);
                rushLeft = RUSH_TICKS;
                rushHit.clear();
                server.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.8F);
            }
            case SPIT -> {
                spit(server);
                finish();
            }
            case BURROW -> {                                                         // se hunde: invulnerable
                server.playSound(null, blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
                burst(server, position(), 40);
                setBurrowed(true);
                setAttack(EMERGE, enraged() ? UNDERGROUND_TICKS - 8 : UNDERGROUND_TICKS);
                lock = prey;
            }
            case EMERGE -> emerge(server);
            case SUMMON -> {
                summon(server);
                finish();
            }
            default -> finish();
        }
    }

    private void finish() {
        setAttack(0, 0);
        cooldown = enraged() || platesLeft() == 0 ? 16 : 26;
    }

    // ------------------------------------------------------------------ la mina: ruido, placas y perforadora

    private void tickMine(ServerLevel server) {
        if (!rigChecked) {                                                           // primer tic (también al recargar)
            rigChecked = true;
            rig = console != null ? MineRig.at(server, console) : null;
            if (rig != null && platesLeft() < 0) {
                entityData.set(PLATES_LEFT, PLATES);
                Vec3 out = rig.runUp();                                              // el centro del pozo cae dentro de la rampa
                moveTo(out.x, out.y, out.z, getYRot(), 0);
                burst(server, out, 60);
                announce("message.tecnocinetico.devourer_hunt");
            }
        }
        if (rig != null) {
            rig.tick(server);
        }
        if (hunting()) {
            listen();
        }
        entityData.set(LISTENING, hunting() && heard == null && attack() == 0 && !exposed());
    }

    private void announce(String key) {
        for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(ARENA))) {
            p.sendSystemMessage(net.minecraft.network.chat.Component.translatable(key).withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }

    private void listen() {
        heardScore -= 0.6;
        if (heardLeft > 0 && --heardLeft == 0) {
            heard = null;
        }
        for (Player p : level().players()) {
            if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.distanceToSqr(this) > ARENA * ARENA) {
                lastSteps.remove(p.getUUID());
                continue;
            }
            Vec3 now = p.position(), before = lastSteps.put(p.getUUID(), now);
            if (getBoundingBox().inflate(0.4).intersects(p.getBoundingBox())) {
                hear(now, SHOT, Noise.PLAYER);                                       // lo toca: ya no hace falta oírlo
            } else if (before != null && !p.isShiftKeyDown() && now.subtract(before).horizontalDistanceSqr() > 0.0009) {
                hear(now, p.isSprinting() || !p.onGround() ? SPRINT : WALK, Noise.PLAYER);
            }
        }
        for (var d : com.bryanamaya.tecnocinetico.util.Fighters.dummies(level(), getBoundingBox().inflate(ARENA))) {
            hear(d.position(), WALK, Noise.PLAYER);                              // no se mueve: suena como alguien andando
        }
        if (rig.drill() == MineMachineBlock.Phase.RUNNING) {
            hear(rig.auger(), DRILL, Noise.DRILL);
        }
        for (int i = 0; i < rig.tampers(); i++) {
            if (rig.tamping(i)) {
                hear(Vec3.atBottomCenterOf(rig.tamper(i)), TAMPER, Noise.TAMPER);
            }
        }
    }

    /** Un disparo u otro ruido fuerte de un jugador ahí. */
    public void hearShot(Vec3 at) {
        if (hunting()) {
            hear(at, SHOT, Noise.PLAYER);
        }
    }

    /** Atiende al ruido más fuerte según la distancia; el de un jugador muy cerca le interesa más que las máquinas. */
    private void hear(Vec3 at, double reach, Noise from) {
        double dist = at.distanceTo(position()), score = reach - dist;
        if (score <= 0) {
            return;
        }
        if (from == Noise.PLAYER && dist < (reach > WALK ? 8.0 : 5.0)) {
            score += 25;
        }
        if (heard == null || score >= heardScore) {
            heard = at;
            heardScore = score;
            heardLeft = 60;
            noise = from;
        }
    }

    /** Hacia dónde ataca: al ruido si caza a ciegas, al objetivo si no. */
    private Vec3 aim(@javax.annotation.Nullable LivingEntity t) {
        if (tunnelTo != null) {
            return tunnelTo;
        }
        return hunting() ? heard != null ? heard : lock : t != null ? t.position() : lock;
    }

    private void hunt(ServerLevel server) {
        if (heard == null) {
            stuckAt = null;                                                         // silencio: ronda despacio, escuchando
            if (tickCount % 50 == 0 || getNavigation().isDone() && tickCount % 20 == 0) {
                Vec3 to = rig.roam(random);
                getNavigation().moveTo(to.x, to.y, to.z, 0.6D);
            }
            if (tickCount % 70 == 0) {
                server.playSound(null, blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.HOSTILE, 3.0F, 0.6F);
            }
            return;
        }
        double dist = Math.sqrt(heard.subtract(position()).horizontalDistanceSqr());
        getLookControl().setLookAt(heard.x, heard.y + 1.0, heard.z, 30.0F, 30.0F);
        if (noise == Noise.DRILL) {
            if (dist < 12.0 && clearTo(heard)) {
                begin(server, CHARGE, heard, dist);
            } else {
                if (blocked()) {
                    tunnel(server, rig.runUp());
                    return;
                }
                walkTo(rig.runUp(), 1.4D);                                           // lo tapa la torre: coge carrerilla
            }
            return;
        }
        if (dist > (noise == Noise.TAMPER ? 4.5 : 3.5)) {
            if (blocked()) {
                tunnel(server, noise == Noise.TAMPER ? rig.beside(heard) : heard);
                return;
            }
            walkTo(heard, 1.0D);
        } else {
            stuckAt = null;
            getNavigation().stop();
        }
        if (--cooldown <= 0) {
            if (noise == Noise.TAMPER) {
                if (dist < 5.0) {
                    begin(server, BITE, heard, dist);
                }
            } else {
                choose(server, heard, dist, true);
            }
        }
    }

    /** ¿Lleva 30 ticks queriendo andar sin avanzar? (la broca y la rampa parten el pozo en dos y él no cabe por el hueco) */
    private boolean blocked() {
        if (stuckAt == null || stuckAt.distanceToSqr(position()) > 1.0) {
            stuckAt = position();
            stuckTicks = 0;
        }
        return ++stuckTicks > 30;
    }

    /** Se hunde y sale en ese punto. */
    private void tunnel(ServerLevel server, Vec3 to) {
        stuckAt = null;
        tunnelTo = to;
        begin(server, BURROW, to, to.distanceTo(position()));
    }

    private void walkTo(Vec3 to, double speed) {
        if ((tickCount + getId()) % 10 == 0 || getNavigation().isDone() && tickCount % 4 == 0) {
            getNavigation().moveTo(to.x, to.y, to.z, speed);
        }
    }

    /** ¿Hay camino recto hasta la broca, sin torre ni rampa en medio? */
    private boolean clearTo(Vec3 to) {
        Vec3 from = position().add(0, 0.8, 0), side = flat(to.subtract(position())).cross(new Vec3(0, 1, 0)).scale(1.9);   // su medio ancho en diagonal
        for (int s = -1; s <= 1; s++) {
            Vec3 a = from.add(side.scale(s)), b = to.add(0, 0.8, 0).add(side.scale(s));
            var hit = level().clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS
                    && !level().getBlockState(hit.getBlockPos()).is(com.bryanamaya.tecnocinetico.block.ModBlocks.DRILL_AUGER.get())) {
                return false;
            }
        }
        return true;
    }

    /** Embistió la broca en marcha: le arranca una placa, la broca se atasca y él queda tendido. */
    private void tearPlate(ServerLevel server) {
        entityData.set(PLATES_LEFT, platesLeft() - 1);
        rig.jam(server);
        rushLeft = 0;
        setDeltaMovement(Vec3.ZERO);
        finish();
        heard = null;
        torn = true;
        exposedLeft = TORN_TICKS;
        setExposed(true);
        server.playSound(null, blockPosition(), SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 3.0F, 0.5F);
        server.playSound(null, blockPosition(), SoundEvents.RAVAGER_HURT, SoundSource.HOSTILE, 3.0F, 0.5F);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, com.bryanamaya.tecnocinetico.block.ModWorldBlocks.COMPACTED_SLAG.get().defaultBlockState()),
                getX(), getY() + 2.0, getZ(), 80, 1.4, 0.8, 1.4, 0.3);
        server.sendParticles(ParticleTypes.LAVA, getX(), getY() + 2.0, getZ(), 30, 1.2, 0.5, 1.2, 0.1);
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.5, getZ(), 3, 0.8, 0.5, 0.8, 0);
        if (platesLeft() == 0) {
            announce("message.tecnocinetico.devourer_bare");
        }
    }

    /** Embestida: avanza en línea recta; arrolla a lo que toca (una vez cada uno); contra una pared, aturdido. */
    private void tickRush(ServerLevel server) {
        rushLeft--;
        setWindupLeft(rushLeft);
        setDeltaMovement(rushDir.x * 0.9, getDeltaMovement().y, rushDir.z * 0.9);
        setYRot((float) (Math.atan2(-rushDir.x, rushDir.z) * 180 / Math.PI));
        yBodyRot = getYRot();
        if (tickCount % 2 == 0) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHERRACK.defaultBlockState()),
                    getX(), getY() + 0.2, getZ(), 6, 1.0, 0.1, 1.0, 0.1);
        }
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.8), e -> e != this && e.isAlive()
                && !(e instanceof InfernalEntity) && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            if (rushHit.add(e.getUUID())) {
                e.hurt(damageSources().mobAttack(this), 26.0F);
                e.push(rushDir.x * 1.6, 0.6, rushDir.z * 1.6);
                e.hurtMarked = true;
            }
        }
        if (hunting() && rig.drill() == MineMachineBlock.Phase.RUNNING && rig.auger().subtract(position()).horizontalDistanceSqr() < 2.9 * 2.9) {
            tearPlate(server);
            return;
        }
        if (horizontalCollision && rushLeft < RUSH_TICKS - 2) {                     // se estrella: aturdido
            server.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3.0F, 0.5F);
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0, getZ(), 2, 0.5, 0.5, 0.5, 0);
            rushLeft = 0;
            exposedLeft = EXPOSED_TICKS;
            setExposed(true);
        }
        if (rushLeft <= 0) {
            setDeltaMovement(Vec3.ZERO);
            finish();
        }
    }

    private void spit(ServerLevel server) {
        server.playSound(null, blockPosition(), SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 3.0F, 0.4F);
        Vec3 mouth = position().add(0, 2.0, 0).add(flat(lock.subtract(position())).scale(2.5));
        int n = enraged() ? 5 : 3;
        launchSlag(mouth, lock, 0, 18.0F, 2.2);
        for (int i = 1; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 2.0 + random.nextDouble() * 3.0;
            launchSlag(mouth, lock.add(Math.cos(a) * r, 0, Math.sin(a) * r), 3 * i, 18.0F, 2.2);
        }
    }

    /** Sale de golpe bajo el punto fijado: daño, lanza por el aire y queda expuesto un momento. */
    private void emerge(ServerLevel server) {
        BlockPos at = BlockPos.containing(lock);
        int ground = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
        double y = home != null && Math.abs(ground - home.getY()) > 6 ? home.getY() : ground;   // dentro de la excavación
        moveTo(lock.x, y, lock.z, getYRot(), 0);
        setBurrowed(false);
        tunnelTo = null;
        server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.6F);
        burst(server, position(), 60);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.0), e -> e != this && e.isAlive()
                && !(e instanceof InfernalEntity) && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            e.hurt(damageSources().mobAttack(this), 32.0F);
            e.push(0, 1.1, 0);
            e.hurtMarked = true;
        }
        setAttack(0, 0);
        exposedLeft = EXPOSED_TICKS;
        setExposed(true);
        cooldown = enraged() ? 16 : 26;
    }

    private void summon(ServerLevel server) {
        server.playSound(null, blockPosition(), SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.5F);
        for (int i = 0; i < 3; i++) {
            InfernalEntity mite = NetherEntities.MITE.get().create(server);
            if (mite == null) {
                continue;
            }
            double a = random.nextDouble() * Math.PI * 2;
            mite.moveTo(getX() + Math.cos(a) * 2, getY() + 1, getZ() + Math.sin(a) * 2, 0, 0);
            mite.finalizeSpawn(server, server.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            mite.setTarget(getTarget());
            server.addFreshEntity(mite);
        }
        burst(server, position(), 20);
    }

    /** Aviso de que algo sale del suelo: el suelo tiembla y echa escoria. */
    private void rumble(ServerLevel server, Vec3 c) {
        ring(server, c, 3.0, ParticleTypes.LAVA);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHERRACK.defaultBlockState()),
                c.x, c.y + 0.1, c.z, 12, 1.5, 0.1, 1.5, 0.15);
        if (tickCount % 6 == 0) {
            server.playSound(null, BlockPos.containing(c), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
        }
    }

    private void burst(ServerLevel server, Vec3 c, int count) {
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHERRACK.defaultBlockState()),
                c.x, c.y + 0.5, c.z, count, 1.2, 0.6, 1.2, 0.2);
        server.sendParticles(ParticleTypes.LAVA, c.x, c.y + 0.5, c.z, count / 4, 1.0, 0.3, 1.0, 0.1);
    }

    private void line(ServerLevel server, Vec3 dir) {
        com.bryanamaya.tecnocinetico.util.ParticleShapes.line(server, ParticleTypes.FLAME, position().add(dir.scale(2)).add(0, 0.1, 0), position().add(dir.scale(16)).add(0, 0.1, 0),
                7, 1, 0.3, 0, 0.3, 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (burrowed() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;                                                            // bajo tierra no se le puede dar
        }
        if (hunting()) {
            if (source.getEntity() instanceof Player p && !source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
                hear(p.position(), SHOT, Noise.PLAYER);                              // nota de dónde viene el golpe
            }
            if (!(torn && exposed()) && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                amount *= PLATED_FACTOR;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPickable() {
        return !burrowed() && super.isPickable();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return attack() == 0 && !exposed() && !burrowed() && super.doHurtTarget(target);
    }

    /** Botín: un Núcleo de Forja por jugador que luchó (1-4), aleación, piroxita, netherita y componentes. */
    @Override
    protected void loot(int players) {
        drop(new ItemStack(ModItems.FORGE_HEART.get(), players));
        drop(new ItemStack(ModItems.SLAG_ALLOY.get(), 20 + random.nextInt(9)));
        drop(new ItemStack(ModItems.PIROXITE_INGOT.get(), 10 + random.nextInt(5)));
        drop(new ItemStack(Items.NETHERITE_INGOT, 2 + random.nextInt(2)));
        drop(new ItemStack(ModItems.ABYSSAL_COMPONENT.get(), 4));
    }

    @Override
    public void remove(RemovalReason reason) {
        if (rig != null && reason.shouldDestroy() && level() instanceof ServerLevel server) {
            rig.reset(server);
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Plates", platesLeft());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBurrowed(false);                                                          // al cargar, siempre en la superficie
        entityData.set(PLATES_LEFT, tag.contains("Plates") ? tag.getInt("Plates") : -1);
    }

    // pruebas
    public void testSetExposed(int ticks) {
        exposedLeft = ticks;
        setExposed(ticks > 0);
    }
}
