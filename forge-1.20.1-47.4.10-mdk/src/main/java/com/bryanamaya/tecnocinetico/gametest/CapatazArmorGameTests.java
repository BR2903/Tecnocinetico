package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.armor.ArmorAbilities;
import com.bryanamaya.tecnocinetico.item.armor.CapatazArmor;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Armadura del Capataz: toma de control, tregua, límite por golpe y escudo. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class CapatazArmorGameTests {

    private static void wear(FakePlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.CORE_HELMET.get()));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CORE_CHESTPLATE.get()));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.CORE_LEGGINGS.get()));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.CORE_BOOTS.get()));
    }

    private static Mob spawn(FakePlayer p, EntityType<? extends Mob> type) {
        Mob m = type.create(p.level());
        m.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0);
        m.setNoAi(true);
        p.level().addFreshEntity(m);
        return m;
    }

    private static void tick(FakePlayer p) {
        CapatazArmor.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));       // el falso jugador no da ticks
    }

    @GameTest(template = "empty", batch = "capataz_control")
    public static void foremanTakesControlOfEight(GameTestHelper h) {
        FakePlayer p = NulliteGameTests.onPlatform(h, "cap_z", 90);
        List<Mob> mobs = new ArrayList<>();
        try {
            wear(p);
            h.assertTrue(!ArmorAbilities.activate(p) && p.getPersistentData().getLong("TecnoPhaseReady") == 0, "Sin nadie cerca gasta la habilidad");
            for (int i = 0; i < 4; i++) {
                mobs.add(spawn(p, ModEntities.CORRUPTED.get()));
                mobs.add(spawn(p, ModEntities.DRONE.get()));
            }
            mobs.add(spawn(p, ModEntities.CORRUPTED_CREEPER.get()));
            Mob boss = spawn(p, ModEntities.SIEGE_SPIDER.get());
            h.assertTrue(ArmorAbilities.activate(p), "No toma el control");
            long taken = mobs.stream().filter(NetworkHack::hacked).count();
            boolean bossTaken = NetworkHack.hacked(boss);
            boss.discard();
            h.assertTrue(taken == CapatazArmor.MAX && !bossTaken, "Controla a " + taken + " (jefe: " + bossTaken + ")");
            var d = p.getPersistentData();
            h.assertTrue(d.getLong("TecnoPhaseUntil") - h.getLevel().getGameTime() == 20 * 20
                    && d.getLong("TecnoPhaseReady") - d.getLong("TecnoPhaseUntil") == 90 * 20, "Los tiempos no son 20 s y 90 s");
            Mob mine = mobs.stream().filter(NetworkHack::hacked).findFirst().orElseThrow();
            p.invulnerableTime = 0;
            h.assertTrue(!p.hurt(p.damageSources().mobAttack(mine), 5), "Un controlado hiere al jugador");
            // se acaba el tiempo: se apagan, sin botín ni experiencia
            for (Mob m : mobs) {
                if (NetworkHack.hacked(m)) {
                    m.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.SCRAP_METAL.get()));
                    m.setDropChance(EquipmentSlot.OFFHAND, 2);
                    m.getPersistentData().putLong("TecnoHackedUntil", 1);
                    NetworkHack.mobTick(new LivingEvent.LivingTickEvent(m));
                }
            }
            long off = mobs.stream().filter(m -> !m.isAlive()).count();
            int drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6)).size();
            h.assertTrue(off == CapatazArmor.MAX && drops == 0, "Se apagan " + off + " y sueltan " + drops + " objetos");
        } finally {
            mobs.forEach(Mob::discard);
            NulliteGameTests.clear(h, 90);
        }
        h.succeed();
    }

    /** La habilidad de una armadura no sirve al cambiarse a la otra. */
    @GameTest(template = "empty", batch = "capataz_cambio")
    public static void foremanControlIsNotPhase(GameTestHelper h) {
        FakePlayer p = NulliteGameTests.onPlatform(h, "cap_cambio", 90);
        Mob m = spawn(p, ModEntities.CORRUPTED.get());
        try {
            wear(p);
            h.assertTrue(ArmorAbilities.activate(p), "No toma el control");
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.NULLITE_HELMET.get()));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.NULLITE_CHESTPLATE.get()));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.NULLITE_LEGGINGS.get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.NULLITE_BOOTS.get()));
            h.assertTrue(!ArmorAbilities.active(p) && !ArmorAbilities.activate(p), "Cambiar de armadura regala el Desfase");
        } finally {
            m.discard();
            NulliteGameTests.clear(h, 90);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "capataz_tregua")
    public static void foremanTruceUntilYouHit(GameTestHelper h) {
        FakePlayer p = NulliteGameTests.onPlatform(h, "cap_tregua", 90);
        List<Mob> mobs = List.of(spawn(p, ModEntities.CORRUPTED_BRAWLER.get()), spawn(p, ModEntities.SWARM_BODY.get()), spawn(p, ModEntities.SIEGE_SPIDER.get()));
        try {
            Mob lote = mobs.get(0), machine = mobs.get(1), boss = mobs.get(2);
            lote.setTarget(p);
            h.assertTrue(lote.getTarget() == p, "Sin la armadura no lo ataca");
            wear(p);
            p.tickCount = 10;
            tick(p);
            machine.setTarget(p);
            boss.setTarget(p);
            h.assertTrue(lote.getTarget() == null && machine.getTarget() == null, "No respetan la tregua");
            h.assertTrue(boss.getTarget() == p, "El jefe respeta la tregua");
            h.assertTrue(p.getVisibilityPercent(machine) == 0, "La máquina lo ve");
            lote.hurt(p.damageSources().playerAttack(p), 1);
            machine.setTarget(p);
            h.assertTrue(machine.getTarget() == p, "Golpear a uno no rompe la tregua");
            p.getPersistentData().putLong("TecnoCoreProvoked", 0);                       // pasó el tiempo sin golpear
            tick(p);
            h.assertTrue(machine.getTarget() == null, "La tregua no vuelve");
        } finally {
            mobs.forEach(Mob::discard);
            NulliteGameTests.clear(h, 90);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "capataz_escudo")
    public static void foremanShieldAndHitCap(GameTestHelper h) {
        FakePlayer p = NulliteGameTests.onPlatform(h, "cap_escudo", 90);
        var pig = EntityType.PIG.create(h.getLevel());
        try {
            wear(p);
            p.setHealth(p.getMaxHealth());
            p.hurt(p.damageSources().mobAttack(pig), 500);
            float lost = p.getMaxHealth() - p.getHealth();
            h.assertTrue(lost > 0 && lost <= p.getMaxHealth() / 3 + 0.01F, "Un golpe de 500 quitó " + lost);
            p.tickCount = 20;
            tick(p);
            h.assertTrue(p.getAbsorptionAmount() == 0, "El escudo vuelve sin esperar");
            p.getPersistentData().putLong("TecnoCoreHurt", -1000);
            for (int i = 0; i < 12; i++) {
                tick(p);
            }
            h.assertTrue(p.getAbsorptionAmount() == 20, "El escudo tiene " + p.getAbsorptionAmount());
            p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            tick(p);
            h.assertTrue(p.getAbsorptionAmount() == 0, "El escudo se queda al quitarse la armadura");
        } finally {
            NulliteGameTests.clear(h, 90);
        }
        h.succeed();
    }
}
