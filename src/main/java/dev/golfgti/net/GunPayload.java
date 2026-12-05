package dev.golfgti.net;

import dev.golfgti.GolfGti;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * What the hands do with the gun held: the attack button ({@link #TRIGGER}: fire, or work the shotgun's slide), a
 * round into it ({@link #LOAD}), and for the revolver the thumb on the hammer ({@link #COCK}) and the cylinder swung
 * back in ({@link #CLOSE}).
 */
public record GunPayload(int action) implements CustomPayload {
	public static final int TRIGGER = 0;
	public static final int LOAD = 1;
	public static final int COCK = 2;
	public static final int CLOSE = 3;
	public static final CustomPayload.Id<GunPayload> ID = new CustomPayload.Id<>(GolfGti.id("gun"));
	public static final PacketCodec<RegistryByteBuf, GunPayload> CODEC = PacketCodec.of(GunPayload::write, GunPayload::read);

	private static GunPayload read(RegistryByteBuf buf) {
		return new GunPayload(buf.readByte());
	}

	private void write(RegistryByteBuf buf) {
		buf.writeByte(this.action);
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
