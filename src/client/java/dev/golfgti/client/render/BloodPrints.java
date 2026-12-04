package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.client.config.GolfGtiConfig;
import dev.golfgti.entity.BloodTracks;
import dev.golfgti.net.BloodTrackPayload;
import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Draws the tread that bloodied tyres have printed on the road. The server lays the prints and tells every client
 * of them, so they are the same for everyone and are still there after leaving and coming back; they dry darker
 * with age and fade out at the end of their ten minutes.
 */
public final class BloodPrints {
	private static final Identifier TEXTURE = GolfGti.id("textures/effect/blood_track.png");
	private static final float HALF_WIDTH = 0.11f;
	/** Blocks of road for one repeat of the tread. */
	private static final float REPEAT = 0.5f;

	/** A stretch of print with its edges worked out; the light on it is looked up when it first comes into view. */
	private static final class Print {
		final float x0l, z0l, x0r, z0r, x1l, z1l, x1r, z1r, y, v0, v1, strength;
		long born;
		int light = -1;

		Print(BloodTracks.Segment s) {
			float dx = s.x1() - s.x0();
			float dz = s.z1() - s.z0();
			float length = (float) Math.sqrt(dx * dx + dz * dz);
			// The edges run across the way the wheel went
			float nx = length > 1.0e-4f ? -dz / length * HALF_WIDTH : HALF_WIDTH;
			float nz = length > 1.0e-4f ? dx / length * HALF_WIDTH : 0f;
			this.x0l = s.x0() + nx;
			this.z0l = s.z0() + nz;
			this.x0r = s.x0() - nx;
			this.z0r = s.z0() - nz;
			this.x1l = s.x1() + nx;
			this.z1l = s.z1() + nz;
			this.x1r = s.x1() - nx;
			this.z1r = s.z1() - nz;
			this.y = s.y();
			this.v0 = s.along() / REPEAT;
			this.v1 = (s.along() + length) / REPEAT;
			this.strength = s.strength();
			this.born = s.born();
		}
	}

	private static final ArrayDeque<Print> prints = new ArrayDeque<>();
	private static long rained;

	private BloodPrints() {
	}

	public static void register() {
		WorldRenderEvents.AFTER_ENTITIES.register(BloodPrints::render);
		ClientPlayNetworking.registerGlobalReceiver(BloodTrackPayload.ID, (payload, context) -> receive(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> prints.clear());
	}

	private static void receive(BloodTrackPayload payload) {
		if (payload.reset()) {
			prints.clear();
		}
		for (BloodTracks.Segment segment : payload.segments()) {
			prints.addLast(new Print(segment));
		}
	}

	private static void render(WorldRenderContext context) {
		ClientWorld world = context.world();
		if (prints.isEmpty() || world == null || GolfGtiConfig.get().skidMarks == GolfGtiConfig.Density.OFF) {
			return;
		}
		long time = world.getTime();
		if (world.isRaining() && time / 20 != rained) {
			// Rain washes them off here as fast as the server has it do
			long seconds = rained == 0 ? 1 : Math.min(60, time / 20 - rained);
			for (Print print : prints) {
				print.born -= BloodTracks.RAIN_AGEING * seconds;
			}
		}
		rained = time / 20;
		while (!prints.isEmpty() && time - prints.peekFirst().born > BloodTracks.LIFETIME) {
			prints.removeFirst();
		}
		VertexConsumerProvider consumers = context.consumers();
		if (consumers == null || prints.isEmpty()) {
			return;
		}
		// The low setting keeps only the freshest quarter
		float total = GolfGtiConfig.get().skidMarks == GolfGtiConfig.Density.LOW ? BloodTracks.LIFETIME / 4f : BloodTracks.LIFETIME;
		Vec3d camera = context.camera().getPos();
		MatrixStack matrices = context.matrixStack() != null ? context.matrixStack() : new MatrixStack();
		matrices.push();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		MatrixStack.Entry entry = matrices.peek();
		Matrix4f matrix = entry.getPositionMatrix();
		VertexConsumer consumer = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEXTURE));
		BlockPos.Mutable pos = new BlockPos.Mutable();
		for (Print s : prints) {
			float age = (time - s.born) / total;
			if (age >= 1f || camera.squaredDistanceTo(s.x1l, s.y, s.z1l) > 96 * 96) {
				continue;
			}
			if (s.light < 0) {
				pos.set(s.x1l, s.y + 0.2, s.z1l);
				if (!world.isChunkLoaded(pos)) {
					continue;
				}
				s.light = WorldRenderer.getLightmapCoordinates(world, pos);
			}
			int alpha = (int) (255f * 0.9f * s.strength * Math.min(1f, (1f - age) * 4f));
			// Blood dries darker
			int tone = (int) (255f * (1f - 0.45f * Math.min(1f, age * 6f)));
			float y = s.y + 0.014f;
			consumer.vertex(matrix, s.x0l, y, s.z0l).color(tone, tone, tone, alpha).texture(0f, s.v0).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
			consumer.vertex(matrix, s.x1l, y, s.z1l).color(tone, tone, tone, alpha).texture(0f, s.v1).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
			consumer.vertex(matrix, s.x1r, y, s.z1r).color(tone, tone, tone, alpha).texture(1f, s.v1).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
			consumer.vertex(matrix, s.x0r, y, s.z0r).color(tone, tone, tone, alpha).texture(1f, s.v0).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
		}
		matrices.pop();
	}
}
