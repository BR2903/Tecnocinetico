package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedBrawlerEntity;
import com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedFrameEntity;
import com.bryanamaya.tecnocinetico.entity.corrupted.CorruptionSpawns;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Armazón (clavadora, torso roto) y Luchador (escudo, golpe cargado) de Lote. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class LoteGameTests {

    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double dx, double dz, float yaw, boolean ai) {
        var level = h.getLevel();
        BlockPos col = h.absolutePos(BlockPos.ZERO);
        level.getChunk(col);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, col.getX(), col.getZ()) + 14;
        T m = type.create(level);
        m.moveTo(col.getX() + 0.5 + dx, y, col.getZ() + 0.5 + dz, yaw, 0);
        m.yBodyRot = m.yHeadRot = yaw;
        m.setNoGravity(true);
        m.setNoAi(!ai);
        level.addFreshEntity(m);
        return m;
    }

    @GameTest(template = "empty")
    public static void spawnMixReplacesVanilla(GameTestHelper h) {
        RandomSource r = RandomSource.create(7);
        int frames = 0, gunners = 0, brawlers = 0, zombies = 0;
        for (int i = 0; i < 1000; i++) {
            var a = CorruptionSpawns.replacement(EntityType.SKELETON, r);
            var b = CorruptionSpawns.replacement(EntityType.ZOMBIE, r);
            frames += a == ModEntities.CORRUPTED_FRAME.get() ? 1 : 0;
            gunners += a == ModEntities.CORRUPTED_GUNNER.get() ? 1 : 0;
            brawlers += b == ModEntities.CORRUPTED_BRAWLER.get() ? 1 : 0;
            zombies += b == ModEntities.CORRUPTED.get() ? 1 : 0;
        }
        h.assertTrue(frames + gunners == 1000 && frames > 540 && frames < 660, "Armazones " + frames + ", Tiradores " + gunners);
        h.assertTrue(brawlers + zombies == 1000 && brawlers > 200 && brawlers < 300, "Luchadores " + brawlers + ", Zombis " + zombies);
        h.assertTrue(CorruptionSpawns.replacement(EntityType.ENDERMAN, r) == null, "El Enderman no se sustituye");
        h.succeed();
    }

    /** Clava a un cerdo a 8 bloques, y roto sigue haciéndolo. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void frameNailsTargetEvenBroken(GameTestHelper h) {
        var frame = put(h, ModEntities.CORRUPTED_FRAME.get(), 0, 0, -90, true);
        var pig = put(h, EntityType.PIG, 8, 0, 90, false);
        frame.breakLegs();
        frame.setTarget(pig);
        h.succeedWhen(() -> {
            h.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.getLastHurtByMob() == frame, "El Armazón no clava al cerdo");
            frame.discard();
            pig.discard();
        });
    }

    /** Se rompe como mucho una vez (en torno al 35 %), se guarda roto y luego muere de verdad. */
    @GameTest(template = "empty")
    public static void frameBreaksOnce(GameTestHelper h) {
        int broken = 0;
        for (int i = 0; i < 200; i++) {
            var f = ModEntities.CORRUPTED_FRAME.get().create(h.getLevel());
            f.moveTo(h.absolutePos(BlockPos.ZERO).getCenter());
            f.hurt(f.damageSources().magic(), 100);
            if (f.isAlive()) {
                broken++;
                h.assertTrue(f.isBroken() && f.getHealth() == CorruptedFrameEntity.BROKEN_HEALTH && f.getBbHeight() < 1.2F, "Torso mal: " + f.getBbHeight());
                CompoundTag tag = new CompoundTag();
                f.addAdditionalSaveData(tag);
                var copy = ModEntities.CORRUPTED_FRAME.get().create(h.getLevel());
                copy.readAdditionalSaveData(tag);
                h.assertTrue(copy.isBroken() && copy.getBbHeight() < 1.2F, "No se guarda roto");
                f.invulnerableTime = 0;
                f.hurt(f.damageSources().magic(), 100);
                h.assertTrue(f.isDeadOrDying(), "Se rompe dos veces");
            }
        }
        h.assertTrue(broken > 40 && broken < 100, "Se rompen " + broken + " de 200");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void guardShieldBlocksFront(GameTestHelper h) {
        var g = put(h, ModEntities.CORRUPTED_BRAWLER.get(), 0, 0, -90, false);     // mira hacia +X
        var front = put(h, EntityType.PIG, 5, 0, 90, false);
        var back = put(h, EntityType.PIG, -5, 0, 90, false);
        g.setup(true);
        var level = h.getLevel();
        h.assertTrue(!g.hurt(WeaponDamage.bullet(level, front), 10) && g.getHealth() == g.getMaxHealth(), "La bala de frente atraviesa el escudo");
        h.assertTrue(g.hurt(WeaponDamage.bullet(level, back), 5) && g.getHealth() < g.getMaxHealth(), "El escudo protege la espalda");
        float hp = g.getHealth();
        g.invulnerableTime = 0;
        g.hurt(WeaponDamage.bullet(level, front), 15);
        h.assertTrue(!g.hasShield() && g.getHealth() == hp, "El escudo no se rompe con 25 de daño");
        h.assertTrue(g.hurt(WeaponDamage.bullet(level, front), 5) && g.getHealth() < hp, "Sin escudo sigue parando");
        g.discard();
        front.discard();
        back.discard();
        h.succeed();
    }

    /** El golpe cargado avisa antes, da a quien está delante y no a quien está detrás ni a otro Lote. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void breakerSmashesFront(GameTestHelper h) {
        var b = put(h, ModEntities.CORRUPTED_BRAWLER.get(), 0, 0, -90, false);
        b.setup(false);
        var front = put(h, EntityType.IRON_GOLEM, 2, 0, 90, false);
        var back = put(h, EntityType.IRON_GOLEM, -2, 0, 90, false);
        var ally = put(h, ModEntities.CORRUPTED_BRAWLER.get(), 1.5, 0.8, 90, false);
        b.smash();
        h.assertTrue(front.getHealth() == front.getMaxHealth() - CorruptedBrawlerEntity.SMASH_DAMAGE, "No golpea delante: " + front.getHealth());
        h.assertTrue(back.getHealth() == back.getMaxHealth() && ally.getHealth() == ally.getMaxHealth(), "Golpea detrás o a otro Lote");
        front.setHealth(front.getMaxHealth());
        front.invulnerableTime = 0;
        back.discard();
        ally.discard();
        var c = put(h, ModEntities.CORRUPTED_BRAWLER.get(), 0, 0, -90, true);
        c.setup(false);
        b.discard();
        c.setTarget(front);
        h.succeedWhen(() -> {
            h.assertTrue(front.getHealth() <= front.getMaxHealth() - CorruptedBrawlerEntity.SMASH_DAMAGE && front.getLastHurtByMob() == c, "No usa el golpe cargado");
            c.discard();
            front.discard();
        });
    }
}
