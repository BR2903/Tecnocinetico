package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.ExoClassEvents;
import com.bryanamaya.tecnocinetico.gear.ExoFrameItem;
import com.bryanamaya.tecnocinetico.gear.ExoMeleeEvents;
import com.bryanamaya.tecnocinetico.gear.ExoTree;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Árbol del Combatiente: compra en el Taller, conversión de lo antiguo, pasivas, activas y armas que piden su exoesqueleto. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExoTreeGameTests {

    private static int b(ExoTree.Node n) {
        return n.ordinal();
    }

    private static int b(ExoTree.Active a) {
        return ExoTree.ACTIVE_BUTTON + a.ordinal() - 1;
    }

    private static ItemStack frame(boolean shooter) {
        return ((ExoFrameItem) (shooter ? ModItems.EXO_FRAME_SHOOTER_MK1 : ModItems.EXO_FRAME_MELEE_MK1).get()).full();
    }

    private static TacticalGear wear(ServerPlayer p, ExoTree.Node... nodes) {
        return wear(p, false, nodes);
    }

    private static TacticalGear wear(ServerPlayer p, boolean shooter, ExoTree.Node... nodes) {
        TacticalGear g = TacticalGear.of(p).orElseThrow();
        ItemStack f = frame(shooter);
        for (ExoTree.Node n : nodes) {
            ExoTree.grant(f, n);
        }
        g.items().setStackInSlot(TacticalGear.FRAME, f);
        g.streak = 0;
        g.abilityUntil = g.abilityReadyAt = g.streakUntil = g.streakAt = 0;
        ExoClassEvents.apply(p);
        return g;
    }

    private static void floor(ServerLevel level, BlockPos c) {
        for (BlockPos f : BlockPos.betweenClosed(c.offset(-16, -3, -16), c.offset(16, -3, 16))) {
            level.setBlock(f, Blocks.STONE.defaultBlockState(), 2);
        }
    }

    private static Mob target(ServerLevel level, Vec3 at, double armor) {
        Mob m = EntityType.ZOMBIE.create(level);
        m.setNoAi(true);
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        m.setHealth(1000);
        level.addFreshEntity(m);
        return m;
    }

    private static float hit(ServerPlayer p, LivingEntity t, float dmg) {
        t.invulnerableTime = 0;
        float before = t.getHealth();
        t.hurt(p.damageSources().playerAttack(p), dmg);
        return before - t.getHealth();
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .05;
    }

    @GameTest(template = "empty", batch = "arbol_1")
    public static void treeIsBoughtWithMaterials(GameTestHelper h) {
        BlockPos c = DredgerGameTests.tank(h, false);
        var p = DredgerGameTests.player(h, c, "arbol1", 0, 0, 0);
        TacticalGear g = wear(p);
        ItemStack f = g.get(TacticalGear.FRAME);
        h.assertTrue(!ExoTree.buy(p, f, b(ExoTree.Node.STRENGTH)), "Sin materiales no se compra");
        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 20));
        p.getInventory().add(new ItemStack(Items.COPPER_INGOT, 9));
        p.getInventory().add(new ItemStack(ModItems.HYDRAULIC_FISTS.get()));
        p.getInventory().add(new ItemStack(ModItems.INERCITA_PLATE.get(), 2));
        h.assertTrue(!ExoTree.buy(p, f, b(ExoTree.Node.FISTS)), "Una mejora pide la anterior de su fila");
        h.assertTrue(ExoTree.buy(p, f, b(ExoTree.Node.STRENGTH)) && ExoTree.owns(f, ExoTree.Node.STRENGTH), "La primera se compra");
        h.assertTrue(p.getInventory().countItem(Items.IRON_INGOT) == 12 && p.getInventory().countItem(Items.COPPER_INGOT) == 1, "Gasta justo lo que cuesta");
        h.assertTrue(!ExoTree.buy(p, f, b(ExoTree.Node.STRENGTH)), "No se compra dos veces");
        h.assertTrue(ExoTree.buy(p, f, b(ExoTree.Node.FISTS)) && p.getInventory().countItem(ModItems.HYDRAULIC_FISTS.get()) == 0
                && g.hasModule(p, ModItems.HYDRAULIC_FISTS.get()), "Los Puños Hidráulicos se instalan con su módulo");
        p.getInventory().add(new ItemStack(ModItems.CORE_PROCESSOR.get()));
        p.getInventory().add(new ItemStack(ModItems.PIROXITE_INGOT.get(), 4));
        h.assertTrue(!ExoTree.buy(p, f, b(ExoTree.Active.FURY)), "La activa pide una fila completa");
        ExoTree.grant(f, ExoTree.Node.STREAK);
        ExoTree.grant(f, ExoTree.Node.PIERCE);
        h.assertTrue(ExoTree.buy(p, f, b(ExoTree.Active.FURY)) && ExoTree.active(f) == ExoTree.Active.FURY
                && p.getInventory().countItem(ModItems.CORE_PROCESSOR.get()) == 0, "Con la fila completa se elige activa");
        p.getInventory().add(new ItemStack(ModItems.INERCITA_PLATE.get(), 2));
        p.getInventory().add(new ItemStack(ModItems.KINETIC_SERVO.get(), 2));
        h.assertTrue(ExoTree.buy(p, f, b(ExoTree.Active.METEOR)) && ExoTree.active(f) == ExoTree.Active.METEOR, "Cambiar de activa es barato");
        // batería y bolsillos
        p.getInventory().add(new ItemStack(Items.COPPER_INGOT, 8));
        p.getInventory().add(new ItemStack(Items.REDSTONE_BLOCK, 2));
        h.assertTrue(ExoFrameItem.capacity(f) == 20_000 && ExoTree.buy(p, f, ExoTree.BATTERY_BUTTON) && ExoFrameItem.capacity(f) == 40_000, "La batería crece");
        p.getInventory().add(new ItemStack(Items.LEATHER, 6));
        p.getInventory().add(new ItemStack(ModItems.INERCITA_PLATE.get(), 2));
        h.assertTrue(!g.unlocked(8) && ExoTree.buy(p, f, ExoTree.POCKETS_BUTTON) && g.unlocked(11) && !g.unlocked(12), "Los bolsillos crecen a 12");
        h.assertTrue(!g.unlocked(TacticalGear.ARMS) && g.unlocked(TacticalGear.BACK), "Sin puertos de módulos, pero con los de gadgets");
        p.getInventory().clearContent();
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arbol_2")
    public static void oldFramesAndModulesConvert(GameTestHelper h) {
        BlockPos c = DredgerGameTests.tank(h, false);
        ItemStack old = new ItemStack(ModItems.EXO_FRAME_MELEE_MK3.get());
        ExoFrameItem.setEnergy(old, 61_234);
        TacticalGear source = new TacticalGear(), g = new TacticalGear();
        source.items().setStackInSlot(TacticalGear.FRAME, old);
        source.items().setStackInSlot(15, new ItemStack(ModItems.KINETIC_ROUND.get(), 7));
        g.load(source.save());
        ItemStack f = g.get(TacticalGear.FRAME);
        h.assertTrue(f.is(ModItems.EXO_FRAME_MELEE_MK1.get()) && ExoTree.count(f) == 9 && ExoFrameItem.energy(f) == 61_234
                && ExoFrameItem.capacity(f) == 80_000 && g.unlocked(15) && g.get(15).getCount() == 7, "El Mk III pasa a marco único sin perder nada");
        h.assertTrue(ExoTree.count(ExoTree.convert(new ItemStack(ModItems.EXO_FRAME_MELEE_MK2.get()))) == 3, "El Mk II abre la primera columna");
        // un Mk I con módulos en los puertos y un Mk II suelto en el inventario
        var p = DredgerGameTests.player(h, c, "arbol2", 0, 0, 0);
        TacticalGear worn = wear(p);
        worn.items().setStackInSlot(TacticalGear.ARMS, new ItemStack(ModItems.ARMOR_PLATES.get()));
        worn.items().setStackInSlot(TacticalGear.CLASS_2, new ItemStack(ModItems.CHARGE_RAM.get()));
        p.getInventory().setItem(3, new ItemStack(ModItems.EXO_FRAME_MELEE_MK2.get()));
        p.tickCount = 20;
        net.minecraftforge.event.ForgeEventFactory.onPlayerPostTick(p);
        p.getInventory().tick();
        h.assertTrue(ExoTree.owns(worn.get(TacticalGear.FRAME), ExoTree.Node.PLATES) && worn.get(TacticalGear.ARMS).isEmpty()
                && worn.get(TacticalGear.CLASS_2).isEmpty() && p.getInventory().countItem(ModItems.CHARGE_RAM.get()) == 1,
                "Las placas pasan a ser mejora y la Embestida vuelve al inventario");
        h.assertTrue(p.getInventory().getItem(3).is(ModItems.EXO_FRAME_MELEE_MK1.get()), "Un marco antiguo guardado también se convierte");
        p.getInventory().clearContent();
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arbol_3")
    public static void passivesWork(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        floor(level, c);
        var p = DredgerGameTests.player(h, c, "arbol3", 0, -1.1, 0);
        Mob soft = target(level, p.position().add(2, 0, 0), 0), hard = target(level, p.position().add(-2, 0, 0), 20);
        float bare = hit(p, hard, 20);
        wear(p);
        h.assertTrue(near(hit(p, soft, 10), 11), "El marco solo: +10 %");
        wear(p, ExoTree.Node.STRENGTH);
        h.assertTrue(near(hit(p, soft, 10), 12), "Con Fuerza: +20 %");
        TacticalGear g = wear(p, ExoTree.Node.STREAK);
        float first = hit(p, soft, 10);
        g.streakAt = -1;
        float second = hit(p, soft, 10), same = hit(p, soft, 10);
        h.assertTrue(near(first, 11) && near(second, 11.5) && g.streak == 2, "La Racha sube con cada golpe, y un barrido cuenta una vez: " + first + " " + second + " " + same);
        g.streakUntil = 0;
        h.assertTrue(near(hit(p, soft, 10), 11), "La Racha caduca");
        wear(p, ExoTree.Node.PIERCE);
        float pierced = hit(p, hard, 20);
        h.assertTrue(pierced > bare * 1.1F * 1.15F, "Perforación debería notarse contra armadura: " + bare + " -> " + pierced);
        wear(p, ExoTree.Node.LEECH);
        p.setHealth(10);
        hit(p, soft, 10);
        h.assertTrue(near(p.getHealth(), 11.1), "Recuperación cura el 10 %: " + p.getHealth());
        // atributos
        double speed = p.getAttributeValue(Attributes.ATTACK_SPEED), armor = p.getAttributeValue(Attributes.ARMOR);
        g = wear(p, ExoTree.Node.ARMOR, ExoTree.Node.VITALITY, ExoTree.Node.LEGS, ExoTree.Node.PISTONS, ExoTree.Node.FOOTING);
        h.assertTrue(near(p.getAttributeValue(Attributes.ARMOR), armor + 4) && near(p.getMaxHealth(), 28)
                && near(p.getAttributeValue(Attributes.ATTACK_SPEED), speed * 1.15) && near(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), .8),
                "Blindaje, Vitalidad, Pistones y Firmeza");
        ExoFrameItem.setEnergy(g.get(TacticalGear.FRAME), 0);
        ExoClassEvents.apply(p);
        h.assertTrue(near(p.getAttributeValue(Attributes.ARMOR), armor + 4) && near(p.getMaxHealth(), 28) && near(p.getAttributeValue(Attributes.ATTACK_SPEED), speed),
                "Sin batería queda la protección, pero no lo demás");
        p.discard();
        DredgerGameTests.clear(h, c, soft, hard);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arbol_4")
    public static void activesWork(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        floor(level, c);
        var p = DredgerGameTests.player(h, c, "arbol4", 0, -1.1, 0);
        var friend = DredgerGameTests.player(h, c, "arbol4b", 1, -1.1, 1);
        Mob foe = target(level, p.position().add(3, 0, 0), 0);
        TacticalGear g = wear(p);
        h.assertTrue(!ExoMeleeEvents.activate(p, g), "Sin activa elegida no pasa nada");
        // Furia
        g.get(TacticalGear.FRAME).getOrCreateTag().putInt("TreeActive", ExoTree.Active.FURY.ordinal());
        double speed = p.getAttributeValue(Attributes.ATTACK_SPEED);
        int fe = g.energy();
        h.assertTrue(ExoMeleeEvents.activate(p, g) && Math.abs(fe - ExoMeleeEvents.FURY_FE - g.energy()) <= 2 && !ExoMeleeEvents.activate(p, g), "La Furia gasta batería y no se repite");
        h.assertTrue(near(hit(p, foe, 10), 15) && near(p.getAttributeValue(Attributes.ATTACK_SPEED), speed * 1.5) && foe.invulnerableTime <= 15, "Furia: +40 % y más rápido");
        // Inamovible
        g = wear(p);
        g.get(TacticalGear.FRAME).getOrCreateTag().putInt("TreeActive", ExoTree.Active.UNSTOPPABLE.ordinal());
        h.assertTrue(ExoMeleeEvents.activate(p, g) && near(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 1), "Inamovible se activa");
        p.getFoodData().setFoodLevel(10);
        p.setHealth(20);
        p.invulnerableTime = 0;
        p.hurt(level.damageSources().magic(), 50);
        h.assertTrue(near(p.getHealth(), 10) && near(g.absorbed, 40), "Recibe un 20 % y guarda el resto: " + p.getHealth() + " " + g.absorbed);
        float before = foe.getHealth(), mate = friend.getHealth();
        foe.invulnerableTime = 0;
        g.abilityUntil = level.getGameTime();
        ExoMeleeEvents.tick(p, g);
        h.assertTrue(before - foe.getHealth() > 15 && friend.getHealth() == mate, "La onda del final hiere a enemigos y no a compañeros: " + (before - foe.getHealth()));
        // Meteoro: el salto cae donde se mira, sin daño, y aplasta
        g = wear(p);
        g.get(TacticalGear.FRAME).getOrCreateTag().putInt("TreeActive", ExoTree.Active.METEOR.ordinal());
        for (double dist : new double[]{5, 9, 14}) {
            g.abilityReadyAt = 0;
            Vec3 from = new Vec3(c.getX() + .5, c.getY() - 2, c.getZ() - 8.5), to = from.add(0, 0, dist);
            foe.moveTo(to.x, to.y, to.z, 0, 0);
            p.moveTo(from.x, from.y, from.z, 0, 0);
            p.setOnGround(true);
            p.setHealth(20);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
            before = foe.getHealth();
            h.assertTrue(ExoMeleeEvents.activate(p, g), "El Meteoro debería activarse a " + dist);
            int n = 0;
            while (g.meteorTicks >= 0 && n++ < 100) {
                p.travel(Vec3.ZERO);
                ExoMeleeEvents.tick(p, g);
            }
            double miss = p.position().subtract(to).horizontalDistance();
            h.assertTrue(miss < 1.5 && p.getHealth() == 20 && before - foe.getHealth() > 20,
                    "Meteoro a " + dist + " bloques: cae a " + miss + " tras " + n + " ticks y quita " + (before - foe.getHealth()));
        }
        p.discard();
        friend.discard();
        DredgerGameTests.clear(h, c, foe);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arbol_5")
    public static void tierFourNeedsItsExo(GameTestHelper h) {
        BlockPos c = DredgerGameTests.tank(h, false);
        var p = DredgerGameTests.player(h, c, "arbol5", 0, 0, 0);
        ItemStack gun = new ItemStack(ModItems.ANTIMATTER_RIFLE.get());
        gun.getOrCreateTag().putInt("Ammo", 1);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, gun);
        LongGunItem item = (LongGunItem) gun.getItem();
        wear(p);
        item.tryFire(p, true);
        h.assertTrue(LongGunItem.getAmmo(gun) == 1 && !item.canFireNow(p, gun), "Con el exo de otra clase no dispara ni gasta");
        DredgerGameTests.shooter(p);
        item.tryFire(p, true);
        h.assertTrue(LongGunItem.getAmmo(gun) == 0, "Con un exo de Tirador, aunque no tenga batería, dispara");
        h.assertTrue(com.bryanamaya.tecnocinetico.item.weapon.WeaponTiers.of(3).stream().allMatch(i -> com.bryanamaya.tecnocinetico.item.weapon.WeaponTiers.required(i) == null),
                "Hasta el tier 3 no se pide exoesqueleto");
        p.getInventory().clearContent();
        p.discard();
        h.succeed();
    }

    private static ItemStack gun(ServerPlayer p, net.minecraft.world.item.Item item, int ammo) {
        ItemStack gun = new ItemStack(item);
        gun.getOrCreateTag().putInt("Ammo", ammo);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, gun);
        p.getCooldowns().removeCooldown(item);
        return gun;
    }

    private static float shot(ServerPlayer p, LivingEntity t, float dmg) {
        t.invulnerableTime = 0;
        float before = t.getHealth();
        t.hurt(com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage.bullet(p.level(), p), dmg);
        return before - t.getHealth();
    }

    private static void look(ServerPlayer p, Vec3 at) {
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
    }

    @GameTest(template = "empty", batch = "arbol_6")
    public static void shooterPassivesWork(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        floor(level, c);
        var p = DredgerGameTests.player(h, c, "arbol6", 0, -1.1, -8);
        Mob near = target(level, p.position().add(0, 0, 4), 0), far = target(level, p.position().add(3, 0, 16), 20);
        look(p, near.position().add(0, .8, 0));
        float bare = shot(p, far, 20);
        wear(p, true);
        h.assertTrue(near(shot(p, near, 10), 10) && ExoClassEventsSpeed(p), "El marco solo no suma daño");
        wear(p, true, ExoTree.Node.CALIBER);
        h.assertTrue(near(shot(p, near, 10), 11) && near(hit(p, near, 10), 10), "Calibrado: +10 % a disparos, no a golpes");
        wear(p, true, ExoTree.Node.FIRE_COMPUTER);
        h.assertTrue(near(shot(p, near, 10), 10) && shot(p, far, 20) > bare * 1.08F, "La Computadora solo suma de lejos");
        wear(p, true, ExoTree.Node.HEADSHOT);
        float body = shot(p, near, 10);
        look(p, near.getEyePosition());
        float head = shot(p, near, 10);
        h.assertTrue(near(body, 10) && near(head, 13), "Tiro a la Cabeza: " + body + " / " + head);
        wear(p, true, ExoTree.Node.ARMOR_PIERCING);
        h.assertTrue(shot(p, far, 20) > bare * 1.15F, "Munición Perforante debería notarse");
        // recarga, retroceso y freno: con todo, como el Mk III de antes
        var x = com.bryanamaya.tecnocinetico.gear.ExoClass.SHOOTER;
        wear(p, true, ExoTree.Node.QUICK_HANDS, ExoTree.Node.STABILITY, ExoTree.Node.HARNESS);
        h.assertTrue(x.tier(p) == 1 && near(com.bryanamaya.tecnocinetico.gear.ExoClass.reloadFactor(p), .7) && near(com.bryanamaya.tecnocinetico.gear.ExoClass.recoilFactor(p), .7)
                && near(com.bryanamaya.tecnocinetico.gear.ExoClass.spreadFactor(p), .7) && near(com.bryanamaya.tecnocinetico.gear.ExoClass.heavyFactor(p), .35)
                && near(p.getAttributeValue(Attributes.ARMOR), 4), "Manos Rápidas, Estabilidad y Arnés");
        // ahorro y gatillo con disparos de verdad
        wear(p, true, ExoTree.Node.SAVER);
        ItemStack gun = gun(p, ModItems.SEMI_RIFLE.get(), 1000);
        LongGunItem item = (LongGunItem) gun.getItem();
        for (int i = 0; i < 400; i++) {
            p.getCooldowns().removeCooldown(item);
            gun.setDamageValue(0);
            item.tryFire(p, true);
        }
        int spent = 1000 - LongGunItem.getAmmo(gun);
        h.assertTrue(spent > 270 && spent < 370, "El Ahorro debería gastar unas 320 de 400 balas: " + spent);
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.cooldown(p, 20) == 20, "Sin Gatillo Rápido no cambia la cadencia");
        wear(p, true, ExoTree.Node.TRIGGER);
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.cooldown(p, 20) == 17, "Gatillo Rápido: 15 % antes");
        // conversión del Mk III y de sus módulos
        ItemStack old = ExoTree.convert(new ItemStack(ModItems.EXO_FRAME_SHOOTER_MK3.get()));
        h.assertTrue(old.is(ModItems.EXO_FRAME_SHOOTER_MK1.get()) && ExoTree.count(old) == 9 && ExoTree.owns(old, ExoTree.Node.HARNESS)
                && !ExoTree.owns(old, ExoTree.Node.STREAK) && !ExoTree.owns(old, ExoTree.Node.TRIGGER), "El Mk III de Tirador se convierte en su árbol");
        h.assertTrue(ExoTree.nodeOf(ModItems.AUTO_LOADER.get()) == ExoTree.Node.AUTO_LOADER, "Sus módulos son mejoras");
        p.getInventory().clearContent();
        p.discard();
        DredgerGameTests.clear(h, c, near, far);
        h.succeed();
    }

    private static boolean ExoClassEventsSpeed(ServerPlayer p) {
        return near(com.bryanamaya.tecnocinetico.gear.ExoClass.speed(TacticalGear.of(p).orElseThrow().get(TacticalGear.FRAME)), .05);
    }

    @GameTest(template = "empty", batch = "arbol_7")
    public static void shooterActivesWork(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        floor(level, c);
        var p = DredgerGameTests.player(h, c, "arbol7", 0, -1.1, -8);
        var friend = DredgerGameTests.player(h, c, "arbol7b", 1, -1.1, 4);
        TacticalGear g = wear(p, true);
        setActive(g, 3);
        look(p, p.getEyePosition().add(0, 0, 5));
        int fe = g.energy();
        h.assertTrue(!com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.activate(p, g) && fe - g.energy() <= 2 && g.abilityReadyAt == 0, "Sin enemigos la Salva no se gasta");
        // Salva: un blanco delante, otro detrás de una pared de piedra y un compañero al lado
        Mob a = target(level, p.position().add(0, 0, 12), 0), b = target(level, p.position().add(-4, 0, 9), 0), behind = target(level, p.position().add(0, 0, -5), 0);
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.activate(p, g) && g.missiles.size() == 8, "La Salva debería salir");
        int n = 0;
        while (!g.missiles.isEmpty() && n++ < 120) {
            com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.tick(p, g);
        }
        float total = 2000 - a.getHealth() - b.getHealth();
        h.assertTrue(near(total, 8 * 14) && behind.getHealth() == 1000 && friend.getHealth() == friend.getMaxHealth(),
                "Los 8 micromisiles deberían dar: " + total + " en " + n + " ticks");
        // Marcado: solo los marcados reciben más
        g = wear(p, true);
        setActive(g, 2);
        look(p, a.position().add(0, .8, 0));
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.activate(p, g) && behind.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING)
                && !friend.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "Marca a los enemigos de alrededor, no al compañero");
        Mob late = target(level, p.position().add(4, 0, 2), 0);
        h.assertTrue(near(shot(p, a, 10), 14) && near(shot(p, late, 10), 10), "+40 % solo a los marcados");
        ItemStack worn = g.get(TacticalGear.FRAME);
        g.items().setStackInSlot(TacticalGear.FRAME, frame(true));
        com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.tick(p, g);
        h.assertTrue(g.abilityUntil == 0 && g.marked.isEmpty() && near(shot(p, a, 10), 10), "Cambiar de marco corta la habilidad");
        // Fuego a Discreción
        g = wear(p, true);
        setActive(g, 1);
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.activate(p, g) && !com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.activate(p, g), "Fuego a Discreción se activa una vez");
        ItemStack gun = gun(p, ModItems.SEMI_RIFLE.get(), 5);
        for (int i = 0; i < 10; i++) {
            p.getCooldowns().removeCooldown(gun.getItem());
            ((LongGunItem) gun.getItem()).tryFire(p, true);
        }
        ItemStack heavy = gun(p, ModItems.ANTIMATTER_RIFLE.get(), 1);
        ((LongGunItem) heavy.getItem()).tryFire(p, true);
        h.assertTrue(LongGunItem.getAmmo(gun) == 5 && LongGunItem.getAmmo(heavy) == 0 && near(shot(p, late, 10), 12)
                && com.bryanamaya.tecnocinetico.gear.ExoShooterEvents.cooldown(p, 20) == 14, "No gasta balas salvo en las de tier 4, +20 % y más cadencia");
        p.getInventory().clearContent();
        p.discard();
        friend.discard();
        DredgerGameTests.clear(h, c, a, b, behind, late);
        h.succeed();
    }

    private static void setActive(TacticalGear g, int n) {
        g.get(TacticalGear.FRAME).getOrCreateTag().putInt("TreeActive", n);
    }

    @GameTest(template = "empty", batch = "arbol_8")
    public static void workshopIsTwoBlocks(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false), at = c.above();
        var block = com.bryanamaya.tecnocinetico.block.ModBlocks.EXO_WORKSHOP.get();
        var p = DredgerGameTests.player(h, c, "arbol8", 0, 0, -3);
        level.setBlock(c, Blocks.STONE.defaultBlockState(), 3);
        ItemStack stack = new ItemStack(block);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var ctx = new net.minecraft.world.item.context.BlockPlaceContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, stack,
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(c).add(0, .5, 0), net.minecraft.core.Direction.UP, c, false));
        level.setBlock(at.above(2), Blocks.STONE.defaultBlockState(), 3);
        h.assertTrue(!((net.minecraft.world.item.BlockItem) stack.getItem()).place(ctx).consumesAction(), "Con un techo a dos bloques no cabe");
        level.setBlock(at.above(2), Blocks.AIR.defaultBlockState(), 3);
        h.assertTrue(((net.minecraft.world.item.BlockItem) stack.getItem()).place(ctx).consumesAction() && level.getBlockState(at).is(block)
                && level.getBlockState(at.above()).is(block), "Se colocan las dos mitades");
        h.assertTrue(level.getBlockState(at.above()).getShape(level, at.above()).max(net.minecraft.core.Direction.Axis.Y) == 1.5, "Mide dos bloques y medio");
        level.destroyBlock(at.above(), true);
        int drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3)).stream()
                .filter(e -> e.getItem().is(block.asItem())).mapToInt(e -> e.getItem().getCount()).sum();
        h.assertTrue(level.getBlockState(at).isAir() && drops == 1, "Al romper una mitad cae la otra y suelta un solo taller: " + drops);
        // un taller de la versión anterior (sin mitad de arriba) se completa al usarlo
        level.setBlock(at, block.defaultBlockState(), 2);
        level.getBlockState(at).use(level, p, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.NORTH, at, false));
        h.assertTrue(level.getBlockState(at.above()).is(block), "El taller antiguo debería completarse");
        p.getInventory().clearContent();
        p.discard();
        DredgerGameTests.clear(h, c);
        h.succeed();
    }

    private static TacticalGear pioneer(ServerPlayer p, int active, ExoTree.Node... nodes) {
        TacticalGear g = wear(p);
        ItemStack f = ((ExoFrameItem) ModItems.EXO_FRAME_EXPLORER_MK1.get()).full();
        for (ExoTree.Node n : nodes) {
            ExoTree.grant(f, n);
        }
        g.items().setStackInSlot(TacticalGear.FRAME, f);
        setActive(g, active);
        ExoClassEvents.apply(p);
        return g;
    }

    @GameTest(template = "empty", batch = "arbol_9")
    public static void pioneerJoinsEngineerAndScout(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        // conversión: los dos marcos de antes acaban en el mismo, sin perder carga ni lo que daban
        for (var old : java.util.List.of(ModItems.EXO_FRAME_MK1, ModItems.EXO_FRAME_ENGINEER_MK2, ModItems.EXO_FRAME_ENGINEER_MK3, ModItems.EXO_FRAME_EXPLORER_MK2, ModItems.EXO_FRAME_EXPLORER_MK3)) {
            ItemStack s = new ItemStack(old.get());
            ExoFrameItem.setEnergy(s, 15_000);
            int tier = ((ExoFrameItem) old.get()).tier();
            ItemStack n = ExoTree.convert(s);
            h.assertTrue(n.is(ModItems.EXO_FRAME_EXPLORER_MK1.get()) && ExoTree.usesTree(n) && ExoFrameItem.energy(n) == 15_000
                    && ExoFrameItem.capacity(n) == 10_000 << tier && ExoTree.count(n) == (tier == 1 ? 0 : tier == 2 ? 3 : 10), "Conversión de " + s.getItem());
        }
        var p = DredgerGameTests.player(h, c, "arbol9", 0, 0, 0);
        TacticalGear g = wear(p);
        g.items().setStackInSlot(TacticalGear.FRAME, new ItemStack(ModItems.EXO_FRAME_MK1.get()));
        g.items().setStackInSlot(TacticalGear.ARMS, new ItemStack(ModItems.MAGNETIC_ARM.get()));
        g.items().setStackInSlot(TacticalGear.CLASS_2, new ItemStack(ModItems.STEALTH_FIELD.get()));
        g.items().setStackInSlot(TacticalGear.CLASS_3, new ItemStack(ModItems.TERRAIN_SCANNER.get()));
        p.tickCount = 20;
        net.minecraftforge.event.ForgeEventFactory.onPlayerPostTick(p);
        ItemStack f = g.get(TacticalGear.FRAME);
        h.assertTrue(ExoTree.owns(f, ExoTree.Node.MAGNET) && ExoTree.active(f) == ExoTree.Active.STEALTH && p.getInventory().countItem(ModItems.TERRAIN_SCANNER.get()) == 1
                && g.get(TacticalGear.ARMS).isEmpty() && g.get(TacticalGear.CLASS_3).isEmpty(), "Los módulos puestos pasan al árbol; el que no cabe vuelve al inventario");
        // pasivas
        g = pioneer(p, 0);
        double reach = p.getAttributeValue(net.minecraftforge.common.ForgeMod.BLOCK_REACH.get());
        g = pioneer(p, 0, ExoTree.Node.DRILLING, ExoTree.Node.MAGNET, ExoTree.Node.INSULATION, ExoTree.Node.EFFICIENCY);
        h.assertTrue(near(p.getAttributeValue(net.minecraftforge.common.ForgeMod.BLOCK_REACH.get()) - reach, 2.5) && near(p.getAttributeValue(Attributes.ARMOR), 4), "Alcance y armadura");
        int fe = g.energy();
        g.drain(100);
        h.assertTrue(fe - g.energy() == 70, "Eficiencia: gasta un 30 % menos en total: " + (fe - g.energy()));
        p.invulnerableTime = 0;
        p.setHealth(20);
        p.hurt(level.damageSources().inFire(), 10);
        h.assertTrue(p.getHealth() > 14.4F, "Aislamiento: 10 de fuego quitan menos de 5,6: " + p.getHealth());
        // Prospección: 400 menas de verdad
        pioneer(p, 0, ExoTree.Node.PROSPECTING);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, new ItemStack(Items.NETHERITE_PICKAXE));
        BlockPos ore = p.blockPosition().offset(0, 0, 2);
        int got = 0;
        for (int i = 0; i < 400; i++) {
            level.setBlock(ore, Blocks.IRON_ORE.defaultBlockState(), 2);
            p.gameMode.destroyBlock(ore);
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(ore).inflate(2))) {
                got += e.getItem().getCount();
                e.discard();
            }
        }
        h.assertTrue(got > 450 && got < 550, "Prospección: de 400 menas deberían salir unas 500: " + got);
        p.getInventory().clearContent();
        p.discard();
        DredgerGameTests.clear(h, c);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "arbol_10")
    public static void pioneerActivesWork(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        floor(level, c);
        var p = DredgerGameTests.player(h, c, "arbol10", 0, -1.1, -12);
        TacticalGear g = pioneer(p, 1);
        BlockPos feet = p.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(feet.offset(-3, 0, 1), feet.offset(3, 4, 11))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        level.setBlock(feet.offset(0, 0, 3), Blocks.CHEST.defaultBlockState(), 2);
        level.setBlock(feet.offset(1, 1, 3), Blocks.BEDROCK.defaultBlockState(), 2);
        p.setYRot(0);
        p.setXRot(10);
        h.assertTrue(!com.bryanamaya.tecnocinetico.gear.ExoPioneerEvents.activate(p, g) && g.abilityReadyAt == 0, "Sin herramienta no hay Túnel");
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, pick);
        int fe = g.energy();
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoPioneerEvents.activate(p, g), "El Túnel debería activarse");
        for (int i = 0; i < 40; i++) {
            com.bryanamaya.tecnocinetico.gear.ExoPioneerEvents.tick(p, g);
        }
        int open = 0, out = 0;
        for (BlockPos b : BlockPos.betweenClosed(feet.offset(-3, 0, 1), feet.offset(3, 4, 11))) {
            int dx = Math.abs(b.getX() - feet.getX()), dy = b.getY() - feet.getY(), dz = b.getZ() - feet.getZ();
            if (level.getBlockState(b).isAir()) {
                if (dx <= 1 && dy <= 2 && dz <= 8) {
                    open++;
                } else {
                    out++;
                }
            }
        }
        h.assertTrue(open == 70 && out == 0 && level.getBlockState(feet.offset(0, 0, 3)).is(Blocks.CHEST) && level.getBlockState(feet.below()).is(Blocks.STONE),
                "Túnel de 3x3x8 menos cofre y roca madre: " + open + " dentro, " + out + " fuera");
        h.assertTrue(pick.getDamageValue() == 70 && Math.abs(fe - g.energy() - 540) <= 2, "Gasta la herramienta y solo la batería de la habilidad: " + pick.getDamageValue() + " " + (fe - g.energy()));
        // con el Taladro de Combustión: gasta gasolina y no abre de más
        for (BlockPos b : BlockPos.betweenClosed(feet.offset(-3, 0, 1), feet.offset(3, 4, 11))) {
            level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        ItemStack drill = new ItemStack(ModItems.COMBUSTION_DRILL.get());
        com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem.setFuel(drill, 200);
        p.getInventory().setItem(0, drill);
        g.abilityReadyAt = 0;
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoPioneerEvents.activate(p, g), "El Túnel también va con el taladro");
        for (int i = 0; i < 40; i++) {
            com.bryanamaya.tecnocinetico.gear.ExoPioneerEvents.tick(p, g);
        }
        long air = BlockPos.betweenClosedStream(feet.offset(-3, 0, 1), feet.offset(3, 4, 11)).filter(b -> level.getBlockState(b).isAir()).count();
        h.assertTrue(air == 72 && com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem.fuel(drill) == 128, "Túnel con taladro: " + air + " bloques");
        // Sigilo: te pierden, el primer golpe pega más y lo rompe
        g = pioneer(p, 3);
        g.abilityReadyAt = g.abilityUntil = 0;
        Mob foe = target(level, p.position().add(3, 0, 0), 0);
        foe.setTarget(p);
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoPioneerEvents.activate(p, g) && g.stealth, "Sigilo encendido");
        foe.setTarget(null);
        foe.setTarget(p);
        h.assertTrue(foe.getTarget() == null, "En sigilo no se le puede fijar");
        h.assertTrue(near(hit(p, foe, 10), 16) && !g.stealth && near(hit(p, foe, 10), 10) && g.abilityReadyAt > level.getGameTime(), "El primer golpe hace +60 % y acaba el sigilo");
        // Escáner
        g = pioneer(p, 2);
        g.abilityReadyAt = g.abilityUntil = 0;
        h.assertTrue(com.bryanamaya.tecnocinetico.gear.ExoPioneerEvents.activate(p, g) && g.abilityReadyAt == level.getGameTime() + 300, "El Escáner funciona y espera 15 s");
        p.getInventory().clearContent();
        p.discard();
        DredgerGameTests.clear(h, c, foe);
        h.succeed();
    }

    /** Pica de Varilla: llega a 4,5 bloques, empuja con el golpe entero, y de cerca hace la mitad sin empujar. */
    @GameTest(template = "empty", batch = "pica_1")
    public static void rebarPikeKeepsDistance(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        floor(level, c);
        var p = DredgerGameTests.player(h, c, "pica1", 0, -1.1, 0);
        ItemStack pike = new ItemStack(ModItems.REBAR_PIKE.get());
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, pike);
        p.getAttributes().addTransientAttributeModifiers(pike.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND));
        h.assertTrue(near(p.getEntityReach(), 4.5) && near(p.getAttributeValue(Attributes.ATTACK_DAMAGE), 8) && near(p.getAttributeValue(Attributes.ATTACK_SPEED), 1.25),
                "Alcance 4,5, daño 8 y 1,25 golpes/s: " + p.getEntityReach());
        // golpe flojo (el jugador de prueba no recupera el ataque): daña algo y no empuja de más
        Mob far = target(level, p.position().add(0, 0, 3.5), 0);
        p.attack(far);
        double weak = far.getDeltaMovement().z;
        p.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1000);                    // ataque siempre recuperado
        far.setDeltaMovement(0, 0, 0);
        far.invulnerableTime = 0;
        float before = far.getHealth();
        p.attack(far);
        double strong = far.getDeltaMovement().z;
        h.assertTrue(near(before - far.getHealth(), 8) && strong > weak + .3 && strong > .7, "De lejos: 8 de daño y empuja: " + (before - far.getHealth()) + ", " + weak + " -> " + strong);
        Mob near = target(level, p.position().add(0, 0, 1), 0);
        before = near.getHealth();
        p.attack(near);
        h.assertTrue(near(before - near.getHealth(), 4) && near.getDeltaMovement().z < .5, "De cerca: la mitad y sin empujón: " + (before - near.getHealth()) + ", " + near.getDeltaMovement().z);
        h.assertTrue(pike.getDamageValue() == 3, "Se gasta 1 por golpe: " + pike.getDamageValue());
        p.getInventory().clearContent();
        p.discard();
        DredgerGameTests.clear(h, c, far, near);
        h.succeed();
    }

    /** Escudo Hidráulico: para de frente, guarda el golpe y lo devuelve al soltar; por la espalda no cubre y con armas de fuego no se levanta. */
    @GameTest(template = "empty", batch = "escudo_1")
    public static void hydraulicShieldReturnsHits(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = DredgerGameTests.tank(h, false);
        floor(level, c);
        var p = DredgerGameTests.player(h, c, "escudo1", 0, -1.1, 0);                  // mira a +Z
        p.setYRot(0);
        p.setXRot(0);
        p.setYHeadRot(0);
        ItemStack shield = new ItemStack(ModItems.HYDRAULIC_SHIELD.get());
        var off = net.minecraft.world.InteractionHand.OFF_HAND;
        p.setItemInHand(off, shield);
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, new ItemStack(ModItems.REVOLVER.get()));
        h.assertFalse(shield.use(level, p, off).getResult().consumesAction(), "Con un arma de fuego no se levanta");
        p.getInventory().setItem(0, new ItemStack(ModItems.SCRAP_MACHETE.get()));
        h.assertTrue(shield.use(level, p, off).getResult().consumesAction() && p.isUsingItem(), "Con el machete, sí");
        try {                                                                          // el jugador de prueba no corre ticks: ya lleva 10 cubriéndose
            var f = LivingEntity.class.getDeclaredField("useItemRemaining");
            f.setAccessible(true);
            f.setInt(p, f.getInt(p) - 10);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        Mob front = target(level, p.position().add(0, 0, 2.5), 0), side = target(level, p.position().add(1.5, 0, 2.5), 0), back = target(level, p.position().add(0, 0, -2), 0);
        var villager = EntityType.VILLAGER.create(level);
        villager.setNoAi(true);
        villager.moveTo(p.getX() - 1.5, p.getY(), p.getZ() + 2.5, 0, 0);
        level.addFreshEntity(villager);
        var type = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                .getHolderOrThrow(com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem.DAMAGE);      // se puede parar y no cambia con la dificultad
        var blow = new net.minecraft.world.damagesource.DamageSource(type, front);
        float life = p.getHealth();
        p.hurt(blow, 12);
        p.hurt(blow, 8);
        float pressure = com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem.pressure(p.getOffhandItem());
        h.assertTrue(p.getHealth() == life && near(pressure, 20), "De frente para y guarda 20: vida " + life + " -> " + p.getHealth() + ", presión " + pressure);
        p.hurt(new net.minecraft.world.damagesource.DamageSource(type, back), 4);
        h.assertTrue(p.getHealth() < life && near(com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem.pressure(p.getOffhandItem()), 20), "Por la espalda no cubre: " + p.getHealth());
        p.releaseUsingItem();
        h.assertTrue(near(1000 - front.getHealth(), 24) && near(1000 - side.getHealth(), 24), "Devuelve 20 + 4 a los de delante: " + front.getHealth() + ", " + side.getHealth());
        h.assertTrue(front.getDeltaMovement().z > .8, "Los lanza: " + front.getDeltaMovement().z);
        h.assertTrue(back.getHealth() == 1000 && villager.getHealth() == villager.getMaxHealth(), "Ni al de atrás ni al aldeano");
        h.assertTrue(com.bryanamaya.tecnocinetico.item.weapon.HydraulicShieldItem.pressure(p.getOffhandItem()) == 0
                && p.getCooldowns().isOnCooldown(shield.getItem()) && shield.getDamageValue() > 0, "Gasta la presión, se enfría y se desgasta: " + shield.getDamageValue());
        p.setItemInHand(off, ItemStack.EMPTY);
        p.getInventory().clearContent();
        p.discard();
        DredgerGameTests.clear(h, c, front, side, back, villager);
        h.succeed();
    }
}
