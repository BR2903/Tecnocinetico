# Herramientas: generación de modelos, texturas e interfaces

Los modelos y texturas de las piezas complejas **no se dibujan a mano**: los generan scripts Python de `tools/`.
Cada elemento del modelo recibe su propio trozo de textura (UV empaquetada automáticamente), así que textura y geometría siempre coinciden.
**Si editas el JSON o el PNG a mano y luego alguien vuelve a ejecutar el script, se pierden los cambios** → modifica el script.

Requisitos: Python 3.13 + Pillow (`pip install pillow`). Ejecutar desde `forge-1.20.1-47.4.10-mdk/`:

```powershell
$A = "src\main\resources\assets\tecnocinetico"
```

| Script | Genera | Después ejecutar |
|---|---|---|
| `tools/pistol_gen.py $A` | Solo los **módulos de la pistola**: textura `item/kinetic_pistol.png` y los 5 iconos 3D `module_*.json` (desde 2026-12-26 la pistola la hace `fp_guns_gen.py`: 64 modelos, 32 combinaciones × normal/abierta). **Pierde la vista `gui` de los módulos**: recupérala con `git checkout` | — |
| `tools/grenade_fp_gen.py` | Separa el cuerpo y la anilla de las granadas de mano (`item/fp/<granada>_body` y `_ring`) para la primera persona. Ejecutar tras rehacer su modelo | — |
| `tools/hammer_gen.py $A` | Martillo: textura + `kinetic_hammer_3d.json` + `kinetic_hammer.json` | `python tools/gui_fit.py $A "0,25,-45" kinetic_hammer_3d` |
| `tools/bench_gen.py $A` | Banco de Armas: textura, modelo de bloque/item, blockstate | — |
| `tools/bench_gui_gen.py <png> <preview.png>` | Interfaz del banco (`textures/gui/weapon_bench.png`) | — |
| `tools/press_gui_gen.py <png> <preview.png>` | Interfaz de la prensa automática (`textures/gui/auto_kinetic_press.png`) | — |
| `tools/swarm_texture.py $A\textures\entity` | Textura + capa luminosa del Cuerpo de Enjambre (UV del modelo Java `SwarmBodyModel`) | — |
| `tools/sound_gen.py $A\sounds` | Sonidos sintetizados (OGG mono, numpy/scipy/soundfile). `sounds/swarm_body/`: ambiente ×3, daño ×2, muerte, pasos ×3, salto. `sounds/pistol/`: disparo ×3, impacto, acierto, clic en vacío, cargador fuera/dentro, corredera. Registrados en `sounds.json` + `sound/ModSounds.java` | — |
| `tools/import_sounds.py $A\sounds` | Sonidos de la pistola a partir de **grabaciones reales** de `tools/sound_sources/` (disparos ×4, cargador fuera/dentro, corredera, clic en vacío). Licencias en `CREDITOS_SONIDOS.md` | — |
| `tools/world_blocks_gen.py [preview.png]` | **Bloques del mundo** (fase 1 de PLAN_MUNDO): texturas 16×16, blockstates, modelos, loot, tags de herramienta, recetas y textos. Los bloques se registran en `block/ModWorldBlocks.java` con los mismos nombres | — |
| `tools/vitrified_sand_art.py --variant A` | **Solo arena vitrificada, tercera ronda**: cuatro texturas originales 16×16 de grano beige próximo a arena vanilla, con 4 píxeles de detalle térmico en A y 11 en B; cuatro modelos y 16 alternativas ponderadas con giro. `--variant B` instala la propuesta con algo más de vidrio. No lee el PNG vanilla ni escribe otros bloques; el generador anterior delega la arena en este | `python tools/preview_vitrified_sand.py` → `build/remodelar_bloques/comparativa_arena.png`: vanilla/actual/A/B en 5×5 con referencia vanilla únicamente en build/ |
| `tools/nether_surface_art.py --variant A` | **Solo arte**: Escoria Compactada y Costra de Azufre, cuatro texturas 32×32 por bloque y 16 alternativas ponderadas con giros en sus blockstates. Dos propuestas A/B; `--variant B --block sulfur_crust` cambia solo el azufre. Bordes compatibles entre variantes y rotaciones; conserva una copia del aspecto actual en `build/nether_bloques/actual/`. No escribe placa carbonizada, carcasa infernal, Java ni datos | `python tools/preview_nether_surface_art.py` → `build/nether_bloques/comparativa.png`, actual/A/B en superficies 5×5 con vecinos auténticos de Minecraft, y `detalle_texturas.png` |
| `tools/world_props_gen.py` | **Solo arte:** seis blockstates de farolas, postes y cables, siete modelos de bloque, seis de objeto 3D y cuatro texturas `world_props_*`. Semillas fijas; no modifica Java ni datos | `python tools/preview_world_props.py` → `build/postes/comparativa.png`, vistas de los cinco conjuntos, reversos, detalles e inventario |
| `tools/world_blocks_gen.py --remodel-only --variant A` | **Solo arte, segunda ronda**: hormigón musgoso con 4 siluetas laterales y 4 coronaciones, familia de losa/escalera/muro, viga remachada I/H, tronco y arena vitrificada. Fuente editable `world_block_round2.py`, entrada `world_block_remodel.py`. `--variant B --block dead_log` cambia solo ese bloque; omitir `--block` cambia los cuatro. La regeneración general conserva A y todas sus variantes | `python tools/preview_world_block_remodel.py` → `build/remodelar_bloques/comparativa_2.png`: actual/A/B, pared 4×3, vecinos del mod y piedra/tierra/roble auténticos de Minecraft; escenas por bloque, derivados y viga en los tres ejes |
| `tools/resize_textures.py <dir> <backup>` | Reescala texturas que no son potencia de 2 (guarda copia) | — |
| `tools/check_zfight.py` | Busca caras coplanares que parpadean (z-fighting) en los modelos; `gunkit.resolve_zfight` las corrige solas en armas, pistola y munición | — |
| `tools/gui_fit.py` | Calcula la vista de inventario (`display.gui`) para que el modelo llene la casilla | — |
| `tools/render_model.py` | **Vista previa** de modelos JSON en PNG, sin abrir el juego | — |
| `tools/rebar_pike_gen.py` | Pica de Varilla: modelo entero y versión corta para el inventario | `rebar_pike*`, `build/rebar_pike.png` |
| `tools/hydraulic_shield_gen.py` | Escudo Hidráulico: piezas, modelos de guardia y empujón con las vistas de tercera persona calculadas. Primera persona: `fp_preview.py shield` | `hydraulic_shield*`, `build/hydraulic_shield_tp.png` |
| `tools/preview_pike_tp.py <png>` | Pica en tercera persona (guardia y estocada); la primera persona, con `fp_preview.py pike` | – |
| `tools/exo_workshop_gen.py` | Taller de Exoesqueletos: bloque, interfaz e iconos del árbol (`[preview_gui.png]` imita la pantalla) | `textures/gui/exo_tree/`, `exo_workshop` |
| `tools/preview_workshop.py` | Vista del Taller entero (las dos mitades) por cuatro lados | `<salida.png>` |

## gui_fit.py (vista de inventario)

```powershell
# Pistola: una llamada por combinación de módulos (cada una con su propio tamaño), mismos valores para sus 5 fotogramas
foreach ($m in 0..31) {
  $p = if ($m -eq 0) { "kinetic_pistol" } else { "kinetic_pistol_m$m" }
  $names = @("${p}_3d") + (1..4 | % { "${p}_reload_${_}_3d" })
  python tools/gui_fit.py $A "y-90;z25" @names
}
foreach ($m in "optic","extended_mag","inercita_barrel","quick_reload","seeker") { python tools/gui_fit.py $A "y-135;x30" "module_$m" }
```

- Rotación como `"rx,ry,rz"` (ángulos de Minecraft) o como pasos en pantalla `"y-90;z25"` (primero Y −90, luego Z +25).
- `fill=19` como primer nombre para que sobresalga de la casilla.
- La pistola usa `"y-90;z25"` (inclinada) — **elegido por el usuario**.

## render_model.py (vista previa)

```powershell
python tools/render_model.py $A preview.png kinetic_pistol_3d kinetic_pistol_m15_3d@gui
```
- Sin sufijo: 3 vistas (lado, 3/4, otro lado). Con `@gui`: como se verá en la casilla del inventario.
- Para bloques: copiar el modelo a una carpeta con estructura `models/item/` + `textures/...` y apuntar ahí (ver `bench_gen.py`).

## Añadir piezas a la pistola

En `pistol_gen.py` (histórico: la pistola ya la genera `fp_guns_gen.kinetic_pistol`, datos en `KP`):
1. Añadir un material (función `m_xxx(f, x, y)` que devuelve RGBA) y registrarlo en `MATERIALS`.
2. Añadir el elemento a `ELEMENTS` con `"mat"`. Opcional: `"group": "slide"` (se mueve al montar), `"group": "mag"` (cae al recargar), `"if": BIT` / `"unless": BIT` (solo con/sin un módulo), `"rotation": GRIP_ROT` (inclinado con la empuñadura).
3. Un módulo nuevo: nuevo bit en `WeaponModule.java` **y** en `pistol_gen.py` (`OPTIC, EXTENDED_MAG, ...`); el script genera 2^n combinaciones (con 5 módulos ya son 160 modelos; un 6º módulo daría 320: plantéate una pieza sin variantes visuales).
4. Regenerar, ejecutar `gui_fit`, previsualizar.

Los resultados de los scripts actuales son reproducibles (semillas aleatorias fijas): regenerar sin cambios produce archivos idénticos.

## ammo_variants_gen.py (variantes de munición)
- `python tools/ammo_variants_gen.py`: crea Granada, Cohete Cinético/Perseguidor, Balas de Rifle Perseguidoras y Depósito de Combustible Cinético recoloreando la textura de la munición de origen (misma geometría, UV y vistas). Vista previa: `build/municion_variantes.png`.

## lote_gen.py (humanoides de Lote y Creeper de Lote)
- `tools/lote_frame_gen.py` (Armazón de Lote y su clavo), `tools/lote_loot_gen.py` (botín de Armazón y Luchador), `tools/fuel_containers_gen.py` (envases de combustible y huesos), `tools/electric_furnace_gen.py` (Horno Eléctrico y mejoras).
- `python tools/lote_gen.py`: pinta a mano las pieles de los humanoides de Lote (`textures/entity/remodel/corrupted/{wanderer,worker,crystal,raider,soldier,drowned}.png` + `_glow`, atlas 128x128: piel 64x64 + materiales propios de cada variante: acero, material principal, caucho, crotal, LED, tela, acento), su relieve (`LoteLayers.java`: malla, `OPTIONAL` y `VISIBLE` por variante; lo usa `CorruptedHumanModel`) y la textura del Creeper de Lote (`remodel/corrupted_creeper.png`, regiones `c_*` del rig `creeper()` de `mob_remodel_rigs.py`). Vista previa fiel: `build/lote/lote.png` (frente y espalda).
- Si cambias el rig del creeper, ejecuta antes `remodel_mobs.py` (escribe `RemodeledMobLayers`) y luego `lote_gen.py`. `remodel_mobs.py` ya no genera los humanoides de Lote ni la textura del creeper.

## sync_lang.py (idiomas)
- `python tools/sync_lang.py` copia `es_es.json` a es_ar, es_cl, es_ec, es_mx, es_uy y es_ve. Ejecutar tras editar los textos en español (world_blocks_gen.py ya lo hace al final).

## world_features_gen.py (detalles del terreno)
- `python tools/world_features_gen.py` genera `worldgen/configured_feature`, `worldgen/placed_feature` y `forge/biome_modifier/features/` (montones de escombros/chatarra y pedazos por bioma). Cada placed_feature va en un único biome_modifier para evitar "Feature order cycle".

## world_structures_gen.py (estructuras)
- `python tools/world_structures_gen.py` genera `worldgen/structure`, `worldgen/structure_set`, etiquetas `has_structure/*` y botín `loot_tables/chests/`.

## render_dump.py (ver estructuras sin abrir el juego)
- `runGameTestServer` genera las estructuras del mod y vuelca sus bloques en `run/gametest_dump/<nombre>.txt`.
- `python tools/render_dump.py salida.png run/gametest_dump/a.txt [b.txt ...]` las dibuja en isométrico (colores aproximados; bloques sin color = magenta, añádelos a `COLORS`).
- `tools/empty_template_gen.py` creó `structures/empty.nbt` (plantilla vacía de los GameTests); no hace falta volver a ejecutarlo.

## Instalaciones y guardianes restantes del Overworld
- `python tools/overworld_sites_gen.py`: datos de antena, centro de datos, búnker, laboratorio y ciudad sumergida; botín de cofres/guardianes y libros de lore. También lo ejecuta `world_structures_gen.py`. La geometría está en `OverworldSitePiece`.
- `python tools/matriarch_gen.py`: Matriarca (La Nodriza) desde `matriarch_rig.py`: `SwarmMatriarchModel`, atlas y brillos. `python tools/preview_matriarch.py`: sus posturas en `build/jefes/matriarca_poses.png`. (`guardian_rig.py` queda como biblioteca de otros generadores; `overworld_guardians_gen.py` y su plantilla se quitaron el 2026-12-31, están en git.)
- `python tools/watcher_gen.py`: Vigía de la Red (El Ojo) desde `watcher_rig.py`: `NetworkWatcherModel`, atlas y brillos; comprueba que bocas y condensadores coinciden con el servidor. `python tools/preview_watcher.py`: sus posturas en `build/jefes/vigia_poses.png`.
- `runGameTestServer` vuelca también las nuevas estructuras. Para interiores, usar `render_dump.py --maxy=N`; los volcados incluyen el terreno circundante, por lo que conviene recortarlo al volumen construido antes de renderizar.
- `python tools/preview_overworld_sites.py`: hace ese recorte y genera `build/overworld_previews/estructuras.png`, una comparativa de las cinco instalaciones; oculta techos interiores y agua para ver la ciudad. Son colores aproximados de bloques, no capturas del cliente.

## survivor_skin_gen.py (pieles de los Supervivientes)
- `python tools/survivor_skin_gen.py [preview.png]` genera `textures/entity/survivor/{scrapper,gunsmith,farmer}.png` (formato piel de jugador 64x64 con capas exteriores) y una vista previa de frente y espalda.

## swarm_wasp_texture.py (enjambre)
- `python tools/swarm_wasp_texture.py [preview.png]` genera las texturas de las avispas (una por papel + capa luminosa), del Nodo de Colmena y el icono del Núcleo de Enjambre.
- Sonidos del enjambre: `generate_wasps()` en `tools/sound_gen.py` (carpetas `sounds/swarm_wasp/` y `sounds/hive_node/`).

## ammo_gen.py (munición y cargadores)
- `python tools/ammo_gen.py` genera `textures/item/ammo.png` y los modelos 3D de `kinetic_round`, `guided_round`, `magazine(_loaded|_guided)` y `extended_magazine(_loaded|_guided)`. Conserva el `display.gui` existente: tras cambiar la geometría, ejecutar `gui_fit.py $A "y-135;x30" <modelo>` en cada uno y volver a generar.

## turret_texture.py (Torreta Centinela)
- `python tools/turret_texture.py [preview.png]` genera `entity/sentry_turret.png` y las capas luminosas `sentry_turret_glow.png` (cian) y `sentry_turret_charge.png` (rojo, al cargar).

## tactical_gui_gen.py (Equipo Táctico)
- `python tools/tactical_gui_gen.py [preview.png]` genera `textures/gui/tactical_gear.png` (panel 176x200 + pestañas en x=176). Las ranuras deben coincidir con `TacticalMenu.POS`. Los modelos de los gadgets están en `ammo_gen.py`.

## worn_gear_texture.py (gadgets puestos)
- `python tools/worn_gear_texture.py [preview.png]` genera los atlas de **128×128** `entity/worn_gear.png` / `worn_gear_glow.png` y las tres raíces del Nether de `client/WornGearModel`. El cuadrante anterior de 64×64, las UV y las cajas del visor, jetpacks Mk I–III y propulsor se conservan. `nether_gear_rig.py` contiene las cajas locales, los materiales y el empaquetado de las UV nuevas.
- `python tools/nether_gear_art.py` regenera solo el arte de preparación del Nether: tres gadgets 3D con atlas propios (`nether_thermal_cooler`, `nether_ash_filter`, `nether_anchor_boots`), recargas **planas 16×16** (`coolant_pack`, `filter_cell`, `anchor_cell`), ajuste de pies de Piroxita Abisal y sus cuatro objetos, además de modelo/texturas puestos. La armadura Abisal sale de `tools/refined_piroxite_armor_gen.py`. No registra capas ni cambia mecánicas.
- `python tools/preview_nether_gear.py` → `build/equipo_nether/objetos.png`, `mano_suelo.png`, `jugador_frente_espalda.png`, marcha, manos izquierda/derecha y comprobación visual del equipo anterior (`regresion_visual.json`). Exporta las mismas cajas, UV, pivotes y deformaciones del modelo real. Raíces exactas: **`cooler`** (local a cuerpo), **`filter`** (local a cabeza), **`anchor`** (una bota, local a cada pierna); todas `PartPose.ZERO`. `GearLayer` debe aplicar el hueso del jugador como con el equipo existente. Detalles en `build/equipo_nether/integracion.json`.

## armor_gen.py y weapons_gen.py (tier 1)
- `python tools/armor_gen.py [preview.png]`: texturas puestas `models/armor/scrap_layer_1/2.png` e iconos de la armadura de chatarra.
- `python tools/weapons_gen.py`: atlas `item/weapons_t1.png` y modelos 3D de escopeta (+abierta), rifle (+cerrojo atrás), machete, cartuchos y balas; luego `gui_fit.py` ("y-90;z25" las armas largas, "y-135;x30" la munición y el machete) y volver a ejecutar (conserva `display.gui`).

## check_models.py (revisar modelos sin abrir el juego)
- `python tools/check_models.py`: todos los modelos JSON del mod; avisa de elementos fuera de [-16, 32], rotaciones no válidas, texturas que faltan y overrides/padres inexistentes. Ejecutarlo siempre tras generar modelos.

- `weapons_gen.py` genera además las 8 combinaciones de módulos de escopeta y rifle (`pipe_shotgun_m<n>`, `bolt_rifle_m<n>`, con su variante `_open` / `_bolt`) y los modelos de sus módulos. `gui_fit` por combinación: `"y-90;z25" <arma>_m<n> <arma>_m<n>_<open|bolt>`.

## drone_texture.py
- `python tools/drone_texture.py [preview.png]`: texturas del Dron del Núcleo (`drone.png`, `drone_glow.png`, `drone_alert.png`). Sonidos: `generate_drone()` de `sound_gen.py` (se puede llamar suelto importando el módulo).

## corrupted_spider_texture.py

## armor_t2_gen.py y armas tier 2
- `python tools/armor_t2_gen.py [preview.png]`: capas puestas de las armaduras de inercita, táctica y exoesqueleto (+ iconos) y los iconos 32x32 de las piezas de prensa. La vista previa las muestra sobre un maniquí.
- `weapons_gen.py` también genera `pump_shotgun`, `semi_rifle` (8 combinaciones x 2) y `kinetic_smg`; vista de inventario con `gui_fit.py $A "y-90;z25"` pasando todos los nombres de cada arma.

## anchor_texture.py
- `python tools/anchor_texture.py [preview.png]`: texturas del Anclador (`anchor.png`, `anchor_glow.png`, `anchor_charge.png`). Sonidos: `generate_anchor()` de `sound_gen.py`.

## Tier 3
- `python tools/tier3_art.py [preview.png]`: frente del Ensamblador (`block/weapon_assembler_front.png`) e icono del Procesador del Núcleo.
- `python tools/assembler_gui_gen.py <gui/weapon_assembler.png> <preview.png>`: interfaz del Ensamblador (6 huecos).
- `weapons_gen.py`: `rail_rifle`, `assault_rifle`, `grenade_launcher`, `pulse_cannon` (+ fotograma de recarga) y munición 3D; armas con `gui_fit "y-90;z25"`, munición con `"y-135;x30"`.
- Nota: la vista previa (`render_model.py`) a veces esconde un elemento tapado por otro más ancho (p. ej. el cuerpo de la granada bajo su banda); en el juego se ve bien.

## armor_t3_gen.py
- `python tools/armor_t3_gen.py [preview.png]`: armaduras del Núcleo, Piroxita y Nulita (capas + iconos), lingotes/en bruto de piroxita y nulita (recoloreados de los de inercita) y las capas de cristal de las menas (`block/*_ore_overlay.png`, 16x16 sobre la piedra vanilla).

## ship_texture.py
- `python tools/ship_texture.py [preview.png]`: textura 128x128 + brillo del Caza del Núcleo (UV = texOffs de `CoreFighterModel`). La miniatura del objeto (`core_fighter`) la genera `weapons_gen.py` con las mismas piezas escaladas.

## siege_spider_texture.py
- `python tools/siege_spider_texture.py [preview.png]`: bloques de la arena de la Araña (consola, barrera).
- `python tools/siege_gen.py`: Araña de Asedio (modelo Java, atlas y brillos) desde `siege_rig.py`; se detiene si las rodillas que calcula `SiegeSpiderEntity` no son las del modelo. `python tools/preview_siege.py` dibuja el reposo y las posturas de combate en `build/jefes/arana_poses.png`. Sonidos: `generate_siege()` de `sound_gen.py`.

## combat_armor_gen.py
- `python tools/combat_armor_gen.py [preview.png]`: armaduras de combate Mk I-III (capas + iconos). El Impulsor de Esquiva y su célula: `weapons_gen.py`.

## gunkit.py (texturas de las armas)

- Remodelación actual: `python tools/remodel_weapons.py` genera **solo el arsenal sin pistola**, ajusta el inventario para las 93 variantes/fotogramas y produce `build/weapon_remodel/arsenal_remodelado.png` y `variantes_y_recargas.png`.
- Las 19 geometrías completas están en `tools/weapon_blueprints.py`: cada función empieza con un `Assembly` vacío. `weapons_gen.py` delega las armas a `build_weapon`; se eliminaron los cuerpos de las funciones antiguas y el parcheador `weapon_remodel.py`. Las variantes se construyen con `mods`, `reload` y `spin`. Solo se comparten materiales y contratos de agarre/estados, sin importar modelos anteriores. `weapons_gen.py --weapons-only` regenera solo modelos/atlas; usar el script completo anterior cuando cambie el tamaño.
- `preview_weapon_remodel.py` usa texturas finales, transforma las rotaciones de cada elemento JSON y renderiza con profundidad real. Incluye recargas, variantes con todos los módulos y giro de la Minigun. No modifica el renderizador compartido.
- Bocas: `python tools/weapon_muzzles_gen.py` genera `WeaponMuzzles.java` desde los centros de salida de `weapon_blueprints.py` y exporta 44 perfiles en `build/weapon_muzzles/profiles.json`. `remodel_weapons.py` lo incluye automáticamente. `python tools/preview_weapon_muzzles.py` marca boca/eje sobre los modelos en `build/weapon_muzzles/bocas_comprobadas.png`, sin cambiar sus recursos.
- `auditMobModels` genera los perfiles de auditoría por una tarea Gradle dependiente y ejecuta también `WeaponMuzzleAudit`: ambas manos, cadera/mira y FOV 35/70/110, 528 proyecciones. No abre Minecraft.
- La auditoría incluye además **1.056 fotogramas de retroceso**: comprueba los vértices reales del fogonazo y del inicio de trazadora frente al vértice de boca del modelo actual. `python tools/preview_recoil_muzzles.py` produce `build/weapon_muzzles/retroceso_corregido.png`, una comparación geométrica del error de reutilizar la posición anterior (rojo) frente a la actual (cian); no es una captura del juego.
- `python tools/preview_hand_muzzle_burst.py`: vista de los ticks 0/2/4/6 de la onda celeste local en `build/weapon_muzzles/onda_celeste.png`. Reutiliza el anillo original y simula su alfa, tamaño y desvanecimiento. Para texturas de brillo con RGB blanco en texeles transparentes, no usar mezcla aditiva `RenderType.eyes` como fogonazo: aparece un cuadrado blanco; la onda usa transparencia emisiva normal.
- `python tools/preview_hand_tracer.py`: vista de la estela celeste en los ticks 0/2/4 (`build/weapon_muzzles/estela_celeste.png`). Usa la textura de partícula original y el mismo alfa/color/reducción del renderer. La estela local usa partículas separadas, no un rectángulo con el brillo estirado a todo el recorrido; tampoco debe usar `RenderType.eyes`.
- Vista de inventario: armas largas `gui_fit.py $A "y-90;z25" <modelos>`; machete y cuchilla (geometría ya en diagonal) `gui_fit.py $A "0,0,0" scrap_machete kinetic_blade`.
- La vista previa oculta caras cuyo centro cae dentro de otra pieza (acanaladuras, espigas, tambores): para revisar esas armas, copia `render_model.py` con `hidden()` devolviendo `False`.
- Lo usa `weapons_gen.py`: cada arma se pinta en su propia textura `textures/item/gun/<arma>.png` por pintores de material (ver la cabecera del archivo). Para un arma nueva: escribe su función de geometría con `el(desde, hasta, material, front=..., rot=...)`, regístrala con `model(...)` (añade su nombre base a `GROUPS` si tiene variantes) y ejecuta `python tools/weapons_gen.py`; luego `gui_fit.py` y otra vez `weapons_gen.py`.
- Materiales: steel_dark, steel, steel_hi, inercita, graphite, rubber, wood, wood_dark, leather, copper, brass, shell_red, rust, blade, edge, tape, olive, hazard, cyan, black (boca de cañón), ceramic (aislador de porcelana con faldones), glass (tubo de vidrio con espiras de cobre).


## Sonidos de las armas
- Correcciones de disparo/mecanismos: `python tools/import_sounds.py src/main/resources/assets/tecnocinetico/sounds --feedback-only` regenera solo escopetas, rifles de cerrojo, francotirador, cerrojo y corredera. Evita regenerar la pistola y otros sonidos. Los estampidos se recortan antes del mecanismo grabado; el último disparo Mosin está en 12,24 s, no en 11,69 s. La corredera tiene su propio `guns/pump.ogg` corto (CC0, ver créditos). Textos nuevos de subtítulos: sincronizar con `sync_lang.py`.
- `python tools/import_sounds.py src/main/resources/assets/tecnocinetico/sounds --grenade-only` regenera solo `guns/grenade_launch.ogg` (escopeta grabada bajada de tono + resonancia de tubo + percutor; ya no sale de `sound_gen.py`).
- `python tools/import_sounds.py src/main/resources/assets/tecnocinetico/sounds`: además de la pistola, `import_guns()` saca de las grabaciones reales (`tools/sound_sources/`: CZ-52, Mosin, SKS, escopeta) los disparos de `sounds/guns/` (revólver más grave, escopeta, rifle y su cerrojo, francotirador con más golpe, semiautomático, subfusil/fusil de asalto/minigun recortados para el fuego automático).
- `sound_gen.generate_weapons()`: riel, impulso, arco, lanzagranadas, lanzacohetes, giro de la minigun y tajo de onda (sintetizados).
- El sonido de cada arma lo elige `LongGunItem.fireSound()` por id del objeto.
- `pistol_gen.py` no conserva `display.gui`: tras regenerarla, vuelve a pasar `gui_fit` (o recupera la vista de la versión anterior).

## Metales y máquinas eléctricas
- `python tools/metals_gen.py`: plomo, estaño, titanio (texturas, modelos, botín, etiquetas forge, generación, recetas), los 10 polvos del Refinador y los bloques de las máquinas (frente 64 px + cuerpo del Ensamblador). Luego `python tools/sync_lang.py`.
- `python tools/machine_gui_gen.py`: interfaces `gui/<máquina>.png` (posiciones = `MachineKind`).

- `python tools/structures_gen.py`: Ensamblador Industrial (atlas, modelo 3x3x3 en -16..32, brazo), Reactor (texturas de piezas, núcleo, barras, kit) y estados. El reactor ya no sale de `metals_gen.py`.
- `python tools/reactor_model_gen.py`: reactor 9x9x6 como modelo continuo troceado en 18 modelos 3x3x3 (+ atlas `block/reactor.png`, estados de `reactor_shell`, modelo del núcleo).
- `python tools/render_zbuffer.py <salida.png> <modelo.json> [yaw pitch escala]`: vista previa con profundidad real (para unir los 18 trozos, ver la entrada de la bitácora del 2026-11-09).
- `python tools/chamber_model_gen.py`: Cámara de Reacción 2x2x2 (usa el sistema de `reactor_model_gen.py` con su propio atlas), haz y kit.
- `python tools/armor3d_gen.py [carpeta]`: armaduras 3D (modelos por pieza + texturas); con carpeta, vistas previas de cada set en un maniquí (`render_zbuffer.py <png> <carpeta>/<set>_preview.json 200 15 14`).
- `python tools/nullite_armor_gen.py`: armadura de Nulita (placas giradas en varios ejes, luces y aletas de espalda): modelo puesto, textura, cuatro objetos y vista previa `build/jefes/nulita_armadura.png`. `armor3d_gen.py` la llama al final.
- `python tools/core_armor_gen.py`: armadura del Capataz (corona, hombreras de láminas y anillo de antenas marcado como pieza de espalda): modelo puesto, textura, cuatro objetos y vista previa `build/jefes/capataz_armadura.png`. `armor3d_gen.py` la llama al final.
- `python tools/piroxite_armor_gen.py`: armadura de Piroxita ("Basalto"), vista previa `build/jefes/piroxita_armadura.png`. Las dos usan `tools/plate_armor.py` (armaduras de placas giradas): para otra, basta una función `geometry()`, una `pixel()` y llamar a `build()`.
- `python tools/refined_piroxite_armor_gen.py`: Piroxita Abisal ("Horno abierto"), hecha sobre la geometría de la normal; vista previa `build/jefes/abisal_armadura.png`. Sustituye a `nether_refined_armor_source.json`; `nether_gear_art.py` la llama.
- `python tools/hazmat_armor_gen.py`: traje antirradiación; vista previa `build/jefes/hazmat_armadura.png`.
- **Combate Mk I**: `python tools/combat_mk1_armor_gen.py` (sale de `armor3d_gen.combat(1)`; vista previa en `build/jefes/combat_mk1_armadura.png`).
- **Combate Mk II**: `python tools/combat_mk2_armor_gen.py` (vista previa en `build/jefes/combat_mk2_armadura.png`).
- **Combate Mk III**: `python tools/combat_mk3_armor_gen.py` (vista previa en `build/jefes/combat_mk3_armadura.png`).
- **Inercita**: `python tools/inercita_armor_gen.py` (vista previa en `build/jefes/inercita_armadura.png`).
- **Táctica**: `python tools/tactical_armor_gen.py` (vista previa en `build/jefes/tactical_armadura.png`).
- **Choque** (`exo`): `python tools/shock_armor_gen.py` (vista previa en `build/jefes/exo_armadura.png`).
- `python tools/press_model_gen.py`: Prensa Automática estilo Create (atlas, cuerpo, cabezal animado y modelo del objeto).

## Remodelación de mobs (2026-11-11)
- `python tools/remodel_mobs.py`: regenera modelos Java, atlas de 128 px y geometrías de previsualización de la Araña, máquinas, enjambre, corruptos y supervivientes. Fuentes editables: `mob_remodel_rigs.py` y `mob_humanoid_rigs.py`. Conserva los modelos aprobados del Vigía y la Matriarca.
- `python tools/preview_mob_remodel.py`: genera 20 vistas y la comparativa `build/mob_remodel/todos_los_mobs.png`, usando la misma geometría que Minecraft y profundidad real de `render_zbuffer.py`.
- `cmd /c ".\gradlew.bat auditMobModels"`: construye 13 modelos reales sin ventana ni contexto OpenGL; comprueba piezas usadas por animaciones, anclajes de las seis rodillas y atlas. Complementa las pruebas de servidor, que no cargan modelos de cliente.
- Los atlas finales están en `textures/entity/remodel/`. Los scripts antiguos de pieles siguen siendo las fuentes base de los humanoides: tras modificarlos, ejecutar `remodel_mobs.py` para actualizar las nuevas pieles y accesorios.

## parts_art.py (componentes)
- `python tools/parts_art.py`: arte plano 16x16 (`item/generated`) del fragmento de cinetrita, la Resistencia 330 Ω y el Transductor Piezo-Cúprico. Materiales y componentes pequeños van en plano (preferencia del usuario).

## ask_codex.sh (encargar modelos a Codex)
- `bash tools/ask_codex.sh <encargo.md> [respuesta.txt]`: manda el encargo al chat de Codex del usuario (sesión fija en el script, variable `CODEX_SESSION` para cambiarla) con `codex exec resume`. Respuesta final en el archivo de respuesta y registro completo en `.log`. Reparto y reglas en `AGENTS.md` §3c. Los encargos pueden tardar varios minutos: lanzarlo en segundo plano.

## Remodelación vanilla del Nether (arte, 2026-11-11)

- `python tools/nether_remodel_gen.py`: geometría original en `nether_remodel_rigs.py`; genera **solo** `entity/client/NetherRemodelLayers.java`, seis texturas base y seis máscaras `_glow` de 128×128 en `textures/entity/nether_remodel/`. No registra capas ni cambia renderizadores, lógica, datos o modelos anteriores. No requiere imágenes externas.
- Conserva los huesos/pivotes vanilla de PiglinModel (incluidas orejas y raíces vacías de PlayerModel), SkeletonModel, GhastModel y BlazeModel. Se mantiene el agarre, las capas de armadura, el escalado de bebés y las animaciones vanilla. La estrechez de botas evita que se solapen cuando las piernas están juntas. Los accesorios son hijos de los huesos; no necesitan subclases ni animaciones nuevas.
- El generador empaqueta UV por caja/material con márgenes; comprueba raíces, jerarquía, tamaño del atlas y caras coplanares en reposo y marcha. Exporta geometría idéntica a Java a `build/nether_remodel/*.json` y el informe `rig_report.json`.
- `python tools/preview_nether_remodel.py`: vistas frontales, tres cuartos y articulación/ángulo opuesto, con profundidad real. Resultado conjunto: `build/nether_remodel/comparativa.png`; 18 PNG individuales. En los humanoides la tercera vista comprueba la marcha, sin modificar el modelo de producción.
- `cmd /c ".\gradlew.bat auditMobModels"`: auditoría ampliada para construir las seis capas con las **clases vanilla reales**, comparar sus pivotes y giros contra las capas nativas y verificar dimensiones/transparencia de los doce PNG. No abre el juego. `MobModelAudit <raíz> --nether-only` permite ejecutar solo este contrato desde Java.
- Integración de Claude: registrar/bakear cada capa y usar PiglinModel, GhastModel, BlazeModel o SkeletonModel con ella; sustituir modelo y textura únicamente en el Nether. Usar `entityCutoutNoCull` para la base y `eyes` para la máscara emisiva, renderizada con el **mismo modelo y pose**. Fuera del Nether conservar modelos y texturas vanilla. El ghast debe usar la base nueva también cuando carga el disparo; se puede intensificar su máscara en ese estado. Para blaze, intensificarla al arder; humanos y esqueleto pueden dejar la brasa fija. Esqueleto wither: conservar escala 1,2; ghast: conservar transformación vanilla. Nada de esto lo registra el generador.

## Taladro de Combustión (arte, tier 3)

- `python tools/combustion_drill_gen.py`: crea `combustion_drill.json`, `combustion_drill_spin.json`, atlas compartido `textures/item/gun/combustion_drill.png` de 128×128, y componentes planos de 16×16 `drill_head` / `combustion_engine` (texturas y modelos `item/generated`). Geometría propia con materiales de `gunkit`; no regenera ni modifica el arsenal existente.
- La broca apunta hacia −Z, alrededor del eje `(8,12,0)`. Predicado acordado `tecnocinetico:drill_spin`: 0 en reposo y alternancia 0/1 cada dos ticks al trabajar. El segundo JSON se deriva del primero conservando exactamente cuerpo, UV y transforms; solo las 62 piezas de la broca reciben rotación Z de 45°. 79 piezas fijas; sin renderer especial obligatorio. Inventario 3D ajustado con `gui_fit.py` y encuadre idéntico entre fotogramas.
- `python tools/preview_combustion_drill.py`: vistas con profundidad real en `build/combustion_drill/`: `comparativa.png`, `three_quarter_0/1.png`, `firstperson_0/1.png`, `firstperson_left.png`, `inventory.png`, `bit_front_0/1.png`, `other_side_0/1.png`, `components.png` y `spin.gif` (100 ms por fotograma). La primera persona aplica el transform de mano vanilla en reposo y el `display` del JSON, con FOV 70; es una referencia de encuadre sin balanceo/equipamiento/extensiones Java.
- Validación del arte: `python tools/check_models.py` y `python tools/check_zfight.py combustion_drill combustion_drill_spin`. El generador también comprueba igualdad del cuerpo/UV/encuadre, límites de los vértices girados y escribe `build/combustion_drill/contract.json`. Claude registra herramienta, predicado, combustible y minería; el generador no toca Java, datos, recetas ni lang.

## Munición en paquetes y cargadores de rifle (arte)

- `python tools/ammo_packages_gen.py`: genera exclusivamente los diez modelos `kinetic_round`, `guided_round`, `rifle_round`, `shotgun_shell`, `rifle_belt`, `stripper_clip`, `short_rifle_magazine`, `rifle_magazine`, `belt_box` y `minigun_box`. Cada uno tiene atlas propio en `textures/item/gun/<id>.png`, potencia de dos y ≤128 px. Reutiliza los pintores de materiales de `gunkit`, sin modificar sus fuentes ni los cargadores de pistola o `ammo.png`.
- **Orden de regeneración:** ejecutar este generador **después** de `ammo_gen.py` y `weapons_gen.py` si se usan los generadores antiguos: todavía escriben las versiones individuales anteriores de las cuatro municiones. El script nuevo funciona solo y no requiere regenerar armas, pistola o gadgets. Los generadores antiguos se han conservado intactos.
- Paquetes abiertos de 6 cinéticas/guiadas, montón suelto de 5 balas de rifle, grupo de 6 cartuchos, cinta articulada de 15 y peine de 5. Cargador recto corto, cargador largo curvo y cajas con cinta saliente para 60/180. La caja industrial lleva refuerzos y una caída de cinta más larga. Los números de las cajas usan islas UV reservadas para conservar legibilidad. Los modelos de cargadores son estáticos: sin predicados ni variantes de carga; el código muestra la cantidad mediante la barra del objeto.
- `gui_fit.py "y-135;x30"` encuadra los diez iconos 3D. Se incluyen transforms para ambas manos, suelo y marco. El generador comprueba cantidades visibles de las seis primeras geometrías y límites antes/después de las rotaciones; escribe `build/municion/manifest.json` con cantidades y tamaños.
- `python tools/preview_ammo_packages.py`: vistas con textura y profundidad real. `build/municion/comparativa.png` reúne inventario y mano de los diez; `comparativa_gui.png` y `comparativa_mano.png` separan ambas vistas. También exporta PNG individuales de inventario, tres cuartos y ambas manos, y `rifle_cinco_vs_cinta_quince.png` a igual escala física. La mano es la pose vanilla en reposo a FOV 70, sin balanceo ni extensiones Java.
- Validar con `python tools/check_models.py` y `python tools/check_zfight.py kinetic_round guided_round rifle_round shotgun_shell rifle_belt stripper_clip short_rifle_magazine rifle_magazine belt_box minigun_box`. El arte no modifica registros, recetas, traducciones ni capacidades reales.

## drill_sounds.py (sonidos del Taladro de Combustión)
- `python tools/drill_sounds.py src/main/resources/assets/tecnocinetico/sounds`: genera `sounds/drill/` (bucles de ralentí y taladrado, arranque, mordisco x3, repostaje, tapón y ahogo). Mezcla grabaciones CC0 de `tools/sound_sources/workshop_*.wav` (ver `CREDITOS_SONIDOS.md`) con un motor de dos tiempos sintetizado. Los bucles se cierran con fundido cruzado.


## Fundidor del Abismo y equipo Mk II (arte, 2026-11-12)

- `python tools/abyss_foundry_gen.py`: genera `AbyssFoundryModel.java`, `AbyssFoundryRenderer.java` y los dos atlas originales de 128x128 `textures/entity/abyss_foundry{,_glow}.png`. Geometría y curvas editables en `tools/abyss_foundry_rig.py`. El renderer ya aplica escala 2; no duplicarla al registrar. Capa `AbyssFoundryModel.LAYER`, fábrica `AbyssFoundryModel::createBodyLayer`; registrar el renderer en cliente. Ningún registro, IA o dato se modifica.
- `python tools/abyss_foundry_items.py`: genera `nether_coupler` 3D, `abyssal_component` plano 16x16, `thermal_cooler_mk2`, `ash_filter_mk2` y `anchor_boots_mk2` 3D. Añade a los tres objetos Mk I el override `tecnocinetico:level = 2`, manteniendo sus cubos y vistas. El código debe devolver el nivel entero, como el jetpack.
- Equipo puesto: `tools/nether_gear_rig.py` añade las raíces completas `cooler_mk2`, `filter_mk2`, `anchor_mk2` a `client/WornGearModel.java` y reserva sus UV después de las Mk I. Se reutilizan las UV base y se añaden refuerzos: los píxeles y raíces anteriores se conservan. `python tools/worn_gear_texture.py` también regenera esta ampliación. Claude debe seleccionar Mk I o Mk II según Level, transformar espalda/cara/piernas y dibujar la misma raíz en la capa emisiva existente; nunca superponer las dos versiones.
- `python tools/preview_abyss_foundry.py`: diez poses del rig real y jugador de 1,8 m, con comprobación de caras coplanares, atlas real y búfer de profundidad. Reposo, aviso/impacto de los cuatro ataques, expuesto y espalda en `build/fundidor/`; lámina `comparativa.png`. La animación Java usa las mismas curvas que estas vistas y una recuperación puramente visual por entidad tras el impacto.
- `python tools/preview_foundry_equipment.py`: `build/fundidor/objetos.png` (inventario, mano y suelo) y `equipo_puesto.png` (comparación Mk I/Mk II de frente/espaldas). Contrato de integración en `integracion_modelo.json` / `integracion_equipo.json`; lista completa de archivos en `archivos.json` de esa carpeta.
- Validación de JSON: `python tools/check_models.py`; coplanaridad: `python tools/check_zfight.py nether_coupler thermal_cooler_mk2 ash_filter_mk2 anchor_boots_mk2`. La compilación y la conexión con registros/GearLayer corresponden a Claude. No se abre Minecraft ni se hace commit/push desde estos generadores.

## Petróleo, refinería, bomba y motosierra (arte, 2026-11-12)

- `python tools/petroleum_art.py`: genera únicamente los recursos gráficos encargados. Fluidos `crude_oil`, `gasoline`, `kinetic_fuel`: `textures/block/<id>_still.png` (16x128, ocho frames de 16x16) y `<id>_flow.png` (32x128, cuatro frames de 32x32), con sus `.mcmeta`. Ruido periódico con advección, sin bordes pintados. El petróleo se mueve más despacio; la gasolina tiene alfa 165; el combustible cinético, alfa 215. Conectar las rutas `tecnocinetico:block/<id>_still` / `_flow` con tinte blanco `0xFFFFFFFF` y capa translúcida; luz 3 sugerida para el combustible cinético. Ningún registro o Java se modifica.
- Materiales planos 16x16: `crude_oil_bucket`, `gasoline_bucket`, `kinetic_fuel_bucket`, `tar`, `kinetic_fuel_cell`, `fuel_canister`. Cubos propios con asa y líquido visible; brea fragmentada, célula con ventana cian y bidón rojo con asa, tapón y nervaduras. Todos usan `minecraft:item/generated`. **Orden:** si se ejecuta el generador antiguo `weapons_gen.py`, ejecutar después `petroleum_art.py`: el antiguo aún escribe el depósito 3D. No se modifican las armas aprobadas ni su generador.
- Máquinas `oil_pump` y `refinery`: modelos de bloque base y `_on`, atlas propios en `textures/block/`, objeto 3D completo y blockstates con `facing=north|east|south|west,powered=false|true`. Frente -Z, giro 0/90/180/270; volumen de un bloque. Usar `noOcclusion` y `cutout`, como las máquinas abiertas. La bomba cambia la posición del balancín/pistón y enciende su testigo; la refinería enciende testigo y calentador. La tubería de extracción llega hasta el suelo del bloque. Las interfaces quedan a cargo de Claude cuando estén definidos los menús.
- Motosierra: `models/item/chainsaw.json`, `chainsaw_running.json`, atlas `textures/item/gun/chainsaw.png`, cadena estática `chainsaw_chain.png` y animada `chainsaw_chain_running.png` + `.mcmeta` (cuatro frames a un tick). Override `tecnocinetico:chainsaw_run=1`: mantener 1 mientras se corta, 0 parada; la textura se anima sola y no necesita alternar el predicado. Inventario ajustado con `gui_fit.py`; ambas manos niveladas y con giro interior de ocho grados, suelo, marco y tercera persona. Primera persona simulada con traslación estable `(±0.5,-0.5,-0.66)`, como el taladro; evitar el golpe vanilla de picar y usar pose de dos manos en tercera persona desde el código.
- `python tools/preview_petroleum.py`: `build/petroleo/maquinas.png`, `motosierra.png`, `fluidos_materiales.png`, `comparativa.png`, ambas manos con madera a dos bloques y FOV 70, laterales, espalda, inventario y GIF de los estados/cadena/fluidos. Los GIF individuales `<fluido>_still.gif` / `_flow.gif` respetan los tiempos del `.mcmeta`; `fluidos.gif` es un muestrario conjunto de fotogramas. Previsualización con UV reales, rotaciones y búfer de profundidad.
- Integración y lista exacta de archivos: `build/petroleo/integracion.json` y `archivos.json`. Validar con `python tools/check_models.py` y `python tools/check_zfight.py chainsaw chainsaw_running ../block/oil_pump ../block/oil_pump_on ../block/refinery ../block/refinery_on`. Los scripts no abren el juego ni hacen commit/push.

- `tools/chainsaw_sounds.py <carpeta sounds>`: sonidos de la motosierra (`sounds/chainsaw/`: start, idle, cut, rev, stop) recortados de grabaciones reales CC0 de BigSoundBank (fuentes recortadas en `tools/sound_sources/bigsoundbank_*.ogg`; `--from <carpeta>` las vuelve a recortar de los originales). Escribe el OGG por trozos (libsndfile se cae con búferes largos).

## Devorador de Escoria (arte, 2026-11-14)

- `python tools/slag_devourer_gen.py`: genera únicamente `entity/client/SlagDevourerModel.java`, `SlagDevourerRenderer.java`, `textures/entity/slag_devourer{,_glow}.png` (128x128), `models/item/forge_heart.json` y su atlas `textures/item/gun/forge_heart.png`. Fuente editable de geometría y poses: `tools/slag_devourer_rig.py`. Siete segmentos que se estrechan hacia la cola, catorce garras articuladas, ocho mandíbulas radiales, garganta hueca de trituración, blindaje de escoria y juntas luminosas. El Núcleo de Forja es un objeto mecánico 3D pequeño, con engranaje abierto y corazón al rojo, sin predicados. No toca el Fundidor, lógica, registros, datos ni botín.
- Registrar capa **`SlagDevourerModel.LAYER`** (`tecnocinetico:slag_devourer#main`) con **`SlagDevourerModel::createBodyLayer`**, y renderer **`SlagDevourerRenderer`**. Su constructor recibe `EntityRendererProvider.Context`. El renderer ya aplica escala **2**; no duplicarla. Longitud aproximada de siete bloques; la colisión sigue siendo la de la entidad. El área de culling se amplía solo para que la cola siga visible cuando la cabeza queda fuera de pantalla.
- `attack`: BITE=1 abre/cierra corona y adelanta cabeza; CHARGE=2 encoge segmentos y levanta cabeza; RUSH=3 se estira y ondula rápido (no depende del sentido del contador `windup`); SPIT=4 retira y adelanta la boca elevada; BURROW=5 baja la cabeza y hunde cuerpo; EMERGE=6 no se dibuja mientras `burrowed`; SUMMON=7 abre las placas y rejillas. `exposed` en superficie deja cuerpo caído y coraza abierta; el núcleo y las juntas usan una capa `eyes`, más brillante expuesto/enfadado. La marcha amplifica `limbSwingAmount` para que se lea con la velocidad lenta del jefe. Recuperación visual por entidad mediante `WeakHashMap`, sin lógica de daño o partículas.
- **Bajo tierra no dibuja nada:** `shouldRender` devuelve false con `burrowed()`, `render` también lo comprueba y deja sombra de radio cero; el modelo y la capa emisiva tienen sus propias guardas. La entidad actual reaparece directamente expuesta: las vistas de EMERGE muestran solo suelo y jugador, y `expuesto.png` muestra la salida aturdida. La boca durante SPIT queda aproximadamente a 2,4 bloques delante y 1,9 de alto, cercana al origen actual de proyectiles (2,5 / 2,0); no se cambia la IA.
- `python tools/preview_slag_devourer.py`: exporta el rig real y sus UV, aplica las mismas curvas de Java y comprueba caras coplanares en las **16 poses**. `build/devorador/comparativa.png`, PNG de reposo/aviso/impacto/expuesto, frontal/lateral/espalda, `marcha.gif`, y `forge_heart.png` (inventario, mano y suelo). Jugador de 1,8 m en el mismo espacio 3D; render con búfer de profundidad. Integración exacta, archivos y auditoría: `integracion.json`, `archivos.json`, `auditoria_poses.json` en esa carpeta.
- Validar JSON con `python tools/check_models.py` y el objeto con `python tools/check_zfight.py forge_heart`. Estos generadores no abren el juego ni hacen commit/push. Registro, rareza épica, botín, revisión Java y GameTests corresponden a Claude.

## Lanza Térmica de Plasma Incendiario (arte, 2026-11-14)

- `python tools/thermal_lance_gen.py`: genera los tres modelos `thermal_lance`, `thermal_lance_firing`, `thermal_lance_overheated`, su atlas compartido `textures/item/gun/thermal_lance.png` y todos los recursos de Plasma Incendiario mediante `igneous_plasma_art.py`. Predicado `tecnocinetico:lance_state`: 0 apagada, 1 disparando, 2 sobrecalentada. Overrides ascendentes 1/2 y variantes sin overrides propios. Inventario 3D ajustado con `gui_fit.py`; display idéntico en los tres estados.
- Emisor metálico permanente con conducto abierto y anillos de enfoque; no hay cristal ni otro consumible. El arma solo quema Plasma Incendiario: depósito naranja incandescente con emisión por caras Forge. Reutiliza el `forge_heart` aprobado a escala .48, sin modificar su modelo o textura. Estado 1 enciende núcleo, intercambiador, anillos y bordes de aletas; estado 2 deja las aletas completas al rojo. Emisión mediante `forge_data` por cara (`block_light=15`, `sky_light=15`, `ambient_occlusion=false`), sin renderer propio ni luz de bloque.
- Retirados expresamente `models/item/piroxite_lens.json`, `textures/item/piroxite_lens.png` y `models/item/thermal_lance_no_lens.json`. El generador elimina únicamente esos tres recursos y sus vistas obsoletas en `build/lanza/`, sin borrar carpetas. No vuelve a crear el estado 3 ni la lente; la lista se guarda en `borrados.json`.
- Boca original **sin cambios**: `(8,13,-14.18)`, frente `(0,0,-1)`. También permanecen iguales las coordenadas transformadas de primera/tercera persona y ambas manos. `build/lanza/boca.json` documenta puntos tras display, cámara en reposo, hueso del brazo y referencia de palma. Todas las unidades son píxeles (16=1 bloque).
- Primera persona: pose estable de reposo `(±0.5,-0.5,-0.66)`, convergencia interior de ocho grados y sin golpe de brazo vanilla. Tercera persona: display del taladro aprobado; pose `CROSSBOW_HOLD`. Para el rayo usar el punto raw con `HandMuzzleGeometry.tip` y la pose antes de `renderItem`. En mundo, convertir con `MuzzleProjection.toWorldView` y la rotación inversa de vista, como `ClientWeaponEffects.capture`, antes de sumarlo a la cámara. No aplicar display dos veces. Solo el estado 1 emite rayo. Humo de sobrecalentamiento a cargo del código: origen raw `(8,19.15,10.8)`, dirección `(0,1,0)`.
- `python tools/igneous_plasma_art.py` regenera por separado únicamente los nuevos recursos de plasma. `textures/block/igneous_plasma_still.png`: 16x128, ocho cuadros 16x16 a tres ticks; `igneous_plasma_flow.png`: 32x128, cuatro cuadros 32x32 a dos ticks. Ambos tienen `.mcmeta` con interpolación y campos periódicos que generan remolinos naranja/amarillo. Opaco, con tinte blanco `0xFFFFFFFF`; luz 8 sugerida en `FluidType`, a cargo de Claude. No modifica petróleo, gasolina ni combustible cinético.
- Cubo: textura plana 16x16 `textures/item/igneous_plasma_bucket.png`. **El generador conserva el JSON actual del cubo**: Claude debe poner `parent=minecraft:item/generated` y `textures.layer0=tecnocinetico:item/igneous_plasma_bucket`. Célula: `models/item/plasma_cell.json`, `textures/item/plasma_cell.png`, arte plano 16x16 con la misma carcasa/contactos que `kinetic_fuel_cell` y líquido naranja. Sin predicados.
- `python tools/preview_thermal_lance.py`: `build/lanza/estados.png`, `primera_persona.png`, `tercera_persona.png`, `inventario.png`, `plasma.png`, vistas de cada estado/lado/boca y manos con marcador de alineación. GIF de plasma en reposo/flujo a los tiempos reales del `.mcmeta`; `estados.gif` es una comparación de los tres estados. Geometría, texturas y UV reales con búfer de profundidad.
- Contratos y archivos: `build/lanza/integracion.json`, `boca.json`, `archivos.json`, `borrados.json`. Validar con `python tools/check_models.py` y `python tools/check_zfight.py thermal_lance thermal_lance_firing thermal_lance_overheated`. No modifica Java, registros, recetas, traducciones u otras armas; no abre Minecraft ni hace commit/push.

## Rayo y partículas de la Lanza Térmica (arte propio, 2026-11-14)

- `python tools/thermal_lance_fx.py`: genera `textures/effect/thermal_beam.png` (RGBA 32x128), una franja vertical con núcleo blanco-amarillo continuo, halo naranja/rojo, filamentos y ondulación de plasma. U recorre la anchura; V, la longitud. Repetir y desplazar V en código (sin `.mcmeta`); extremos V idénticos y dos columnas completamente negras/transparentes a cada lado. Usar filtrado lineal y muestreo U clamp / V repeat.
- El rayo tiene **RGB premultiplicado y alfa de cobertura**: mezcla recomendada **ONE,ONE** (aditiva), fullbright y color de vértice blanco. `SRC_ALPHA,ONE` también lo dibuja, pero multiplica la cobertura otra vez y estrecha/atenúa el halo. No aplicar esta recomendación a las partículas: sus PNG son RGBA recto.
- Dieciséis PNG originales de **16x16**, un archivo por fotograma en `textures/particle/`: `heat_spark_0.png` a `heat_spark_3.png` (chispa alargada que enfría), `molten_drop_0.png` a `molten_drop_3.png` (gota con bulbo y cola, de naranja a rojo oscuro), `heat_flash_0.png` a `heat_flash_3.png` (destello y onda irregular expansiva), `heat_haze_0.png` a `heat_haze_3.png` (calima gris cálida que crece y disipa). Ninguno copia texturas vanilla. Mantienen un borde transparente para evitar cuadros y sangrado del atlas.
- IDs de sprites para las listas `textures` de partículas: `tecnocinetico:heat_spark_0`…`_3`, `tecnocinetico:molten_drop_0`…`_3`, `tecnocinetico:heat_flash_0`…`_3`, `tecnocinetico:heat_haze_0`…`_3`. Para los tres primeros, alfa normal o aditivo y fullbright; para `heat_haze`, **alfa normal SRC_ALPHA,ONE_MINUS_SRC_ALPHA y luz ambiental**, pues el aditivo no puede oscurecer el fondo. El flash ya se expande dentro de la textura: mantener el quad estable si se desea esa expansión exacta.
- Vistas en `build/lanza_fx/`: `rayo.png` (textura y franja estirada/repetida con mezcla aditiva sobre tres fondos), `rayo_flujo.gif`, `particulas.png` (cuatro familias por cuatro fotogramas sobre fondo oscuro y claro), GIF individuales y `comparativa.png`. El script comprueba tamaño, borde transparente, cierre V, núcleo continuo, fotogramas diferentes y desvanecimiento final; genera `validacion.json`, `integracion.json` y `archivos.json`.
- Solo arte: no cambia modelos, boca, combustible, Java, registros, movimiento, emisión ni JSON de tipos de partícula; no añade pieza separable para recarga. Claude conecta la textura del rayo y los sprites, define tamaño/orientación/gravedad/duración y anima la recarga en código. No abre Minecraft ni hace commit/push.

## Generador de Combustible, equipo de Inercita y Bala normal (arte, 2026-11-14)

- `python tools/lote_inercita_gen.py`: regenera exclusivamente este lote, sin ejecutar los generadores globales de armas, munición o armaduras. Generador `fuel_generator`: blockstate con `facing=north|east|south|west,powered=false|true`; modelos `models/block/fuel_generator{,_on}.json`, objeto 3D `models/item/fuel_generator.json` y atlas `textures/block/fuel_generator.png`. Motor aleteado con bujía/cable, depósito rojo y manguitos, radiador, volante, soportes de goma, bornes cerámicos y escape hueco. Encendido: testigo verde y radios del volante girados 22,5 grados. Frente -Z, rotaciones 0/90/180/270, volumen de un bloque, `cutout` y `noOcclusion`. Origen de humo local `(12,16.2,11.8)` px, dirección `(0,1,0)`; girarlo con `facing` alrededor de `(8,8,8)`. Humo/FE/combustible e interfaz a cargo de Claude.
- (Las herramientas de inercita que generaba este lote se retiraron el 2026-11-14 a petición del usuario; `tools()` ya no se llama.)
- (Diseño ANTIGUO; desde el 2027-01-01 la armadura sale de `tools/inercita_armor_gen.py`.) Armadura: fuente `tools/inercita_equipment_rig.py`, llamada también por el set `inercita()` de `tools/armor3d_gen.py`. Genera `armor_models/inercita.json`, `textures/models/armor/3d/inercita.png` (128x128) y los cuatro modelos de objeto `inercita_helmet`, `inercita_chestplate`, `inercita_leggings`, `inercita_boots`. Noventa y siete cubos: casco con rendija/cresta/mentonera, coraza laminada, refuerzos técnicos, cintura articulada, mangas y amortiguadores de goma, rodilleras y botas con hueco real entre los pies. Mantiene las cuatro ranuras y los seis huesos/pivotes de `Armor3DModels`. UV compartidas entre cajas de igual material/tamaño; zona gris de referencia reservada; modelos de inventario y mano ajustados con `gui_fit.py`.
- La entrada global de armaduras conserva el diseño y los encuadres nuevos de Inercita, sin alterar las funciones de otros sets. Para regenerar solo el lote, usar `lote_inercita_gen.py`. Para comprobar únicamente la entrada antigua sin reescribir los demás sets: importar `inercita`, `write` e `item_models` de `armor3d_gen`, construir ese set y llamar a esas dos funciones.
- **Primera persona con la armadura puesta:** el cliente actual carece de un hook `RenderArmEvent` para las mangas de `Armor3DModels`. Los modelos se revisan puestos en tercera persona y en marcha, y cada pieza como objeto en ambas manos. `mangas_referencia_primera.png` es una referencia geométrica etiquetada, no una captura de una función ya integrada. Para mostrar las mangas equipadas en primera persona, Claude debe conectar el brazo del modelo CHEST de Inercita a la pose del brazo del jugador. No se modifica Java en este lote.
- Munición cinética encontrada: **`models/item/kinetic_round.json`**, textura **`textures/item/gun/kinetic_round.png`**. Ese ID ya representa un paquete de **seis balas**; no existe otro `kinetic_round_pack` separado. Su equivalente nuevo es **`models/item/standard_round.json`** con **`textures/item/gun/standard_round.png`**: mismos elementos, UV, transforms y encuadre; conserva latón y cambia cian a plomo gris, sin capa emisiva. Los archivos de `kinetic_round` y los cargadores aprobados permanecen intactos. No hace falta otro ID de paquete.
- `python tools/preview_lote_inercita.py`: `build/lote_inercita/comparativa.png`, `generador.png`, `herramientas_inventario.png`, `herramientas.png`, `armadura_puesta.png` (antes/frente/espalda/marcha), `armadura_objetos.png`, `municion.png`; PNG individuales de inventario, suelo, ambas manos FOV 70 y tercera persona sobre jugador equipado. Usa las caras/UV reales y búfer de profundidad; herramientas planas con borde de `item/generated` y transforms vanilla verificados en el JAR local de Minecraft 1.20.1. Referencias anteriores en `antes/`, sin modificar archivos aprobados ajenos al lote.
- Contrato exacto y archivos: `build/lote_inercita/integracion.json`, `archivos.json`. Validar con `python tools/check_models.py` y `python tools/check_zfight.py standard_round inercita_helmet inercita_chestplate inercita_leggings inercita_boots ../block/fuel_generator ../block/fuel_generator_on`. No se abre Minecraft, no se hace commit/push y no se modifica Java, recetas, datos, traducciones o interfaces.

## Auditoría de recetas (`tools/recipe_audit.py`)
1. `set TECNO_AUDIT=1` y `gradlew runGameTestServer`: la prueba `RecipeAuditGameTests` vuelca todas las recetas que tocan el mod (mesa, hornos, cortapiedras y las de máquinas, prensas y ensambladores, que están en Java) a `run/recipe_audit.json`.
2. `python tools/recipe_audit.py [salida.txt]`: coste de cada objeto en "lingotes de hierro equivalentes" (receta más barata), cuántas recetas lo usan, objetos sin origen y objetos que nada usa. Los valores de los materiales base están en `BASE` al principio del script.

## Banco de rendimiento
`set TECNO_BENCH=1` y `gradlew runGameTestServer`: `BenchmarkGameTests` escribe en el log ("[Banco]") los µs por tick de cada mob y máquina, y muestras de la pila de los más caros y de la generación de chunks.

## Auditoría de combate (`tools/combat_audit.py`)
`set TECNO_AUDIT=1` y `gradlew runGameTestServer` (la prueba `CombatAuditGameTests` vuelca vida, armadura, dureza y daño de todos los enemigos, también los vanilla mejorados, a `run/combat_audit.json`); luego `python tools/combat_audit.py`. Por etapa (tier 1-3) cruza armaduras y armas de esa etapa con sus enemigos: golpes de cada ataque que aguanta el jugador y segundos para matarlos con balas normales y cinéticas (acertando todo y sin recargar: el real es 2-3 veces más). Los ataques especiales están copiados en `ATTACKS`.

## Auditoría de progresión (`tools/progression_audit.py`)
`set TECNO_AUDIT=1` y `gradlew runGameTestServer`: `RecipeAuditGameTests` escribe `run/recipe_audit.json` y `OreAuditGameTests` cuenta las menas de 10x10 chunks recién generados en una zona al azar de cada dimensión (el End en islas exteriores; `the_end_centro` es la isla central) -> `run/ore_audit.json` (media por chunk; ojo: una sola zona, varía bastante entre pasadas). Luego `python tools/progression_audit.py`: para cada etapa (`KITS`) descompone armas, armaduras y máquinas en materias primas por la receta más barata (la de `recipe_audit.py`) y lo divide por lo que da cada chunk (`ORE`: menas y objetos por bloque) -> chunks a minar, con laboratorio (x3) y solo con horno (x1). Referencias: armadura de diamante y set de netherita.

## Medir FPS en el juego (`/tecnoperf arena` + `/medirfps`)
En `runClient`, con trucos: `/tecnoperf arena` pone delante una cuadrícula con todos los mobs del mod y las variantes de Nether/End (sin IA, invulnerables; `/tecnoperf limpiar` los quita). Mirándolos, `/medirfps 20` (comando de cliente, `client/RenderProfiler`) mide durante 20 s: microsegundos de render por mob (modelo + capas, en el hilo de render; el dibujo en la GPU no entra), tiempos de fotograma (media, p95, p99) y partículas vivas. Escribe `run/tecnoperf.txt`. Sirve también sin la arena (disparando, en una ciudad, con armadura en tercera persona: el jugador sale como `minecraft:player`).
`/tecnoperf censo [radio]` (128 por defecto): mobs cargados alrededor, contados por tipo, y cuántos son animales (para comprobar qué aparece en cada bioma).
`/tecnoperf arena <distancia>` pone la arena más lejos (para medir el detalle por distancia) y `/medirfps <s> sin_detalle_distancia` mide con `ModelLod` apagado y escribe `run/tecnoperf_sin_detalle.txt` (con él encendido, `run/tecnoperf.txt`).

## Guía de progresión (`tools/guide_gen.py`)
`python tools/guide_gen.py`: regenera los logros de la guía, `assets/tecnocinetico/guide/steps.json`, la etiqueta `guide_power_sources` y los textos es/en (y ejecuta `sync_lang.py`). Para añadir un paso: un `dict(id, icon, items|all|tag|dim|impossible, recipe, frame, es=(título, qué, dónde, para qué), en=(...))` en su etapa de `STAGES`. Los ids de objetos deben existir (si no, el logro no carga: comprobar con `runGameTestServer`).

## Estructuras en mundos normales (`tools/vanilla_structure_tags.py`)
`python tools/vanilla_structure_tags.py`: añade a las etiquetas `has_structure/*` los biomas vanilla equivalentes según `ModBiomes.VANILLA_TO_MOD`. Ejecutarlo al crear una estructura nueva del Overworld o al cambiar el mapa de biomas. Lo comprueba el GameTest `vanillaWorldHasModStructures` (añadir ahí la estructura nueva).


## Saqueadores y sitios del yermo (`tools/bandit_gen.py`, `tools/wasteland_sites_gen.py`)
- `python tools/bandit_gen.py`: texturas `textures/entity/bandit/*.png` (piel 64x64 + muestras de material), `entity/client/BanditLayers.java` y la hoja de vista previa `build/bandit/bandidos.png` (la vista previa pega la capa exterior de la piel y compensa las caras invertidas del renderizador; la textura del juego no cambia). Las piezas opcionales de cada aspecto están en `VISIBLE` (igual que en `BanditModel`).
- `python tools/wasteland_sites_gen.py` (desde `tools/`): JSON de estructura, structure_set, etiqueta de biomas y botín de los sitios del yermo; al final llama a `vanilla_structure_tags.py`.
- Vista previa del fortín: `python tools/render_dump.py build/bandit/fortin.png run/gametest_dump/bandit_camp.txt` tras `runGameTestServer`.

## Armas de fuego y munición con Create (`tools/firearms_gen.py`)
- `python tools/firearms_gen.py`: texturas y modelos de Mecanismo de Disparo, Cañón y Cañón Reforzado (vista previa `build/firearms/piezas.png`), modelos de la munición a medio montar, recetas de mesa de las armas de fuego de nivel 1-2 y sus piezas, recetas de Create en `recipes/create/` y nombres (llama a `sync_lang.py`). Las armas de nivel 3 están en `AssemblerRecipes.java`.

## Bastiones (`tools/bastion_gen.py`)
Pinta las texturas de los Guardias del Bastión (`textures/entity/bastion/guard_crossbow.png`, `guard_blade.png`, 64x64 con el mapa UV de `BastionGuardModel`, descrito en el script) y el pañuelo verde de los comerciantes (`scarf.png`, sobre la túnica del aldeano vanilla). Vista previa plana en `build/bastion/bastion.png`. Verde = Bastiones (cian es la cinetrita; rojo, el Capataz).

## Máquinas del Capataz (`tools/capataz_gen.py`)
Pinta el Espectador (`textures/entity/capataz/spectator.png` + `spectator_glow.png`, 32x32 con el mapa UV de `SpectatorModel`, descrito en el script) y genera una vista previa 3D en `build/capataz/spectator3d.png` con `render_model.py`. Estilo del Capataz: grafito, acero y LED rojo.

## Lore en PDF (`tools/lore_pdf.py`)
Convierte `../LORE.md` (raíz del repo) en `../Tecnocinetico_Lore.pdf` con reportlab (títulos, listas, citas, tablas; fuentes Georgia/Segoe de Windows; franja roja del Capataz). Ejecutar tras cambiar `LORE.md`. Para ver páginas: `pymupdf` (`fitz`) → PNG.

**Ojo:** ejecutar `overworld_sites_gen.py` (o `wasteland_sites_gen.py`) solo reescribe `tags/worldgen/biome/has_structure/*` sin los biomas vanilla que añade `vanilla_structure_tags.py`: después, restaura esas etiquetas con `git checkout` o ejecuta también ese script.

## Nodos de la red (`tools/network_nodes_gen.py`)
Estructuras `node_*`, sus `structure_set` en anillos concéntricos (distancias 8/14/20/27: mismo rayo desde (0,0), radios proporcionales), etiquetas de biomas (`node_*` y `node_*_preferred`), y el bloque Núcleo de la Red (textura, modelo, estado). Ejecuta `vanilla_structure_tags.py` al final.

## Arco de Poleas (`tools/compound_bow_gen.py`)
Modelo 3D con gunkit en el plano del arco de Minecraft (diagonal; copia su vista en la mano), 7 estados (reposo y 6 de tensado `compound_bow_pull1..6` con overrides `pulling`/`pull`): la muesca solo retrocede y las poleas giran 22,5° por paso (radio y perno). Cada mitad de la cuerda son 1-2 tramos con ángulos múltiplos de 22,5° que llegan justo a la muesca (`string_half`). Icono plano de la Flecha de Chatarra. Ajusta el inventario con `gui_fit.py` y deja la vista previa en `build/compound_bow_preview.png` (el astil puede no verse en algún paso por la heurística del renderizador). **Solo el objeto** (inventario, tercera persona): la primera persona la dibuja `CompoundBowFp` con piezas de `fp_guns_gen.compound_bow_fp` (arco vertical, textura propia `item/gun/compound_bow_fp.png`; la cuerda es una pieza `line` que el animador estira entre poleas y muesca). Vista previa: `fp_preview.py cb`.

## Prensa de Ensamblaje (`tools/assembly_press_gen.py`)
Textura de la prensa manual (tier 1) pintada por cara a 1 px por unidad en un atlas 64x64, con el modelo de 5 piezas y UV limpios. `preview` compara los tres estilos (`build/press_styles.png`); `scrap` es el elegido por el usuario (2026-12-23), `alloy` y `forge` quedan como alternativas.

- **Módulos de armas nuevos** (`weapons_gen.py`, `module_parts`): tras generarlos, ajusta su vista de inventario una vez con `python tools/gui_fit.py src/main/resources/assets/tecnocinetico "y-135;x30" module_<id>` (si no, se ven mal en el inventario). Vista previa de inventario: `render_model.py <assets> out.png module_<id>@gui`.

## Armas animadas por piezas (`tools/fp_guns_gen.py`, `tools/fp_preview.py`)
`fp_guns_gen.py` construye cada arma por piezas (`models/item/fp/<arma>_<pieza>.json`, textura `item/gun/<arma>.png` con gunkit) y su modelo de objeto como suma de piezas (más la variante de recarga). Los pivotes (dict `REV`) deben coincidir con la clase de animación (`client/fp/RevolverFp`). `fp_preview.py` dibuja la primera persona (poses de cadera, apuntar, disparo, sprint y recarga) en `build/fp_preview.png` repitiendo las cuentas de Java: si cambias poses en Java, cámbialas allí. Después: `check_models.py` y `gui_fit.py <assets> "y-90;z25" revolver revolver_open`.

## exo_gui_gen.py / exo_items_gen.py (Exoesqueleto)
- `python tools/exo_gui_gen.py [preview.png]` retoca `textures/gui/tactical_gear.png` (la que ya existe): hueco del marco (31,104), puerto de brazos (134,106) y hueco de la barra de batería (x 88-91, y 20-114). Coincidir con `TacticalMenu.POS` y `TacticalScreen`. Ojo: `tactical_gui_gen.py` está desfasado (la textura la retocaron después varios scripts); no lo ejecutes sin rehacer esos retoques.
- `python tools/exo_items_gen.py [preview.png]` dibuja los iconos planos de 32 px (marco Mk I, Servos de Fuerza) y sus modelos `item/generated`.

- `tools/exo_modules_gen.py [preview.png]` — iconos planos de los 15 módulos de clase (placa con franja del color de la clase y símbolo), del Bioescáner y de los marcos Mk II/III (a partir de los de `exo_items_gen.py`; ejecutar desde `tools/` o con `tools` en el path).
- `tools/exo_class_gui_gen.py [preview.png]` — dibuja los 3 puertos de clase (borde ámbar, marcas I/II/III) en `gui/tactical_gear.png`; después de `exo_gui_gen.py`.

## exo_frames_gen.py (exoesqueleto puesto)
- `python tools/exo_frames_gen.py [build/exo_frames.png]`: 12 modelos (4 clases x Mk I/II/III) en `armor_models/exo_frame_<clase>_mk<n>.json` y texturas en `textures/entity/exo_frame/` (+ `_glow`). Usa las piezas de `armor3d_gen.py`. Ranuras del JSON: `chest` = cuerpo, brazos y piernas (se ocultan con pechera / pantalones), `head` = mochila (visible con armadura; se oculta con gadget de espalda o élitros), `feet` = pies (se ocultan con botas o gadget de pies), `legs` = copia de codo y antebrazo para los brazos en primera persona (`client/ExoArmsClient`). `fp_preview.py exo` los muestra con varias armas. Con salida dibuja la hoja y otra `_armadura.png` con la armadura Militar Mk II.

## check_recipes.py (objetos sin receta ni explicación)
- `python tools/check_recipes.py`: lista los objetos del mod sin receta (JSON o en código), botín, página de JEI ni paso de la guía. Sale con 1 si hay alguno. Los de creativo, antiguos e internos están en `IGNORE`.

- **Guantes Cinéticos**: `python tools/gloves_gen.py` (modelos, vista de inventario y `build/gloves.png`); primera persona: `python tools/fp_preview.py gloves`.
- **Garra de la Draga**: `python tools/dredger_claw_gen.py` (modelo abierto/cerrado, piezas y `build/dredger_claw.png`); primera persona: `python tools/fp_preview.py claw`.

## Arenas del Nether
- `python tools/coolant_valve_gen.py`: válvula de refrigerante.
- `python tools/nether_arena_gen.py`: tubería, cuadro y broca de la perforadora, pisón y los cofres con los partes escritos.

## Lona Remendada
- `python tools/patched_canvas_gen.py`: textura, modelo, recetas y etiqueta `canvas_or_leather`.

- `tools/boss_loot_gen.py`: botín de los cofres de los sitios con jefe y premios de los juegos del Capataz.
- `tools/ores_gen.py`: texturas de las menas del Overworld (mapas de 16x16 en texto; ahí se retoca cada dibujo).
- `tools/metal_items_gen.py`: mineral en bruto, lingotes y pepitas (siluetas, tonos y paletas de cada metal). Para otro tono, cambia `PALETTES`/`INGOT_PALETTES`; `metals_gen.py` lo llama al final. `ores_gen.py` dibuja también las menas de piroxita y nulita (`OTHER`).

## La Draga (`tools/dredger_rig.py`, `dredger_gen.py`, `preview_dredger.py`)
- `python tools/dredger_gen.py`: genera `entity/client/DredgerModel.java` y `textures/entity/dredger{,_glow}.png` (128x128). La geometría está en `dredger_rig.py` (hombros y largo de los tramos deben coincidir con `entity/boss/DredgerPose.java`).
- `python tools/preview_dredger.py`: `build/draga/comparativa.png`, 12 poses. Compila `DredgerPose.java` suelto (no depende de Minecraft) y usa sus ángulos: para cambiar una pose, edita esa clase y vuelve a ejecutarlo.
- **Escopeta de Gravedad**: `python tools/gravity_shotgun_gen.py` (modelo, piezas, cartucho, anillo y `build/gravity_shotgun.png`); primera persona: `python tools/fp_preview.py gravity`. Sonido: `gravity_fire` en `sound_gen.py`.
- **Rifle de Antimateria**: `python tools/antimatter_rifle_gen.py` (modelo, piezas, ampolla, fogonazo y `build/antimatter_rifle.png`); primera persona: `python tools/fp_preview.py antimatter`. Sonidos: `antimatter_fire` y `annihilation` en `sound_gen.py`.
- **Rifle de Singularidad**: `python tools/singularity_rifle_gen.py` (modelo, piezas, munición, textura de la esfera y `build/singularity_rifle.png`); primera persona: `python tools/fp_preview.py singularity`; esfera en vuelo, abierta e implosionando: `python tools/preview_singularity.py` (copia la geometría de `SingularityRenderer`: si cambias uno, cambia el otro). Sonidos: `singularity_*` en `sound_gen.py`.
- **Lanzamisiles Pesado**: `python tools/heavy_launcher_gen.py` (modelo, piezas, misil, textura del humo y `build/heavy_launcher.png`); primera persona: `python tools/fp_preview.py heavy`; hongo: `python tools/preview_nuke.py` (`build/nuke_preview.png`, mismas fórmulas que `NuclearStrikeRenderer.cloud`: si cambias una, cambia la otra).
- **Emisor de Vacío**: `python tools/void_emitter_gen.py` (modelo, piezas, cápsula, piel de la burbuja y `build/void_emitter.png`); primera persona: `python tools/fp_preview.py void`. Sonidos: `void_emit` y `void_open` en `sound_gen.py`.

## El Supresor (`tools/suppressor_rig.py`, `suppressor_gen.py`, `preview_suppressor.py`)
- `python tools/suppressor_gen.py`: genera `SuppressorModel.java`, `ContainmentAnchorModel.java`, `SuppressorPose.java`, las texturas y brillos de los dos (128x128) y `build/supresor/comparativa.png`. El atlas va casi lleno: una pieza nueva debe usar un material compartido (`SHARED`) o repetir medidas.
- `python tools/preview_suppressor.py --ataques`: `build/supresor/ataques.png`, cada ataque preparado y en el golpe.

## Mina de Contención
- `python tools/containment_mine_gen.py`: texturas y modelos de conductos, compuerta y luz de emergencia, datos de mundo y botín de los cofres.
- Vista previa: tras `runGameTestServer`, `python tools/render_dump.py build/mina.png --cut=46,62 --maxy=20 run/gametest_dump/containment_mine.txt` (`--cut=X,Z` quita las paredes de delante).

## dummy_gen.py
- `python tools/dummy_gen.py [--previa]`: textura e icono del Maniquí de Práctica; con `--previa`, `build/jefes/maniqui.png`.
