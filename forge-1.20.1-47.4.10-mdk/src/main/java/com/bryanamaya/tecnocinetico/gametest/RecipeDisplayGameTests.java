package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.SpecialRecipeDisplays;
import com.bryanamaya.tecnocinetico.machine.MachineRecipes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Lo que JEI enseña de las recetas especiales se puede fabricar de verdad y da ese resultado. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipeDisplayGameTests {

    @GameTest(template = "empty")
    public static void specialRecipesShownAreCraftable(GameTestHelper h) {
        var level = h.getLevel();
        var all = SpecialRecipeDisplays.all();
        h.assertTrue(all.size() >= 20, "Faltan recetas especiales: solo " + all.size());
        for (var d : all) {
            h.assertTrue(!d.output().isEmpty(), "Sin resultado: " + d.id());
            var grid = SpecialRecipeDisplays.grid(d.inputs());
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
            h.assertTrue(recipe.isPresent(), "La mesa no acepta: " + d.id());
            h.assertTrue(ItemStack.isSameItemSameTags(recipe.get().assemble(grid, level.registryAccess()), d.output()),
                    "La mesa da otra cosa: " + d.id());
        }
        h.succeed();
    }

    /** Cada receta del Ensamblador Industrial da algo con los ingredientes que se enseñan (también los acopladores del caza). */
    @GameTest(template = "empty")
    public static void assemblyShownIsCraftable(GameTestHelper h) {
        for (var a : MachineRecipes.ASSEMBLY) {
            h.assertTrue(!a.result(MachineRecipes.shownInputs(a)).isEmpty(), "Sin resultado: " + a.out().get());
        }
        h.succeed();
    }
}
