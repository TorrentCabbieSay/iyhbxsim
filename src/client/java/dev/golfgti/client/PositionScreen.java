package dev.golfgti.client;

import dev.golfgti.net.ScenePositionPayload;
import dev.golfgti.village.Intimacy;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** In a scene: how the two are to go on with it. Set to one side, so that they are seen past it. */
public class PositionScreen extends Screen {
	private static final int WIDTH = 150;

	private int left;
	private int top;
	private int tall;

	public PositionScreen() {
		super(Text.translatable("golfgti.position.title"));
	}

	@Override
	protected void init() {
		this.tall = 34 + (Intimacy.POSITIONS + 1) * 22 + 10;
		this.left = this.width - WIDTH - 16;
		this.top = Math.max(4, (this.height - this.tall) / 2);
		for (int i = 0; i < Intimacy.POSITIONS; i++) {
			int position = i;
			addDrawableChild(SkinButton.of(SkinButton.DARK, Text.translatable("golfgti.position." + i), pressed -> {
				ClientPlayNetworking.send(new ScenePositionPayload(position));
				close();
			}, this.left + 10, this.top + 34 + i * 22, WIDTH - 20, 20));
		}
		addDrawableChild(SkinButton.of(SkinButton.KEY, Text.translatable("golfgti.position.keep"), pressed -> close(),
				this.left + 10, this.top + 34 + Intimacy.POSITIONS * 22 + 4, WIDTH - 20, 20));
	}

	@Override
	public void tick() {
		if (this.client == null || this.client.player == null || !Intimacy.choosing(this.client.player)) {
			close();
		}
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		// The world is left clear behind it
		GuiKit.nine(context, GuiKit.PANEL_DARK, this.left, this.top, WIDTH, this.tall);
		GuiKit.nine(context, GuiKit.BAND, this.left + 6, this.top + 5, WIDTH - 12, 20);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.left + WIDTH / 2, this.top + 11, 0xFFFFFF);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
