package dev.worldgen.trimmable.tools.mixin;

import com.mojang.serialization.MapCodec;
import dev.worldgen.trimmable.tools.TrimmableTools;
import dev.worldgen.trimmable.tools.resource.TTPalettedPermutations;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.x moved sprite source types into a registry, so register the type during bootstrap.
@Mixin(SpriteSources.class)
public class SpriteSourcesMixin {
    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void addPalettedPermutations(WritableRegistry<MapCodec<? extends SpriteSource>> registry, CallbackInfo ci) {
        Registry.register(registry, TrimmableTools.id("paletted_permutations"), TTPalettedPermutations.MAP_CODEC);
    }
}
