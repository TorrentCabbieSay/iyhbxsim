package dev.golfgti.client;

import dev.golfgti.GolfGti;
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
 * The shotgun, or the revolver, in the hands of whoever plays: the attack button is sent on as the trigger, a key feeds shells, and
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
		for (net.minecraft.item.Item gun : new net.minecraft.item.Item[] {GolfGti.SHOTGUN, GolfGti.REVOLVER}) {
			ModelPredicateProviderRegistry.register(gun, GolfGti.id("flash"), (stack, world, entity, seed) -> {
				MinecraftClient client = MinecraftClient.getInstance();
				return client.world != null && since(ShotgunItem.firedAt(held(stack, entity)), now(client)) < 1.6f ? 1f : 0f;
			});
		}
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
		if (holder != null && holder.getMainHandStack() != stack && holder.getMainHandStack().getItem() instanceof ShotgunItem) {
			return holder.getMainHandStack();
		}
		return stack;
	}

	private static boolean gun(ClientPlayerEntity player) {
		return player != null && !player.isSpectator() && player.getMainHandStack().getItem() instanceof ShotgunItem;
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
		boolean free = client.currentScreen == null;
		boolean pressed = free && client.options.attackKey.isPressed();
		if (free && (pressed && !held || clicked && !pressed && !held)) {
			ClientPlayNetworking.send(new GunPayload(false));
		}
		clicked = false;
		held = pressed;

		if (free && loadPressed(client)) {
			if (loading++ % 3 == 0) {
				ClientPlayNetworking.send(new GunPayload(true));
			}
		} else {
			loading = 0;
		}

		boolean aiming = player.isUsingItem() && player.getActiveHand() == Hand.MAIN_HAND;
		aim += ((aiming ? 1f : 0f) - aim) * 0.45f;
		tilt += ((since(ShotgunItem.loadAt(stack), client.world.getTime()) < Shotgun.LOAD_TICKS + 3 ? 1f : 0f) - tilt) * 0.4f;

		// A shot the server has just let off: the butt comes back and the muzzle goes up, and comes most of the way down
		long fired = ShotgunItem.firedAt(stack);
		if (seen && fired != lastFired && fired >= 0 && Math.abs(client.world.getTime() - fired) <= 8) {
			// A revolver comes up less than a 12-bore
			float rise = stack.getItem() instanceof dev.golfgti.combat.RevolverItem ? 2.2f : 3.4f;
			player.setPitch(MathHelper.clamp(player.getPitch() - rise - player.getRandom().nextFloat() * 1.4f, -90f, 90f));
			player.setYaw(player.getYaw() + (player.getRandom().nextFloat() - 0.5f) * 1.8f);
			settling = 6;
		} else if (settling > 0) {
			settling--;
			player.setPitch(MathHelper.clamp(player.getPitch() + 0.32f, -90f, 90f));
		}
		lastFired = fired;
		// The slide worked on a fired shell: the empty hull goes out of the port to the right, turning over
		long racked = ShotgunItem.rackAt(stack);
		if (seen && racked != lastRacked && racked >= 0 && Math.abs(client.world.getTime() - racked) <= 8 && wasSpent != 0) {
			net.minecraft.util.math.Vec3d look = player.getRotationVec(1f);
			net.minecraft.util.math.Vec3d right = new net.minecraft.util.math.Vec3d(-look.z, 0, look.x).normalize();
			net.minecraft.util.math.Vec3d port = player.getEyePos().add(look.multiply(0.7)).add(right.multiply(0.3 * (1f - aim) + 0.06)).add(0, -0.2 + 0.1 * aim, 0);
			boolean slug = wasSpent == Shotgun.Shell.SLUG.code;
			dev.golfgti.client.render.ShardParticle.spawn(client.world, port.x, port.y, port.z,
					right.x * 0.13 - look.x * 0.03, 0.13, right.z * 0.13 - look.z * 0.03,
					dev.golfgti.client.render.ShardParticle.METAL, slug ? 0.16f : 0.72f, slug ? 0.45f : 0.12f, slug ? 0.24f : 0.11f, 0.05f, 50);
		}
		lastRacked = racked;
		Shotgun.State state = ShotgunItem.state(stack);
		wasSpent = state.spent() ? state.chamber() : 0;
		seen = true;
	}

	/** How far the gun in hand is up at the eye, 0 to 1, and how far back its fore-end is, for whoever draws the hands on it. */
	public static float aimed(float tickDelta) {
		return smooth(MathHelper.lerp(tickDelta, prevAim, aim));
	}

	public static float slide(ItemStack stack, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return 0f;
		}
		return Shotgun.slide(since(ShotgunItem.rackAt(held(stack, client.player)), client.world.getTime() + tickDelta) / Shotgun.RACK_TICKS);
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
		float kick = Shotgun.kick(since(ShotgunItem.firedAt(stack), now));
		float slide = Shotgun.slide(since(ShotgunItem.rackAt(stack), now) / Shotgun.RACK_TICKS);
		float push = MathHelper.sin(MathHelper.PI * MathHelper.clamp(since(ShotgunItem.loadAt(stack), now) / 7f, 0f, 1f));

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
		if (!(stack.getItem() instanceof ShotgunItem) || entity.isSleeping()) {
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
		CrossbowPosing.hold(hold, other, model.head, right);
		float fired = since(ShotgunItem.firedAt(stack), now);
		float kick = Shotgun.kick(fired);
		float slide = Shotgun.slide(since(ShotgunItem.rackAt(stack), now) / Shotgun.RACK_TICKS);
		boolean up = entity.isUsingItem() || fired < 16f;
		float low = up ? 0f : 0.3f;
		hold.pitch += low - 0.14f * kick;
		other.pitch += low - 0.14f * kick + 0.22f * slide;
		other.yaw += (right ? -0.18f : 0.18f) * slide;
	}
}
