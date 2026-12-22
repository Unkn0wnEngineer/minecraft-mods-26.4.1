package net.dillon8775.survivalfly.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.dillon8775.survivalfly.SurvivalFly;
import net.fabricmc.loader.api.FabricLoader;

/** Client settings, saved in config/survivalfly.json. */
public final class SurvivalFlyConfig {
	/** When the mouse wheel changes flight speed instead of the hotbar slot. */
	public enum SpeedScroll {
		/** Only while actually flying with Survival Fly (default). */
		WHILE_FLYING,
		/** Any time Survival Fly flight is turned on, including on the ground. */
		WHILE_FLIGHT_ON;

		public SpeedScroll next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	public static float flightSpeed = SurvivalFly.DEFAULT_SPEED;
	public static SpeedScroll speedScroll = SpeedScroll.WHILE_FLYING;
	/** Ctrl + Alt must be held with the toggle key (the pre-26.3 Ctrl + Alt + F). Off: the key alone toggles. */
	public static boolean requireCtrlAlt = true;

	private SurvivalFlyConfig() { }

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("survivalfly.json");
	}

	public static void load() {
		try (Reader r = Files.newBufferedReader(file())) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			JsonElement speed = o.get("flightSpeed");
			if (speed != null) {
				float v = speed.getAsFloat();
				// files from the first version stored 0-100 with 30 as the vanilla speed
				flightSpeed = SurvivalFly.clamp(v > SurvivalFly.MAX_SPEED ? v / 30.0f * SurvivalFly.DEFAULT_SPEED : v);
			}
			if (o.has("speedScroll")) speedScroll = SpeedScroll.valueOf(o.get("speedScroll").getAsString());
			if (o.has("requireCtrlAlt")) requireCtrlAlt = o.get("requireCtrlAlt").getAsBoolean();
		} catch (Exception e) {
			// missing or unreadable file: keep defaults
		}
	}

	public static void save() {
		JsonObject o = new JsonObject();
		o.addProperty("flightSpeed", flightSpeed);
		o.addProperty("speedScroll", speedScroll.name());
		o.addProperty("requireCtrlAlt", requireCtrlAlt);
		try (Writer w = Files.newBufferedWriter(file())) {
			w.write(o.toString());
		} catch (Exception ignored) { }
	}
}
