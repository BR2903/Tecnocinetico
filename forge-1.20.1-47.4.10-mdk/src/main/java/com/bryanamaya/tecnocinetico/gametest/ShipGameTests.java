package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity;
import com.bryanamaya.tecnocinetico.entity.ship.ShipMissileEntity;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;

/** Caza del Capataz con dos personas: plazas, quién manda en cada arma y volver a subir tras el salto. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class ShipGameTests {

    private static FakePlayer player(GameTestHelper helper, String name) {
        FakePlayer p = new FakePlayer(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]"));
        p.moveTo(helper.absolutePos(new BlockPos(1, 3, 1)).getCenter());
        return p;
    }

    private static CoreFighterEntity ship(GameTestHelper helper) {
        CoreFighterEntity ship = ModEntities.CORE_FIGHTER.get().create(helper.getLevel());
        ship.moveTo(helper.absolutePos(new BlockPos(1, 3, 1)).getCenter());
        helper.getLevel().addFreshEntity(ship);
        return ship;
    }

    @GameTest(template = "empty")
    public static void fighterCarriesTwo(GameTestHelper helper) {
        CoreFighterEntity ship = ship(helper);
        FakePlayer pilot = player(helper, "ship_a"), gunner = player(helper, "ship_b"), third = player(helper, "ship_c");
        ship.interact(pilot, InteractionHand.MAIN_HAND);
        boolean alone = ship.hasMissiles(pilot);
        ship.interact(gunner, InteractionHand.MAIN_HAND);
        ship.interact(third, InteractionHand.MAIN_HAND);
        helper.assertTrue(ship.getControllingPassenger() == pilot && ship.gunner() == gunner && !third.isPassenger(),
                "Deben caber dos: el primero pilota, el segundo es el artillero y un tercero no sube");
        ship.positionRider(pilot);
        ship.positionRider(gunner);
        double gap = pilot.position().distanceTo(gunner.position());
        helper.assertTrue(gap > 1.5D && gap < 2.5D, "Las plazas se pisan o están muy lejos: " + gap);
        helper.assertTrue(alone && !ship.hasMissiles(pilot) && ship.hasMissiles(gunner), "Los misiles no cambian de manos");

        ship.control(third, true, true);
        ship.control(gunner, true, false);
        ship.control(pilot, false, true);
        helper.assertTrue(!ship.fireGuns && !ship.fireMissile, "Alguien dispara un arma que no es suya");
        ship.control(pilot, true, false);
        ship.control(gunner, false, true);
        helper.assertTrue(ship.fireGuns && ship.fireMissile, "Piloto y artillero no pueden disparar a la vez");
        ship.tick();
        var missiles = helper.getLevel().getEntitiesOfClass(ShipMissileEntity.class, ship.getBoundingBox().inflate(12), m -> m.getOwner() == gunner);
        missiles.forEach(net.minecraft.world.entity.Entity::discard);
        helper.assertTrue(missiles.size() == 1, "El misil no lo lanza el artillero: " + missiles.size());

        gunner.stopRiding();
        helper.assertTrue(ship.fireGuns && !ship.fireMissile && ship.hasMissiles(pilot), "Al bajarse el artillero se cortan los cañones o el piloto no recupera los misiles");
        gunner.startRiding(ship, true);
        pilot.stopRiding();
        helper.assertTrue(ship.getControllingPassenger() == gunner && !ship.fireGuns && ship.hasMissiles(gunner), "El artillero no toma los mandos");
        gunner.stopRiding();
        ship.discard();
        helper.succeed();
    }

    /** Tras el salto cada uno vuelve a su plaza, aunque el artillero cargue antes el mundo nuevo. */
    @GameTest(template = "empty")
    public static void fighterJumpKeepsSeats(GameTestHelper helper) {
        CoreFighterEntity ship = ship(helper);
        FakePlayer pilot = player(helper, "ship_d"), gunner = player(helper, "ship_e");
        CompoundTag tag = ship.saveWithoutId(new CompoundTag());
        tag.putUUID("PendingPilot", pilot.getUUID());
        tag.putUUID("PendingGunner", gunner.getUUID());
        ship.load(tag);
        helper.assertTrue(ship.saveWithoutId(new CompoundTag()).hasUUID("PendingGunner"), "El artillero pendiente no se guarda");
        ship.remount(Map.of(gunner.getUUID(), gunner)::get);
        helper.assertTrue(!gunner.isPassenger(), "El artillero le quita la plaza al piloto");
        ship.remount(Map.of(gunner.getUUID(), gunner, pilot.getUUID(), pilot)::get);
        helper.assertTrue(ship.getControllingPassenger() == pilot && ship.gunner() == gunner, "No vuelven a sus plazas");
        ship.ejectPassengers();
        ship.discard();
        helper.succeed();
    }
}
