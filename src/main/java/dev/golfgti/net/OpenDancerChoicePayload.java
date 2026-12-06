package dev.golfgti.net;

import dev.golfgti.GolfGti;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * The VIP room's dancer has been asked who is to dance: the client shows the choice. The names are those of
 * the looks, in their order; lingerie is offered only where the world allows it. The guest is shown how well she
 * knows him ({@link dev.golfgti.village.Familiarity}) and what she asks of him for a touch; the server charges its own price.
 */
public record OpenDancerChoicePayload(int dancer, int look, int costume, boolean adult, List<String> names, int tier, int touchPrice) implements CustomPayload {
	public static final CustomPayload.Id<OpenDancerChoicePayload> ID = new CustomPayload.Id<>(GolfGti.id("open_dancer_choice"));
	public static final PacketCodec<RegistryByteBuf, OpenDancerChoicePayload> CODEC = PacketCodec.of(OpenDancerChoicePayload::write, OpenDancerChoicePayload::read);

	private static void write(OpenDancerChoicePayload payload, RegistryByteBuf buf) {
		buf.writeVarInt(payload.dancer);
		buf.writeVarInt(payload.look);
		buf.writeVarInt(payload.costume);
		buf.writeBoolean(payload.adult);
		buf.writeVarInt(payload.names.size());
		for (String name : payload.names) {
			buf.writeString(name);
		}
		buf.writeVarInt(payload.tier);
		buf.writeVarInt(payload.touchPrice);
	}

	private static OpenDancerChoicePayload read(RegistryByteBuf buf) {
		int dancer = buf.readVarInt();
		int look = buf.readVarInt();
		int costume = buf.readVarInt();
		boolean adult = buf.readBoolean();
		int count = buf.readVarInt();
		List<String> names = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			names.add(buf.readString());
		}
		return new OpenDancerChoicePayload(dancer, look, costume, adult, names, buf.readVarInt(), buf.readVarInt());
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
