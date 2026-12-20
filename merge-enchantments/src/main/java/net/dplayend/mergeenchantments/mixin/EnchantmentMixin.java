package net.dplayend.mergeenchantments.mixin;

import net.dplayend.mergeenchantments.MergeConfig;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
	/** Every pair of different enchantments is compatible unless blacklisted. */
	@Inject(method = "areCompatible", at = @At("HEAD"), cancellable = true)
	private static void merge_enchantments$areCompatible(Holder<Enchantment> first, Holder<Enchantment> second, CallbackInfoReturnable<Boolean> cir) {
		if (first.equals(second)) return;
		if (!MergeConfig.combineEnchantments()) {
			String a = first.unwrapKey().map(k -> k.identifier().toString()).orElse("");
			String b = second.unwrapKey().map(k -> k.identifier().toString()).orElse("");
			if (MergeConfig.isBlackListed(a, b)) {
				cir.setReturnValue(false);
				return;
			}
		}
		cir.setReturnValue(true);
	}

	/** combineEnchantments: any enchantment can go on any item. */
	@Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
	private void merge_enchantments$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (MergeConfig.combineEnchantments()) cir.setReturnValue(true);
	}
}
