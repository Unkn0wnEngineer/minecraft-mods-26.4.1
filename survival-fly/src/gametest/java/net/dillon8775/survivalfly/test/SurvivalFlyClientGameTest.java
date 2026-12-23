package net.dillon8775.survivalfly.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.dillon8775.survivalfly.SurvivalFly;
import net.dillon8775.survivalfly.client.SurvivalFlyClient;
import net.dillon8775.survivalfly.client.SurvivalFlyConfig;
import net.dillon8775.survivalfly.client.SurvivalFlyScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;

/** Real game, Survival world: toggle key, Spectator-style wheel speed, the scroll setting, and the menus. */
@SuppressWarnings("UnstableApiUsage")
public class SurvivalFlyClientGameTest implements FabricClientGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
		System.out.println("[survivalfly-test] PASS " + message);
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 1.0e-5f;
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

	private static void scroll(ClientGameTestContext context, int notches) {
		for (int i = 0; i < Math.abs(notches); i++) {
			context.getInput().scroll(Math.signum(notches));
			context.waitTicks(1);
		}
		context.waitTicks(5);
	}

	private static int slot(ClientGameTestContext context) {
		return context.computeOnClient(c -> c.player.getInventory().getSelectedSlot());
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
			check(SurvivalFlyClient.TOGGLE.getCategory() == SurvivalFlyClient.CATEGORY, "Toggle Flight sits in its own Survival Fly key category");

			comboF(context);
			check(server(sp).mayfly, "Ctrl+Alt+F turns flight on (server)");
			context.takeScreenshot("survivalfly-chat-on");
			check(context.computeOnClient(c -> c.player.getAbilities().mayfly), "Ctrl+Alt+F turns flight on (client)");
			check(context.computeOnClient(c -> c.player.getOffhandItem().isEmpty()), "Ctrl+Alt+F does not swap hands");

			// default setting: on the ground the wheel still picks hotbar slots
			int s0 = slot(context);
			scroll(context, 1);
			check(slot(context) != s0, "default: on the ground the wheel changes the hotbar slot");
			check(near(SurvivalFlyClient.speed(), 0.05f), "default: on the ground the wheel leaves flight speed alone");
			scroll(context, -1);

			// take off: double tap jump, then hold jump to climb
			context.getInput().holdKeyFor(o -> o.keyJump, 2);
			context.waitTicks(2);
			context.getInput().holdKeyFor(o -> o.keyJump, 2);
			context.getInput().holdKeyFor(o -> o.keyJump, 15);
			context.waitTicks(10);
			state(context, sp, "after climbing");
			check(server(sp).flying, "player is flying");

			int s1 = slot(context);
			scroll(context, 4);
			check(near(SurvivalFlyClient.speed(), 0.07f), "Spectator step: 4 notches up = 0.05 + 4 x 0.005 = 0.07, got " + SurvivalFlyClient.speed());
			check(near(server(sp).getFlyingSpeed(), 0.07f), "server speed matches");
			check(near(context.computeOnClient(c -> c.player.getAbilities().getFlyingSpeed()), 0.07f), "client speed matches");
			check(slot(context) == s1, "scrolling while flying leaves the hotbar alone");
			context.takeScreenshot("survivalfly-speed-35");
			scroll(context, 40);
			check(near(SurvivalFlyClient.speed(), 0.2f), "Spectator maximum: stops at 0.2 (100%)");
			scroll(context, -50);
			check(SurvivalFlyClient.speed() == 0f, "scroll down: stops at 0");
			check(server(sp).getFlyingSpeed() == 0f, "0 means no movement");
			context.getInput().holdKeyFor(InputConstants.KEY_W, 20);
			double y0 = context.computeOnClient(c -> c.player.getY());
			double x0 = context.computeOnClient(c -> c.player.getX() + c.player.getZ());
			context.getInput().holdKeyFor(InputConstants.KEY_W, 20);
			double moved = Math.abs(context.computeOnClient(c -> c.player.getX() + c.player.getZ()) - x0);
			check(moved < 0.01, "at 0 holding W does not move the player, moved " + moved);
			check(Math.abs(context.computeOnClient(c -> c.player.getY()) - y0) < 0.01, "at 0 the player stays in the air");
			scroll(context, 10);
			check(near(SurvivalFlyClient.speed(), 0.05f), "10 notches back up = default 0.05 (25%)");

			comboF(context);
			check(!server(sp).mayfly && !server(sp).flying, "Ctrl+Alt+F again turns flight off and the player drops");
			context.takeScreenshot("survivalfly-chat-off");
			context.waitTicks(40);
			check(context.computeOnClient(c -> c.player.onGround()), "player fell back to the ground");

			// plain F still swaps hands while Ctrl + Alt is required
			context.getInput().pressKey(InputConstants.KEY_F);
			context.waitTicks(5);
			check(context.computeOnClient(c -> !c.player.getOffhandItem().isEmpty()), "plain F still swaps hands");
			check(!server(sp).mayfly, "plain F (shared with swap hands) does not toggle flight");

			// setting: wheel controls speed whenever flight is on (also on the ground)
			context.runOnClient(c -> SurvivalFlyConfig.speedScroll = SurvivalFlyConfig.SpeedScroll.WHILE_FLIGHT_ON);
			comboF(context);
			check(server(sp).mayfly, "flight back on");
			int s2 = slot(context);
			scroll(context, 2);
			check(near(SurvivalFlyClient.speed(), 0.06f), "setting on: wheel changes speed on the ground");
			check(slot(context) == s2, "setting on: hotbar unchanged");
			scroll(context, -2);
			context.runOnClient(c -> SurvivalFlyConfig.speedScroll = SurvivalFlyConfig.SpeedScroll.WHILE_FLYING);
			comboF(context);
			check(!server(sp).mayfly, "flight off");

			// rebind: any free key works alone (G is taken by another bind in 26.4, so pick one nothing else uses)
			int free = context.computeOnClient(c -> {
				for (int k : new int[] {InputConstants.KEY_V, InputConstants.KEY_B, InputConstants.KEY_N, InputConstants.KEY_M,
						InputConstants.KEY_J, InputConstants.KEY_K, InputConstants.KEY_U, InputConstants.KEY_Y, InputConstants.KEY_H}) {
					SurvivalFlyClient.TOGGLE.setKey(InputConstants.Type.KEYBOARD.getOrCreate(k));
					net.minecraft.client.KeyMapping.resetMapping();
					if (!SurvivalFlyClient.keyShared(c)) return k;
				}
				return -1;
			});
			check(free != -1, "found a free key: " + free);
			context.getInput().pressKey(free);
			context.waitTicks(5);
			check(server(sp).mayfly, "rebound to a free key: that key alone turns flight on");
			context.getInput().pressKey(free);
			context.waitTicks(5);
			check(!server(sp).mayfly, "the same key alone turns flight off");
			// a rebound key that another bind also uses needs Ctrl + Alt, like F
			context.runOnClient(c -> { SurvivalFlyClient.TOGGLE.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_G)); net.minecraft.client.KeyMapping.resetMapping(); });
			check(context.computeOnClient(SurvivalFlyClient::keyShared), "G is shared with another bind");

			// Control + Option on a Mac arrives as the physical Control and Alt keys: use the right-hand ones here
			context.runOnClient(c -> { SurvivalFlyClient.TOGGLE.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_F)); net.minecraft.client.KeyMapping.resetMapping(); });
			context.getInput().holdKey(InputConstants.KEY_RCONTROL);
			context.getInput().holdKey(InputConstants.KEY_RALT);
			context.getInput().pressKey(InputConstants.KEY_F);
			context.getInput().releaseKey(InputConstants.KEY_RALT);
			context.getInput().releaseKey(InputConstants.KEY_RCONTROL);
			context.waitTicks(5);
			check(server(sp).mayfly, "right Ctrl + right Alt + F turns flight on");
			comboF(context);
			check(!server(sp).mayfly, "and off again");

			// menus
			context.setScreen(() -> new SurvivalFlyScreen(null));
			context.waitTicks(5);
			context.takeScreenshot("survivalfly-settings");
			context.runOnClient(c -> c.gui.setScreen(new KeyBindsScreen(null, c.options)));
			context.waitTicks(5);
			context.getInput().setCursorPos(640, 360);
			for (int i = 0; i < 20; i++) { context.getInput().scroll(-100); context.waitTicks(1); }
			context.waitTicks(10);
			context.takeScreenshot("survivalfly-keybinds");
			context.setScreen(() -> null);
		}
	}
}
