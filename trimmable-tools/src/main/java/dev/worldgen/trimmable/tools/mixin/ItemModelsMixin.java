package dev.worldgen.trimmable.tools.mixin;

import com.mojang.serialization.MapCodec;
import dev.worldgen.trimmable.tools.TrimmableTools;
import dev.worldgen.trimmable.tools.resource.TrimmedItemModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.x moved item model types into a registry, so register the type during bootstrap.
@Mixin(ItemModels.class)
public class ItemModelsMixin {
    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void addTrimmedItemModel(WritableRegistry<MapCodec<? extends ItemModel.Unbaked>> registry, CallbackInfo ci) {
        Registry.register(registry, TrimmableTools.id("trimmed"), TrimmedItemModel.Unbaked.MAP_CODEC);
    }
}
