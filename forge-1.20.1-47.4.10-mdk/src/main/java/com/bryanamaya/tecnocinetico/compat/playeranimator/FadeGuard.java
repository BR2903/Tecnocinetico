package com.bryanamaya.tecnocinetico.compat.playeranimator;

import dev.kosmx.playerAnim.api.layered.AnimationStack;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.util.Pair;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Límite de transiciones acumuladas en las animaciones del jugador. Custom Player Animations añade una transición cada
 * vez que cambia de animación y playerAnimator solo la quita cuando avanza; si se frenan (velocidad de animación casi
 * nula), se encadenan sin fin y al dibujar al jugador se agota la pila: el juego se cierra (2026-12-26, 1003 seguidas).
 * Quitar las más viejas no se nota: ya las tapan las nuevas.
 * <p>
 * Sin clases de Minecraft, para poder probarlo suelto.
 */
public final class FadeGuard {

    /** En uso normal hay una o dos a la vez. */
    public static final int MAX_FADES = 12;

    private static Field layers, modifiers;
    private static boolean broken;

    private FadeGuard() {}

    /** Recorta las capas de un jugador. Devuelve cuántas transiciones ha quitado. */
    public static int trim(AnimationStack stack) {
        if (broken) {
            return 0;
        }
        try {
            if (layers == null) {
                modifiers = field(ModifierLayer.class, "modifiers");
                layers = field(AnimationStack.class, "layers");
            }
            int removed = 0;
            for (Object entry : (List<?>) layers.get(stack)) {
                if (((Pair<?, ?>) entry).getRight() instanceof ModifierLayer<?> layer && layer.size() > MAX_FADES) {
                    removed += trim(layer);
                }
            }
            return removed;
        } catch (ReflectiveOperationException | RuntimeException e) {               // otra versión de playerAnimator
            broken = true;
            com.mojang.logging.LogUtils.getLogger().warn("[Tecnocinético] No se pueden vigilar las animaciones del jugador", e);
            return 0;
        }
    }

    private static int trim(ModifierLayer<?> layer) throws IllegalAccessException {
        List<?> list = (List<?>) modifiers.get(layer);
        int extra = (int) list.stream().filter(m -> m instanceof AbstractFadeModifier).count() - MAX_FADES, removed = 0;
        for (int i = 0; i < list.size() && removed < extra; ) {                     // las primeras son las más viejas
            if (list.get(i) instanceof AbstractFadeModifier) {
                layer.removeModifier(i);
                removed++;
            } else {
                i++;
            }
        }
        return removed;
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
}
