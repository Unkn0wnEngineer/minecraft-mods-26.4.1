package net.dillon8775.survivalfly;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server messages. Both carry the player's flying speed (0.0 to 0.2, the same scale Spectator mode uses). */
public final class FlightPayloads {
	private FlightPayloads() { }

	public record ToggleFlight(float speed) implements CustomPacketPayload {
		public static final Type<ToggleFlight> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SurvivalFly.MOD_ID, "toggle_flight"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ToggleFlight> CODEC =
				StreamCodec.composite(ByteBufCodecs.FLOAT, ToggleFlight::speed, ToggleFlight::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public record FlightSpeed(float speed) implements CustomPacketPayload {
		public static final Type<FlightSpeed> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SurvivalFly.MOD_ID, "flight_speed"));
		public static final StreamCodec<RegistryFriendlyByteBuf, FlightSpeed> CODEC =
				StreamCodec.composite(ByteBufCodecs.FLOAT, FlightSpeed::speed, FlightSpeed::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
}
