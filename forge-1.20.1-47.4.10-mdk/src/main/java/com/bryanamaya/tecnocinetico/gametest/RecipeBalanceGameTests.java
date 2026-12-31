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

    /** La Lona Remendada sirve igual que el cuero: en la mesa (también mezclada), en la Prensa y para la armadura de cuero. */
    @GameTest(template = "empty")
    public static void canvasWorksAsLeather(GameTestHelper helper) {
        var canvas = new net.minecraft.world.item.ItemStack(ModItems.PATCHED_CANVAS.get());
        var leather = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER);
        var scrap = new net.minecraft.world.item.ItemStack(ModItems.SCRAP_METAL.get());
        var air = net.minecraft.world.item.ItemStack.EMPTY;
        for (var second : java.util.List.of(canvas, leather)) {
            helper.assertTrue(craft(helper, scrap, second, scrap, scrap, air, scrap, canvas, air, second).is(ModItems.SCRAP_LEGGINGS.get()), "Las perneras de chatarra no aceptan lona con " + second);
            var inv = new net.minecraftforge.items.ItemStackHandler(3);
            inv.setStackInSlot(0, second.copy());
            inv.setStackInSlot(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STRING));
            inv.setStackInSlot(2, new net.minecraft.world.item.ItemStack(ModItems.CINETRITE_SHARD.get()));
            helper.assertTrue(PressRecipes.isIngredient(second, true) && PressRecipes.findResult(inv, 3, true).is(ModItems.BALLISTIC_FABRIC.get()), "La Prensa no hace Tela Balística con " + second);
        }
        var two = craft(helper, leather, air, air, air, air, air, air, air, air);
        helper.assertTrue(two.is(ModItems.PATCHED_CANVAS.get()) && two.getCount() == 2, "1 cuero no da 2 lonas: " + two);
        helper.assertTrue(craft(helper, canvas, air, canvas, canvas, air, canvas, air, air, air).is(net.minecraft.world.item.Items.LEATHER_BOOTS), "Las botas de cuero no se cosen con lona");
        // botín: con muchas tiradas sale lona de cada uno
        var level = helper.getLevel();
        for (String id : java.util.List.of("corrupted", "corrupted_gunner", "corrupted_drowned", "bandit", "bandit_chief")) {
            var table = level.getServer().getLootData().getLootTable(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.bryanamaya.tecnocinetico.Tecnocinetico.MOD_ID, "entities/" + id));
            var pig = net.minecraft.world.entity.EntityType.PIG.create(level);
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, pig)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absolutePos(net.minecraft.core.BlockPos.ZERO).getCenter())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
            int n = 0;
            for (int i = 0; i < 400; i++) {
                for (var s : table.getRandomItems(params)) {
                    if (s.is(ModItems.PATCHED_CANVAS.get())) n += s.getCount();
                }
            }
            double each = n / 400.0, want = id.equals("bandit") ? 0.9 : id.equals("bandit_chief") ? 4.0 : 0.35;
            helper.assertTrue(Math.abs(each - want) < 0.25 * Math.max(1, want / 2), id + " suelta " + each + " lonas de media (se esperaban " + want + ")");
        }
        helper.succeed();
    }

    /** La cinetrita es un cristal: en bruto se talla (Cortapiedras) y no se funde; el polvo sí. */
    @GameTest(template = "empty")
    public static void cinetriteIsCutNotSmelted(GameTestHelper h) {
        var level = h.getLevel();
        var recipes = level.getRecipeManager();
        var raw = new net.minecraft.world.SimpleContainer(new net.minecraft.world.item.ItemStack(ModItems.RAW_CINETRITE.get()));
        var dust = new net.minecraft.world.SimpleContainer(new net.minecraft.world.item.ItemStack(ModItems.CINETRITE_DUST.get()));
        h.assertTrue(recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, raw, level).isEmpty()
                && recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.BLASTING, raw, level).isEmpty(), "La cinetrita en bruto se sigue fundiendo");
        h.assertTrue(recipes.getRecipesFor(net.minecraft.world.item.crafting.RecipeType.STONECUTTING, raw, level).stream()
                .anyMatch(r -> r.getResultItem(level.registryAccess()).is(ModItems.CINETRITE_INGOT.get())), "El Cortapiedras no talla la cinetrita");
        h.assertTrue(recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, dust, level).isPresent(), "El polvo ya no se cuece");
        h.assertTrue(!net.minecraftforge.fml.ModList.get().isLoaded("create")
                || recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tecnocinetico", "create/polishing_cinetrite")).isPresent(), "Falta la receta de la lija de Create");
        h.succeed();
    }

    private static net.minecraft.world.item.ItemStack craft(GameTestHelper helper, net.minecraft.world.item.ItemStack... grid) {
        var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
            @Override
            public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                return true;
            }
        };
        var inv = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < 9; i++) {
            inv.setItem(i, grid[i].copy());
        }
        var level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, inv, level)
                .map(r -> r.assemble(inv, level.registryAccess())).orElse(net.minecraft.world.item.ItemStack.EMPTY);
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
        var lab = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "chemical_lab")).orElseThrow();
        h.assertTrue(lab.getIngredients().stream().noneMatch(i -> i.test(new net.minecraft.world.item.ItemStack(Items.BREWING_STAND))),
                "El Laboratorio Químico es del Overworld: no puede pedir un soporte para pociones (vara de blaze)");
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
                ModItems.REINFORCED_BARREL.get(), ModItems.HARPOON_GUN.get(), ModItems.GRAVITY_SHOTGUN.get());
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
                "create/shotgun_shell", "create/kinetic_shotgun_shell", "create/gunpowder_mixing"}) {
            var r = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, id));
            h.assertTrue(r.isPresent(), "No cargó la receta de Create " + id);
            String type = String.valueOf(net.minecraftforge.registries.ForgeRegistries.RECIPE_TYPES.getKey(r.get().getType()));
            h.assertTrue(type.startsWith("create:"), id + " no es de Create: " + type);
        }
        // moler carbón: una sola receta (Create trae la suya, con tinte negro, y ganaba) y da azufre
        var milling = level.getRecipeManager().getRecipes().stream()
                .filter(r -> "create:milling".equals(String.valueOf(net.minecraftforge.registries.ForgeRegistries.RECIPE_TYPES.getKey(r.getType()))))
                .filter(r -> r.getIngredients().stream().anyMatch(i -> i.test(new net.minecraft.world.item.ItemStack(Items.COAL)))).toList();
        h.assertTrue(milling.size() == 1 && milling.get(0).getResultItem(level.registryAccess()).is(ModItems.SULFUR_DUST.get()),
                "Moler carbón no da azufre: " + milling.stream().map(r -> r.getId() + " -> " + r.getResultItem(level.registryAccess())).toList());
        var round = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "create/standard_round")).orElseThrow();
        var out = round.getResultItem(level.registryAccess());
        h.assertTrue(out.is(ModItems.STANDARD_ROUND.get()) && out.getCount() == 3, "El montaje de Create da " + out);
        h.succeed();
    }

    /** Las armas de tier 3 del Ensamblador van después del Nether: titanio (o piroxita, la Lanza Térmica). Y caben en sus 6 huecos. */
    @GameTest(template = "empty")
    public static void tier3WeaponsNeedNetherMetal(GameTestHelper h) {
        var guns = com.bryanamaya.tecnocinetico.item.weapon.WeaponTiers.of(3);
        int seen = 0;
        for (var r : com.bryanamaya.tecnocinetico.block.entity.AssemblerRecipes.all()) {
            h.assertTrue(r.inputs().size() <= com.bryanamaya.tecnocinetico.block.entity.WeaponAssemblerBlockEntity.INPUT_SLOTS, "No cabe en el Ensamblador: " + r.output());
            if (guns.contains(r.output().getItem())) {
                seen++;
                h.assertTrue(r.inputs().stream().anyMatch(i -> i.is(ModItems.TITANIUM_INGOT.get()) || i.is(ModItems.PIROXITE_INGOT.get())),
                        "Arma de tier 3 sin metal del Nether: " + r.output());
            }
        }
        h.assertTrue(seen >= 9, "Faltan recetas de tier 3: " + seen);
        h.succeed();
    }
}
