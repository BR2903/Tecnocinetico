package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.fluid.ModFluids;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.machine.ElectricMachineBlockEntity;
import com.bryanamaya.tecnocinetico.machine.MachineRecipes;
import com.bryanamaya.tecnocinetico.machine.OilPumpBlockEntity;
import com.bryanamaya.tecnocinetico.machine.RefineryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Petróleo: Bomba de Extracción, Refinería (gasolina, brea, envasado) y combustible cinético en el laboratorio. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class OilGameTests {

    private static void power(ElectricMachineBlockEntity m) {
        for (int i = 0; i < 40; i++) {
            m.getEnergy().receiveEnergy(2_000, false);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void refineryMakesGasoline(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at, ModBlocks.REFINERY.get());
        var r = (RefineryBlockEntity) helper.getBlockEntity(at);
        power(r);
        r.fluidHandler().fill(new FluidStack(ModFluids.CRUDE_OIL.get(), 2000), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(r.fluidHandler().fill(new FluidStack(ModFluids.GASOLINE.get(), 100), IFluidHandler.FluidAction.SIMULATE) == 0,
                "La refinería acepta gasolina en la entrada");
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(r.outputTank().getFluid().getFluid() == ModFluids.GASOLINE.get() && r.outputTank().getFluidAmount() >= 600,
                    "No refina: " + r.outputTank().getFluidAmount() + " mB de gasolina");
            helper.assertTrue(r.getItems().getStackInSlot(2).is(ModItems.TAR.get()), "No suelta brea");
            r.getItems().insertItem(0, new ItemStack(Items.IRON_INGOT, 2), false);
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(r.getItems().getStackInSlot(1).is(ModItems.FUEL_CANISTER.get()), "No envasa Depósitos de Combustible");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void pumpExtractsOil(GameTestHelper helper) {
        BlockPos oil = new BlockPos(2, 1, 2), pump = new BlockPos(1, 4, 1);
        for (var side : net.minecraft.core.Direction.values()) {
            helper.setBlock(oil.relative(side), Blocks.STONE);                 // encerrado: el agua de una prueba vecina lo inundaba
        }
        helper.setBlock(oil, ModFluids.CRUDE_OIL.block.get());
        helper.setBlock(pump, ModBlocks.OIL_PUMP.get());
        var p = (OilPumpBlockEntity) helper.getBlockEntity(pump);
        power(p);
        p.getItems().insertItem(0, new ItemStack(Items.BUCKET), false);
        helper.succeedWhen(() -> {                                             // tarda unos 110 ticks; con margen por si el servidor va retrasado
            boolean pumped = helper.getBlockState(oil).is(Blocks.STONE);
            ItemStack out = p.getItems().getStackInSlot(1);
            helper.assertTrue(pumped, "La bomba no saca el petróleo: en " + helper.absolutePos(pump) + ", petróleo = " + helper.getBlockState(oil)
                    + ", bomba = " + helper.getBlockState(pump) + ", localizado = " + p.hasDeposit() + ", FE = " + p.getEnergy().getEnergyStored()
                    + ", depósito = " + p.outputTank().getFluidAmount() + ", quitada = " + p.isRemoved());
            helper.assertTrue(out.is(ModFluids.CRUDE_OIL.bucket.get()), "La bomba no llena el cubo: " + out);
        });
    }

    @GameTest(template = "empty")
    public static void kineticFuelRecipe(GameTestHelper helper) {
        var r = MachineRecipes.lab(List.of(new ItemStack(ModItems.CINETRITE_SHARD.get(), 2), ItemStack.EMPTY),
                new FluidStack(ModFluids.GASOLINE.get(), 1000));
        helper.assertTrue(r != null && r.outFluid() != null && r.outFluid().get() == ModFluids.KINETIC_FUEL.get(),
                "Gasolina + cinetrita no da combustible cinético");
        helper.succeed();
    }

    /** Motosierra: tala un árbol natural entero; una columna de troncos sin hojas (casa) solo pierde un bloque. */
    @GameTest(template = "empty")
    public static void chainsawFellsTrees(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = new BlockPos(1, 1, 1), house = new BlockPos(3, 1, 1);
        for (int y = 0; y < 5; y++) {
            helper.setBlock(base.above(y), Blocks.OAK_LOG);
            helper.setBlock(house.above(y), Blocks.OAK_LOG);
        }
        BlockPos dead = new BlockPos(5, 1, 1);                                        // árbol muerto: sin hojas
        for (int y = 0; y < 4; y++) {
            helper.setBlock(dead.above(y), com.bryanamaya.tecnocinetico.block.ModWorldBlocks.DEAD_LOG.get());
        }
        helper.setBlock(dead.above(3).east(), com.bryanamaya.tecnocinetico.block.ModWorldBlocks.DEAD_LOG.get());   // rama
        helper.setBlock(base.above(5), Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, false));
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("7a1c3e52-9d4b-4f1a-8c2e-5b6d7e8f9a02"), "[saw_fell]"));
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack saw = new ItemStack(ModItems.CHAINSAW.get());
        com.bryanamaya.tecnocinetico.item.custom.ChainsawItem.setFuel(saw, 200);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, saw);
        player.gameMode.destroyBlock(helper.absolutePos(base));
        player.gameMode.destroyBlock(helper.absolutePos(house));
        player.gameMode.destroyBlock(helper.absolutePos(dead));
        int deadLeft = 0;
        for (int y = 0; y < 4; y++) {
            if (!helper.getBlockState(dead.above(y)).isAir()) deadLeft++;
        }
        if (!helper.getBlockState(dead.above(3).east()).isAir()) deadLeft++;
        int treeLeft = 0, houseLeft = 0;
        for (int y = 0; y < 5; y++) {
            if (helper.getBlockState(base.above(y)).is(Blocks.OAK_LOG)) treeLeft++;
            if (helper.getBlockState(house.above(y)).is(Blocks.OAK_LOG)) houseLeft++;
        }
        int fuel = com.bryanamaya.tecnocinetico.item.custom.ChainsawItem.fuel(player.getMainHandItem());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(treeLeft == 0, "No tala el árbol entero: quedan " + treeLeft);
        helper.assertTrue(houseLeft == 4, "Tala troncos sin hojas (casa): quedan " + houseLeft);
        helper.assertTrue(deadLeft == 0, "No tala el árbol muerto entero: quedan " + deadLeft);
        helper.assertTrue(fuel == 200 - 6 - 5, "Gasolina gastada: " + fuel);
        helper.succeed();
    }

    /** Motosierra: la tecla R reposta tras la animación (30 ticks) gastando un depósito del inventario. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void chainsawRefuels(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level,                 // propio: otras pruebas usan el común
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("7a1c3e52-9d4b-4f1a-8c2e-5b6d7e8f9a01"), "[saw_refuel]"));
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.getInventory().clearContent();
        ItemStack saw = new ItemStack(ModItems.CHAINSAW.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, saw);
        player.getInventory().add(new ItemStack(ModItems.FUEL_CANISTER.get(), 1));
        com.bryanamaya.tecnocinetico.item.custom.ChainsawItem.startRefuel(player, saw);
        helper.assertTrue(com.bryanamaya.tecnocinetico.item.custom.ChainsawItem.isRefueling(saw), "La tecla R no empieza a repostar");
        helper.runAfterDelay(35, () -> {
            ItemStack held = player.getMainHandItem();
            held.inventoryTick(level, player, 0, true);                               // los jugadores falsos no hacen tick
            int fuel = com.bryanamaya.tecnocinetico.item.custom.ChainsawItem.fuel(held);
            int left = player.getInventory().countItem(ModItems.FUEL_CANISTER.get());
            player.getInventory().clearContent();
            helper.assertTrue(fuel == 100 && left == 0, "No reposta: gasolina " + fuel + ", depósitos " + left);
            helper.succeed();
        });
    }

    /** Lanza Térmica: R reposta con plasma; el rayo quema a lo que tiene delante, calienta y se sobrecalienta; se enfría. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void thermalLanceFires(GameTestHelper helper) {
        var level = helper.getLevel();
        var r = MachineRecipes.lab(List.of(new ItemStack(ModItems.PIROXITE_DUST.get()), new ItemStack(ModItems.SULFUR_DUST.get(), 2)),
                new FluidStack(ModFluids.KINETIC_FUEL.get(), 1000));
        helper.assertTrue(r != null && r.outFluid() != null && r.outFluid().get() == ModFluids.IGNEOUS_PLASMA.get(),
                "Combustible cinético + piroxita + azufre no da plasma ígneo");
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("7a1c3e52-9d4b-4f1a-8c2e-5b6d7e8f9a03"), "[lance]"));
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.getInventory().clearContent();
        ItemStack lance = new ItemStack(ModItems.THERMAL_LANCE.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, lance);
        player.getInventory().add(new ItemStack(ModItems.PLASMA_CELL.get(), 2));
        com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.service(player, lance);
        helper.assertTrue(com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.reloading(lance)
                && !com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.canFire(lance), "La tecla R no empieza la recarga");
        lance.getTag().remove("ReloadEnd");
        com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.finishReload(player, lance);
        helper.assertTrue(com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.fuel(lance) == 1000, "No reposta con 2 células");
        helper.assertTrue(!player.getMainHandItem().getItem().use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "El clic derecho no debe disparar (apunta)");
        // un gólem delante, el jugador mirándolo
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, -90.0F, 0.0F);   // mira hacia +X
        var golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
        golem.moveTo(base.getX() + 5.5, base.getY() - 0.5, base.getZ() + 0.5);
        golem.setNoAi(true);
        level.addFreshEntity(golem);
        boolean firing = true;
        int ticks = 0;
        while (firing && ticks < 300) {
            firing = com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.fireTick(level, player, lance, ticks++);
        }
        boolean hurt = golem.getHealth() < golem.getMaxHealth();
        golem.discard();
        helper.assertTrue(hurt, "El rayo no hace daño a lo que tiene delante");
        helper.assertTrue(com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.overheated(lance) && ticks >= 120 && ticks <= 130,
                "Debería sobrecalentarse a los ~125 ticks: " + ticks);
        helper.assertTrue(!com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.fireTick(level, player, lance, 0), "Dispara sobrecalentada");
        for (int i = 0; i < 60; i++) {
            lance.inventoryTick(level, player, 0, false);
        }
        helper.assertTrue(!com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.overheated(lance), "No se enfría");
        player.getInventory().clearContent();
        helper.succeed();
    }

    /**
     * Con los conectores y el carrete de Crafts & Additions, colocados como lo hace un jugador: el del generador se pone solo a
     * tirar y el de la máquina a empujar, y la energía llega por el alambre.
     */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void fuelGeneratorFeedsWires(GameTestHelper helper) {
        var items = net.minecraftforge.registries.ForgeRegistries.ITEMS;
        var connector = items.getValue(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("createaddition", "connector"));
        var spool = items.getValue(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("createaddition", "copper_spool"));
        if (connector == null || connector == Items.AIR || spool == null || spool == Items.AIR) {
            helper.succeed();                                                        // sin Crafts & Additions no hay nada que probar
            return;
        }
        BlockPos gen = new BlockPos(0, 2, 1), lab = new BlockPos(2, 2, 1);
        helper.setBlock(gen, ModBlocks.FUEL_GENERATOR.get());
        helper.setBlock(lab, ModBlocks.CHEMICAL_LAB.get());
        var g = (com.bryanamaya.tecnocinetico.machine.FuelGeneratorBlockEntity) helper.getBlockEntity(gen);
        var l = (ElectricMachineBlockEntity) helper.getBlockEntity(lab);
        g.getItems().insertItem(0, new ItemStack(ModItems.FUEL_CANISTER.get()), false);
        var player = helper.makeMockPlayer();
        helper.runAfterDelay(5, () -> {
            useOnTop(helper, player, new ItemStack(connector), gen);
            useOnTop(helper, player, new ItemStack(connector), lab);
            String a = helper.getBlockState(gen.above()).toString(), b = helper.getBlockState(lab.above()).toString();
            helper.assertTrue(a.contains("mode=pull"), "El conector del generador no tira: " + a);
            helper.assertTrue(b.contains("mode=push"), "El conector de la máquina no empuja: " + b);
            ItemStack wire = new ItemStack(spool);
            useOnTop(helper, player, wire, gen.above());
            useOnTop(helper, player, wire, lab.above());
        });
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(l.getEnergy().getEnergyStored() > 10_000, "No llega energía por el alambre: " + l.getEnergy().getEnergyStored());
            helper.succeed();
        });
    }

    private static void useOnTop(GameTestHelper helper, net.minecraft.world.entity.player.Player player, ItemStack stack, BlockPos rel) {
        BlockPos p = helper.absolutePos(rel);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(p.getCenter().add(0, 0.5, 0), net.minecraft.core.Direction.UP, p, false)));
    }

    /** Generador de Combustible: quema gasolina, da energía y la empuja a una máquina pegada; un Depósito llena 250 mB. */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void fuelGeneratorPowers(GameTestHelper helper) {
        BlockPos gen = new BlockPos(1, 2, 1), lab = new BlockPos(2, 2, 1);
        helper.setBlock(gen, ModBlocks.FUEL_GENERATOR.get());
        helper.setBlock(lab, ModBlocks.CHEMICAL_LAB.get());
        var g = (com.bryanamaya.tecnocinetico.machine.FuelGeneratorBlockEntity) helper.getBlockEntity(gen);
        var l = (ElectricMachineBlockEntity) helper.getBlockEntity(lab);
        g.getItems().insertItem(0, new ItemStack(ModItems.FUEL_CANISTER.get()), false);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(g.inputTank().getFluid().getFluid() == ModFluids.GASOLINE.get() && g.inputTank().getFluidAmount() > 230,
                    "El depósito no llena el generador: " + g.inputTank().getFluidAmount());
            helper.assertTrue(l.getEnergy().getEnergyStored() > 10_000, "El generador no manda energía a la máquina de al lado: " + l.getEnergy().getEnergyStored());
            helper.assertTrue(g.inputTank().fill(new FluidStack(ModFluids.CRUDE_OIL.get(), 100), IFluidHandler.FluidAction.SIMULATE) == 0,
                    "El generador acepta petróleo");
            helper.succeed();
        });
    }
}
