package com.bryanamaya.tecnocinetico.compat.jei;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.entity.PressRecipes;
import com.bryanamaya.tecnocinetico.gear.JetpackItem;
import com.bryanamaya.tecnocinetico.gear.NetherGadgetItem;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.SpecialRecipeDisplays;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.bryanamaya.tecnocinetico.block.entity.AutoKineticPressBlockEntity;
import com.bryanamaya.tecnocinetico.block.entity.WeaponAssemblerBlockEntity;
import com.bryanamaya.tecnocinetico.machine.MachineKind;
import com.bryanamaya.tecnocinetico.menu.AutoKineticPressMenu;
import com.bryanamaya.tecnocinetico.menu.MachineMenu;
import com.bryanamaya.tecnocinetico.menu.ModMenus;
import com.bryanamaya.tecnocinetico.menu.WeaponAssemblerMenu;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Integración con JEI (visor de recetas). Solo se carga si JEI está instalado.
 * - Categoría propia para la Prensa de Ensamblaje Cinético.
 * - Página de información sobre el Banco de Armas y los módulos.
 */
@JeiPlugin
public class TecnocineticoJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    /** Los niveles (Mk I-III) y los acopladores del caza van en el NBT: que JEI los trate como objetos distintos. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, ModItems.JETPACK.get(), (s, context) -> "mk" + JetpackItem.level(s));
        for (var item : List.of(ModItems.THERMAL_COOLER, ModItems.ASH_FILTER, ModItems.ANCHOR_BOOTS)) {
            registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, item.get(), (s, context) -> "mk" + NetherGadgetItem.level(s));
        }
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, ModItems.CORE_FIGHTER.get(), (s, context) -> {
            var tag = s.getTag();
            return tag == null ? "" : (tag.getBoolean("NetherDrive") ? "n" : "") + (tag.getBoolean("EndDrive") ? "e" : "");
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new PressRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new AssemblerRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
        // máquinas eléctricas
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new LabRecipeCategory(gui));
        registration.addRecipeCategories(new AssemblyRecipeCategory(gui));
        for (var t : List.of(MachineRecipeCategory.REFINER, MachineRecipeCategory.CHARGER, MachineRecipeCategory.FABRICATOR, MachineRecipeCategory.REACTION)) {
            registration.addRecipeCategories(new MachineRecipeCategory(gui, t, MachineRecipeCategory.block(t)));
        }
        FluidMachineRecipeCategory.ALL.forEach(t -> registration.addRecipeCategories(new FluidMachineRecipeCategory(gui, t)));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(PressRecipeCategory.TYPE, PressRecipes.all());
        registration.addRecipes(AssemblerRecipeCategory.TYPE, com.bryanamaya.tecnocinetico.block.entity.AssemblerRecipes.all());
        registration.addRecipes(MachineRecipeCategory.REFINER, MachineRecipeCategory.refiner());
        registration.addRecipes(MachineRecipeCategory.CHARGER, MachineRecipeCategory.charger());
        registration.addRecipes(MachineRecipeCategory.FABRICATOR, MachineRecipeCategory.fabricator());
        registration.addRecipes(MachineRecipeCategory.REACTION, MachineRecipeCategory.reaction());
        registration.addRecipes(LabRecipeCategory.TYPE, com.bryanamaya.tecnocinetico.machine.MachineRecipes.LAB);
        registration.addRecipes(AssemblyRecipeCategory.TYPE, com.bryanamaya.tecnocinetico.machine.MachineRecipes.ASSEMBLY);
        FluidMachineRecipeCategory.ALL.forEach(t -> registration.addRecipes(t, FluidMachineRecipeCategory.recipes(t)));
        // recetas especiales (mejorar y recargar gadgets, llenar cargadores): como recetas sin forma de la mesa
        List<net.minecraft.world.item.crafting.CraftingRecipe> special = new ArrayList<>();
        for (SpecialRecipeDisplays.Display d : SpecialRecipeDisplays.all()) {
            var in = net.minecraft.core.NonNullList.<net.minecraft.world.item.crafting.Ingredient>create();
            d.inputs().forEach(s -> in.add(s.hasTag() ? net.minecraftforge.common.crafting.StrictNBTIngredient.of(s)
                    : net.minecraft.world.item.crafting.Ingredient.of(s)));
            special.add(new net.minecraft.world.item.crafting.ShapelessRecipe(
                    ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "jei/" + d.id()), "",
                    net.minecraft.world.item.crafting.CraftingBookCategory.EQUIPMENT, d.output(), in));
        }
        registration.addRecipes(mezz.jei.api.constants.RecipeTypes.CRAFTING, special);
        // Élitros de Propulsión: receta especial (jetpack Mk III con NBT); se enseña como una de mesa
        registration.addRecipes(mezz.jei.api.constants.RecipeTypes.CRAFTING, List.of(new net.minecraft.world.item.crafting.ShapedRecipe(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.bryanamaya.tecnocinetico.Tecnocinetico.MOD_ID, "jei/thruster_elytra"), "",
                net.minecraft.world.item.crafting.CraftingBookCategory.EQUIPMENT, 3, 3,
                com.bryanamaya.tecnocinetico.gear.ThrusterElytraItem.Recipe.display(), new ItemStack(ModItems.THRUSTER_ELYTRA.get()))));
        JeiBridge.addGuideInfo(registration);
        registration.addIngredientInfo(new ItemStack(ModItems.THRUSTER_ELYTRA.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecnocinetico.thruster_elytra_info"));
        // titanio y uranio: solo en la Cámara de Reacción; el uranio es radiactivo
        registration.addIngredientInfo(List.of(new ItemStack(ModBlocks.EXO_WORKSHOP.get()), new ItemStack(ModItems.EXO_FRAME_MELEE_MK1.get()),
                new ItemStack(ModItems.HYDRAULIC_FISTS.get()), new ItemStack(ModItems.ARMOR_PLATES.get()), new ItemStack(ModItems.ADRENALINE.get()),
                new ItemStack(ModItems.CHARGE_RAM.get()), new ItemStack(ModItems.EXO_FRAME_SHOOTER_MK1.get()), new ItemStack(ModItems.FIRE_COMPUTER.get()),
                new ItemStack(ModItems.SPRINT_RELOAD.get()), new ItemStack(ModItems.AUTO_LOADER.get()), new ItemStack(ModItems.STABILIZER_ARMS.get()),
                new ItemStack(ModItems.EXO_FRAME_EXPLORER_MK1.get()), new ItemStack(ModItems.POWER_SERVOS.get()), new ItemStack(ModItems.MAGNETIC_ARM.get()),
                new ItemStack(ModItems.CLIMBING_CLAWS.get()), new ItemStack(ModItems.SHOCK_ABSORBERS.get()), new ItemStack(ModItems.FIELD_WELDER.get()),
                new ItemStack(ModItems.KINETIC_DYNAMO.get()), new ItemStack(ModItems.TERRAIN_SCANNER.get()), new ItemStack(ModItems.STEALTH_FIELD.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.exo_workshop"));
        registration.addIngredientInfo(new ItemStack(ModItems.PATCHED_CANVAS.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecnocinetico.patched_canvas_info"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.RAW_TITANIUM.get()), new ItemStack(ModItems.TITANIUM_DUST.get()),
                        new ItemStack(ModBlocks.TITANIUM_ORE.get()), new ItemStack(ModBlocks.DEEPSLATE_TITANIUM_ORE.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.titanium_info"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.RAW_URANIUM.get()), new ItemStack(ModItems.URANIUM_INGOT.get()),
                        new ItemStack(ModBlocks.URANIUM_ORE.get()), new ItemStack(ModBlocks.DEEPSLATE_URANIUM_ORE.get()),
                        new ItemStack(ModBlocks.URANIUM_BLOCK.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.uranium_info"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.FISSION_REACTOR_KIT.get()), new ItemStack(ModItems.URANIUM_FUEL_ROD.get()),
                        new ItemStack(ModItems.DEPLETED_FUEL_ROD.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.reactor_info"));
        registration.addIngredientInfo(List.of(new ItemStack(com.bryanamaya.tecnocinetico.block.ModBlocks.OIL_PUMP.get()),
                new ItemStack(com.bryanamaya.tecnocinetico.fluid.ModFluids.CRUDE_OIL.bucket.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.oil_pump"));
        registration.addIngredientInfo(List.of(new ItemStack(com.bryanamaya.tecnocinetico.block.ModBlocks.REFINERY.get()),
                new ItemStack(com.bryanamaya.tecnocinetico.fluid.ModFluids.GASOLINE.bucket.get()), new ItemStack(ModItems.TAR.get()),
                new ItemStack(ModItems.FUEL_CANISTER.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.refinery"));
        registration.addIngredientInfo(List.of(new ItemStack(com.bryanamaya.tecnocinetico.fluid.ModFluids.KINETIC_FUEL.bucket.get()),
                new ItemStack(ModItems.KINETIC_FUEL_CELL.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.kinetic_fuel"));
        registration.addIngredientInfo(List.of(new ItemStack(com.bryanamaya.tecnocinetico.fluid.ModFluids.IGNEOUS_PLASMA.bucket.get()),
                new ItemStack(ModItems.PLASMA_CELL.get()), new ItemStack(ModItems.THERMAL_LANCE.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecnocinetico.igneous_plasma"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.CORE_FIGHTER.get()), new ItemStack(ModItems.DIMENSIONAL_DRIVE.get()),
                new ItemStack(ModItems.VECTOR_THRUSTER.get()), new ItemStack(ModItems.ADAPTIVE_FLIGHT_CORE.get()), new ItemStack(ModItems.PRESSURE_HULL.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecnocinetico.core_fighter"));
        registration.addIngredientInfo(List.of(new ItemStack(ModBlocks.ELECTRIC_FURNACE.get()), new ItemStack(ModItems.FURNACE_COIL.get()),
                new ItemStack(ModItems.FURNACE_INSULATION.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.electric_furnace"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.EMPTY_FUEL_CANISTER.get()), new ItemStack(ModItems.EMPTY_FUEL_CELL.get()),
                new ItemStack(ModItems.IMPROVISED_FUEL.get())), VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.fuel_containers"));
        registration.addIngredientInfo(new ItemStack(net.minecraft.world.item.Items.BONE), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecnocinetico.bones"));
        registration.addIngredientInfo(new ItemStack(com.bryanamaya.tecnocinetico.block.ModBlocks.FUEL_GENERATOR.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecnocinetico.fuel_generator"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.STANDARD_ROUND.get()), new ItemStack(ModItems.KINETIC_ROUND.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.rounds"));
        registration.addIngredientInfo(new ItemStack(com.bryanamaya.tecnocinetico.fluid.ModFluids.UNIVERSAL_CELL.get()),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.tecnocinetico.cell_info"));

        // Información: cómo se montan los módulos
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(new ItemStack(ModBlocks.WEAPON_BENCH.get()));
        for (WeaponModule module : WeaponModule.values()) {
            stacks.add(new ItemStack(ModItems.moduleItem(module)));
        }
        registration.addIngredientInfo(stacks, VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecnocinetico.bench_info"));
    }

    /** Fuera de JEI: la Fuente de Energía Creativa (solo para pruebas) y los objetos antiguos que ya no se consiguen. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JeiBridge.runtime = runtime;
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
                List.of(new ItemStack(ModBlocks.CREATIVE_ENERGY_SOURCE.get()), new ItemStack(ModItems.JETPACK_FUEL.get()),
                        new ItemStack(ModItems.PROPULSOR_CELL.get())));
    }

    /**
     * Botón "+" de JEI: pasa los ingredientes del inventario a los huecos de entrada de la máquina abierta (en el
     * mismo orden en que JEI los dibuja). Los líquidos del laboratorio no se pasan: solo los objetos.
     */
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        var h = registration.getTransferHelper();
        machine(registration, MachineKind.REFINER, MachineRecipeCategory.REFINER);
        itemsOnly(registration, h.createBasicRecipeTransferInfo(MachineMenu.class, ModMenus.machine(MachineKind.ELECTRIC_FURNACE).get(),
                mezz.jei.api.constants.RecipeTypes.SMELTING, 0, 1, MachineKind.ELECTRIC_FURNACE.slots(), 36));
        machine(registration, MachineKind.CHARGER, MachineRecipeCategory.CHARGER);
        machine(registration, MachineKind.AMMO_FABRICATOR, MachineRecipeCategory.FABRICATOR);
        machine(registration, MachineKind.REACTION_CHAMBER, MachineRecipeCategory.REACTION);
        machine(registration, MachineKind.CHEMICAL_LAB, LabRecipeCategory.TYPE);
        machine(registration, MachineKind.INDUSTRIAL_ASSEMBLER, AssemblyRecipeCategory.TYPE);
        itemsOnly(registration, h.createBasicRecipeTransferInfo(AutoKineticPressMenu.class, ModMenus.AUTO_KINETIC_PRESS.get(),
                PressRecipeCategory.TYPE, 0, AutoKineticPressBlockEntity.INPUT_SLOTS, AutoKineticPressBlockEntity.INPUT_SLOTS + 1, 36));
        itemsOnly(registration, h.createBasicRecipeTransferInfo(WeaponAssemblerMenu.class, ModMenus.WEAPON_ASSEMBLER.get(),
                AssemblerRecipeCategory.TYPE, 0, WeaponAssemblerBlockEntity.INPUT_SLOTS, WeaponAssemblerBlockEntity.INPUT_SLOTS + 1, 36));
    }

    private static <R> void machine(IRecipeTransferRegistration registration, MachineKind kind, RecipeType<R> type) {
        itemsOnly(registration, registration.getTransferHelper().createBasicRecipeTransferInfo(MachineMenu.class,
                ModMenus.machine(kind).get(), type, 0, kind.inputs.length, kind.slots(), 36));
    }

    /** El manejador básico de JEI, pero ignorando las entradas que no son objetos (tanques de líquido). */
    private static <C extends AbstractContainerMenu, R> void itemsOnly(IRecipeTransferRegistration registration, IRecipeTransferInfo<C, R> info) {
        IRecipeTransferHandlerHelper h = registration.getTransferHelper();
        IRecipeTransferHandler<C, R> base = h.createUnregisteredRecipeTransferHandler(info);
        registration.addRecipeTransferHandler(new IRecipeTransferHandler<C, R>() {
            @Override
            public Class<? extends C> getContainerClass() {
                return base.getContainerClass();
            }

            @Override
            public Optional<MenuType<C>> getMenuType() {
                return base.getMenuType();
            }

            @Override
            public RecipeType<R> getRecipeType() {
                return base.getRecipeType();
            }

            @Override
            public @Nullable IRecipeTransferError transferRecipe(C container, R recipe, IRecipeSlotsView slots, Player player,
                                                                 boolean maxTransfer, boolean doTransfer) {
                List<IRecipeSlotView> views = slots.getSlotViews().stream()
                        .filter(v -> v.getRole() != RecipeIngredientRole.INPUT || v.getItemStacks().findAny().isPresent())
                        .toList();
                return base.transferRecipe(container, recipe, h.createRecipeSlotsView(views), player, maxTransfer, doTransfer);
            }
        }, info.getRecipeType());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.KINETIC_ASSEMBLY_PRESS.get()), PressRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.KINETIC_HAMMER.get()), PressRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.AUTO_KINETIC_PRESS.get()), PressRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ELECTRIC_FURNACE.get()), mezz.jei.api.constants.RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.WEAPON_ASSEMBLER.get()), AssemblerRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHEMICAL_LAB.get()), LabRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.INDUSTRIAL_ASSEMBLER_KIT.get()), AssemblyRecipeCategory.TYPE);
        for (var t : List.of(MachineRecipeCategory.REFINER, MachineRecipeCategory.CHARGER, MachineRecipeCategory.FABRICATOR, MachineRecipeCategory.REACTION)) {
            registration.addRecipeCatalyst(new ItemStack(MachineRecipeCategory.block(t)), t);
        }
        FluidMachineRecipeCategory.ALL.forEach(t -> registration.addRecipeCatalyst(new ItemStack(FluidMachineRecipeCategory.block(t)), t));
    }
}
