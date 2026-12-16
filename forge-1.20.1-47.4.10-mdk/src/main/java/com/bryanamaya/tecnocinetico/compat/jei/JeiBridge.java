package com.bryanamaya.tecnocinetico.compat.jei;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;

/** Puente a JEI para el resto del mod (cliente): solo se llama si JEI está cargado (ModList), así no se cargan sus clases sin él. */
public final class JeiBridge {

    static IJeiRuntime runtime;

    private JeiBridge() {}

    /** Abre en JEI las recetas que producen ese objeto. */
    public static void showRecipes(ItemStack stack) {
        if (runtime != null && !stack.isEmpty()) {
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
            runtime.getRecipesGui().show(focus);
        }
    }

    /**
     * Páginas de información de la guía: para cada paso con objetos del mod ("jei" en guide/steps.json, lo genera
     * tools/guide_gen.py), "Dónde" y "Para qué sirve" del paso, igual que en la terminal de objetivos.
     */
    static void addGuideInfo(IRecipeRegistration registration) {
        var res = Minecraft.getInstance().getResourceManager()
                .getResource(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "guide/steps.json"));
        if (res.isEmpty()) {
            return;
        }
        try (var reader = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
            for (JsonElement stage : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("stages")) {
                for (JsonElement e : stage.getAsJsonObject().getAsJsonArray("steps")) {
                    var step = e.getAsJsonObject();
                    if (!step.has("jei")) {
                        continue;
                    }
                    List<ItemStack> stacks = new ArrayList<>();
                    for (JsonElement id : step.getAsJsonArray("jei")) {
                        var item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(id.getAsString()));
                        if (item != Items.AIR) {
                            stacks.add(new ItemStack(item));
                        }
                    }
                    if (stacks.isEmpty()) {
                        continue;
                    }
                    String key = "guide.tecnocinetico." + step.get("id").getAsString();
                    registration.addIngredientInfo(stacks, VanillaTypes.ITEM_STACK,
                            Component.translatable("guide.tecnocinetico.jei_where", Component.translatable(key + ".where")),
                            Component.literal(""),
                            Component.translatable("guide.tecnocinetico.jei_use", Component.translatable(key + ".use")));
                }
            }
        } catch (Exception ex) {
            Tecnocinetico.LOGGER.warn("No se pudo leer la guía para JEI", ex);
        }
    }
}
