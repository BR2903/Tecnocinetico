# Bitácora de trabajo

Añade una entrada al final cada vez que termines una tarea: fecha, quién (Claude/Codex), qué se hizo, cómo se verificó y qué queda pendiente.

---

## 2026-11-06 — Claude — Revisión inicial y correcciones
- Revisión completa del mod original (MDK con prensa manual, prensa automática, pistola, minerales).
- Corregido: el martillo no tenía receta (bloqueaba toda la progresión), la pistola atravesaba paredes, `en_us.json` estaba en español, la pestaña creativa ignoraba la traducción, acentos de `gradle.properties` (ahora `é`), prensa automática sin hueco de salida (ahora caras de entrada/salida para tolvas), recetas duplicadas (ahora `PressRecipes`), rotación de bloques en estructuras.
- Texturas enormes/no potencia de 2 reescaladas a 128 px (originales en `../texturas_originales_backup/`). El jar pasó de ~20 MB a ~0,4 MB.

## 2026-11-06 — Claude — Cuerpo de Enjambre
- Mob biomecánico del lore: modelo en código con animaciones, salto cinético, capa luminosa, huevo, botín, aparición en el Overworld.

## 2026-11-06 — Claude — Martillo y pistola
- Martillo = pico de hierro al 70 %, modelo 3D nuevo (le gustó al usuario).
- Pistola: cargador de 6, recarga con tecla R (paquete de red), barra de munición.
- Revisión independiente: corregidos disparos sin daño (invulnerabilidad), recarga con la pistola fuera del inventario, dos pistolas.

## 2026-11-06 — Claude — Pistola realista, animaciones y habilidades
- El usuario pidió estilo realista: pistola rehecha por piezas (`tools/pistol_gen.py`), textura con sombreado.
- Animación de recarga (fotogramas por overrides + transformación de mano) y de retroceso; postura de apuntar en 3ª persona.
- Sistema de habilidades con Manejo de Armas (menos retroceso, recarga más rápida).

## 2026-11-06 — Claude — Inventario, partículas, detalles del mod
- Inventario con el modelo 3D (el usuario rechazó iconos planos). Se probaron 5 vistas en el juego con objetos temporales; eligió **inclinada**.
- Partículas propias (haz cian, onda expansiva, chispas) + fragmento de cinetrita que se rompe + polvo del bloque.
- Detalles del mod en la pistola según su receta (compensador, acoplador, cachas de sustrato, glifo, luces, placa de inercita).
- Disparo recto sin ayuda en el arma base (vanilla añadía 0,3 de margen).

## 2026-11-06 — Claude — Módulos, JEI y Banco de Armas
- 4 módulos con efecto y aspecto visible en el arma (80 modelos generados).
- JEI añadido al entorno de desarrollo con plugin propio (categoría de la prensa).
- Instalación de módulos movida de la mesa de crafteo a un bloque nuevo: **Banco de Armas Cinético** (interfaz con esquema del arma, montar/desmontar). Revisado contra duplicaciones; corregida pérdida del arma al morir/desconectarse con el menú abierto.

## 2026-11-06 — Claude — Create + electricidad
- Decisión del usuario: complemento de **Create** con electricidad de **Create Crafts & Additions**.
- Entorno de desarrollo con Create 6.0.8, Ponder, Flywheel, Registrate, MixinExtras y Crafts & Additions 1.3.3.
- Prensa Automática pasa a consumir Forge Energy (20 000 FE, 40 FE/tick).
- **Fuente de Energía Creativa** (solo pruebas, sin receta ni drops, irrompible, oculta en JEI).

## 2026-11-06 — Claude — Interfaz de la prensa automática
- Interfaz con ranuras, flecha de progreso, barra de energía (tooltip en FE) y estado; luz de estado en el bloque (blockstate `powered`, brilla en la oscuridad).

## 2026-11-07 — Claude — Más habilidades
- Ingeniería (prensa manual: menos golpes, ahorro de martillo) y Minería Cinética (velocidad del martillo).
- Pantalla de habilidades con la tecla K.
- Minerales del mod añadidos a la etiqueta `forge:ores`.

## 2026-11-07 — Claude — Documentación para traspaso
- `AGENTS.md` + `docs/` (diseño, arquitectura, herramientas, bitácora, pendientes).
- Scripts generadores copiados de la carpeta temporal a `tools/` y verificados: reproducen exactamente las texturas actuales. `tools_gen.py` convertido en `hammer_gen.py` (el original también regeneraba la pistola antigua).
- **Estado**: compila, `runGameTestServer` y `runClient` cargan sin errores. El usuario aún no ha probado a fondo la Prensa Automática con un alternador real de Crafts & Additions.

## 2026-11-07 — Claude — Git
- Repositorio creado y subido a https://github.com/BR2903/Tecnocinetico (rama `main`). Sección "Git" añadida a `AGENTS.md` con el flujo de trabajo entre agentes.

## 2026-11-07 — Claude — IntelliJ
- Configuraciones de ejecución de IntelliJ generadas (`genIntellijRuns`). El usuario ejecuta `runClient` desde IntelliJ; los agentes no deben abrir el juego.

## 2026-11-07 — Claude — Pantalla de habilidades
- Textos que se salían del panel: panel más ancho (280 px), ajuste automático de línea (`font.split`) y altura de cada fila según su contenido; el texto de XP va a la derecha de la barra.

## 2026-11-07 — Claude — Retroceso realista de la pistola
- El arma "bajaba" al disparar: era la animación vanilla de re-equipar (`itemUsed`); se ignora `equipProcess` durante el retroceso.
- Nuevo retroceso: golpe hacia atrás + subida de la boca + giro lateral aleatorio, con curva de muelle amortiguado (`PistolClientExtensions.recoilCurve`).
- La corredera retrocede 2 ticks tras cada disparo (la propiedad `tecnocinetico:reload` devuelve 0.75 → fotograma "corredera atrás").

## 2026-11-07 — Claude — Controles de la pistola
- Clic izquierdo dispara (semiautomática, `FirePistolPacket` → `KineticPistolItem.tryFire`); con el cargador vacío recarga sola.
- Clic derecho mantenido apunta: arma al centro (`AIM_X/Y/Z` en `PistolClientExtensions`, valores aproximados: **ajustar si las miras no quedan centradas**), zoom, sin punto de mira, retroceso ×0,6.
- La pistola ya no rompe bloques ni golpea (`canAttackBlock` false + cancelación del ataque en el cliente).

## 2026-11-07 — Claude — Disparo apuntando + sonidos del Cuerpo de Enjambre
- Al apuntar, el disparo salía de la cadera: `FirePistolPacket` lleva ahora `aiming` y el servidor centra la boca del cañón.
- Sonidos propios sintetizados (`tools/sound_gen.py`) para el Cuerpo de Enjambre: ambiente (gruñido + chasquidos + zumbido del núcleo + servo), daño (metal + chillido), muerte (el núcleo se apaga), pasos, salto. Sustituyen a los de araña/gólem. El usuario debe escucharlos y decir si ajustar.

## 2026-11-07 — Claude — Mira holográfica funcional
- La Mira de Puntería Cinética era una caja maciza que tapaba la vista: ahora es un marco hueco + cristal translúcido + punto de retícula luminoso (`pistol_gen.py`: elementos `optic_*`, modelos con `render_type: translucent`).
- Al apuntar con la mira, el arma se alinea con el centro de la ventana (`AIM_Y_OPTIC`, `AIM_Z_OPTIC` en `PistolClientExtensions`; **valores estimados, ajustar si el punto no queda centrado**).
- Nota: `render_model.py` no dibuja transparencias (el cristal sale opaco en la vista previa, en el juego es translúcido).

## 2026-11-07 — Claude — Sonidos de la pistola
- Sonidos propios sintetizados (`tools/sound_gen.py`, carpeta `sounds/pistol/`): disparo ×3 (chasquido + golpe + zumbido cinético + corredera + eco), impacto con tintineo de cristal (solo si da en algo), acierto, clic en vacío, cargador fuera/dentro y corredera. Sustituyen a los vanilla (rayo, trampilla, ballesta).

## 2026-11-07 — Claude — Sonidos realistas (menos "arcade")
- El usuario encontró los sonidos muy arcade. `tools/sound_gen.py` reescrito: nada de tonos puros/barridos; todo con ruido + resonadores (modos metálicos), texturas granulares, servos con engranajes, siseos neumáticos, voces de máquina por tubo resonante (filtro peine), eco de exterior y reverberación sintética. Estilo de máquinas orgánico-mecánicas (inspiración Horizon Zero Dawn, sin copiar sonidos).
- Disparo: estallido saturado + pólvora + retumbe grave + mecanismo + eco; brillo medio ~1,8 kHz (antes ~6 kHz). Se recorta el silencio final de cada archivo.

## 2026-11-07 — Claude — Disparo sin efecto "pelota"
- El disparo sonaba a pelota que rebota: lo causaban los ecos discretos (`slap_echo`) y un retumbe grave largo. Nuevo `gunshot`: onda de choque de ~1,5 ms + fogonazo saturado + cuerpo corto + cola de reverberación continua; ~90% de la energía en los primeros 30 ms.
- Para máximo realismo se propuso al usuario usar grabaciones reales CC0 en lugar de síntesis.

## 2026-11-07 — Claude — Disparo más potente y progresión lenta
- Disparo con más pegada (sonaba a pistola de balines): fogonazo más grueso, "puñetazo" de 100-300 Hz y compresión fuerte (drive 2.6).
- Progresión **mucho más lenta** (petición del usuario: el mod debe ser difícil): curva 100n + 40n(n−1) (nivel 10 = 4.600 XP, antes 1.300) para todas las habilidades; pistola +1 por acierto y +4 por baja, **solo mobs hostiles** (`Enemy`).

## 2026-11-07 — Claude — Sonidos de la pistola con grabaciones reales
- El usuario pidió usar sonidos de Techguns: revisada su licencia (`LICENSE.txt` del repo): solo permite copiar fragmentos de código, **no** reutilizar recursos → descartado.
- Se usan grabaciones reales de OpenGameArt: disparos CZ-52 (Vincent Sevedge, **CC-BY 3.0** según el archivo de licencia del paquete), recarga (zer0_sol, CC0), clic (BMacZero, CC0). Originales en `tools/sound_sources/`, procesado con `tools/import_sounds.py`, créditos en `CREDITOS_SONIDOS.md` y `mods.toml`.
- `sound_gen.py` ya no genera disparo/recarga (solo impacto y acierto) para no pisar las grabaciones.

## 2026-11-07 — Claude — Plan del Overworld
- Plan completo en `docs/PLAN_MUNDO.md` (decisiones del usuario: reemplazar todo el Overworld, tono "reclamado por la naturaleza", sustituir aldeas/estructuras vanilla). Pendiente: empezar por la fase 1 (bloques).

## 2026-11-07 — Claude — Fase 1 del mundo: bloques
- 26 bloques + objeto Chatarra (`ModWorldBlocks`, pestaña creativa "Tecnocinético: Mundo"): hormigón/agrietado/musgoso con losa-escalera-muro, escombros (cae) y capa de escombros, asfalto/agrietado/con línea orientable, chapa y viga oxidadas, rejilla oxidada (transparente), montón de chatarra (suelta Chatarra → se funde en pepitas de hierro), bloque y capas de ceniza (no se derriten), arena y vidrio vitrificados, racimo de cinetrita (luz 6, suelta fragmentos), tronco y tablones muertos.
- Todo lo de recursos lo genera `tools/world_blocks_gen.py`. Validado: `runGameTestServer` sin errores y todas las referencias de modelos/texturas existen. Pendiente: que el usuario los vea en el juego.

## 2026-11-07 — Claude — Texturas del mundo rehechas
- Al usuario solo le gustaron los tablones: el resto (ruido píxel a píxel) se veía sucio. Reescritas en `world_blocks_gen.py` con reglas de pixel art vanilla: rampas de 4-6 tonos, grupos de píxeles, bisel de luz arriba-izquierda, formas reconocibles (paneles de encofrado con tensores, adoquines rotos, chapa ondulada, viga en I, anillos cuadrados, racimo dibujado a mano, costra vitrificada cuarteada). Las texturas vanilla se usaron solo como referencia visual (no se copian).

## 2026-11-07 — Claude — Texturas del mundo v3 (referencia: Create)
- Segunda revisión pedida por el usuario ("toma referencia de otros mods sin copiar"): se estudiaron texturas de Create (solo como referencia visual) y se rediseñaron con su lenguaje: marcos con contorno y bisel, tornillos, formas limpias, poco ruido, acentos intencionados. Hormigón y tablones se mantienen (le gustaron).

## 2026-11-07 — Claude — Hormigón agrietado con fractura real y variantes
- La grieta era demasiado uniforme: ahora fractura por desplazamiento del punto medio (borde a borde, ancha en el centro), ramas secundarias y desconchón con árido. **3 variantes** elegidas al azar por el blockstate (como la piedra vanilla), para que un muro no repita el dibujo.

## 2026-11-07 — Claude — Fase 2 del mundo: biomas y sustitución del Overworld
- 19 biomas del mod (`worldgen/ModBiomes`) que sustituyen a todos los vanilla del Overworld en los tipos de mundo Normal, Biomas grandes y Amplificado (presets sobrescritos). Relieve vanilla intacto; cada bioma cambia ambiente (cielo, niebla, agua, hierba, ceniza en el aire) y suelo (`ModSurfaceRules`).
- Técnica: fuente de biomas `tecnocinetico:remapped` (envuelve la multi-ruido vanilla) + datagen (`gradlew runData`) para biomas, ajustes de ruido y etiquetas. Estructuras vanilla desactivadas salvo minas abandonadas y fortalezas.
- Validado: compila, `runData` y `runGameTestServer` sin errores. **Solo funciona en mundos nuevos.** Pendiente: que el usuario lo pruebe en el juego.

## 2026-11-07 — Claude — Escombros y chatarra rehechos; textos en todas las variantes de español
- Al usuario no le gustaban nada `rubble` ni `scrap_pile` al verlos en el mundo. Escombros: grava de trozos de hormigón (algo de ladrillo y asfalto) con juntas finas, sin la varilla diagonal que marcaba el patrón. Montón de chatarra: fardo de chapa prensada en capas (óxido, acero, pintura vieja).
- El juego del usuario está en **es_ec**: los textos salían en inglés porque solo existía `es_es`. Nuevo `tools/sync_lang.py` copia `es_es` a es_ar/es_cl/es_ec/es_mx/es_uy/es_ve.

## 2026-11-07 — Claude — Escombros y chatarra como montones (no bloques completos)
- El usuario: "al hacerlo bloque pierde esa característica de parecer chatarra o escombro". `rubble` y `scrap_pile` ahora son `PileBlock`: montones 3D de 1-4 trozos (crecen al colocar más, como los pepinos de mar), necesitan suelo firme, pueden estar bajo el agua, sueltan tantos objetos como trozos. Modelos con trozos rotados (hormigón, ladrillo, varilla, asfalto / chapa oxidada, galvanizada, pintada, tubo, cobre) generados por `world_blocks_gen.py` (`PILE_RUBBLE`, `PILE_SCRAP`); textura = atlas de 4 zonas.
- "Capa de Escombros" → **Pedazos de Escombro**: trocitos sueltos sobre el suelo (sigue siendo alfombra).
- Ya no forman parte del suelo (reglas de superficie → grava/roca). Aparecen esparcidos como features (inicio de la fase 3): nuevo `tools/world_features_gen.py` (random_patch + biome_modifier por bioma; también en el lecho de mares y río).

## 2026-11-07 — Claude — Fase 3: detalles del terreno
- Features con código propio (`worldgen/feature/`, registradas en `ModWorldgen.FEATURES`): `crater` (cuenco con fondo y borde configurables; no se genera junto al agua), `ruin_wall` (muro roto recto o en L, vigas oxidadas, escombros al pie, enredaderas opcionales), `dead_tree` (tronco seco con ramas desnudas).
- JSON por `tools/world_features_gen.py`: cráteres vitrificados/de ceniza/chamuscados, muros de hormigón/invadidos/helados, árboles muertos, capas de ceniza, cristales de cinetrita en suelo y techo de las Cuevas de Cinetrita; un biome_modifier por bioma y paso de generación.
- Validado con `runGameTestServer` (los JSON se leen bien). La generación real la prueba el usuario en un mundo nuevo.

## 2026-11-07 — Claude — Comando /tpbioma
- `/tpbioma <bioma>` (operador): busca el bioma más cercano (hasta 6400 bloques) y teletransporta a la superficie, o a un hueco de cueva en los biomas subterráneos. Sin namespace se entiende `tecnocinetico:`; autocompleta los biomas del mod. Código: `command/TpBiomeCommand`.

## 2026-11-07 — Claude — Fase 4: edificios en ruinas + GameTest de generación
- Estructura por código (sin NBT) `ruined_building` (`worldgen/structure/`): planta rectangular, 1-6 pisos de 4 bloques, derrumbe diagonal desde una esquina intacta, ventanas rotas (alguna rejilla), forjados con agujero de derrumbe, vigas oxidadas, escombros/pedazos dentro, cofre (`chests/ruined_building`, botín escaso: chatarra, pepitas, cobre; raro: piezas y módulos). Estilos urban/overgrown (musgo, enredaderas)/frozen (nieve).
- 4 variantes (`tools/world_structures_gen.py`): Megaciudad (2-6 pisos, muy densa), urbana (Praderas, Tierras Fracturadas, Taiga de Ceniza), invadida (Ruinas Invadidas, Selva Industrial), helada (Tundra).
- **Primer GameTest** (`gametest/WorldgenGameTests`): genera de verdad las 4 variantes en el servidor de prueba (que usa el Overworld del mod) y vuelca sus bloques a `run/gametest_dump/`; `tools/render_dump.py` los dibuja en isométrico para revisar el aspecto sin abrir el juego. Ajustado el derrumbe tras verlo (era demasiado destructivo en edificios bajos).
- Importante para quien siga: en `postProcess` los aleatorios NO pueden depender del mundo (cada chunk dibuja su parte del mismo edificio); por eso `RuinedBuildingPiece` usa aleatorios por posición.

## 2026-11-07 — Claude — Asentamiento de Supervivientes
- Estructura por código `settlement` (`SettlementStructure` + `SettlementPiece`), sustituye a las aldeas. Recinto de 33x33: muralla (chapa, tablones muertos, hormigón) con postes cada 4 y puerta con faroles; torre de vigía en una esquina (escalera, plataforma, barrotes, farol); plaza con fogata y faroles; 5-7 parcelas: casas (cama, cofre, barril), taller (mesa, horno, yunque, cofre), almacén (barriles), huertos (trigo/patata/zanahoria/remolacha con canal de agua).
- Se adapta al terreno: `findGenerationPoint` guarda la altura de cada columna (desnivel ≤ 10, sin agua) y cada choza tiene plataforma con cimiento. Paso `top_layer_modification` para construirse después de los árboles y despejar los de dentro.
- Botín: `settlement_home` (comida, antorchas), `settlement_workshop` (metales, chatarra; raro: acoplador, transductor, módulos), `settlement_storage` (cosechas, troncos). Biomas: Praderas de Chatarra, Ruinas Invadidas, Taiga de Ceniza, Tundra. Los edificios en ruinas tienen zona de exclusión de 3 chunks alrededor.
- Aún sin habitantes: el NPC "Superviviente" con comercio es la siguiente tarea propuesta.

## 2026-11-07 — Claude — NPC Superviviente
- Decisión (con el usuario): crearlo desde cero en vez de depender de un mod de NPC (licencias de recursos, dependencia extra, identidad), reutilizando el comercio vanilla: `SurvivorEntity extends AbstractVillager` (interfaz de aldeano, `MerchantOffer`).
- 3 oficios (`Role`, sincronizado): Chatarrero, Armero, Granjero; ofertas en `SurvivorTrades` con **Chatarra como moneda** y precios altos (módulos = mucha chatarra + lingotes de cinetrita/inercita). Existencias se reponen cada día. Nombre por oficio (`getTypeName`).
- IA: pasea en un radio de 16 alrededor del centro del asentamiento (guardado en NBT), abre puertas, huye de los monstruos, no desaparece. Sonidos humanos (no de aldeano). Herramienta en mano según oficio.
- Aspecto: modelo de jugador con capas (`SurvivorRenderer`), pieles 64x64 generadas por `tools/survivor_skin_gen.py` (capucha+gafas cian / delantal+célula de cinetrita / pañuelo+poncho).
- Aparición: `SettlementPiece` crea uno por choza (armero en el taller, chatarrero en el almacén, granjero junto al huerto; casas: chatarrero o granjero). Huevo de aparición en la pestaña creativa. El GameTest comprueba que el asentamiento genera supervivientes con ofertas.

## 2026-11-07 — Claude — Fábrica abandonada
- Estructura por código `abandoned_factory` (`FactoryStructure` + `FactoryPiece`): nave de 23-31 x 15-21 y 9-11 de alto; pilares de viga, muro de hormigón abajo y chapa arriba con franja de ventanas rotas, portón de carga, techo con agujeros y claraboyas, esquina derrumbada con escombros; cinta transportadora, prensas, hornos con chimenea, tanques de cobre envejecido; pasarela de rejilla con escalera y oficina; grúa puente con cadena; 1-3 Cuerpos de Enjambre de guardia (persistentes). Variante invadida (musgo, enredaderas) en la Selva Industrial.
- Biomas: Selva Industrial, Praderas de Chatarra, Cicatrices de Extracción. Excluida a 3 chunks de los asentamientos.
- Botín con piezas de **Create sin depender de Create**: entradas `minecraft:tag` sobre etiquetas propias (`tecnocinetico:loot/create_common|create_rare|create_precious`) cuyas entradas son opcionales (`"required": false`); si Create/Crafts & Additions no están, la etiqueta queda vacía y no hay errores.
- `render_dump.py --maxy=N` corta el techo para ver el interior.

## 2026-11-07 — Claude — Enjambre de avispas inteligentes
- Decisiones del usuario: avispas **biomecánicas**, **colmena con Nodo** (reina), **territoriales**.
- `entity/swarm/`: `SwarmWaspEntity` (papeles `WaspRole`: exploradora, aguijón, escolta), `HiveNodeEntity` (Nodo: flota, cura a las heridas a su lado, crea avispas con presupuesto de 24, pulso cinético cuerpo a cuerpo; si muere, el enjambre queda huérfano y desorganizado) y `HiveMind` (estados PATROL → ALERT → ATTACK, ataque por turnos desde ángulos repartidos, refuerzos, memoria de adaptación guardada: si les hacen daño de lejos se abren y atacan más a la vez; si es cuerpo a cuerpo atacan cuando el jugador mira a otro lado).
- Las avispas NO usan búsqueda de rutas: vuelan con steering (llegada, separación entre ellas, subir ante obstáculos). Esquivan de lado si el jugador las apunta y rodean por la espalda si se cubre con escudo. Huyen a curarse con poca vida. La pistola hace daño de "ataque de jugador": la mente distingue distancia/cuerpo a cuerpo por la distancia del atacante (> 5 bloques = a distancia).
- Aspecto: `SwarmWaspModel` (tórax, cabeza con ojos compuestos, abdomen segmentado con aguijón, 4 alas translúcidas que baten, 6 patas), texturas por papel + capa luminosa (`tools/swarm_wasp_texture.py`); el Nodo usa el mismo modelo x2.6 con textura de reina. Sonidos sintetizados (`tools/sound_gen.py` → `generate_wasps`): zumbido de aleteo, alarma, picadura, daño, muerte; latido y pulso del Nodo.
- Colmena (`SwarmHiveStructure/Piece`): cúpula de **Panal de Enjambre** (bloque nuevo) medio enterrada, 3 túneles, óculo, cristales de cinetrita, cofre, Nodo + 8 avispas. Biomas: Ruinas Invadidas, Selva Industrial, Praderas de Chatarra, Taiga de Ceniza, Tierras Fracturadas.
- Botín: el Nodo suelta **Núcleo de Enjambre** (objeto nuevo, para la futura mejora de puntería asistida) + cinetrita.
- GameTest `swarmAttacksTarget`: Nodo + 4 aguijones matan a un cerdo objetivo (el último daño debe venir de una avispa). Al escribirlo salió un falso positivo (estaban enterradas y el cerdo moría asfixiado): ver trampas en AGENTS.md.

## 2026-11-07 — Claude — Trazo del disparo recto al acertar
- El trazo se torcía hacia abajo al dar a mobs pequeños/cercanos: `EntityHitResult#getLocation()` de `ProjectileUtil.getEntityHitResult(level, ...)` devuelve los **pies** del mob. Nuevo `KineticPistolItem.impactPoint`: punto donde el rayo recto entra en la caja del mob; solo si acertó gracias a la puntería asistida (Mira) se dibuja hacia el punto de la caja más cercano al rayo.

## 2026-11-07 — Claude — Módulo Guía de Enjambre (trayectoria automática)
- Petición del usuario: la puntería asistida debe ser una mejora aparte y **extremadamente difícil** de fabricar.
- La **Mira** ya no corrige la trayectoria (solo zoom y retícula; texto actualizado). Nuevo módulo `SEEKER` (bit 16) **Guía de Enjambre**: margen de búsqueda 1.1 bloques alrededor del rayo; el trazo se curva hacia el mob solo cuando acierta gracias a él.
- Receta (mesa de crafteo): 3 **Núcleos de Enjambre** (= 3 Nodos de Colmena derrotados) + 2 Sustratos Lógicos + 2 lingotes de Inercita + Transductor Piezo + **consume una Mira**. Ningún superviviente lo vende ni aparece en botín.
- Visual: sensor bajo el armazón delantero (riel, cuerpo de cobre, lente cian brillante, aletas). `pistol_gen.py` ahora genera 32 combinaciones (160 modelos, 191 overrides). Quinta ranura en el Banco de Armas (`MODULE_POS` + `bench_gui_gen.py`).

## 2026-11-07 — Claude — Munición Guiada
- Objeto `guided_round` (4 fragmentos de cinetrita + redstone + cobre → 2). **Solo funciona con la Guía de Enjambre**: sin el módulo la recarga no la carga (y avisa si es la única munición). Con el módulo se carga primero (`GuidedAmmo` en el NBT de la pistola) y se dispara antes que la normal.
- Bala guiada: busca al mob **hostil** (`Enemy`) más alineado con la mira en un cono de 25° con línea de visión (nunca supervivientes/animales); trazo curvo (Bézier). Sin enemigos en el cono va recta. Barra de munición violeta mientras quedan guiadas; tooltip con el recuento.

## 2026-11-07 — Claude — Cargadores y Bala Cinética
- Petición del usuario: los fragmentos de cinetrita **ya no son munición**. Nueva **Bala Cinética** (4 fragmentos + cobre → 4). La pistola necesita **cargador**: `MagazineItem` (Cargador 6; Cargador Ampliado 10, solo con el módulo Cargador Ampliado). NBT del cargador: `Rounds`, `Guided` (las guiadas siempre se disparan primero).
- Llenar: receta especial de la mesa `MagazineLoadingRecipe` (`tecnocinetico:magazine_loading`: cargador + 1-8 balas, sin resultado si no caben) o **R con el cargador en la mano** (Mayús+R = guiadas; `FillMagazinePacket`).
- Recarga = cambio de cargador: toma el cargador válido con más balas, lo guarda "en espera" (`PendingMag`) y al terminar la animación lo pone; el viejo vuelve al inventario con sus balas. Pistola: `Mag` (0/1/2), `Ammo`, `GuidedAmmo`; las pistolas antiguas sin `Mag` se migran solas. En creativo, recarga gratis.
- Banco: si al cambiar módulos el cargador deja de valer (Ampliado sin módulo, guiadas sin Guía), sale entero al inventario.
- Munición Guiada ahora: 2 Balas Cinéticas + redstone + fragmento → 2. Armero vende balas y cargadores.
- Modelos 3D (`tools/ammo_gen.py`, atlas `item/ammo.png`): balas (normal de cobre, guiada de acero con banda roja, aletas y sensor violeta) y cargadores con ventana y la bala de arriba visible cuando están cargados (override `tecnocinetico:loaded`).
- GameTests nuevos (`AmmoGameTests`): receta de carga, llenar con R, recarga y cambio de cargador, Ampliado solo con módulo.

## 2026-11-07 — Claude — Torreta Centinela e Instalación de la IA
- **Torreta Centinela** (`entity/custom/SentryTurretEntity`): anclada, gira la cabeza con velocidad limitada, carga ~1,2 s mostrando una línea láser roja y dispara hacia donde apuntaba al terminar la carga (esquivable). 34 de vida, 10 de armadura, 6 de daño. Modelo `SentryTurretModel` (base con franjas de peligro, cabeza con cañón doble, sensor que pasa de cian a rojo al cargar), texturas `tools/turret_texture.py`, sonido de carga `generate_turret()` en `sound_gen.py`. Ojo: se anula el `LookControl` vanilla (devolvería la cabeza al cuerpo) y el renderizador fija el cuerpo a 0.
- **Instalación de la IA** (`AiInstallationStructure/Piece`): búnker de hormigón con puerta de franjas de peligro y antena; escalera de 16 bloques; complejo de 3x3 salas de pizarra (seguridad con torreta y barricada, servidores, laboratorio con tanques de cinetrita, almacén, derrumbada) y la **cámara del Núcleo** en el centro (pilar de cristal tintado con cinetrita y luz, conductos, terminal, cofre `ai_core`, 2 torretas). Luces de techo con algunas rotas, 2 Cuerpos de Enjambre. Biomas: Cicatrices de Extracción, Tierras Fracturadas, Megaciudad Muerta (rara: espaciado 40).
- El render en planta del volcado del GameTest destapó pasillos tapiados (sus tapas caían dentro de las salas): ahora se construyen primero los pasillos, luego las salas y al final las puertas.

## 2026-11-07 — Claude — Equipo Táctico (pestaña extra del inventario) y gadgets
- Cargador normal: la receta da 4 (el usuario no quiere que sean caros).
- Petición: un apartado como el de Techguns (inspiración; diseño, código y recursos propios: su licencia no permite reutilizar nada). **Equipo Táctico** (`gear/TacticalGear`, capacidad de Forge en el jugador): 4 ranuras de munición, 3 de comida y 3 de gadgets (cara, espalda, pies). Se abre con la pestaña sobre el inventario (`client/GearTabs`) o la tecla **J**; pantalla `TacticalScreen` (personaje en el centro), menú `TacticalMenu`, textura `tools/tactical_gui_gen.py`.
- Munición: la pistola recarga primero desde estas ranuras y devuelve ahí el cargador gastado; los cargadores se llenan (R) también desde ellas (`TacticalGear.ammoSources`, `giveBackAmmo`).
- Comida: se come sola con hambre ≤ 14 sin desperdiciar (`GearEvents.autoEat`); no admite comida que devuelve recipiente.
- Gadgets (`gear/GadgetItem`, batería = durabilidad, no se rompen, recarga en yunque con fragmentos de cinetrita): **Visor de Visión Nocturna** (tecla **N**), **Jetpack Cinético** (mantener saltar en el aire; el empuje lo aplica el cliente en `GearClient`, el servidor gasta batería y anula la caída), **Propulsor Acuático** (Gracia del delfín en el agua). Modelos 3D en `tools/ammo_gen.py`; sonido del jetpack sintetizado.
- Al morir el equipo cae al suelo (salvo keepInventory). Sincronización servidor→cliente con `SyncGearPacket` (aplicado por `client/ClientGearHandler`).
- GameTests nuevos (`GearGameTests`): recarga desde las ranuras, devolución del cargador, comer solo, visor, filtros de ranura. Total: 7.

## 2026-11-07 — Claude — Gadgets visibles, recargas propias, Jetpack Mk I-III, más ranuras
- Ranuras del Equipo Táctico: munición 6, comida 9 (`TacticalGear`: 0-5, 6-14, 15 cara, 16 espalda, 17 pies). Los equipos guardados con el formato viejo de 10 ranuras se migran solos en `load`. Pantalla 176x218 (`tactical_gui_gen.py`).
- Cada gadget se recarga con su objeto (`gear/RechargeItem`): **Batería de Visor**, **Cartucho de Propelente** (jetpack), **Célula de Propulsión**. Clic derecho con él si llevas el gadget puesto, o en la mesa (receta especial `gadget_recharge`). Ya no se repara en el yunque.
- **Jetpack Mk I-III** (`gear/JetpackItem`, NBT `Level`): más batería (1200/2000/3200) y más empuje, subida máxima y avance por nivel. Mejora en la mesa: jetpack + **Kit de Mejora Mk II** (inercita, acoplador, bloques de redstone y cobre) → Mk II; + **Kit Mk III** (Núcleo de Enjambre, sustratos, inercita, transductor) → Mk III (receta especial `jetpack_upgrade`). El modelo del objeto cambia por nivel (override `tecnocinetico:level`).
- **Gadgets visibles en el jugador** (`client/GearLayer` + `WornGearModel`, textura `tools/worn_gear_texture.py`): visor en la cara, jetpack en la espalda (piezas extra en Mk II/III), propulsores en los tobillos; lentes y toberas brillan. Los demás jugadores los ven (`WornGadgetsPacket`, también al empezar a verte).
- Modelos 3D de las recargas, kits y jetpacks Mk II/III en `ammo_gen.py`. GameTests nuevos: migración, niveles, mejora, recarga en mesa y con clic derecho (9 en total).

## 2026-11-07 — Claude — Gadgets puestos: arreglo y rediseño
- **Fallo**: el jetpack no se veía y las botas parecían una hoja: `GearLayer` reutilizaba un VertexConsumer ya cerrado (al pedir el buffer de la capa luminosa, el anterior se cierra) y las piezas siguientes se dibujaban con la textura luminosa, casi transparente. Ahora se pide el buffer en cada pasada.
- Gafas rediseñadas como visión nocturna de verdad: soporte en la frente con brazo, cuerpo binocular, dos tubos que sobresalen con lentes verdes brillantes, correa alrededor y por encima de la cabeza, batería en la nuca con LED. Botas propulsoras: caña blindada con franja cian, puntera, suela, turbina en el talón con boca brillante y aletas.

## 2026-11-07 — Claude — Tier 1: armadura de chatarra, machete, escopeta y rifle
- Decisiones del usuario: armadura "chatarra de superviviente" con bono de set pequeño; armas cuerpo a cuerpo, escopeta de caño y rifle de cerrojo.
- **Armadura de Chatarra** (`item/armor/ScrapArmorItem`): protección 2/5/4/2 (13, algo menos que el hierro), durabilidad x14, se repara con Chatarra. Bono de set (4 piezas): -20 % de daño de proyectiles y explosiones (`LivingHurtEvent`). Texturas puestas e iconos: `tools/armor_gen.py` (casco con ranura de visión cian y respirador, peto de chapas con célula de cinetrita, grebas con rodilleras, botas de acero).
- **Machete de Chatarra** (`item/weapon/MacheteItem`): espada tier propio (6 de daño, 1.8 golpes/s, 320 usos), corta hojas, enredaderas y plantas deprisa.
- **Armas largas** (`item/weapon/LongGunItem`, una clase para las dos con `Stats`): carga cartucho a cartucho con R (desde el Equipo Táctico y el inventario), disparar interrumpe la recarga, varios perdigones con dispersión (menor apuntando). **Escopeta de Caño** (2 cartuchos, 8 perdigones de 2.5, 14 bloques) y **Rifle de Cerrojo** (5 balas, 16 de daño, 60 bloques, 24 ticks entre disparos, más zoom). Munición: Cartucho de Escopeta y Bala de Rifle (admitidas en las ranuras de munición). La entrada (`PistolInputHandler`), la red (disparo y R) y el zoom ahora aceptan cualquier arma; animación propia `client/LongGunClientExtensions`.
- Modelos 3D (`tools/weapons_gen.py`, atlas `item/weapons_t1.png`) con la empuñadura y las miras en las mismas coordenadas que la pistola: escopeta (abierta al recargar), rifle (cerrojo atrás al recargar), machete en diagonal como una espada, cartuchos y balas.
- Sonidos: de momento reutilizan los de la pistola con otro tono. Pendiente: grabaciones reales (CC0/CC-BY) de escopeta y rifle.
- GameTest nuevo: recarga cartucho a cartucho y bono de set (10 en total).

## 2026-11-07 — Claude — Rifle sin textura (cubo negro y rosa)
- El modelo del rifle tenía el brocal en z = -16.5 y Minecraft solo admite coordenadas de elemento en [-16, 32]: descarta el modelo entero. Cañón acortado 0.5. El servidor de prueba no carga modelos, así que no lo detectó: nuevo `tools/check_models.py` (límites, rotaciones, texturas y overrides) y regla en AGENTS.md.

## 2026-11-08 — Claude — Módulos para escopeta y rifle; jetpacks en creativo
- La pestaña creativa incluye el Jetpack Mk I, II y III.
- Decisión del usuario: la escopeta y el rifle se mejoran con **módulos en el Banco de Armas**, como la pistola. `WeaponModule` ahora tiene familia (PISTOL/SHOTGUN/RIFLE; los nuevos van al final para no cambiar los bits guardados), `appliesTo`, `conflictsWith` y `localMask` (máscara 0..7 de la familia, para el modelo).
- Escopeta: **Estrangulador** (-40 % dispersión), **Cañones Recortados** (+25 % daño, +50 % dispersión, -30 % alcance; no se combina con el estrangulador), **Cartuchera Rápida** (carga 40 % más rápida). Rifle: **Mira Telescópica** (zoom 0.22 + visor a pantalla completa con la textura del catalejo vanilla y sin dibujar el arma), **Cerrojo Pulido** (+35 % cadencia), **Cañón de Inercita para Rifle** (+6 daño, +20 alcance). Efectos en `LongGunItem` (`spread`, `damage`, `range`, `loadTicks`, `cooldown`, `zoom`).
- Banco: acepta cualquier arma con módulos; solo se ven las ranuras del arma puesta (`ModuleSlot.isActive`); la pantalla dibuja el modelo 3D del arma en grande y el marco de cada ranura activa (textura sin silueta fija, sprite del marco en (200,0)).
- Modelos (`weapons_gen.py`): 8 combinaciones x 2 fotogramas por arma (overrides `modules` + `reload`) y objetos de los 6 módulos. GameTest nuevo de módulos (11 en total).

## 2026-11-08 — Claude — Mira telescópica: pantalla negra
- La textura del visor (catalejo vanilla) es negra con un círculo transparente; sin `RenderSystem.enableBlend()` el centro también salía negro. Activada la mezcla al dibujarla.

## 2026-11-08 — Claude — Drones del Núcleo (IA)
- Elegido por el usuario: enemigo volador que patrulla, escanea con un haz y dispara; ronda instalaciones y antenas.
- `entity/custom/DroneEntity` (Monster, vuelo por "steering" sin rutas, como las avispas): patrulla en círculos alrededor de su punto de origen (`Home`, guardado en NBT) a 7-12 bloques sobre el suelo, barriendo el suelo con un haz de partículas cian. Detecta jugadores a <10 bloques o hasta 24 dentro de su cono de visión (con línea de visión), da la alarma y avisa a los drones en 32 bloques. En ataque orbita a 9 bloques por encima del objetivo, esquiva lateralmente cuando el jugador le apunta, carga 0,6 s con línea roja de aviso y dispara ráfagas de 3 tiros (dispersión 2,5°, daño 3) con 2,5 s de enfriamiento. Pierde al objetivo tras 10 s sin verlo. 16 de vida, 4 de armadura.
- Modelo `DroneModel` (casco con cúpula, sensor, 4 brazos en X con rotores que giran, cañón que apunta con el pitch, antena) y `DroneRenderer` (brillo cian en patrulla, rojo en ataque, parpadeo al cargar). Textura: `tools/drone_texture.py` (reutiliza `turret_texture.py`).
- Sonidos sintetizados (`sound_gen.py`, `generate_drone`): zumbido de rotores, barrido del escáner y alarma.
- Aparecen 2-3 drones rondando la antena del búnker de la Instalación de la IA. Huevo en la pestaña creativa. Botín: chatarra, a veces redstone/balas, raro transductor piezoeléctrico.
- GameTest `droneShootsTarget` (12 en total, todos pasan).

## 2026-11-08 — Claude — Torretas y drones: dos ataques y menos espera
- El usuario los vio demasiado fáciles (mucho tiempo muerto entre disparos). Ahora alternan dos ataques (código común en `entity/custom/CoreShots`):
  - **Ráfaga**: tiros rápidos cada 2 ticks con dispersión y poco daño, apuntados a donde estás. Dron: 6 x 2 (4°), 0,7 s de pausa después. Torreta: 8 x 2,5 (3,5°), 0,6 s de pausa; la cabeza gira a 7°/tick, así que corriendo de lado se puede dejar atrás.
  - **Disparo cargado** (35 % de las veces, o tras 2 ráfagas seguidas): línea roja que te sigue y **se fija** al final (dron 0,35 s, torreta 0,4 s antes de disparar); si sigues quieto te da fuerte (dron 10, torreta 14). Moverse en ese momento lo esquiva.
- El daño usa `mobAttack`, así que escala con la dificultad.

## 2026-11-08 — Claude — Corruptos: sustitutos de zombis, esqueletos y arañas
- Pedido del usuario: zombis, esqueletos y arañas no encajaban; versiones corruptas, unas con armas y otras sin.
- `entity/corrupted/CorruptionSpawns` (`MobSpawnEvent.FinalizeSpawn`): en el Overworld cancela la aparición de zombi/husk, esqueleto/stray y araña (natural, generadores de mazmorra, generación de chunks, refuerzos...) y crea el corrupto en el mismo sitio. Huevos y `/summon` siguen dando el vanilla.
- **Corrupto** (`CorruptedEntity extends Zombie`): 26 de vida, 4 de daño, 3 de armadura; no arde al sol, no se convierte en ahogado, nunca bebé. 22 % con Machete de Chatarra, 10 % con pala; a veces casco/peto de chatarra. Aspectos: errante, obrero, cristalizado.
- **Tirador Corrupto** (`CorruptedGunnerEntity extends AbstractSkeleton`, para que los generadores de mazmorra cuenten bien): IA propia `GunnerAttackGoal` (se acerca a su distancia, se mueve de lado). Pistola 55 % (ráfagas de 2 x 3), escopeta 30 % (6 perdigones x 2, de cerca), rifle 15 % (carga con línea roja que se fija al final, 11 de daño). El arma nunca se suelta; a veces suelta munición de su tipo. Aspectos: saqueador (máscara antigás) y soldado.
- **Araña Corrupta** (`CorruptedSpiderEntity extends Spider`): 22 de vida, más grande, hostil también de día, el mordisco ralentiza; sin jinete.
- Cliente: `CorruptedHumanModel` (modelo de jugador; brazos de zombi si va desarmado, apunta con el arma), `CorruptedHumanRenderer` (textura por variante + capa luminosa `_glow`, armadura, arma en mano), `CorruptedSpiderRenderer` (modelo vanilla x1,15).
- Texturas: `tools/corrupted_skin_gen.py` (reutiliza `survivor_skin_gen.py`) y `tools/corrupted_spider_texture.py`. Botín en `world_structures_gen.py`. Huevos en la pestaña creativa.
- GameTests `corruptedReplaceVanilla` y `gunnerShootsTarget` (14 en total, todos pasan).

## 2026-11-08 — Claude — Más corruptos (araña de cueva, ahogado, creeper) y arreglo del jetpack al recibir daño
- `CorruptionSpawns` sustituye también arañas de cueva, ahogados y creepers:
  - **Araña de Cueva Corrupta** (`extends CaveSpider`, para que los generadores de las minas la cuenten): veneno + lentitud, siempre hostil, 14 de vida. Mismo renderizador que la Araña Corrupta a escala 0,8 (`CorruptedSpiderRenderer(ctx, escala)`).
  - **Ahogado Corrupto** (`extends Drowned`): IA del ahogado, 24 de vida, nunca bebé; piel `drowned` (más pálida, algas, percebes) con el renderizador humano.
  - **Creeper Corrupto** (`extends Creeper`): mecha de 1,2 s (por NBT `Fuse`, el campo es privado), 24 de vida, algo más rápido; al estallar deja una nube cian de debilidad y náusea (`CorruptionSpawns.onDetonate`). `CorruptedCreeperRenderer` hereda del vanilla (hinchado, destello, carga eléctrica) y añade grietas de cinetrita que brillan más al hincharse. Textura: `tools/corrupted_creeper_texture.py`.
- **Jetpack**: al recibir daño el servidor manda al cliente su propia copia de la velocidad (`markHurt`), y como el movimiento del jugador lo calcula el cliente, esa copia había acumulado gravedad hasta la de caída máxima: cada golpe estampaba al jugador contra el suelo. Ahora, mientras empuja, la velocidad vertical del servidor no baja de 0 (`GearEvents`).
- GameTest `corruptedReplaceVanilla` ampliado a los 6 tipos (14 pruebas, todas pasan).

## 2026-11-08 — Claude — Tier 2: armas, armaduras y piezas de prensa con energía
- Decisiones del usuario: las 3 armaduras propuestas (placas de inercita, táctica, exoesqueleto cinético); subfusil, escopeta de corredera y rifle semiautomático; desbloqueo con la **Prensa Cinética Automática con electricidad**.
- **Prensa**: `PressRecipes.Recipe` tiene `powered`; las recetas powered solo las hace la automática (`findResult(..., powered)`, `isIngredient(..., powered)`), JEI lo indica en rojo. Piezas nuevas: Placa de Inercita (inercita + hierro + chatarra), Mecanismo de Precisión (hierro + transductor + sustrato), Servo Cinético (cinetrita + acoplador + cobre), Tela Balística x2 (cuero + cuerda + fragmento).
- **Armas** (`LongGunItem` ahora tiene `Action`: BREAK, BOLT, PUMP, SEMI, AUTO; SEMI/AUTO recargan el cargador entero de golpe):
  - Escopeta de Corredera (PUMP, módulos de escopeta): 6 cartuchos, 8 perdigones x 2,8, 18 bloques, bombea tras cada disparo.
  - Rifle Semiautomático (SEMI, módulos de rifle): cargador de 10, 13 de daño, 60 bloques, 6 ticks entre disparos.
  - Subfusil Cinético (AUTO, familia SMG sin módulos): 24 balas cinéticas sueltas, 3,5 de daño, 10 disparos/s mientras se mantiene el clic (`PistolInputHandler`); la ráfaga ("Heat") abre la dispersión. El servidor controla la cadencia con `LastShot` (no con el cooldown de objeto, para no perder disparos por latencia).
  - Modelos 3D en `weapons_gen.py` (`pump_shotgun`, `semi_rifle` con 8 combinaciones de módulos x 2 fotogramas; `kinetic_smg` + cargador fuera).
- **Armaduras** (`item/armor/Tier2ArmorItem` + `Tier2ArmorEvents`):
  - Placas de Inercita: 20 de protección, dureza 2,5, -3 % de velocidad por pieza; set: -35 % de proyectiles/explosiones.
  - Táctica: 15 de protección; set: +15 % de velocidad y -30 % de retroceso (cliente).
  - Exoesqueleto: 19 de protección; set: los golpes cargan energía (barra en la acción); agachado + saltar = salto cinético (`ExoLeapPacket`, sin daño al aterrizar); con la carga llena, el siguiente golpe cuerpo a cuerpo suelta una onda de choque; -50 % de daño por caída.
  - Texturas e iconos: `tools/armor_t2_gen.py` (también los iconos de las piezas de prensa).
- Las balas de torretas, drones y tiradores ahora son daño de **proyectil** (`mobProjectile`): cuentan para los bonos de la chatarra y la inercita.
- GameTest `tier2GunsAndArmor` (15 en total, todos pasan). Usa `FakePlayerFactory` para disparar en el servidor (el jugador simulado de GameTest no tiene conexión).

## 2026-11-08 — Claude — Anclador (enemigo antiaéreo) y efecto Lastre de Inercia
- Pedido del usuario: un enemigo que te atraiga al suelo "como pasaba con el bug" del jetpack.
- `effect/ModEffects` (registro nuevo) + `InertiaAnchorEffect` (**Lastre de Inercia**): -25 % de velocidad; en el aire arrastra hacia abajo (`pull`), corta los élitros y apaga el jetpack. El tirón del jugador lo aplica el cliente (`GearClient`, porque su movimiento lo calcula él); el de los demás mobs, el servidor. `GearEvents` deja de contar como "empujando" a quien lo tiene. Icono `textures/mob_effect/inertia_anchor.png`.
- `entity/custom/AnchorEntity` (**Anclador**): trípode pesado del Núcleo (40 de vida, 8 de armadura, casi no se le empuja, lento). Si el objetivo está en el aire (más de 2,5 bloques sin suelo debajo, o con élitros) y lo ve a menos de 28 bloques, carga 1 s un haz azul-violeta: si sigue viéndolo, le aplica el Lastre 3 s y 3 de daño (enfriamiento 4 s). Cortar la línea de visión lo evita. Cuerpo a cuerpo: pisotón (6 de daño, lentitud II, empuje) con 0,6 s de aviso.
- Modelo `AnchorModel` (casco de placas, emisor giratorio con cristal, 3 patas con rodillas de cobre y paso de trípode), `AnchorRenderer` (brillo azul-violeta; blanco parpadeante al cargar). Textura `tools/anchor_texture.py`; sonidos sintetizados `generate_anchor()` (zumbido, carga, lastre, pisotón).
- Uno vigila la entrada de cada Instalación de la IA. Huevo en la pestaña creativa. Botín: chatarra, inercita en bruto, rara vez una Placa de Inercita.
- GameTest `anchorGroundsFlyer` (16 en total, todos pasan).

## 2026-11-08 — Claude — Tier 3: Ensamblador de Armas, Procesador del Núcleo y 4 armas
- Decisiones del usuario: rifle de riel, fusil de asalto, lanzagranadas y cañón de impulso; desbloqueo con **ambos**: Procesador del Núcleo (solo de las instalaciones de la IA) + Ensamblador eléctrico.
- **Procesador del Núcleo** (`core_processor`): no se fabrica. 35 % por cofre del núcleo de la Instalación de la IA, 5 % del Anclador y 3 % de la Torreta (matados por el jugador).
- **Ensamblador de Armas** (`block/custom/WeaponAssemblerBlock`, `WeaponAssemblerBlockEntity`, `menu/WeaponAssemblerMenu`, `client/WeaponAssemblerScreen`; derivados de la prensa automática): 6 huecos de ingredientes con cantidad, 60.000 FE de batería, 100 FE/tick; recetas en `block/entity/AssemblerRecipes` (armas: 15-20 s y 30.000-40.000 FE; munición especial). Categoría propia en JEI. Se fabrica con la prensa automática + placas, mecanismos, servos y acoplador. GUI: `tools/assembler_gui_gen.py`; frente: `tools/tier3_art.py`.
- `LongGunItem`: acciones nuevas DRUM y CHARGE; ganchos `shoot(...)` y `boxRefill(...)` para armas especiales; `tryFire(..., charge)`. Familia `HEAVY` (sin módulos).
  - **Rifle de Riel** (`RailRifleItem`): mantener el clic carga 1,5 s (barra en la acción, `PistolInputHandler` + `FireChargedPacket`), al soltar dispara (mín. 30 %); 32 de daño a carga completa, atraviesa hasta 4 enemigos (-25 % cada uno) y bloques blandos (dureza < 1); cargador de 5 Balas de Riel.
  - **Fusil de Asalto**: automático, 30 balas de rifle, 7 de daño, 70 bloques, ~7 disparos/s.
  - **Lanzagranadas** (`GrenadeLauncherItem` + entidad `KineticGrenadeEntity`): tambor de 4; la granada rebota y estalla al tocar a un ser vivo o a los 2,5 s (explosión que no rompe bloques).
  - **Cañón de Impulso** (`PulseCannonItem`): cono de onda de 8 bloques que hiere (más de cerca), lanza y aturde (lentitud IV + debilidad); 6 disparos por Célula de Impulso; al recargar devuelve una Célula Vacía, que se recarga en la Prensa Automática (receta con energía).
- Modelos 3D en `weapons_gen.py` (+ fotograma de recarga) y munición 3D; zonas nuevas del atlas: olive, hazard, graphite.
- GameTest `tier3Weapons` (17 en total, todos pasan).

## 2026-11-08 — Claude — Granada de mano y animaciones (granada y carga del riel)
- `item/weapon/KineticGrenadeItem`: la Granada Cinética, además de munición del Lanzagranadas, se lanza a mano: mantener el clic derecho quita la anilla (sonido) y acumula fuerza (1 s para la máxima); al soltar se lanza. La mecha de 2,5 s empieza con la anilla (tic-tac cada 0,5 s): se puede "cocinar", pero si se agota en la mano estalla ahí. A mano rebota en bloques y cuerpos (no estalla al impacto); la del lanzagranadas sí. `KineticGrenadeEntity` tiene ahora `setFuse` y `setImpact`.
- Animaciones en primera persona: `client/GrenadeClientExtensions` (sube al quitar la anilla, el brazo se echa atrás según la fuerza, tiembla en el último segundo de mecha; tercera persona con la pose de lanzar tridente) y carga del Rifle de Riel en `LongGunClientExtensions` (se recoge contra el hombro y vibra más cuanto más carga; pulso a carga completa).
- GameTest `tier3Weapons` comprueba también el lanzamiento a mano.

## 2026-11-08 — Claude — Armaduras tier 3 (una por dimensión), Piroxita y Nulita
- Aclaración del usuario: los tiers 1-3 se consiguen en Overworld, Nether y End; los tiers 4 y 5 exigirán **3 dimensiones nuevas**. Decisiones: una armadura por dimensión, crear ya las menas del lore, fabricación en el Ensamblador de Armas.
- **Piroxita** (Nether, "disipa el calor"): `piroxite_ore` en el netherrack de todo el Nether (y=10-117, 8 vetas de 5 por chunk), emite algo de luz. **Nulita** (End, "sin fricción, servidores de la IA"): `nullite_ore` en el end stone solo de las islas exteriores (etiqueta `tecnocinetico:has_nullite`). Ambas: pico de diamante, fortuna, toque de seda; en bruto → lingote (horno y alto horno). Modelo de dos capas: la piedra vanilla (referenciada, no copiada) + capa de cristales `*_ore_overlay` (recorte).
- Armaduras tier 3 (nuevos `Tier2ArmorItem.Kind` CORE/PIROXITE/NULLITE; protección y dureza de netherita), en el Ensamblador (`AssemblerRecipes`, 15 s cada pieza):
  - **Égida del Núcleo** (Overworld; casco y coraza piden Procesador del Núcleo): escudo de 4 corazones (absorción) que se recarga 1 corazón/s tras 8 s sin recibir daño.
  - **Disipador de Piroxita** (Nether; resistente a la lava como objeto): inmune al fuego y la lava; quien golpea cuerpo a cuerpo arde 4 s.
  - **Desfase de Nulita** (End; con perlas de ender): 15 % de esquivar un golpe teletransportándose unos bloques; los enderman no se enfadan; las perlas de ender no hacen daño.
  - Eventos en `Tier2ArmorEvents` (`LivingAttackEvent`, `EnderManAngerEvent`, escudo en el tick del jugador).
- Arte: `tools/armor_t3_gen.py` (capas puestas e iconos; lingotes y en bruto recoloreados por luminancia desde los de inercita; capas de cristal de las menas).
- GameTest `tier3Armor` (18 en total, todos pasan).

## 2026-11-08 — Claude — Caza del Núcleo (nave de fin de juego) con motor de salto entre dimensiones
- Pedido del usuario: nave de fin de juego (sin receta por ahora) que vuela como un caza y viaja entre dimensiones. Elegido: caza del Núcleo, vuelo arcade, cañones + misiles guiados, motor de salto con menú y **con animación de salto**.
- `entity/ship/CoreFighterEntity` (Entity montable, sin gravedad): el movimiento lo calcula el cliente del piloto (como las barcas; las entradas las escribe `client/ClientShipHandler`). La nave sigue a la cámara con giro limitado (6°/tick), W acelera hasta 1,3 bloques/tick (~94 km/h), S frena hasta quedarse flotando (despegue vertical), espacio sube, Ctrl baja, Mayús baja de la nave (en el aire: caída lenta 5 s). 150 de casco (se repara con Placa de Inercita, clic derecho), inmune al fuego; chocar a mucha velocidad daña nave y piloto (lo detecta el servidor por el frenazo). Destruida: explosión sin romper bloques y suelta el objeto. En creativo, un golpe la quita.
  - Clic izquierdo: cañones cinéticos alternos (6 de daño, 80 bloques, cada 2 ticks). Clic derecho: misil guiado (`ShipMissileEntity`) que fija al ser vivo más centrado en la mira (prefiere enemigos), explosión 2,5 sin romper bloques, 2,5 s de recarga. Las armas de mano no disparan dentro (`PistolInputHandler.holdingPistol`).
  - Salto (`ShipJump`): J dentro de la nave abre `client/ShipJumpScreen` (un botón por dimensión del servidor: las futuras saldrán solas). Carga 3 s (`JUMP` sincronizado): anillo de partículas que se cierra, la nave vibra cada vez más, el campo de visión se abre, sonido que sube; en el último medio segundo la nave se estira hacia delante; destello blanco-cian en la pantalla del piloto. Llega al punto equivalente (escala 1:8 en el Nether) en el aire y libre: sobre el terreno +20, en el End sin isla a y=70, en el Nether el hueco más alto donde quepa (búsqueda en espiral; si no hay, lo abre). El piloto se teletransporta con ella y vuelve a montarse solo (`pendingPilot`).
  - Pantalla de vuelo: casco, velocidad, misil listo, objetivo fijado con distancia, barra del salto; se ocultan las manos.
- Cliente: `CoreFighterModel` (~5,8 bloques; fuselaje, morro, cabina que se oculta para el piloto en primera persona, alas en flecha con misiles, motores, derivas, tren que se recoge en vuelo), `CoreFighterRenderer` (rumbo, cabeceo, alabeo al girar, capa luminosa). Textura `tools/ship_texture.py`; sonidos `generate_ship()` (bucle de motor sin fundidos, cañón, misil, carga y salto); sonido de motor continuo con tono según la velocidad.
- Objeto `core_fighter` (miniatura 3D, épico) en la pestaña creativa; `core_missile` solo para dibujar el misil.
- Paquetes 11 `ShipControlPacket` y 12 `ShipJumpPacket`. GameTest `shipJumpToNether` (19 en total, todos pasan).

## 2026-11-08 — Claude — Caza del Núcleo: piloto dentro de la cabina y pantalla de vuelo tecnológica
- Problema del usuario: el piloto quedaba por debajo de la nave y en primera persona el modelo tapaba la vista; pidió una vista "más tecnológica".
- Asiento: `CoreFighterEntity.seat(pt)` pone al piloto en la cabina (0,85 sobre la base, 1 bloque hacia el morro) girando con el cabeceo alrededor del mismo pivote que el modelo; cabina más grande (9x14x18, cabe sentado con la cabeza dentro). Textura de la nave ahora 128x256 (la cabina en (0,128)).
- Primera persona: la nave no se dibuja para su piloto y se muestra `client/ShipHud`: viñeta y montantes de la cúpula, retícula, escalera de cabeceo (sigue la cámara; se inclina con el alabeo), brújula de rumbo con N/E/S/O, escalas de velocidad (km/h) y altitud (Y), barra de empuje, recuadro de fijado proyectado sobre el objetivo (matrices guardadas en `RenderLevelStageEvent`) con distancia y aviso "FIJADO" cuando el misil está listo, casco (parpadea en rojo bajo 30 %), estado del misil, barra del motor de salto. Se ocultan mira, barra rápida, experiencia y nombre del objeto. En tercera persona (F5) se ve la nave con el piloto y el HUD sencillo.

## 2026-11-08 — Claude — Caza del Núcleo más grande (x1,6)
- El usuario confirmó que la vista en primera persona está perfecta, pero en tercera persona el piloto atravesaba la nave: era demasiado pequeña para un personaje. `CoreFighterEntity.SCALE = 1,6` (el renderizador escala el modelo alrededor de la base): ~9 bloques de largo y 8 de envergadura. Ajustados con la escala: pivote de giro (`PIVOT`), asiento (1,55 de alto, 1,7 hacia el morro), caja de colisión 4,5x2,4, bocas de los cañones y de los misiles, toberas, anillo del salto, hueco que busca el salto (5,2x3,4), sombra. Cúpula algo más ancha (11 px) para que no asomen los brazos.

## 2026-11-08 — Claude — Caza del Núcleo x2,5 entero y piloto que se inclina con la nave
- El usuario rechazó el x1,6 (la cabina agrandada quedaba desproporcionada) y al girar el piloto atravesaba la cabina. Ahora: cabina con las proporciones del diseño original y **toda la nave** escalada x2,5 (`CoreFighterEntity.SCALE`): ~11 bloques de largo, 10 de envergadura; el piloto (asiento a 2,3) queda con la cabeza dentro de la cúpula y las piernas en el fuselaje. Todas las posiciones (asiento, cañones, misiles, toberas, anillo del salto, caja que busca el salto, culling, sombra) se calculan con `SCALE`. Caja de colisión 6x3,6.
- Al girar la nave se inclina (hasta 50°) y cabecea: el piloto ahora se dibuja inclinado con ella (`ClientShipHandler`, `RenderPlayerEvent.Pre/Post`) alrededor de su asiento, y la nave alabea alrededor del eje que pasa por el asiento; el cuerpo del piloto mira siempre al morro (la cabeza gira libre).

## 2026-11-08 — Claude — Caza del Núcleo más rápido
- El usuario la sentía lenta para la nave final. Velocidad máxima 1,3 → **3,5 bloques/tick (~250 km/h)**, aceleración 0,07/tick (a tope en ~2,5 s), frenada 0,12/tick. Misiles a 4,5 bloques/tick (más rápidos que la nave) y salen con 1 bloque/tick de más; cañones y fijado de objetivo a 120 bloques. Choque: cuenta si la velocidad cae a menos del 30 % de golpe; el piloto recibe el 25 % del daño de la nave.

## 2026-11-09 — Claude — Jefe: Araña de Asedio (guardián de la Instalación de la IA)
- Lore aclarado por el usuario: **la IA ya no está en el Overworld**; controla todo desde el último de los mundos nuevos (jefe y escenario finales). Este jefe es un guardián y **solo suelta materiales**.
- `entity/boss/SiegeSpiderEntity`: 450 de vida, 14 de armadura, inmune al empuje, al fuego, al Lastre y a la lentitud; barra de jefe (morada → rosa → roja). Fases: 1) ráfagas de la torreta doble (7 x 4), disparo cargado con línea roja que se fija al final (2 x 18) y pisotón (radio 7,5, 12 de daño, lentitud III); 2) desde el 60 %: haz de arrastre (te atrae hacia ella, combo con el pisotón; si vuelas, Lastre de Inercia) y llama 2 drones (máx. 4); 3) bajo el 30 %: enfurecida (+30 % velocidad, enfriamientos x0,65, ráfagas de 10) y salvas de 4 misiles guiados (`ShipMissileEntity`). Si nadie está cerca 60 s, se reinicia. Botín: procesadores, placas, mecanismos, servos, lingotes, chatarra y balas de riel; 500 de experiencia.
- Arena (`AiInstallationPiece.arena`): sala de 25x25x12 bajo la cámara del Núcleo (14 bloques más abajo) con columnas, anillo de peligro y conductos; pozo con escalera de mano desde la esquina noroeste de la cámara. **Consola del Núcleo** (`CoreConsoleBlock` + `CoreConsoleBlockEntity`, irrompible) en el centro: al activarla aparece la araña y la **Barrera del Núcleo** (`CoreBarrierBlock`, irrompible, translúcida) sella la boca del pozo (las posiciones del sello las fija la estructura); al morir la araña se abre y la consola queda apagada; si el combate se reinicia, se abre y se puede reintentar. La estructura necesita ahora 14 bloques más de profundidad.
- Cliente: `SiegeSpiderModel` (x2: ~7 bloques entre patas; tórax, placas, torreta giratoria con dos cañones, lanzamisiles, núcleo; 6 patas con marcha alterna; animaciones de carga, pisotón y haz) y `SiegeSpiderRenderer` (brillo cian / rojo enfurecida / blanco al cargar). Texturas `tools/siege_spider_texture.py` (también consola y barrera); sonidos `generate_siege()` (rugido, pisadas).
- Huevo y consola en la pestaña creativa (para probar). GameTest `siegeSpiderArena` (20 en total, todos pasan).

## 2026-11-09 — Claude — Impulsor de Esquiva (Alt) y armaduras de combate Mk I-III
- **Cuarto hueco del Equipo Táctico: cinturón** (`TacticalGear.BELT = 18`, `SIZE = 19`; huecos de gadget a 26 px en el panel, silueta de cinturón en `tactical_gui_gen.py`). La carga de equipos con otro tamaño ahora **copia hueco a hueco** (antes `setSize` los habría vaciado).
- **Impulsor de Esquiva** (`dash_thruster`, gadget de cinturón, batería 300, 10 por impulso; recarga con **Célula de Esquiva**). Tecla **Alt izquierdo** (`key.tecnocinetico.dash`): el cliente (`client/DashClient`) aplica un impulso horizontal de 1,15 hacia donde te mueves (WASD; quieto, hacia delante) y un saltito si estás en el suelo; el servidor (`gear/DashEvents`, `DashPacket` 13) comprueba gadget/batería/enfriamiento (1 s), gasta la carga y da **6 ticks de esquiva** en los que se anulan golpes y balas (no caídas ni vacío). Modelos 3D en `weapons_gen.py`.
- **Armaduras de combate** (nuevos `Tier2ArmorItem.Kind` con atributos por pieza; `Kind` ahora tiene velocidad/vida/daño y la inercita usa el mismo mecanismo): sin habilidades, pura resistencia y movilidad.
  - Mk I (tier 1, mesa: hierro, chatarra, cuero): 15 de protección, dureza 1; por pieza +2 % velocidad y +1 de vida.
  - Mk II (tier 2, mesa: placas de inercita, tela balística, servos): 19, dureza 2; por pieza +3 % velocidad, +2 de vida y +4 % daño.
  - Mk III (tier 3, Ensamblador: placas, piroxita, nulita, servos, mecanismo): 24, dureza 3,5; por pieza +4 % velocidad, +3 de vida y +6 % daño (set: +16 % velocidad, +6 corazones, +24 % daño).
  - Texturas `tools/combat_armor_gen.py`.
- GameTest `dashAndCombatArmor` (21 en total, todos pasan).

## 2026-11-09 — Claude — Araña de Asedio: rodillas como puntos débiles y Motor Dimensional
- Ayuda al jugador (pedido del usuario): cada rodilla es un punto débil. `SiegeSpiderEntity.knee(i)` calcula su posición con la misma geometría que el modelo (`LEG_ANCHORS`, compartido); en `hurt` se mira si el impacto de un jugador (posición de la bala/granada, o la línea de mira en disparos instantáneos y golpes) pasó a menos de 1,2 bloques de una rodilla sana: esa pata se rompe (bit sincronizado `LEGS`), la araña se desploma 4 s (modo 4: cuerpo al suelo, patas abiertas, no se mueve ni ataca) y recibe +50 % de daño mientras está tumbada. Una vez por pata; las rotas quedan dobladas y echando chispas. Caja de colisión ampliada a 5,4 x 3,4 para que las rodillas se puedan acertar.
- Botín: siempre suelta el **Motor Dimensional** (`dimensional_drive`, épico, modelo 3D): pieza fundamental de la nave que llevará al siguiente mundo (todavía sin uso).
- Idea del usuario guardada para más adelante (no implementada): la nave será mejorable; con el Motor Dimensional se fabrica y al principio solo va por tierra y al siguiente mundo nuevo; tras vencer al jefe del Nether podrá ir al Nether, y tras el del End, al End.

## 2026-11-09 — Claude — 8 armas nuevas (tiers 1-3)
- Elegidas por el usuario. Todas heredan de `LongGunItem` (familia HEAVY, sin módulos) salvo la cuchilla:
  - **Revólver** (T1, mesa): tambor de 6 balas cinéticas cargadas una a una, 9 de daño.
  - **Lanzallamas** (T2, `FlamethrowerItem`): automático, cono de fuego de 7 bloques (1,5 de daño cada 2 ticks + 6 s ardiendo, atraviesa enemigos, no paredes ni prende bloques); 100 de combustible por **Depósito de Combustible**.
  - **Ametralladora ligera** (T2, `HeavyGunItem`): 60 balas de rifle, 6 de daño, 10 disparos/s; -15 % de velocidad con ella en la mano.
  - **Francotirador cinético** (T2, `SniperItem`): cerrojo, 5 balas de rifle, 26 de daño, 150 bloques, **mira integrada** (`LongGunItem.integratedScope`, zoom x6,5 con visor).
  - **Cuchilla cinética** (T2, `KineticBladeItem`, espada de inercita, 12 de daño): cada golpe carga (máx. 5, barra cian); llena, clic derecho = tajo de onda en arco (6 bloques, 14 de daño, empuja).
  - **Lanzacohetes** (T3, Ensamblador, `RocketLauncherItem` + `GuidedRocketEntity`): el cohete sigue tu mira mientras lleves el lanzacohetes; explosión potencia 4 sin romper bloques. **Cohete Guiado** en el Ensamblador (2 por receta).
  - **Arco voltaico** (T3, `ArcCasterItem`): rayo que salta en cadena a 5 objetivos (-20 % por salto), 12 descargas por Célula de Impulso.
  - **Minigun** (T3, `MinigunItem`): gira ~1 s antes de disparar (`readyToFire`), 200 balas cinéticas a 20 disparos/s; -35 % de velocidad.
- `LongGunItem`: ganchos `integratedScope()` y `readyToFire()`. **Corregido**: el enfriamiento mínimo de 4 ticks frenaba también a las automáticas (el subfusil disparaba 5/s en vez de 10); ahora es 1 en las AUTO. La minigun no da retroceso mientras gira sin disparar.
- Modelos 3D en `weapons_gen.py` (con fotograma de recarga) y munición 3D. GameTest `moreWeapons` (22 en total, todos pasan).

## 2026-11-09 — Claude — Calidad de las armas: textura propia por arma, rediseños, revólver y minigun
- Crítica del usuario: las armas se veían genéricas, "copy paste" y de mala calidad (solo la pistola inicial se veía bien); el revólver era demasiado grande; la minigun no debe tener el retroceso hacia arriba.
- Causa: todas usaban un atlas compartido de 8x8 con un color plano por material. Nuevo **`tools/gunkit.py`** (el sistema de `pistol_gen.py` generalizado): cada arma tiene su textura `textures/item/gun/<arma>.png` donde cada cara de cada pieza tiene su trozo (2-4 px por unidad, empaquetado automático; las variantes de módulos/recarga comparten textura) y la pinta el **pintor de su material**: acero pavonado con bisel, luz y arañazos, acero pulido con estrías, inercita cepillada, fibra de carbono, polímero punteado, madera con veta, cuero con costura, cobre/latón cepillado, cartuchos estriados, óxido con picaduras, cinta, pintura oliva desconchada, franjas de peligro, cinetrita luminosa y bocas de cañón con ánima; juntas y pasadores distintos en cada cara. `weapons_gen.py` usa el kit (mismas funciones de geometría; `model()` agrupa por arma; `flush()` al final). Se borró el atlas viejo `weapons_t1.png`.
- Rediseños de forma (más piezas y siluetas propias): fusil de asalto (raíl dentado, ranuras, apagallamas, culata telescópica sobre tubo, cargador curvo en dos tramos), subfusil (cuerpo anguloso, bobina con anillos de cobre, cargador inclinado), ametralladora ligera (escudo térmico perforado, tambor lateral, asa, bípode, culata de esqueleto), francotirador (freno de boca grande, torretas de la mira, carrillera, monópode), revólver (a tamaño de pistola, x0,72, tambor estriado que se abre al recargar, cachas de madera), lanzallamas (válvula, manómetro, abrazaderas, llama piloto), lanzacohetes (bocinas, guía láser, asa, mira lateral), minigun (anillos, eje, rejillas del motor, cinta).
- **Minigun**: 3 fotogramas de giro de los cañones (propiedad `tecnocinetico:spin`, más rápida a plena velocidad); sin retroceso hacia arriba: el arma vibra y se apoya contra el cuerpo mientras gira, y la cámara tiembla en todas direcciones.

## 2026-11-09 — Claude — Lanzallamas real, minigun a dos manos, machete, menú creativo e identidad de las armas
- **Lanzallamas**: nueva partícula `FLAME_STREAM` (`client/FlameStreamParticle`, texturas `particle/flame_stream_0..3`): gotas de combustible ardiendo que salen de la boquilla con velocidad, caen en arco por su peso, se frenan, crecen y pasan de blanco-amarillo a naranja, rojo y humo que sube; brillan en la oscuridad y se esparcen al tocar el suelo. El servidor las lanza con `sendParticles(count 0)` (velocidad exacta). Sin retroceso (solo un temblor leve por la presión mientras dispara) y rugido propio sintetizado (`sound_gen.generate_flame`, `item.flamethrower.roar`) en vez del sonido del blaze.
- **Menú creativo** reorganizado: Máquinas y equipo, Armas (con sus módulos), Armaduras, Munición y cargadores, Materiales —cada una ordenada por tier 1→3— y Mundo.
- **Minigun** a dos manos: agarradera metálica en D moleteada encima del motor para la mano delantera, empuñadura trasera con gatillo, batería trasera, corona dentada en los cañones (siguen girando).
- **Machete** de verdad: hoja que se ensancha hacia la punta, lomo recto, un filo, punta recortada, virola, cachas de madera con remaches de latón y culata en gancho. Vista de inventario en diagonal como una espada.
- **Identidad por arma**: escopeta de caño (tubos oxidados, abrazaderas de manguera, cinta, tablón clavado), rifle de cerrojo (madera hasta la boca, abrazaderas, alza de hoja, anillas, bola de la palanca), corredera táctica (banda ventilada, guardamanos estriado, linterna, anillo fantasma, polímero), semiautomático (tapa de madera del tubo de gases, bayoneta plegable, guía de peines, diópter), rifle de riel bullpup (raíles al aire con canal luminoso, condensadores laterales, batería tras la empuñadura), lanzagranadas de tambor con 6 recámaras y alza de escalera, cañón de impulso (anillos emisores escalonados, aletas disipadoras, tubos de refrigeración), arco voltaico (horquilla de Tesla, aisladores de porcelana, bobina en vidrio, bornes) y cuchilla cinética (espada con acanaladura luminosa y guarda con emisor). `gunkit` gana los materiales `ceramic` y `glass`.

## 2026-11-09 — Claude — Parpadeo del machete (z-fighting) y sonido propio para cada arma
- **Parpadeo**: el machete tenía piezas con caras en el mismo plano mirando al mismo lado (óxido y vena de cinetrita sobre la hoja, lomo y hoja en la punta, mango y gancho) y el juego alternaba cuál dibujar. Nuevo `tools/check_zfight.py` (encontró el mismo problema, en zonas pequeñas, en casi todas las armas, la pistola, los cargadores y el jetpack). `gunkit.resolve_zfight` adelanta 0,015 la pieza más pequeña por la cara repetida; lo usan `gunkit.model`, `pistol_gen.py` y `ammo_gen.py`. Ahora no queda ninguna.
- **Sonidos**: del mismo paquete CC-BY de la pistola ("Gunshot Sounds", Tabasco) se usan las grabaciones de Mosin, SKS y escopeta. Revólver (CZ más grave y con golpe), escopetas (la de caño más grave), rifle de cerrojo + sonido real del cerrojo (también en el francotirador), francotirador (Mosin más grave con cola larga), semiautomático (SKS), subfusil, fusil de asalto y ametralladora (versiones cortas para fuego automático), minigun (chasquido muy corto + arranque del motor propio). Sintetizados: riel (chasquido + "tiuuu" de los raíles), impulso (golpe de presión grave + barrido), arco voltaico (chispa + zumbido), lanzagranadas ("tump" de tubo), lanzacohetes (expulsión + motor que se aleja) y tajo de la cuchilla. Se quitaron los sonidos prestados (rayo, fuegos artificiales, Anclador, motor de la nave). El lanzallamas ya no suena además como pistola. Créditos en `CREDITOS_SONIDOS.md`.

## 2026-11-09 — Claude — Minigun agarrada por el asa de arriba
- Pedido del usuario: la minigun se agarra por arriba (como las miniguns de mano), no por una empuñadura inferior. Se quitó la empuñadura y el gatillo de abajo; el asa en D tiene ahora un gatillo de palanca dentro y un seguro rojo encima. Todo el modelo se traslada (`MINI_SHIFT`, función `moved`) para que el asa quede justo donde la mano agarra las armas largas: el arma cuelga bajo la mano. En primera persona se sube 5,5 px (`MINIGUN_DISPLAY`) para que siga a la vista.

## 2026-11-09 — Claude — Máquinas eléctricas (fase 1): base común, plomo/estaño/titanio, Refinador, Cargador y Fabricador
- Pedido del usuario: Fabricador de munición, Cargador de células, rediseño de la Prensa Automática, Refinador Cinético, un laboratorio químico y un reactor estilo Techguns (con líquidos; reactor = cámara de reacción y también generador), y los metales plomo, titanio y estaño integrados en las recetas. Se hace por fases; esta es la 1.
- **Base común** `machine/`: `MachineKind` (huecos, flecha, capacidad), `ElectricMachineBlockEntity` (batería FE por cualquier cara, entradas por arriba/lados, salidas por abajo, progreso, luz de estado, energía sincronizada /10), `ElectricMachineBlock`, `MachineMenu` + `client/MachineScreen` (una interfaz por máquina registrada en `ModMenus.machine(kind)`), `MachineBlockEntities`, `MachineRecipes`.
- **Refinador Cinético**: mena en bruto -> 2 polvos + subproducto con probabilidad (hierro->titanio, cobre<->oro, plomo<->estaño, titanio->hierro, cinetrita->esquirla...); también chatarra -> polvo de hierro. Los polvos se funden en horno/alto horno.
- **Cargador de Células**: célula de impulso vacía -> llena (8.000 FE), gadgets del Equipo Táctico (20 FE por punto de batería) y cualquier objeto con batería FE; lo lleno pasa solo a la salida.
- **Fabricador de Munición**: 3 ingredientes en cualquier orden -> munición en lote (balas cinéticas, de rifle, cartuchos, proyectiles de riel con titanio, granadas). Ya usa plomo.
- **Metales**: plomo (y -48..48), estaño (y -16..96), titanio (y -64..-8, pico de hierro): mena normal y de pizarra, en bruto, lingote, pepita, bloque; etiquetas `forge:` (compatibles con otros mods). 10 polvos. Todo generado por `tools/metals_gen.py`; interfaces por `tools/machine_gui_gen.py`. Recetas de las máquinas en tier 2 (el Cargador usa por fin la Resistencia 330 Ω).
- GameTests `refinerMakesDust`, `chargerFillsCellsAndGadgets`, `fabricatorMakesAmmo`. La prueba del enjambre va en su propio turno (`batch = "enjambre"`): al moverse la distribución de las pruebas, los enemigos de otra la distraían. 25 pruebas, todas pasan.

## 2026-11-09 — Claude — Uranio y Cámara de Reacción (titanio y uranio solo se procesan ahí)
- Pedido del usuario: faltaba el uranio, y el titanio y el uranio solo deben poder procesarse "en el reactor". Se adelantó la **Cámara de Reacción** (fase 2).
- **Uranio**: mena normal y de pizarra (brillan un poco, y -64..-24, escasa, pico de hierro), en bruto, lingote, pepita y bloque (brilla). Etiquetas forge.
- **Titanio y uranio sin horno ni Refinador**: se borraron las recetas de horno/alto horno del titanio (en bruto, mena, polvo) y el Refinador ya no acepta titanio. El polvo de titanio (subproducto del hierro) también va a la Cámara. Su descripción lo avisa.
- **Cámara de Reacción** (`ReactionChamberBlockEntity`, `client/ReactionChamberScreen`): 100.000 FE, 150-320 FE/tick. Cada material resuena a una **frecuencia** y una **intensidad** (1-10) que se ajustan con botones (`clickMenuButton`, sin paquetes propios). Barra de **resonancia** (lo cerca del ajuste, -12 % por punto de error) y de **estabilidad**: exacto = avanza y se estabiliza; a 1 punto = mitad de velocidad y pierde estabilidad; más lejos = se detiene y la pierde deprisa (~17 s); a 0 la carga se desintegra (se pierde una unidad, chispas y humo). Recetas: titanio en bruto (4/6), menas de titanio (4/8, x2), polvo de titanio (4/3), uranio en bruto (7/5), menas de uranio (7/7, x2); subproducto: pepitas.
- La base de máquinas admite datos extra para la interfaz (`MachineKind.extraData`, `getExtra/setExtra`) y botones (`onButton`).
- Receta de la Cámara: placas de inercita, vidrio tintado, mecanismos de precisión, bloque de redstone, acoplador y **bloques de plomo** (blindaje). GameTest `reactionChamberOnlyWhenTuned` (26 pruebas, todas pasan).

## 2026-11-09 — Claude — Radiación del uranio y lingotes estilo vanilla
- **Radiación** (pedida): efecto `RadiationEffect` (daño propio `tecnocinetico:radiation` que ignora la armadura y no empuja, + hambre; nivel I cada 3 s, II cada 1,75 s, III cada 1 s). `RadiationEvents` mide cada segundo la exposición del jugador: uranio que lleva encima (en bruto, lingote, mena = 1; bloque = 9; pepita = 0,12) y bloques de uranio (6) o menas (0,6) a 3 bloques, menos con la distancia. Nivel I desde 0,5, II desde 8, III desde 32. Al alejarse se pasa en 4 s. Los objetos de uranio avisan "☢ Radiactivo". Icono propio. Mensaje de muerte propio.
- **Lingotes**: el usuario los veía raros (eran el lingote de inercita de 128 px recoloreado). Ahora plomo, estaño, titanio y uranio tienen lingote y mena en bruto en pixel art de 16 px estilo vanilla (`metals_gen.ingot_tex` / `raw_chunk`: prisma con aristas de pendiente 1:2, arista brillante, cara frontal y contorno).
- GameTest `uraniumIsRadioactive` (27 pruebas, todas pasan).

## 2026-11-09 — Claude — Lingotes idénticos a los de hierro vanilla (teñidos)
- El usuario quería que los lingotes fueran literalmente como el de hierro de Minecraft, con el color de cada metal. Ahora los modelos de lingote (plomo, estaño, titanio, uranio, cinetrita, inercita, piroxita, nulita), pepitas y menas en bruto de los metales nuevos usan la textura vanilla (`minecraft:item/iron_ingot`, `iron_nugget`, `raw_iron`) y se tiñen en el cliente (`client/MetalColors`, `RegisterColorHandlersEvent.Item`). No se copia ninguna imagen de Mojang. Los colores de la mena en bruto compensan el tono beige del hierro en bruto.
- `metals_gen.py` escribe esos modelos (`vanilla_tinted`) y borra las texturas propias de lingote/pepita/en bruto de los metales nuevos. Las imágenes viejas de cinetrita/inercita/piroxita/nulita se conservan (las usa `armor_t3_gen.py` como base), pero ya no las usa ningún modelo.

## 2026-11-09 — Claude — Recetas de las máquinas en JEI
- Pedido del usuario: ver en JEI las recetas de las máquinas nuevas. Las de horno/alto horno (polvos, metales) y crafteo (máquinas, pepitas, bloques) ya salían solas por ser recetas vanilla; faltaban las de las máquinas, que están en código.
- `compat/jei/MachineRecipeCategory`: una categoría por máquina (Refinador, Cargador, Fabricador, Cámara de Reacción) con su bloque como catalizador. Muestra entradas, salida y subproducto (probabilidad en su ventana emergente), tiempo y energía; la Cámara indica la frecuencia e intensidad de cada receta; el Cargador lista la célula de impulso y cada gadget. Páginas de información para el titanio (solo Cámara) y el uranio (radiactivo).

## 2026-11-09 — Claude — Laboratorio Químico con líquidos (ácido sulfúrico y refrigerante)
- Orden pedido por el usuario a partir de aquí: Laboratorio Químico -> reactor generador -> protección antirradiación -> metales en recetas + rediseño de la Prensa Automática.
- **Líquidos** (`fluid/ModFluids`, clase `FluidSet`: tipo, fuente, flujo, bloque y cubo): **ácido sulfúrico** (amarillo verdoso; su bloque daña 2 cada medio segundo a quien esté dentro) y **refrigerante** (azul, para el futuro reactor). Usan la textura del agua vanilla teñida; cubos con el modelo `forge:fluid_container` teñido (`DynamicFluidContainerModel.Colors`); capa translúcida.
- **Laboratorio Químico** (`ChemicalLabBlockEntity`, `client/ChemicalLabScreen`): 2 ingredientes en cualquier orden + tanque de entrada (8.000 mB) -> producto y/o tanque de salida (8.000 mB). Tuberías/bombas de Create: lo que entra va al tanque de entrada, lo que se saca sale del de salida; con cubos, clic derecho al bloque (llena la entrada o vacía la salida). La interfaz dibuja los líquidos con su textura y color, con su nombre y cantidad al pasar el ratón.
- Recetas (`MachineRecipes.LAB`): agua + 2 pólvora -> 1.000 mB de ácido; agua + 4 bolas de nieve + lapislázuli -> refrigerante; **lixiviación**: mena en bruto + 250 mB de ácido -> 3 polvos (el Refinador da 2; inercita/piroxita/nulita gastan 500 mB); 2 chatarras + 100 mB -> 3 polvos de hierro. Titanio y uranio siguen siendo solo de la Cámara.
- Receta del laboratorio con **estaño** (soldadura): lingotes de estaño, soporte para pociones, caldero, placas de inercita y servo. JEI: categoría propia con los líquidos. GameTest `chemicalLabMakesAcidAndLeaches` (28 pruebas, todas pasan).

## 2026-11-09 — Claude — Fuera la magia (glifos rúnicos) y Laboratorio Químico en 3D
- El usuario: el mod es de **tecnología**, no de magia; los glifos rúnicos venían de una idea vieja que se coló. Eliminados: los 4 bloques de glifo (`ancient_alloy_tl/tr/bl/br`, Zyr/Vex/Kael/Oth: registros, estados, modelos, botín, etiquetas, textos y pestaña), el **sello rúnico** que tenía la chapa `ancient_alloy_plating` (se veía en el Bloque de Aleación Antigua y en los lados del Ensamblador y de todas las máquinas) y el glifo grabado en la pistola (ahora una placa de número de serie). Nueva chapa limpia generada por `tools/plating_gen.py` (placas con bisel, remaches, arañazos y óxido). En mundos viejos, los bloques de glifo colocados desaparecen. Documentado en DISENO como decisión.
- **Laboratorio Químico en 3D** (inspirado en el de Techguns, diseño y texturas propios): armario con panel de control y rejilla, dos tanques de vidrio con ácido y refrigerante, matraz con mezcla verde, tuberías de cobre con válvula y luz de estado. `tools/lab_model_gen.py` (atlas 64x64 por zonas, render translúcido). `ElectricMachineBlock` admite `fullCube = false` (noOcclusion).

## 2026-11-09 — Claude — Botones del Laboratorio Químico: vaciar tanques e intercambiar
- Pedido del usuario: una ✕ bajo cada tanque para vaciarlo (el líquido se pierde) y un botón ⇄ para intercambiar los líquidos de entrada y salida (p. ej. pasar el ácido recién hecho a la entrada sin cubos). `ChemicalLabBlockEntity.onButton` (BTN_CLEAR_IN/OUT, BTN_SWAP) vía `clickMenuButton`; reinicia el progreso. Los tanques de la interfaz pasan a 16x44 para dejar sitio a los botones. El GameTest del laboratorio usa ahora vaciar + intercambiar.

## 2026-11-09 — Claude — Reactor de Fisión y Reservorio Universal
- **Reactor de Fisión** (`FissionReactorBlockEntity`, `client/FissionReactorScreen`): quema **Barras de combustible de uranio** (3 lingotes de uranio + 6 de titanio; 24.000 ticks a plena potencia) y genera hasta **600 FE/t**, que empuja solo a los vecinos (2.000 FE/t por cara; batería de 200.000 que solo se vacía hacia fuera). **Barras de control** 0-100 % (botones). Calor: +4 °/t al 100 %; refrigerante quita hasta 6 °/t (1 mB cada 2 °), agua hasta 3 °/t (1 mB por grado), pasivo 0,4 °/t. Alarma a 900°, **fusión a 1000°: explosión de potencia 6 que rompe bloques** y deja magma. Con la batería llena se pausa. Mientras quema irradia (8 en `RadiationEvents`). Sale la **Barra agotada** (radiactiva, 5) que se reprocesa en la Cámara de Reacción (frecuencia 8, intensidad 9 -> lingote de uranio + pepita de titanio). Refrigerante/agua por cubos o tuberías (`FluidMachine`, interfaz común con el laboratorio).
- **Reservorio Universal** (`reservoir/`): guarda cualquier líquido, varios a la vez, en cualquier cantidad (contador de 64 bits por líquido). Tuberías/cubos meten cualquier líquido; sale el elegido en la interfaz (lista con icono, nombre y cantidad; clic = elegir salida, ✕ = desechar; rueda para desplazar). Se sincroniza al cliente cada 10 ticks como mucho. Al romperlo conserva el contenido (botín `copy_nbt` -> `BlockEntityTag`) y su descripción lo muestra. No acepta líquidos con NBT (no perder datos). Receta: titanio, vidrio y caldero.
- Base de máquinas: `isLit()` (la luz del reactor = quemando), `Battery.produce`, `FluidMachine` para los cubos; `serverTick` sale si el bloque desapareció (explosión). JEI: páginas de información del reactor y del reservorio; el reprocesado sale en la Cámara de Reacción. GameTests `reactorGeneratesAndStaysCool`, `reservoirStoresAnything` (30 pruebas, todas pasan).

## 2026-11-09 — Claude — Celda Universal de Fluidos (en lugar del bloque Reservorio)
- Malentendido: el usuario quería la **Celda Universal de Fluidos** de IndustrialCraft 2, no un bloque. Se borró el Reservorio Universal (`reservoir/`, pantalla, recursos, receta, botín) y se hizo `fluid/UniversalCellItem`: 1 cubo de **cualquier** líquido (vanilla, del mod o de otros mods), se apila hasta 64, clic derecho recoge una fuente o la vierte, funciona con máquinas/tuberías (`FluidHandlerItemStack`). Modelo `forge:fluid_container` con textura propia (casquillos de estaño, vidrio, máscara y brillo): dibuja el líquido que lleva. El nombre muestra el líquido. Receta: 4 estaño + panel de vidrio -> 4 celdas. GameTest `universalCellHoldsAnyFluid`.
- Plan pedido a continuación: **Ensamblador Industrial** 3x3x3 (se despliega de una vez; brazos que se ven trabajando y objetos visibles) que fabrica lo complejo, empezando por el **reactor 9x9x6** que se despliega desde un kit (núcleo con las barras visibles).

## 2026-11-09 — Claude — Estructuras grandes: Ensamblador Industrial 3x3x3 y Reactor de Fisión 9x9x6 (kits que se despliegan)
- Pedido del usuario: reactor de 9x9 (no construirlo bloque a bloque como en Techguns) y un ensamblador que fabrique lo más complejo del mod, viendo los objetos mientras se procesan. Elegido: **kits que se despliegan** de una vez; ensamblador 3x3x3; reactor 9x9 de base y 6 de alto.
- **Base de estructuras** (`structure/`): `MultiblockTemplate` (plano por capas con caracteres; rotación según hacia dónde mira el jugador; comprueba que el volumen esté libre), `StructureKitItem` (despliega delante del jugador, centrado; si algo estorba avisa qué y dónde), `StructurePartBlock` + `StructurePartBlockEntity` (pieza que recuerda su núcleo: clic, energía, líquidos y objetos van al núcleo; puede ser invisible), `MultiblockMachineBlock` (núcleo; al romper cualquier pieza se desmonta todo y suelta el kit + inventario; la fusión del reactor no suelta kit), `Structures` (planos).
- **Ensamblador Industrial** (`IndustrialAssemblerBlockEntity`): 9 ingredientes en cualquier orden -> producto; 200.000 FE. Receta inicial: **kit del Reactor de Fisión** (16 bloques de plomo, 32 titanio, 24 vidrio, 2 Procesadores del Núcleo, 8 mecanismos, 6 servos, 16 placas de inercita, 8 bloques de cobre, 4 de redstone; 60 s a 400 FE/t). Modelo 3x3x3 dibujado por el núcleo (coordenadas -16..32): base con franja de peligro, columnas, pórtico con raíl y foco, mesa de trabajo, pared de maquinaria, consola con pantalla y luz. **Renderizador** (`client/IndustrialAssemblerRenderer`): ingredientes sobre la mesa, holograma del producto que crece con el progreso, **dos brazos robóticos** (modelo aparte) que se mueven y chispas. Se fabrica con el Ensamblador de Armas + titanio, pistones, mecanismos y un Procesador del Núcleo.
- **Reactor de Fisión 9x9x6**: el bloque `fission_reactor` es ahora el núcleo (sin objeto propio). Suelo y muros de blindaje, escotilla con radiación, ventanas en los 4 lados, **vasija de vidrio 5x5** con el núcleo abajo, tejado con claraboya y respiraderos. **Renderizador** (`client/FissionReactorRenderer`): la barra que quema brilla en el centro de la vasija (late con la potencia) y las que esperan (hasta 8) la rodean apagadas. Refrigerante, energía y barras entran/salen por cualquier pieza.
- Las máquinas pueden sincronizar su contenido con el cliente (`syncsToClient`, cada 5 ticks). Generador `tools/structures_gen.py`. JEI: categoría del Ensamblador Industrial. GameTests `assemblerDeploysBuildsAndDismantles` y `reactorStructureDeploys` (turno propio). 32 pruebas, todas pasan.

## 2026-11-09 — Claude — El reactor reparte su energía por toda la estructura
- Al preguntar el usuario cómo se le da energía al reactor (no se le da: la genera), se vio un fallo: solo empujaba energía a los vecinos del núcleo, que está escondido dentro de la vasija. Ahora `FissionReactorBlockEntity.push` calcula las caras exteriores de la estructura 9x9x6 (una vez) y cada 2 s busca cables/máquinas pegados por fuera que acepten energía; cada tick les reparte hasta 2.000 FE/t. Los cables también pueden sacar energía de cualquier pieza. El GameTest del reactor comprueba que un Cargador pegado al muro por fuera se carga.

## 2026-11-09 — Claude — Franja de estado en todas las máquinas y arreglo de la Cámara de Reacción
- El texto de estado (sin electricidad, trabajando, listo...) se montaba sobre otros textos o partes del diseño. Ahora todas las interfaces de máquinas (prensa automática, Ensamblador de Armas y todas las de `MachineScreen`) miden 178 px: el inventario baja 12 px y en el hueco hay una **franja oscura de estado** (y 72..83) donde se escribe, en colores claros. `tools/status_strip.py` la añade en los tres generadores de interfaces; `MachineScreen.status()` la sobreescriben la Cámara (inestable), el Laboratorio y el Reactor (genera/sobrecalentamiento/apagado).
- **Cámara de Reacción**: sin energía seguía perdiendo estabilidad (y podía desintegrar la carga). Ahora sin energía el haz está apagado y nada cambia. GameTest con una cámara sin energía mal ajustada que conserva la carga.

## 2026-11-09 — Claude — El reactor se ve como UNA sola máquina
- El usuario: el chiste de desplegarlo de una vez es que se vea uniforme, no como un conjunto de bloques. Ahora la estructura 9x9x6 es maciza de piezas **invisibles** (`SegmentedPartBlock`, bloque `reactor_shell`) y el aspecto lo da un **modelo continuo** diseñado entero (`tools/reactor_model_gen.py`): zócalo, franja de peligro corrida, columnas, blindaje en paneles grandes sin juntas por bloque, escotilla con el símbolo de radiación, ventanas enmarcadas, carteles, panel de control, tuberías de cobre, luces cian, tejado estriado con claraboya sobre la vasija y 4 respiraderos; dentro, la vasija de vidrio con las barras (renderizador). Como un modelo no puede pasar de 3 bloques, se trocea en **18 modelos de 3x3x3** que dibujan los centros de cada bloque de 3x3x3 (propiedad `segment` puesta al desplegar con `MultiblockTemplate.withPartState`; el núcleo dibuja el trozo 5). Las UV se calculan con la posición real en el reactor, así que los trozos encajan sin costuras. Se borraron las piezas visibles anteriores (blindaje, escotilla, ventana, vasija, respiradero).
- Nuevo `tools/render_zbuffer.py`: vista previa con búfer de profundidad para modelos grandes (render_model.py se confunde con tantas caras).

## 2026-11-09 — Claude — Parpadeo del Ensamblador, partículas y sonidos de las máquinas, Cámara de Reacción 2x2x2
- **Parpadeo** en la parte baja del frente del Ensamblador Industrial: la franja de peligro coincidía con las columnas delanteras (y el foco con la viga). `structures_gen` y `reactor_model_gen` pasan ahora sus elementos por `gunkit.resolve_zfight` (que, si la pieza pequeña se saldría de -16..32, mete un poco la grande). `check_zfight.py` revisa también `models/block` (ignora las menas: su capa encima es a propósito).
- **Efectos de trabajo** (`ElectricMachineBlockEntity.effects`, solo trabajando y con energía; el reactor, mientras genera): sonidos propios sintetizados (`sound_gen.generate_machines`: refinador moliendo, cargador zumbando, fabricador troquelando, cámara resonando, laboratorio burbujeando, reactor retumbando con contador Geiger, ensamblador con servos y chispas) y partículas (polvo de la mena, chispas eléctricas, humo y chispas del troquel, chispas cinéticas en el emisor, burbujas y vapores, vapor por los 4 respiraderos del reactor). Ayuda `local(u, v, w)` para situar efectos en estructuras.
- **Cámara de Reacción 2x2x2** (la que procesa el uranio y el titanio): ahora es una estructura que se despliega desde su kit (`reaction_chamber`, la receta de siempre da el kit), con modelo único (`tools/chamber_model_gen.py`, mismo sistema que el reactor): base con franja de peligro, columnas, paneles claros, mirilla con el soporte de la muestra, panel de control con pantalla y diales y luz de estado, emisor del haz con bobinas en el techo y tuberías. **Renderizador** (`client/ReactionChamberRenderer`): la carga flota dentro (se ve por la mirilla), gira más deprisa cuanto mejor la resonancia, y el haz cian baja del emisor mientras trabaja. GameTest `reactionChamberDeploys` (33 pruebas, todas pasan).

## 2026-11-09 — Claude — Animación del Ensamblador Industrial y traje antirradiación
- **Ensamblador sin animación**: el cliente recibía el progreso pero no la duración total (`maxProgress` no se guardaba en el NBT), así que para él nunca estaba trabajando y los brazos no se movían. Ahora `ElectricMachineBlockEntity` guarda `max_progress`.
- **Equipo de protección** (`Tier2ArmorItem.Kind.HAZMAT`): casco, traje, pantalones y botas antirradiación, forrados de plomo (piezas de cuero rodeadas de lingotes de plomo; el casco lleva un panel de vidrio de visor). Cada pieza quita un 20 % de la radiación (`RadiationEvents`); el traje completo la anula y protege del ácido sulfúrico. Poca protección contra golpes y un -2 % de velocidad por pieza (el plomo pesa). Texturas propias que cubren todo el cuerpo (`tools/hazmat_gen.py`): amarillo con pliegues, visor con filtro, bandas reflectantes, dosímetro, guantes y suelas de goma. El GameTest de radiación comprueba las piezas y el traje completo.

## 2026-11-09 — Claude — Armaduras en 3D (estilo Techguns)
- El usuario veía las armaduras genéricas y quería las de combate en 3D como en Techguns; eligió **todas en 3D** y estilo **militar realista** para las de combate.
- `client/Armor3DModels`: cada set tiene un modelo por pieza (casco; pecho + brazos; pantalones; botas) hecho de cubos que sobresalen del cuerpo, leído de `assets/tecnocinetico/armor_models/<set>.json`, con textura `textures/models/armor/3d/<set>.png`. Se construye la primera vez que se dibuja y se vacía al recargar recursos (F3+T). `Tier2ArmorItem` y `ScrapArmorItem` lo usan (`initializeClient` + `getArmorTexture`).
- `tools/armor3d_gen.py` define los 11 diseños (piezas del lado derecho, el izquierdo se refleja solo) y pinta cada cara según su material (placa con bisel y remaches, tela con trama, correas con costura, bolsillos con solapa, visores con brillo, luces, óxido, rejillas). Combate Mk I (portaplacas, cargadores, casco con gafas, rodilleras), Mk II (casco con visor y cascos de radio, hombreras en capas, antebrazos, placas de muslo, espinilleras), Mk III (casco cerrado con visor en T luminoso, mochila de energía, guanteletes, pistones de rodilla y tobillo); chatarra (olla con asas y gafas de soldar, neumático, cuerdas), inercita (placas macizas, cresta, rendija), táctica (soporte de visión nocturna, chaleco negro), exoesqueleto (barras, columna, servos), núcleo (blanca, halo, núcleo y generador), piroxita (aletas de calor, grietas incandescentes), nulita (cuernos y hombreras en punta) y antirradiación (capucha, visor grande, filtro, botella de aire). Con una carpeta de vista previa genera maniquíes para `render_zbuffer.py`.

## 2026-11-09 — Claude — Iconos de las armaduras a juego (modelo 3D en el inventario)
- Los iconos planos de las armaduras no casaban con los diseños 3D. Ahora `tools/armor3d_gen.py` escribe también el modelo de inventario de cada pieza (`models/item/<set>_<pieza>.json`): los mismos cubos y la misma textura que la pieza puesta, de frente y algo girada, escalada para caber en la casilla (como las armas: el usuario prefiere el modelo 3D a los iconos planos). `weapons_gen.py` ya no escribe modelos planos de armaduras.
- Arreglo: los iconos se veían **morados y negros** porque la textura de la armadura (`textures/models/armor/3d/`) no estaba en el atlas de bloques/objetos (solo entran `block/` e `item/`). Se añadió `assets/minecraft/atlases/blocks.json` con esa carpeta, y `check_models.py` avisa ahora de texturas fuera del atlas.

## 2026-11-09 — Claude — Plomo, estaño y titanio en las recetas de siempre
- **Plomo** (munición y pilas): balas cinéticas = 2 esquirlas + cobre + 2 pepitas de plomo (antes 4 esquirlas + cobre); balas de rifle y cartuchos llevan una pepita de plomo (en vez de pepita de hierro / chatarra); pilas del visor, del propulsor y del impulsor de esquiva llevan una pepita de plomo; la Célula de Impulso del Ensamblador lleva 2 lingotes de plomo.
- **Estaño** (soldadura): el Sustrato Lógico de Pizarra se prensa con estaño en vez de cinetrita.
- **Titanio** (solo tier 3, porque sale de la Cámara de Reacción, que se fabrica en tier 2): rifle de riel, fusil de asalto, lanzagranadas, lanzacohetes, minigun, proyectiles de riel y las armaduras del Núcleo y de combate Mk III (2-3 lingotes por pieza).

## 2026-11-09 — Claude — Prensa Automática al estilo Create y armaduras sin parpadeo
- **Prensa Cinética Automática** rediseñada (`tools/press_model_gen.py`): deja de ser un cubo; base con rejillas y manómetro, franja de peligro, soporte de la pieza, cuatro columnas con remates de latón, cabecera con el pasante del eje y luz de estado. El **cabezal** es un modelo aparte que mueve `client/AutoPressRenderer`: baja poco a poco y golpea cada segundo mientras trabaja (chispas, humo y golpe metálico en el servidor); los ingredientes se ven sobre el soporte y, al terminar, la pieza fabricada. La prensa envía su contenido y progreso al cliente cada 4 ticks; el bloque usa noOcclusion.
- **Armaduras 3D**: había caras coplanares (parpadeo) entre cubos de la misma pieza; `armor3d_gen.fix_zfight` infla un poco la pieza más pequeña (sin tocar la UV). `check_zfight` ya no encuentra ninguna en todo el mod.

## 2026-11-09 — Claude — Nuevos modelos: cinetrita, piroxita y nulita en bruto, fragmento, resistencia y transductor
- **En bruto** (cinetrita, piroxita, nulita): como los metales nuevos, el hierro en bruto vanilla teñido (`client/MetalColors`, colores compensados; modelos de `metals_gen.py`).
- **Fragmento de cinetrita, Resistencia 330 Ω y Transductor Piezo-Cúprico**: modelos 3D en el inventario (`weapons_gen.py`, textura propia por objeto con `gunkit`): racimo de cristales cian sobre roca; resistencia con extremos abombados, bandas naranja-naranja-marrón-dorado y patas; disco de cobre octogonal con cerámica, electrodo, punto de cinetrita y cables rojo y negro.
- **Cambio (a pedido del usuario)**: fragmento, resistencia y transductor vuelven a **arte plano 16x16** (prefiere arte normal en materiales y componentes pequeños; 3D solo en armas, armaduras y máquinas). Nuevo `tools/parts_art.py`: cristal cian en diagonal, resistencia beige en diagonal con bandas y patas, disco de cobre con cerámica, electrodo y cables. Se quitaron sus modelos 3D de `weapons_gen.py`.

## 2026-11-09 — Claude — La cinetrita se ve como cristal, no como metal
- **Cinetrita en Bruto**: trozo de roca con puntas de cristal cian (ya no el hierro en bruto teñido).
- **Cristal de Cinetrita** (id `cinetrite_ingot`, se conserva para no romper recetas ni mundos): cristal tallado (prisma hexagonal con dos puntas y destello), ya no el lingote vanilla teñido.
- Arte en `tools/parts_art.py`; se quitaron de `metals_gen.py` (OLD_INGOTS y en bruto) y de `client/MetalColors`.

## 2026-11-09 — Claude — El mod es para multijugador
- El usuario lo jugará con amigos. Revisión rápida: paquetes validados en el servidor, capacidades sincronizadas (entrar, reaparecer, dimensión, seguimiento), efectos de armas y máquinas enviados desde el servidor, menús con distancia, estado estático con clave por dimensión/UUID. No se encontraron fallos. Regla añadida en AGENTS.md §4 y DISENO.md.

## 2026-11-10 — Claude — Fuego amigo y botón "+" de JEI en las máquinas
- **Fuego amigo** (`rules/FriendlyFire`): regla general, por defecto desactivada. En LAN se elige con un botón nuevo en la pantalla "Abrir en LAN" (solo ahí; se aplica si de verdad se abre). En servidor dedicado: `serverconfig/tecnocinetico-server.toml`. Desactivado, ningún jugador hiere a otro (armas, golpes, proyectiles, explosiones) y el lanzallamas/cuchilla/cañón de pulso/rifle de riel tampoco queman ni empujan a compañeros. GameTest nuevo (34 pasan).
- **JEI "+"**: pasar la receta a las máquinas (refinador, cargador, fabricador, cámara de reacción, laboratorio, ensamblador industrial, prensa automática y ensamblador de armas), con cantidades.

## 2026-11-10 — Claude — Revisión externa: errores confirmados y arreglados
- **Jetpack en servidor dedicado**: vanilla expulsaba por "volar" (allow-flight=false). Mientras empuja se reinicia `aboveGroundTickCount` (`gear/FlightKick`, reflexión con nombre SRG `f_9737_`). La nave no tenía el problema (sin gravedad: vanilla no la revisa; y un pasajero no se comprueba).
- **Rifle de Riel**: la carga ya no la dicta el cliente: `RailChargePacket` al empezar; el servidor limita la carga al tiempo real (+3 ticks).
- **Ensamblador de Armas**: recetas con los mismos tipos (Lanzagranadas/Lanzacohetes/Minigun, cascos/pantalones de Piroxita, Nulita y Mk III, Rifle de Riel/Peto del Núcleo) → gana la más exigente que se cumpla; con las cantidades justas (o el "+" de JEI) sale cada una. GameTest que lo prueba con todas.
- **Jefe en Pacífico**: si la Araña de Asedio se descarta sin morir, la consola se reinicia y la barrera se abre.
- **Reactor**: ahora sí irradia (busca núcleos encendidos a 12 bloques; antes buscaba a 3 y el núcleo queda a ≥5).
- **Recarga del Impulsor de Esquiva** con clic derecho: faltaba el cinturón.
- **Prensa Automática**: espera 1 s con la receta estable antes de empezar y reinicia el progreso si cambia (tolvas). Sigue siendo cierto que si falta el cobre los cristales solos se convierten en fragmentos (anotado en PENDIENTES).
- **Caza del Núcleo**: el choque solo cuenta si hay algo sólido delante (el lag ya no da daño fantasma); al destruirse suelta los restos con 15/150 de casco.
- **Menores**: la resonancia de la Cámara llega al cliente; las máquinas y la prensa solo se sincronizan si trabajan o cambió algo; R con un arma larga en la mano secundaria no la recarga; gadgets sin Reparación por yunque; los kits no se despliegan encima de jugadores o criaturas.
- ARQUITECTURA (registros) al día. 35 GameTests pasan.


## 2026-11-10 — Codex — Revisión del estado actual
- Revisadas las instrucciones, documentación, controles de red, disparo, menú común de máquinas y despliegue de estructuras. Sin cambios en las mecánicas.
- Registrados en PENDIENTES dos fallos de validación del servidor: disparo normal que evita la carga del Rifle de Riel y cadencia automática que permite varios disparos de minigun en el mismo tick. Hallazgos por lectura de código; no reproducidos con un cliente modificado.
- Validación: compileJava + runGameTestServer, 35 pruebas requeridas superadas y BUILD SUCCESSFUL; tools/check_models.py sin errores. Falta valoración visual y equilibrio jugando en supervivencia/multijugador.

## 2026-11-10 — Codex — La Araña de Asedio y los drones no se atacan
- Corregido el fuego entre jefe y drones: `isAlliedTo` mutuo, rechazo de objetivos aliados y bloqueo del daño atribuido a la otra entidad antes de aplicar daño o registrar represalias. Incluye las explosiones de los misiles del jefe y funciona también con drones ya existentes.
- `CoreShots` ignora aliados al buscar impactos; `ShipMissileEntity` no colisiona con aliados de su propietario. Un dron interpuesto ya no recibe los tiros del jefe ni interrumpe su trayectoria hacia el enemigo, y viceversa.
- GameTest `siegeSpiderAndDronesAreAllies`: daño cuerpo a cuerpo, balas, explosión atribuida al jefe, objetivos, agresor de represalia, disparos con aliados interpuestos en ambos sentidos y vulnerabilidad al jugador. `compileJava` correcto y las 36 pruebas requeridas de `runGameTestServer` superadas.

## 2026-11-10 — Codex — Cinco estructuras restantes y tres jefes del Overworld
- Pedido del usuario: completar las estructuras del Overworld y tener tres jefes **contando** a la Araña de Asedio. Añadidos **Vigía de la Red** (360 vida, antena) y **Matriarca del Enjambre** (520 vida, laboratorio). La IA final sigue reservada a las dimensiones futuras; la Araña mantiene el Motor Dimensional.
- `OverworldSiteStructure/Piece`: antena repetidora con drones y plataforma de combate, centro de datos con torretas/racks, búnker subterráneo con acceso por escalera, laboratorio profundo con tanques/cuerpos de enjambre/arena y ciudad sumergida con tres edificios, avenida y pasarela. Semilla, variante y alturas persistentes; construcción independiente del orden de chunks. Datos, separación, biomas, cofres y libros de lore en `overworld_sites_gen.py` (también llamado desde `world_structures_gen.py`).
- Ciudad: muestrea nueve puntos del fondo para evitar islas y desniveles extremos; limpia el volumen con agua hasta el nivel del mar antes de construir. El búnker y el laboratorio tienen un pozo hasta la superficie; se comprobó la conexión interior.
- `OverworldGuardianEntity`: tres fases, modos sincronizados, barra de jefe y ventanas de núcleo expuesto de 24 ticks (+50 % de daño). Vigía volador con rayos y pulso; Matriarca terrestre con embestidas y bombardeo de posición fijada antes del impacto. Ataques y efectos desde el servidor; no dañan aliados del Enjambre/drones. Sin Guía de Enjambre en botín.
- Consola ampliada con tipo de guardián y punto de aparición persistentes (las antiguas conservan la Araña). Una activación por combate, sellos restaurados al vencer/abandonar, victoria permanente y reinicio tras 60 s sin jugadores de supervivencia cerca.
- Arte propio: dos modelos articulados Java (rotores/patas), texturas de 128 px con brillo/carga/exposición, huevos en creativo y textos ES/EN + variantes de español. `overworld_guardians_gen.py` genera recursos y aproximaciones estáticas para previsualizar; `preview_overworld_sites.py` compone los volcados reales de estructuras. Vistas revisadas en `build/guardian_previews/` y `build/overworld_previews/estructuras.png`; no se abrió el cliente.
- Validación final: `compileJava runGameTestServer`, **39 pruebas requeridas superadas** y `BUILD SUCCESSFUL`. `GuardianGameTests`: persistencia/activación/reintento/victoria de las consolas y combate real de ambos jefes. `WorldgenGameTests`: las 13 estructuras, tipos de consola, acceso del búnker y agua en la avenida submarina. `check_models.py` correcto. La primera búsqueda del búnker cayó en una región oceánica: se amplió el muestreo de terreno para las nuevas estructuras. Ajustes de equilibrio y apariencia en multijugador quedan para probar jugando.
- Prueba desde IntelliJ `runClient`: mundo nuevo o chunks nuevos; `/locate structure tecnocinetico:relay_antenna`, `data_center`, `survivor_bunker`, `swarm_laboratory`, `sunken_city` (repetir el prefijo en cada comando). Clic derecho en la consola de cada arena. Los huevos permiten ver los jefes en creativo sin buscar la estructura.

## 2026-11-10 — Codex — Guardianes rediseñados, dificultad creciente y piezas exclusivas del caza
- Pedido del usuario: Vigía más difícil que Araña; Matriarca más difícil que Vigía; mejorar los dos modelos, darles un drop exclusivo para el caza y dejar debilidad solo en el Vigía. El Motor Dimensional de la Araña y la futura receta del caza se mantienen como estaban.
- **Vigía**: 700 vida, 18 armadura, 8 dureza; ráfagas de 3 rayos (4 en fase final), pulsos de radio 10, preparación y espera más cortas. **Dos condensadores traseros** sincronizados: acumulan 24 daño de impactos de jugador, se rompen una sola vez cada uno, cancelan ataques y aturden 60 ticks (+50 % daño recibido mientras está aturdido). El frente blindado no activa esta debilidad. Roturas, daño acumulado y aturdimiento se guardan en NBT.
- **Matriarca**: 1.000 vida, 22 armadura, 12 dureza; embestida más veloz/dañina y bombardeo de tres zonas de radio 5,5, todas señalizadas antes de impactar. Un objetivo solo recibe daño una vez por embestida. Eliminadas la exposición automática y cualquier bonificación de daño/aturdimiento por componentes; no tiene puntos débiles.
- **Piezas exclusivas**: una garantizada por muerte del jefe respectivo, sin cofres/comercios/recetas. Vigía → **Propulsor Vectorial** (`vector_thruster`); Matriarca → **Núcleo de Vuelo Adaptativo** (`adaptive_flight_core`). Épicas, incombustibles, no apilables, iconos planos 32 px, textos ES/EN + variantes y pestaña Materiales junto al Motor Dimensional. Ninguno entrega la pieza del otro jefe.
- **Arte**: Vigía de silueta de interceptor, casco escalonado, alas inclinadas, radar, aletas traseras, cuatro turbinas octogonales con aspas, cañones dobles y condensadores visibles que desaparecen al romperse. Matriarca con fibras bajo placas superpuestas, abdomen segmentado/respiración, espinas, seis ojos, mandíbulas articuladas y seis patas con rodilla, espinillera y garras. Texturas propias 128 px, cobre/acero/inercita y acentos cian/verde; sin magia. Se corrigieron caras coincidentes en blindaje y radar.
- **Herramientas**: `guardian_rig.py` y `guardian_model.java.template` son la fuente del modelo Java generado y sus vistas con la misma jerarquía/rotaciones. `overworld_guardians_gen.py` genera todo el arte, valida UV y conserva los textos. `render_zbuffer.py` admite vértices transformados de los rigs; `preview_guardians.py` compone una comparativa con vista trasera y drops en `build/guardian_previews/guardianes_redisenados.png`. Vistas revisadas sin abrir el cliente.
- **Mundos existentes**: migración `GuardianBalance=2` actualiza los atributos antiguos preservando el porcentaje de vida; no hace falta generar otro mundo para ver los modelos o combatir con el equilibrio nuevo.
- **Validación**: `compileJava runGameTestServer`, **41 pruebas requeridas superadas** y `BUILD SUCCESSFUL`; incluye ambas tablas reales de botín, condensadores (daño parcial, rotura, aturdimiento, guardado, frontal bloqueado y no repetir la misma rotura), Matriarca sin debilidad, migración de vida y combate real. `check_models.py` correcto; compilación final tras el pequeño ajuste visual del radar. Pendiente: probar en grupo el equilibrio y revisar las animaciones en `runClient`.

## 2026-11-10 — Codex — Crías de la Matriarca y combate aéreo del Vigía
- Prueba del usuario: la Matriarca tiene buena dificultad, pero quiere mini enemigos; el Vigía resultó decepcionante (parecía tener un solo ataque y se pudo vencer con espada de madera). Se mantienen sus vidas/armaduras, drops y debilidades anteriores; el cambio se centra en el comportamiento.
- **Vigía**: se separó su cerebro aéreo del terrestre. `watcherFlight` trabaja también al cargar/disparar, despega correctamente desde huevos, mantiene altura respecto al suelo/objetivo, se separa 12–16 bloques y se retira de golpes cercanos. Ante obstáculos asciende y vira lateralmente. Ya no se queda casi inmóvil a altura de espada durante las salvas.
- **Cuatro patrones en ciclo**: ráfaga que vuelve a apuntar entre disparos (fija cada tiro 5 ticks antes y espacia los impactos 10 ticks para respetar la invulnerabilidad vanilla); bombardeo de tres zonas pequeñas; barrido de 60° con 7/9 rayos; EMP dirigido a una posición fijada con radio 6 y Lastre de Inercia durante 40 ticks. Cada ataque tiene su aviso y margen para esquivar. El pulso anterior dependía de la altura de aparición y a veces quedaba fuera del combate; el EMP actual usa la posición del objetivo. Modos 4/5 nuevos para barrido/EMP y brillo de carga actualizado. Los dos condensadores traseros siguen siendo su debilidad.
- **Matriarca**: conserva daño, cadencias, 1.000 vida y ausencia de puntos débiles. Invoca **Crías de la Matriarca** (`MatriarchMinionEntity`), pequeñas variantes del Cuerpo de Enjambre (escala .45, colisión .54, 10 vida, 3 daño, salto y persecución). Primer intento a los 4 s; oleadas de 2/3/4 cada 12/10/8 s según fase, máximo 6 activas por madre. Solo aparecen con suelo firme, espacio libre y sin entidades dentro.
- **Ciclo de las crías**: objetivo coordinado con la madre y alianza mutua (también con máquinas/Enjambre aliados); daño y selección de objetivos aliados bloqueados. Sin XP ni botín, sin spawn natural. UUID de madre/crías y espera guardados; validación de propiedad tras cargar y limpieza al morir/descartar el jefe. Las crías de chunks descargados no pueden volver a sumarse por encima del límite. Renderer reutiliza modelo/texturas propios del Enjambre; textos ES/EN y variantes de español sincronizados.
- **Validación final**: `compileJava runGameTestServer`, **43 pruebas requeridas superadas** y `BUILD SUCCESSFUL`; `check_models.py` correcto y `git diff --check` sin errores. Nuevos GameTests: despegue desde el suelo y altura durante la persecución, cuatro patrones observados y daño real; invocación real de crías, ataque al enemigo, alianzas/daño mutuo, guardado, límite y limpieza por muerte de la madre. Se ajustó la simulación de persecución a velocidad real de jugador (no teletransporte continuo bajo el jefe) y se registra la autoría del daño cuando ocurre.
- Prueba en `runClient`, en supervivencia y tras reiniciar el cliente: perseguir al Vigía desde el suelo y observar el ciclo completo; combatir a la Matriarca más de cuatro segundos para ver la primera oleada. Funciona en mundos existentes.

## 2026-11-10 — Codex — Batería triple para el Impulsor de Esquiva
- Pedido del usuario: al menos tres veces más batería. `ModItems.DASH_THRUSTER`: capacidad de **300 a 900**, conservando coste de 10 por esquiva, enfriamiento y efectos (30 → 90 esquivas por carga completa).
- Los impulsores existentes adoptan la capacidad nueva conservando el desgaste ya consumido. La célula sigue recargando al máximo; el Cargador de Células usa automáticamente la capacidad nueva (20 FE por punto). Sin cambios en los otros gadgets.
- Validación: `compileJava runGameTestServer`, **43 pruebas requeridas superadas** y `BUILD SUCCESSFUL`, incluida `dashAndCombatArmor`; `git diff --check` correcto. Probar tras reiniciar `runClient`.

## 2026-11-11 — Codex — Remodelación de la Araña y los demás mobs
- Pedido del usuario: extender el detalle de los nuevos jefes a las criaturas existentes antes de implementar el Nether. Vigía y Matriarca conservan sus modelos aprobados; este cambio es visual y no modifica IA, daño, vida, botín ni colisiones.
- **Araña de Asedio**: caparazón con placas superpuestas, ventilación, reactor, lanzamisiles, cañones dobles y patas con pistones. Conserva los seis anclajes originales de rodillas y las animaciones de rotura, pisotón y aturdimiento.
- **Máquinas**: Dron con cuatro rotores carenados, sensor y arma inferior; Torreta con estabilizadores, blindaje y dos cañones; Anclador con emisor cerámico, bobinas y trípode articulado.
- **Enjambre**: Cuerpo con placas, mandíbula y cuchillas mecánicas (también lo heredan las crías); avispas con cuatro alas, aguijón, sensores de exploradora y placas de escolta visibles según rol; Nodo con modelo propio de reactor suspendido y seis pétalos, en lugar de una avispa gigante.
- **Corruptos y supervivientes**: arañas normales/de cueva con placas, colmillos y articulaciones; creeper con costillas, máscara y depósitos, conservando hinchado/destello vanilla. Humanos con implantes, tendones y prótesis, más casco/mochila de trabajador, cristales, máscara de saqueador, blindaje de soldado o tanque de ahogado. Supervivientes con protecciones, correas y equipo de chatarrero, armero o agricultor; mantienen poses de armas y capas de armadura humanoides.
- **Fuentes editables**: `tools/mob_remodel_rigs.py`, `mob_humanoid_rigs.py` y `remodel_mobs.py` generan capas Java y atlas propios de 128×128 en `textures/entity/remodel/`; originales conservados. `preview_mob_remodel.py` compone 20 vistas en `build/mob_remodel/todos_los_mobs.png`, revisadas con profundidad real y la misma geometría del juego.
- **Validación**: `auditMobModels` construye los 13 modelos reales (incluidos Vigía y Matriarca), comprueba enlaces, seis rodillas y 101 atlas; `auditMobModels runGameTestServer` termina con **43 pruebas requeridas superadas** y `BUILD SUCCESSFUL`. `check_models.py` correcto. Pendiente: revisar movimiento, brillo, equipo y variantes en `runClient`; no se abrió el juego. Los modelos se actualizan también en mundos existentes.

## 2026-11-11 — Codex — Correcciones visuales tras probar los mobs
- Quitado `cheekImplant`, el bloque de metal que sobresalía de la cara de todos los corruptos humanos. Se conservan los accesorios específicos de cada variante.
- Arañas corruptas normales y de cueva: añadido un cefalotórax continuo que une cabeza, abdomen y anclajes de las ocho patas. Los anclajes delanteros quedaban fuera del abdomen; ahora permanecen dentro del torso también durante la elevación de las patas. Sin cambios en IA ni colisiones.
- Torreta Centinela: estabilizadores y detalles encastrados a distintas alturas dentro del espesor de la placa; eliminadas las caras coplanares que provocaban parpadeo en la base.
- Cambios realizados en los generadores y regenerado `RemodeledMobLayers`. Vistas de araña, zombi y torreta revisadas; galería actualizada. `auditMobModels` compila y construye los 13 modelos y termina con `BUILD SUCCESSFUL`. Pendiente: confirmar en `runClient` la unión durante el movimiento y la ausencia de parpadeo al rodear la torreta; no se abrió el juego.

## 2026-11-11 — Codex — Arsenal remodelado, conservando la pistola
- Pedido: abrir IntelliJ y extender al arsenal el detalle visual que gustó en los mobs, exceptuando la Pistola Cinética. IDE abierta; no se abrió Minecraft.
- **19 armas/objetos de combate**: dos escopetas, rifle de cerrojo, semiautomático, subfusil, fusil de asalto, revólver, ametralladora ligera, francotirador, rifle de riel, lanzagranadas, lanzallamas, lanzacohetes, Minigun, cañón de impulso, arco voltaico, machete, cuchilla y granada cinética. Refuerzos y pasadores, placas de mecanismos, guardamanos con aberturas reales, jaulas térmicas, collares octogonales, recámaras individuales del lanzagranadas, aisladores y bobinas; hojas nuevas con filo escalonado y mango detallado. Granada con carcasa segmentada, espoleta, palanca y anilla.
- Fuentes: `weapon_remodel.py` aplica geometría antes de `gunkit` en `weapons_gen.py`; `--weapons-only` evita regenerar recursos ajenos. `remodel_weapons.py` genera y encuadra inventario por combinación de módulos, manteniendo el mismo encuadre entre sus fotogramas de recarga. `preview_weapon_remodel.py` transforma rotaciones JSON y usa profundidad real; láminas del arsenal y variantes en `build/weapon_remodel/`, revisadas visualmente.
- **Validación**: 93 modelos/fotogramas y 19 atlas válidos, sin caras coplanares; predicados de módulos/recarga/giro y transformaciones de agarre comparados contra Git y conservados. Pistola intacta; munición, módulos sueltos, nave y gadgets sin cambios. `check_models.py` correcto y `compileJava` con `BUILD SUCCESSFUL`. No se cambian estadísticas, IA, crafteos ni Java; no hizo falta repetir pruebas de servidor.
- Pendiente: probar en `runClient` disparo/apuntado, recargas, módulos y Minigun girando. Los recursos actualizan las armas de mundos existentes.

## 2026-11-11 — Codex — Modelos completos de armas desde cero
- El usuario aclara que quiere geometrías nuevas completas, porque el resultado anterior parecía una modificación de lo existente. Punto de retorno: **`d269d67`**, conservado en el historial, sin reescribirlo.
- `weapon_blueprints.py`: 19 funciones independientes que parten de un `Assembly` vacío. `weapons_gen.py` ahora delega sus armas a estas funciones; se eliminaron las geometrías antiguas y el parcheador `weapon_remodel.py`. Se reutilizan materiales y contratos de estados/agarre, sin importar ni extender modelos anteriores.
- Nuevas siluetas: escopeta artesanal con cañones superpuestos y culata de tubos/madera; corredera bullpup; rifle de cerrojo con culata abierta; semiautomático con pistón y bastidor oliva; PDW con barras telescópicas; fusil con chasis abierto; ametralladora con caja izquierda; francotirador con culata ajustable; riel con acelerador en horquilla y condensadores a un costado. Nuevos tambores, jaulas y cuerpos del lanzagranadas, revólver, lanzallamas, lanzacohetes y Minigun. Emisor de campana del cañón de impulso y dos electrodos del arco voltaico. Machete ancho, sable cinético asimétrico y granada segmentada también construidos de nuevo.
- Uniones revisadas: soportes de miras, puentes de bípodes, culatas, apoyo de hombro y radios que conectan los anillos del emisor. Inventario ajustado por variante; vistas del arsenal y recargas actualizadas en `build/weapon_remodel/` y revisadas. Copia local de la galería anterior: `arsenal_commit_d269d67.png`.
- **Validación**: 93 modelos/fotogramas y 19 atlas de potencia de dos, máximo 128 px; `check_models.py` correcto y comprobación de caras coplanares limpia en todos los modelos. Comparación con Git de predicados y transformaciones de agarre: conservados. Pistola y recursos ajenos intactos. `compileJava`: `BUILD SUCCESSFUL`. Solo arte/generadores; sin cambios de combate, registros ni datos de servidor.
- Pendiente: revisión del usuario en `runClient`, especialmente apuntado, recargas y giro. No se abrió el juego. Puede recuperarse el arsenal anterior revirtiendo este commit, conservando el historial.

## 2026-11-11 — Codex — Sonidos, bocas y retroceso del arsenal aprobado
- El usuario acepta los modelos de `f27edea`; se conservan todos sus JSON y texturas. Reporta corredera mezclada con el disparo, francotirador con sonidos fuera de orden, fuego desde el depósito y retroceso visual excesivo en automáticas.
- **Audio**: corregido el tiempo del último estampido Mosin (12,24 s; el recorte anterior empezaba en un cerrojo); estampidos de escopeta/rifle/francotirador recortados antes de los mecanismos grabados. Nuevos OGG de disparo empiezan directamente en el ataque. `guns/pump.ogg` es un recorte corto independiente, con registro, subtítulos ES/EN y variantes españolas sincronizadas; crédito CC0 añadido. `--feedback-only` reproduce estos cambios sin regenerar sonidos ajenos.
- **Secuencia**: `LongGunItem` programa cerrojo y corredera después del disparo, con hasta 10 y 6 ticks de separación. Consume el aviso una sola vez, cancela al cambiar de arma, morir o comenzar recarga y descarta avisos antiguos. Interrumpir una recarga para disparar ya no mete un sonido de cierre antes del estampido. No se cambian cadencias, munición ni daño.
- **Alineación**: centros reales de 16 armas largas/rangos y sus 44 variantes exportados desde los planos a `WeaponMuzzles.java`. Llamas, fogonazos, trazadoras, primer arco, estela del riel y onda de impulso usan salida común mediante un paquete visual servidor→cliente. Captura de la pose completa y del display real de primera persona, compensando las distintas proyecciones de manos y mundo; incluye apuntado, zoom, ambas manos, vibración y retroceso. Corregido el centrado de la mano izquierda. Cohete y granada del lanzador nacen en la salida física; la salida se limita ante paredes cercanas. Impactos/daño siguen decididos por servidor.
- **Automáticas**: SMG, fusil y ametralladora usan un impulso axial corto, sin el cabeceo y balanceo prolongados de las armas lentas. Minigun/lanzallamas conservan su vibración específica; escopeta, revólver y demás armas lentas conservan la animación amplia. Retroceso de cámara, habilidades, armaduras y dispersión no cambian.
- **Verificación**: compilación y `runGameTestServer` con **46 pruebas requeridas superadas**, `BUILD SUCCESSFUL`. Tres pruebas nuevas cubren orden real de eventos de sonido, cancelación de ciclos, interrupción de recarga, salida por mano/cabeceo, paredes y serialización de efectos. Auditoría sin ventana: 44 perfiles y **528 proyecciones** con ambas manos, cadera/mira y tres FOV; además siguen construyéndose los 13 modelos de mobs. `check_models.py` correcto, galería con bocas/ejes revisada en `build/weapon_muzzles/bocas_comprobadas.png`. Sin cambios en modelos/texturas aprobados ni recursos de la pistola.
- Pendiente: confirmar sensaciones y alineación en `runClient` tras reiniciarlo (ráfagas, cambios de FOV/apuntado y lanzallamas). No se abrió Minecraft. Protocolo de red del mod pasa a 2 por el nuevo paquete de presentación; cliente y servidor deben usar esta versión.

## 2026-11-11 — Codex — Altura de salida durante el retroceso de armas lentas
- El usuario aprueba automáticas y reporta salida extremadamente alta en ambas escopetas, cerrojo, semiautomático, riel, francotirador, revólver, lanzagranadas y, en mensaje posterior, lanzacohetes. Se mantienen modelos, retrocesos y ruta de efectos de las automáticas.
- Corregido el uso de una posición mundial guardada del fotograma anterior en esas nueve armas: con su retroceso amplio, el fogonazo y las trazadoras quedaban por encima del cañón al volver el arma. `HandMuzzleEffects` dibuja sus efectos locales en el mismo espacio de primera persona y con la pose del fotograma actual. `HandMuzzleGeometry` suministra punta y vértices compartidos entre captura, dibujo y auditoría. El extremo de la trazadora conserva el impacto autorizado del servidor, reproyectado para el FOV de las manos.
- La ruta nueva se limita al tirador local, primera persona sin visor telescópico y las nueve armas indicadas. Efectos de otros jugadores, automáticas, lanzallamas y otras armas conservan su ruta. Cola acotada a 64 avisos y efectos de hasta dos ticks, limpiada al salir o cambiar de mundo/arma. Sin cambios de red, física, daño, sonidos ni recursos de modelos.
- **Verificación**: `auditMobModels` compila y termina con `BUILD SUCCESSFUL`; 13 modelos de mobs, 44 perfiles, 528 proyecciones y nueva regresión de **1.056 fotogramas de retroceso**. Comprueba que los vértices que dibujan el centro del fogonazo y el inicio de la trazadora coincidan con la boca del modelo de cada fotograma, incluyendo recuperación y contragolpe, ambas manos y cadera/mira. Comparación geométrica revisada en `build/weapon_muzzles/retroceso_corregido.png`, generada por `preview_recoil_muzzles.py`. No se repitieron pruebas de servidor por ser un cambio de presentación solo en cliente.
- Pendiente: confirmar visualmente en `runClient` tras reiniciarlo, incluyendo ambos lanzadores; no se abrió el juego.

## 2026-11-11 — Codex — Recuperar la onda celeste del fogonazo local
- El usuario confirma alineación y proyectiles correctos, pero reporta cuadros/píxeles blancos en lugar de la onda celeste solo en las nueve armas del ajuste anterior.
- `HandMuzzleEffects`: fogonazo separado de la trazadora, con el anillo original `kinetic_ring.png` y material `entityTranslucentEmissive` que respeta el alfa. El modo aditivo de ojos sobre `kinetic_glow.png` dejaba visible el RGB blanco de sus texeles transparentes. Quitadas las dos pequeñas capas blancas del fogonazo anterior.
- Recuperados color cian, tamaño inicial/final, expansión y desvanecimiento de `KineticParticle.BURST` a escala .45 y siete ticks; la trazadora conserva su material, geometría y dos ticks. La onda sigue anclada a la boca del fotograma actual. Sin cambios de alineación, modelos, proyectiles, automáticas, sonidos, daño o servidor.
- **Validación**: `auditMobModels` con `BUILD SUCCESSFUL`, 13 modelos, 44 perfiles, 528 proyecciones y 1.056 fotogramas de retroceso correctos. Vista de la onda en cuatro edades revisada (`build/weapon_muzzles/onda_celeste.png`, generada por `preview_hand_muzzle_burst.py`), con alfa real y fondo visible alrededor del anillo. Cambio solo visual del cliente; no se abrió Minecraft. Pendiente: confirmar la onda en `runClient` tras reiniciarlo.

## 2026-11-11 — Codex — Partículas celestes de la estela local
- El usuario reporta que la bala todavía deja blanco en vez de partículas. La trazadora local conservaba `RenderType.eyes` y una textura de brillo estirada a todo el recorrido, aunque el fogonazo ya se había corregido.
- `HandMuzzleEffects`: trazadora con transparencia emisiva real y textura original `kinetic_glow.png`. Restituida una sucesión de partículas cian (.30/.88/1), dos puntos por unidad y máximo 513; su tamaño baja de .09 a .02 y se desvanece durante seis ticks, como las partículas del mundo. Se conserva mayor grosor en el riel. Fogonazo y trazadora tienen materiales y duración propios.
- `HandMuzzleGeometry.trail` suministra las posiciones entre la boca del fotograma actual y el impacto del servidor; se conserva la alineación aprobada. Sin cambios en onda de boca, automáticas, modelos, sonidos, física o servidor.
- **Validación**: `auditMobModels`, `BUILD SUCCESSFUL`; 13 modelos, 44 perfiles, 528 proyecciones y 1.056 fotogramas de retroceso, ahora verificando el centro de la primera partícula, el extremo en el impacto y el límite de la estela. Vista de partículas a tres edades revisada (`build/weapon_muzzles/estela_celeste.png`, generada por `preview_hand_tracer.py`), con transparencia y color celeste. No se abrió el juego; pendiente confirmar en `runClient` tras reiniciar.


## 2026-11-11 — Codex — Primera entrega del Nether, por partes
- El usuario pide poder probar cada parte antes de continuar. Se registra esta preferencia en `DISENO.md` y `PLAN_NETHER.md`; detenerse tras esta entrega y esperar sus comentarios.
- Activo en `main`: enemigos vanilla mejorados solo en el Nether (`NetherMobEvents`): piglins/brutos armados con hacha de netherita o rifle, hostilidad pese al oro con memoria de ira, zombificados y endermen hostiles, ghasts resistentes con bolas de potencia 3, blazes con abanico y esqueletos wither con avance anunciado. Brutos: 72 de vida, para reforzar sus 50 originales; piglins/zombificados: 36.
- Las mejoras no se acumulan al guardar/cargar y se restauran los atributos/arma al salir del Nether. Se limpian objetivos y memoria de ataque al pasar el jugador a creativo/espectador.
- Se conserva el avance mayor en la rama local `work/nether-por-etapas`, commit `49353b8`, sin activarlo en la entrega: biomas, estructuras, nuevos mobs, equipo, caza y jefes se retoman gradualmente. No mezclar esa rama entera ni duplicar eventos. El avance había pasado 50 GameTests y auditoría de 17 modelos.
- Validación de esta entrega: compilación y servidor GameTest (47 pruebas), incluidos oro/ira, brutos, persistencia y restauración, proyectiles del ghast, abanico del blaze, avance wither y creativo. `prepareRunClient` prepara IntelliJ sin abrir el juego. Se limpiaron los compilados del avance aplazado; las partidas del usuario no se han modificado. El mundo automático `run/world` puede advertir de registros del avance retirado, que solo se usó allí.
- Pendiente: el usuario prueba la primera parte en `runClient`, en su mundo existente. Ajustar el combate con sus comentarios antes de activar otra parte.

## 2026-11-11 — Claude — Revisión del avance de Codex y dos validaciones de red
- Revisado lo hecho por Codex desde `b840a62` (jefes Vigía y Matriarca, 5 estructuras, remodelado de mobs y arsenal, efectos de boca, primera parte del Nether). `runGameTestServer`: 47 pruebas; `check_models` y `check_zfight` limpios.
- Arreglados los dos fallos de validación que Codex dejó en PENDIENTES: el Rifle de Riel ya no dispara por `FirePistolPacket` (solo recarga cuando está vacío; el disparo va por `FireChargedPacket`, que mide la carga) y las automáticas nunca disparan dos veces en el mismo tick (minigun).
- Observaciones para el usuario (sin cambiar): piglins con Fusil de Asalto lo sueltan con 2,5 % (arma de tier 3 sin Procesador del Núcleo); piglins siempre hostiles = sin trueque; `NetherMobEvents` está sin comentarios ni formato del proyecto; la rama `work/nether-por-etapas` solo existe en local.

## 2026-11-11 — Claude — Conexión con Codex para los modelos
- Decisión del usuario: Codex hace modelos y arte; Claude, código y lógica. Probada la conexión con el chat de Codex del usuario (`codex exec resume`, respondió bien). `tools/ask_codex.sh` manda los encargos; reglas del reparto en `AGENTS.md` §3c.

## 2026-11-11 — Claude — Nether, parte 2: enemigos nuevos (Ácaro de Escoria y Centinela de Ceniza)
- Decisiones del usuario: activar los enemigos nuevos, que Codex remodele los mobs vanilla del Nether (encargo enviado por `ask_codex.sh`) y que los piglins sigan hostiles pero **sin soltar el Fusil de Asalto**.
- **Código nuevo y legible** (no se mezcló la rama `work/nether-por-etapas`; de ella solo se tomó el arte de Codex: `InfernalModel`, texturas, huevos, botín y `infernal_spawns.json`): `nether/NetherEntities` (registro, atributos, reglas de aparición), `nether/InfernalEntity` (ácaro cuerpo a cuerpo y saltarín; centinela que fija un punto con láser 18 ticks y dispara ahí, golpea de cerca; aliados entre sí) y `entity/client/InfernalRenderer`.
- `NetherMobEvents` reescrito con formato y comentarios del proyecto, mismo comportamiento de la parte 1; el fusil tiene probabilidad 0 de caer (también en piglins ya existentes; el hacha conserva 2,5 %). Nuevo: al excavar roca o minerales del Nether bajo Y 80, dentro de la roca, a veces sale un ácaro (1/18, espera de 12 s por jugador, máximo 6 cerca).
- Aparición natural en todo el Nether (`forge:add_spawns`): ácaros (peso 18, bajo Y 80) y centinelas (peso 12). Sueltan Azufre Industrial y Aleación de Escoria (materiales del futuro equipo del Nether, ya registrados). Huevos en la pestaña principal.
- GameTests `NetherEnemyGameTests`: aviso y disparo del centinela, alianza, ácaros al excavar (límite, sin aparecer en bloques ni al aire libre) y el fusil que nunca cae. 49 pruebas pasan.
- Ojo: `GuardianGameTests.watcherAttacks` depende del terreno de `run/world`; en un mundo de prueba recién creado (otra semilla) falló 3 de 3. Anotado en PENDIENTES.

## 2026-11-11 — Codex (modelos) + Claude (código) — Mobs vanilla del Nether remodelados
- Primer encargo por el reparto nuevo (`tools/ask_codex.sh`). **Codex**: seis modelos con los huesos vanilla (`NetherRemodelLayers`, generado por `nether_remodel_rigs.py` / `nether_remodel_gen.py`, vistas con `preview_nether_remodel.py` en `build/nether_remodel/`) y doce texturas de 128 px en `textures/entity/nether_remodel/` (base + `_glow`): piglin de infantería, bruto con blindaje pesado, zombificado deteriorado, ghast como horno flotante, blaze con inyectores orbitales y esqueleto wither mecanizado. `auditMobModels` construye los 19 modelos.
- **Claude**: `entity/client/NetherRemodelRenderers` sustituye los renderizadores vanilla de esos seis mobs por subclases que, **solo dentro del Nether**, cambian modelo y textura y añaden la capa emisiva (el ghast brilla más al cargar y el blaze al arder). Fuera del Nether se ven vanilla. Conservan escala, bebés, armadura, objeto en la mano y el 1,2 del esqueleto wither. Revisada la vista previa; `check_models`, `check_zfight`, regeneración y 49 GameTests correctos.

## 2026-11-11 — Claude — Todos los piglins armados y rendimiento del Nether
- Pedido del usuario: que TODOS los piglins tengan arma. Ahora piglins, brutos y zombificados (también bebés) llevan hacha de netherita o Fusil de Asalto (mitad y mitad); si pierden o cambian el arma, se rearman en su siguiente turno. El fusil nunca cae.
- Rendimiento (pedido: que no haya lag con tantas entidades): cada mob trabaja 1 de cada 10 ticks con desfase por id (`NetherMobEvents.clock`), para no concentrar la carga; la línea de visión solo se calcula con jugadores ya en alcance. `CoreShots.fire` (todas las armas de mobs: drones, torretas, jefes, tiradores, piglins) manda la trazadora en UN paquete (`WeaponEffectPacket` TRACER) en vez de ~3 paquetes de partículas por bloque (~100 por disparo a cada jugador).
- GameTest `NetherLoadGameTests`: 380 piglins (300 zombificados, un tercio bebés) hostiles alrededor de un jugador: todos armados, rearme, y coste de las mejoras ≈0,7 ms por tick (presupuesto 5 ms; un tick dura 50). No mide la IA vanilla de esos mobs. 50 pruebas pasan.

## 2026-11-11 — Claude (código) + Codex (modelo) — Taladro de Combustión (tier 3)
- Pedido del usuario: herramienta de tier 3 (no arma) que rompe 3x3, usa gasolina y llega a la obsidiana. Decisiones: la gasolina es el Depósito de Combustible del lanzallamas; se reposta con R gastando depósitos del inventario; se monta en el Ensamblador de Armas con dos piezas del Ensamblador Industrial; agachado rompe un solo bloque.
- `item/custom/CombustionDrillItem`: tanque de 300 (un depósito = 100; se usa si caben al menos 50), 1 por bloque roto, velocidad 32 (obsidiana ~2 s), pico y pala hasta nivel netherita, nunca lo irrompible. El 3x3 va en el plano de la cara que se mira; los bloques extra se rompen con `gameMode.destroyBlock` (respetan protecciones, sueltan botín y experiencia) y solo si no son mucho más duros que el central (picando piedra no se lleva la obsidiana vecina). Sin gasolina no pica ni suelta nada. Sin durabilidad ni encantamientos; la barra del objeto es el tanque.
- Recetas: Cabezal de Perforación (6 titanio, 4 diamantes, 2 placas de inercita, 1 servo) y Motor de Combustión (4 titanio, 2 mecanismos, 2 servos, 8 cobre) en el Ensamblador Industrial; taladro = cabezal + motor + 4 titanio + 2 placas + 1 depósito en el Ensamblador de Armas. Salen en JEI.
- Predicado de modelo `tecnocinetico:drill_spin` (alterna 0/1 cada 2 ticks mientras pica; en otros jugadores, mientras balancean el brazo). Modelo 3D y las dos piezas (arte plano) encargados a Codex.
- GameTest `DrillGameTests`: 3x3 exacto en el plano, gasolina gastada, botín, agachado, obsidiana sí / lecho de roca no, vecino más duro respetado, sin gasolina no pica, repostaje. 51 pruebas pasan.

## 2026-11-11 — Claude — Taladro: animaciones (prueba del usuario)
- El usuario: no había animación de recarga, golpeaba el bloque como un objeto cualquiera y en primera persona se inclinaba hacia él.
- `onEntitySwing` devuelve true: sin golpe de brazo. `client/DrillClientExtensions`: se sostiene firme (sin el bajón tras cada golpe), en tercera persona a dos manos; taladrando empuja hacia delante y vibra con el motor; al ralentí, temblor leve. El predicado `drill_spin` y la animación leen el taladro real de la mano (el que dibuja el brazo puede ir un tick por detrás y apagaba el giro).
- Repostar ya no es instantáneo: R empieza (`startRefuel`, 1,5 s con el taladro bajado e inclinado, sonido de bidón) y la gasolina entra al terminar; cambiar de objeto lo cancela sin gastar; mientras, no pica. GameTest actualizado.
- La inclinación en primera persona es del encuadre del modelo: encargada a Codex.

## 2026-11-11 — Codex (modelos) — Munición en paquetes y cargadores nuevos
- Diez modelos 3D (`tools/ammo_packages_gen.py`, vistas con `preview_ammo_packages.py` en `build/municion/`): caja de 6 Balas Cinéticas y de 6 Guiadas, montón de 5 Balas de Rifle, 6 Cartuchos, Cinta de 15, Peine, Cargador de Fusil Corto, Cargador de Fusil curvo, Caja de Cinta (60) y Caja industrial de la Minigun (180). Sin predicados; la barra del objeto muestra la carga. Ejecutar después de `ammo_gen.py` / `weapons_gen.py` si se regeneran (aún hacen las versiones sueltas antiguas). Integrado por Claude: `check_models`, `check_zfight` y 52 GameTests correctos.

## 2026-11-11 — Codex (modelo) — Encuadre del taladro
- Primera persona: cuerpo en la esquina inferior, broca nivelada hacia delante con 10° hacia dentro; la cruz y el bloque que se taladra quedan libres (primer intento lo centraba y tapaba la vista; corregido). Tercera persona en pose de dos manos con la broca horizontal. Solo `display` de `combustion_drill(_spin).json` y `DISPLAY` en `combustion_drill_gen.py`; vistas en `build/combustion_drill/`.

## 2026-11-12 — Claude — Sonido del Taladro de Combustión
- Pedido del usuario: "ponle un buen sonido". Grabaciones reales de taladro (CC0, "68 workshop sounds" de bart; licencia comprobada en la página y anotada en `tools/sound_sources/workshop_LICENSE.txt` y `CREDITOS_SONIDOS.md`) mezcladas con un motor de dos tiempos sintetizado (`tools/drill_sounds.py`): bucle de ralentí, bucle de taladrado (motor acelerado + broca más grave + roca), arranque, mordisco al romper bloque (x3), repostaje, tapón y motor ahogándose al acabarse la gasolina. Revisados por espectrograma (no se pueden escuchar desde aquí): se oscurecieron mordiscos y taladrado para que suenen a gasolina, no a siseo.
- `client/DrillSounds`: cada jugador cercano con taladro con gasolina lleva dos bucles que le siguen y se funden (ralentí ↔ taladrando) y el arranque al empezar. Multijugador: el servidor avisa a quien lo ve (`DrillActivityPacket`, al empezar a picar y en cada bloque) para que oigan el motor acelerar. Mordisco, repostaje y ahogo se reproducen desde el servidor (los oyen todos).
- La sesión se cortó a mitad de esta integración y Bryan encontró `compileJava` roto (Codex lo anotó en PENDIENTES); ya está completo: compila y pasan las 52 pruebas.

## 2026-11-12 — Claude — Tipo de mundo propio (compatibilidad con otros mods de terreno)
- Decisión del usuario: dejar de sobrescribir los tipos de mundo vanilla. Los presets pasan a `data/tecnocinetico/worldgen/world_preset/post_apocalyptic{,_large_biomes,_amplified}.json` y aparecen en "Tipo de mundo" al crear un mundo como "Postapocalíptico" (+ biomas grandes / amplificado) por la etiqueta `minecraft:normal`. Normal, Biomas grandes y Amplificado vuelven a ser vanilla, así que el mod ya no choca con Terralith, Biomes O' Plenty, etc.
- Mundos ya creados no cambian (el generador está guardado en `level.dat`). Mundo nuevo: elegir "Postapocalíptico". Servidor dedicado: `level-type=tecnocinetico:post_apocalyptic` en `server.properties` antes de generar el mundo.
- GameTest `worldPresets`: los tres existen, salen en la lista y usan los biomas del mod; el vanilla ya no. 53 pruebas pasan.

## 2026-11-12 — Claude — Licencia, README y créditos
- Decisión del usuario: **CC BY-NC-SA 4.0** para código y recursos propios. `LICENSE.txt` (raíz y carpeta del mod) con aviso bilingüe, excepciones (sonidos de terceros con su licencia, archivos del MDK de Forge y Gradle Wrapper con las suyas, Minecraft/Create de sus dueños) y el texto legal completo de creativecommons.org. `mod_license` en `gradle.properties` (lo usa `mods.toml`); créditos de `mods.toml` con el sonido del taladro.
- `README.md` en la raíz (lo muestra GitHub): qué es, qué trae, requisitos, cómo jugar (tipo de mundo Postapocalíptico, LAN con fuego amigo, servidor dedicado), compilar y licencia. `README.txt` y `CREDITS.txt` del MDK de Forge sustituidos por textos del mod.
- Archivos grandes (texturas originales, grabaciones): se quedan en el repo (decisión del usuario). 53 pruebas pasan.

## 2026-11-12 — Claude — Overworld arrasado (1): vegetación, densidad de restos y ciudades
- El usuario: "el mundo no parece post-apocalíptico". Causa: cada bioma copiaba la vegetación vanilla (bosques verdes, flores, hierba alta), los restos eran escasos (ruinas sueltas 1 cada 28 chunks) y la Megaciudad Muerta solo salía donde vanilla pondría llanuras de girasoles o sabana ventosa (rarísimas).
- Vegetación "mitad y mitad" (decisión del usuario), con `forge:remove_features` y `add_features` desde `world_features_gen.py`: los biomas abiertos (praderas, taiga de ceniza, tierras fracturadas, tundra, ciudad) pierden los árboles vanilla y reciben árboles vivos ralos (`vegetation/sickly_*`) mezclados con muertos; bosque, jungla y pantano conservan sus árboles con muertos mezclados; flores, calabazas, bayas y helechos fuera casi en todo el mapa; matorral seco en llanos; la ciudad sin hierba.
- Restos mucho más densos (cráteres, muros, escombros, chatarra, pedazos) y en más biomas (cicatrices de extracción, pantano). Edificios en ruinas: ciudad cada 4 chunks (2-7 pisos), urbanos cada 10 (ahora también en desierto, costa, cicatrices y pantano), invadidos cada 8, helados cada 12.
- `ModBiomes.VANILLA_TO_MOD`: las llanuras (bioma común) pasan a Megaciudad Muerta; girasoles y sabana ventosa, a Praderas de Chatarra. `runData` regenerado (reglas de superficie). En mundos ya creados el reparto nuevo se aplica a los chunks nuevos.
- GameTest `wastelandVegetation`. 54 pruebas pasan.

## 2026-11-12 — Claude (código) + Codex (modelos) — Overworld arrasado (2): farolas y postes eléctricos
- Prioridad elegida por el usuario: más ruinas (parte 1) y postes/farolas caídos. Bloques nuevos (`block/custom/StreetPropBlocks`, registrados en `ModWorldBlocks`, pestaña Mundo, se recogen): Fuste de Farola y Poste de Luz (`axis`, de pie o tumbados), Cabeza de Farola y Farola Doblada (`facing`), Cruceta de Poste (`axis` x/z) y Cable Eléctrico (`axis` + `hanging`, sin colisión). Metal con pico, madera con hacha. Modelos de Codex (`tools/world_props_gen.py`, vistas en `build/postes/`).
- `worldgen/feature/StreetPropFeature` (`street_prop`, kind lamp/pole): farola de pie (3-4 fustes + cabeza), doblada o caída en el suelo; poste de pie (4-6 tramos + cruceta + 1-3 cables colgando hacia el poste que ya no está) o caído con cables enredados. Solo en suelo firme y seco. Reparto en `world_features_gen.py`: 2 farolas por chunk y postes en la Megaciudad; postes y farolas rotas en praderas, ruinas invadidas, costa, tundra, tierras fracturadas, taiga, desierto y pantano.
- GameTest `streetProps`. 55 pruebas pasan.

## 2026-11-12 — Claude — Overworld arrasado (3): carreteras y ambiente
- `worldgen/feature/RoadFeature` (`road`, paso `raw_generation`, una vez por chunk y solo en sus columnas): calles de la Megaciudad (cuadrícula cada 48 bloques, 7 de ancho, línea discontinua) y autopistas por todo el mapa (cada 512, 9 de ancho, quitamiedos de hormigón rotos a trozos). Cuadrícula fija desplazada por la semilla, así los tramos encajan entre chunks sin depender del orden de generación. Daños: asfalto agrietado, baches de grava, tramos perdidos, cortes en el agua (puentes caídos) y por encima de Y 110. Despeja plantas y nieve; los edificios, cráteres y escombros posteriores quedan encima.
- Ambiente (`ModBiomes`, `runData`): cielo y niebla más grises en praderas, ciudad, cicatrices, desierto, tundra y costa; ceniza en el aire en esos biomas (la ciudad, el triple que antes).
- Criaturas: los hostiles vanilla del Overworld ya se sustituyen siempre por corrompidos (`CorruptionSpawns`); sin cambios.
- GameTest `roads`. 56 pruebas pasan.

## 2026-11-12 — Claude (código) + Codex (modelos) — Overworld arrasado (4): vehículos abandonados
- Coche (4x2x2), camión (6x2x3) y autobús (8x3x3) destrozados, modelos de Codex troceados por celdas (`tools/vehicles_gen.py`, vistas en `build/vehiculos/`). `block/custom/WreckBlock` (`facing` + `part` = (h*W+w)*L+l; colisión por celda leída de `assets/tecnocinetico/wreck_shapes.json`, que es el `build/vehiculos/integracion.json` de Codex copiado tal cual; las celdas vacías no se colocan). Romper una pieza desarma el vehículo entero; la rota suelta 2-5 de chatarra y a veces una chapa oxidada (pico). `WreckItem` coloca el vehículo completo mirando hacia donde mira el jugador (pestaña Mundo).
- `worldgen/feature/VehicleFeature` (`vehicle`): busca carretera en el chunk (`RoadFeature.roadAt`) y deja el vehículo en un carril, alineado; a veces fuera de la carretera con orientación al azar. Ciudad: 2 intentos por chunk con autobuses; resto de biomas: 1 sin autobuses.
- GameTest `vehicleWrecks` (4 orientaciones de los 3 vehículos, desarme completo al romper, chatarra, nada en el aire). 57 pruebas pasan.

## 2026-11-12 — Claude — Patrullas nocturnas de drones
- Decisión del usuario: sin vehículos volcados ni atascos; los animales vanilla se quedan; los drones deben patrullar de noche.
- `entity/custom/NightPatrols`: de noche en el Overworld (no en Pacífico), cada 10 s se revisa a cada jugador de supervivencia que esté en la superficie; con 35 % de probabilidad y una espera de 30 s por jugador, aparece un grupo de 2-3 drones a 56 bloques y 12 de altura con rumbo a pasar cerca de él. Tope de 5 drones de patrulla en 96 bloques (varios jugadores juntos no multiplican patrullas).
- `DroneEntity`: modo patrulla (`startPatrol`): el punto de patrulla avanza en línea (el grupo cruza la zona en formación), haz de escaneo más frecuente, vuela algo más alto; al amanecer o a los 3 min sin objetivo sube y se va; desaparece lejos de los jugadores (los drones de estructuras no cambian). Si ve a un jugador, ataca y alerta a los demás como siempre. Estado guardado en NBT.
- GameTest `nightPatrols`. 58 pruebas pasan.

## 2026-11-12 — Claude — Nether parte 3: biomas y estructuras
- Del avance guardado de Codex (`work/nether-por-etapas`) se tomaron el arte y los datos de cuatro bloques (Escoria Compactada, Costra de Azufre, Placa Carbonizada, Carcasa Infernal, ahora en `ModWorldBlocks`) y sus recetas (aleación de escoria al alto horno, azufre, placa y carcasa); el código se reescribió legible.
- Biomas (`worldgen/InfernalBiomes`, fuente `InfernalBiomeSource` = `tecnocinetico:infernal`, ruido `infernal_nether` con las reglas de superficie traducidas): Forjas de Escoria, Fosas de Azufre, Canteras de Basalto, Bosque de Carbón y Eriales de Obsidiana sustituyen a los cinco del Nether vanilla; conservan relieve, recursos, criaturas, fortalezas y bastiones (etiquetas `is_nether`, fortaleza, bastión, portal en ruinas, fósiles) y cambian niebla, cielo, agua y ceniza. Solo en mundos nuevos de tipo Postapocalíptico (sus tres presets llevan ya este Nether).
- `worldgen/feature/InfernalDepositFeature`: manchas de costra de azufre / placa carbonizada / escoria, columnas de obsidiana o basalto y árboles carbonizados; reconoce también los biomas vanilla, así que decora el Nether de mundos ya creados en chunks nuevos.
- Estructuras (`InfernalSiteStructure/Piece`, en cavernas entre Y 34 y 95): Depósito de Refrigeración (losa de escoria, tres tanques con ventanas al refrigerante, tuberías, caseta con 2 cofres) y Puesto de Vigilancia (torre de 18 con plataforma, foco, escalera, 2 cofres y 2 Centinelas de Ceniza persistentes). Botín `chests/infernal_supplies` (sin los gadgets que aún no existen). La fundición y la excavación vendrán con sus jefes.
- GameTest `netherBiomesAndSites`. 59 pruebas pasan.

## 2026-11-12 — Claude — Vehículos abandonados eliminados
- El usuario: "se ven bien pero no los quiero". Quitados por completo: bloques y objetos `car/truck/bus_wreck`, `WreckBlock`, `WreckItem`, `VehicleFeature`, sus modelos y texturas, `wreck_shapes.json`, botín, textos, features y su GameTest, y los generadores `vehicles_gen.py` / `preview_vehicles.py` (se descartó también la optimización de mallas que Codex acababa de hacer). En los mundos donde ya se generaron, esas piezas pasan a aire al cargarlos (Forge puede avisar de bloques que faltan).
- Medición de rendimiento (bajones de FPS al generar el mundo): perfilado con JFR en 400 chunks nuevos; tipo Postapocalíptico ~52 ms/chunk frente a 44-50 ms vanilla; el código del mod es el 0,6 % de las muestras de CPU (casi todo es el ruido del relieve vanilla). Si siguen los bajones, pedir al usuario F3+L (informe de 10 s del cliente y el servidor en `run/debug/profiling`).
- Prueba `netherBiomesAndSites` (fallaba a veces con 0 o 10 centinelas): en el servidor de prueba un chunk nuevo del Nether tarda ~200-400 ticks en activarse y hasta entonces sus entidades no se ven; además el mundo de prueba guardaba los centinelas de ejecuciones anteriores. Ahora usa una zona nueva en cada ejecución, coloca el puesto tras forzar los chunks y espera (`succeedWhen`, límite 1600 ticks) a ver los 2 centinelas. 58 pruebas.

## 2026-11-12 — Claude + Codex — Remodelación de bloques del mundo y del Nether
- El usuario rechazó la primera ronda de Codex entera; en la segunda eligió: **hormigón musgoso A** (matas de musgo desordenadas que caen por los lados, 16 variantes ponderadas en el bloque y 4 en losa/escalera/muro), **viga oxidada B** (perfil en H con imprimación vieja), **tronco muerto B** (corteza carbonizada) y **arena vitrificada B** (costra con lentes de vidrio miel). Generadores `tools/world_block_remodel.py` / `world_block_round2.py` (`--variant`, `--block`), vista previa `preview_world_block_remodel.py`, lámina `build/remodelar_bloques/comparativa_2.png`.
- La viga ya no es un cubo: `block/custom/SteelBeamBlock` (pilar con forma en H girada según `axis`, `noOcclusion`), cajas del modelo de Codex.
- Nether: la Placa Carbonizada pierde las líneas en cruz (filas/columnas 0 y 16 de la textura provisional). Escoria Compactada y Costra de Azufre rehechas por Codex (eligió A: fundición porosa y costra ocre), 4 variantes de 32x32 con rotaciones ponderadas para que no se note la repetición; generador `tools/nether_surface_art.py` (`--variant B` para la otra), vista previa `preview_nether_surface_art.py`. La Carcasa Infernal se queda como estaba (sus juntas son de paneles).
- Arena vitrificada, tercera ronda: el usuario quería "una textura bastante parecida a la del vanilla pero con detalles". Codex pintó arena con la paleta y el grano de la vanilla (sin copiar el PNG de Mojang) y pocos detalles de vidrio y granos chamuscados; elegida la B (11 píxeles de detalle, 4 variantes ponderadas). Generador `tools/vitrified_sand_art.py` (`--variant A` para la más sutil), vista previa `preview_vitrified_sand.py`. Alternativa no usada: referenciar `minecraft:block/sand` en el modelo con una capa de detalles encima (sigue a los paquetes de texturas).

## 2026-11-12 — Claude + Codex — Nether parte 4: calor, ceniza y equipo de preparación
- El usuario eligió calor y ceniza tóxica como peligros del Nether, las cuatro piezas de equipo y "si le aumentamos la dificultad, también la recompensa". Detalle en `docs/PLAN_NETHER.md` (parte 4). Equipo y armadura traídos de la rama `work/nether-por-etapas` y rehechos por Codex (objetos, recargas planas, equipo visible en el jugador). Receta del refrigerador con nieve (el hielo pide toque de seda). 62 GameTests.

## 2026-11-12 — Claude + Codex — Nether parte 5: Fundidor del Abismo
- El usuario eligió fundición con consola, los cuatro ataques y como botín mejoras del equipo, mejora del caza y mucho material (el Núcleo de Forja lo soltará el segundo jefe). Detalle en `docs/PLAN_NETHER.md` (parte 5). La vida máxima de Minecraft es 1024: el aguante extra en multijugador se hace dividiendo el daño. Las pruebas de estructuras aceptan cofres de más (zona aleatoria: puede caer junto a un bastión). 66 GameTests.
- Ajuste tras la primera prueba del usuario ("no tiene animación de caminar", "los ataques son muy débiles"): andar con pasos amplios (muslo 0,75 rad, rodilla, pie, peso, balanceo y brazos; la cantidad de paso se amplifica porque el jefe es lento) y sigue andando a medias durante los avisos. Daño: martillazo 36, fractura 24 + 8 s de fuego, escoria 22 + charcos de 6, sobrecalentamiento 18 + 10 que atraviesa la armadura y +45 de calor; cuerpo a cuerpo 26; pausas entre ataques 24/14 ticks (antes 36/22) y velocidad 0,27.
- Segundo ajuste (usuario): el martillazo cae donde baja el martillo (brazo derecho: delante y 1,4 bloques a su derecha, con el aviso ahí); el sobrecalentamiento atraviesa la armadura y te deja con 1 corazón (si ya tenías menos de ~4 de vida, te mata). Aviso de 2 s (1,4 enfadado) y radio 8: se esquiva alejándose.
- Tercer ajuste (usuario: "lleves lo que lleves te hace el mismo daño, quiebra la progresión"; "no parece que lance la escoria"): el sobrecalentamiento vuelve a ser un golpe normal (la armadura lo reduce) pero de 32 (sin armadura o con hierro mata; con netherita/piroxita deja unos 7 corazones menos). Escoria: animación de lanzamiento por encima del hombro (crisol atrás en el aviso, descarga hacia delante con paso) y las bolas salen del crisol y vuelan en arco 14 ticks con rastro de fuego antes de caer.

## 2026-11-12 — Claude + Codex — Petróleo, gasolina, combustible cinético, gadgets con combustible y motosierra
- Pedido del usuario: encender/apagar gadgets desde su ranura, que cada gadget tenga su combustible, una motosierra que tale el árbol entero con el depósito de combustible, y los líquidos petróleo, gasolina y uno nuevo de gasolina + cinetrita. Eligió combustibles reales, pozos + bomba, refinería nueva y motosierra de tier 2.
- Petróleo en bolsas subterráneas (Y -48 a 30) y algún charco en superficie (mundos/chunks nuevos). Bomba de Extracción -> Refinería -> gasolina (+ brea para asfalto) y Depósitos de Combustible (hierro en la refinería, o cubo de gasolina + 2 hierro = 4). Laboratorio: gasolina + 2 cinetrita = Combustible Cinético; Célula de Combustible Cinético rinde el triple (jetpack, propulsor, taladro, motosierra).
- Gadgets: interruptor junto a cada ranura del Equipo Táctico (apagado no funciona ni gasta). Jetpack y Propulsor Acuático gastan gasolina; Refrigerador, Cargas de Refrigerante (nueva receta con cubo de refrigerante); Filtro, Cartuchos Filtrantes. Repostan solos del inventario al quedar casi vacíos. Visor, impulsor y botas de anclaje siguen con batería. Se quitaron las recetas del Cartucho de Propelente y la Célula de Propulsión (los que haya siguen valiendo).
- Arte de Codex (`tools/petroleum_art.py`, `preview_petroleum.py`): fluidos animados, cubos, brea, célula, bomba y refinería 3D, motosierra 3D con cadena animada. Interfaces con `machine_gui_gen.py`. 72 GameTests.
- Motosierra con sonido real (pedido del usuario): grabaciones CC0 de una Stihl MS260 de Joseph SARDIN (BigSoundBank): arranque al sacarla, ralentí, corte, acelerón y apagado al quedarse sin gasolina; usa el mismo sistema de motor que el taladro (`DrillSounds.Tool`), y los demás jugadores la oyen. Crédito en `CREDITOS_SONIDOS.md`.
- El Depósito de Combustible vuelve a su modelo 3D original (el usuario no pidió cambiarlo); `petroleum_art.py` ya no lo toca.
- Arreglo (usuario: "la motosierra no funciona, no se puede recargar y no tiene animación"): la tecla R solo mandaba la recarga con pistola o taladro; ahora también con la motosierra. Repostaje con espera de 30 ticks como el taladro (`ChainsawItem.startRefuel`). Animación en primera persona (`client/ChainsawClientExtensions`): firme sin golpe de brazo, tiembla al ralentí, se hunde y vibra cortando, se gira de lado al repostar; dos manos en tercera persona. La cadena de los demás jugadores gira cuando el servidor avisa de que cortan. Sin gasolina no corta (una motosierra nueva viene vacía).
- Motosierra: tala también los árboles muertos del páramo (no tienen hojas, y la comprobación de "árbol natural" pedía hojas). Ahora vale si hay hojas naturales o si todos los troncos son troncos muertos.

## 2026-11-14 — Claude + Codex — Nether parte 6: Devorador de Escoria
- El usuario eligió los cuatro ataques (excava y emerge, embestida, escupe escoria, invoca ácaros), excavación con consola y que el Núcleo de Forja sea para un arma de tier 3 (se diseña después). Detalle en `docs/PLAN_NETHER.md` (parte 6). Lo común de los jefes se sacó a `NetherBossEntity`. 74 GameTests.

## 2026-11-14 — Claude + Codex — Lanza Térmica (arma tier 3 del Nether) y Plasma Ígneo
- El usuario eligió una lanza de rayo continuo. Primero se planteó una lente de enfoque, pero el usuario la descartó: quería combinar el Combustible Cinético con algo más para un combustible nuevo -> Plasma Ígneo (cinético + piroxita + azufre). Detalle en `docs/PLAN_NETHER.md` (parte 7). 75 GameTests.
- Lanza Térmica, arreglos tras la prueba del usuario ("no hay rayo, no hay animación de recarga, las partículas son fuego común, dispara con clic derecho y debería ser con el izquierdo"):
  - **Clic izquierdo (mantener) dispara, clic derecho apunta** (zoom 0,8, pose al centro, sin punto de mira), como las demás armas: `client/LanceInput` cancela golpe/uso y manda `ModNetwork.LanceFirePacket` (id 19; al apretar, cada 5 ticks y al soltar); el servidor dispara en `ThermalLanceItem.playerTick` y marca el arma (`Firing`) para que los demás vean el rayo.
  - **Rayo invisible**: era una sola cara con la capa `lightning` (descarta las caras de espaldas). Ahora: textura propia de Codex (`textures/effect/thermal_beam.png`) en capa aditiva (`RenderType.eyes`), dos cintas en cruz + halo, por las dos caras, que fluye a lo largo.
  - **Partículas propias** (`client/HeatParticle`, texturas de Codex): chispas, gotas fundidas, destello del impacto y calima; chispas en la boca. Sin fuego vanilla.
  - **Recarga animada** (tecla R, 34 ticks): baja e inclina el arma, saca el cartucho y mete el nuevo con un golpe (`client/LanceClientExtensions`); al disparar tiembla y retrocede; sobrecalentada tiembla.
  - Regla nueva (memoria): verificar siempre animaciones, recarga y efectos antes de entregar; armas: izquierdo dispara, derecho apunta.
- Lanza Térmica: al apuntar quedaba torcida (el modelo trae 8° de giro en Y en primera persona para verse en diagonal de cadera; las otras armas no). `LanceClientExtensions` compensa ese giro según lo que se apunta: cañón recto al centro con las dos manos (comprobado con el cálculo de la dirección de `build/lanza/boca.json`).

## 2026-11-14 — Claude — Crafteo del Caza del Núcleo
- El usuario eligió: receta con las tres piezas de los jefes del Overworld y que el caza vuele y combata, con los saltos bloqueados. Ensamblador Industrial: Motor Dimensional + Propulsor Vectorial + Núcleo de Vuelo Adaptativo + 24 placas de inercita + 32 titanio + 2 procesadores del núcleo + 6 servos + 6 mecanismos + 8 vidrio (2400 ticks, 500 FE/t). JEI lo explica.
- Saltos: Nether con el Acoplador del Nether (ya estaba); **End bloqueado** hasta el futuro Acoplador del End (`endDrive`). Los demás mundos, libres.
- Multijugador (`entity/boss/BossPartSharing`): la Araña, el Vigía y la Matriarca sueltan su pieza una vez por cada jugador que les pegó (máx. 4), para que cada amigo pueda hacerse su caza. 76 GameTests.
- Acoplador del Nether (pedido del usuario): ya no se instala con clic derecho; se **ensambla con el caza en el Ensamblador Industrial** (caza + acoplador + 8 piroxita + 8 aleación de escoria + 2 componentes abisales; conserva vida y datos: `MachineRecipes.Assembly.upgrade`). Además del salto al Nether, el caza queda **inmune al fuego y la lava, recibe un 25 % de las explosiones** (bolas de ghast) y su **cabina protege al piloto** igual y le quita el calor del Nether (`entity/ship/ShipShielding`, `CoreFighterEntity.shielded`). Para poder meterlo al ensamblador: **agachado + clic derecho con la mano vacía recoge el caza** como objeto (vida y acopladores incluidos). JEI muestra el caza mejorado.
- Prueba `corruptedReplaceVanilla`: acepta más corruptos de la cuenta (una araña natural puede traer un esqueleto jinete).

## 2026-11-14 — Claude — Arreglos pendientes y energía
- **Menas**: Inercita 4 vetas de 6 por chunk (antes 9 de 7, más común que el diamante); Cinetrita 8 de 8 (antes 14 de 9). Solo chunks nuevos.
- **Aleación Antigua** (elegido por el usuario, fiel al lore: la inercita contiene la energía de la cinetrita): 6 hierro + 2 lingotes de inercita + 1 de cinetrita (antes 8 hierro + cinetrita). La Prensa Cinética pasa a necesitar algo de inercita.
- **Reactor de Fisión** ("genera demasiado poco, es nuclear"): hasta **4000 FE/t** (antes 600), empuja 8000 FE/t, batería de 300.000 (tope por la sincronización de 16 bits de la interfaz: energía/10 ≤ 32 767). Una barra (20 min) da hasta 96 millones de FE.
- **Consumo por tiers**: tier 1 (Refinador 20-60, Fabricador 30-40, Cargador) y Laboratorio (30-80) igual, para poder moverlos con un alternador de Create; tier 2 de petróleo más caro (Refinería 120, Bomba 160); Cámara de Reacción igual (150-400); Ensamblador Industrial: kit del reactor 400 (se hace antes de tener reactor), piezas del taladro 600 (antes 250), acoplador del Nether 1500 (antes 400) y **Caza del Núcleo 2000 FE/t** (antes 500: fin de juego, pide un reactor).
- **Prueba frágil** de los jefes del Overworld: `air()` monta una plataforma de 17x17 y despeja el aire, ya no depende del relieve del mundo de prueba. 76 GameTests.

## 2026-11-14 — Claude + Codex — Bala Normal / Cinética, Generador de Combustible, equipo de Inercita
- **Munición** (pedido del usuario: "balas normales y otras de cinetrita con alguna característica especial; otro paso en la progresión"): nueva **Bala Normal** (`STANDARD_ROUND`, plomo + cobre + pólvora; modelo de Codex a partir del de la cinética) para pistola, subfusil y revólver; la **Bala Cinética** se hace ahora con la normal + cinetrita y tiene **impacto cinético** (`item/custom/KineticRounds`): +35 % del daño atravesando la armadura (`damage_type/kinetic_impact`) y empuje, con el estallido cian. Cada cargador (y el revólver) lleva un solo tipo (NBT `KineticRounds`): uno vacío se llena con cinéticas si hay, si no con normales. La bala normal deja un trazador de bala corriente (el de los rifles, desde la boca de la pistola). Guiadas como antes. Enemigos con pistola y supervivientes dan normales.
- **Generador de Combustible** (`machine/FuelGeneratorBlockEntity`, modelo de Codex): gasolina 400 FE/t, Combustible Cinético 1200 FE/t, 1 mB cada 4 ticks (un cubo, 200 s); se llena con tuberías, cubos, Depósitos (250 mB) o Células Cinéticas (500 mB); empuja la energía a lo que tiene pegado.
- **Herramientas de Inercita** (`item/custom/InercitaTools`: tier entre diamante y netherita, 2200 usos, velocidad 9): pican a velocidad completa bajo el agua y en el aire; la espada aturde (lentitud II y debilidad 1,5 s). **Armadura de Inercita** remodelada por Codex (mismos archivos). Pendiente: mangas de la armadura en primera persona (`RenderArmEvent`, ver `build/lote_inercita/integracion.json`).
- Pruebas: las patrullas nocturnas cuentan los drones en toda la altura (el jugador puede estar en una torre) y solo salen en chunks activos; la plataforma de las pruebas de jefes va a altura fija (antes subía en cada ejecución al quedarse guardada en el mundo de prueba). 80 GameTests.

## 2026-11-14 — Claude — Ruinas antiguas: Templo-Taller Antiguo
- Nueva estructura del Overworld `ancient_workshop` (site 5 de `OverworldSiteStructure`/`OverworldSitePiece.workshop`), elegida por el usuario ("Templo-taller"): obra de la civilización que descubrió la cinetrita, **medio enterrada** (suelo 6 bloques bajo la superficie). Escalera desde la superficie al norte, nave de 24×28 de Aleación Antigua con pilares y faros, incrustaciones de cristal cian en el suelo, una **prensa cinética antigua rota** en el centro con cinetrita creciendo, techo hundido a trozos (tierra y grava caídas), dos talleres laterales (mesa de herrería, yunque dañado, afiladora) y **3 cofres** con la tabla nueva `chests/ancient_workshop` (fragmentos/lingotes de cinetrita e inercita, mecanismos de precisión, servos, transductores, balas cinéticas; siempre un **módulo de arma** o, raro, un procesador de núcleo). La guardan 3-4 **Cuerpos de Enjambre**.
- Todo el Overworld; spacing 36 / separación 12, alejada del asentamiento. Añadida a `structuresGenerate` (comprueba el cofre del fondo y la puerta de la escalera). 80 pruebas pasan.

## 2026-11-14 — Claude — Fuera las herramientas de Inercita; efectos propios para la Bala Normal
- **Herramientas de Inercita retiradas** (el usuario las había marcado sin querer): se borran los objetos, `InercitaTools`, recetas, modelos, texturas, textos, entradas de JEI, etiquetas de herramientas y su prueba; `tools/lote_inercita_gen.py` ya no las genera. La armadura de inercita sigue.
- **Bala Normal sin cian** (pedido: "no tiene sentido el celeste"): partículas nuevas `bullet_tracer`, `bullet_spark` y `muzzle_flash` (mismas texturas blancas teñidas: trazador amarillo pálido, chispas de metal que se enfrían a naranja, fogonazo de pólvora que encoge). `WeaponEffectPacket.TRACER` es ahora la bala corriente y `KINETIC` (nuevo) la cinética; `LongGunItem.effects` elige cian solo para el Rifle de Riel o balas cinéticas, y `HandMuzzleEffects` dibuja el fogonazo/estela en primera persona con el mismo color. La pistola con balas normales también salta chispas de metal al impactar. Las cinéticas no cambian.
- Lanzacohetes: fogonazo naranja (`WeaponEffectPacket.POWDER_FLASH`, nuevo) y la estela del cohete usa la llama propia `muzzle_flash` + chispas en vez del fuego genérico de vanilla. El lanzagranadas sigue cian (granadas cinéticas).

## 2026-11-14 — Claude — Bala Cinética: bonus contra máquinas
- Pedido del usuario: mantener el impacto cinético (35 % que atraviesa la armadura + empuje) y añadir ventaja contra máquinas. `KineticRounds.MACHINE_BONUS` = +50 % del daño del disparo contra la etiqueta nueva `tecnocinetico:machines` (dron, torreta, Cuerpo/Avispa/Nodo del Enjambre, esbirros de la Matriarca, Araña de Asedio, Vigía de la Red, Matriarca, Fundición del Abismo). Más chispas cian y chisporroteo al dar a una máquina. Textos de JEI y del cargador actualizados. Prueba `kineticVsMachines`. 80 pruebas pasan.

## 2026-11-14 — Claude + Codex — End, parte 1: enemigos corrompidos
- **Cambio de lore** (usuario): la IA vivió en el End pero se mudó a otro planeta (extremadamente hostil, para más adelante); en el End quedan los restos de su red, que corrompen a las criaturas. Plan por partes en `docs/PLAN_END.md` (incluye la llegada con torres destruidas, temblor, corrupción y Dragón modificado con un enemigo por cristal, que pidió el usuario).
- `end/EndMobEvents` (solo en el End, se restaura al salir): Enderman 60 vida / 6 armadura / 10 daño, hostil a 16 bloques (no con armadura completa de Nulita) y **Salto de desfase** (aviso de glitches + mirada, aparece a la espalda y golpea); Shulker 45 vida y **Ráfaga** de 3 balas con aviso; Endermite 16 vida / 4 daño.
- Partícula `data_glitch` (`client/GlitchParticle`, texturas de Codex teñidas magenta/violeta, salta de sitio y parpadea).
- Modelos corrompidos de Codex (`EndRemodelLayers`, `tools/end_remodel_gen.py`, vista previa en `build/end_remodel/`) conectados en `EndRemodelRenderers` solo dentro del End: el enderman cambia los ojos vanilla por su brillo; el shulker usa una sola textura también en la cabeza (sustituye `ShulkerHeadLayer`).
- Prueba `EndMobGameTests.endCorruptedMobs`. 81 pruebas pasan.

## 2026-11-14 — Claude + Codex — End, parte 2: llegada y Dragón modificado
- Detalle en `docs/PLAN_END.md` (parte 2). Torres rotas, despertar con temblor y corrupción del suelo, Dragón del End Corrompido (400 vida, dureza en grupo) con 10 Torretas-repetidor que lo curan y disparan, aliento corrompido (efecto Corrupción de datos), Pulso EMP (efecto que apaga gadgets salvo Mk III), Lluvia de datos y refuerzos a mitad de vida. Botín por jugador: Acoplador del End (salto al End, en el Ensamblador sobre el del Nether), Núcleo de Datos (gadgets del Nether Mk III), Núcleo de Navegación (siguiente paso) y nulita.
- Técnica: access transformer activado en `build.gradle` para `EndDragonFight`; estado en `EndArenaData` (SavedData del End); partículas y daño en el servidor, temblor por paquete (id 20).
- Arte de Codex: torreta (`EndRelayTurretModel`), textura del Dragón (sustituye `minecraft:textures/entity/enderdragon/dragon.png` y `dragon_eyes.png`, dibujo propio sobre el UV vanilla), `corrupted_end_stone`, objetos, iconos de efectos y superposición de corrupción (`tools/end_part2_gen.py`).
- 83 pruebas pasan.
- Arreglo (usuario: "el Dragón se acerca a las torretas y les hace daño"): las Torretas-repetidor ignoran todo daño del Dragón (cuerpo/alas, aliento, bolas de fuego y sus nubes) y no les afectan los efectos de pociones; los jugadores las siguen dañando. Prueba `dragonSparesTurrets`. 84 pruebas.

## 2026-11-14 — Claude — Rendimiento
- **Figuras de partículas en un solo paquete** (`network/ParticleShapePacket`, `util/ParticleShapes`, `client/ParticleShapesClient`): líneas, anillos, discos, curvas y abanicos que antes eran un `sendParticles` por punto (un paquete por punto y por jugador). Convertidos: haz cinético de la pistola (recto y guiado; ~150 paquetes por disparo a 50 bloques → 1), cañones del caza, Lanzador de Arco, láser de torretas y drones (`CoreShots`), escaneo de drones, haz y pisotón de la Araña y del Anclador, anillos de los jefes, Torreta-repetidor, EMP y lluvia de datos del End, onda de la Hoja Cinética, anillo de la armadura, líneas y grieta de los jefes del Nether.
- **HUD del caza**: el objetivo del misil se calculaba dos veces por fotograma (caja de 240 bloques + línea de visión); ahora se guarda 4 ticks (`lockTargetCached`).
- **Equipo Táctico**: el paquete de gadgets visibles a los demás jugadores solo se manda cuando cambia lo que se ve (gadget y nivel), no cada vez que se gasta batería (el jetpack la gasta cada 2 ticks).
- Jefes del Nether: la comprobación de "nadie cerca" recorre la lista de jugadores en vez de buscar entidades por zona cada tick.
- Revisado y ya bien: manejadores por tick (limitados por fase/lado/intervalo), radiación (392 bloques por jugador y segundo), sincronización de máquinas (cada 4-5 ticks), patrullas nocturnas. Los modelos de Codex (20-110 cubos por mob) no se tocan.
- Prueba `PerformanceGameTests.particleShapePacketRoundTrip`. 85 pruebas.

## 2026-11-14 — Claude — El Dragón esquiva la isla y las torres; generación más ligera
- **Dragón** (usuario: "traspasa los muros", elige "esquivarlo"): el vanilla no choca con nada. El modificado mira cada tick 3, 6 y 10 bloques por delante con las cajas de cada parte (cabeza, cuello, cuerpo, alas, cola); si va a meterse en bloques sube (y frena un poco), y si ya está dentro sale hacia arriba (`EndArena.steer/obstructed/avoid`). No se aplica al aterrizar, posado, en vuelo estacionario ni muriendo. Ya no sale por debajo de la isla: aparece en el vacío junto al borde (columna sin suelo a 70-140 bloques, `emergePoint`) y sube. Prueba `dragonAvoidsWalls`.
- **Generación** (usuario: los biomas nuevos parecen dar lag): las carreteras se ejecutan en todos los chunks y consultaban el bioma (interpola 8 celdas) en las 256 columnas; ahora primero se calcula si pasa una línea de calle/autopista y solo entonces altura y bioma (mismo resultado, ~3/4 menos consultas). La fuente de biomas del Nether (`InfernalBiomeSource`) no tenía caché: miles de búsquedas en el registro por chunk; ahora la tiene, como la del Overworld. Revisado y bien: cantidades de las features, cráteres (acotados), reglas de superficie.
- 86 pruebas.
- Quitada la feature `debris_bits` (Pedazos de Escombro sueltos) de la Megaciudad, Ruinas Cubiertas, Tundra en Ruinas, Costa de Chatarra y Praderas de Chatarra: a veces caía uno encima de otro y se veía mal (usuario); quedan los escombros y montones de chatarra. También retirada de `tools/world_features_gen.py`. El bloque sigue existiendo.

## 2026-11-14 — Claude — Recetas: lo que faltaba y equilibrio con la progresión
- Auditoría de los 282 objetos (recetas JSON, máquinas, ensambladores, prensas, botín y generación). Sin receta a propósito: botín de jefes, huevos, cubos, bloques de estructura, productos de máquinas en código; los Cartuchos de Propelente y Células de Propulsión son combustibles antiguos (se sustituyeron por la gasolina) y siguen sin receta.
- **Nuevas**: Resistencia 330 Ω (cobre + carbón + arcilla → 4; el Cargador de Celdas la pedía y no se podía fabricar). Reciclaje del mundo (pedido del usuario): Poste de Luz → 3 palos, Cruceta → 2 palos, Montón de Chatarra y piezas de farola → pepita de hierro (horno y alto horno), 4 Cables Eléctricos → lingote de cobre, 2 Escombros → grava.
- **Equilibrio**: balas de rifle y cartuchos de escopeta ya no piden cinetrita (eso queda para la Bala Cinética): a mano cobre/papel + pólvora + 3 pepitas de plomo; fabricador de rifle 5 pepitas + cobre + 2 pólvora → 2. El Acoplador Cinético Bruto sale de 2 en 2 por Bloque de Aleación Antigua (cada servo lleva uno: la exoarmadura costaba 9 bloques). Laboratorio: 2 chatarra → 2 polvos de hierro (antes 3).
- `WorldgenGameTests.structuresGenerate`: más intentos para colocar las estructuras pequeñas (fallaba a veces según dónde caía la prueba). Prueba nueva `RecipeBalanceGameTests`. 87 pruebas.

## 2026-11-14 — Claude — Más rendimiento: luces de máquinas y radiación
- Revisión de lo que corre cada tick (mobs del Nether/End, drones, torretas, máquinas, HUD y renderizadores del cliente, generación): casi todo ya iba cada 10-20 ticks o con cachés.
- **Luz de estado sin parpadeo** (`util/StatusLight`): máquinas eléctricas, prensa automática y ensamblador cambiaban POWERED en cuanto la energía bajaba del consumo; con la energía justa parpadeaba casi cada tick y cada cambio obliga al cliente a reconstruir la sección del chunk. Ahora el cambio tiene que mantenerse 10 ticks.
- **Radiación**: antes de recorrer los ~400 bloques alrededor de cada jugador cada segundo, mira la paleta de las secciones; sin uranio se lo salta.
- Pruebas nuevas `radiationSkipsCleanSections` y `statusLightDebounce`. 89 pruebas.

## 2026-11-14 — Claude + Codex — End, parte 3: Gusano de Datos y Espectro de Datos
- Elección del usuario: enemigos nuevos en las islas exteriores (Gusano de Datos y Espectro de Datos), más duros que el enderman corrupto. Detalle en `docs/PLAN_END.md` (parte 3).
- Código: `end/EndEntities`, `DataWormEntity` + `DataWormPart` (multiparte de Forge, segmentos con vida propia), `DataSpecterEntity`; renderizadores `DataWormRenderer` y `DataSpecterRenderer`; huevos, botín, `forge/biome_modifier/end_spawns.json`, textos.
- Arte de Codex: `DataWormModel` (cabeza con fauces, segmento, cola), `DataSpecterModel` (emisor físico + proyección), texturas y `tools/end_part3_gen.py`; vistas previas en `build/end_part3/`.
- "Corrompido" → "Corrupto" en todos los textos (Núcleo de Datos, Piedra del End, Dragón del End, mensaje de victoria) y en la documentación viva.
- Pruebas `EndEnemyGameTests` (4). 93 pruebas.

## 2026-11-14 — Claude — Rendimiento: línea de visión de los mobs
- Drones, torretas, avispas, centinelas del Nether, jefes del Overworld, Ancla y Espectro de Datos trazaban un rayo de visión en cada llamada (el dron, hasta 3 por tick). Ahora usan la vista en caché de Minecraft (`getSensing()`: un rayo por objetivo y tick).
- La Torreta Centinela y la Torreta-repetidor del End buscan objetivo con vista cada 4 ticks (antes cada tick, un rayo por jugador cercano); la centinela además olvida el objetivo cuando deja de verlo.
- Revisado sin cambios: generadores y reactor (ya cachean a quién mandan energía), esquiva del Dragón, eventos de aparición y de minería. 93 pruebas.

## 2026-11-15 — Claude — Huevos de todos los mobs nuevos y modificados
- Pedido del usuario: todos los mobs nuevos, también los modificados, en la pestaña de Tecnocinético.
- Faltaban: Torreta-repetidor y Cría de la Matriarca (huevos normales).
- Modificados (vanilla mejorados en su dimensión): Piglin, Piglin Bruto, Piglin Zombificado, Ghast, Blaze y Esqueleto Wither **Infernales**; Enderman, Shulker y Endermite **Corruptos**. Sus huevos (`VariantEggItem`) los crean ya marcados (`MobVariants`): conservan vida, armas, ataques y aspecto en cualquier dimensión (los piglins no se zombifican fuera del Nether). Los que aparecen de forma natural siguen igual que antes (solo en su dimensión). El Dragón no tiene huevo (fuera del End rompería bloques y daría vueltas al 0,0).
- Prueba `VariantEggGameTests`. La del Vigía (`watcherKeepsFlyingAndVariesAttacks`) dependía de dónde caía en la rejilla de pruebas: el "atacante" se iba a más de 40 bloques (el Vigía lo olvida) y restos de otras pruebas le tapaban la vista; ahora la arena es grande (va sola en su lote) y el atacante no sale de ella. 94 pruebas.

## 2026-11-15 — Claude + Codex — End, parte 4: estructuras de la red, Puerto de Lanzamiento y Élitros de Propulsión
- Quitado el Gusano de Datos (entidad, partes, renderizador, modelo y texturas, huevo, botín, aparición, textos y pruebas).
- Estructuras del End: Nodo de Datos, Granja de Servidores y el Puerto de Lanzamiento único con su cráter, edificios, registros de lore y botín (detalle en `docs/PLAN_END.md`, parte 4). Núcleo de Navegación: señala el Puerto en el End.
- Bloques de la red (arte de Codex, `tools/end_part4_gen.py`): Blindaje, Rack, Terminal (lore), Cristal y Cable de Datos.
- Élitros de Propulsión (receta con el Jetpack Mk III; empuje con combustible al planear). Capa propia para jugadores y soportes de armadura; receta en JEI.
- `tools/render_dump.py`: colores de los bloques del End; las pruebas del End vuelcan sus estructuras en `run/gametest_dump/`.
- Pruebas `EndStructureGameTests` (3). 95 pruebas.

## 2026-11-15 — Claude + Codex — Reloj de Navegación y Satélite de Reconocimiento (último añadido de la v1)
- Pedido del usuario: gadget de muñeca con mapa, localizador de estructuras y marcadores; funciona tras desplegar un satélite fuera del planeta (con logro).
- Elecciones: se despliega subiendo por encima de Y 320 y usándolo; uno para todo el servidor; mapa del terreno explorado con opción de buscar una estructura concreta; marcadores personales con opción de compartir, estructuras detectadas comunes.
- Ranura nueva del Equipo Táctico: **muñeca** (GUI de Codex con 5 ranuras; el reloj se ve en el brazo izquierdo, también con brazos finos).
- Recetas: Reloj (cuero, panel de cristal, redstone, brújula, titanio) y Satélite (sensores de luz solar, titanio, Procesador del Núcleo, Celdas de Combustible Cinético, pararrayos).
- Arte de Codex: iconos, GUI y la pieza del brazo (`tools/wrist_map_gen.py`; vistas en `build/wrist_map/`).
- Pruebas `MapGameTests` (4). 99 pruebas.

## 2026-11-15 — Claude — Modpack v1 para probar de verdad
- Carpeta en el escritorio "Tecnocinetico Modpack v1": instalador de Forge 1.20.1-47.4.10, `mods/` (el jar del mod + Create 6.0.8, Create Crafts & Additions 1.3.3 y JEI 15.74.0.234 oficiales de Modrinth, comprobados por SHA-1) y LEEME.txt con la instalación (cliente, LAN y servidor dedicado).
- `build.gradle`: `filteringCharset = 'UTF-8'` en processResources (en Windows el mods.toml del jar salía en Windows-1252 y "Tecnocinético" se vería roto en la lista de mods).
- Sin probar aún con el juego real (cliente ni servidor dedicado).

## 2026-11-15 — Claude — Fuera los Pedazos de Escombro
- El usuario los seguía viendo: la generación suelta ya se había quitado (625a1e9), pero la Fábrica Abandonada y los edificios en ruinas aún los ponían. Eliminado el bloque `debris_layer` por completo (registro, estructuras, receta, botín, modelos, etiqueta, textos y `tools/world_blocks_gen.py`). En mundos ya generados los que hubiera desaparecen (pasan a aire).
- Exige Forge 47.4.10 o más nuevo (`forge_version_range`): con NeoForge/Forge 47.1 el mod no arranca y ahora lo avisa al cargar.

## 2026-11-15 — Claude — v2: rendimiento medido
- v2 = rendimiento + equilibrio de recetas antes de añadir contenido. Banco nuevo `BenchmarkGameTests` (con `TECNO_BENCH=1`) con muestreo de pila.
- Medido (µs por tick y mob, 16 a la vez; zombi vanilla ≈ 16-19): Devorador de Escoria 559 → 39, Anclador 233 → 31 (buscaban camino en cada tick: `util/Chase`); también la Araña de Asedio, el Fundidor, los guardianes del Overworld y el Artillero Corrupto usan `Chase`. Araña de Asedio (~170) y Matriarca (~70): colisiones vanilla de cajas enormes, normal para un jefe único.
- Máquinas en reposo: Bomba de Extracción 5,4 → 0,2 µs (se salta secciones sin petróleo por la paleta y descansa 10 s tras recorrer la columna); Ensamblador de Armas 6,6 → 0,8 (sin buscar receta si está vacío). El resto, < 3 µs.
- Generación de chunks: el código del mod es ~0 % del tiempo en Overworld, Nether y End (lo caro es el ruido vanilla).

## 2026-11-15 — Claude — v2: revisión completa de recetas
- Herramienta nueva: volcado de todas las recetas (`RecipeAuditGameTests`, con `TECNO_AUDIT=1`) + `tools/recipe_audit.py` (coste en hierro equivalente, usos, objetos sin origen). Ver HERRAMIENTAS.
- Resultado: la progresión de materiales y máquinas es coherente (refinador ×2, laboratorio ×3 con ácido, menas más difíciles = más energía; titanio y uranio solo en la Cámara de Reacción; tier 3 con Procesador del Núcleo ≈ 35-55, tier 2 ≈ 5-18). Armaduras: cada tier protege más y cada set tiene su bono.
- **Armas** (daño por segundo sostenido): dos de tier 2 igualaban o superaban al Fusil de Asalto de tier 3. Ametralladora Ligera 6 → 4 de daño (60 → 40/s), Rifle Semiautomático 6 → 8 ticks entre disparos (43 → 33/s), Fusil de Asalto 7 → 8 de daño (47 → 53/s).
- Quitada la **Bala de Riel** (objeto muerto: el Rifle de Riel usa balas de rifle); la Araña de Asedio suelta balas de rifle en su lugar.
- Pendiente de decidir con el usuario tras jugar: el Kit del Reactor de Fisión es lo más caro fabricable (16 bloques de plomo, 32 de titanio, 2 Procesadores).

## 2026-11-15 — Claude + Codex — v2: munición cinética en todos los calibres y 16 ranuras de suministros
- Nuevas: Balas de Rifle Cinéticas, Cartuchos Cinéticos y Cinta de Rifle Cinética (modelos de Codex, `tools/kinetic_ammo_gen.py`). Receta a mano (normal + 2 fragmentos de cinetrita) y en el Fabricador (2 normales + 3 fragmentos → 2); la cinta, con 3 paquetes cinéticos.
- `KineticRounds.kineticOf/pack/chooseFor/isPackOf` para cualquier munición; `LongGunItem.kineticCapable()` sustituye a la comprobación de calibre de pistola (escopetas, rifles, francotirador, ametralladora, minigun, revólver y Rifle de Riel ya disparan cinéticas con su impacto); cargadores y su receta de carga aceptan la versión cinética de su munición (un tipo por cargador).
- Equipo Táctico: **16 ranuras de munición** (4x4) que aceptan cualquier suministro (`TacticalGear.isSupply`: munición, cargadores, recargas de gadgets y la etiqueta `tecnocinetico:tactical_supplies`: granadas, cohetes, células de pulso y plasma, combustible, celda universal, flechas y cohetes de fuegos artificiales). Comida en una fila de 9. Ventana 176x248 (GUI de Codex). Índices nuevos: suministros 0-15, comida 16-24, gadgets 25-29; `load` recoloca los equipos guardados.
- Repostan también desde esas ranuras: gadgets (`GadgetFuel`), Élitros de Propulsión, motosierra, taladro y Lanza Térmica.
- Pruebas `KineticAmmoGameTests` (2). 104 pruebas.

## 2026-11-15 — Claude — Mapa del reloj con aspecto de terminal táctico
- Pedido del usuario: que el mapa se vea más tecnológico. `WristMapScreen` rehecha con paleta ámbar sobre grafito (la de la pantalla del reloj; sin cian ni magenta): barra superior (enlace satelital con punto que parpadea, dimensión y hora), cuadrícula con coordenadas que se adapta al zoom, líneas de barrido, barrido de radar, viñeta, marco con esquinas y marcas, brújula, jugador con pulso de radar, estructuras como rombos con nombre al acercar, marcadores como chinchetas, fijación animada del objetivo buscado, barra de escala, botones propios (`TechButton`) y panel en secciones (Localizador, Marcadores, Estado con señal).

## 2026-11-15 — Claude + Codex — Intrusor de Red (cierre del End)
- Gadget de muñeca del End: tecla H mirando a una máquina de la IA (etiqueta `tecnocinetico:hackable`: drones, torretas centinela y repetidoras, Enjambre, Cría, Anclador, Centinela de Ceniza, Espectro de Datos; sin jefes) hasta 16 bloques. 1 s de subida con rayo de datos verde y barra en la barra de acción; después la máquina es aliada 15 s (contorno brillante): ataca a los enemigos cercanos, incluidas otras máquinas, y nada de lo suyo puede dañar a un jugador. Recarga de 3 min (NBT `ReadyAt` en el gadget). Lógica en `end/NetworkHack`; las máquinas con IA propia (torretas, avispas, Espectro) le preguntan su objetivo. Receta: 4 nulita, Procesador del Núcleo, 2 transductores piezoeléctricos, Núcleo de Datos y Mecanismo de Precisión.
- **Segunda muñeca** en el Equipo Táctico (ranura 30, junto a la munición): cualquier gadget de muñeca va en cualquiera de las dos; el reloj o el intrusor se dibujan en el brazo que toque (arte de Codex: `tools/network_intruder_gen.py`).
- La prueba de ataque del Vigía va en su propio lote con arena grande (fallaba según dónde caía en la rejilla).
- Prueba `NetworkHackGameTests`. 105 pruebas.

## 2026-11-15 — Claude — v2: equilibrio de combate
- Herramienta nueva: `CombatAuditGameTests` + `tools/combat_audit.py` (ver HERRAMIENTAS).
- Hallazgo: los jefes del Overworld eran más duros que los del Nether, que van después (Matriarca con armadura 22/12, por encima de la netherita: las balas normales le hacían el 20 %).
- Ajustes: **Matriarca** armadura 22/12 → 16/8, golpe 28 → 22, golpe en área 26 → 20 (+3 por fase). **Vigía** armadura 18/8 → 15/6, golpe 22 → 18. **Dragón corrupto** 400 → 600 de vida.
- Sin cambios: los mobs normales de cada etapa (6-30 golpes para morir según el ataque; los golpes fuertes van avisados) y los jefes del Nether.

## 2026-11-15 — Claude — Arreglos del hackeo
- Una máquina hackeada no podía dañar a las de su tipo: sus disparos (`CoreShots`, Torreta-repetidor, pisotón del Anclador, Espectro) ignoraban a sus "aliados" y las víctimas eran inmunes a sus compañeras (Nether entre sí, Enjambre/Matriarca/Cría, drones de la Araña). Ahora, si el atacante o la víctima están hackeados, esas alianzas no cuentan (solo se respetan entre hackeadas).
- Sin botín ni experiencia: el golpe de una máquina hackeada se apunta al jugador que la hackeó (`setLastHurtByPlayer`): suelta experiencia y el botín de "matado por un jugador", y el mérito es suyo.
- Prueba `hackedMachineHurtsItsKindForThePlayer`. 107 pruebas.

## 2026-11-15 — Claude — v2: ritmo de progresión
- Herramientas nuevas: `OreAuditGameTests` (cuenta las menas de 10x10 chunks recién generados por dimensión -> `run/ore_audit.json`) y `tools/progression_audit.py` (descompone el kit de cada etapa en materias primas y lo pasa a "chunks enteros que habría que minar", con laboratorio x3 y solo con horno). Ver HERRAMIENTAS.
- Resultado (con laboratorio / solo horno): etapa 1 ≈ 1 chunk de hierro; etapa 2 ≈ 2 chunks de hierro + 1,6/4,7 de inercita; etapa 3 ≈ 2 + titanio 0,6; Nether ≈ 1,5/4,5 de piroxita; End ≈ 6,6 chunks de islas exteriores de nulita (la netherita completa son 10,2; la armadura de diamante 1,8). Sin saltos: cada etapa pide su material.
- Hallazgos: la inercita era tan rara como el diamante (13,5 por chunk) y la etapa 2 pide 2,6 armaduras de diamante de ella (cuello de botella) -> vetas 4 -> 6 por chunk (~18-20). El estaño salía 36 por chunk y nada pide más de 11 -> vetas 10 -> 6. La Combate Mk III pide nulita y piroxita: es equipo del End (no de la etapa 3). La nulita solo sale en las islas exteriores (1,6-3 por chunk de superficie, según cuánta tierra haya), no en la central.
- Sin cambios: tiempos y consumo de máquinas (5-11 s y 20-80 FE/t por pieza, de sobra para un alternador), procesadores de núcleo (caen de torretas y Ancladores), azufre (también polvo de blaze + carbón).

## 2026-11-15 — Claude — v2: FPS (medición en el juego y pasada brillante recortada)
- Herramienta: `/tecnoperf arena` + `/medirfps <s>` (ver HERRAMIENTAS). Primera medición (arena con todos los mobs, distancia 12, fancy): los mobs del mod cuestan 60-300 µs de render cada uno (vaca 38, abeja 28), el Devorador de escoria 958 y la Fundición abisal 522; toda la arena ~6 ms por fotograma.
- Causa común: la capa brillante (RenderType.eyes) de casi todos los mobs redibujaba el modelo entero. Nuevo `client/GlowMask` (+ `GlowEyesLayer`): la primera vez lee la textura de brillo y apunta qué piezas tienen algún píxel encendido bajo sus UV; en esa pasada las demás no se dibujan (skipDraw) y las ramas sin brillo se ocultan. Idéntico en pantalla (eyes es aditivo y no escribe profundidad). Aplicado a los 19 renderizadores con brillo. Access transformer: `ModelPart.cubes`, `Cube.polygons`, `Polygon`, `Vertex`.
- Resultado: Fundición −35 %, Matriarca −33 %, Vigía −21 %, Devorador −19 %, ghast/piglin del Nether ~−40 %; los mobs pequeños, dentro del ruido. El Devorador sigue en ~780 µs: su modelo tiene 455 cubos (el coste es la pasada normal).


## 2026-12-04 ? Codex ? Paquete local actualizado para jugar
- Generado y reobfuscado el JAR del c?digo actual (commit 3347f1f m?s los cambios locales de rendimiento: ModelLod, GlowMask, RenderProfiler, PerfArenaCommand y access transformer). Sin modificar esos cambios ni hacer commit/push. SHA-256: `3cc34ad98769b07fe0244fe8ce577b2999be3e93d181b0c0bca6ba7a2b363dab`.
- Entrega: `build/Modpack_actualizado/` y ZIP fechado del mismo nombre; conserva Forge 47.4.10, Create, Create Crafts & Additions y JEI del paquete del escritorio. `ACTUALIZAR.cmd` copia el JAR al destino pedido, guarda respaldo fuera de mods y comprueba SHA-256. La sesi?n solo tiene lectura sobre esa carpeta del escritorio, por lo que la copia final requiere ejecutar ese actualizador desde Windows.
- Validado: integridad ZIP, clase ModelLod incluida con nombres de producci?n, access transformer actual, huellas del c?digo sin cambios durante el empaquetado y `check_models.py`. Las tareas de empaquetado terminaron. GameTests: Minecraft carg? registros pero no pudo abrir `run` (AccessDeniedException del entorno); las pruebas no llegaron a ejecutarse, aunque Gradle devolvi? ?xito en el lanzamiento. No se ha abierto el cliente.
- Para sortear restricciones de cach?/ZIP de Java se us? configuraci?n temporal dentro de build: misma ForgeGradle 6.0.54 descargada, cach? local y bibliotecas extra?das para reobfuscaci?n. JAR anterior conservado en `build/release_previous/`.

## 2026-12-05 — Claude — Animales en el terreno post-apocalíptico y algas sueltas
- Queja: en un mundo nuevo no salían vacas, cerdos, ovejas ni gallinas. Leído el mundo guardado (entidades y superficie por bioma): 0 animales en 1006 chunks. Causas: los animales vanilla solo aparecen sobre `#animals_spawnable_on` (hierba) y estos biomas tapan mucha hierba con ceniza, asfalto, hormigón, grava o musgo; además casi solo salen al generarse el terreno.
- Cambios: `#minecraft:animals_spawnable_on` + ceniza, hormigón con musgo, tierra gruesa, musgo y grava (no asfalto). Los 7 biomas con animales de granja (Taiga de Ceniza, Pantano de Refrigerante, Megaciudad, Tierras Fracturadas, Selva Industrial, Ruinas Invadidas, Praderas de Chatarra) pasan de 0,10 a 0,15 de probabilidad de animales al generar (`ModBiomes.moreAnimals`, regenerado con runData). Solo se nota en chunks nuevos.
- Fallo encontrado de paso: ~900 algas sueltas como objetos en el fondo del mar. Los montones de escombros/chatarra submarinos se colocaban en cualquier bloque "con agua" (`matching_fluids`), también dentro de algas, que se partían. Ahora solo en agua pura (`matching_blocks: water`; `tools/world_features_gen.py`).
- Comando nuevo `/tecnoperf censo [radio]`: lista los mobs cargados alrededor por tipo y cuántos son animales.

## 2026-12-05 — Claude — v2: FPS, detalle por distancia
- `client/ModelLod`: en los modelos de 40 cubos o más (los del mod y los remodelados de Nether/End), antes de dibujar cada mob calcula cuántos píxeles mide en pantalla una unidad del modelo (distancia a la cámara, escala del renderizador por su `scale()`, campo de visión: con mira no recorta) y deja de dibujar los cubos cuyo lado medio mediría menos de 2 px (nunca los de más de 3 unidades); al acabar el mob los restaura. Access transformer: `ModelPart.cubes` sin final. `GlowMask` mira siempre los cubos completos (`ModelLod.fullCubes`).
- Medido con la arena a 40 bloques (`/tecnoperf arena 40`, `/medirfps 20 sin_detalle_distancia` frente a `/medirfps 20`): 80 -> 89 FPS; render de mobs −21 % en total; dron −68 %, enderman del End −54 %, Espectro −50 %, blaze −48 %, shulker −42 %, piglin bruto −38 %, Devorador y Fundición −19/−20 %. El usuario ve desaparecer alguna pieza de lejos y le compensa.

## 2026-12-15 — Claude — Guía de progresión: árbol de logros, terminal de objetivos y JEI
- Pedido del usuario: una guía clara de la progresión (opcional de seguir); árbol de logros sí, pero nada de manual/libro "anticuado". Eligió **terminal de objetivos + información en JEI**.
- `tools/guide_gen.py` (fuente única): 6 etapas (Supervivencia, Electricidad, Arsenal del Núcleo, Guardianes, Nether, End) y 54 pasos, cada uno con qué hacer / dónde se consigue / para qué sirve en es y en. Genera los logros `data/tecnocinetico/advancements/guide/*.json` (cuelgan de `root`; cada etapa es una rama nueva que sale del primer paso de la anterior), `assets/tecnocinetico/guide/steps.json`, la etiqueta `tecnocinetico:guide_power_sources` (alternador y demás de Crafts & Additions con `required: false`, para no depender del mod) y los textos (borra y reescribe sus claves `guide.*` y `advancements.tecnocinetico.guide.*`; llama a `sync_lang.py`).
- Criterios: tener un objeto (cualquiera de la lista o todos, con contador 1/3), entrar en una dimensión o `impossible` (el satélite: `MapEvents.deploy` concede ahora `satellite_deployed` y `guide/satellite`). Los jefes cuentan por su pieza (cada jugador recibe la suya), así que funciona igual en multijugador.
- `client/guide/ObjectivesScreen` (tecla **O**, o tercera pestaña "Objetivos" del inventario / Equipo Táctico): terminal ámbar como la del mapa. Etapas con barra de progreso (descripción al pasar el ratón), pasos con ✔ / ▶ (siguiente) / pendiente y barra si van a medias, y panel de detalle con qué hacer, dónde y para qué, más "Ver receta" (abre JEI si está). Lee el progreso de los logros del cliente (`ClientAdvancements.progress`, access transformer); no manda nada al servidor. Los pasos que el servidor aún no envía (lejanos) salen como "Más adelante".
- JEI: cada objeto de un paso tiene una página de información con "Dónde" y "Para qué sirve" (`JeiBridge.addGuideInfo`, lee `steps.json`). `JeiBridge.showRecipes` para el botón de la terminal.
- Corregida la descripción del Procesador del Núcleo ("solo en las Instalaciones de la IA" ya no era cierto).
- GameTests: los logros cargan sin errores. Fallan `nightpatrols` ("Se acumularon 6 drones": el tope de 5 se respeta en el código; parece que un dron nacido en un chunk aún no cargado no se cuenta) y, una vez, `endnetworksitesgenerate` (ya conocido como intermitente). Ninguno toca la guía; anotados en PENDIENTES.

## 2026-12-15 — Claude — Estructuras del mod también en mundos normales
- Pedido del usuario: aunque no se elija el mundo "Postapocalíptico", las estructuras deben salir (hacen falta para progresar).
- Causa: las etiquetas `tags/worldgen/biome/has_structure/*` de las 13 estructuras del Overworld solo listaban biomas del mod, que en un mundo normal no existen (no salían las arenas de los 3 jefes, ni asentamientos, búnkeres, fábricas, colmenas, ruinas...). Menas, petróleo, mobs, Templo-Taller, Nether y End ya funcionaban (usan `#is_overworld`, `#is_nether` o biomas vanilla del End).
- `tools/vanilla_structure_tags.py`: lee `ModBiomes.VANILLA_TO_MOD` y añade a cada etiqueta los biomas vanilla que sustituye cada bioma del mod (p. ej. Instalación de la IA: badlands, colinas ventosas, llanuras; Laboratorio del Enjambre: deep_dark). Misma estructura en el mismo tipo de terreno en los dos mundos. Idempotente.
- GameTest `vanillaWorldHasModStructures`: busca (como /locate, 150 chunks) las 14 estructuras del Overworld en el mundo vanilla del servidor de pruebas; todas salen (Instalación de la IA a ~2000 bloques, Antena ~2800, Laboratorio ~2200 desde el origen de la prueba).
- Guía: los pasos de los 3 jefes dicen también los biomas del mundo normal.
- `hackTurnsMachineIntoAlly` era frágil: la máquina hackeada elegía el zombi de una prueba vecina (más cerca al moverse la cuadrícula de pruebas). Ahora acepta cualquier enemigo no jugador. 109 pruebas pasan.


## 2026-12-15 — Claude — Sitios del yermo, parte 1: Fortín de Saqueadores
- Pedido del usuario: más estructuras con botín y enemigos que salgan en cualquier mundo (bandidos, destructor de la IA, submarino, avión de carga, base militar). Se entregan por partes; esta es la primera. Desde hoy ya no hay Codex: Claude hace también modelos y arte.
- Saqueadores (`entity/bandit/BanditEntity`): humanos hostiles con 3 papeles — asaltante (machete, cuerpo a cuerpo), tirador (pistola 50 %, escopeta de tubo 32 %, revólver 18 %) y francotirador (rifle de cerrojo, se queda en su puesto). Atacan a jugadores, supervivientes y gólems; se avisan entre ellos; 30 % con casco o peto de chatarra. Papel, aspecto y "casa" (radio) se guardan en NBT.
- Cabecilla (`BanditChiefEntity`): 160 de vida, armadura 10, escopeta de bombeo, barra de jefe a 32 bloques; lanza granadas cinéticas (6–20 bloques, con línea de visión) y a media vida toca el cuerno y llegan 3 refuerzos (una sola vez).
- La IA de disparo del Artillero Corrupto pasa a `entity/custom/GunAttackGoal` (reutilizable, con `damage()` y `holdPosition()`).
- Arte: `tools/bandit_gen.py` — 6 aspectos (asaltante A/B, tirador A/B, francotirador con ghillie, Cabecilla con máscara de acero soldado y abrigo), textura 128x128 = piel de jugador + muestras de material para las piezas en relieve; genera `BanditLayers.java` y la hoja `build/bandit/bandidos.png`. `BanditModel` muestra las piezas de cada aspecto y apunta el arma (a dos manos las largas).
- Estructura nueva `wasteland_site` (`WastelandSiteStructure` + `WastelandSitePiece` con herramientas en coordenadas locales, mobs por chunk) — sitio 0 = `BanditCamp`: muralla de chapa con postes y púas, portón con coche volcado, 4 torres (2 con francotirador, 2 con barril), chabola del Cabecilla con su cofre, 4 tiendas, hoguera; 7 saqueadores + 2 francotiradores + Cabecilla. Solo en tierra casi llana; biomas de tierra del mod + vanilla equivalentes. Separación 30/11.
- Botín (`tools/wasteland_sites_gen.py`): cofres `bandit_camp` y `bandit_chief` (munición, chatarra, lingotes, módulos), `entities/bandit` y `entities/bandit_chief` (módulo seguro, 30 % escopeta de bombeo, 10 % procesador del Núcleo).
- GameTests: el fortín se genera con sus 10 defensores armados; el Cabecilla llama refuerzos una vez; cada papel lleva su arma y se guarda; el fortín se encuentra en el mundo vanilla (~2100 bloques). 111 pruebas pasan.

## 2026-12-15 — Claude — Mods para organizar el inventario (modpack y entorno de desarrollo)
- Pedido del usuario: un mod para ordenar cofres y mover todo rápido. Añadidos al modpack (y a la instancia `Documents/MinecraftInstancias/1.20.1_pruebas_mod`) y a `build.gradle` como `runtimeOnly` desde el maven de Modrinth: Inventory Profiles Next 1.10.20 (+ libIPN 4.0.2 y Kotlin for Forge 4.13.0) y Mouse Tweaks 2.25.1. Son solo de cliente; no van en el servidor dedicado (explicado en el LEEME del pack). Tecnocinético no depende de ellos.
- Ojo: la R de Inventory Profiles Next ordena dentro de cofres/inventario; fuera la R sigue recargando el arma.
- runGameTestServer con ellos cargados: 111 pruebas pasan.

## 2026-12-15 — Claude — Antiaéreo en los jefes (el jetpack los hacía fáciles)
- Pedido del usuario: la mecánica del Anclador en la mayoría de jefes, salvo donde hay que volar. Elegido: todos salvo el **Vigía de la Red** y el **Dragón Corrompido**; con la misma dureza que el Anclador.
- `entity/boss/BossAnchor` (un objeto por jefe, sin estado estático): si un jugador en supervivencia vuela a menos de 28 bloques y el núcleo del jefe lo ve, carga 1 s con haz de aviso azul y sonido; al acabar, si aún lo ve, Lastre de Inercia 3 s (cae y el jetpack se apaga) y 3 de daño. Enfriamiento 4 s; en multijugador va eligiendo al volador más cercano. Va aparte de los ataques del jefe.
- Lo llevan: Araña de Asedio (antes solo anclaba en su tirón de fase 2+; no mientras está aturdida), Matriarca (no el Vigía; no aturdida), Fundidor del Abismo y Devorador de Escoria (base `NetherBossEntity`, tras el reinicio) y el Cabecilla de los Saqueadores (solo con objetivo).
- GameTest `bossAnchorsFlyingPlayer`: un jugador de supervivencia quieto a 8 bloques de altura es anclado por el Cabecilla. 112 pruebas pasan.

## 2026-12-18 — Claude — Armas de fuego sin cinetrita y munición industrial con Create
- Pedido del usuario: era raro que armas de fuego normales necesitaran cinetrita; la cinetrita va en la munición especial y en las armas que tengan sentido. Create es fundamental para industrializar la munición.
- Decisiones: inercita sí en armas de nivel 2+, titanio solo desde el nivel 3 (difícil de procesar); munición a mano rinde poco y Create mucho; Create por ahora solo para munición; la Pistola Cinética pasa a ser "Pistola" normal; "Subfusil" y "Rifle de Francotirador" sin "Cinético" (mismos IDs: los mundos no se rompen); fuera el Procesador del Núcleo de las armas de fuego.
- Piezas nuevas (`tools/firearms_gen.py`, arte plano 32 px): Mecanismo de Disparo (hierro + cobre + pepitas, salen 2), Cañón de Arma (hierro), Cañón Reforzado (cañón + 2 placas de inercita).
- Recetas: nivel 1 (Pistola, Revólver, Rifle de Cerrojo; la Escopeta de Caño ya no tenía) con hierro, madera, chatarra, cañón y mecanismo; nivel 2 (corredera, semiautomático, subfusil, ametralladora, francotirador, lanzallamas) con Cañón Reforzado y placas de inercita; nivel 3 en el Ensamblador (fusil de asalto, minigun, lanzagranadas, lanzacohetes) con titanio, placas, cañones reforzados y mecanismos. Siguen con cinetrita: munición cinética, Rifle de Riel, Cañón de Impulso, Arco Voltaico, hoja y martillo cinéticos.
- Create (`recipes/create/`, condición `forge:mod_loaded create`): ensamblaje secuencial Chapa de Cobre (`#forge:plates/copper`) → pólvora → plomo (`#forge:nuggets/lead`) → prensa = 3 paquetes (a mano 1, Fabricador 2); rifle y cartuchos (papel) igual con 2 de plomo; cinéticas con 2 fragmentos más → 3 paquetes. Pólvora en el mezclador (carbón + 2 azufre + harina de hueso → 6) y azufre moliendo carbón. Objetos intermedios: Bala/Bala de Rifle/Cartucho a Medio Montar (modelo de la munición terminada).
- Guía actualizada (pistola, piezas, munición con Create, tiers 2 y 3). GameTest `firearmsHaveNoCinetrite`: ninguna receta de arma de fuego ni del Ensamblador pide cinetrita, piezas con cinetrita, Procesador ni tela balística; las 8 recetas de Create cargan y son de Create. `tier3Weapons` con la receta nueva. 113 pruebas pasan.


## 2026-12-18 — Claude — Arreglos de la revisión externa del 12 dic (commit c73e8b5)
Revisado punto por punto contra el código actual; arreglado lo que era real:
- **Desconexión**: `LanceInput` y `ClientShipHandler` no mandan paquetes sin conexión (NPE al salir). Al salir se limpian los estáticos de cliente (`GunAnimState`, `DashClient`, `ClientHazardData`, `ClientSkillData`) y los del servidor por UUID (`GearEvents.THRUSTING`, `ThrusterElytraItem.THRUSTING`, `ThermalLanceItem.TRIGGER`, `NetworkHack.JOBS`). Relojes del cliente que retroceden al cambiar de mundo (dash, arma) ya no bloquean.
- **Dupe con mayúsculas+clic** en menús de máquinas: nueva `menu/SavingSlot` (el `setChanged` del slot llega al ItemStackHandler); prensa, máquinas, equipo táctico y ensamblador la usan.
- **Taladro de combustión**: siempre deja combustible para el bloque central.
- **Armas**: ya no se rompen (perdían módulos, cargador y balas): a 1 de durabilidad se **encasquillan** hasta repararlas en el yunque (`WeaponWear`); reparación en la mesa de crafteo desactivada (`setNoRepair`, borraba el NBT). Recarga parcial con cargador: solo cargadores del mismo tipo de bala (antes las que quedaban cambiaban de normales a cinéticas). Pistola: si los módulos cambiaron durante la recarga, el cargador incompatible vuelve al inventario.
- **Daño de armas a distancia**: tipos propios `tecnocinetico:bullet` (con `is_projectile`: lo reducen las armaduras de Inercita y chatarra) y `tecnocinetico:energy_weapon`, sin entidad directa (la represalia de Piroxita ya no quema al tirador a 40 bloques). Mensajes de muerte en es/en.
- Celda Universal apilada: solo se llena o vacía si está sola (otro mod llenaba 64 con 1 cubo). Drops del Equipo Táctico con prioridad máxima (mods de tumbas).
- Combate: la Lanza Térmica no prende fuego si el fuego amigo anula el golpe; la onda de la Cuchilla Cinética no atraviesa paredes; el Arco Voltaico solo salta a enemigos (no aldeanos, mascotas, gólems ni compañeros) y sin paredes de por medio; ningún arma da a tu propia montura ni a quien va contigo; salto del exoesqueleto validado en el servidor (1,5 s, no cayendo, no planeando); Cañón de Impulso y Lanzallamas ya no hacen la animación de recarga si no van a recargar; la Araña no se reinicia por tener un creativo cerca; XP de minería solo si la rotura no se cancela.
- Jefes: migración de stats del Guardián corregida (v3: los guardados pasan a los valores actuales, la v2 los dejaba en los viejos); la Araña guarda su aturdimiento y el color de la barra; los jefes del Nether guardan quién luchó (botín); el Dragón del End se readopta si vanilla lo recrea con otro UUID (seguían sin lluvia, EMP ni refuerzos). Cristales en el portal antes del despertar se devuelven (vanilla hacía reaparecer al Dragón).
- Mobs: los corruptos que sustituyen a vanilla en estructuras (ahogados de ruinas) ya no dejan también el vanilla. Mejoras de piglins solo para los de Minecraft (no subclases de otros mods).
- Máquinas: menú abierto hasta 16 bloques (reactor 9x9x6 desde una esquina); el reactor da energía a otros multibloques pegados; barra del Cargador en milésimas (baterías > 3,27 M FE) y sin pilas de baterías (se cargaban todas pagando una); piezas de multibloque sincronizadas al cliente (`getUpdateTag`) y en `mineable/pickaxe` (tardaban 30 s); `Battery.consume/drain/produce` marcan cambios; los núcleos de multibloque no se giran (dejaban piezas fantasma); el Kit de Estructura respeta protecciones (spawn, claims: `mayInteract`, `mayUseItemAt`, `EntityPlaceEvent` por bloque).
- Red: ids de dimensión hasta 256 caracteres en el mapa; pose del piloto con prioridad mínima (si otro mod cancela el render no queda desbalanceada).
- Memoria/rendimiento: `GlowMask` se vacía al recargar recursos; paquetes de munición abiertos no se apilan (daban balas gratis); el reactor parado y frío no se marca cada tick; el Equipo Táctico se sincroniza cada 0,5 s mientras se vuela (antes 10/s con las 31 ranuras).
- GameTest `moreWeapons`: el arco salta entre dos husks y no al cerdo de al lado. 113 pruebas pasan.
- No cambiado (ver PENDIENTES): petróleo/menas en mundos normales (intencional), misil de la nave tras recargar, mapa (lista completa, locate síncrono, guardado del explorador), carga síncrona de chunks del Dragón, GameTests frágiles.

## 2026-12-18 — Claude — Lore nuevo: el Capataz aprendió de los jugadores
- Decidido con el usuario (detalle en `DISENO.md`, "Lore NUEVO"): era eléctrica con Create; aldeanos comerciantes; los Constructores (humanos, como el jugador) hacen lo que hace un jugador (salas de aldeanos, granjas de mobs, arrasar biomas); la IA se entrenó con sus registros y aplicó esa lógica a todo. Mobs fabricados por la IA. Final en tres capas (toma nota, arena-granja, tus estadísticas) y elección final.
- Aplicado ya: nombres en el juego (Zombi/Tirador/Araña/Araña de Cueva/Ahogado/Creeper **de Lote**, "Batch" en inglés; "el Capataz" en las terminales del End; "la Cosecha" en el logro raíz); registros 07 y 12 del archivo de datos reescritos (el 12 cuenta el entrenamiento). 113 pruebas pasan.

## 2026-12-18 — Claude — Estilo del Capataz, pistola sin cinetrita y la voz del Capataz
- Pedido del usuario: los mobs eran azules y no parecían obra de una IA como la del lore nuevo; la pistola seguía con detalles de cinetrita; empezar por la primera capa del final (la IA toma nota).
- Estilo elegido entre 3 (imagen comparativa): **A, LED rojo + crotal amarillo**, para todo lo del Capataz incluidos los jefes del Overworld. `tools/capataz_palette.py` (nuevo, idempotente) recolorea las pieles fuente de los humanoides de Lote (cian -> rojo, piel gris azulada -> ceniza, crotal en las orejas y código de lote en el pecho) y lo llama `corrupted_skin_gen.py`; `remodel_mobs.py` (acento rojo; estados carga amarilla / alerta naranja / furia blanca; los Supervivientes conservan cian) y `overworld_guardians_gen.py` (Vigía y Matriarca en rojo, carga amarilla) regenerados. Rayos del Anclador, del antiaéreo de los jefes y de la Araña, y escáner del dron, en rojo.
- Pistola (`pistol_gen.py`): sin bobinas, célula, acoplador ni circuitos de cinetrita; acero y polímero, tritio verde, indicador rojo, latón en el cargador ampliado, mira de punto rojo, compensadores con lumbreras. Misma geometría: animaciones y vistas aprobadas intactas.
- Disparos: ya distinguían bala normal (pólvora) y cinética (cian); el lanzagranadas pasa a fogonazo de pólvora.
- Voz del Capataz (`lore/CapatazVoice`, ver DISENO): 9 observaciones con su frase (es/en), por jugador en sus datos persistentes, una cada 5 minutos; contadores para el final. GameTests `capatazSpeaksOnceAndSpacesOut` y `capatazSpotsConfinedVillagers`. 115 pruebas pasan.

## 2026-12-19 — Claude — Humanoides y Creeper de Lote rehechos con detalle
- Pedido del usuario: los zombis, ahogados, etc. se veían planos, sin detalle y con malas texturas al lado de los mobs detallados.
- Causa: las pieles venían de un generador ruidoso y el relieve compartía materiales procedurales (cuadros) entre todas las variantes; el creeper usaba la misma región de textura para cabeza y cuerpo.
- Nuevo `tools/lote_gen.py` (estilo de `bandit_gen.py`): pieles pintadas a mano, materiales propios por variante y relieve por variante (`LoteLayers.java`, que ahora usa `CorruptedHumanModel`). Comunes: collar de control con LED, crotal y puerto en la nuca. Ver DISENO para cada variante. El creeper tiene regiones propias (`c_head`, `c_body`, `c_leg`, `c_steel`).
- Borrados `corrupted_skin_gen.py`, `capataz_palette.py`, las pieles fuente `textures/entity/corrupted/` y los estados `_charge/_rage/_alert` de los humanoides (no se usaban). `remodel_mobs.py` ya no toca los humanoides de Lote ni la textura del creeper.
- 115 GameTests pasan; `check_models` ok.

## 2026-12-19 — Claude — Munición normal, cinética y perseguidora
- Pedido del usuario: toda la munición con versión normal y cinética; pistola, lanzacohetes y francotirador también con perseguidora. Decisiones (AskUserQuestion): solo munición física (las células de energía ya son de cinetrita); la perseguidora trae su circuito y no necesita módulo; cohetes: normal = guía láser (el de antes, ahora "Cohete"), cinético = láser + estallido cinético, perseguidor = fija al enemigo al disparar y lo sigue solo.
- Nuevos: Granada (pólvora, metralla; munición del lanzagranadas y de mano; el Cabecilla de los saqueadores lanza estas), Cohete Cinético, Cohete Perseguidor, Balas de Rifle Perseguidoras (en el Peine; solo persiguen en el Francotirador, cono 12°, estela morada), Depósito de Combustible Cinético (+30 % daño, +80 % a máquinas, chispas de cinetrita). "Munición Guiada" pasa a "Balas Perseguidoras" y ya no necesita la Guía de Enjambre (el módulo amplía el cono x1,6).
- Código: `KineticRounds.seekerOf/seekTarget/isSeeker`; `LongGunItem.seekerAmmo()` (Mayús+R carga perseguidora en armas que cargan directo) y `seeksFromMagazine()` + contador de perseguidoras del arma; `MagazineItem.guidedPack()`; `GuidedRocketEntity.Kind`; `KineticGrenadeEntity` con tipo y `kineticBurst` (empuje + daño cinético a máquinas, respeta fuego amigo); `TooltipItem`.
- Arte: `tools/ammo_variants_gen.py` (misma geometría que la munición de origen; cian = cinética, morado = perseguidora, latón = normal). Recetas sin mesa especial (+ Granada en la Prensa). GameTests `AmmoVariantGameTests` (3). 118 pruebas pasan.

## 2026-12-19 — Claude — Corral del Capataz (primera estructura del lore nuevo) y fuera el Templo-Taller
- Pedido del usuario: seguir con el lore y las estructuras nuevas; elige el Corral del Capataz y la opción "liberarlos da reputación con los Bastiones"; autoriza borrar estructuras que no encajen.
- Eliminado el **Templo-Taller Antiguo** (`ancient_workshop`, sitio 5 de `OverworldSite*`): era de la "civilización antigua de la cinetrita", ajeno al lore del Capataz. Fuera también su botín, etiquetas, entrada del mapa y prueba; la guía ya no lo nombra.
- **Corral del Capataz** (`capataz_corral`, sitio del yermo 1, `CapatazCorral.java`): explanada de hormigón con valla de barrotes y portón con franjas de peligro, nave de hormigón y chapa con lámparas rojas siempre encendidas, 12 aldeanos (2 filas de 6 celdas de un bloque con su puesto de trabajo, barrotes a los pies y antorcha roja encima), línea de tolvas/barriles hasta el cofre de salida, 2 terminales con registros nuevos (8 y 9), contenedores fuera. Guardias: 4 Zombis y 2 Tiradores de Lote, 2 torretas en el portón y un dron.
- **Rescate** (`lore/CorralRescue`): los mobs hostiles no atacan a los aldeanos encerrados; rompes la celda y el aldeano celebra, huye y desaparece lejos; +1 reputación con los Bastiones (mensaje en la barra), que abarata los tratos con cualquier aldeano; el Capataz lo anota ("Abriste una celda...").
- Mapa: el Corral y el Fortín de Saqueadores salen en el Mapa del Mundo. GameTests: el Corral genera 12 aldeanos encerrados y 8 guardias; `CorralGameTests` (2). 120 pruebas pasan.

## 2026-12-19 — Claude — Bastión y reputación con los Bastiones (parte 1)
- Pedido del usuario: el Bastión y mecánicas según la reputación, y un final distinto según la reputación. Respuestas: ciudad amurallada; comercio por rangos, guardias que ayudan, encargos y reputación negativa, **pero sin torres que disparen ni portón cerrado**; tres finales. Añadió: en multijugador, si uno tiene buena reputación y otro mala, el de mala puede encerrar a los demás al final (anotado en DISENO para la arena).
- `lore/BastionReputation` (rangos Repudiado…Héroe, cambios por liberar/matar/comerciar con encerrados, rumores en aldeanos vanilla, factor de precio); `CorralRescue` ya usa este sistema.
- Entidades nuevas: **Guardia del Bastión** (ballesta o machete, defiende la ciudad, a los Protectores y se contrata por 16 esmeraldas desde Protector) y **Comerciante del Bastión** (armero, ingeniero, médico, cartógrafo con mapas a Fortines y Corrales; catálogo y precios según el rango de quien abre el comercio). Huevos generadores en la pestaña creativa.
- Estructura **Bastión** (`bastion`, sitio del yermo 2, `BastionCity.java`, 63 x 63): muralla con almenas y remiendos de chapa, 4 torres de esquina y 2 en el portón con ballesteros, plaza con pozo y campana, mercado con toldos verdes, Casa del Consejo, 6 casas con cama y aldeano, 2 campos, herrería, patrulla de 4 guardias. Suelo sin tierra ni grava para que la jungla no plante dentro. Sale en el Mapa del Mundo.
- Arte: `tools/bastion_gen.py` (guardias con cabeza de aldeano, brazalete verde; ballestero con banda y carcaj, machete con peto de chatarra y la torre del Bastión; pañuelo de los comerciantes). Pendiente: Encargos del Consejo, la arena final y los tres finales.
- GameTests: generación del Bastión, `BastionGameTests` (rangos y precios, catálogo por rango, contratar solo siendo Protector, matar aldeanos baja la reputación). 123 pruebas pasan.

## 2026-12-22 — Claude — El Capataz retorcido: voz reescrita
- Conversación con el usuario sobre la IA: deja de ser una máquina de eficiencia y pasa a tener consciencia propia (contagiada por la cinetrita, que guardó lo que sentían los Constructores al jugar); arrogante, condescendiente, sádico y frío, nunca amable; no destruye los Bastiones porque le divierte ver a los humanos como ratas. El mundo tiene internet y redes inalámbricas. Todo anotado en DISENO.
- `CapatazVoice`: las 11 frases reescritas con ese tono; notas nuevas `death`, `death_again` (morir otra vez a menos de 12 bloques de la muerte anterior) y, en multijugador, `rival_good`/`rival_bad` (compara cada minuto a los conectados: uno con reputación negativa y otro Aliado o más). Las frases admiten parámetros (nombre del compañero, cifras) y no se dicen mientras el jugador está muerto.
- GameTests nuevos en `CapatazGameTests` (muertes, comparación). 125 pruebas pasan.

## 2026-12-22 — Claude — El Espectador y la adaptación de los mobs de Lote
- Pedido del usuario: el dron que lo sigue y que los mobs se adapten a su forma de jugar (preguntó si pesaría: no, son contadores y una búsqueda del jugador más cercano al aparecer cada Lote).
- **Espectador** (`entity/capataz/SpectatorEntity`, `lore/CapatazSpectator`): aparece a cada jugador al aire libre (a los 10 min y luego cada 15-30 min), orbita a 9 bloques mirándolo, lo escanea con un haz rojo cada 3 s, se va a los 3 min o si pierde al jugador; 8 de vida, suelta chatarra y redstone (a veces un transductor). Modelo propio (núcleo de grafito, lente roja, rotores, antena) y textura de `tools/capataz_gen.py`. Frases nuevas al verlo y al romperlo. Huevo generador en la pestaña creativa.
- **Adaptación** (`lore/CapatazAdaptation`): estilos a distancia / cuerpo a cuerpo / explosivos / vuelo, 2 niveles; efectos en los Lote cercanos (blindaje + casco y peto de chatarra, vida + machete, resistencia a explosiones, drones de escolta). Equipo sin probabilidad de soltarse. Cuatro frases "copié tu estilo".
- GameTests `CapatazWatchGameTests` (el Espectador se va sin su jugador; el Lote se blinda contra el tirador y un estilo minoritario no cuenta). 127 pruebas pasan.

## 2026-12-22 — Claude — Los juegos del Capataz: la cacería y el regalo
- Pedido del usuario: las oleadas y los cebos del Capataz, con commit.
- `lore/CapatazGames`: **la cacería** (aguantar 2 min con barra roja y 3 oleadas de Lote que te persiguen y se adaptan a tu estilo; premio: caja de suministros y experiencia) y **el regalo** (caja con buen botín a 35-60 bloques con coordenadas y columna roja; emboscada al acercarse; caduca a los 10 min). Frases con el tono retorcido para inicio, victoria, derrota, trampa y caducidad. Cada 40-70 min por jugador (el primero a los 30), al aire libre en el Overworld; nada en pacífico; salir del juego lo cancela.
- En el agua salen Ahogados de Lote (la zona de pruebas está en el mar y destapó el caso).
- Botín nuevo `capataz_reward` y `capataz_bait`; comando `/tecnocapataz juego caceria|regalo` para probar. GameTests de ambos juegos. 129 pruebas pasan.

## 2026-12-22 — Claude — Lore versión 2 en el repositorio
- Pedido del usuario: actualizar el lore en GitHub.
- `LORE.md` (raíz): historia completa con el lore nuevo: aldeanos y Constructores, cinetrita e inercita, el Capataz entrenado con los registros de los Constructores y con consciencia contagiada por la red de cinetrita, internet e inalámbricas, la Cosecha, los Lote, el Enjambre, jefes, Corrales, su personalidad (arrogante, sádico y frío), el Espectador, la adaptación y sus juegos, Bastiones y reputación, el final (arena-granja, tus números, tres finales y el caso multijugador) y epílogo.
- `Tecnocinetico_Lore.pdf` regenerado desde `LORE.md` con `tools/lore_pdf.py` (10 páginas); el PDF original pasa a `Tecnocinetico_Lore_v1.pdf`. README (es/en) y AGENTS enlazan el lore nuevo y ya no hablan del Núcleo Directriz.
- Ayuda al usuario para jugar con un amigo (él no premium, el amigo premium): debe hospedar el no premium; e4mc se probó y cortó por tiempo de espera, se quitó; se pasa a Radmin VPN.

## 2026-12-23 — Claude — El Capataz cerrado: lore 2.1 y primeros cambios en el juego
- Conversación con el usuario sobre la IA (decisiones en DISENO; plan de la pelea final en PENDIENTES): no sabe que el mundo es virtual pero conoce sus leyes (reaparición, chunks, nombres, aparición); los Lote son Constructores (gastados y criados); campos de Constructores; redes móviles, sellado en inercita solo con la red cortada; pelea final con nodos, derrota falsa y el Conducto.
- `LORE.md` 2.1 y PDF regenerado.
- Juego: todo lo "del Núcleo" pasa a "del Capataz" (Dron, Procesador, armadura y Égida, Caza, Consola, Barrera, guía; en inglés "Foreman"); ids sin cambios. Terminales del End/Puerto reescritas (la red lo lleva a donde quiera; carga secundaria: 40 000 Constructores con sus camas; "Dejé las coordenadas a propósito. No me decepciones."). Archivo de datos con tres registros nuevos (las leyes, el crotal, la contención) y diario de un Constructor en el búnker (nuevo botín `constructor_diary`). Frases nuevas: al fijar la cama ("Duermes en X, Z… Morir no te saca de aquí") y tras 50 Lote ("¿Nunca te preguntaste qué eran antes del crotal? Eran como tú.").

## 2026-12-23 — Claude — Red del Capataz (nodos principales) y Supervivientes
- Pedido del usuario: aplicar los nodos principales fijos y que los Supervivientes sean Constructores escapados; los jefes del Overworld se quedan con combate directo (mecánicas nuevas en otros mundos).
- `lore/CapatazNetwork` + `tools/network_nodes_gen.py`: 6 nodos principales en el Overworld (Producción/Araña, Repetidor/Vigía, Granja/Matriarca, 3 de Datos) con posición fija por semilla. Matar al jefe dentro de su estructura principal o romper el Núcleo de la Red (bloque nuevo, duro como obsidiana, a prueba de explosiones, rojo) destruye el nodo para siempre, para todo el servidor. Frases del Capataz según cuántos quedan. Nodo que no llegó a generarse = perdido. Mapas a nodos en el cartógrafo del Bastión; `/tecnocapataz red`.
- Supervivientes: frase del Capataz al comerciar la primera vez con uno; lore en LORE.md y DISENO. PLAN_MUNDO sin "Núcleo Directriz".
- GameTests: red con 6 nodos que caen para siempre; el Centro de Datos principal se genera con su Núcleo. 130 pruebas pasan.

## 2026-12-23 — Claude — Balance de armas: munición por enemigo, pistola tier 2, arco de poleas
- Pedido del usuario: que haya que usar la bala adecuada para cada enemigo (eligió "dos tipos opuestos"), la pistola sin bajar daño pero de tier 2, subir el francotirador, distinguir las escopetas y un arco de tier 1 (eligió el de poleas de chatarra).
- `KineticRounds.bulletDamage`: normal ×0,5 a máquinas; cinética ×0,6 a la carne (y su impacto extra solo a máquinas). Etiqueta `machines` ampliada (espectador, anclador, torreta-repetidor, centinela de ceniza, devorador, espectro de datos). Flechas ×0,5 a máquinas. Línea de ayuda en la munición (`client/AmmoTooltips`).
- Pistola: receta de tier 2 (placas de inercita + cañón reforzado). Francotirador 42. Escopeta de caño 6 perdigones; de corredera 8 × 3,6.
- Arco de Poleas + Flecha de Chatarra (`tools/compound_bow_gen.py`, recetas, etiqueta `minecraft:arrows`, entidad `scrap_arrow`). Guía: paso "bow" en Supervivencia, munición explica la regla, módulos de arma en general, pistola en Electricidad.
- Juegos del Capataz: `spawnRing` busca más cerca si el anillo está bloqueado (la prueba de la cacería fallaba a veces).
- GameTests: munición por enemigo y flechas contra máquinas; 131 pruebas pasan.


## 2026-12-23 — Claude — Arco de Poleas: orientación corregida
- En la mano la flecha apuntaba hacia arriba: el modelo tenía la flecha y las palas en las diagonales cambiadas respecto a la textura del arco de Minecraft (flecha arriba-izquierda, cuerda abajo-derecha). Corregido en `compound_bow_gen.py` (comparado con `bow_pulling_2.png`).
- Arco más grande en la mano (pedido del usuario): escala de primera persona 0,68 → 0,95, tercera 0,9 → 1,25, suelo 0,5 → 0,7.
- Parpadeo en las poleas (z-fighting): los dos cuadrados de cada polea y los tramos de cuerda que se unen tenían caras en el mismo plano con rotaciones distintas (`check_zfight.py` no lo detecta); ahora tienen grosores distintos.
- Tensado rehecho (pedido del usuario): la cuerda "saltaba y volvía" porque el 2.º paso la enganchaba más dentro de las poleas; ahora son 6 pasos con la muesca siempre retrocediendo y las poleas giran (radio y perno, 22,5° por paso).

## 2026-12-23 — Claude — Prensa de Ensamblaje: textura de taller de chatarra
- La textura anterior (imagen reducida con rótulos y anillos cian) no encajaba con la temática. Nueva textura con `tools/assembly_press_gen.py`, estilo "taller de chatarra" elegido por el usuario entre tres: placas oxidadas, parches soldados, franjas de peligro gastadas, yunque pulido, placa de latón y manómetro. Mismo modelo, UV rehechos.

## 2026-12-23 — Claude — Fuera lo místico; prensa menos oxidada
- Pedido del usuario: la prensa "descuidada pero no tan oxidada, si no parece frágil": `assembly_press_gen.py` con mucho menos óxido y parches de acero soldado.
- Nombres que sonaban místicos (el usuario eligió cuáles): Cubierta de Aleación Antigua → **Carcasa de Aleación Industrial** (fuera "los antiguos" y los Talleres Antiguos de los textos), Plasma Ígneo → **Plasma Incendiario**, Espectro de Datos → **Proyección de Datos**. Solo textos (es/en, guía, generadores, docs); los ids no cambian, los mundos se conservan. Se quedan: Cristal de Cinetrita y lo "Abisal" del Nether.

## 2026-12-23 — Claude — Materiales visibles en la prensa; ItemPhysic Lite
- Prensa de Ensamblaje manual: los materiales cargados se ven tumbados sobre el yunque (renderer nuevo + sincronización del inventario con los clientes; antes el cliente no los conocía).
- Instalado **ItemPhysic Lite 1.6.13** + **CreativeCore 2.12.44** (Modrinth, LGPL, SHA-1 comprobado) en el modpack del escritorio y en la instancia de pruebas: los objetos tirados quedan tumbados en el suelo. Es **solo de cliente**: no va en `build.gradle` (tumba `runGameTestServer`) ni en un servidor dedicado.
- Los materiales se ven ahora ARRIBA de la prensa (donde se golpea), no en el yunque de abajo (pedido del usuario).

## 2026-12-23 — Claude — Banco de Armas: panel de estadísticas
- El usuario eligió para el banco: estadísticas y módulos para más armas, yendo **arma por arma**. Hecho el panel: daño (perdigones × daño), disparos/s, daño/s, alcance, cargador, recarga (c/u en las de cartucho a cartucho) y dispersión; al pasar el ratón por un módulo, los valores cambian a verde/rojo con lo que haría. Recuerda la regla de munición. Pendiente: módulos para subfusil, ametralladora, francotirador, arco y tier 3, de uno en uno.

## 2026-12-23 — Claude — Banco de Armas: módulos para subfusil, francotirador, arco y ametralladora
- 12 módulos nuevos (al final de `WeaponModule`, familias nuevas SNIPER, LMG y BOW; el francotirador y la ametralladora dejan HEAVY):
  - Subfusil: Silenciador (volumen ×0,25, sin fogonazo, -15 % alcance), Cargador de Tambor (35 balas, recarga ×1,4), Empuñadura Frontal (retroceso ×0,6, la ráfaga abre la mitad).
  - Francotirador: Freno de Boca (retroceso ×0,5), Cerrojo Rápido (cadencia ×1/0,7), Cañón Perforante (atraviesa 2 enemigos más, -25 % por cada uno).
  - Arco de Poleas: Poleas de Leva (tensado 10 ticks), Visor de Pines (imprecisión 0,2 y zoom al tensar), Estabilizador (+1,5 de daño base a tensado completo).
  - Ametralladora: Bípode (agachado: dispersión ×0,35, retroceso ×0,3), Cañón Pesado (+25 % daño, ráfaga abre la mitad), Caja de Cinta Larga (100 balas, recarga ×1,3).
- `LongGunItem`: `capacity(stack)`, `recoilFactor`, `suppressed`, `pierceCount`, `ejectOverflow` (al quitar tambor/caja, lo que sobra sale en un cargador). Con más capacidad que un cargador, la recarga vacía varios (máx. 3).
- `CompoundBowItem`: disparo propio (copia del de vainilla) para la imprecisión y el daño por módulo; `client/BowSightFov` acerca la vista al tensar.
- Modelos: las tres armas entran en el bucle de 8 combinaciones de `weapons_gen.py` (piezas en `weapon_blueprints.py`); el arco genera 8×7 modelos en `compound_bow_gen.py`. Panel de estadísticas con filas del arco.
- `render_model.py`: una cara solo se oculta si su centro y sus esquinas están dentro de otra pieza (antes un eje o anillo que cruzaba el centro borraba la cara entera en la vista previa).
- GameTest `newWeaponModules`.

## 2026-12-23 — Claude — Banco de Armas: módulos de tier 3
- 21 módulos más (familias ASSAULT, RAIL, GRENADE, PULSE, ARC, ROCKET, MINIGUN; ya no queda ninguna arma de fuego en HEAVY salvo revólver y lanzallamas, sin módulos):
  - Fusil de asalto: Mira Holográfica (apuntando, dispersión ×0,5), Compensador (retroceso ×0,6), Cargadores Acoplados (50 balas, recarga ×1,3).
  - Rifle de Riel: Condensadores Rápidos (`RailRifleItem.chargeTicks` 20; cliente y servidor lo usan), Bobinas de Sobrecarga (+25 %), Raíles Reforzados (7 enemigos, 12 bloques blandos).
  - Lanzagranadas: Tubo Largo (velocidad 1,9), Tambor de Seis (6), Palanca de Carga (carga ×0,6).
  - Cañón de Impulso: Campana Ancha (cono 50°) / Lente de Enfoque (12 bloques, 25°) — incompatibles —, Regulador de Célula (9 disparos por célula).
  - Arco Voltaico: Bobina de Cadena (7 saltos), Ionizador (salto 10 bloques), Condensador de Descarga (+30 %).
  - Lanzacohetes: Tubo Doble (2 cohetes), Bandeja de Carga (carga ×0,6), Ordenador de Seguimiento (perseguidor a 140 bloques, cono ×2).
  - Minigun: Motor de Arranque (giro en 0,5 s), Caja de Munición Grande (300), Camisa de Refrigeración (la ráfaga abre la mitad).
- `ejectOverflow` devuelve también granadas y cohetes (del tipo cargado) al quitar el módulo de capacidad; las células de impulso no se parten.
- Modelos: las 6 armas entran en el bucle de 8 combinaciones de `weapons_gen.py`; la minigun genera 8 × (normal, giro 1, giro 2, caja fuera). GameTest `tier3WeaponModules`.
- Nota: `capatazhuntwavesandreward` volvió a fallar una vez ("la primera oleada no salió: 2") y pasó al repetir; sigue algo inestable.
- Los 33 módulos nuevos no tenían `display.gui` (se veían diminutos/mal en el inventario): ajustados con `python tools/gui_fit.py <assets> "y-135;x30" module_<id>` como los antiguos (weapons_gen conserva el gui ya ajustado; un módulo NUEVO hay que ajustarlo así una vez).

## 2026-12-23 — Claude — Mena de inercita en pixel art + GameTest de la cacería estable
- La mena de inercita (piedra y pizarra) y la Inercita en Bruto eran imágenes pintadas de 128 px (no parecían de Minecraft). Ahora: capa `block/inercita_ore_overlay.png` de 16 px (grumos azul acero dibujados a mano, `metals_gen.inercita_overlay`) sobre la piedra/pizarra vanilla, como plomo y estaño; la Inercita en Bruto es el hierro en bruto vanilla teñido (`MetalColors`, 0x8496D8), como el lingote. Las imágenes viejas quedan en `../texturas_originales_backup/*_128_pintado.png`.
- `capatazHuntWavesAndReward` fallaba a veces: la prueba de la emboscada borraba por radio el Lote de la cacería (corren a la vez y cerca). `gameMobs` ahora solo cuenta el Lote que persigue al jugador de cada prueba.
- (Corrección: la mena de cinetrita ya era pixel art de 16 px; no hace falta cambiarla. Quedan sin usar `item/raw_piroxite.png`, `raw_nullite.png`, `piroxite_ingot.png` y `nullite_ingot.png` de 128 px: esos objetos usan el hierro vanilla teñido.)

## 2026-12-23 — Claude — Sin "magia" en los mensajes de muerte
- El ácido sulfúrico, el haz de las anclas (Araña de Asedio y Ancla) y el pulso EMP de la arena del End usaban el daño mágico de Minecraft ("murió por magia"). Ahora tienen tipos propios (`effect/HazardDamage`: `acid`, `inertia_beam`, `emp`) con sus mensajes ("se disolvió en ácido", "fue aplastado por el haz de inercia de…", "se frió con un pulso electromagnético"). Siguen ignorando la armadura (`minecraft:bypasses_armor`), así que el balance no cambia.
- Guía: la Matriarca "suelta" crías (antes "invoca").
- Revisión del usuario: no hay runas, glifos ni símbolos mágicos propios del mod en el Overworld.
- GameTest de la cacería: la búsqueda del Lote tenía solo 32 bloques de altura; si salía sobre una estructura alta de otra prueba no se contaba. Ahora 256 (solo cuenta los que persiguen a su jugador).

## 2026-12-25 — Claude — Rework de armas estilo "armas realistas": revólver con brazos y piezas animadas
- Pedido del usuario: que las armas se parezcan a las de Just Enough Guns "con todo y animación", empezando por el tier 1. No se copia nada de ese mod (modelos, texturas y animaciones propios). Eligió: brazos del jugador en primera persona, armas reales clásicas, sin cambiar la mecánica.
- Sistema nuevo (`client/fp/`): `FirstPersonGuns` cancela el dibujo de la mano (`RenderHandEvent`) para las armas con animador y dibuja los dos brazos con la piel del jugador (`PlayerRenderer.renderRightHand/LeftHand`, orientados del hombro a la mano) y el arma pieza a pieza (`FpDraw`, modelos adicionales `item/fp/*`). Estado de la animación solo del jugador local (inicio/fin de la recarga, giro del tambor, sprint); se reinicia al salir del mundo. Con la mano principal izquierda se usa el dibujo anterior. Fogonazo y estela salen de la boca nueva (`ClientWeaponEffects.captureView`).
- Revólver nuevo (`tools/fp_guns_gen.py`): seis tiros con tambor basculante, cañón con banda, funda del extractor, martillo, gatillo, cachas de madera. `revolver`/`revolver_open` (tercera persona e inventario) son la suma de las piezas; `weapons_gen.py` ya no lo genera. Boca en (8, 12.6, -5).
- Animaciones (`RevolverFp`): cadera (de perfil a la derecha), apuntar (miras centradas), disparo (gatillo, martillo, el tambor gira una recámara, salto del arma), recarga bala a bala (el arma se inclina boca arriba, el tambor sale a la izquierda, la mano izquierda trae cada bala desde abajo y la mete; el tambor gira; se cierra con un golpe de muñeca), sprint (arma baja) y sacar el arma.
- `tools/fp_preview.py`: vista previa de la primera persona sin abrir el juego (mismas cuentas que `RevolverFp`, arma con colores de su textura y brazos como cajas) → `build/fp_preview.png`. `render_model.py` acepta `RENDER_VIEWS="yaw,pitch;..."`.
- Pendiente: que el usuario lo pruebe; después la Escopeta de Caño (dos cañones basculante) y el Rifle de Cerrojo.
- Corrección tras probarlo el usuario: el tambor (y el cañón) titilaban porque las cuatro barras del prisma octogonal (`octo`) tenían las caras de los extremos en el mismo plano (z-fighting entre piezas giradas y sin girar; `check_zfight.py` no lo detecta): ahora cada barra queda 0,012 más corta. En reposo el arma va recta (sin giro hacia el centro ni ladeo).

## 2026-12-25 — Claude — Armas estilo realista (2/3): Escopeta de Caño
- Escopeta clásica de dos cañones paralelos basculante (`fp_guns_gen.pipe_shotgun`, pivotes en `SG`): cajón de acero con palanca de apertura y seguro, dos gatillos, guardamanos y culata de madera con empuñadura de pistola y cinta de taller. Módulos en el modelo: choke (bocas de cobre), recortada (cañones cortos con corte a sierra) y cargador rápido (canana de cuero con 3 cartuchos en la culata). Las 16 variantes de objeto (8 combinaciones × cerrada/abierta) salen de las piezas; `weapons_gen.py` ya no la genera. Bocas en el mismo sitio que antes.
- `ShotgunFp`: al hombro con la mano izquierda en el guardamanos (se mueve con los cañones). Disparo con el gatillo delantero (primer cartucho) o trasero (segundo) y salto del arma. Recarga cartucho a cartucho: el arma baja con la culata bajo el brazo, los cañones caen sobre la bisagra, las vainas gastadas salen despedidas, la mano trae cada cartucho (de abajo o, con el Cargador Rápido, de la canana) y lo mete en su cañón; al terminar los cañones suben de golpe. `State.ammoAtStart` para saber cuántas vainas expulsar.
- `fp_preview.py shotgun` para su vista previa.
- Corrección (usuario): disparando mientras corre, el arma seguía abajo. Ahora `State` pone la pose de sprint a 0 en cuanto hay un disparo nuevo y no la vuelve a mezclar hasta 20 ticks después (vale para todas las armas por piezas).
- Corrección (usuario): al girar la cámara justo después de disparar, la estela de la bala "se estiraba como chicle" desde el cañón. `HandMuzzleEffects` dibujaba la estela desde la boca del cañón de cada fotograma hasta el impacto (fijo en el mundo). Ahora guarda la boca en coordenadas del mundo la primera vez que dibuja el disparo y la estela va entre dos puntos fijos; el fogonazo sigue pegado al cañón. Afecta a escopetas, rifles, revólver, francotirador, riel, lanzagranadas y lanzacohetes.

## 2026-12-25 — Claude — Armas estilo realista (3/3): Rifle de Cerrojo
- Rifle militar clásico de cerrojo (`fp_guns_gen.bolt_rifle`, pivotes en `BR`): cajón octogonal con ventana de expulsión, alza y punto de mira con túnel, culata entera de madera con abrazaderas, guardamonte, cantonera y anillas. Cerrojo aparte (palanca abajo a la derecha con bola). Módulos en el modelo: mira telescópica (con anillas y torreta), cerrojo pulido (latón) y cañón de inercita con freno de boca. 16 variantes de objeto (8 combinaciones × cerrado/cerrojo atrás); `weapons_gen.py` ya no lo genera. Bocas iguales que antes.
- `BoltRifleFp`: al hombro con la izquierda en el guardamanos. Tras cada disparo, la mano derecha acciona el cerrojo (sube, atrás, vaina despedida a la derecha, adelante, baja) en el tiempo entre disparos (más rápido con el Cerrojo Pulido). Recarga bala a bala: el arma se gira para mostrar la ventana, se abre el cerrojo, la mano trae cada bala desde la cartuchera y la mete desde arriba; al terminar cierra el cerrojo. Con el cerrojo atrás se ve la bala del depósito.
- `fp_preview.py rifle` para su vista previa (el brazo izquierdo se pinta morado para distinguirlos).
- Corrección (usuario): el cerrojo parpadeaba (su cara de arriba coincidía con la del cajón, 13.62 px): radio del cerrojo .32 → .3.
- Corrección (usuario): en armas de retroceso fuerte o moderado la estela parecía salir de arriba. El paquete del disparo llega del servidor cuando el arma ya saltó; `HandMuzzleEffects` guarda ahora la boca del cañón del último fotograma sin retroceso (`restMuzzle`, menos de 0.1 o más de 14 ticks desde el disparo local) y la estela sale de ahí. El fogonazo sigue en la boca real.

## 2026-12-25 — Claude — Armas estilo realista, tier 2 (1/3): Escopeta de Corredera
- Antes era un bullpup compacto; ahora es una escopeta de corredera clásica (`fp_guns_gen.pump_shotgun`, pivotes en `PS`): cajón de inercita (tier 2) con ventana de expulsión, boca de carga abajo y seguro; cañón con banda ventilada y punto de mira de bola; depósito tubular; corredera estriada; culata sintética con cantonera de goma. Módulos en el modelo: choke (boca de cobre), recortada (cañón y depósito cortos) y cargador rápido (portacartuchos con 4 cartuchos en el lado izquierdo del cajón). 16 variantes (8 combinaciones × corredera atrás); `weapons_gen.py` ya no la genera. Bocas iguales.
- `PumpShotgunFp`: la mano izquierda va siempre en la corredera. Tras cada disparo la lleva atrás (vaina despedida a la derecha) y adelante. Recarga cartucho a cartucho: el arma se ladea para enseñar la boca de carga; la izquierda trae cada cartucho del cinturón o del portacartuchos y lo empuja dentro del depósito; si estaba vacía, al terminar acciona la corredera.
- `fp_preview.py pump`.

## 2026-12-25 — Claude — Armas estilo realista, tier 2 (2/3): Rifle Semiautomático
- Fusil de combate clásico con madera (`fp_guns_gen.semi_rifle`, datos en `SR`): cajón de inercita, palanca de carga a la derecha, alza de diópter hueca y punto de mira con orejas a la misma altura, tubo y bloque de gas, apagallamas, cargador recto de 10. Módulos en el modelo: mira telescópica, cerrojo pulido (palanca de latón) y cañón de inercita con freno de boca. 16 variantes (8 combinaciones × sin cargador); `weapons_gen.py` ya no lo genera. Bocas iguales.
- `SemiRifleFp`: la palanca salta atrás y vuelve con cada disparo y la vaina sale a la derecha. Recarga (`loadProgress` = toda la recarga): el arma se ladea, la izquierda saca el cargador y lo suelta (cae), trae otro del cinturón y lo mete de un golpe; si estaba vacía, pasa por encima del cajón y tira de la palanca.
- `fp_preview.py semi`.

## 2026-12-25 — Claude — Armas estilo realista, tier 2 (3/3): Subfusil
- Subfusil clásico (`fp_guns_gen.kinetic_smg`, datos en `SM`): cajón de inercita, tubo de la palanca de carga sobre el cañón con el tirador a la izquierda, guardamanos sintético estriado, punto de mira con capucha y alza de tambor hueca a la misma altura, cargador curvo, empuñadura de pistola inclinada y culata retráctil de barras. Módulos en el modelo: silenciador, cargador de tambor y empuñadura frontal (la mano izquierda va en ella). 16 variantes; `gui_fit` por combinación (con silenciador es 5 px más largo). `weapons_gen.py` ya no lo genera (quitado también de `GROUPS`, que regeneraría su textura). Bocas iguales.
- `SmgFp`: temblor con cada disparo (hacia un lado distinto cada vez) y una vaina por disparo (recuerda los últimos 6 disparos para que las vainas en el aire no desaparezcan con la ráfaga). Recarga de cargador como el semiautomático; si estaba vacía, la izquierda tira de la palanca y la suelta de golpe.
- `fp_preview.py smg`.
- Crash del usuario (NoClassDefFoundError de `SurvivorEntity$Role`, que sí está en el jar): lo causó copiar el jar a la instancia con el juego abierto (Forge lee las clases del jar al vuelo). Ya no se copia a la instancia si hay un `javaw` de ella en marcha.

## 2026-12-25 — Claude — Lanzacohetes: cohete recto + rework realista
- Pedido del usuario: el cohete seguía al cursor. Era la "guía láser" del Cohete y el Cohete Cinético (decisión anterior, BITACORA del 18-dic); el usuario ahora la quiere fuera: `GuidedRocketEntity` ya no gira hacia donde mira el dueño, va recto. El Perseguidor sigue persiguiendo al objetivo fijado. Tooltip del cohete cinético actualizado (es/en + sync_lang).
- Bug previo: `weapons_gen.py` generaba el lanzacohetes dos veces y la segunda (sin overrides de módulos) pisaba a la primera, así que los módulos no se veían. Ya no lo genera.
- Rework (`fp_guns_gen.rocket_launcher`, datos en `RL`): lanzacohetes clásico de ojiva cónica: tubo de acero con protector de madera y abrazaderas, tobera acampanada, empuñadura de pistola y delantera de madera, alza y punto de mira plegables, mira óptica a la izquierda; la ojiva cargada asoma por la boca. Módulos en el modelo: tubo doble (a la derecha, con su ojiva), bandeja de carga (ojiva de repuesto bajo la tobera), ordenador de seguimiento (caja con pantalla y antena). 16 variantes (8 × vacío), `gui_fit` por combinación. Boca de efectos igual (8, 12.8, -13).
- `RocketLauncherFp`: al hombro con las dos empuñaduras; golpe al disparar y la ojiva desaparece. Recarga ojiva a ojiva: el arma se cruza de lado (boca a la izquierda), la izquierda trae la ojiva del cinturón o de la bandeja y la mete por la boca (con tubo doble, la segunda al tubo derecho); durante la recarga el brazo sube desde abajo para no tapar la ojiva.
- `fp_preview.py rocket`.

## 2026-12-25 — Claude — Armas estilo realista, tier 3: Fusil de Asalto
- Fusil de asalto moderno clásico (`fp_guns_gen.assault_rifle`, datos en `AR`): cajón de dos piezas (superior de acero, inferior sintético), raíl superior, guardamanos ventilado, palanca de carga en T, ventana de expulsión con tapa, asistente de cierre, retén del cerrojo, punto de mira triangular y alza plegable hueca a la misma altura, cargador curvo, culata telescópica con carrillera. Módulos en el modelo: mira holográfica (ventana con punto rojo), compensador con lumbreras, cargadores acoplados. 16 variantes; `weapons_gen.py` ya no lo genera. Bocas iguales.
- `AssaultRifleFp` (a partir de `SmgFp`): ráfaga con temblor y una vaina por disparo; recarga de cargador (o de la pareja acoplada); si estaba vacía, la izquierda golpea el retén del cerrojo y el arma da un tirón. Al apuntar con la holográfica se mira por su ventana.
- `fp_preview.py assault`. Nota: la vista previa dibuja también lo que queda detrás de la cámara (la culata al apuntar); el juego lo recorta.

## 2026-12-25 — Claude — Las armas dañan el terreno (configurable)
- Pedido del usuario: el lanzacohetes, las granadas y el lanzallamas afectan al terreno. Nuevo `rules/WeaponTerrain` con tres opciones en `tecnocinetico-server.toml` (las construye `FriendlyFire`, mismo archivo), todas `true` por defecto:
  - `explosivesBreakBlocks`: cohetes (`GuidedRocketEntity`) y granadas (`KineticGrenadeEntity`, a mano y del lanzagranadas) lanzados POR JUGADORES explotan con `ExplosionInteraction.MOB` (respeta `mobGriefing`; solo parte de los bloques suelta objeto). Las del Jefe Bandido y demás enemigos siguen sin romper bloques.
  - `flamethrowerIgnites`: cada 4 ticks de chorro, fuego normal donde da (hasta 7 bloques; no en el agua). Se propaga según `doFireTick`.
  - `protectMachines`: las explosiones de jugadores no rompen bloques con block entity (máquinas de Create y del mod, cofres, hornos) y el lanzallamas no prende sobre ellos.
- Rendimiento: el cálculo de la explosión ya se hacía; romper bloques añade lo mismo que un TNT y con pocos objetos sueltos. El fuego cuesta lo que el fuego normal.
- LEEME del modpack: explicado en la sección de servidor.
- Ajuste (usuario: "la explosión es demasiada"): nueva opción `explosionBlockRadius` (1.0 por defecto, 0.5–6). En `ExplosionEvent.Detonate`, las explosiones de proyectiles de jugadores solo rompen los bloques cuyo centro está a esa distancia del punto de la explosión (el bloque del impacto y alguno pegado); el daño y el empujón a criaturas no cambian. Menos bloques = más ligero.

## 2026-12-25 — Claude — Exoesqueleto, parte 1 (adiós a las habilidades)
- Pedido del usuario: eliminar el árbol de habilidades y construir un exoesqueleto al que se le añaden piezas, unificando los gadgets. Decisiones en DISENO ("Exoesqueleto").
- Quitado `skill/` (Skill, PlayerSkills, ClientSkillData, MiningSkillEvents), `SkillsScreen`, la tecla K, `SyncSkillsPacket` y sus textos. Efectos en el valor de nivel 0 (pistola 30 ticks de recarga, prensa 3 golpes, sin ahorro de martillo, retroceso ×1). Los datos viejos de habilidades en `PlayerPersisted` se ignoran.
- Nuevo: `ExoFrameItem` (Marco de Exoesqueleto Mk I, 20 000 FE, sale de la mesa con un cuarto de carga), `ExoModuleItem` (Servos de Fuerza, puerto de brazos: +40 % picando/talando/cavando con la herramienta adecuada, 10 FE por bloque), `ExoEvents`. Recetas de tier 1 (hierro, cobre, transductor piezo-cúprico, bloque de redstone / pistón, acoplador cinético bruto).
- `TacticalGear` 31→33 ranuras (marco y brazos), huecos abiertos por tier (sin marco 4+3 y sin puertos; Mk I 8+5 y todos los puertos), batería común, regalo de un Mk I a equipos anteriores con algo fuera del cinturón básico. Pantalla J: hueco del marco en la ventana del personaje, barra de batería, candados en los huecos cerrados, interruptor de brazos.
- "Equipo Táctico" pasa a llamarse "Exoesqueleto" en los textos; la armadura vieja "Exo" pasa a "Armadura de Choque" (mismos ids).
- GameTests: `ExoGameTests` (huecos por tier, migración con regalo, servos y batería); las pruebas de gadgets ponen un marco con `ExoGameTests.framed`. 136 pasan.

## 2026-12-25 — Claude — Armas estilo realista, tier 2: Francotirador
- Rifle de precisión táctico (`fp_guns_gen.kinetic_sniper`, datos en `SN`): chasis de aluminio verde oliva con guardamanos ventilado en U (cañón flotante), raíles, bípode plegado, cargador de caja, empuñadura vertical, culata esquelética con carrillera, monópode y cantonera, y mira telescópica grande integrada (objetivo, torretas, ocular). Módulos en el modelo: freno de boca con lumbreras (boca en -16 en vez de -15), cerrojo rápido (pomo grande pulido) y cañón perforante (inercita estriado). 16 variantes; `weapons_gen.py` ya no lo genera.
- `SniperFp` (a partir de `BoltRifleFp`): ciclo de cerrojo tras cada disparo con vaina; recarga bala a bala por la ventana con el arma girada a la derecha (yaw -65), porque la mira tapa el cerrojo por arriba. Al apuntar se mira por el ocular hasta que sale el visor.
- `FirstPersonGuns.ANIMATORS` pasa a `Map.ofEntries` (`Map.of` admite como mucho 10 pares).
- `fp_preview.py sniper` (y `snr` para probar poses de recarga).

## 2026-12-26 — Claude — Armas estilo realista, tier 2: Ametralladora Ligera
- Ametralladora de cinta clásica (`fp_guns_gen.light_machine_gun`, datos en `LM`): cajón de chapa con remaches, tapa del alimentador con bisagra atrás y pestillo, boca de alimentación a la izquierda, palanca de carga a la derecha, salida de vainas abajo, guardamanos y culata verde oliva, tubo y bloque de gases, apagallamas, caja de munición colgada a la izquierda con la cinta (balas y eslabones) subiendo a la bandeja. Módulos en el modelo: bípode plegado, cañón pesado (más grueso, con asa) y caja de cinta larga. 16 variantes; `weapons_gen.py` ya no la genera.
- `LmgFp`: ráfaga con temblor y una vaina cayendo por debajo por disparo (últimos 8). Recarga: el arma se cruza delante (yaw 70, roll 25) para enseñar la tapa y la caja; la izquierda abre la tapa, suelta la caja vacía, trae otra del cinturón, pone la cinta en la bandeja y cierra la tapa de un golpe. El hombro izquierdo se abre al recargar para no tapar.
- `fp_preview.py lmg` (y `lmr` para probar poses de recarga).
- Corrección (usuario: "en un momento el brazo se teletransporta arriba"): el camino de la mano izquierda en la recarga de `LmgFp` tenía cortes (al soltar la caja iba a medio camino del cinturón y aparecía en él; de la bandeja saltaba al borde de la tapa abierta; el cambio "por arriba/por abajo" era instantáneo; al acabar no llegaba exacta al guardamanos). Ahora cada tramo empieza donde acaba el anterior (nuevo tramo bandeja → tapa abierta), el cambio arriba/abajo y la palma se funden en 0,06 de progreso y la mano termina exactamente en el guardamanos. Comprobado muestreando el camino: paso máximo 0,09 px en 2000 pasos.

## 2026-12-26 — Claude — Francotirador: visor nuevo y el arma no se ve al apuntar
- Al apuntar con la mira se seguía viendo el arma: `FirstPersonGuns.onRenderHand` dibujaba las armas por piezas aunque `PistolInputHandler` cancelara el evento. Ahora no dibuja si `PistolInputHandler.scoped()` (pasado a público).
- Visor propio en vez de la textura del catalejo: `textures/gui/sniper_scope.png` (256 px, `tools/scope_gen.py`: negro fuera del círculo, sombra difuminada del tubo, reflejo leve) y la retícula dibujada en código a resolución real de la ventana (cruz fina con postes gruesos por fuera, 4 puntos de telémetro por brazo, escala de caída bajo el centro y punto central ámbar). Con cada disparo el visor sube un poco y vuelve. Vale para el francotirador y para cualquier rifle con el módulo Mira Telescópica.
- Corrección: en el juego el visor se veía todo oscuro. `GuiGraphics.fill` vacía su lote y desactiva la mezcla, así que la textura del visor (dibujada después de la retícula) salía opaca. Ahora se vacía el lote y se reactiva la mezcla justo antes del `blit`.

## 2026-12-26 — Claude — Armas estilo realista, tier 2: Lanzallamas
- Lanzallamas clásico por piezas (`fp_guns_gen.flamethrower`, datos en `FT`): cuerpo verde oliva con placas y remaches, depósito rojo horizontal al costado izquierdo (con abrazaderas, franja y etiqueta), manguera de cobre al cañón, camisa de calor agujereada, boquilla de cobre y latón con encendedor y **llama piloto**, manómetro de latón arriba, empuñadura delantera vertical con válvula, pistolete y culata tubular. Sin módulos: modelo base y `flamethrower_tank_out`; `weapons_gen.py` ya no lo genera.
- Nuevo material `flame` en `gunkit.py` (amarillo→naranja) y `FpDraw.renderGlow` (dibuja a plena luz: la llama piloto se ve igual de noche).
- `FlamethrowerFp`: llama piloto que titila siempre (más grande al disparar; se apaga sin depósito), temblor continuo mientras dispara (sin retroceso), la aguja del manómetro marca el combustible. Recarga: el arma se cruza delante con el costado izquierdo hacia la cámara; la izquierda desenrosca el depósito (gira sobre su eje), lo baja y lo suelta, trae otro, lo sube y lo enrosca (la aguja sube a lleno) y vuelve a la empuñadura. Camino de la mano continuo.
- `fp_preview.py flame` (y `flr` para probar poses de recarga).

## 2026-12-26 — Claude — Armas estilo realista, tier 3: Lanzagranadas (y sonido nuevo)
- Lanzagranadas de tambor por piezas (`fp_guns_gen.grenade_launcher`, datos en `GL`): cañón grueso con aletas, puente superior con alza y punto de mira, escudo trasero, cajón oliva, empuñadura delantera, pistolete y culata plegable; el tambor va sobre un brazo con bisagra (abajo a la izquierda) y sale hacia la izquierda para cargar. Módulos en el modelo: tubo largo (cañón a -14 con anillo), tambor de seis (más grande, con banda de latón; si no, de cuatro) y palanca de carga (muelle de cobre con llave a la derecha). 16 variantes (`_open` con el tambor fuera); `weapons_gen.py` ya no lo genera.
- `GrenadeLauncherFp`: disparo con golpe fuerte y el tambor gira una recámara (360/4 o 360/6). Recarga granada a granada (estilo del revólver, que ya funcionaba): el arma se inclina boca arriba, el tambor sale, se ven por detrás los culotes de las granadas cargadas, la izquierda trae cada granada del cinturón y la mete por detrás en la recámara de carga, el tambor gira; al terminar, golpe de muñeca. Al acabar, la mano vuelve desde el cinturón sin saltos. (Probé antes cargar por delante con la sección delantera basculante: el frente del tambor nunca quedaba a la vista.)
- Sonido (usuario: "no se escucha bien"): el anterior era sintético y casi todo graves. Nuevo `guns/grenade_launch.ogg` desde `import_sounds.py --grenade-only`: la escopeta grabada (CC-BY 3.0) bajada de tono y sin agudos, más resonancia de tubo, golpe grave saturado y chasquido del percutor; volumen a la par de las demás armas. Créditos actualizados.
- `fp_preview.py gl`.

## 2026-12-26 — Claude — Armas estilo realista, tier 3: Minigun
- Ametralladora rotativa por piezas (`fp_guns_gen.minigun`, datos en `MG`; se mantiene el eje bajo (8, 5.1) para que en tercera persona se lleve colgada): seis cañones con abrazaderas (una marca roja para que se note el giro), carcasa del rotor, cajón con nervios y ventana de vainas a la derecha, asa superior para llevarla, **empuñadura lateral izquierda** (para que el brazo izquierdo no tape el arma) y empuñadura trasera con gatillo; caja de munición colgada a la izquierda con un canal de balas hasta el cajón. Módulos: motor de arranque (cobre, a la derecha), caja grande y camisa de refrigeración agujereada. 32 variantes (normal, giro 1, giro 2 y caja fuera por combinación, como antes); `weapons_gen.py` ya no la genera.
- `MinigunFp`: los cañones giran de verdad (hasta 50°/tick, según el giro del arma: aceleran al apretar y se frenan al soltar), vibración mientras giran (más fuerte disparando), una vaina por disparo saliendo por la derecha. Recarga: el arma se gira con el costado izquierdo hacia la cámara; la izquierda suelta el cierre, la caja vacía cae, trae otra del cinturón, la engancha, mete el canal en el cajón y vuelve a la empuñadura (camino continuo).
- `fp_preview.py mg` (y `mgh` para probar poses de cadera).

## 2026-12-26 — Claude — Armas de ciencia ficción: Rifle de Riel
- Rifle de Riel por piezas (`fp_guns_gen.rail_rifle`, datos en `RR`): acelerador de dos raíles paralelos con franjas de cinetrita apagadas (oscuras) en la cara interior y arriba, abrazaderas aislantes de cerámica, placa de boca, bus inferior con guardamanos, cajón de inercita, banco de condensadores (cobre y cerámica) a la derecha, mira telescópica integrada, cargador bajo el cajón y culata con carrillera. Módulos en el modelo: condensadores rápidos (segundo banco a la izquierda), bobinas de sobrecarga (marcos de cobre alrededor de los raíles) y raíles reforzados (acero claro y abrazadera extra). 16 variantes; `weapons_gen.py` ya no lo genera.
- `RailRifleFp`: al mantener el clic, los 6 segmentos de cinetrita (pieza `seg`, dibujada a plena luz) se encienden de atrás hacia delante según la carga (el siguiente parpadea), el arma tiembla más cuanto más carga y se recoge hacia el hombro; al disparar, golpe fuerte y los raíles destellan y se apagan. Recarga de cargador (camino de mano continuo) y, al meterlo, una pasada de luz por los raíles (los condensadores se rearman).
- `RailRifleItem.integratedScope()` = true: al apuntar se mira por el visor nuevo (como el francotirador) y no se dibuja el arma.
- `fp_preview.py rr`.
- Corrección minigun (usuario: "al correr se esconde pero sigue disparando"): `PistolInputHandler` no llamaba a `GunAnimState.onShot` en la rama de la minigun, así que la animación no sabía que disparaba (seguía en pose de sprint y tampoco salían vainas ni la vibración de disparo). Ahora marca cada disparo (sin retroceso) y `MinigunFp` además no baja el arma mientras los cañones giran.

## 2026-12-26 — Claude — Pestaña creativa "Mejoras de armas"
- Pedido del usuario: los módulos de armas estaban mezclados con las armas. Nueva pestaña `WEAPON_MODULES_TAB` ("Tecnocinético: Mejoras de armas" / "Weapon Upgrades"), justo después de la de armas, con los 44 módulos en el orden de las armas a las que van; la pestaña de armas queda solo con armas (y la armadura va ahora después de las mejoras). Textos en es/en + `sync_lang`.
- GameTests: 136 pasan (en una primera pasada fallaron `endnetworksitesgenerate` y `anchorgroundsflyer`, ajenos al cambio; la segunda pasó entera: son intermitentes).

## 2026-12-26 — Claude — Exoesqueleto por clases (parte A: Mk I)
- Decisión del usuario: varios exoesqueletos con habilidades distintas. Tres clases (Tirador, Combatiente —cuerpo a cuerpo y arco— e Ingeniero), un marco por clase y tier, cambio libre en la pantalla J, bonos moderados que crecen por tier y que necesitan batería (gastan poco). El Marco Mk I antiguo pasa a ser el de Ingeniero (mismo id, `exo_frame_mk1`).
- Nuevos `ExoClass` y `ExoClassEvents`; `ExoFrameItem` lleva la clase y la muestra con sus bonos en el tooltip. Marcos nuevos `exo_frame_shooter_mk1` (receta con Mecanismo de Disparo) y `exo_frame_melee_mk1` (con bloques de hierro). Iconos en `exo_items_gen.py` (Tirador: oliva con estabilizadores; Combatiente: hombreras grandes con borde naranja).
- Ganchos: recarga de armas largas y pistola (guarda `LoadTotal` para que la animación no salte), dispersión, retroceso (cliente), freno de armas pesadas, ahorro de batería del Ingeniero en `TacticalGear.drain`.
- GameTest nuevo `classBonuses`; `servosAndBattery` ajustado al ahorro del Ingeniero. 137 pasan.
- 4.ª clase a petición del usuario: **Explorador** (`exo_frame_explorer_mk1`, receta con plumas y brújula; icono caqui con gafas y muelles en las rodillas): menos daño de caída y de fuego/lava (`LivingHurtEvent`), salto más alto (`LivingJumpEvent`), velocidad y nado (`ForgeMod.SWIM_SPEED`).

## 2026-12-26 — Claude — Exoesqueleto por clases (parte B): Mk II/III, puertos y módulos de clase, Bioescáner
- Marcos Mk II y Mk III de las cuatro clases (40k / 80k FE, recetas a partir del anterior). Puertos de clase en la pantalla J (fila de la muñeca derecha, borde ámbar): el antiguo puerto de brazos es el 1.º; el 2.º y el 3.º abren con Mk II/III. Solo módulos de la clase del marco y sin repetir; al cambiar de marco, los de otra clase vuelven al inventario. Los Servos de Fuerza pasan a ser de Ingeniero. El interruptor de la muñeca derecha sube encima de su ranura; los puertos de clase no tienen.
- 15 módulos (`ExoModuleEvents`, `ExoModuleClient`): Tirador (Brazos Estabilizadores, Computadora de Tiro, Recargador Automático, Recarga en Carrera), Combatiente (Placas de Blindaje, Embestida, Puños Hidráulicos, Adrenalina), Explorador (Garras de Escalada, Escáner de Terreno, Amortiguadores, Campo de Sigilo), Ingeniero (Brazo Magnético, Dinamo Cinética, Soldador de Campo). Teclas nuevas V (habilidad) y B (sigilo). Regla nueva: recargando no se puede correr (salvo con Recarga en Carrera).
- Gadget nuevo **Bioescáner** (muñeca): barras de vida sobre enemigos a 20 bloques y vida del objetivo junto a la mira.
- Iconos: `exo_modules_gen.py`; pantalla: `exo_class_gui_gen.py`. Corrección: el regalo de marco de la migración solo para equipos de antes del exoesqueleto (< 33 huecos).
- GameTest nuevo `classPorts`; `servosAndBattery` sin el interruptor del puerto. 138 pasan.
- Bioescáner (usuario): muestra la vida de cualquier criatura, no solo de los enemigos.

## 2026-12-26 — Claude — Armas de ciencia ficción: Cañón de Impulso
- Por piezas (`fp_guns_gen.pulse_cannon`, datos en `PC`; helper nuevo `oct_ring` para anillos octogonales): emisor de campana con tres anillos de cobre y radios de inercita alrededor de un canal de cerámica con núcleo de cinetrita, cuerpo de inercita con rejillas, célula de impulso tumbada en una bahía del costado izquierdo con abrazadera de bisagra, empuñadura delantera vertical, pistolete, asa con alza, disipadores y culata. Módulos visibles: Campana Ancha (aro exterior con aletas), Lente de Enfoque (lente en la boca) y Regulador de Célula (bajo la bahía). 16 variantes; `weapons_gen.py` ya no lo genera.
- `PulseCannonFp`: núcleo encendido mientras la célula tiene carga (gastada: célula oscura y núcleo apagado); al disparar, golpe muy fuerte y los anillos destellan de atrás hacia delante. Recarga: abre la abrazadera, saca la célula gastada y la suelta, trae una nueva (cian), la mete, cierra y el emisor hace una pasada de carga. Camino de la mano continuo.
- `fp_preview.py pc`.

## 2026-12-26 — Claude — Armas de ciencia ficción: Arco Voltaico (todas las armas ya por piezas)
- Por piezas (`fp_guns_gen.arc_caster`, datos en `AC`): electrodos de cobre en horquilla con aislantes y puntas de cinetrita, cámara de vidrio con espiras de cobre en una jaula, cuerpo de inercita con aisladores bajos (no tapan la mira), célula de impulso vertical bajo el cuerpo, guardamanos, pistolete y culata de esqueleto. Módulos visibles: Bobina de Cadena (espiras de latón), Ionizador (tercer electrodo lateral), Condensador de Descarga (en el costado derecho; encima tapaba la mira). 16 variantes.
- `ArcCasterFp`: bobina que late con carga y alguna chispa suelta entre los electrodos; al disparar, chispa y bobina parpadeando y sacudida; recarga de célula como un cargador (gastada oscura, nueva cian) con chispa al encajar.
- `weapons_gen.py` ya no genera ninguna arma con módulos (`GROUPS` vacío); se arregló el bucle que quedó mal al quitar el cañón de impulso. Ojo: ejecutarlo reescribe `kinetic_blade`, `kinetic_grenade` y `scrap_machete` sin su vista `gui_fit` (volver a pasar `gui_fit.py` si se regeneran).
- `fp_preview.py ac`.

## 2026-12-26 — Claude — Pistola Cinética por piezas (ya no queda ningún arma con el sistema viejo)
- Modelo en `fp_guns_gen.kinetic_pistol` (datos en `KP`; misma geometría base que tenía `pistol_gen.py`, con estrías, ventana de expulsión, puntos de las miras y puertos del compensador de inercita). 64 modelos (32 combinaciones de módulos × normal / abierta) en lugar de los 160 de antes; `pistol_gen.py` solo hace ya la textura y los iconos de los módulos. Helper nuevo `move()` en `fp_guns_gen.py`.
- `KineticPistolFp`: dos manos; la corredera retrocede al disparar y **se queda abierta con el cargador vacío**. Recarga: la pistola se inclina, el cargador viejo cae por el eje de la empuñadura, la izquierda trae uno nuevo (normal o ampliado, según el que se esté metiendo: `KineticPistolItem.pendingMagType`), golpe de palma y, si estaba vacía, la corredera vuelve de golpe al soltar el retén. Mira roja con punto luminoso centrado al apuntar; lente de la Guía de Enjambre luminosa.
- `FirstPersonGuns.State` lee munición y recarga de la pistola (`KineticPistolItem`) además de las armas largas.
- `fp_preview.py kp`.

## 2026-12-26 — Claude — Arco de Poleas en primera persona con brazos
- Piezas nuevas en `fp_guns_gen.compound_bow_fp` (datos en `CB`, grupo de textura `compound_bow_fp`): arco **vertical** (cuerpo de tubo con ventana para la flecha, empuñadura con cinta, palas de ballesta, guía y cables), polea (latón o cobre con las Poleas de Leva), flecha de chatarra, Visor de Pines (aro con tres pines; puntas luminosas) y Estabilizador. El modelo del objeto (inventario y tercera persona) sigue siendo el de `compound_bow_gen.py`.
- `CompoundBowFp`: la izquierda sujeta el arco, la derecha la cuerda. Al tensar el arco sube a la línea de tiro (el pin del visor o la flecha en el centro), la cuerda y la flecha vienen hacia atrás, las poleas giran y el codo sube; a tope, un ligero temblor. Al soltar: la cuerda salta, respingo del arco, la mano sigue hacia atrás, va al carcaj y trae otra flecha a la cuerda (si quedan). Soltar sin tensar (no dispara) devuelve la cuerda despacio. La cuerda son dos tramos de una pieza fina estirada y orientada en Java (`line`).
- `fp_preview.py cb`.

## 2026-12-26 — Claude — Armas cuerpo a cuerpo en primera persona con brazos (Cuchilla Cinética, Machete, Martillo Cinético)
- `MeleeFp` (un animador para las tres): dibuja el **modelo entero del objeto** (`FpDraw.renderItem`, con sus overrides) enderezado (mango abajo, filo o cara de golpe hacia -Z: las hojas deshacen el giro `DIAGONAL` de `weapon_blueprints`) y el brazo derecho; el martillo, a dos manos. Poses por fotogramas clave (mano, cabeceo, guiñada, alabeo) siguiendo `getAttackAnim` (golpear y picar); la recuperación del ataque la baja `equip`.
- Hojas: guardia inclinada; tajo en diagonal de arriba a la derecha hacia abajo a la izquierda. Cuchilla Cinética: al soltar el tajo de onda (la carga pasa de 5 a 0), barrido horizontal amplio de derecha a izquierda. Martillo: apoyado; al golpear lo sube por encima del hombro y lo deja caer delante. Corriendo, el arma se baja.
- `FpDraw`: `renderItem(Part)` y `Part.rotY`. `fp_preview.py melee` (mismos fotogramas que el Java).

## 2026-12-26 — Claude — Motosierra, Taladro de Combustión y Lanza Térmica en primera persona con brazos
- `PoweredToolFp` (un animador para las tres): dibuja el **modelo entero del objeto** (sus fotogramas ya muestran la cadena en marcha, la broca girando, el rayo y el sobrecalentamiento) a dos manos: motosierra (asa trasera + lateral del asa envolvente), taladro (empuñadura + asa de arriba), Lanza (empuñadura + asa delantera de abajo).
- Movimiento: vibración fina con el motor en marcha; cortando/picando, empuje hacia delante y vibración fuerte; golpe = estocada corta. Lanza: apunta con clic derecho por encima del cuerpo; disparando, vibra y retrocede un poco; sobrecalentada, se baja.
- Repostar / recargar (tecla R): la herramienta se gira; la izquierda trae un **Depósito de Combustible** (modelo 3D) y lo vierte en la tapa (motosierra arriba, taladro por la izquierda) o mete una **Célula de Plasma** en el depósito de la Lanza. `FpDraw.renderItem(ItemStack, Part)` dibuja otro objeto en el espacio del arma.
- El rayo de la Lanza sale ahora de la boca del modelo dibujado (`ClientWeaponEffects.capturedMuzzle`, usado por `ThermalBeamRenderer.muzzle`); en tercera persona o sin captura, como antes.
- `fp_preview.py tools` (la célula de plasma es plana: la vista previa no la pinta).
- Corrección tras la captura del usuario: las tres apuntaban hacia abajo (inclinación negativa). Ahora van rectas como las armas (pitch ~2°, giro 8°) y algo más altas.
- Taladro: el modelo entero se dibujaba a tamaño 1 (su vista original usa 0,6) y el motor, a la altura de los ojos, tapaba la broca. `PoweredToolFp.scale`: taladro 0,68, Lanza 0,8 (motosierra 1, ya aprobada). La izquierda del taladro agarra el lateral del asa, no la barra de arriba. `fp_preview.py drillv` prueba poses.

## 2026-12-26 — Claude — Granadas de mano en primera persona con brazos
- `GrenadeFp` (Granada y Granada Cinética): en reposo en la derecha, asomando sobre el puño. Al mantener el clic derecho la izquierda agarra la anilla, tira de ella y se queda delante señalando con la anilla colgando; la derecha se echa atrás según la fuerza; tiembla el último segundo de mecha. Al soltar: lanzamiento por encima del hombro, la mano sale por abajo y vuelve con otra granada (sigue la espera de 20 ticks del objeto, que manda el servidor).
- `tools/grenade_fp_gen.py`: separa cuerpo y anilla (5 últimos elementos) de `grenade.json` / `kinetic_grenade.json` en `item/fp/<granada>_body|_ring.json`. Volver a ejecutarlo si se rehace el modelo de la granada.
- `fp_preview.py gren`.

## 2026-12-26 — Claude — Exoesqueleto por clases (parte C): visible en el jugador
- 12 modelos (clase x tier) de `tools/exo_frames_gen.py`, dibujados por `GearLayer.drawFrame` con `Armor3DModels`. El usuario eligió en imagen los diseños y que se vea siempre, también con armadura. La mochila se oculta con un gadget de espalda o élitros; los pies, con un gadget de pies. Brazos finos: piezas al 80 % de ancho.
- Multijugador: `WornGadgetsPacket` lleva el marco (`ExoFrameItem.look`: cuál es y si tiene batería, sin la carga exacta); `takeWornChanged` solo avisa al cambiar de marco o al agotarse / recuperar la batería. Comprobado en `classPorts`. 138 pasan.
- Texturas en `textures/entity/exo_frame/`, no en `models/armor/3d/` (esa carpeta entra entera en el atlas de bloques).
- Cambio del usuario: con armadura el exo desaparece por partes (pechera: torso y brazos; pantalones: piernas; botas: pies) y la mochila queda visible. Franjas de clase en la batería del Tirador (oliva) y del Combatiente (naranja), que eran iguales.
- Brazos en primera persona: `ExoArmsClient` dibuja codo, barra y antebrazo del marco (sin hombreras) en `RenderArmEvent`, así que vale para las armas y herramientas de `client/fp`, la mano vacía y los mapas. Cancela el evento, dibuja el brazo él mismo (con guarda de reentrada) y copia su postura. Con pechera no se ve. `fp_preview.py exo`.

## 2026-12-26 — Claude — Cargar el exoesqueleto puesto en el Cargador de Células
- `ChargerBlockEntity`: al usarlo (`onUsed`, clic derecho; la interfaz se abre igual) el jugador queda conectado y su marco se carga a 500 FE/t mientras esté a 4 bloques, aunque cierre la interfaz. Avisos en la barra de acción y chispas. Se desconecta al llenarse, alejarse, quitárselo, morir o si el Cargador se queda sin energía. Varios jugadores a la vez comparten la energía.
- Dentro del Cargador el marco ya se cargaba (2000 FE/t); GameTest nuevo `chargerFillsExoInsideAndWorn` para las dos formas.
- 139 pruebas. En la primera pasada falló `hackedMachineHurtsItsKindForThePlayer` ("El dron hackeado no daña a otro dron") y en la segunda pasó sin cambios: intermitente, sin causa investigada (como `endnetworksitesgenerate` y `anchorgroundsflyer`).

## 2026-12-26 — Claude — Guía al día y todas las recetas en JEI
- Pedido del usuario: actualizar la guía y revisar que estén todas las recetas en JEI.
- **Guía** (54 → 68 pasos): nombres "del Capataz" (seguían "del Núcleo"), correcciones (losa de pizarra profunda rocosa, Depósito de Combustible también a mano, los gadgets necesitan un marco) y pasos nuevos: primeras armas de fuego, granadas, marco Mk I/II/III, módulos del exo, Combustible Cinético, taladro, reactor, Bastión (logro al entrar en la estructura), nodo de la red (lo concede `CapatazNetwork` a todos los conectados), armadura de Nulita y Reloj de Navegación. `guide_gen.py` estaba desfasado de los idiomas (cambios del 25-12 hechos solo en el json): sincronizado; manda él. Campo nuevo `also` (menas, polvos y brutos comparten la página del paso en JEI).
- **JEI**: recetas especiales de la mesa (`item/SpecialRecipeDisplays`: jetpack y gadgets del Nether por niveles, recargas, cargadores con cada munición), categorías nuevas `FluidMachineRecipeCategory` (Bomba, Refinería, Generador, Reactor), marcos del exo en el Cargador, cubos de los líquidos buscables, niveles Mk como objetos distintos, Acoplador del End bien dibujado. Ocultos los dos cartuchos antiguos que ya no se consiguen.
- Descripciones de los 11 módulos antiguos dicen de qué arma son; el Cargador Ampliado decía 10 balas y son 18.
- `tools/check_recipes.py`: objetos sin receta, botín ni explicación. GameTests `RecipeDisplayGameTests`: lo que JEI enseña se fabrica de verdad.

## 2026-12-26 — Claude — Animaciones del jugador (Custom Player Animations) y compatibilidad
- Pedido del usuario: un mod para mejores animaciones al correr, nadar, etc. Elegido **Custom Player Animations** 5.9.10 (solo cliente; necesita playerAnimator y Cloth Config). Descartados: Serious Player Animations (sin actualizar para Forge 1.20.1 desde 2024) y Fresh Moves (pack de recursos que pide EMF + ETF y ajustes a mano).
- CPA solo respeta la postura de apuntar con la ballesta vanilla: con las armas del mod movería los brazos al andar. `compat/playeranimator/PlayerAnimatorCompat` (opcional, solo si está playerAnimator): guarda la postura normal y se la devuelve a los brazos con armas y herramientas a dos manos y al preparar una granada, y al cuerpo entero dentro del caza. Nadando o a gatas los brazos quedan libres.
- CPA es solo de cliente: no va en `build.gradle` (tumbaría `runGameTestServer`) ni en servidores dedicados. En la instancia de pruebas y, tras aprobarlo el usuario ("ya se ve bien"), en el modpack con sus dos librerías.

## 2026-12-26 — Claude — Arco más grande en primera persona y Guantes Cinéticos
- **Arco de Poleas** (pedido: más grande, manos que tapen menos, misma animación): escala .62 → .84 y brazos al 55 % de grosor (`FpDraw.arm(..., width)`), con los hombros más abajo para que el antebrazo salga por el borde inferior y la mira quede libre. Los tiempos y movimientos no cambian. Constantes también en `tools/fp_preview.py` (`CBP`; `cbv` compara tamaños).
- **Guantes Cinéticos** (`KineticGlovesItem`, tier 2): 6 de daño, 3 golpes/s (acorta la inmunidad tras el golpe para que entren todos), alcance normal. Seis golpes llenan la carga; clic derecho con un enemigo delante (4 bloques): Golpe de Pistón, 16 de daño y lo lanza; sin nadie delante no gasta la carga. Respeta el fuego amigo. Receta: 2 placas de inercita + acoplador + 3 cueros. Cuentan para "Arsenal de tier 2" de la guía.
- No extienden `SwordItem` a propósito: sin barrido y sin los tajos de espada de Custom Player Animations.
- Modelo en `tools/gloves_gen.py`; primera persona en `client/fp/GlovesFp` (puños alternos; `fp_preview.py gloves`); el segundo guante en tercera persona en `client/GlovesLayer`.

## 2026-12-26 — Claude — Brazos del arco naturales y rayos de luz en los marcadores del mapa
- Arco: los brazos al 55 % se veían desnutridos (usuario); ahora 90 %. La mira sigue libre porque los hombros quedaron bajos.
- Reloj de Navegación: cada marcador tiene un **rayo como el de un faro**, de su color, visible a cualquier distancia (`client/map/MarkerBeams`), con nombre y distancia al mirarlo. Cada jugador lo enciende o apaga para sí (también en los compartidos); se guarda en `NavigationData.beamsOff`. Nuevos: encendido. Se ve con el satélite en órbita y el reloj puesto o en la mano.
- Mapa: botón **Marcar aquí** y, en la lista, botones de rayo y de borrar (dos clics; solo los propios). Antes solo se podía con clic derecho.

## 2026-12-26 — Claude — Brazos del arco como al principio
- Al 90 % el usuario los seguía viendo delgados: grosor, hombros y agarre originales. Del cambio solo queda el arco más grande (escala .84). No volver a adelgazar los brazos en primera persona.

## 2026-12-26 — Claude — Partida congelada al generar un Corral del Capataz
- Partida en LAN del usuario: el mundo se detuvo y su amigo fue expulsado. Volcado de hilos (`jstack`) del juego congelado: el hilo del terreno creaba al aldeano cartógrafo del Corral; al guardarse en el chunk calculó sus ofertas, y el mapa de nivel 2 busca un monumento oceánico pidiendo chunks al hilo del servidor, que a su vez esperaba al del terreno. Pasaba con cualquier Corral nuevo, también en un jugador.
- Arreglo en `WastelandSitePiece.Ctx.spawn`: al generar terreno, los aldeanos se guardan sin ofertas y las calculan ya cargados. El cartógrafo del Corral empieza a nivel 1. **Regla: en una pieza de estructura nada puede pedir chunks a `ServerLevel` (`level.getLevel()`), tampoco de forma indirecta.**
- GameTest: `structuresGenerate` genera además cada estructura en otro hilo con el servidor ocupado (`generateOffThread`). Sin el arreglo falla con el Corral.
- `CorruptionSpawns`: el mob vanilla sustituido solo se descarta en la generación de terreno; en el mundo lo frena Forge. Antes, cada sustitución escribía "marked as removed already" en el registro (546 en 5 minutos). No era la causa.

## 2026-12-26 — Claude — Cierre del juego por las animaciones del jugador
- `StackOverflowError` al dibujar al amigo del usuario en LAN: 1003 transiciones (`AbstractFadeModifier`) encadenadas en una capa de Custom Player Animations 5.9.10 (última versión). Se añaden al cambiar de animación y solo se quitan si avanzan; con velocidad de animación casi nula no avanzan. Qué las frenó en esa partida no se ha comprobado.
- `compat/playeranimator/FadeGuard`: cada tic de cliente deja como mucho 12 por capa (las más viejas fuera) y lo avisa una vez en el registro. Probado suelto con la librería real: a velocidad 0 sin límite, el mismo error; con límite, bien; a velocidad 1 no recorta nada. No visto en el juego.
- El mundo se guardó al cerrarse (inventarios incluidos). Copia en `backups/2030_2026-12-26_2339` de la instancia.

## 2026-12-27 — Claude — Nether: el Fundidor del Abismo se enfría con válvulas
- Retomado lo que el usuario pidió el 23-12: en los otros mundos, mecánicas nuevas en los jefes. Eligió válvulas para el Fundidor, 2 nodos de la red en el Nether e ir por partes (Fundidor primero).
- **Coraza al rojo** (`AbyssFoundryEntity.shell`): en su fundición recibe el 30 % del daño. Una de las 4 válvulas de los pilares (`nether/CoolantValveBlock`, 2 s de chorro, 25 s de recarga, alcance 6,5) la agrieta 7 s (5 enfadado): quieto y ×1,6. Tras el sobrecalentamiento ya no queda expuesto: se queda quieto 2,5 s. El chorro quita 40 de calor y apaga el fuego a los jugadores. Agrietado, las válvulas no se gastan. Con huevo (sin consola) pelea como antes.
- Las válvulas salen en las fundiciones nuevas y él las pone en las ya generadas al despertar. Sin objeto e indestructibles.
- Arte: `tools/coolant_valve_gen.py`. Brillo frío del jefe mientras está agrietado. GameTest `foundryShellAndValves`; 142 pasan. Falta probar el equilibrio en el juego.

## 2026-12-27 — Claude — Nether: tanque de la fundición y el Devorador caza por ruido
- **Fundición con sentido** (el usuario preguntó de dónde salía el refrigerante): tanque elevado sobre las vigas y una tubería por pilar hasta cada válvula (`nether/CoolantSystem`, `CoolantPipeBlock`). En las fundiciones antiguas lo monta el jefe al despertar. Parte de mantenimiento en el cofre de la puerta (solo en las nuevas).
- **Fallo corregido de la entrega anterior:** con un arma de fuego o la Lanza en la mano, el clic derecho solo apuntaba y las válvulas no se abrían; agachado con algo en la mano tampoco. `nether/ArenaControl` marca los mandos que se usan siempre (evento en los dos lados + excepción en `PistolInputHandler`/`LanceInput`).
- **Devorador** (`SlagDevourerEntity`, `MineRig`, `MineMachineBlock`, `DevourerHearing`): en su excavación no ve. Va al ruido más fuerte (andar 11 bloques, correr/saltar 18, disparo 28, pisón 34, perforadora 40; un jugador muy cerca gana a las máquinas). Agachado no se le oye y las armas con silenciador tampoco (volumen < 0,9). 3 placas dejan pasar el 35 % del daño; al embestir la broca en marcha pierde una y queda expuesto 6,5 s; la broca se atasca 25 s. Pisones: 5 s de golpes, 20 s de descanso. Sin placas ya no excava, va más rápido y directo a los jugadores. Con huevo pelea como antes.
- **El pozo está partido en dos** por la broca y la rampa y él mide 3 de ancho: si lleva 30 ticks sin avanzar hacia un ruido, se hunde y sale al lado (`tunnel`). También aparecía incrustado en la rampa (fallo anterior): ahora sale junto a la perforadora.
- Modelo: placas, hombros y aleta de cada segmento desaparecen por grupos y dejan ver la herida al rojo (`BARE` en `slag_devourer_rig.py`); postura de escucha.
- Arte y cofres: `tools/nether_arena_gen.py`. GameTests: `devourerHuntsByNoise` (excavación real, tres placas desde tres sitios), `arenaControlsWorkSneaking`; `roads` ya no depende de la posición de la prueba.
- Sin probar en el juego: oído con jugadores reales, el clic con arma, sonidos, animación de la broca y equilibrio.

## 2026-12-27 — Claude — Nether: dos nodos de la red del Capataz (8 en total)
- `CapatazNetwork.Type` tiene ahora dimensión: `node_foundry` (Fundidor) y `node_excavation` (Devorador) en el Nether, en anillos (~350-670 y ~650-1270 bloques de Nether desde 0,0). Caen al morir su jefe en esa arena; las copias normales no cuentan. Los servidores echan chispas y se apagan.
- **Nunca se pierden por el terreno:** con `node: true`, `InfernalSiteStructure` busca caverna hasta 48 bloques alrededor y, si no hay, excava a Y 48. Las instalaciones normales se apartan 7 chunks (una zona de exclusión por conjunto, el máximo de Minecraft: fundición y depósito del nodo de la forja; excavación y puesto del de extracción). En un mundo con esa zona del Nether ya generada, el nodo cuenta como perdido, igual que en el Overworld.
- Se distinguen por los servidores del Capataz: dos filas de 4 a los lados del horno en la fundición; una fila arriba, junto a la consola, en la excavación.
- Cartógrafo: mapa nuevo "a un nodo del Nether" (16 esmeraldas), el más cercano a donde saldría el portal.
- Los nodos no salían en el mapa de muñeca (tampoco los del Overworld): `MapCatalog` los reconoce como su instalación.
- `/tecnocapataz red` marca los del Nether. GameTest `netherNodesGenerateAndFall`; 145 pasan.

## 2026-12-27 — Claude — Lona Remendada (sustituto del cuero)
- Pedido del usuario: que nadie tenga que buscar vacas para la armadura. `patched_canvas`: la sueltan Zombi, Tirador y Ahogado de Lote (35 %, 1), Saqueador (60 %, 1-2; ya no suelta cuero) y Cabecilla (3-5 siempre). 1 cuero = 2 lonas; no se vuelve a convertir en cuero.
- Etiqueta `tecnocinetico:canvas_or_leather`: la usan las 16 recetas que pedían cuero y la Tela Balística de la Prensa (`PressRecipes.matches`). **En recetas nuevas, usar esta etiqueta y no `minecraft:leather`.**
- Con lona se cose también la armadura de cuero de Minecraft, porque el traje antirradiación pide sus cuatro piezas (24 cueros).
- `tools/patched_canvas_gen.py` (textura, modelo, recetas y etiqueta). Guía y JEI al día. GameTest `canvasWorksAsLeather`; 146 pasan.

## 2026-12-28 — Claude — El Laboratorio Químico ya no pide un soporte para pociones
- Aviso del usuario: es una máquina del Overworld y el soporte lleva una vara de blaze (Nether). Ahora pide un frasco de cristal. Revisadas las demás recetas con objetos del Nether: las otras son de etapas del Nether o del End (el satélite). El azufre sale del carbón en el Refinador.
- `progressionRecipes` comprueba que no vuelva; 146 pasan.

## 2026-12-28 — Claude — El Generador de Combustible no servía con los conectores de Crafts & Additions
- El usuario preguntó cómo pasar la energía. El generador mostraba a los cables su batería normal (solo recibe), así que el conector se colocaba en modo Empujar y no aceptaba nada. Ahora enseña una vista de solo salida, como el reactor.
- Los conectores puestos antes conservan el modo equivocado: romper y volver a poner, o dos clics con la llave de Create.
- GameTest `fuelGeneratorFeedsWires` con los conectores y el carrete reales; 147 pasan. La guía explica cómo conectar.

## 2026-12-28 — Claude — Armas con cualquier madera y cubos como los de Minecraft
- Pedido del usuario: el Rifle de Cerrojo solo aceptaba tablones de madera muerta. Ahora `#minecraft:planks`; la Escopeta de Caño tenía lo mismo.
- Los seis cubos de líquidos usan `forge:fluid_container` con `forge:item/bucket` (el cubo de Minecraft y la textura del líquido dentro). Fuera los dibujos propios y las partes de `petroleum_art.py` / `igneous_plasma_art.py` que los hacían. Un líquido nuevo solo necesita ese modelo.
- 147 pruebas pasan. No visto en el juego.

## 2026-12-28 — Claude — Moler carbón da azufre de verdad
- El usuario metió carbón en el molino de Create y salió tinte negro: Create trae `milling/coal` con el mismo ingrediente y ganaba siempre. La nuestra se borra y se **sustituye la de Create** (`datapacks/create_overrides/.../milling/coal.json`): azufre (+25 % otro), tinte negro y 10 % de tinte gris. Va en un paquete de datos propio y obligatorio (`compat/CreateDataPack`): puesta en los datos normales del mod seguía ganando la de Create, incluso cargando después.
- La prueba comprueba que solo hay una receta de moler carbón y que da azufre.

## 2026-12-29 — Claude — Caza del Capataz de dos plazas
- Pedido del usuario; eligió que el segundo sea **artillero de misiles**. El primero en subir pilota y dispara los cañones; el segundo va detrás, mira libre, fija y lanza los misiles (cualquier clic). Si el piloto va solo, lo hace todo. Si el piloto se baja, el artillero toma los mandos.
- El salto entre dimensiones lleva a los dos y cada uno recupera su plaza (`remount`, `PendingGunner`). Solo el piloto abre el menú de salto. El choque daña a los dos. Si uno se desconecta en vuelo, se guarda con caída lenta.
- Modelo: segunda cúpula un escalón más alta detrás del piloto; lomo más corto (`CoreFighterModel`, `ship_texture.py`).
- El clic con el que se sube ya no puede soltar un misil. En primera persona no se dibuja al compañero (la nave tampoco se dibuja desde dentro).
- GameTests `ShipGameTests`. Sin probar en el juego con dos personas reales.

## 2026-12-29 — Claude — Envases de combustible, Combustible Improvisado, Horno Eléctrico y huesos
- **Envases** (pedido del usuario): al gastar un Depósito vuelve el `empty_fuel_canister`; las Células de Combustible Cinético y de Plasma dejan `empty_fuel_cell`. Todo pasa por `item/custom/FuelContainers` (`giveEmpties`, y capacidad de líquido lleno/vacío para máquinas y Create). Se rellenan con clic derecho en el inventario (`FuelContainerItem`), en la mesa (1-4 depósitos o 1-2 células por cubo) y en la Refinería. **Un consumo nuevo de combustible debe llamar a `giveEmpties`.**
- **Combustible Improvisado**: carbón + polvo de hueso. 2 + Depósito Vacío = Depósito (sustituye a 2 hierro + 2 carbón + pólvora). También arde en hornos (2400 ticks).
- **Horno Eléctrico** (`machine/ElectricFurnaceBlockEntity`): recetas del horno normal; 160 ticks y 6400 FE por objeto. Hasta 3 Bobinas (110/70/40 ticks) y 3 Aislantes (4800/3200/1920 FE). Da experiencia al vaciarlo a mano.
- **Huesos:** los Lotes sustituyen a los esqueletos del Overworld y ninguno daba huesos. Tirador 0-2, Zombi 25 %. Las lonas y los huesos de esas tablas NO están en `world_structures_gen.py`: si se ejecuta, hay que volver a poner las lonas a mano y pasar `fuel_containers_gen.py`.
- `tools/fuel_containers_gen.py`, `tools/electric_furnace_gen.py`. GameTests `FuelContainerGameTests`. No visto en el juego.

## 2026-12-29 — Claude — Armazón y Luchador de Lote; Enderman con el diseño del End en todos los mundos
- **Armazón** (`corrupted_frame`, hereda de `Skeleton`): 60 % de los esqueletos/strays del Overworld (el 40 % sigue siendo Tirador). 18 de vida; 3 clavos (`NailEntity`, 3 de daño, esquivables) con aviso. Al caer, 35 % de las veces pierde las piernas y sigue con 8 de vida (`die` lo intercepta una sola vez; explosiones y `/kill` no). Suelta 1-3 huesos.
- **Luchador** (`corrupted_brawler`): 25 % de los zombis/husks. Puños (32 de vida, golpe cargado de 10 con 18 ticks de aviso, baja escudos) o escudo (26 de vida, el escudo aguanta 24 de daño de frente; al atacar se abre 14 ticks).
- También en la cacería del Capataz y en el Corral. `CorruptedSkin.wearsScrap()` evita que la adaptación les ponga chatarra encima del modelo.
- Los huesos del Tirador bajan a 25 %. Botín: `tools/lote_loot_gen.py`. Modelos: `lote_gen.py` (Luchadores) y `lote_frame_gen.py` (Armazón y clavo).
- **Enderman:** el modelo del End se usa en todas partes; vida y comportamiento de fuera del End no cambian.
- GameTests `LoteGameTests`. No visto en el juego.

## 2026-12-29 — Claude — Nulita: habilidad con la Z, pasiva sin teletransporte e Impulsor de Nulita
- **Pasiva:** 15 % de que un ataque no haga nada, con sonido y partículas pero sin mover al jugador; +10 % de velocidad con el conjunto.
- **Z (Desfase):** 15 s sin que ningún ataque haga efecto; el golpe teletransporta 3-6 bloques como mucho una vez por segundo, a suelo firme, sin lava ni paredes en medio. 90 s de enfriamiento desde que acaba. Indicador junto a la barra rápida. No protege del vacío, caídas, fuego ni hambre. Morir reinicia el enfriamiento.
- **Impulsor de Nulita** (`blink_thruster`): 6 bloques, 1,5 s, sin batería (el Cargador no lo acepta); el EMP sí lo apaga.
- GameTests `NulliteGameTests`. No visto en el juego.
- `hackedMachineHurtsItsKindForThePlayer` fallaba a veces: el segundo dron podía caer en un chunk vecino inactivo (el servidor de pruebas elige sitio al azar); ahora van los dos en el mismo.
- Un `FakePlayer` conserva los 60 ticks de invulnerabilidad de recién aparecido (no los gasta): en pruebas de daño hay que quitárselos (ver `NulliteGameTests.onPlatform`).

## 2026-12-29 — Claude — Juegos del Capataz (mobs y premios) y botín de los sitios con jefe
- **Mobs:** cada grupo empieza con un Luchador, un Armazón y un Tirador; el resto, sobre todo de esos tres. Última oleada (y emboscada en difícil) con un dron.
- **Premios:** 55 % suministros corrientes; 45 % nada y una burla (en el regalo, un papel en la caja). Fuera módulos, procesadores, gadgets, diamantes y la Guía de Enjambre, que estaba en el regalo contra lo acordado en DISENO.
- **Cofres de jefe:** el Vigía y la Matriarca usaban la tabla genérica (pan, cobre, chatarra). Ahora Araña, Vigía, Matriarca, Fundición y Excavación traen siempre un módulo, materiales de su nivel y casi siempre Procesador; el Centro de Datos, un escalón menos. Solo cambian los cofres que nadie haya abierto.
- Todas esas tablas las escribe `tools/boss_loot_gen.py` (los otros generadores ya no las tocan).

## 2026-12-29 — Claude — Cofres de jefe cerrados hasta que muere
- `rules/BossChests`: los cofres principales de la Araña, el Vigía, la Matriarca, la Fundición y la Excavación no se abren, rompen ni vuelan hasta que cae su jefe (lo dice su consola). El botín sale del cofre mientras tanto, así que tolvas y Create no lo sacan. Vale para mundos ya creados y jefes ya vencidos; sin consola, se abren.
- Los demás cofres de esos sitios (salas de la Instalación, suministros infernales, archivos) siguen abiertos.
- Lámina `build/minerales_actuales.png` con mena, bruto y lingote de los 8 minerales, zinc de Create y hierro; pendiente de que el usuario diga cómo los quiere.

## 2026-12-29 — Claude — Menas al estilo de Minecraft
- Estaño, plomo, titanio, uranio e inercita: texturas nuevas dibujadas a mano (`tools/ores_gen.py`), sin contorno negro, con el borde del mismo color y una forma propia por metal; una capa para piedra y otra para pizarra. Cinetrita: mismo dibujo, en celeste.
- `metals_gen.py` ya no dibuja las menas. Pendiente de lo que diga el usuario: piroxita, nulita, menas en bruto y lingotes.

## 2026-12-29 — Claude — La cinetrita se talla, no se funde
- Es un cristal (lo señaló el usuario): 1 en bruto → 1 Cristal en el Cortapiedras o con el papel de lija de Create. Fuera las recetas de horno y alto horno de la cinetrita en bruto; el polvo sí se cuece (se funde y recristaliza), así que moler sigue duplicando.
- Textura nueva de la Cinetrita en Bruto (`tools/parts_art.py`), elegida por el usuario entre dos. El Cristal se queda como estaba (vio cuatro alternativas y prefirió el actual).

## 2026-12-29 — Claude — Mineral en bruto y lingotes con dibujo propio; menas de piroxita y nulita
- Elegidos uno a uno por el usuario, con el hierro y el zinc al lado (`tools/metal_items_gen.py`): inercita, estaño, plomo, titanio, uranio, piroxita y nulita. En bruto: cada uno con su forma. Lingotes con la forma del de hierro, salvo el titanio (bloque alto) y el uranio (pastilla de combustible).
- Los lingotes con forma vanilla y las pepitas se recolorean al cargar con paletas (`paletted_permutations` en `assets/minecraft/atlases/blocks.json`, `textures/palette/`), sin copiar la textura. Se borra `client/MetalColors` (el teñido de antes) y los `piroxite_ingot.png`/`nullite_ingot.png` que no usaba nadie. `check_models.py` comprueba también las paletas.
- Titanio de lila a blanco azulado: lingote, en bruto, pepita, mena, bloque y polvo. Bloque y polvo de estaño, a crema.
- Menas nuevas: piroxita (grietas de lava) y nulita (esquirlas), en `tools/ores_gen.py`. `armor_t3_gen.py` ya no dibuja menas ni lingotes.

## 2026-12-29 — Claude — La piroxita se parte con frío, no se funde
- El usuario vio que no tenía sentido fundir con un palo un metal del Nether. Fuera sus cuatro recetas de horno y alto horno (en bruto y polvo); ahora Laboratorio Químico con 250 mB de refrigerante por lingote (`MachineRecipes.LAB`). Moler sigue dando 2 polvos y el ácido 3.
- Guía actualizada y prueba nueva `piroxiteNeedsCoolantNotFire`. La nulita tampoco se funde (pedido a continuación): Cámara de Reacción, frecuencia 2 e intensidad 8 (polvo: 2 y 5); prueba `nulliteNeedsReactionChamber`. La descripción de ambos minerales dice cómo se procesan.
- El Lingote de uranio pasa a llamarse **Pastilla de Uranio** (usuario), como su dibujo; el id `uranium_ingot` no cambia.

## 2026-12-29 — Claude — Pila de Uranio y reloj sin línea de batería
- El Reloj de Navegación nunca gastó batería, pero su descripción enseñaba "Batería: 100 %": quitada (`WristMapItem`).
- **Pila de Uranio** (`uranium_cell`: 2 Pastillas de Uranio + 4 plomo + 2 titanio + transductor). En la mesa con el Visor, el Bioescáner o el Propulsor Acuático (`GearRecipes.UraniumCell`), el gadget queda lleno y no se gasta más (NBT `UraniumCell`, `GadgetItem.drain`/`acceptsUraniumCell`). Una por gadget; ni jetpack ni impulsor. No irradia. Paso de guía y prueba `uraniumCellNeverRunsOut`.

## 2026-12-29 — Claude — Combate bajo el agua y Arpón Neumático
- **El agua frena las balas** (`rules/WaterBallistics`): cuenta el agua que cruza el disparo. Balas: daño completo hasta 6 bloques, se paran a los 16; perdigones 2 y 5; cinéticas, el doble; Rifle de Riel 20 y 120; cañón del Caza y tiros cargados de las máquinas 10 y 28. Vale para armas largas, pistola, riel, Caza y enemigos (`CoreShots`). Deja burbujas y sin fogonazo.
- **Lanzallamas**: bajo el agua no enciende ni gasta. **Arco Voltaico**: donde el rayo toca el agua descarga a todo lo que haya dentro a 8 bloques (80 %) y a quien dispara (40 %); a otros jugadores solo con el fuego amigo activado.
- Descartado por el usuario: motosierra y taladro ahogados. No se tocan granadas, cohetes, Lanza Térmica ni Cañón de Impulso.
- **Arpón Neumático** (`harpoon_gun`, `HarpoonGunItem`, `HarpoonEntity`): un virote, 20 de daño en el agua y 12 fuera; daño completo a máquinas; el virote cae tras dar y se recoge. Diseño A elegido por el usuario, sin cable (por eso sin el carrete del dibujo). Animación propia (`HarpoonGunFp`), sin módulos. El proyectil usa la misma pieza 3D (`HarpoonRenderer`).
- Paso de guía "Bajo el agua" y pruebas `WaterGameTests` (tanques de agua en el aire).

## 2026-12-29 — Claude — La Draga, parte 1: el jefe
- Jefe acuático **opcional** (sin nodo del Capataz), elegido por el usuario: calamar-submarino, pelea directa. Por ahora solo con huevo de aparición, **dentro del agua**; faltan el Astillero (parte 2) y los premios de verdad (parte 3). El botín actual es provisional.
- `entity/boss/DredgerEntity` (sobre `NetherBossEntity`): 850 de vida. Barrido 16 (daña lo que toca el brazo; se esquiva subiendo o bajando), agarre (te lleva a la boca: 18; se suelta con 12 de daño al brazo), remolino 6 cada medio segundo en la boca, chatarra 14 (3 trozos, 5 enfadada) y mordisco 22.
- **Brazos con vida propia** (45 cada uno): cortar uno le quita 50 de vida y la aturde 2,5 s (daño ×1,5). Con menos brazos va más rápido; sin brazos solo muerde, aspira y lanza chatarra. Los cortes se guardan.
- Zonas de golpe con `DredgerPart` (multiparte de Forge, 4 por brazo + boca y popa). `DredgerPose` calcula las poses en cliente y servidor. El Rifle de Riel, la Lanza Térmica y las balas cinéticas también cortan brazos.
- El tirón del remolino y del agarre lo aplica cada cliente a su jugador; el daño lo decide el servidor.
- Arte: `tools/dredger_rig.py`, `dredger_gen.py`, `preview_dredger.py`. Pruebas: `DredgerGameTests` (0,05 ms por tick).

## 2026-12-29 — Claude — El mapa puede buscar otra estructura
- Botón **Otra** junto a «Buscar» en el Reloj de Navegación: da la siguiente más cercana, sin repetir las ya enseñadas ni aquella en la que está el jugador (`MapEvents.locate(p, key, other)`; lo enseñado va en sus datos persistentes y se olvida al cambiar de tipo, alejarse 256 bloques o acabarse). Búsqueda propia con tope de 1 s porque la de Minecraft no puede excluir.
- Clic izquierdo en una estructura del mapa: pasa a ser el objetivo. El resultado de la búsqueda se lee ahora dentro del mapa (antes el aviso quedaba tapado).
- Prueba `MapGameTests.otherStructureIsNeverTheSame`.

## 2026-12-29 — Claude — El titanio va después del Nether
- Objeto nuevo **Óptica Térmica** (`thermal_optic`, arte en `tools/thermal_optic_gen.py`): solo la suelta el Centinela de Ceniza (50 % a manos de un jugador). Con el Ensamblador Industrial ya se puede fabricar.
- **Ensamblador Industrial**: 4 Ópticas + placa + 2 mecanismos + Ensamblador de Armas + procesador (antes 4 titanio y un pistón).
- **Cámara de Reacción**: sin receta de mesa; solo en el Ensamblador Industrial (1 Óptica, 400 FE/t para que baste un generador de gasolina).
- **Satélite**: 3 placas de inercita en vez de titanio. **Reloj de Navegación**: placa de inercita en vez de titanio (se puede usar el mapa antes del Nether).
- Guía reordenada: Guardianes (procesador, Ensamblador de Armas, jefes) → Nether → Arsenal (industrial, titanio, tier 3, caza) → End.
- Prueba `MachineGameTests.titaniumComesAfterTheNether`: comprueba que no haya círculos.

## 2026-12-29 — Claude — La Draga: más difícil y con premios de verdad
- El usuario la encontró "bastante fácil". Causa: cortar brazos seguidos la dejaba aturdida casi sin parar y le quitaba mucha vida.
- **Pelea** (`DredgerEntity`): vida 1000 (antes 850), brazos 75 (45), cada corte le quita 40 (50) y la aturde 1,5 s (2,5), con 6 s mínimos entre aturdimientos (`STUN_REST`); un corte sin aturdir solo interrumpe el ataque de ese brazo. Ataca antes (pausa de 26 ticks, antes 36) y nada más rápido. Daños: barrido 20, mordisco 27, aplastar 24, remolino 8, chatarra 17.
- **Enfadada** (bajo la mitad): encadena dos barridos con brazos distintos y lanza chatarra en pleno remolino, que además sale cada 3 ataques. Todo conserva su aviso.
- **Botín**: por jugador que luchó, 1 Tanque de Oxígeno y 1 Cargador Doble; además procesadores, servos, mecanismos, placas de inercita, diamantes, 16 virotes, chatarra, hierro y cobre. Experiencia 800.
- **Tanque de Oxígeno** (`gear/OxygenTankItem`, espalda, necesita exo): 5 min de aire (`LivingBreatheEvent`); se llena solo fuera del agua en 30 s. Modelo propio (`OxygenTankModel`, generado por `tools/oxygen_tank_gen.py`, junto con el del inventario).
- **Cargador Doble** (`twin_bolt`, primer módulo del arpón): segundo tubo con su virote, visible en primera persona y en el inventario.
- **Arreglo**: con más de 32 módulos los bits se repetían y un arma podía contar módulos de otra (la Caja de Munición Grande de la minigun valía también como cañón de rifle). `WeaponModule.has` comprueba ahora la familia; prueba `modulesDoNotLeakBetweenFamilies`.
- `weapons_gen.py --solo=<modelo>` genera un único modelo sin tocar los demás.
- Pruebas: `dredgerIsNotStunLocked`, `oxygenTankAndTwinBolt` y premio comprobado en la de su muerte.

## 2026-12-29 — Claude — El arpón arrastra (en vez del Cargador Doble) y el tanque lleva boquilla
- Pedido del usuario: nada de doble virote; la mejora del arpón debe atraer a los mobs. `twin_bolt` se sustituye por **Carrete de Arrastre** (`harpoon_reel`), también premio de la Draga.
- El virote lleva cable (40 bloques). Si da a alguien que se pueda mover, lo trae hasta 2,6 bloques de quien dispara y se suelta; también si muere, a los 4 s o al cambiar de arma. No arrastra jefes ni máquinas ancladas (resistencia al empuje 1). A jugadores, solo si el fuego amigo está activado. Sin el módulo, el arpón sigue sin cable.
- Cable visible para todos (`HarpoonRenderer`) y tambor que gira al soltar y recoger en primera persona.
- **Tanque de Oxígeno**: boquilla con válvula amarilla y dos mangueras en la cabeza (se oculta con el Filtro de Ceniza, que ya tapa la boca) y burbujas al respirar bajo el agua.
- Prueba `WaterGameTests.harpoonReelDragsTheTarget`.

## 2026-12-30 — Claude — La Draga, jefe obligatorio: más grande, más dura y con su Astillero Sumergido
- Pedido del usuario: más grande, la más difícil del Overworld, que guarde un nodo; tanque y pieza del arpón fabricables. Premio elegido: Garra (pendiente) + Casco Presurizado.
- **Tamaño**: `DredgerPose.SCALE` (1,5) manda sobre dibujo, zonas de golpe y alcances. **Aguante**: `NetherBossEntity.baseToughness()` (1,75 en la Draga) divide el daño, porque Minecraft no deja pasar de 1.024 de vida. Brazos 85, daños +30 %, tres barridos seguidos con menos de un cuarto de vida.
- **Nodo** `node_shipyard` (9 en total): `ShipyardStructure`/`ShipyardPiece`. La copia principal cabe en cualquier chunk (en tierra excava un dique inundado); las normales piden mar. En mundos ya empezados solo sale si ese terreno no estaba generado; si lo estaba, el nodo cuenta como perdido y la Draga se busca en las copias normales.
- **Casco Presurizado** (`tools/pressure_hull_gen.py`): sustituye al vidrio en la receta del Caza. El Caza se sumerge (1,1 bloques/tick) y sus dos asientos tienen aire (`FighterCabin`), también los ya fabricados.
- Pruebas: `shipyardNodeGeneratesAndFalls`, `fighterCabinHasAirUnderwater`; 189/189. `check_recipes`: 404, 0 sin explicar.

## 2026-12-30 — Claude — Garra de la Draga
- Diseño elegido por el usuario: **A, guantelete** (el brazo del jefe puesto en el antebrazo). `DredgerClawItem`, sin receta: una por jugador que luchó, junto al Casco Presurizado.
- **Clic izquierdo**: 18 de daño, 1 golpe/s. **Clic derecho**: agarra al mob de delante (4,5 bloques) hasta 10 s; lo que llegue de frente se lo lleva él, no puede atacar y pierde 2 de vida por segundo; quien la lleva va más lento. Otro clic (o golpear al agarrado) lo lanza: 16 de daño a él y a quien pille, 8 si solo da contra una pared. Espera de 3 s.
- No agarra jefes, máquinas ancladas, jugadores, mascotas domadas ni nada de más de 2 bloques de ancho. Lo suelta al cambiar de arma, morir o alejarse. Todo el estado va en el objeto y lo decide el servidor; el bloqueo de ataque del agarrado es una hora que caduca sola.
- Modelo `tools/dredger_claw_gen.py` (material nuevo `crane` en `gunkit`); primera persona `DredgerClawFp` con los dedos móviles (`FpDraw.geared`: guantelete de varias piezas).
- Prueba `dredgerClawGrabsShieldsAndThrows`.
- La prueba `shipyardNodeGeneratesAndFalls` solo pasaba en un mundo de pruebas nuevo (`run/world` se guarda y la consola quedaba vencida): ahora restaura el sitio antes de comprobarlo.

## 2026-12-30 — Claude — Los 5 tiers de armas
- Tabla del usuario (roles, enemigos, radio letal, dónde se consigue) con sus ajustes en `docs/DISENO.md`, junto a las armas nuevas aprobadas para los tiers 3, 4 y 5.
- `WeaponTiers`: única lista de tiers; la usan la descripción (bajo el nombre, con color) y la pestaña creativa. Pistola al tier 2, Lanza Térmica al 3, Garra de la Draga como arma única.
- Rifle de Riel 32 → 55 de daño (pegaba menos por disparo que el Francotirador, de tier 2).

## 2026-12-30 — Claude — Escopeta de Gravedad (tier 3)
- Diseño elegido por el usuario: **A, Yugo** (aro macizo de inercita delante del cañón; retrocede con el disparo y la mano izquierda lo devuelve). `GravityShotgunItem`.
- Anillo en cono de 22° y 18 bloques, 24 de daño (la mitad al final del alcance), hasta 15 enemigos. A los de tierra los deja a media velocidad 3 s; a los que vuelan los tira al suelo (Lastre de Inercia) y se llevan 14 más al estrellarse. Jefe volador: baja medio segundo y no otra vez hasta 6 s después. Jugadores solo con fuego amigo.
- Munición propia: **Cartucho de Inercita** (papel + pólvora + polvo de inercita → 2; en el Fabricador de Munición, 2+2+2 → 6). Cinco en el arma, uno a uno. Receta en el Ensamblador sin cinetrita ni procesador: 10 placas y 6 lingotes de inercita, 2 mecanismos, cañón reforzado y 4 de titanio.
- Efecto propio: anillo de aire deformado que se abre (`GravityRingParticle`, paquete `GRAVITY`), visible para todos; sonido propio `guns/gravity`. Sin módulos por ahora.
- Prueba `gravityShotgunSlamsFlyers`.

## 2026-12-30 — Claude — Rifle de Antimateria (tier 4)
- Diseño elegido por el usuario: **A, Trampa** (la antimateria se ve blanca, flotando entre dos imanes de cobre). `AntimatterRifleItem`. Decisión suya: hacerlo ya, **solo en creativo**; la receta (arma y munición) se pone con su dimensión.
- Un solo tiro de 240 de daño a 200 bloques, unos 3 s entre tiros contando la recarga. Tipo de daño `antimatter`: ignora armadura y encantamientos de protección. No ignora el aguante de los jefes (no es armadura). Se aniquila en lo primero que toca: ni atraviesa ni rompe bloques.
- Munición: **Ampolla de Antimateria**. Mira integrada, retroceso que empuja al tirador, estela y fogonazo blancos (`AntimatterParticle`, paquete `ANTIMATTER`), sonidos `guns/antimatter` y `guns/annihilation`. Sin módulos por ahora.
- Prueba `antimatterIgnoresArmor`. `check_recipes.py` ignora el arma y la ampolla mientras no tengan receta.

## 2026-12-30 — Claude — Titanio en el Cañón de Impulso y el Arco Voltaico
- Se podían fabricar antes del Nether, a diferencia del resto del tier 3. Ahora piden 4 de titanio (aprobado por el usuario). Como las recetas ya llenaban los 6 huecos, sustituye a 2 placas de inercita en el Cañón y a 2 servos en el Arco.
- Prueba `tier3WeaponsNeedNetherMetal`.

## 2026-12-30 — Claude — Estela torcida al disparar y retroceso de los rifles de precisión
- El usuario vio una línea en diagonal al disparar y demasiado retroceso en el francotirador. La cámara salta con el retroceso antes de que llegue el efecto del servidor, y la estela salía del cañón ya levantado hacia el punto apuntado antes. Ahora `ClientWeaponEffects.markShot()` guarda la boca del cañón justo antes del retroceso y la estela sale de ahí (todas las armas).
- Con la mira telescópica puesta solo se dibuja el tramo lejano de la estela y no hay fogonazo pegado al ojo.
- Retroceso de cámara: Francotirador 8° → 5°, Rifle de Antimateria 13° → 7°; con la mira telescópica, además, al 45 % (también el Rifle de Riel y los rifles con Mira Telescópica). El empujón hacia atrás del de antimateria, a menos de la mitad.
- Sin prueba automática (es dibujo del cliente): lo tiene que confirmar el usuario.

## 2026-12-30 — Claude — Emisor de Vacío (tier 4)
- Diseño elegido por el usuario: **A, Plato** (reflector con el cristal de nulita delante) y **las dos formas** de usarlo: clic izquierdo, burbuja alrededor; clic derecho, donde miras (24 bloques). Solo en creativo hasta su dimensión, como el Rifle de Antimateria.
- Burbuja de 5 bloques de radio durante 8 s; 15 s de espera; una por jugador. Munición: **Cápsula de Nulita** (3 usos). No hace daño.
- Flechas y objetos lanzados se quedan clavados en el aire y desaparecen con ella; cohetes, granadas y bolas de fuego se deshacen al entrar; las balas de las máquinas (`CoreShots`) se paran en la piel. Lo que disparan los jugadores pasa.
- Los enemigos flotan 5 s sin poder atacar y caen; la misma burbuja no los levanta otra vez. Ni jefes, ni máquinas ancladas, ni animales. Los rayos y golpes de los jefes no se paran: solo proyectiles.
- Prueba `voidBubbleStopsShots`. Material `nullite` nuevo en `gunkit.py`.

## 2026-12-31 — Claude — El Supresor: modelo y combate (partes 1 y 2)
- Jefe nuevo, el último Warden (plan completo en `PLAN_SUPRESOR.md`). Modelo según la lámina definitiva del usuario, con lo que pidió encima: escudo en el pecho, más alto y una venda ensangrentada en lugar de ojos.
- **Escudo**: con él solo recibe el 12 % del daño. Cuatro anclas (`ContainmentAnchorEntity`); clic derecho gira el volante de la que late (3 vueltas), y con 3 desviadas a tiempo (40 s en solitario, 30 s en grupo; un cuarto menos en furia) la coraza se abre. Queda expuesto 12 s (9 en furia) recibiendo ×1,5 y luego vuelve a cerrarse.
- **Ataques**: taladro (rompe la guardia del escudo de mano), zarpazo, Pulso de Eco (se esquiva desde más alto o saltándolo) y embestida. Bajo el 50 %: más rápido, encadena embestida y pulso, y rugido sónico que atraviesa paredes y armadura.
- Aguante 2 sobre 1000 de vida (más por cada jugador). **Todavía sin botín, sin mina y sin forma de encontrarlo**: solo con el huevo, que coloca las anclas a su alrededor. Falta la grúa (parte 3).
- Pruebas `suppressorShieldFallsWithThreeAnchors` y `suppressorAttacksHitWhoTheyShould`. Lo visual (animaciones, humo, brillo) lo tiene que confirmar el usuario.

## 2026-12-31 — Claude — El Supresor: Mina de Contención y grúa (parte 3)
- **Mina** (`containment_mine`, una por mundo, a unos 2000-3900 bloques del centro): compuerta enterrada, pozo con escalera, vestíbulo con las cuatro celdas vacías de los otros Warden, y la cámara de la lámina del usuario (plataforma central, anclas en las esquinas, andenes, pasarela alta, túnel de servicio). Forro de pizarra profunda reforzada. En la superficie no se ve nada; la pista llega con la parte 4. De momento, `/locate structure tecnocinetico:containment_mine`.
- **Compuerta**: desde fuera la abre quien lleve un objeto de la etiqueta `containment_keys` (el Módulo de Contención, parte 4; aún vacía) o en creativo; desde dentro, cualquiera. **La consola despierta al jefe sin módulo**: decidir en la parte 4 si también lo pide.
- **Grúa**: palanca en tres andenes. La carga (mineral de inercita) aturde al jefe 6 s, le quita 120 y le deja la coraza entreabierta (recibe el 50 % en vez del 12 %); mientras tanto se para el reloj de las anclas. A los jugadores que pille debajo les hace 24. Antes de la furia vuelve a subir sola a los 15 s; en furia hay que tirar otra vez de la palanca.
- **Conductos** en el suelo: rojos, latiendo el del ancla activa y celestes los desviados. **Pasarela**: si subes, embiste la pared y tira ese tramo (o ruge, en furia).
- **Muerte**: el Capataz arrastra el cuerpo por el túnel y la reja se cierra. Vuelve a los **3 días de juego** (1 h); la arena se repara al despertarlo.
- Dos cofres en el vestíbulo, cerrados hasta que caiga (solo se llenan una vez). El botín propio del jefe sigue pendiente (parte 5).
- Pruebas `mineCraneStunsTheSuppressor`, `mineFuryCatwalkAndDeath`, `mineHatchNeedsTheModule`. Las pruebas encontraron que las vigas de metal no sujetan escaleras: el pozo salía cortado.

## 2026-12-31 — Claude — Araña de Asedio rediseñada: la Viuda
- Modelo nuevo desde cero (`tools/siege_rig.py`, `siege_gen.py`, `preview_siege.py`): patas finas muy arqueadas, abdomen grande con el reloj de arena, ocho ojos, colmillos y un cañón a cada lado de la cabeza (seis patas y dos cañones: ocho extremidades). Atlas propio con luces roja, amarilla (carga) y al rojo blanco (furia, con las juntas de las patas encendidas).
- Mismos ataques, daños y puntos débiles, pero ahora se ven venir: se encabrita antes del pisotón, levanta el abdomen y el haz de arrastre sale de las hileras, los dos cañones disparan por turnos y las líneas del disparo cargado se cruzan donde va a pegar, los misiles salen del lanzador. La luz de una rodilla rota se apaga. Al morir encoge las patas. Las posturas entran y salen poco a poco.
- Al andar, las patas ahora avanzan mientras están en el aire (antes las del lado derecho iban al revés).
- Las rodillas están más altas (3,8 bloques): la caja de golpe pasa de 3,4 a 3,95 de alto para que se les pueda disparar. `siege_gen.py` comprueba que las rodillas del servidor y del modelo coincidan.
- Retirados el rig y las texturas anteriores; huevo de aparición en negro y rojo.
- Prueba `nullitePassiveDoesNotMove` corregida: el casco se rompía a mitad de los 600 golpes y a veces fallaba por azar.
- Verificado con vistas previas, compilación y GameTests. Pendiente: que el usuario la pruebe en el juego; después, Vigía y Matriarca.

## 2026-12-31 — Claude — Araña de Asedio: patas con vida y cojera
- Pedido del usuario: que las patas no se rompan al primer impacto y que perderlas le afecte al moverse.
- Cada pata tiene 60 de vida (`LEG_HEALTH`) y un golpe le quita como mucho 25 (`LEG_MAX_HIT`): ningún arma la parte de un tiro. La luz de la rodilla parpadea a media vida. Al romperse, la canilla cae hecha pedazos y queda el muñón (`stump{i}`). Se guarda con el mundo.
- Velocidad según las patas rotas (0 a 6): 100, 90, 75, 55, 35, 18 y 0 %. También se hunde y se ladea hacia el lado que perdió más patas. Con menos de tres no puede hacer el pisotón.
- Sin patas: no anda ni gira, y los cañones solo cubren 60° a cada lado del frente (la espalda queda libre); a cambio usa misiles y haz de arrastre en cualquier fase.
- Romper otra pata mientras está tumbada ya no alarga la caída.
- GameTest de la arena ampliado: golpes por pata, velocidad decreciente, quieta sin patas y guardado.

## 2026-12-31 — Claude — Maniquí de Práctica (solo creativo)
- Pedido del usuario: un enemigo de práctica inmortal, como un soporte para armaduras, que cuente como jugador para que los jefes no desaparezcan y que sirva para ver el daño.
- Los enemigos y los jefes lo atacan como a un jugador, y mientras esté cerca no se reinician; también cuenta para la vida de los jefes que crecen con el número de jugadores (dos maniquíes = dos jugadores).
- Encima muestra el último golpe (con y sin armadura), DPS, total, golpes, quién le pegó y sus efectos. Tras 5 s sin golpes, el siguiente empieza una cuenta nueva.
- Clic derecho en creativo: ponerle armadura, quitarle la pieza a la que apuntas o reiniciar la cuenta; agachado y con la mano vacía, retirarlo.
- De paso: un jugador en creativo cerca de una torreta, dron, avispa o colmena ya no tapa al de supervivencia que está más lejos.
- Limitación: el Dragón Corrompido despierta con el maniquí, pero sus ataques siguen buscando jugadores de verdad.
- GameTests nuevos: mide y aguanta un golpe de un millón sin moverse; 12 enemigos (todos los jefes menos el Dragón) lo eligen como objetivo.
- Los jefes del Nether y la Draga ya no siguen apuntando al cadáver de un jugador si hay otro vivo cerca (prueba `dredgerWhirlScrapAndBite` ajustada).
- `nightPatrols` falló una vez de tres (6 drones con tope de 5) sin causa confirmada: la cuenta incluye ahora drones por encima del límite de altura y, si se repite, el mensaje dice dónde estaban.

## 2026-12-31 — Claude — El Bioescáner muestra todo el estado, también de los compañeros

- Sobre cada criatura a 20 bloques: vida, actitud (te ataca, atacando, hostil, neutral, pacífico, tuyo, domesticado, hackeado) e iconos de sus efectos.
- Al apuntar a una: ficha a la izquierda con nombre, vida, actitud (y a quién ataca), armadura, golpe, si es cría, duerme, arde o está congelada, y cada efecto con nivel y tiempo.
- Compañeros (otros jugadores): lo mismo más el hambre. Tecla **K** para verlos o no; se guarda en el equipo (`ScanPartners`), encendido al principio. Apagado, el servidor no manda nada de ellos. Los invisibles no se leen.
- `gear/BioScan` (servidor, cada 10 ticks, 24 criaturas como mucho) → `BioScanPacket` → `client/BioScanClient`. Tecla: `BioPartnersPacket`.
- Al usuario le gustó; pidió subir la ficha de la izquierda (tapaba el escudo): eligió la opción C, que empieza al 12 % de la altura de la pantalla. Lo de encima de la cabeza se queda a 0,55 bloques.
- GameTests: `bioScannerReadsMoodAndEffects`, `bioScannerPartnerToggle`.

## 2026-12-31 — Claude — Vigía de la Red rediseñado: El Ojo

- El usuario eligió El Ojo entre tres propuestas (también El Cóndor y El Repetidor). Modelo nuevo de 243 cubos, casi 6 bloques de ancho (antes 4), con párpados que se cierran, anillo de cuchillas que gira, radar y cables colgando.
- Fallo corregido: volando no giraba el cuerpo y miraba siempre al mismo lado. Ahora mira a su objetivo.
- Para que se pueda llegar a la espalda: tras el pulso EMP se queda 2,5 s quieto con el ojo cerrado.
- Condensadores con vida propia (60, mínimo tres golpes; parpadean a la mitad; antes 24). Al romper uno el anillo se para y cae al suelo 5 s (recibe +50 % de daño); después vuela más bajo, más lento y vencido hacia ese lado. Sin los dos no puede lanzar el pulso.
- El anillo hace 8 de daño y empuja a quien vuele pegado a él. Dispara desde sus dos cañones, por turnos.
- Vida, armadura, daño de los ataques y botín no cambian. El modelo de la Matriarca se separó del suyo sin cambios.
- GameTests: `watcherFacesAndFalls` nuevo; ampliados los de condensadores y de ataques.
- Caza del Núcleo: al saltar de dimensión podía aparecer dentro de la roca si su hueco quedaba entre dos chunks y el vecino no estaba cargado (se tomaba por vacío). Ahora carga todos los que ocupa (`ShipJump.free`).

## 2026-12-31 — Claude — Vigía de la Red más agresivo

- Pedido por el usuario tras probar el diseño ("ya se ve bien").
- Ataque nuevo, **picado**: marca un círculo en el suelo, baja en línea recta con el anillo (20/22/24 de daño según la fase, una vez por pasada), pasa de largo y vuelve a subir. Sale dos veces por ciclo: ráfaga, picado, bombardeo, barrido, picado, EMP.
- Pausa entre ataques 1 / 0,7 / 0,4 s según la fase (antes 2,1 / 1,7 / 1,3); avisos algo más cortos; ráfagas de 4 / 5 / 6 disparos (antes 3 / 3 / 4) y más seguidas.
- Vuela a unos 9 bloques (antes 12), más rápido y rodeando al jugador; tras caer ataca antes. No cambian vida, daño de los otros ataques ni la pausa con el ojo cerrado.
- GameTest nuevo: `watcherDives`.

## 2026-12-31 — Claude — Matriarca del Enjambre rediseñada: La Nodriza

- El usuario descartó una primera ronda de insectos (Reina, Mantis, Incubadora) y eligió La Nodriza entre Rata, Hidra y Nodriza.
- Modelo nuevo de 184 cubos, unos 6 bloques de ancho y de alto: anda sobre los puños, echa el cuerpo atrás antes de embestir, levanta los dos brazos y golpea el suelo (las tres zonas de siempre), y cae de rodillas al morir.
- Seis cápsulas en la espalda, tantas como crías puede tener: cada cría fuera deja una vacía. Sueltan vapor antes de cada oleada y las crías salen por detrás.
- Caja de golpes 3,8×5 (antes 2,6 de alto). Vida, daño, tiempos y botín no cambian.
- Quitados el modelo viejo y sus generadores (`OverworldGuardianModel/Renderer`, `guardian_model.java.template`, `overworld_guardians_gen.py`, que además reescribía textos viejos).

## 2026-12-31 — Claude — Matriarca: el secuestro

- Mecánica elegida por el usuario. Uno de cada cuatro ataques: abre los brazos, marca un círculo y se lanza. A quien toca lo encierra en la incubadora del pecho hasta 8 s: 6 de daño al entrar, 4/5/6 por segundo según la fase, y ella recupera 10 de vida por segundo.
- Se sale rompiendo la reja (60 de vida, como mucho 12 por golpe): cuentan los golpes de dentro y los que le den por delante desde fuera. Con alguien dentro sigue peleando con los demás.
- Al romperla suelta al jugador, cae aturdida 4 s (recibe +50 % de daño) y pasa 30 s con la reja rota sin poder agarrar.
- Agacharse no saca; desconectarse, teletransportarse, morir o parar el servidor sí, sin perder al jefe.
- GameTest nuevo: `matriarchGrabs`. Orden de ataques: embestida, golpe, secuestro, golpe.

## 2026-12-31 — Claude — Armadura de Nulita rediseñada ("Desfase")
- El usuario pidió remodelar la armadura del End. Eligió la propuesta A (placas de cristal flotantes sobre traje negro) y descartó tres variantes más recargadas.
- `tools/nullite_armor_gen.py` (nuevo) sustituye al diseño de `armor3d_gen.py`: 80 cubos; la espinillera va con la bota y la cintura con el pantalón.
- `Armor3DModels` admite cubos girados, luces que brillan a oscuras y piezas de espalda que se esconden con mochila. Los demás sets no cambian.
- Sin cambios en estadísticas, habilidad ni receta. Sin ver en el juego.

## 2026-12-31 — Claude — Armadura de Piroxita rediseñada ("Basalto")
- El usuario eligió el basalto con grietas encendidas, sin los cuernos de la propuesta. `tools/piroxite_armor_gen.py` (nuevo) sustituye al diseño de `armor3d_gen.py`; lo común con la de Nulita está en `tools/plate_armor.py`.
- Brillan a oscuras los ojos, la rejilla, las juntas y las grietas; los respiraderos de la espalda se esconden con mochila. Estadísticas y receta sin cambios. Sin ver en el juego.

## 2026-12-31 — Claude — Armadura de Piroxita Abisal rediseñada ("Horno abierto")
- Antes casi no se distinguía de la normal. El usuario eligió la evolución con horno en el pecho. `tools/refined_piroxite_armor_gen.py` (nuevo) parte de la geometría de la normal y le suma 31 piezas; se retira `nether_refined_armor_source.json`.
- Estadísticas, calor y receta sin cambios. Sin ver en el juego.

## 2027-01-01 — Claude — Traje antirradiación rediseñado
- El usuario lo quería sencillo pero no tanto: eligió el clásico mejorado (visor grande, dos filtros, dosímetro, símbolo de radiación, bandas reflectantes, goma en manos y pies) sin las bombonas. `tools/hazmat_armor_gen.py` (nuevo) sustituye al diseño de `armor3d_gen.py`.
- `tools/plate_armor.py` admite piezas colgadas de otra pieza y su vista previa ya gira los iconos como el juego. Protección y receta sin cambios. Sin ver en el juego.

## 2027-01-01 — Claude — Armadura del Capataz: tier 5, Toma de control y diseño nuevo
- El usuario pidió rehacerla ("suena importante pero solo es una armadura con titanio"). Pasa a tier 5 y se quitan sus 4 recetas del Ensamblador y su paso de la guía: solo creativo hasta que exista su dimensión.
- Protección 5/10/8/5 y dureza 4,5 por pieza (la mayor del mod); escudo de 10 corazones (antes 4), que desaparece al quitársela; cada golpe quita como mucho un tercio de la vida.
- Tregua con máquinas y Lote; golpear a uno, o a un jefe de la IA, la rompe hasta pasar 30 s sin golpearlos. Los jefes no la respetan.
- Z, Toma de control: 8 enemigos, 20 bloques, 20 s, 90 s de enfriamiento; si no hay a quién controlar no se gasta. Los controlados se apagan sin botín ni experiencia. Los Lote controlados ya pueden herir a otros Lote (golpe cargado y clavos).
- Diseño elegido tras varias rondas: ver DISENO. `tools/core_armor_gen.py` (nuevo) sustituye al de `armor3d_gen.py`; `plate_armor.py` admite en los objetos cuartos de vuelta también en el eje Y.
- GameTests nuevos: `foremanTakesControlOfEight`, `foremanControlIsNotPhase`, `foremanTruceUntilYouHit`, `foremanShieldAndHitCap`. Sin ver en el juego.

## 2027-01-01 — Claude — Rifle de Singularidad (tier 4, solo creativo)
- Diseño elegido entre tres: B, Acelerador (esfera en una cámara abierta y cañón de anillos). El usuario eligió que se abra al chocar o con otro clic.
- Arrastra 2,5 s a enemigos y proyectiles en 10 bloques e implosiona (160 de daño en el centro). No afecta a jefes, jugadores, mascotas, máquinas controladas ni animales pacíficos; no atraviesa paredes ni rompe bloques. Munición: Esfera de Singularidad.
- Cada enemigo va a un hueco propio alrededor del centro: todos en el mismo punto se asfixiarían entre ellos. Un proyectil arrastrado ya no hiere a nadie.
- Error encontrado por la prueba: `Level.isLoaded(pos)` también es falso por encima de la altura máxima; para saber si hay chunk, `hasChunk`.
- Se hace antes que el botín del Supresor: falta la receta. GameTests nuevos: `singularityPullsAndImplodes`, `singularityOpensOnSecondClick` (212 en total). Sin ver en el juego.

## 2027-01-01 — Claude — Emisor y Rifle de Singularidad: rectos en la mano, y el Emisor ya apunta
- El usuario los vio muy inclinados: el giro en la cadera baja de 8° y 13° a 3°.
- Emisor de Vacío: el clic derecho ahora apunta (pose nueva por encima del plato, con punto de mira y algo de zoom). Disparar sin apuntar abre la burbuja alrededor; apuntando, donde se mira.

## 2027-01-01 — Claude — Lanzamisiles Pesado y Misil Nuclear (tier 5, solo creativo)
- El usuario eligió el diseño C (Silo portátil) y que el misil se marque y caiga del cielo. Cifras y reglas en DISENO.
- Primera arma de tier 5 y única con cráter. El cráter pasa por los eventos de explosión de Forge, así que los cofres de jefe y las protecciones de otros mods cuentan; no suelta bloques.
- La carga del Rifle de Riel pasa a ser genérica en `LongGunItem`. Dejar de cargar ahora avisa al servidor (quita la marca).
- Sonidos nuevos hechos con `sound_gen.py`: sirena, lanzamiento, caída y explosión.
- GameTest nuevo: `nuclearMissileStrikes` (213 en total). Sin ver en el juego.

## 2027-01-01 — Claude — Misil Nuclear más fuerte, ojiva solo si está cargado y mods de rendimiento
- El usuario lo lanzó contra una Araña de Asedio y apenas le bajó: el tope por jefe (12 %) se recortaba además con su armadura. Ahora 40 %, ignora la armadura, y 600 de daño en el centro.
- Radiación V (niveles IV y V nuevos en `RadiationEffect`), mareo y descomposición, en la onda y en la zona. El Lanzamisiles ya no dispara vacío en creativo.
- Rendimiento: Embeddium 0.3.31, ImmediatelyFast 1.5.7, ModernFix 5.29.2 y FerriteCore 6.0.1 (Modrinth, SHA-512 comprobado) **solo en la instancia de pruebas**; al modpack cuando el usuario confirme que todo se ve igual. Descartados por estética o riesgo: Flerovium, Radium, Canary. Entity Culling y Noisium, para otra ronda.

## 2027-01-01 — Claude — Mods de rendimiento en el modpack
- Pasados al modpack a petición del usuario Embeddium, ImmediatelyFast, ModernFix y FerriteCore (LEEME actualizado). El registro de la instancia de pruebas muestra que aún no se había abierto con ellos: la prueba del usuario fue con `runClient`, que no los lleva. **Falta confirmar en el juego** que arranca y se ve igual.

## 2027-01-01 — Claude — Los Warden normales ya no aparecen
- Pedido del usuario. No salen de los chillones de sculk ni de generadores, y los de mundos guardados desaparecen al cargar. Huevo y /summon siguen funcionando, como con los demás mobs sustituidos.
- El usuario probó los mods de rendimiento en la instancia: arranca y todo se ve bien.
- GameTest nuevo: `wardensAreExtinct` (214 en total).

## 2027-01-01 — Claude — Patrulla del Lote en las ciudades antiguas
- Idea propuesta y aprobada por el usuario: al aviso máximo de un chillador acude una patrulla del Lote en vez del Warden. La primera vez el Capataz suelta una frase que apunta al Supresor ("a casi todos").
- Límites para que no sea una granja: una viva a la vez, 3 minutos de espera y los avisos vuelven a cero. Nadie en creativo la provoca.
- GameTest nuevo: `shriekerCallsLotePatrol` (215 en total). Sin ver en el juego.

## 2027-01-01 — Claude — Armadura de Combate Mk I rediseñada
- Opción A, "Infantería", elegida por el usuario entre tres. Solo cambia el aspecto: mismos valores y recetas. Generador propio `tools/combat_mk1_armor_gen.py`.
- El usuario vio bien en el juego la patrulla del Lote. Sin ver aún en el juego: esta armadura.

## 2027-01-01 — Claude — Armadura de Combate Mk II rediseñada
- Opción A, "Asalto", elegida por el usuario entre tres. Solo cambia el aspecto. Generador propio `tools/combat_mk2_armor_gen.py`. Sin ver aún en el juego.

## 2027-01-01 — Claude — Armadura de Combate Mk III rediseñada
- "Vanguardia" en grafito: el usuario eligió la forma entre tres y luego el color entre cuatro, porque no la quería con verde. Solo cambia el aspecto. Generador propio `tools/combat_mk3_armor_gen.py`.
- Con esto la línea de Combate está completa. Sin ver aún en el juego: las Mk I, II y III nuevas.

## 2027-01-01 — Claude — Armadura de Inercita rediseñada
- "Yunque", elegida por el usuario entre tres mejoras. Solo cambia el aspecto. Generador propio `tools/inercita_armor_gen.py`; `armor3d_gen.py` y `lote_inercita_gen.py` ya llaman al nuevo.
- Arregla dos fallos de la anterior: no cubría la parte de atrás de piernas y brazos, y las hombreras tenían caras en el mismo plano. Los tubos de la espalda se ocultan con mochila. Sin ver aún en el juego.

## 2027-01-01 — Claude — Armadura de Inercita: más pesada y más resistente
- A petición del usuario: velocidad -3 % → -6 % por pieza, salto más bajo y corto (`Tier2ArmorEvents.onHeavyJump`), armadura 20 → 24, dureza 2,5 → 3, empuje 10 % → 20 % por pieza, durabilidad 30 → 36 y, con el set, -20 % de los golpes que antes no reducía.
- Los números exactos los eligió Claude; el usuario solo pidió la dirección. La prueba de armaduras comprueba velocidad, salto (siempre más de un bloque) y daño.

## 2027-01-01 — Claude — Armadura Táctica rediseñada
- "Sombra", elegida por el usuario entre tres, con dos lentes en lugar de tres. Solo cambia el aspecto. Generador propio `tools/tactical_armor_gen.py`. Sin ver aún en el juego.
- `plate_armor.items` sacaba los objetos en espejo (solo se nota en piezas asimétricas, como la bandolera); corregido. Los objetos de las demás armaduras no se han regenerado: son simétricos y se ven igual.
- El usuario dio por buena la Inercita en el juego y decidió dejar la de Chatarra como está. Falta por rediseñar la de Choque.

## 2027-01-01 — Claude — Armadura de Choque rediseñada
- "Saltador", elegida en la segunda ronda: la primera se descartó porque las tres opciones se parecían entre sí y a las demás armaduras. Generador propio `tools/shock_armor_gen.py`; lentes y testigos ámbar brillan a oscuras.
- La barra de carga en pantalla pasa de celeste a dorado. Habilidades y valores, iguales. Sin ver aún en el juego.
- Con esta termina el rediseño de armaduras: la de Chatarra se queda como está.

## 2027-01-01 — Claude — Árbol de mejoras del Combatiente y Taller de Exoesqueletos
- **Un solo Marco de Combatiente** en lugar de Mk I/II/III, con un árbol (`gear/ExoTree`) guardado en el NBT del marco: 12 pasivas en tres filas, batería, bolsillos y una habilidad activa. Se ve más blindado según las mejoras (4 y 9).
- **Taller de Exoesqueletos** (bloque sin energía, `ExoWorkshopBlock/Menu/Screen`): trabaja sobre el marco puesto; cada mejora se paga con materiales del inventario y el servidor lo comprueba.
- **Activas** (`gear/ExoMeleeEvents`, tecla V): Furia, Inamovible y Meteoro, con partículas, sonido e indicador en pantalla. La Racha se ve en cinco marcas bajo la mira. Solo hieren a enemigos.
- **Conversión sin pérdidas:** el Mk II pasa a marco único con la primera columna; el Mk III, con las tres primeras; conservan carga, batería y bolsillos. Los módulos instalados pasan a ser mejoras y la Embestida vuelve al inventario (es la pieza del Meteoro).
- El arco (daño y tensado) pasa al **Explorador**.
- Las armas de **tier 4 y 5** piden llevar puesto un exoesqueleto de su clase (`WeaponTiers.required`); ahora todas son del Tirador. En creativo no.
- Generador `tools/exo_workshop_gen.py`; pruebas nuevas en `ExoTreeGameTests`.

## 2027-01-01 — Claude — Árbol del Tirador y Taller de dos bloques y medio
- `ExoTree` sirve ahora para varias clases (`ExoClass.tree()`): cada `Node` y `Active` sabe su clase, y el marco guarda los mismos 12 bits. Los botones se traducen con `node(frame, botón)` y `activeOf(frame, botón)`.
- **Tirador** (`gear/ExoShooterEvents`): 12 pasivas y tres activas (Fuego a Discreción, Marcado, Salva de Micromisiles). Los micromisiles no son entidades: se mueven en el tick del jugador y no rompen bloques.
- Los Mk II y III de Tirador se convierten solos (primera columna; tres primeras), sus módulos pasan a mejoras y se quitan sus recetas. Con esas tres columnas, recarga, retroceso, dispersión, freno y velocidad quedan como en el Mk III.
- `TacticalGear.abilityKind`: cambiar de marco o de habilidad a medias corta la activa.
- **Taller**: dos mitades (`half`), la de arriba de 24 píxeles; pide tres huecos libres. Un taller ya colocado de la versión anterior se completa al usarlo.
- Pruebas nuevas: pasivas y activas del Tirador y bloque de dos mitades.

## 2027-01-01 — Claude — Pionero: Ingeniero y Explorador en una sola clase
- `ExoClass` queda en tres: `SHOOTER`, `MELEE` y `PIONEER` (conserva el id `explorer` en modelos y texturas). El marco es `exo_frame_explorer_mk1`; `exo_frame_mk1` y todos los Mk II y III son antiguos: se convierten solos y ya no tienen receta.
- Árbol con 12 pasivas y tres activas (`gear/ExoPioneerEvents`): Túnel (rompe por capas con la herramienta del jugador y respeta protecciones), Escáner de Terreno (24 bloques) y Campo de Sigilo (+60 % en el primer golpe).
- **Sin puertos de módulos ni tiers:** los tres huecos se ocultan en la pantalla J, los módulos puestos pasan a ser mejoras (o la activa, con el Escáner o el Sigilo) y lo que no cabe vuelve al inventario. Se quitan la tecla B y los pasos Mk II y Mk III de la guía.
- Los Mk III conservan todo lo que daban: el de Ingeniero recibe además Eficiencia y el de Explorador, Amortiguadores.

- El Túnel también funciona con el Taladro de Combustión (`CombustionDrillItem.blockByBlock`: sin abrir su propio 3x3 en cada bloque).
- **Trampa de pruebas:** añadir tests mueve a los demás en la cuadrícula. `pumpExtractsOil` empezó a fallar porque el agua de un test vecino inundaba el petróleo; ahora va encerrado en piedra. La bomba no tenía ningún fallo.

## 2027-01-01 — Claude — Tiers cuerpo a cuerpo y Pica de Varilla
- Tabla propia de tiers para las armas cuerpo a cuerpo (Pelea, Técnica, Dominio, Quiebre, Ejecución), aprobada por el usuario; su descripción ya enseña esos nombres.
- **Pica de Varilla** (`RebarPikeItem`, tier 1): larga, empuja y de cerca pierde la mitad del daño. Estocada propia en primera persona (`MeleeFp.pike`) y en tercera (`client/PikeClientExtensions`, que descuenta el tajo de Minecraft).
- En el inventario usa un modelo más corto y grueso (`forge:separate_transforms`).
- `fp_preview.py` parte las piezas muy largas: las que cruzaban la cámara no se pintaban.

### Estocada de la pica rehecha (el usuario: "al atacar solo se hace hacia abajo no me gusta")
- Primera persona: cabeceo y guiñada fijos; la pica avanza y vuelve sobre su propio eje. Antes la punta bajaba hasta la mira y parecía un tajo.
- Tercera persona: Custom Player Animations sustituía la pose por su golpe; `PlayerAnimatorCompat` ahora la respeta (`RebarPikeItem`). El avance lo dan seis modelos `rebar_pike_stab1..6` (predicado `tecnocinetico:stab`), que deslizan el arma sin inclinarla.
- **Regla para armas de punta:** en una estocada el arma no debe girar. Y las poses nuevas de tercera persona hay que añadirlas a `PlayerAnimatorCompat.keep`, porque el modpack lleva CPA.

## 2027-01-01 — Claude — Escudo Hidráulico (tier 3, cuerpo a cuerpo)
- Diseño elegido por el usuario: "A2: Alas" (le gustaba el estilo de la compuerta, pero no que pareciera una puerta). Uso elegido: **en la otra mano**.
- `HydraulicShieldItem` (extiende `ShieldItem`): cada golpe parado suma presión (NBT `Pressure`, tope 40). Al soltar, 4 + presión de daño a los enemigos de delante (4,5 bloques) y los lanza; 1 s de enfriamiento. Por debajo de 3 de presión no hay empujón. A los 5 s sin golpes ni guardia, la presión se escapa. 1500 usos; se repara con placas de inercita.
- No se levanta con armas de dos manos (`needsBothHands`: las de fuego, motosierra, martillo, guantes, granadas). No toca a mascotas, aldeanos ni jugadores sin PvP.
- Daño propio `hydraulic_shove`: respeta la armadura y no cuenta como golpe del arma que se lleva (la pica lo habría reducido a la mitad de cerca).
- Primera persona `ShieldFp` (manómetro con aguja); tercera persona `ShieldClientExtensions`. `tools/hydraulic_shield_gen.py` calcula las vistas a partir de la pose del brazo.
- Receta en el Ensamblador de Armas, paso de la guía y prueba `hydraulicShieldReturnsHits`.
