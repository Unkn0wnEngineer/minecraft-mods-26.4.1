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
import net.minecraft.ChatFormatting;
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
 * Speed: the Spectator mode scale. 0.05 is the vanilla default, 0.2 the maximum, 0 stops all movement in the air.
 */
public class SurvivalFly implements ModInitializer {
	public static final String MOD_ID = "survivalfly";
	public static final float DEFAULT_SPEED = 0.05f;
	public static final float MAX_SPEED = 0.2f;
	/** Spectator mode's change per mouse wheel notch. */
	public static final float SPEED_STEP = 0.005f;

	private static final Set<UUID> ENABLED = new HashSet<>();
	private static final Set<UUID> MANAGED = new HashSet<>();
	private static final Map<UUID, Float> SPEED = new HashMap<>();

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
				player.sendSystemMessage(on
						? Component.literal("Flight On").withStyle(ChatFormatting.GREEN)
						: Component.literal("Flight Off").withStyle(ChatFormatting.RED));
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

	public static float getSpeed(Player player) {
		return SPEED.getOrDefault(player.getUUID(), DEFAULT_SPEED);
	}

	public static float clamp(float speed) {
		if (Float.isNaN(speed)) return DEFAULT_SPEED;
		return Math.clamp(speed, 0.0f, MAX_SPEED);
	}

	/** Speed as a share of the maximum, for display. 0.05 shows as 25%. */
	public static String percent(float speed) {
		long tenths = Math.round(speed / MAX_SPEED * 1000.0);
		return tenths % 10 == 0 ? Long.toString(tenths / 10) : (tenths / 10) + "." + (tenths % 10);
	}

	public static void setEnabled(Player player, boolean on) {
		if (on) ENABLED.add(player.getUUID());
		else ENABLED.remove(player.getUUID());
		apply(player);
	}

	public static void setSpeed(Player player, float speed) {
		SPEED.put(player.getUUID(), clamp(speed));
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
			float target = getSpeed(player);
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
			abilities.setFlyingSpeed(DEFAULT_SPEED);
			player.onUpdateAbilities();
		}
	}
}
