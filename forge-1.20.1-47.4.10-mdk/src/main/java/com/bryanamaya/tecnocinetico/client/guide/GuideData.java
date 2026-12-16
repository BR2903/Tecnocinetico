package com.bryanamaya.tecnocinetico.client.guide;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Contenido de la terminal de objetivos: etapas y pasos, leídos de {@code assets/tecnocinetico/guide/steps.json}
 * (lo genera {@code tools/guide_gen.py}, junto con los logros y los textos). Cada paso es un logro del árbol
 * "Tecnocinético"; su progreso se lee de los logros que el servidor manda al cliente.
 * Textos: {@code guide.tecnocinetico.stage.<etapa>} (+ {@code .desc}) y, por paso, el título y la descripción del logro
 * más {@code guide.tecnocinetico.<paso>.where} / {@code .use}.
 */
public final class GuideData {

    public record Step(ResourceLocation advancement, String key, ItemStack icon, boolean recipe) {}

    public record Stage(String id, ItemStack icon, List<Step> steps) {}

    private static List<Stage> stages;

    private GuideData() {}

    public static List<Stage> stages() {
        if (stages == null) {
            stages = load();
        }
        return stages;
    }

    /** Se vuelve a leer al recargar recursos (F3+T). */
    public static void invalidate() {
        stages = null;
    }

    private static List<Stage> load() {
        List<Stage> out = new ArrayList<>();
        var res = Minecraft.getInstance().getResourceManager()
                .getResource(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "guide/steps.json"));
        if (res.isEmpty()) {
            return out;
        }
        try (var reader = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (JsonElement s : root.getAsJsonArray("stages")) {
                JsonObject stage = s.getAsJsonObject();
                List<Step> steps = new ArrayList<>();
                for (JsonElement p : stage.getAsJsonArray("steps")) {
                    JsonObject step = p.getAsJsonObject();
                    String id = step.get("id").getAsString();
                    steps.add(new Step(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "guide/" + id),
                            id, icon(step.get("icon").getAsString()), step.has("recipe") && step.get("recipe").getAsBoolean()));
                }
                out.add(new Stage(stage.get("id").getAsString(), icon(stage.get("icon").getAsString()), List.copyOf(steps)));
            }
        } catch (Exception e) {
            Tecnocinetico.LOGGER.warn("No se pudo leer la guía de objetivos", e);
        }
        return List.copyOf(out);
    }

    private static ItemStack icon(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(id));
        return new ItemStack(item == Items.AIR ? Items.BARRIER : item);
    }

    // ------------------------------------------------------------------ progreso (logros del cliente)

    /** 1 = hecho; 0..1 = a medias (criterios); -1 = aún no visible (el servidor no lo ha mandado: lejos de lo logrado). */
    public static float progress(Step step) {
        var conn = Minecraft.getInstance().getConnection();
        if (conn == null) {
            return -1;
        }
        var adv = conn.getAdvancements();
        Advancement a = adv.getAdvancements().get(step.advancement());
        if (a == null) {
            return -1;
        }
        AdvancementProgress p = adv.progress.get(a);
        if (p == null) {
            return 0;
        }
        return p.isDone() ? 1 : Math.max(0, p.getPercent());
    }

    @Nullable
    public static String counter(Step step) {
        var conn = Minecraft.getInstance().getConnection();
        if (conn == null) {
            return null;
        }
        var adv = conn.getAdvancements();
        Advancement a = adv.getAdvancements().get(step.advancement());
        AdvancementProgress p = a == null ? null : adv.progress.get(a);
        return p == null || a.getCriteria().size() <= 1 ? null : p.getProgressText();
    }

    public static float stageProgress(Stage stage) {
        if (stage.steps().isEmpty()) {
            return 0;
        }
        int done = 0;
        for (Step s : stage.steps()) {
            if (progress(s) >= 1) {
                done++;
            }
        }
        return done / (float) stage.steps().size();
    }

    /** Primera etapa con pasos sin hacer (la actual). */
    public static int currentStage() {
        List<Stage> all = stages();
        for (int i = 0; i < all.size(); i++) {
            if (stageProgress(all.get(i)) < 1) {
                return i;
            }
        }
        return Math.max(0, all.size() - 1);
    }

    /** Primer paso sin hacer de una etapa (el siguiente objetivo), o -1 si está completa. */
    public static int nextStep(Stage stage) {
        for (int i = 0; i < stage.steps().size(); i++) {
            if (progress(stage.steps().get(i)) < 1) {
                return i;
            }
        }
        return -1;
    }
}
