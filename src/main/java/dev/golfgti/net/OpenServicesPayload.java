package dev.golfgti.net;

import dev.golfgti.GolfGti;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * A woman of the street has been asked what she offers: the client shows her list, with prices as the tier says
 * she knows the guest ({@link dev.golfgti.village.Familiarity}). The server charges its own price.
 */
public record OpenServicesPayload(int walker, int tier) implements CustomPayload {
	public static final CustomPayload.Id<OpenServicesPayload> ID = new CustomPayload.Id<>(GolfGti.id("open_services"));
	public static final PacketCodec<RegistryByteBuf, OpenServicesPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.VAR_INT, OpenServicesPayload::walker, PacketCodecs.VAR_INT, OpenServicesPayload::tier, OpenServicesPayload::new);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
