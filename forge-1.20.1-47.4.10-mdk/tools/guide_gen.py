"""Genera la guía de progresión: logros del árbol "Tecnocinético" (data/tecnocinetico/advancements/guide/),
la lista de etapas y pasos de la terminal de objetivos (assets/tecnocinetico/guide/steps.json; también la lee el
plugin de JEI para sus páginas de información) y los textos en es_es / en_us.

Cada paso = un logro. Criterios:
  items=[...]        tener cualquiera de esos objetos (uno basta)
  all=[...]          tener todos (la terminal muestra 1/3, 2/3...)
  dim="..."          entrar en esa dimensión
  structure="..."    entrar en esa estructura del mod
  impossible=True    lo concede el código (el satélite, MapEvents.deploy; los nodos, CapatazNetwork)
  also=[...]         no cuenta para el logro: objetos que comparten su página de información en JEI (menas, polvos...)
ESTE archivo manda sobre los textos de la guía: no los cambies en es_es/en_us, que se regeneran desde aquí.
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


WEAPON_MODULES = """
    sawed_off speed_loader choke scope polished_bolt rifle_barrel optic extended_mag inercita_barrel
    quick_reload seeker suppressor drum_mag foregrip muzzle_brake fast_bolt piercing_barrel cam_pulleys
    pin_sight stabilizer bipod heavy_barrel belt_box holo_sight compensator dual_mag quick_capacitors
    overcharge_coil reinforced_rails long_tube big_drum quick_drum wide_emitter focus_lens cell_regulator
    chain_coil ionizer discharge_capacitor twin_tube rocket_loader tracking_computer spin_motor
    big_ammo_box cooling_jacket harpoon_reel
""".split()

EXO_CLASSES = ("shooter", "melee", "explorer", "engineer")
TREE_CLASSES = ("shooter", "melee")                      # estas se mejoran en el Taller, sin Mk II ni Mk III
EXO_MODULES = [T + "power_servos"] + [T + "exo_" + x for x in """
    stabilizer_arms fire_computer auto_loader sprint_reload armor_plates charge_ram hydraulic_fists
    adrenaline climbing_claws terrain_scanner shock_absorbers stealth_field magnetic_arm kinetic_dynamo
    field_welder
""".split()]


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
                  "Es la moneda de los Supervivientes (asentamientos). En el horno da pepitas de hierro, y con lona o cuero hace la armadura de chatarra. La Lona Remendada la sueltan los de Lote y los Saqueadores."),
              en=("Remains of a broken world", "Get Scrap Metal.",
                  "Chests in ruins, bunkers and factories; Batch mobs drop it too.",
                  "It is the Survivors' currency (settlements). Smelted it gives iron nuggets, and with canvas or leather it makes scrap armor. Patched Canvas drops from Batch enemies and Raiders.")),
         dict(id="scrap_armor", icon=T + "scrap_chestplate", items=pieces("scrap_"), recipe=True,
              es=("Blindaje improvisado", "Fabrica una pieza de armadura de chatarra.",
                  "Mesa de trabajo: chatarra y lona o cuero.",
                  "Protege casi como el hierro y, con el conjunto completo, quita un 20 % del daño de proyectiles y explosiones."),
              en=("Improvised plating", "Craft a piece of scrap armor.",
                  "Crafting table: scrap metal and canvas or leather.",
                  "Almost as good as iron; the full set cuts projectile and explosion damage by 20%.")),
         dict(id="cinetrite", icon=T + "cinetrite_ingot", items=[T + "cinetrite_ingot"],
              also=[T + "cinetrite_ore", T + "deepslate_cinetrite_ore", T + "raw_cinetrite", T + "cinetrite_cluster", T + "cinetrite_dust", T + "cinetrite_shard"],
              es=("El cristal que lo cambió todo", "Talla Cinetrita en Bruto y consigue un Cristal de Cinetrita.",
                  "Mena de Cinetrita (Y -64 a 72, pico de hierro). Tállala en el Cortapiedras o púlela con papel de lija de Create.",
                  "Es la base de casi todo el mod: martillo, piezas, armas, munición cinética y máquinas. Molida da 2 de polvo, y cada polvo vuelve a ser un cristal en el horno."),
              en=("The crystal that changed everything", "Cut Raw Cinetrite into a Cinetrite Crystal.",
                  "Cinetrite ore (Y -64 to 72, iron pickaxe). Cut it in a Stonecutter or polish it with Create's sandpaper.",
                  "The base of almost everything in the mod: hammer, parts, weapons, kinetic ammo and machines. Grinding gives 2 dust, and each dust turns back into a crystal in a furnace.")),
         dict(id="hammer", icon=T + "kinetic_hammer", items=[T + "kinetic_hammer"], recipe=True,
              es=("Golpe a golpe", "Fabrica el Martillo Cinético.",
                  "Mesa de trabajo: 2 lingotes de hierro, 1 Cristal de Cinetrita y 2 palos.",
                  "Pica como un pico de hierro y es la herramienta de la Prensa de Ensamblaje: cada pieza se forja a martillazos."),
              en=("Blow by blow", "Craft the Kinetic Hammer.",
                  "Crafting table: 2 iron ingots, 1 Cinetrite Crystal and 2 sticks.",
                  "Mines like an iron pickaxe and works the Assembly Press: every part is forged with hammer blows.")),
         dict(id="inercita", icon=T + "inercita_ingot", items=[T + "inercita_ingot"],
              also=[T + "inercita_ore", T + "deepslate_inercita_ore", T + "raw_inercita", T + "inercita_dust"],
              es=("Metal que contiene", "Consigue un Lingote de Inercita.",
                  "Mena de Inercita (Y -64 a 30, hace falta pico de DIAMANTE). También la suelta el Cuerpo de Enjambre (25 %).",
                  "Absorbe la vibración de la cinetrita: sin ella no hay Aleación Industrial, ni prensa, ni Banco de Armas."),
              en=("Metal that holds", "Get an Inercita Ingot.",
                  "Inercita ore (Y -64 to 30, needs a DIAMOND pickaxe). Also from Swarm Bodies (25%).",
                  "It absorbs cinetrite's vibration: without it there is no Industrial Alloy, no press and no Weapon Bench.")),
         dict(id="tin", icon=T + "tin_ingot", all=[T + "tin_ingot", T + "lead_ingot"],
              also=[T + "tin_ore", T + "deepslate_tin_ore", T + "raw_tin", T + "tin_dust", T + "lead_ore", T + "deepslate_lead_ore", T + "raw_lead", T + "lead_dust"],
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
                  "Prensa: hierro + aleación + fragmento → 2 acopladores; cobre + cristal → transductor; losa de pizarra profunda rocosa + redstone + estaño → sustrato.",
                  "Son las piezas del Banco de Armas, de los gadgets y de casi todas las máquinas."),
              en=("Precision parts", "Press a Coupler, a Transducer and a Logic Substrate.",
                  "Press: iron + alloy + shard → 2 couplers; copper + crystal → transducer; cobbled deepslate slab + redstone + tin → substrate.",
                  "Parts of the Weapon Bench, the gadgets and nearly every machine.")),
         dict(id="bow", icon=T + "compound_bow", items=[T + "compound_bow"], recipe=True, frame="goal",
              es=("Poleas y chatarra", "Fabrica el Arco de Poleas.",
                  "Mesa de trabajo: 3 chatarra + 2 lingotes de cobre + 3 cuerdas. Flechas de Chatarra: chatarra + palo + pluma (salen 6); también sirven las normales.",
                  "Tu primera arma a distancia: se tensa en 0,7 s y pega más que un arco normal, sin ruido y con flechas que se recuperan. Pero rebotan en las máquinas de la IA (mitad de daño). Luego llegan el Revólver, la Escopeta de Caño y el Rifle de Cerrojo."),
              en=("Pulleys and scrap", "Craft the Pulley Bow.",
                  "Crafting table: 3 scrap + 2 copper ingots + 3 string. Scrap Arrows: scrap + stick + feather (makes 6); normal arrows work too.",
                  "Your first ranged weapon: full draw in 0.7 s and harder hits than a normal bow, silent, with arrows you can pick up. They glance off the AI's machines (half damage). The Revolver, Pipe Shotgun and Bolt Rifle come next.")),
         dict(id="first_gun", icon=T + "revolver", items=[T + x for x in ("revolver", "pipe_shotgun", "bolt_rifle")], recipe=True,
              es=("Pólvora otra vez", "Fabrica un Revólver, una Escopeta de Caño o un Rifle de Cerrojo.",
                  "Mesa de trabajo. Cañón: 2 hierro + pepita. Mecanismo de Disparo: 2 hierro + 2 pepitas + cobre (salen 2). La Escopeta de Caño no los pide: 3 hierro + gancho de cuerda + 3 tablones de cualquier madera.",
                  "Las armas de fuego de tier 1: clic izquierdo dispara, derecho apunta, R recarga. Revólver, corto y rápido; escopeta, de cerca; rifle, de lejos (usa peines: 3 pepitas de hierro, salen 2)."),
              en=("Gunpowder again", "Craft a Revolver, a Pipe Shotgun or a Bolt Rifle.",
                  "Crafting table. Barrel: 2 iron + nugget. Firing Mechanism: 2 iron + 2 nuggets + copper (makes 2). The Pipe Shotgun needs neither: 3 iron + tripwire hook + 3 planks of any wood.",
                  "Tier 1 firearms: left click fires, right click aims, R reloads. Revolver, short and quick; shotgun, up close; rifle, at range (uses stripper clips: 3 iron nuggets, makes 2).")),
         dict(id="ammo", icon=T + "kinetic_round", items=[T + "kinetic_round", T + "kinetic_shotgun_shell", T + "kinetic_rifle_round"], recipe=True,
              es=("Una bala para cada enemigo", "Fabrica munición cinética.",
                  "Bala Normal = cobre + 2 pepitas de plomo + pólvora. Bala, Cartucho o Bala de Rifle + 2 fragmentos de cinetrita = su versión Cinética.",
                  "Las normales son para la carne (Lote, saqueadores, mobs); en las máquinas de la IA (drones, torretas, Enjambre, jefes) rebotan y hacen la mitad. Las cinéticas son para las máquinas: daño completo y un impacto extra; a la carne la atraviesan y le hacen solo el 60 %. Lleva de las dos."),
              en=("A round for every enemy", "Craft kinetic ammo.",
                  "Standard Round = copper + 2 lead nuggets + gunpowder. Round, Shell or Rifle Round + 2 cinetrite shards = its Kinetic version.",
                  "Standard rounds are for flesh (Lote, bandits, mobs); they glance off the AI's machines (drones, turrets, Swarm, bosses) for half damage. Kinetic rounds are for machines: full damage plus an extra impact; they pass through flesh and deal only 60%. Carry both.")),
         dict(id="harpoon", icon=T + "harpoon_gun", items=[T + "harpoon_gun"], recipe=True, also=[T + "harpoon_bolt", T + "oxygen_tank"],
              es=("Bajo el agua", "Fabrica el Arpón Neumático.",
                  "Mesa de trabajo: cañón + Mecanismo de Disparo + hierro + 2 cobre + 2 tablones. Virotes: 2 hierro + cobre (salen 3); se recogen del suelo.",
                  "El agua frena las balas: pierden fuerza a los 6 bloques y se paran a los 16 (los perdigones, a los 5). A tus enemigos les pasa igual. Las cinéticas llegan el doble y el Rifle de Riel casi no lo nota. El lanzallamas no enciende y el Arco Voltaico electrifica el agua, contigo dentro. El arpón va recto y pega 20; en tierra, 12. Para bajar más rato, fabrica el Tanque de Oxígeno (5 min de aire)."),
              en=("Underwater", "Craft the Pneumatic Harpoon.",
                  "Crafting table: barrel + Firing Mechanism + iron + 2 copper + 2 planks. Bolts: 2 iron + copper (makes 3); pick them up after use.",
                  "Water slows bullets: they weaken after 6 blocks and stop at 16 (pellets at 5). The same goes for your enemies. Kinetic rounds reach twice as far and the Rail Rifle barely notices. The flamethrower won't light and the Arc Caster electrifies the water, with you in it. The harpoon flies straight and hits for 20; on land, 12. To stay down longer, craft the Oxygen Tank (5 min of air).")),
         dict(id="grenades", icon=T + "grenade", items=[T + x for x in ("grenade", "kinetic_grenade")], recipe=True,
              es=("Fuego en la mano", "Fabrica una Granada.",
                  "Mesa de trabajo: 2 hierro + 2 pólvora + hilo (salen 2). Con 2 fragmentos de cinetrita se vuelve Granada Cinética.",
                  "Mantén el clic derecho para lanzar más lejos y suelta: estalla a los 2,5 s de quitar la anilla, también en tu mano. Limpia grupos y rompe terreno; también es la munición del Lanzagranadas."),
              en=("Fire in hand", "Craft a Grenade.",
                  "Crafting table: 2 iron + 2 gunpowder + string (makes 2). With 2 cinetrite shards it becomes a Kinetic Grenade.",
                  "Hold right click to throw farther, then release: it explodes 2.5 s after the pin is pulled, even in your hand. Clears groups and breaks terrain; also the Grenade Launcher's ammo.")),
         dict(id="bench", icon=T + "weapon_bench", items=[T + "weapon_bench"], recipe=True,
              es=("Banco de trabajo del armero", "Construye el Banco de Armas Cinético.",
                  "Mesa de trabajo: 2 inercita + acoplador + 4 hierro + transductor.",
                  "Es donde se instalan y quitan los módulos de las armas (no en la mesa de trabajo). Muestra las estadísticas del arma con lo que lleva puesto."),
              en=("The gunsmith's bench", "Build the Kinetic Weapon Bench.",
                  "Crafting table: 2 inercita + coupler + 4 iron + transducer.",
                  "Where weapon modules are installed and removed (not at the crafting table). It shows the weapon's stats with what it has on.")),
         dict(id="module", icon=T + "module_optic",
              items=[T + "module_" + x for x in WEAPON_MODULES], recipe=True,
              es=("Mejor que de fábrica", "Fabrica un módulo de arma.",
                  "Mesa de trabajo. Casi todas las armas de disparo tienen los suyos: el nombre del arma sale en la descripción del módulo. Los más baratos: Cartuchera Rápida (lona o cuero y pepitas), Cañones Recortados (tijeras y chatarra) y Visor de Pines para el arco. También en cofres y con el Armero de los asentamientos.",
                  "Las armas base disparan sin ayuda: los módulos les dan puntería, alcance, daño o recarga."),
              en=("Better than stock", "Craft a weapon module.",
                  "Crafting table. Almost every ranged weapon has its own: the module's description names the weapon. The cheapest: Speed Loader (canvas or leather and nuggets), Sawed-off Barrels (shears and scrap) and the bow's Pin Sight. Also in chests and from settlement Gunsmiths.",
                  "Base weapons fire with no help: modules add aim assist, range, damage or reload speed.")),
         dict(id="mk1", icon=T + "combat_mk1_chestplate", items=pieces("combat_mk1_"), recipe=True,
              es=("Equipo de combate", "Fabrica una pieza de Combate Mk I.",
                  "Mesa de trabajo: hierro, chatarra y lona o cuero.",
                  "Cada pieza da algo de velocidad y vida. Es el primer escalón de la línea de Combate (Mk II y Mk III después)."),
              en=("Combat kit", "Craft a Combat Mk I piece.",
                  "Crafting table: iron, scrap and canvas or leather.",
                  "Each piece adds a bit of speed and health. First step of the Combat line (Mk II and Mk III later).")),
         dict(id="exo_frame", icon=T + "exo_frame_shooter_mk1", items=[T + "exo_frame_mk1"] + [T + f"exo_frame_{c}_mk1" for c in EXO_CLASSES[:3]], recipe=True,
              es=("Esqueleto de metal", "Fabrica un Marco de Exoesqueleto de la clase que prefieras.",
                  "Mesa de trabajo: hierro + 2 cobre + transductor + bloque de redstone. El Tirador añade un Mecanismo de Disparo; el Combatiente, 2 bloques de hierro; el Explorador, 2 plumas y una brújula; el Ingeniero, solo más hierro.",
                  "Póntelo con la tecla J, debajo de la armadura. Abre bolsillos y los puertos de gadgets y módulos. Los bonos de clase gastan batería: cárgalo en el Cargador de Células. Puedes cambiar de clase cambiando de marco."),
              en=("Metal skeleton", "Craft an Exoskeleton Frame of the class you like.",
                  "Crafting table: iron + 2 copper + transducer + redstone block. The Marksman adds a Firing Mechanism; the Brawler, 2 iron blocks; the Scout, 2 feathers and a compass; the Engineer, just more iron.",
                  "Put it on with the J key, under your armor. It opens pockets and the gadget and module ports. Class bonuses use battery: charge it in the Cell Charger. Swap frames to change class.")),
         dict(id="exo_workshop", icon=T + "exo_workshop", items=[T + "exo_workshop"], recipe=True,
              es=("A tu medida", "Construye el Taller de Exoesqueletos.",
                  "Mesa de trabajo: 2 pistones + transductor + acoplador + 5 hierro.",
                  "Necesita tres bloques libres de alto. Ahí se mejoran los marcos de Combatiente y de Tirador (las demás clases, más adelante), con tres filas cada uno. Cada mejora se paga con materiales y, al completar una fila, eliges una habilidad activa para la tecla V: Furia, Inamovible o Meteoro; o Fuego a Discreción, Marcado o Salva de Micromisiles. Las armas de tier 4 y 5 piden llevar puesto el exoesqueleto de su clase."),
              en=("Made to measure", "Build the Exoskeleton Workshop.",
                  "Crafting table: 2 pistons + transducer + coupler + 5 iron.",
                  "It needs three free blocks of height. It upgrades the Brawler and Marksman frames (the other classes will come later), with three rows each. Each upgrade is paid with materials and, once a row is complete, you choose one active ability for the V key: Fury, Immovable or Meteor; or Free Fire, Mark Targets or Micro-Missile Salvo. Tier 4 and 5 weapons require wearing their class's exoskeleton.")),
         dict(id="dash", icon=T + "dash_thruster", items=[T + "dash_thruster", T + "night_vision_visor"], recipe=True,
              es=("Gadgets", "Fabrica un Impulsor de Esquiva o un Visor Nocturno.",
                  "Impulsor: 2 cobre + transductor + 2 hierro + acoplador. Visor: 2 lonas o cueros + cristal + 2 vidrio tintado + transductor.",
                  "Se equipan en los puertos del Exoesqueleto (J): hace falta un marco puesto. Alt izquierdo esquiva; N enciende el visor. Se recargan con su célula (clic derecho o en la mesa) o en el Cargador de Células."),
              en=("Gadgets", "Craft a Dash Thruster or a Night Vision Visor.",
                  "Thruster: 2 copper + transducer + 2 iron + coupler. Visor: 2 canvas or leather + crystal + 2 tinted glass + transducer.",
                  "They go in the Exoskeleton ports (J), so you need a frame on. Left Alt dashes; N toggles the visor. Recharge them with their cell (right click or crafting table) or in the Cell Charger.")),
     ]),
    ("power", T + "auto_kinetic_press",
     ("Electricidad", "Energía de Create Crafts & Additions (FE), máquinas automáticas y menas multiplicadas."),
     ("Electricity", "Power from Create Crafts & Additions (FE), automatic machines and multiplied ores."),
     [
         dict(id="power", icon=T + "fuel_generator", tag="guide_power_sources",
              es=("Hágase la corriente", "Consigue una fuente de energía: un alternador de Crafts & Additions o un Generador de Combustible.",
                  "El alternador de Create Crafts & Additions convierte la rotación de Create en FE. El Generador de Combustible quema gasolina.",
                  "Todas las máquinas automáticas del mod funcionan con FE (no con rotación). Pegadas al generador reciben la energía solas. De lejos: un Conector sobre el generador, otro sobre la máquina y clic derecho en los dos con un Carrete de cobre."),
              en=("Let there be current", "Get a power source: a Crafts & Additions alternator or a Fuel Generator.",
                  "Create Crafts & Additions' alternator turns Create rotation into FE. The Fuel Generator burns gasoline.",
                  "Every automatic machine in the mod runs on FE (not rotation). Touching the generator they get power on their own. From afar: a Connector on the generator, another on the machine, and right-click both with a Copper Spool.")),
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
         dict(id="exo_module", icon=T + "exo_stabilizer_arms", items=EXO_MODULES, recipe=True,
              es=("Piezas a medida", "Fabrica un módulo de exoesqueleto.",
                  "Mesa de trabajo: un transductor y piezas de cada módulo (servos, pistones, cobre...). Mira la clase en su descripción.",
                  "Van en los puertos de clase del marco (1 en Mk I, 2 en Mk II, 3 en Mk III) y solo funcionan en un marco de su clase. Algunos se activan con V (habilidad) o B (sigilo). Los del Combatiente y el Tirador son piezas para el Taller de Exoesqueletos."),
              en=("Custom parts", "Craft an exoskeleton module.",
                  "Crafting table: a transducer plus each module's parts (servos, pistons, copper...). Its description names the class.",
                  "They go in the frame's class ports (1 on Mk I, 2 on Mk II, 3 on Mk III) and only work on a frame of their class. Some are triggered with V (ability) or B (stealth). The Brawler's and Marksman's are parts for the Exoskeleton Workshop.")),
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
         dict(id="electric_furnace", icon=T + "electric_furnace", items=[T + "electric_furnace"], recipe=True,
              es=("Fuego sin carbón", "Construye el Horno Eléctrico.",
                  "Mesa de trabajo: horno + 4 hierro + 2 cobre + resistencia + placa.",
                  "Cocina con energía. Se mejora con hasta 3 Bobinas de Alta Temperatura (más rápido) y 3 Aislantes Térmicos (gasta menos)."),
              en=("Fire without coal", "Build the Electric Furnace.",
                  "Crafting table: furnace + 4 iron + 2 copper + resistor + plate.",
                  "Smelts on power. Upgrade it with up to 3 High-Temperature Coils (faster) and 3 Thermal Insulation (cheaper).")),
         dict(id="lab", icon=T + "chemical_lab", items=[T + "chemical_lab"], recipe=True,
              es=("Química de supervivencia", "Construye el Laboratorio Químico.",
                  "Mesa de trabajo: 4 estaño + frasco de cristal + 2 placas + caldero + servo.",
                  "Con Ácido Sulfúrico saca 3 polvos por mena. También hace refrigerante, pólvora, combustible cinético y plasma incendiario."),
              en=("Survival chemistry", "Build the Chemical Lab.",
                  "Crafting table: 4 tin + glass bottle + 2 plates + cauldron + servo.",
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
                                     "flamethrower", "kinetic_blade", "kinetic_gloves", "chainsaw")], recipe=True,
              es=("Arsenal de tier 2", "Fabrica un arma de tier 2.",
                  "Mesa de trabajo, con Cañón Reforzado (cañón + 2 placas de inercita) y Mecanismo de Disparo: subfusil, rifle semiautomático, escopeta de corredera, ametralladora, francotirador, lanzallamas, cuchilla, guantes o motosierra.",
                  "Mucho más daño y cadencia que las armas de chatarra. La motosierra y el lanzallamas usan combustible."),
              en=("Tier 2 arsenal", "Craft a tier 2 weapon.",
                  "Crafting table, with a Reinforced Barrel (barrel + 2 inercita plates) and Firing Mechanism: SMG, semi-auto rifle, pump shotgun, machine gun, sniper, flamethrower, blade, gloves or chainsaw.",
                  "Far more damage and fire rate than scrap weapons. The chainsaw and flamethrower use fuel.")),
         dict(id="tier2_armor", icon=T + "combat_mk2_chestplate",
              items=pieces("inercita_") + pieces("tactical_") + pieces("exo_") + pieces("combat_mk2_"), recipe=True,
              es=("Blindaje de tier 2", "Fabrica una pieza de armadura de Inercita, Táctica, de Choque o Combate Mk II.",
                  "Mesa de trabajo, con placas, tela balística o servos de la Prensa Automática.",
                  "Inercita: la que más aguanta, pero corres y saltas menos. Táctica: velocidad y menos retroceso. Choque: salto y golpes cinéticos. Mk II: equilibrio."),
              en=("Tier 2 armor", "Craft a piece of Inercita, Tactical, Shock or Combat Mk II armor.",
                  "Crafting table, with plates, ballistic fabric or servos from the Automatic Press.",
                  "Inercita: the toughest, but you run and jump less. Tactical: speed and less recoil. Shock: kinetic jump and blows. Mk II: balance.")),
         dict(id="exo_mk2", icon=T + "exo_frame_explorer_mk2", items=[T + f"exo_frame_{c}_mk2" for c in EXO_CLASSES if c not in TREE_CLASSES], recipe=True,
              es=("Exoesqueleto Mk II", "Mejora tu marco a Mk II.",
                  "Mesa de trabajo: tu Marco Mk I + 2 servos + 2 Placas de Inercita. Solo el Explorador y el Ingeniero: los demás se mejoran en el Taller de Exoesqueletos.",
                  "Doble de batería (40 000 FE), mejores bonos, más bolsillos y un segundo puerto de clase."),
              en=("Exoskeleton Mk II", "Upgrade your frame to Mk II.",
                  "Crafting table: your Mk I Frame + 2 servos + 2 Inercita Plates. Scout and Engineer only: the others are upgraded at the Exoskeleton Workshop.",
                  "Double battery (40,000 FE), better bonuses, more pockets and a second class port.")),
         dict(id="jetpack", icon=T + "jetpack", items=[T + "jetpack"], recipe=True,
              es=("Despegue", "Fabrica el Jetpack Cinético.",
                  "Mesa de trabajo: 2 inercita + acoplador + 2 bloques de cobre + bloque de redstone + 2 barrotes.",
                  "Va en la espalda del Exoesqueleto y gasta gasolina (Depósitos de Combustible o Células de Combustible Cinético); reposta solo de tu inventario. Se mejora con kits Mk II y Mk III."),
              en=("Liftoff", "Craft the Kinetic Jetpack.",
                  "Crafting table: 2 inercita + coupler + 2 copper blocks + redstone block + 2 iron bars.",
                  "Goes in the Exoskeleton back slot and burns gasoline (Fuel Canisters or Kinetic Fuel Cells); it refuels itself from your inventory. Upgrade it with Mk II and Mk III kits.")),
         dict(id="fuel", icon=T + "fuel_canister", items=[T + "fuel_canister", T + "gasoline_bucket"],
              es=("Oro negro", "Consigue combustible: un Depósito de Combustible o un cubo de gasolina.",
                  "A mano: Depósito Vacío (3 hierro + pepita = 2) + 2 de Combustible Improvisado (carbón + polvo de hueso). En serie: Bomba de Extracción sobre una bolsa de petróleo → Refinería (petróleo → gasolina), que la envasa en Depósitos Vacíos.",
                  "Combustible del jetpack, la motosierra, el lanzallamas y el Generador de Combustible. El Depósito Vacío vuelve a ti: clic derecho con él sobre un cubo de gasolina en el inventario llena hasta 4."),
              en=("Black gold", "Get gasoline: a Fuel Canister or a gasoline bucket.",
                  "By hand: Empty Canister (3 iron + nugget = 2) + 2 Improvised Fuel (coal + bone meal). In bulk: Extraction Pump over an oil pocket → Refinery (oil → gasoline), which fills Empty Canisters.",
                  "Fuel for the jetpack, chainsaw, flamethrower and Fuel Generator. You get the Empty Canister back: right-click with it on a gasoline bucket in your inventory to fill up to 4.")),
         dict(id="kinetic_fuel", icon=T + "kinetic_fuel_cell", items=[T + "kinetic_fuel_cell", T + "kinetic_fuel_bucket"],
              es=("Combustible Cinético", "Consigue Combustible Cinético.",
                  "Laboratorio Químico: 1 cubo de gasolina + 2 fragmentos de cinetrita. Cubo + 2 Células Vacías (hierro + cobre) = 2 Células.",
                  "Rinde el triple que la gasolina en el jetpack, y en el Generador da 1200 FE/t en vez de 400. Base del plasma incendiario y del satélite."),
              en=("Kinetic Fuel", "Get Kinetic Fuel.",
                  "Chemical Lab: 1 bucket of gasoline + 2 cinetrite shards. Bucket + 2 Empty Cells (iron + copper) = 2 Cells.",
                  "Three times the output of gasoline in the jetpack, and 1200 FE/t instead of 400 in the Generator. Base of incendiary plasma and the satellite.")),
         dict(id="hazmat", icon=T + "hazmat_helmet", items=pieces("hazmat_"), recipe=True,
              es=("Antirradiación", "Fabrica una pieza del traje antirradiación.",
                  "Mesa de trabajo: plomo sobre piezas de armadura de cuero, que también se cosen con lona (el casco lleva un panel de vidrio).",
                  "El uranio y el reactor irradian. Cada pieza quita un 20 % y el traje completo la anula. También filtra la ceniza del Nether."),
              en=("Hazmat", "Craft a piece of the hazmat suit.",
                  "Crafting table: lead over leather armor pieces, which can also be sewn from canvas (the helmet adds a glass pane).",
                  "Uranium and the reactor are radioactive. Each piece blocks 20% and the full suit blocks it all. It also filters Nether ash.")),
     ]),
    ("guardians", T + "dimensional_drive",
     ("Guardianes", "Procesadores, el Ensamblador de Armas y los cuatro jefes que guardan las piezas del Caza."),
     ("Guardians", "Processors, the Weapon Assembler and the four bosses that guard the Fighter's parts."),
     [
         dict(id="processor", icon=T + "core_processor", items=[T + "core_processor"],
              es=("Cerebro de la máquina", "Consigue un Procesador del Capataz.",
                  "No tiene receta. Cofres de los sitios con jefe (seguro en el núcleo de la Instalación de la IA), jefes (Araña de Asedio 3-5), Ancladores (5 %) y Torretas Centinela (3 %).",
                  "Lo piden casi todas las armas de tier 3, el Ensamblador Industrial, el caza y el satélite."),
              en=("Brain of the machine", "Get a Foreman Processor.",
                  "No recipe. Chests at boss sites (guaranteed in the AI Installation core), bosses (Siege Spider 3-5), Anchors (5%) and Sentry Turrets (3%).",
                  "Needed by almost every tier 3 weapon, the Industrial Assembler, the fighter and the satellite.")),
         dict(id="weapon_assembler", icon=T + "weapon_assembler", items=[T + "weapon_assembler"], recipe=True, frame="goal",
              es=("Línea de ensamblaje", "Construye el Ensamblador de Armas.",
                  "Mesa de trabajo: 4 placas + mecanismo + 2 servos + Prensa Automática (se gasta) + acoplador. Pico de diamante para recogerlo.",
                  "Fabrica el arsenal de tier 3, la armadura de piroxita, la Lanza Térmica y munición especial."),
              en=("Assembly line", "Build the Weapon Assembler.",
                  "Crafting table: 4 plates + mechanism + 2 servos + Automatic Press (consumed) + coupler. Diamond pickaxe to pick it up.",
                  "Makes the tier 3 arsenal, piroxite armor, the Thermal Lance and special ammo.")),
         dict(id="bastion", icon="minecraft:emerald", structure="bastion",
              es=("Los que resisten", "Entra en un Bastión.",
                  "Ciudades amuralladas de aldeanos libres, en la mayoría de las tierras secas (en mundo normal: llanuras, taiga, desierto, sabana, badlands...). Hay pocas: explora o usa el Reloj de Navegación.",
                  "Comerciantes de armadura, ingeniería, medicina y mapas; el Cartógrafo vende mapas a los nodos del Capataz. Libera aldeanos de los Corrales para ganar reputación: mejores precios y tratos. Matar aldeanos la hunde."),
              en=("Those who resist", "Enter a Bastion.",
                  "Walled cities of free villagers, in most dry lands (in a normal world: plains, taiga, desert, savanna, badlands...). They are rare: explore or use the Navigation Watch.",
                  "Armor, engineering, medicine and map merchants; the Cartographer sells maps to the Foreman's nodes. Free villagers from the Corrals to earn reputation: better prices and deals. Killing villagers ruins it.")),
         dict(id="spider", icon=T + "dimensional_drive", items=[T + "dimensional_drive"], frame="challenge",
              es=("Araña de Asedio", "Derrota a la Araña de Asedio y consigue el Motor Dimensional.",
                  "Bajo la Instalación de la IA (Cicatrices, Tierras Fracturadas, Megaciudad; en mundo normal: badlands, colinas ventosas y llanuras): baja por el pozo y activa la Consola del Capataz.",
                  "Puntos débiles: las rodillas. Cada pata tiene su vida (la luz parpadea cuando le queda poca); al romperla cae unos segundos y cojea más. Sin patas no anda ni gira: ponte a su espalda, pero cuidado con los misiles. El Motor Dimensional es una pieza del caza. Suelta también procesadores."),
              en=("Siege Spider", "Defeat the Siege Spider and get the Dimensional Drive.",
                  "Under the AI Installation (Scars, Fractured Lands, Megacity; in a normal world: badlands, windswept hills and plains): go down the shaft and activate the Foreman Console.",
                  "Weak spots: the knees. Each leg has its own health (its light flickers when low); breaking one drops the spider for a few seconds and makes it limp more. With no legs it can't walk or turn: get behind it, but watch out for the missiles. The Dimensional Drive is a fighter part. Also drops processors.")),
         dict(id="watcher", icon=T + "vector_thruster", items=[T + "vector_thruster"], frame="challenge",
              es=("Vigía de la Red", "Derrota al Vigía de la Red y consigue el Propulsor Vectorial.",
                  "En la Antena Repetidora, en las montañas (Cumbres de las Antenas, Tierras Fracturadas; en mundo normal: picos, laderas nevadas, arboledas y colinas ventosas): activa su Consola del Capataz.",
                  "Punto débil: los 2 condensadores de la espalda (los disparos de frente no sirven). Siempre te mira, pero tras su pulso EMP se queda quieto con el ojo cerrado: ponte detrás. Al romper uno cae al suelo unos segundos y luego vuela más bajo y lento; sin los dos no hay más pulsos. Cuando marque un círculo a tus pies, apártate: baja en picado con el anillo de cuchillas."),
              en=("Network Watcher", "Defeat the Network Watcher and get the Vector Thruster.",
                  "At the Relay Antenna, in the mountains (Antenna Peaks, Fractured Lands; in a normal world: peaks, snowy slopes, groves and windswept hills): activate its Foreman Console.",
                  "Weak spot: the 2 capacitors on its back (frontal shots don't count). It always watches you, but after its EMP pulse it stays still with its eye shut: get behind it. Breaking one drops it to the ground for a few seconds, then it flies lower and slower; without both there are no more pulses. When it marks a circle at your feet, move: it dives with its ring of blades.")),
         dict(id="matriarch", icon=T + "adaptive_flight_core", items=[T + "adaptive_flight_core"], frame="challenge",
              es=("Matriarca del Enjambre", "Derrota a la Matriarca y consigue el Núcleo de Vuelo Adaptativo.",
                  "En el Laboratorio del Enjambre, muy bajo tierra en la Instalación Profunda (en mundo normal: la Oscuridad Profunda, bajo las montañas): activa su Consola del Capataz.",
                  "Sin puntos débiles. Lleva hasta 6 crías en las cápsulas de la espalda y las suelta por detrás: cada cápsula vacía es una cría suelta. Si echa el cuerpo atrás, va a embestir: apártate a un lado. Si levanta los dos brazos, golpea el suelo: sal de los círculos. Si abre los brazos, quiere atraparte: si te encierra en la incubadora del pecho, te quita vida y se cura hasta que rompáis la reja, desde dentro o desde delante. Al romperla cae aturdida y recibe más daño."),
              en=("Swarm Matriarch", "Defeat the Matriarch and get the Adaptive Flight Core.",
                  "In the Swarm Laboratory, deep underground in the Deep Installation (in a normal world: the Deep Dark, under mountains): activate its Foreman Console.",
                  "No weak spots. It carries up to 6 broodlings in the capsules on its back and releases them behind it: each empty capsule is a loose broodling. If it leans back, it is about to charge: step aside. If it raises both arms, it slams the ground: leave the circles. If it opens its arms, it wants to catch you: locked in its chest incubator, you lose health and it heals until the bars are broken, from inside or from the front. Breaking them stuns it and it takes more damage.")),
         dict(id="dredger", icon=T + "pressure_hull", items=[T + "pressure_hull"], frame="challenge", also=[T + "dredger_claw"],
              es=("La Draga", "Derrota a la Draga y consigue el Casco Presurizado.",
                  "En el Astillero Sumergido, en el fondo del mar (en mundo normal: océanos): una grúa amarilla asoma del agua. Entra buceando en la cabina del operario y activa su Consola del Capataz.",
                  "El jefe más duro del Overworld. Lleva el Arpón, el Tanque de Oxígeno y tu mejor armadura. Corta sus brazos: cada uno le quita vida y ataques. El barrido se esquiva subiendo o bajando; si te agarra, que un amigo le pegue al brazo. Las campanas de buceo tienen aire. También suelta la Garra de la Draga: agarra mobs, los usa de escudo y los lanza."),
              en=("The Dredger", "Defeat the Dredger and get the Pressure Hull.",
                  "At the Sunken Shipyard, on the sea floor (in a normal world: oceans): a yellow crane rises above the water. Dive into the operator's cabin and activate its Foreman Console.",
                  "The toughest Overworld boss. Bring the Harpoon, the Oxygen Tank and your best armor. Cut its arms: each one costs it health and attacks. Dodge the sweep by going up or down; if it grabs you, have a friend hit the arm. The diving bells hold air. It also drops the Dredger Claw: grabs mobs, uses them as a shield and throws them.")),
         dict(id="swarm_core", icon=T + "swarm_core", items=[T + "swarm_core"],
              es=("Corazón de la colmena", "Consigue un Núcleo de Enjambre.",
                  "Destruye el Nodo de Colmena dentro de una Colmena del Enjambre (siempre lo suelta). La Matriarca también suelta uno.",
                  "Para la Guía de Enjambre (balas que persiguen) y el kit Mk III del jetpack."),
              en=("Heart of the hive", "Get a Swarm Core.",
                  "Destroy the Hive Node inside a Swarm Hive (always drops one). The Matriarch drops one too.",
                  "For the Swarm Guidance module (homing rounds) and the jetpack Mk III kit.")),
         dict(id="network_node", icon=T + "network_node_core", impossible=True, frame="challenge",
              es=("Cortar la red", "Destruye uno de los 9 nodos principales del Capataz.",
                  "Están en sitios fijos de cada mundo. En el Overworld, 4 los guardan los jefes (hay que matarlos dentro de la estructura principal) y 3 son Centros de Datos, donde se rompe el Núcleo de la Red. En el Nether hay 2: la Fundición y la Excavación que tienen servidores del Capataz. El Cartógrafo de los Bastiones vende mapas a los dos mundos.",
                  "Cada nodo cae para siempre y para todo el servidor. Cuantos menos le quedan, menos seguro está el Capataz."),
              en=("Cut the network", "Destroy one of the Foreman's 9 main nodes.",
                  "They are at fixed places in each world. In the Overworld, 4 are guarded by the bosses (kill them inside the main structure) and 3 are Data Centers, where you break the Network Core. In the Nether there are 2: the Foundry and the Excavation that hold the Foreman's servers. Bastion Cartographers sell maps to both worlds.",
                  "Each node falls forever and for the whole server. The fewer remain, the less sure the Foreman is.")),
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
              also=[T + "piroxite_ore", T + "raw_piroxite", T + "piroxite_dust", T + "compacted_slag"],
              es=("Metales del calor", "Consigue Piroxita y Aleación de Escoria.",
                  "Mena de Piroxita (Y 10 a 117, pico de diamante): no se funde, se enfría en el Laboratorio Químico con refrigerante (1 cubo = 4 lingotes). Escoria Compactada en el alto horno → Aleación de Escoria.",
                  "Armadura de piroxita, Lanza Térmica, plasma incendiario y el acoplador del caza. Refrigerante: 1 cubo de agua + 4 bolas de nieve + 1 lapislázuli."),
              en=("Metals of heat", "Get Piroxite and Slag Alloy.",
                  "Piroxite ore (Y 10 to 117, diamond pickaxe): it does not melt, chill it in the Chemical Lab with coolant (1 bucket = 4 ingots). Compacted Slag in a blast furnace → Slag Alloy.",
                  "Piroxite armor, the Thermal Lance, incendiary plasma and the fighter coupler. Coolant: 1 water bucket + 4 snowballs + 1 lapis lazuli.")),
         dict(id="piroxite_armor", icon=T + "piroxite_chestplate", items=pieces("piroxite_") + pieces("refined_piroxite_"), recipe=True,
              es=("Piel de magma", "Fabrica una pieza de armadura de Piroxita.",
                  "Ensamblador de Armas. Después se refina en Piroxita Abisal (aleación + piroxita + azufre).",
                  "Cada pieza reduce el calor; la Piroxita Abisal completa te hace inmune. Quien te golpea arde."),
              en=("Magma skin", "Craft a piece of Piroxite armor.",
                  "Weapon Assembler. Later refine it into Abyssal Piroxite (alloy + piroxite + sulfur).",
                  "Each piece reduces heat; full Abyssal Piroxite makes you immune. Whoever hits you burns.")),
         dict(id="thermal_optic", icon=T + "thermal_optic", items=[T + "thermal_optic"],
              es=("El ojo que quema", "Consigue una Óptica Térmica.",
                  "La suelta solo el Centinela de Ceniza del Nether (50 % si lo mata un jugador; más con Botín). Con el Ensamblador Industrial ya se fabrica: 8 cuarzo + 2 varas de blaze + 4 aleación de escoria + mecanismo.",
                  "El Ensamblador Industrial pide 4 y la Cámara de Reacción 1: son los ojos con los que sus brazos trabajan con precisión."),
              en=("The burning eye", "Get a Thermal Optic.",
                  "Only dropped by the Nether's Ash Sentinel (50% when killed by a player; more with Looting). Once you have the Industrial Assembler you can make it: 8 quartz + 2 blaze rods + 4 slag alloy + mechanism.",
                  "The Industrial Assembler needs 4 and the Reaction Chamber 1: they are the eyes that let the arms work with precision.")),
         dict(id="foundry", icon=T + "nether_coupler", items=[T + "nether_coupler"], frame="challenge",
              also=[T + "abyssal_component"],
              es=("Fundidor del Abismo", "Derrota al Fundidor y consigue el Acoplador del Nether.",
                  "En la Fundición del Abismo: activa la Consola junto a la puerta sur.",
                  "Su coraza al rojo frena casi todo el daño: atráelo delante de una válvula de refrigerante (una en cada pilar) y ábrela para agrietarla unos segundos. Gastada, la válvula tarda 25 s en recargarse: ve rotando. Tras sobrecalentarse se queda quieto, el mejor momento. El acoplador se instala en el caza con el Ensamblador Industrial (salto al Nether, inmune al fuego). También suelta Componentes de Forja Abisal: con uno, el Refrigerador, el Filtro o las Botas de Anclaje suben a Mk II."),
              en=("Abyss Foundry", "Defeat the Foundry and get the Nether Coupler.",
                  "In the Abyss Foundry: activate the Console by the south door.",
                  "Its red-hot shell stops most damage: lure it in front of a coolant valve (one on each pillar) and open it to crack the shell for a few seconds. A used valve takes 25 s to refill, so rotate. After overheating it stands still: the best moment. Install the coupler on the fighter with the Industrial Assembler (Nether jump, fire immunity). It also drops Abyssal Forge Components: one upgrades the Cooler, Filter or Anchor Boots to Mk II.")),
         dict(id="devourer", icon=T + "forge_heart", items=[T + "forge_heart"], frame="challenge",
              es=("Devorador de Escoria", "Derrota al Devorador y consigue el Núcleo de Forja.",
                  "En la Excavación de Escoria: la Consola está arriba.",
                  "No ve, caza por el ruido: agachado no te oye, y un arma con silenciador tampoco. Arranca la perforadora en su cuadro de mando y aléjate: la embestirá y la broca le arrancará una placa (tiene 3, que frenan casi todo el daño). Los pisones lo distraen. Sin placas ya no se esconde. El Núcleo de Forja es para la Lanza Térmica."),
              en=("Slag Devourer", "Defeat the Devourer and get the Forge Heart.",
                  "In the Slag Excavation: the Console is at the top.",
                  "It is blind and hunts by noise: it cannot hear you sneaking, nor a suppressed gun. Start the drill at its control panel and walk away: it will ram it and the auger will tear off a plate (it has 3, which stop most damage). Tampers distract it. With no plates left it stops hiding. The Forge Heart is for the Thermal Lance.")),
         dict(id="thermal_lance", icon=T + "thermal_lance", items=[T + "thermal_lance"], recipe=True,
              es=("Lanza Térmica", "Fabrica la Lanza Térmica.",
                  "Ensamblador de Armas: Núcleo de Forja + 6 piroxita + 4 placas + 2 mecanismos + 6 aleación + célula de plasma.",
                  "Rayo continuo de 24 bloques que se sobrecalienta. Usa células de plasma (plasma incendiario del Laboratorio)."),
              en=("Thermal Lance", "Craft the Thermal Lance.",
                  "Weapon Assembler: Forge Heart + 6 piroxite + 4 plates + 2 mechanisms + 6 alloy + plasma cell.",
                  "A continuous 24-block beam that overheats. Uses plasma cells (incendiary plasma from the Lab).")),
     ]),
    ("arsenal", T + "weapon_assembler",
     ("Arsenal del Capataz", "El Ensamblador Industrial, el titanio, el equipo de tier 3 y el Caza."),
     ("Foreman Arsenal", "The Industrial Assembler, titanium, tier 3 gear and the Fighter."),
     [
         dict(id="industrial_assembler", icon=T + "industrial_assembler", items=[T + "industrial_assembler"], recipe=True,
              es=("Industria pesada", "Construye el Ensamblador Industrial.",
                  "Mesa de trabajo: 4 Ópticas Térmicas (Centinela de Ceniza, Nether) + placa + 2 mecanismos + Ensamblador de Armas + Procesador del Capataz. Es una estructura de 3×3×3.",
                  "Pide mucha energía (hasta 10 000 FE/t). Hace la Cámara de Reacción (y con ella el titanio), el Caza del Capataz, sus acopladores, el reactor de fisión y piezas del taladro."),
              en=("Heavy industry", "Build the Industrial Assembler.",
                  "Crafting table: 4 Thermal Optics (Ash Sentinel, Nether) + plate + 2 mechanisms + Weapon Assembler + Foreman Processor. It is a 3×3×3 structure.",
                  "Power hungry (up to 10,000 FE/t). Makes the Reaction Chamber (and so titanium), the Foreman Fighter, its couplers, the fission reactor and drill parts.")),
         dict(id="reaction_chamber", icon=T + "reaction_chamber", items=[T + "reaction_chamber"], recipe=True,
              es=("Reacción controlada", "Construye la Cámara de Reacción.",
                  "Solo en el Ensamblador Industrial: Óptica Térmica + 4 placas + 2 mecanismos + 2 bloques de plomo + vidrio tintado + bloque de redstone + acoplador (400 FE/t).",
                  "Es la única forma de procesar titanio, uranio y nulita. Ajusta frecuencia e intensidad para mantener la estabilidad o perderás la carga."),
              en=("Controlled reaction", "Build the Reaction Chamber.",
                  "Only in the Industrial Assembler: Thermal Optic + 4 plates + 2 mechanisms + 2 lead blocks + tinted glass + redstone block + coupler (400 FE/t).",
                  "The only way to process titanium, uranium and nullite. Tune frequency and intensity to keep it stable or you lose the batch.")),
         dict(id="titanium", icon=T + "titanium_ingot", items=[T + "titanium_ingot"],
              es=("Titanio", "Consigue un Lingote de Titanio.",
                  "Mena de Titanio (Y -64 a -8, pico de hierro) o polvo de titanio del Refinador → Cámara de Reacción. No se funde en el horno. También hay lingotes en los cofres de los jefes.",
                  "Armas de tier 3, cargadores de fusil, el taladro, el reactor y el caza."),
              en=("Titanium", "Get a Titanium Ingot.",
                  "Titanium ore (Y -64 to -8, iron pickaxe) or titanium dust from the Refiner → Reaction Chamber. It cannot be smelted. Boss chests also hold ingots.",
                  "Tier 3 weapons, rifle magazines, the drill, the reactor and the fighter.")),
         dict(id="uranium_cell", icon=T + "uranium_cell", items=[T + "uranium_cell"], recipe=True,
              also=[T + "raw_uranium", T + "uranium_ingot", T + "bio_scanner", T + "aqua_propulsor"],
              es=("Para siempre", "Fabrica una Pila de Uranio.",
                  "Mesa de trabajo: 2 Pastillas de Uranio (Cámara de Reacción) + 4 plomo + 2 titanio + transductor.",
                  "Júntala en la mesa con el Visor de Visión Nocturna, el Bioescáner o el Propulsor Acuático: dejan de gastarse para siempre. Una pila por gadget. No irradia."),
              en=("Forever", "Craft a Uranium Cell.",
                  "Crafting table: 2 Uranium Pellets (Reaction Chamber) + 4 lead + 2 titanium + transducer.",
                  "Combine it in a crafting table with the Night Vision Visor, the Bio Scanner or the Aqua Propulsor: they never run out again. One cell per gadget. Not radioactive.")),
         dict(id="tier3_weapon", icon=T + "assault_rifle",
              items=[T + x for x in ("assault_rifle", "rail_rifle", "grenade_launcher", "rocket_launcher", "pulse_cannon", "gravity_shotgun",
                                     "arc_caster", "minigun")], recipe=True,
              es=("Potencia de fuego", "Fabrica un arma de tier 3.",
                  "Ensamblador de Armas: fusil de asalto, rifle de riel, lanzagranadas, lanzacohetes, cañón de impulso, Escopeta de Gravedad, arco voltaico o minigun.",
                  "Las armas para los jefes. Todas piden titanio. Las de fuego, además, placas y Cañones Reforzados; las de energía (riel, impulso, arco), cinetrita y un Procesador del Capataz. La Escopeta de Gravedad tira al suelo a los que vuelan."),
              en=("Firepower", "Craft a tier 3 weapon.",
                  "Weapon Assembler: assault rifle, rail rifle, grenade launcher, rocket launcher, pulse cannon, Gravity Shotgun, arc caster or minigun.",
                  "Weapons for the bosses. All of them need titanium. Firearms also need plates and Reinforced Barrels; energy weapons (rail, pulse, arc) need cinetrite and a Foreman Processor. The Gravity Shotgun slams flyers into the ground.")),
         dict(id="drill", icon=T + "combustion_drill", items=[T + "combustion_drill"], recipe=True,
              es=("A través de la montaña", "Fabrica el Taladro de Combustión.",
                  "Ensamblador Industrial: Cabezal de Perforación (titanio, 4 diamantes, placas, servo) y Motor de Combustión. Se montan en el Ensamblador de Armas con 4 titanio, 2 placas y un Depósito de Combustible.",
                  "Mina a gran velocidad gastando combustible."),
              en=("Through the mountain", "Craft the Combustion Drill.",
                  "Industrial Assembler: Drill Head (titanium, 4 diamonds, plates, servo) and Combustion Engine. Join them in the Weapon Assembler with 4 titanium, 2 plates and a Fuel Canister.",
                  "Mines at high speed, burning fuel.")),
         dict(id="reactor", icon=T + "fission_reactor_kit", items=[T + "fission_reactor_kit"], recipe=True,
              es=("El átomo", "Fabrica el Reactor de Fisión.",
                  "Ensamblador Industrial: 16 bloques de plomo, 32 titanio, 24 vidrio, 2 procesadores, mecanismos, servos, placas, cobre y redstone. Combustible: 6 titanio + 3 uranio = 1 barra.",
                  "Hasta 4000 FE/t, lo que pide el Caza. Necesita refrigerante o agua y traje antirradiación: a 1000° explota. La barra agotada se recicla en la Cámara de Reacción."),
              en=("The atom", "Craft the Fission Reactor.",
                  "Industrial Assembler: 16 lead blocks, 32 titanium, 24 glass, 2 processors, mechanisms, servos, plates, copper and redstone. Fuel: 6 titanium + 3 uranium = 1 rod.",
                  "Up to 4000 FE/t, what the Fighter needs. It needs coolant or water and a hazmat suit: at 1000° it explodes. Depleted rods are recycled in the Reaction Chamber.")),
         dict(id="fighter", icon=T + "core_fighter", items=[T + "core_fighter"], recipe=True, frame="goal",
              es=("Caza del Capataz", "Ensambla el Caza del Capataz.",
                  "Ensamblador Industrial: las 4 piezas de los jefes del Overworld + 24 placas + 32 titanio + 2 procesadores + servos y mecanismos (2000 FE/t).",
                  "Nave de combate de dos plazas: W/S empuje, Espacio/Ctrl altura, clic izq. cañones, der. misil. Si sube otra persona, va detrás y lleva los misiles. También se sumerge, con aire en la cabina. Con acopladores salta al Nether y al End (tecla J)."),
              en=("Foreman Fighter", "Assemble the Foreman Fighter.",
                  "Industrial Assembler: the 4 Overworld boss parts + 24 plates + 32 titanium + 2 processors + servos and mechanisms (2000 FE/t).",
                  "Two-seat combat ship: W/S thrust, Space/Ctrl altitude, left click cannons, right click missile. A second player sits behind and takes over the missiles. It also dives, with air in the cabin. With couplers it jumps to the Nether and End (J key).")),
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
              also=[T + "nullite_ore", T + "raw_nullite", T + "nullite_dust"],
              es=("Sin fricción", "Consigue un Lingote de Nulita.",
                  "Mena de Nulita en las islas exteriores del End (pico de diamante) → Cámara de Reacción: no se funde en el horno. También en cofres de las estructuras del End y el dragón.",
                  "Intrusor de Red, Élitros de Propulsión, Combate Mk III y el acoplador del End."),
              en=("Frictionless", "Get a Nullite Ingot.",
                  "Nullite ore on the outer End islands (diamond pickaxe) → Reaction Chamber: it cannot be smelted. Also in End structure chests and from the dragon.",
                  "Network Intruder, Thruster Elytra, Combat Mk III and the End coupler.")),
         dict(id="data_core", icon=T + "data_core", items=[T + "data_core"],
              es=("Datos corruptos", "Consigue un Núcleo de Datos Corrupto.",
                  "Dragón, Granjas de Servidores (35 %), el Puerto de Lanzamiento y Proyecciones de Datos (6 %).",
                  "Sube los gadgets del Nether de Mk II a Mk III (inmunes al EMP) y se usa en el Intrusor, los Élitros y el acoplador del End."),
              en=("Corrupted data", "Get a Corrupted Data Core.",
                  "The dragon, Server Farms (35%), the Launch Port and Data Projections (6%).",
                  "Upgrades Nether gadgets from Mk II to Mk III (EMP proof) and goes into the Intruder, the Elytra and the End coupler.")),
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
         dict(id="exo_mk3", icon=T + "exo_frame_explorer_mk3", items=[T + f"exo_frame_{c}_mk3" for c in EXO_CLASSES if c not in TREE_CLASSES], recipe=True,
              es=("Exoesqueleto Mk III", "Mejora tu marco a Mk III.",
                  "Mesa de trabajo: tu Marco Mk II + 3 nulita + Procesador del Capataz.",
                  "80 000 FE de batería, los mejores bonos de clase y el tercer puerto de clase."),
              en=("Exoskeleton Mk III", "Upgrade your frame to Mk III.",
                  "Crafting table: your Mk II Frame + 3 nullite + Foreman Processor.",
                  "80,000 FE of battery, the best class bonuses and the third class port.")),
         dict(id="nullite_armor", icon=T + "nullite_chestplate", items=pieces("nullite_"), recipe=True,
              es=("Armadura de Nulita", "Fabrica una pieza de armadura de Nulita.",
                  "Ensamblador de Armas: nulita, perlas de ender y un mecanismo o un servo.",
                  "La armadura de tier 3 del End. Con las 4 piezas, la tecla Z te hace intocable 15 s (90 s de enfriamiento). Con 4 nulita, una perla de ender y tu Impulsor de Esquiva se hace el Impulsor de Nulita: teletransporta y no usa batería."),
              en=("Nullite Armor", "Craft a piece of Nullite armor.",
                  "Weapon Assembler: nullite, ender pearls and a mechanism or servo.",
                  "The End's tier 3 armor. With all 4 pieces, the Z key makes you untouchable for 15 s (90 s cooldown). 4 nullite, an ender pearl and your Dash Thruster make the Nullite Thruster: it teleports and needs no battery.")),
         dict(id="mk3", icon=T + "combat_mk3_chestplate", items=pieces("combat_mk3_"), recipe=True,
              es=("Vanguardia", "Fabrica una pieza de Combate Mk III.",
                  "Ensamblador de Armas: placas, piroxita, nulita y titanio.",
                  "La cima de la línea de Combate: necesita materiales de las tres dimensiones."),
              en=("Vanguard", "Craft a Combat Mk III piece.",
                  "Weapon Assembler: plates, piroxite, nullite and titanium.",
                  "The top of the Combat line: it needs materials from all three dimensions.")),
         dict(id="watch", icon=T + "wrist_map", items=[T + "wrist_map"], recipe=True,
              es=("Reloj de Navegación", "Fabrica el Reloj de Navegación.",
                  "Mesa de trabajo: 4 lonas o cueros + panel de vidrio + 2 redstone + brújula + placa de inercita.",
                  "En la muñeca del Exoesqueleto o en la mano, la tecla M abre el mapa con estructuras y marcadores. «Buscar» da la más cercana; «Otra», la siguiente. Necesita el satélite en órbita."),
              en=("Navigation Watch", "Craft the Navigation Watch.",
                  "Crafting table: 4 canvas or leather + glass pane + 2 redstone + compass + inercita plate.",
                  "On the Exoskeleton's wrist or in your hand, the M key opens the map with structures and markers. 'Search' gives the closest one; 'Another', the next. It needs the satellite in orbit.")),
         dict(id="satellite", icon=T + "satellite", impossible=True, frame="challenge",
              es=("Ojos en el cielo", "Pon en órbita el Satélite de Reconocimiento.",
                  "Satélite = 2 sensores de luz solar + 3 placas de inercita + procesador + 2 células de combustible + pararrayos. Úsalo por encima de Y 320 en el Overworld (jetpack, élitros o caza).",
                  "Queda en órbita para todo el servidor. Con el Reloj de Navegación (tecla M) verás el mapa, las estructuras y los marcadores."),
              en=("Eyes in the sky", "Put the Recon Satellite into orbit.",
                  "Satellite = 2 daylight sensors + 3 inercita plates + processor + 2 fuel cells + lightning rod. Use it above Y 320 in the Overworld (jetpack, elytra or fighter).",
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
    if "structure" in step:
        crit = {"entered": {"trigger": "minecraft:location", "conditions": {"player": [
            {"condition": "minecraft:entity_properties", "entity": "this",
             "predicate": {"location": {"structure": T + step["structure"]}}}]}}}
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
            info = [i for i in step.get("items", []) + step.get("all", []) + step.get("also", []) if i.startswith(T)]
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
