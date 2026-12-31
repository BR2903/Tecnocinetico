package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Supplier;

/** Maniquí de Práctica: aguanta y mide cualquier daño, no se mueve y los enemigos (y los jefes) lo tratan como a un jugador. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class PracticeDummyGameTests {

    private static final int R = 9;

    /** Plataforma en el aire: alrededor solo está lo de esta prueba. */
    private static BlockPos platform(GameTestHelper h, int height, boolean build) {
        BlockPos c = h.absolutePos(BlockPos.ZERO).above(height);
        BlockState floor = build ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -1, -R), c.offset(R, 8, R))) {
            h.getLevel().setBlock(b, b.getY() == c.getY() - 1 ? floor : Blocks.AIR.defaultBlockState(), 2);
        }
        return c;
    }

    private static <T extends Entity> T spawn(GameTestHelper h, EntityType<T> type, Vec3 at) {
        T e = type.create(h.getLevel());
        e.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    @GameTest(template = "empty", batch = "practice_dummy_damage")
    public static void dummyMeasuresAndSurvives(GameTestHelper h) {
        BlockPos c = platform(h, 60, true);
        PracticeDummyEntity d = spawn(h, ModEntities.PRACTICE_DUMMY.get(), Vec3.atBottomCenterOf(c));
        var pig = EntityType.PIG.create(h.getLevel());
        d.hurt(d.damageSources().mobAttack(pig), 10);
        h.assertTrue(d.hits() == 1 && Math.abs(d.last() - 10) < 0.01F && d.dps() == d.last(), "Sin armadura mide " + d.last());
        d.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        d.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        h.runAfterDelay(5, () -> {
            d.invulnerableTime = 0;
            d.hurt(d.damageSources().mobAttack(pig), 10);
            h.assertTrue(d.hits() == 2 && d.last() < 9 && Math.abs(d.raw() - 10) < 0.01F && Math.abs(d.total() - 10 - d.last()) < 0.01F,
                    "Con armadura mide " + d.last() + " de " + d.raw() + ", total " + d.total());
            d.invulnerableTime = 0;
            d.hurt(d.damageSources().mobAttack(pig), 1_000_000);
            d.setDeltaMovement(3, 0.5, 3);
            d.setHealth(0);
        });
        h.runAfterDelay(15, () -> {
            boolean ok = d.isAlive() && d.getHealth() == d.getMaxHealth() && d.last() > 100_000
                    && d.position().distanceTo(Vec3.atBottomCenterOf(c)) < 0.05;
            String now = d.isAlive() + " " + d.last() + " " + d.position();
            d.kill();
            boolean gone = d.isRemoved();
            platform(h, 60, false);
            h.assertTrue(ok, "No aguanta o se movió: " + now);
            h.assertTrue(gone, "/kill no lo quita");
            h.succeed();
        });
    }

    /** Cada enemigo, solo con el maniquí, lo elige como objetivo. */
    @GameTest(template = "empty", batch = "practice_dummy_targets", timeoutTicks = 700)
    public static void enemiesTreatItAsPlayer(GameTestHelper h) {
        List<Supplier<? extends EntityType<? extends Mob>>> kinds = List.of(() -> EntityType.HUSK, ModEntities.SIEGE_SPIDER, ModEntities.NETWORK_WATCHER, ModEntities.SWARM_MATRIARCH,
                ModEntities.SUPPRESSOR, ModEntities.DREDGER, com.bryanamaya.tecnocinetico.nether.NetherEntities.FOUNDRY, com.bryanamaya.tecnocinetico.nether.NetherEntities.DEVOURER,
                ModEntities.SENTRY_TURRET, ModEntities.DRONE, com.bryanamaya.tecnocinetico.end.EndEntities.DATA_SPECTER, ModEntities.END_RELAY_TURRET);
        BlockPos c = platform(h, 80, true);
        PracticeDummyEntity d = spawn(h, ModEntities.PRACTICE_DUMMY.get(), Vec3.atBottomCenterOf(c.offset(-6, 0, 0)));
        next(h, kinds, 0, c, d, new StringBuilder());
    }

    private static void next(GameTestHelper h, List<Supplier<? extends EntityType<? extends Mob>>> kinds, int i, BlockPos c, PracticeDummyEntity d, StringBuilder bad) {
        if (i == kinds.size()) {
            d.discard();
            platform(h, 80, false);
            h.assertTrue(bad.isEmpty(), "No atacan al maniquí:" + bad);
            h.succeed();
            return;
        }
        Mob m = spawn(h, kinds.get(i).get(), Vec3.atBottomCenterOf(c.offset(3, 0, 0)));
        m.setYRot(90);
        boolean[] seen = {false};
        for (int t = 1; t <= 38; t++) {
            h.runAfterDelay(t, () -> seen[0] |= m.getTarget() == d);
        }
        h.runAfterDelay(40, () -> {
            if (!seen[0]) {
                bad.append(' ').append(EntityType.getKey(m.getType()).getPath());
            }
            m.discard();
            h.getLevel().getEntitiesOfClass(Entity.class, new AABB(c).inflate(R + 3, 14, R + 3), e -> e != d && !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
            next(h, kinds, i + 1, c, d, bad);
        });
    }
}
