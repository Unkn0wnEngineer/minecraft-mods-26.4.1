package dev.worldgen.trimmable.tools.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.server.packs.repository.PackRepository;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads each resource pack from RP_DIR in the real game, spawns crit, enchanted crit, damage and sweep
 * particles in front of the camera, holds the mace (scythe) and saves screenshots.
 */
@SuppressWarnings("UnstableApiUsage")
public class ResourcePacksClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		String dir = System.getenv("RP_DIR");
		if (dir == null) return;
		List<String> packs = new ArrayList<>();
		context.runOnClient(client -> {
			Path target = client.gameDirectory.toPath().resolve("resourcepacks");
			try {
				Files.createDirectories(target);
				try (DirectoryStream<Path> zips = Files.newDirectoryStream(Path.of(dir), "*.zip")) {
					for (Path zip : zips) {
						Files.copy(zip, target.resolve(zip.getFileName()), StandardCopyOption.REPLACE_EXISTING);
						packs.add(zip.getFileName().toString());
					}
				}
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
		packs.sort(null);
		String scythe = packs.stream().filter(p -> p.contains("Scythe")).findFirst().orElse(null);

		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			singleplayer.getConnection().waitForChunksRender();
			singleplayer.getServer().runCommand("time set noon");
			singleplayer.getServer().runCommand("weather clear");
			singleplayer.getServer().runCommand("clear @a");
			singleplayer.getServer().runCommand("give @a minecraft:mace");
			context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));

			for (String pack : packs) {
				if (pack.contains("Scythe")) continue;
				enable(context, scythe, pack);
				String tag = pack.replace(".zip", "");
				context.runOnClient(client -> client.player.setXRot(10f));
				for (int i = 0; i < 3; i++) {
					particles(singleplayer);
					context.waitTicks(1);
				}
				context.takeScreenshot(tag + "-particles");
				for (int i = 0; i < 6; i++) {
					singleplayer.getServer().runCommand("execute as @p at @s anchored eyes run particle minecraft:sweep_attack ^ ^-0.3 ^1.6 0 0 0 0 1 force");
					context.waitTicks(1);
					context.takeScreenshot(tag + "-sweep-" + i);
				}
			}
			if (scythe != null) {
				enable(context, scythe, null);
				context.waitTicks(10);
				context.takeScreenshot("scythe-held");
			}
		}
	}

	private static void particles(TestSingleplayerContext sp) {
		sp.getServer().runCommand("execute as @p at @s anchored eyes run particle minecraft:crit ^-0.9 ^ ^2.2 0.25 0.25 0.25 0 25 force");
		sp.getServer().runCommand("execute as @p at @s anchored eyes run particle minecraft:enchanted_hit ^0.9 ^ ^2.2 0.25 0.25 0.25 0 25 force");
		sp.getServer().runCommand("execute as @p at @s anchored eyes run particle minecraft:damage_indicator ^ ^0.6 ^2.2 0.3 0.1 0.3 0 8 force");
		sp.getServer().runCommand("execute as @p at @s anchored eyes run particle minecraft:sweep_attack ^ ^-0.4 ^1.8 0 0 0 0 1 force");
	}

	private static boolean reloading(Minecraft client) {
		for (java.lang.reflect.Method m : Minecraft.class.getMethods()) {
			if (m.getParameterCount() == 0 && m.getReturnType().getSimpleName().equals("Overlay")) {
				try {
					return m.invoke(client) != null;
				} catch (ReflectiveOperationException e) {
					return false;
				}
			}
		}
		return false;
	}

	/** Selects exactly the given packs on top of the defaults and waits for the resource reload. */
	private static void enable(ClientGameTestContext context, String scythe, String fire) {
		context.runOnClient(client -> {
			PackRepository repo = client.getResourcePackRepository();
			repo.reload();
			List<String> selected = new ArrayList<>();
			for (String id : repo.getSelectedIds()) {
				if (!id.startsWith("file/")) selected.add(id);
			}
			if (scythe != null) selected.add("file/" + scythe);
			if (fire != null) selected.add("file/" + fire);
			repo.setSelected(selected);
			client.options.updateResourcePacks(repo);
		});
		context.waitTicks(5);
		// Wait for the reload screen to close. Found by type so it survives method renames between versions.
		context.waitFor(client -> !reloading(client), 2400);
		context.waitTicks(100);
		context.runOnClient(client -> {
			String sel = String.join(", ", client.getResourcePackRepository().getSelectedIds());
			System.out.println("[rp-test] selected packs: " + sel);
		});
	}
}
