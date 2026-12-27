"""Genera la guía de progresión: logros del árbol "Tecnocinético" (data/tecnocinetico/advancements/guide/),
la lista de etapas y pasos de la terminal de objetivos (assets/tecnocinetico/guide/steps.json; también la lee el
plugin de JEI para sus páginas de información) y los textos en es_es / en_us.

Cada paso = un logro. Criterios:
  items=[...]        tener cualquiera de esos objetos (uno basta)
  all=[...]          tener todos (la terminal muestra 1/3, 2/3...)
  dim="..."          entrar en esa dimensión
  impossible=True    lo concede el código (p. ej. el satélite, MapEvents.deploy)
Texto de cada paso: (título, qué hacer, dónde se consigue, para qué sirve), en español y en inglés.

Uso: python tools/guide_gen.py   (luego ejecuta sync_lang.py él mismo)
"""
import json
import os
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ADV_DIR = os.path.join(RES, "data", "tecnocinetico", "advancements", "guide")
STEPS_JSON = os.path.join(RES, "assets", "tecnocinetico", "guide", "steps.json")
LANG = os.path.join(RES, "assets", "tecnocinetico", "lang")
TAG_DIR = os.path.join(RES, "data", "tecnocinetico", "tags", "items")

T = "tecnocinetico:"


def pieces(prefix):
    return [T + prefix + s for s in ("helmet", "chestplate", "leggings", "boots")]


# Etiquetas propias para criterios con objetos de otros mods (si el mod falta, la entrada se ignora).
TAGS = {
    "guide_power_sources": [
        {"id": "createaddition:alternator", "required": False},
        {"id": "createaddition:modular_accumulator", "required": False},
        {"id": "createaddition:connector", "required": False},
        {"id": "createaddition:small_connector", "required": False},
        {"id": "createaddition:copper_spool", "required": False},
        T + "fuel_generator",
    ],
}

# ---------------------------------------------------------------------------------------------- contenido
# (id, icono, criterio, receta en JEI?, frame, es(título, qué, dónde, para qué), en(...))

STAGES = [
    ("survival", T + "scrap_metal",
     ("Supervivencia", "Ruinas, chatarra y la primera arma. Todo a mano, sin electricidad."),
     ("Survival", "Ruins, scrap and your first weapon. Everything by hand, no electricity."),
     [
         dict(id="scrap", icon=T + "scrap_metal", items=[T + "scrap_metal"],
              es=("Restos de un mundo roto", "Consigue Chatarra.",
                  "Cofres de las ruinas, búnkeres y fábricas; también la sueltan los mobs de Lote.",
                  "Es la moneda de los Supervivientes (asentamientos). En el horno da pepitas de hierro, y con cuero hace la armadura de chatarra."),
              en=("Remains of a broken world", "Get Scrap Metal.",
                  "Chests in ruins, bunkers and factories; Batch mobs drop it too.",
                  "It is the Survivors' currency (settlements). Smelted it gives iron nuggets, and with leather it makes scrap armor.")),
         dict(id="scrap_armor", icon=T + "scrap_chestplate", items=pieces("scrap_"), recipe=True,
              es=("Blindaje improvisado", "Fabrica una pieza de armadura de chatarra.",
                  "Mesa de trabajo: chatarra y cuero.",
                  "Protege casi como el hierro y, con el conjunto completo, quita un 20 % del daño de proyectiles y explosiones."),
              en=("Improvised plating", "Craft a piece of scrap armor.",
                  "Crafting table: scrap metal and leather.",
                  "Almost as good as iron; the full set cuts projectile and explosion damage by 20%.")),
         dict(id="cinetrite", icon=T + "cinetrite_ingot", items=[T + "cinetrite_ingot"],
              es=("El cristal que lo cambió todo", "Funde Cinetrita en un Cristal de Cinetrita.",
                  "Mena de Cinetrita (Y -64 a 72, pico de hierro). Fúndela en el horno.",
                  "Es la base de casi todo el mod: martillo, piezas, armas, munición cinética y máquinas."),
              en=("The crystal that changed everything", "Smelt Cinetrite into a Cinetrite Crystal.",
                  "Cinetrite ore (Y -64 to 72, iron pickaxe). Smelt it in a furnace.",
                  "The base of almost everything in the mod: hammer, parts, weapons, kinetic ammo and machines.")),
         dict(id="hammer", icon=T + "kinetic_hammer", items=[T + "kinetic_hammer"], recipe=True,
              es=("Golpe a golpe", "Fabrica el Martillo Cinético.",
                  "Mesa de trabajo: 2 lingotes de hierro, 1 Cristal de Cinetrita y 2 palos.",
                  "Pica como un pico de hierro y es la herramienta de la Prensa de Ensamblaje: cada pieza se forja a martillazos."),
              en=("Blow by blow", "Craft the Kinetic Hammer.",
                  "Crafting table: 2 iron ingots, 1 Cinetrite Crystal and 2 sticks.",
                  "Mines like an iron pickaxe and works the Assembly Press: every part is forged with hammer blows.")),
         dict(id="inercita", icon=T + "inercita_ingot", items=[T + "inercita_ingot"],
              es=("Metal que contiene", "Consigue un Lingote de Inercita.",
                  "Mena de Inercita (Y -64 a 30, hace falta pico de DIAMANTE). También la suelta el Cuerpo de Enjambre (25 %).",
                  "Absorbe la vibración de la cinetrita: sin ella no hay Aleación Industrial, ni prensa, ni Banco de Armas."),
              en=("Metal that holds", "Get an Inercita Ingot.",
                  "Inercita ore (Y -64 to 30, needs a DIAMOND pickaxe). Also from Swarm Bodies (25%).",
                  "It absorbs cinetrite's vibration: without it there is no Industrial Alloy, no press and no Weapon Bench.")),
         dict(id="tin", icon=T + "tin_ingot", all=[T + "tin_ingot", T + "lead_ingot"],
              es=("Metales de las ruinas", "Funde un lingote de Estaño y uno de Plomo.",
                  "Estaño: Y -16 a 96. Plomo: Y -48 a 48. Basta un pico de piedra y el horno.",
                  "El estaño va en el Sustrato Lógico (máquinas) y el Laboratorio; el plomo, en las balas y muchas máquinas."),
              en=("Metals from the ruins", "Smelt a Tin ingot and a Lead ingot.",
                  "Tin: Y -16 to 96. Lead: Y -48 to 48. A stone pickaxe and a furnace are enough.",
                  "Tin goes into the Logic Substrate (machines) and the Lab; lead into bullets and many machines.")),
         dict(id="alloy", icon=T + "ancient_alloy_block", items=[T + "ancient_alloy_block"], recipe=True,
              es=("Aleación Industrial", "Fabrica una Carcasa de Aleación Industrial.",
                  "Mesa de trabajo: 6 hierro, 2 inercita y 1 Cristal de Cinetrita.",
                  "Es el cuerpo de la Prensa de Ensamblaje (3) y de los Acopladores Cinéticos."),
              en=("Industrial Alloy", "Craft an Industrial Alloy Casing.",
                  "Crafting table: 6 iron, 2 inercita and 1 Cinetrite Crystal.",
                  "The body of the Assembly Press (3) and of Kinetic Couplers.")),
         dict(id="press", icon=T + "kinetic_assembly_press", items=[T + "kinetic_assembly_press"], recipe=True,
              es=("La primera máquina", "Construye la Prensa de Ensamblaje Cinético.",
                  "Mesa de trabajo: 3 Carcasas de Aleación Industrial y 2 bloques de hierro.",
                  "Pon los materiales y golpéala con el Martillo Cinético. No necesita energía. Hace las piezas de las máquinas."),
              en=("The first machine", "Build the Kinetic Assembly Press.",
                  "Crafting table: 3 Industrial Alloy Casings and 2 iron blocks.",
                  "Load the materials and strike it with the Kinetic Hammer. No power needed. It makes the machine parts.")),
         dict(id="parts", icon=T + "crude_kinetic_coupler",
              all=[T + "crude_kinetic_coupler", T + "piezo_transducer", T + "deepslate_logic_substrate"], recipe=True,
              es=("Piezas de precisión", "Forja en la prensa un Acoplador, un Transductor y un Sustrato Lógico.",
                  "Prensa: hierro + aleación + fragmento → 2 acopladores; cobre + cristal → transductor; losa de pizarra labrada + redstone + estaño → sustrato.",
                  "Son las piezas del Banco de Armas, de los gadgets y de casi todas las máquinas."),
              en=("Precision parts", "Press a Coupler, a Transducer and a Logic Substrate.",
                  "Press: iron + alloy + shard → 2 couplers; copper + crystal → transducer; chiseled deepslate slab + redstone + tin → substrate.",
                  "Parts of the Weapon Bench, the gadgets and nearly every machine.")),
         dict(id="bow", icon=T + "compound_bow", items=[T + "compound_bow"], recipe=True, frame="goal",
              es=("Poleas y chatarra", "Fabrica el Arco de Poleas.",
                  "Mesa de trabajo: 3 chatarra + 2 lingotes de cobre + 3 cuerdas. Flechas de Chatarra: chatarra + palo + pluma (salen 6); también sirven las normales.",
                  "Tu primera arma a distancia: se tensa en 0,7 s y pega más que un arco normal, sin ruido y con flechas que se recuperan. Pero rebotan en las máquinas de la IA (mitad de daño). Luego llegan el Revólver, la Escopeta de Caño y el Rifle de Cerrojo."),
              en=("Pulleys and scrap", "Craft the Pulley Bow.",
                  "Crafting table: 3 scrap + 2 copper ingots + 3 string. Scrap Arrows: scrap + stick + feather (makes 6); normal arrows work too.",
                  "Your first ranged weapon: full draw in 0.7 s and harder hits than a normal bow, silent, with arrows you can pick up. They glance off the AI's machines (half damage). The Revolver, Pipe Shotgun and Bolt Rifle come next.")),
         dict(id="ammo", icon=T + "kinetic_round", items=[T + "kinetic_round", T + "kinetic_shotgun_shell", T + "kinetic_rifle_round"], recipe=True,
              es=("Una bala para cada enemigo", "Fabrica munición cinética.",
                  "Bala Normal = cobre + 2 pepitas de plomo + pólvora. Bala, Cartucho o Bala de Rifle + 2 fragmentos de cinetrita = su versión Cinética.",
                  "Las normales son para la carne (Lote, saqueadores, mobs); en las máquinas de la IA (drones, torretas, Enjambre, jefes) rebotan y hacen la mitad. Las cinéticas son para las máquinas: daño completo y un impacto extra; a la carne la atraviesan y le hacen solo el 60 %. Lleva de las dos."),
              en=("A round for every enemy", "Craft kinetic ammo.",
                  "Standard Round = copper + 2 lead nuggets + gunpowder. Round, Shell or Rifle Round + 2 cinetrite shards = its Kinetic version.",
                  "Standard rounds are for flesh (Lote, bandits, mobs); they glance off the AI's machines (drones, turrets, Swarm, bosses) for half damage. Kinetic rounds are for machines: full damage plus an extra impact; they pass through flesh and deal only 60%. Carry both.")),
         dict(id="bench", icon=T + "weapon_bench", items=[T + "weapon_bench"], recipe=True,
              es=("Banco de trabajo del armero", "Construye el Banco de Armas Cinético.",
                  "Mesa de trabajo: 2 inercita + acoplador + 4 hierro + transductor.",
                  "Es donde se instalan y quitan los módulos de las armas (no en la mesa de trabajo)."),
              en=("The gunsmith's bench", "Build the Kinetic Weapon Bench.",
                  "Crafting table: 2 inercita + coupler + 4 iron + transducer.",
                  "Where weapon modules are installed and removed (not at the crafting table).")),
         dict(id="module", icon=T + "module_optic",
              items=[T + "module_" + x for x in ("sawed_off", "speed_loader", "choke", "scope", "polished_bolt", "rifle_barrel",
                                                  "optic", "extended_mag", "inercita_barrel", "quick_reload")], recipe=True,
              es=("Mejor que de fábrica", "Fabrica un módulo de arma.",
                  "Mesa de trabajo. Escopeta: recortada, cargador rápido, estrangulador. Rifle: mira, cerrojo pulido, cañón de rifle. Pistola: mira, cargador ampliado, cañón de inercita, recarga rápida. También en cofres y con el Armero de los asentamientos.",
                  "Las armas base disparan sin ayuda: los módulos les dan puntería, alcance, daño o recarga."),
              en=("Better than stock", "Craft a weapon module.",
                  "Crafting table. Shotgun: sawed-off, speed loader, choke. Rifle: scope, polished bolt, rifle barrel. Pistol: optic, extended mag, inercita barrel, quick reload. Also in chests and from settlement Gunsmiths.",
                  "Base weapons fire with no help: modules add aim assist, range, damage or reload speed.")),
         dict(id="mk1", icon=T + "combat_mk1_chestplate", items=pieces("combat_mk1_"), recipe=True,
              es=("Equipo de combate", "Fabrica una pieza de Combate Mk I.",
                  "Mesa de trabajo: hierro, chatarra y cuero.",
                  "Cada pieza da algo de velocidad y vida. Es el primer escalón de la línea de Combate (Mk II y Mk III después)."),
              en=("Combat kit", "Craft a Combat Mk I piece.",
                  "Crafting table: iron, scrap and leather.",
                  "Each piece adds a bit of speed and health. First step of the Combat line (Mk II and Mk III later).")),
         dict(id="dash", icon=T + "dash_thruster", items=[T + "dash_thruster", T + "night_vision_visor"], recipe=True,
              es=("Gadgets", "Fabrica un Impulsor de Esquiva o un Visor Nocturno.",
                  "Impulsor: 2 cobre + transductor + 2 hierro + acoplador. Visor: 2 cuero + cristal + 2 vidrio tintado + transductor.",
                  "Se equipan en el Equipo Táctico (J). Alt izquierdo esquiva; N enciende el visor. Se recargan con su célula en la mesa."),
              en=("Gadgets", "Craft a Dash Thruster or a Night Vision Visor.",
                  "Thruster: 2 copper + transducer + 2 iron + coupler. Visor: 2 leather + crystal + 2 tinted glass + transducer.",
                  "Equip them in the Tactical Gear (J). Left Alt dashes; N toggles the visor. Recharge them with their cell at a crafting table.")),
     ]),
    ("power", T + "auto_kinetic_press",
     ("Electricidad", "Energía de Create Crafts & Additions (FE), máquinas automáticas y menas multiplicadas."),
     ("Electricity", "Power from Create Crafts & Additions (FE), automatic machines and multiplied ores."),
     [
         dict(id="power", icon=T + "fuel_generator", tag="guide_power_sources",
              es=("Hágase la corriente", "Consigue una fuente de energía: un alternador de Crafts & Additions o un Generador de Combustible.",
                  "El alternador de Create Crafts & Additions convierte la rotación de Create en FE. El Generador de Combustible quema gasolina.",
                  "Todas las máquinas automáticas del mod funcionan con FE (no con rotación). Conéctalas con cables de Crafts & Additions."),
              en=("Let there be current", "Get a power source: a Crafts & Additions alternator or a Fuel Generator.",
                  "Create Crafts & Additions' alternator turns Create rotation into FE. The Fuel Generator burns gasoline.",
                  "Every automatic machine in the mod runs on FE (not rotation). Wire them with Crafts & Additions connectors.")),
         dict(id="auto_press", icon=T + "auto_kinetic_press", items=[T + "auto_kinetic_press"], recipe=True, frame="goal",
              es=("Prensa automática", "Construye la Prensa Cinética Automática.",
                  "Mesa de trabajo: 3 inercita + Prensa de Ensamblaje + acoplador.",
                  "Hace sola las recetas de la prensa manual y además las piezas de tier 2: placas, mecanismos, servos y tela balística."),
              en=("Automatic press", "Build the Automatic Kinetic Press.",
                  "Crafting table: 3 inercita + Assembly Press + coupler.",
                  "Runs the manual press recipes by itself, plus tier 2 parts: plates, mechanisms, servos and ballistic fabric.")),
         dict(id="tier2_parts", icon=T + "inercita_plate",
              all=[T + "inercita_plate", T + "precision_mechanism", T + "kinetic_servo"], recipe=True,
              es=("Componentes industriales", "Fabrica una Placa de Inercita, un Mecanismo de Precisión y un Servo Cinético.",
                  "Prensa Automática: inercita + hierro + chatarra → placa; hierro + transductor + sustrato → mecanismo; cristal + acoplador + cobre → servo.",
                  "Son la base de todas las máquinas eléctricas, las armas y armaduras de tier 2 y el Ensamblador de Armas."),
              en=("Industrial components", "Make an Inercita Plate, a Precision Mechanism and a Kinetic Servo.",
                  "Automatic Press: inercita + iron + scrap → plate; iron + transducer + substrate → mechanism; crystal + coupler + copper → servo.",
                  "The base of every electric machine, tier 2 weapons and armor, and the Weapon Assembler.")),
         dict(id="pistol", icon=T + "kinetic_pistol", items=[T + "kinetic_pistol"], recipe=True,
              es=("Ingeniero armado", "Fabrica la Pistola.",
                  "Mesa de trabajo: 2 Placas de Inercita + Cañón Reforzado + Mecanismo de Disparo + hierro.",
                  "Arma corta de tier 2 que pega como una de rifle: clic izquierdo dispara, derecho apunta, R recarga. Va con cargadores (2 hierro + cobre, salen 4; R con el cargador en la mano lo llena) y admite módulos en el Banco de Armas."),
              en=("Armed engineer", "Craft the Pistol.",
                  "Crafting table: 2 Inercita Plates + Reinforced Barrel + Firing Mechanism + iron.",
                  "Tier 2 sidearm that hits like a rifle: left click fires, right click aims, R reloads. It takes magazines (2 iron + copper, makes 4; press R holding one to fill it) and modules at the Weapon Bench.")),
         dict(id="refiner", icon=T + "electric_refiner", items=[T + "electric_refiner"], recipe=True,
              es=("Doble rendimiento", "Construye el Refinador Cinético.",
                  "Mesa de trabajo: 4 hierro + piedra de afilar + 2 servos + placa + acoplador.",
                  "Muele 1 mena en 2 polvos (y a veces un subproducto, como titanio del hierro). Los polvos se funden en el horno."),
              en=("Double yield", "Build the Kinetic Refiner.",
                  "Crafting table: 4 iron + grindstone + 2 servos + plate + coupler.",
                  "Grinds 1 ore into 2 dusts (sometimes with a byproduct, like titanium from iron). Smelt the dusts.")),
         dict(id="lab", icon=T + "chemical_lab", items=[T + "chemical_lab"], recipe=True,
              es=("Química de supervivencia", "Construye el Laboratorio Químico.",
                  "Mesa de trabajo: 4 estaño + soporte de pociones + 2 placas + caldero + servo.",
                  "Con Ácido Sulfúrico saca 3 polvos por mena. También hace refrigerante, pólvora, combustible cinético y plasma incendiario."),
              en=("Survival chemistry", "Build the Chemical Lab.",
                  "Crafting table: 4 tin + brewing stand + 2 plates + cauldron + servo.",
                  "With Sulfuric Acid it gets 3 dusts per ore. It also makes coolant, gunpowder, kinetic fuel and incendiary plasma.")),
         dict(id="ammo_fabricator", icon=T + "ammo_fabricator", items=[T + "ammo_fabricator", T + "cell_charger"], recipe=True,
              es=("Logística", "Construye el Fabricador de Munición o el Cargador de Células.",
                  "Fabricador: 4 hierro + pistón + 2 mecanismos + mesa de trabajo + plomo. Cargador: 4 cobre + resistencia + 2 plomo + bloque de redstone + placa.",
                  "El Fabricador hace munición por lotes; el Cargador recarga gadgets, células de impulso y cualquier objeto con FE. Con el exoesqueleto puesto, úsalo y quédate cerca para cargarlo."),
              en=("Logistics", "Build the Ammo Fabricator or the Cell Charger.",
                  "Fabricator: 4 iron + piston + 2 mechanisms + crafting table + lead. Charger: 4 copper + resistor + 2 lead + redstone block + plate.",
                  "The Fabricator makes ammo in batches; the Charger recharges gadgets, pulse cells and anything with FE. With the exoskeleton on, use it and stay close to charge it.")),
         dict(id="tier2_weapon", icon=T + "kinetic_smg",
              items=[T + x for x in ("kinetic_smg", "semi_rifle", "pump_shotgun", "light_machine_gun", "kinetic_sniper",
                                     "flamethrower", "kinetic_blade", "chainsaw")], recipe=True,
              es=("Arsenal de tier 2", "Fabrica un arma de tier 2.",
                  "Mesa de trabajo, con Cañón Reforzado (cañón + 2 placas de inercita) y Mecanismo de Disparo: subfusil, rifle semiautomático, escopeta de corredera, ametralladora, francotirador, lanzallamas, cuchilla o motosierra.",
                  "Mucho más daño y cadencia que las armas de chatarra. La motosierra y el lanzallamas usan combustible."),
              en=("Tier 2 arsenal", "Craft a tier 2 weapon.",
                  "Crafting table, with a Reinforced Barrel (barrel + 2 inercita plates) and Firing Mechanism: SMG, semi-auto rifle, pump shotgun, machine gun, sniper, flamethrower, blade or chainsaw.",
                  "Far more damage and fire rate than scrap weapons. The chainsaw and flamethrower use fuel.")),
         dict(id="tier2_armor", icon=T + "combat_mk2_chestplate",
              items=pieces("inercita_") + pieces("tactical_") + pieces("exo_") + pieces("combat_mk2_"), recipe=True,
              es=("Blindaje de tier 2", "Fabrica una pieza de armadura de Inercita, Táctica, Exoesqueleto o Combate Mk II.",
                  "Mesa de trabajo, con placas, tela balística o servos de la Prensa Automática.",
                  "Inercita: aguante. Táctica: velocidad y menos retroceso. Exoesqueleto: salto y golpes cinéticos. Mk II: equilibrio."),
              en=("Tier 2 armor", "Craft a piece of Inercita, Tactical, Exoskeleton or Combat Mk II armor.",
                  "Crafting table, with plates, ballistic fabric or servos from the Automatic Press.",
                  "Inercita: toughness. Tactical: speed and less recoil. Exoskeleton: kinetic jump and blows. Mk II: balance.")),
         dict(id="jetpack", icon=T + "jetpack", items=[T + "jetpack"], recipe=True,
              es=("Despegue", "Fabrica el Jetpack Cinético.",
                  "Mesa de trabajo: 2 inercita + acoplador + 2 bloques de cobre + bloque de redstone + 2 barrotes.",
                  "Va en la espalda del Equipo Táctico y gasta gasolina (bidones o células de combustible). Se mejora con kits Mk II y Mk III."),
              en=("Liftoff", "Craft the Kinetic Jetpack.",
                  "Crafting table: 2 inercita + coupler + 2 copper blocks + redstone block + 2 iron bars.",
                  "Goes in the Tactical Gear back slot and burns gasoline (canisters or fuel cells). Upgrade it with Mk II and Mk III kits.")),
         dict(id="fuel", icon=T + "fuel_canister", items=[T + "fuel_canister", T + "gasoline_bucket"],
              es=("Oro negro", "Consigue gasolina: un Bidón de Combustible o un cubo de gasolina.",
                  "Bomba de Extracción sobre una bolsa de petróleo → Refinería (petróleo → gasolina). La Refinería envasa la gasolina en bidones.",
                  "Combustible del jetpack, la motosierra, el lanzallamas y el Generador de Combustible."),
              en=("Black gold", "Get gasoline: a Fuel Canister or a gasoline bucket.",
                  "Extraction Pump over an oil pocket → Refinery (oil → gasoline). The Refinery fills canisters.",
                  "Fuel for the jetpack, chainsaw, flamethrower and Fuel Generator.")),
         dict(id="reaction_chamber", icon=T + "reaction_chamber", items=[T + "reaction_chamber"], recipe=True,
              es=("Reacción controlada", "Construye la Cámara de Reacción.",
                  "Mesa de trabajo: 2 placas + vidrio tintado + 2 mecanismos + bloque de redstone + 2 bloques de plomo + acoplador.",
                  "Es la única forma de procesar titanio y uranio. Ajusta frecuencia e intensidad para mantener la estabilidad o perderás la carga."),
              en=("Controlled reaction", "Build the Reaction Chamber.",
                  "Crafting table: 2 plates + tinted glass + 2 mechanisms + redstone block + 2 lead blocks + coupler.",
                  "The only way to process titanium and uranium. Tune frequency and intensity to keep it stable or you lose the batch.")),
         dict(id="titanium", icon=T + "titanium_ingot", items=[T + "titanium_ingot"],
              es=("Titanio", "Consigue un Lingote de Titanio.",
                  "Mena de Titanio (Y -64 a -8, pico de hierro) o polvo de titanio del Refinador → Cámara de Reacción. No se funde en el horno.",
                  "Armas de tier 3, cargadores de fusil, el Ensamblador Industrial, el caza, el satélite y el Reloj de Navegación."),
              en=("Titanium", "Get a Titanium Ingot.",
                  "Titanium ore (Y -64 to -8, iron pickaxe) or titanium dust from the Refiner → Reaction Chamber. It cannot be smelted.",
                  "Tier 3 weapons, rifle magazines, the Industrial Assembler, the fighter, the satellite and the Navigation Watch.")),
         dict(id="hazmat", icon=T + "hazmat_helmet", items=pieces("hazmat_"), recipe=True,
              es=("Antirradiación", "Fabrica una pieza del traje antirradiación.",
                  "Mesa de trabajo: plomo sobre piezas de cuero (el casco lleva un panel de vidrio).",
                  "El uranio y el reactor irradian. Cada pieza quita un 20 % y el traje completo la anula. También filtra la ceniza del Nether."),
              en=("Hazmat", "Craft a piece of the hazmat suit.",
                  "Crafting table: lead over leather pieces (the helmet adds a glass pane).",
                  "Uranium and the reactor are radioactive. Each piece blocks 20% and the full suit blocks it all. It also filters Nether ash.")),
     ]),
    ("arsenal", T + "weapon_assembler",
     ("Arsenal del Núcleo", "Procesadores de la IA, el Ensamblador de Armas y el equipo de tier 3."),
     ("Core Arsenal", "AI processors, the Weapon Assembler and tier 3 gear."),
     [
         dict(id="processor", icon=T + "core_processor", items=[T + "core_processor"],
              es=("Cerebro de la máquina", "Consigue un Procesador del Núcleo.",
                  "No tiene receta. Cofre del núcleo de la Instalación de la IA, jefes (Araña de Asedio 3-5), Ancladores (5 %) y Torretas Centinela (3 %).",
                  "Lo piden casi todas las armas de tier 3, la armadura del Núcleo, el Ensamblador Industrial, el caza y el satélite."),
              en=("Brain of the machine", "Get a Core Processor.",
                  "No recipe. The core chest of AI Installations, bosses (Siege Spider 3-5), Anchors (5%) and Sentry Turrets (3%).",
                  "Needed by almost every tier 3 weapon, Core armor, the Industrial Assembler, the fighter and the satellite.")),
         dict(id="weapon_assembler", icon=T + "weapon_assembler", items=[T + "weapon_assembler"], recipe=True, frame="goal",
              es=("Línea de ensamblaje", "Construye el Ensamblador de Armas.",
                  "Mesa de trabajo: 4 placas + mecanismo + 2 servos + Prensa Automática (se gasta) + acoplador. Pico de diamante para recogerlo.",
                  "Fabrica el arsenal de tier 3, la armadura del Núcleo y de piroxita, la Lanza Térmica y munición especial."),
              en=("Assembly line", "Build the Weapon Assembler.",
                  "Crafting table: 4 plates + mechanism + 2 servos + Automatic Press (consumed) + coupler. Diamond pickaxe to pick it up.",
                  "Makes the tier 3 arsenal, Core and piroxite armor, the Thermal Lance and special ammo.")),
         dict(id="tier3_weapon", icon=T + "assault_rifle",
              items=[T + x for x in ("assault_rifle", "rail_rifle", "grenade_launcher", "rocket_launcher", "pulse_cannon",
                                     "arc_caster", "minigun")], recipe=True,
              es=("Potencia de fuego", "Fabrica un arma de tier 3.",
                  "Ensamblador de Armas: fusil de asalto, rifle de riel, lanzagranadas, lanzacohetes, cañón de impulso, arco voltaico o minigun.",
                  "Las armas para los jefes. Las de fuego piden titanio, placas y Cañones Reforzados; las de energía (riel, impulso, arco), cinetrita y un Procesador del Núcleo."),
              en=("Firepower", "Craft a tier 3 weapon.",
                  "Weapon Assembler: assault rifle, rail rifle, grenade launcher, rocket launcher, pulse cannon, arc caster or minigun.",
                  "Weapons for the bosses. Firearms need titanium, plates and Reinforced Barrels; energy weapons (rail, pulse, arc) need cinetrite and a Core Processor.")),
         dict(id="core_armor", icon=T + "core_chestplate", items=pieces("core_"), recipe=True,
              es=("Escudo del Núcleo", "Fabrica una pieza de la armadura del Núcleo.",
                  "Ensamblador de Armas (el casco y la coraza piden procesador).",
                  "Da un escudo de 4 corazones que se recarga tras 8 s sin recibir daño."),
              en=("Core shield", "Craft a piece of Core armor.",
                  "Weapon Assembler (helmet and chestplate need a processor).",
                  "Gives a 4-heart shield that recharges after 8 s without taking damage.")),
         dict(id="swarm_core", icon=T + "swarm_core", items=[T + "swarm_core"],
              es=("Corazón de la colmena", "Consigue un Núcleo de Enjambre.",
                  "Destruye el Nodo de Colmena dentro de una Colmena del Enjambre (siempre lo suelta). La Matriarca también suelta uno.",
                  "Para la Guía de Enjambre (balas que persiguen) y el kit Mk III del jetpack."),
              en=("Heart of the hive", "Get a Swarm Core.",
                  "Destroy the Hive Node inside a Swarm Hive (always drops one). The Matriarch drops one too.",
                  "For the Swarm Guidance module (homing rounds) and the jetpack Mk III kit.")),
         dict(id="industrial_assembler", icon=T + "industrial_assembler", items=[T + "industrial_assembler"], recipe=True,
              es=("Industria pesada", "Construye el Ensamblador Industrial.",
                  "Mesa de trabajo: 4 titanio + pistón + 2 mecanismos + Ensamblador de Armas + Procesador del Núcleo. Es una estructura de 3×3×3.",
                  "Pide mucha energía (hasta 10 000 FE/t). Hace el Caza del Núcleo, sus acopladores, el reactor de fisión y piezas del taladro."),
              en=("Heavy industry", "Build the Industrial Assembler.",
                  "Crafting table: 4 titanium + piston + 2 mechanisms + Weapon Assembler + Core Processor. It is a 3×3×3 structure.",
                  "Power hungry (up to 10,000 FE/t). Makes the Core Fighter, its couplers, the fission reactor and drill parts.")),
     ]),
    ("guardians", T + "dimensional_drive",
     ("Guardianes", "Los tres jefes del Overworld guardan las piezas del Caza del Núcleo."),
     ("Guardians", "The three Overworld bosses guard the parts of the Core Fighter."),
     [
         dict(id="spider", icon=T + "dimensional_drive", items=[T + "dimensional_drive"], frame="challenge",
              es=("Araña de Asedio", "Derrota a la Araña de Asedio y consigue el Motor Dimensional.",
                  "Bajo la Instalación de la IA (Cicatrices, Tierras Fracturadas, Megaciudad; en mundo normal: badlands, colinas ventosas y llanuras): baja por el pozo y activa la Consola del Núcleo.",
                  "Punto débil: las rodillas; rompe una pata y caerá. El Motor Dimensional es una pieza del caza. Suelta también procesadores."),
              en=("Siege Spider", "Defeat the Siege Spider and get the Dimensional Drive.",
                  "Under the AI Installation (Scars, Fractured Lands, Megacity; in a normal world: badlands, windswept hills and plains): go down the shaft and activate the Core Console.",
                  "Weak spot: the knees; break a leg and it falls. The Dimensional Drive is a fighter part. Also drops processors.")),
         dict(id="watcher", icon=T + "vector_thruster", items=[T + "vector_thruster"], frame="challenge",
              es=("Vigía de la Red", "Derrota al Vigía de la Red y consigue el Propulsor Vectorial.",
                  "En la Antena Repetidora, en las montañas (Picos de Antenas, Tierras Fracturadas; en mundo normal: picos, laderas nevadas, arboledas y colinas ventosas): activa su Consola del Núcleo.",
                  "Vuela y bombardea. Punto débil: los 2 condensadores de la espalda (no sirven los disparos de frente)."),
              en=("Network Watcher", "Defeat the Network Watcher and get the Vector Thruster.",
                  "At the Relay Antenna, in the mountains (Antenna Peaks, Fractured Lands; in a normal world: peaks, snowy slopes, groves and windswept hills): activate its Core Console.",
                  "It flies and bombs. Weak spot: the 2 capacitors on its back (frontal shots don't count).")),
         dict(id="matriarch", icon=T + "adaptive_flight_core", items=[T + "adaptive_flight_core"], frame="challenge",
              es=("Matriarca del Enjambre", "Derrota a la Matriarca y consigue el Núcleo de Vuelo Adaptativo.",
                  "En el Laboratorio del Enjambre, muy bajo tierra en la Instalación Profunda (en mundo normal: la Oscuridad Profunda, bajo las montañas): activa su Consola del Núcleo.",
                  "La más dura de las tres: sin puntos débiles y suelta crías. Lleva el mejor equipo que tengas."),
              en=("Swarm Matriarch", "Defeat the Matriarch and get the Adaptive Flight Core.",
                  "In the Swarm Laboratory, deep underground in the Deep Installation (in a normal world: the Deep Dark, under mountains): activate its Core Console.",
                  "The hardest of the three: no weak spots and it releases broods. Bring your best gear.")),
         dict(id="fighter", icon=T + "core_fighter", items=[T + "core_fighter"], recipe=True, frame="goal",
              es=("Caza del Núcleo", "Ensambla el Caza del Núcleo.",
                  "Ensamblador Industrial: las 3 piezas de los jefes + 24 placas + 32 titanio + 2 procesadores + servos, mecanismos y vidrio (2000 FE/t).",
                  "Nave de combate: W/S empuje, Espacio/Ctrl altura, clic izq. cañones, der. misil. Con acopladores salta al Nether y al End (tecla J)."),
              en=("Core Fighter", "Assemble the Core Fighter.",
                  "Industrial Assembler: the 3 boss parts + 24 plates + 32 titanium + 2 processors + servos, mechanisms and glass (2000 FE/t).",
                  "Combat ship: W/S thrust, Space/Ctrl altitude, left click cannons, right click missile. With couplers it jumps to the Nether and End (J key).")),
     ]),
    ("nether", T + "piroxite_ingot",
     ("Nether", "Calor, ceniza, piroxita y los dos jefes de las forjas."),
     ("Nether", "Heat, ash, piroxite and the two forge bosses."),
     [
         dict(id="enter_nether", icon="minecraft:netherrack", dim="minecraft:the_nether",
              es=("Al infierno industrial", "Entra en el Nether.",
                  "Por un portal normal de obsidiana (el caza solo salta allí después, con el Acoplador del Nether).",
                  "El calor sube sin parar y en algunos biomas hay ceniza: mira el indicador del HUD y prepara protección."),
              en=("Into the industrial hell", "Enter the Nether.",
                  "Through a normal obsidian portal (the fighter can only jump there later, with the Nether Coupler).",
                  "Heat keeps rising and some biomes have ash: watch the HUD gauge and get protection.")),
         dict(id="nether_protection", icon=T + "thermal_cooler", items=[T + "thermal_cooler", T + "ash_filter"], recipe=True,
              es=("Aclimatación", "Fabrica un Refrigerador Térmico o un Filtro de Ceniza.",
                  "Refrigerador: 4 hierro + 2 cobre + 2 bloques de nieve + bloque de redstone. Filtro: mesa de trabajo.",
                  "El Refrigerador (espalda) baja el calor; el Filtro (cara) para la ceniza. El traje antirradiación también filtra la ceniza."),
              en=("Acclimatization", "Craft a Thermal Cooler or an Ash Filter.",
                  "Cooler: 4 iron + 2 copper + 2 snow blocks + redstone block. Filter: crafting table.",
                  "The Cooler (back) lowers heat; the Filter (face) stops ash. The hazmat suit filters ash too.")),
         dict(id="piroxite", icon=T + "piroxite_ingot", all=[T + "piroxite_ingot", T + "slag_alloy"],
              es=("Metales del calor", "Consigue Piroxita y Aleación de Escoria.",
                  "Mena de Piroxita (Y 10 a 117, pico de diamante). Escoria Compactada en el alto horno → Aleación de Escoria.",
                  "Armadura de piroxita, Lanza Térmica, plasma incendiario y el acoplador del caza."),
              en=("Metals of heat", "Get Piroxite and Slag Alloy.",
                  "Piroxite ore (Y 10 to 117, diamond pickaxe). Compacted Slag in a blast furnace → Slag Alloy.",
                  "Piroxite armor, the Thermal Lance, incendiary plasma and the fighter coupler.")),
         dict(id="piroxite_armor", icon=T + "piroxite_chestplate", items=pieces("piroxite_") + pieces("refined_piroxite_"), recipe=True,
              es=("Piel de magma", "Fabrica una pieza de armadura de Piroxita.",
                  "Ensamblador de Armas. Después se refina en Piroxita Abisal (aleación + piroxita + azufre).",
                  "Cada pieza reduce el calor; la Piroxita Abisal completa te hace inmune. Quien te golpea arde."),
              en=("Magma skin", "Craft a piece of Piroxite armor.",
                  "Weapon Assembler. Later refine it into Abyssal Piroxite (alloy + piroxite + sulfur).",
                  "Each piece reduces heat; full Abyssal Piroxite makes you immune. Whoever hits you burns.")),
         dict(id="foundry", icon=T + "nether_coupler", items=[T + "nether_coupler"], frame="challenge",
              es=("Fundidor del Abismo", "Derrota al Fundidor y consigue el Acoplador del Nether.",
                  "En la Fundición del Abismo: activa la Consola junto a la puerta sur.",
                  "Tras sobrecalentarse queda expuesto. El acoplador se instala en el caza con el Ensamblador Industrial (salto al Nether, inmune al fuego)."),
              en=("Abyss Foundry", "Defeat the Foundry and get the Nether Coupler.",
                  "In the Abyss Foundry: activate the Console by the south door.",
                  "After overheating it is exposed. Install the coupler on the fighter with the Industrial Assembler (Nether jump, fire immunity).")),
         dict(id="devourer", icon=T + "forge_heart", items=[T + "forge_heart"], frame="challenge",
              es=("Devorador de Escoria", "Derrota al Devorador y consigue el Núcleo de Forja.",
                  "En la Excavación de Escoria: la Consola está arriba.",
                  "Bajo tierra es invulnerable: hazlo chocar contra una pared o atácalo al salir. El Núcleo de Forja es para la Lanza Térmica."),
              en=("Slag Devourer", "Defeat the Devourer and get the Forge Heart.",
                  "In the Slag Excavation: the Console is at the top.",
                  "It is invulnerable underground: make it hit a wall or strike when it surfaces. The Forge Heart is for the Thermal Lance.")),
         dict(id="thermal_lance", icon=T + "thermal_lance", items=[T + "thermal_lance"], recipe=True,
              es=("Lanza Térmica", "Fabrica la Lanza Térmica.",
                  "Ensamblador de Armas: Núcleo de Forja + 6 piroxita + 4 placas + 2 mecanismos + 6 aleación + célula de plasma.",
                  "Rayo continuo de 24 bloques que se sobrecalienta. Usa células de plasma (plasma incendiario del Laboratorio)."),
              en=("Thermal Lance", "Craft the Thermal Lance.",
                  "Weapon Assembler: Forge Heart + 6 piroxite + 4 plates + 2 mechanisms + 6 alloy + plasma cell.",
                  "A continuous 24-block beam that overheats. Uses plasma cells (incendiary plasma from the Lab).")),
     ]),
    ("end", T + "nullite_ingot",
     ("End", "Los restos de la red de la IA, el dragón corrupto y la órbita."),
     ("End", "The remains of the AI network, the corrupted dragon and orbit."),
     [
         dict(id="enter_end", icon="minecraft:end_stone", dim="minecraft:the_end",
              es=("Sede abandonada", "Entra en el End.",
                  "Por el portal de una fortaleza (búscalo con ojos de ender).",
                  "No hay dragón al llegar: despierta cuando te acercas al centro. Las torres son ahora Torretas-repetidor."),
              en=("Abandoned headquarters", "Enter the End.",
                  "Through a stronghold portal (find it with eyes of ender).",
                  "There is no dragon on arrival: it wakes when you near the center. The towers are now Relay Turrets.")),
         dict(id="dragon", icon=T + "end_coupler", items=[T + "end_coupler"], frame="challenge",
              es=("Dragón Corrupto", "Derrota al Dragón del End Corrupto.",
                  "Acércate a menos de 50 bloques del centro. Destruye las Torretas-repetidor: la más cercana lo cura y cada una le hace daño.",
                  "Su EMP apaga los gadgets (salvo los Mk III). Suelta el Acoplador del End, un Núcleo de Datos, el Núcleo de Navegación y nulita."),
              en=("Corrupted Dragon", "Defeat the Corrupted End Dragon.",
                  "Get within 50 blocks of the center. Destroy the Relay Turrets: the nearest heals it and each one damages it.",
                  "Its EMP shuts down gadgets (except Mk III). Drops the End Coupler, a Data Core, the Navigation Core and nullite.")),
         dict(id="nullite", icon=T + "nullite_ingot", items=[T + "nullite_ingot"],
              es=("Sin fricción", "Consigue un Lingote de Nulita.",
                  "Mena de Nulita en las islas exteriores del End (pico de diamante), cofres de las estructuras del End y el dragón.",
                  "Intrusor de Red, Élitros de Propulsión, Combate Mk III y el acoplador del End."),
              en=("Frictionless", "Get a Nullite Ingot.",
                  "Nullite ore on the outer End islands (diamond pickaxe), End structure chests and the dragon.",
                  "Network Intruder, Thruster Elytra, Combat Mk III and the End coupler.")),
         dict(id="data_core", icon=T + "data_core", items=[T + "data_core"],
              es=("Datos corruptos", "Consigue un Núcleo de Datos Corrupto.",
                  "Dragón, Granjas de Servidores (35 %), el Puerto de Lanzamiento y Proyecciones de Datos (6 %).",
                  "Sube los gadgets a Mk III (inmunes al EMP) y se usa en el Intrusor, los Élitros y el acoplador del End."),
              en=("Corrupted data", "Get a Corrupted Data Core.",
                  "The dragon, Server Farms (35%), the Launch Port and Data Projections (6%).",
                  "Upgrades gadgets to Mk III (EMP proof) and goes into the Intruder, the Elytra and the End coupler.")),
         dict(id="intruder", icon=T + "network_intruder", items=[T + "network_intruder"], recipe=True,
              es=("Acceso concedido", "Fabrica el Intrusor de Red.",
                  "Mesa de trabajo: 4 nulita + procesador + 2 transductores + Núcleo de Datos + mecanismo.",
                  "En la muñeca, pulsa H mirando una máquina de la IA (a 16 bloques): luchará de tu lado 15 s."),
              en=("Access granted", "Craft the Network Intruder.",
                  "Crafting table: 4 nullite + processor + 2 transducers + Data Core + mechanism.",
                  "On your wrist, press H while looking at an AI machine (within 16 blocks): it fights for you for 15 s.")),
         dict(id="launch_port", icon=T + "navigation_core", items=[T + "navigation_core"],
              es=("Rumbo al puerto", "Consigue el Núcleo de Navegación.",
                  "Lo suelta el Dragón Corrupto.",
                  "En el End señala el Puerto de Lanzamiento (uno por mundo, lejos del centro): cofre con nulita, Núcleos de Datos y kits Mk III."),
              en=("Course to the port", "Get the Navigation Core.",
                  "The Corrupted Dragon drops it.",
                  "In the End it points to the Launch Port (one per world, far from the center): chest with nullite, Data Cores and Mk III kits.")),
         dict(id="elytra", icon=T + "thruster_elytra", items=[T + "thruster_elytra"],
              es=("Vuelo propulsado", "Fabrica los Élitros de Propulsión.",
                  "Mesa de trabajo (llena los 9 huecos): Élitros + Jetpack Mk III + Núcleo de Datos + 4 nulita + 2 acopladores.",
                  "Mantén saltar mientras planeas para empujar con gasolina. Se reparan con nulita."),
              en=("Powered flight", "Craft the Thruster Elytra.",
                  "Crafting table (all 9 slots): Elytra + Jetpack Mk III + Data Core + 4 nullite + 2 couplers.",
                  "Hold jump while gliding to thrust with gasoline. Repair them with nullite.")),
         dict(id="mk3", icon=T + "combat_mk3_chestplate", items=pieces("combat_mk3_"), recipe=True,
              es=("Vanguardia", "Fabrica una pieza de Combate Mk III.",
                  "Ensamblador de Armas: placas, piroxita, nulita y titanio.",
                  "La cima de la línea de Combate: necesita materiales de las tres dimensiones."),
              en=("Vanguard", "Craft a Combat Mk III piece.",
                  "Weapon Assembler: plates, piroxite, nullite and titanium.",
                  "The top of the Combat line: it needs materials from all three dimensions.")),
         dict(id="satellite", icon=T + "satellite", impossible=True, frame="challenge",
              es=("Ojos en el cielo", "Pon en órbita el Satélite de Reconocimiento.",
                  "Satélite = 2 sensores de luz solar + 3 titanio + procesador + 2 células de combustible + pararrayos. Úsalo por encima de Y 320 en el Overworld (jetpack, élitros o caza).",
                  "Queda en órbita para todo el servidor. Con el Reloj de Navegación (tecla M) verás el mapa, las estructuras y los marcadores."),
              en=("Eyes in the sky", "Put the Recon Satellite into orbit.",
                  "Satellite = 2 daylight sensors + 3 titanium + processor + 2 fuel cells + lightning rod. Use it above Y 320 in the Overworld (jetpack, elytra or fighter).",
                  "It stays in orbit for the whole server. With the Navigation Watch (M key) you get the map, structures and markers.")),
     ]),
]


# ---------------------------------------------------------------------------------------------- generación

def criteria_of(step):
    if "items" in step:
        crit = {f"has_{i}": {"trigger": "minecraft:inventory_changed",
                             "conditions": {"items": [{"items": [it]}]}} for i, it in enumerate(step["items"])}
        return crit, [list(crit)]                                          # cualquiera
    if "all" in step:
        crit = {it.split(":")[1]: {"trigger": "minecraft:inventory_changed",
                                   "conditions": {"items": [{"items": [it]}]}} for it in step["all"]}
        return crit, [[c] for c in crit]                                   # todos
    if "tag" in step:
        crit = {"has": {"trigger": "minecraft:inventory_changed",
                        "conditions": {"items": [{"tag": T + step["tag"]}]}}}
        return crit, [["has"]]
    if "dim" in step:
        crit = {"entered": {"trigger": "minecraft:changed_dimension", "conditions": {"to": step["dim"]}}}
        return crit, [["entered"]]
    if step.get("impossible"):
        return {"done": {"trigger": "minecraft:impossible"}}, [["done"]]
    raise ValueError(step["id"])


def main():
    if os.path.isdir(ADV_DIR):
        shutil.rmtree(ADV_DIR)
    os.makedirs(ADV_DIR)
    os.makedirs(os.path.dirname(STEPS_JSON), exist_ok=True)
    os.makedirs(TAG_DIR, exist_ok=True)
    for name, values in TAGS.items():
        with open(os.path.join(TAG_DIR, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"replace": False, "values": values}, f, indent=2)
            f.write("\n")

    es, en = {}, {}
    steps_out = []
    parent = T + "root"
    stage_head = T + "root"                                                  # cada etapa: rama nueva desde la anterior
    ids = set()
    for sid, sicon, (es_name, es_desc), (en_name, en_desc), steps in STAGES:
        es[f"guide.tecnocinetico.stage.{sid}"], es[f"guide.tecnocinetico.stage.{sid}.desc"] = es_name, es_desc
        en[f"guide.tecnocinetico.stage.{sid}"], en[f"guide.tecnocinetico.stage.{sid}.desc"] = en_name, en_desc
        out_steps = []
        parent = stage_head
        for n, step in enumerate(steps):
            sid_ = step["id"]
            assert sid_ not in ids, sid_
            ids.add(sid_)
            crit, req = criteria_of(step)
            key = f"advancements.tecnocinetico.guide.{sid_}"
            adv = {
                "parent": parent,
                "display": {
                    "icon": {"item": step["icon"]},
                    "title": {"translate": key + ".title"},
                    "description": {"translate": key + ".description"},
                    "frame": step.get("frame", "task"),
                    "show_toast": True,
                    "announce_to_chat": step.get("frame") == "challenge",
                },
                "criteria": crit,
                "requirements": req,
            }
            with open(os.path.join(ADV_DIR, sid_ + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(adv, f, indent=2, ensure_ascii=False)
                f.write("\n")
            parent = T + "guide/" + sid_
            if n == 0:
                stage_head = parent
            for lang, texts in (("es", step["es"]), ("en", step["en"])):
                d = es if lang == "es" else en
                d[key + ".title"], d[key + ".description"] = texts[0], texts[1]
                d[f"guide.tecnocinetico.{sid_}.where"], d[f"guide.tecnocinetico.{sid_}.use"] = texts[2], texts[3]
            entry = {"id": sid_, "icon": step["icon"]}
            if step.get("recipe"):
                entry["recipe"] = True
            # páginas de información de JEI: los objetos del criterio (si son del mod)
            info = [i for i in step.get("items", []) + step.get("all", []) if i.startswith(T)]
            if info:
                entry["jei"] = info
            out_steps.append(entry)
        steps_out.append({"id": sid, "icon": sicon, "steps": out_steps})

    with open(STEPS_JSON, "w", encoding="utf-8", newline="\n") as f:
        json.dump({"stages": steps_out}, f, indent=2, ensure_ascii=False)
        f.write("\n")

    ui = {
        "es": {
            "guide.tecnocinetico.title": "Terminal de objetivos",
            "guide.tecnocinetico.stages": "Etapas",
            "guide.tecnocinetico.detail": "Detalle",
            "guide.tecnocinetico.where": "Dónde",
            "guide.tecnocinetico.use": "Para qué sirve",
            "guide.tecnocinetico.done": "✔ COMPLETADO",
            "guide.tecnocinetico.pending": "PENDIENTE",
            "guide.tecnocinetico.ahead": "MÁS ADELANTE",
            "guide.tecnocinetico.recipe": "Ver receta",
            "guide.tecnocinetico.total": "PROGRESO %s%% · %s/%s",
            "guide.tecnocinetico.empty": "Sin datos de la guía.",
            "guide.tecnocinetico.jei_where": "§lDónde:§r %s",
            "guide.tecnocinetico.jei_use": "§lPara qué sirve:§r %s",
            "gui.tecnocinetico.tab.objectives": "Objetivos",
            "key.tecnocinetico.objectives": "Terminal de objetivos",
        },
        "en": {
            "guide.tecnocinetico.title": "Objectives terminal",
            "guide.tecnocinetico.stages": "Stages",
            "guide.tecnocinetico.detail": "Detail",
            "guide.tecnocinetico.where": "Where",
            "guide.tecnocinetico.use": "What it is for",
            "guide.tecnocinetico.done": "✔ COMPLETE",
            "guide.tecnocinetico.pending": "PENDING",
            "guide.tecnocinetico.ahead": "LATER",
            "guide.tecnocinetico.recipe": "Show recipe",
            "guide.tecnocinetico.total": "PROGRESS %s%% · %s/%s",
            "guide.tecnocinetico.empty": "No guide data.",
            "guide.tecnocinetico.jei_where": "§lWhere:§r %s",
            "guide.tecnocinetico.jei_use": "§lWhat it is for:§r %s",
            "gui.tecnocinetico.tab.objectives": "Objectives",
            "key.tecnocinetico.objectives": "Objectives terminal",
        },
    }
    es.update(ui["es"])
    en.update(ui["en"])

    for code, d in (("es_es", es), ("en_us", en)):
        path = os.path.join(LANG, code + ".json")
        with open(path, encoding="utf-8") as f:
            lang = json.load(f)
        for k in [k for k in lang if k.startswith("advancements.tecnocinetico.guide.") or k.startswith("guide.tecnocinetico.")]:
            del lang[k]
        lang.update(d)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(lang, f, indent=2, ensure_ascii=False)
            f.write("\n")

    total = sum(len(s["steps"]) for s in steps_out)
    print(f"guía: {len(steps_out)} etapas, {total} pasos")
    subprocess.run([sys.executable, os.path.join(ROOT, "tools", "sync_lang.py")], check=True)


if __name__ == "__main__":
    main()
