package dev.golfgti.client;

import dev.golfgti.village.Familiarity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;

/** How well a woman knows the player, as the screens that deal with her show it: a word and what it takes off. */
final class TierLabel {
	private static final String[] KEYS = {"stranger", "familiar", "regular"};
	private static final int[] COLOURS = {0xFF9A92A0, 0xFFE8C07A, 0xFFE84C9A};

	private TierLabel() {
	}

	static Text of(int tier) {
		int each = Math.floorMod(tier, KEYS.length);
		return Text.translatable("golfgti.tier." + KEYS[each], Text.literal(Familiarity.discount(each) + "%"));
	}

	/** Right-aligned at x, on the line of the title. */
	static void draw(DrawContext context, TextRenderer font, int tier, int right, int y) {
		Text label = of(tier);
		context.drawTextWithShadow(font, label, right - font.getWidth(label), y, COLOURS[Math.floorMod(tier, COLOURS.length)]);
	}
}
