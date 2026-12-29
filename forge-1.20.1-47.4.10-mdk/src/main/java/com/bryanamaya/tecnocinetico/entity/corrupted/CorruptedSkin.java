package com.bryanamaya.tecnocinetico.entity.corrupted;

/** Corruptos con aspecto humano: nombre de la textura en textures/entity/remodel/corrupted/ (+ _glow). */
public interface CorruptedSkin {
    String skinName();

    /** ¿Se le puede poner casco, peto y machete de chatarra cuando el Capataz se adapta? (no si su modelo ya lleva lo suyo) */
    default boolean wearsScrap() {
        return true;
    }
}
