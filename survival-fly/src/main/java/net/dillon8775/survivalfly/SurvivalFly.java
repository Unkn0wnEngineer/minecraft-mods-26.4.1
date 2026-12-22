package net.dillon8775.survivalfly;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;

/**
 * Server side of Survival Fly. The server owns the flight state, so flight and fall damage behave the same in
 * singleplayer and on a server that has the mod.
 *
 * ON: the player may fly like in Creative (double tap jump). Vanilla skips fall damage for any player allowed to fly.
 * OFF: flight is removed at once, the player drops, and normal fall damage applies from that point.
 * Speed: 0 to 100 percent. 30 percent is vanilla Creative speed, 0 stops all movement in the air.
 */
public class SurvivalFly implements ModInitializer {
	public static final String MOD_ID = "survivalfly";
	public static final int DEFAULT_SPEED = 30;
	public static final float VANILLA_FLY_SPEED = 0.05f;

	private static final Set<UUID> ENABLED = new HashSet<>();
	private static final Set<UUID> MANAGED = new HashSet<>();
	private static final Map<UUID, Integer> SPEED = new HashMap<>();

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(FlightPayloads.ToggleFlight.TYPE, FlightPayloads.ToggleFlight.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(FlightPayloads.FlightSpeed.TYPE, FlightPayloads.FlightSpeed.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(FlightPayloads.ToggleFlight.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			player.level().getServer().execute(() -> {
				setSpeed(player, payload.speed());
				boolean on = !isEnabled(player);
				setEnabled(player, on);
				player.sendOverlayMessage(Component.translatable(on ? "survivalfly.flight.on" : "survivalfly.flight.off"));
			});
		});
		ServerPlayNetworking.registerGlobalReceiver(FlightPayloads.FlightSpeed.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			player.level().getServer().execute(() -> setSpeed(player, payload.speed()));
		});

		// Keeps flight in place through respawns, dimension changes and game mode switches.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) apply(player);
		});
	}

	public static boolean isEnabled(Player player) {
		return ENABLED.contains(player.getUUID());
	}

	public static int getSpeed(Player player) {
		return SPEED.getOrDefault(player.getUUID(), DEFAULT_SPEED);
	}

	public static float flyingSpeedFor(int percent) {
		return VANILLA_FLY_SPEED * clamp(percent) / DEFAULT_SPEED;
	}

	public static int clamp(int percent) {
		return Math.max(0, Math.min(100, percent));
	}

	public static void setEnabled(Player player, boolean on) {
		if (on) ENABLED.add(player.getUUID());
		else ENABLED.remove(player.getUUID());
		apply(player);
	}

	public static void setSpeed(Player player, int percent) {
		SPEED.put(player.getUUID(), clamp(percent));
		apply(player);
	}

	private static boolean survival(Player player) {
		return !player.isCreative() && !player.isSpectator();
	}

	/** Brings the player's abilities in line with their Survival Fly state. */
	public static void apply(Player player) {
		UUID id = player.getUUID();
		Abilities abilities = player.getAbilities();
		if (isEnabled(player) && survival(player)) {
			float target = flyingSpeedFor(getSpeed(player));
			if (!abilities.mayfly || abilities.getFlyingSpeed() != target) {
				abilities.mayfly = true;
				abilities.setFlyingSpeed(target);
				player.onUpdateAbilities();
			}
			MANAGED.add(id);
		} else if (MANAGED.remove(id)) {
			if (survival(player)) {
				abilities.mayfly = false;
				abilities.flying = false;
			}
			abilities.setFlyingSpeed(VANILLA_FLY_SPEED);
			player.onUpdateAbilities();
		}
	}
}
