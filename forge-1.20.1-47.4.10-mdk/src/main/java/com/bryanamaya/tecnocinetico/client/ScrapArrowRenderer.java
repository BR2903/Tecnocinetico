package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.entity.custom.ScrapArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** La Flecha de Chatarra en vuelo se dibuja como una flecha normal (en la mano y el inventario lleva su icono). */
public class ScrapArrowRenderer extends ArrowRenderer<ScrapArrowEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");

    public ScrapArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ScrapArrowEntity entity) {
        return TEXTURE;
    }
}
