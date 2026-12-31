package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.DashEvents;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.armor.ArmorAbilities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Armadura de Nulita (pasiva, Desfase con Z, velocidad) e Impulsor de Nulita. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class NulliteGameTests {

    /** Jugador sobre una plataforma en el aire, lejos de las otras pruebas. */
    private static FakePlayer onPlatform(GameTestHelper h, String name, int height) {
        BlockPos c = h.absolutePos(BlockPos.ZERO).above(height);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-8, -1, -8), c.offset(8, 5, 8))) {
            h.getLevel().setBlock(b, b.getY() == c.getY() - 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]")) {
            @Override
            public void teleportTo(double x, double y, double z) {
                setPos(x, y, z);                                                 // sin cliente al otro lado de la conexión
            }

            @Override
            public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
                return false;
            }
        };
        p.setGameMode(GameType.SURVIVAL);
        try {                                                                    // sin los 3 s de protección de recién aparecido (un FakePlayer no los gasta)
            for (var f : net.minecraft.server.level.ServerPlayer.class.getDeclaredFields()) {
                f.setAccessible(true);
                if (f.getType() == int.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getInt(p) == 60) {
                    f.setInt(p, 0);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
        return p;
    }

    private static void clear(GameTestHelper h, int height) {
        BlockPos c = h.absolutePos(BlockPos.ZERO).above(height);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-8, -1, -8), c.offset(8, 5, 8))) {
            h.getLevel().setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static void wear(net.minecraft.world.entity.player.Player p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.NULLITE_HELMET.get()));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.NULLITE_CHESTPLATE.get()));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.NULLITE_LEGGINGS.get()));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.NULLITE_BOOTS.get()));
    }

    @GameTest(template = "empty")
    public static void nullitePassiveDoesNotMove(GameTestHelper h) {
        FakePlayer p = onPlatform(h, "nul_pasiva", 40);
        wear(p);
        var pig = EntityType.PIG.create(h.getLevel());
        Vec3 at = p.position();
        int blocked = 0;
        for (int i = 0; i < 600; i++) {
            wear(p);                                                             // nueva en cada golpe: el casco se rompe a los 407
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(pig), 4);
            blocked += p.getHealth() == p.getMaxHealth() ? 1 : 0;
        }
        clear(h, 40);
        h.assertTrue(p.position().equals(at), "La pasiva mueve al jugador");
        h.assertTrue(blocked > 55 && blocked < 130, "La pasiva anula " + blocked + " de 600 (se esperaban ~90)");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nulliteAbilityRepelsAndCools(GameTestHelper h) {
        FakePlayer p = onPlatform(h, "nul_z", 50);
        h.assertTrue(!ArmorAbilities.activate(p), "Se activa sin armadura");
        wear(p);
        h.assertTrue(ArmorAbilities.activate(p) && !ArmorAbilities.activate(p), "No se activa, o se activa dos veces");
        var pig = EntityType.PIG.create(h.getLevel());
        p.setHealth(p.getMaxHealth());
        int moves = 0;
        double floor = p.getY();
        for (int i = 0; i < 200; i++) {
            Vec3 before = p.position();
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(pig), 6);
            moves += p.position().equals(before) ? 0 : 1;
        }
        h.assertTrue(p.getHealth() == p.getMaxHealth(), "Un ataque hizo daño durante el Desfase");
        h.assertTrue(moves == 1 && p.getY() == floor, "En el mismo segundo saltó " + moves + " veces, a y=" + p.getY());
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().starve(), 2);
        h.assertTrue(p.getHealth() < p.getMaxHealth(), "El Desfase protege de lo que no es un ataque");
        // se acabó el efecto: enfriamiento de 90 s, y después vuelve a poder usarse
        var d = p.getPersistentData();
        long left = d.getLong("TecnoPhaseReady") - d.getLong("TecnoPhaseUntil");
        d.putLong("TecnoPhaseUntil", 0);
        h.assertTrue(left == 90 * 20 && !ArmorAbilities.active(p) && !ArmorAbilities.activate(p), "No respeta los 90 s de enfriamiento");
        d.putLong("TecnoPhaseReady", 0);
        h.assertTrue(ArmorAbilities.activate(p), "No se puede volver a usar tras el enfriamiento");
        clear(h, 50);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nulliteSpeed(GameTestHelper h) {
        var p = h.makeMockPlayer();
        double base = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        wear(p);
        for (int i = 0; i < 12; i++) {
            p.tick();
        }
        double fast = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        for (int i = 0; i < 12; i++) {
            p.tick();
        }
        h.assertTrue(Math.abs(fast / base - 1.10) < 0.001, "Velocidad x" + fast / base);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < 1.0E-6, "Sin el conjunto sigue corriendo más");
        h.succeed();
    }

    /** Teletransporta 6 bloques sin batería, se para en las paredes, no pisa lava y respeta su enfriamiento. */
    @GameTest(template = "empty")
    public static void blinkThruster(GameTestHelper h) {
        var level = h.getLevel();
        FakePlayer p = onPlatform(h, "nul_blink", 60);
        ItemStack s = new ItemStack(ModItems.BLINK_THRUSTER.get());
        h.assertTrue(TacticalGear.accepts(TacticalGear.BELT, s), "No va en el puerto del impulsor");
        ExoGameTests.framed(TacticalGear.of(p).orElseThrow()).items().setStackInSlot(TacticalGear.BELT, s);
        Vec3 from = p.position();
        DashEvents.serverDash(p, 1, 0);
        h.assertTrue(Math.abs(p.getX() - from.x - DashEvents.BLINK) < 0.3 && p.getZ() == from.z, "Avanza " + (p.getX() - from.x));
        DashEvents.serverDash(p, -1, 0);
        h.assertTrue(p.getX() > from.x + 5, "No respeta el enfriamiento");
        h.assertTrue(!TacticalGear.of(p).orElseThrow().get(TacticalGear.BELT).isDamaged(), "Gasta batería");
        BlockPos c = BlockPos.containing(from);
        for (int y = 0; y < 4; y++) {
            for (int z = -1; z <= 1; z++) {
                level.setBlock(c.offset(3, y, z), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        p.setPos(from);
        p.getPersistentData().putLong("TecnoDashLast", 0);
        DashEvents.serverDash(p, 1, 0);
        h.assertTrue(p.getX() > from.x + 1 && p.getX() < c.getX() + 3, "Atraviesa la pared: " + (p.getX() - from.x));
        for (int x = -6; x <= -3; x++) {
            level.setBlock(c.offset(x, 0, 0), Blocks.LAVA.defaultBlockState(), 2);
        }
        p.setPos(from);
        p.getPersistentData().putLong("TecnoDashLast", 0);
        DashEvents.serverDash(p, -1, 0);
        boolean lava = level.getFluidState(p.blockPosition()).isEmpty();
        clear(h, 60);
        h.assertTrue(lava, "Acaba dentro de la lava");
        h.succeed();
    }
}
