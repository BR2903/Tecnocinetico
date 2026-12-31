package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.custom.ContainmentConduitBlock;
import com.bryanamaya.tecnocinetico.block.custom.ContainmentConduitBlock.Flow;
import com.bryanamaya.tecnocinetico.block.custom.ContainmentHatchBlock;
import com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity;
import com.bryanamaya.tecnocinetico.entity.boss.ContainmentRig;
import com.bryanamaya.tecnocinetico.entity.boss.CraneLoadEntity;
import com.bryanamaya.tecnocinetico.entity.boss.SuppressorEntity;
import com.bryanamaya.tecnocinetico.entity.boss.SuppressorPose;
import com.bryanamaya.tecnocinetico.worldgen.structure.ContainmentMinePiece;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;

/** La Mina de Contención puesta entera en el aire: consola, grúa, conductos, pasarela, túnel de servicio y compuerta. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class ContainmentMineGameTests {

    private static final int DEPTH = 30;

    private static BlockPos build(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight() - 40);
        ContainmentMinePiece piece = new ContainmentMinePiece(c, c.getY() + DEPTH, 42L);
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), new ChunkPos(c), c);
        return c;
    }

    private static void clear(ServerLevel level, BlockPos c) {
        BoundingBox b = new ContainmentMinePiece(c, c.getY() + DEPTH, 42L).getBoundingBox();
        level.getEntitiesOfClass(Entity.class, AABB.of(b), e -> !(e instanceof Player)).forEach(Entity::discard);
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            if (!level.getBlockState(p).isAir()) {
                level.removeBlockEntity(p);
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
    }

    private static FakePlayer player(ServerLevel level, BlockPos at) {
        FakePlayer p = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes("mina".getBytes()), "[mina]"));
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        return p;
    }

    private static SuppressorEntity wake(ServerLevel level, BlockPos c) {
        ((CoreConsoleBlockEntity) level.getBlockEntity(c.offset(ContainmentRig.CONSOLE))).activate(player(level, c.offset(0, 60, 0)));
        return level.getEntitiesOfClass(SuppressorEntity.class, new AABB(c).inflate(8)).stream().findFirst().orElse(null);
    }

    private static void run(SuppressorEntity b, int ticks) {
        for (int i = 0; i < ticks && !b.isRemoved(); i++) {
            b.tickCount++;
            b.tick();
        }
    }

    private static LivingEntity dummy(ServerLevel level, BlockPos at) {
        var z = EntityType.HUSK.create(level);
        z.setNoAi(true);
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        z.setHealth(500);
        z.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        level.addFreshEntity(z);
        return z;
    }

    private static boolean all(ServerLevel level, BlockPos c, Map<BlockPos, net.minecraft.world.level.block.state.BlockState> plan) {
        return plan.entrySet().stream().allMatch(e -> level.getBlockState(c.offset(e.getKey())).is(e.getValue().getBlock()));
    }

    private static Flow flow(ServerLevel level, BlockPos c, int i) {
        return level.getBlockState(c.offset(ContainmentRig.anchorSpot(i)).below()).getValue(ContainmentConduitBlock.FLOW);
    }

    private static boolean pull(ServerLevel level, BlockPos c, int panel) {
        BlockPos p = c.offset(ContainmentRig.panels().keySet().stream().toList().get(panel));
        Player who = player(level, p);
        int before = level.getEntitiesOfClass(CraneLoadEntity.class, new AABB(c).inflate(3, 16, 3)).get(0).state();
        level.getBlockState(p).use(level, who, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.NORTH, p, false));
        return level.getEntitiesOfClass(CraneLoadEntity.class, new AABB(c).inflate(3, 16, 3)).get(0).state() != before;
    }

    @GameTest(template = "empty", batch = "mina_1", timeoutTicks = 400)
    public static void mineCraneStunsTheSuppressor(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = build(h);
        boolean plan = all(level, c, ContainmentRig.catwalk()) && all(level, c, ContainmentRig.gate()) && all(level, c, ContainmentRig.panels())
                && all(level, c, ContainmentRig.hanging()) && all(level, c, ContainmentRig.conduit(2, Flow.OFF))
                && ContainmentRig.catwalk().entrySet().stream().filter(e -> e.getValue().is(Blocks.LADDER)).allMatch(e -> e.getValue().canSurvive(level, c.offset(e.getKey())));
        SuppressorEntity b = wake(level, c);
        if (b == null) {
            clear(level, c);
            h.fail("La consola no despierta al Supresor");
            return;
        }
        boolean sealed = level.getBlockState(c.offset(0, 2, ContainmentRig.R + 1)).is(ModBlocks.CORE_BARRIER.get());
        run(b, SuppressorPose.DURATION[SuppressorPose.RESEAL] + 3);
        boolean rig = b.rig() != null && level.getBlockState(c.offset(0, 10, 0)).isAir()
                && level.getEntitiesOfClass(CraneLoadEntity.class, new AABB(c).inflate(3, 16, 3)).size() == 1;
        boolean spots = true;
        int pulse = 0, red = 0;
        for (int i = 0; i < 4; i++) {
            spots &= b.anchor(i) != null && b.anchor(i).blockPosition().equals(c.offset(ContainmentRig.anchorSpot(i)));
            pulse += flow(level, c, i) == Flow.PULSE ? 1 : 0;
            red += flow(level, c, i) == Flow.RED ? 1 : 0;
        }
        // la carga: aturde al jefe, aplasta a quien esté debajo y no a quien esté en el andén
        LivingEntity under = dummy(level, c.offset(1, 1, 1)), safe = dummy(level, c.offset(0, 2, 16));
        float full = b.getHealth();
        boolean pulled = pull(level, c, 0);
        run(b, CraneLoadEntity.FALL_TICKS + 1);
        boolean stunned = b.stunned() && b.shielded() && b.attack() == 0;
        float crushed = full - b.getHealth(), squashed = 500 - under.getHealth(), untouched = 500 - safe.getHealth();
        under.discard();
        safe.discard();
        b.testSequenceLeft(500);
        run(b, SuppressorEntity.STUN_TICKS - 5);
        boolean still = b.stunned();
        run(b, 10);
        boolean over = !b.stunned();
        boolean early = !pull(level, c, 1);                                             // fase 1: no hay que subirla a mano
        run(b, ContainmentRig.REST_TICKS + CraneLoadEntity.RAISE_TICKS - SuppressorEntity.STUN_TICKS + 5);
        boolean up = b.rig().loadState() == CraneLoadEntity.UP;
        b.discard();                                                                    // pelea abandonada
        boolean reset = all(level, c, ContainmentRig.hanging()) && flow(level, c, 0) == Flow.OFF
                && !level.getBlockState(c.offset(0, 2, ContainmentRig.R + 1)).is(ModBlocks.CORE_BARRIER.get());
        clear(level, c);
        h.assertTrue(plan && sealed, "Estructura completa: " + plan + ", salida sellada: " + sealed);
        h.assertTrue(rig && spots && pulse == 1 && red == 3, "Instalación: " + rig + ", anclas en su sitio " + spots + ", conductos " + pulse + "/" + red);
        h.assertTrue(pulled && stunned && crushed > 5, "La carga no aturde: " + pulled + " " + stunned + " daño " + crushed);
        h.assertTrue(squashed > 10 && untouched == 0, "Aplasta " + squashed + " debajo y " + untouched + " en el andén");
        h.assertTrue(still && over, "Aturdido hasta el final: " + still + ", se levanta: " + over);
        h.assertTrue(early && up, "Fase 1: sube sola: " + early + " " + up);
        h.assertTrue(reset, "Al abandonar la pelea no se recoge la instalación");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mina_2", timeoutTicks = 400)
    public static void mineFuryCatwalkAndDeath(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = build(h);
        SuppressorEntity b = wake(level, c);
        run(b, SuppressorPose.DURATION[SuppressorPose.RESEAL] + 3);
        b.setHealth(b.getMaxHealth() * 0.45F);
        run(b, 2);
        // furia: la carga se queda abajo hasta que alguien tira de la palanca
        pull(level, c, 0);
        run(b, ContainmentRig.REST_TICKS + 60);
        boolean stays = b.enraged() && b.rig().loadState() == CraneLoadEntity.DOWN;
        boolean raised = pull(level, c, 2);
        run(b, CraneLoadEntity.RAISE_TICKS + 2);
        raised &= b.rig().loadState() == CraneLoadEntity.UP;
        // embestida contra la pared: se cae la pasarela con quien esté encima
        LivingEntity high = dummy(level, c.offset(20, ContainmentRig.CATWALK + 1, 3));
        b.moveTo(c.getX() + 8.5, c.getY() + 1, c.getZ() + 5.5, -90, 0);
        b.begin(level, SuppressorPose.CHARGE, high);
        run(b, SuppressorPose.DURATION[SuppressorPose.CHARGE]);
        boolean fell = level.getBlockState(c.offset(20, ContainmentRig.CATWALK, 3)).isAir();
        boolean rest = level.getBlockState(c.offset(-20, ContainmentRig.CATWALK, 3)).is(com.bryanamaya.tecnocinetico.block.ModWorldBlocks.RUSTED_GRATE.get());
        high.discard();
        // muerte: el Capataz arrastra el cuerpo hasta el túnel y la reja se cierra
        b.invulnerableTime = 0;
        b.kill();
        run(b, SuppressorEntity.DEATH_TICKS + 3);
        boolean open = level.getBlockState(c.offset(0, 2, -ContainmentRig.R - 1)).isAir() && !b.isRemoved();
        run(b, 201);
        boolean gone = b.isRemoved() && b.getZ() < c.getZ() - ContainmentRig.R;
        boolean closed = all(level, c, ContainmentRig.gate()) && all(level, c, ContainmentRig.hanging());
        CoreConsoleBlockEntity console = (CoreConsoleBlockEntity) level.getBlockEntity(c.offset(ContainmentRig.CONSOLE));
        boolean beaten = console.isBeaten() && console.restLeft() > CoreConsoleBlockEntity.RESPAWN_TICKS - 1000;
        CompoundTag tag = console.saveWithoutMetadata();
        tag.putLong("BeatenAt", level.getGameTime() - CoreConsoleBlockEntity.RESPAWN_TICKS);
        console.load(tag);
        SuppressorEntity again = console.isBeaten() ? null : wake(level, c);
        boolean repaired = false;
        if (again != null) {
            run(again, 2);
            repaired = all(level, c, ContainmentRig.catwalk());
        }
        clear(level, c);
        h.assertTrue(stays && raised, "Furia: la carga se queda abajo " + stays + ", sube con la palanca " + raised);
        h.assertTrue(fell && rest, "Pasarela: cae el tramo " + fell + ", el resto aguanta " + rest);
        h.assertTrue(open && gone && closed, "Muerte: reja abierta " + open + ", cuerpo en el túnel " + gone + ", todo recogido " + closed);
        h.assertTrue(beaten && again != null && repaired, "Vuelve: vencido " + beaten + ", despierta otra vez " + (again != null) + ", arena reparada " + repaired);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mina_3")
    public static void mineHatchNeedsTheModule(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = build(h), hatch = c.offset(1, DEPTH - ContainmentMinePiece.BURIED, ContainmentMinePiece.SHAFT_Z);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(hatch), Direction.UP, hatch, false);
        boolean ladder = true;
        for (int y = 1; y < DEPTH - ContainmentMinePiece.BURIED; y++) {
            BlockPos p = c.offset(0, y, ContainmentMinePiece.SHAFT_Z + 1);
            ladder &= level.getBlockState(p).is(Blocks.LADDER) && level.getBlockState(p).canSurvive(level, p) && level.getBlockState(p.north()).isAir();
        }
        level.getBlockState(hatch).use(level, player(level, hatch.above()), InteractionHand.MAIN_HAND, hit);
        boolean shut = !level.getBlockState(hatch).getValue(ContainmentHatchBlock.OPEN);
        level.getBlockState(hatch).use(level, player(level, hatch.below(3)), InteractionHand.MAIN_HAND, hit);
        long open = BlockPos.betweenClosedStream(hatch.offset(-2, 0, -1), hatch.offset(0, 0, 1)).filter(p -> level.getBlockState(p).is(ModBlocks.CONTAINMENT_HATCH.get())
                && level.getBlockState(p).getValue(ContainmentHatchBlock.OPEN)).count();
        boolean climb = level.getBlockState(hatch).is(net.minecraft.tags.BlockTags.CLIMBABLE);
        level.getBlockState(hatch).tick(level, hatch, level.random);
        boolean closes = !level.getBlockState(hatch).getValue(ContainmentHatchBlock.OPEN);
        clear(level, c);
        h.assertTrue(ladder, "La escalera del pozo tiene huecos o no se puede bajar");
        h.assertTrue(shut && open == 9 && climb && closes, "Compuerta: cerrada desde fuera " + shut + ", hojas abiertas desde dentro " + open
                + ", se trepa " + climb + ", se cierra sola " + closes);
        h.succeed();
    }
}
