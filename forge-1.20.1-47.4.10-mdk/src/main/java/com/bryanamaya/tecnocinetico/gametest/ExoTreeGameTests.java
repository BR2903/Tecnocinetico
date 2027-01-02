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

    private static ItemStack frame() {
        return ((ExoFrameItem) ModItems.EXO_FRAME_MELEE_MK1.get()).full();
    }

    private static TacticalGear wear(ServerPlayer p, ExoTree.Node... nodes) {
        TacticalGear g = TacticalGear.of(p).orElseThrow();
        ItemStack f = frame();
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
}
