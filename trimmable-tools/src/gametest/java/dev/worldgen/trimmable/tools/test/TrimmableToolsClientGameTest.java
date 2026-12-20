package dev.worldgen.trimmable.tools.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

/**
 * Launches the real game, gives the player trimmed tools across every tool type and several
 * patterns and materials, and saves screenshots of the hotbar and the held item.
 */
@SuppressWarnings("UnstableApiUsage")
public class TrimmableToolsClientGameTest implements FabricClientGameTest {
	private static final String[][] HOTBAR = {
		{"diamond_sword", "coast", "gold"},
		{"netherite_pickaxe", "wild", "diamond"},
		{"iron_axe", "silence", "redstone"},
		{"golden_shovel", "eye", "emerald"},
		{"copper_hoe", "rib", "amethyst"},
		{"stone_sword", "flow", "copper"},
		{"wooden_pickaxe", "bolt", "lapis"},
		{"diamond_axe", "spire", "quartz"},
		{"diamond_sword", null, null},
	};

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> client.options.guiScale().set(4));
		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			singleplayer.getConnection().waitForChunksRender();
			singleplayer.getServer().runCommand("clear @a");
			singleplayer.getServer().runCommand("time set noon");
			singleplayer.getServer().runCommand("weather clear");
			for (String[] tool : HOTBAR) {
				String trim = tool[1] == null ? "" : "[minecraft:trim={material:\"minecraft:" + tool[2] + "\",pattern:\"minecraft:" + tool[1] + "\"}]";
				singleplayer.getServer().runCommand("give @a minecraft:" + tool[0] + trim);
			}
			context.waitTicks(20);
			context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
			context.waitTicks(10);
			context.takeScreenshot("trimmed-tools-hotbar");

			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			context.takeScreenshot("trimmed-sword-third-person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
			context.waitTicks(10);
			context.takeScreenshot("trimmed-pickaxe-first-person");
		}
	}
}
