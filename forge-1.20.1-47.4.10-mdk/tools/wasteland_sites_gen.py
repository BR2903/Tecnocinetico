"""Sitios del yermo (enemigos y botín, en cualquier tipo de mundo): estructura, structure_set, etiqueta de biomas
y tablas de botín de cofres y de enemigos. Código en worldgen/structure/WastelandSite*.java y BanditCamp.java.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/wasteland_sites_gen.py
Las etiquetas listan los biomas del mod; vanilla_structure_tags.py les añade los vanilla equivalentes.
"""
from world_structures_gen import structure, chest, item, entity_loot, write, DATA, NS
import vanilla_structure_tags

LAND = ["scrap_meadows", "dead_megacity", "ash_taiga", "vitrified_desert", "extraction_scars", "ruined_tundra",
        "fractured_lands", "overgrown_ruins", "industrial_jungle"]


def killed(chance, looting=0.02):
    return [{"condition": "minecraft:killed_by_player"},
            {"condition": "minecraft:random_chance_with_looting", "chance": chance, "looting_multiplier": looting}]


def main():
    # 0: Fortín de Saqueadores
    structure("bandit_camp", "wasteland_site", LAND, {"site": 0}, 30, 11, 74123000, adaptation="beard_thin",
              avoid="survivor_settlement")
    chest("bandit_camp", [
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "entries": [
            item("scrap_metal", 10, 2, 7), item("standard_round", 8, 4, 12), item("shotgun_shell", 6, 3, 8),
            item("rifle_round", 4, 2, 6), item("minecraft:gunpowder", 6, 1, 4), item("minecraft:iron_ingot", 6, 1, 3),
            item("minecraft:copper_ingot", 5, 2, 5), item("lead_nugget", 5, 3, 9), item("minecraft:leather", 4, 1, 3),
            item("minecraft:bread", 6, 1, 3), item("minecraft:cooked_beef", 3, 1, 2), item("minecraft:string", 3, 1, 3),
            item("magazine", 3), item("fuel_canister", 2), item("raw_cinetrite", 3, 1, 3)]},
        {"rolls": 1, "entries": [
            {"type": "minecraft:empty", "weight": 6}, item("crude_kinetic_coupler", 3), item("piezo_transducer", 3),
            item("module_quick_reload", 1), item("module_choke", 1), item("module_speed_loader", 1),
            item("extended_magazine", 1), item("revolver", 1)]}])
    chest("bandit_chief", [
        {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": [
            item("scrap_metal", 8, 4, 10), item("kinetic_round", 6, 4, 10), item("minecraft:iron_ingot", 6, 2, 5),
            item("inercita_ingot", 4, 1, 3), item("cinetrite_ingot", 4, 1, 3), item("minecraft:gold_ingot", 3, 1, 4),
            item("minecraft:diamond", 1, 1, 2), item("fuel_canister", 3), item("shotgun_shell", 4, 4, 10)]},
        {"rolls": 1, "entries": [
            item("module_optic", 2), item("module_extended_mag", 2), item("module_inercita_barrel", 2),
            item("module_scope", 2), item("module_choke", 2), item("module_rifle_barrel", 1),
            item("dash_thruster", 1), item("night_vision_visor", 1)]}])
    entity_loot("bandit", [
        {"rolls": 1, "entries": [{"type": "minecraft:empty", "weight": 2}, item("scrap_metal", 3, 1, 3)]},
        {"rolls": 1, "conditions": killed(0.4, 0.05), "entries": [
            item("standard_round", 3, 1, 4), item("shotgun_shell", 2, 1, 3), item("rifle_round", 1, 1, 2),
            item("minecraft:bread", 2)]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance_with_looting", "chance": 0.6, "looting_multiplier": 0.1}],
         "entries": [item("patched_canvas", 1, 1, 2)]}])
    entity_loot("bandit_chief", [
        {"rolls": 1, "entries": [item("scrap_metal", 1, 6, 12)]},
        {"rolls": 1, "entries": [item("kinetic_round", 1, 6, 12)]},
        {"rolls": 1, "entries": [item("inercita_ingot", 1, 2, 4)]},
        {"rolls": 1, "entries": [
            item("module_optic", 1), item("module_extended_mag", 1), item("module_inercita_barrel", 1),
            item("module_quick_reload", 1), item("module_choke", 1), item("module_scope", 1)]},
        {"rolls": 1, "conditions": killed(0.3, 0.05), "entries": [item("pump_shotgun", 1)]},
        {"rolls": 1, "conditions": killed(0.1, 0.03), "entries": [item("core_processor", 1)]},
        {"rolls": 1, "entries": [item("patched_canvas", 1, 3, 5)]}])
    # 1: Corral del Capataz (la sala de comercio de la IA: aldeanos en celdas)
    structure("capataz_corral", "wasteland_site", LAND, {"site": 1}, 34, 12, 74123001, adaptation="beard_thin",
              avoid="survivor_settlement")
    chest("capataz_corral", [
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "entries": [
            item("minecraft:emerald", 10, 2, 8), item("minecraft:paper", 5, 2, 6), item("minecraft:book", 4, 1, 3),
            item("minecraft:wheat", 5, 3, 9), item("minecraft:bread", 5, 1, 4), item("minecraft:iron_ingot", 5, 1, 3),
            item("scrap_metal", 6, 2, 6), item("standard_round", 5, 4, 10), item("minecraft:redstone", 5, 2, 6),
            item("minecraft:copper_ingot", 4, 2, 5), item("minecraft:name_tag", 1)]},
        {"rolls": 1, "entries": [
            {"type": "minecraft:empty", "weight": 5}, item("core_processor", 2), item("crude_kinetic_coupler", 3),
            item("minecraft:enchanted_book", 2), item("module_optic", 1), item("magazine", 2)]}])
    # 2: Bastión (ciudad de aldeanos libres); lejos de otros Bastiones y de los Corrales
    structure("bastion", "wasteland_site", LAND, {"site": 2}, 48, 16, 74123002, adaptation="beard_thin",
              avoid="survivor_settlement")
    chest("bastion_council", [
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "entries": [
            item("minecraft:emerald", 8, 2, 6), item("minecraft:bread", 8, 2, 5), item("minecraft:iron_ingot", 6, 1, 4),
            item("minecraft:arrow", 6, 4, 12), item("minecraft:paper", 5, 2, 8), item("minecraft:book", 4, 1, 2),
            item("standard_round", 5, 4, 10), item("scrap_metal", 5, 2, 6), item("minecraft:leather", 4, 1, 3),
            item("minecraft:golden_carrot", 2, 1, 3)]},
        {"rolls": 1, "entries": [
            {"type": "minecraft:empty", "weight": 6}, item("minecraft:emerald", 3, 6, 12), item("piezo_transducer", 2),
            item("minecraft:crossbow", 2), item("magazine", 1)]}])
    # juegos del Capataz: premio de la cacería y el cebo (que es real: por eso funciona)
    chest("capataz_reward", [
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("standard_round", 8, 6, 16), item("kinetic_round", 5, 4, 10), item("shotgun_shell", 5, 4, 10),
            item("rifle_round", 4, 4, 8), item("minecraft:cooked_beef", 6, 2, 5), item("minecraft:iron_ingot", 6, 2, 5),
            item("scrap_metal", 6, 4, 10), item("cinetrite_ingot", 3, 1, 3), item("minecraft:golden_apple", 1)]},
        {"rolls": 1, "entries": [
            {"type": "minecraft:empty", "weight": 4}, item("grenade", 3, 2, 4), item("module_quick_reload", 1),
            item("piezo_transducer", 2), item("magazine", 2)]}])
    chest("capataz_bait", [
        {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": [
            item("kinetic_round", 6, 6, 14), item("cinetrite_ingot", 6, 2, 5), item("inercita_ingot", 5, 1, 4),
            item("minecraft:diamond", 3, 1, 3), item("minecraft:emerald", 5, 3, 9), item("guided_round", 2),
            item("kinetic_grenade", 3, 1, 3), item("minecraft:golden_apple", 3, 1, 2), item("titanium_ingot", 4, 1, 3)]},
        {"rolls": 1, "entries": [
            item("module_optic", 2), item("module_extended_mag", 2), item("module_seeker", 1), item("core_processor", 1),
            item("dash_thruster", 1), item("kinetic_servo", 2), item("precision_mechanism", 2)]}])
    # mapas de los cartógrafos del Bastión
    write(DATA / NS / "tags/worldgen/structure/on_raider_maps.json", {"values": ["tecnocinetico:bandit_camp"]})
    write(DATA / NS / "tags/worldgen/structure/on_corral_maps.json", {"values": ["tecnocinetico:capataz_corral"]})
    vanilla_structure_tags.main()
    print("ok: sitios del yermo")


if __name__ == "__main__":
    main()
