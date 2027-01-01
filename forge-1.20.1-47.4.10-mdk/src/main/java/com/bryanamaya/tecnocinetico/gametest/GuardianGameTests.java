package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class GuardianGameTests {
    /** Persigue al Vigía desde debajo como un atacante cuerpo a cuerpo: debe volar y completar sus cuatro ataques. */
    @GameTest(template = "empty", timeoutTicks = 760, batch = "vigia_vuelo")   // 4 ataques ≈ 440 ticks: margen
    public static void watcherKeepsFlyingAndVariesAttacks(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = air(h, 36, 30);                // vuela alto y lejos: restos de otras pruebas le tapaban la vista (va solo en su lote)
        var watcher = ModEntities.NETWORK_WATCHER.get().create(level);
        watcher.moveTo(p, 0, 0); // como un huevo sobre el suelo: no regalar altura inicial a la prueba
        level.addFreshEntity(watcher);
        var target = EntityType.PIG.create(level);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(2000);
        target.setHealth(2000); target.setNoAi(true); target.setNoGravity(true);
        target.moveTo(p.offset(3, 0, 0), 0, 0); level.addFreshEntity(target);
        watcher.setTarget(target);
        var seen = new java.util.HashSet<Integer>();
        double[] lowest = {Double.MAX_VALUE};
        boolean[] hit = {false};
        for (int tick = 1; tick < 700; tick++) {
            int time = tick;
            h.runAfterDelay(tick, () -> {
                if (watcher.mode() != 0) seen.add(watcher.mode());
                if (target.getHealth() < target.getMaxHealth() && target.getLastHurtByMob() == watcher) hit[0] = true;
                // Simular que el atacante lo sigue en el suelo, incluso mientras el jefe carga o dispara.
                if (time > 120) {
                    var delta = watcher.position().subtract(target.position()).multiply(1, 0, 1);
                    if (delta.length() > .28) delta = delta.normalize().scale(.28);
                    double nx = target.getX() + delta.x, nz = target.getZ() + delta.z;
                    if ((nx - p.getX()) * (nx - p.getX()) + (nz - p.getZ()) * (nz - p.getZ()) < 30 * 30) {   // sin salir de la arena (a 40 lo olvida)
                        target.setPos(nx, p.getY(), nz);
                    }
                }
                if (time > 100 && watcher.mode() != 7) lowest[0] = Math.min(lowest[0], watcher.getY() - target.getY());
            });
        }
        h.runAfterDelay(700, () -> {
            boolean alive = watcher.isAlive();
            String state = " (ataques " + watcher.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getInt("Attacks") + ", modo " + watcher.mode()
                    + ", objetivo " + watcher.getTarget() + ", distancia " + (int) watcher.distanceTo(target) + ", ve " + watcher.hasLineOfSight(target)
                    + ", vida objetivo " + target.getHealth() + ")";
            watcher.discard(); target.discard();
            h.assertTrue(alive && lowest[0] > 5, "El Vigía bajó a distancia de espada durante un ataque: altura " + lowest[0]);
            h.assertTrue(seen.containsAll(java.util.Set.of(1, 2, 4, 5, 6, 7)), "No se observaron ráfaga, picado, bombardeo, barrido, EMP y ojo cerrado: " + seen + state);
            h.assertTrue(hit[0], "El Vigía voló y animó ataques, pero no logró dañar al objetivo real");
            h.succeed();
        });
    }

    /** Picado: baja hasta el objetivo, lo corta con el anillo una vez y vuelve a subir. */
    @GameTest(template = "empty", timeoutTicks = 260, batch = "vigia_picado")
    public static void watcherDives(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = air(h, 30, 24);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(p.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        var watcher = ModEntities.NETWORK_WATCHER.get().create(level);
        var tag = watcher.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putInt("Attacks", 1);                                            // el siguiente es el picado
        watcher.load(tag);
        watcher.moveTo(p.getX() + .5, p.getY() + 7, p.getZ() + .5, 0, 0);
        level.addFreshEntity(watcher);
        var target = EntityType.PIG.create(level);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(2000);
        target.setHealth(2000); target.setNoAi(true); target.setNoGravity(true);
        target.moveTo(p.offset(6, 0, -6), 0, 0); level.addFreshEntity(target);
        watcher.setTarget(target);
        double[] y = {99, 0, 0};
        for (int t = 1; t < 200; t++) h.runAfterDelay(t, () -> {
            if (y[2] == 2) return;
            if (watcher.mode() == 7) { y[2] = 1; y[0] = Math.min(y[0], watcher.getY() - p.getY()); }
            else if (y[2] == 1) { y[2] = 2; y[1] = watcher.getY() - p.getY(); y[0] = Math.min(y[0], 99); target.setInvulnerable(true); }
        });
        h.runAfterDelay(200, () -> {
            float lost = target.getMaxHealth() - target.getHealth();
            watcher.discard(); target.discard();
            for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(p.offset(x, -1, z), Blocks.AIR.defaultBlockState(), 2);
            h.assertTrue(y[2] == 2 && y[0] < 2 && y[1] > 5, "El picado no baja o no vuelve a subir: " + java.util.Arrays.toString(y));
            h.assertTrue(lost >= 15 && lost <= 25, "El picado debe cortar una sola vez: " + lost);
            h.succeed();
        });
    }

    /** Mira a su objetivo mientras vuela; al perder un condensador cae al suelo, se levanta y vuela más bajo. */
    @GameTest(template = "empty", timeoutTicks = 420, batch = "vigia_caida")
    public static void watcherFacesAndFalls(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = air(h, 30, 24);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(p.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        var watcher = ModEntities.NETWORK_WATCHER.get().create(level);
        watcher.moveTo(p.getX() + .5, p.getY() + 4, p.getZ() + .5, 0, 0);
        level.addFreshEntity(watcher);
        var target = EntityType.PIG.create(level);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(2000);
        target.setHealth(2000); target.setNoAi(true); target.setNoGravity(true);
        target.moveTo(p.offset(6, 0, -6), 0, 0); level.addFreshEntity(target);
        watcher.setTarget(target);
        var player = h.makeMockPlayer();
        double[] y = new double[4];
        h.runAfterDelay(80, () -> {
            y[0] = watcher.getY() - p.getY();
            double want = Math.toDegrees(Math.atan2(target.getZ() - watcher.getZ(), target.getX() - watcher.getX())) - 90;
            y[1] = Math.abs(net.minecraft.util.Mth.wrapDegrees(want - watcher.yBodyRot));
            var at = watcher.capacitorPosition(0);
            var arrow = new net.minecraft.world.entity.projectile.Arrow(level, at.x, at.y, at.z);
            for (int i = 0; i < 3; i++) {
                watcher.invulnerableTime = 0;
                watcher.hurt(level.damageSources().arrow(arrow, player), 25);
            }
            watcher.setTarget(target);
        });
        h.runAfterDelay(150, () -> { y[2] = watcher.getY() - p.getY(); watcher.setTarget(target); });
        for (int t = 230; t < 330; t++) h.runAfterDelay(t, () -> y[3] = Math.max(y[3], watcher.getY() - p.getY()));   // lo más alto: puede pillarlo en un picado
        h.runAfterDelay(330, () -> {
            boolean broken = watcher.capacitorBroken(0), up = !watcher.stunned();
            watcher.discard(); target.discard();
            for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(p.offset(x, -1, z), Blocks.AIR.defaultBlockState(), 2);
            String s = java.util.Arrays.toString(y);
            h.assertTrue(broken && y[1] < 25, "No mira a su objetivo o no se rompe: " + s);
            h.assertTrue(y[0] > 5 && y[2] < .5, "Al perder un condensador no cae al suelo: " + s);
            h.assertTrue(up && y[3] > 4, "No vuelve a levantar el vuelo: " + s);
            h.succeed();
        });
    }

    /** Invocación real, alianzas, guardado, límite de seis y limpieza al morir la Matriarca. */
    @GameTest(template = "empty", timeoutTicks = 520, batch = "matriarca_refuerzos")
    public static void matriarchSummonsAlliedBrood(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = air(h);
        for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++)
            level.setBlock(p.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        var mother = ModEntities.SWARM_MATRIARCH.get().create(level);
        mother.moveTo(p, 0, 0); mother.setHealth(250); level.addFreshEntity(mother);
        var target = EntityType.PIG.create(level);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20000);
        target.setHealth(20000); target.setNoAi(true); target.setNoGravity(true);
        target.moveTo(p.offset(4, 0, 0), 0, 0); level.addFreshEntity(target);
        mother.setTarget(target);
        h.runAfterDelay(110, () -> {
            var brood = level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.boss.MatriarchMinionEntity.class,
                    new AABB(p).inflate(30), m -> mother.ownsMinion(m.getUUID()));
            h.assertTrue(!brood.isEmpty() && brood.size() <= 6, "La Matriarca no invocó crías o excedió el límite");
            h.assertTrue(mother.broodOut() == brood.size(), "Las cápsulas vacías no coinciden con las crías: " + mother.broodOut() + " / " + brood.size());
            var child = brood.get(0);
            h.assertTrue(child.isAlliedTo(mother) && mother.isAlliedTo(child), "Las crías no reconocen a su madre como aliada");
            h.assertFalse(child.hurt(level.damageSources().mobAttack(mother), 100), "La madre puede matar a sus crías");
            h.assertFalse(mother.hurt(level.damageSources().mobAttack(child), 100), "Una cría puede herir a su madre");
            child.setTarget(mother);
            h.assertTrue(child.getTarget() != mother, "La cría puede elegir como objetivo a la Matriarca");
            h.assertTrue(child.getLootTable().equals(net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY), "Las crías permiten cultivar botín");
            var saved = new net.minecraft.nbt.CompoundTag(); mother.addAdditionalSaveData(saved); mother.readAdditionalSaveData(saved);
            h.assertTrue(mother.ownsMinion(child.getUUID()), "El guardado perdió la propiedad de las crías");
            mother.setNoAi(true); mother.getNavigation().stop(); mother.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        });
        h.runAfterDelay(230, () -> {
            h.assertTrue(target.getLastHurtByMob() instanceof com.bryanamaya.tecnocinetico.entity.boss.MatriarchMinionEntity,
                    "Las crías aparecen, pero no atacan al enemigo real");
            mother.setNoAi(false);
        });
        h.runAfterDelay(470, () -> {
            var brood = level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.boss.MatriarchMinionEntity.class,
                    new AABB(p).inflate(40), m -> mother.ownsMinion(m.getUUID()));
            boolean capped = !brood.isEmpty() && brood.size() <= 6;
            mother.kill();
            boolean cleaned = brood.stream().noneMatch(net.minecraft.world.entity.Entity::isAlive);
            mother.discard(); target.discard();
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) level.removeBlock(p.offset(x, -1, z), false);
            h.assertTrue(capped, "Las oleadas no respetan el límite de seis crías");
            h.assertTrue(cleaned, "Las crías permanecen tras la muerte de la Matriarca");
            h.succeed();
        });
    }

    /** El secuestro: agarra, daña y se cura; un golpe enorme no basta; al romper la reja lo suelta, cae aturdida y no vuelve a agarrar. */
    @GameTest(template = "empty", timeoutTicks = 260, batch = "matriarca_secuestro")
    public static void matriarchGrabs(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = air(h);
        for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) level.setBlock(p.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        var mother = ModEntities.SWARM_MATRIARCH.get().create(level);
        var tag = mother.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putInt("Attacks", 2); tag.putInt("SummonCooldown", 240);                // el siguiente es el secuestro; sin crías de por medio
        mother.load(tag);
        mother.moveTo(p, 0, 0); mother.setHealth(500); level.addFreshEntity(mother);
        var target = EntityType.PIG.create(level);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        target.setHealth(1000); target.setNoAi(true);
        target.moveTo(p.offset(0, 0, 6), 0, 0); level.addFreshEntity(target);
        mother.setTarget(target);
        int[] s = new int[4];
        float[] at = new float[4];
        for (int t = 1; t < 20; t++) h.runAfterDelay(t, () -> {                      // restos de una ejecución cortada (va sola en su lote)
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(p).inflate(18),
                    e -> e != mother && e != target && (e instanceof com.bryanamaya.tecnocinetico.entity.boss.OverworldGuardianEntity
                            || e instanceof com.bryanamaya.tecnocinetico.entity.boss.MatriarchMinionEntity || e instanceof net.minecraft.world.entity.animal.Pig))) {
                e.discard();
                s[3]++;
            }
        });
        for (int t = 1; t < 240; t++) h.runAfterDelay(t, () -> {
            if (s[0] == 0 && mother.holds(target)) { s[0] = 1; s[1] = 0; at[0] = mother.getHealth(); at[1] = target.getHealth(); return; }
            if (s[0] != 1) return;
            s[1]++;
            if (s[1] == 45) {
                at[2] = mother.getHealth(); at[3] = target.getHealth();
                boolean carried = mother.holds(target) && target.getY() > mother.getY() + 1.5;
                mother.hurt(level.damageSources().mobAttack(target), 100);
                carried &= mother.holds(target) && mother.cage() == 0;                // un solo golpe no la abre
                for (int i = 0; i < 4; i++) mother.hurt(level.damageSources().mobAttack(target), 12);
                s[0] = 2;
                s[2] = carried && mother.cage() == 2 && mother.stunned() && !target.isPassenger() && target.distanceTo(mother) < 5 ? 1 : 0;
            }
        });
        h.runAfterDelay(245, () -> {
            boolean again = mother.holds(target);
            mother.discard(); target.discard();
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) level.removeBlock(p.offset(x, -1, z), false);
            String m = java.util.Arrays.toString(s) + java.util.Arrays.toString(at);
            h.assertTrue(s[0] == 2, "No llegó a agarrarlo: " + m);
            h.assertTrue(at[2] > at[0] && at[3] < at[1], "Dentro no pierde vida o ella no se cura: " + m);
            h.assertTrue(s[2] == 1, "No lo lleva dentro, la reja cede de un golpe, o al romperla no lo suelta o no cae aturdida: " + m);
            h.assertFalse(again, "Con la reja rota vuelve a agarrar");
            h.succeed();
        });
    }

    /** Debilidad real y persistente del Vigía; ni los impactos frontales ni la Matriarca tienen ese efecto. */
    @GameTest(template = "empty", batch = "guardianes")
    public static void watcherCapacitorsAndMatriarchArmor(GameTestHelper h) {
        var level = h.getLevel();
        var watcher = ModEntities.NETWORK_WATCHER.get().create(level);
        var matriarch = ModEntities.SWARM_MATRIARCH.get().create(level);
        var spider = ModEntities.SIEGE_SPIDER.get().create(level);
        watcher.moveTo(air(h), 0, 0); watcher.yBodyRot = 0;
        matriarch.moveTo(air(h), 0, 0);
        var player = h.makeMockPlayer();
        try {
            h.assertTrue(watcher.getMaxHealth() > spider.getMaxHealth() && matriarch.getMaxHealth() > watcher.getMaxHealth(),
                    "La vida no respeta Araña < Vigía < Matriarca");
            // Un jefe guardado antes del cambio debe ganar los nuevos atributos sin curarse por completo.
            for (var boss : java.util.List.of(watcher, matriarch)) {
                boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(boss.isWatcher() ? 360 : 520);
                boss.setHealth(boss.getMaxHealth() / 2);
                var old = new net.minecraft.nbt.CompoundTag(); boss.addAdditionalSaveData(old); old.remove("GuardianBalance");
                boss.readAdditionalSaveData(old);
                h.assertTrue(boss.getMaxHealth() == (boss.isWatcher() ? 700 : 1000)
                                && Math.abs(boss.getHealth() / boss.getMaxHealth() - .5F) < .001F,
                        "Un jefe antiguo no adoptó el equilibrio nuevo conservando su fracción de vida");
                boss.setHealth(boss.getMaxHealth());
            }
            float before = watcher.getHealth();
            watcher.hurt(level.damageSources().generic(), 16);
            float normal = before - watcher.getHealth();
            var point = watcher.capacitorPosition(0);
            var arrow = new net.minecraft.world.entity.projectile.Arrow(level, point.x, point.y, point.z);
            watcher.invulnerableTime = 0;
            watcher.hurt(level.damageSources().arrow(arrow, player), 500);
            h.assertFalse(watcher.capacitorBroken(0) || watcher.capacitorDamaged(0) || watcher.stunned(), "Un condensador se rompió de un solo golpe");
            watcher.setHealth(watcher.getMaxHealth());
            watcher.invulnerableTime = 0;
            watcher.hurt(level.damageSources().arrow(arrow, player), 25);
            h.assertTrue(!watcher.capacitorBroken(0) && watcher.capacitorDamaged(0), "A media vida el condensador no avisa");
            watcher.invulnerableTime = 0;
            watcher.hurt(level.damageSources().arrow(arrow, player), 25);
            h.assertTrue(watcher.capacitorBroken(0) && watcher.stunned() && watcher.mode() == 3,
                    "Romper el condensador no interrumpió y aturdió al Vigía");
            before = watcher.getHealth(); watcher.invulnerableTime = 0;
            watcher.hurt(level.damageSources().generic(), 16);
            h.assertTrue(before - watcher.getHealth() > normal, "El aturdimiento no permite aprovechar la debilidad");
            var saved = new net.minecraft.nbt.CompoundTag();
            watcher.addAdditionalSaveData(saved);
            watcher.readAdditionalSaveData(saved);
            h.assertTrue(watcher.capacitorBroken(0) && watcher.stunned(), "Guardar y cargar reparó el condensador o eliminó el aturdimiento");
            saved.putInt("Stun", 0); watcher.readAdditionalSaveData(saved);
            watcher.invulnerableTime = 0;
            watcher.hurt(level.damageSources().arrow(arrow, player), 24);
            h.assertFalse(watcher.stunned(), "Se puede aturdir repetidamente disparando al mismo condensador roto");

            point = watcher.capacitorPosition(1);
            var rear = watcher.capacitorPosition(0).add(point).scale(.5).subtract(watcher.position()).multiply(1,0,1).normalize();
            var eye = point.subtract(rear.scale(6));
            player.setPos(eye.x, eye.y - player.getEyeHeight(), eye.z);
            player.setXRot(0); player.setYRot((float) (Math.toDegrees(Math.atan2(rear.z, rear.x)) - 90));
            watcher.invulnerableTime = 0;
            watcher.hurt(level.damageSources().playerAttack(player), 24);
            h.assertFalse(watcher.capacitorBroken(1), "Una línea frontal rompió el condensador a través del blindaje");
            arrow.setPos(point.x, point.y, point.z);
            for (int i = 0; i < 3; i++) {
                watcher.invulnerableTime = 0;
                watcher.hurt(level.damageSources().arrow(arrow, player), 24);
            }
            h.assertTrue(watcher.capacitorBroken(1) && watcher.stunned(), "El segundo condensador no se puede romper por detrás");

            before = matriarch.getHealth(); matriarch.hurt(level.damageSources().generic(), 16);
            normal = before - matriarch.getHealth();
            matriarch.addAdditionalSaveData(saved);
            saved.putInt("Stun", 60); saved.putByte("BrokenCapacitors", (byte) 3);
            matriarch.readAdditionalSaveData(saved);
            before = matriarch.getHealth(); matriarch.invulnerableTime = 0;
            matriarch.hurt(level.damageSources().generic(), 16);
            h.assertTrue(!matriarch.stunned() && !matriarch.capacitorBroken(0)
                            && Math.abs((before - matriarch.getHealth()) - normal) < .001F,
                    "La Matriarca conserva debilidades o una bonificación de daño por exposición");
            h.succeed();
        } finally { watcher.discard(); matriarch.discard(); spider.discard(); }
    }

    /** Evaluar las tablas reales: una pieza exclusiva garantizada por jefe, independientemente de la suerte. */
    @GameTest(template = "empty", batch = "guardianes")
    public static void fighterComponentsDrop(GameTestHelper h) {
        var level = h.getLevel();
        var bosses = java.util.List.of(ModEntities.SIEGE_SPIDER.get().create(level),
                ModEntities.NETWORK_WATCHER.get().create(level), ModEntities.SWARM_MATRIARCH.get().create(level));
        var parts = java.util.List.of(com.bryanamaya.tecnocinetico.item.ModItems.DIMENSIONAL_DRIVE.get(),
                com.bryanamaya.tecnocinetico.item.ModItems.VECTOR_THRUSTER.get(),
                com.bryanamaya.tecnocinetico.item.ModItems.ADAPTIVE_FLIGHT_CORE.get());
        try {
            for (int i = 0; i < bosses.size(); i++) {
                var boss = bosses.get(i);
                var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, boss)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, boss.position())
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                        .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
                var table = level.getServer().getLootData().getLootTable(boss.getLootTable());
                for (int roll = 0; roll < 5; roll++) {
                    var drops = table.getRandomItems(params);
                    for (int j = 0; j < parts.size(); j++) {
                        var part = parts.get(j);
                        int count = drops.stream().filter(s -> s.is(part)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();
                        h.assertTrue(count == (i == j ? 1 : 0), "Drop exclusivo incorrecto: " + boss.getName().getString() + " / " + part.getDescriptionId());
                    }
                }
            }
            h.succeed();
        } finally { bosses.forEach(net.minecraft.world.entity.Entity::discard); }
    }
    /**
     * Punto 14 bloques sobre el origen de la prueba con una plataforma de 17x17 debajo y aire alrededor: así no depende
     * del relieve del mundo de prueba (que no está en git y cambia de semilla en cada copia del repositorio).
     */
    private static BlockPos air(GameTestHelper h) {
        return air(h, 8, 8);
    }

    /** Como {@link #air(GameTestHelper)} pero despejando {@code clear} bloques a cada lado y {@code height} hacia arriba. */
    private static BlockPos air(GameTestHelper h, int clear, int height) {
        // altura FIJA sobre el origen de la prueba: con el relieve, la propia plataforma (que se queda guardada en el
        // mundo de prueba) subía el suelo en cada ejecución hasta salirse del mundo
        BlockPos q = h.absolutePos(BlockPos.ZERO);
        BlockPos p = new BlockPos(q.getX(), Math.min(q.getY() + 14, h.getLevel().getMaxBuildHeight() - 12), q.getZ());
        var level = h.getLevel();
        for (int x = -clear; x <= clear; x++) {
            for (int z = -clear; z <= clear; z++) {
                if (Math.abs(x) <= 8 && Math.abs(z) <= 8) {
                    level.setBlock(p.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                }
                for (int y = 0; y <= height && p.getY() + y < level.getMaxBuildHeight(); y++) {
                    if (!level.getBlockState(p.offset(x, y, z)).isAir()) {
                        level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        return p;
    }

    /** Consolas persistentes: jefe correcto, una sola activación, abandono y victoria que restaura la salida. */
    @GameTest(template = "empty", batch = "guardianes")
    public static void guardianConsoles(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = air(h), seal = p.east(2).above(3);
        for (String id : new String[]{"network_watcher", "swarm_matriarch"}) {
            level.setBlock(p, ModBlocks.CORE_CONSOLE.get().defaultBlockState(), 3);
            level.setBlock(seal, Blocks.COPPER_BLOCK.defaultBlockState(), 3);
            var c = (CoreConsoleBlockEntity) level.getBlockEntity(p);
            BlockPos spawn = p.south(7).above(id.equals("network_watcher") ? 4 : 0);
            c.configureGuardian(id, spawn);
            c.setSeal(java.util.List.of(seal));
            c.load(c.saveWithoutMetadata());
            h.assertTrue(c.guardian().equals(id), "La consola perdió el tipo de guardián al cargar NBT");
            var player = h.makeMockPlayer();
            AABB box = new AABB(spawn).inflate(4);
            try {
                c.activate(player); c.activate(player);
                var bosses = level.getEntitiesOfClass(OverworldGuardianEntity.class, box);
                h.assertTrue(c.isActive() && bosses.size() == 1, "La consola no invocó exactamente un guardián");
                var boss = bosses.get(0);
                h.assertTrue(boss.isWatcher() == id.equals("network_watcher"), "Se invocó el jefe equivocado");
                h.assertTrue(level.getBlockState(seal).is(ModBlocks.CORE_BARRIER.get()), "No se selló la arena");
                boss.discard();
                h.assertTrue(!c.isActive() && !c.isBeaten() && level.getBlockState(seal).is(Blocks.COPPER_BLOCK),
                        "Abandonar no restauró la salida ni permitió reintentar");
                c.activate(player);
                boss = level.getEntitiesOfClass(OverworldGuardianEntity.class, box).get(0);
                boss.kill();
                h.assertTrue(c.isBeaten() && !c.isActive() && level.getBlockState(seal).is(Blocks.COPPER_BLOCK),
                        "Vencer al jefe no restauró la salida");
                boss.discard();
                c.activate(player);
                h.assertTrue(level.getEntitiesOfClass(OverworldGuardianEntity.class, box).isEmpty(), "La consola vencida permite duplicar jefes");
            } finally {
                level.getEntitiesOfClass(OverworldGuardianEntity.class, box).forEach(OverworldGuardianEntity::discard);
                level.removeBlock(p, false); level.removeBlock(seal, false);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "vigia_combate")   // solo en su lote: arena grande (vuela alto)
    public static void watcherAttacks(GameTestHelper h) { combat(h, true); }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "guardianes_combate")
    public static void matriarchAttacks(GameTestHelper h) { combat(h, false); }

    private static void combat(GameTestHelper h, boolean watcher) {
        var level = h.getLevel();
        BlockPos p = watcher ? air(h, 24, 24) : air(h);                     // el Vigía vuela alto: restos de otras pruebas le tapaban la vista
        // Un suelo propio y acotado para la embestida; las entidades están en el chunk activo del test.
        if (!watcher) for (int x = -2; x <= 12; x++) for (int z = -5; z <= 5; z++)
            level.setBlock(p.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        var boss = (watcher ? ModEntities.NETWORK_WATCHER.get() : ModEntities.SWARM_MATRIARCH.get()).create(level);
        boss.moveTo(p.getX() + .5, p.getY() + (watcher ? 4 : 0), p.getZ() + .5, 0, 0);
        level.addFreshEntity(boss);
        var pig = EntityType.PIG.create(level);
        pig.moveTo(p.getX() + 7.5, p.getY(), p.getZ() + .5, 0, 0);
        pig.setNoAi(true); pig.setNoGravity(true);
        level.addFreshEntity(pig);
        boss.setTarget(pig);
        h.runAfterDelay(220, () -> {
            boolean hit = pig.getHealth() < pig.getMaxHealth() && pig.getLastHurtByMob() == boss;
            boolean alive = boss.isAlive();
            boolean noExposure = watcher || (boss.mode() != 3 && !boss.stunned());
            boss.discard(); pig.discard();
            if (!watcher) for (int x = -2; x <= 12; x++) for (int z = -5; z <= 5; z++) level.removeBlock(p.offset(x, -1, z), false);
            h.assertTrue(hit && alive, "El guardián no logró dañar al enemigo con su ataque real: " + (watcher ? "Vigía" : "Matriarca"));
            h.assertTrue(noExposure, "La Matriarca quedó expuesta después de atacar");
            h.succeed();
        });
    }
}
