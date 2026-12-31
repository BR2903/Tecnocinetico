package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.block.custom.ContainmentConduitBlock;
import com.bryanamaya.tecnocinetico.block.custom.ContainmentConduitBlock.Flow;
import com.bryanamaya.tecnocinetico.block.custom.ContainmentConduitBlock.Shape;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.boss.CranePanelBlock.Lamp;
import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * La instalación de la Mina de Contención durante la pelea con el {@link SuppressorEntity}: grúa, conductos, pasarela y
 * túnel de servicio. La lleva el jefe y no se guarda: al recargar vuelve a montarse, con la carga arriba.
 * <p>Coordenadas locales: (0, 0) el centro de la cámara, {@code y} = 0 el suelo. {@link #at} repara lo que rompió la pelea
 * anterior; hasta entonces la arena se queda con los daños a la vista.
 */
public final class ContainmentRig {

    public static final BlockPos CONSOLE = new BlockPos(5, 1, 20);
    /** Semilado interior, altura de la pasarela y del carro de la grúa. */
    public static final int R = 21, CATWALK = 8, TROLLEY = 13, LOAD_HEIGHT = 2;
    public static final int TUNNEL_END = -34;
    /** Fase 1: la carga vuelve a subir sola tras este rato en el suelo. */
    public static final int REST_TICKS = 300;
    private static final int ANCHOR = 14, LOAD_Y = 1 + CraneLoadEntity.LIFT;

    private final ServerLevel level;
    private final SuppressorEntity boss;
    private final BlockPos origin;
    private final Flow[] flows = new Flow[4];
    @Nullable
    private CraneLoadEntity load;
    private int timer;

    private ContainmentRig(ServerLevel level, SuppressorEntity boss, BlockPos origin) {
        this.level = level;
        this.boss = boss;
        this.origin = origin;
    }

    // ------------------------------------------------------------------ plano (lo usa también la estructura)

    /** Gira 90° por cada ancla: las cuatro esquinas son iguales. */
    private static BlockPos turn(int x, int y, int z, int times) {
        for (int i = 0; i < times; i++) {
            int t = x;
            x = -z;
            z = t;
        }
        return new BlockPos(x, y, z);
    }

    public static BlockPos anchorSpot(int i) {
        return turn(ANCHOR, 1, ANCHOR, i);
    }

    /** Conducto del ancla {@code i}: sale de ella y tuerce hacia la plataforma central. */
    public static Map<BlockPos, BlockState> conduit(int i, Flow flow) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        BlockState s = ModBlocks.CONTAINMENT_CONDUIT.get().defaultBlockState().setValue(ContainmentConduitBlock.FLOW, flow);
        Shape along = i % 2 == 0 ? Shape.X : Shape.Z, across = i % 2 == 0 ? Shape.Z : Shape.X;
        for (int x = ANCHOR; x > 3; x--) {
            out.put(turn(x, 0, ANCHOR, i), s.setValue(ContainmentConduitBlock.SHAPE, x == ANCHOR ? Shape.NODE : along));
        }
        out.put(turn(3, 0, ANCHOR, i), s.setValue(ContainmentConduitBlock.SHAPE, Shape.NODE));
        for (int z = ANCHOR - 1; z > 4; z--) {
            out.put(turn(3, 0, z, i), s.setValue(ContainmentConduitBlock.SHAPE, across));
        }
        return out;
    }

    /** Mandos de la grúa: uno en cada andén (sur, oeste y este), mirando al centro. */
    public static Map<BlockPos, BlockState> panels() {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        Direction[] face = {Direction.NORTH, Direction.EAST, Direction.WEST};
        BlockPos[] at = {new BlockPos(0, 3, 17), new BlockPos(-17, 3, 0), new BlockPos(17, 3, 0)};
        for (int i = 0; i < 3; i++) {
            out.put(at[i], ModBlocks.CRANE_PANEL.get().defaultBlockState().setValue(CranePanelBlock.FACING, face[i]));
        }
        return out;
    }

    private static BlockState bars(boolean alongX) {
        BlockState s = Blocks.IRON_BARS.defaultBlockState();
        return alongX ? s.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true)
                : s.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
    }

    /** Pasarela pegada a las paredes, con barandilla y cuatro escaleras. */
    public static Map<BlockPos, BlockState> catwalk() {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m < R - 2) {
                    continue;
                }
                out.put(new BlockPos(x, CATWALK, z), ModWorldBlocks.RUSTED_GRATE.get().defaultBlockState());
                if (m == R - 2) {
                    boolean corner = Math.abs(x) == Math.abs(z);
                    BlockState s = bars(Math.abs(z) == m);
                    if (corner) {
                        s = Blocks.IRON_BARS.defaultBlockState().setValue(x > 0 ? IronBarsBlock.WEST : IronBarsBlock.EAST, true)
                                .setValue(z > 0 ? IronBarsBlock.NORTH : IronBarsBlock.SOUTH, true);
                    }
                    out.put(new BlockPos(x, CATWALK + 1, z), s);
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            Direction inward = Direction.from2DDataValue(1 + i);                                  // oeste, norte, este, sur
            for (int y = 1; y <= CATWALK; y++) {
                out.put(turn(R, y, 9, i), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, inward));
            }
        }
        return out;
    }

    /** Reja del túnel de servicio. */
    public static Map<BlockPos, BlockState> gate() {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y < CATWALK; y++) {
                out.put(new BlockPos(x, y, -R - 1), bars(true));
            }
        }
        return out;
    }

    /** La carga: una batea de 3×3 con mineral de inercita (coordenadas desde su base). */
    public static Map<BlockPos, BlockState> load() {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean corner = x != 0 && z != 0;
                out.put(new BlockPos(x, 0, z), (corner ? ModWorldBlocks.RUSTED_METAL_BEAM : ModWorldBlocks.RUSTED_METAL_SHEET).get().defaultBlockState());
                out.put(new BlockPos(x, 1, z), (corner ? ModWorldBlocks.RUSTED_METAL_BEAM : ModBlocks.DEEPSLATE_INERCITA_ORE).get().defaultBlockState());
            }
        }
        return out;
    }

    /** La carga colgando, con su cadena, en coordenadas de la cámara. */
    public static Map<BlockPos, BlockState> hanging() {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        load().forEach((p, s) -> out.put(p.above(LOAD_Y), s));
        for (int y = LOAD_Y + LOAD_HEIGHT; y < TROLLEY; y++) {
            out.put(new BlockPos(0, y, 0), Blocks.CHAIN.defaultBlockState());
        }
        return out;
    }

    // ------------------------------------------------------------------ montaje

    /** La instalación de esa consola, reparada y lista; null si no está en una mina (la consola la puso alguien suelta). */
    @Nullable
    static ContainmentRig at(ServerLevel level, BlockPos console, SuppressorEntity boss) {
        BlockPos origin = console.subtract(CONSOLE);
        if (!level.getBlockState(origin.above(TROLLEY)).is(ModWorldBlocks.RUSTED_METAL_SHEET.get())) {
            return null;
        }
        ContainmentRig rig = new ContainmentRig(level, boss, origin);
        rig.repair(catwalk());
        rig.repair(gate());
        rig.repair(panels());
        hanging().keySet().forEach(p -> level.setBlock(origin.offset(p), Blocks.AIR.defaultBlockState(), 2));
        Vec3 c = Vec3.atBottomCenterOf(origin.above());
        level.getEntitiesOfClass(CraneLoadEntity.class, new AABB(c, c).inflate(3, 14, 3)).forEach(CraneLoadEntity::discard);
        rig.load = ModEntities.CRANE_LOAD.get().create(level);
        rig.load.place(c.x, origin.getY() + 1, c.z);
        level.addFreshEntity(rig.load);
        rig.lamp(Lamp.READY);
        return rig;
    }

    private void repair(Map<BlockPos, BlockState> blocks) {
        blocks.forEach((p, s) -> {
            BlockState there = level.getBlockState(origin.offset(p));
            if (there != s && (there.canBeReplaced() || there.is(s.getBlock()))) {
                level.setBlock(origin.offset(p), s, 2);
            }
        });
    }

    List<BlockPos> anchorSpots() {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            out.add(origin.offset(anchorSpot(i)));
        }
        return out;
    }

    public boolean owns(BlockPos pos) {
        return panels().containsKey(pos.subtract(origin));
    }

    /** Centro de la zona de caída, a ras de suelo. */
    public Vec3 dropZone() {
        return Vec3.atBottomCenterOf(origin.above());
    }

    /** Fondo del túnel de servicio, por donde se llevan el cuerpo. */
    Vec3 tunnel(boolean deep) {
        return Vec3.atBottomCenterOf(origin.offset(0, 1, deep ? TUNNEL_END + 3 : -R + 3));
    }

    public int loadState() {
        return load == null ? CraneLoadEntity.UP : load.state();
    }

    // ------------------------------------------------------------------ grúa

    /** Palanca de la grúa. Devuelve null si hizo algo o el motivo (clave del mensaje) por el que no. */
    @Nullable
    public String pull() {
        if (load == null || load.isRemoved()) {
            return "idle";
        }
        switch (load.state()) {
            case CraneLoadEntity.UP -> {
                move(CraneLoadEntity.FALLING, Lamp.MOVING);
                level.playSound(null, load.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 4.0F, 0.5F);
                return null;
            }
            case CraneLoadEntity.DOWN -> {
                if (!boss.enraged()) {
                    return "resting";
                }
                raise();
                return null;
            }
            default -> {
                return "moving";
            }
        }
    }

    private void move(int state, Lamp lamp) {
        load.setState(state);
        timer = 0;
        lamp(lamp);
    }

    private void raise() {
        move(CraneLoadEntity.RAISING, Lamp.MOVING);
        level.playSound(null, load.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 3.0F, 0.5F);
    }

    private void lamp(Lamp lamp) {
        panels().keySet().forEach(p -> {
            BlockState s = level.getBlockState(origin.offset(p));
            if (s.getBlock() instanceof CranePanelBlock) {
                level.setBlock(origin.offset(p), s.setValue(CranePanelBlock.LAMP, lamp), 2);
            }
        });
    }

    void tick() {
        for (int i = 0; i < 4; i++) {
            flow(i, boss.isLinked(i) ? Flow.CYAN : !boss.shielded() ? Flow.OFF : boss.activeAnchor() == i ? Flow.PULSE : Flow.RED);
        }
        if (load == null || load.isRemoved()) {
            return;
        }
        timer++;
        switch (load.state()) {
            case CraneLoadEntity.FALLING -> {
                if (timer >= CraneLoadEntity.FALL_TICKS) {
                    move(CraneLoadEntity.DOWN, Lamp.DOWN);
                    land();
                }
            }
            case CraneLoadEntity.DOWN -> {
                if (!boss.enraged() && timer >= REST_TICKS) {
                    raise();
                }
            }
            case CraneLoadEntity.RAISING -> {
                if (timer % 8 == 0) {
                    level.playSound(null, load.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 2.5F, 0.6F);
                }
                if (timer >= CraneLoadEntity.RAISE_TICKS) {
                    move(CraneLoadEntity.UP, Lamp.READY);
                    level.playSound(null, load.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 3.0F, 1.0F);
                }
            }
            default -> {}
        }
    }

    /** La carga llega al suelo: aturde al jefe si lo pilla debajo y aplasta a cualquier otro. */
    private void land() {
        Vec3 c = dropZone();
        AABB under = new AABB(c, c).inflate(1.5, 0, 1.5).expandTowards(0, 3, 0);
        level.playSound(null, origin, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 5.0F, 0.4F);
        level.playSound(null, origin, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2.5F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), c.x, c.y + 0.3, c.z, 90, 2.2, 0.3, 2.2, 0.2);
        ParticleShapes.ring(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.add(0, 0.2, 0), 2.6, 18);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, under, e -> e != boss && e.isAlive()
                && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            e.hurt(level.damageSources().fallingBlock(load), 24.0F);
            Vec3 out = e.position().subtract(c);
            out = out.horizontalDistanceSqr() < 0.01 ? new Vec3(1, 0, 0) : new Vec3(out.x, 0, out.z).normalize();
            e.push(out.x * 0.9, 0.35, out.z * 0.9);
            e.hurtMarked = true;
        }
        boolean hit = boss.getBoundingBox().intersects(under.inflate(0.8, 0, 0.8)) && boss.crush(level, load);
        if (boss.enraged()) {
            boss.announce(hit ? "message.tecnocinetico.crane.hit_down" : "message.tecnocinetico.crane.down");
        } else if (hit) {
            boss.announce("message.tecnocinetico.crane.hit");
        }
    }

    // ------------------------------------------------------------------ conductos, pasarela y túnel

    private void flow(int i, Flow flow) {
        if (flows[i] == flow) {
            return;
        }
        flows[i] = flow;
        conduit(i, flow).forEach((p, s) -> {
            if (level.getBlockState(origin.offset(p)).is(s.getBlock())) {
                level.setBlock(origin.offset(p), s, 2);
            }
        });
    }

    /** La embestida contra la pared tira el tramo de pasarela de encima. Devuelve los bloques que cayeron. */
    int collapse(Vec3 at) {
        int fallen = 0;
        for (var e : catwalk().entrySet()) {
            BlockPos p = origin.offset(e.getKey());
            double dx = p.getX() + 0.5 - at.x, dz = p.getZ() + 0.5 - at.z;
            if (e.getKey().getY() >= CATWALK && dx * dx + dz * dz <= 16 && level.getBlockState(p).is(e.getValue().getBlock())) {
                level.destroyBlock(p, false);
                fallen++;
            }
        }
        if (fallen > 0) {
            level.playSound(null, BlockPos.containing(at), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 3.0F, 0.5F);
            level.playSound(null, BlockPos.containing(at), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        }
        return fallen;
    }

    void openGate(boolean open) {
        if (open) {
            gate().forEach((p, s) -> level.setBlock(origin.offset(p), Blocks.AIR.defaultBlockState(), 2));
        } else {
            repair(gate());
        }
        level.playSound(null, origin.offset(0, 3, -R - 1), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 4.0F, 0.5F);
    }

    /** Fin de la pelea: conductos apagados y la carga otra vez colgada (en bloques). La pasarela se queda rota. */
    void reset() {
        for (int i = 0; i < 4; i++) {
            flow(i, Flow.OFF);
        }
        discardLoad();
        repair(hanging());
        repair(gate());
        lamp(Lamp.READY);
    }

    void discardLoad() {
        if (load != null) {
            load.discard();
            load = null;
        }
    }
}
