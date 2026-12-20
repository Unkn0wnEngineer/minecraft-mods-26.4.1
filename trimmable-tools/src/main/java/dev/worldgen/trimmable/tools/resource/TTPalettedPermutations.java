package dev.worldgen.trimmable.tools.resource;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import dev.worldgen.trimmable.tools.TrimmableTools;
import dev.worldgen.trimmable.tools.TrimmableToolsHelper;
import dev.worldgen.trimmable.tools.resource.data.TTClientData;
import dev.worldgen.trimmable.tools.resource.data.TTClientDataManager;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.sources.LazyLoadedImage;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.palette.Palette;
import net.minecraft.client.resources.palette.PaletteMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Generates one sprite per tool type, pattern and trim material, the same way vanilla builds armor trim
 * item sprites. In 26.x trim palettes live at textures/palettes/trim/<material>.png and the key palette at
 * textures/palettes/trim_base.png.
 */
public record TTPalettedPermutations() implements SpriteSource {
    public static final MapCodec<TTPalettedPermutations> MAP_CODEC = MapCodec.unit(new TTPalettedPermutations());
    public static final Identifier PALETTE_KEY = Identifier.withDefaultNamespace("trim_base");
    public static final String PALETTE_PREFIX = "trim/";
    public static final String DEFAULT_SEPARATOR = "_";

    @Override
    public void run(ResourceManager manager, SpriteSource.Output output) {
        TTClientData data = TTClientDataManager.INSTANCE.getClientData();

        // Collect pattern textures
        List<Identifier> textures = new ArrayList<>();
        for (TTClientData.PatternData pattern : data.patterns()) {
            for (Identifier toolType : data.toolTypes().keySet()) {
                textures.add(TrimmableToolsHelper.getTrimPermutationId(toolType, pattern.id(), null));
            }
        }

        // Collect material permutations
        Map<String, Identifier> permutations = new HashMap<>();
        for (TTClientData.MaterialData material : data.materials()) {
            permutations.put(material.id().getPath(), material.id().withPrefix(PALETTE_PREFIX));
            if (material.overrides().isEmpty()) continue;
            for (Identifier overrideId : material.overrides().get().keySet()) {
                permutations.put(overrideId.getPath(), overrideId.withPrefix(PALETTE_PREFIX));
            }
        }

        Supplier<Palette> paletteKey = Suppliers.memoize(() -> loadPalette(manager, PALETTE_KEY));
        Map<String, Supplier<PaletteMapping>> palettes = new HashMap<>();
        permutations.forEach((suffix, palette) -> palettes.put(suffix, Suppliers.memoize(() -> PaletteMapping.create(paletteKey.get(), loadPalette(manager, palette)))));

        for (Identifier textureLocation : textures) {
            Identifier textureId = TEXTURE_ID_CONVERTER.idToFile(textureLocation);
            Optional<Resource> resource = manager.getResource(textureId);
            if (resource.isEmpty()) {
                TrimmableTools.LOGGER.warn("Unable to find texture {}", textureId);
                continue;
            }
            LazyLoadedImage baseImage = new LazyLoadedImage(textureId, resource.get(), palettes.size());
            for (var entry : palettes.entrySet()) {
                Identifier permutationLocation = textureLocation.withSuffix(DEFAULT_SEPARATOR + entry.getKey());
                output.add(permutationLocation, new PalettedSpriteSupplier(baseImage, entry.getValue(), permutationLocation));
            }
        }
    }

    private static Palette loadPalette(ResourceManager manager, Identifier paletteId) {
        Optional<Resource> resource = manager.getResource(Palette.ID_CONVERTER.idToFile(paletteId));
        if (resource.isEmpty()) {
            TrimmableTools.LOGGER.error("Failed to load palette image {}", paletteId);
            throw new IllegalArgumentException();
        }
        try {
            return Palette.load(resource.get());
        } catch (Exception e) {
            TrimmableTools.LOGGER.error("Couldn't load palette {}", paletteId, e);
            throw new IllegalArgumentException();
        }
    }

    @Override
    public MapCodec<TTPalettedPermutations> codec() {
        return MAP_CODEC;
    }

    private record PalettedSpriteSupplier(LazyLoadedImage baseImage, Supplier<PaletteMapping> palette, Identifier permutationLocation) implements SpriteSource.DiscardableLoader {
        @Override
        public @Nullable SpriteContents get(SpriteResourceLoader loader) {
            try {
                NativeImage image = this.baseImage.get().mappedCopy(this.palette.get());
                return new SpriteContents(this.permutationLocation, new FrameSize(image.getWidth(), image.getHeight()), image);
            } catch (IOException | IllegalArgumentException e) {
                TrimmableTools.LOGGER.error("Unable to apply palette to {}", this.permutationLocation, e);
                return null;
            } finally {
                this.baseImage.release();
            }
        }

        @Override
        public void discard() {
            this.baseImage.release();
        }
    }
}
