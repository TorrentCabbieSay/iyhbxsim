package dev.golfgti.client.render;

import java.util.HashMap;
import java.util.Map;

import dev.golfgti.GolfGti;
import dev.golfgti.village.Kink;
import dev.golfgti.village.Play;
import dev.golfgti.village.Restraint;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

/**
 * What play leaves on a villager or a dancer: a collar at the neck, the red of a hand on the buttocks, and words on the
 * skin. The model is drawn once more with a transparent sheet of the same layout in which only those places are painted (at
 * eight times the resolution, so that the words can be read); the sheet is made when it is first needed and kept.
 */
public class MarkLayer<T extends LivingEntity, M extends EntityModel<T>> extends FeatureRenderer<T, M> {
	private static final int SCALE = 8;
	private static final int SIZE = 64 * SCALE;
	private static final int WAX_RED = argb(230, 150, 18, 38);
	private static final Map<String, Identifier> SHEETS = new HashMap<>();

	private final boolean dancer;

	public MarkLayer(FeatureRendererContext<T, M> context, boolean dancer) {
		super(context);
		this.dancer = dancer;
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, T entity, float limbAngle, float limbDistance, float tickDelta,
			float animationProgress, float headYaw, float headPitch) {
		if (entity.isInvisible() || entity.isBaby()) {
			return;
		}
		boolean collar = entity.getAttachedOrElse(Play.COLLAR, 0) != 0;
		int gear = entity.getAttachedOrElse(Kink.GEAR, 0);
		boolean skin = Play.bare(entity);
		int mark = skin ? entity.getAttachedOrElse(Play.MARK, 0) : 0;
		String writing = skin ? entity.getAttached(Play.WRITING) : null;
		int wax = skin ? entity.getAttachedOrElse(Kink.WAX, 0) : 0;
		if (!skin) {
			gear &= ~Restraint.CLAMPS;
		}
		if (!collar && mark == 0 && writing == null && gear == 0 && wax == 0) {
			return;
		}
		Identifier sheet = sheet(this.dancer, collar, mark, writing == null ? "" : writing, gear, wax);
		getContextModel().render(matrices, consumers.getBuffer(RenderLayer.getEntityTranslucent(sheet)), light, OverlayTexture.DEFAULT_UV);
	}

	private static Identifier sheet(boolean dancer, boolean collar, int mark, String writing, int gear, int wax) {
		String key = (dancer ? "d" : "c") + (collar ? 1 : 0) + mark + gear + "w" + wax + writing;
		return SHEETS.computeIfAbsent(key, k -> {
			NativeImage image = new NativeImage(NativeImage.Format.RGBA, SIZE, SIZE, true);
			paint(image, dancer, collar, mark, writing, gear, wax);
			Identifier id = GolfGti.id("generated/play_" + SHEETS.size());
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(image));
			return id;
		});
	}

	/** The rectangles of each place on the 64 by 64 skin: x, y, width, height; a second for the other side where there is one. */
	private static int[][] places(boolean dancer) {
		return dancer
				? new int[][] {{3, 20, 8, 5}, {25, 19, 6, 3}, {14, 20, 8, 5}, {38, 28, 4, 4, 52, 28}, {28, 36, 4, 6, 28, 36, 1}}
				: new int[][] {{20, 21, 8, 3}, {20, 24, 8, 4}, {32, 21, 8, 5}, {24, 39, 4, 4}, {4, 20, 4, 6}};
	}

	private static void paint(NativeImage image, boolean dancer, boolean collar, int mark, String writing, int gear, int wax) {
		paintPlay(image, dancer, gear, wax);
		if (mark > 0) {
			int alpha = 40 + 28 * mark;
			int red = argb(alpha, 205, 40, 50);
			if (dancer) {
				rect(image, 28, 25, 14, 7, red);
				rect(image, 42, 25, 14, 7, red);
			} else {
				rect(image, 14, 36, 14, 7, red);
			}
		}
		int[] words = Play.words(writing);
		int[][] places = places(dancer);
		for (int place = 0; place < Play.PLACES; place++) {
			if (words[place] < 0) {
				continue;
			}
			String text = Play.PHRASES[words[place]];
			int[] r = places[place];
			text(image, r[0], r[1], r[2], r[3], text, false);
			if (r.length >= 6) {
				// The other side: drawn as the box has it, which is turned about where it is mirrored
				text(image, r[4], r[5], r[2], r[3], text, r.length > 6);
			}
		}
		if (collar) {
			// A timing belt closed with a hose clamp, a tow-eye ring hanging from the front of it
			int x = dancer ? 0 : 16, w = dancer ? 22 : 24, y = dancer ? 19 : 20, front = dancer ? 6 : 23;
			band(image, x, y, w, 1, 30, 30, 34, 0);
			for (int px = x * SCALE; px < (x + w) * SCALE; px += 4) {
				for (int py = y * SCALE; py < (y + 1) * SCALE; py++) {
					image.setColor(px, py, argb(255, 12, 12, 14));
				}
			}
			band(image, front, y, 2, 1, 190, 196, 208, 0);
			disc(image, front * SCALE + SCALE, (y + 1) * SCALE + 3, 5, argb(255, 196, 202, 214), 2);
		}
	}

	/** Candle wax in drips on the chest, belly, back and thigh by how much there is, clamps on the chest, and the cloth on the head. */
	private static void paintPlay(NativeImage image, boolean dancer, int gear, int wax) {
		int[][] places = places(dancer);
		int[] order = {0, 1, 4, 2, 3};
		for (int i = 0; i < Math.min(wax, order.length); i++) {
			int[] r = places[order[i]];
			for (int k = 0; k < 4; k++) {
				int x = r[0] + (k * 3 + i) % Math.max(1, r[2] - 1);
				int y = r[1] + (k * 2 + i) % Math.max(1, r[3] - 1);
				rect(image, x, y, 2, 1 + k % 2, WAX_RED);
			}
		}
		if ((gear & Restraint.CLAMPS) != 0) {
			// Jump-lead clamps, one red and one black, each with its cable hanging
			int[] r = places[0];
			int y = r[1] + r[3] / 2;
			clamp(image, r[0] + 1, y, 190, 30, 36);
			clamp(image, r[0] + r[2] - 2, y, 36, 36, 42);
		}
		if ((gear & Restraint.BLINDFOLD) != 0) {
			// A strip of seat vinyl with red piping and stitching, a chrome slide at the side
			band(image, 0, 11, 32, 2, 44, 40, 52, 0);
			for (int px = 0; px < 32 * SCALE; px++) {
				image.setColor(px, 11 * SCALE, argb(255, 186, 50, 58));
				image.setColor(px, 13 * SCALE - 1, argb(255, 186, 50, 58));
				if (px % 6 < 3) {
					image.setColor(px, 11 * SCALE + 3, argb(255, 150, 146, 140));
					image.setColor(px, 13 * SCALE - 4, argb(255, 150, 146, 140));
				}
			}
			band(image, 20, 11, 1, 2, 200, 206, 218, 0);
		}
		if ((gear & Restraint.GAG) != 0) {
			// A gear-knob ball on a belt strap, red leather with a bright highlight
			band(image, 0, 14, 32, 1, 40, 42, 50, 0);
			for (int px = 0; px < 32 * SCALE; px++) {
				if (px % 5 < 2) {
					image.setColor(px, 14 * SCALE + 3, argb(255, 178, 34, 38));
				}
			}
			disc(image, 12 * SCALE, 15 * SCALE - 2, 13, argb(255, 162, 26, 38), 0);
			band(image, 20, 14, 2, 1, 200, 206, 218, 0);
		}
	}

	/** A strip of webbing or vinyl: shaded lighter along its top edge and darker along its bottom, with a faint twill. */
	private static void band(NativeImage image, int x, int y, int w, int h, int r, int g, int b, int unused) {
		int rows = h * SCALE;
		for (int py = 0; py < rows; py++) {
			float t = rows <= 1 ? 0f : (float) py / (rows - 1);
			float f = 1.18f - 0.42f * t;
			for (int px = x * SCALE; px < (x + w) * SCALE; px++) {
				float twill = ((px + py) / 2) % 4 == 0 ? 1.07f : 1f;
				image.setColor(px, y * SCALE + py, argb(255, clampc(r * f * twill), clampc(g * f * twill), clampc(b * f * twill)));
			}
		}
	}

	/** A round lump lit from the upper left: colour is ABGR; shine adds the bright spot. */
	private static void disc(NativeImage image, int cx, int cy, int radius, int colour, int shine) {
		for (int py = -radius; py <= radius; py++) {
			for (int px = -radius; px <= radius; px++) {
				float d = (float) Math.sqrt(px * px + py * py);
				if (d > radius || (shine == 2 && d < radius - 2.2f)) {
					continue;
				}
				float light = 1.25f - 0.6f * ((px + py + 2f * radius) / (4f * radius));
				if (shine == 0 && px + 4 > -radius / 2 && px < -radius / 4 && py < -radius / 4 && py > -radius / 2 - 2) {
					light = 1.9f;
				}
				int x = cx + px, yy = cy + py;
				if (x >= 0 && yy >= 0 && x < SIZE && yy < SIZE) {
					image.setColor(x, yy, shade(colour, light));
				}
			}
		}
	}

	/** One crocodile clamp: an insulated handle, a steel serrated jaw, a cable hanging from it. */
	private static void clamp(NativeImage image, int px, int py, int r, int g, int b) {
		int x = px * SCALE, y = py * SCALE;
		for (int dy = 0; dy < SCALE; dy++) {
			float f = 1.2f - 0.4f * dy / SCALE;
			for (int dx = 0; dx < SCALE; dx++) {
				boolean jaw = dx >= 5;
				boolean tooth = jaw && dx % 2 == 1 && dy > 1 && dy < SCALE - 1;
				int c = jaw ? (tooth ? argb(255, 96, 100, 110) : argb(255, 186, 192, 204)) : argb(255, clampc(r * f), clampc(g * f), clampc(b * f));
				image.setColor(x + dx, y + dy, c);
			}
		}
		for (int dy = SCALE; dy < SCALE + 12; dy++) {
			for (int dx = 1; dx < 3; dx++) {
				image.setColor(x + dx, y + dy, argb(255, clampc(r * (dx == 1 ? 1.15f : 0.8f)), clampc(g * (dx == 1 ? 1.15f : 0.8f)), clampc(b * (dx == 1 ? 1.15f : 0.8f))));
			}
		}
	}

	private static int clampc(float v) {
		return Math.max(0, Math.min(255, Math.round(v)));
	}

	private static int shade(int abgr, float f) {
		int a = abgr >>> 24, b = abgr >> 16 & 255, g = abgr >> 8 & 255, r = abgr & 255;
		return argb(a, clampc(r * f), clampc(g * f), clampc(b * f));
	}

	private static int argb(int a, int r, int g, int b) {
		// The image is stored as ABGR
		return a << 24 | b << 16 | g << 8 | r;
	}

	private static void rect(NativeImage image, int x, int y, int w, int h, int c) {
		for (int py = y * SCALE; py < (y + h) * SCALE; py++) {
			for (int px = x * SCALE; px < (x + w) * SCALE; px++) {
				image.setColor(px, py, c);
			}
		}
	}

	/** One line of words centred in a box of the skin, at two sheet pixels to a pixel of the font or one where it is too long. */
	private static void text(NativeImage image, int x, int y, int w, int h, String text, boolean flip) {
		int scale = text.length() <= w ? 2 : 1;
		int advance = 4 * scale;
		int chars = Math.min(text.length(), w * SCALE / advance);
		int width = chars * advance - scale;
		int left = x * SCALE + (w * SCALE - width) / 2;
		int top = y * SCALE + (h * SCALE - 5 * scale) / 2;
		int ink = argb(235, 30, 14, 26);
		for (int i = 0; i < chars; i++) {
			String[] glyph = glyph(text.charAt(i));
			for (int gy = 0; gy < 5; gy++) {
				for (int gx = 0; gx < 3; gx++) {
					if (glyph[gy].charAt(gx) != '1') {
						continue;
					}
					for (int sy = 0; sy < scale; sy++) {
						for (int sx = 0; sx < scale; sx++) {
							int px = left + i * advance + gx * scale + sx;
							if (flip) {
								px = x * SCALE + (w * SCALE - 1) - (px - x * SCALE);
							}
							image.setColor(px, top + gy * scale + sy, ink);
						}
					}
				}
			}
		}
	}

	private static final String[][] FONT = {
			{"010", "101", "111", "101", "101"}, {"110", "101", "110", "101", "110"}, {"011", "100", "100", "100", "011"}, {"110", "101", "101", "101", "110"},
			{"111", "100", "110", "100", "111"}, {"111", "100", "110", "100", "100"}, {"011", "100", "101", "101", "011"}, {"101", "101", "111", "101", "101"},
			{"111", "010", "010", "010", "111"}, {"001", "001", "001", "101", "010"}, {"101", "101", "110", "101", "101"}, {"100", "100", "100", "100", "111"},
			{"101", "111", "111", "101", "101"}, {"110", "101", "101", "101", "101"}, {"010", "101", "101", "101", "010"}, {"110", "101", "110", "100", "100"},
			{"010", "101", "101", "110", "011"}, {"110", "101", "110", "101", "101"}, {"011", "100", "010", "001", "110"}, {"111", "010", "010", "010", "010"},
			{"101", "101", "101", "101", "111"}, {"101", "101", "101", "101", "010"}, {"101", "101", "111", "111", "101"}, {"101", "101", "010", "101", "101"},
			{"101", "101", "010", "010", "010"}, {"111", "001", "010", "100", "111"}};
	private static final String[] BLANK = {"000", "000", "000", "000", "000"};

	private static String[] glyph(char c) {
		return c >= 'A' && c <= 'Z' ? FONT[c - 'A'] : BLANK;
	}
}
