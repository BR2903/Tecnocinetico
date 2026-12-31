package com.bryanamaya.tecnocinetico.worldgen.structure;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Tipos de estructura y de pieza del mod (fase 4 de docs/PLAN_MUNDO.md). Las estructuras concretas
 * (dónde y con qué parámetros) están en data/tecnocinetico/worldgen/structure y structure_set,
 * generadas por tools/world_structures_gen.py.
 */
public final class ModStructures {

    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Tecnocinetico.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Tecnocinetico.MOD_ID);

    /** Instalaciones del Nether industrial (depósito, puesto de vigilancia; más adelante fundición y excavación). */
    public static final RegistryObject<StructureType<InfernalSiteStructure>> INFERNAL_SITE =
            TYPES.register("infernal_site", () -> () -> InfernalSiteStructure.CODEC);
    public static final RegistryObject<StructurePieceType> INFERNAL_PIECE =
            PIECES.register("infernal_site", () -> (StructurePieceType.ContextlessType) InfernalSitePiece::new);

    public static final RegistryObject<StructureType<RuinedBuildingStructure>> RUINED_BUILDING =
            TYPES.register("ruined_building", () -> () -> RuinedBuildingStructure.CODEC);
    public static final RegistryObject<StructurePieceType> RUINED_BUILDING_PIECE =
            PIECES.register("ruined_building", () -> (StructurePieceType.ContextlessType) RuinedBuildingPiece::new);

    public static final RegistryObject<StructureType<SettlementStructure>> SETTLEMENT =
            TYPES.register("settlement", () -> () -> SettlementStructure.CODEC);
    public static final RegistryObject<StructurePieceType> SETTLEMENT_PIECE =
            PIECES.register("settlement", () -> (StructurePieceType.ContextlessType) SettlementPiece::new);

    public static final RegistryObject<StructureType<FactoryStructure>> FACTORY =
            TYPES.register("abandoned_factory", () -> () -> FactoryStructure.CODEC);
    public static final RegistryObject<StructurePieceType> FACTORY_PIECE =
            PIECES.register("abandoned_factory", () -> (StructurePieceType.ContextlessType) FactoryPiece::new);

    public static final RegistryObject<StructureType<SwarmHiveStructure>> SWARM_HIVE =
            TYPES.register("swarm_hive", () -> () -> SwarmHiveStructure.CODEC);
    public static final RegistryObject<StructurePieceType> SWARM_HIVE_PIECE =
            PIECES.register("swarm_hive", () -> (StructurePieceType.ContextlessType) SwarmHivePiece::new);

    public static final RegistryObject<StructureType<AiInstallationStructure>> AI_INSTALLATION =
            TYPES.register("ai_installation", () -> () -> AiInstallationStructure.CODEC);
    public static final RegistryObject<StructurePieceType> AI_INSTALLATION_PIECE =
            PIECES.register("ai_installation", () -> (StructurePieceType.ContextlessType) AiInstallationPiece::new);

    /** Restos de la red de la IA en el End: Nodo de Datos, Granja de Servidores y el Puerto de Lanzamiento (único). */
    public static final RegistryObject<StructureType<EndSiteStructure>> END_SITE =
            TYPES.register("end_site", () -> () -> EndSiteStructure.CODEC);
    public static final RegistryObject<StructurePieceType> END_SITE_PIECE =
            PIECES.register("end_site", () -> (StructurePieceType.ContextlessType) EndSitePiece::new);

    /** Astillero Sumergido (arena de la Draga); su copia principal es un nodo de la red. */
    public static final RegistryObject<StructureType<ShipyardStructure>> SHIPYARD =
            TYPES.register("sunken_shipyard", () -> () -> ShipyardStructure.CODEC);
    public static final RegistryObject<StructurePieceType> SHIPYARD_PIECE =
            PIECES.register("sunken_shipyard", () -> (StructurePieceType.ContextlessType) ShipyardPiece::new);

    /** Mina de Contención: la arena del Supresor, una por mundo. */
    public static final RegistryObject<StructureType<ContainmentMineStructure>> CONTAINMENT_MINE =
            TYPES.register("containment_mine", () -> () -> ContainmentMineStructure.CODEC);
    public static final RegistryObject<StructurePieceType> CONTAINMENT_MINE_PIECE =
            PIECES.register("containment_mine", () -> (StructurePieceType.ContextlessType) ContainmentMinePiece::new);

    private ModStructures() {}

    public static final RegistryObject<StructureType<OverworldSiteStructure>> OVERWORLD_SITE =
            TYPES.register("overworld_site", () -> () -> OverworldSiteStructure.CODEC);
    public static final RegistryObject<StructurePieceType> OVERWORLD_SITE_PIECE =
            PIECES.register("overworld_site", () -> (StructurePieceType.ContextlessType) OverworldSitePiece::new);

    /** Sitios del yermo con enemigos y botín, en cualquier tipo de mundo (fortín de saqueadores...). */
    public static final RegistryObject<StructureType<WastelandSiteStructure>> WASTELAND_SITE =
            TYPES.register("wasteland_site", () -> () -> WastelandSiteStructure.CODEC);
    public static final RegistryObject<StructurePieceType> WASTELAND_SITE_PIECE =
            PIECES.register("wasteland_site", () -> (StructurePieceType.ContextlessType) WastelandSitePiece::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }
}
