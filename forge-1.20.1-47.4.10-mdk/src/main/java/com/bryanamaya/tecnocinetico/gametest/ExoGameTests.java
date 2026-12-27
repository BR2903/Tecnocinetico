package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.ExoClass;
import com.bryanamaya.tecnocinetico.gear.ExoEvents;
import com.bryanamaya.tecnocinetico.gear.ExoFrameItem;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Exoesqueleto: el marco abre bolsillos y puertos, batería común, Servos de Fuerza y el regalo de la migración. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExoGameTests {

    /** Pone un marco Mk I cargado (las pruebas de gadgets lo necesitan: sin marco los puertos están cerrados). */
    public static TacticalGear framed(TacticalGear g) {
        if (g.get(TacticalGear.FRAME).isEmpty()) {
            g.items().setStackInSlot(TacticalGear.FRAME, frame());
        }
        return g;
    }

    private static ItemStack frame() {
        return ((ExoFrameItem) ModItems.EXO_FRAME_MK1.get()).full();
    }

    @GameTest(template = "empty")
    public static void frameOpensSlots(GameTestHelper h) {
        TacticalGear g = new TacticalGear();
        var items = g.items();
        ItemStack rounds = new ItemStack(ModItems.KINETIC_ROUND.get(), 4);
        h.assertTrue(items.insertItem(3, rounds.copy(), true).isEmpty(), "Sin marco, el bolsillo 4 (cinturón básico) debería estar abierto");
        h.assertTrue(items.insertItem(4, rounds.copy(), true).getCount() == 4, "Sin marco, el bolsillo 5 debería estar cerrado");
        h.assertTrue(items.insertItem(TacticalGear.BACK, new ItemStack(ModItems.JETPACK.get()), true).getCount() == 1, "Sin marco no hay puertos");
        items.setStackInSlot(TacticalGear.BACK, new ItemStack(ModItems.JETPACK.get()));                 // ya estaba puesto
        h.assertTrue(g.active(TacticalGear.BACK).isEmpty(), "Un puerto cerrado no debe funcionar");
        h.assertTrue(items.insertItem(TacticalGear.FRAME, frame(), false).isEmpty(), "El marco no entra en su hueco");
        h.assertTrue(g.tier() == 1 && !g.active(TacticalGear.BACK).isEmpty(), "Con el Mk I los puertos se abren");
        h.assertTrue(items.insertItem(7, rounds.copy(), true).isEmpty() && items.insertItem(8, rounds.copy(), true).getCount() == 4,
                "El Mk I abre 8 bolsillos de munición, no 9");
        h.assertTrue(!items.extractItem(TacticalGear.FRAME, 1, false).isEmpty() && g.tier() == 0, "El marco se puede quitar");
        h.assertTrue(!items.extractItem(TacticalGear.BACK, 1, false).isEmpty(), "Lo que hay en un hueco cerrado se puede sacar");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void preExoGearGetsFrame(GameTestHelper h) {
        var old = new net.minecraftforge.items.ItemStackHandler(31);
        old.setStackInSlot(TacticalGear.BACK, new ItemStack(ModItems.JETPACK.get()));
        old.setStackInSlot(12, new ItemStack(ModItems.KINETIC_ROUND.get(), 9));
        TacticalGear g = new TacticalGear();
        g.load(old.serializeNBT());
        h.assertTrue(g.items().getSlots() == TacticalGear.SIZE && g.tier() == 1 && g.energy() > 0
                && g.get(TacticalGear.BACK).is(ModItems.JETPACK.get()) && g.get(12).getCount() == 9, "La migración debería regalar un Mk I sin perder nada");
        TacticalGear fresh = new TacticalGear();
        fresh.load(new net.minecraftforge.items.ItemStackHandler(31).serializeNBT());
        h.assertTrue(fresh.tier() == 0, "Un equipo vacío no recibe marco");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void servosAndBattery(GameTestHelper h) {
        var p = h.makeMockPlayer();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        TacticalGear g = TacticalGear.of(p).orElseThrow();
        var stone = Blocks.STONE.defaultBlockState();
        h.assertFalse(ExoEvents.servosHelp(p, stone), "Sin marco ni servos no hay ayuda");
        ItemStack f = frame();
        g.items().setStackInSlot(TacticalGear.FRAME, f);
        g.items().setStackInSlot(TacticalGear.ARMS, new ItemStack(ModItems.POWER_SERVOS.get()));
        h.assertTrue(ExoEvents.servosHelp(p, stone), "Los servos deberían ayudar a picar piedra con un pico");
        h.assertFalse(ExoEvents.servosHelp(p, Blocks.OAK_LOG.defaultBlockState()), "Un pico no tala: sin ayuda");
        int before = g.energy();
        h.assertTrue(g.drain(ExoEvents.SERVO_FE) && g.energy() == before - 9, "La batería del marco no se gasta (el Ingeniero Mk I ahorra un 10 %)");
        ExoFrameItem.setEnergy(g.get(TacticalGear.FRAME), 5);
        h.assertFalse(ExoEvents.servosHelp(p, stone), "Sin batería los servos no ayudan");
        // se carga como cualquier batería FE (el Cargador lo usa)
        int got = g.get(TacticalGear.FRAME).getCapability(ForgeCapabilities.ENERGY).map(e -> e.receiveEnergy(1000, false)).orElse(0);
        h.assertTrue(got == 1000 && g.energy() == 1005, "El marco no recibe energía");
        g.items().setStackInSlot(TacticalGear.FRAME, ItemStack.EMPTY);
        g.items().setStackInSlot(TacticalGear.ARMS, ItemStack.EMPTY);
        h.succeed();
    }

    /** Clases del exoesqueleto: bonos según el marco, solo con batería; la armadura se queda sin batería. */
    @GameTest(template = "empty")
    public static void classBonuses(GameTestHelper h) {
        var p = h.makeMockPlayer();
        TacticalGear g = TacticalGear.of(p).orElseThrow();
        h.assertTrue(ExoClass.reloadFactor(p) == 1.0F, "Sin marco no hay bonos");
        g.items().setStackInSlot(TacticalGear.FRAME, ((ExoFrameItem) ModItems.EXO_FRAME_SHOOTER_MK1.get()).full());
        h.assertTrue(ExoClass.reloadFactor(p) < 1.0F && ExoClass.recoilFactor(p) < 1.0F && ExoClass.heavyFactor(p) < 1.0F,
                "El Tirador debería recargar antes y tener menos retroceso");
        h.assertTrue(ExoClass.MELEE.tier(p) == 0 && ExoClass.ENGINEER.tier(p) == 0, "El Tirador no da bonos de otras clases");
        g.items().setStackInSlot(TacticalGear.FRAME, ((ExoFrameItem) ModItems.EXO_FRAME_EXPLORER_MK1.get()).full());
        h.assertTrue(ExoClass.EXPLORER.tier(p) == 1 && ExoClass.reloadFactor(p) == 1.0F, "El Explorador da sus bonos y no los del Tirador");
        double armor0 = p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        g.items().setStackInSlot(TacticalGear.FRAME, ((ExoFrameItem) ModItems.EXO_FRAME_MELEE_MK1.get()).full());
        ExoFrameItem.setEnergy(g.get(TacticalGear.FRAME), 0);
        h.assertTrue(ExoClass.MELEE.tier(p) == 0 && ExoClass.MELEE.wornTier(p) == 1, "Sin batería no hay bonos, pero el marco sigue puesto");
        com.bryanamaya.tecnocinetico.gear.ExoClassEvents.apply(p);
        double armor = p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        h.assertTrue(armor >= armor0 + 2, "El Combatiente debería dar 2 de armadura aunque no tenga batería (" + armor0 + " -> " + armor + ")");
        g.items().setStackInSlot(TacticalGear.FRAME, ItemStack.EMPTY);
        com.bryanamaya.tecnocinetico.gear.ExoClassEvents.apply(p);
        h.assertTrue(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) == armor0, "Al quitar el marco se va la armadura");
        h.succeed();
    }

    /** Puertos de clase: se abren por tier y solo admiten módulos de la clase del marco, sin repetir. */
    @GameTest(template = "empty")
    public static void classPorts(GameTestHelper h) {
        var p = h.makeMockPlayer();
        TacticalGear g = TacticalGear.of(p).orElseThrow();
        var items = g.items();
        items.setStackInSlot(TacticalGear.FRAME, ((ExoFrameItem) ModItems.EXO_FRAME_SHOOTER_MK1.get()).full());
        // lo que ven los demás: se avisa al ponerse el marco y al agotarse la batería, no con cada gasto
        ItemStack worn = items.getStackInSlot(TacticalGear.FRAME);
        h.assertTrue(g.takeWornChanged() && !g.takeWornChanged(), "Ponerse un marco debería avisar una sola vez a los demás");
        ExoFrameItem.setEnergy(worn, 500);
        h.assertTrue(!g.takeWornChanged() && ExoFrameItem.energy(ExoFrameItem.look(worn)) == 1, "Gastar batería no debería avisar");
        ExoFrameItem.setEnergy(worn, 0);
        h.assertTrue(g.takeWornChanged() && ExoFrameItem.energy(ExoFrameItem.look(worn)) == 0, "Quedarse sin batería debería avisar");
        items.setStackInSlot(TacticalGear.FRAME, ((ExoFrameItem) ModItems.EXO_FRAME_SHOOTER_MK1.get()).full());
        h.assertTrue(items.insertItem(TacticalGear.ARMS, new ItemStack(ModItems.POWER_SERVOS.get()), true).getCount() == 1,
                "Un módulo de Ingeniero no debería entrar en un marco de Tirador");
        h.assertTrue(items.insertItem(TacticalGear.ARMS, new ItemStack(ModItems.STABILIZER_ARMS.get()), false).isEmpty(),
                "Un módulo de Tirador debería entrar en el primer puerto");
        h.assertTrue(items.insertItem(TacticalGear.CLASS_2, new ItemStack(ModItems.FIRE_COMPUTER.get()), true).getCount() == 1,
                "El segundo puerto debería estar cerrado con el Mk I");
        h.assertTrue(g.hasModule(p, ModItems.STABILIZER_ARMS.get()) && ExoClass.recoilFactor(p) < 0.9F * 0.75F,
                "Los Brazos Estabilizadores deberían bajar más el retroceso");
        items.setStackInSlot(TacticalGear.FRAME, ((ExoFrameItem) ModItems.EXO_FRAME_SHOOTER_MK3.get()).full());
        h.assertTrue(items.insertItem(TacticalGear.CLASS_2, new ItemStack(ModItems.STABILIZER_ARMS.get()), true).getCount() == 1,
                "No se puede repetir un módulo");
        h.assertTrue(items.insertItem(TacticalGear.CLASS_3, new ItemStack(ModItems.FIRE_COMPUTER.get()), false).isEmpty(),
                "El Mk III abre el tercer puerto");
        ExoFrameItem.setEnergy(g.get(TacticalGear.FRAME), 0);
        h.assertFalse(g.hasModule(p, ModItems.FIRE_COMPUTER.get()), "Sin batería los módulos no funcionan");
        h.assertTrue(g.charge(100) == 100 && g.energy() == 100, "La Dinamo debería poder cargar el marco");
        for (int port : TacticalGear.CLASS_PORTS) {
            items.setStackInSlot(port, ItemStack.EMPTY);
        }
        items.setStackInSlot(TacticalGear.FRAME, ItemStack.EMPTY);
        h.succeed();
    }
}
