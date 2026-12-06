package dev.golfgti.client;

import dev.golfgti.net.ChooseServicePayload;
import dev.golfgti.village.Familiarity;
import dev.golfgti.village.Services;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** What a woman of the street offers: herself on the left, and to the right each service with its price. */
public class ServicesScreen extends Screen {
	private static final int WIDTH = 290;
	private static final int HEIGHT = 140;
	private static final int FIGURE = 76;

	private final int walker;
	private final int tier;
	private int left;
	private int top;

	public ServicesScreen(int walker, int tier) {
		super(Text.translatable("entity.golfgti.streetwalker"));
		this.walker = walker;
		this.tier = tier;
	}

	private LivingEntity figure() {
		Entity entity = this.client == null || this.client.world == null ? null : this.client.world.getEntityById(this.walker);
		return entity instanceof LivingEntity living ? living : null;
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - HEIGHT) / 2;
		boolean free = this.client != null && this.client.player != null && this.client.player.getAbilities().creativeMode;
		int emeralds = this.client == null || this.client.player == null ? 0 : this.client.player.getInventory().count(Items.EMERALD);
		int x = this.left + FIGURE + 8;
		int width = WIDTH - FIGURE - 20;
		for (int i = 0; i < Services.COUNT; i++) {
			int service = i;
			int price = Familiarity.price(Services.price(i), this.tier);
			Text label = Text.translatable("golfgti.streetwalker.offer", Text.translatable("golfgti.streetwalker.service." + Services.key(i)), price);
			ButtonWidget button = SkinButton.of(SkinButton.DARK, label, pressed -> {
				ClientPlayNetworking.send(new ChooseServicePayload(this.walker, service));
				close();
			}, x, this.top + 34 + i * 24, width, 20);
			button.active = free || emeralds >= price;
			addDrawableChild(button);
		}
		addDrawableChild(SkinButton.of(SkinButton.KEY, Text.translatable("golfgti.streetwalker.leave"), pressed -> close(), x, this.top + 34 + Services.COUNT * 24 + 6, width, 20));
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		super.renderBackground(context, mouseX, mouseY, delta);
		GuiKit.nine(context, GuiKit.PANEL_DARK, this.left, this.top, WIDTH, HEIGHT);
		GuiKit.nine(context, GuiKit.BAND, this.left + 6, this.top + 5, WIDTH - 12, 20);
		context.fill(this.left + 8, this.top + 30, this.left + FIGURE, this.top + HEIGHT - 8, 0xFF16121A);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		LivingEntity figure = figure();
		context.drawCenteredTextWithShadow(this.textRenderer, figure == null ? this.title : figure.getDisplayName(), this.width / 2, this.top + 11, 0xFFFFFF);
		TierLabel.draw(context, this.textRenderer, this.tier, this.left + WIDTH - 12, this.top + 11);
		if (figure != null) {
			InventoryScreen.drawEntity(context, this.left + 8, this.top + 30, this.left + FIGURE, this.top + HEIGHT - 8, 42, 0.0625f, mouseX, mouseY, figure);
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
