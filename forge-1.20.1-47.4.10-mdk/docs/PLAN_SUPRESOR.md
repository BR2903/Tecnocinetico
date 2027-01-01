# El Supresor: el último Warden (plan)

Idea y láminas del usuario (2026-12-30), en su escritorio: `claude mod/` y la subcarpeta `WhatsApp Unknown…` (las buenas).

## Decidido por el usuario
- **Es único**, no de Lote ni en masa. El Capataz exterminó a todos los Warden y dejó vivo a uno, que modificó y encerró en la Mina de Contención. **Los demás Warden desaparecen del juego** (hecho el 2027-01-01: `CorruptionSpawns.noWardens`; quedan el huevo y /summon. Los chilladores siguen sonando y oscureciendo, y al aviso máximo traen una patrulla del Lote: `ShriekerPatrol`).
- Es **el jefe más fuerte** de Overworld, Nether y End.
- Solo se encuentra **reuniendo información**: de los bandidos y del End. Con ella se fabrica un objeto que se combina con el **Reloj de Navegación** y marca la mina.
- **Reaparece** (opción B): al caer, el Capataz arrastra el cuerpo por el túnel de servicio, la mina se vuelve a sellar y él hiberna.
- Botín: **Pieza de Singularidad** (para el Rifle de Singularidad), **Mapa del Nuevo Mundo** y **minerales para la armadura de tier 4**.
- **Rifle de Singularidad** (4): dispara una esfera de nulita pura con anillos de inercita; succiona mobs y proyectiles en 10 bloques y luego implosiona.

- Búsqueda: 3 Registros de Excavación distintos (bandidos y cofres de sus campamentos, sin repetidos hasta tenerlos) + Clave de Contención (End) = Módulo de Contención, que va al reloj. Entrada enterrada y sellada, sin torre en la superficie; la abre quien lleve el módulo. (Aprobado el 2026-12-30.)
- **Repetirlo**: la Pieza de Singularidad y los minerales caen **siempre**; el mapa, solo la primera vez de cada jugador (se recupera si se pierde).
- **Diseño**: el de su lámina **"El Warden de Inercita Corrupto"** (`claude mod/WhatsApp Image 2026-12-31 at 12.02.05 AM.jpeg`), que sustituye a todas las anteriores, **más el escudo en el pecho** que pidió. Encorvado, unos 6,9 bloques (pidió estirarlo: "se ve como gordo"); cabeza adelantada, casi todo boca, con una **venda ensangrentada** donde estarían los ojos (la pidió él); hombreras oxidadas (la izquierda con el "01"), brazos en carne viva, taladro con carcasa y mangueras, garra, espaldar con franjas de aviso, tres chimeneas y cadenas rotas. **Escudo**: dos hojas de inercita con cuatro luces rojas (`shield_light_i`, una por ancla, se apaga al redirigirla) y una mirilla con reja; al caer se abren como puertas y **no se desprende nada**. **Corazón** de carne, rojo siempre (en esta lámina ya no pasa a celeste); al quedar expuesto suelta descargas rojas y le brota carne (`growth_*`). **Modelo aprobado (2026-12-31).**

## Combate (láminas)
- **Escudo**: 4 anclas de inercita en rojo. Se lee cuál late, se redirigen los conductos de cinetrita y se conectan **3 de las 4 en secuencia**; el escudo cae, el pecho se abre y el núcleo queda expuesto. Si se acaba el tiempo, se reinician.
- **Pulso de Eco**: onda por el suelo con la zona de impacto marcada; se esquiva subiendo a una plataforma.
- **Anclaje Sónico**: activa el escudo.
- **Golpe de Capataz**: embestida; se le atrae bajo la carga de la grúa y se activa: queda aturdido.
- Arena: cámara minera cuadrada con plataforma central, grúa con carga suspendida, pasarelas elevadas, túneles de servicio y luces de emergencia.

## Propuesto por Claude, sin confirmar
- Minerales: **cinetrita sobrecargada**, solo de su núcleo (la normal se consigue al principio).
- La arena se repara al volver a despertarlo; el jefe vuelve a los 3 días de juego.
- No protege un nodo: los nodos destruidos no vuelven y él sí.
- El mapa sale dañado hasta que exista la dimensión del tier 4.

## Fases (aprobadas por el usuario, 2026-12-31)
Escudo → 3 anclas → expuesto → Anclaje Sónico, en bucle. Al 50 %: furia (más rápido, rugido sónico, embestida + pulso, menos tiempo en las anclas y menos rato expuesto). En la mina, además, la carga de la grúa lo aturde y en furia hay que volver a subirla con una palanca.

## Partes (1, 2 y 3 hechas el 2026-12-31)
1. Modelo (`tools/suppressor_rig.py`, `suppressor_gen.py`, `preview_suppressor.py`). 2. Jefe y ataques. 3. Mina y mecanismos. 4. Búsqueda, reloj y retirada de los Warden. 5. Botín (el Rifle de Singularidad se adelantó: hecho el 2027-01-01, falta su receta). Lore al cerrar la parte 4.
