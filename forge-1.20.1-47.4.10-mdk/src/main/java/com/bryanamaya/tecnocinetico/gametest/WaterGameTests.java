package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.custom.CoreShots;
import com.bryanamaya.tecnocinetico.entity.custom.DroneEntity;
import com.bryanamaya.tecnocinetico.entity.custom.HarpoonEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.bryanamaya.tecnocinetico.rules.WaterBallistics;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Combate bajo el agua: las balas se frenan, el lanzallamas no enciende, el Arco Voltaico electrifica y el arpón manda. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class WaterGameTests {

    /** Tubo de cristal de 5x5 y 22 de largo (hacia +X) en el aire, relleno de {@code fill}. Devuelve el centro del extremo inicial. */
    private static BlockPos tank(GameTestHelper h, int height, Block fill) {
        BlockPos c = h.absolutePos(BlockPos.ZERO).above(height);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-3, -2, -2), c.offset(19, 2, 2))) {
            int x = b.getX() - c.getX(), y = b.getY() - c.getY(), z = b.getZ() - c.getZ();
            boolean wall = x == -3 || x == 19 || Math.abs(y) == 2 || Math.abs(z) == 2;
            h.getLevel().setBlock(b, (wall ? Blocks.GLASS : fill).defaultBlockState(), 2);
        }
        return c;
    }

    private static void clear(GameTestHelper h, BlockPos c) {
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(c.offset(-3, -2, -2), c.offset(20, 3, 3)),
                e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
        for (int pass = 0; pass < 2; pass++) {                                    // primero el agua, luego el cristal
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-3, -2, -2), c.offset(19, 2, 2))) {
                if (pass == 1 || !h.getLevel().getBlockState(b).is(Blocks.GLASS)) {
                    h.getLevel().setBlock(b, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static FakePlayer shooter(ServerLevel level, BlockPos c, String name, Item gun) {
        FakePlayer p = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]")) {
            @Override
            public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
                return false;
            }
        };
        p.setGameMode(GameType.SURVIVAL);
        try {                                                                    // sin la protección de recién aparecido
            for (var f : net.minecraft.server.level.ServerPlayer.class.getDeclaredFields()) {
                f.setAccessible(true);
                if (f.getType() == int.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getInt(p) == 60) {
                    f.setInt(p, 0);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.moveTo(c.getX() + 0.5, c.getY() - 1, c.getZ() + 0.5, -90, 0);          // mira a +X
        ItemStack stack = new ItemStack(gun);
        stack.getOrCreateTag().putInt("Ammo", 5);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        p.baseTick();                                                             // se entera de que está en el agua
        return p;
    }

    /** Diana sin IA con mucha vida, a {@code dx} bloques. */
    private static Mob target(ServerLevel level, BlockPos c, double dx) {
        Mob z = EntityType.ZOMBIE.create(level);
        z.setNoAi(true);
        z.setPersistenceRequired();
        z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        z.setHealth(200);
        z.moveTo(c.getX() + 0.5 + dx, c.getY() - 1, c.getZ() + 0.5, 0, 0);
        level.addFreshEntity(z);
        z.baseTick();
        return z;
    }

    /** Daño de un disparo a {@code dx} bloques. */
    private static float shot(ServerLevel level, BlockPos c, Item gun, double dx, boolean kinetic) {
        FakePlayer p = shooter(level, c, "agua", gun);
        KineticRounds.set(p.getMainHandItem(), kinetic);
        Mob z = target(level, c, dx);
        ((LongGunItem) gun).tryFire(p, true, 1.0F);
        float lost = 200 - z.getHealth();
        z.discard();
        return lost;
    }

    @GameTest(template = "empty")
    public static void bulletsSlowDownInWater(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos dry = tank(h, 70, Blocks.AIR), wet = tank(h, 78, Blocks.WATER);
        Item rifle = ModItems.BOLT_RIFLE.get();
        float air = shot(level, dry, rifle, 12, false), near = shot(level, wet, rifle, 4, false), mid = shot(level, wet, rifle, 12, false),
                far = shot(level, wet, rifle, 17.5, false), kinetic = shot(level, wet, rifle, 12, true), kineticAir = shot(level, dry, rifle, 12, true),
                rail = shot(level, wet, ModItems.RAIL_RIFLE.get(), 17, false), railAir = shot(level, dry, ModItems.RAIL_RIFLE.get(), 17, false),
                shotNear = shot(level, wet, ModItems.PIPE_SHOTGUN.get(), 1.5, false), shotFar = shot(level, wet, ModItems.PIPE_SHOTGUN.get(), 7, false);
        Vec3 eye = Vec3.atCenterOf(wet);
        double water = WaterBallistics.water(level, eye, eye.add(10, 0, 0));
        clear(h, dry);
        clear(h, wet);
        String all = air + " / " + near + " / " + mid + " / " + far + " / " + kinetic + " de " + kineticAir + " / riel " + rail + " de " + railAir
                + " / perdigones " + shotNear + ", " + shotFar;
        h.assertTrue(Math.abs(water - 10) < 0.6, "Mide mal el agua: " + water);
        h.assertTrue(air > 10 && Math.abs(near - air) < 0.1F, "De cerca el agua no debería quitar daño: " + all);
        h.assertTrue(mid > 1 && mid < air * 0.7F, "A 12 bloques debería llegar floja: " + all);
        h.assertTrue(far == 0, "A 17 bloques no debería llegar: " + all);
        h.assertTrue(kinetic == kineticAir && kineticAir > 0, "La cinética debería aguantar 12 bloques: " + all);
        h.assertTrue(rail > 0 && rail == railAir, "El riel debería aguantar: " + all);
        h.assertTrue(shotNear > 5 && shotFar == 0, "Perdigones: " + all);
        h.succeed();
    }

    /** El agua también protege de los disparos de las máquinas. */
    @GameTest(template = "empty")
    public static void waterStopsEnemyShots(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos wet = tank(h, 86, Blocks.WATER);
        DroneEntity drone = ModEntities.DRONE.get().create(level);
        float[] lost = new float[2];
        for (int i = 0; i < 2; i++) {
            Mob z = target(level, wet, i == 0 ? 4 : 17.5);
            Vec3 from = Vec3.atCenterOf(wet);
            CoreShots.fire(drone, from, new Vec3(1, 0, 0), 32, 10, 0, DroneEntity.class, false);
            lost[i] = 200 - z.getHealth();
            z.discard();
        }
        clear(h, wet);
        h.assertTrue(lost[0] > 5 && lost[1] == 0, "Disparo enemigo en el agua: " + lost[0] + " / " + lost[1]);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fireDiesAndLightningSpreads(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos wet = tank(h, 94, Blocks.WATER);
        Mob z = target(level, wet, 3);
        FakePlayer p = shooter(level, wet, "fuego", ModItems.FLAMETHROWER.get());
        ((LongGunItem) ModItems.FLAMETHROWER.get()).tryFire(p, false);
        float burnt = 200 - z.getHealth();
        int fuel = LongGunItem.getAmmo(p.getMainHandItem());
        // Arco Voltaico: hiere a los que están en el agua, a los lados y detrás, y a quien dispara; no al que está lejos
        Mob behind = target(level, wet, -1.5), distant = target(level, wet, 14);
        FakePlayer arc = shooter(level, wet, "arco", ModItems.ARC_CASTER.get());
        float before = arc.getHealth();
        ((LongGunItem) ModItems.ARC_CASTER.get()).tryFire(arc, false);
        float a = 200 - z.getHealth() - burnt, b = 200 - behind.getHealth(), d = 200 - distant.getHealth(), self = before - arc.getHealth();
        clear(h, wet);
        h.assertTrue(burnt == 0 && fuel == 5, "El lanzallamas funciona bajo el agua: " + burnt + ", combustible " + fuel);
        h.assertTrue(a > 3 && b > 3 && d == 0, "Descarga: delante " + a + ", detrás " + b + ", lejos " + d);
        h.assertTrue(self > 1 && self < a, "Quien dispara también se lleva la descarga: " + self);
        h.succeed();
    }

    /** El virote: recto y con todo su daño en el agua, menos fuera; pega entero a las máquinas; cae y se recoge. */
    @GameTest(template = "empty")
    public static void harpoonRulesTheSea(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos dry = tank(h, 102, Blocks.AIR), wet = tank(h, 110, Blocks.WATER);
        float[] lost = new float[2];
        boolean pickup = false;
        for (int i = 0; i < 2; i++) {
            BlockPos c = i == 0 ? wet : dry;
            FakePlayer p = shooter(level, c, "arpon", ModItems.HARPOON_GUN.get());
            p.getMainHandItem().getOrCreateTag().putInt("Ammo", 1);
            Mob z = target(level, c, i == 0 ? 16 : 8);
            ((LongGunItem) ModItems.HARPOON_GUN.get()).tryFire(p, true);
            h.assertTrue(LongGunItem.getAmmo(p.getMainHandItem()) == 0, "No gasta el virote");
            var bolts = level.getEntitiesOfClass(HarpoonEntity.class, new AABB(c.offset(-3, -2, -2), c.offset(20, 3, 3)));
            h.assertTrue(bolts.size() == 1, "No sale el virote: " + bolts.size());
            HarpoonEntity bolt = bolts.get(0);
            for (int t = 0; t < 60 && !bolt.isRemoved(); t++) {
                bolt.tick();
            }
            lost[i] = 200 - z.getHealth();
            pickup |= !bolt.isRemoved() && bolt.pickup == AbstractArrow.Pickup.ALLOWED;
            bolt.discard();
            z.discard();
        }
        // contra una máquina no rebota como las flechas
        LivingEntity turret = ModEntities.SENTRY_TURRET.get().create(level);
        turret.moveTo(wet.getX() + 6.5, wet.getY() - 1, wet.getZ() + 0.5);
        level.addFreshEntity(turret);
        float hp = turret.getHealth();
        FakePlayer p = shooter(level, wet, "arpon", ModItems.HARPOON_GUN.get());
        HarpoonEntity bolt = new HarpoonEntity(level, p, 20);
        bolt.setPos(wet.getX() + 2.5, wet.getY() - 0.3, wet.getZ() + 0.5);
        bolt.shoot(1, 0, 0, 2.8F, 0);
        level.addFreshEntity(bolt);
        for (int t = 0; t < 10; t++) {
            bolt.tick();
        }
        float machine = hp - turret.getHealth();
        clear(h, dry);
        clear(h, wet);
        h.assertTrue(lost[0] == 20 && Math.abs(lost[1] - 12) < 0.1F, "Daño del virote: agua " + lost[0] + ", tierra " + lost[1]);
        h.assertTrue(pickup, "El virote desaparece al dar");
        h.assertTrue(machine > 11, "El virote rebota en las máquinas: " + machine);
        h.succeed();
    }

    /** Carrete de Arrastre: trae al mob hasta quien dispara; sin módulo no; a una torreta anclada tampoco; cambiar de arma suelta. */
    @GameTest(template = "empty", batch = "arpon_carrete")
    public static void harpoonReelDragsTheTarget(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos dry = tank(h, 102, Blocks.AIR), wet = tank(h, 110, Blocks.WATER);
        double[] end = new double[5];
        boolean free = true;
        for (int i = 0; i < 5; i++) {                                 // 0 agua, 1 tierra, 2 sin módulo, 3 torreta, 4 cambia de arma
            BlockPos c = i == 1 ? dry : wet;
            FakePlayer p = shooter(level, c, "carrete", ModItems.HARPOON_GUN.get());
            ItemStack gun = p.getMainHandItem();
            gun.getOrCreateTag().putInt("Ammo", 1);
            if (i != 2) {
                WeaponModule.install(gun, WeaponModule.HARPOON_REEL);
            }
            Mob z = i == 3 ? ModEntities.SENTRY_TURRET.get().create(level) : target(level, c, i == 1 ? 8 : 14);
            if (i == 3) {
                z.moveTo(c.getX() + 8.5, c.getY() - 1, c.getZ() + 0.5);
                level.addFreshEntity(z);
            }
            z.setNoAi(false);
            z.goalSelector.removeAllGoals(g -> true);
            z.targetSelector.removeAllGoals(g -> true);
            ((LongGunItem) ModItems.HARPOON_GUN.get()).tryFire(p, true);
            HarpoonEntity bolt = level.getEntitiesOfClass(HarpoonEntity.class, new AABB(c.offset(-3, -2, -2), c.offset(20, 3, 3))).get(0);
            for (int t = 0; t < 70; t++) {
                bolt.tick();
                z.tick();
                if (i == 4 && bolt.hooked() != null) {
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
            }
            end[i] = z.distanceTo(p);
            free &= bolt.hooked() == null && !bolt.cabled() && bolt.pickup == AbstractArrow.Pickup.ALLOWED;
            bolt.discard();
            z.discard();
            p.discard();
        }
        clear(h, dry);
        clear(h, wet);
        String all = java.util.Arrays.toString(end);
        h.assertTrue(end[0] < 5 && end[1] < 5, "No arrastra (agua, tierra, sin módulo, torreta, suelta): " + all);
        h.assertTrue(end[2] > 11 && end[3] > 6 && end[4] > 9, "Arrastra lo que no debe: " + all);
        h.assertTrue(free, "El virote se queda enganchado");
        h.succeed();
    }
}
