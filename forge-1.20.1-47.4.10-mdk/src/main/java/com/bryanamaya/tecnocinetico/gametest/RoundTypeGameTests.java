package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import com.bryanamaya.tecnocinetico.item.custom.MagazineItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Bala Normal y Bala Cinética: un tipo por cargador, y el impacto cinético atraviesa la armadura. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class RoundTypeGameTests {

    @GameTest(template = "empty")
    public static void magazineRoundTypes(GameTestHelper helper) {
        var p = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),            // supervivencia: gasta paquetes
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("mags".getBytes()), "[mags]"));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().clearContent();
        // solo normales: el cargador se llena de normales
        p.getInventory().add(new ItemStack(ModItems.STANDARD_ROUND.get(), 2));
        ItemStack mag = new ItemStack(ModItems.MAGAZINE.get());                             // en la mano (no en el inventario)
        int got = MagazineItem.fillFromInventory(p, mag, false);
        helper.assertTrue(got == 12 && !MagazineItem.isKinetic(mag), "No se llena con balas normales: " + got);
        // con cinéticas en el inventario, un cargador VACÍO se llena de cinéticas
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(ModItems.STANDARD_ROUND.get(), 2));
        p.getInventory().add(new ItemStack(ModItems.KINETIC_ROUND.get(), 1));
        ItemStack mag2 = new ItemStack(ModItems.MAGAZINE.get());
        got = MagazineItem.fillFromInventory(p, mag2, false);
        helper.assertTrue(got == 6 && MagazineItem.isKinetic(mag2), "Un cargador vacío debería llenarse con cinéticas: " + got);
        // ya con cinéticas: no mezcla normales (no quedan cinéticas -> no mete nada)
        got = MagazineItem.fillFromInventory(p, mag2, false);
        helper.assertTrue(got == 0 && MagazineItem.getRounds(mag2) == 6, "Mezcla normales en un cargador de cinéticas");
        // vaciado: pierde la marca
        MagazineItem.setContents(mag2, 0, 0);
        helper.assertTrue(!MagazineItem.isKinetic(mag2), "Un cargador vacío conserva la marca de cinéticas");
        p.getInventory().clearContent();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kineticImpactPierces(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("rounds".getBytes()), "[rounds]"));
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        var a = EntityType.ZOMBIE.create(level);
        var b = EntityType.ZOMBIE.create(level);
        for (var z : java.util.List.of(a, b)) {
            z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
            z.setNoAi(true);
        }
        a.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        b.moveTo(at.getX() + 3.5, at.getY(), at.getZ() + 0.5);
        level.addFreshEntity(a);
        level.addFreshEntity(b);
        float hpA = a.getHealth(), hpB = b.getHealth();
        a.hurt(level.damageSources().playerAttack(player), KineticRounds.bulletDamage(a, 8.0F, false));   // bala normal
        b.hurt(level.damageSources().playerAttack(player), KineticRounds.bulletDamage(b, 8.0F, true));    // bala cinética
        KineticRounds.onHit(level, player, b, 8.0F, new Vec3(1, 0, 0));
        float lostA = hpA - a.getHealth(), lostB = hpB - b.getHealth();
        a.discard();
        b.discard();
        helper.assertTrue(lostA > lostB + 1.0F && lostB > 0, "Contra la carne la bala normal debe hacer más daño que la cinética: " + lostA + " / " + lostB);
        helper.assertTrue(KineticRounds.bulletDamage(com.bryanamaya.tecnocinetico.entity.ModEntities.SENTRY_TURRET.get().create(level), 8.0F, false) == 4.0F,
                "Las balas normales no rebotan en las máquinas");
        helper.succeed();
    }

    /** Bala cinética contra máquinas: el bonus solo se aplica a las entidades de la etiqueta machines. */
    @GameTest(template = "empty")
    public static void kineticVsMachines(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("machines".getBytes()), "[machines]"));
        var drone = com.bryanamaya.tecnocinetico.entity.ModEntities.SENTRY_TURRET.get().create(level);
        var zombie = EntityType.ZOMBIE.create(level);
        helper.assertTrue(drone.getType().is(KineticRounds.MACHINES) && !zombie.getType().is(KineticRounds.MACHINES),
                "La etiqueta de máquinas no reconoce la torreta o incluye al zombi");
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        for (var e : java.util.List.of(drone, zombie)) {
            e.setNoAi(true);
        }
        drone.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        zombie.moveTo(at.getX() + 3.5, at.getY(), at.getZ() + 0.5);
        level.addFreshEntity(drone);
        level.addFreshEntity(zombie);
        float hpD = drone.getHealth(), hpZ = zombie.getHealth();
        KineticRounds.onHit(level, player, drone, 8.0F, new Vec3(1, 0, 0));
        KineticRounds.onHit(level, player, zombie, 8.0F, new Vec3(1, 0, 0));
        float lostD = hpD - drone.getHealth(), lostZ = hpZ - zombie.getHealth();
        drone.discard();
        zombie.discard();
        helper.assertTrue(lostZ == 0 && lostD > 3.0F, "El bonus contra máquinas no se aplica: máquina " + lostD + " / zombi " + lostZ);
        helper.succeed();
    }

    /** Arco de Poleas: tensado completo en 14 ticks y las flechas hacen la mitad a las máquinas. */
    @GameTest(template = "empty")
    public static void arrowsGlanceOffMachines(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("arrows".getBytes()), "[arrows]"));
        var bowStack = new net.minecraft.world.item.ItemStack(com.bryanamaya.tecnocinetico.item.ModItems.COMPOUND_BOW.get());
        helper.assertTrue(com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem.pull(bowStack, 14) == 1.0F
                && com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem.pull(bowStack, 7) == 0.5F, "El arco de poleas no se tensa en 14 ticks");
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        var a = com.bryanamaya.tecnocinetico.entity.ModEntities.SENTRY_TURRET.get().create(level);
        var b = com.bryanamaya.tecnocinetico.entity.ModEntities.SENTRY_TURRET.get().create(level);
        a.setNoAi(true);
        b.setNoAi(true);
        a.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        b.moveTo(at.getX() + 3.5, at.getY(), at.getZ() + 0.5);
        level.addFreshEntity(a);
        level.addFreshEntity(b);
        var arrow = new com.bryanamaya.tecnocinetico.entity.custom.ScrapArrowEntity(level, player);
        float hpA = a.getHealth(), hpB = b.getHealth();
        a.hurt(level.damageSources().arrow(arrow, player), 8.0F);
        b.hurt(level.damageSources().playerAttack(player), 8.0F);
        float lostA = hpA - a.getHealth(), lostB = hpB - b.getHealth();
        a.discard();
        b.discard();
        arrow.discard();
        helper.assertTrue(lostA > 0 && lostA < lostB * 0.7F, "Las flechas no rebotan en las máquinas: " + lostA + " / " + lostB);
        helper.assertTrue(new ItemStack(com.bryanamaya.tecnocinetico.item.ModItems.SCRAP_ARROW.get()).is(net.minecraft.tags.ItemTags.ARROWS),
                "La Flecha de Chatarra no cuenta como flecha para el arco");
        helper.succeed();
    }
}
