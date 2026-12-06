package dev.golfgti.village;

import dev.golfgti.GolfGti;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Two grown people together, shown: a kiss, hands held, and the acts of love. A scene is a run of stages; in each
 * the two are put where the stage has them and each is told its pose, which the clients draw (LovePose, DancerModel).
 * Only ever between adults: whoever starts a scene sees to that.
 */
public final class Intimacy {
	/** The pose an entity is held in, 0 for none, in the low byte; above it the heading it is held at, in degrees, or {@link #ANY_WAY}. */
	public static final AttachmentType<Integer> POSE = AttachmentRegistry.<Integer>builder()
			.syncWith(PacketCodecs.VAR_INT, AttachmentSyncPredicate.all()).buildAndRegister(GolfGti.id("love_pose"));
	/** 1 on a villager with its clothes off for as long as a scene lasts; on a player 1 for the man of the two and 2 for the woman. */
	public static final AttachmentType<Integer> UNDRESSED = AttachmentRegistry.<Integer>builder()
			.syncWith(PacketCodecs.VAR_INT, AttachmentSyncPredicate.all()).buildAndRegister(GolfGti.id("undressed"));

	private static final int ANY_WAY = 400;

	public static final int KISS = 1;
	/** Hand in hand: the other is on this one's right, or on its left. */
	public static final int HAND_RIGHT = 2;
	public static final int HAND_LEFT = 3;
	public static final int KNEEL = 4;
	public static final int STAND = 5;
	public static final int BENT = 6;
	public static final int KNEEL_BEHIND = 7;
	public static final int LYING = 8;
	public static final int ASTRIDE = 9;
	public static final int ASLEEP = 10;

	/** Where the second of the two is put, the first being where the scene is: before it and facing it, before it with its back to it, over it, beside it. */
	public enum Place { FACING, FRONT, OVER, SIDE }

	public record Stage(int his, int hers, Place place, double apart, int ticks) {
	}

	public static Stage kiss(int ticks) {
		return new Stage(KISS, KISS, Place.FACING, 0.6, ticks);
	}

	public static Stage hands(int ticks) {
		return new Stage(HAND_RIGHT, HAND_LEFT, Place.SIDE, 0.75, ticks);
	}

	public static Stage oral(int ticks) {
		return new Stage(STAND, KNEEL, Place.FACING, 0.55, ticks);
	}

	/** A dancer goes down on all fours and he kneels behind her; a villager, who has no knees to bend, bends over and he stands. */
	public static Stage behind(LivingEntity hers, int ticks) {
		return hers instanceof DancerEntity ? new Stage(KNEEL_BEHIND, BENT, Place.FRONT, 0.6, ticks) : new Stage(STAND, BENT, Place.FRONT, 0.5, ticks);
	}

	public static Stage astride(int ticks) {
		return new Stage(LYING, ASTRIDE, Place.OVER, 0, ticks);
	}

	public static Stage asleep(int ticks) {
		return new Stage(ASLEEP, ASLEEP, Place.SIDE, 0.6, ticks);
	}

	private static final class Scene {
		LivingEntity his;
		LivingEntity hers;
		Vec3d at;
		float yaw;
		List<Stage> stages;
		int stage = -1;
		int left;
		int age;
		boolean undress;
		boolean rooted;
		int hisCostume = -1;
		int hersCostume = -1;
		Consumer<Boolean> after;
	}

	private static final List<Scene> SCENES = new ArrayList<>();
	private static final Map<LivingEntity, Scene> BUSY = new IdentityHashMap<>();

	private Intimacy() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(Intimacy::tick);
	}

	public static int pose(Entity entity) {
		return entity.getAttachedOrElse(POSE, 0) & 0xFF;
	}

	/** The heading an entity in a pose is to be drawn at, whichever way it has turned since; NaN if it is free to turn. */
	public static float heading(Entity entity) {
		int way = entity.getAttachedOrElse(POSE, 0) >>> 8;
		return way >= 360 ? Float.NaN : way;
	}

	private static void pose(LivingEntity body, int pose, boolean rooted, float yaw) {
		body.setAttached(POSE, pose | (rooted ? Math.floorMod(Math.round(yaw), 360) : ANY_WAY) << 8);
	}

	public static boolean undressed(Entity entity) {
		return entity.getAttachedOrElse(UNDRESSED, 0) != 0;
	}

	/** Whether an undressed player is the man of the two. */
	public static boolean man(Entity entity) {
		return entity.getAttachedOrElse(UNDRESSED, 0) == 1;
	}

	/** Undressed and at it, not asleep after. */
	public static boolean roused(Entity entity) {
		int pose = pose(entity);
		return undressed(entity) && pose != 0 && pose != ASLEEP;
	}

	public static boolean busy(LivingEntity entity) {
		return BUSY.containsKey(entity);
	}

	/**
	 * Starts a scene where the first of the two stands. {@code after} is told whether it ran to its end. False if
	 * either is already in one.
	 */
	public static boolean begin(LivingEntity his, LivingEntity hers, List<Stage> stages, boolean undress, boolean rooted, Consumer<Boolean> after) {
		if (busy(his) || busy(hers) || !his.isAlive() || !hers.isAlive() || his.isBaby() || hers.isBaby() || his.getWorld() != hers.getWorld()) {
			return false;
		}
		// Where the world is not for adults nobody undresses
		if (undress && !his.getWorld().getGameRules().getBoolean(Village.ADULT_RULE)) {
			return false;
		}
		Scene scene = new Scene();
		scene.his = his;
		scene.hers = hers;
		scene.at = his.getPos();
		// Turned to the other as the two now stand
		scene.yaw = (float) (MathHelper.atan2(hers.getZ() - his.getZ(), hers.getX() - his.getX()) * MathHelper.DEGREES_PER_RADIAN) - 90f;
		scene.stages = stages;
		scene.undress = undress;
		scene.rooted = rooted;
		scene.after = after;
		if (undress) {
			scene.hisCostume = strip(his, true);
			scene.hersCostume = strip(hers, false);
		}
		SCENES.add(scene);
		BUSY.put(his, scene);
		BUSY.put(hers, scene);
		return true;
	}

	/** Has one of the two undress; what a dancer had on is the answer, to be put back on her. */
	private static int strip(LivingEntity body, boolean man) {
		if (body instanceof DancerEntity dancer) {
			int costume = dancer.costume();
			dancer.show(dancer.look(), DancerEntity.NUDE);
			return costume;
		}
		if (body instanceof VillagerEntity) {
			body.setAttached(UNDRESSED, 1);
		} else if (body instanceof PlayerEntity) {
			body.setAttached(UNDRESSED, man ? 1 : 2);
		}
		return -1;
	}

	private static void dress(LivingEntity body, int costume) {
		if (body instanceof DancerEntity dancer && costume >= 0) {
			dancer.show(dancer.look(), costume);
		}
		body.removeAttached(UNDRESSED);
	}

	private static void tick(MinecraftServer server) {
		for (Scene scene : new ArrayList<>(SCENES)) {
			run(scene);
		}
	}

	private static void run(Scene scene) {
		LivingEntity his = scene.his;
		LivingEntity hers = scene.hers;
		if (!his.isAlive() || !hers.isAlive() || his.isRemoved() || hers.isRemoved() || his.getWorld() != hers.getWorld()
				|| his.squaredDistanceTo(hers) > 36 || scene.age > 20 && (his.isSneaking() || hers.isSneaking())
				|| Holdup.afraid(his) || Holdup.afraid(hers)) {
			end(scene, false);
			return;
		}
		scene.age++;
		boolean entered = false;
		if (scene.stage < 0 || --scene.left <= 0) {
			if (++scene.stage >= scene.stages.size()) {
				end(scene, true);
				return;
			}
			Stage stage = scene.stages.get(scene.stage);
			scene.left = stage.ticks();
			boolean turned = stage.place() == Place.FACING || stage.place() == Place.OVER;
			pose(his, stage.his(), scene.rooted, scene.yaw);
			pose(hers, stage.hers(), scene.rooted, turned ? scene.yaw + 180f : scene.yaw);
			entered = true;
		}
		if (!scene.rooted) {
			return;
		}
		Stage stage = scene.stages.get(scene.stage);
		float yaw = scene.yaw;
		float rad = yaw * MathHelper.RADIANS_PER_DEGREE;
		Vec3d ahead = new Vec3d(-MathHelper.sin(rad), 0, MathHelper.cos(rad));
		Vec3d right = new Vec3d(-MathHelper.cos(rad), 0, -MathHelper.sin(rad));
		boolean low = lying(stage.his()) || lying(stage.hers());
		hold(his, scene.at, yaw, entered, low);
		switch (stage.place()) {
			case FACING -> hold(hers, scene.at.add(ahead.multiply(stage.apart())), yaw + 180f, entered, low);
			case FRONT -> hold(hers, scene.at.add(ahead.multiply(stage.apart())), yaw, entered, low);
			case OVER -> hold(hers, scene.at, yaw + 180f, entered, low);
			default -> hold(hers, scene.at.add(right.multiply(stage.apart())), yaw, entered, low);
		}
		if (scene.age % 25 == 0 && stage.his() != ASLEEP && his.getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.HEART, scene.at.x, scene.at.y + 2.0, scene.at.z, 1, 0.3, 0.15, 0.3, 0.0);
		}
	}

	private static boolean lying(int pose) {
		return pose == LYING || pose == ASLEEP || pose == ASTRIDE;
	}

	/** Keeps one of the two where the stage has it. A player is put there once and then kept from walking off. */
	private static void hold(LivingEntity body, Vec3d at, float yaw, boolean entered, boolean low) {
		if (body instanceof ServerPlayerEntity player) {
			if (entered) {
				// Looking across the two of them, so that the camera behind has both side on, and low enough to stay under a ceiling
				player.teleport(player.getServerWorld(), at.x, at.y, at.z, yaw + 90f, low ? 18f : 14f);
			} else if (player.squaredDistanceTo(at) > 0.6 * 0.6) {
				player.teleport(player.getServerWorld(), at.x, at.y, at.z, player.getYaw(), player.getPitch());
			}
			if (entered || player.age % 5 == 0) {
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 12, 10, false, false, false));
			}
			return;
		}
		body.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0f);
		body.setBodyYaw(yaw);
		body.setHeadYaw(yaw);
		body.setVelocity(Vec3d.ZERO);
		if (body instanceof MobEntity mob) {
			mob.getNavigation().stop();
		}
		if (body instanceof VillagerEntity villager) {
			villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
		}
	}

	private static void end(Scene scene, boolean whole) {
		SCENES.remove(scene);
		BUSY.remove(scene.his);
		BUSY.remove(scene.hers);
		scene.his.removeAttached(POSE);
		scene.hers.removeAttached(POSE);
		if (scene.undress) {
			dress(scene.his, scene.hisCostume);
			dress(scene.hers, scene.hersCostume);
		}
		// Left one inside the other, a step apart
		LivingEntity moved = scene.hers instanceof ServerPlayerEntity ? scene.his : scene.hers;
		if (scene.rooted && !(moved instanceof ServerPlayerEntity) && scene.his.isAlive() && scene.hers.isAlive()
				&& scene.his.squaredDistanceTo(scene.hers) < 0.8 * 0.8) {
			LivingEntity other = moved == scene.his ? scene.hers : scene.his;
			float rad = scene.yaw * MathHelper.RADIANS_PER_DEGREE;
			Vec3d apart = new Vec3d(moved.getX() - other.getX(), 0, moved.getZ() - other.getZ());
			Vec3d way = apart.lengthSquared() < 0.01 ? new Vec3d(-MathHelper.cos(rad), 0, -MathHelper.sin(rad)) : apart.normalize();
			Vec3d step = way.multiply(1.0 - apart.length());
			if (moved.getWorld().isSpaceEmpty(moved, moved.getBoundingBox().offset(step))) {
				moved.refreshPositionAndAngles(moved.getX() + step.x, moved.getY(), moved.getZ() + step.z, moved.getYaw(), 0f);
			}
		}
		if (scene.after != null) {
			scene.after.accept(whole);
		}
	}
}
