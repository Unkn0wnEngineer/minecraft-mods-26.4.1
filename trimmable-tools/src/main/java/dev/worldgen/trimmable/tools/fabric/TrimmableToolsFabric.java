package dev.worldgen.trimmable.tools.fabric;

import dev.worldgen.trimmable.tools.TrimmableTools;
import dev.worldgen.trimmable.tools.mixin.SpriteSourcesAccessor;
import dev.worldgen.trimmable.tools.resource.TTPalettedPermutations;
import dev.worldgen.trimmable.tools.resource.data.TTClientDataManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.server.packs.PackType;

public class TrimmableToolsFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TrimmableTools.removeLegacyConfig();
        SpriteSourcesAccessor.getIdMapper().put(TrimmableTools.id("paletted_permutations"), TTPalettedPermutations.MAP_CODEC);

        ResourceLoader loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        loader.registerReloader(TTClientDataManager.ID, TTClientDataManager.INSTANCE);
        loader.addReloaderOrdering(TTClientDataManager.ID, ResourceReloaderKeys.Client.ATLAS);
    }
}
