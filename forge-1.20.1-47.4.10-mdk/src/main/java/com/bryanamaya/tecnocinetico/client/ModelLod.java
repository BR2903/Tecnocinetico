package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Detalle por distancia de los modelos grandes (40 cubos o más: los del mod y los remodelados de Nether/End).
 * Antes de dibujar un mob calcula cuántos píxeles mide en pantalla una unidad de su modelo (distancia a la cámara,
 * escala del renderizador y campo de visión, así que con mira telescópica no se pierde nada) y deja de dibujar los
 * cubos cuyo lado medio (el ancho de una tira, un tornillo o un cable) se quedaría por debajo de {@link #PIXELS}
 * píxeles. Nunca quita cubos de más de 3 unidades de lado medio. Al terminar el mob, los restaura.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class ModelLod {

    private static final float PIXELS = 2.0F;
    private static final float[] LEVELS = {0.5F, 0.75F, 1.0F, 1.5F, 2.0F, 3.0F};      // cortes (lado medio, unidades de modelo)
    private static final int MIN_CUBES = 40;
    private static final Map<Model, Part[]> MODELS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<ModelPart, List<ModelPart.Cube>> FULL = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Part[] NONE = new Part[0];
    private static Method scaleMethod;
    private static boolean scaleFailed;
    private static float fov = 70.0F;
    /** Se apaga solo para comparar en /medirfps <s> sin_detalle_distancia. */
    public static boolean enabled = true;

    private record Part(ModelPart part, List<ModelPart.Cube> full, List<ModelPart.Cube>[] levels) {}

    private ModelLod() {}

    /** Los cubos completos de una pieza (aunque ahora mismo tenga puesta la lista reducida). */
    public static List<ModelPart.Cube> fullCubes(ModelPart part) {
        List<ModelPart.Cube> full = FULL.get(part);
        return full == null ? part.cubes : full;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fov(ViewportEvent.ComputeFov event) {
        fov = (float) event.getFOV();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pre(RenderLivingEvent.Pre<?, ?> event) {
        Model model = event.getRenderer().getModel();
        Part[] parts = MODELS.computeIfAbsent(model, ModelLod::build);
        if (parts.length == 0 || !enabled) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LivingEntity e = event.getEntity();
        double dist = Math.max(1.0, mc.gameRenderer.getMainCamera().getPosition().distanceTo(e.getPosition(event.getPartialTick())));
        double pxPerBlock = mc.getWindow().getHeight() / (2.0 * Math.tan(Math.toRadians(fov) / 2.0)) / dist;
        float scale = scaleOf(event.getRenderer(), e, event.getPartialTick());
        double cut = PIXELS / pxPerBlock * 16.0 / scale;                                   // lado medio que mide PIXELS
        int level = -1;
        while (level + 1 < LEVELS.length && LEVELS[level + 1] <= cut) {
            level++;
        }
        for (Part p : parts) {
            p.part.cubes = level < 0 ? p.full : p.levels[level];
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void post(RenderLivingEvent.Post<?, ?> event) {
        Part[] parts = MODELS.get(event.getRenderer().getModel());
        if (parts != null) {
            for (Part p : parts) {
                p.part.cubes = p.full;
            }
        }
    }

    /** Escala que aplica el renderizador al modelo (su método scale; 1 si no se puede leer). */
    private static float scaleOf(LivingEntityRenderer<?, ?> renderer, LivingEntity e, float partial) {
        if (!scaleFailed) {
            try {
                if (scaleMethod == null) {
                    scaleMethod = ObfuscationReflectionHelper.findMethod(LivingEntityRenderer.class, "m_7546_",
                            LivingEntity.class, PoseStack.class, float.class);
                }
                PoseStack pose = new PoseStack();
                scaleMethod.invoke(renderer, e, pose, partial);
                var m = pose.last().pose();
                float s = (float) Math.sqrt(m.m00() * m.m00() + m.m10() * m.m10() + m.m20() * m.m20());
                return s > 0.01F ? s : 1.0F;
            } catch (ReflectiveOperationException | RuntimeException ex) {
                scaleFailed = true;
            }
        }
        return 1.0F;
    }

    @SuppressWarnings("unchecked")
    private static Part[] build(Model model) {
        List<Part> out = new ArrayList<>();
        int total = 0;
        for (ModelPart part : GlowMask.modelParts(model)) {
            List<ModelPart.Cube> full = fullCubes(part);
            if (full.isEmpty()) {
                continue;
            }
            total += full.size();
            List<ModelPart.Cube>[] levels = new List[LEVELS.length];
            boolean reduces = false;
            for (int i = 0; i < LEVELS.length; i++) {
                List<ModelPart.Cube> kept = new ArrayList<>();
                for (ModelPart.Cube c : full) {
                    if (mid(c) > LEVELS[i]) {
                        kept.add(c);
                    }
                }
                levels[i] = kept.size() == full.size() ? full : List.copyOf(kept);
                reduces |= kept.size() < full.size();
            }
            if (reduces) {
                FULL.put(part, full);
                out.add(new Part(part, full, levels));
            }
        }
        return total < MIN_CUBES || out.isEmpty() ? NONE : out.toArray(Part[]::new);
    }

    /** Lado medio del cubo (el segundo más largo), en unidades de modelo. */
    private static float mid(ModelPart.Cube c) {
        float[] d = {c.maxX - c.minX, c.maxY - c.minY, c.maxZ - c.minZ};
        Arrays.sort(d);
        return d[1];
    }
}
