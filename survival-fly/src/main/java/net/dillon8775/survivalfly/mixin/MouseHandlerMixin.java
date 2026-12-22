package net.dillon8775.survivalfly.mixin;

import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dillon8775.survivalfly.client.SurvivalFlyClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.ScrollWheelHandler;

/**
 * Mouse wheel flight speed, done the way Spectator mode does it: the same discrete-scroll and wheel-sensitivity
 * settings, the same wheel accumulator, and 0.005 per notch.
 */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private ScrollWheelHandler scrollWheelHandler;

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void survivalfly$scrollSpeed(long handle, double xoffset, double yoffset, CallbackInfo ci) {
		if (handle == 0L || handle != this.minecraft.getWindow().handle()) return;
		if (this.minecraft.gui.overlay() != null || !SurvivalFlyClient.wheelControlsSpeed(this.minecraft)) return;
		boolean discreteScroll = this.minecraft.options.discreteMouseScroll().get();
		double sensitivity = this.minecraft.options.mouseWheelSensitivity().get();
		double x = (discreteScroll ? Math.signum(xoffset) : xoffset) * sensitivity;
		double y = (discreteScroll ? Math.signum(yoffset) : yoffset) * sensitivity;
		Vector2i wheel = this.scrollWheelHandler.onMouseScroll(x, y);
		if (wheel.y != 0) SurvivalFlyClient.onWheel(this.minecraft, wheel.y);
		ci.cancel();
	}
}
