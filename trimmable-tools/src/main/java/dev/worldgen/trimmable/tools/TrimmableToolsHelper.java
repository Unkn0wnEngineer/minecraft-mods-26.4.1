package dev.worldgen.trimmable.tools;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

public class TrimmableToolsHelper {
    public static Identifier getTrimPermutationId(Identifier toolType, Identifier pattern, @Nullable Identifier material) {
        String path = "trims/items/" + toolType.getPath() + "/" + pattern.getPath();
        if (material != null) path = path + "_" + material.getPath();
        return Identifier.fromNamespaceAndPath(toolType.getNamespace(), path);
    }

    public static Path getConfigFolder() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }
}
