package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.bandit.BanditChiefEntity;
import com.bryanamaya.tecnocinetico.entity.bandit.BanditEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Saqueadores: papeles con su arma y su meta de combate; el Cabecilla llama refuerzos a media vida (una vez). */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class BanditGameTests {

    @GameTest(template = "empty", batch = "saqueadores", timeoutTicks = 100)
    public static void chiefCallsReinforcementsOnce(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        BanditChiefEntity chief = ModEntities.BANDIT_CHIEF.get().create(level);
        chief.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        chief.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.SPAWN_EGG, null, null);
        chief.setNoAi(true);
        level.addFreshEntity(chief);
        h.assertTrue(chief.getMainHandItem().is(com.bryanamaya.tecnocinetico.item.ModItems.PUMP_SHOTGUN.get()), "El Cabecilla no lleva su escopeta");
        AABB area = new AABB(at).inflate(12, 6, 12);
        chief.setHealth(chief.getMaxHealth() * 0.4F);
        h.runAfterDelay(3, () -> {
            var help = level.getEntitiesOfClass(BanditEntity.class, area, b -> !(b instanceof BanditChiefEntity));
            h.assertTrue(help.size() == 3, "Refuerzos esperados 3, llegaron " + help.size());
            h.assertTrue(help.stream().allMatch(b -> !b.getMainHandItem().isEmpty()), "Un refuerzo llegó sin arma");
            chief.setHealth(chief.getMaxHealth() * 0.3F);
            h.runAfterDelay(3, () -> {
                int again = level.getEntitiesOfClass(BanditEntity.class, area, b -> !(b instanceof BanditChiefEntity)).size();
                h.assertTrue(again == 3, "Volvió a llamar refuerzos: " + again);
                level.getEntitiesOfClass(BanditEntity.class, area).forEach(net.minecraft.world.entity.Entity::discard);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "saqueadores")
    public static void rolesGetTheirWeapons(GameTestHelper h) {
        var level = h.getLevel();
        for (BanditEntity.Role role : BanditEntity.Role.values()) {
            BanditEntity b = ModEntities.BANDIT.get().create(level);
            b.setRole(role);
            var w = b.getMainHandItem().getItem();
            boolean ok = switch (role) {
                case RAIDER -> w == com.bryanamaya.tecnocinetico.item.ModItems.SCRAP_MACHETE.get();
                case SNIPER -> w == com.bryanamaya.tecnocinetico.item.ModItems.BOLT_RIFLE.get() && b.weapon() == com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedGunnerEntity.Weapon.RIFLE;
                case GUNNER -> w != com.bryanamaya.tecnocinetico.item.ModItems.SCRAP_MACHETE.get() && w != net.minecraft.world.item.Items.AIR;
            };
            h.assertTrue(ok, role + " con arma equivocada: " + w);
            var tag = new net.minecraft.nbt.CompoundTag();
            b.addAdditionalSaveData(tag);
            BanditEntity copy = ModEntities.BANDIT.get().create(level);
            copy.readAdditionalSaveData(tag);
            h.assertTrue(copy.role() == role && copy.skinName().equals(b.skinName()), "El papel no se guarda: " + role);
            b.discard();
            copy.discard();
        }
        h.succeed();
    }

    /** Antiaéreo de los jefes (BossAnchor): a un jugador que vuela cerca lo ancla; al que está en el suelo, no. */
    @GameTest(template = "empty", batch = "saqueadores", timeoutTicks = 160)
    public static void bossAnchorsFlyingPlayer(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos col = h.absolutePos(new BlockPos(1, 0, 1));
        level.getChunk(col);
        int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, col.getX(), col.getZ());
        BanditChiefEntity chief = ModEntities.BANDIT_CHIEF.get().create(level);
        chief.moveTo(col.getX() + 0.5, ground, col.getZ() + 0.5, 0, 0);
        chief.setNoAi(true);
        level.addFreshEntity(chief);
        // makeMockPlayer() es creativo (y el anclaje ignora a los creativos): uno de supervivencia
        var flyer = new net.minecraft.world.entity.player.Player(level, col, 0,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "volador")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        flyer.moveTo(col.getX() + 6.5, ground + 8, col.getZ() + 0.5, 0, 0);
        level.addFreshEntity(flyer);
        flyer.setOnGround(false);
        chief.setTarget(flyer);
        var hit = new java.util.concurrent.atomic.AtomicBoolean();
        h.onEachTick(() -> {
            flyer.setPos(col.getX() + 6.5, ground + 8, col.getZ() + 0.5);         // "jetpack": se queda en el aire
            flyer.setOnGround(false);
            if (flyer.hasEffect(com.bryanamaya.tecnocinetico.effect.ModEffects.INERTIA_ANCHOR.get())) {
                hit.set(true);
            }
        });
        h.runAfterDelay(120, () -> {
            boolean ok = hit.get();
            chief.discard();
            flyer.discard();
            h.assertTrue(ok, "El Cabecilla no ancló al jugador que volaba a 8 bloques");
            h.succeed();
        });
    }
}
