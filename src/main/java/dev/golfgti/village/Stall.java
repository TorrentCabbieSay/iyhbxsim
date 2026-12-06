package dev.golfgti.village;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * The stall of the club's restroom: a panel with a window in it, and behind it a closed closet. Used from its front, it
 * takes a grown dancer of the club who is free and puts her there, bent over with her back to the window and her
 * face unknown; the player is offered the acts of {@link HoleActs} through it. When it is over she goes back to what she was doing.
 */
public final class Stall {
	/** In emeralds, and how far from the panel a dancer is looked for. */
	public static final int PRICE = 12;
	private static final double SEARCH = 48.0;
	/** How often, in a hundred, he is told who it was. */
	private static final int TOLD = 40;
	private static final int TICKS = 260;

	private Stall() {
	}

	public static void use(ServerPlayerEntity player, BlockPos pos, Direction front) {
		if (!(player.getWorld() instanceof ServerWorld world) || player.isBaby() || player.isSpectator() || Math.abs(player.getY() - pos.getY()) > 1.5
				|| Intimacy.busy(player) || !world.getGameRules().getBoolean(Village.ADULT_RULE) || !Arousal.ready(player)) {
			return;
		}
		List<DancerEntity> free = world.getEntitiesByClass(DancerEntity.class, new Box(pos).expand(SEARCH), DancerEntity::freeForStall);
		if (free.isEmpty()) {
			player.sendMessage(Text.translatable("message.golfgti.stall_none"), true);
			return;
		}
		boolean pay = !player.getAbilities().creativeMode;
		if (pay && player.getInventory().count(Items.EMERALD) < PRICE) {
			player.sendMessage(Text.translatable("message.golfgti.stall_short", PRICE), true);
			return;
		}
		DancerEntity dancer = free.get(player.getRandom().nextInt(free.size()));
		Direction behind = front.getOpposite();
		Vec3d closet = new Vec3d(pos.getX() + 0.5 + 0.9 * behind.getOffsetX(), pos.getY(), pos.getZ() + 0.5 + 0.9 * behind.getOffsetZ());
		dancer.enterStall(closet, behind.asRotation());
		if (!Intimacy.beginHole(player, dancer, pos, front, TICKS, whole -> {
			dancer.leaveStall();
			if (whole && player.isAlive()) {
				afterwards(player, dancer);
			}
		})) {
			dancer.leaveStall();
			player.sendMessage(Text.translatable("message.golfgti.stall_refund"), true);
			return;
		}
		if (pay) {
			player.getInventory().remove(stack -> stack.isOf(Items.EMERALD), PRICE, player.playerScreenHandler.getCraftingInput());
		}
	}

	/** She is a dancer of the club, who might be any of them: he learns which only now and then. */
	private static void afterwards(ServerPlayerEntity player, DancerEntity dancer) {
		if (player.getRandom().nextInt(100) < TOLD) {
			player.sendMessage(Text.translatable("message.golfgti.gloryhole_who", dancer.getDisplayName()), false);
		} else {
			player.sendMessage(Text.translatable("message.golfgti.gloryhole_unknown"), false);
		}
	}

	/** What a failed start gives back: nothing is taken before the scene has begun, so this is only for the ones that fail later. */
	static void refund(ServerPlayerEntity player, int emeralds) {
		if (!player.getAbilities().creativeMode) {
			player.getInventory().offerOrDrop(new ItemStack(Items.EMERALD, emeralds));
		}
	}
}
