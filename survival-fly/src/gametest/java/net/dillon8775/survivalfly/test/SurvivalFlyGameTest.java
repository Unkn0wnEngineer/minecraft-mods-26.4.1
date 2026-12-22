package net.dillon8775.survivalfly.test;

import net.dillon8775.survivalfly.SurvivalFly;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

public class SurvivalFlyGameTest {
	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) throw new GameTestAssertException(Component.literal(message), (int) helper.getTick());
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 1.0e-6f;
	}

	@GameTest
	public void toggleGrantsAndRemovesFlight(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		check(helper, !player.getAbilities().mayfly, "survival player starts without flight");
		SurvivalFly.setEnabled(player, true);
		check(helper, player.getAbilities().mayfly, "flight on: player may fly");
		check(helper, near(player.getAbilities().getFlyingSpeed(), 0.05f), "default is the vanilla speed (0.05), got " + player.getAbilities().getFlyingSpeed());
		player.getAbilities().flying = true;
		SurvivalFly.setEnabled(player, false);
		check(helper, !player.getAbilities().mayfly, "flight off: player may not fly");
		check(helper, !player.getAbilities().flying, "flight off: player stops flying and drops");
		check(helper, near(player.getAbilities().getFlyingSpeed(), 0.05f), "flight off: speed back to vanilla");
		helper.succeed();
	}

	@GameTest
	public void speedUsesSpectatorScale(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SurvivalFly.setEnabled(player, true);
		SurvivalFly.setSpeed(player, 0.2f);
		check(helper, near(player.getAbilities().getFlyingSpeed(), 0.2f), "maximum is Spectator's 0.2");
		SurvivalFly.setSpeed(player, 0.0f);
		check(helper, player.getAbilities().getFlyingSpeed() == 0f, "0 halts movement");
		SurvivalFly.setSpeed(player, 5.0f);
		check(helper, near(SurvivalFly.getSpeed(player), 0.2f), "speed is capped at 0.2");
		SurvivalFly.setSpeed(player, -1.0f);
		check(helper, SurvivalFly.getSpeed(player) == 0f, "speed is floored at 0");
		check(helper, SurvivalFly.percent(0.05f).equals("25"), "0.05 shows as 25%");
		check(helper, SurvivalFly.percent(0.055f).equals("27.5"), "0.055 shows as 27.5%");
		SurvivalFly.setEnabled(player, false);
		helper.succeed();
	}

	@GameTest
	public void noFallDamageWhileOn(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SurvivalFly.setEnabled(player, true);
		float before = player.getHealth();
		player.causeFallDamage(30.0, 1.0f, player.damageSources().fall());
		check(helper, player.getHealth() == before, "no fall damage while flight is on");
		SurvivalFly.setEnabled(player, false);
		player.causeFallDamage(30.0, 1.0f, player.damageSources().fall());
		check(helper, player.getHealth() < before, "fall damage returns once flight is off");
		helper.succeed();
	}
}
