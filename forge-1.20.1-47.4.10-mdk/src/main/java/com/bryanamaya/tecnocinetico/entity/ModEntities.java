package com.bryanamaya.tecnocinetico.entity;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.DroneEntity;
import com.bryanamaya.tecnocinetico.entity.custom.SentryTurretEntity;
import com.bryanamaya.tecnocinetico.entity.custom.SurvivorEntity;
import com.bryanamaya.tecnocinetico.entity.swarm.HiveNodeEntity;
import com.bryanamaya.tecnocinetico.entity.swarm.SwarmWaspEntity;
import com.bryanamaya.tecnocinetico.entity.custom.SwarmBodyEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Tecnocinetico.MOD_ID);

    // Cuerpo de Enjambre: criatura biomecánica con núcleo de Cinetrita (ver lore)
    public static final RegistryObject<EntityType<SwarmBodyEntity>> SWARM_BODY =
            ENTITY_TYPES.register("swarm_body", () -> EntityType.Builder.of(SwarmBodyEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 1.2f)
                    .clientTrackingRange(10)
                    .build("swarm_body"));

    // Superviviente: NPC comerciante de los Asentamientos (MISC: no cuenta para los límites de aparición)
    public static final RegistryObject<EntityType<SurvivorEntity>> SURVIVOR =
            ENTITY_TYPES.register("survivor", () -> EntityType.Builder.<SurvivorEntity>of(SurvivorEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("survivor"));

    // Bastiones (entity/bastion): guardias y comerciantes de las ciudades de aldeanos libres
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.bastion.BastionGuardEntity>> BASTION_GUARD =
            ENTITY_TYPES.register("bastion_guard", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.bastion.BastionGuardEntity>of(
                            com.bryanamaya.tecnocinetico.entity.bastion.BastionGuardEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("bastion_guard"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.bastion.BastionMerchantEntity>> BASTION_MERCHANT =
            ENTITY_TYPES.register("bastion_merchant", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.bastion.BastionMerchantEntity>of(
                            com.bryanamaya.tecnocinetico.entity.bastion.BastionMerchantEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("bastion_merchant"));

    // El Espectador: ojo volador del Capataz que sigue al jugador (entity/capataz)
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity>> SPECTATOR =
            ENTITY_TYPES.register("capataz_spectator", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity>of(
                            com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity::new, MobCategory.MISC)
                    .sized(0.6f, 0.5f)
                    .clientTrackingRange(10)
                    .build("capataz_spectator"));

    // Enjambre de avispas biomecánicas (entity/swarm): avispas y su Nodo de Colmena
    public static final RegistryObject<EntityType<SwarmWaspEntity>> SWARM_WASP =
            ENTITY_TYPES.register("swarm_wasp", () -> EntityType.Builder.<SwarmWaspEntity>of(SwarmWaspEntity::new, MobCategory.MONSTER)
                    .sized(0.7f, 0.6f)
                    .clientTrackingRange(10)
                    .build("swarm_wasp"));
    public static final RegistryObject<EntityType<HiveNodeEntity>> HIVE_NODE =
            ENTITY_TYPES.register("hive_node", () -> EntityType.Builder.<HiveNodeEntity>of(HiveNodeEntity::new, MobCategory.MONSTER)
                    .sized(1.8f, 1.6f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("hive_node"));

    // Torreta-repetidor del End (sustituye a los cristales en la pelea del Dragón modificado)
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.end.EndRelayTurretEntity>> END_RELAY_TURRET =
            ENTITY_TYPES.register("end_relay_turret", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.end.EndRelayTurretEntity>of(
                            com.bryanamaya.tecnocinetico.end.EndRelayTurretEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 1.6f)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .build("end_relay_turret"));

    // Torreta Centinela de las instalaciones de la IA
    public static final RegistryObject<EntityType<SentryTurretEntity>> SENTRY_TURRET =
            ENTITY_TYPES.register("sentry_turret", () -> EntityType.Builder.<SentryTurretEntity>of(SentryTurretEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 1.2f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("sentry_turret"));

    // Dron del Núcleo Directriz: patrulla instalaciones y antenas, escanea y dispara ráfagas
    public static final RegistryObject<EntityType<DroneEntity>> DRONE =
            ENTITY_TYPES.register("drone", () -> EntityType.Builder.<DroneEntity>of(DroneEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 0.7f)
                    .clientTrackingRange(10)
                    .build("drone"));

    // Corruptos: sustituyen a zombis, esqueletos y arañas en el Overworld (entity/corrupted/CorruptionSpawns)
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedEntity>> CORRUPTED =
            ENTITY_TYPES.register("corrupted", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
                    .build("corrupted"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedGunnerEntity>> CORRUPTED_GUNNER =
            ENTITY_TYPES.register("corrupted_gunner", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedGunnerEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedGunnerEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
                    .build("corrupted_gunner"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedFrameEntity>> CORRUPTED_FRAME =
            ENTITY_TYPES.register("corrupted_frame", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedFrameEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedFrameEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
                    .build("corrupted_frame"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedBrawlerEntity>> CORRUPTED_BRAWLER =
            ENTITY_TYPES.register("corrupted_brawler", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedBrawlerEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedBrawlerEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
                    .build("corrupted_brawler"));
    /** Clavo de la clavadora del Armazón. */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.NailEntity>> NAIL =
            ENTITY_TYPES.register("nail", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.NailEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.NailEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build("nail"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedSpiderEntity>> CORRUPTED_SPIDER =
            ENTITY_TYPES.register("corrupted_spider", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedSpiderEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedSpiderEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 1.0f)
                    .clientTrackingRange(8)
                    .build("corrupted_spider"));

    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedCaveSpiderEntity>> CORRUPTED_CAVE_SPIDER =
            ENTITY_TYPES.register("corrupted_cave_spider", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedCaveSpiderEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedCaveSpiderEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 0.55f)
                    .clientTrackingRange(8)
                    .build("corrupted_cave_spider"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedDrownedEntity>> CORRUPTED_DROWNED =
            ENTITY_TYPES.register("corrupted_drowned", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedDrownedEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedDrownedEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
                    .build("corrupted_drowned"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedCreeperEntity>> CORRUPTED_CREEPER =
            ENTITY_TYPES.register("corrupted_creeper", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedCreeperEntity>of(com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedCreeperEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.7f)
                    .clientTrackingRange(8)
                    .build("corrupted_creeper"));

    // Saqueadores (fortín de bandidos) y su Cabecilla
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.bandit.BanditEntity>> BANDIT =
            ENTITY_TYPES.register("bandit", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.bandit.BanditEntity>of(com.bryanamaya.tecnocinetico.entity.bandit.BanditEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
                    .build("bandit"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.bandit.BanditChiefEntity>> BANDIT_CHIEF =
            ENTITY_TYPES.register("bandit_chief", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.bandit.BanditChiefEntity>of(com.bryanamaya.tecnocinetico.entity.bandit.BanditChiefEntity::new, MobCategory.MONSTER)
                    .sized(0.67f, 2.15f)
                    .clientTrackingRange(10)
                    .build("bandit_chief"));

    // Anclador: trípode antiaéreo del Núcleo (arrastra al suelo a quien vuela)
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.AnchorEntity>> ANCHOR =
            ENTITY_TYPES.register("anchor", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.AnchorEntity>of(com.bryanamaya.tecnocinetico.entity.custom.AnchorEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 1.6f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("anchor"));

    // Granada Cinética (Lanzagranadas)
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.KineticGrenadeEntity>> KINETIC_GRENADE =
            ENTITY_TYPES.register("kinetic_grenade", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.KineticGrenadeEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.KineticGrenadeEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(6)
                    .updateInterval(5)
                    .build("kinetic_grenade"));

    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.ScrapArrowEntity>> SCRAP_ARROW =
            ENTITY_TYPES.register("scrap_arrow", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.ScrapArrowEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.ScrapArrowEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build("scrap_arrow"));

    /** Virote del Arpón Neumático. */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.HarpoonEntity>> HARPOON =
            ENTITY_TYPES.register("harpoon", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.HarpoonEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.HarpoonEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(6)
                    .updateInterval(10)
                    .build("harpoon"));

    /** Burbuja del Emisor de Vacío (temporal: no se guarda). */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity>> VOID_BUBBLE =
            ENTITY_TYPES.register("void_bubble", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).noSave().fireImmune().clientTrackingRange(8).updateInterval(20).build("void_bubble"));

    /** Esfera del Rifle de Singularidad (temporal: no se guarda). */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity>> SINGULARITY =
            ENTITY_TYPES.register("singularity", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).noSave().fireImmune().clientTrackingRange(8).updateInterval(2).build("singularity"));

    /** Ataque del Misil Nuclear: marca, misil que cae, explosión y radiación (temporal: no se guarda). */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity>> NUCLEAR_STRIKE =
            ENTITY_TYPES.register("nuclear_strike", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).noSave().fireImmune().clientTrackingRange(20).updateInterval(1).build("nuclear_strike"));

    /** La Draga: jefe acuático opcional del Astillero Sumergido, y la chatarra que lanza. */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.DredgerEntity>> DREDGER =
            ENTITY_TYPES.register("dredger", () -> EntityType.Builder.of(com.bryanamaya.tecnocinetico.entity.boss.DredgerEntity::new, MobCategory.MONSTER)
                    .sized(3.4f * com.bryanamaya.tecnocinetico.entity.boss.DredgerPose.SCALE, 3.4f * com.bryanamaya.tecnocinetico.entity.boss.DredgerPose.SCALE)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("dredger"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.DredgerScrapEntity>> DREDGER_SCRAP =
            ENTITY_TYPES.register("dredger_scrap", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.boss.DredgerScrapEntity>of(
                            com.bryanamaya.tecnocinetico.entity.boss.DredgerScrapEntity::new, MobCategory.MISC)
                    .sized(0.9f, 0.9f)
                    .clientTrackingRange(6)
                    .updateInterval(4)
                    .build("dredger_scrap"));

    /** Maniquí de Práctica (solo creativo): cuenta como jugador para los enemigos y mide el daño. */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity>> PRACTICE_DUMMY =
            ENTITY_TYPES.register("practice_dummy", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f).fireImmune().clientTrackingRange(10).build("practice_dummy"));

    /** El Supresor (el último Warden) y las anclas que alimentan su escudo (temporales: las repone él). */
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.SuppressorEntity>> SUPPRESSOR =
            ENTITY_TYPES.register("suppressor", () -> EntityType.Builder.of(com.bryanamaya.tecnocinetico.entity.boss.SuppressorEntity::new, MobCategory.MONSTER)
                    .sized(3.2f, 6.4f).fireImmune().clientTrackingRange(16).updateInterval(1).build("suppressor"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.ContainmentAnchorEntity>> CONTAINMENT_ANCHOR =
            ENTITY_TYPES.register("containment_anchor", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.boss.ContainmentAnchorEntity>of(
                            com.bryanamaya.tecnocinetico.entity.boss.ContainmentAnchorEntity::new, MobCategory.MISC)
                    .sized(1.1f, 2.4f).noSave().fireImmune().clientTrackingRange(10).updateInterval(4).build("containment_anchor"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.CraneLoadEntity>> CRANE_LOAD =
            ENTITY_TYPES.register("crane_load", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.boss.CraneLoadEntity>of(
                            com.bryanamaya.tecnocinetico.entity.boss.CraneLoadEntity::new, MobCategory.MISC)
                    .sized(3.0f, 2.0f).noSave().fireImmune().clientTrackingRange(10).updateInterval(20).build("crane_load"));

    // Caza del Núcleo (nave de fin de juego) y su misil
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity>> CORE_FIGHTER =
            ENTITY_TYPES.register("core_fighter", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity>of(com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity::new, MobCategory.MISC)
                    .sized(6.0f, 3.6f)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("core_fighter"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.ship.ShipMissileEntity>> SHIP_MISSILE =
            ENTITY_TYPES.register("ship_missile", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.ship.ShipMissileEntity>of(com.bryanamaya.tecnocinetico.entity.ship.ShipMissileEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("ship_missile"));

    // Araña de Asedio: guardián de la Instalación de la IA (jefe)
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity>> SIEGE_SPIDER =
            ENTITY_TYPES.register("siege_spider", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity>of(com.bryanamaya.tecnocinetico.entity.boss.SiegeSpiderEntity::new, MobCategory.MONSTER)
                    .sized(5.4f, 3.95f)                                    // incluye las rodillas (puntos débiles)
                    .fireImmune()
                    .clientTrackingRange(12)
                    .build("siege_spider"));

    // Cohete guiado (Lanzacohetes)
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.custom.GuidedRocketEntity>> GUIDED_ROCKET =
            ENTITY_TYPES.register("guided_rocket", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.custom.GuidedRocketEntity>of(
                            com.bryanamaya.tecnocinetico.entity.custom.GuidedRocketEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("guided_rocket"));

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }

    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity>> NETWORK_WATCHER =
            ENTITY_TYPES.register("network_watcher", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity>of(
                    com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity::new, MobCategory.MONSTER)
                    .sized(4.0F, 3.4F).fireImmune().clientTrackingRange(12).build("network_watcher"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity>> SWARM_MATRIARCH =
            ENTITY_TYPES.register("swarm_matriarch", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity>of(
                    com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity::new, MobCategory.MONSTER)
                    .sized(3.8F, 5.0F).fireImmune().clientTrackingRange(12).build("swarm_matriarch"));
    public static final RegistryObject<EntityType<com.bryanamaya.tecnocinetico.entity.boss.MatriarchMinionEntity>> MATRIARCH_MINION =
            ENTITY_TYPES.register("matriarch_minion", () -> EntityType.Builder.<com.bryanamaya.tecnocinetico.entity.boss.MatriarchMinionEntity>of(
                    com.bryanamaya.tecnocinetico.entity.boss.MatriarchMinionEntity::new, MobCategory.MONSTER)
                    .sized(.54F, .54F).clientTrackingRange(8).build("matriarch_minion"));
}
