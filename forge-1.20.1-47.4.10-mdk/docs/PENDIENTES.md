# Pendientes, ideas y limitaciones

## Por verificar con el usuario
- Prensa Automática alimentada por un **alternador real de Create Crafts & Additions** (solo se probó con la Fuente de Energía Creativa / sin pruebas a fondo).
- Ajustes de equilibrio de habilidades (XP por acción) tras jugar un rato.

## Ideas propuestas (el usuario elige el orden)
- **Encargos del Consejo** de los Bastiones (aprobado 2026-12-19, segunda parte de los Bastiones).
- **Arena final y tres finales por reputación**, con el caso multijugador de rangos mezclados (ver DISENO).
- **Más armas realistas** (p. ej. rifle cinético) con sus propios módulos en el banco.
- Más habilidades (el sistema está preparado: ver `Skill.java`).
- Materiales del lore aún no implementados: Radionita, Crioprisma (¿para las dimensiones nuevas de los tiers 4-5?); Núcleo Directriz (jefe final).
- Tiers 4 y 5: 3 dimensiones nuevas (por diseñar).

## Limitaciones conocidas / deuda técnica
- ~~**Equilibrio del mundo**~~ HECHO 2026-11-14 (inercita 4 vetas de 6; cinetrita 8 de 8). Antes: la Inercita (nivel diamante) aparece en 9 vetas de 7 por chunk → más común que el diamante. Cinetrita: 14 vetas de 9. Revisar `worldgen/placed_feature`.
- ~~**Receta de Aleación Industrial**~~ HECHO 2026-11-14 (6 hierro + 2 inercita + 1 cinetrita). Antes: usa 8 hierro + cinetrita, pero el lore dice que el hierro "se deformaba" con la cinetrita → quizá debería llevar Inercita.
- La Prensa Automática no sincroniza su inventario con el cliente fuera del menú (no hace falta salvo que se añada un renderizador de los objetos).
- Las bonificaciones de la pistola no se recalculan si se cambia de módulos durante una recarga (la recarga en curso termina con su duración original).
- `run/` contiene mundos de prueba con objetos que ya no existen (objetos "Vista 1-5"): el aviso de "registros no identificados" al cargarlos es inofensivo.
- Si se añade un 5.º módulo, `pistol_gen.py` generaría 160 modelos (2^5 × 5). Valorar un modelo dinámico (BakedModel propio) si crecen.

- Ajustar en el juego la posición en primera persona de la escopeta y el rifle si hace falta (`LongGunClientExtensions`).

- Drones: ya patrullan las antenas repetidoras. Ajustar su dificultad en el juego si hace falta (los valores actuales están en `DroneEntity`).

- **Nuevas estructuras del Overworld**: probar la integración con el terreno y la frecuencia de antenas, centros de datos, búnkeres, laboratorios y ciudades sumergidas en chunks nuevos. Autopistas/vías continuas y torres caídas siguen siendo una fase de infraestructura posterior.
- **Tres jefes del Overworld**: dificultad Araña < Vigía < Matriarca; probar en grupo los nuevos valores, condensadores traseros del Vigía y Matriarca sin debilidad (ya no existe la exposición automática de 24 ticks). Modelos rediseñados y previsualizados; comprobar articulaciones y contraste en el juego. Usan sonidos propios ya existentes del mod.
- Tras probarlos el usuario: la dificultad base de la Matriarca gusta; ahora tiene crías con límite de seis. Revisar en juego frecuencia/cantidad de las oleadas. Volver a probar el Vigía en supervivencia: vuelo continuo y retirada, cuatro patrones de ataque y avisos que permiten esquivarlos; ya no queda detenido a altura de espada al cargar ni dispara toda la ráfaga al mismo punto.
- ~~**Crafteo del caza**~~ HECHO 2026-11-14 (Ensamblador Industrial con las 3 piezas; una pieza por jugador). Antes: sigue pendiente. Ya están las tres piezas exclusivas garantizadas: Motor Dimensional (Araña), Propulsor Vectorial (Vigía), Núcleo de Vuelo Adaptativo (Matriarca). Diseñar su receta en el Ensamblador Industrial cuando se pida.

- Corruptos: decidir si también se sustituyen aldeanos zombi y otros mobs; sonidos propios (ahora usan los vanilla con tono más grave).

- Tier 2: módulos propios del subfusil; animación de bombeo de la corredera en primera persona; probar el equilibrio (daño del subfusil, freno de la inercita, carga del exoesqueleto).


- Caza del Núcleo: receta (¿fin de juego, con piezas de las dimensiones nuevas?), probar el manejo en el juego (giro, velocidades) y en multijugador; animación de cabina/HUD más elaborada si gusta.

- Armas: probar el equilibrio de las 8 nuevas en el juego; sonidos propios (lanzallamas, minigun, arco); cañones de la minigun que giren en el modelo. Habrá tiers 4 y 5 (dimensiones nuevas).
- Indicador en pantalla del enfriamiento del Impulsor de Esquiva (`DashClient.cooldown` ya existe); verlo puesto en el personaje.

- **Nave mejorable (idea del usuario, no implementar hasta que lo pida):** se fabrica con el Motor Dimensional (botín de la Araña de Asedio); primero solo por tierra y para viajar al siguiente mundo nuevo; vencer al jefe del Nether desbloquea saltar al Nether, y al del End, al End. El Caza del Núcleo actual vuela y salta libremente: habrá que adaptarlo.

- (Pedidos de máquinas terminados: metales en recetas y prensa estilo Create hechos.) + Prensa Automática estilo Create. Detalle: **reactor generador** de FE (combustible de uranio, sobrecalentamiento), **rediseño de la Prensa Automática** estilo Create, e **integrar plomo/estaño/titanio** en recetas existentes (balas, circuitos/soldadura, armaduras y armas de tier 2-3).
- Radiación: hay traje; ¿caja de plomo para guardar uranio sin que irradie? Equilibrio de la Cámara (FE, tiempos, pérdida de estabilidad) tras probarla.
- Reactor: probar el equilibrio en el juego (600 FE/t, duración de la barra, calor). ¿Modelo 3D propio? ¿Multibloque más adelante?
- Estructuras grandes: probar en el juego (despliegue, desmontaje, brazos y barras visibles). Más recetas para el Ensamblador Industrial (nave mejorable, tier 4-5).

## De la revisión externa (2026-11-10), sin arreglar: decide el usuario
- ~~**World presets vanilla sobrescritos**~~ RESUELTO 2026-11-12 (tipo de mundo propio "Postapocalíptico"): (`data/minecraft/worldgen/world_preset/`): chocan con otros mods de worldgen (Terralith, BoP). Alternativa: TerraBlender o un preset propio.
- ~~**Licencia contradictoria**~~ RESUELTO 2026-11-12 (CC BY-NC-SA 4.0, `LICENSE.txt`):: `mod_license=All Rights Reserved` pero `LICENSE.txt` es el LGPL de Forge del MDK. Elegir una.
- ~~**README.txt / CREDITS.txt**~~ RESUELTO 2026-11-12 (`README.md` en la raíz; README/CREDITS del MDK reemplazados): del MDK: falta un README del mod.
- **Tamaño del repo** (DECIDIDO 2026-11-12: se quedan en el repo):: `texturas_originales_backup/` (21 MB) y `tools/sound_sources/` (7 MB): Git LFS o fuera del repo.
- **Prensa**: receta de fragmentación (cristal solo) es subconjunto de Transductor y Servo; con tolvas, si falta el cobre los cristales se fragmentan.

## De la revisión del 12 dic (2026-12-18), sin arreglar
- Petróleo, menas y taller también en mundos normales: **intencional** (el usuario quiere el contenido en cualquier mundo). Vigilar si `oil_pocket` deja fluido flotando en cuevas.
- El misil de la nave pierde el objetivo al recargar el chunk (vive 6 s: no compensa guardarlo).
- Mapa: `NavigationData` reenvía la lista entera de estructuras en cada hallazgo; `MapEvents.locate()` busca (radio 100) en el hilo del servidor; `MapExplorer` guarda GZIP en el hilo de render sin escritura atómica.
- `EndArena.spawnDragon/emergePoint` carga chunks de forma síncrona (posible tirón al empezar la pelea).
- GameTests frágiles: `EndStructureGameTests` (coordenadas al azar del End), `PerformanceGameTests.radiationSkipsCleanSections` (falla con uranio cerca), `WeaponPresentationGameTests` (FakePlayer con UUID nuevo).
- Probar en el juego: encasquillado de armas, Arco Voltaico, Kit de Estructura en zona protegida, reactor con otro multibloque pegado.

## Pruebas frágiles
- `endNetworkSitesGenerate` falló una vez ("Granja de Servidores incompleta", 2026-12-25) y pasó al repetir.
- ~~Arreglado 2026-11-14 (plataforma propia en `air()`)~~ `GuardianGameTests.watcherAttacks` (y probablemente otras que usan el heightmap) dependen del terreno del mundo de prueba `run/world`, que no está en git y tiene semilla al azar: en una copia nueva del repo puede fallar. Fijar `level-seed` para el servidor de pruebas o montar el suelo en la propia prueba.

## ~~Bloqueo de compilación reportado por Bryan (2026-11-11, para Claude)~~ — RESUELTO (2026-11-12)
- Resuelto: era la integración de los sonidos del taladro a medias (la sesión se cortó a mitad). Registrados en `ModSounds` y `sounds.json`; compila y pasan las pruebas.
- Nota original: `compileJava` falla en `client/DrillSounds.java:90,103,104`: usa `ModSounds.DRILL_REV`, `DRILL_IDLE` y `DRILL_LOOP`, pero no existen en `sound/ModSounds.java`. El cliente y los audios `sounds/drill/` est?n sin seguimiento: parece una integraci?n todav?a incompleta. Completar los tres registros y sus entradas en `sounds.json` apuntando a los OGG adecuados; comprobar despu?s `compileJava` y `runGameTestServer`. Codex solo diagnostic?; no modific? Java ni los sonidos. El aviso de Gradle 9 no causa este fallo.

## Pendiente de revisión del usuario en el juego (2026-11-12)
Bryan lo probará más adelante; no dar por aprobado hasta entonces.
- **Taladro de Combustión**: encuadre en primera/tercera persona, animaciones (taladrar sin golpe de brazo, vibración, giro de la broca, repostaje de 1,5 s) y **sonidos** (ralentí, taladrado, arranque, mordisco, repostaje, ahogo; volumen y si el bucle se nota).
- **Munición en paquetes y cargadores**: modelos de Codex, llenar con R, recarga de cada arma desde su cargador, revólver con 1 paquete, escopetas con paquetes abiertos, cinta y cajas de minigun/ametralladora, recetas de pólvora (mesa, Refinador, Laboratorio). Confirmar la interpretación de "francotiradores con las mismas balas y cargadores" (Rifle de Riel = Balas de Rifle + Peine; Balas de Riel obsoletas).
- **Nether parte 2**: Ácaro de Escoria, Centinela de Ceniza, mobs vanilla remodelados (solo en el Nether), todos los piglins armados.
- **Overworld arrasado (2026-11-12)**: vegetación mitad y mitad, densidad de restos y edificios, llanuras = Megaciudad Muerta, farolas y postes. Probar en un mundo NUEVO de tipo "Postapocalíptico" (o chunks nuevos). Ajustar densidades si se pasa o se queda corto.

## Overworld arrasado: lo que falta de la lista acordada (2026-11-12)
- ~~Carreteras y autopistas rotas~~ HECHO (pendiente de revisión en el juego).
- ~~Vehículos abandonados~~ ELIMINADOS (usuario, 2026-11-12: "se ven bien pero no los quiero").
- ~~Ambiente gris y ceniza~~ HECHO (pendiente de revisión).
- ~~Criaturas~~: animales vanilla se quedan (usuario); patrullas nocturnas de drones HECHO (pendiente de revisión: frecuencia y dificultad). Sin vehículos volcados ni atascos (usuario).
- Cabeza de farola tumbada (Codex: hace falta otra orientación para que la cabeza caída quede de lado).
- **Nether parte 3 (2026-11-12)**: biomas del Nether industrial, depósitos, Depósito de Refrigeración y Puesto de Vigilancia. Probar en un mundo nuevo Postapocalíptico.

- Petróleo/gadgets/motosierra (2026-11-12): pendiente de prueba del usuario. Ideas: usar el Combustible Cinético en algo propio (generador, vehículo, mejora del caza); sonido propio de la motosierra (ahora usa los del taladro y vanilla); el Depósito de Combustible conserva su receta improvisada antigua (hierro + carbón + pólvora): decidir si quitarla.

- Caza del Núcleo (2026-11-14): receta hecha. El salto al End queda bloqueado hasta que exista el jefe del End y su Acoplador del End (`CoreFighterEntity.endDrive`, NBT `EndDrive`). El acoplador del End ya se instala en el Ensamblador Industrial.
- Prueba `friendlyfire` (RulesGameTests) falló una vez sin cambios relacionados (2026-11-14) y pasó al repetir: posible carrera con la configuración del servidor (`FriendlyFire.ENABLED` recargada desde el archivo). Vigilar.
- GameTest `nightpatrols` falla (2026-12-15, dos veces seguidas): "Se acumularon 6 drones de patrulla" con tope 5. Revisar si `NightPatrols.spawnPatrol` crea drones en chunks aún no cargados (no los encuentra `getEntitiesOfClass`).
- Guía (2026-12-15): al añadir contenido nuevo, añadir su paso en `tools/guide_gen.py` y regenerar. Ideas: avisos en el HUD del siguiente objetivo, registros de datos en las estructuras que desbloqueen entradas de la terminal.
- Recetas que ya chocaban (encontradas 2026-12-18, sin arreglar): `combat_mk2_boots` = `inercita_boots` y `dash_cell` = `visor_battery` (mismo patrón e ingredientes: solo sale una de las dos).
- Módulos de armas con cinetrita (cargador ampliado, mira, cerrojo pulido, óptica...): revisar con el usuario si tienen sentido tras quitarla de las armas de fuego.
- Lore más serio: conversación pendiente con el usuario; las estructuras 2-5 de los sitios del yermo esperan a eso.

## Pelea final contra el Capataz (plan aprobado 2026-12-23, por hacer)
- **Red de nodos** (datos del servidor, compartidos en multijugador): número fijo por mundo, cada jefe guarda uno y otros sin protección (granjas, antenas, centros de datos, campos de Constructores). Destruido = para siempre. Cada tipo alimenta algo en la arena: granjas → refuerzos; centros de datos → regeneración/escudo; antenas → saltos (si queda una, escapa); su conocimiento de ti → adaptación. Terminal o mapa para ver cuántos quedan.
- **Arena-granja** (mundo final): por fases; si mueres, burla. Dificultad según nodos vivos y nº de jugadores.
- **Derrota falsa**: se levanta, guarda el inventario de cada jugador aparte (no se pierde, aguanta reinicios), medio corazón sin regeneración → **Conducto**: caídas a bolsas de agua, cintas de Create hacia trituradoras, prensas, pasillo de celdas, anillo de inercita. Fijo, sin azar, 2-3 min. Fallar: reapareces en la entrada con una caja de pertenencias solo tuya y vuelves directo al Conducto; burlas que escalan y recuerdan dónde caíste; cuenta para "tus números". Multijugador: basta con que uno llegue; los caídos reaparecen en celdas y se liberan al sellar.
- **Después**: tus números y los tres finales (encierro de compañeros incluido: cambiarles la cama por una celda).
- **Campo de Constructores** en uno de los mundos nuevos.


## Exoesqueleto (usuario, 2026-12-25) — por partes
- [x] Árbol del Combatiente y Taller de Exoesqueletos (2027-01-01). Falta que el usuario lo pruebe y ajustar números.
- [ ] **Armas cuerpo a cuerpo** del Combatiente, una a una con opciones (tabla en DISENO, "Tiers cuerpo a cuerpo"). Hechas: Pica de Varilla (aprobada) y Escudo Hidráulico (falta que el usuario lo pruebe). Siguen: Hacha de Fundición, Gancho de Cadena (3); Martillo de Inercita y Hojas de Nulita (4, cambiar `WeaponTiers.required` para que pidan el Combatiente); Martinete (5).
- [x] Árbol del Tirador y Taller de dos bloques y medio (2027-01-01). Falta que el usuario lo pruebe.
- [x] Ingeniero y Explorador unidos en el Pionero, con su árbol (2027-01-01). Falta que el usuario lo pruebe.
- [x] Parte 1: quitar habilidades; Marco Mk I (batería común 20 000 FE), cinturón básico sin marco, pantalla J; Servos de Fuerza.
- [ ] Parte 2: los gadgets actuales gastan la batería del marco (adiós a baterías/combustibles sueltos; decidir qué pasa con jetpack, refrigerador y filtro, y con las recargas que ya tienen los jugadores).
- [x] Clases, parte A (2026-12-26): marcos Mk I de Tirador, Combatiente, Explorador e Ingeniero (el Mk I antiguo) con sus bonos.
- [x] Clases, parte B (2026-12-26): Mk II y Mk III de las cuatro clases, puertos de clase, 15 módulos y el Bioescáner (ver DISENO). Falta probar el equilibrio en juego.
- [ ] ¿Cargar el marco puesto con clic derecho en el Cargador? (propuesto, sin respuesta)
- [ ] Recargador Automático para la pistola cinética (ahora solo armas largas).
- [x] Clases, parte C: exoesqueleto visible en el jugador, distinto por clase y tier (2026-12-26). También en los brazos en primera persona.
- [ ] Parte 3: Marcos Mk II y Mk III (bolsillos 12+7 / 16+9, más batería, puertos nuevos) y módulos de tier 2-3: brazos estabilizadores (retroceso/recarga), piernas amortiguadas, placas de blindaje. Exoesqueleto visible en el jugador (modelo 3D).

## Cambios del Nether (usuario, 2026-12-27) — por partes
- [x] Fundidor del Abismo: coraza al rojo y válvulas. Pendiente de que lo pruebe el usuario (daño con la coraza, duración de la grieta, recarga).
- [x] Devorador de Escoria: ciego, caza por ruido, con perforadora, pisones y placas. Pendiente de que lo pruebe el usuario.
- [x] 2 nodos de la red en el Nether (fundición y excavación principales, posición fija). Pendiente de que lo pruebe el usuario.

## La Draga (en curso)
- [x] Parte 1: jefe, ataques, modelo y pruebas.
- [x] Parte 2 (2026-12-30): Astillero Sumergido, nodo obligatorio, cofres bloqueados, campanas de buceo, mapa y guía. Pendiente de que lo pruebe el usuario (dificultad, tamaño, cámara al nadar cerca).
- [x] Parte 3 (adelantada): Tanque de Oxígeno, Carrete de Arrastre del arpón; pelea más difícil. Desde 2026-12-30 los dos se fabrican.
- [x] Parte 4: Garra de la Draga (diseño A, guantelete). Falta que el usuario la pruebe en el juego.
- **Receta del Emisor de Vacío, del Rifle de Antimateria, del Rifle de Singularidad (con la Pieza de Singularidad) y de su munición**: al hacer la dimensión del tier 4 (quitarlos entonces de la lista de excepciones de `tools/check_recipes.py` y de "Aún no se puede fabricar" en los idiomas).
- **Receta de la armadura del Capataz** (`core_*`): con la dimensión del tier 5 (quitarla entonces de la lista de excepciones de `tools/check_recipes.py`, quitar la línea `no_recipe_yet` de `Tier2ArmorItem` y darle paso en la guía). Faltan por decidir las otras dos armaduras de tier 5.
- **Receta del Lanzamisiles Pesado y del Misil Nuclear** (con uranio y piezas de jefe de las tres dimensiones): con la dimensión del tier 5 (quitarlos entonces de la lista de excepciones de `tools/check_recipes.py`).

## El Supresor (en curso, `docs/PLAN_SUPRESOR.md`)
- [x] Parte 1: modelo. [x] Parte 2: jefe y ataques (falta que el usuario lo pruebe con el huevo).
- [x] Parte 3: mina y grúa (falta que el usuario la pruebe). [ ] Parte 4: búsqueda, reloj, guía y lore (la retirada de los demás Warden ya está hecha). [ ] Parte 5: botín (el Rifle de Singularidad ya está hecho, sin receta).
- `gradlew auditMobModels` está desfasada (2026-12-31): comprueba los jefes del Overworld y luego falla en la avispa (`wing_left_front` ya no existe) y en los humanoides (`soldier_helmet`). Ponerla al día con las piezas actuales.
