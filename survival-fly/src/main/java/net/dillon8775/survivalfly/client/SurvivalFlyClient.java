package net.dillon8775.survivalfly.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.dillon8775.survivalfly.FlightPayloads;
import net.dillon8775.survivalfly.SurvivalFly;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Client side of Survival Fly.
 * Controls > Key Binds has its own "Survival Fly" section: Toggle Flight (any key) and Survival Fly Settings.
 * Toggle Flight works on its own key. If that key is shared with another bind (F, swap hands, by default),
 * hold Ctrl + Alt with it (Control + Option, or Command + Option, on a Mac).
 * Speed: the mouse wheel works exactly like Spectator mode (0.005 per notch, 0 to 0.2), when the setting allows it.
 */
public class SurvivalFlyClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(SurvivalFly.MOD_ID, "survivalfly"));
	public static final KeyMapping TOGGLE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.survivalfly.toggle_flight", InputConstants.Type.KEYBOARD, InputConstants.KEY_F, CATEGORY));
	public static final KeyMapping SETTINGS = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.survivalfly.settings", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY));

	@Override
	public void onInitializeClient() {
		SurvivalFlyConfig.load();
		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			while (TOGGLE.consumeClick()) {
				if (client.player == null || client.gui.screen() != null) continue;
				if (keyShared(client)) {
					// The key also does something else (F swaps hands by default), so it needs Ctrl + Alt held with it.
					if (!(ctrlHeld() && altHeld())) continue;
					for (KeyMapping other : client.options.keyMappings) {
						if (other != TOGGLE && other.same(TOGGLE)) while (other.consumeClick()) { }
					}
				}
				toggle(client);
			}
			while (SETTINGS.consumeClick()) {
				if (client.gui.screen() == null) client.gui.setScreen(new SurvivalFlyScreen(null));
			}
		});
	}

	/**
	 * Physical Control (or Command) and Alt (Option on Mac). Read directly from the keyboard: the game's own
	 * "control" check means Command on macOS, which made Control + Option + F do nothing on a Mac.
	 */
	public static boolean ctrlHeld() {
		return InputConstants.isKeyDown(InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL)
				|| InputConstants.isKeyDown(InputConstants.KEY_LGUI) || InputConstants.isKeyDown(InputConstants.KEY_RGUI);
	}

	public static boolean altHeld() {
		return InputConstants.isKeyDown(InputConstants.KEY_LALT) || InputConstants.isKeyDown(InputConstants.KEY_RALT);
	}

	/** True when another key bind uses the same key as Toggle Flight. */
	public static boolean keyShared(Minecraft client) {
		for (KeyMapping other : client.options.keyMappings) {
			if (other != TOGGLE && !other.isUnbound() && other.same(TOGGLE)) return true;
		}
		return false;
	}

	public static float speed() {
		return SurvivalFlyConfig.flightSpeed;
	}

	private static void toggle(Minecraft client) {
		if (!ClientPlayNetworking.canSend(FlightPayloads.ToggleFlight.TYPE)) {
			client.gui.hud.setOverlayMessage(Component.translatable("survivalfly.not_installed").withStyle(ChatFormatting.RED), false);
			return;
		}
		ClientPlayNetworking.send(new FlightPayloads.ToggleFlight(speed()));
	}

	/** Whether the mouse wheel should change flight speed right now (instead of the hotbar slot). */
	public static boolean wheelControlsSpeed(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.gui.screen() != null || player.isCreative() || player.isSpectator()) return false;
		if (!player.getAbilities().mayfly) return false;
		return switch (SurvivalFlyConfig.speedScroll) {
			case WHILE_FLYING -> player.getAbilities().flying;
			case WHILE_FLIGHT_ON -> true;
		};
	}

	/** Spectator mode's rule: speed + notches * 0.005, kept between 0 and 0.2. */
	public static void onWheel(Minecraft client, int notches) {
		setSpeed(client, SurvivalFly.clamp(speed() + notches * SurvivalFly.SPEED_STEP));
	}

	public static void setSpeed(Minecraft client, float next) {
		next = SurvivalFly.clamp(next);
		if (next != speed()) {
			SurvivalFlyConfig.flightSpeed = next;
			SurvivalFlyConfig.save();
			if (client.player != null && client.player.getAbilities().mayfly && !client.player.isCreative() && !client.player.isSpectator()) {
				client.player.getAbilities().setFlyingSpeed(next);
			}
			if (ClientPlayNetworking.canSend(FlightPayloads.FlightSpeed.TYPE)) ClientPlayNetworking.send(new FlightPayloads.FlightSpeed(next));
		}
		if (client.player != null) {
			client.gui.hud.setOverlayMessage(Component.translatable("survivalfly.speed", SurvivalFly.percent(next)), false);
		}
	}
}
