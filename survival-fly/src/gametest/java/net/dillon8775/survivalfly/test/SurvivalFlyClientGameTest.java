package net.dillon8775.survivalfly.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.dillon8775.survivalfly.client.SurvivalFlyClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;

/** Real game, Survival world: Ctrl + Alt + F, mouse wheel, and plain F still swapping hands. */
@SuppressWarnings("UnstableApiUsage")
public class SurvivalFlyClientGameTest implements FabricClientGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
		System.out.println("[survivalfly-test] PASS " + message);
	}

	private static Abilities server(TestSingleplayerContext sp) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer p = server.getPlayerList().getPlayers().get(0);
			return p.getAbilities();
		});
	}

	private static void state(ClientGameTestContext context, TestSingleplayerContext sp, String when) {
		String c = context.computeOnClient(m -> "client flying=" + m.player.getAbilities().flying + " mayfly=" + m.player.getAbilities().mayfly + " onGround=" + m.player.onGround() + " y=" + m.player.getY());
		System.out.println("[survivalfly-test] STATE " + when + ": " + c + " server flying=" + server(sp).flying);
	}

	private static void comboF(ClientGameTestContext context) {
		context.getInput().holdControl();
		context.getInput().holdAlt();
		context.getInput().pressKey(InputConstants.KEY_F);
		context.getInput().releaseAlt();
		context.getInput().releaseControl();
		context.waitTicks(5);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL)).create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("give @a minecraft:stick");
			context.waitTicks(10);
			check(!server(sp).mayfly, "survival player starts without flight");

			comboF(context);
			check(server(sp).mayfly, "Ctrl+Alt+F turns flight on (server)");
			check(context.computeOnClient(c -> c.player.getAbilities().mayfly), "Ctrl+Alt+F turns flight on (client)");
			check(context.computeOnClient(c -> c.player.getOffhandItem().isEmpty()), "Ctrl+Alt+F does not swap hands");

			// start flying the normal way: double tap jump, then hold jump to climb
			context.getInput().holdKeyFor(o -> o.keyJump, 2);
			context.waitTicks(2);
			context.getInput().holdKeyFor(o -> o.keyJump, 2);
			state(context, sp, "after double tap");
			context.getInput().holdKeyFor(o -> o.keyJump, 15);
			context.waitTicks(10);
			state(context, sp, "after climbing");
			check(server(sp).flying, "player is flying");
			int slot = context.computeOnClient(c -> c.player.getInventory().getSelectedSlot());
			for (int i = 0; i < 4; i++) { context.getInput().scroll(1); context.waitTicks(1); }
			context.waitTicks(5);
			check(SurvivalFlyClient.speed() == 50, "scroll up 4 notches: 30% -> 50%, got " + SurvivalFlyClient.speed());
			check(Math.abs(server(sp).getFlyingSpeed() - 0.05f * 50 / 30) < 1e-5, "server speed matches 50%");
			check(context.computeOnClient(c -> c.player.getInventory().getSelectedSlot()) == slot, "scrolling while flying leaves the hotbar alone");
			context.takeScreenshot("survivalfly-speed-50");
			for (int i = 0; i < 25; i++) { context.getInput().scroll(-1); context.waitTicks(1); }
			context.waitTicks(5);
			check(SurvivalFlyClient.speed() == 0, "scroll down: stops at 0%");
			check(server(sp).getFlyingSpeed() == 0f, "0% means no movement");
			context.getInput().holdKeyFor(InputConstants.KEY_W, 20);
			double y0 = context.computeOnClient(c -> c.player.getY());
			double x0 = context.computeOnClient(c -> c.player.getX() + c.player.getZ());
			context.getInput().holdKeyFor(InputConstants.KEY_W, 20);
			double moved = Math.abs(context.computeOnClient(c -> c.player.getX() + c.player.getZ()) - x0);
			check(moved < 0.01, "at 0% holding W does not move the player, moved " + moved);
			check(Math.abs(context.computeOnClient(c -> c.player.getY()) - y0) < 0.01, "at 0% the player stays in the air");
			context.takeScreenshot("survivalfly-speed-0");
			for (int i = 0; i < 6; i++) { context.getInput().scroll(1); context.waitTicks(1); }
			context.waitTicks(5);
			check(SurvivalFlyClient.speed() == 30, "scroll back to default 30%");

			comboF(context);
			check(!server(sp).mayfly && !server(sp).flying, "Ctrl+Alt+F again turns flight off and the player drops");
			context.waitTicks(40);
			check(context.computeOnClient(c -> c.player.onGround()), "player fell back to the ground");
			context.takeScreenshot("survivalfly-off");

			// plain F still swaps hands
			context.getInput().pressKey(InputConstants.KEY_F);
			context.waitTicks(5);
			check(context.computeOnClient(c -> !c.player.getOffhandItem().isEmpty()), "plain F still swaps hands");
		}
	}
}
