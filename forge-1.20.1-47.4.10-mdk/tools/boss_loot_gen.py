"""Botín de los cofres de los sitios con jefe y premios de los juegos del Capataz (usuario, 2026-12-29: rendía más jugar
con el Capataz que saquear a un jefe). Regla: el cofre de un jefe SIEMPRE trae un módulo y materiales de su nivel; el
Capataz da suministros corrientes, y a veces nada (eso lo decide CapatazGames). La Guía de Enjambre (module_seeker) no va
en ningún botín.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/boss_loot_gen.py
"""
from world_structures_gen import chest, item


def pool(entries, lo=1, hi=None, chance=None):
    p = {"rolls": lo if hi is None else {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": entries}
    if chance is not None:
        p["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return p


def modules(*names):
    return [item("module_" + n, 1) for n in names]


# módulos de las armas de los tiers 1-2 (Overworld) y de las pesadas (Nether)
OVERWORLD = modules("optic", "extended_mag", "inercita_barrel", "quick_reload", "choke", "speed_loader", "scope", "rifle_barrel",
                    "suppressor", "drum_mag", "foregrip", "muzzle_brake", "fast_bolt", "cam_pulleys", "stabilizer", "holo_sight",
                    "compensator", "dual_mag")
HEAVY = modules("piercing_barrel", "heavy_barrel", "belt_box", "bipod", "quick_capacitors", "overcharge_coil", "reinforced_rails",
                "big_drum", "quick_drum", "chain_coil", "ionizer", "twin_tube", "rocket_loader", "spin_motor", "big_ammo_box",
                "cooling_jacket")


def nether_extra():
    """Lo que añade el cofre de suministros de la Fundición y la Excavación a los suministros infernales de siempre."""
    return [pool([item("piroxite_ingot", 5, 4, 8), item("titanium_ingot", 4, 4, 8), item("minecraft:diamond", 3, 2, 5),
                  item("kinetic_servo", 3, 1, 2), item("precision_mechanism", 3, 1, 2), item("minecraft:netherite_scrap", 2, 1, 2)], 3, 4),
            pool(HEAVY),
            pool([item("core_processor", 1, 1, 2)], chance=0.6)]


def main():
    # ---- Araña de Asedio: salas de la Instalación (varios cofres) y cofre del núcleo
    chest("ai_installation", [
        pool([item("kinetic_round", 10, 6, 16), item("rifle_round", 6, 4, 10), item("scrap_metal", 6, 4, 9),
              item("cinetrite_ingot", 8, 1, 3), item("inercita_ingot", 6, 1, 3), item("minecraft:iron_ingot", 6, 3, 7),
              item("minecraft:redstone", 5, 4, 10), item("magazine", 3), item("minecraft:quartz", 3, 3, 8)], 4, 6),
        pool([{"type": "minecraft:empty", "weight": 5}, item("deepslate_logic_substrate", 5, 1, 3), item("piezo_transducer", 5, 1, 2),
              item("crude_kinetic_coupler", 4), item("guided_round", 3, 3, 6), item("kinetic_grenade", 3, 1, 3)])])
    chest("ai_core", [
        pool([item("kinetic_round", 6, 16, 32), item("cinetrite_ingot", 8, 3, 7), item("inercita_ingot", 8, 3, 6),
              item("titanium_ingot", 6, 2, 5), item("deepslate_logic_substrate", 5, 2, 4), item("kinetic_servo", 4, 1, 2),
              item("precision_mechanism", 4, 1, 2), item("minecraft:diamond", 5, 2, 4)], 5, 8),
        pool(OVERWORLD, 2),
        pool([item("core_processor", 1, 1, 2)])])
    # ---- Vigía de Red (la mejor munición y óptica) y Matriarca (blindaje y explosivos)
    chest("relay_antenna", [
        pool([item("kinetic_round", 7, 14, 28), item("rifle_round", 6, 8, 16), item("guided_round", 3, 4, 10),
              item("cinetrite_ingot", 7, 2, 6), item("inercita_ingot", 7, 2, 5), item("titanium_ingot", 6, 2, 5),
              item("piezo_transducer", 5, 1, 3), item("precision_mechanism", 4, 1, 2), item("minecraft:diamond", 5, 1, 4)], 5, 8),
        pool(OVERWORLD, 1, 2),
        pool([item("core_processor", 1)], chance=0.6),
        pool([item("night_vision_visor", 1), item("dash_thruster", 1)], chance=0.35)])
    chest("swarm_laboratory", [
        pool([item("kinetic_round", 6, 14, 28), item("shotgun_shell", 5, 8, 16), item("kinetic_grenade", 5, 2, 5),
              item("cinetrite_ingot", 7, 3, 7), item("inercita_ingot", 7, 3, 6), item("titanium_ingot", 6, 3, 6),
              item("ballistic_fabric", 5, 2, 4), item("inercita_plate", 4, 1, 3), item("kinetic_servo", 4, 1, 2),
              item("minecraft:diamond", 5, 2, 5)], 6, 9),
        pool(OVERWORLD, 2),
        pool([item("core_processor", 1, 1, 2)], chance=0.75)])
    # ---- la Draga, el jefe más duro del Overworld: el mejor cofre de los cuatro (sin titanio: va después del Nether)
    chest("sunken_shipyard", [
        pool([item("kinetic_round", 6, 24, 40), item("harpoon_bolt", 5, 8, 16), item("cinetrite_ingot", 7, 5, 9),
              item("inercita_ingot", 7, 5, 9), item("inercita_plate", 7, 4, 8), item("kinetic_servo", 5, 2, 4),
              item("precision_mechanism", 5, 2, 4), item("minecraft:iron_block", 5, 2, 5), item("minecraft:copper_block", 5, 2, 5),
              item("minecraft:diamond", 6, 4, 8), item("minecraft:gold_ingot", 4, 6, 12)], 8, 11),
        pool(OVERWORLD, 2, 3),
        pool([item("core_processor", 1, 2, 3)])])
    # ---- Centro de Datos: nodo de la red sin jefe, un escalón por debajo
    chest("data_center", [
        pool([item("kinetic_round", 6, 8, 18), item("cinetrite_ingot", 6, 1, 4), item("inercita_ingot", 6, 1, 3),
              item("minecraft:redstone", 6, 4, 12), item("minecraft:gold_ingot", 5, 2, 5), item("minecraft:iron_ingot", 5, 3, 8),
              item("deepslate_logic_substrate", 6, 1, 3), item("piezo_transducer", 5, 1, 2), item("minecraft:diamond", 2, 1, 2)], 4, 7),
        pool([{"type": "minecraft:empty", "weight": 9}] + OVERWORLD),
        pool([item("core_processor", 1)], chance=0.35)])
    # ---- juegos del Capataz: suministros corrientes, sin módulos, procesadores, gadgets ni diamantes
    chest("capataz_reward", [
        pool([item("standard_round", 8, 4, 12), item("shotgun_shell", 5, 2, 6), item("rifle_round", 3, 2, 5),
              item("minecraft:bread", 6, 1, 4), item("minecraft:cooked_beef", 5, 1, 3), item("minecraft:iron_ingot", 5, 1, 4),
              item("minecraft:copper_ingot", 5, 2, 5), item("scrap_metal", 7, 2, 7), item("patched_canvas", 4, 1, 2)], 2, 4),
        pool([{"type": "minecraft:empty", "weight": 8}, item("grenade", 2, 1, 2), item("magazine", 1), item("cinetrite_shard", 2, 1, 3)])])
    chest("capataz_bait", [
        pool([item("standard_round", 7, 6, 14), item("kinetic_round", 3, 2, 6), item("shotgun_shell", 5, 3, 8),
              item("minecraft:bread", 5, 2, 4), item("minecraft:iron_ingot", 6, 2, 5), item("scrap_metal", 7, 3, 8),
              item("minecraft:emerald", 3, 1, 3), item("cinetrite_shard", 4, 1, 4), item("fuel_canister", 2)], 3, 4),
        pool([{"type": "minecraft:empty", "weight": 7}, item("grenade", 3, 1, 3), item("magazine", 2), item("piezo_transducer", 1),
              item("minecraft:golden_apple", 1)])])
    print("ok: botín de jefes y juegos del Capataz")


if __name__ == "__main__":
    main()
