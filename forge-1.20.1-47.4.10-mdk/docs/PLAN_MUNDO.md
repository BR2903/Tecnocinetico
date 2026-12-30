# Plan: Overworld post-apocalíptico

Decisiones del usuario (2026-11-07):
- **Reemplazar todo el Overworld** (los biomas vanilla no aparecen en mundos nuevos).
- Tono **"reclamado por la naturaleza"** (lore: *"El Overworld fue reclamado nuevamente por la naturaleza. Las estructuras tecnológicas quedaron cubiertas de vegetación. Las antiguas ciudades se convirtieron en ruinas"*), con zonas grises de batalla/ceniza como contraste. Referencias de estilo: The Last of Us, Horizon Zero Dawn.
- **Sustituir aldeas y estructuras vanilla** por estructuras del mod (las aldeas → Asentamientos de Supervivientes).
- Nether y End: más adelante (Piroxita / Nulita según el lore).

---

## 1. Biomas (cada uno sustituye a un grupo de biomas vanilla)

Se reutiliza la **forma del terreno vanilla** (montañas, ríos, cuevas…) y se cambia qué bioma va en cada sitio. Así el relieve sigue siendo bueno y la distribución climática coherente.

| Bioma nuevo | Sustituye a (vanilla) | Aspecto | Contenido |
|---|---|---|---|
| **Ruinas Invadidas** | forest, birch_forest, dark_forest, flower_forest, meadow | Bosque denso sobre ciudades derrumbadas: hormigón agrietado y con musgo, enredaderas en esqueletos de edificios | Ruinas pequeñas, supervivientes, Cuerpos de Enjambre |
| **Selva Industrial** | jungle, sparse_jungle, bamboo_jungle | Árboles gigantes que han crecido a través de complejos industriales, tuberías cubiertas de lianas | Fábricas abandonadas |
| **Praderas de Chatarra** | plains, savanna, savanna_plateau | Hierba alta con restos oxidados de máquinas y drones semienterrados | Chatarra reciclable, drones estrellados |
| **Megaciudad Muerta** (rara) | sunflower_plains, windswept_savanna | Rascacielos en ruinas, calles con escombros, autopistas elevadas rotas, árboles en las azoteas | El mejor botín de exploración, mucho peligro |
| **Taiga de Ceniza** | taiga, old_growth_*_taiga | Coníferas medio muertas, suelo con ceniza, niebla gris, ceniza cayendo | Zona inquietante, criaturas nocturnas |
| **Pantano de Refrigerante** | swamp, mangrove_swamp | Charcas de refrigerante cian-verdoso, tuberías y depósitos corroídos | Fluido peligroso pero útil |
| **Cicatrices de Extracción** | badlands, eroded_badlands, wooded_badlands | Minas a cielo abierto escalonadas, **cristales de cinetrita expuestos y brillantes**, excavadoras abandonadas | Cinetrita en superficie, máquinas de la IA activas |
| **Desierto Vitrificado** | desert | Arena fundida en vidrio por ataques de la IA, cráteres | Restos de armas experimentales |
| **Tierras Fracturadas** | windswept_hills, windswept_gravelly_hills, windswept_forest | Cráteres de impactos cinéticos, grietas profundas, rocas levantadas | Zona de batalla |
| **Cumbres de las Antenas** | jagged/frozen/stony_peaks, snowy_slopes, grove | Montañas con **antenas repetidoras de la IA** en las cimas | Estructura "Antena" |
| **Tundra en Ruinas** | snowy_plains, ice_spikes, snowy_taiga | Nieve sobre ruinas y vehículos congelados | |
| **Costa de Chatarra** | beach, snowy_beach, stony_shore | Playas con restos de barcos y metal arrastrado | |
| **Mar de Escombros** | ocean, lukewarm/warm/cold/frozen_ocean (+ deep) | Ciudades sumergidas, puentes colapsados, plataformas oxidadas | Ciudad sumergida |
| **Río Contaminado** | river, frozen_river | Ríos con restos y orillas de hormigón | |
| **Cuevas de Cinetrita** | lush_caves | Cuevas iluminadas por cristales de cinetrita cian | Cinetrita |
| **Túneles Industriales** | dripstone_caves | Metro y galerías de servicio derrumbadas | |
| **Instalación Profunda** | deep_dark | Complejo enterrado de la IA (sustituye a la ciudad antigua) | Laboratorios del Enjambre |

`mushroom_fields`: sustituir por una variante segura (p. ej. **Zona Despejada** sin hostiles) o por Megaciudad, por decidir.

## 2. Infraestructura repartida por el mundo
- Autopistas agrietadas y vías de tren que cruzan biomas (estructura lineal, fase avanzada).
- Torres eléctricas caídas, postes, señales.
- Cráteres y socavones que dejan ver instalaciones subterráneas.
- Drones estrellados desmontables (piezas).

## 3. Estructuras
| Estructura | Sustituye a | Dónde | Notas |
|---|---|---|---|
| **Asentamiento de Supervivientes** | aldeas | biomas verdes | Comerciantes (piezas, munición); futuro NPC "Superviviente" |
| Ruinas urbanas (pequeñas/medianas) | — | Ruinas Invadidas, Praderas | Botín común |
| Rascacielos colapsados | — | Megaciudad | Varias plantas, botín bueno |
| **Fábrica abandonada** | — | Selva Industrial, Praderas | Botín con piezas de **Create** |
| **Instalación de la IA** | mansión / fortalezas | Cicatrices, Tierras Fracturadas | Mazmorra con drones/torretas, módulos y planos |
| Antena repetidora (`relay_antenna`) | — | Cumbres, Tierras Fracturadas | Torre con paneles, drones y arena del **Vigía de la Red** |
| Centro de datos (`data_center`) | — | Megaciudad, Selva Industrial, Ruinas Invadidas | Racks, torretas y **registros del Capataz** en libros |
| **Nodos principales** de la red del Capataz (`node_*`) | — | Posición fija por semilla (anillos), cualquier bioma de tierra | Instalación (Araña), Antena (Vigía), Laboratorio (Matriarca), Astillero (Draga; si cae en tierra excava su propio dique inundado) y 3 Centros de Datos con Núcleo de la Red; ver `lore/CapatazNetwork` |
| Búnker (`survivor_bunker`) | — | Subsuelo de Praderas, Taiga, Tundra y Tierras Fracturadas | Refugio con dormitorios, taller, despensa y pozo de acceso |
| Laboratorio del Enjambre (`swarm_laboratory`) | ciudad antigua | Instalación Profunda | Cultivos, Cuerpos de Enjambre y arena de la **Matriarca del Enjambre** |
| **Astillero Sumergido** (`sunken_shipyard`) | — | Mar de Escombros (océanos) | Dique donde la Draga cortaba barcos: barco partido en dos, grúa pórtico que asoma, cabina con la consola, campanas de buceo con aire y 3 cofres cerrados |
| Ciudad sumergida (`sunken_city`) | monumento / ruinas oceánicas | Mar de Escombros y variantes | Tres edificios inundados, avenida, pasarela y botín; requiere al menos 18 bloques de profundidad |
| Fortaleza (stronghold) | — | Se **mantiene** (necesaria para ir al End) hasta diseñar otro acceso | Añadir nuestros biomas a su tag |

## 4. Ambiente
- Colores de cielo, niebla, agua, hierba y follaje por bioma (gris ceniza, cian en las minas, verde enfermizo en pantanos).
- Partículas ambientales (ceniza cayendo, polvo, esporas).
- Sonidos de ambiente: metal que cruje, viento entre ruinas, zumbidos lejanos de máquinas (grabaciones CC0 o síntesis).
- Clima nuevo: **tormentas de ceniza** (fase avanzada).

## 5. Bloques nuevos necesarios (fase 1)
Hormigón (normal, agrietado, con musgo; losas, escaleras, muros), escombros (capa), asfalto roto, metal oxidado (chapa, vigas, rejillas, tuberías), montón de chatarra, ceniza (bloque y capa), arena/vidrio vitrificado, cristal de cinetrita (racimo luminoso), madera muerta (tronco/tablones), y más adelante el fluido **refrigerante**.
Texturas 16×16 o 32×32 (potencia de 2), estilo coherente con el mod.

---

## Enfoque técnico (Forge 1.20.1)

1. **Biomas** como JSON de datos: `data/tecnocinetico/worldgen/biome/*.json` (clima, efectos, spawns, features).
2. **Overworld post-apocalíptico**: tipos de mundo propios `tecnocinetico:post_apocalyptic` (y `_large_biomes`, `_amplified`; desde 2026-11-12 ya no se sobrescriben los vanilla) con un generador con:
   - **fuente de biomas multi-noise propia**: la lista de puntos climáticos de vanilla (`OverworldBiomeBuilder`) con cada bioma vanilla **reasignado** a su sustituto de la tabla. Se genera con un pequeño programa de *datagen* en Java que recorre `OverworldBiomeBuilder.addBiomes()` y aplica el mapa → JSON.
   - **noise_settings propios** (`data/tecnocinetico/worldgen/noise_settings/overworld.json`): copia de vanilla con **reglas de superficie** nuevas (hormigón, ceniza, vidrio, grava con chatarra…).
3. **Estructuras vanilla**: desaparecen solas porque dependen de tags de bioma (`#minecraft:has_structure/village_*`…) en los que nuestros biomas no estarán. Excepción: **stronghold** (añadir nuestros biomas a su tag).
4. **Compatibilidad**: añadir todos nuestros biomas a `#minecraft:is_overworld` y tags de Forge (`#forge:is_*`) para que **Create** (zinc), Crafts & Additions y otros mods sigan generando minerales y criaturas.
5. **Estructuras nuevas**: tipos Java y piezas procedurales persistentes, con JSON de `structure` / `structure_set` y etiquetas de biomas. Las cinco instalaciones finales comparten `OverworldSiteStructure` / `OverworldSitePiece`, con una variante de distribución por instalación. Los aleatorios salen de la semilla y coordenadas locales, no del orden de los chunks.
6. Mundos ya existentes: los chunks ya generados no cambian; probar siempre en **mundos nuevos**.

## Fases propuestas
1. **Bloques del mundo** (paleta de la sección 5). ✅ Hecho (2026-11-07), falta el fluido refrigerante.
2. **Biomas + sustitución del Overworld** (datagen del mapa de biomas, efectos, superficies, tags). ✅ Hecho (2026-11-07): 19 biomas (se añadieron Mar de Escombros Profundo y Helado); `mushroom_fields` → Praderas de Chatarra, `cherry_grove` → Ruinas Invadidas. Se mantienen minas abandonadas y fortalezas; el resto de estructuras vanilla ya no aparecen.
3. **Detalles del terreno** (features): cráteres, chatarra, cristales, árboles muertos/invadidos, escombros. 🔶 Hecho en parte (`tools/world_features_gen.py`): montones, pedazos, ceniza, cráteres, restos de muros, árboles muertos, cristales de cinetrita. Falta: autopistas/vías, más vegetación invadida, refrigerante.
4. **Estructuras**: implementadas las ruinas (4 variantes), asentamiento con NPC (3 oficios), fábrica, colmena, Instalación de la IA y las cinco instalaciones de la tabla. Falta ajustar su aspecto y frecuencia tras explorarlas en el juego.
5. **Ambiente** (partículas, sonidos, clima).
6. Nether y End.

## Pendiente de decidir
- ¿Se mantienen los hostiles vanilla (zombis, esqueletos…) o se sustituyen por criaturas de la IA? (sugerencia: mantener algunos, reducirlos, y añadir drones/criaturas del mod).
- ¿Acceso al End: stronghold vanilla o una instalación propia?

## Cuatro jefes del Overworld (usuario, 2026-11-10; la Draga, 2026-12-30)
- **La Draga**: la más difícil de los cuatro (usuario, 2026-12-30). Bajo el agua, en el **Astillero Sumergido**, y guarda un nodo de la red: es obligatoria. 1.000 de vida con aguante x1,75, seis brazos que se cortan, combate directo. Suelta el **Casco Presurizado** (4.ª pieza del Caza, que con ella se sumerge) y, más adelante, la **Garra de la Draga**.
- **Araña de Asedio**: se mantiene en la Instalación de la IA; conserva el Motor Dimensional como recompensa.
- **Vigía de la Red**: 700 de vida, 18 armadura, 8 dureza. Vuelo continuo durante carga/disparo; busca situarse 7 bloques sobre el objetivo y 8 sobre la base de la arena, con oscilación de un bloque, separación de 12–16 y retirada al recibir un golpe cercano. Ciclo de **ráfaga apuntada por disparo** (3 rayos, 4 en fase final, intervalos de 10 ticks), **bombardeo** (tres zonas de radio 3), **barrido láser** (7 rayos, 9 en fase final, intervalos de 3 ticks, arco de 60°) y **EMP** (radio 6, Lastre de Inercia durante 40 ticks). Todas las zonas/tiros se avisan y dejan de seguir antes de impactar. Daño: rayos 16/18/20; bombardeo 20/22/24; EMP 18/20/22. Preparación 24/22/20 ticks (EMP 30) y espera 42/34/26. Dos condensadores **traseros**: cada uno acumula 24 de daño de jugador, se rompe una sola vez y aturde 60 ticks (+50 % daño recibido). No se activan disparando desde el frente. Botín exclusivo: **Propulsor Vectorial**.
- **Matriarca del Enjambre**: 1.000 de vida, 22 armadura, 12 dureza; más difícil que el Vigía. Embestida de 27/30/33 de daño por objetivo y ataque, velocidad 1,5; bombardeo de tres zonas simultáneas de radio 5,5, todas señalizadas (29/32/35 daño). Preparación 22/20/18 ticks y espera 32/24/16 según fase. **Sin puntos débiles, aturdimiento por componentes ni exposición tras atacar.** Modelo biomecánico de abdomen segmentado, placas superpuestas, seis patas articuladas con garras y mandíbulas móviles. Botín exclusivo garantizado: **Núcleo de Vuelo Adaptativo**, además del botín común.
- **Crías de la Matriarca**: primer intento de invocación tras 4 s de combate; 2/3/4 por oleada según fase, cada 12/10/8 s, con un máximo de **6 activas por madre**. Diez de vida, 3 de daño, salto del Enjambre y tamaño 45 % del Cuerpo normal. Comparten objetivo con su madre; son aliados mutuos y no pueden herirse ni iniciar represalias. Sin botín ni XP. Propiedad persistente por UUID, huecos comprobados antes de aparecer y limpieza al morir o descartar al jefe; las crías descargadas se validan al volver a cargar para no saltarse el límite.
- Las tres piezas exclusivas del caza (Motor Dimensional, Propulsor Vectorial y Núcleo de Vuelo Adaptativo) quedan preparadas para su futura receta; los dos componentes nuevos no tienen receta ni aparecen en cofres o comercios. Nuevos iconos planos de 32 px, conforme a la preferencia para componentes.
- Los nuevos guardianes se activan con una consola configurada por la estructura. Victoria: salida abierta y consola vencida permanente. Abandono durante 60 s sin jugadores de supervivencia cerca: se descartan y permiten reintentar. Tipo de jefe, punto de aparición y sellos se guardan en NBT; las consolas antiguas siguen invocando a la Araña.
- Son guardianes locales; el Capataz es el jefe final, en un mundo futuro. Ninguno entrega la Guía de Enjambre. El de cada nodo principal guarda ese nodo de su red.
- **Decisión del usuario (2026-12-23): en el Overworld los jefes se quedan así, solo combate directo.** Las mecánicas nuevas (puzles, terreno, sigilo…) van en los jefes de los otros mundos.
