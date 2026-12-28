package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.gear.GearRecipes;
import com.bryanamaya.tecnocinetico.gear.NetherGadgetItem;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.nether.AbyssFoundryEntity;
import com.bryanamaya.tecnocinetico.nether.CoolantValveBlock;
import com.bryanamaya.tecnocinetico.nether.NetherEntities;
import com.bryanamaya.tecnocinetico.nether.NetherHazards;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nether parte 5: Fundidor del Abismo, Acoplador del Nether en el caza y equipo Mk II. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class FoundryGameTests {

    private static AbyssFoundryEntity foundry(GameTestHelper helper, int dx) {
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1 + dx, 1, 1));
        at = new BlockPos(at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ());
        AbyssFoundryEntity f = NetherEntities.FOUNDRY.get().create(level);
        helper.assertTrue(f != null, "No se crea el Fundidor");
        f.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        f.setNoAi(true);
        level.addFreshEntity(f);
        return f;
    }

    /** Expuesto tras el sobrecalentamiento recibe ×1,6 de daño. */
    @GameTest(template = "empty", batch = "fundidor")
    public static void foundryExposedTakesMore(GameTestHelper helper) {
        AbyssFoundryEntity a = foundry(helper, 0), b = foundry(helper, 4);
        helper.assertTrue(a.getMaxHealth() == AbyssFoundryEntity.BASE_HEALTH, "Vida base del Fundidor: " + a.getMaxHealth());
        b.testSetExposed(40);
        var src = helper.getLevel().damageSources().generic();
        a.hurt(src, 50.0F);
        b.hurt(src, 50.0F);
        float lostA = a.getMaxHealth() - a.getHealth(), lostB = b.getMaxHealth() - b.getHealth();
        a.discard();
        b.discard();
        helper.assertTrue(lostB > lostA * 1.4F, "Expuesto no recibe más daño: " + lostA + " / " + lostB);
        helper.succeed();
    }

    /**
     * Coraza al rojo: en una fundición antigua (pilares sin válvulas) las pone él; caliente recibe el 30 %, una válvula
     * lejana no hace nada, y la que tiene delante lo agrieta (×1,6) hasta que se vuelve a calentar.
     */
    @GameTest(template = "empty", batch = "fundidor_coraza", timeoutTicks = 400)
    public static void foundryShellAndValves(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos home = helper.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight() - 20);         // al aire: el terreno estorba
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-8, -1, -5), home.offset(8, -1, 14))) {
            level.setBlock(p, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
        }
        for (int[] c : new int[][]{{-5, -1}, {6, -1}, {-5, 11}, {6, 11}}) {
            for (int y = 0; y < 4; y++) {
                level.setBlock(home.offset(c[0], y, c[1]), com.bryanamaya.tecnocinetico.block.ModWorldBlocks.INFERNAL_CASING.get().defaultBlockState(), 2);
            }
        }
        AbyssFoundryEntity f = NetherEntities.FOUNDRY.get().create(level);
        f.moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        f.setConsole(home.below(5));
        level.addFreshEntity(f);
        BlockPos near = home.offset(-4, 1, -1), far = home.offset(5, 1, 11);
        var src = level.damageSources().generic();
        float[] lost = new float[2];
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(level.getBlockState(near).is(com.bryanamaya.tecnocinetico.block.ModBlocks.COOLANT_VALVE.get())
                    && level.getBlockState(far).is(com.bryanamaya.tecnocinetico.block.ModBlocks.COOLANT_VALVE.get()), "No pone las válvulas en una arena antigua: " + level.getBlockState(near) + " / " + level.getBlockState(far) + ", " + home + ", tics " + f.tickCount);
            helper.assertTrue(level.getBlockState(near.above()).is(com.bryanamaya.tecnocinetico.block.ModBlocks.COOLANT_PIPE.get())
                    && level.getBlockState(home.offset(0, 10, 5)).is(net.minecraft.world.level.block.Blocks.BLUE_ICE), "Falta el tanque o la tubería en una arena antigua");
            helper.assertTrue(f.shell() == AbyssFoundryEntity.SHELL_HOT, "No tiene la coraza al rojo");
            float before = f.getHealth();
            f.hurt(src, 50.0F);
            lost[0] = before - f.getHealth();
            helper.assertTrue(CoolantValveBlock.open(level, far, level.getBlockState(far)) == null, "No abre la válvula lejana");
        });
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(f.shell() == AbyssFoundryEntity.SHELL_HOT, "Lo agrieta una válvula que no le alcanza");
            helper.assertTrue(CoolantValveBlock.open(level, near, level.getBlockState(near)) == null, "No abre la válvula cercana");
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(f.shell() == AbyssFoundryEntity.SHELL_CRACKED && f.exposed(), "La válvula de delante no agrieta la coraza");
            float before = f.getHealth();
            f.invulnerableTime = 0;
            f.hurt(src, 50.0F);
            lost[1] = before - f.getHealth();
            helper.assertTrue(lost[1] > lost[0] * 4.0F, "Agrietado apenas recibe más daño: " + lost[0] + " / " + lost[1]);
            BlockPos other = home.offset(5, 1, -1);
            helper.assertTrue("cracked".equals(CoolantValveBlock.open(level, other, level.getBlockState(other))), "Se desperdicia una válvula con la coraza agrietada");
            helper.assertTrue("empty".equals(CoolantValveBlock.open(level, far, level.getBlockState(far))), "Una válvula gastada se abre otra vez");
        });
        helper.runAfterDelay(12 + AbyssFoundryEntity.CRACK_TICKS + 15, () -> {
            boolean hot = f.shell() == AbyssFoundryEntity.SHELL_HOT && !f.exposed();
            f.discard();
            String idle = CoolantValveBlock.open(level, home.offset(5, 1, -1), level.getBlockState(home.offset(5, 1, -1)));
            for (BlockPos p : BlockPos.betweenClosed(home.offset(-8, -1, -5), home.offset(8, 15, 14))) {
                level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            helper.assertTrue(hot, "No se vuelve a calentar");
            helper.assertTrue("idle".equals(idle), "Las válvulas funcionan sin el Fundidor");
            helper.succeed();
        });
    }

    /** Los mandos de arena se usan aunque el jugador vaya agachado con algo en la mano. */
    @GameTest(template = "empty")
    public static void arenaControlsWorkSneaking(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos p = helper.absolutePos(new BlockPos(1, 1, 1));
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "mandos"));
        player.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 2.0);
        player.setShiftKeyDown(true);
        ItemStack stick = new ItemStack(net.minecraft.world.item.Items.STICK);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stick);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(p), net.minecraft.core.Direction.SOUTH, p, false);
        for (var block : java.util.List.of(com.bryanamaya.tecnocinetico.block.ModBlocks.COOLANT_VALVE, com.bryanamaya.tecnocinetico.block.ModBlocks.DRILL_PANEL,
                com.bryanamaya.tecnocinetico.block.ModBlocks.MINE_TAMPER)) {
            level.setBlock(p, block.get().defaultBlockState(), 2);
            var result = player.gameMode.useItemOn(player, level, stick, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(result.consumesAction(), block.getId() + " no se puede usar agachado");
        }
        level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        helper.succeed();
    }

    /**
     * Mina del Devorador, en una excavación antigua (sin máquinas): las pone él; con placas aguanta más; un pisón lo atrae
     * y lo para de un mordisco; con la perforadora en marcha la embiste solo, pierde una placa y queda expuesto.
     */
    @GameTest(template = "empty", batch = "devorador_mina", timeoutTicks = 1300)
    public static void devourerHuntsByNoise(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos o = helper.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight() - 20);
        // la excavación de verdad (gradas, rampa, torre, cofres), sin las máquinas: como las generadas antes
        var piece = new com.bryanamaya.tecnocinetico.worldgen.structure.InfernalSitePiece(o, com.bryanamaya.tecnocinetico.worldgen.structure.InfernalSiteStructure.EXCAVATION, 7L, false);
        var bb = piece.getBoundingBox();
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), bb, new net.minecraft.world.level.ChunkPos(o), o);
        for (BlockPos p : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
            if (level.getBlockState(p).getBlock() instanceof com.bryanamaya.tecnocinetico.nether.MineMachineBlock) {
                level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
        }
        var d = NetherEntities.DEVOURER.get().create(level);
        d.moveTo(o.getX() + 15.5, o.getY() - 7, o.getZ() + 15.5);
        d.setConsole(o.offset(11, 1, 29));
        level.addFreshEntity(d);
        var src = level.damageSources().generic();
        var READY = com.bryanamaya.tecnocinetico.nether.MineMachineBlock.Phase.READY;
        float[] lost = new float[2];
        boolean[] bitten = new boolean[1];
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(d.rig() != null && level.getBlockState(d.rig().panel()).is(com.bryanamaya.tecnocinetico.block.ModBlocks.DRILL_PANEL.get()), "No monta la mina en una excavación antigua");
            helper.assertTrue(d.platesLeft() == 3 && d.listening(), "No empieza con 3 placas y a la escucha");
            helper.assertTrue(level.noCollision(d), "Aparece encajado en " + d.position().subtract(o.getX(), o.getY(), o.getZ()));
            float before = d.getHealth();
            d.hurt(src, 50.0F);
            lost[0] = before - d.getHealth();
            helper.assertTrue(com.bryanamaya.tecnocinetico.nether.MineMachineBlock.start(level, d.rig().tamper(1)) == null, "El pisón no arranca");
        });
        helper.onEachTick(() -> bitten[0] |= d.attack() == com.bryanamaya.tecnocinetico.nether.SlagDevourerEntity.BITE);
        // tres veces la perforadora, con él en sitios distintos: donde lo dejó el pisón, tapado por la torre y en la otra punta
        double[][] from = {null, {8.5, 13.5}, {10.5, 17.5}};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            helper.runAfterDelay(170 + 330 * i, () -> {
                if (n == 0) {
                    helper.assertTrue(bitten[0] && !d.rig().tamping(1), "El pisón no atrae al Devorador: está en " + d.position().subtract(o.getX(), o.getY(), o.getZ()));
                } else {
                    helper.assertTrue(d.platesLeft() == 3 - n, "No embiste la perforadora (intento " + n + "): le quedan " + d.platesLeft() + " placas en "
                            + d.position().subtract(o.getX(), o.getY(), o.getZ()));
                    d.rig().reset(level);
                    d.testSetExposed(0);
                    d.moveTo(o.getX() + from[n][0], o.getY() - 7, o.getZ() + from[n][1]);
                }
                helper.assertTrue(com.bryanamaya.tecnocinetico.nether.MineMachineBlock.start(level, d.rig().panel()) == null, "La perforadora no arranca");
            });
        }
        var hitOnce = new java.util.concurrent.atomic.AtomicBoolean();
        helper.onEachTick(() -> {
            if (!d.isRemoved() && d.platesLeft() == 2 && hitOnce.compareAndSet(false, true)) {
                helper.assertTrue(d.exposed() && d.rig().drill() == com.bryanamaya.tecnocinetico.nether.MineMachineBlock.Phase.SPENT, "Pierde la placa sin quedar expuesto o sin atascar la broca");
                float before = d.getHealth();
                d.invulnerableTime = 0;
                d.hurt(src, 50.0F);
                lost[1] = before - d.getHealth();
            }
        });
        helper.runAfterDelay(170 + 330 * 3, () -> {
            BlockPos panel = d.rig().panel();
            int plates = d.platesLeft();
            String useless = com.bryanamaya.tecnocinetico.nether.MineMachineBlock.start(level, panel);
            d.discard();
            boolean ready = level.getBlockState(panel).getValue(com.bryanamaya.tecnocinetico.nether.MineMachineBlock.PHASE) == READY;
            String idle = com.bryanamaya.tecnocinetico.nether.MineMachineBlock.start(level, panel);
            for (BlockPos p : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
                net.minecraft.world.Clearable.tryClear(level.getBlockEntity(p));
                level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            helper.assertTrue(plates == 0, "No embiste la perforadora la tercera vez: le quedan " + plates + " placas");
            helper.assertTrue(lost[1] > lost[0] * 3.0F, "Sin la placa apenas recibe más daño: " + lost[0] + " / " + lost[1]);
            helper.assertTrue("useless".equals(useless) && ready && "idle".equals(idle), "Las máquinas no quedan listas y paradas al acabar");
            helper.succeed();
        });
    }

    /** El caza solo salta al Nether con el Acoplador instalado (y lo conserva en sus datos). */
    @GameTest(template = "empty")
    public static void netherCouplerOnShip(GameTestHelper helper) {
        var ship = ModEntities.CORE_FIGHTER.get().create(helper.getLevel());
        helper.assertTrue(ship != null, "No se crea el caza");
        helper.assertTrue(!ship.canJumpTo(Level.NETHER) && !ship.canJumpTo(Level.END) && ship.canJumpTo(Level.OVERWORLD),
                "Sin acopladores solo debe poder ir al Overworld (y a otros mundos)");
        // el acoplador se instala en el Ensamblador Industrial (conserva los datos del caza)
        ItemStack fighter = new ItemStack(ModItems.CORE_FIGHTER.get());
        fighter.getOrCreateTag().putFloat("Health", 90.0F);
        java.util.List<ItemStack> slots = java.util.List.of(fighter, new ItemStack(ModItems.NETHER_COUPLER.get()),
                new ItemStack(ModItems.PIROXITE_INGOT.get(), 8), new ItemStack(ModItems.SLAG_ALLOY.get(), 8), new ItemStack(ModItems.ABYSSAL_COMPONENT.get(), 2));
        var recipe = com.bryanamaya.tecnocinetico.machine.MachineRecipes.assembly(slots);
        helper.assertTrue(recipe != null, "No hay receta para instalar el acoplador");
        ItemStack upgraded = recipe.result(slots);
        helper.assertTrue(upgraded.getTag().getBoolean("NetherDrive") && upgraded.getTag().getFloat("Health") == 90.0F,
                "El caza mejorado no conserva sus datos o no lleva el acoplador");
        helper.assertTrue(com.bryanamaya.tecnocinetico.machine.MachineRecipes.assembly(java.util.List.of(upgraded, slots.get(1), slots.get(2),
                slots.get(3), slots.get(4))) == null, "Se puede instalar dos veces");
        ship.setNetherDrive(true);
        helper.assertTrue(ship.canJumpTo(Level.NETHER), "Con el acoplador no salta al Nether");
        // cabina blindada: el piloto no se quema y recibe un cuarto de las explosiones
        var pilot = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("pilot".getBytes()), "[pilot]"));
        ship.moveTo(helper.absolutePos(new BlockPos(1, 3, 1)).getCenter());
        helper.getLevel().addFreshEntity(ship);
        pilot.startRiding(ship, true);
        var lava = new net.minecraftforge.event.entity.living.LivingAttackEvent(pilot, helper.getLevel().damageSources().lava(), 4.0F);
        com.bryanamaya.tecnocinetico.entity.ship.ShipShielding.attack(lava);
        var boom = new net.minecraftforge.event.entity.living.LivingHurtEvent(pilot, helper.getLevel().damageSources().explosion(null, null), 20.0F);
        com.bryanamaya.tecnocinetico.entity.ship.ShipShielding.hurt(boom);
        pilot.stopRiding();
        helper.assertTrue(lava.isCanceled() && boom.getAmount() == 5.0F, "La cabina no protege del fuego o las explosiones");
        // recogerlo como objeto conserva el acoplador
        ItemStack back = ship.asItem();
        ship.discard();
        helper.assertTrue(back.getTag() != null && back.getTag().getBoolean("NetherDrive"), "Al recogerlo pierde el acoplador");
        var tag = new net.minecraft.nbt.CompoundTag();
        ship.saveWithoutId(tag);
        var copy = ModEntities.CORE_FIGHTER.get().create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.netherDrive(), "El acoplador no se guarda");
        helper.succeed();
    }

    /** Gadget Mk I + Componente de Forja Abisal = Mk II con el doble de batería; Botas Mk II anulan el empuje. */
    @GameTest(template = "empty")
    public static void netherGadgetMk2(GameTestHelper helper) {
        var level = helper.getLevel();
        var grid = new TransientCraftingContainer(new AbstractContainerMenu((MenuType<?>) null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, 3, 3);
        grid.setItem(0, new ItemStack(ModItems.ANCHOR_BOOTS.get()));
        grid.setItem(1, new ItemStack(ModItems.ABYSSAL_COMPONENT.get()));
        var recipe = new GearRecipes.NetherGadgetUpgrade(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "t"),
                CraftingBookCategory.EQUIPMENT);
        helper.assertTrue(recipe.matches(grid, level), "La mejora Mk II no reconoce botas + componente");
        ItemStack mk2 = recipe.assemble(grid, level.registryAccess());
        helper.assertTrue(NetherGadgetItem.level(mk2) == 2 && mk2.getMaxDamage() == 2 * new ItemStack(ModItems.ANCHOR_BOOTS.get()).getMaxDamage(),
                "Mk II sin el doble de batería");
        grid.setItem(0, mk2.copy());
        helper.assertTrue(!recipe.matches(grid, level), "Se puede mejorar un Mk II otra vez");
        Player p = helper.makeMockPlayer();
        ExoGameTests.framed(TacticalGear.of(p).orElseThrow()).items().setStackInSlot(TacticalGear.FEET, mk2);
        var e = new net.minecraftforge.event.entity.living.LivingKnockBackEvent(p, 1.0F, 1, 0);
        NetherHazards.knockback(e);
        helper.assertTrue(e.getStrength() == 0.0F, "Las Botas de Anclaje Mk II no anulan el empuje");
        helper.succeed();
    }

    /** Con la IA activa: avisa (ataque en curso) y luego hace daño a un objetivo cercano que no se mueve. */
    @GameTest(template = "empty", batch = "fundidor_ia", timeoutTicks = 300)
    public static void foundryAttacks(GameTestHelper helper) {
        AbyssFoundryEntity f = foundry(helper, 0);
        f.setNoAi(false);
        var level = helper.getLevel();
        var golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
        golem.moveTo(f.getX() + 3.5, f.getY(), f.getZ());
        golem.setNoAi(true);
        level.addFreshEntity(golem);
        f.setTarget(golem);
        var sawWindup = new java.util.concurrent.atomic.AtomicBoolean();
        helper.onEachTick(() -> {
            if (f.attack() != 0) {
                sawWindup.set(true);
            }
        });
        helper.runAfterDelay(260, () -> {
            boolean hurt = golem.getHealth() < golem.getMaxHealth();
            f.discard();
            golem.discard();
            helper.assertTrue(sawWindup.get(), "El Fundidor no avisa ningún ataque");
            helper.assertTrue(hurt, "El Fundidor no hace daño a un objetivo quieto");
            helper.succeed();
        });
    }

    /** Devorador de Escoria: aturdido recibe ×1,5; con la IA activa avisa y hace daño a un objetivo cercano. */
    @GameTest(template = "empty", batch = "devorador", timeoutTicks = 400)
    public static void devourerFights(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(2, 1, 2));
        at = new BlockPos(at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ());
        var a = NetherEntities.DEVOURER.get().create(level);
        var b = NetherEntities.DEVOURER.get().create(level);
        a.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        b.moveTo(at.getX() + 6.5, at.getY(), at.getZ() + 0.5);
        a.setNoAi(true);
        b.setNoAi(true);
        level.addFreshEntity(a);
        level.addFreshEntity(b);
        b.testSetExposed(40);
        var src = level.damageSources().generic();
        a.hurt(src, 50.0F);
        b.hurt(src, 50.0F);
        float lostA = a.getMaxHealth() - a.getHealth(), lostB = b.getMaxHealth() - b.getHealth();
        b.discard();
        helper.assertTrue(lostB > lostA * 1.3F, "Aturdido no recibe más daño: " + lostA + " / " + lostB);
        // con IA: un gólem quieto delante
        a.setNoAi(false);
        var golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
        golem.moveTo(a.getX() + 3.0, a.getY(), a.getZ());
        golem.setNoAi(true);
        level.addFreshEntity(golem);
        a.setTarget(golem);
        var saw = new java.util.concurrent.atomic.AtomicBoolean();
        helper.onEachTick(() -> {
            if (a.attack() != 0) saw.set(true);
        });
        helper.runAfterDelay(300, () -> {
            boolean hurt = golem.getHealth() < golem.getMaxHealth();
            a.discard();
            golem.discard();
            helper.assertTrue(saw.get(), "El Devorador no avisa ningún ataque");
            helper.assertTrue(hurt, "El Devorador no hace daño a un objetivo quieto");
            helper.succeed();
        });
    }

    /** Caza del Núcleo: receta del Ensamblador Industrial con las 3 piezas; End bloqueado; una pieza por jugador. */
    @GameTest(template = "empty")
    public static void coreFighterCraftAndSharing(GameTestHelper helper) {
        var level = helper.getLevel();
        java.util.List<ItemStack> slots = java.util.List.of(new ItemStack(ModItems.DIMENSIONAL_DRIVE.get()), new ItemStack(ModItems.VECTOR_THRUSTER.get()),
                new ItemStack(ModItems.ADAPTIVE_FLIGHT_CORE.get()), new ItemStack(ModItems.INERCITA_PLATE.get(), 24),
                new ItemStack(ModItems.TITANIUM_INGOT.get(), 32), new ItemStack(ModItems.CORE_PROCESSOR.get(), 2),
                new ItemStack(ModItems.KINETIC_SERVO.get(), 6), new ItemStack(ModItems.PRECISION_MECHANISM.get(), 6),
                new ItemStack(net.minecraft.world.item.Items.GLASS, 8));
        var a = com.bryanamaya.tecnocinetico.machine.MachineRecipes.assembly(slots);
        helper.assertTrue(a != null && a.out().get() == ModItems.CORE_FIGHTER.get(), "No hay receta del Caza del Núcleo");
        var ship = ModEntities.CORE_FIGHTER.get().create(level);
        helper.assertTrue(!ship.canJumpTo(Level.END), "El End debería pedir su acoplador");
        // tres jugadores le pegan a la Araña: suelta 3 Motores Dimensionales (1 de la tabla + 2)
        var spider = ModEntities.SIEGE_SPIDER.get().create(level);
        for (int i = 0; i < 3; i++) {
            var fp = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(("share" + i).getBytes()), "[share" + i + "]"));
            com.bryanamaya.tecnocinetico.entity.boss.BossPartSharing.hurt(new net.minecraftforge.event.entity.living.LivingHurtEvent(spider,
                    level.damageSources().playerAttack(fp), 1.0F));
        }
        var drops = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
        com.bryanamaya.tecnocinetico.entity.boss.BossPartSharing.drops(new net.minecraftforge.event.entity.living.LivingDropsEvent(spider,
                level.damageSources().generic(), drops, 0, true));
        long extra = drops.stream().filter(e -> e.getItem().is(ModItems.DIMENSIONAL_DRIVE.get())).count();
        spider.discard();
        helper.assertTrue(extra == 2, "Con 3 jugadores deberían salir 2 piezas extra: " + extra);
        helper.succeed();
    }
}
