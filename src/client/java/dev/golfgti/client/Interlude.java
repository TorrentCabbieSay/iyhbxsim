package dev.golfgti.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.MathHelper;

/** The screen gone dark over what is not shown, fading out and back in. */
public final class Interlude {
	private static final int FADE = 20;
	private static int total;
	private static int left;

	private Interlude() {
	}

	static void begin(int ticks) {
		total = Math.max(ticks, 2 * FADE);
		left = total;
	}

	static void tick(MinecraftClient client) {
		if (client.world == null) {
			left = 0;
		} else if (left > 0 && !client.isPaused()) {
			left--;
		}
	}

	static void render(DrawContext context, RenderTickCounter tickCounter) {
		if (left <= 0) {
			return;
		}
		float dark = MathHelper.clamp(Math.min(total - left, left) / (float) FADE, 0f, 1f);
		context.fill(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), (int) (255 * dark) << 24);
	}
}
