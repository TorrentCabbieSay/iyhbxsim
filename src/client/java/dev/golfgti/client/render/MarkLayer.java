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
	private static final int LEATHER = argb(255, 0x1C, 0x18, 0x22), STEEL = argb(255, 0xB8, 0xBC, 0xC8);
	private static final int WAX_RED = argb(230, 150, 18, 38), CLOTH = argb(255, 22, 20, 28), GAG_RED = argb(255, 190, 30, 55);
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
			if (dancer) {
				rect(image, 0, 19, 22, 1, LEATHER);
				rect(image, 6, 20, 2, 1, STEEL);
			} else {
				rect(image, 16, 20, 24, 1, LEATHER);
				rect(image, 23, 21, 2, 1, STEEL);
			}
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
			int[] r = places[0];
			int y = r[1] + r[3] / 2;
			rect(image, r[0] + 1, y, 1, 1, STEEL);
			rect(image, r[0] + r[2] - 2, y, 1, 1, STEEL);
		}
		if ((gear & Restraint.BLINDFOLD) != 0) {
			rect(image, 0, 11, 32, 2, CLOTH);
		}
		if ((gear & Restraint.GAG) != 0) {
			rect(image, 0, 14, 32, 1, GAG_RED);
			rect(image, 10, 14, 4, 2, GAG_RED);
		}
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
