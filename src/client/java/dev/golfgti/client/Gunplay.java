package dev.golfgti.client;

import dev.golfgti.GolfGti;
import dev.golfgti.combat.Revolver;
import dev.golfgti.combat.RevolverItem;
import dev.golfgti.combat.Shotgun;
import dev.golfgti.combat.ShotgunItem;
import dev.golfgti.net.GunPayload;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.CrossbowPosing;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

/**
 * The shotgun in the hands of whoever plays: the attack button is sent on as the trigger, a key feeds shells, and
 * the gun is drawn doing what the server says was done to it: kicking, having its slide worked, being rolled over to
 * take a shell, and brought up to the eye while the use button is held. The view is thrown up by each shot.
 */
public final class Gunplay {
	// Where the game holds what is in the right hand, from the eye: turns are made about the gun, not about the head
	private static final float HAND_X = 0.56f;
	private static final float HAND_Y = -0.52f;
	private static final float HAND_Z = -0.72f;

	private static KeyBinding loadKey;
	private static boolean held;
	private static boolean clicked;
	private static boolean seen;
	private static long lastFired;
	private static long lastRacked;
	private static char wasSpent;
	private static int settling;
	private static float drop;
	// Where the revolver goes to when it is brought up to aim
	private static final float REVOLVER_AIM_X = -0.536f;
	private static final float REVOLVER_AIM_Y = 0.165f;
	private static final float REVOLVER_AIM_Z = -0.1f;
	private static int loading;
	private static float aim;
	private static float prevAim;
	private static float tilt;
	private static float prevTilt;

	private Gunplay() {
	}

	public static void register() {
		loadKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.golfgti.shotgun_load", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.golfgti"));
		ModelPredicateProviderRegistry.register(GolfGti.SHOTGUN, GolfGti.id("pump"), (stack, world, entity, seed) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			return client.world == null ? 0f : Shotgun.slide(since(ShotgunItem.rackAt(held(stack, entity)), now(client)) / Shotgun.RACK_TICKS);
		});
		// The flash stands at the muzzle for the instant of the shot
		ModelPredicateProviderRegistry.register(GolfGti.SHOTGUN, GolfGti.id("flash"), (stack, world, entity, seed) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			return client.world != null && since(ShotgunItem.firedAt(held(stack, entity)), now(client)) < 1.6f ? 1f : 0f;
		});
		// The revolver: its cylinder half way round while the hammer comes back, the hammer back, the cylinder out
		ModelPredicateProviderRegistry.register(GolfGti.REVOLVER, GolfGti.id("turn"), (stack, world, entity, seed) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			return client.world != null && since(RevolverItem.turnAt(held(stack, entity)), now(client)) < 2f ? 1f : 0f;
		});
		ModelPredicateProviderRegistry.register(GolfGti.REVOLVER, GolfGti.id("cocked"), (stack, world, entity, seed) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			ItemStack gun = held(stack, entity);
			return RevolverItem.state(gun).cocked() && (client.world == null || since(RevolverItem.turnAt(gun), now(client)) >= 2f) ? 1f : 0f;
		});
		ModelPredicateProviderRegistry.register(GolfGti.REVOLVER, GolfGti.id("open"), (stack, world, entity, seed) -> RevolverItem.state(held(stack, entity)).open() ? 1f : 0f);
		ModelPredicateProviderRegistry.register(GolfGti.REVOLVER, GolfGti.id("flash"), (stack, world, entity, seed) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			return client.world != null && since(ShotgunItem.firedAt(held(stack, entity)), now(client)) < 1.6f ? 1f : 0f;
		});
	}

	private static double now(MinecraftClient client) {
		return client.world.getTime() + client.getRenderTickCounter().getTickDelta(false);
	}

	// When each thing done to a gun was first seen here. What the server did reaches this side a tick or two
	// later: it is shown from when it is seen, so that nothing of it is missed.
	private static final java.util.Map<Long, Double> SEEN = new java.util.HashMap<>();

	private static float since(long stamp, double now) {
		if (stamp < 0 || now - stamp > 60 || now - stamp < -40) {
			return Float.MAX_VALUE;
		}
		if (SEEN.size() > 256) {
			SEEN.values().removeIf(at -> now - at > 80 || at > now);
		}
		// Anything already some way in the past when first seen was not done before these eyes
		double at = SEEN.computeIfAbsent(stamp, key -> now - stamp > 6 ? (double) stamp : now);
		return (float) Math.max(0.0, now - at);
	}

	/**
	 * The gun as it is now. What is drawn in a hand is the stack that was there when it was taken up, kept while only
	 * what is written on it changes: the one in the hand itself has to be asked.
	 */
	private static ItemStack held(ItemStack stack, LivingEntity holder) {
		if (holder != null && holder.getMainHandStack() != stack && holder.getMainHandStack().getItem() == stack.getItem()) {
			return holder.getMainHandStack();
		}
		return stack;
	}

	private static boolean gun(ClientPlayerEntity player) {
		return player != null && !player.isSpectator() && (player.getMainHandStack().getItem() instanceof ShotgunItem || player.getMainHandStack().getItem() instanceof RevolverItem);
	}

	public static boolean claimsAttack(ClientPlayerEntity player, int clicks) {
		if (!gun(player)) {
			return false;
		}
		clicked |= clicks > 0;
		return true;
	}

	/** The key is read from the keyboard itself: on foot it is not the car's key of the same letter. */
	private static boolean loadPressed(MinecraftClient client) {
		InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(loadKey);
		if (key.getCategory() == InputUtil.Type.KEYSYM && key.getCode() > 0) {
			return InputUtil.isKeyPressed(client.getWindow().getHandle(), key.getCode());
		}
		return loadKey.isPressed();
	}

	public static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		prevAim = aim;
		prevTilt = tilt;
		if (!gun(player) || !player.isAlive()) {
			held = clicked = seen = false;
			settling = 0;
			aim = tilt = 0f;
			return;
		}
		ItemStack stack = player.getMainHandStack();
		boolean revolver = stack.getItem() instanceof RevolverItem;
		Revolver.State wheel = revolver ? RevolverItem.state(stack) : null;
		boolean free = client.currentScreen == null;
		boolean pressed = free && client.options.attackKey.isPressed();
		if (free && (pressed && !held || clicked && !pressed && !held)) {
			ClientPlayNetworking.send(new GunPayload(GunPayload.TRIGGER));
		}
		clicked = false;
		held = pressed;

		boolean aiming = player.isUsingItem() && player.getActiveHand() == Hand.MAIN_HAND;
		if (free && loadPressed(client)) {
			if (loading++ % 3 == 0) {
				ClientPlayNetworking.send(new GunPayload(GunPayload.LOAD));
			}
		} else {
			loading = 0;
			if (revolver && player.age % 3 == 0) {
				if (wheel.open()) {
					// The key let go: the cylinder goes back in as soon as the hand is free to do it
					ClientPlayNetworking.send(new GunPayload(GunPayload.CLOSE));
				} else if (aiming && !wheel.cocked()) {
					// Brought up to aim, the thumb brings the hammer back for a light pull
					ClientPlayNetworking.send(new GunPayload(GunPayload.COCK));
				}
			}
		}

		aim += ((aiming ? 1f : 0f) - aim) * 0.45f;
		boolean over = revolver ? wheel.open() : since(ShotgunItem.loadAt(stack), client.world.getTime()) < Shotgun.LOAD_TICKS + 3;
		tilt += ((over ? 1f : 0f) - tilt) * 0.4f;

		// A shot the server has just let off: the butt comes back and the muzzle goes up, and comes most of the way down
		long fired = ShotgunItem.firedAt(stack);
		if (seen && fired != lastFired && fired >= 0 && Math.abs(client.world.getTime() - fired) <= 8) {
			float flip = revolver ? 0.75f : 1f;
			player.setPitch(MathHelper.clamp(player.getPitch() - (3.4f + player.getRandom().nextFloat() * 1.4f) * flip, -90f, 90f));
			player.setYaw(player.getYaw() + (player.getRandom().nextFloat() - 0.5f) * 1.8f);
			settling = 6;
			drop = 0.32f * flip;
		} else if (settling > 0) {
			settling--;
			player.setPitch(MathHelper.clamp(player.getPitch() + drop, -90f, 90f));
		}
		lastFired = fired;
		// The slide worked on a fired shell: the empty hull goes out of the port to the right, turning over
		long racked = revolver ? RevolverItem.swingAt(stack) : ShotgunItem.rackAt(stack);
		if (seen && racked != lastRacked && racked >= 0 && Math.abs(client.world.getTime() - racked) <= 8 && wasSpent != 0) {
			net.minecraft.util.math.Vec3d look = player.getRotationVec(1f);
			net.minecraft.util.math.Vec3d right = new net.minecraft.util.math.Vec3d(-look.z, 0, look.x).normalize();
			if (revolver) {
				// The ejector empties the cylinder: the cases fall out behind it, by the hand
				net.minecraft.util.math.Vec3d under = player.getEyePos().add(look.multiply(0.55)).add(right.multiply(0.12)).add(0, -0.3, 0);
				for (int i = 0; i < wasSpent; i++) {
					dev.golfgti.client.render.ShardParticle.spawn(client.world, under.x, under.y, under.z,
							(player.getRandom().nextFloat() - 0.5) * 0.06 - look.x * 0.03, 0.02 + player.getRandom().nextFloat() * 0.05, (player.getRandom().nextFloat() - 0.5) * 0.06 - look.z * 0.03,
							dev.golfgti.client.render.ShardParticle.METAL, 0.85f, 0.68f, 0.3f, 0.035f, 50);
				}
			} else {
				net.minecraft.util.math.Vec3d port = player.getEyePos().add(look.multiply(0.7)).add(right.multiply(0.3 * (1f - aim) + 0.06)).add(0, -0.2 + 0.1 * aim, 0);
				boolean slug = wasSpent == Shotgun.Shell.SLUG.code;
				dev.golfgti.client.render.ShardParticle.spawn(client.world, port.x, port.y, port.z,
						right.x * 0.13 - look.x * 0.03, 0.13, right.z * 0.13 - look.z * 0.03,
						dev.golfgti.client.render.ShardParticle.METAL, slug ? 0.16f : 0.72f, slug ? 0.45f : 0.12f, slug ? 0.24f : 0.11f, 0.05f, 50);
			}
		}
		lastRacked = racked;
		if (revolver) {
			// How many fired cases there are to come out when it is next swung open
			wasSpent = (char) wheel.count(Revolver.FIRED);
		} else {
			Shotgun.State state = ShotgunItem.state(stack);
			wasSpent = state.spent() ? state.chamber() : 0;
		}
		seen = true;
	}

	private static float smooth(float value) {
		return value * value * (3f - 2f * value);
	}

	/** The gun as the one who holds it sees it. */
	public static void pose(MatrixStack matrices, float tickDelta, ItemStack stack) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return;
		}
		stack = held(stack, client.player);
		double now = client.world.getTime() + tickDelta;
		float up = smooth(MathHelper.lerp(tickDelta, prevAim, aim));
		float over = smooth(MathHelper.clamp(MathHelper.lerp(tickDelta, prevTilt, tilt), 0f, 1f));
		float push = MathHelper.sin(MathHelper.PI * MathHelper.clamp(since(ShotgunItem.loadAt(stack), now) / 7f, 0f, 1f));
		if (stack.getItem() instanceof RevolverItem) {
			float kick = Revolver.kick(since(ShotgunItem.firedAt(stack), now));
			// Up in front of the eye, the front sight in the notch of the rear one
			matrices.translate(REVOLVER_AIM_X * up, REVOLVER_AIM_Y * up, REVOLVER_AIM_Z * up);
			// It kicks back a little and turns up a great deal, about the hand that holds it
			matrices.translate(0f, 0.015f * kick, 0.07f * kick);
			matrices.translate(HAND_X, HAND_Y, HAND_Z);
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(24f * kick + 22f * over));
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-38f * over));
			matrices.translate(-HAND_X, -HAND_Y, -HAND_Z);
			matrices.translate(-0.12f * over, 0.04f * over - 0.012f * push * over, 0f);
			return;
		}
		float kick = Shotgun.kick(since(ShotgunItem.firedAt(stack), now));
		float slide = Shotgun.slide(since(ShotgunItem.rackAt(stack), now) / Shotgun.RACK_TICKS);

		// Up to the eye: the bead comes onto the middle of the view
		matrices.translate(-0.466f * up, 0.185f * up, -0.42f * up);
		// The kick comes straight back and lifts the muzzle
		matrices.translate(0f, 0.03f * kick, 0.24f * kick * (1f - 0.35f * up));
		matrices.translate(HAND_X, HAND_Y, HAND_Z);
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(11f * kick - 2.5f * slide + 5f * over));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-6f * slide - 32f * over));
		matrices.translate(-HAND_X, -HAND_Y, -HAND_Z);
		matrices.translate(-0.05f * over, -0.03f * over - 0.012f * slide, 0.03f * slide - 0.025f * push * over);
	}

	/** The gun in the hands of anyone seen from outside: in both of them, low until it is brought up to fire. */
	public static void pose(BipedEntityModel<?> model, LivingEntity entity) {
		ItemStack stack = entity.getMainHandStack();
		boolean revolver = stack.getItem() instanceof RevolverItem;
		if (!revolver && !(stack.getItem() instanceof ShotgunItem) || entity.isSleeping()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return;
		}
		double now = now(client);
		boolean right = entity.getMainArm() == Arm.RIGHT;
		ModelPart hold = right ? model.rightArm : model.leftArm;
		ModelPart other = right ? model.leftArm : model.rightArm;
		float fired = since(ShotgunItem.firedAt(stack), now);
		boolean up = entity.isUsingItem() || fired < 16f;
		if (revolver) {
			// One hand: down by the side until it is raised, then held out along the line of sight
			if (RevolverItem.state(stack).open()) {
				hold.pitch = -1.0f;
				hold.yaw = right ? -0.35f : 0.35f;
				other.pitch = -1.05f;
				other.yaw = right ? 0.55f : -0.55f;
			} else if (up) {
				hold.pitch = -MathHelper.HALF_PI + model.head.pitch - 0.45f * Revolver.kick(fired);
				hold.yaw = model.head.yaw + (right ? -0.08f : 0.08f);
			}
			return;
		}
		CrossbowPosing.hold(hold, other, model.head, right);
		float kick = Shotgun.kick(fired);
		float slide = Shotgun.slide(since(ShotgunItem.rackAt(stack), now) / Shotgun.RACK_TICKS);
		float low = up ? 0f : 0.3f;
		hold.pitch += low - 0.14f * kick;
		other.pitch += low - 0.14f * kick + 0.22f * slide;
		other.yaw += (right ? -0.18f : 0.18f) * slide;
	}
}
