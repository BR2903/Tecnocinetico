package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.capataz.SpectatorEntity;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.lore.CapatazAdaptation;
import com.bryanamaya.tecnocinetico.lore.CapatazAdaptation.Style;
import com.bryanamaya.tecnocinetico.lore.CapatazVoice;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** El Espectador (vuela, se va sin su jugador) y la adaptación de los mobs de Lote al estilo del jugador. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class CapatazWatchGameTests {

    private static Player player(GameTestHelper h) {
        return new Player(h.getLevel(), h.absolutePos(BlockPos.ZERO), 0,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "constructor")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
    }

    /** Sin su jugador conectado, el Espectador sube y desaparece (no se queda flotando para siempre). */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void spectatorLeavesWithoutItsPlayer(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos col = h.absolutePos(new BlockPos(1, 0, 1));
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, col.getX(), col.getZ());
        SpectatorEntity s = ModEntities.SPECTATOR.get().create(level);
        s.watch(java.util.UUID.randomUUID());
        s.moveTo(col.getX() + 0.5, top + 3, col.getZ() + 0.5, 0, 0);
        level.addFreshEntity(s);
        double y0 = s.getY();
        h.runAfterDelay(20, () -> h.assertTrue(s.isLeaving() && s.getY() > y0 && s.isNoGravity(), "El Espectador no se va sin su jugador"));
        h.runAfterDelay(120, () -> {
            h.assertTrue(s.isRemoved(), "El Espectador sigue ahí tras irse");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void loteAdaptsToPlayerStyle(GameTestHelper h) {
        Player gunner = player(h), brawler = player(h);
        CapatazVoice.data(gunner).putInt(Style.RANGED.key, Style.RANGED.level2);
        CapatazVoice.data(gunner).putInt(Style.MELEE.key, 5);
        CapatazVoice.data(brawler).putInt(Style.MELEE.key, Style.MELEE.level1);
        CapatazVoice.data(brawler).putInt(Style.RANGED.key, 500);                  // dispara mucho más: lo cuerpo a cuerpo es minoría
        h.assertTrue(CapatazAdaptation.level(gunner, Style.RANGED) == 2 && CapatazAdaptation.level(gunner, Style.MELEE) == 0,
                "Niveles mal calculados para el tirador");
        h.assertTrue(CapatazAdaptation.level(brawler, Style.MELEE) == 0, "Un estilo minoritario no debería adaptarse");

        var zombie = h.spawn(ModEntities.CORRUPTED.get(), new BlockPos(2, 1, 2));
        double armor = zombie.getAttributeValue(Attributes.ARMOR);
        CapatazAdaptation.apply(zombie, gunner);
        h.assertTrue(zombie.getAttributeValue(Attributes.ARMOR) >= armor + 6
                        && zombie.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SCRAP_HELMET.get()),
                "El Lote no se blindó contra el tirador");
        zombie.discard();
        h.succeed();
    }

    private static net.minecraftforge.common.util.FakePlayer survivorAt(GameTestHelper h, BlockPos rel) {
        var level = h.getLevel();
        var fp = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "presa"));
        BlockPos col = h.absolutePos(rel);
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, col.getX(), col.getZ());
        fp.setPos(col.getX() + 0.5, top, col.getZ() + 0.5);
        return fp;
    }

    /**
     * Lote de un juego del Capataz que persigue a ESTE jugador: las pruebas corren a la vez y muy cerca, y contar o
     * borrar por radio se llevaba los de la otra prueba. Altura amplia: el Lote sale sobre el terreno, y las estructuras
     * que generan otras pruebas cerca pueden dejarlo muy por encima del jugador.
     */
    private static java.util.List<net.minecraft.world.entity.Mob> gameMobs(GameTestHelper h, BlockPos around, net.minecraft.world.entity.player.Player p) {
        return h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(around).inflate(24, 256, 24),
                m -> m.getPersistentData().getBoolean("TecnocineticoGame") && m.getTarget() == p);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void capatazHuntWavesAndReward(GameTestHelper h) {
        var p = survivorAt(h, new BlockPos(1, 0, 1));
        h.assertTrue(com.bryanamaya.tecnocinetico.lore.CapatazGames.start(p, com.bryanamaya.tecnocinetico.lore.CapatazGames.Type.HUNT),
                "La cacería no empezó");
        long now = h.getLevel().getGameTime();
        com.bryanamaya.tecnocinetico.lore.CapatazGames.step(p, now);
        var first = gameMobs(h, p.blockPosition(), p);
        for (var type : java.util.List.of(com.bryanamaya.tecnocinetico.entity.ModEntities.CORRUPTED_BRAWLER.get(),
                com.bryanamaya.tecnocinetico.entity.ModEntities.CORRUPTED_FRAME.get(), com.bryanamaya.tecnocinetico.entity.ModEntities.CORRUPTED_GUNNER.get())) {
            h.assertTrue(first.stream().anyMatch(m -> m.getType() == type) || first.stream().anyMatch(m -> m.getType() == com.bryanamaya.tecnocinetico.entity.ModEntities.CORRUPTED_DROWNED.get()),
                    "Falta en la primera oleada: " + type);
        }
        h.assertTrue(first.size() >= 3 && first.stream().anyMatch(m -> m.getTarget() == p), "La primera oleada no salió: " + first.size());
        com.bryanamaya.tecnocinetico.lore.CapatazGames.step(p, now + com.bryanamaya.tecnocinetico.lore.CapatazGames.HUNT_TICKS);
        h.assertTrue(com.bryanamaya.tecnocinetico.lore.CapatazGames.game(p) == null, "La cacería no terminó a su hora");
        h.assertTrue(gameMobs(h, p.blockPosition(), p).size() > first.size(), "No salieron las otras oleadas");
        gameMobs(h, p.blockPosition(), p).forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }

    /** Los premios del Capataz son corrientes; los cofres de los sitios con jefe traen siempre un módulo y rinden más. */
    @GameTest(template = "empty")
    public static void bossChestsBeatCapatazGifts(GameTestHelper h) {
        var level = h.getLevel();
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, h.absolutePos(BlockPos.ZERO).getCenter())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        java.util.function.Function<String, java.util.List<java.util.List<net.minecraft.world.item.ItemStack>>> roll = id -> {
            var table = level.getServer().getLootData().getLootTable(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tecnocinetico", "chests/" + id));
            return java.util.stream.IntStream.range(0, 150).<java.util.List<net.minecraft.world.item.ItemStack>>mapToObj(i -> table.getRandomItems(params)).toList();
        };
        java.util.function.Predicate<net.minecraft.world.item.ItemStack> module = s -> net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem()).getPath().startsWith("module_");
        for (String id : java.util.List.of("capataz_bait", "capataz_reward")) {
            for (var drops : roll.apply(id)) {
                h.assertTrue(!drops.isEmpty() && drops.stream().noneMatch(s -> module.test(s) || s.is(com.bryanamaya.tecnocinetico.item.ModItems.CORE_PROCESSOR.get())
                        || s.is(com.bryanamaya.tecnocinetico.item.ModItems.DASH_THRUSTER.get()) || s.is(net.minecraft.world.item.Items.DIAMOND)), id + " da demasiado: " + drops);
            }
        }
        for (String id : java.util.List.of("ai_core", "relay_antenna", "swarm_laboratory", "foundry_supplies", "excavation_supplies")) {
            for (var drops : roll.apply(id)) {
                h.assertTrue(drops.stream().anyMatch(module) && drops.size() >= 5, id + " no trae módulo o viene pobre: " + drops);
                h.assertTrue(drops.stream().noneMatch(s -> s.is(com.bryanamaya.tecnocinetico.item.ModItems.MODULE_SEEKER.get())), id + " da la Guía de Enjambre");
            }
        }
        h.succeed();
    }

    /** La burla: la caja solo trae un papel. */
    @GameTest(template = "empty")
    public static void capatazJokeCrate(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        h.getLevel().setBlock(at, net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(h.getLevel(), h.getLevel().random, at,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tecnocinetico", "chests/capataz_bait"));
        com.bryanamaya.tecnocinetico.lore.CapatazGames.joke(h.getLevel(), at, h.getLevel().random);
        var box = (net.minecraft.world.Container) h.getLevel().getBlockEntity(at);
        int n = 0;
        for (int i = 0; i < box.getContainerSize(); i++) {
            n += box.getItem(i).getCount();
        }
        h.assertTrue(n == 1 && box.getItem(13).is(net.minecraft.world.item.Items.PAPER), "La caja de la burla trae " + n + " objetos");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void capatazBaitAmbushes(GameTestHelper h) {
        var p = survivorAt(h, new BlockPos(1, 0, 1));
        BlockPos crate = p.blockPosition().offset(3, 0, 0);
        com.bryanamaya.tecnocinetico.lore.CapatazGames.startBait(p, crate);
        h.assertTrue(h.getLevel().getBlockState(crate).is(net.minecraft.world.level.block.Blocks.BARREL), "No hay caja del regalo");
        com.bryanamaya.tecnocinetico.lore.CapatazGames.step(p, h.getLevel().getGameTime());
        var ambush = gameMobs(h, crate, p);
        h.assertTrue(ambush.size() >= 5 && com.bryanamaya.tecnocinetico.lore.CapatazGames.game(p) == null,
                "El regalo no tendió la emboscada: " + ambush.size());
        ambush.forEach(net.minecraft.world.entity.Entity::discard);
        h.getLevel().setBlock(crate, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        h.getLevel().setBlock(crate.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        h.succeed();
    }

    /**
     * Los dos nodos del Nether: al generarse su chunk de verdad están en su sitio con los servidores del Capataz, caen al
     * morir allí su jefe (no en una copia normal) y se generan en cualquier chunk, haya caverna o no.
     */
    @GameTest(template = "empty", batch = "nodos_nether", timeoutTicks = 400)
    public static void netherNodesGenerateAndFall(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
        var registry = nether.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        for (var type : java.util.List.of(com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.FOUNDRY, com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.EXCAVATION)) {
            var node = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.nodes(server).stream().filter(n -> n.type() == type).findFirst().orElseThrow();
            com.bryanamaya.tecnocinetico.lore.CapatazNetwork.data(server).destroyedForTests().remove(node.key());
            var structure = registry.get(type.structure());
            // 60 chunks cualquiera: siempre encuentra sitio
            var biome = structure.biomes().stream().findFirst().orElseThrow();
            long t0 = System.nanoTime();
            for (int i = 0; i < 60; i++) {
                var start = structure.generate(nether.registryAccess(), nether.getChunkSource().getGenerator(), new net.minecraft.world.level.biome.FixedBiomeSource(biome),
                        nether.getChunkSource().randomState(), nether.getStructureManager(), nether.getSeed(), new net.minecraft.world.level.ChunkPos(300 + i * 7, -400 + i * 13),
                        0, nether, x -> true);
                h.assertTrue(start.isValid(), type + " no encuentra sitio en el chunk " + start.getChunkPos());
            }
            com.bryanamaya.tecnocinetico.Tecnocinetico.LOGGER.info("[GameTest] {}: 60 sitios en {} ms", type, (System.nanoTime() - t0) / 1_000_000);
            // generación real del chunk del nodo y los de su pieza
            var start = nether.getChunk(node.chunk().x, node.chunk().z).getStartForStructure(structure);
            h.assertTrue(start != null && start.isValid(), type + " no se generó en su chunk " + node.chunk());
            var bb = start.getBoundingBox();
            int racks = 0;
            for (int x = bb.minX(); x <= bb.maxX() + 15; x += 16) for (int z = bb.minZ(); z <= bb.maxZ() + 15; z += 16) nether.getChunk(x >> 4, z >> 4);
            BlockPos console = null;
            for (BlockPos p : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
                if (nether.getBlockState(p).is(com.bryanamaya.tecnocinetico.block.ModBlocks.SERVER_RACK.get())) racks++;
                if (nether.getBlockState(p).is(com.bryanamaya.tecnocinetico.block.ModBlocks.CORE_CONSOLE.get())) console = p.immutable();
            }
            h.assertTrue(racks >= 8 && console != null, type + " en " + bb + ": " + racks + " servidores, consola " + console);
            // el cofre principal, generado de verdad, está cerrado mientras viva el jefe
            BlockPos locked = null;
            for (BlockPos p : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
                var be = nether.getBlockState(p).is(net.minecraft.world.level.block.Blocks.CHEST) ? nether.getBlockEntity(p) : null;
                if (be != null && be.getPersistentData().contains("TecnoBossLoot")) locked = p.immutable();
            }
            h.assertTrue(locked != null && com.bryanamaya.tecnocinetico.rules.BossChests.locked(nether, locked), type + ": su cofre principal no está cerrado: " + locked);
            // su jefe: lejos no cuenta; en su arena, sí
            var boss = type == com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.FOUNDRY ? com.bryanamaya.tecnocinetico.nether.NetherEntities.FOUNDRY.get().create(nether)
                    : com.bryanamaya.tecnocinetico.nether.NetherEntities.DEVOURER.get().create(nether);
            int before = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.alive(server);
            var src = nether.damageSources().generic();
            boss.moveTo(bb.minX() - 60, bb.minY() + 12, bb.minZ() - 60);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(boss, src));
            h.assertTrue(com.bryanamaya.tecnocinetico.lore.CapatazNetwork.alive(server) == before, type + " cae con un jefe muerto fuera de su arena");
            boss.moveTo(bb.minX() + 15.5, console.getY(), bb.minZ() + 15.5);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(boss, src));
            h.assertTrue(com.bryanamaya.tecnocinetico.lore.CapatazNetwork.alive(server) == before - 1, type + " no cae al morir su jefe");
            com.bryanamaya.tecnocinetico.lore.CapatazNetwork.data(server).destroyedForTests().remove(node.key());
            // mapa: el del cartógrafo apunta a él y es del Nether
            var map = net.minecraft.world.item.MapItem.getSavedData(com.bryanamaya.tecnocinetico.entity.bastion.BastionMerchantEntity.nodeMap(nether, node), nether);
            h.assertTrue(map != null && map.dimension == net.minecraft.world.level.Level.NETHER, "El mapa del nodo no es del Nether");
            h.assertTrue(com.bryanamaya.tecnocinetico.map.MapCatalog.byStructure(type.structure().location()) != null, type + " no sale en el mapa de muñeca");
        }
        h.succeed();
    }

    /** La red tiene sus nodos principales fijos y destruir uno lo quita para siempre (y solo cerca de su posición). */
    @GameTest(template = "empty")
    public static void capatazNetworkNodesFallForGood(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var nodes = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.nodes(server);
        h.assertTrue(nodes.size() == 8, "La red debería tener 8 nodos principales y tiene " + nodes.size());
        var data = nodes.stream().filter(n -> n.type() == com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.DATA && !n.destroyed()).findFirst().orElseThrow();
        int before = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.alive(server);
        var ow = server.overworld();
        h.assertFalse(com.bryanamaya.tecnocinetico.lore.CapatazNetwork.destroyNear(ow, data.center().offset(900, 0, 900),
                com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.DATA, null), "Destruyó un nodo lejos de su sitio");
        h.assertTrue(com.bryanamaya.tecnocinetico.lore.CapatazNetwork.destroyNear(ow, data.center(),
                com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.DATA, null), "No destruyó el nodo de datos");
        h.assertTrue(com.bryanamaya.tecnocinetico.lore.CapatazNetwork.alive(server) == before - 1, "El nodo no quedó destruido");
        h.assertFalse(com.bryanamaya.tecnocinetico.lore.CapatazNetwork.destroyNear(ow, data.center(),
                com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.DATA, null), "Un nodo destruido volvió");
        com.bryanamaya.tecnocinetico.lore.CapatazNetwork.data(server).destroyedForTests().remove(data.key());   // dejar la red como estaba
        h.succeed();
    }
}
