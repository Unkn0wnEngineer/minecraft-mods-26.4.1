package dev.worldgen.trimmable.tools.fabric;

import dev.worldgen.trimmable.tools.TrimmableTools;
import dev.worldgen.trimmable.tools.resource.data.TTClientDataManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.server.packs.PackType;

public class TrimmableToolsFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TrimmableTools.removeLegacyConfig();

        ResourceLoader loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        loader.registerReloadListener(TTClientDataManager.ID, TTClientDataManager.INSTANCE);
        loader.addListenerOrdering(TTClientDataManager.ID, ResourceReloaderKeys.Client.ATLAS);
    }
}
