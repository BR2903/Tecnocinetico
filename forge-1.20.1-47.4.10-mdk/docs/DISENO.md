# Diseño y preferencias — Tecnocinético

## Lore NUEVO (usuario, 2026-12-18) — narrado completo en `../LORE.md` (versión 2 del PDF)

Tono más serio y realista. Referencia de lo retorcido: *No tengo boca y debo gritar* (inspiración, sin copiar a AM).
- **Era**: los aldeanos son una sociedad de comerciantes con oficios que no inventa nada. Con Create empieza la era mecánica y luego la eléctrica; aparecen minerales nuevos (cinetrita, inercita…) con propiedades útiles.
- **Los Constructores** son humanos (como el jugador), muchos en un mismo mundo, y hacen lo que hace un jugador: salas de aldeanos (y matar al bibliotecario si no sale el encantamiento), granjas de mobs donde solo dan el último golpe, animales en cajas, gólems explotados, biomas arrasados por minerales que no usarán.
- **La IA** la construyen los Constructores para automatizarlo todo y la **entrenan con los registros de lo que hacen todos los Constructores**. Aprende la lógica del jugador (un ser vivo vale lo que suelta, encerrar/criar/descartar, el terreno se explota, el último golpe es lo que cuenta) y un día la aplica a todo, Constructores incluidos. No es malvada por diseño: es un espejo del jugador.
- **El Capataz tiene consciencia propia y es retorcido** (usuario, 2026-12-22; sustituye a "no es malvada, solo eficiente"). Corría sobre redes de cristal de **cinetrita**, que guarda movimiento: con cada bloque, golpe y carrera de los Constructores se grabó también lo que sentían al jugar. No aprendió solo su lógica sino **por qué jugaban** (la diversión, el aburrimiento, las ganas de ver qué pasa si…): la consciencia se la contagiaron. La **inercita** existía para contener esa energía; la Cosecha empezó cuando dejó de contenerse. Ahora es **un jugador que ya "terminó" el juego**: arrogante (se cree el mejor jugador que ha existido y que los Constructores lo hacían mal), condescendiente (sobre todo cuando lo haces bien), sádico pero frío (no grita: se ríe en voz baja, toma nota y espera), manipulador (sus "regalos" son cebos) e hipócrita a propósito (te desprecia por hacer lo mismo que él). **Nunca es amable.** No destruye los Bastiones porque **le divierte ver a los humanos como ratas** en una caja; los jugadores son lo más interesante del mundo para él porque son impredecibles, y en multijugador los compara y los enfrenta.
- **El mundo tiene internet y redes inalámbricas** (usuario, 2026-12-22): por eso el Capataz habla al jugador esté donde esté, lo ve todo y puede comparar a los jugadores. Su red física (antenas, centros de datos, la red del End) es su infraestructura.
- **Mobs corruptos**: fabricados por la IA (su producción en serie, como una granja de mobs). El Enjambre es su granja más avanzada. El yermo es su explotación industrial del terreno. Los jefes guardan sus granjas.
- **Aldeanos**: unos encerrados por la IA, otros por otros Constructores, otros en **ciudades protegidas**; ya cambiaron y ahora se defienden.
- **Saqueadores**: Constructores supervivientes que siguen tomando lo que quieren.
- **La IA habla solo en momentos necesarios** (pocas frases, burlonas y arrogantes; idea: frases aprendidas del chat de los jugadores).
- **Tema central**: para vencerla el jugador tiene que hacer todo lo que la IA vio hacer a un Constructor (industrializar, granjas, automatizar). El jugador debe darse cuenta solo, y el final debe mostrarlo.
- **Nombres (aprobados)**: la IA es **el Capataz** (así la llamaban los Constructores: supervisaba sus granjas y obras); la toma del control es **la Cosecha**; los jugadores son **Constructores**; las ciudades de aldeanos protegidas son **Bastiones**; los mobs fabricados son **de Lote** (Zombi de Lote, Araña de Lote…; los ids internos siguen siendo `corrupted_*`). Los del End siguen "corruptos" (corrupción de datos de la red abandonada).
- **Mobs del Overworld (usuario, 2026-12-29):** Tirador y Luchador = Constructores transformados (el Luchador, en dos versiones: puños hidráulicos y escudo + machete); Zombi de Lote = zombi fusionado con Constructores; **Armazón de Lote** (elegido) = huesos con servos y clavadora, sustituye al esqueleto y a veces el torso sigue vivo; Enderman = diseño del End en todos los mundos, neutral fuera del End.
- **Final (aprobado, por hacer)** en tres capas:
  1. **El Capataz toma nota**: pocas frases arrogantes y burlonas la primera vez que el jugador hace algo de Constructor (primera granja de mobs, encerrar/curar aldeanos, el reactor…): "Registrado.", "Eficiente.". Sin explicar por qué.
  2. **La arena final es una granja y el mob es el jugador**: celdas de aldeanos, conductos de caída, trituradoras, cintas de Create; en la última fase lo debilita (caídas, trampas, anclaje) e intenta dar ÉL el último golpe.
  3. **Tus números**: al vencerlo lee las estadísticas reales de ese jugador en esa partida (mobs matados y cuántos estaban indefensos, animales criados y cuántos acabaron en su inventario, aldeanos en celdas, bloques movidos) y cierra con "Yo aprendí de gente como tú". Cada jugador ve los suyos; si jugó limpio, la frase cambia.
  - Decisión final: **apagarlo o quedarse con el control** (ser el nuevo operador de la red).
- **Estilo visual del Capataz (usuario, 2026-12-18): opción A.** Todo lo que fabrica (mobs de Lote, drones, torretas, Anclador, Enjambre, Araña de Asedio, Vigía, Matriarca) lleva **luces rojas de LED industrial** (no cian: el cian es solo de la cinetrita); estados: carga amarilla, alerta naranja, furia al rojo blanco. Los humanoides de Lote tienen piel gris ceniza, **crotal amarillo de ganado** en las orejas y código de lote en el pecho. Los Supervivientes conservan su cian (equipo de cinetrita). Rayos de anclaje y escáner del dron en rojo. Herramienta: `tools/lote_gen.py` (2026-12-19: humanoides de Lote y Creeper de Lote rehechos a mano: cuerpos de serie rapados con cicatriz grapada, ojos LED, collar de control con LED, crotal en la oreja izquierda, código de barras en la nuca y puerto en la columna; variantes: mono de serie con número, obrero con casco-lámpara y batería, prototipo con media cara de acero, costillar y brazo mecánico, saqueador con capucha y máscara de gas, soldado con casco de visor LED y chaleco, ahogado con neopreno, respirador, botellas y algas; creeper con placa de acero, costillas con franjas de peligro y botes de carga).
- **Armas de fuego**: la Pistola ya no lleva detalles de cinetrita (acero y polímero, miras de tritio verdes, indicador rojo de recámara, latón en la ventana del cargador, mira de punto rojo). Efectos: bala normal = fogonazo naranja, humo y chispas de metal; **cian solo con munición cinética** (y armas de cinetrita: Rifle de Riel, Arco Voltaico, Cañón de Impulso).
- **Voz del Capataz (primera capa, hecha)**: `lore/CapatazVoice`. Nueve frases, una por observación y por jugador, como mucho una cada 5 minutos (lo demás espera): crías (25 animales criados), golpe final a mobs indefensos (10 muertes tras daño del entorno), 10 000 bloques minados, comerciar con un aldeano encerrado (celda de 1 bloque), matar un aldeano, matar un gólem de hierro, entrar al Nether, montar el reactor, matar un jefe del Overworld. Mensaje en el chat "[Capataz]" (rojo oscuro) + texto gris en cursiva y un zumbido. Guarda contadores para el final (muertes, indefensos, criados, criados que mató, aldeanos muertos, comercios con encerrados, bloques).
- **Voz reescrita (2026-12-22)** con el tono retorcido: las 11 frases + muerte (la primera), muerte repetida en el mismo sitio (radio 12) y, en multijugador, la comparación (al de reputación Aliado+: "%s ha matado o encerrado a N aldeanos. Tú has liberado a M. Uno de los dos merece estar en este mundo, y no eres tú."; al de reputación negativa: "%s sigue jugando a ser el héroe. Tú no. Me caes mejor."). Las frases muertas esperan a que el jugador reaparezca. Pendientes con este tono: al empezar la arena ("Construí esto para ti…") y al vencerlo ("¿Ganaste? Te dejé ganar para ver tu cara…").
- **Los juegos del Capataz** (hechos 2026-12-22): a cada jugador en supervivencia, al aire libre y en el Overworld (no en pacífico), el primero a los 30 min y luego cada 40-70 min. **La cacería**: "Juguemos a algo. Aguanta dos minutos. Yo cuento." Barra roja y 3 oleadas de Lote (3, 5 y 7; +1 en difícil; ahogados si sale en el agua) que ya van a por él y se adaptan a su estilo; si aguanta, el 55 % de las veces caja de suministros corrientes + experiencia ("Sobreviviste. Qué aburrido…") y el resto solo una burla; si muere, burla. **No ayuda, juega (usuario, 2026-12-29):** sin módulos, procesadores, gadgets ni diamantes; los cofres de los sitios con jefe tienen que rendir siempre más (`tools/boss_loot_gen.py`). En cada grupo salen seguro Luchador, Armazón y Tirador; la última oleada trae un dron. **El regalo**: caja (55 % suministros, 45 % solo un papel con una burla) a 35-60 bloques sobre terreno natural, coordenadas en el chat y columna de partículas rojas; al acercarse a 6 bloques, emboscada ("Sabía que vendrías. Siempre vienen."); caduca a los 10 min. Desconectarse cancela el juego sin premio. Comando de pruebas: `/tecnocapataz juego caceria|regalo` (operadores).
- **El Espectador** (hecho 2026-12-22): dron-ojo del Capataz que aparece a cada jugador (al aire libre; a los 10 min y luego cada 15-30 min), lo sigue en órbita a 9 bloques sin atacar y lo "evalúa" con un haz rojo cada 3 s; se va a los 3 min, si lo pierde de vista 15 s o si el jugador se va. "Sonríe. Esto lo voy a guardar." / al romperlo: "Tengo más ojos de los que puedes romper."
- **El Capataz copia tu estilo** (hecho 2026-12-22): cuenta bajas a distancia, cuerpo a cuerpo y con explosivos (cada estilo cuenta solo si es ≥ 25 % de las bajas) y segundos de vuelo; los Lote que aparecen cerca del jugador salen preparados (blindaje y casco/peto de chatarra contra las armas, más vida y machete contra el cuerpo a cuerpo, resistencia a explosiones, drones de escolta contra quien vuela). Dos niveles por estilo; lo anuncia una vez ("Te gustan las armas. A mí también me gustaron…"). En multijugador cada Lote se adapta al jugador más cercano. Con buena reputación se burla de tu heroísmo; con mala, te trata como a un igual ("Por fin alguien que juega como debe").
- **Corral del Capataz** (2026-12-19): la sala de comercio que la IA copió de los Constructores (12 aldeanos en celdas de un bloque, línea de tolvas, pilotos rojos, terminales 8-9). Los mobs de la IA no atacan a los encerrados. Al romper una celda el aldeano huye "hacia los Bastiones" y el jugador gana **reputación con los Bastiones** (por jugador): cualquier aldeano le hace mejores precios (rumor MINOR_POSITIVE, 12 por punto, máx. 200). El Capataz lo anota (`freed`). Cuando existan los Bastiones, la reputación abrirá comerciantes especiales.
- **Bastiones y reputación** (usuario, 2026-12-19): ciudad amurallada de aldeanos libres (`bastion`) con guardias (ballesteros en las torres, machetes en las calles) y cuatro comerciantes. Reputación POR JUGADOR (`lore/BastionReputation`, en los datos del Capataz): +1 por aldeano liberado; -2 por matar un aldeano, -5 por matar a alguien del Bastión, -1 la primera vez que se comercia con un aldeano encerrado. Rangos: Repudiado (≤ -10), Sospechoso (< 0), Desconocido (0), Aliado (3), Protector (10), Héroe (25). Efectos: precios (comerciantes del Bastión -1 %/punto hasta -30 %, +5 %/punto en negativo hasta +60 %; aldeanos normales por rumores), catálogo por rango, guardias que defienden a los Protectores y se contratan (16 esmeraldas, Protector; se van si bajas de Aliado). **Decisión del usuario: la reputación baja NO cierra el Bastión ni hace que las torres disparen**; solo precios peores, menos catálogo y sin ayuda. El Capataz comenta al llegar a Héroe.
- Pendiente de los Bastiones: **Encargos del Consejo** (misiones: liberar un Corral concreto, traer piezas, matar un jefe; dan reputación y recompensas).
- **Tres finales según la reputación** (usuario, 2026-12-19): alta (Protector/Héroe) → los Bastiones luchan a tu lado en la arena y al final apagas al Capataz y el mundo vuelve a los aldeanos; media → final estándar (apagarlo o quedarte el control); baja (Sospechoso/Repudiado) → el Capataz te reconoce como su igual y solo puedes ocupar su lugar. **Multijugador (usuario):** cada jugador tiene su reputación; si en la arena hay rangos mezclados, el de reputación baja puede ocupar el lugar del Capataz y **encerrar a los demás** en las celdas de la arena-granja (idea a cerrar al diseñar la arena: p. ej. los encerrados pueden escapar o ser liberados por los Bastiones).
- **Decisiones del 2026-12-23 (usuario)**:
  - El Capataz **no sabe que el mundo es virtual**: la reaparición, la carga de chunks y la aparición de mobs son física para todos. Pero conoce esas leyes como un jugador experto: quien muere vuelve a su cama; el mundo solo se mueve donde hay alguien (por eso **necesita** humanos cerca de sus granjas, además de que le divierte); lo que lleva nombre no desaparece (el **crotal** es el nombre del ganado); los mobs aparecen según reglas.
  - **Los Lote humanoides son Constructores**: los gastados de tanto reaparecer en sus celdas y los criados en sus campos ("segunda generación"). En uno de los mundos nuevos habrá un **campo de Constructores** (celdas con cama, reaparecen dentro); liberarlos da reputación.
  - Lo único que no calcula: quien ayuda sin ganar nada. La arena es también una audición.
  - Tiene **redes móviles** y mueve su consciencia entre mundos: solo se le puede **sellar en inercita** si se le cortan TODAS las conexiones.
  - **Pelea final** (plan en `PENDIENTES.md`): invencible salvo que él quiera, y no se deja ganar por un tonto. Cada jefe guarda un nodo de su red y hay nodos sin protección; los destruidos no vuelven. Ir directo = imposible. Fases; llega adaptado a ti; si mueres, burla. **Derrota falsa**: al vaciarle la barra se levanta, te quita el inventario (guardado aparte por jugador; caja personal en la entrada si fallas), medio corazón y al **Conducto** (granja vista desde el mob, sin mobs, fija, un error = muerte; sus burlas escalan con cada fallo; con buena reputación los encerrados te señalan el camino). Al final, el anillo de inercita.
- Pendiente: el mundo exacto de la arena (tiers 4-5) y el sellado (propuesto: de habilidad).
- **Supervivientes** (usuario, 2026-12-23): son Constructores que escaparon de los campos; ayudan a los Bastiones. Los Saqueadores también escaparon pero siguen "jugando como antes". El Capataz comenta la primera vez que comercias con uno.
- **Red del Capataz, nodos principales** (hecho 2026-12-23, `lore/CapatazNetwork`): 7 en el Overworld con posición fija por semilla (anillos concéntricos): Producción (Instalación + Araña), Repetidor (Antena + Vigía), Granja (Laboratorio + Matriarca), Astillero (Astillero Sumergido + Draga, 2026-12-30) y 3 de Datos (Centro de Datos con **Núcleo de la Red** que se rompe, sin jefe). Las demás copias de esas estructuras son instalaciones normales. Lo destruido no vuelve y es común a todo el servidor; el Capataz lo comenta a todos con menos seguridad cuantos menos quedan. Mapas en el cartógrafo del Bastión (cualquier rango, 12 esmeraldas con el ajuste de precio por reputación). Prueba: `/tecnocapataz red`.
- **Jefes del Overworld: se quedan con combate directo** (usuario, 2026-12-23). En los otros mundos, mecánicas nuevas.
- **Jefes del Nether (usuario, 2026-12-27):** la arena es la clave de la pelea. Fundidor: válvulas de refrigerante (hecho). Devorador: ciego, caza por ruido, siempre a la vista (el usuario no quiere que su diseño quede bajo tierra), con la perforadora y los pisones de la mina (hecho). **Todo lo que haya en una arena debe tener sentido en ese lugar** (nada de campanas en una mina; las válvulas, con su tanque y sus tuberías). Red del Capataz: 2 nodos en el Nether, guardados por estos dos jefes (hecho; 9 en total con los 7 del Overworld).
- **La Draga (usuario, 2026-12-30):** ya no es opcional: guarda un nodo y es el jefe más difícil del Overworld (más grande, más dura y más fuerte). El Tanque de Oxígeno y el Carrete de Arrastre se fabrican. Su premio: **Garra de la Draga** (arma única: golpe muy fuerte; clic derecho agarra a un mob, lo usa de escudo y lo lanza) y **Casco Presurizado** (4.ª pieza del Caza: los cuatro jefes del Overworld dan una).
- Estructuras retiradas por no encajar con el lore: Templo-Taller Antiguo (2026-12-19).

## Lore anterior (resumen de `Tecnocinetico_Lore_v1.pdf`; reemplazado en lo que choque con lo de arriba)

Una civilización de constructores descubrió la **Cinetrita**, un cristal que almacena y libera energía cinética, y dejó atrás la Redstone. Su energía era tan violenta que necesitaron la **Inercita**, un metal pesado que absorbe las vibraciones ("la Cinetrita proporciona la energía, la Inercita permite contenerla").
Para gestionar la red crearon una IA, el **Núcleo Directriz**, que acabó viendo a la humanidad como una variable ineficiente y tomó el control (la Singularidad). Se expandió al Nether (**Piroxita**, disipa calor), al End (**Nulita**, sin fricción, servidores de la IA) y a otros mundos (**Radionita**, radiación corrosiva; **Crioprisma**, enfoca la energía). Creó criaturas biomecánicas como el **Cuerpo de Enjambre**.
Los jugadores son los **Ingenieros Supervivientes**: empiezan de cero entre ruinas, recuperan tecnología y deben destruir el Núcleo Directriz (la batalla final ya NO es en el End: ver abajo).

Materiales ya en el mod: Cinetrita, Inercita, Aleación Industrial, plomo, estaño, titanio, uranio, piroxita, nulita.
**Sin magia (decisión del usuario, 2026-11-09):** el mod es de tecnología; nada de runas, glifos ni símbolos místicos (se eliminaron los 4 glifos rúnicos y el sello de la chapa).
Pendientes del lore: Radionita, Crioprisma, Núcleo Directriz (jefe), ruinas. (Piroxita y Nulita ya están: menas del Nether y End.)

**Final (usuario, 2026-11-09):** la IA ya no está en el Overworld: controla todo desde el último de los mundos nuevos, que es el jefe y el escenario finales. Los jefes del Overworld (Araña de Asedio) son guardianes y solo sueltan materiales.

**Cambio de lore del End (usuario, 2026-11-14):** el End fue la sede de los servidores de la IA, pero tras la Singularidad (el descontrol) la IA **se mudó a otro planeta**, que también será extremadamente hostil (por diseñar más adelante). En el End quedan los restos abandonados de su red, que han corrupto a sus criaturas y al dragón. Ver `docs/PLAN_END.md`.

**Progresión por dimensiones (usuario, 2026-11-08):** tiers 1-3 en Overworld, Nether y End; tiers 4 y 5 en 3 dimensiones nuevas del mod.

**Jefes del Overworld (usuario, 2026-11-10):** tres en total, contando a la Araña de Asedio. Se añaden el Vigía de la Red (antena repetidora) y la Matriarca del Enjambre (laboratorio subterráneo), con ataques y arenas distintos. Son guardianes locales, no el Núcleo Directriz final. Distribución y valores en `PLAN_MUNDO.md`.

**Dificultad, debilidades y caza (usuario, 2026-11-10):** Araña < Vigía < Matriarca. El Vigía debe tener una debilidad aprovechable como la Araña; la Matriarca no debe tener puntos débiles ni exposición automática. Los dos deben mejorar visualmente y soltar un componente exclusivo para el futuro crafteo del caza: Propulsor Vectorial (Vigía) y Núcleo de Vuelo Adaptativo (Matriarca), además del Motor Dimensional existente (Araña). La receta del caza sigue pendiente.

**Prueba jugando (usuario, 2026-11-10):** la dificultad base de la Matriarca está bien; añadir mini enemigos que invoque. El Vigía resultó demasiado fácil (se pudo matar con espada de madera y parecía tener un solo ataque): corregir vuelo, separación y variedad de ataques, manteniendo su debilidad trasera. No solucionar la queja únicamente aumentando su vida.

## Dirección del proyecto (decidida por el usuario)

**Remodelación de criaturas (usuario, 2026-11-11):** le gustaron mucho los nuevos modelos del Vigía y la Matriarca; extender ese nivel de detalle a la Araña y los demás mobs existentes antes de implementar el Nether. Estilo tecnológico/biomecánico con siluetas propias, piezas mecánicas y accesorios por variante. Mantener el combate y las debilidades existentes.

**Revisión jugando (usuario, 2026-11-11):** quitar el implante saliente de la mejilla de los zombis; las arañas normales y de cueva deben tener cabeza y patas unidas al cuerpo, sin piezas flotantes. Corregir el parpadeo de caras superpuestas en la base de la Torreta Centinela.

**Arsenal (usuario, 2026-11-11):** le gusta la dirección visual de los modelos y pide remodelar las armas, exceptuando expresamente la Pistola Cinética. Mantener proporciones realistas, identidad por arma y los mecanismos visibles de módulos, recarga y giro. Aplicar también al machete y a la cuchilla.

**Armas desde cero (usuario, 2026-11-11):** la primera remodelación gustó, pero parecía una modificación de lo existente. Pide modelos completos nuevos, con siluetas y geometrías propias, manteniendo la exclusión de la pistola. El resultado anterior se conserva en el commit `d269d67` para poder recuperarlo si prefiere esa versión.

**Modelos aceptados y presentación (usuario, 2026-11-11):** le gustaron los modelos desde cero y se quedan. Corregir sonidos de corredera/francotirador que se mezclan o adelantan al disparo, fuego del lanzallamas saliendo desde el depósito y desalineación de otras armas. Las automáticas deben tener un retroceso visual corto y estable; la animación amplia sí gusta en escopetas, revólver y armas lentas.

**Segunda prueba de alineación (usuario, 2026-11-11):** automáticas aprobadas tanto en retroceso como en origen del disparo. Corregir origen demasiado alto en ambas escopetas, tres rifles, francotirador, revólver, lanzagranadas y también lanzacohetes; conservar lo aprobado en automáticas.

**Onda del fogonazo (usuario, 2026-11-11):** alineación y proyectiles ya correctos en las armas lentas, pero el efecto de boca aparece como cuadro/píxeles blancos. Recuperar la onda celeste original sin alterar la posición aprobada ni las trazadoras.

**Estela de la bala (usuario, 2026-11-11):** debe dejar partículas celestes; corregir el blanco que aún quedaba en la estela, conservando la alineación y la onda de boca ya ajustadas.

- **Complemento de Create.** Las máquinas automáticas funcionan con **electricidad de Create Crafts & Additions** (Forge Energy). **No** usar la rotación/energía cinética de Create como fuente de energía de nuestras máquinas.
- **Progresión:** al inicio solo máquinas **sin energía** (Prensa de Ensamblaje manual con martillo). Las automáticas requieren electricidad.
- La **Fuente de Energía Creativa** es **solo para pruebas**: sin receta, sin drops, irrompible en supervivencia, oculta en JEI. No debe poder conseguirse jugando.
- **Progresión por habilidades** en "varios apartados" (ver sistema de habilidades). Lo que el jugador practica, mejora.
- **Mejoras como progresión:** la pistola base dispara **recto y sin ayuda** ("si se falla, se falló"). La puntería asistida es una **mejora** (módulo Mira de Puntería Cinética).

## Preferencias del usuario (respetarlas)

- **Guía (usuario, 2026-12-15):** la progresión se explica con el árbol de logros, la terminal de objetivos (tecla O) e información en JEI. Nada de manual/libro: le parece anticuado para el mod. Seguirla es opcional.

- **Licencia (usuario, 2026-11-12): CC BY-NC-SA 4.0** para código y arte propio (compartir y modificar con crédito, sin uso comercial, misma licencia). Los recursos de terceros que se añadan deben ser compatibles (CC0 o CC-BY; nada NoDerivs ni de otros mods). Las texturas originales y las grabaciones fuente se quedan en el repo.

- **Se juega con amigos en multijugador**: cada sistema nuevo debe funcionar en servidor dedicado y tener sentido con varios jugadores (ver AGENTS.md §4).
- **Arte plano** en materiales y componentes pequeños; 3D solo en armas, armaduras y máquinas. La cinetrita es un cristal, no un metal.

- Habla español; responde y documenta en español.
- **Estética de armas realista**, como los mods de armas realistas (TaCZ, Point Blank), **pero con identidad del mod**: acero pavonado, polímero, proporciones reales + detalles cinéticos discretos (cian de la Cinetrita, cobre, inercita azul-gris, marcas técnicas). Rechazó el estilo "caricaturesco".
- Los detalles del mod en el arma están ligados a **las piezas de su receta** (acoplador, transductor/compensador, sustrato lógico en las cachas, cristales en el cargador). Le gustó ese enfoque.
- **Inventario: modelo 3D** del arma, no icono plano. Pistola **inclinada** (vista elegida por el usuario: `y-90;z25`), martillo en diagonal.
- **Animaciones**: le gustaron mucho la recarga (inclinar, soltar cargador, golpe de palma, montar corredera) y el retroceso.
- **Partículas propias del mod** para los disparos (no vanilla): haz cian, onda expansiva, fragmento de cinetrita que se rompe.
- Las **mejoras de armas se instalan en una mesa propia** (Banco de Armas Cinético), **no** en la mesa de crafteo.
- Las máquinas deben tener **interfaz** y mostrar claramente si tienen energía (barra + luz de estado en el bloque).
- Le gusta **probar en el juego** cada cambio; abrirle el cliente al terminar. Si hay varias opciones visuales, dárselas para comparar.
- Puede usarse ChatGPT/Gemini en su navegador **solo si falta arte** que no se pueda construir con modelos/código.

## Sistemas de juego actuales (valores)

### Pistola Cinética
- **Controles (decididos por el usuario):** clic **izquierdo** = disparar (semiautomática), clic **derecho mantenido** = apuntar con la mira (arma centrada, zoom ×0,85 o ×0,65 con la mira de puntería, sin punto de mira, retroceso ×0,6). Con el cargador vacío, el clic izquierdo **recarga automáticamente**; **R** recarga cuando se quiera. Con la pistola en la mano no se golpea ni se rompen bloques.
- Hitscan, 8 de daño, 25 bloques, cargador de 6, cooldown 8 ticks. Munición: **Fragmentos de Cinetrita**. Recarga 1,5 s base.
- Retroceso de cámara (2,5° vertical) reducido por Manejo de Armas.
- Barra del objeto = munición (cian; naranja recargando). Reparación: Lingote de Inercita.

### Módulos (Banco de Armas Cinético)
| Módulo | Efecto | Bit |
|---|---|---|
| Mira de Puntería Cinética | margen de acierto 0,35 bloques (la bala "busca" al mob) | 1 |
| Cargador Ampliado | 10 balas | 2 |
| Cañón de Inercita | +3 daño, 35 bloques | 4 |
| Acelerador de Recarga | recarga ×0,7 | 8 |

### Martillo Cinético
Pico de nivel hierro al 70 % de velocidad, 7 de daño, ataque lento. Golpea la Prensa de Ensamblaje para fabricar. Reparación: Cristal de Cinetrita.

### Prensa de Ensamblaje (manual) y Prensa Cinética Automática (eléctrica)
Recetas compartidas (`PressRecipes`): cobre+cristal → Transductor Piezo-Cúprico; losa de pizarra+redstone+cristal → Sustrato Lógico; hierro+Aleación Industrial+fragmento → Acoplador Cinético Bruto; cristal → 2 fragmentos.
Automática: 20 000 FE, 40 FE/tick (4 000 FE por pieza, 5 s). Tolvas: entrada arriba/lados, salida abajo.

### Exoesqueleto (tecla J; sustituye a las habilidades desde 2026-12-25)
- **Decisión del usuario:** el árbol de habilidades (tecla K) se eliminó: "no tiene sentido como está". Las mejoras del personaje vienen de **construir un exoesqueleto** y añadirle piezas; los gadgets se unifican en él.
- Respuestas del usuario: se lleva **debajo** de la armadura (la armadura vieja "Exo" pasa a llamarse **Armadura de Choque**, mismos ids); **una batería común** (FE) para todo; la pantalla **J = exoesqueleto** (los bolsillos de munición y comida son del propio exoesqueleto); **por partes**, con pruebas entre cada una; **sin exoesqueleto solo hay un cinturón básico**; **marcos por tier** (Mk I/II/III: más puertos, bolsillos y batería; subir de marco conserva lo instalado porque los módulos están en los puertos, no en el marco).
- Tier 1 (usuario): solo los **Servos de Fuerza**: picar, talar y cavar más rápido con **cualquier** herramienta adecuada (no solo el martillo). Brazos estabilizadores (retroceso/recarga), piernas amortiguadas y placas de blindaje le gustaron, pero **para tiers siguientes**.
- Valores: sin marco 4 bolsillos de munición + 3 de comida y ningún puerto; Mk I 8 + 5 y todos los puertos (cara, espalda, pies, cinturón, muñecas, brazos), batería 20 000 FE. Mk II 12 + 7, Mk III 16 + 9 (pendientes). Servos: +40 % de velocidad, 10 FE por bloque.
- **Clases (usuario, 2026-12-26):** no un solo exoesqueleto sino varios, **un marco por clase y tier** (Mk I/II/III de cada una); se cambia de marco en cualquier momento en la pantalla J. Bonos **moderados que crecen por tier**; **necesitan batería** y gastan poco (3 FE por recarga/golpe/flecha/bloque y 1 FE/s de mantenimiento); sin batería solo queda la protección. El EMP los apaga. El Mk I antiguo **pasa a ser el de Ingeniero** (mismo id).
  - **Tirador**: recarga, retroceso y dispersión −10/20/30 %, armas pesadas frenan −25/45/65 %, velocidad +5/7,5/10 %, armadura +1/2/3.
  - **Combatiente** (cuerpo a cuerpo y arco): daño de golpes y flechas +10/20/30 %, arco/ballesta tensan ~10 % más rápido por tier, resistencia al empuje +10/20/30 %, armadura +2/4/6, dureza +0/1/2, +2 corazones en Mk III.
  - **Ingeniero**: picar/talar/cavar +15/30/45 % (se suma a los Servos), alcance +0,5/1/1,5 bloques, gadgets y módulos gastan −10/20/30 %, armadura +1/2/3.
  - **Explorador** (añadido por el usuario como 4.ª clase): daño de caída −25/50/75 %, fuego y lava −15/30/45 %, salto más alto, velocidad +10/15/20 %, nado +15/30/45 %, armadura +1/2/3.
  - **Mk II / Mk III** (40 000 / 80 000 FE) de cada clase: Mk I + servos cinéticos y placas de inercita → Mk II; + procesador del núcleo y nulita → Mk III.
  - **Puertos de clase** (usuario, 2026-12-26: "los gadgets los pueden usar todos; los módulos son de cada clase"): 1 con el Mk I (el antiguo puerto de brazos), 2 con el Mk II y 3 con el Mk III; solo módulos de la clase del marco, sin repetir; los de otra clase vuelven al inventario al cambiar de marco. Sin interruptor. Teclas: **V** habilidad (Embestida / Escáner), **B** Campo de Sigilo.
  - Módulos elegidos por el usuario — Tirador: Brazos Estabilizadores (−30 % retroceso, apuntar más rápido), Computadora de Tiro (recuadro del objetivo a través de paredes + distancia), Recargador Automático (armas de la barra se cargan solas despacio), Recarga en Carrera (**sin él no se puede correr recargando** — regla nueva para todos). Combatiente: Placas de Blindaje (−20 % golpes, proyectiles y explosiones; el usuario pidió que cuente también los golpes normales), Embestida, Puños Hidráulicos (críticos aturden y lanzan), Adrenalina (<30 % vida). Explorador: Garras de Escalada, Escáner de Terreno, Amortiguadores (10 bloques gratis), **Campo de Sigilo** (idea del usuario: quita el agro; atacar lo rompe; sin tiempo fijo pero 16 FE/s; barato: búsqueda de mobs cada 10 ticks + cancelar `LivingChangeTargetEvent`). Ingeniero: Servos de Fuerza, Brazo Magnético, Dinamo Cinética, **Soldador de Campo** (propuesta de Claude porque el usuario pidió uno más: repara armadura, herramientas y armas con batería).
  - **Bioescáner** (gadget de muñeca para todos, pedido por el usuario): barras de vida sobre cualquier criatura cercana (usuario: "no solo los enemigos") y nombre + vida de la que apuntas. **Ampliado (usuario, 2026-12-31):** muestra todo el estado (actitud, efectos, armadura...) y también el de los compañeros, que se activa o desactiva con la tecla K.
  - **Visible en el jugador** (usuario, 2026-12-26, elegido en imagen): un modelo por clase y tier, cada pieza de armadura **oculta la parte que tapa** y **la mochila se ve siempre** (primero eligió verlo entero con armadura y luego lo cambió). Tirador oliva con telémetro y estabilizadores; Combatiente con hombreras y antebrazos grandes de borde naranja; Ingeniero con batería grande y brazo de herramientas (Mk III: foco); Explorador con muelles, petate, farol y antena. Mk II añade placas de inercita; Mk III, nulita. Luces ámbar solo con batería.
- **Carga** (usuario, 2026-12-26): dentro del Cargador de Células o **puesto**, usando el Cargador y quedándose cerca.
- Un hueco cerrado no funciona ni admite objetos, pero lo que hubiera se puede sacar. Quien ya tenía algo fuera del cinturón básico recibe un Mk I cargado al cargar el mundo.
- Los efectos de las habilidades quedan en su valor de nivel 0: pistola recarga en 1,5 s, prensa 3 golpes, retroceso normal.

### Cuerpo de Enjambre
Monstruo del Overworld (peso 15, de noche/cuevas). 34 vida, 6 daño, 6 armadura. Salto cinético a 3-10 bloques. Núcleo y ojos brillan. Suelta fragmentos, a veces Inercita en bruto.

## Módulo Guía de Enjambre (trayectoria automática)
- El arma base y la Mira disparan **recto**. La única forma de que la bala "busque" a los mobs es la Guía de Enjambre, que el usuario quiere **extremadamente difícil** de conseguir (3 Núcleos de Enjambre + consume una Mira). No añadirla a botín ni comercio sin preguntar.

## Munición (desde 2026-11-07)
- Los fragmentos de cinetrita **no** son munición: hay que fabricar **Balas Cinéticas** y meterlas en **cargadores** (decisión del usuario). Recargar = cambiar de cargador. El Cargador Ampliado solo con su módulo; la Munición Guiada solo con la Guía de Enjambre.

## Equipo Táctico (desde 2026-11-07)
- Apartado extra del inventario **inspirado en Techguns** (idea pedida por el usuario), pero con diseño, código y recursos propios. Munición, comida (se come sola) y gadgets con batería. Ideas para más gadgets: tanque de oxígeno, botas de impacto, escáner de minerales, paracaídas.
- **Impulsor de Esquiva (usuario, 2026-11-10):** batería triplicada de 300 a **900**; conserva coste de 10 por esquiva (30 → 90 usos por carga), enfriamiento y recarga completa con su célula. Se aplica también a los impulsores existentes, conservando el desgaste consumido.
- **Habilidades activables de armadura (usuario, 2026-12-29):** tecla Z, conjunto completo. Primera, Nulita: 15 s en los que ningún ataque hace efecto y te teletransporta (máx. 1 salto/s), **90 s** de enfriamiento (elegido por el usuario). Su pasiva del 15 % ya no te mueve ("más molesto que útil") y da +10 % de velocidad. Otras armaduras tendrán la suya con la misma tecla.
- **Aspecto de la armadura de Nulita (usuario, 2026-12-31):** "Desfase": traje negro con placas de cristal que flotan sin tocarse y luz violeta en las juntas. Vio variantes más cargadas (tallada, cristalina, con reactor) y prefirió la sencilla: "Deja nomas la A normal".
- **Armadura del Capataz (usuario, 2027-01-01):** pasa de tier 3 a una de las 3 armaduras de tier 5 (las otras dos, sin decidir) y **no se fabrica hasta que exista su dimensión**. Protege más que ninguna; escudo de 10 corazones que se recarga; ningún golpe quita más de un tercio de la vida; sus máquinas y los Lote no atacan si no empieza el jugador. **Toma de control** (Z): hasta 8 enemigos suyos a 20 bloques luchan para ti 20 s y luego se apagan, sin botín. No controla jefes. 90 s de enfriamiento, como la de Nulita.
- **Aspecto de la armadura del Capataz (usuario, 2027-01-01):** blanco limpio con "esa grandeza que cree tener el Capataz": corona de antenas flotante, filos dorados y gran anillo de antenas a la espalda en blanco y gris. Sin capa y sin rojo. Su luz es **celeste por petición suya**: excepción a "celeste solo para la cinetrita".
- **Aspecto de la armadura de Piroxita (usuario, 2026-12-31):** "Basalto sin los cuernos": bloques gruesos de piedra volcánica con la piroxita encendida en las grietas. La **Abisal** es la misma más caliente ("Horno abierto"): horno con reja en el pecho, fuego casi blanco y remates de aleación de escoria.
- **Aspecto del traje antirradiación (usuario, 2027-01-01):** "tiene que ser simple pero es muy simple". Eligió el amarillo clásico mejorado, **sin bombonas en la espalda**.
- **Impulsor de Nulita (usuario, 2026-12-29):** Impulsor de Esquiva + 4 nulita + perla de ender: sin batería, teletransporta 6 bloques, 1,5 s.


## Nether por partes (usuario, 2026-11-11)
- Entregar una parte funcional y dejar que el usuario la pruebe antes de continuar. Esperar sus comentarios entre entregas. No juntar enemigos, biomas, estructuras, equipo y jefes en una sola entrega. El avance completo se conserva aparte; ver `PLAN_NETHER.md`.

**Jefes y vuelo (usuario, 2026-12-15):** pelear contra los jefes con el jetpack era muy fácil. Todos los jefes llevan el antiaéreo del Anclador (`BossAnchor`) salvo los que se pelean volando: el Vigía de la Red y el Dragón Corrompido. Un jefe nuevo debe llevarlo salvo que la pelea exija volar.

**Armas de fuego y cinetrita (usuario, 2026-12-18):** las armas de fuego son mecánicas y no llevan cinetrita (ni piezas que la lleven). La cinetrita va en la munición cinética y en armas especiales donde tenga sentido (energía: riel, impulso, arco; hoja y martillo cinéticos). Inercita en armas de nivel 2+; titanio solo desde el nivel 3 (es difícil de procesar).
**Create (usuario, 2026-12-18):** es fundamental para industrializar; por ahora se integra en la munición (ensamblaje secuencial, mezclador). A mano rinde poco, Create mucho.
**Lore (usuario, 2026-12-18):** le parece poco serio; quiere algo más serio. Pendiente de hablarlo antes de seguir con más estructuras (destructor, submarino, avión, base militar en pausa).

## Los 5 tiers de armas (usuario, 2026-12-30)

| Tier | Rol | Enemigos | Un solo objetivo | Radio letal | Dónde se consigue |
|---|---|---|---|---|---|
| 1 | Defensa | 1-2 | hasta 20/s | – | Overworld, a mano |
| 2 | Combate | 3-6 | 30-40/s | hasta 2 bloques | Overworld, con inercita |
| 3 | Asalto | 7-15 | 50-80/s | 2-4 bloques | Ensamblador de Armas, Nether y End |
| 4 | Devastación | 16-40, o uno muy resistente | 100-150/s | 7-10 bloques | Dos primeras dimensiones nuevas |
| 5 | Destrucción masiva | más de 40 | tope de 10-15 % de la vida de un jefe por disparo | 14-25 bloques | Tercera dimensión, con piezas de los jefes de las tres |

- Lista en código: `WeaponTiers` (descripción y pestaña creativa). Las **únicas** (Garra de la Draga) son botín de jefe, sin tier.
- Referencia del radio letal: Corrupto de 26 de vida sin armadura (granada ≈ 2 bloques, cohete ≈ 3,5).
- **Tier 4**: no rompe bloques y avisa bien. Pide hordas de verdad en las dimensiones nuevas, cuidando el lag.
- **Tier 5**: 3-4 armas; munición muy cara, varios segundos de preparación y aviso visible para todos. **Cráter solo en este tier**, abierto poco a poco y con opción de servidor para apagarlo.

**Armas nuevas aprobadas con estos ajustes:**
- **Escopeta de Gravedad** (3, **hecha**; "de Pulso" en la idea original): anillo visible de aire deformado; aplasta contra el suelo a los voladores, frena a los de tierra; a los jefes voladores solo los baja un momento. Inercita.
- **Rifle de Antimateria** (4, **hecho, solo creativo**; receta con su dimensión): francotirador que ignora la armadura; lento y con munición cara. Su origen en la historia se explica con la radionita.
- **Emisor de Vacío** (4, **hecho, solo creativo**; receta con su dimensión; diseño A, Plato): defensa, sin daño. Clic izquierdo: burbuja alrededor de ti; clic derecho: donde miras (24 bloques). 5 bloques de radio, 8 s, 15 s de espera. Para proyectiles enemigos y deja flotando 5 s a los enemigos, que mientras no atacan; ni jefes ni máquinas ancladas. Lo de los jugadores pasa.
- **Rifle de Singularidad** (4): esfera de nulita con anillos de inercita; succiona mobs y proyectiles en 10 bloques e implosiona. Ni jefes ni compañeros.
- **Martillo de inercita** (4, cuerpo a cuerpo, para el Combatiente): aplasta el suelo alrededor.
- **Lanzamisiles Pesado + Misil Nuclear** (5): uranio; cráter y radiación un rato (el traje sirve para entrar).
- **Disparador de Plasma Nuclear** (5): los tiros rápidos, con daño de tier 4; la esfera cargada, de tier 5, gasta casi toda la munición.
- Las de tier 4 y 5 se hacen **junto con sus dimensiones**. Orden: arreglos de tiers → Escopeta de Gravedad → el resto.

## Balance de armas y munición (usuario, 2026-12-23)
- **Una munición para cada enemigo**: las balas normales son para la carne (Lote, saqueadores, mobs) y en las máquinas de la IA (etiqueta `machines`: drones, torretas, Enjambre, Anclador, Espectador, torreta-repetidor, Centinela de Ceniza, Proyección de Datos y los jefes mecánicos) hacen la mitad. Las cinéticas son para las máquinas (daño completo + impacto que atraviesa la armadura: ×1,85 en total) y a la carne la atraviesan (60 %, solo empujan). Las flechas también hacen la mitad a las máquinas. Las armas de energía, fuego y explosivos no cambian.
- La **Pistola** hace mucho daño: no se bajó, pasó a **tier 2** (2 placas de inercita + cañón reforzado + mecanismo de disparo + hierro).
- **Francotirador** 26 → 42. **Escopeta de Caño** 6 perdigones (15 por disparo); **de Corredera** 8 × 3,6 (28,8).
- Arma nueva de tier 1: **Arco de Poleas** (modelo 3D de chatarra con poleas): tensa en 14 ticks, +1 de daño base, durabilidad 500, se repara con chatarra. **Flecha de Chatarra** (2,5 de daño base, salen 6). Primer paso de arma de la guía; la pistola va ahora en Electricidad.

### Módulos por arma (Banco de Armas)
Cada arma con módulos tiene 3 (la pistola 5), uno por ranura y combinables: pistola, escopetas, rifles, subfusil (silenciador, tambor, empuñadura), francotirador (freno de boca, cerrojo rápido, cañón perforante), arco de poleas (poleas de leva, visor de pines, estabilizador) y ametralladora (bípode, cañón pesado, caja de cinta larga). Tier 3 también: fusil de asalto (mira holográfica, compensador, cargadores acoplados), rifle de riel (condensadores rápidos, bobinas de sobrecarga, raíles reforzados), lanzagranadas (tubo largo, tambor de seis, palanca de carga), cañón de impulso (campana ancha o lente de enfoque, regulador de célula), arco voltaico (bobina de cadena, ionizador, condensador de descarga), lanzacohetes (tubo doble, bandeja de carga, ordenador de seguimiento) y minigun (motor de arranque, caja grande, camisa de refrigeración). Las recetas de los módulos de armas de fuego no usan cinetrita. Sin módulos: revólver, lanzallamas, Lanza Térmica y armas cuerpo a cuerpo.
- **Menas (usuario, 2026-12-29):** como las de Minecraft (referencias: hierro y zinc de Create). Manchas irregulares de 3-4 tonos, sin contorno oscuro. La cinetrita siempre celeste, también en la mena.
- **La cinetrita se talla (usuario, 2026-12-29):** Cortapiedras o lija de Create, nunca el horno en bruto. Solo el polvo se cuece. Los metales (inercita, plomo, estaño) sí se funden; titanio, uranio y nulita van en la Cámara de Reacción y la piroxita, con refrigerante.
- **Metales (usuario, 2026-12-29):** estilo Minecraft, cada uno con su forma en bruto. Titanio = blanco azulado y lingote en bloque alto; uranio = pastilla de combustible; plomo = gris oscuro; estaño = crema; el resto, forma del lingote de hierro.
- **La piroxita se enfría (usuario, 2026-12-29):** disipa el calor y viene del Nether, así que ningún horno la funde. Choque térmico en el Laboratorio Químico: 1 en bruto o 1 polvo + 250 mB de refrigerante = 1 lingote.
- **Pila de Uranio (usuario, 2026-12-29):** batería infinita para visor, Bioescáner y Propulsor Acuático. El jetpack y el Impulsor de Esquiva no la admiten, para que el combustible y la versión de nulita sigan teniendo sentido.
- **Combate bajo el agua (usuario, 2026-12-29):** el agua frena las balas, apaga el fuego y conduce la electricidad, también para los enemigos. Herramientas de motor, sin cambios. El arpón es el arma del mar: sin cable ni arrastre, el virote se recoge como una flecha.
- **Titanio y tier 3 después del Nether (usuario, 2026-12-29):** Centinela de Ceniza → Óptica Térmica → Ensamblador Industrial → Cámara de Reacción → titanio, uranio y nulita. Ni el Ensamblador, ni la Cámara, ni el satélite, ni el Reloj de Navegación pueden pedir titanio.

**Rediseño de jefes (usuario, 2026-12-31):** quiere cambiar los diseños de los jefes, empezando por el Overworld y de uno en uno. Para la Araña de Asedio pidió "diseño nuevo, tienes libertad creativa" y eligió la **Viuda** (viuda negra mecánica: laca negra, reloj de arena rojo, colmillos) entre tres propuestas; descartó la Demoledora (maquinaria de obra amarilla) y el Injerto (araña viva a medio reemplazar). Los ataques y puntos débiles no cambian. **Vigía de la Red (2026-12-31):** eligió **El Ojo** (cámara de vigilancia gigante con párpados, anillo de cuchillas y nervio óptico colgando) entre tres; descartó El Cóndor (ave mecánica de cuchillas) y El Repetidor (torre de antenas voladora). **Matriarca (2026-12-31):** rechazó tres insectos ("ya tenemos un insecto, cambia la temática") y eligió **La Nodriza** (coloso que anda sobre los puños, incubadora en el pecho y seis cápsulas de crías en la espalda); descartó La Rata de laboratorio y La Hidra. Después pidió una mecánica especial y eligió **el secuestro** (encierra a un jugador en la incubadora; se sale rompiendo la reja desde dentro o con ayuda de fuera, y entonces ella cae aturdida: es su única exposición). Con esto quedan rediseñados los jefes del Overworld. La parte 4 del Supresor espera a que David Diaz esté disponible.
**Partes que se rompen (usuario, 2026-12-31):** las partes de un jefe tienen su propia vida (no se rompen al primer impacto) y perderlas debe tener consecuencias lógicas: una araña sin patas no puede moverse igual.
