package net.dplayend.mergeenchantments.mixin;

import net.dplayend.mergeenchantments.MergeConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
	/** combineEnchantments: lets the anvil put books on any item, even a grass block or a cake. */
	@Inject(method = "canStoreEnchantments", at = @At("HEAD"), cancellable = true)
	private static void merge_enchantments$canStoreEnchantments(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (MergeConfig.combineEnchantments() && !stack.isEmpty()) cir.setReturnValue(true);
	}
}
