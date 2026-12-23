# Tecnocinético

A post-apocalyptic tech mod for **Minecraft 1.20.1 (Forge)**, built as an add-on for **Create**. The world was harvested by an AI, **the Capataz** (the Foreman): trained on everything the old Builders did, it caught their consciousness through the kinetic-crystal network and now treats the world as its farm, and you as its favourite toy. You start from nothing among ruins, recover technology and craft weapons, machines and gear to reach it. Slow, hard progression designed for **playing with friends** (LAN or server). No magic, only technology.

Author: **Bryan Amaya**. *Versión en español: [README_ES.md](README_ES.md).* Story (Spanish): [LORE.md](LORE.md) · [PDF](Tecnocinetico_Lore.pdf).

<!-- TODO: add screenshots or a GIF here, e.g. docs/img/biomes.png, docs/img/boss.png -->

## Features

- **Post-apocalyptic world:** 19 biomes, ruins, survivor settlements, factories, hives, antennas, bunkers, labs and a sunken city. Biomechanical creatures (the Swarm, drones, turrets, corrupted).
- **Bosses:** Siege Spider, Network Watcher and Swarm Matriarch, each with its own arena and consoles.
- **Tiered weapons:** kinetic pistol, shotguns, rifles, sniper, machine gun, minigun, flamethrower, railgun, grenade and rocket launchers, with modules, packaged ammo and a magazine for each weapon.
- **3D armor** for combat and abilities, tactical gear (jetpack, visor, dodge booster…) and a radiation suit.
- **Electric machines** (Forge Energy, compatible with the *Create Crafts & Additions* alternators): automatic press, refiner, charger, ammo fabricator, chemistry lab with fluids, reaction chamber, a 9×9 fission reactor and an industrial assembler. Recipes visible in JEI.
- **Nether (in progress):** reworked vanilla enemies plus new mobs.
- Tools such as the **Combustion Drill** (3×3, runs on gasoline, mines obsidian).

## Requirements

| | Version |
|---|---|
| Minecraft | 1.20.1 |
| Forge | 47.4.10 or later |
| Create | 6.0.x |
| Create Crafts & Additions | 1.3.x |
| JEI | optional (recommended) |

## Install and play

1. Install Forge 1.20.1 and put the Tecnocinético, Create and Create Crafts & Additions `.jar` files in `mods/`.
2. When creating a world, choose **World Type → Postapocalíptico** (large-biome and amplified variants are also available). Vanilla world types are untouched, so the mod works alongside other terrain mods.
3. **Multiplayer:** everyone needs the same mods and versions.
   - LAN: **Open to LAN** lets you toggle **friendly fire** (off by default).
   - Dedicated server: set `level-type=tecnocinetico:post_apocalyptic` in `server.properties` before generating the world. Friendly fire is set in `<world>/serverconfig/tecnocinetico-server.toml` (`friendlyFire`).

## Build from source

From `forge-1.20.1-47.4.10-mdk/` (Java 17):

```sh
gradlew build              # build/libs/tecnocinetico-1.0.0.jar
gradlew runClient          # test client with the mod, Create, Crafts & Additions and JEI
gradlew runGameTestServer  # automated game tests
```

Contributor guide: `AGENTS.md`. Documentation: `forge-1.20.1-47.4.10-mdk/docs/`.

## Tech stack

Java 17 · Minecraft Forge 1.20.1 · Gradle · Create API

## License

**CC BY-NC-SA 4.0**: share and adapt with credit, non-commercial, same license. Third-party sounds keep their own licenses (see `CREDITOS_SONIDOS.md`). Details in `LICENSE.txt`.
Minecraft is a trademark of Mojang Studios; this mod is not affiliated with Mojang or Microsoft.
