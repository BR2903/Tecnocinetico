package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.effect.RadiationEvents;
import com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem;
import com.bryanamaya.tecnocinetico.item.weapon.HeavyLauncherItem;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage;
import com.bryanamaya.tecnocinetico.rules.WeaponTerrain;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Ataque del Misil Nuclear, siempre en el punto marcado. {@link #ARMING}: la marca sigue la mirada de quien arma el lanzador.
 * {@link #INCOMING}: el misil va de camino ({@link #FLIGHT} ticks, con sirena y cuenta atrás para quien esté cerca).
 * {@link #BLAST}: la onda crece hiriendo a lo que alcanza, el cráter se abre poco a poco y queda radiación {@link #FALLOUT} ticks.
 * {@link #RISING} es otra entidad aparte, junto al lanzador: el misil que sube (solo se ve). No se guarda con el mundo.
 */
public class NuclearStrikeEntity extends Entity {

    public static final int ARMING = 0, INCOMING = 1, BLAST = 2, RISING = 3;
    public static final int FLIGHT = 110, FALL = 40, RISE = 50, FALLOUT = 1800, CLOUD = 320;
    public static final double RADIUS = 25.0D, CORE = 12.0D, WAVE = 2.5D, CRATER = 13.0D, DEPTH = 7.0D, HOT = 20.0D;
    /** Un jefe no pierde más de esta parte de su vida por misil. */
    public static final float BOSS_CAP = 0.40F;
    private static final int DIG = 90, CLEAR = 14;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("tecnocinetico_nuke", Comparator.comparingLong(ChunkPos::toLong), 400);

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(NuclearStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(NuclearStrikeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> SHOWN = SynchedEntityData.defineId(NuclearStrikeEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private ServerPlayer owner;
    @Nullable
    private UUID ownerId;
    private float damage;
    private int since;
    private final Set<UUID> struck = new HashSet<>();
    private final Deque<BlockPos> crater = new ArrayDeque<>();
    private final List<BlockPos> floor = new ArrayList<>();
    private boolean terrain;

    public NuclearStrikeEntity(EntityType<? extends NuclearStrikeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    private static NuclearStrikeEntity create(ServerLevel level, ServerPlayer owner, Vec3 at, int state, boolean shown) {
        NuclearStrikeEntity s = new NuclearStrikeEntity(ModEntities.NUCLEAR_STRIKE.get(), level);
        s.owner = owner;
        s.ownerId = owner.getUUID();
        s.setPos(at);
        s.entityData.set(SHOWN, shown);
        s.state(state);
        return s;
    }

    public static NuclearStrikeEntity arming(ServerLevel level, ServerPlayer p) {
        return create(level, p, p.position(), ARMING, false);
    }

    /** Quita la marca de quien estaba armando. */
    public static void cancel(ServerPlayer p) {
        for (NuclearStrikeEntity s : p.serverLevel().getEntities(ModEntities.NUCLEAR_STRIKE.get(), e -> e.state() == ARMING && p.getUUID().equals(e.ownerId))) {
            s.discard();
        }
    }

    public static NuclearStrikeEntity launch(ServerLevel level, ServerPlayer p, BlockHitResult hit, Vec3 muzzle, float damage) {
        NuclearStrikeEntity up = create(level, p, muzzle, RISING, true);
        up.setYRot(p.getYRot());
        up.setXRot(p.getXRot());
        level.addFreshEntity(up);
        level.playSound(null, muzzle.x, muzzle.y, muzzle.z, ModSounds.NUKE_LAUNCH.get(), SoundSource.PLAYERS, 5.0F, 1.0F);
        NuclearStrikeEntity s = create(level, p, ground(level, hit), INCOMING, true);
        s.damage = damage;
        s.keepLoaded(level);
        level.addFreshEntity(s);
        return s;
    }

    public int state() {
        return entityData.get(STATE);
    }

    /** Marca visible (armando, pero sin un punto válido, no se ve). */
    public boolean shown() {
        return entityData.get(SHOWN);
    }

    private void state(int s) {
        since = 0;
        entityData.set(START, level().getGameTime());
        entityData.set(STATE, s);
    }

    /** Ticks en el estado actual. En el cliente sale del reloj del mundo: quien llega tarde ve la nube por donde va. */
    public int since() {
        return level().isClientSide ? (int) Math.max(0, level().getGameTime() - entityData.get(START)) : since;
    }

    /** El misil cae en vertical: se para en lo primero que tape el cielo, sin contar árboles. */
    private static Vec3 ground(ServerLevel level, BlockHitResult hit) {
        BlockPos in = hit.getBlockPos();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(in.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, in.getX(), in.getZ()) - 1, in.getZ());
        for (int i = 0; i < 40 && p.getY() > level.getMinBuildHeight(); i++) {
            BlockState st = level.getBlockState(p);
            if (!st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS) && st.blocksMotion() || !st.getFluidState().isEmpty()) {
                break;
            }
            p.move(0, -1, 0);
        }
        return new Vec3(in.getX() + 0.5, p.getY() + 1, in.getZ() + 0.5);
    }

    private void keepLoaded(ServerLevel level) {
        ChunkPos c = new ChunkPos(blockPosition());
        level.getChunkSource().addRegionTicket(TICKET, c, 4, c);                        // lejos de los jugadores dejaría de avanzar
    }

    @Override
    public void tick() {
        super.tick();
        since++;
        if (!(level() instanceof ServerLevel server)) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bryanamaya.tecnocinetico.client.NuclearClient.tick(this));
            return;
        }
        switch (state()) {
            case ARMING -> follow(server);
            case INCOMING -> incoming(server);
            case BLAST -> blast(server);
            default -> {
                if (since >= RISE) {
                    discard();
                }
            }
        }
    }

    // ------------------------------------------------------------------ aviso

    private void follow(ServerLevel server) {
        if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != server || !(owner.getMainHandItem().getItem() instanceof HeavyLauncherItem gun)) {
            discard();
            return;
        }
        var aim = gun.aim(owner, owner.getMainHandItem());
        boolean ok = aim.problem() == HeavyLauncherItem.Problem.NONE && aim.hit() != null;
        if (ok) {
            setPos(ground(server, aim.hit()));
        }
        entityData.set(SHOWN, ok);
        if (since % 25 == 1) {
            siren(server, owner.position());
            if (ok) {
                siren(server, position());
            }
        }
    }

    private static void siren(ServerLevel server, Vec3 at) {
        server.playSound(null, at.x, at.y, at.z, ModSounds.NUKE_SIREN.get(), SoundSource.PLAYERS, 3.0F, 1.0F);
    }

    private void incoming(ServerLevel server) {
        int left = FLIGHT - since;
        if (left <= 0) {
            detonate(server);
            return;
        }
        if (since % 25 == 1) {
            siren(server, position());
        }
        if (left == FALL) {
            server.playSound(null, getX(), getY(), getZ(), ModSounds.NUKE_FALL.get(), SoundSource.PLAYERS, 4.0F, 1.0F);
        }
        if (left % 20 == 0) {
            for (ServerPlayer p : server.players()) {
                if (p.distanceToSqr(this) < 60 * 60) {
                    p.displayClientMessage(Component.translatable(p.distanceToSqr(this) < RADIUS * RADIUS ? "message.tecnocinetico.nuke.run" : "message.tecnocinetico.nuke.incoming",
                            left / 20).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                }
            }
        }
    }

    // ------------------------------------------------------------------ explosión

    private void detonate(ServerLevel server) {
        state(BLAST);
        keepLoaded(server);
        server.playSound(null, getX(), getY(), getZ(), ModSounds.NUKE_BLAST.get(), SoundSource.PLAYERS, 12.0F, 1.0F);
        planCrater(server);
    }

    private void blast(ServerLevel server) {
        if (since * WAVE <= RADIUS + WAVE) {
            wave(server, Math.min(RADIUS, since * WAVE));
        }
        if (since >= 4) {
            dig(server);
        }
        if (since % 20 == 0) {                                                          // a los jugadores los irradia RadiationEvents; a los jefes, solo la onda
            for (LivingEntity t : server.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(HOT),
                    e -> e.isAlive() && e instanceof net.minecraft.world.entity.monster.Enemy && !SingularityEntity.boss(e))) {
                RadiationEvents.irradiate(t, falloutLevel(server, t.position()), 80, 0);
            }
        }
        if (since >= FALLOUT) {
            discard();
        }
    }

    /** La onda sale del centro: cada uno recibe el golpe cuando le llega. Cubrirse detrás de algo quita algo más de la mitad. */
    private void wave(ServerLevel server, double reach) {
        Vec3 c = position().add(0, 2, 0);
        for (LivingEntity t : server.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(reach + 2), e -> e.isAlive() && !e.isSpectator())) {
            Vec3 d = t.getBoundingBox().getCenter().subtract(position());
            double dist = d.length();
            if (dist > reach || !struck.add(t.getUUID())) {
                continue;
            }
            double k = dist <= CORE ? 1 : 1 - 0.8 * (dist - CORE) / (RADIUS - CORE);
            float seen = dist <= CORE ? 1 : Explosion.getSeenPercent(c, t);
            float dmg = (float) (damage * k * (0.4 + 0.6 * seen));
            if (SingularityEntity.boss(t)) {
                dmg = Math.min(dmg, t.getMaxHealth() * BOSS_CAP);
            }
            t.invulnerableTime = 0;
            if (t.hurt(WeaponDamage.nuclear(server, owner), dmg)) {
                t.setSecondsOnFire(5);
                if (t.isAlive()) {
                    int suit = Tier2ArmorItem.hazmatPieces(t);
                    RadiationEvents.irradiate(t, suit >= 4 ? 0 : 5 - suit, 200, 1);
                }
                double push = 1.9 * k * (1 - Mth.clamp(t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1));
                Vec3 h = new Vec3(d.x, 0, d.z);
                h = h.lengthSqr() < 1.0E-4 ? Vec3.ZERO : h.normalize().scale(push);
                t.setDeltaMovement(t.getDeltaMovement().add(h.x, push * 0.45, h.z));
                t.hurtMarked = true;
            }
        }
    }

    /** Lista de bloques del cráter, del centro hacia fuera. Pasa por los eventos de explosión: los cofres de jefe y las protecciones de otros mods cuentan. */
    private void planCrater(ServerLevel server) {
        BlockPos c = blockPosition();
        Explosion boom = new Explosion(server, this, getX(), getY(), getZ(), (float) CRATER, List.of());
        if (!WeaponTerrain.nuclearCrater(server) || ForgeEventFactory.onExplosionStart(server, boom)) {
            return;
        }
        terrain = true;
        int r = Mth.ceil(CRATER) + 1;
        List<BlockPos> all = boom.getToBlow();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z) + 0.9 * Math.sin(x * 1.7 + z * 0.9) * Math.cos(z * 1.3 - x * 0.6);   // borde irregular
                if (d > CRATER) {
                    continue;
                }
                int bottom = -(int) Math.round(DEPTH * (1 - d * d / (CRATER * CRATER)));
                for (int y = CLEAR; y >= bottom; y--) {
                    BlockPos p = c.offset(x, y, z);
                    if (breakable(server, p)) {
                        all.add(p);
                    }
                }
                floor.add(c.offset(x, bottom - 1, z));
            }
        }
        ForgeEventFactory.onExplosionDetonate(server, boom, new ArrayList<>(), CRATER * 2);
        List<BlockPos> sorted = new ArrayList<>(boom.getToBlow());
        sorted.sort(Comparator.comparingDouble(p -> p.distSqr(c)));
        crater.addAll(sorted);
    }

    private static boolean breakable(ServerLevel server, BlockPos p) {
        BlockState st = server.getBlockState(p);
        return !st.isAir() && !(st.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) && st.getDestroySpeed(server, p) >= 0 && st.getBlock().getExplosionResistance() < 1000
                && !(WeaponTerrain.protectsMachines() && st.hasBlockEntity());
    }

    private void dig(ServerLevel server) {
        if (!terrain) {
            return;
        }
        for (int i = 0; i < DIG && !crater.isEmpty(); i++) {
            BlockPos p = crater.poll();
            if (breakable(server, p)) {                                                 // pudo cambiar desde que se hizo la lista
                server.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        if (crater.isEmpty()) {
            terrain = false;
            scorch(server);
        }
    }

    /** Fondo de roca quemada y, alrededor, tierra calcinada y árboles sin hojas. */
    private void scorch(ServerLevel server) {
        for (BlockPos p : floor) {
            BlockState st = server.getBlockState(p);
            if (breakable(server, p) && st.isCollisionShapeFullBlock(server, p)) {
                int k = random.nextInt(10);
                server.setBlock(p, (k < 5 ? Blocks.BLACKSTONE : k < 8 ? ModWorldBlocks.ASH_BLOCK.get() : k < 9 ? Blocks.TUFF : Blocks.MAGMA_BLOCK).defaultBlockState(), 2);
            }
        }
        BlockPos c = blockPosition();
        int r = (int) HOT;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= CRATER - 1 || d > HOT || random.nextDouble() < (d - CRATER) / (HOT - CRATER) * 0.8) {
                    continue;
                }
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(c.getX() + x, 0, c.getZ() + z);
                p.setY(server.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()));
                for (int i = 0; i < 24; i++) {
                    BlockState st = server.getBlockState(p);
                    if (st.is(BlockTags.LEAVES) || !st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty()) {
                        server.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    } else if (st.is(BlockTags.DIRT)) {
                        server.setBlock(p, (random.nextInt(4) == 0 ? ModWorldBlocks.ASH_BLOCK.get() : Blocks.COARSE_DIRT).defaultBlockState(), 2);
                        break;
                    } else if (!st.isAir() && !st.is(BlockTags.LOGS)) {
                        break;
                    }
                    p.move(0, -1, 0);
                }
            }
        }
        floor.clear();
    }

    // ------------------------------------------------------------------ radiación

    /** Radiación en ese punto: fuerte en el cráter, menos en el borde, y se apaga sola. */
    public static float fallout(Level level, Vec3 at) {
        if (!(level instanceof ServerLevel server)) {
            return 0;
        }
        float dose = 0;
        for (NuclearStrikeEntity s : server.getEntitiesOfClass(NuclearStrikeEntity.class, new AABB(at, at).inflate(HOT), e -> e.state() == BLAST)) {
            double d = s.position().distanceTo(at);
            if (d < HOT) {
                dose += (float) (40 * (1 - d / HOT) * (1 - 0.8 * s.since / FALLOUT));
            }
        }
        return dose;
    }

    /** Nivel de Radiación en ese punto mientras dura la zona: V dentro del cráter, IV alrededor, 0 fuera. */
    public static int falloutLevel(Level level, Vec3 at) {
        int best = 0;
        if (level instanceof ServerLevel server) {
            for (NuclearStrikeEntity s : server.getEntitiesOfClass(NuclearStrikeEntity.class, new AABB(at, at).inflate(HOT), e -> e.state() == BLAST)) {
                double d = s.position().distanceTo(at);
                best = Math.max(best, d <= CRATER ? 5 : d < HOT ? 4 : 0);
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ entidad

    @Override
    protected void defineSynchedData() {
        entityData.define(STATE, ARMING);
        entityData.define(START, 0L);
        entityData.define(SHOWN, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(position(), position()).inflate(40).expandTowards(0, 90, 0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 320 * 320;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
