package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.boss.DredgerEntity;
import com.bryanamaya.tecnocinetico.entity.boss.DredgerPose;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** La Draga en un tanque de agua en el aire: cada ataque pega a quien debe, los brazos se cortan y todo se guarda. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class DredgerGameTests {

    private static final int R = 18, H = 9;

    /** Tanque de 37x19x37 lleno de agua; devuelve el centro. Cada prueba usa su altura y su lote (van de una en una). */
    static BlockPos tank(GameTestHelper h, boolean fill) {
        BlockPos c = h.absolutePos(BlockPos.ZERO).atY(h.getLevel().getMaxBuildHeight() - 40);
        BlockState water = Blocks.WATER.defaultBlockState(), glass = Blocks.GLASS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int pass = fill ? 1 : 0; pass < 2; pass++) {                             // al vaciar: primero el agua, luego el cristal
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -H, -R), c.offset(R, H, R))) {
                boolean wall = Math.abs(b.getX() - c.getX()) == R || Math.abs(b.getY() - c.getY()) == H || Math.abs(b.getZ() - c.getZ()) == R;
                if (fill || wall == (pass == 1)) {
                    h.getLevel().setBlock(b, fill ? wall ? glass : water : air, 2);
                }
            }
        }
        return c;
    }

    static void clear(GameTestHelper h, BlockPos c, Entity... mine) {
        for (Entity e : mine) {
            e.discard();
        }
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(c).inflate(R + 1, H + 1, R + 1), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
        tank(h, false);
    }

    private static DredgerEntity boss(GameTestHelper h, BlockPos c) {
        DredgerEntity d = ModEntities.DREDGER.get().create(h.getLevel());
        d.moveTo(c.getX() + 0.5, c.getY() - 2.55, c.getZ() - 8.5, 0, 0);               // mira a +Z
        h.getLevel().addFreshEntity(d);
        return d;
    }

    /** Las armas de tier 4 y 5 piden un exoesqueleto de Tirador puesto (sin batería: no cambia nada más). */
    static void shooter(FakePlayer p) {
        com.bryanamaya.tecnocinetico.gear.TacticalGear.of(p).orElseThrow().items().setStackInSlot(
                com.bryanamaya.tecnocinetico.gear.TacticalGear.FRAME, new ItemStack(ModItems.EXO_FRAME_SHOOTER_MK1.get()));
    }

    static FakePlayer player(GameTestHelper h, BlockPos c, String name, double dx, double dy, double dz) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]")) {
            @Override
            public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
                return false;
            }
        };
        p.setGameMode(GameType.SURVIVAL);
        try {                                                                        // sin la protección de recién aparecido
            for (var f : net.minecraft.server.level.ServerPlayer.class.getDeclaredFields()) {
                f.setAccessible(true);
                if (f.getType() == int.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getInt(p) == 60) {
                    f.setInt(p, 0);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.moveTo(c.getX() + 0.5 + dx, c.getY() - 0.9 + dy, c.getZ() + 0.5 + dz, 180, 0);
        h.getLevel().addNewPlayer(p);
        p.baseTick();
        return p;
    }

    /** Avanza a la Draga sola, sin esperar al mundo: así cada ataque se mide entero y siempre igual. */
    private static void run(DredgerEntity d, int ticks, Runnable each) {
        for (int i = 0; i < ticks; i++) {
            d.tickCount++;
            d.tick();
            each.run();
        }
    }

    @GameTest(template = "empty", batch = "draga_1")
    public static void dredgerArmsCanBeCut(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, true);
        DredgerEntity d = boss(h, c);
        FakePlayer p = player(h, c, "draga_corte", 0, 0, 4);
        run(d, 3, () -> {});
        // una bala de verdad en un brazo: gasta el brazo, no el cuerpo
        var part = d.armPart(2, 1);
        Vec3 at = part.getBoundingBox().getCenter();
        p.moveTo(at.x, at.y - p.getEyeHeight(), at.z + 3, 180, 0);
        ItemStack gun = new ItemStack(ModItems.BOLT_RIFLE.get());
        gun.getOrCreateTag().putInt("Ammo", 5);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        float full = d.getHealth();
        ((LongGunItem) gun.getItem()).tryFire(p, true, 1.0F);
        boolean bodySafe = d.getHealth() == full;
        var src = p.damageSources().playerAttack(p);
        part.hurt(src, (DredgerEntity.ARM_HEALTH - 3) * DredgerEntity.TOUGHNESS);
        boolean cutByBullet = d.armCut(2);                                           // la bala ya le había quitado más de 3
        float afterCut = d.getHealth();
        boolean stunned = d.exposed(), gone = !part.isPickable() && !part.hurt(src, 10);
        // guardar y cargar
        var tag = new net.minecraft.nbt.CompoundTag();
        d.saveWithoutId(tag);
        DredgerEntity copy = ModEntities.DREDGER.get().create(level);
        copy.load(tag);
        boolean saved = copy.armCut(2) && copy.armsLeft() == 5;
        for (int i = 0; i < 6; i++) {
            d.armPart(i, 0).hurt(src, 1000);
        }
        boolean none = d.armsLeft() == 0;
        float left = d.getHealth();
        run(d, 60, () -> {});
        d.begin(level, DredgerPose.SWEEP, p);                                        // sin brazos no puede barrer
        boolean bites = d.attack() == DredgerPose.BITE;
        boolean ids = level.getEntityOrPart(d.getId() + 1) == d.getParts()[0];
        // sin vida para otro corte: cortar la mata
        DredgerEntity weak = boss(h, c);
        weak.setHealth(20);
        weak.armPart(0, 0).hurt(src, 1000);
        boolean dies = weak.isDeadOrDying();
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(c).inflate(R, H, R));
        boolean prize = drops.stream().filter(e -> e.getItem().is(ModItems.PRESSURE_HULL.get())).count() == 1
                && drops.stream().noneMatch(e -> e.getItem().is(ModItems.OXYGEN_TANK.get()) || e.getItem().is(ModItems.MODULE_HARPOON_REEL.get()));
        boolean claw = drops.stream().filter(e -> e.getItem().is(ModItems.DREDGER_CLAW.get())).count() == 1;
        clear(h, c, d, weak, p);
        h.assertTrue(claw, "Debe soltar una Garra de la Draga");
        h.assertTrue(prize, "Debe soltar un Casco Presurizado y nada que se pueda fabricar: " + drops.stream().map(e -> e.getItem().toString()).toList());
        h.assertTrue(dies, "Cortar el brazo con poca vida no la mata");
        h.assertTrue(bodySafe && cutByBullet, "La bala no da en el brazo: cuerpo intacto " + bodySafe + ", brazo cortado " + cutByBullet);
        h.assertTrue(Math.abs(full - afterCut - DredgerEntity.CUT_DAMAGE) < 0.1F && stunned, "Cortar un brazo: perdió " + (full - afterCut) + ", aturdida " + stunned);
        h.assertTrue(gone, "El brazo cortado sigue recibiendo golpes");
        h.assertTrue(saved, "Los brazos cortados no se guardan");
        h.assertTrue(none && Math.abs(full - left - 6 * DredgerEntity.CUT_DAMAGE) < 0.1F, "Seis brazos: quedan " + d.armsLeft() + ", vida " + left);
        h.assertTrue(bites, "Barre sin brazos");
        h.assertTrue(ids, "Las zonas no tienen su número: los golpes a mano no llegarían");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "draga_2")
    public static void dredgerSweepIsDodgedVertically(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, true);
        DredgerEntity d = boss(h, c);
        FakePlayer p = player(h, c, "draga_barrido", 0, 0, 0.5), high = player(h, c, "draga_arriba", 0, 5.4, 0);
        float[] lost = new float[2];
        int hits = 0;
        for (int n = 0; n < 6; n++) {
            d.moveTo(c.getX() + 0.5, c.getY() - 2.55, c.getZ() - 8.5, 0, 0);
            d.setDeltaMovement(Vec3.ZERO);
            p.setHealth(20);
            high.setHealth(20);
            p.invulnerableTime = high.invulnerableTime = 0;
            d.setTarget(p);
            d.begin(level, DredgerPose.SWEEP, p);
            int[] guard = {0};
            while (d.attack() == DredgerPose.SWEEP && guard[0]++ < 60) {
                run(d, 1, () -> {});
            }
            hits += p.getHealth() < 20 ? 1 : 0;
            lost[0] = Math.max(lost[0], 20 - p.getHealth());
            lost[1] = Math.max(lost[1], 20 - high.getHealth());
        }
        clear(h, c, d, p, high);
        h.assertTrue(hits == 6, "El barrido da " + hits + " de 6 a quien se queda quieto");
        h.assertTrue(lost[1] == 0, "El barrido da a quien sube: " + lost[1]);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "draga_3")
    public static void dredgerGrabCanBeBroken(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, true);
        String[] log = {""};
        float[] end = new float[1];
        for (int n = 0; n < 2; n++) {                                                // 0: nadie ayuda; 1: un amigo le pega al brazo
            DredgerEntity d = boss(h, c);
            FakePlayer p = player(h, c, "draga_agarre" + n, 0, 0, 0.5), friend = player(h, c, "draga_amigo" + n, 0, 4, 6);
            d.setTarget(p);
            d.begin(level, DredgerPose.GRAB, p);
            int guard = 0;
            while (d.attack() == DredgerPose.GRAB && guard++ < 60) {
                run(d, 1, () -> {});
            }
            boolean caught = d.attack() == DredgerPose.HOLD && d.held() == p;
            log[0] += " agarra=" + caught;
            if (n == 1 && caught) {
                d.armPart(d.activeArm(), 2).hurt(friend.damageSources().playerAttack(friend), DredgerEntity.FREE_DAMAGE + 1);
                log[0] += " suelta=" + (d.held() == null && d.attack() == 0);
            } else {
                for (int i = 0; i < 90 && d.attack() == DredgerPose.HOLD; i++) {
                    p.invulnerableTime = 0;
                    if (d.activeArm() >= 0) {
                        Vec3 tip = d.tip(d.activeArm());                             // lo que hace el cliente del jugador
                        p.setPos(tip.x, tip.y - 0.9, tip.z);
                        end[0] = (float) tip.distanceTo(d.mouth());
                    }
                    if (p.getHealth() < 8) {
                        p.setHealth(20);
                        log[0] += " herido";
                    }
                    run(d, 1, () -> {});
                }
                log[0] += " muerde=" + (p.getHealth() < 8 || p.isDeadOrDying());
            }
            d.discard();
            p.discard();
            friend.discard();
        }
        clear(h, c);
        h.assertTrue(log[0].equals(" agarra=true muerde=true agarra=true suelta=true") || log[0].equals(" agarra=true herido muerde=true agarra=true suelta=true"), "Agarre:" + log[0]);
        h.assertTrue(end[0] < 3.9F, "La punta acaba lejos de la boca: " + end[0]);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "draga_4")
    public static void dredgerWhirlScrapAndBite(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, true);
        DredgerEntity d = boss(h, c);
        // mordisco: alcanza a quien se queda delante
        FakePlayer p = player(h, c, "draga_boca", 0, 0, 0);
        d.setTarget(p);
        d.begin(level, DredgerPose.BITE, p);
        run(d, 36, () -> {});
        float bite = 20 - p.getHealth();
        // remolino: hiere en la boca, no lejos
        FakePlayer far = player(h, c, "draga_lejos", 8, 4, 13);
        d.moveTo(c.getX() + 0.5, c.getY() - 2.55, c.getZ() - 8.5, 0, 0);
        d.setDeltaMovement(Vec3.ZERO);
        p.setHealth(20);
        p.revive();
        d.begin(level, DredgerPose.WHIRL, p);
        run(d, 60, () -> {
            Vec3 m = d.mouth();
            p.setPos(m.x, m.y - 0.9, m.z);
            p.invulnerableTime = 0;
        });
        float whirl = 20 - p.getHealth(), away = 20 - far.getHealth();
        run(d, 40, () -> {});
        // chatarra: vuela despacio por el agua y llega
        p.setHealth(20);
        p.revive();
        p.invulnerableTime = 0;
        d.setTarget(p);                                                              // el remolino lo mató y había pasado al otro jugador
        p.setPos(c.getX() + 0.5, c.getY() - 0.9, c.getZ() + 13.5);
        d.moveTo(c.getX() + 0.5, c.getY() - 2.55, c.getZ() - 11.5, 0, 0);
        d.begin(level, DredgerPose.SCRAP, p);
        run(d, 44, () -> {});
        var flying = level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.boss.DredgerScrapEntity.class, new AABB(c).inflate(R, H, R));
        int thrown = flying.size();
        for (int i = 0; i < 80; i++) {
            flying.stream().filter(s -> !s.isRemoved()).forEach(Entity::tick);
        }
        float scrap = 20 - p.getHealth();                                           // el servidor de pruebas está en fácil: 14 -> 8
        clear(h, c, d, p, far);
        h.assertTrue(bite > 10, "El mordisco no llega: " + bite);
        h.assertTrue(whirl >= 6 && away == 0, "Remolino: en la boca " + whirl + ", lejos " + away);
        h.assertTrue(thrown == 3 && scrap >= 7, "Chatarra: " + thrown + " trozos, daño " + scrap);
        h.succeed();
    }

    /** Suelta en el tanque de verdad: persigue, ataca y nunca se sale del agua ni se atasca en la pared. */
    @GameTest(template = "empty", batch = "draga_5")
    public static void dredgerFightsInsideTheWater(GameTestHelper h) {
        BlockPos c = tank(h, true);
        DredgerEntity d = boss(h, c);
        d.setConsole(c.above(200));
        FakePlayer p = player(h, c, "draga_pelea", 0, 0, 6);
        java.util.Set<Integer> used = new java.util.TreeSet<>();
        AABB box = new AABB(c).inflate(R - 1, H - 1, R - 1);
        String[] bad = {null};
        long t0 = System.nanoTime();
        int[] n = {0};
        int ticks = 4800;                                                            // elige al azar: con 1600 a veces no tocaba uno
        run(d, ticks, () -> {
            p.setHealth(20);
            p.revive();
            double a = n[0]++ * 0.01;
            double r = n[0] / 400 % 2 == 0 ? 7 : 14;
            p.setPos(c.getX() + 0.5 + Math.cos(a) * r, c.getY() + Math.sin(a * 0.7) * 5 - 0.9, c.getZ() + 0.5 + Math.sin(a) * r);
            used.add(d.attack());
            if (!box.inflate(0.6).contains(d.position()) || Double.isNaN(d.getX())) {
                bad[0] = d.position().subtract(Vec3.atCenterOf(c)).toString();
            }
        });
        double ms = (System.nanoTime() - t0) / 1e6 / ticks;
        clear(h, c, d, p);
        Tecnocinetico.LOGGER.info("[Draga] {} ms por tick, ataques {}", String.format("%.3f", ms), used);
        h.assertTrue(bad[0] == null, "Se sale del agua: " + bad[0]);
        h.assertTrue(used.containsAll(java.util.List.of(1, 2, 3, 4, 5)), "No usa todos los ataques: " + used);
        h.assertTrue(ms < 2, "Muy pesada: " + ms + " ms por tick");
        h.succeed();
    }

    /** Cortar brazos seguidos no la deja aturdida para siempre; enfadada encadena dos barridos. */
    @GameTest(template = "empty", batch = "draga_6")
    public static void dredgerIsNotStunLocked(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, true);
        DredgerEntity d = boss(h, c);
        FakePlayer p = player(h, c, "draga_aturde", 0, 0, 5);
        var src = p.damageSources().playerAttack(p);
        d.setTarget(p);
        int[] stunned = {0}, n = {0};
        run(d, 100, () -> {                                                          // un brazo cada segundo
            p.setHealth(20);
            p.revive();
            if (n[0]++ % 20 == 0) {
                d.armPart(n[0] / 20, 0).hurt(src, 1000);
            }
            stunned[0] += d.exposed() ? 1 : 0;
        });
        int left = d.armsLeft();
        DredgerEntity angry = boss(h, c);
        d.discard();
        angry.setTarget(p);
        angry.setHealth(angry.getMaxHealth() * 0.4F);
        run(angry, 2, () -> {});
        angry.begin(level, DredgerPose.SWEEP, p);
        java.util.List<Integer> arms = new java.util.ArrayList<>();
        int[] prev = {0};
        for (int i = 0; i < 90 && angry.attack() == DredgerPose.SWEEP; i++) {
            if (angry.windup() < 0.1F && prev[0] != 1) {
                arms.add(angry.activeArm());
                prev[0] = 1;
            } else if (angry.windup() > 0.5F) {
                prev[0] = 2;
            }
            p.setHealth(20);
            p.revive();
            run(angry, 1, () -> {});
        }
        clear(h, c, angry, p);
        h.assertTrue(left == 1, "Quedan " + left + " brazos");
        h.assertTrue(stunned[0] > 20 && stunned[0] <= 27, "Aturdida " + stunned[0] + " de 100 ticks");
        h.assertTrue(arms.size() == 2, "Enfadada debería barrer dos veces: " + arms);
        h.succeed();
    }

    /** Cada módulo solo cuenta como él mismo en su arma, aunque su bit se repita en otra familia. */
    @GameTest(template = "empty", batch = "draga_7")
    public static void modulesDoNotLeakBetweenFamilies(GameTestHelper h) {
        var all = com.bryanamaya.tecnocinetico.item.custom.WeaponModule.values();
        for (var item : net.minecraftforge.registries.ForgeRegistries.ITEMS) {
            if (com.bryanamaya.tecnocinetico.item.custom.WeaponModule.familyOf(new ItemStack(item)) == null) {
                continue;
            }
            for (var m : all) {
                ItemStack gun = new ItemStack(item);
                if (!m.appliesTo(gun)) {
                    continue;
                }
                com.bryanamaya.tecnocinetico.item.custom.WeaponModule.install(gun, m);
                for (var other : all) {
                    h.assertTrue(com.bryanamaya.tecnocinetico.item.custom.WeaponModule.has(gun, other) == (other == m),
                            item + " con " + m + " cuenta como si llevara " + other);
                }
            }
        }
        h.succeed();
    }

    /** Tanque de Oxígeno: con él no se gasta el aire, él sí; se llena fuera del agua. */
    @GameTest(template = "empty", batch = "draga_7")
    public static void oxygenTankGivesAir(GameTestHelper h) {
        BlockPos c = tank(h, true);
        FakePlayer p = player(h, c, "draga_tanque", 0, 0, 0);
        var g = com.bryanamaya.tecnocinetico.gear.TacticalGear.of(p).orElseThrow(IllegalStateException::new);
        p.setAirSupply(100);
        for (int i = 0; i < 20; i++) {
            net.minecraftforge.common.ForgeHooks.onLivingBreathe(p, 1, 4);
        }
        int without = p.getAirSupply();
        int back = com.bryanamaya.tecnocinetico.gear.TacticalGear.BACK;
        g.items().setStackInSlot(back, new ItemStack(ModItems.OXYGEN_TANK.get()));
        net.minecraftforge.common.ForgeHooks.onLivingBreathe(p, 1, 4);
        boolean needsFrame = p.getAirSupply() == without - 1;                         // sin exo la espalda está cerrada
        g.items().setStackInSlot(com.bryanamaya.tecnocinetico.gear.TacticalGear.FRAME,
                ((com.bryanamaya.tecnocinetico.gear.ExoFrameItem) ModItems.EXO_FRAME_EXPLORER_MK1.get()).full());
        for (int i = 1; i <= 200; i++) {
            p.tickCount = i;
            net.minecraftforge.common.ForgeHooks.onLivingBreathe(p, 1, 4);
            com.bryanamaya.tecnocinetico.gear.GearEvents.serverTick(p, g);
        }
        int with = p.getAirSupply(), used = g.get(back).getDamageValue();
        g.get(back).setDamageValue(g.get(back).getMaxDamage() - 1);                   // vacío: vuelve a faltar el aire
        for (int i = 0; i < 20; i++) {
            net.minecraftforge.common.ForgeHooks.onLivingBreathe(p, 1, 4);
        }
        int empty = p.getAirSupply();
        p.setPos(c.getX() + 0.5, c.getY() + H + 5, c.getZ() + 0.5);
        p.baseTick();
        for (int i = 1; i <= 600; i++) {
            p.tickCount = i;
            com.bryanamaya.tecnocinetico.gear.GearEvents.serverTick(p, g);
        }
        int refilled = g.get(back).getDamageValue();
        clear(h, c, p);
        h.assertTrue(needsFrame, "El tanque da aire sin exo");
        h.assertTrue(without == 80 && with == p.getMaxAirSupply(), "Aire: sin tanque " + without + ", con tanque " + with);
        h.assertTrue(used == 10, "En 10 s el tanque gastó " + used);
        h.assertTrue(empty == with - 20, "Vacío sigue dando aire: " + empty);
        h.assertTrue(refilled == 0, "No se llena fuera del agua: faltan " + refilled);
        h.succeed();
    }

    /** El Astillero principal: sitio en cualquier chunk, generado de verdad con su consola, servidores, aire y cofres; cae con la Draga. */
    @GameTest(template = "empty", batch = "draga_8", timeoutTicks = 400)
    public static void shipyardNodeGeneratesAndFalls(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var server = level.getServer();
        var type = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Type.SHIPYARD;
        var node = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.nodes(server).stream().filter(n -> n.type() == type).findFirst().orElseThrow();
        com.bryanamaya.tecnocinetico.lore.CapatazNetwork.data(server).destroyedForTests().remove(node.key());
        var structure = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(type.structure());
        var gen = level.getChunkSource().getGenerator();
        var biome = structure.biomes().stream().findFirst().orElseThrow();
        for (int i = 0; i < 60; i++) {                                               // es obligatorio: tierra o mar, siempre cabe
            var any = structure.generate(level.registryAccess(), gen, new net.minecraft.world.level.biome.FixedBiomeSource(biome), level.getChunkSource().randomState(),
                    level.getStructureManager(), level.getSeed(), new net.minecraft.world.level.ChunkPos(300 + i * 7, -400 + i * 13), 0, level, x -> true);
            h.assertTrue(any.isValid(), "El astillero principal no cabe en el chunk " + any.getChunkPos());
        }
        var start = level.getChunk(node.chunk().x, node.chunk().z).getStartForStructure(structure);
        h.assertTrue(start != null && start.isValid(), "El astillero no se generó en su chunk " + node.chunk());
        var bb = start.getBoundingBox();
        for (int x = bb.minX() >> 4; x <= bb.maxX() >> 4; x++) {
            for (int z = bb.minZ() >> 4; z <= bb.maxZ() >> 4; z++) {
                // el mundo de pruebas se guarda: si otra ejecución ya la venció aquí, el sitio vuelve a como se generó
                for (var be : java.util.List.copyOf(level.getChunk(x, z).getBlockEntities().values())) {
                    if (be instanceof com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity) {
                        var tag = be.saveWithoutMetadata();
                        tag.putBoolean("Beaten", false);
                        tag.putBoolean("Active", false);
                        be.load(tag);
                    }
                    com.bryanamaya.tecnocinetico.rules.BossChests.seal(be);
                }
            }
        }
        int racks = 0, chests = 0, locked = 0, water = 0, sea = gen.getSeaLevel();
        BlockPos console = null;
        for (BlockPos p : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
            BlockState s = level.getBlockState(p);
            racks += s.is(com.bryanamaya.tecnocinetico.block.ModBlocks.SERVER_RACK.get()) ? 1 : 0;
            if (s.is(com.bryanamaya.tecnocinetico.block.ModBlocks.CORE_CONSOLE.get())) {
                console = p.immutable();
            } else if (s.is(Blocks.CHEST)) {
                chests++;
                locked += com.bryanamaya.tecnocinetico.rules.BossChests.locked(level, p) ? 1 : 0;
            }
        }
        h.assertTrue(racks == 16 && console != null && chests == 3 && locked == 3,
                "Astillero en " + bb + ": " + racks + " servidores, consola " + console + ", cofres " + chests + ", cerrados " + locked);
        BlockPos mid = new BlockPos(console.getX(), console.getY() - 6, console.getZ() - 21);
        for (int y = 1; y < sea - mid.getY(); y++) {                                 // el centro, todo agua
            water += level.getFluidState(mid.above(y)).isSource() ? 1 : 0;
        }
        h.assertTrue(water == sea - mid.getY() - 1 && water >= 23, "Agua en el centro del dique: " + water);
        h.assertTrue(level.getBlockState(console.south(2)).isAir() && level.getBlockState(mid.offset(-25, 6, 24)).isAir(), "La cabina o la campana no tienen aire");
        // la consola la despierta en el agua; muere en su arena y el nodo cae
        FakePlayer p = net.minecraftforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("astillero".getBytes()), "[astillero]"));
        p.moveTo(console.getX() + 0.5, console.getY(), console.getZ() + 2.5);
        ((com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity) level.getBlockEntity(console)).activate(p);
        var bosses = level.getEntitiesOfClass(DredgerEntity.class, new AABB(mid).inflate(30));
        h.assertTrue(bosses.size() == 1 && level.noCollision(bosses.get(0)), "La consola no despierta a la Draga en sitio libre: " + bosses.size());
        int before = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.alive(server);
        bosses.get(0).hurt(p.damageSources().playerAttack(p), 1.0E6F);
        int after = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.alive(server);
        com.bryanamaya.tecnocinetico.lore.CapatazNetwork.data(server).destroyedForTests().remove(node.key());
        BlockPos box = console.offset(-2, 0, 6);
        boolean open = level.getBlockState(box).is(Blocks.CHEST) && !com.bryanamaya.tecnocinetico.rules.BossChests.locked(level, box);
        level.getEntitiesOfClass(Entity.class, new AABB(mid).inflate(32), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
        h.assertTrue(after == before - 1, "El nodo no cae al morir la Draga: " + before + " -> " + after);
        h.assertTrue(open, "El cofre de la cabina sigue cerrado");
        h.succeed();
    }

    /** Caza: con la cabina bajo el agua, sus ocupantes respiran. */
    @GameTest(template = "empty", batch = "draga_9")
    public static void fighterCabinHasAirUnderwater(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, true);
        var ship = ModEntities.CORE_FIGHTER.get().create(level);
        ship.moveTo(c.getX() + 0.5, c.getY() - 2, c.getZ() + 0.5, 0, 0);
        level.addFreshEntity(ship);
        FakePlayer p = player(h, c, "caza_buzo", 0, 0, 0);
        p.startRiding(ship, true);
        ship.positionRider(p);
        p.setAirSupply(5);
        for (int i = 0; i < 40; i++) {
            p.baseTick();
        }
        boolean aboard = p.getVehicle() == ship, wet = ship.submerged() && p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
        int air = p.getAirSupply();
        p.stopRiding();
        clear(h, c, ship, p);
        h.assertTrue(aboard && wet, "A bordo " + aboard + ", sumergido " + wet);
        h.assertTrue(air > 5, "Se ahoga dentro del caza: aire " + air);
        h.succeed();
    }

    /** Garra de la Draga: agarra, tapa los golpes de frente (no los de espalda), el agarrado no ataca y al lanzarlo hiere. Con jefes no. */
    @GameTest(template = "empty", batch = "garra_1")
    public static void dredgerClawGrabsShieldsAndThrows(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        FakePlayer p = player(h, c, "garra", 0, 0, 0);
        p.setYRot(0);                                                                // mira hacia +Z
        p.setXRot(0);
        p.setHealth(20);
        ItemStack s = new ItemStack(ModItems.DREDGER_CLAW.get());
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, s);
        var held = mob(level, p.position().add(0, 0, 3));
        s.use(level, p, InteractionHand.MAIN_HAND);
        boolean grabbed = com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem.holding(s);
        s.inventoryTick(level, p, 0, true);
        boolean front = held.distanceTo(p) < 3 && held.getZ() > p.getZ() + 1;
        var foe = mob(level, p.position().add(0, 0, 6));
        float shieldBefore = held.getHealth();
        p.hurt(level.damageSources().mobAttack(foe), 5);
        boolean blocked = p.getHealth() == 20 && held.getHealth() < shieldBefore;
        p.hurt(level.damageSources().mobAttack(held), 5);
        boolean pinned = p.getHealth() == 20;
        var behind = mob(level, p.position().add(0, 0, -4));
        p.hurt(level.damageSources().mobAttack(behind), 5);
        boolean back = p.getHealth() < 20;
        // lanzarlo contra el de delante
        held.setHealth(held.getMaxHealth());
        s.use(level, p, InteractionHand.MAIN_HAND);
        boolean thrown = !com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem.holding(s) && held.getDeltaMovement().z > 1;
        held.setPos(foe.getX(), foe.getY(), foe.getZ() - 1);
        float foeBefore = foe.getHealth();
        s.inventoryTick(level, p, 0, true);
        boolean smashed = foe.getHealth() < foeBefore && held.getHealth() < held.getMaxHealth();
        boolean cooling = p.getCooldowns().isOnCooldown(s.getItem());
        // cambiar de arma lo suelta
        ItemStack other = new ItemStack(ModItems.DREDGER_CLAW.get());
        held.discard();
        foe.discard();
        var third = mob(level, p.position().add(0, 0, 3));
        p.getInventory().setItem(0, other);
        other.use(level, p, InteractionHand.MAIN_HAND);
        boolean again = com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem.holding(other);
        other.inventoryTick(level, p, 0, false);
        boolean freed = !com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem.holding(other);
        DredgerEntity d = boss(h, c);
        boolean noBoss = !com.bryanamaya.tecnocinetico.item.weapon.DredgerClawItem.grabbable(p, d);
        clear(h, c, held, foe, behind, third, d, p);
        h.assertTrue(grabbed && front, "Agarrado " + grabbed + ", delante " + front);
        h.assertTrue(blocked && pinned && back, "Escudo: de frente " + blocked + ", el agarrado no pega " + pinned + ", de espaldas sí llega " + back);
        h.assertTrue(thrown && smashed && cooling, "Lanzar: sale " + thrown + ", hiere " + smashed + ", espera " + cooling);
        h.assertTrue(again && freed, "Cambiar de arma: agarrado " + again + ", suelto " + freed);
        h.assertTrue(noBoss, "Agarra a un jefe");
        h.succeed();
    }

    /** Escopeta de Gravedad: el volador cae y se estrella, el de tierra se frena, el jefe volador solo baja un momento, el amigo ni lo nota. */
    @GameTest(template = "empty", batch = "gravedad_1")
    public static void gravityShotgunSlamsFlyers(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -3, -R), c.offset(R, -3, R))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        FakePlayer p = player(h, c, "gravedad", 0, -1.1, 0), friend = player(h, c, "gravedad_amigo", 0, -1.1, 4);
        p.setYRot(0);                                                                // mira hacia +Z
        p.setXRot(-20);
        ItemStack gun = new ItemStack(ModItems.GRAVITY_SHOTGUN.get());
        gun.getOrCreateTag().putInt("Ammo", 5);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, gun);
        var item = (com.bryanamaya.tecnocinetico.item.weapon.LongGunItem) gun.getItem();
        // volador con mucha vida, para ver los dos golpes
        var drone = ModEntities.DRONE.get().create(level);
        drone.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        drone.setHealth(200);
        drone.moveTo(p.getX(), p.getY() + 5, p.getZ() + 9, 180, 0);
        level.addFreshEntity(drone);
        item.tryFire(p, true);
        float afterShot = drone.getHealth();
        boolean spent = com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.getAmmo(gun) == 4;
        int down = -1;
        for (int i = 0; i < 40 && down < 0; i++) {
            drone.tick();
            down = drone.onGround() ? i : -1;
        }
        drone.tick();
        float afterFall = drone.getHealth();
        boolean friendOk = friend.getHealth() == friend.getMaxHealth() && friend.getActiveEffects().isEmpty();
        drone.discard();
        // de tierra
        var husk = mob(level, p.position().add(0, 0, 8));
        double speed = husk.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        husk.setOnGround(true);
        p.setXRot(0);
        p.getCooldowns().removeCooldown(gun.getItem());
        float huskFull = husk.getHealth();
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        husk.setHealth(100);
        item.tryFire(p, true);
        boolean slowed = husk.getHealth() < 100 - huskFull / 2
                && husk.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) < speed * 0.6;
        husk.discard();
        // jefe volador: baja poco y no se le puede encadenar
        var boss = ModEntities.NETWORK_WATCHER.get().create(level);
        boss.moveTo(p.getX(), p.getY() + 3, p.getZ() + 9, 180, 0);
        level.addFreshEntity(boss);
        p.setXRot(-15);
        p.getCooldowns().removeCooldown(gun.getItem());
        item.tryFire(p, true);
        var press = boss.getEffect(com.bryanamaya.tecnocinetico.effect.ModEffects.INERTIA_ANCHOR.get());
        int first = press == null ? 0 : press.getDuration();
        boss.removeAllEffects();
        p.getCooldowns().removeCooldown(gun.getItem());
        item.tryFire(p, true);
        boolean chained = boss.hasEffect(com.bryanamaya.tecnocinetico.effect.ModEffects.INERTIA_ANCHOR.get());
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -3, -R), c.offset(R, -3, R))) {
            level.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        }
        clear(h, c, boss, friend, p);
        h.assertTrue(spent, "No gasta el cartucho");
        h.assertTrue(afterShot < 200 && down >= 0 && afterFall <= afterShot - 5, "El volador no cae o no se estrella: " + afterShot + " " + down + " " + afterFall);
        h.assertTrue(slowed, "No hiere y frena al de tierra");
        h.assertTrue(first > 0 && first <= 10 && !chained, "Jefe volador: " + first + " " + chained);
        h.assertTrue(friendOk, "Afecta al amigo");
        h.succeed();
    }

    /** Emisor de Vacío: para flechas, bolas de fuego y balas de máquinas, deja pasar lo de los jugadores y hace flotar a los enemigos sin que ataquen. */
    @GameTest(template = "empty", batch = "vacio_1")
    public static void voidBubbleStopsShots(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -3, -R), c.offset(R, -3, R))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        FakePlayer p = player(h, c, "vacio", 0, -1.1, 0);
        p.setYRot(0);
        p.setXRot(0);
        shooter(p);
        ItemStack gun = new ItemStack(ModItems.VOID_EMITTER.get());
        gun.getOrCreateTag().putInt("Ammo", 3);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, gun);
        var item = (LongGunItem) gun.getItem();
        var shooter = net.minecraft.world.entity.EntityType.SKELETON.create(level);
        shooter.setNoAi(true);
        shooter.moveTo(p.getX(), p.getY(), p.getZ() + 10, 180, 0);
        level.addFreshEntity(shooter);
        Vec3 from = shooter.getEyePosition(), dir = p.getBoundingBox().getCenter().subtract(from);
        // control: sin burbuja, la bala de una máquina llega
        com.bryanamaya.tecnocinetico.entity.custom.CoreShots.fire(shooter, from, dir, 30, 4, 0, DredgerEntity.class, false);
        boolean control = p.getHealth() < p.getMaxHealth();
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;

        item.tryFire(p, false);
        var bubbles = level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity.class, new AABB(c).inflate(R));
        h.assertTrue(bubbles.size() == 1 && LongGunItem.getAmmo(gun) == 2, "No se abre la burbuja o no gasta: " + bubbles.size());
        var bubble = bubbles.get(0);
        double radius = com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity.RADIUS;
        double bullet = com.bryanamaya.tecnocinetico.entity.custom.CoreShots.fire(shooter, from, dir, 30, 4, 0, DredgerEntity.class, false).distanceTo(bubble.position());
        var arrow = new net.minecraft.world.entity.projectile.Arrow(level, shooter);
        arrow.setPos(from);
        arrow.setDeltaMovement(dir.normalize().scale(2.5));
        level.addFreshEntity(arrow);
        var mine = new net.minecraft.world.entity.projectile.Arrow(level, p);
        mine.setPos(p.getEyePosition());
        mine.setDeltaMovement(-1.5, 0.3, 0);
        level.addFreshEntity(mine);
        Vec3 d = dir.normalize().scale(0.1);
        var fireball = new net.minecraft.world.entity.projectile.SmallFireball(level, shooter, d.x, d.y, d.z);
        fireball.setPos(from.add(1, 0, 0));
        level.addFreshEntity(fireball);
        var husk = mob(level, p.position().add(0, 0, 2.5));
        husk.setNoAi(false);
        var cow = net.minecraft.world.entity.EntityType.COW.create(level);
        cow.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0);
        level.addFreshEntity(cow);
        var spider = ModEntities.SIEGE_SPIDER.get().create(level);
        spider.moveTo(p.getX() - 2, p.getY(), p.getZ(), 0, 0);
        level.addFreshEntity(spider);
        double ground = p.getY(), top = 0, mineFar = 0;
        double[] lifted = new double[2];
        boolean attacked = false;
        for (int i = 1; i <= 150; i++) {
            bubble.tickCount++;
            bubble.tick();
            if (i <= 30) {
                arrow.tick();
                if (!fireball.isRemoved()) {
                    fireball.tick();
                }
                if (mineFar < radius + 1) {
                    mine.tick();
                    mineFar = mine.position().distanceTo(bubble.position());
                }
                lifted[0] = Math.max(lifted[0], spider.getDeltaMovement().y);           // de lado las empuja el zombi; hacia arriba, solo la burbuja
                lifted[1] = Math.max(lifted[1], cow.getDeltaMovement().y);
            }
            husk.tick();
            top = Math.max(top, husk.getY() - ground);
            if (i == 40) {
                p.invulnerableTime = 0;
                husk.doHurtTarget(p);
                attacked = p.getHealth() < p.getMaxHealth();
            }
        }
        double held = arrow.position().distanceTo(bubble.position());
        boolean frozen = arrow.isAlive() && Math.abs(held - radius) < 0.3, burned = fireball.isRemoved(), fell = husk.getY() - ground < 0.3;
        boolean safe = p.getHealth() == p.getMaxHealth();
        for (int i = 0; i < 12 && !bubble.isRemoved(); i++) {
            bubble.tickCount++;
            bubble.tick();
        }
        boolean gone = bubble.isRemoved() && arrow.isRemoved();
        // clic derecho: lejos, y la segunda sustituye a la primera
        husk.discard();
        shooter.discard();
        spider.discard();                                                              // es enorme y taparía el tiro
        cow.discard();
        for (int side : new int[]{-9, 9}) {
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-2, -2, side), c.offset(2, 2, side))) {
                level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
            }
        }
        double[] far = new double[2];
        String seen = "";
        for (int i = 0; i < 2; i++) {
            p.setYRot(i * 180);
            p.getCooldowns().removeCooldown(gun.getItem());
            item.tryFire(p, true);
            var now = level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.custom.VoidBubbleEntity.class, new AABB(c).inflate(R + 2), Entity::isAlive);
            seen += " [ven " + now.size() + ", quedan " + LongGunItem.getAmmo(gun) + "]";
            far[i] = now.size() == 1 ? now.get(0).position().z - p.getZ() : 0;
        }
        clear(h, c, p);
        h.assertTrue(control, "El control falla: la bala no llega ni sin burbuja");
        h.assertTrue(Math.abs(bullet - radius) < 0.3 && safe, "La bala atraviesa la burbuja: " + bullet + " " + safe);
        h.assertTrue(frozen && burned && gone, "Flecha o bola de fuego: " + held + " " + frozen + " " + burned + " " + gone);
        h.assertTrue(mineFar >= radius + 1, "Para también las flechas de los jugadores: " + mineFar);
        h.assertTrue(top > 1 && top < 2.2 && fell && !attacked, "El enemigo no flota y cae, o ataca: " + top + " " + fell + " " + attacked);
        h.assertTrue(lifted[0] < 1.0E-6 && lifted[1] < 1.0E-6, "Levanta a un jefe o a una vaca: " + lifted[0] + " " + lifted[1]);
        h.assertTrue(far[0] > 6 && far[1] < -6, "A distancia: " + far[0] + " " + far[1] + seen);
        h.succeed();
    }

    private static com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity strike(ServerLevel level, BlockPos c, int state) {
        return level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity.class, new AABB(c).inflate(R + 6), e -> e.isAlive() && e.state() == state)
                .stream().findFirst().orElse(null);
    }

    /** Lanzamisiles Pesado: solo sale armado, a cielo abierto y lejos; avisa antes de herir, respeta a jefes, cofres y roca madre, abre cráter y deja radiación. */
    @GameTest(template = "empty", batch = "nuclear_1")
    public static void nuclearMissileStrikes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -9, -R), c.offset(R, -3, R))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        BlockPos chest = c.offset(4, -3, 12), bedrock = c.offset(-3, -3, 12);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 2);
        level.setBlock(bedrock, Blocks.BEDROCK.defaultBlockState(), 2);
        FakePlayer p = player(h, c, "nuclear", 0, -1.1, -17), friend = player(h, c, "nuclear2", 6, -1.1, 4);
        shooter(p);
        ItemStack gun = new ItemStack(ModItems.HEAVY_LAUNCHER.get());
        gun.getOrCreateTag().putInt("Ammo", 1);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, gun);
        var item = (com.bryanamaya.tecnocinetico.item.weapon.HeavyLauncherItem) gun.getItem();
        p.setYRot(0);
        p.setXRot(-30);
        String problems = item.aim(p, gun).problem() + " ";                            // al cielo
        p.setXRot(60);
        problems += item.aim(p, gun).problem() + " ";                                 // a sus pies
        item.tryFire(p, false, 1);
        boolean kept = LongGunItem.getAmmo(gun) == 1;
        p.setXRot((float) Math.toDegrees(Math.atan2(p.getEyeHeight(), 31.5)));
        level.setBlock(p.blockPosition().above(6), Blocks.STONE.defaultBlockState(), 3);
        problems += item.aim(p, gun).problem() + " ";                                 // bajo techo
        level.setBlock(p.blockPosition().above(6), Blocks.AIR.defaultBlockState(), 3);
        problems += item.aim(p, gun).problem();
        ItemStack empty = new ItemStack(ModItems.HEAVY_LAUNCHER.get());                 // en creativo, vacío: recarga en vez de disparar
        p.getInventory().setItem(0, empty);
        p.getAbilities().instabuild = true;
        boolean loads = !item.canFireNow(p, empty);
        item.tryFire(p, false, 1);
        loads &= LongGunItem.isLoading(empty) && strike(level, c, 1) == null;
        p.getAbilities().instabuild = false;
        p.getInventory().setItem(0, gun);
        item.chargeStarted(p, gun);
        var mark = strike(level, c, 0);
        h.assertTrue(mark != null, "No aparece la marca: " + problems);
        mark.tick();
        boolean marked = mark.shown() && mark.getZ() > c.getZ() + 12 && mark.getZ() < c.getZ() + 17;
        item.tryFire(p, false, .5F);                                                    // suelta antes de tiempo
        boolean cancelled = mark.isRemoved() && LongGunItem.getAmmo(gun) == 1 && strike(level, c, 1) == null;
        item.chargeStarted(p, gun);
        item.tryFire(p, false, 1);
        var s = strike(level, c, 1);
        boolean launched = s != null && LongGunItem.getAmmo(gun) == 0 && strike(level, c, 0) == null && strike(level, c, 3) != null;
        h.assertTrue(launched, "No sale el misil: " + problems);
        Vec3 at = s.position();
        var near = mob(level, at.add(-5, 0, -3));
        var edge = mob(level, at.add(-6, 0, -20));
        for (var z : new net.minecraft.world.entity.monster.Zombie[]{near, edge}) {
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            z.setHealth(1000);
        }
        var boss = ModEntities.SIEGE_SPIDER.get().create(level);
        boss.moveTo(at.x + 2, at.y, at.z - 9, 0, 0);
        boss.setNoAi(true);
        level.addFreshEntity(boss);
        float bossHealth = boss.getHealth(), friendHealth = friend.getHealth(), mine = p.getHealth();
        for (int i = 1; i < com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity.FLIGHT; i++) {
            s.tick();
        }
        boolean waited = s.state() == 1 && near.getHealth() == 1000 && com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity.fallout(level, at) == 0;
        s.tick();
        s.tick();
        boolean wave = s.state() == 2 && edge.getHealth() == 1000;                       // la onda aún no llega al borde
        for (int i = 0; i < 12; i++) {
            s.tick();
        }
        float a = 1000 - near.getHealth(), b = 1000 - edge.getHealth(), k = bossHealth - boss.getHealth();
        var rad = near.getEffect(com.bryanamaya.tecnocinetico.effect.ModEffects.RADIATION.get());
        boolean sick = rad != null && rad.getAmplifier() == 4 && near.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION) && near.hasEffect(net.minecraft.world.effect.MobEffects.WITHER);
        var tick = new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END, friend);
        friend.tickCount = 20;
        com.bryanamaya.tecnocinetico.effect.RadiationEvents.onPlayerTick(tick);           // dentro del cráter sin traje
        var mineRad = friend.getEffect(com.bryanamaya.tecnocinetico.effect.ModEffects.RADIATION.get());
        sick &= mineRad != null && mineRad.getAmplifier() == 4 && friend.hasEffect(net.minecraft.world.effect.MobEffects.WITHER);
        friend.removeAllEffects();
        friend.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(ModItems.HAZMAT_HELMET.get()));
        friend.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.HAZMAT_CHESTPLATE.get()));
        friend.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.HAZMAT_LEGGINGS.get()));
        friend.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.HAZMAT_BOOTS.get()));
        com.bryanamaya.tecnocinetico.effect.RadiationEvents.onPlayerTick(tick);
        boolean suited = friend.getActiveEffects().isEmpty();
        for (int i = 0; i < 120; i++) {
            s.tick();
        }
        BlockPos hole = BlockPos.containing(at).below(4);
        boolean dug = level.getBlockState(hole).isAir(), safe = level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(bedrock).is(Blocks.BEDROCK),
                outside = level.getBlockState(c.offset(0, -3, -8)).is(Blocks.STONE);
        float hot = com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity.fallout(level, at), cold = com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity.fallout(level, p.position());
        boolean unhurt = friend.getHealth() == friendHealth && p.getHealth() == mine;
        for (int i = 0; i < 1800 && !s.isRemoved(); i++) {
            s.tick();
        }
        boolean gone = s.isRemoved() && com.bryanamaya.tecnocinetico.entity.custom.NuclearStrikeEntity.fallout(level, at) == 0;
        clear(h, c, p, friend);
        String all = "vacío " + loads + "; efectos " + sick + " " + suited + "; antes " + problems + " " + kept + "; marca " + marked + " " + cancelled + "; espera " + waited + " " + wave + "; daño " + a + " " + b + "; jefe " + k + " de " + bossHealth
                + "; ilesos " + friend.getHealth() + " " + p.getHealth() + "; cráter " + dug + " " + safe + " " + outside + "; radiación " + hot + " " + cold + " " + gone;
        h.assertTrue(problems.equals("FAR CLOSE ROOF NONE") && kept && marked && cancelled && loads && sick && suited && waited && wave && unhurt && dug && safe && outside && gone, all);
        h.assertTrue(a > 550 && b > 150 && b < 350 && k > bossHealth * .35F && k <= bossHealth * .401F && hot > 20 && cold == 0, all);   // a 21 bloques, algo menos de la mitad
        h.succeed();
    }

    private static com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity sphere(ServerLevel level, BlockPos c) {
        var all = level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity.class, new AABB(c).inflate(R + 2), Entity::isAlive);
        return all.size() == 1 ? all.get(0) : null;
    }

    /** Rifle de Singularidad: junta a los enemigos y se traga la flecha, hiere solo a los que ve y deja en paz a jefes, compañeros, mascotas y vacas. */
    @GameTest(template = "empty", batch = "singularidad_1")
    public static void singularityPullsAndImplodes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -3, -R), c.offset(R, -3, R))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R + 1, -2, 8), c.offset(R - 1, 4, 8))) {       // pared al fondo
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        FakePlayer p = player(h, c, "singular", 0, -1.5, -8);
        p.setYRot(0);
        p.setXRot(0);
        FakePlayer friend = player(h, c, "singular2", 2, -1.5, 3);
        shooter(p);
        ItemStack gun = new ItemStack(ModItems.SINGULARITY_RIFLE.get());
        gun.getOrCreateTag().putInt("Ammo", 1);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, gun);
        ((LongGunItem) gun.getItem()).tryFire(p, true);
        var s = sphere(level, c);
        h.assertTrue(s != null && LongGunItem.getAmmo(gun) == 0, "No sale la esfera o no gasta");
        int flown = 0;
        while (s.state() == 0 && flown++ < 80) {
            s.tick();
        }
        Vec3 at = s.position();
        double floor = c.getY() - 2;
        boolean opened = s.state() == 1 && at.z > c.getZ() + 5.5 && at.z < c.getZ() + 8;
        var near = new java.util.ArrayList<net.minecraft.world.entity.monster.Zombie>();
        for (int i = 0; i < 6; i++) {
            var z = mob(level, new Vec3(at.x - 6 + i * 2.4, floor, at.z - 6));
            z.setNoAi(false);
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            z.setHealth(1000);
            near.add(z);
        }
        var behind = mob(level, new Vec3(at.x, floor, c.getZ() + 11));                // al otro lado de la pared
        var far = mob(level, new Vec3(at.x, floor, at.z - 12));
        var cow = net.minecraft.world.entity.EntityType.COW.create(level);
        cow.moveTo(at.x + 3, floor, at.z - 3, 0, 0);
        cow.setNoAi(true);
        level.addFreshEntity(cow);
        var wolf = net.minecraft.world.entity.EntityType.WOLF.create(level);
        wolf.moveTo(at.x - 3, floor, at.z - 3, 0, 0);
        wolf.tame(p);
        wolf.setTarget(friend);
        level.addFreshEntity(wolf);
        var spider = ModEntities.SIEGE_SPIDER.get().create(level);
        spider.moveTo(at.x - 7, floor, at.z - 4, 0, 0);
        spider.setNoAi(true);
        level.addFreshEntity(spider);
        var turret = ModEntities.SENTRY_TURRET.get().create(level);
        turret.moveTo(at.x + 7, floor, at.z - 2, 0, 0);
        turret.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        turret.setHealth(1000);
        level.addFreshEntity(turret);
        var arrow = new net.minecraft.world.entity.projectile.Arrow(level, near.get(0));
        arrow.setPos(at.add(5, 1, -6));
        arrow.setDeltaMovement(0.2, 0, -2);
        level.addFreshEntity(arrow);
        float friendHealth = friend.getHealth(), spiderHealth = spider.getHealth();
        Vec3 friendAt = friend.position(), spiderAt = spider.position(), turretAt = turret.position();
        boolean swallowed = false, early = false;
        double worst = 0;
        for (int i = 0; i < 49; i++) {
            s.tick();
            near.forEach(Entity::tick);
            if (!arrow.isRemoved()) {
                arrow.tick();
            }
            swallowed |= arrow.isRemoved();
        }
        for (var z : near) {
            worst = Math.max(worst, z.getBoundingBox().getCenter().distanceTo(at));
            early |= z.getHealth() < 1000;
        }
        String where = s.state() + " " + s.since();
        for (int i = 0; i < 3; i++) {
            s.tick();
        }
        float least = 1000;
        for (var z : near) {
            least = Math.min(least, 1000 - z.getHealth());
        }
        boolean others = behind.getHealth() == behind.getMaxHealth() && far.getHealth() == far.getMaxHealth() && cow.getHealth() == cow.getMaxHealth()
                && wolf.getHealth() == wolf.getMaxHealth() && cow.getDeltaMovement().horizontalDistance() < 0.3;
        boolean untouched = friend.getHealth() == friendHealth && friend.position().distanceTo(friendAt) < 0.01
                && spider.getHealth() == spiderHealth && spider.position().distanceTo(spiderAt) < 0.5;
        boolean anchored = turret.position().distanceTo(turretAt) < 0.1 && turret.getHealth() < 1000;
        boolean wall = level.getBlockState(c.offset(0, 0, 8)).is(Blocks.STONE) && level.getBlockState(c.offset(0, -3, 6)).is(Blocks.STONE);
        for (int i = 0; i < 10 && !s.isRemoved(); i++) {
            s.tick();
        }
        boolean gone = s.isRemoved();
        clear(h, c, p, friend);
        h.assertTrue(opened, "No se abre junto a la pared: " + at + " " + flown);
        h.assertTrue(worst < 3.2 && !early, "No junta a los enemigos o hiere antes: " + worst + " " + early + " " + where);
        h.assertTrue(least > 130, "Poco daño: " + least);
        h.assertTrue(swallowed, "No se traga la flecha");
        h.assertTrue(others, "Hiere a quien no debe: pared " + behind.getHealth() + " lejos " + far.getHealth() + " vaca " + cow.getHealth() + " lobo " + wolf.getHealth());
        h.assertTrue(untouched, "Afecta al compañero o al jefe: " + friend.getHealth() + " " + spider.getHealth() + "/" + spiderHealth);
        h.assertTrue(anchored && wall && gone, "Torreta, bloques o final: " + anchored + " " + wall + " " + gone);
        h.succeed();
    }

    /** Los Warden ya no salen de los chillones ni vuelven al cargar el mundo; el huevo sigue funcionando. */
    @GameTest(template = "empty", batch = "warden")
    public static void wardensAreExtinct(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-8, -3, -8), c.offset(8, -3, 8))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        var box = new AABB(c).inflate(R, H, R);
        var type = net.minecraft.world.entity.EntityType.WARDEN;
        boolean tried = net.minecraft.util.SpawnUtil.trySpawnMob(type, net.minecraft.world.entity.MobSpawnType.TRIGGERED, level, c.below(2), 20, 5, 6,
                net.minecraft.util.SpawnUtil.Strategy.ON_TOP_OF_COLLIDER).isPresent();           // igual que el chillón
        int shrieker = level.getEntities(type, box, e -> true).size();
        var old = type.create(level);                                                     // uno guardado de antes
        old.moveTo(c.getX(), c.getY() - 2, c.getZ(), 0, 0);
        old.finalizeSpawn(level, level.getCurrentDifficultyAt(c), net.minecraft.world.entity.MobSpawnType.TRIGGERED, null, null);
        var tag = new net.minecraft.nbt.CompoundTag();
        old.saveAsPassenger(tag);
        var loaded = net.minecraft.world.entity.EntityType.create(tag, level).orElseThrow();
        boolean back = !net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.EntityJoinLevelEvent(loaded, level, true));
        type.spawn(level, c.below(2), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);
        int egg = level.getEntities(type, box, e -> true).size();
        clear(h, c);
        h.assertTrue(tried && shrieker == 0 && !back && egg == 1, "Warden: intento " + tried + ", chillón " + shrieker + ", guardado " + back + ", huevo " + egg);
        h.succeed();
    }

    /** El chillador, en vez del Warden, trae una patrulla del Lote: una sola vez, lejos del jugador y nunca por alguien en creativo. */
    @GameTest(template = "empty", batch = "warden_patrulla")
    public static void shriekerCallsLotePatrol(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -3, -R), c.offset(R, -3, R))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        FakePlayer p = player(h, c, "sculk", -6, -1.1, 0);
        var box = new AABB(c).inflate(R, H, R);
        java.util.function.Supplier<java.util.List<net.minecraft.world.entity.Mob>> shriek = () -> {
            net.minecraft.util.SpawnUtil.trySpawnMob(net.minecraft.world.entity.EntityType.WARDEN, net.minecraft.world.entity.MobSpawnType.TRIGGERED, level, c.below(2), 20, 5, 6,
                    net.minecraft.util.SpawnUtil.Strategy.ON_TOP_OF_COLLIDER);
            return level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box, e -> true);
        };
        p.setGameMode(GameType.CREATIVE);
        int creative = shriek.get().size();
        p.setGameMode(GameType.SURVIVAL);
        p.getWardenSpawnTracker().ifPresent(w -> w.setWarningLevel(4));
        var squad = shriek.get();
        int size = squad.size(), kinds = (int) squad.stream().map(Entity::getType).distinct().count();
        boolean good = squad.stream().allMatch(m -> com.bryanamaya.tecnocinetico.entity.corrupted.ShriekerPatrol.member(m) && m.getTarget() == p && m.distanceTo(p) >= 7);
        int level0 = p.getWardenSpawnTracker().map(net.minecraft.world.entity.monster.warden.WardenSpawnTracker::getWarningLevel).orElse(-1);
        int again = shriek.get().size();                                                // quedan vivos: no llega otra
        squad.forEach(Entity::discard);
        int soon = shriek.get().size();                                                 // muertos, pero demasiado pronto
        clear(h, c, p);
        h.assertTrue(creative == 0 && size == 4 && kinds == 4 && good && level0 == 0 && again == 4 && soon == 0,
                "Patrulla: creativo " + creative + ", tamaño " + size + "/" + kinds + ", bien " + good + ", aviso " + level0 + ", otra " + again + ", pronto " + soon);
        h.succeed();
    }

    /** Rifle de Singularidad: el segundo clic abre la esfera en el aire (sin gastar otra) y, si no choca con nada, se abre sola. */
    @GameTest(template = "empty", batch = "singularidad_2")
    public static void singularityOpensOnSecondClick(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        FakePlayer p = player(h, c, "singular", 0, 0, -12), other = player(h, c, "singular2", 3, 0, -12);
        p.setYRot(0);
        p.setXRot(0);
        shooter(p);
        shooter(other);
        ItemStack gun = new ItemStack(ModItems.SINGULARITY_RIFLE.get()), second = gun.copy();
        gun.getOrCreateTag().putInt("Ammo", 1);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, gun);
        other.getInventory().selected = 0;
        other.getInventory().setItem(0, second);
        var item = (LongGunItem) gun.getItem();
        item.tryFire(p, true);
        var s = sphere(level, c);
        h.assertTrue(s != null, "No sale la esfera");
        for (int i = 0; i < 10; i++) {
            s.tick();
        }
        double flown = s.getZ() - p.getZ();
        item.tryFire(other, true);                                                      // el clic de otro jugador no la abre
        boolean mine = s.state() == 0;
        item.tryFire(p, true);
        boolean open = s.state() == 1 && !LongGunItem.isLoading(gun);
        Vec3 at = s.position();
        item.tryFire(p, true);                                                          // ya abierta: no pasa nada
        s.tick();
        boolean still = s.position().distanceTo(at) < 0.01 && sphere(level, c) == s;
        s.discard();
        p.getCooldowns().removeCooldown(gun.getItem());
        p.setXRot(-90);
        gun.getOrCreateTag().putBoolean("Loading", false);
        gun.getOrCreateTag().putInt("Ammo", 1);
        item.tryFire(p, true);
        var up = level.getEntitiesOfClass(com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity.class, new AABB(c).inflate(R + 2), Entity::isAlive);
        int ticks = 0;
        while (!up.isEmpty() && up.get(0).state() == 0 && ticks < 90) {
            up.get(0).tick();
            ticks++;
        }
        up.forEach(Entity::discard);
        clear(h, c, p, other);
        h.assertTrue(flown > 7 && flown < 12, "Velocidad de vuelo: " + flown);
        h.assertTrue(mine && open && still, "El segundo clic: " + mine + " " + open + " " + still);
        h.assertTrue(ticks == 70, "No se abre al final de su alcance: " + ticks);
        h.succeed();
    }

    /** Rifle de Antimateria: el mismo daño con y sin armadura encantada, gasta la ampolla y se para en el primero que toca. */
    @GameTest(template = "empty", batch = "antimateria_1")
    public static void antimatterIgnoresArmor(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = tank(h, false);
        FakePlayer p = player(h, c, "antimateria", 0, 0, 0);
        p.setYRot(0);
        p.setXRot(0);
        p.getInventory().selected = 0;
        float[] bullet = new float[2], anti = new float[2];
        boolean stopped = true, spent = true;
        for (int i = 0; i < 2; i++) {
            var front = mob(level, p.position().add(0, 0, 8));
            var rear = mob(level, p.position().add(0, 0, 11));
            front.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            if (i == 1) {
                for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                        net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                    ItemStack piece = new ItemStack(switch (slot) {
                        case HEAD -> net.minecraft.world.item.Items.NETHERITE_HELMET;
                        case CHEST -> net.minecraft.world.item.Items.NETHERITE_CHESTPLATE;
                        case LEGS -> net.minecraft.world.item.Items.NETHERITE_LEGGINGS;
                        default -> net.minecraft.world.item.Items.NETHERITE_BOOTS;
                    });
                    piece.enchant(net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION, 4);
                    front.setItemSlot(slot, piece);
                }
                front.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(20);
            }
            for (int k = 0; k < 2; k++) {
                shooter(p);
                ItemStack gun = new ItemStack(k == 0 ? ModItems.KINETIC_SNIPER.get() : ModItems.ANTIMATTER_RIFLE.get());
                gun.getOrCreateTag().putInt("Ammo", 1);
                p.getInventory().setItem(0, gun);
                p.getCooldowns().removeCooldown(gun.getItem());
                front.setHealth(1000);
                front.invulnerableTime = 0;
                ((com.bryanamaya.tecnocinetico.item.weapon.LongGunItem) gun.getItem()).tryFire(p, true);
                (k == 0 ? bullet : anti)[i] = 1000 - front.getHealth();
                spent &= com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.getAmmo(gun) == 0;
            }
            stopped &= rear.getHealth() == rear.getMaxHealth();
            front.discard();
            rear.discard();
        }
        clear(h, c, p);
        h.assertTrue(bullet[1] < bullet[0], "La armadura de la prueba no protege de las balas: " + bullet[0] + " " + bullet[1]);
        h.assertTrue(Math.abs(anti[0] - 240) < 1 && Math.abs(anti[1] - 240) < 1, "La armadura reduce la antimateria: " + anti[0] + " " + anti[1]);
        h.assertTrue(stopped && spent, "Atraviesa o no gasta la ampolla: " + stopped + " " + spent);
        h.succeed();
    }

    private static net.minecraft.world.entity.monster.Zombie mob(ServerLevel level, Vec3 at) {
        var z = net.minecraft.world.entity.EntityType.HUSK.create(level);
        z.setNoAi(true);
        z.moveTo(at.x, at.y, at.z, 180, 0);
        level.addFreshEntity(z);
        return z;
    }
}
