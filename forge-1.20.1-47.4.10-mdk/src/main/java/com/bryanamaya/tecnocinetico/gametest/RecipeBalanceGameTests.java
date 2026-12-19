package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.entity.PressRecipes;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Recetas de la revisión de progresión: lo que faltaba (resistencia, reciclaje del mundo) y los ajustes. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipeBalanceGameTests {

    private static void expect(GameTestHelper h, String id, Item result, int count) {
        var level = h.getLevel();
        var recipe = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
        h.assertTrue(recipe.isPresent(), "Falta la receta " + id);
        var out = recipe.get().getResultItem(level.registryAccess());
        h.assertTrue(out.is(result) && out.getCount() == count, "La receta " + id + " da " + out);
    }

    @GameTest(template = "empty")
    public static void progressionRecipes(GameTestHelper h) {
        expect(h, "resistor_330_ohm", ModItems.RESISTOR_330_OHM.get(), 4);                 // el Cargador de Celdas ya se puede hacer
        expect(h, "sticks_from_utility_pole", Items.STICK, 3);
        expect(h, "sticks_from_utility_crossarm", Items.STICK, 2);
        expect(h, "smelting_iron_nugget_from_scrap_pile", Items.IRON_NUGGET, 1);
        expect(h, "blasting_iron_nugget_from_street_lamp_pole", Items.IRON_NUGGET, 1);
        expect(h, "copper_from_power_cable", Items.COPPER_INGOT, 1);
        expect(h, "gravel_from_rubble", Items.GRAVEL, 1);
        expect(h, "rifle_round", ModItems.RIFLE_ROUND.get(), 1);
        var rifle = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "rifle_round")).orElseThrow();
        h.assertTrue(rifle.getIngredients().stream().noneMatch(i -> i.test(new net.minecraft.world.item.ItemStack(ModItems.CINETRITE_SHARD.get()))),
                "La bala de rifle aún pide cinetrita");
        boolean coupler = PressRecipes.all().stream().anyMatch(r -> r.output().is(ModItems.CRUDE_KINETIC_COUPLER.get()) && r.output().getCount() == 2);
        h.assertTrue(coupler, "El Acoplador no sale de 2 en 2");
        h.succeed();
    }

    /**
     * Armas de fuego sin cinetrita (decisión del usuario 2026-12-18): ni cinetrita ni piezas que la llevan
     * (acoplador, transductor, servo, mecanismo de precisión), ni Procesador del Núcleo; y la munición de Create carga.
     */
    @GameTest(template = "empty")
    public static void firearmsHaveNoCinetrite(GameTestHelper h) {
        var level = h.getLevel();
        var banned = java.util.List.of(ModItems.CINETRITE_INGOT.get(), ModItems.CINETRITE_SHARD.get(), ModItems.CRUDE_KINETIC_COUPLER.get(),
                ModItems.PIEZO_TRANSDUCER.get(), ModItems.KINETIC_SERVO.get(), ModItems.PRECISION_MECHANISM.get(), ModItems.CORE_PROCESSOR.get(),
                ModItems.BALLISTIC_FABRIC.get());
        var guns = java.util.List.of(ModItems.KINETIC_PISTOL.get(), ModItems.REVOLVER.get(), ModItems.PIPE_SHOTGUN.get(), ModItems.BOLT_RIFLE.get(),
                ModItems.PUMP_SHOTGUN.get(), ModItems.SEMI_RIFLE.get(), ModItems.KINETIC_SMG.get(), ModItems.LIGHT_MACHINE_GUN.get(),
                ModItems.KINETIC_SNIPER.get(), ModItems.FLAMETHROWER.get(), ModItems.ASSAULT_RIFLE.get(), ModItems.MINIGUN.get(),
                ModItems.GRENADE_LAUNCHER.get(), ModItems.ROCKET_LAUNCHER.get(), ModItems.FIRING_MECHANISM.get(), ModItems.GUN_BARREL.get(),
                ModItems.REINFORCED_BARREL.get());
        int found = 0;
        for (var r : level.getRecipeManager().getRecipes()) {
            var out = r.getResultItem(level.registryAccess());
            if (guns.stream().noneMatch(out::is)) {
                continue;
            }
            found++;
            for (var ing : r.getIngredients()) {
                for (Item b : banned) {
                    h.assertTrue(!ing.test(new net.minecraft.world.item.ItemStack(b)), "La receta " + r.getId() + " pide " + b);
                }
            }
        }
        for (var r : com.bryanamaya.tecnocinetico.block.entity.AssemblerRecipes.all()) {
            if (guns.stream().anyMatch(r.output()::is)) {
                found++;
                for (var in : r.inputs()) {
                    h.assertTrue(banned.stream().noneMatch(in::is), "El Ensamblador pide " + in + " para " + r.output());
                }
            }
        }
        h.assertTrue(found >= guns.size(), "Faltan recetas de armas: " + found);
        // munición industrial de Create (el mod Create está en el entorno de pruebas)
        for (String id : new String[]{"create/standard_round", "create/kinetic_round", "create/rifle_round", "create/kinetic_rifle_round",
                "create/shotgun_shell", "create/kinetic_shotgun_shell", "create/gunpowder_mixing", "create/sulfur_from_coal_milling"}) {
            var r = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
            h.assertTrue(r.isPresent(), "No cargó la receta de Create " + id);
            String type = String.valueOf(net.minecraftforge.registries.ForgeRegistries.RECIPE_TYPES.getKey(r.get().getType()));
            h.assertTrue(type.startsWith("create:"), id + " no es de Create: " + type);
        }
        var round = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "create/standard_round")).orElseThrow();
        var out = round.getResultItem(level.registryAccess());
        h.assertTrue(out.is(ModItems.STANDARD_ROUND.get()) && out.getCount() == 3, "El montaje de Create da " + out);
        h.succeed();
    }
}
