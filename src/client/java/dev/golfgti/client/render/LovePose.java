package dev.golfgti.client.render;

import dev.golfgti.village.Intimacy;
import dev.golfgti.village.Person;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * How a player or a villager is drawn in each pose of {@link Intimacy}: where the whole figure is put, and how its
 * limbs lie. The dancers have joints of their own and are posed in DancerModel.
 */
public final class LovePose {
	/** Entities the local player is kept from being pushed about by, while they are in a pose. */
	private static final Map<Entity, Boolean> GHOSTS = new WeakHashMap<>();
	private static Perspective before;
	/** How far back the legs of one on its knees lie, there being no knees to bend, and how far forward he bows who kneels to her, in degrees. */
	private static final float FOLDED = 1.35f, LOW_LEAN = 70.2f;

	private LovePose() {
	}

	/** The time both of a pair move to, so that they move together. */
	public static float time(Entity entity, float tickDelta) {
		return entity.getWorld().getTime() % 24000 + tickDelta;
	}

	/** One to and fro of the hips, -1 to 1. */
	public static float beat(float time) {
		return MathHelper.sin(time * 0.42f);
	}

	/** Called with the creature's own turn already applied. */
	public static void transform(LivingEntity entity, EntityModel<?> model, MatrixStack matrices, float bodyYaw, float tickDelta) {
		int pose = Intimacy.pose(entity);
		if (pose == 0 || !(model instanceof BipedEntityModel<?>)) {
			return;
		}
		float heading = Intimacy.heading(entity);
		if (!Float.isNaN(heading)) {
			// A player looking about turns; its figure stays as the scene has it
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(bodyYaw - heading));
		}
		float beat = beat(time(entity, tickDelta));
		switch (pose) {
			case Intimacy.KNEEL -> {
				// Down on folded legs and leaning to him from the hips, mouth at his sex; a man is a little the
				// taller and kneels as much the further off
				matrices.translate(0f, 0.28f, tall(entity) ? 0.06f : 0f);
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-kneelLean(entity)));
				matrices.translate(0f, -0.7f, 0f);
			}
			case Intimacy.KNEEL_LOW -> {
				// As low, and bowed until his mouth is between her legs
				matrices.translate(0f, 0.277f, 0f);
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-LOW_LEAN));
				matrices.translate(0f, -0.7f, 0f);
			}
			// His sex as high as hers is on all fours before him
			case Intimacy.KNEEL_BEHIND -> matrices.translate(0f, -0.44f, -0.05f * beat);
			case Intimacy.STAND -> matrices.translate(0f, 0f, -0.04f * beat);
			// Lower by what his feet apart take off his height
			case Intimacy.STAND_BEHIND -> matrices.translate(0f, -0.11f, -0.05f * beat);
			case Intimacy.BENT -> {
				// Bent over at the hips, which stay where they were
				matrices.translate(0f, 0.7f, 0.02f * beat);
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-78f));
				matrices.translate(0f, -0.7f, 0f);
			}
			case Intimacy.LYING -> {
				// On his back, his sex where he stood: under the one astride him
				matrices.translate(0f, 0.13f, -0.74f);
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
			}
			case Intimacy.ASLEEP -> {
				// On its back, its hips where it stood
				matrices.translate(0f, 0.13f, -0.7f);
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
			}
			case Intimacy.SPREAD -> {
				matrices.translate(0f, 0.13f, -0.7f + 0.02f * beat);
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
			}
			case Intimacy.OVER -> {
				// Face down over the one under, held off on its arms, back from her by what brings his sex to hers
				matrices.translate(0f, -0.34f - 0.04f * beat, 0.15f - 0.05f * beat);
				matrices.translate(0f, 0.7f, 0f);
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-74f));
				matrices.translate(0f, -0.7f, 0f);
			}
			// From short of the tip of his sex down to its root
			case Intimacy.ASTRIDE -> matrices.translate(0f, -0.39f + 0.04f * beat, 0f);
			default -> {
			}
		}
	}

	/** How far forward, in degrees, one kneeling to him leans: the taller the further. */
	private static float kneelLean(Entity entity) {
		return tall(entity) ? 43.5f : 40.5f;
	}

	/** Of a man's height: a player, or a villager who is one. The village women are drawn a little smaller. */
	private static boolean tall(Entity entity) {
		return entity instanceof PlayerEntity || !Person.female(entity);
	}

	/** Called once the model is posed. */
	public static void pose(BipedEntityModel<?> model, LivingEntity entity, float animationProgress) {
		int pose = Intimacy.pose(entity);
		if (pose == 0) {
			return;
		}
		float beat = beat(time(entity, animationProgress - MathHelper.floor(animationProgress)));
		model.rightArm.yaw = 0f;
		model.leftArm.yaw = 0f;
		model.rightArm.roll = 0f;
		model.leftArm.roll = 0f;
		model.rightLeg.pitch = 0f;
		model.leftLeg.pitch = 0f;
		model.rightLeg.yaw = 0f;
		model.leftLeg.yaw = 0f;
		model.rightLeg.roll = 0f;
		model.leftLeg.roll = 0f;
		switch (pose) {
			case Intimacy.KISS -> {
				// Arms about each other, heads together
				model.rightArm.pitch = -1.25f;
				model.leftArm.pitch = -1.25f;
				model.rightArm.yaw = -0.45f;
				model.leftArm.yaw = 0.45f;
				model.head.pitch = 0.12f + 0.04f * beat;
				model.head.yaw = 0.22f;
			}
			case Intimacy.HAND_RIGHT -> {
				model.rightArm.pitch = 0f;
				model.rightArm.roll = 0.55f;
				model.head.yaw = 0.35f;
			}
			case Intimacy.HAND_LEFT -> {
				model.leftArm.pitch = 0f;
				model.leftArm.roll = -0.55f;
				model.head.yaw = -0.35f;
			}
			case Intimacy.KNEEL -> {
				// Her legs folded back under her, her hands on his hips, her face to his sex
				float lean = kneelLean(entity) * MathHelper.RADIANS_PER_DEGREE;
				model.rightLeg.pitch = FOLDED - lean;
				model.leftLeg.pitch = FOLDED - lean;
				model.rightArm.pitch = -2.0f;
				model.leftArm.pitch = -2.0f;
				model.rightArm.yaw = -0.2f;
				model.leftArm.yaw = 0.2f;
				model.head.pitch = 0.3f - lean + 0.1f * beat;
				model.head.yaw = 0f;
			}
			case Intimacy.KNEEL_LOW -> {
				// Bowed before her, his hands at her legs, his head thrown back to her
				float lean = LOW_LEAN * MathHelper.RADIANS_PER_DEGREE;
				model.rightLeg.pitch = FOLDED - lean;
				model.leftLeg.pitch = FOLDED - lean;
				model.rightArm.pitch = -2.1f;
				model.leftArm.pitch = -2.1f;
				model.rightArm.yaw = -0.2f;
				model.leftArm.yaw = 0.2f;
				model.head.pitch = -0.35f - lean + 0.06f * beat;
				model.head.yaw = 0f;
			}
			case Intimacy.KNEEL_BEHIND -> {
				model.rightLeg.pitch = FOLDED;
				model.leftLeg.pitch = FOLDED;
				model.rightArm.pitch = -0.5f;
				model.leftArm.pitch = -0.5f;
				model.head.pitch = 0.35f;
				model.head.yaw = 0f;
			}
			case Intimacy.STAND -> {
				model.rightArm.pitch = -0.75f;
				model.leftArm.pitch = -0.75f;
				model.rightArm.yaw = -0.15f;
				model.leftArm.yaw = 0.15f;
				model.head.pitch = 0.4f;
				model.head.yaw = 0f;
			}
			case Intimacy.STAND_BEHIND -> {
				// His feet back and apart, his hands on her hips
				model.rightLeg.pitch = 0.45f;
				model.leftLeg.pitch = 0.45f;
				model.rightLeg.roll = 0.45f;
				model.leftLeg.roll = -0.45f;
				model.rightArm.pitch = -0.75f;
				model.leftArm.pitch = -0.75f;
				model.rightArm.yaw = -0.15f;
				model.leftArm.yaw = 0.15f;
				model.head.pitch = 0.4f;
				model.head.yaw = 0f;
			}
			case Intimacy.BENT -> {
				// Legs and arms straight down to the ground under a back laid flat
				model.rightLeg.pitch = -1.36f;
				model.leftLeg.pitch = -1.36f;
				model.rightArm.pitch = -1.36f;
				model.leftArm.pitch = -1.36f;
				model.head.pitch = -0.9f + 0.06f * beat;
				model.head.yaw = 0f;
			}
			case Intimacy.LYING -> {
				model.rightArm.pitch = -0.75f;
				model.leftArm.pitch = -0.75f;
				model.rightArm.roll = 0.12f;
				model.leftArm.roll = -0.12f;
				model.rightLeg.roll = 0.08f;
				model.leftLeg.roll = -0.08f;
				model.head.pitch = 0.25f;
				model.head.yaw = 0f;
			}
			case Intimacy.SPREAD -> {
				// Legs up and apart about the one over, arms up to their shoulders
				model.rightLeg.pitch = -1.2f - 0.05f * beat;
				model.leftLeg.pitch = -1.2f - 0.05f * beat;
				model.rightLeg.yaw = 0.8f;
				model.leftLeg.yaw = -0.8f;
				model.rightArm.pitch = -1.1f;
				model.leftArm.pitch = -1.1f;
				model.rightArm.roll = 0.3f;
				model.leftArm.roll = -0.3f;
				model.head.pitch = 0.2f - 0.08f * beat;
				model.head.yaw = 0f;
			}
			case Intimacy.OVER -> {
				// Arms straight down to the ground, legs out behind to it and a little apart
				model.rightArm.pitch = -1.3f;
				model.leftArm.pitch = -1.3f;
				model.rightArm.roll = 0.25f;
				model.leftArm.roll = -0.25f;
				model.rightLeg.pitch = -0.08f;
				model.leftLeg.pitch = -0.08f;
				model.rightLeg.roll = 0.1f;
				model.leftLeg.roll = -0.1f;
				model.head.pitch = -0.7f + 0.06f * beat;
				model.head.yaw = 0f;
			}
			case Intimacy.ASLEEP -> {
				model.rightArm.pitch = 0f;
				model.leftArm.pitch = 0f;
				model.head.pitch = 0f;
				model.head.yaw = 0.5f;
			}
			case Intimacy.ASTRIDE -> {
				// Knees wide, hands on the chest under her
				model.rightLeg.pitch = -1.41f;
				model.leftLeg.pitch = -1.41f;
				model.rightLeg.yaw = 0.6f;
				model.leftLeg.yaw = -0.6f;
				model.rightArm.pitch = -0.85f - 0.08f * beat;
				model.leftArm.pitch = -0.85f - 0.08f * beat;
				model.rightArm.yaw = -0.2f;
				model.leftArm.yaw = 0.2f;
				model.head.pitch = 0.3f - 0.1f * beat;
				model.head.yaw = 0f;
			}
			default -> {
			}
		}
		model.hat.copyTransform(model.head);
	}

	/**
	 * Before the game has had the tick's keys: the use key, in a scene whose course is the player's to set, asks how
	 * to go on and is not passed on to whoever is under the crosshair.
	 */
	public static void early(MinecraftClient client) {
		if (client.player == null || client.currentScreen != null || !Intimacy.choosing(client.player)) {
			return;
		}
		boolean asked = false;
		while (client.options.useKey.wasPressed()) {
			asked = true;
		}
		if (asked) {
			client.setScreen(new dev.golfgti.client.PositionScreen());
		}
	}

	/**
	 * Each tick: a player in a pose sees it from outside, and whoever is in one with it does not shove it about
	 * (the two often stand in the same place, and the game would push them apart).
	 */
	public static void tick(MinecraftClient client) {
		if (client.world == null || client.player == null) {
			GHOSTS.clear();
			before = null;
			return;
		}
		boolean posed = Intimacy.pose(client.player) != 0;
		if (posed && before == null) {
			before = client.options.getPerspective();
			if (before == Perspective.FIRST_PERSON) {
				client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			}
		} else if (!posed && before != null) {
			client.options.setPerspective(before);
			before = null;
		}
		GHOSTS.keySet().removeIf(entity -> {
			if (entity.isRemoved() || Intimacy.pose(entity) == 0) {
				entity.noClip = false;
				return true;
			}
			return false;
		});
		if (posed) {
			for (Entity entity : client.world.getOtherEntities(client.player, client.player.getBoundingBox().expand(3), each -> Intimacy.pose(each) != 0)) {
				entity.noClip = true;
				GHOSTS.put(entity, Boolean.TRUE);
			}
		}
	}
}
