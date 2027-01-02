package com.bryanamaya.tecnocinetico.item;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.custom.KineticHammerItem;
import com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModuleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Tecnocinetico.MOD_ID);

    // --- MIGRACIÓN DEL SISTEMA VIEJO ---
    public static final RegistryObject<Item> RAW_CINETRITE = ITEMS.register("raw_cinetrite",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> CINETRITE_INGOT = ITEMS.register("cinetrite_ingot",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> CINETRITE_SHARD = ITEMS.register("cinetrite_shard",
            () -> new Item(new Item.Properties()));

    // --- INERCITA (TIER 2: CONTENCIÓN) ---
    public static final RegistryObject<Item> RAW_INERCITA = ITEMS.register("raw_inercita",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> INERCITA_INGOT = ITEMS.register("inercita_ingot",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> RESISTOR_330_OHM = ITEMS.register("resistor_330_ohm",
            () -> new Item(new Item.Properties()));

    // --- METALES COMUNES (plomo, estaño, titanio) y POLVOS del Refinador Cinético ---
    public static final RegistryObject<Item> RAW_LEAD = simple("raw_lead");
    public static final RegistryObject<Item> LEAD_INGOT = simple("lead_ingot");
    public static final RegistryObject<Item> LEAD_NUGGET = simple("lead_nugget");
    public static final RegistryObject<Item> RAW_TIN = simple("raw_tin");
    public static final RegistryObject<Item> TIN_INGOT = simple("tin_ingot");
    public static final RegistryObject<Item> TIN_NUGGET = simple("tin_nugget");
    public static final RegistryObject<Item> RAW_TITANIUM = reactorOnly("raw_titanium");
    public static final RegistryObject<Item> TITANIUM_INGOT = simple("titanium_ingot");
    public static final RegistryObject<Item> TITANIUM_NUGGET = simple("titanium_nugget");
    public static final RegistryObject<Item> RAW_URANIUM = radioactive("raw_uranium", true);
    public static final RegistryObject<Item> URANIUM_INGOT = radioactive("uranium_ingot", false);
    public static final RegistryObject<Item> URANIUM_NUGGET = radioactive("uranium_nugget", false);
    public static final RegistryObject<Item> URANIUM_FUEL_ROD = radioactive("uranium_fuel_rod", false);
    public static final RegistryObject<Item> DEPLETED_FUEL_ROD = radioactive("depleted_fuel_rod", true);
    public static final RegistryObject<Item> REACTION_CHAMBER_KIT = ITEMS.register("reaction_chamber",
            () -> new com.bryanamaya.tecnocinetico.structure.StructureKitItem(() -> com.bryanamaya.tecnocinetico.block.ModBlocks.REACTION_CHAMBER.get(),
                    "2x2x2", new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final RegistryObject<Item> INDUSTRIAL_ASSEMBLER_KIT = ITEMS.register("industrial_assembler",
            () -> new com.bryanamaya.tecnocinetico.structure.StructureKitItem(() -> com.bryanamaya.tecnocinetico.block.ModBlocks.INDUSTRIAL_ASSEMBLER.get(),
                    "3x3x3", new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> FISSION_REACTOR_KIT = ITEMS.register("fission_reactor_kit",
            () -> new com.bryanamaya.tecnocinetico.structure.StructureKitItem(() -> com.bryanamaya.tecnocinetico.block.ModBlocks.FISSION_REACTOR.get(),
                    "9x9x6", new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> IRON_DUST = simple("iron_dust");
    public static final RegistryObject<Item> GOLD_DUST = simple("gold_dust");
    public static final RegistryObject<Item> COPPER_DUST = simple("copper_dust");
    public static final RegistryObject<Item> LEAD_DUST = simple("lead_dust");
    public static final RegistryObject<Item> TIN_DUST = simple("tin_dust");
    public static final RegistryObject<Item> TITANIUM_DUST = reactorOnly("titanium_dust");
    public static final RegistryObject<Item> CINETRITE_DUST = simple("cinetrite_dust");
    public static final RegistryObject<Item> INERCITA_DUST = simple("inercita_dust");
    public static final RegistryObject<Item> PIROXITE_DUST = coolantOnly("piroxite_dust");
    public static final RegistryObject<Item> NULLITE_DUST = reactorOnly("nullite_dust");

    /** Piroxita: no se funde; se parte con refrigerante en el Laboratorio Químico (lo dice la descripción). */
    private static RegistryObject<Item> coolantOnly(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().fireResistant()) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                        java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico.coolant_only")
                        .withStyle(net.minecraft.ChatFormatting.GOLD));
            }
        });
    }

    /** Titanio, uranio y nulita: solo se procesan en la Cámara de Reacción (lo dice la descripción). */
    private static RegistryObject<Item> reactorOnly(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                        java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico.reactor_only")
                        .withStyle(net.minecraft.ChatFormatting.DARK_GREEN));
            }
        });
    }

    /** Uranio: radiactivo (ver effect/RadiationEvents); el que está en bruto además solo va a la Cámara de Reacción. */
    private static RegistryObject<Item> radioactive(String name, boolean reactorOnly) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                        java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico.radioactive")
                        .withStyle(net.minecraft.ChatFormatting.GREEN));
                if (reactorOnly) {
                    tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico.reactor_only")
                            .withStyle(net.minecraft.ChatFormatting.DARK_GREEN));
                }
            }
        });
    }

    private static RegistryObject<Item> simple(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()));
    }

    // --- EL MARTILLO DE INICIO ---
    public static final RegistryObject<Item> KINETIC_HAMMER = ITEMS.register("kinetic_hammer",
            () -> new KineticHammerItem(new Item.Properties()));

    // --- COMPONENTES TIER 1 (Prensa Manual) ---
    public static final RegistryObject<Item> PIEZO_TRANSDUCER = ITEMS.register("piezo_transducer",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> DEEPSLATE_LOGIC_SUBSTRATE = ITEMS.register("deepslate_logic_substrate",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> CRUDE_KINETIC_COUPLER = ITEMS.register("crude_kinetic_coupler",
            () -> new Item(new Item.Properties()));

    // --- ARMAMENTO CINÉTICO TIER 1 ---
    public static final RegistryObject<Item> KINETIC_PISTOL = ITEMS.register("kinetic_pistol",
            () -> new KineticPistolItem(new Item.Properties().stacksTo(1).defaultDurability(500).setNoRepair()));

    // --- MUNDO POST-APOCALÍPTICO ---
    /** Chatarra: sale de los Montones de Chatarra; se funde en pepitas de hierro (reciclaje). */
    public static final RegistryObject<Item> SCRAP_METAL = ITEMS.register("scrap_metal",
            () -> new Item(new Item.Properties()));
    /** Lona Remendada: sustituye al cuero en las recetas del mod; la sueltan los de Lote y los Saqueadores. */
    public static final RegistryObject<Item> PATCHED_CANVAS = ITEMS.register("patched_canvas",
            () -> new Item(new Item.Properties()));
    /** Lona o cuero, lo que haya. */
    public static final net.minecraft.tags.TagKey<Item> CANVAS_OR_LEATHER = net.minecraft.tags.ItemTags.create(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "canvas_or_leather"));

    // --- MÓDULOS DE MEJORA DE ARMAS ---
    public static final RegistryObject<Item> MODULE_OPTIC = module(WeaponModule.OPTIC);
    public static final RegistryObject<Item> MODULE_EXTENDED_MAG = module(WeaponModule.EXTENDED_MAG);
    public static final RegistryObject<Item> MODULE_INERCITA_BARREL = module(WeaponModule.INERCITA_BARREL);
    public static final RegistryObject<Item> MODULE_QUICK_RELOAD = module(WeaponModule.QUICK_RELOAD);
    public static final RegistryObject<Item> MODULE_SEEKER = module(WeaponModule.SEEKER);
    public static final RegistryObject<Item> MODULE_CHOKE = module(WeaponModule.CHOKE);
    public static final RegistryObject<Item> MODULE_SAWED_OFF = module(WeaponModule.SAWED_OFF);
    public static final RegistryObject<Item> MODULE_SPEED_LOADER = module(WeaponModule.SPEED_LOADER);
    public static final RegistryObject<Item> MODULE_SCOPE = module(WeaponModule.SCOPE);
    public static final RegistryObject<Item> MODULE_POLISHED_BOLT = module(WeaponModule.POLISHED_BOLT);
    public static final RegistryObject<Item> MODULE_RIFLE_BARREL = module(WeaponModule.RIFLE_BARREL);
    public static final RegistryObject<Item> MODULE_SUPPRESSOR = module(WeaponModule.SUPPRESSOR);
    public static final RegistryObject<Item> MODULE_DRUM_MAG = module(WeaponModule.DRUM_MAG);
    public static final RegistryObject<Item> MODULE_FOREGRIP = module(WeaponModule.FOREGRIP);
    public static final RegistryObject<Item> MODULE_MUZZLE_BRAKE = module(WeaponModule.MUZZLE_BRAKE);
    public static final RegistryObject<Item> MODULE_FAST_BOLT = module(WeaponModule.FAST_BOLT);
    public static final RegistryObject<Item> MODULE_PIERCING_BARREL = module(WeaponModule.PIERCING_BARREL);
    public static final RegistryObject<Item> MODULE_CAM_PULLEYS = module(WeaponModule.CAM_PULLEYS);
    public static final RegistryObject<Item> MODULE_PIN_SIGHT = module(WeaponModule.PIN_SIGHT);
    public static final RegistryObject<Item> MODULE_STABILIZER = module(WeaponModule.STABILIZER);
    public static final RegistryObject<Item> MODULE_BIPOD = module(WeaponModule.BIPOD);
    public static final RegistryObject<Item> MODULE_HEAVY_BARREL = module(WeaponModule.HEAVY_BARREL);
    public static final RegistryObject<Item> MODULE_BELT_BOX = module(WeaponModule.BELT_BOX);
    public static final RegistryObject<Item> MODULE_HOLO_SIGHT = module(WeaponModule.HOLO_SIGHT);
    public static final RegistryObject<Item> MODULE_COMPENSATOR = module(WeaponModule.COMPENSATOR);
    public static final RegistryObject<Item> MODULE_DUAL_MAG = module(WeaponModule.DUAL_MAG);
    public static final RegistryObject<Item> MODULE_QUICK_CAPACITORS = module(WeaponModule.QUICK_CAPACITORS);
    public static final RegistryObject<Item> MODULE_OVERCHARGE_COIL = module(WeaponModule.OVERCHARGE_COIL);
    public static final RegistryObject<Item> MODULE_REINFORCED_RAILS = module(WeaponModule.REINFORCED_RAILS);
    public static final RegistryObject<Item> MODULE_LONG_TUBE = module(WeaponModule.LONG_TUBE);
    public static final RegistryObject<Item> MODULE_BIG_DRUM = module(WeaponModule.BIG_DRUM);
    public static final RegistryObject<Item> MODULE_QUICK_DRUM = module(WeaponModule.QUICK_DRUM);
    public static final RegistryObject<Item> MODULE_WIDE_EMITTER = module(WeaponModule.WIDE_EMITTER);
    public static final RegistryObject<Item> MODULE_FOCUS_LENS = module(WeaponModule.FOCUS_LENS);
    public static final RegistryObject<Item> MODULE_CELL_REGULATOR = module(WeaponModule.CELL_REGULATOR);
    public static final RegistryObject<Item> MODULE_CHAIN_COIL = module(WeaponModule.CHAIN_COIL);
    public static final RegistryObject<Item> MODULE_IONIZER = module(WeaponModule.IONIZER);
    public static final RegistryObject<Item> MODULE_DISCHARGE_CAPACITOR = module(WeaponModule.DISCHARGE_CAPACITOR);
    public static final RegistryObject<Item> MODULE_TWIN_TUBE = module(WeaponModule.TWIN_TUBE);
    public static final RegistryObject<Item> MODULE_ROCKET_LOADER = module(WeaponModule.ROCKET_LOADER);
    public static final RegistryObject<Item> MODULE_TRACKING_COMPUTER = module(WeaponModule.TRACKING_COMPUTER);
    public static final RegistryObject<Item> MODULE_SPIN_MOTOR = module(WeaponModule.SPIN_MOTOR);
    public static final RegistryObject<Item> MODULE_BIG_AMMO_BOX = module(WeaponModule.BIG_AMMO_BOX);
    public static final RegistryObject<Item> MODULE_COOLING_JACKET = module(WeaponModule.COOLING_JACKET);
    public static final RegistryObject<Item> MODULE_HARPOON_REEL = module(WeaponModule.HARPOON_REEL);
    /** Bala Cinética: la munición normal de la pistola (va dentro de un cargador). */
    /** Bala Normal (plomo, latón, pólvora): calibre de pistola, subfusil y revólver. Paquete de 6. */
    public static final RegistryObject<Item> STANDARD_ROUND = ITEMS.register("standard_round",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(6, new Item.Properties()));
    public static final RegistryObject<Item> KINETIC_ROUND = ITEMS.register("kinetic_round",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(6, new Item.Properties()));          // paquete de 6
    public static final RegistryObject<Item> MAGAZINE = ITEMS.register("magazine",
            () -> new com.bryanamaya.tecnocinetico.item.custom.MagazineItem(1, 12, () -> STANDARD_ROUND.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> EXTENDED_MAGAZINE = ITEMS.register("extended_magazine",
            () -> new com.bryanamaya.tecnocinetico.item.custom.MagazineItem(2, 18, () -> STANDARD_ROUND.get(), new Item.Properties().stacksTo(16)));
    /** Munición Guiada: solo funciona en una pistola con la Guía de Enjambre (ver KineticPistolItem). */
    public static final RegistryObject<Item> GUIDED_ROUND = ITEMS.register("guided_round",
            () -> new com.bryanamaya.tecnocinetico.item.custom.GuidedRoundItem(6, "guided_round", new Item.Properties()));
    /** Balas de Rifle Perseguidoras: solo persiguen en el Francotirador (en otros rifles vuelan rectas). */
    public static final RegistryObject<Item> SEEKER_RIFLE_ROUND = ITEMS.register("seeker_rifle_round",
            () -> new com.bryanamaya.tecnocinetico.item.custom.GuidedRoundItem(5, "seeker_rifle_round", new Item.Properties()));

    /** Objeto que corresponde a cada módulo. */
    public static Item moduleItem(WeaponModule module) {
        return switch (module) {
            case OPTIC -> MODULE_OPTIC.get();
            case EXTENDED_MAG -> MODULE_EXTENDED_MAG.get();
            case INERCITA_BARREL -> MODULE_INERCITA_BARREL.get();
            case QUICK_RELOAD -> MODULE_QUICK_RELOAD.get();
            case SEEKER -> MODULE_SEEKER.get();
            case CHOKE -> MODULE_CHOKE.get();
            case SAWED_OFF -> MODULE_SAWED_OFF.get();
            case SPEED_LOADER -> MODULE_SPEED_LOADER.get();
            case SCOPE -> MODULE_SCOPE.get();
            case POLISHED_BOLT -> MODULE_POLISHED_BOLT.get();
            case RIFLE_BARREL -> MODULE_RIFLE_BARREL.get();
            case SUPPRESSOR -> MODULE_SUPPRESSOR.get();
            case DRUM_MAG -> MODULE_DRUM_MAG.get();
            case FOREGRIP -> MODULE_FOREGRIP.get();
            case MUZZLE_BRAKE -> MODULE_MUZZLE_BRAKE.get();
            case FAST_BOLT -> MODULE_FAST_BOLT.get();
            case PIERCING_BARREL -> MODULE_PIERCING_BARREL.get();
            case CAM_PULLEYS -> MODULE_CAM_PULLEYS.get();
            case PIN_SIGHT -> MODULE_PIN_SIGHT.get();
            case STABILIZER -> MODULE_STABILIZER.get();
            case BIPOD -> MODULE_BIPOD.get();
            case HEAVY_BARREL -> MODULE_HEAVY_BARREL.get();
            case BELT_BOX -> MODULE_BELT_BOX.get();
            case HOLO_SIGHT -> MODULE_HOLO_SIGHT.get();
            case COMPENSATOR -> MODULE_COMPENSATOR.get();
            case DUAL_MAG -> MODULE_DUAL_MAG.get();
            case QUICK_CAPACITORS -> MODULE_QUICK_CAPACITORS.get();
            case OVERCHARGE_COIL -> MODULE_OVERCHARGE_COIL.get();
            case REINFORCED_RAILS -> MODULE_REINFORCED_RAILS.get();
            case LONG_TUBE -> MODULE_LONG_TUBE.get();
            case BIG_DRUM -> MODULE_BIG_DRUM.get();
            case QUICK_DRUM -> MODULE_QUICK_DRUM.get();
            case WIDE_EMITTER -> MODULE_WIDE_EMITTER.get();
            case FOCUS_LENS -> MODULE_FOCUS_LENS.get();
            case CELL_REGULATOR -> MODULE_CELL_REGULATOR.get();
            case CHAIN_COIL -> MODULE_CHAIN_COIL.get();
            case IONIZER -> MODULE_IONIZER.get();
            case DISCHARGE_CAPACITOR -> MODULE_DISCHARGE_CAPACITOR.get();
            case TWIN_TUBE -> MODULE_TWIN_TUBE.get();
            case ROCKET_LOADER -> MODULE_ROCKET_LOADER.get();
            case TRACKING_COMPUTER -> MODULE_TRACKING_COMPUTER.get();
            case SPIN_MOTOR -> MODULE_SPIN_MOTOR.get();
            case BIG_AMMO_BOX -> MODULE_BIG_AMMO_BOX.get();
            case COOLING_JACKET -> MODULE_COOLING_JACKET.get();
            case HARPOON_REEL -> MODULE_HARPOON_REEL.get();
        };
    }

    private static RegistryObject<Item> module(WeaponModule module) {
        return ITEMS.register("module_" + module.id(),
                () -> new WeaponModuleItem(module, new Item.Properties().stacksTo(16)));
    }

    // --- HUEVOS GENERADORES ---
    public static final RegistryObject<Item> SPECTATOR_SPAWN_EGG = ITEMS.register("capataz_spectator_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SPECTATOR, 0x2A2C30, 0xE0302C, new Item.Properties()));
    public static final RegistryObject<Item> BASTION_GUARD_SPAWN_EGG = ITEMS.register("bastion_guard_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BASTION_GUARD, 0x8A6A4A, 0x4C9A3C, new Item.Properties()));
    public static final RegistryObject<Item> BASTION_MERCHANT_SPAWN_EGG = ITEMS.register("bastion_merchant_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BASTION_MERCHANT, 0xBD8B72, 0x4C9A3C, new Item.Properties()));
    public static final RegistryObject<Item> SWARM_BODY_SPAWN_EGG = ITEMS.register("swarm_body_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SWARM_BODY, 0x2B1A24, 0x35E0F0, new Item.Properties()));

    public static final RegistryObject<Item> SWARM_WASP_SPAWN_EGG = ITEMS.register("swarm_wasp_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SWARM_WASP, 0x24252A, 0x3FD8E8, new Item.Properties()));
    public static final RegistryObject<Item> HIVE_NODE_SPAWN_EGG = ITEMS.register("hive_node_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.HIVE_NODE, 0x3A2A1E, 0xC8873E, new Item.Properties()));
    /** Núcleo de Enjambre: lo suelta el Nodo de Colmena. Base de la futura mejora de puntería asistida. */
    public static final RegistryObject<Item> SWARM_CORE = ITEMS.register("swarm_core",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON).stacksTo(16)));
    // ---- End (parte 3): enemigos nuevos de las islas exteriores
    public static final RegistryObject<Item> DATA_SPECTER_SPAWN_EGG = ITEMS.register("data_specter_spawn_egg",
            () -> new ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.end.EndEntities.DATA_SPECTER, 0x1A1022, 0xFF4FD8, new Item.Properties()));
    // ---- Nether (parte 2): enemigos nuevos y lo que sueltan
    public static final RegistryObject<Item> SLAG_MITE_SPAWN_EGG = ITEMS.register("slag_mite_spawn_egg",
            () -> new ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.nether.NetherEntities.MITE, 0x352B29, 0xFF791B, new Item.Properties()));
    public static final RegistryObject<Item> ASH_SENTINEL_SPAWN_EGG = ITEMS.register("ash_sentinel_spawn_egg",
            () -> new ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.nether.NetherEntities.SENTINEL, 0x292C30, 0xF5A72A, new Item.Properties()));
    /** Azufre industrial (lo sueltan los ácaros) y Aleación de escoria (los centinelas): materiales del equipo del Nether. */
    public static final RegistryObject<Item> SULFUR_DUST = ITEMS.register("sulfur_dust", () -> new Item(new Item.Properties()));
    /** Óptica Térmica: el ojo del Centinela de Ceniza (solo lo suelta él). Sin ella no hay Ensamblador Industrial; con él ya se fabrica. */
    public static final RegistryObject<Item> THERMAL_OPTIC = ITEMS.register("thermal_optic",
            () -> new Item(new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SLAG_ALLOY = ITEMS.register("slag_alloy", () -> new Item(new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> CORRUPTED_SPAWN_EGG = ITEMS.register("corrupted_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED, 0x5C6A66, 0x34C8DC, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_GUNNER_SPAWN_EGG = ITEMS.register("corrupted_gunner_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_GUNNER, 0x5A4232, 0x34C8DC, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_FRAME_SPAWN_EGG = ITEMS.register("corrupted_frame_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_FRAME, 0xD4CDB4, 0xD0342A, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_BRAWLER_SPAWN_EGG = ITEMS.register("corrupted_brawler_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_BRAWLER, 0x3E485C, 0xD0342A, new Item.Properties()));
    public static final RegistryObject<Item> BANDIT_SPAWN_EGG = ITEMS.register("bandit_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BANDIT, 0x62402C, 0x9A3A2E, new Item.Properties()));
    public static final RegistryObject<Item> BANDIT_CHIEF_SPAWN_EGG = ITEMS.register("bandit_chief_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BANDIT_CHIEF, 0x2C2826, 0xB0442E, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_SPIDER_SPAWN_EGG = ITEMS.register("corrupted_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_SPIDER, 0x1C1B20, 0x34C8DC, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_CAVE_SPIDER_SPAWN_EGG = ITEMS.register("corrupted_cave_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_CAVE_SPIDER, 0x1C1B20, 0x7FE6F0, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_DROWNED_SPAWN_EGG = ITEMS.register("corrupted_drowned_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_DROWNED, 0x3E6A70, 0x34C8DC, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_CREEPER_SPAWN_EGG = ITEMS.register("corrupted_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CORRUPTED_CREEPER, 0x384238, 0x46D2E6, new Item.Properties()));
    public static final RegistryObject<Item> ANCHOR_SPAWN_EGG = ITEMS.register("anchor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ANCHOR, 0x40465A, 0x6E7CE6, new Item.Properties()));
    public static final RegistryObject<Item> SIEGE_SPIDER_SPAWN_EGG = ITEMS.register("siege_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SIEGE_SPIDER, 0x1E1E26, 0xFF3028, new Item.Properties()));
    public static final RegistryObject<Item> DRONE_SPAWN_EGG = ITEMS.register("drone_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DRONE, 0x2A2D34, 0x46D2E6, new Item.Properties()));
    public static final RegistryObject<Item> SENTRY_TURRET_SPAWN_EGG = ITEMS.register("sentry_turret_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SENTRY_TURRET, 0x26282E, 0xD6A828, new Item.Properties()));
    // Exoesqueleto: marco (batería común FE, abre bolsillos y puertos) y módulos de mejora
    public static final RegistryObject<Item> EXO_FRAME_MK1 = ITEMS.register("exo_frame_mk1",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(1, 20_000, com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, new Item.Properties()));   // Ingeniero (id antiguo)
    public static final RegistryObject<Item> EXO_FRAME_SHOOTER_MK1 = ITEMS.register("exo_frame_shooter_mk1",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(1, 20_000, com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER, new Item.Properties()));
    public static final RegistryObject<Item> EXO_FRAME_EXPLORER_MK1 = ITEMS.register("exo_frame_explorer_mk1",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(1, 20_000, com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, new Item.Properties()));
    public static final RegistryObject<Item> EXO_FRAME_MELEE_MK1 = ITEMS.register("exo_frame_melee_mk1",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(1, 20_000, com.bryanamaya.tecnocinetico.gear.ExoClass.MELEE, new Item.Properties()));
    public static final RegistryObject<Item> POWER_SERVOS = ITEMS.register("power_servos",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER,
                    "tooltip.tecnocinetico.power_servos", new Item.Properties()));
    // Marcos Mk II y Mk III de cada clase
    public static final RegistryObject<Item> EXO_FRAME_SHOOTER_MK2 = ITEMS.register("exo_frame_shooter_mk2",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(2, 40_000, com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> EXO_FRAME_SHOOTER_MK3 = ITEMS.register("exo_frame_shooter_mk3",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(3, 80_000, com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> EXO_FRAME_MELEE_MK2 = ITEMS.register("exo_frame_melee_mk2",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(2, 40_000, com.bryanamaya.tecnocinetico.gear.ExoClass.MELEE, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> EXO_FRAME_MELEE_MK3 = ITEMS.register("exo_frame_melee_mk3",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(3, 80_000, com.bryanamaya.tecnocinetico.gear.ExoClass.MELEE, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> EXO_FRAME_EXPLORER_MK2 = ITEMS.register("exo_frame_explorer_mk2",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(2, 40_000, com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> EXO_FRAME_EXPLORER_MK3 = ITEMS.register("exo_frame_explorer_mk3",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(3, 80_000, com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> EXO_FRAME_ENGINEER_MK2 = ITEMS.register("exo_frame_engineer_mk2",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(2, 40_000, com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> EXO_FRAME_ENGINEER_MK3 = ITEMS.register("exo_frame_engineer_mk3",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoFrameItem(3, 80_000, com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, new Item.Properties().rarity(Rarity.RARE)));
    // Módulos de clase (puertos de clase del exoesqueleto)
    public static final RegistryObject<Item> STABILIZER_ARMS = ITEMS.register("exo_stabilizer_arms",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER, "tooltip.tecnocinetico.exo_stabilizer_arms", new Item.Properties()));
    public static final RegistryObject<Item> FIRE_COMPUTER = ITEMS.register("exo_fire_computer",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER, "tooltip.tecnocinetico.exo_fire_computer", new Item.Properties()));
    public static final RegistryObject<Item> AUTO_LOADER = ITEMS.register("exo_auto_loader",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER, "tooltip.tecnocinetico.exo_auto_loader", new Item.Properties()));
    public static final RegistryObject<Item> SPRINT_RELOAD = ITEMS.register("exo_sprint_reload",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER, "tooltip.tecnocinetico.exo_sprint_reload", new Item.Properties()));
    public static final RegistryObject<Item> ARMOR_PLATES = ITEMS.register("exo_armor_plates",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.MELEE, "tooltip.tecnocinetico.exo_armor_plates", new Item.Properties()));
    public static final RegistryObject<Item> CHARGE_RAM = ITEMS.register("exo_charge_ram",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.MELEE, "tooltip.tecnocinetico.exo_charge_ram", new Item.Properties()));
    public static final RegistryObject<Item> HYDRAULIC_FISTS = ITEMS.register("exo_hydraulic_fists",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.MELEE, "tooltip.tecnocinetico.exo_hydraulic_fists", new Item.Properties()));
    public static final RegistryObject<Item> ADRENALINE = ITEMS.register("exo_adrenaline",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.MELEE, "tooltip.tecnocinetico.exo_adrenaline", new Item.Properties()));
    public static final RegistryObject<Item> CLIMBING_CLAWS = ITEMS.register("exo_climbing_claws",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, "tooltip.tecnocinetico.exo_climbing_claws", new Item.Properties()));
    public static final RegistryObject<Item> TERRAIN_SCANNER = ITEMS.register("exo_terrain_scanner",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, "tooltip.tecnocinetico.exo_terrain_scanner", new Item.Properties()));
    public static final RegistryObject<Item> SHOCK_ABSORBERS = ITEMS.register("exo_shock_absorbers",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, "tooltip.tecnocinetico.exo_shock_absorbers", new Item.Properties()));
    public static final RegistryObject<Item> STEALTH_FIELD = ITEMS.register("exo_stealth_field",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, "tooltip.tecnocinetico.exo_stealth_field", new Item.Properties()));
    public static final RegistryObject<Item> MAGNETIC_ARM = ITEMS.register("exo_magnetic_arm",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, "tooltip.tecnocinetico.exo_magnetic_arm", new Item.Properties()));
    public static final RegistryObject<Item> KINETIC_DYNAMO = ITEMS.register("exo_kinetic_dynamo",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, "tooltip.tecnocinetico.exo_kinetic_dynamo", new Item.Properties()));
    public static final RegistryObject<Item> FIELD_WELDER = ITEMS.register("exo_field_welder",
            () -> new com.bryanamaya.tecnocinetico.gear.ExoModuleItem(com.bryanamaya.tecnocinetico.gear.ExoClass.PIONEER, "tooltip.tecnocinetico.exo_field_welder", new Item.Properties()));
    // Gadget de muñeca: ver la vida de los enemigos
    public static final RegistryObject<Item> BIO_SCANNER = ITEMS.register("bio_scanner",
            () -> new com.bryanamaya.tecnocinetico.gear.GadgetItem(com.bryanamaya.tecnocinetico.gear.TacticalGear.WRIST, 2400,
                    "tooltip.tecnocinetico.bio_scanner", new Item.Properties()));
    // Gadgets del Equipo Táctico (batería = durabilidad; ranuras: cara, espalda, pies)
    public static final RegistryObject<Item> NIGHT_VISION_VISOR = ITEMS.register("night_vision_visor",
            () -> new com.bryanamaya.tecnocinetico.gear.GadgetItem(com.bryanamaya.tecnocinetico.gear.TacticalGear.FACE, 1200, "tooltip.tecnocinetico.night_vision_visor", new Item.Properties()));
    public static final RegistryObject<Item> JETPACK = ITEMS.register("jetpack",
            () -> new com.bryanamaya.tecnocinetico.gear.JetpackItem(new Item.Properties()));
    public static final RegistryObject<Item> AQUA_PROPULSOR = ITEMS.register("aqua_propulsor",
            () -> new com.bryanamaya.tecnocinetico.gear.GadgetItem(com.bryanamaya.tecnocinetico.gear.TacticalGear.FEET, 1200, "tooltip.tecnocinetico.aqua_propulsor", new Item.Properties()));
    /** Tanque de Oxígeno: aire bajo el agua; lo suelta la Draga. */
    public static final RegistryObject<Item> OXYGEN_TANK = ITEMS.register("oxygen_tank",
            () -> new com.bryanamaya.tecnocinetico.gear.OxygenTankItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Pila de Uranio: se monta en la mesa en un gadget que gasta encendido y deja de gastarse (GadgetItem.acceptsUraniumCell). Va blindada con plomo: no irradia. */
    public static final RegistryObject<Item> URANIUM_CELL = ITEMS.register("uranium_cell", () -> new Item(new Item.Properties()) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                    java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
            tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico.uranium_cell").withStyle(net.minecraft.ChatFormatting.GRAY));
            tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico.uranium_cell_safe").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });
    // Recargas de cada gadget y kits de mejora del jetpack
    public static final RegistryObject<Item> VISOR_BATTERY = ITEMS.register("visor_battery",
            () -> new com.bryanamaya.tecnocinetico.gear.RechargeItem(() -> NIGHT_VISION_VISOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> JETPACK_FUEL = ITEMS.register("jetpack_fuel",
            () -> new com.bryanamaya.tecnocinetico.gear.RechargeItem(() -> JETPACK.get(), new Item.Properties()));
    public static final RegistryObject<Item> PROPULSOR_CELL = ITEMS.register("propulsor_cell",
            () -> new com.bryanamaya.tecnocinetico.gear.RechargeItem(() -> AQUA_PROPULSOR.get(), new Item.Properties()));
    // Equipo de preparación para el Nether (nether/NetherHazards): calor, ceniza y empuje
    public static final RegistryObject<Item> THERMAL_COOLER = ITEMS.register("thermal_cooler",
            () -> new com.bryanamaya.tecnocinetico.gear.NetherGadgetItem(com.bryanamaya.tecnocinetico.gear.TacticalGear.BACK, 1800, "tooltip.tecnocinetico.thermal_cooler", new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> ASH_FILTER = ITEMS.register("ash_filter",
            () -> new com.bryanamaya.tecnocinetico.gear.NetherGadgetItem(com.bryanamaya.tecnocinetico.gear.TacticalGear.FACE, 1500, "tooltip.tecnocinetico.ash_filter", new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> ANCHOR_BOOTS = ITEMS.register("anchor_boots",
            () -> new com.bryanamaya.tecnocinetico.gear.NetherGadgetItem(com.bryanamaya.tecnocinetico.gear.TacticalGear.FEET, 1400, "tooltip.tecnocinetico.anchor_boots", new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> COOLANT_PACK = ITEMS.register("coolant_pack",
            () -> new com.bryanamaya.tecnocinetico.gear.RechargeItem(() -> THERMAL_COOLER.get(), new Item.Properties()));
    public static final RegistryObject<Item> FILTER_CELL = ITEMS.register("filter_cell",
            () -> new com.bryanamaya.tecnocinetico.gear.RechargeItem(() -> ASH_FILTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANCHOR_CELL = ITEMS.register("anchor_cell",
            () -> new com.bryanamaya.tecnocinetico.gear.RechargeItem(() -> ANCHOR_BOOTS.get(), new Item.Properties()));
    // Fundidor del Abismo: botín
    public static final RegistryObject<Item> NETHER_COUPLER = ITEMS.register("nether_coupler",
            () -> new com.bryanamaya.tecnocinetico.item.custom.NetherCouplerItem(new Item.Properties().stacksTo(16).fireResistant()
                    .rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> ABYSSAL_COMPONENT = ITEMS.register("abyssal_component",
            () -> new Item(new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.RARE)));
    // Dragón del End modificado: botín (end/EndArena)
    public static final RegistryObject<Item> END_COUPLER = ITEMS.register("end_coupler",
            () -> new com.bryanamaya.tecnocinetico.item.custom.LoreItem("tooltip.tecnocinetico.end_coupler", true,
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> DATA_CORE = ITEMS.register("data_core",
            () -> new com.bryanamaya.tecnocinetico.item.custom.LoreItem("tooltip.tecnocinetico.data_core", false,
                    new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> NAVIGATION_CORE = ITEMS.register("navigation_core",
            () -> new com.bryanamaya.tecnocinetico.end.NavigationCoreItem(
                    new Item.Properties().stacksTo(16).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Reloj de Navegación (gadget de muñeca) y el Satélite de Reconocimiento que lo hace funcionar. */
    public static final RegistryObject<Item> WRIST_MAP = ITEMS.register("wrist_map",
            () -> new com.bryanamaya.tecnocinetico.map.WristMapItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    /** Intrusor de Red (gadget de muñeca del End): hackea una máquina unos segundos (end/NetworkHack). */
    public static final RegistryObject<Item> NETWORK_INTRUDER = ITEMS.register("network_intruder",
            () -> new com.bryanamaya.tecnocinetico.end.NetworkIntruderItem(new Item.Properties().stacksTo(1).fireResistant()
                    .rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> SATELLITE = ITEMS.register("satellite",
            () -> new com.bryanamaya.tecnocinetico.map.SatelliteItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Élitros de Propulsión: élitros + Jetpack Mk III (receta especial ThrusterElytraItem.Recipe). */
    public static final RegistryObject<Item> THRUSTER_ELYTRA = ITEMS.register("thruster_elytra",
            () -> new com.bryanamaya.tecnocinetico.gear.ThrusterElytraItem(
                    new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    // Devorador de Escoria: botín (material del arma de tier 3 del Nether)
    public static final RegistryObject<Item> FORGE_HEART = ITEMS.register("forge_heart",
            () -> new Item(new Item.Properties().stacksTo(16).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> SLAG_DEVOURER_SPAWN_EGG = ITEMS.register("slag_devourer_spawn_egg",
            () -> new ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.nether.NetherEntities.DEVOURER, 0x241C21, 0xFFA525, new Item.Properties()));
    public static final RegistryObject<Item> DREDGER_SPAWN_EGG = ITEMS.register("dredger_spawn_egg",
            () -> new ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.entity.ModEntities.DREDGER, 0x3E4A54, 0xC4962C, new Item.Properties()));
    public static final RegistryObject<Item> PRACTICE_DUMMY = ITEMS.register("practice_dummy",
            () -> new com.bryanamaya.tecnocinetico.item.custom.PracticeDummyItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SUPPRESSOR_SPAWN_EGG = ITEMS.register("suppressor_spawn_egg",
            () -> new ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.entity.ModEntities.SUPPRESSOR, 0x0C3A44, 0xFF3028, new Item.Properties()));
    public static final RegistryObject<Item> ABYSS_FOUNDRY_SPAWN_EGG = ITEMS.register("abyss_foundry_spawn_egg",
            () -> new ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.nether.NetherEntities.FOUNDRY, 0x393B3D, 0xFF4F11, new Item.Properties()));
    public static final RegistryObject<Item> JETPACK_KIT_2 = ITEMS.register("jetpack_kit_2",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final RegistryObject<Item> JETPACK_KIT_3 = ITEMS.register("jetpack_kit_3",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    // ---------------------------------------------------------------- tier 1: armadura y armas
    public static final RegistryObject<Item> SCRAP_HELMET = ITEMS.register("scrap_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.ScrapArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_CHESTPLATE = ITEMS.register("scrap_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.ScrapArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_LEGGINGS = ITEMS.register("scrap_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.ScrapArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_BOOTS = ITEMS.register("scrap_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.ScrapArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    /** Arco de Poleas (tier 1): se tensa en 0,7 s, +1 de daño base; flechas a la mitad contra máquinas. */
    public static final RegistryObject<Item> COMPOUND_BOW = ITEMS.register("compound_bow",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem(new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_ARROW = ITEMS.register("scrap_arrow",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.ScrapArrowItem(new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_MACHETE = ITEMS.register("scrap_machete",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.MacheteItem(new Item.Properties()));
    /** Pica de Varilla (tier 1): larga, empuja y mantiene lejos a los enemigos. */
    public static final RegistryObject<Item> REBAR_PIKE = ITEMS.register("rebar_pike",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.RebarPikeItem(new Item.Properties()));
    /** Escudo Hidráulico (tier 3, otra mano): guarda los golpes que para y los devuelve en un empujón. */
    public static final RegistryObject<Item> HYDRAULIC_SHIELD = ITEMS.register("hydraulic_shield",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem(new Item.Properties()));
    /** Munición en paquetes (el objeto es 1; el modelo muestra varias): cartuchos 6, balas de rifle 5, cinta 15. */
    public static final RegistryObject<Item> SHOTGUN_SHELL = ITEMS.register("shotgun_shell",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(6, new Item.Properties()));
    public static final RegistryObject<Item> RIFLE_ROUND = ITEMS.register("rifle_round",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(5, new Item.Properties()));
    /** Versiones cinéticas (núcleo de cinetrita) de la munición de rifle y escopeta: ver KineticRounds. */
    public static final RegistryObject<Item> KINETIC_SHOTGUN_SHELL = ITEMS.register("kinetic_shotgun_shell",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(6, new Item.Properties()));
    public static final RegistryObject<Item> KINETIC_RIFLE_ROUND = ITEMS.register("kinetic_rifle_round",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(5, new Item.Properties()));
    public static final RegistryObject<Item> KINETIC_RIFLE_BELT = ITEMS.register("kinetic_rifle_belt",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(15, new Item.Properties()));
    /** Cinta de Balas de Rifle: 3 paquetes de rifle encadenados (15). Llena la Caja de Cinta y la de la Minigun. */
    public static final RegistryObject<Item> RIFLE_BELT = ITEMS.register("rifle_belt",
            () -> new com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem(15, new Item.Properties()));
    // cargadores de las armas largas (ver item/weapon/GunMagazines)
    public static final RegistryObject<Item> STRIPPER_CLIP = ITEMS.register("stripper_clip",
            () -> new com.bryanamaya.tecnocinetico.item.custom.MagazineItem(0, 5, () -> RIFLE_ROUND.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SHORT_RIFLE_MAGAZINE = ITEMS.register("short_rifle_magazine",
            () -> new com.bryanamaya.tecnocinetico.item.custom.MagazineItem(0, 10, () -> RIFLE_ROUND.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> RIFLE_MAGAZINE = ITEMS.register("rifle_magazine",
            () -> new com.bryanamaya.tecnocinetico.item.custom.MagazineItem(0, 30, () -> RIFLE_ROUND.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> BELT_BOX = ITEMS.register("belt_box",
            () -> new com.bryanamaya.tecnocinetico.item.custom.MagazineItem(0, 60, () -> RIFLE_BELT.get(), new Item.Properties().stacksTo(8)));
    public static final RegistryObject<Item> MINIGUN_BOX = ITEMS.register("minigun_box",
            () -> new com.bryanamaya.tecnocinetico.item.custom.MagazineItem(0, 180, () -> RIFLE_BELT.get(), new Item.Properties().stacksTo(4)));
    /** Escopeta de caño: 2 cartuchos, 6 perdigones de 2.5 (15 de cerca), mucha dispersión, 14 bloques. */
    public static final RegistryObject<Item> PIPE_SHOTGUN = ITEMS.register("pipe_shotgun",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.SHOTGUN,
                    new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    2, () -> SHOTGUN_SHELL.get(), 6, 2.5F, 14.0D, 7.0F, 5.0F, 14, 16, 9.0F, 3.0F, 0.85F, 0.65F), new Item.Properties()));
    /** Rifle de cerrojo: 5 balas, 16 de daño, 60 bloques, preciso; 24 ticks entre disparos (cerrojo). */
    public static final RegistryObject<Item> BOLT_RIFLE = ITEMS.register("bolt_rifle",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.RIFLE,
                    new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    5, () -> RIFLE_ROUND.get(), 1, 16.0F, 60.0D, 1.2F, 0.0F, 24, 14, 7.0F, 1.2F, 0.55F, 0.8F), new Item.Properties()));
    /** Arpón Neumático: 1 virote, 20 de daño bajo el agua (12 fuera); va recto donde las balas se frenan. */
    public static final RegistryObject<Item> HARPOON_BOLT = ITEMS.register("harpoon_bolt", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> HARPOON_GUN = ITEMS.register("harpoon_gun",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.HarpoonGunItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    1, () -> HARPOON_BOLT.get(), 1, 20.0F, 60.0D, 0.8F, 0.0F, 10, 28, 4.0F, 0.8F, 0.8F, 1.0F), new Item.Properties()));
    public static final RegistryObject<Item> SURVIVOR_SPAWN_EGG = ITEMS.register("survivor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SURVIVOR, 0x5A5236, 0x3FC8D8, new Item.Properties()));

    // ---------------------------------------------------------------- tier 2 (piezas de la Prensa Automática)
    public static final RegistryObject<Item> INERCITA_PLATE = ITEMS.register("inercita_plate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PRECISION_MECHANISM = ITEMS.register("precision_mechanism", () -> new Item(new Item.Properties()));
    // Piezas de armas de fuego (sin cinetrita: son armas mecánicas; decisión del usuario 2026-12-18)
    public static final RegistryObject<Item> FIRING_MECHANISM = ITEMS.register("firing_mechanism", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GUN_BARREL = ITEMS.register("gun_barrel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> REINFORCED_BARREL = ITEMS.register("reinforced_barrel", () -> new Item(new Item.Properties()));
    // Munición a medio montar en el ensamblaje secuencial de Create (ver tools/firearms_gen.py)
    public static final RegistryObject<Item> INCOMPLETE_ROUND = ITEMS.register("incomplete_round", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> INCOMPLETE_RIFLE_ROUND = ITEMS.register("incomplete_rifle_round", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> INCOMPLETE_SHELL = ITEMS.register("incomplete_shell", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KINETIC_SERVO = ITEMS.register("kinetic_servo", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BALLISTIC_FABRIC = ITEMS.register("ballistic_fabric", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INERCITA_HELMET = ITEMS.register("inercita_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.INERCITA, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> INERCITA_CHESTPLATE = ITEMS.register("inercita_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.INERCITA, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> INERCITA_LEGGINGS = ITEMS.register("inercita_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.INERCITA, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> INERCITA_BOOTS = ITEMS.register("inercita_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.INERCITA, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    // Equipo de protección: traje antirradiación (forrado de plomo)
    public static final RegistryObject<Item> HAZMAT_HELMET = ITEMS.register("hazmat_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.HAZMAT,
                    net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> HAZMAT_CHESTPLATE = ITEMS.register("hazmat_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.HAZMAT,
                    net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> HAZMAT_LEGGINGS = ITEMS.register("hazmat_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.HAZMAT,
                    net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> HAZMAT_BOOTS = ITEMS.register("hazmat_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.HAZMAT,
                    net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> TACTICAL_HELMET = ITEMS.register("tactical_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.TACTICAL, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> TACTICAL_CHESTPLATE = ITEMS.register("tactical_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.TACTICAL, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> TACTICAL_LEGGINGS = ITEMS.register("tactical_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.TACTICAL, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> TACTICAL_BOOTS = ITEMS.register("tactical_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.TACTICAL, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> EXO_HELMET = ITEMS.register("exo_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.EXO, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> EXO_CHESTPLATE = ITEMS.register("exo_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.EXO, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> EXO_LEGGINGS = ITEMS.register("exo_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.EXO, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> EXO_BOOTS = ITEMS.register("exo_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.EXO, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    /** Escopeta de corredera: 6 cartuchos, 8 perdigones de 2.8, 18 bloques, bombea entre disparos. */
    public static final RegistryObject<Item> PUMP_SHOTGUN = ITEMS.register("pump_shotgun",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.SHOTGUN, com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.PUMP, new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    6, () -> SHOTGUN_SHELL.get(), 8, 3.6F, 18.0D, 6.0F, 4.0F, 16, 12, 8.0F, 2.5F, 0.85F, 0.75F), new Item.Properties()));
    /** Rifle semiautomático: cargador de 10, 13 de daño, 60 bloques, 8 ticks entre disparos (33/s). */
    public static final RegistryObject<Item> SEMI_RIFLE = ITEMS.register("semi_rifle",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.RIFLE, com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.SEMI, new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    10, () -> RIFLE_ROUND.get(), 1, 13.0F, 60.0D, 1.6F, 0.15F, 8, 50, 4.5F, 1.0F, 0.55F, 0.95F), new Item.Properties()));
    /** Subfusil: automático, Cargador Ampliado (18 balas cinéticas), 3.5 de daño, 10 disparos/s; la ráfaga abre el grupo. */
    public static final RegistryObject<Item> KINETIC_SMG = ITEMS.register("kinetic_smg",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.SMG, com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.AUTO, new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    18, () -> STANDARD_ROUND.get(), 1, 3.5F, 40.0D, 3.5F, 1.6F, 2, 40, 1.1F, 0.9F, 0.85F, 1.25F), new Item.Properties()));

    // ---------------------------------------------------------------- tier 3 (Ensamblador de Armas + Procesador del Núcleo)
    public static final RegistryObject<Item> CORE_PROCESSOR = ITEMS.register("core_processor",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> KINETIC_GRENADE = ITEMS.register("kinetic_grenade",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.KineticGrenadeItem(true, new Item.Properties().stacksTo(16)));
    /** Granada (de pólvora): la normal; la Granada Cinética es su versión con núcleo de cinetrita. */
    public static final RegistryObject<Item> GRENADE = ITEMS.register("grenade",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.KineticGrenadeItem(false, new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PULSE_CELL = ITEMS.register("pulse_cell", () -> new Item(new Item.Properties().stacksTo(8)));
    public static final RegistryObject<Item> EMPTY_PULSE_CELL = ITEMS.register("empty_pulse_cell", () -> new Item(new Item.Properties().stacksTo(8)));
    /** Rifle de Riel: carga 1,5 s (mantener el clic), 55 de daño a carga completa, atraviesa 4 enemigos, 100 bloques. */
    public static final RegistryObject<Item> RAIL_RIFLE = ITEMS.register("rail_rifle",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.RailRifleItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    5, () -> RIFLE_ROUND.get(), 1, 55.0F, 100.0D, 0.6F, 0.0F, 20, 60, 6.0F, 1.0F, 0.45F, 0.5F),
                    new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Fusil de asalto: automático, 30 balas de rifle, 8 de daño, 70 bloques, ~7 disparos/s (53/s). */
    public static final RegistryObject<Item> ASSAULT_RIFLE = ITEMS.register("assault_rifle",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.ASSAULT, com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.AUTO, new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    30, () -> RIFLE_ROUND.get(), 1, 8.0F, 70.0D, 2.8F, 0.7F, 3, 50, 1.8F, 1.2F, 0.7F, 1.05F),
                    new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Lanzagranadas: tambor de 4 Granadas Cinéticas (rebotan, estallan sin romper bloques). */
    public static final RegistryObject<Item> GRENADE_LAUNCHER = ITEMS.register("grenade_launcher",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.GrenadeLauncherItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    4, () -> GRENADE.get(), 1, 0.0F, 0.0D, 1.5F, 0.6F, 16, 18, 5.0F, 1.5F, 0.85F, 0.6F),
                    new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Cañón de Impulso: cono de onda (8 bloques) que hiere, lanza y aturde; 6 disparos por Célula de Impulso. */
    public static final RegistryObject<Item> PULSE_CANNON = ITEMS.register("pulse_cannon",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.PulseCannonItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    6, () -> PULSE_CELL.get(), 1, 12.0F, 8.0D, 0.0F, 0.0F, 14, 30, 6.0F, 2.0F, 0.9F, 1.0F),
                    new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));

    // ---------------------------------------------------------------- materiales del Nether y el End (lore)
    public static final RegistryObject<Item> RAW_PIROXITE = coolantOnly("raw_piroxite");
    public static final RegistryObject<Item> PIROXITE_INGOT = ITEMS.register("piroxite_ingot", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> RAW_NULLITE = reactorOnly("raw_nullite");
    public static final RegistryObject<Item> NULLITE_INGOT = ITEMS.register("nullite_ingot", () -> new Item(new Item.Properties()));
    // ---------------------------------------------------------------- armaduras tier 3 (una por dimensión)
    public static final RegistryObject<Item> CORE_HELMET = ITEMS.register("core_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.CORE, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> CORE_CHESTPLATE = ITEMS.register("core_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.CORE, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> CORE_LEGGINGS = ITEMS.register("core_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.CORE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> CORE_BOOTS = ITEMS.register("core_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.CORE, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> PIROXITE_HELMET = ITEMS.register("piroxite_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.PIROXITE, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> PIROXITE_CHESTPLATE = ITEMS.register("piroxite_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.PIROXITE, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> PIROXITE_LEGGINGS = ITEMS.register("piroxite_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.PIROXITE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> PIROXITE_BOOTS = ITEMS.register("piroxite_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.PIROXITE, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> NULLITE_HELMET = ITEMS.register("nullite_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.NULLITE, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> NULLITE_CHESTPLATE = ITEMS.register("nullite_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.NULLITE, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> NULLITE_LEGGINGS = ITEMS.register("nullite_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.NULLITE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> REFINED_PIROXITE_HELMET = ITEMS.register("refined_piroxite_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.REFINED_PIROXITE, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> REFINED_PIROXITE_CHESTPLATE = ITEMS.register("refined_piroxite_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.REFINED_PIROXITE, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> REFINED_PIROXITE_LEGGINGS = ITEMS.register("refined_piroxite_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.REFINED_PIROXITE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> REFINED_PIROXITE_BOOTS = ITEMS.register("refined_piroxite_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.REFINED_PIROXITE, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> NULLITE_BOOTS = ITEMS.register("nullite_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.NULLITE, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));

    // ---------------------------------------------------------------- nave de fin de juego (Ensamblador Industrial con las 3 piezas de jefes)
    public static final RegistryObject<Item> CORE_FIGHTER = ITEMS.register("core_fighter",
            () -> new com.bryanamaya.tecnocinetico.item.custom.CoreFighterItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    /** Solo para dibujar el misil de la nave (no se obtiene). */
    public static final RegistryObject<Item> CORE_MISSILE = ITEMS.register("core_missile", () -> new Item(new Item.Properties()));

    // ---------------------------------------------------------------- Impulsor de Esquiva (gadget de cinturón)
    public static final RegistryObject<Item> DASH_THRUSTER = ITEMS.register("dash_thruster",
            () -> new com.bryanamaya.tecnocinetico.gear.GadgetItem(com.bryanamaya.tecnocinetico.gear.TacticalGear.BELT, 900,
                    "tooltip.tecnocinetico.dash_thruster", new Item.Properties()));
    public static final RegistryObject<Item> BLINK_THRUSTER = ITEMS.register("blink_thruster",
            () -> new com.bryanamaya.tecnocinetico.gear.BlinkThrusterItem(new Item.Properties()));
    public static final RegistryObject<Item> DASH_CELL = ITEMS.register("dash_cell",
            () -> new com.bryanamaya.tecnocinetico.gear.RechargeItem(() -> DASH_THRUSTER.get(), new Item.Properties()));
    // ---------------------------------------------------------------- armaduras de combate (sin habilidades: resistencia y movilidad)
    public static final RegistryObject<Item> COMBAT_MK1_HELMET = ITEMS.register("combat_mk1_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK1, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK1_CHESTPLATE = ITEMS.register("combat_mk1_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK1, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK1_LEGGINGS = ITEMS.register("combat_mk1_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK1, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK1_BOOTS = ITEMS.register("combat_mk1_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK1, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK2_HELMET = ITEMS.register("combat_mk2_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK2, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK2_CHESTPLATE = ITEMS.register("combat_mk2_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK2, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK2_LEGGINGS = ITEMS.register("combat_mk2_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK2, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK2_BOOTS = ITEMS.register("combat_mk2_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK2, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> COMBAT_MK3_HELMET = ITEMS.register("combat_mk3_helmet",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK3, net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> COMBAT_MK3_CHESTPLATE = ITEMS.register("combat_mk3_chestplate",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK3, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> COMBAT_MK3_LEGGINGS = ITEMS.register("combat_mk3_leggings",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK3, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> COMBAT_MK3_BOOTS = ITEMS.register("combat_mk3_boots",
            () -> new com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem(com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind.COMBAT_MK3, net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));

    /** Motor Dimensional: lo suelta la Araña de Asedio; pieza fundamental de la nave (por implementar). */
    public static final RegistryObject<Item> DIMENSIONAL_DRIVE = ITEMS.register("dimensional_drive",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                            java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                    tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico.dimensional_drive")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                }

                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    // ---------------------------------------------------------------- más armas (tiers 1-3)
    /** Brea: subproducto de la Refinería (asfalto). */
    public static final RegistryObject<Item> TAR = ITEMS.register("tar", () -> new Item(new Item.Properties()));
    /** Célula de Combustible Cinético: rinde como 3 Depósitos de Combustible. */
    public static final RegistryObject<Item> KINETIC_FUEL_CELL = ITEMS.register("kinetic_fuel_cell", () -> new com.bryanamaya.tecnocinetico.item.custom.FuelContainerItem(null, new Item.Properties().stacksTo(16)));
    /** Célula de Plasma Ígneo: munición de la Lanza Térmica. */
    public static final RegistryObject<Item> PLASMA_CELL = ITEMS.register("plasma_cell", () -> new com.bryanamaya.tecnocinetico.item.custom.FuelContainerItem(null, new Item.Properties().stacksTo(16).fireResistant()));
    public static final RegistryObject<Item> FUEL_CANISTER = ITEMS.register("fuel_canister", () -> new com.bryanamaya.tecnocinetico.item.custom.FuelContainerItem(null, new Item.Properties().stacksTo(16)));
    /** Envases vacíos: quedan al gastar el combustible y se rellenan (FuelContainers). */
    public static final RegistryObject<Item> EMPTY_FUEL_CANISTER = ITEMS.register("empty_fuel_canister",
            () -> new com.bryanamaya.tecnocinetico.item.custom.FuelContainerItem("empty_fuel_canister", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> EMPTY_FUEL_CELL = ITEMS.register("empty_fuel_cell",
            () -> new com.bryanamaya.tecnocinetico.item.custom.FuelContainerItem("empty_fuel_cell", new Item.Properties().stacksTo(16)));
    /** Combustible Improvisado: carbón + polvo de hueso. Arde 1,5 veces lo que el carbón y dos llenan un Depósito. */
    public static final RegistryObject<Item> IMPROVISED_FUEL = ITEMS.register("improvised_fuel",
            () -> new com.bryanamaya.tecnocinetico.item.custom.TooltipItem("improvised_fuel", new Item.Properties()) {
                @Override
                public int getBurnTime(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.item.crafting.RecipeType<?> type) {
                    return 2_400;
                }
            });
    /** Mejoras del Horno Eléctrico (hasta 3 de cada una). */
    public static final RegistryObject<Item> FURNACE_COIL = ITEMS.register("furnace_coil",
            () -> new com.bryanamaya.tecnocinetico.item.custom.TooltipItem("furnace_coil", new Item.Properties()));
    public static final RegistryObject<Item> FURNACE_INSULATION = ITEMS.register("furnace_insulation",
            () -> new com.bryanamaya.tecnocinetico.item.custom.TooltipItem("furnace_insulation", new Item.Properties()));
    /** Depósito de Combustible Cinético: llama con polvo de cinetrita (más daño, sobrecarga máquinas). */
    public static final RegistryObject<Item> KINETIC_FUEL_CANISTER = ITEMS.register("kinetic_fuel_canister",
            () -> new com.bryanamaya.tecnocinetico.item.custom.TooltipItem("kinetic_fuel_canister", new Item.Properties().stacksTo(16)));

    // ---- Taladro de Combustión (tier 3): se monta en el Ensamblador de Armas con dos piezas del Ensamblador Industrial
    /** Motosierra (tier 2): tala árboles enteros con gasolina. */
    /** Lanza Térmica (tier 3 del Nether): rayo continuo de calor; necesita un Núcleo de Forja. */
    public static final RegistryObject<Item> THERMAL_LANCE = ITEMS.register("thermal_lance",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> CHAINSAW = ITEMS.register("chainsaw",
            () -> new com.bryanamaya.tecnocinetico.item.custom.ChainsawItem(new Item.Properties()));
    public static final RegistryObject<Item> COMBUSTION_DRILL = ITEMS.register("combustion_drill",
            () -> new com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> DRILL_HEAD = ITEMS.register("drill_head",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> COMBUSTION_ENGINE = ITEMS.register("combustion_engine",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> GUIDED_ROCKET = ITEMS.register("guided_rocket", () -> new Item(new Item.Properties().stacksTo(8)));
    /** Cohete Cinético (guía láser + estallido cinético) y Cohete Perseguidor (fija al enemigo y lo sigue solo). */
    public static final RegistryObject<Item> KINETIC_ROCKET = ITEMS.register("kinetic_rocket",
            () -> new com.bryanamaya.tecnocinetico.item.custom.TooltipItem("kinetic_rocket", new Item.Properties().stacksTo(8)));
    public static final RegistryObject<Item> SEEKER_ROCKET = ITEMS.register("seeker_rocket",
            () -> new com.bryanamaya.tecnocinetico.item.custom.GuidedRoundItem(1, "seeker_rocket", new Item.Properties().stacksTo(8)));
    /** Revólver (tier 1): 6 balas cinéticas cargadas una a una, 9 de daño. */
    public static final RegistryObject<Item> REVOLVER = ITEMS.register("revolver",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.HEAVY, com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.DRUM, new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    6, () -> STANDARD_ROUND.get(), 1, 9.0F, 40.0D, 1.5F, 0.4F, 10, 10, 6.0F, 1.5F, 0.85F, 0.85F), new Item.Properties()));
    /** Lanzallamas (tier 2): chorro de fuego en cono (7 bloques), 100 de combustible por depósito. */
    public static final RegistryObject<Item> FLAMETHROWER = ITEMS.register("flamethrower",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.FlamethrowerItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    100, () -> FUEL_CANISTER.get(), 1, 1.5F, 7.0D, 0.0F, 0.0F, 2, 40, 0.2F, 0.3F, 0.95F, 1.0F), new Item.Properties()));
    /** Ametralladora ligera (tier 2): 60 balas de rifle, 4 de daño, 10 disparos/s (40/s, por debajo del fusil de asalto); frena un 15 % al llevarla. */
    public static final RegistryObject<Item> LIGHT_MACHINE_GUN = ITEMS.register("light_machine_gun",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.HeavyGunItem(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.Family.LMG, 0.15, new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    60, () -> RIFLE_ROUND.get(), 1, 4.0F, 60.0D, 3.5F, 1.8F, 2, 80, 1.4F, 1.1F, 0.75F, 0.9F), new Item.Properties()));
    /** Francotirador cinético (tier 2): cerrojo, 5 balas de rifle, 26 de daño, 150 bloques, mira integrada. */
    public static final RegistryObject<Item> KINETIC_SNIPER = ITEMS.register("kinetic_sniper",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.SniperItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    5, () -> RIFLE_ROUND.get(), 1, 42.0F, 150.0D, 2.0F, 0.0F, 30, 16, 5.0F, 0.6F, 0.15F, 0.7F), new Item.Properties()));
    /** Cuchilla cinética (tier 2): espada de inercita que acumula carga y la suelta en un tajo de onda. */
    public static final RegistryObject<Item> KINETIC_BLADE = ITEMS.register("kinetic_blade",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.KineticBladeItem(new Item.Properties()));
    /** Guantes Cinéticos (tier 2): puñetazos rápidos que cargan un Golpe de Pistón. */
    public static final RegistryObject<Item> KINETIC_GLOVES = ITEMS.register("kinetic_gloves",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.KineticGlovesItem(new Item.Properties()));
    /** Garra de la Draga (única): golpe muy fuerte; agarra a un mob, lo usa de escudo y lo lanza. */
    public static final RegistryObject<Item> DREDGER_CLAW = ITEMS.register("dredger_claw",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem(new Item.Properties().durability(2200).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Ampolla de Antimateria: munición del Rifle de Antimateria. Sin receta hasta que exista su dimensión. */
    public static final RegistryObject<Item> ANTIMATTER_AMPOULE = ITEMS.register("antimatter_ampoule",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Rifle de Antimateria (tier 4): un tiro, 240 de daño que ignora la armadura, 200 bloques, ~3,3 s entre tiros. Solo creativo por ahora. */
    public static final RegistryObject<Item> ANTIMATTER_RIFLE = ITEMS.register("antimatter_rifle",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.AntimatterRifleItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    1, () -> ANTIMATTER_AMPOULE.get(), 1, 240.0F, 200.0D, 3.0F, 0.0F, 22, 44, 7.0F, 0.8F, 0.15F, 1.0F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Cápsula de Nulita: carga del Emisor de Vacío (3 burbujas). Sin receta hasta que exista su dimensión. */
    public static final RegistryObject<Item> NULLITE_CAPSULE = ITEMS.register("nullite_capsule",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Emisor de Vacío (tier 4): burbuja de 5 bloques durante 8 s, sin daño; 15 s de espera. Solo creativo por ahora. */
    public static final RegistryObject<Item> VOID_EMITTER = ITEMS.register("void_emitter",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.VoidEmitterItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    3, () -> NULLITE_CAPSULE.get(), 1, 0.0F, 24.0D, 0.0F, 0.0F, 300, 40, 1.5F, 0.4F, 0.8F, 1.0F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Esfera de Singularidad: carga del Rifle de Singularidad (un tiro). Sin receta hasta que exista su dimensión. */
    public static final RegistryObject<Item> SINGULARITY_SPHERE = ITEMS.register("singularity_sphere",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Rifle de Singularidad (tier 4): succiona 2,5 s en 10 bloques e implosiona, 160 de daño en el centro; 4 s de espera. Solo creativo por ahora. */
    public static final RegistryObject<Item> SINGULARITY_RIFLE = ITEMS.register("singularity_rifle",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.SingularityRifleItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    1, () -> SINGULARITY_SPHERE.get(), 1, 160.0F, 63.0D, 0.0F, 0.0F, 80, 50, 5.0F, 0.6F, 0.6F, 1.0F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Misil Nuclear: munición del Lanzamisiles Pesado. Sin receta hasta que exista su dimensión. */
    public static final RegistryObject<Item> NUCLEAR_MISSILE = ITEMS.register("nuclear_missile",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Lanzamisiles Pesado (tier 5): 3 s para armar, 140 bloques, 600 de daño en el centro y 25 bloques de onda; 10 s de espera. Solo creativo por ahora. */
    public static final RegistryObject<Item> HEAVY_LAUNCHER = ITEMS.register("heavy_launcher",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.HeavyLauncherItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    1, () -> NUCLEAR_MISSILE.get(), 1, 600.0F, 140.0D, 0.0F, 0.0F, 200, 110, 6.0F, 0.6F, 0.5F, 1.0F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** Cartucho de Inercita: munición de la Escopeta de Gravedad. */
    public static final RegistryObject<Item> INERCITA_SHELL = ITEMS.register("inercita_shell", () -> new Item(new Item.Properties().stacksTo(32)));
    /** Escopeta de Gravedad (tier 3): anillo que tira al suelo a los voladores y frena a los demás; 5 cartuchos, 24 de daño, 18 bloques. */
    public static final RegistryObject<Item> GRAVITY_SHOTGUN = ITEMS.register("gravity_shotgun",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.GravityShotgunItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    5, () -> INERCITA_SHELL.get(), 1, 24.0F, 18.0D, 0.0F, 0.0F, 16, 14, 8.0F, 2.0F, 0.85F, 0.7F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Lanzacohetes (tier 3): cohete guiado por la mira, explosión de potencia 4 sin romper bloques. */
    public static final RegistryObject<Item> ROCKET_LAUNCHER = ITEMS.register("rocket_launcher",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.RocketLauncherItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    1, () -> GUIDED_ROCKET.get(), 1, 0.0F, 0.0D, 1.0F, 0.5F, 30, 40, 7.0F, 2.0F, 0.8F, 0.5F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Arco voltaico (tier 3): rayo en cadena (5 objetivos), 12 descargas por Célula de Impulso. */
    public static final RegistryObject<Item> ARC_CASTER = ITEMS.register("arc_caster",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.ArcCasterItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    12, () -> PULSE_CELL.get(), 1, 10.0F, 24.0D, 0.0F, 0.0F, 8, 30, 2.0F, 1.0F, 0.9F, 1.4F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Minigun (tier 3): gira ~1 s antes de disparar; Caja de Munición de Minigun (180 balas de rifle en cinta) a 20 disparos/s; frena un 35 %. */
    public static final RegistryObject<Item> MINIGUN = ITEMS.register("minigun",
            () -> new com.bryanamaya.tecnocinetico.item.weapon.MinigunItem(new com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Stats(
                    180, () -> RIFLE_ROUND.get(), 1, 4.0F, 50.0D, 4.5F, 3.0F, 1, 100, 0.4F, 0.6F, 0.9F, 1.2F), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    public static final RegistryObject<Item> NETWORK_WATCHER_SPAWN_EGG = ITEMS.register("network_watcher_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.entity.ModEntities.NETWORK_WATCHER, 0xCECCC2, 0xB02822, new Item.Properties()));
    public static final RegistryObject<Item> SWARM_MATRIARCH_SPAWN_EGG = ITEMS.register("swarm_matriarch_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.entity.ModEntities.SWARM_MATRIARCH, 0x96ACA0, 0xC4781E, new Item.Properties()));

    // ---- Mobs vanilla modificados (Nether/End) con huevo propio: conservan sus mejoras en cualquier dimensión
    public static final RegistryObject<Item> NETHER_PIGLIN_EGG = ITEMS.register("nether_piglin_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.PIGLIN, com.bryanamaya.tecnocinetico.entity.MobVariants.NETHER, 0x6B3A2A, 0xFF791B, new Item.Properties()));
    public static final RegistryObject<Item> NETHER_PIGLIN_BRUTE_EGG = ITEMS.register("nether_piglin_brute_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.PIGLIN_BRUTE, com.bryanamaya.tecnocinetico.entity.MobVariants.NETHER, 0x4A2A20, 0xFFA525, new Item.Properties()));
    public static final RegistryObject<Item> NETHER_ZOMBIFIED_PIGLIN_EGG = ITEMS.register("nether_zombified_piglin_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.ZOMBIFIED_PIGLIN, com.bryanamaya.tecnocinetico.entity.MobVariants.NETHER, 0x5E4A3A, 0xFF4F11, new Item.Properties()));
    public static final RegistryObject<Item> NETHER_GHAST_EGG = ITEMS.register("nether_ghast_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.GHAST, com.bryanamaya.tecnocinetico.entity.MobVariants.NETHER, 0x3A3A3E, 0xFF791B, new Item.Properties()));
    public static final RegistryObject<Item> NETHER_BLAZE_EGG = ITEMS.register("nether_blaze_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.BLAZE, com.bryanamaya.tecnocinetico.entity.MobVariants.NETHER, 0x352B29, 0xFFC21B, new Item.Properties()));
    public static final RegistryObject<Item> NETHER_WITHER_SKELETON_EGG = ITEMS.register("nether_wither_skeleton_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.WITHER_SKELETON, com.bryanamaya.tecnocinetico.entity.MobVariants.NETHER, 0x1E1E22, 0xFF791B, new Item.Properties()));
    public static final RegistryObject<Item> END_ENDERMAN_EGG = ITEMS.register("end_enderman_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.ENDERMAN, com.bryanamaya.tecnocinetico.entity.MobVariants.END, 0x161018, 0xC04CFF, new Item.Properties()));
    public static final RegistryObject<Item> END_SHULKER_EGG = ITEMS.register("end_shulker_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.SHULKER, com.bryanamaya.tecnocinetico.entity.MobVariants.END, 0x2A2430, 0xFF4FD8, new Item.Properties()));
    public static final RegistryObject<Item> END_ENDERMITE_EGG = ITEMS.register("end_endermite_egg",
            () -> new VariantEggItem(() -> net.minecraft.world.entity.EntityType.ENDERMITE, com.bryanamaya.tecnocinetico.entity.MobVariants.END, 0x1A1022, 0xC04CFF, new Item.Properties()));
    public static final RegistryObject<Item> END_RELAY_TURRET_SPAWN_EGG = ITEMS.register("end_relay_turret_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.entity.ModEntities.END_RELAY_TURRET, 0x241C2A, 0xFF4FD8, new Item.Properties()));
    public static final RegistryObject<Item> MATRIARCH_MINION_SPAWN_EGG = ITEMS.register("matriarch_minion_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.bryanamaya.tecnocinetico.entity.ModEntities.MATRIARCH_MINION, 0x3B4E44, 0xA8F5BE, new Item.Properties()));

    public static final RegistryObject<Item> VECTOR_THRUSTER = ITEMS.register("vector_thruster", () -> shipComponent("vector_thruster"));
    public static final RegistryObject<Item> ADAPTIVE_FLIGHT_CORE = ITEMS.register("adaptive_flight_core", () -> shipComponent("adaptive_flight_core"));

    public static final RegistryObject<Item> PRESSURE_HULL = ITEMS.register("pressure_hull", () -> shipComponent("pressure_hull"));

    private static Item shipComponent(String id) {
        return new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)) {
            @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack,
                    @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                    java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.tecnocinetico." + id).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        };
    }
}
