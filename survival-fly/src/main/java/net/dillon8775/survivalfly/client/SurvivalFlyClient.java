package net.dillon8775.survivalfly.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;

import net.dillon8775.survivalfly.FlightPayloads;
import net.dillon8775.survivalfly.SurvivalFly;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Client side of Survival Fly.
 * Toggle: Ctrl + Alt + the Toggle Flight key (F by default), the same combo the mod used before 26.3.
 * Speed: mouse wheel while flying, 5 percent per notch, saved in config/survivalfly.json.
 */
public class SurvivalFlyClient implements ClientModInitializer {
	public static final int STEP = 5;
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(SurvivalFly.MOD_ID, "survivalfly"));
	public static final KeyMapping TOGGLE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.survivalfly.toggle_flight", InputConstants.Type.KEYBOARD, InputConstants.KEY_F, CATEGORY));

	private static int speed = SurvivalFly.DEFAULT_SPEED;
	private static double scrollRemainder;

	@Override
	public void onInitializeClient() {
		load();
		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			while (TOGGLE.consumeClick()) {
				if (client.player == null || client.gui.screen() != null) continue;
				if (!(client.hasControlDown() && client.hasAltDown())) continue;
				// The combo uses F, which also swaps hands. Drop that swap so Ctrl + Alt + F only toggles flight.
				while (client.options.keySwapOffhand.consumeClick()) { }
				toggle(client);
			}
		});
	}

	public static int speed() {
		return speed;
	}

	private static void toggle(Minecraft client) {
		if (!ClientPlayNetworking.canSend(FlightPayloads.ToggleFlight.TYPE)) {
			client.gui.hud.setOverlayMessage(Component.translatable("survivalfly.not_installed"), false);
			return;
		}
		ClientPlayNetworking.send(new FlightPayloads.ToggleFlight(speed));
	}

	/** Called from the mouse wheel hook. Returns true when the scroll was used for flight speed. */
	public static boolean onScroll(double vertical) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (player == null || client.gui.screen() != null || player.isCreative() || player.isSpectator()) return false;
		if (!player.getAbilities().mayfly || !player.getAbilities().flying) return false;
		scrollRemainder += vertical;
		int notches = (int) scrollRemainder;
		if (notches == 0) return true;
		scrollRemainder -= notches;
		int next = SurvivalFly.clamp(speed + notches * STEP);
		if (next != speed) {
			speed = next;
			save();
			if (ClientPlayNetworking.canSend(FlightPayloads.FlightSpeed.TYPE)) ClientPlayNetworking.send(new FlightPayloads.FlightSpeed(speed));
		}
		client.gui.hud.setOverlayMessage(Component.translatable("survivalfly.speed", speed), false);
		return true;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("survivalfly.json");
	}

	private static void load() {
		try (Reader r = Files.newBufferedReader(file())) {
			speed = SurvivalFly.clamp(JsonParser.parseReader(r).getAsJsonObject().get("flightSpeed").getAsInt());
		} catch (Exception e) {
			speed = SurvivalFly.DEFAULT_SPEED;
		}
	}

	private static void save() {
		JsonObject o = new JsonObject();
		o.addProperty("flightSpeed", speed);
		try (Writer w = Files.newBufferedWriter(file())) {
			w.write(o.toString());
		} catch (Exception ignored) { }
	}
}
