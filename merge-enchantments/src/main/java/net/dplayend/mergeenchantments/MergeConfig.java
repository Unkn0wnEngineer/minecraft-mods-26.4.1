package net.dplayend.mergeenchantments;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * Reads config/merge_enchantments-common.json, same file name and keys as the original mod:
 * {
 *   "combineEnchantments": false,
 *   "blackList": ["minecraft:unbreaking=minecraft:mending"]
 * }
 */
public final class MergeConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "merge_enchantments-common.json";

	private static boolean combineEnchantments = false;
	private static final Set<String> BLACKLIST = new HashSet<>();

	private MergeConfig() {}

	public static boolean combineEnchantments() { return combineEnchantments; }
	public static int blackListSize() { return BLACKLIST.size(); }

	/** True if the pair is listed in either order. */
	public static boolean isBlackListed(String first, String second) {
		return BLACKLIST.contains(first + "=" + second) || BLACKLIST.contains(second + "=" + first);
	}

	/** Used by the automated game tests to try config values without touching the file. */
	public static void setForTesting(boolean combine, Set<String> blackList) {
		combineEnchantments = combine;
		BLACKLIST.clear();
		BLACKLIST.addAll(blackList);
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		combineEnchantments = false;
		BLACKLIST.clear();
		try {
			if (Files.notExists(path)) {
				writeDefault(path);
				return;
			}
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				if (json.has("combineEnchantments")) {
					combineEnchantments = json.get("combineEnchantments").getAsBoolean();
				}
				if (json.has("blackList") && json.get("blackList").isJsonArray()) {
					for (JsonElement e : json.getAsJsonArray("blackList")) {
						String pair = e.getAsString().replace(" ", "");
						if (pair.contains("=")) BLACKLIST.add(pair);
					}
				}
			}
		} catch (Exception e) {
			MergeEnchantments.LOGGER.error("Could not read {}, using defaults", path, e);
		}
	}

	private static void writeDefault(Path path) throws Exception {
		Files.createDirectories(path.getParent());
		JsonObject json = new JsonObject();
		json.addProperty("combineEnchantments", false);
		json.add("blackList", new JsonArray());
		try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			GSON.toJson(json, writer);
		}
	}
}
