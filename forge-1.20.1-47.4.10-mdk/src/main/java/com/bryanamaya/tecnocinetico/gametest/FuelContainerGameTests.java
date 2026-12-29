package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.fluid.ModFluids;
import com.bryanamaya.tecnocinetico.gear.GadgetFuel;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem;
import com.bryanamaya.tecnocinetico.item.custom.ChainsawItem;
import com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem;
import com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem;
import com.bryanamaya.tecnocinetico.machine.ElectricFurnaceBlockEntity;
import com.bryanamaya.tecnocinetico.machine.FuelGeneratorBlockEntity;
import com.bryanamaya.tecnocinetico.machine.RefineryBlockEntity;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Envases de combustible que vuelven vacíos y se rellenan, Horno Eléctrico con mejoras y huesos en el Overworld. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class FuelContainerGameTests {

    private static FakePlayer player(GameTestHelper h, String name) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        return p;
    }

    private static void has(GameTestHelper h, FakePlayer p, Item item, int n, String what) {
        int have = p.getInventory().countItem(item);
        h.assertTrue(have == n, what + ": hay " + have + " " + item + " (se esperaban " + n + ")");
    }

    /** Todo lo que gasta combustible devuelve su envase. */
    @GameTest(template = "empty")
    public static void fuelReturnsContainers(GameTestHelper h) {
        Item can = ModItems.EMPTY_FUEL_CANISTER.get(), cell = ModItems.EMPTY_FUEL_CELL.get();
        FakePlayer p = player(h, "fuel_saw");
        p.getInventory().add(new ItemStack(ModItems.FUEL_CANISTER.get(), 2));
        ItemStack saw = new ItemStack(ModItems.CHAINSAW.get());
        ChainsawItem.refuel(p, saw);
        has(h, p, can, 2 - p.getInventory().countItem(ModItems.FUEL_CANISTER.get()), "Motosierra");
        h.assertTrue(p.getInventory().countItem(can) > 0, "La motosierra no devuelve el depósito");

        p = player(h, "fuel_drill");
        p.getInventory().add(new ItemStack(ModItems.KINETIC_FUEL_CELL.get()));
        CombustionDrillItem.refuel(p, new ItemStack(ModItems.COMBUSTION_DRILL.get()));
        has(h, p, cell, 1, "Taladro");

        p = player(h, "fuel_lance");
        p.getInventory().add(new ItemStack(ModItems.PLASMA_CELL.get(), 2));
        ThermalLanceItem.finishReload(p, new ItemStack(ModItems.THERMAL_LANCE.get()));
        has(h, p, cell, 2, "Lanza Térmica");

        p = player(h, "fuel_flame");
        p.getInventory().add(new ItemStack(ModItems.FUEL_CANISTER.get()));
        p.getInventory().add(new ItemStack(ModItems.KINETIC_FUEL_CANISTER.get()));
        AmmoPackItem.take(p, ModItems.FUEL_CANISTER.get(), 1);
        AmmoPackItem.take(p, ModItems.KINETIC_FUEL_CANISTER.get(), 1);
        has(h, p, can, 2, "Lanzallamas");

        var q = h.makeMockPlayer();
        q.getInventory().clearContent();
        TacticalGear g = ExoGameTests.framed(TacticalGear.of(q).orElseThrow());
        ItemStack jet = new ItemStack(ModItems.JETPACK.get());
        jet.setDamageValue(jet.getMaxDamage() - 1);
        g.items().setStackInSlot(TacticalGear.BACK, jet);
        g.setEnabled(TacticalGear.BACK, true);
        q.getInventory().add(new ItemStack(ModItems.FUEL_CANISTER.get()));
        h.assertTrue(GadgetFuel.autoRefuel(q, g, TacticalGear.BACK) && q.getInventory().countItem(can) == 1, "El jetpack no devuelve el depósito");
        h.succeed();
    }

    /** Clic derecho en el inventario, en los dos sentidos, y recetas de la mesa (el cubo vuelve). */
    @GameTest(template = "empty")
    public static void containersRefill(GameTestHelper h) {
        Item can = ModItems.EMPTY_FUEL_CANISTER.get();
        FakePlayer p = player(h, "refill");
        SimpleContainer box = new SimpleContainer(1);
        Slot slot = new Slot(box, 0, 0, 0);
        box.setItem(0, new ItemStack(ModFluids.GASOLINE.bucket.get()));
        ItemStack held = new ItemStack(can, 6);
        h.assertTrue(!held.overrideStackedOnOther(slot, ClickAction.PRIMARY, p), "El clic izquierdo no debe llenar");
        h.assertTrue(held.overrideStackedOnOther(slot, ClickAction.SECONDARY, p), "El clic derecho sobre el cubo no llena");
        h.assertTrue(held.getCount() == 2 && box.getItem(0).is(Items.BUCKET), "Un cubo debe llenar 4 y quedar vacío");
        has(h, p, ModItems.FUEL_CANISTER.get(), 4, "Clic con el depósito");

        box.setItem(0, new ItemStack(can, 3));
        ItemStack[] cursor = {new ItemStack(ModItems.IMPROVISED_FUEL.get(), 5)};
        SlotAccess access = new SlotAccess() {
            @Override
            public ItemStack get() {
                return cursor[0];
            }

            @Override
            public boolean set(ItemStack s) {
                cursor[0] = s;
                return true;
            }
        };
        h.assertTrue(box.getItem(0).overrideOtherStackedOnMe(cursor[0], slot, ClickAction.SECONDARY, p, access), "No llena con Combustible Improvisado");
        h.assertTrue(box.getItem(0).getCount() == 1 && cursor[0].getCount() == 1, "5 improvisados deben llenar 2 depósitos y sobrar 1");
        has(h, p, ModItems.FUEL_CANISTER.get(), 6, "Clic con el improvisado");
        box.setItem(0, new ItemStack(ModFluids.CRUDE_OIL.bucket.get()));
        h.assertTrue(!held.overrideStackedOnOther(slot, ClickAction.SECONDARY, p), "Se llena con petróleo crudo");

        for (int n = 1; n <= 4; n++) {
            craft(h, ModItems.FUEL_CANISTER.get(), n, true, ModFluids.GASOLINE.bucket.get(), can, n);
        }
        for (int n = 1; n <= 2; n++) {
            craft(h, ModItems.KINETIC_FUEL_CELL.get(), n, true, ModFluids.KINETIC_FUEL.bucket.get(), ModItems.EMPTY_FUEL_CELL.get(), n);
            craft(h, ModItems.PLASMA_CELL.get(), n, true, ModFluids.IGNEOUS_PLASMA.bucket.get(), ModItems.EMPTY_FUEL_CELL.get(), n);
        }
        craft(h, ModItems.FUEL_CANISTER.get(), 1, false, can, ModItems.IMPROVISED_FUEL.get(), 2);
        craft(h, ModItems.IMPROVISED_FUEL.get(), 1, false, Items.COAL, Items.BONE_MEAL, 1);
        craft(h, ModItems.EMPTY_FUEL_CELL.get(), 2, false, Items.IRON_INGOT, Items.COPPER_INGOT, 1);
        h.assertTrue(ForgeHooks.getBurnTime(new ItemStack(ModItems.IMPROVISED_FUEL.get()), RecipeType.SMELTING) == 2_400, "El improvisado no arde en el horno");
        h.succeed();
    }

    private static void craft(GameTestHelper h, Item want, int count, boolean bucketBack, Item one, Item many, int n) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int i) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                return true;
            }
        }, 3, 3);
        grid.setItem(0, new ItemStack(one));
        for (int i = 1; i <= n; i++) {
            grid.setItem(i, new ItemStack(many));
        }
        var r = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElse(null);
        ItemStack out = r == null ? ItemStack.EMPTY : r.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(out.is(want) && out.getCount() == count, one + " + " + n + " " + many + " da " + out);
        h.assertTrue(!bucketBack || r.getRemainingItems(grid).get(0).is(Items.BUCKET), "No vuelve el cubo de " + one);
    }

    /** Generador: el depósito vacío sale por la salida. Refinería: rellena depósitos vacíos. Tanques ajenos: lleno o nada. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void machinesKeepContainers(GameTestHelper h) {
        BlockPos gen = new BlockPos(0, 2, 1), ref = new BlockPos(2, 2, 1);
        h.setBlock(gen, ModBlocks.FUEL_GENERATOR.get());
        h.setBlock(ref, ModBlocks.REFINERY.get());
        var g = (FuelGeneratorBlockEntity) h.getBlockEntity(gen);
        var r = (RefineryBlockEntity) h.getBlockEntity(ref);
        g.getItems().insertItem(0, new ItemStack(ModItems.FUEL_CANISTER.get()), false);
        r.outputTank().fill(new FluidStack(ModFluids.GASOLINE.get(), 600), IFluidHandler.FluidAction.EXECUTE);
        r.getItems().insertItem(0, new ItemStack(ModItems.EMPTY_FUEL_CANISTER.get(), 3), false);
        ItemStack one = new ItemStack(ModItems.EMPTY_FUEL_CANISTER.get());
        var cap = FluidUtil.getFluidHandler(one).orElseThrow(IllegalStateException::new);
        h.assertTrue(cap.fill(new FluidStack(ModFluids.GASOLINE.get(), 249), IFluidHandler.FluidAction.EXECUTE) == 0
                && cap.fill(new FluidStack(ModFluids.CRUDE_OIL.get(), 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "Se llena a medias o con petróleo");
        h.assertTrue(cap.fill(new FluidStack(ModFluids.GASOLINE.get(), 1000), IFluidHandler.FluidAction.EXECUTE) == 250
                && cap.getContainer().is(ModItems.FUEL_CANISTER.get()), "No se llena desde un tanque");
        h.runAfterDelay(50, () -> {
            h.assertTrue(g.inputTank().getFluidAmount() > 200 && g.getItems().getStackInSlot(0).isEmpty()
                    && g.getItems().getStackInSlot(1).is(ModItems.EMPTY_FUEL_CANISTER.get()), "El Generador se queda el depósito");
            h.assertTrue(r.getItems().getStackInSlot(1).is(ModItems.FUEL_CANISTER.get()) && r.getItems().getStackInSlot(1).getCount() == 2
                    && r.getItems().getStackInSlot(0).getCount() == 1, "La Refinería no rellena los depósitos vacíos");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 140)
    public static void electricFurnaceUpgrades(GameTestHelper h) {
        BlockPos a = new BlockPos(0, 2, 1), b = new BlockPos(2, 2, 1);
        h.setBlock(a, ModBlocks.ELECTRIC_FURNACE.get());
        h.setBlock(b, ModBlocks.ELECTRIC_FURNACE.get());
        var plain = (ElectricFurnaceBlockEntity) h.getBlockEntity(a);
        var fast = (ElectricFurnaceBlockEntity) h.getBlockEntity(b);
        h.assertTrue(!plain.getItems().insertItem(0, new ItemStack(Items.DIAMOND), true).isEmpty(), "Acepta algo que no se cocina");
        ItemStack coils = new ItemStack(ModItems.FURNACE_COIL.get(), 5);
        h.assertTrue(!fast.getItems().insertItem(0, coils, true).isEmpty() && !fast.getItems().insertItem(2, coils, true).isEmpty(), "La bobina entra en otro hueco");
        h.assertTrue(fast.getItems().insertItem(1, coils, false).getCount() == 2, "Caben más de 3 bobinas");
        fast.getItems().insertItem(2, new ItemStack(ModItems.FURNACE_INSULATION.get(), 3), false);
        for (var f : java.util.List.of(plain, fast)) {
            f.getItems().insertItem(0, new ItemStack(Items.RAW_IRON, 2), false);
            for (int i = 0; i < 40; i++) {
                f.getEnergy().receiveEnergy(1_000, false);
            }
        }
        int start = plain.getEnergy().getEnergyStored();
        h.runAfterDelay(100, () -> {
            h.assertTrue(fast.getItems().getStackInSlot(3).is(Items.IRON_INGOT) && fast.getItems().getStackInSlot(3).getCount() == 2, "Con 3 bobinas no hace 2 en 4 s");
            h.assertTrue(plain.getItems().getStackInSlot(3).isEmpty(), "Sin mejoras tarda menos de 5 s");
            int used = start - fast.getEnergy().getEnergyStored();
            h.assertTrue(used == 2 * 1_920, "Con 3 aislantes gasta " + used + " FE en 2 objetos");
            h.succeed();
        });
        h.assertTrue(ElectricFurnaceBlockEntity.perTick(0, 0) == 40 && ElectricFurnaceBlockEntity.ticks(0) == 160, "Gasto base cambiado");
    }

    /** Los Lotes sustituyen a los esqueletos: tienen que dar huesos. */
    @GameTest(template = "empty")
    public static void batchesDropBones(GameTestHelper h) {
        var level = h.getLevel();
        for (String id : new String[]{"corrupted_frame", "corrupted_gunner", "corrupted"}) {
            var table = level.getServer().getLootData().getLootTable(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "entities/" + id));
            var params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, EntityType.PIG.create(level))
                    .withParameter(LootContextParams.ORIGIN, h.absolutePos(BlockPos.ZERO).getCenter())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
            int n = 0;
            for (int i = 0; i < 600; i++) {
                for (ItemStack s : table.getRandomItems(params)) {
                    n += s.is(Items.BONE) ? s.getCount() : 0;
                }
            }
            double each = n / 600.0, want = id.equals("corrupted_frame") ? 2.0 : 0.25;
            h.assertTrue(Math.abs(each - want) < 0.15, id + " suelta " + each + " huesos de media (se esperaban " + want + ")");
        }
        h.succeed();
    }
}
