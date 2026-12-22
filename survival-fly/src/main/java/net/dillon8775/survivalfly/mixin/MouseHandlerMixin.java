package net.dillon8775.survivalfly.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dillon8775.survivalfly.client.SurvivalFlyClient;
import net.minecraft.client.MouseHandler;

/** While flying with Survival Fly, the mouse wheel changes flight speed instead of the hotbar slot. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void survivalfly$scrollSpeed(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (vertical != 0 && SurvivalFlyClient.onScroll(vertical)) ci.cancel();
	}
}
