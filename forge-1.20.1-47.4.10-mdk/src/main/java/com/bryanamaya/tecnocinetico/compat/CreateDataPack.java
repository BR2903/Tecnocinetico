package com.bryanamaya.tecnocinetico.compat;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.resource.PathPackResources;

/**
 * Datos que sustituyen a los de Create ({@code resources/datapacks/create_overrides}). Van en un paquete propio, obligatorio y
 * por encima de los mods: dentro de los datos normales del mod gana el archivo de Create, sea cual sea el orden de carga.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CreateDataPack {

    private CreateDataPack() {}

    @SubscribeEvent
    public static void onPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA || !ModList.get().isLoaded("create")) {
            return;
        }
        var path = ModList.get().getModFileById(Tecnocinetico.MOD_ID).getFile().findResource("datapacks/create_overrides");
        Pack pack = Pack.readMetaAndCreate(Tecnocinetico.MOD_ID + "/create_overrides", Component.literal("Tecnocinético + Create"), true,
                id -> new PathPackResources(id, true, path), PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack == null) {
            Tecnocinetico.LOGGER.error("No se pudo leer el paquete de datos para Create");
            return;
        }
        event.addRepositorySource(out -> out.accept(pack));
    }
}
