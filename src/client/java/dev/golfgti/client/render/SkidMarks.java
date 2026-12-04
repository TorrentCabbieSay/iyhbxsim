package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.client.config.GolfGtiConfig;
import dev.golfgti.entity.GolfEntity;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * What tyres leave on the road: rubber from sliding and spinning, which fades and is gone after a minute, and the
 * tread printed in blood by tyres that have been through it, which dries darker and lasts three minutes, or one in
 * the rain.
 */
public final class SkidMarks {
	private static final int LIFETIME = 1200;
	private static final int BLOOD_LIFETIME = 3600;
	private static final int LIMIT = 3000;
	private static final float HALF_WIDTH = 0.11f;
	/** Blocks of road for one repeat of the tread. */
	private static final float REPEAT = 0.5f;

	/** One stretch of mark: the two ends of its left and right edges, when it was laid, how far along the tread it is, how hard it was laid and the light on it. */
	private record Segment(float x0l, float z0l, float x0r, float z0r, float y0, float x1l, float z1l, float x1r, float z1r, float y1, long born,
			float v0, float v1, float strength, int light) {
	}

	/** Where a wheel last left a mark, so that the next one joins on to it. */
	private static final class Trail {
		final double[] x = new double[4];
		final double[] y = new double[4];
		final double[] z = new double[4];
		final long[] time = new long[4];
		final float[] nx = new float[4];
		final float[] nz = new float[4];
		final float[] along = new float[4];
	}

	/** The marks of one kind, oldest first. */
	private static final class Layer {
		final Identifier texture;
		final float lift;
		final ArrayDeque<Segment> segments = new ArrayDeque<>();
		final Map<GolfEntity, Trail> trails = new WeakHashMap<>();

		Layer(String texture, float lift) {
			this.texture = GolfGti.id(texture);
			this.lift = lift;
		}

		void clear() {
			this.segments.clear();
			this.trails.clear();
		}
	}

	private static final Layer RUBBER = new Layer("textures/effect/skid.png", 0.01f);
	private static final Layer BLOOD = new Layer("textures/effect/blood_track.png", 0.014f);
	private static ClientWorld world;

	private SkidMarks() {
	}

	/** The skid-mark setting trades how long marks last and how many are kept for drawing cost. */
	private static int lifetime(Layer layer) {
		int full = layer == BLOOD ? world != null && world.isRaining() ? BLOOD_LIFETIME / 3 : BLOOD_LIFETIME : LIFETIME;
		return switch (GolfGtiConfig.get().skidMarks) {
			case OFF -> 1;
			case LOW -> full / 4;
			default -> full;
		};
	}

	private static int limit() {
		return GolfGtiConfig.get().skidMarks == GolfGtiConfig.Density.LOW ? LIMIT / 5 : LIMIT;
	}

	public static void register() {
		WorldRenderEvents.AFTER_ENTITIES.register(SkidMarks::render);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			world = null;
			RUBBER.clear();
			BLOOD.clear();
		});
	}

	public static void mark(GolfEntity car, int wheel, double x, double y, double z) {
		mark(RUBBER, car, wheel, x, y, z, MathHelper.clamp(0.45f + Math.abs(car.getSpeed()) / 25f, 0.45f, 1f));
	}

	/** The print of a tyre with this much blood on it (0 to 1). */
	public static void markBlood(GolfEntity car, int wheel, double x, double y, double z, float blood) {
		mark(BLOOD, car, wheel, x, y, z, MathHelper.clamp(blood * 1.3f, 0.05f, 1f));
	}

	private static void mark(Layer layer, GolfEntity car, int wheel, double x, double y, double z, float strength) {
		GolfGtiConfig.Density density = GolfGtiConfig.get().skidMarks;
		if (density == GolfGtiConfig.Density.OFF || !(car.getWorld() instanceof ClientWorld now)) {
			return;
		}
		if (now != world) {
			world = now;
			RUBBER.clear();
			BLOOD.clear();
		}
		long time = now.getTime();
		Trail trail = layer.trails.computeIfAbsent(car, key -> new Trail());
		double dx = x - trail.x[wheel];
		double dz = z - trail.z[wheel];
		double length = Math.sqrt(dx * dx + dz * dz);
		boolean joins = time - trail.time[wheel] <= 2 && length < 4 && Math.abs(y - trail.y[wheel]) < 0.6;
		if (joins && length < 0.05) {
			return;
		}
		// The edge runs across the direction of travel
		float nx = length > 1.0e-3 ? (float) (-dz / length) * HALF_WIDTH : trail.nx[wheel];
		float nz = length > 1.0e-3 ? (float) (dx / length) * HALF_WIDTH : trail.nz[wheel];
		if (joins) {
			float px = trail.nx[wheel] == 0f && trail.nz[wheel] == 0f ? nx : trail.nx[wheel];
			float pz = trail.nx[wheel] == 0f && trail.nz[wheel] == 0f ? nz : trail.nz[wheel];
			float v0 = trail.along[wheel] / REPEAT;
			trail.along[wheel] += (float) length;
			int light = WorldRenderer.getLightmapCoordinates(now, BlockPos.ofFloored(x, y + 0.2, z));
			layer.segments.addLast(new Segment(
					(float) trail.x[wheel] + px, (float) trail.z[wheel] + pz, (float) trail.x[wheel] - px, (float) trail.z[wheel] - pz, (float) trail.y[wheel],
					(float) x + nx, (float) z + nz, (float) x - nx, (float) z - nz, (float) y, time, v0, trail.along[wheel] / REPEAT, strength, light));
			if (layer.segments.size() > limit()) {
				layer.segments.removeFirst();
			}
		}
		trail.x[wheel] = x;
		trail.y[wheel] = y;
		trail.z[wheel] = z;
		trail.time[wheel] = time;
		trail.nx[wheel] = joins ? nx : 0f;
		trail.nz[wheel] = joins ? nz : 0f;
		if (!joins) {
			trail.along[wheel] = 0f;
		}
	}

	private static void render(WorldRenderContext context) {
		if (context.world() != world || RUBBER.segments.isEmpty() && BLOOD.segments.isEmpty()) {
			return;
		}
		long time = world.getTime();
		for (Layer layer : new Layer[] {RUBBER, BLOOD}) {
			int total = lifetime(layer);
			while (!layer.segments.isEmpty() && time - layer.segments.peekFirst().born > total) {
				layer.segments.removeFirst();
			}
		}
		VertexConsumerProvider consumers = context.consumers();
		if (consumers == null || RUBBER.segments.isEmpty() && BLOOD.segments.isEmpty()) {
			return;
		}
		Vec3d camera = context.camera().getPos();
		MatrixStack matrices = context.matrixStack() != null ? context.matrixStack() : new MatrixStack();
		matrices.push();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		Matrix4f matrix = matrices.peek().getPositionMatrix();
		MatrixStack.Entry entry = matrices.peek();
		for (Layer layer : new Layer[] {RUBBER, BLOOD}) {
			if (layer.segments.isEmpty()) {
				continue;
			}
			VertexConsumer consumer = consumers.getBuffer(RenderLayer.getEntityTranslucent(layer.texture));
			int total = lifetime(layer);
			for (Segment s : layer.segments) {
				if (camera.squaredDistanceTo(s.x1l, s.y1, s.z1l) > 96 * 96) {
					continue;
				}
				float age = (time - s.born) / (float) total;
				float fade = Math.min(1f, (1f - age) * 4f);
				int alpha = (int) (255f * (layer == BLOOD ? 0.9f : 0.8f) * s.strength * fade);
				// Blood dries darker
				int tone = layer == BLOOD ? (int) (255f * (1f - 0.45f * Math.min(1f, age * 2f))) : 255;
				float y0 = s.y0 + layer.lift;
				float y1 = s.y1 + layer.lift;
				consumer.vertex(matrix, s.x0l, y0, s.z0l).color(tone, tone, tone, alpha).texture(0f, s.v0).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
				consumer.vertex(matrix, s.x1l, y1, s.z1l).color(tone, tone, tone, alpha).texture(0f, s.v1).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
				consumer.vertex(matrix, s.x1r, y1, s.z1r).color(tone, tone, tone, alpha).texture(1f, s.v1).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
				consumer.vertex(matrix, s.x0r, y0, s.z0r).color(tone, tone, tone, alpha).texture(1f, s.v0).overlay(OverlayTexture.DEFAULT_UV).light(s.light).normal(entry, 0f, 1f, 0f);
			}
		}
		matrices.pop();
	}
}
