package dev.golfgti.client.mixin;

import dev.golfgti.client.Swordplay;
import dev.golfgti.combat.WeaponItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A weapon in the hand is brought up while the attack button is held, and leans the way it is swung. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
	@Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/util/math/MatrixStack;push()V"))
	private void golfgti$swing(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress,
			MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
		if (hand == Hand.MAIN_HAND && item.getItem() instanceof WeaponItem) {
			Swordplay.pose(matrices, tickDelta);
		} else if (hand == Hand.MAIN_HAND && (item.getItem() instanceof dev.golfgti.combat.ShotgunItem || item.getItem() instanceof dev.golfgti.combat.RevolverItem)) {
			dev.golfgti.client.Gunplay.pose(matrices, tickDelta, item);
		}
	}
}
