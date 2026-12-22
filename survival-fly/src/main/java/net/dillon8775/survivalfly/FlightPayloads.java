package net.dillon8775.survivalfly;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server messages. Both carry the player's current speed setting (0 to 100). */
public final class FlightPayloads {
	private FlightPayloads() { }

	public record ToggleFlight(int speed) implements CustomPacketPayload {
		public static final Type<ToggleFlight> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SurvivalFly.MOD_ID, "toggle_flight"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ToggleFlight> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, ToggleFlight::speed, ToggleFlight::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public record FlightSpeed(int speed) implements CustomPacketPayload {
		public static final Type<FlightSpeed> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SurvivalFly.MOD_ID, "flight_speed"));
		public static final StreamCodec<RegistryFriendlyByteBuf, FlightSpeed> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, FlightSpeed::speed, FlightSpeed::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
}
