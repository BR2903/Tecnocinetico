package com.bryanamaya.tecnocinetico.block;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.custom.AutoKineticPressBlock;
import com.bryanamaya.tecnocinetico.block.custom.KineticAssemblyPressBlock;
import com.bryanamaya.tecnocinetico.block.custom.CreativeEnergySourceBlock;
import com.bryanamaya.tecnocinetico.block.custom.WeaponBenchBlock;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Tecnocinetico.MOD_ID);

    // --- MINERALES ---
    public static final RegistryObject<Block> CINETRITE_ORE = registerBlock("cinetrite_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE)
                    .strength(3.0f, 3.0f).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> DEEPSLATE_CINETRITE_ORE = registerBlock("deepslate_cinetrite_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE)
                    .strength(4.5f, 3.0f).requiresCorrectToolForDrops()));

    // --- INERCITA (TIER 2: CONTENCIÓN) ---
    public static final RegistryObject<Block> INERCITA_ORE = registerBlock("inercita_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE)
                    .strength(5.0f, 6.0f).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> DEEPSLATE_INERCITA_ORE = registerBlock("deepslate_inercita_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE)
                    .strength(6.5f, 6.0f).requiresCorrectToolForDrops()));

    // --- PIROXITA (Nether: disipa el calor) y NULITA (End: sin fricción) ---
    public static final RegistryObject<Block> PIROXITE_ORE = registerBlock("piroxite_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.NETHERRACK)
                    .strength(4.0f, 6.0f).requiresCorrectToolForDrops().lightLevel(s -> 3)));

    public static final RegistryObject<Block> NULLITE_ORE = registerBlock("nullite_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.END_STONE)
                    .strength(5.0f, 9.0f).requiresCorrectToolForDrops()));

    /** Piedra del End corrupta: la red de datos se extiende por la isla al despertar el Dragón (end/EndArena). */
    public static final RegistryObject<Block> CORRUPTED_END_STONE = registerBlock("corrupted_end_stone",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.END_STONE).strength(3.5f, 9.0f).requiresCorrectToolForDrops()
                    .lightLevel(s -> 4)));

    // --- Red abandonada de la IA (estructuras del End) ---
    private static BlockBehaviour.Properties network() {
        return BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK).strength(6.0f, 12.0f)
                .requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK);
    }

    /** Blindaje de la Red: muro de las instalaciones de la IA. */
    public static final RegistryObject<Block> NETWORK_PLATING = registerBlock("network_plating", () -> new Block(network()));
    public static final RegistryObject<Block> SERVER_RACK = registerBlock("server_rack",
            () -> new com.bryanamaya.tecnocinetico.end.NetworkBlocks.Facing(network().lightLevel(s -> 3)));
    /** Núcleo de la Red: corazón de un Centro de Datos principal; romperlo destruye ese nodo del Capataz. */
    public static final RegistryObject<Block> NETWORK_NODE_CORE = registerBlock("network_node_core",
            () -> new NetworkNodeCoreBlock(BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                    .strength(50.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).lightLevel(s -> 9)));
    /** Terminal de la Red: muestra un registro de la IA (propiedad entry). */
    public static final RegistryObject<Block> NETWORK_TERMINAL = registerBlock("network_terminal",
            () -> new com.bryanamaya.tecnocinetico.end.NetworkBlocks.Terminal(network().lightLevel(s -> 5)));
    public static final RegistryObject<Block> DATA_CRYSTAL = registerBlock("data_crystal",
            () -> new com.bryanamaya.tecnocinetico.end.NetworkBlocks.Crystal(BlockBehaviour.Properties.copy(Blocks.AMETHYST_CLUSTER).strength(1.5f).lightLevel(s -> 10)
                    .noOcclusion().sound(SoundType.AMETHYST_CLUSTER)));
    public static final RegistryObject<Block> DATA_CABLE = registerBlock("data_cable",
            () -> new net.minecraft.world.level.block.CarpetBlock(BlockBehaviour.Properties.copy(Blocks.BLACK_CARPET).strength(0.4f)
                    .sound(SoundType.METAL)));

    // --- ALEACIÓN ANTIGUA ---
    public static final RegistryObject<Block> ANCIENT_ALLOY_BLOCK = registerBlock("ancient_alloy_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(5.0f, 6.0f).sound(SoundType.NETHERITE_BLOCK)));





    // --- MAQUINARIA ---
    public static final RegistryObject<Block> KINETIC_ASSEMBLY_PRESS = registerBlock("kinetic_assembly_press",
            () -> new KineticAssemblyPressBlock());

    public static final RegistryObject<Block> AUTO_KINETIC_PRESS = registerBlock("auto_kinetic_press",
            () -> new AutoKineticPressBlock());

    // Arena del guardián (Instalación de la IA): consola que lo despierta y barrera que sella la salida
    public static final RegistryObject<Block> CORE_CONSOLE = registerBlock("core_console",
            com.bryanamaya.tecnocinetico.block.custom.CoreConsoleBlock::new);
    /** Válvulas de la arena del Fundidor del Abismo: sin objeto, solo las pone la estructura. */
    public static final RegistryObject<Block> COOLANT_VALVE = BLOCKS.register("coolant_valve",
            com.bryanamaya.tecnocinetico.nether.CoolantValveBlock::new);
    /** Tuberías del tanque de la fundición a las válvulas (sin objeto). */
    public static final RegistryObject<Block> COOLANT_PIPE = BLOCKS.register("coolant_pipe",
            com.bryanamaya.tecnocinetico.nether.CoolantPipeBlock::new);
    /** Máquinas de la excavación del Devorador (sin objeto). */
    public static final RegistryObject<Block> DRILL_PANEL = BLOCKS.register("drill_panel",
            () -> new com.bryanamaya.tecnocinetico.nether.MineMachineBlock(com.bryanamaya.tecnocinetico.nether.MineMachineBlock.Kind.PANEL));
    public static final RegistryObject<Block> DRILL_AUGER = BLOCKS.register("drill_auger",
            () -> new com.bryanamaya.tecnocinetico.nether.MineMachineBlock(com.bryanamaya.tecnocinetico.nether.MineMachineBlock.Kind.AUGER));
    public static final RegistryObject<Block> MINE_TAMPER = BLOCKS.register("mine_tamper",
            () -> new com.bryanamaya.tecnocinetico.nether.MineMachineBlock(com.bryanamaya.tecnocinetico.nether.MineMachineBlock.Kind.TAMPER));
    // Mina de Contención (arena del Supresor): sin objeto, solo los pone la estructura
    public static final RegistryObject<Block> CONTAINMENT_CONDUIT = BLOCKS.register("containment_conduit",
            com.bryanamaya.tecnocinetico.block.custom.ContainmentConduitBlock::new);
    public static final RegistryObject<Block> CONTAINMENT_HATCH = BLOCKS.register("containment_hatch",
            com.bryanamaya.tecnocinetico.block.custom.ContainmentHatchBlock::new);
    public static final RegistryObject<Block> CRANE_PANEL = BLOCKS.register("crane_panel",
            com.bryanamaya.tecnocinetico.entity.boss.CranePanelBlock::new);
    public static final RegistryObject<Block> EMERGENCY_LIGHT = BLOCKS.register("emergency_light", () -> new Block(
            BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(4.0F, 12.0F).noLootTable().lightLevel(s -> 13)));
    public static final RegistryObject<Block> CORE_BARRIER = registerBlock("core_barrier",
            com.bryanamaya.tecnocinetico.block.custom.CoreBarrierBlock::new);

    public static final RegistryObject<Block> WEAPON_ASSEMBLER = registerBlock("weapon_assembler",
            () -> new com.bryanamaya.tecnocinetico.block.custom.WeaponAssemblerBlock());

    public static final RegistryObject<Block> WEAPON_BENCH = registerBlock("weapon_bench",
            WeaponBenchBlock::new);

    public static final RegistryObject<Block> EXO_WORKSHOP = registerBlock("exo_workshop",
            com.bryanamaya.tecnocinetico.block.custom.ExoWorkshopBlock::new);

    // --- PLOMO, ESTAÑO Y TITANIO ---
    public static final RegistryObject<Block> LEAD_ORE = ore("lead_ore", Blocks.STONE, 3.0f);
    public static final RegistryObject<Block> DEEPSLATE_LEAD_ORE = ore("deepslate_lead_ore", Blocks.DEEPSLATE, 4.5f);
    public static final RegistryObject<Block> TIN_ORE = ore("tin_ore", Blocks.STONE, 3.0f);
    public static final RegistryObject<Block> DEEPSLATE_TIN_ORE = ore("deepslate_tin_ore", Blocks.DEEPSLATE, 4.5f);
    public static final RegistryObject<Block> TITANIUM_ORE = ore("titanium_ore", Blocks.STONE, 4.5f);
    public static final RegistryObject<Block> DEEPSLATE_TITANIUM_ORE = ore("deepslate_titanium_ore", Blocks.DEEPSLATE, 6.0f);
    // uranio: brilla un poco; titanio y uranio solo se procesan en la Cámara de Reacción
    public static final RegistryObject<Block> URANIUM_ORE = registerBlock("uranium_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).strength(5.0f, 3.0f).requiresCorrectToolForDrops().lightLevel(s -> 3)));
    public static final RegistryObject<Block> DEEPSLATE_URANIUM_ORE = registerBlock("deepslate_uranium_ore",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE).strength(6.5f, 3.0f).requiresCorrectToolForDrops().lightLevel(s -> 3)));
    public static final RegistryObject<Block> URANIUM_BLOCK = registerBlock("uranium_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(6.0f, 6.0f).lightLevel(s -> 6)));
    public static final RegistryObject<Block> LEAD_BLOCK = registerBlock("lead_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(5.0f, 6.0f)));
    public static final RegistryObject<Block> TIN_BLOCK = registerBlock("tin_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(4.0f, 6.0f)));
    public static final RegistryObject<Block> TITANIUM_BLOCK = registerBlock("titanium_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(7.0f, 9.0f)));

    private static RegistryObject<Block> ore(String name, Block base, float hardness) {
        return registerBlock(name, () -> new Block(BlockBehaviour.Properties.copy(base).strength(hardness, 3.0f).requiresCorrectToolForDrops()));
    }

    // --- MÁQUINAS ELÉCTRICAS (base común en machine/) ---
    public static final RegistryObject<Block> ELECTRIC_REFINER = registerBlock("electric_refiner",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.REFINER,
                    com.bryanamaya.tecnocinetico.machine.RefinerBlockEntity::new));
    /** Horno Eléctrico: cocina con energía; se mejora con Bobinas y Aislante. */
    public static final RegistryObject<Block> ELECTRIC_FURNACE = registerBlock("electric_furnace",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.ELECTRIC_FURNACE,
                    com.bryanamaya.tecnocinetico.machine.ElectricFurnaceBlockEntity::new));
    public static final RegistryObject<Block> CELL_CHARGER = registerBlock("cell_charger",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.CHARGER,
                    com.bryanamaya.tecnocinetico.machine.ChargerBlockEntity::new));
    public static final RegistryObject<Block> AMMO_FABRICATOR = registerBlock("ammo_fabricator",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.AMMO_FABRICATOR,
                    com.bryanamaya.tecnocinetico.machine.AmmoFabricatorBlockEntity::new));

    public static final RegistryObject<Block> REACTION_CHAMBER = BLOCKS.register("reaction_chamber",
            () -> new com.bryanamaya.tecnocinetico.structure.MultiblockMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.REACTION_CHAMBER,
                    com.bryanamaya.tecnocinetico.machine.ReactionChamberBlockEntity::new, () -> com.bryanamaya.tecnocinetico.structure.Structures.CHAMBER,
                    ModItems.REACTION_CHAMBER_KIT));
    public static final RegistryObject<Block> REACTION_CHAMBER_PART = BLOCKS.register("reaction_chamber_part",
            () -> new com.bryanamaya.tecnocinetico.structure.StructurePartBlock(true, false));

    public static final RegistryObject<Block> FUEL_GENERATOR = registerBlock("fuel_generator",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.FUEL_GENERATOR,
                    com.bryanamaya.tecnocinetico.machine.FuelGeneratorBlockEntity::new, false));
    public static final RegistryObject<Block> REFINERY = registerBlock("refinery",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.REFINERY,
                    com.bryanamaya.tecnocinetico.machine.RefineryBlockEntity::new, false));
    public static final RegistryObject<Block> OIL_PUMP = registerBlock("oil_pump",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.OIL_PUMP,
                    com.bryanamaya.tecnocinetico.machine.OilPumpBlockEntity::new, false));
    public static final RegistryObject<Block> CHEMICAL_LAB = registerBlock("chemical_lab",
            () -> new com.bryanamaya.tecnocinetico.machine.ElectricMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.CHEMICAL_LAB,
                    com.bryanamaya.tecnocinetico.machine.ChemicalLabBlockEntity::new, false));

    // --- ESTRUCTURAS GRANDES (se despliegan desde un kit; núcleo + piezas, sin objeto propio) ---
    public static final RegistryObject<Block> FISSION_REACTOR = BLOCKS.register("fission_reactor",
            () -> new com.bryanamaya.tecnocinetico.structure.MultiblockMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.FISSION_REACTOR,
                    com.bryanamaya.tecnocinetico.machine.FissionReactorBlockEntity::new, () -> com.bryanamaya.tecnocinetico.structure.Structures.REACTOR,
                    ModItems.FISSION_REACTOR_KIT));
    public static final RegistryObject<Block> INDUSTRIAL_ASSEMBLER = BLOCKS.register("industrial_assembler",
            () -> new com.bryanamaya.tecnocinetico.structure.MultiblockMachineBlock(com.bryanamaya.tecnocinetico.machine.MachineBlockEntities.INDUSTRIAL_ASSEMBLER,
                    com.bryanamaya.tecnocinetico.machine.IndustrialAssemblerBlockEntity::new, () -> com.bryanamaya.tecnocinetico.structure.Structures.ASSEMBLER,
                    ModItems.INDUSTRIAL_ASSEMBLER_KIT));
    public static final RegistryObject<Block> ASSEMBLER_PART = BLOCKS.register("assembler_part",
            () -> new com.bryanamaya.tecnocinetico.structure.StructurePartBlock(true, false));
    public static final RegistryObject<Block> REACTOR_SHELL = BLOCKS.register("reactor_shell",
            com.bryanamaya.tecnocinetico.structure.SegmentedPartBlock::new);

    // --- SOLO PRUEBAS (creativo): energía infinita. Sin receta ni drops. ---
    public static final RegistryObject<Block> CREATIVE_ENERGY_SOURCE = registerBlock("creative_energy_source",
            CreativeEnergySourceBlock::new);


    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        RegistryObject<T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> RegistryObject<Item> registerBlockItem(String name, RegistryObject<T> block) {
        return ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}