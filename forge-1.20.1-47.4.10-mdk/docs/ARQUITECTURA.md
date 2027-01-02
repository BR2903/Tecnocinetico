# Arquitectura del código

Paquete raíz: `src/main/java/com/bryanamaya/tecnocinetico/`. Recursos: `src/main/resources/` (`assets/tecnocinetico`, `data/tecnocinetico`, `data/minecraft`, `data/forge`).

## Entrada

- **`Tecnocinetico.java`** — clase `@Mod`. Registra todos los `DeferredRegister` (items, bloques, block entities, entidades, menús, partículas, red) y contiene dos suscriptores de eventos del bus del mod:
  - `CommonModEvents`: atributos de entidades, reglas de aparición.
  - `ClientModEvents` (solo cliente): renderizadores, capas de modelos, partículas, pantallas de menús (`MenuScreens.register`), propiedades de items (`tecnocinetico:reload`, `tecnocinetico:modules`).

## Registro

| Clase | Contiene |
|---|---|
| `item/ModItems` | todos los items (minerales, componentes, martillo, pistola, módulos, huevo). `moduleItem(WeaponModule)` mapea módulo → item |
| `block/ModBlocks` | bloques + su BlockItem (`registerBlock`) |
| `block/entity/ModBlockEntities` | prensa manual, prensa automática, ensamblador de armas, consola del Núcleo, fuente creativa |
| `machine/MachineBlockEntities` | máquinas eléctricas (`MachineKind`): refinador, cargador, fabricador, cámara de reacción, laboratorio, reactor, ensamblador industrial |
| `entity/ModEntities` | enjambre (cuerpo, avispa, nodo de colmena), superviviente, torreta, dron, corruptos (humano, tirador, araña, araña de cueva, ahogado, creeper), Anclador, granada, Caza del Núcleo y su misil, Araña de Asedio (jefe), cohete guiado |
| `menu/ModMenus` | Banco de Armas, Prensa Automática, Ensamblador de Armas, Equipo Táctico y una interfaz por máquina eléctrica (`MachineMenu`) |
| `particle/ModParticles` | `kinetic_tracer`, `kinetic_spark`, `kinetic_burst`, `flame_stream` |
| `fluid/ModFluids` | ácido sulfúrico, refrigerante, Celda Universal |
| `item/ModCreativeModeTabs` | pestañas creativas: principal (máquinas, gadgets, nave, huevos), Armas, Armaduras, Munición y cargadores, Materiales (cada una por tier 1→3) y Mundo |

- `block/ModWorldBlocks` — bloques del mundo post-apocalíptico (hormigón y familia, escombros, asfalto, metal oxidado, chatarra, ceniza, vitrificado, racimo de cinetrita, madera muerta) y su lista `ALL` para la pestaña creativa "Mundo". Clases especiales: `AshLayerBlock` (capas que no se derriten), `RoadLineBlock` (línea orientable), `SteelBeamBlock` (Viga Oxidada con perfil en H: forma girada según `axis`, sin oclusión).

## Sistemas

### Instalaciones y guardianes del Overworld
- `worldgen/structure/OverworldSiteStructure` + `OverworldSitePiece`: cinco estructuras, elegidas por `site` (0 antena, 1 centro de datos, 2 búnker, 3 laboratorio, 4 ciudad sumergida; el 5, Templo-Taller Antiguo, se eliminó el 2026-12-19 por no encajar con el lore). Piezas por coordenadas absolutas, semilla guardada y posiciones locales para una generación independiente del orden de chunks. Se registran con el tipo `overworld_site`; cada estructura tiene su JSON, separación y etiquetas de biomas.
- `worldgen/structure/WastelandSiteStructure` + `WastelandSitePiece`: sitios del yermo con enemigos y botín en cualquier mundo (tipo `wasteland_site`, campo `site`). La pieza da un `Ctx` con coordenadas locales (put/fill/foundation/container/ladder/spawn); los mobs nacen solo en el chunk donde están. Sitio 0: `BanditCamp` (Fortín de Saqueadores). Sitios: 0 `BanditCamp` (Fortín de Saqueadores), 1 `CapatazCorral` (Corral del Capataz, 40 x 40), 2 `BastionCity` (Bastión, 63 x 63).
- `lore/CorralRescue`: aldeanos del Corral (marca `TecnocineticoCorral`): los `Enemy` no los toman de objetivo; al dejar de estar encerrados con un jugador a 12 bloques, huyen (WALK_TARGET 48 bloques lejos, desaparecen tras 20 s sin nadie cerca) y el jugador suma `BastionRep`/`Freed` en los datos del Capataz; al interactuar con cualquier `Villager` se le pone un rumor MINOR_POSITIVE de ese jugador según la reputación.
- `lore/CapatazSpectator` + `entity/capataz/SpectatorEntity`: cuándo aparece el Espectador (turno `NextSpectator` en los datos del Capataz del jugador) y la entidad (PathfinderMob sin gravedad, `Watching` = UUID del jugador, órbita, haz de partículas rojas, se va solo). Render: `SpectatorModel/Renderer` (capa luminosa roja).
- `lore/CapatazAdaptation`: contadores de estilo (`KillsRanged`, `KillsMelee`, `KillsExplosive`, `FlightSeconds`), `level(player, style)`, y al unirse al mundo un Lote nuevo (`EntityJoinLevelEvent`, ids `corrupted*`) `apply` le pone atributos/equipo y etiquetas `AdaptRanged/Melee/Explosive` que `hurt` usa para reducir el daño.
- `entity/corrupted/CorruptionSpawns.replacement`: qué Lote ocupa el lugar de cada mob del Overworld (esqueleto = Armazón 60 % / Tirador 40 %; zombi = Zombi de Lote 75 % / Luchador 25 %). `CorruptedFrameEntity` (torso roto, `NailEntity`), `CorruptedBrawlerEntity` (`setup(guard)`: puños o escudo).
- `entity/corrupted/CorruptionSpawns.noWardens` + `ShriekerPatrol`: los Warden no aparecen; cuando un chillador llama a uno (aviso 4), acude una patrulla del Lote (4, +2 por jugador extra, hasta 8; espera de 3 minutos; no llega otra con miembros vivos a 48 bloques).
- `lore/CapatazGames`: turno `NextGame` y estado `Game` (tipo, inicio, fin, oleada, caja) en los datos del Capataz del jugador; `start`/`startBait`/`step` (cada segundo desde el tick del jugador); barra de jefe por UUID (se limpia al acabar, morir o salir); mobs del juego con la etiqueta `TecnocineticoGame`; botín `chests/capataz_reward` y `chests/capataz_bait` (de `wasteland_sites_gen.py`); comando `/tecnocapataz`. `CapatazVoice.say` habla al momento (los juegos no esperan turno).
- `item/custom/KineticRounds.bulletDamage`: daño de las balas según munición y objetivo (normal/carne, cinética/máquinas); lo usan pistola, `LongGunItem.firePellet` y el rifle de riel. `item/weapon/CompoundBowItem` (Arco de Poleas: tensado escalado en `releaseUsing`, predicados `pull`/`pulling` en `Tecnocinetico`, evento: flechas a la mitad contra máquinas), `ScrapArrowItem` + `entity/custom/ScrapArrowEntity` (renderer `client/ScrapArrowRenderer`, textura de flecha de Minecraft), `client/AmmoTooltips` (línea de ayuda en la munición).
- Prensa de Ensamblaje manual: `KineticAssemblyPressBlockEntity` envía su inventario al cliente (`getUpdateTag`/`getUpdatePacket` + `sendBlockUpdated` al cambiar) y `client/AssemblyPressRenderer` dibuja los materiales tumbados sobre el yunque, girados con `facing`.
- Banco de Armas: `client/WeaponStats` calcula las estadísticas del arma con sus módulos (pistola y `LongGunItem`) y `WeaponBenchScreen.renderStats` las dibuja en un panel a la derecha, con la vista previa del módulo bajo el ratón (verde/rojo).
- Primera persona por piezas (`client/fp/`): `FirstPersonGuns` (evento `RenderHandEvent`, registro de animadores por objeto, estado del jugador local), `FpDraw` (piezas `item/fp/*` con pivotes y brazos del jugador orientados hombro→mano) y un animador por arma (`RevolverFp`). Los modelos de piezas se registran en `Tecnocinetico.registerExtraModels`.
- `lore/CapatazNetwork`: nodos principales (estructuras `node_*` con `concentric_rings`; posiciones con `getGeneratorState().getRingPositionsFor`), `SavedData` `tecnocinetico_capataz_network` (claves destruidas `tipo@x,z`), `destroyNear`, jefes que caen dentro de su estructura principal (`getStructureWithPieceAt`), nodos perdidos (chunk generado sin inicio de estructura), `nearestAlive` (mapas del cartógrafo) y `/tecnocapataz red`. Bloque `block/NetworkNodeCoreBlock` (Núcleo de la Red, en el Centro de Datos con `"node": true`).
- `lore/BastionReputation`: reputación por jugador con los Bastiones (`BastionRep` en los datos del Capataz), rangos (`Rank`), `add` (avisa y anuncia el cambio de rango), `spreadGossip` (rumor MINOR_POSITIVE/NEGATIVE en aldeanos vanilla al interactuar) y `priceFactor` (comerciantes del Bastión). Los cambios se aplican en `CapatazVoice.death/trade` y `CorralRescue.free`.
- `entity/bastion/`: `BastionMember` (marca), `BastionGuardEntity` (PathfinderMob; ballesta con carga propia o machete; defiende la ciudad de los `Enemy`, a los Protector cercanos y a su dueño si está contratado), `BastionMerchantEntity` (AbstractVillager; ofertas armadas por jugador al abrir según `BastionTrades`, existencias de la tienda en `StockUses`, mapas del cartógrafo con las etiquetas `on_raider_maps`/`on_corral_maps`). Render: `BastionGuardModel/Renderer` (HumanoidModel con cabeza de aldeano) y `BastionMerchantRenderer` (modelo y pieles vanilla + pañuelo verde).
- `entity/bandit/BanditEntity` (papeles asaltante/tirador/francotirador, casa con radio) y `BanditChiefEntity` (minijefe: granadas, refuerzos a media vida). `entity/custom/GunAttackGoal`: IA de disparo común (también la usa el Artillero Corrupto). Cliente: `BanditModel`, `BanditRenderer`, `BanditLayers` (generado).
- `entity/boss/OverworldGuardianEntity`: dos tipos registrados (`network_watcher`, `swarm_matriarch`), modos sincronizados, tres fases y barra de jefe. Vigía: ráfagas/pulsos, dos condensadores traseros con daño acumulado y máscara de rotura sincronizada, interrupción de 60 ticks y daño recibido ×1,5 solo durante ese aturdimiento. Matriarca: embestida (una aplicación de daño por objetivo en cada carga) y tres zonas de bombardeo señalizadas; sin exposición ni puntos débiles. Consola, centro, roturas y aturdimiento se guardan por entidad; migración de atributos antiguos preservando la fracción de vida restante (`GuardianBalance=2`).
- Vigía: `watcherFlight` se ejecuta también durante las cargas y salvas; despega desde huevos, se separa del jugador y esquiva obstáculos. `watcherCombat` alterna ráfaga, bombardeo, barrido y EMP. Modos 0 reposo, 1 ráfaga/embestida, 2 bombardeo, 3 aturdimiento del Vigía, 4 barrido y 5 EMP; el cliente muestra carga en todos los modos de ataque. Los disparos de una ráfaga se fijan individualmente y tienen intervalo suficiente para no quedar anulados por la invulnerabilidad entre golpes vanilla.
- `entity/boss/MatriarchMinionEntity`: cría de `SwarmBodyEntity` (registro/atributos propios y renderer a escala .45 con recursos propios existentes). Objetivo coordinado con la madre, daño/objetivos aliados bloqueados y tabla de botín vacía, XP 0. La madre conserva hasta 6 UUID de invocaciones y su espera en NBT; cada cría guarda el UUID de la madre y comprueba que siga autorizada tras cargar. Limpieza por muerte/descarte, sin borrar entidades ajenas. No tiene spawn natural ni huevo de supervivencia.
- `CoreConsoleBlockEntity.configureGuardian`: tipo y punto de aparición para las nuevas arenas; NBT sin estos campos mantiene el comportamiento de la Araña. `defeated` abre sellos definitivamente y `reset` permite reintentar tras abandonar. Los nuevos jefes notifican ambos estados, también al descartarse por comandos o Pacífica.
- **Vigía, desde 2026-12-31 (manda sobre lo anterior):** `NetworkWatcherModel/Renderer` generado con `tools/watcher_gen.py`; caja 4,0×3,4, escala x2. `watcherTurn` gira el cuerpo hacia el objetivo (6°/tick, 2 al atacar). Condensadores con vida propia (`CAPACITOR_HEALTH` 60, tope 25 por golpe; bits 0-1 de `BROKEN` rotos, 2-3 dañados). Al romper uno, `WATCHER_STUN` 100 ticks cayendo; cada uno que falta: un bloque más bajo, más lento, y sin los dos no hay EMP. Modo 6 = ojo cerrado tras el EMP (50 ticks sin moverse ni girar). `bladeRing` corta a quien vuele a menos de 3,2 bloques. Dispara desde las bocas (`watcherMuzzle`). Orden de ataques en `WATCHER_CYCLE`; modo 7 = picado (`dive`: baja, `climbing` sube).
- **Matriarca, desde 2026-12-31:** `SwarmMatriarchModel/Renderer` generado con `tools/matriarch_gen.py`; caja 3,8×5, escala x2. Modos 1 prepara embestida, 8 embiste, 2 puños en alto, 9 los baja (3 ticks antes del impacto); posturas suavizadas en `matriarchPose`. `broodOut()` (sincronizado) = crías fuera = cápsulas vacías; las crías aparecen por detrás. **Secuestro** (`MATRIARCH_CYCLE`, modos 10 y 11): el atrapado va de pasajero (`grab`/`release`/`tickCage`, `positionRider`); `hitCage` cuenta los golpes de dentro y los frontales; `cage()` 0 entera, 1 dañada, 2 rota (30 s sin agarrar). `MatriarchGrabEvents` impide salir agachándose y suelta al desconectarse o parar el servidor; `hasExactlyOnePlayerPassenger` devuelve false para que Minecraft no guarde ni retire al jefe con el jugador.
- Datos y botín: `tools/overworld_sites_gen.py`, llamado también por `world_structures_gen.py`. `ModItems.VECTOR_THRUSTER` y `ADAPTIVE_FLIGHT_CORE`: piezas épicas incombustibles no apilables, una garantizada del jefe respectivo, sin otras fuentes. `GuardianGameTests` comprueba consolas, guardado, ataques reales, condensadores y tablas de botín; `WorldgenGameTests` incluye las cinco estructuras.

### Prensas (`block/custom`, `block/entity`)
- `PressRecipes` — **única fuente de recetas** (lista de `Recipe(inputs, output)`), `findResult`, `isIngredient`, `consumeInputs`. JEI lee `all()`.
- `KineticAssemblyPressBlock` + `KineticAssemblyPressBlockEntity` — prensa manual: clic derecho mete/saca (vía `PressInteraction`), golpes de martillo con `strike(level,pos,strikesNeeded)`. Usa Ingeniería.
- `AutoKineticPressBlock` + `AutoKineticPressBlockEntity` — eléctrica. `MenuProvider`; `ContainerData` (energía, progreso); `MachineEnergy` (EnergyStorage solo recepción); capability `ENERGY` en todas las caras e `ITEM_HANDLER` por cara (`SidedView`: arriba/lados entrada, abajo salida). Blockstate `powered` → luz de estado.
- `menu/AutoKineticPressMenu` + `client/AutoKineticPressScreen` — interfaz. Posiciones de ranuras/barras como constantes en el menú (deben coincidir con `textures/gui/auto_kinetic_press.png`).

### Energía
- Forge Energy (`ForgeCapabilities.ENERGY`). Compatible con Create Crafts & Additions.
- `CreativeEnergySourceBlock(Entity)` — solo pruebas; empuja 100 000 FE/tick a cada vecino y permite extracción infinita.

### Armas (`item/custom`)
- Armas lentas reportadas (dos escopetas, cerrojo, semiautomático, riel, francotirador, revólver, lanzagranadas y lanzacohetes): `HandMuzzleEffects` recibe el efecto autorizado por el servidor y lo dibuja en primera persona con la geometría de `HandMuzzleGeometry`, usando la pose del fotograma que está dibujando el arma. Fogonazo y comienzo de la trazadora quedan sujetos a la boca mientras cambia el retroceso, sin reutilizar una posición mundial del fotograma anterior. La punta de la trazadora conserva el impacto del servidor y se reproyecta al espacio de las manos. Onda: textura original `kinetic_ring.png`, material `entityTranslucentEmissive` con alfa real y expansión/desvanecimiento de `KineticParticle.BURST` durante siete ticks. Trazadora: partículas separadas de `kinetic_glow.png`, también con alfa real, color cian, reducción/desvanecimiento durante seis ticks y hasta 513 puntos desde boca a impacto. Cola local acotada y limpieza al salir/cambiar de dimensión o de arma. Automáticas y efectos para otros jugadores conservan su ruta anterior.
- Presentación del arsenal: `WeaponMuzzles` se genera desde `MUZZLES`/`muzzle_point` de los planos; incluye cañones recortados, estranguladores y cañones de rifle. `WeaponEffects` obtiene la salida del servidor, limitada por paredes, y envía `WeaponEffectPacket` (15, solo servidor→cliente; protocolo 2) a quienes siguen al tirador y al propio tirador. `ClientWeaponEffects` captura la pose completa de primera persona y el display del modelo real; `MuzzleProjection` compensa la distinta proyección de manos/mundo para el FOV y el zoom. Llamas, trazadoras, fogonazos, arco, riel y onda parten de ese origen visual. Cohete y granada del lanzador nacen en la salida física del servidor. Daño y detección siguen en servidor, sin coordenadas de disparo aportadas por el cliente.
- `LongGunItem.CycleSoundAt`: cerrojo/corredera se programan después del disparo (hasta 10/6 ticks), se consumen una sola vez y se cancelan al cambiar de arma, morir o recargar. El registro pendiente pertenece al ItemStack; no hay colas globales entre jugadores. Interrumpir una recarga para disparar no reproduce el cierre antes del estampido. Automáticas: impulso axial breve en `LongGunClientExtensions`; se conserva el retroceso de cámara y la dispersión existentes.
- Arte del arsenal: `tools/weapon_blueprints.py` construye desde cero 19 armas/objetos de combate; cada función usa un `Assembly` vacío y genera sus estados por `mods`, `reload` y `spin`. `weapons_gen.py` conserva los nombres/predicados y delega la geometría a `build_weapon`; sus antiguos cuerpos de geometría y `weapon_remodel.py` se eliminaron. Pistola Cinética independiente e intacta. `remodel_weapons.py` regenera solo esos recursos y ajusta inventario por variante. Atlas por arma mediante `gunkit`, máximo 128 px y caras coplanares corregidas antes del empaquetado. No cambia clases Java, estadísticas ni animación del jugador.
- `KineticPistolItem` — disparo hitscan (`fire`), efectos (`spawnShotEffects`: partículas propias + `ItemParticleOption` del fragmento + polvo del bloque), munición/recarga en NBT (`Ammo`, `ReloadTicks`, `ReloadTotal`), estadísticas según módulos (`getMagSize`, `getShotDamage`, `getRange`, `getAimAssist`, `getReloadTicks`), XP de Manejo de Armas. `initializeClient` → `PistolClientExtensions`.
- `GunAnimState` — último disparo (para la animación de retroceso). Solo datos.
- `WeaponModule` (enum, máscara de bits en NBT `Modules`) + `WeaponModuleItem`.
- `KineticHammerItem` — `PickaxeItem` de nivel hierro con velocidad ×0,7.
- `client/PistolInputHandler` — controles: intercepta el clic izquierdo (`InteractionKeyMappingTriggered`) → `FirePistolPacket` (el servidor llama a `KineticPistolItem.tryFire`, que dispara o recarga), calcula el progreso de apuntar (`GunAnimState.aim`), zoom (`ComputeFovModifierEvent`) y oculta el punto de mira.
- `client/PistolClientExtensions` — `applyForgeHandTransform` (animación de recarga y retroceso en 1ª persona) y `getArmPose` (apuntar en 3ª persona).
- **Módulos y recarga** = modelos JSON elegidos por overrides (`tecnocinetico:modules` 0-31 × `tecnocinetico:reload` ≥0.01 → corredera atrás sin cargador). 64 modelos de `tools/fp_guns_gen.py` (`kinetic_pistol`). En primera persona (mano derecha) la dibuja `client/fp/KineticPistolFp` por piezas; `PistolClientExtensions` queda para la pose en tercera persona y la mano izquierda.

### Banco de Armas (`block/custom/WeaponBenchBlock`, `menu/WeaponBenchMenu`, `client/WeaponBenchScreen`)
- Hueco 0 = arma; huecos 1-4 = un módulo por ranura, **vista del NBT del arma** (poner módulo = instalar, sacar = desinstalar, sacar arma = vaciar ranuras). Lógica solo en servidor dentro de `slotsChanged`. Al cerrar solo se devuelve el arma (se tira al suelo si el jugador murió/se desconectó).
- Revisado contra duplicaciones (clics, Mayús, teclas numéricas, Q, arrastrar, doble clic).

### Red (`network/ModNetwork`)
- `ReloadPistolPacket` (cliente→servidor, tecla R). (`SyncSkillsPacket`, id 1, se quitó con las habilidades.)

### Teclas (`client/ModKeyBindings`)
- R = recargar. Categoría "Tecnocinético".

### Exoesqueleto (`gear/`, antes Habilidades en `skill/`, eliminado)
- `TacticalGear` (capacidad, 33 ranuras: 0-15 munición, 16-24 comida, 25-30 gadgets, 31 marco, 32 brazos): `tier()`, `unlocked(h, slot)` (estático, también para la copia del cliente del menú), `energy()`/`drain(fe)` (batería común), `enabled` = interruptor + puerto abierto, `switchedOn` = solo interruptor. `isItemValid` del inventario respeta los huecos cerrados; `ammoSources`, comer solo y los efectos (`active`) también. `load` regala un Mk I a equipos anteriores (31 ranuras) con algo fuera del cinturón básico.
- `ExoFrameItem` (tier, capacidad; NBT `Energy`; capacidad FE en el stack que solo recibe → lo carga el `ChargerBlockEntity`), `ExoModuleItem` (puerto), `ExoEvents` (Servos: `BreakSpeed` en cliente y servidor con el equipo sincronizado, `BreakEvent` gasta FE).
- `ExoClass` (enum Tirador/Combatiente/Ingeniero, tablas de bonos por tier; `tier(p)` = bonos en marcha con batería y sin EMP; multiplicadores `reloadFactor`/`recoilFactor`/`spreadFactor`/`heavyFactor` usados por `LongGunItem` (temporizador + `LoadTotal` para la animación), `KineticPistolItem`, `PistolInputHandler` y `HeavyGunItem`; `TacticalGear.drain` aplica el ahorro del Ingeniero). Puertos de clase `TacticalGear.CLASS_PORTS` (ARMS, CLASS_2, CLASS_3; `SIZE` 35; `fits` comprueba clase y repetidos; `hasModule(p, item)`; estado temporal de habilidades en campos no guardados del equipo; `charge`). `ExoModuleEvents`: módulos (servidor; Garras en los dos lados), teclas V/B por `ExoAbilityPacket`, `ScanResultPacket`/`StealthStatePacket` al cliente. Cliente: `ExoModuleClient` (teclas, no correr recargando, Computadora de Tiro, marcas del escáner con `ExoRenderTypes.XRAY_LINES` sin profundidad, barras del Bioescáner en `RenderLivingEvent.Post`, indicador de sigilo). `ExoClassEvents`: atributos transitorios cada 10 ticks en el servidor (`apply`), daño de golpes/flechas (`LivingHurtEvent`), arco que tensa antes (`LivingEntityUseItemEvent.Tick`, determinista en los dos lados), picado del Ingeniero.
- `BioScan` (Bioescáner): el servidor lee actitud (`Mood`), objetivo, golpe, hambre y efectos de lo que hay a 20 bloques y manda `BioScanPacket` solo a quien lo lleva encendido; `client/BioScanClient` dibuja las barras y la ficha. `TacticalGear.scanPartners` = ver a otros jugadores (tecla K, `BioPartnersPacket`).
- `menu/TacticalMenu` (`gear()`, `mayPlace` con `unlocked`) + `client/TacticalScreen` (barra de batería, candados, interruptor del puerto de brazos). Textura retocada con `tools/exo_gui_gen.py`.

### Partículas (`particle/ModParticles`, `client/KineticParticle`)
- Tres tipos con brillo propio; texturas en `textures/particle/`, definiciones en `assets/tecnocinetico/particles/`.

### Sonidos (`sound/ModSounds`)
- `SoundEvent`s propios declarados en `assets/tecnocinetico/sounds.json` (con subtítulos). Archivos en `sounds/swarm_body/`, generados por `tools/sound_gen.py`. Pistola: disparo (atenuación 48 bloques), impacto (en el punto de impacto), acierto (solo el tirador), clic en vacío, cargador fuera/dentro y corredera (sincronizados con la animación de recarga).

### Entidad (`entity/`)
- Remodelación visual: `client/RemodeledMobLayers` se genera con `tools/remodel_mobs.py` a partir de `mob_remodel_rigs.py` y `mob_humanoid_rigs.py`. Los modelos pequeños delegan sus animaciones en `RemodeledMobModel`; las rodillas y poses de rotura/aturdimiento de la Araña mantienen sus anclajes originales. El Nodo tiene `HiveNodeModel` propio, ya no reutiliza una avispa gigante. `CorruptedSpiderModel` cubre arañas normales y de cueva; `RemodeledCreeperModel` conserva la animación y destello del renderer vanilla. `CorruptedHumanModel` y `SurvivorModel` conservan el esqueleto humanoide para armas y armaduras y muestran accesorios por variante/oficio. Atlas nuevos en `textures/entity/remodel/`, todos de 128×128. Las crías heredan el Cuerpo de Enjambre remodelado. `auditMobModels` construye los modelos reales sin abrir el cliente y comprueba sus enlaces, atlas y seis rodillas.
- `SentryTurretEntity` (+ `client/SentryTurretModel`, `SentryTurretRenderer`): torreta anclada que carga y dispara un rayo esquivable.
- `DroneEntity` (+ `client/DroneModel`, `DroneRenderer`): dron volador del Núcleo; patrulla alrededor de `Home`, escanea, alarma en grupo, ráfagas con carga de aviso. Modo sincronizado (0 patrulla, 1 ataque, 2 carga) para el brillo.
- **Alianza Araña de Asedio–drones**: ambas entidades se reconocen con `isAlliedTo`, rechazan elegirse como objetivo y bloquean el daño atribuido a la otra (incluidos misiles). `CoreShots` ignora aliados al buscar impactos y los misiles no colisionan con aliados de su propietario. No depende de equipos de scoreboard ni de quién invocó al dron.
- `AnchorEntity` (+ `client/AnchorModel`, `AnchorRenderer`): trípode antiaéreo; aplica el efecto `effect/InertiaAnchorEffect` (registro `effect/ModEffects`), cuyo tirón del jugador hace `client/GearClient`.
- `entity/corrupted/`: `CorruptionSpawns` (sustituye zombis/esqueletos/arañas en el Overworld al inicializarse la aparición), `CorruptedEntity`, `CorruptedGunnerEntity` (+ `GunnerAttackGoal`), `CorruptedSpiderEntity`; cliente `CorruptedHumanModel/Renderer`, `CorruptedSpiderRenderer`. Los disparos usan `entity/custom/CoreShots`.
- `swarm/`: Avispas del Enjambre (`SwarmWaspEntity`, `WaspRole`), `HiveNodeEntity` y `HiveMind` (la mente colmena que decide estados, turnos de ataque, refuerzos y adaptación). Render: `client/SwarmWaspModel`, `SwarmWaspRenderer`, `HiveNodeRenderer`. Colmena: `worldgen/structure/SwarmHive*`.
- `SurvivorEntity` (+ `SurvivorTrades`, `client/SurvivorRenderer`): NPC comerciante de los asentamientos; oficios, ofertas con Chatarra, reposición diaria, casa en NBT.
- `SwarmBodyEntity` (IA + `KineticLeapGoal`), `SwarmBodyModel` (modelo en código, animaciones), `SwarmBodyRenderer` (+ capa luminosa `EyesLayer`).

### Mundo / Overworld (`worldgen/`, `datagen/`)
- Bloques del mundo en `block/ModWorldBlocks`; `block/custom/PileBlock` = montones de 1-4 trozos (escombros, chatarra), anegables. Features del terreno: código en `worldgen/feature/` (CraterFeature, RuinWallFeature, DeadTreeFeature) y JSON generados por `tools/world_features_gen.py`.
- `ModBiomes`: 19 biomas (claves, `bootstrap` para datagen y `VANILLA_TO_MOD`, el mapa bioma vanilla → bioma del mod). Cada bioma copia clima, generación y animales de su equivalente vanilla y cambia cielo/niebla/agua/hierba/partículas.
- `RemappedBiomeSource` (tipo `tecnocinetico:remapped`, registrado en `ModWorldgen`): envuelve la fuente multi-ruido vanilla y sustituye cada bioma → mismo relieve vanilla, biomas nuevos.
- `ModSurfaceRules`: reglas propias (parches de asfalto, ceniza, arena vitrificada, escombros...) + las reglas vanilla con sus condiciones de bioma traducidas (serializa a JSON, cambia `biome_is`, vuelve a leer).
- `ModWorldgen`: ajustes de ruido `tecnocinetico:overworld|large_biomes|amplified` (vanilla + nuestras superficies).
- Tipos de mundo propios (no se tocan los vanilla, por compatibilidad con otros mods de terreno): `data/tecnocinetico/worldgen/world_preset/post_apocalyptic{,_large_biomes,_amplified}.json`, listados en la pantalla de crear mundo por `data/minecraft/tags/worldgen/world_preset/normal.json`. Servidor dedicado: `level-type=tecnocinetico:post_apocalyptic` en `server.properties`.
- `datagen/ModDataGenerators`: `gradlew runData` escribe biomas, ruido y etiquetas de biomas en `src/generated/resources` (**se sube a git**; volver a ejecutarlo tras tocar `worldgen/`).
- Etiquetas: todos en `#minecraft:is_overworld` (minerales del mod/Create, Cuerpo de Enjambre, fortalezas), minas abandonadas, y algunas de comportamiento. **No** se añaden a `is_forest`, `is_ocean`, etc. a propósito: esas etiquetas activan estructuras vanilla (naufragios, templos, portales en ruinas...).

### Estructuras (`worldgen/structure/`)
- `ModStructures`: tipos de estructura y de pieza. `RuinedBuildingStructure` (busca terreno llano y seco) + `RuinedBuildingPiece` (construye el edificio por código; aleatorios por posición para que todos los chunks coincidan). `FactoryStructure` + `FactoryPiece` (fábrica abandonada). `SettlementStructure` + `SettlementPiece` (asentamiento; alturas del terreno guardadas por columna). Datos por `tools/world_structures_gen.py`.

- `AiInstallationStructure` + `AiInstallationPiece`: búnker + escalera + complejo subterráneo 3x3 con cámara del Núcleo.

### Equipo Táctico (`gear/`, `menu/TacticalMenu`, `client/TacticalScreen`, `GearTabs`, `GearClient`)
- `TacticalGear` (capacidad: ranuras 0-5 munición, 6-14 comida, 15 cara, 16 espalda, 17 pies; migra el formato viejo de 10), `GadgetItem`, `JetpackItem` (niveles), `RechargeItem`, `GearRecipes` (recarga y mejora en la mesa), `client/GearLayer` + `WornGearModel` (gadgets puestos), `GearEvents` (adjuntar, morir, comer solo, visor, propulsor, jetpack, sincronizar). Paquetes `OpenGearPacket`, `ToggleVisorPacket`, `JetpackPacket`, `SyncGearPacket`. Teclas J (equipo) y N (visor).

### Tier 1 (`item/armor/`, `item/weapon/`)
- `ScrapArmorItem` (material propio + bono de set), `MacheteItem` (tier propio), `LongGunItem` (escopeta y rifle con `Stats`; NBT `Ammo`, `Loading`, `LoadTimer`) + `client/LongGunClientExtensions`.

### Tier 2 (`item/armor/Tier2ArmorItem`, `Tier2ArmorEvents`)
- Armaduras INERCITA / TACTICAL / EXO (enum `Kind` con su material). Bonos de set en `Tier2ArmorEvents` (daño, velocidad, carga del exoesqueleto en `getPersistentData`). Retroceso táctico: `Tier2ArmorItem.recoilMultiplier` (cliente).
- `client/Armor3DModels`: cada cubo del JSON puede llevar `at` + `rot` (giro), `glow` (se dibuja a plena luz, `GlowingArmor`) y `back` (se esconde con mochila de exoesqueleto o gadget de espalda, `fitBack`).
- `LongGunItem.Action` (BREAK, BOLT, PUMP, SEMI, AUTO). Recetas de prensa con `powered` en `block/entity/PressRecipes`.

### Tier 3 (`item/weapon/`, `block/entity/AssemblerRecipes`)
- `RailRifleItem`, `GrenadeLauncherItem` (+ `entity/custom/KineticGrenadeEntity`), `PulseCannonItem`: heredan de `LongGunItem` y cambian `shoot`/`boxRefill`. Disparo cargado: `PistolInputHandler.railCharge` → `ModNetwork.FireChargedPacket`.
- Ensamblador de Armas: `WeaponAssemblerBlock`/`BlockEntity`/`Menu`/`Screen` (energía sincronizada /10), recetas `AssemblerRecipes`, JEI `AssemblerRecipeCategory`.

### Jefes (`entity/boss/`)
- `SiegeSpiderEntity` (fases, barra de jefe, ataques en `SiegeAttackGoal`) + `block/custom/CoreConsoleBlock`/`CoreBarrierBlock` y `block/entity/CoreConsoleBlockEntity` (despierta al jefe, sella/abre la arena). La arena la construye `AiInstallationPiece.arena`.

### Nave (`entity/ship/`)
- `CoreFighterEntity` (dos plazas: el primer pasajero pilota, el segundo es `gunner()` y lleva los misiles, ver `control`/`hasMissiles`; vuelo en el cliente del piloto; armas, daño y salto en el servidor), `ShipMissileEntity`, `ShipJump` (destino seguro + `ITeleporter`). Cliente: `ClientShipHandler` (entradas, HUD, FOV, destello, motor), `ShipJumpScreen`, `entity/client/CoreFighterModel/Renderer`. Tecla J (= Equipo Táctico) abre el salto si vas en la nave.

### Munición (`item/custom/`)
- `MagazineItem` (Cargador 6 / Ampliado 10; NBT `Rounds`, `Guided`), `MagazineLoadingRecipe` (receta especial registrada en `item/ModRecipes`), `GuidedRoundItem`. La pistola guarda `Mag`, `Ammo`, `GuidedAmmo` y durante la recarga `PendingMag`. R con un cargador en la mano → `FillMagazinePacket`.

### Comandos (`command/`) y pruebas (`gametest/`)
- `TpBiomeCommand`: `/tpbioma <bioma>`.
- `WorldgenGameTests`: GameTest que genera las estructuras y vuelca sus bloques (ver `docs/HERRAMIENTAS.md`, render_dump).

### Compatibilidad (`compat/jei/`)
- `TecnocineticoJeiPlugin` (categoría de la prensa, información de módulos/banco, oculta la fuente creativa) y `PressRecipeCategory`. JEI es dependencia solo de compilación/desarrollo; el mod funciona sin él.
- Botón **"+"** (pasar la receta): `registerRecipeTransferHandlers` registra el manejador básico de JEI para las 6 máquinas eléctricas (`MachineMenu`, uno por `MenuType`), la Prensa Automática y el Ensamblador de Armas. Envuelto en `itemsOnly`, que quita de la receta las entradas que no son objetos (los tanques del laboratorio) para que cuadren con los huecos. Las entradas se pasan en el orden en que la categoría las añade: **ese orden debe coincidir con el de los huecos de la máquina**. En servidor dedicado, JEI tiene que estar también en el servidor para que funcione.

### Reglas de partida (`rules/`)
- `FriendlyFire`: configuración de SERVIDOR (`<mundo>/serverconfig/tecnocinetico-server.toml`, `friendlyFire`, por defecto false). Si está apagado, cancela `LivingAttackEvent` cuando un jugador (o su proyectil/explosión) ataca a OTRO jugador; las armas de área del mod (lanzallamas, cuchilla, cañón de pulso, rifle de riel) además se saltan a los compañeros para no quemarlos ni empujarlos. `client/LanFriendlyFireOption` añade el botón a la pantalla "Abrir en LAN" y lo aplica solo si el mundo se abre de verdad. GameTest `RulesGameTests` (lote "reglas").

## Datos (`src/main/resources/data`)
- `tecnocinetico/recipes/` — recetas de crafteo (martillo, pistola, prensas, banco, módulos, bloques).
- `tecnocinetico/loot_tables/` — bloques y Cuerpo de Enjambre. (La fuente creativa usa `noLootTable`.)
- `tecnocinetico/worldgen/` + `forge/biome_modifier/` — minerales y aparición del Cuerpo de Enjambre.
- `minecraft/tags/blocks/` — herramienta/nivel para picar. `forge/tags/{blocks,items}/ores.json` — minerales del mod.

## Dependencias (`build.gradle`, versiones en `gradle.properties`)
- JEI 15.74.0.234 (compileOnly API + runtimeOnly).
- Solo desarrollo (runtimeOnly): Create 6.0.8-291 (slim), Ponder 1.0.91, Flywheel 1.0.6-beta-266, Registrate MC1.20-1.3.3, mixinextras-forge 0.4.1, Create Crafts & Additions forge-1.20.1-1.3.3.
- El código **no compila contra Create**: solo usa Forge Energy. Si en el futuro se necesita la API de Create, cambiar a `implementation` y declarar la dependencia en `mods.toml`.

## Máquinas eléctricas (`machine/`)
- `MachineKind`: cada máquina (id, posiciones de huecos y flecha, capacidad FE). Debe coincidir con `tools/machine_gui_gen.py`.
- `ElectricMachineBlockEntity`: base (batería `Battery` que solo recibe, inventario entradas+salidas con vistas por cara, `advance(ticks, FE/tick)`, `fits`/`output`, datos de interfaz con energía /10). Subclases: `RefinerBlockEntity`, `ChargerBlockEntity`, `AmmoFabricatorBlockEntity`, `ReactionChamberBlockEntity` (frecuencia/intensidad/estabilidad como datos extra, botones por `MachineMenu.clickMenuButton` -> `onButton`; pantalla propia `client/ReactionChamberScreen`).
- `ElectricMachineBlock` (FACING + POWERED, abre `MachineMenu`), `MachineBlockEntities` (registro), `MachineRecipes` (refinado y fabricación en código).
- `menu/MachineMenu` + `client/MachineScreen`: comunes; `ModMenus.machine(kind)` da el MenuType de cada una.
- Para añadir una máquina: valor en `MachineKind`, subclase de la entidad, tipo en `MachineBlockEntities`, bloque en `ModBlocks`, entrada en `machine_gui_gen.py` y `metals_gen.py` (`MACHINES`, frente).
- `ChemicalLabBlockEntity`: dos `FluidTank` y una vista `IFluidHandler` para tuberías/cubos (llenar = entrada, vaciar = salida); `ElectricMachineBlock.use` deriva los cubos a `useContainer`. Pantalla `client/ChemicalLabScreen` (líquidos por id de registro en los datos extra).
- Líquidos: `fluid/ModFluids` (`FluidSet` registra tipo, fuente, flujo, bloque y cubo; los bloques y cubos entran en los registros de `ModBlocks`/`ModItems`).
- `FissionReactorBlockEntity`: genera con `Battery.produce`, expone una vista de energía solo de salida y empuja a los vecinos; tanque de refrigeración; `FluidMachine` (cubos). Pantalla `client/FissionReactorScreen`.
- `fluid/UniversalCellItem`: Celda Universal de Fluidos (1 cubo de cualquier líquido, modelo forge:fluid_container).
- `structure/`: estructuras grandes que se despliegan desde un kit (`MultiblockTemplate`, `StructureKitItem`, `StructurePartBlock(Entity)`, `MultiblockMachineBlock`, `Structures`). El núcleo es una máquina eléctrica normal; las piezas le pasan todo. Renderizadores: `client/IndustrialAssemblerRenderer`, `client/FissionReactorRenderer` (modelos extra registrados en `ModelEvent.RegisterAdditional`).


## Nether, primera entrega
- `nether/NetherMobEvents`: suscriptor Forge para mejorar enemigos vanilla exclusivamente en el Nether. Guarda atributos/arma originales en NBT, evita acumular mejoras al cargar y los restaura al salir de la dimensión. Memorias de ira para piglins aun con oro; rifle con ráfagas; bolas del ghast, abanico del blaze y avance del esqueleto wither. No registra contenido nuevo ni cambia generadores o equipo.
- `gametest/NetherMobGameTests`: prueba las mejoras, la hostilidad con oro, persistencia/restauración, potencia de proyectiles, abanico y avance, respetando creativo.
- El resto del Nether queda en una rama local de trabajo para entregarlo por partes; ver `docs/PLAN_NETHER.md`. No mezclarla entera ni duplicar los suscriptores de combate.

## Nether (`nether/`, por etapas — ver `PLAN_NETHER.md`)
- `NetherMobEvents`: mejoras de los mobs vanilla solo dentro del Nether (se restauran al salir) y ácaros al excavar. Métodos públicos `join`, `enemyTick`, `isMiteNest`, `disturbMites` (los usan las pruebas).
- `NetherEntities` + `InfernalEntity`: Ácaro de Escoria y Centinela de Ceniza (una clase; el tipo decide el comportamiento; preparada para los dos jefes). Cliente: `entity/client/InfernalModel` (arte de Codex) e `InfernalRenderer`.
- `entity/client/NetherRemodelRenderers`: renderizadores vanilla sustituidos (piglin, bruto, zombificado, ghast, blaze, esqueleto wither); modelo/textura/brillo remodelados solo en el Nether. Geometría en `NetherRemodelLayers` (generada por Codex).

### Overworld arrasado (2026-11-12)
- `worldgen/feature/RoadFeature` (calles de la ciudad y autopistas, cuadrícula fija por semilla, una vez por chunk), `StreetPropFeature` (farolas y postes, `block/custom/StreetPropBlocks`). Reparto en `tools/world_features_gen.py`; vegetación vanilla quitada con `forge:remove_features`.
- Nether industrial: `worldgen/InfernalBiomes` + `InfernalBiomeSource` (en los world presets Postapocalíptico), `worldgen/feature/InfernalDepositFeature`, `worldgen/structure/InfernalSiteStructure/Piece` (site 2 depósito, 3 puesto de vigilancia; 0-1 reservados a los jefes).

- **Peligros del Nether** (parte 4): `nether/NetherHazards` (calor y ceniza por jugador en sus datos persistentes, efectos, daño `overheat`/`ash_lungs`, Botas de Anclaje), `nether/ClientHazardData` + `client/HazardHud` (barras), `ModNetwork.HazardPacket`. Gadgets en `ModItems` (THERMAL_COOLER, ASH_FILTER, ANCHOR_BOOTS y sus recargas); armadura `Tier2ArmorItem.Kind.REFINED_PIROXITE` (`hasPiroxiteSet`). Recompensas de enemigos mejorados en `NetherMobEvents.drops/experience`.
- **Fundidor del Abismo** (Nether parte 5): `nether/AbyssFoundryEntity` (IA, ataques, botín, consola), modelo/renderizador `entity/client/AbyssFoundry*`, estructura en `InfernalSitePiece.foundry` (site 0), consola `CoreConsoleBlockEntity` guardián `abyss_foundry`; `gear/NetherGadgetItem` (Mk II) + `GearRecipes.NetherGadgetUpgrade`; caza `CoreFighterEntity.netherDrive/canJumpTo`, `item/custom/NetherCouplerItem`.
- **Petróleo y combustibles**: líquidos `CRUDE_OIL`, `GASOLINE`, `KINETIC_FUEL` (`ModFluids`, texturas propias con `customTextures`; `ModFluids.ALL`). Máquinas con dos tanques sobre `machine/TankMachineBlockEntity` (misma interfaz que el laboratorio, `ChemicalLabScreen`): `OilPumpBlockEntity` (explora una capa 13x13 por tick bajo ella, saca 1 bloque de petróleo cada 100 ticks y lo cambia por piedra; llena recipientes) y `RefineryBlockEntity` (250 mB petróleo -> 200 mB gasolina, brea cada 4 ciclos; hierro + 250 mB -> Depósito de Combustible). Lab: gasolina + 2 cinetrita -> combustible cinético. Bolsas de petróleo: feature `oil_pocket`/`oil_seep` (vanilla `lake`) en el Overworld.
- **Gadgets**: `TacticalGear.enabled/active/setEnabled` (encendido por ranura, NBT `Enabled`; el visor usa el de la cara), botones en `TacticalScreen.GadgetToggle` + `ModNetwork.ToggleGadgetPacket` (id 18). `gear/GadgetFuel`: tabla de combustible por gadget y repostaje automático desde el inventario (jetpack y propulsor: gasolina/cinético; refrigerador: refrigerante; filtro: cartuchos).
- **Motosierra** `item/custom/ChainsawItem`: gasolina como el taladro (tecla R vía `ReloadPistolPacket`), tala árboles naturales enteros (`tree()`: troncos conectados con hojas no persistentes; máx. 256), predicado `chainsaw_run`.
- **Jefes del Nether**: base `nether/NetherBossEntity` (contrato `attack/windup/exposed/enraged`, consola, multijugador, reinicio, `launchSlag`, `hurtArea`, `ring`); `AbyssFoundryEntity` y `SlagDevourerEntity` (+ `burrowed()`). Estructuras en `InfernalSitePiece.foundry/excavation`; consola `CoreConsoleBlockEntity` guardianes `abyss_foundry` / `slag_devourer`.

## Mundos normales
- Todo el contenido sale también sin el tipo de mundo Postapocalíptico: menas/petróleo/mobs por `#is_overworld`, Nether por `#is_nether`, End por sus biomas vanilla y las estructuras del Overworld porque sus etiquetas `has_structure/*` incluyen los biomas vanilla equivalentes (`tools/vanilla_structure_tags.py`). Lo que solo existe en el mundo Postapocalíptico es el aspecto (biomas, superficie, carreteras, árboles enfermos).

## End
- `end/EndMobEvents`: mobs vanilla del End corruptos (atributos guardados en NBT `EndCorrupted`/`EndOriginal*` y restaurados fuera del End; salto de desfase del enderman y ráfaga del shulker con el reloj de `NetherMobEvents.clock`).
- `item/armor/ArmorAbilities`: habilidad de armadura con tecla (Z): tiempos en los datos persistentes del jugador, `LivingAttackEvent` con prioridad baja, `ArmorAbilityPacket` / `ArmorAbilityStatePacket` y `client/ArmorAbilityHud`. Para otra armadura: ampliar `hasAbility` y `activate`. `gear/BlinkThrusterItem` + `DashEvents.blink`: Impulsor de Nulita (lo mueve el servidor).
- `item/armor/CapatazArmor`: armadura del Capataz (`core_*`, tier 5). `truce(mob, jugador)` decide la tregua: la usan `LivingVisibilityEvent`, `LivingChangeTargetEvent`, `util/Fighters.nearest` y `HiveMind`. Todo enemigo nuevo de la IA que busque objetivo sin `Fighters` ni `setTarget` debe preguntarle. La Toma de control usa `NetworkHack.control` (hackeo que al acabar apaga la máquina sin botín ni experiencia); vale para `#hackable` y todos los `corrupted*`. El límite por golpe va en `LivingDamageEvent`.
- `entity/client/EndRemodelRenderers` + `EndRemodelLayers` (Codex): aspecto corrupto solo en el End. `client/GlitchParticle`: partícula `data_glitch`.
- `end/EndArena` (pelea del Dragón modificado: torres rotas, despertar, ataques, botín) + `EndArenaData` (SavedData) + `EndRelayTurretEntity` (renderizador `entity/client/EndRelayTurretRenderer`). Accede a `EndDragonFight.dragonEvent/dragonKilled/dragonUUID` por el access transformer `META-INF/accesstransformer.cfg`.
- `end/EndEntities` (registro propio, atributos y reglas de aparición: solo End y a ≥ 600 bloques del centro; biomas en `forge/biome_modifier/end_spawns.json`). `DataSpecterEntity` (intangible en `PHASED`) con `DataSpecterRenderer` (translúcido; el núcleo se dibuja opaco aparte). Modelo de Codex `DataSpecterModel`.
- **Variantes fuera de su dimensión** (`entity/MobVariants`, NBT persistente `TecnoVariant` = `nether`/`end`): los huevos `item/VariantEggItem` (pestaña de Tecnocinético) marcan el mob antes de entrar al mundo; `NetherMobEvents`/`EndMobEvents` lo mejoran y le dan su comportamiento en cualquier dimensión y no lo restauran. El cliente recibe la marca con `network/MobVariantPacket` (id 22, al empezar a verlo) → `client/ClientMobVariants`, y `NetherRemodelRenderers.inNether` / `EndRemodelRenderers.inEnd` la tienen en cuenta. No usa SpawnEggItem para no quitarle el huevo al mob vanilla.
- Estructuras del End: `worldgen/structure/EndSiteStructure`/`EndSitePiece` (nodo, granja, Puerto de Lanzamiento único por `concentric_rings` count 1, con isla propia). Bloques en `end/NetworkBlocks` (rack/terminal orientables; el terminal muestra `lore.tecnocinetico.terminal.<n>.*`). `end/NavigationCoreItem` busca la etiqueta de estructura `tecnocinetico:launch_port`.
- `gear/ThrusterElytraItem` (élitros con combustible NBT `Fuel` y su receta especial `Recipe`); el empuje lo aplica el cliente (`client/ElytraThrustClient`, que también tiene la capa de las alas) y avisa con `ModNetwork.ElytraThrustPacket` (id 23); el servidor gasta, reposta y pone efectos.
- Efectos `effect/DataCorruptionEffect` y `EmpEffect`; `TacticalGear.active(Player, slot)` y `jammed()` aplican el EMP (usar siempre la versión con jugador). `network/EndQuakePacket` → `end/ClientEndData` → `client/EndClientEffects` (temblor de cámara y superposición de corrupción).

## Rendimiento
- Partículas en línea/anillo/disco/curva/abanico: usar `util/ParticleShapes` (un paquete, id 21) y NO bucles de `ServerLevel.sendParticles` (un paquete por punto y por jugador).
- `CoreFighterEntity.lockTargetCached` para el HUD; `TacticalGear.takeWornChanged` limita el paquete de gadgets visibles.
- Luz de estado (POWERED) de máquinas, prensa y ensamblador: `util/StatusLight` (cambia solo si el valor nuevo dura 10 ticks; cada cambio de estado reconstruye la sección del chunk en el cliente).
- Línea de visión en mobs propios: `getSensing().hasLineOfSight(e)` (se calcula una vez por tick y objetivo), no `hasLineOfSight(e)` (traza un rayo en cada llamada). Las torretas (centinela y repetidor) buscan objetivo con vista cada 4 ticks y entre medias reutilizan el que tienen.
- Perseguir: `util/Chase.moveTo(mob, objetivo, velocidad)` en vez de `getNavigation().moveTo(...)` en cada tick (eso busca un camino nuevo cada vez; los jefes grandes atascados costaban hasta 30 veces un zombi).
- Banco de rendimiento: `gametest/BenchmarkGameTests` (solo con la variable de entorno `TECNO_BENCH=1`: `set TECNO_BENCH=1` y `gradlew runGameTestServer`). Mide µs por tick de cada mob (16 a la vez, con un jugador cerca) y de cada máquina, muestrea la pila de los más caros y de la generación de chunks en las tres dimensiones; resultados en el log con "[Banco]".
- `RadiationEvents.exposure` mira la paleta de las secciones (`maybeHas`) antes de recorrer bloques buscando uranio.

## Reloj de Navegación y satélite (`map/`, `client/map/`)
- `map/NavigationData` (SavedData del Overworld, común a todo el servidor): satélite en órbita, marcadores (`Marker`: dueño, compartido o personal) y estructuras detectadas (`Found`, las ven todos).
- `map/SatelliteItem`: se usa por encima de Y 320 en el Overworld → `MapEvents.deploy` (logro `tecnocinetico:satellite_deployed`, con raíz `tecnocinetico:root`). `map/WristMapItem`: gadget de la ranura **WRIST** (29) del Equipo Táctico (`TacticalGear.SIZE` = 30 desde la v2: 16 de suministros, 9 de comida, 5 gadgets; `load` recoloca los formatos antiguos).
- `map/MapEvents`: sincroniza (`MapPackets.Sync`, id 24) al entrar y en cada cambio; detecta las estructuras del `MapCatalog` en los chunks cargados alrededor de quien lleva el reloj (cada 100 ticks); acciones del cliente (`MapPackets.Action`, id 25: añadir/borrar marcador, encender/apagar su rayo (`NavigationData.beamsOff`, por jugador), buscar estructura como /locate con espera) y resultado (`LocateResult`, id 26).
- Cliente: `client/map/MapExplorer` convierte los chunks cargados en colores de mapa (como un mapa vanilla; en el Nether el suelo bajo el techo), los pinta en texturas de regiones de 512x512 y los guarda en `tecnocinetico_maps/<mundo o servidor>/<dimensión>.dat`. `client/map/WristMapScreen` (tecla M o usar el reloj en la mano) y `ClientMapState`. `client/map/MarkerBeams`: rayo de faro y etiqueta de cada marcador en el mundo.

### Render: pasada brillante recortada (`client/GlowMask`, `client/GlowEyesLayer`)
Las capas brillantes de los mobs usan `GlowMask.eyes(tex)` en vez de `RenderType.eyes(tex)` (registra la textura) y `GlowMask.render(model, type, pose, buffers, r, g, b, a)` en vez de `model.renderToBuffer(...)`, o `GlowEyesLayer`. Calcula una vez por modelo y textura qué piezas tienen brillo (UV de sus cubos sobre la textura) y dibuja solo esas. **Un renderizador nuevo con brillo debe usarlo** (si no, redibuja el modelo entero).

### Render: detalle por distancia (`client/ModelLod`)
Automático para cualquier mob cuyo modelo tenga 40 cubos o más: en `RenderLivingEvent.Pre` cambia `ModelPart.cubes` de cada pieza por la lista sin los cubos que medirían menos de 2 px en pantalla, y en `Post` la restaura. Quien lea los cubos de un modelo fuera del render debe usar `ModelLod.fullCubes(part)`. `ModelLod.enabled` se apaga solo para medir (`/medirfps <s> sin_detalle_distancia`).

## Guía de progresión (`client/guide/`, `tools/guide_gen.py`)
- Fuente única: `tools/guide_gen.py` (etapas, pasos, criterios y textos). Genera `advancements/guide/*.json`, `assets/tecnocinetico/guide/steps.json` y los textos.
- `GuideData`: lee `steps.json` y el progreso de los logros del cliente (`ClientAdvancements.progress`, público por access transformer). `ObjectivesScreen`: la terminal (tecla O, pestaña "Objetivos" de `GearTabs`). JEI: `JeiBridge.addGuideInfo` (páginas de información) y `showRecipes` (solo se llama si JEI está cargado).
- El paso del satélite es `impossible`: lo concede `MapEvents.deploy`.


- `compat/CreateDataPack`: paquete de datos obligatorio por encima de los mods (`resources/datapacks/create_overrides`). Para sustituir una receta de Create hay que ponerla ahí; en `data/create` del mod gana la de Create.

- `rules/BossChests`: cofres de jefe cerrados hasta que su `CoreConsoleBlockEntity` está vencida. Otro sitio con jefe: añadir su tabla y su guardián a `GUARDIANS`.

## La Draga (jefe acuático)
- `entity/boss/DredgerEntity` extiende `NetherBossEntity` (consola `dredger` en `CoreConsoleBlockEntity`, barra, reinicio, botín por jugadores). `DredgerPose` = poses de los brazos en matemáticas puras, compartidas por servidor, modelo y vista previa. `DredgerPart` = zonas de golpe (brazo 0-5 o casco -1); los filtros `instanceof LivingEntity` de armas nuevas deben aceptar también `DredgerPart`. `DredgerScrapEntity` = chatarra. Renderers en `entity/client/Dredger*`.
- Garra de la Draga: `item/weapon/DredgerClawItem` (agarrar, escudo con `LivingAttackEvent` y lanzar; estado en el NBT del objeto, movido por `inventoryTick`), `client/fp/DredgerClawFp`.
- Premios: `gear/OxygenTankItem` (aire con `LivingBreatheEvent`, gasto y llenado en `GearEvents.serverTick`; se dibuja en `GearLayer` con `OxygenTankModel`: botellas en el torso y boquilla en la cabeza) y el módulo `WeaponModule.HARPOON_REEL` (`HarpoonEntity.reelIn` arrastra en el servidor; `HarpoonRenderer` dibuja el cable; el tambor gira en `HarpoonGunFp`).
- Escopeta de Gravedad: `item/weapon/GravityShotgunItem` (cono, quién vuela, jefes), `effect/InertiaAnchorEffect.smashOnLanding` (golpe al tocar el suelo), `client/GravityRingParticle`, `client/fp/GravityShotgunFp`.
- Rifle de Antimateria: `item/weapon/AntimatterRifleItem`, daño `WeaponDamage.ANTIMATTER` (etiquetas `bypasses_armor` y `bypasses_enchantments`), `client/AntimatterParticle`, `client/fp/AntimatterRifleFp`.
- Rifle de Singularidad: `item/weapon/SingularityRifleItem` (`tryFire` mira antes si hay una esfera suya en vuelo y la abre), `entity/custom/SingularityEntity` (estados vuelo, abierta e implosión; `boss(...)` dice quién es inmune: **un jefe nuevo que no herede de las clases base hay que añadirlo ahí**), `client/SingularityRenderer` (esfera, anillos y estelas dibujados, sin partículas), `client/fp/SingularityRifleFp`.
- Lanzamisiles Pesado: `item/weapon/HeavyLauncherItem` (`aim(...)` decide a dónde cae y por qué no se puede; lo usan cliente y servidor), `entity/custom/NuclearStrikeEntity` (estados armando, en camino, explosión; otra entidad aparte es el misil que sube; no se guarda con el mundo), `client/NuclearStrikeRenderer` (marca, misil, hongo) y `client/NuclearClient` (destello, temblor, humo). La radiación entra por `RadiationEvents.exposure`. Las armas de carga (`Action.CHARGE`) definen `fullCharge`, `minCharge`, `chargeStarted`, `chargeCancelled` y `chargeText` en `LongGunItem`.
- Emisor de Vacío: `item/weapon/VoidEmitterItem` (`aiming` decide dónde sale: alrededor o donde mira), `entity/custom/VoidBubbleEntity` (congela proyectiles, hace flotar; `CoreShots` llama a `stop` para las balas instantáneas: **un disparo instantáneo nuevo de un mob debe llamarlo también**), `client/VoidBubbleRenderer`, `client/fp/VoidEmitterFp`. "No puede atacar" es `DredgerClawItem.pin`; jefe o máquina anclada, `GravityShotgunItem.unmovable`.

## El Supresor (el último Warden)
- `entity/boss/SuppressorEntity` extiende `NetherBossEntity`. Con el huevo fija su arena donde aparece; la mina deberá llamar a `setAnchorSpots` antes del primer tick. La animación del cliente (apertura, peso del ataque, taladro, caída) está al final de la clase.
- `entity/boss/ContainmentAnchorEntity`: no se guarda con el mundo; el jefe recuerda los sitios y las repone. `entity/boss/SuppressorPose` (duración, tick del golpe y poses) está **generado**: se cambia en `tools/suppressor_rig.py`.

## Mina de Contención
- `worldgen/structure/ContainmentMineStructure` y `ContainmentMinePiece` (la obra). `entity/boss/ContainmentRig` tiene el plano de la maquinaria (lo usan la pieza y la pelea) y la mueve durante el combate; lo crea el jefe en su primer tick a partir de la consola y no se guarda.
- `CraneLoadEntity` es la carga durante la pelea (fuera son bloques); servidor y cliente calculan su altura con el mismo reloj. `CranePanelBlock`, `ContainmentConduitBlock` y `ContainmentHatchBlock`: sin objeto.
- `CoreConsoleBlockEntity.restLeft()`: solo el Supresor vuelve (`RESPAWN_TICKS`).

## Maniquí de Práctica
- `entity/custom/PracticeDummyEntity` (solo creativo, `PracticeDummyItem`, `PracticeDummyRenderer`): inmortal y clavado en el sitio. Mide el daño en `LivingHurtEvent` (sin armadura) y `LivingDamageEvent` (final, que cancela).
- `util/Fighters`: **quién cuenta como jugador** (los de supervivencia y el maniquí). Un jefe o máquina que busque objetivo o se reinicie por falta de jugadores debe usar `Fighters.nearest/anyone/count`, no `getNearestPlayer` ni `players()`. A los enemigos con metas de vanilla los llama el propio maniquí (`callEnemies`).

## Árbol del exoesqueleto (Combatiente)
- `gear/ExoTree`: mejoras, costes, compra (`buy`, solo servidor) y conversión de marcos antiguos; todo en el NBT del marco. `usesTree(frame)` dice si ese marco va por árbol.
- `gear/ExoMeleeEvents`: daño, Racha, Perforación, curación y las tres activas (estado en `TacticalGear`, no se guarda). `ExoClassEvents.apply` pone los atributos.
- `menu/ExoWorkshopMenu` usa la ranura real del marco puesto; los botones llegan por `clickMenuButton`. `client/ExoAbilityHud` dibuja el indicador (paquete `ExoAbilityStatePacket`).
- La capacidad, los bolsillos y el aspecto dependen de la pila: usa `ExoFrameItem.capacity/pockets/lookTier(stack)`, no `tier()`.

- **Tirador**: `gear/ExoShooterEvents` (daño de disparos, munición gratis, cadencia y activas); las armas le preguntan con `freeShot`, `cooldown` y `spread`. Para añadir otra clase al árbol: 12 `Node` y 3 `Active` nuevos, `ExoTree.TREES`, `ExoTree.set` y sus costes, textos e iconos.

- **Pionero**: `gear/ExoPioneerEvents` (Prospección, Túnel, Escáner y Sigilo). Las tres clases van por árbol; `CLASS_PORTS` solo existe para devolver módulos de partidas antiguas.
