package dev.golfgti.combat;

import java.util.List;

import dev.golfgti.GolfGti;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The revolver: see {@link Revolver} for how it is worked. The attack button is the trigger; holding the use
 * button brings it up in front of the eye and the thumb brings the hammer back; the load key swings the cylinder
 * out and feeds it, and letting go of it swings it in again. The bullet flies as the shotgun's shot does.
 */
public class RevolverItem extends Item {
	private static final String CYLINDER = "RevCylinder";
	private static final String AT = "RevAt";
	private static final String OPEN = "RevOpen";
	private static final String COCKED = "RevCocked";
	private static final String SWING = "RevSwing";
	private static final String TURN = "RevTurn";

	public RevolverItem() {
		super(new Item.Settings().maxDamage(1200));
	}

	public static Revolver.State state(ItemStack stack) {
		NbtComponent held = stack.get(DataComponentTypes.CUSTOM_DATA);
		if (held == null || !held.contains(CYLINDER)) {
			return Revolver.State.UNLOADED;
		}
		NbtCompound data = held.copyNbt();
		return new Revolver.State(data.getString(CYLINDER), data.getInt(AT), data.getBoolean(OPEN), data.getBoolean(COCKED));
	}

	private static void store(ItemStack stack, NbtCompound data, Revolver.State state) {
		data.putString(CYLINDER, state.cylinder());
		data.putInt(AT, state.at());
		data.putBoolean(OPEN, state.open());
		data.putBoolean(COCKED, state.cocked());
		stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(data));
	}

	/**
	 * The times, as they stand on the gun, of the cylinder last being swung out or in and of it last being turned;
	 * -1 for never. The last shot and the last round put in are kept as the shotgun keeps them.
	 */
	public static long swingAt(ItemStack stack) {
		return ShotgunItem.stamp(stack, SWING);
	}

	public static long turnAt(ItemStack stack) {
		return ShotgunItem.stamp(stack, TURN);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		if (hand != Hand.MAIN_HAND) {
			return TypedActionResult.pass(user.getStackInHand(hand));
		}
		user.setCurrentHand(hand);
		return TypedActionResult.consume(user.getStackInHand(hand));
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.NONE;
	}

	@Override
	public int getMaxUseTime(ItemStack stack, LivingEntity user) {
		return 72000;
	}

	@Override
	public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
		return false;
	}

	/** Working the action is no reason to lower the gun and bring it up again. */
	@Override
	public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
		return false;
	}

	@Override
	public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
		Revolver.State state = state(stack);
		tooltip.add(Text.translatable(getTranslationKey() + ".tooltip").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("item.golfgti.revolver.cylinder", state.count(Revolver.LIVE), state.count(Revolver.FIRED)).formatted(Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("item.golfgti.revolver.tooltip.1").formatted(Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("item.golfgti.revolver.tooltip.2").formatted(Formatting.DARK_GRAY));
	}

	private static boolean holds(ServerPlayerEntity player) {
		return player.getMainHandStack().getItem() instanceof RevolverItem && player.isAlive() && !player.isSpectator();
	}

	private static void sound(ServerWorld world, ServerPlayerEntity player, SoundEvent sound, float volume) {
		world.playSound(null, player.getX(), player.getEyeY() - 0.25, player.getZ(), sound, SoundCategory.PLAYERS, volume, 0.96f + world.random.nextFloat() * 0.08f);
	}

	/** The attack button: the trigger, or with the cylinder out, the hand that swings it in. */
	public static void trigger(ServerPlayerEntity player) {
		if (!holds(player) || !(player.getWorld() instanceof ServerWorld world)) {
			return;
		}
		ItemStack stack = player.getMainHandStack();
		NbtCompound data = ShotgunItem.data(stack);
		long now = world.getTime();
		Revolver.State state = state(stack);
		if (state.open()) {
			close(player);
			return;
		}
		if (ShotgunItem.since(data, ShotgunItem.FIRED, now) < Revolver.PULL_TICKS || ShotgunItem.since(data, SWING, now) < Revolver.SWING_TICKS) {
			return;
		}
		// Thumbed back and held up to the eye it is a steady gun; pulled through, the long pull drags the muzzle about
		boolean single = state.cocked();
		Revolver.Fall fall = state.fall();
		if (!single) {
			data.putLong(TURN, now);
		}
		if (fall == Revolver.Fall.SHOT) {
			data.putLong(ShotgunItem.FIRED, now);
		}
		store(stack, data, state.pulled());
		if (fall == Revolver.Fall.SHOT) {
			ShotgunItem.fire(world, player, Shotgun.Shell.MAGNUM, single ? 0.3f : 1.0f, single ? 1.6f : 2.4f, GolfGti.REVOLVER_FIRE, 0.75);
			stack.damage(1, player, EquipmentSlot.MAINHAND);
		} else {
			sound(world, player, GolfGti.SHOTGUN_DRY, 0.7f);
		}
	}

	/** The thumb on the hammer. */
	public static void cock(ServerPlayerEntity player) {
		if (!holds(player) || !(player.getWorld() instanceof ServerWorld world)) {
			return;
		}
		ItemStack stack = player.getMainHandStack();
		NbtCompound data = ShotgunItem.data(stack);
		long now = world.getTime();
		Revolver.State state = state(stack);
		if (state.open() || state.cocked() || ShotgunItem.since(data, ShotgunItem.FIRED, now) < Revolver.COCK_TICKS
				|| ShotgunItem.since(data, SWING, now) < Revolver.SWING_TICKS) {
			return;
		}
		data.putLong(TURN, now);
		store(stack, data, state.cock());
		sound(world, player, GolfGti.REVOLVER_COCK, 0.7f);
	}

	/** The load key held: the cylinder comes out and is emptied of what has been fired, then takes a round at a time. */
	public static void load(ServerPlayerEntity player) {
		if (!holds(player) || !(player.getWorld() instanceof ServerWorld world)) {
			return;
		}
		ItemStack stack = player.getMainHandStack();
		NbtCompound data = ShotgunItem.data(stack);
		long now = world.getTime();
		Revolver.State state = state(stack);
		boolean free = player.getAbilities().creativeMode;
		if (!state.open()) {
			if (!state.wantsLoading() || ShotgunItem.since(data, ShotgunItem.FIRED, now) < Revolver.PULL_TICKS
					|| ShotgunItem.since(data, SWING, now) < Revolver.SWING_TICKS) {
				return;
			}
			int back = state.thrownOut();
			boolean empties = state.count(Revolver.FIRED) > 0;
			player.stopUsingItem();
			data.putLong(SWING, now);
			store(stack, data, state.opened());
			if (back > 0 && !free) {
				player.getInventory().offerOrDrop(new ItemStack(GolfGti.MAGNUM_ROUND, back));
			}
			sound(world, player, empties ? GolfGti.REVOLVER_EJECT : GolfGti.REVOLVER_OPEN, 0.8f);
			return;
		}
		if (state.count(Revolver.EMPTY) == 0 || ShotgunItem.since(data, SWING, now) < Revolver.SWING_TICKS
				|| ShotgunItem.since(data, ShotgunItem.LOAD, now) < Revolver.LOAD_TICKS) {
			return;
		}
		if (!free) {
			ItemStack from = ItemStack.EMPTY;
			if (player.getOffHandStack().isOf(GolfGti.MAGNUM_ROUND)) {
				from = player.getOffHandStack();
			} else {
				for (int slot = 0; slot < player.getInventory().main.size() && from.isEmpty(); slot++) {
					if (player.getInventory().main.get(slot).isOf(GolfGti.MAGNUM_ROUND)) {
						from = player.getInventory().main.get(slot);
					}
				}
			}
			if (from.isEmpty()) {
				return;
			}
			from.decrement(1);
		}
		data.putLong(ShotgunItem.LOAD, now);
		store(stack, data, state.loaded());
		sound(world, player, GolfGti.REVOLVER_LOAD, 0.7f);
	}

	/** The load key let go, or the trigger touched with the cylinder out: it is swung in again. */
	public static void close(ServerPlayerEntity player) {
		if (!holds(player) || !(player.getWorld() instanceof ServerWorld world)) {
			return;
		}
		ItemStack stack = player.getMainHandStack();
		NbtCompound data = ShotgunItem.data(stack);
		long now = world.getTime();
		Revolver.State state = state(stack);
		if (!state.open() || ShotgunItem.since(data, SWING, now) < Revolver.SWING_TICKS || ShotgunItem.since(data, ShotgunItem.LOAD, now) < 3) {
			return;
		}
		data.putLong(SWING, now);
		store(stack, data, state.closed());
		sound(world, player, GolfGti.REVOLVER_CLOSE, 0.8f);
	}
}
