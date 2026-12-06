package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.village.FolkPose;
import dev.golfgti.village.FolkRig;
import dev.golfgti.village.Holdup;
import dev.golfgti.village.Intimacy;
import dev.golfgti.village.Size;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * A villager as a person: a man, a woman, an old man or woman, a boy or a girl. Which one, and which of that
 * kind's skins, is told from the villager's own id, so it is the same for everyone and for good. The figure is
 * jointed as the dancers are: a waist, knees and elbows, a pelvis with its cheeks and a bust of two, all of them
 * shown only on one grown and bare. Its sheet is 128 pixels across, read as 64: two pixels to a model unit.
 */
public class CitizenModel extends BipedEntityModel<VillagerEntity> {
	public static final EntityModelLayer LAYER = new EntityModelLayer(GolfGti.id("citizen"), "main");

	private static final int SKIRT = 1;
	private static final int BUN = 2;
	private static final int LONG_HAIR = 4;
	private static final int CANE = 8;

	/**
	 * One look: its skin (tools/gen_citizens.py paints one of each name), which of the extra boxes it shows, and its
	 * build: how full its bust and how wide its hips are, of the common figure's.
	 */
	public record Look(String skin, boolean female, boolean elder, int shows, float bust, float hips) {
		Look(String skin, boolean female, boolean elder, int shows) {
			this(skin, female, elder, shows, 1f, 1f);
		}

		boolean has(int box) {
			return (this.shows & box) != 0;
		}
	}

	private static final Look[] MEN = {new Look("man_0", false, false, 0, 1f, 0.98f), new Look("man_1", false, false, 0, 1f, 1.02f), new Look("man_2", false, false, 0, 1f, 0.96f),
			new Look("man_3", false, false, 0, 1f, 1f)};
	private static final Look[] WOMEN = {new Look("woman_0", true, false, SKIRT | LONG_HAIR, 1.12f, 1.06f), new Look("woman_1", true, false, BUN, 1f, 1f),
			new Look("woman_2", true, false, SKIRT | BUN, 1.2f, 1.14f), new Look("woman_3", true, false, LONG_HAIR, 0.88f, 0.96f)};
	private static final Look[] OLD_MEN = {new Look("elder_man_0", false, true, CANE, 1f, 1.04f), new Look("elder_man_1", false, true, 0, 1f, 1f)};
	private static final Look[] OLD_WOMEN = {new Look("elder_woman_0", true, true, SKIRT | BUN, 0.9f, 1.04f), new Look("elder_woman_1", true, true, SKIRT | BUN | CANE, 0.84f, 1f)};
	private static final Look[] BOYS = {new Look("boy_0", false, false, 0), new Look("boy_1", false, false, 0)};
	private static final Look[] GIRLS = {new Look("girl_0", true, false, SKIRT | LONG_HAIR), new Look("girl_1", true, false, LONG_HAIR)};

	/** The turn of a man's sex when he is roused: out ahead of him and a little up. */
	public static final float ERECT = FolkPose.ERECT;
	/** Where a man's sex hangs from the pelvis, as it is built below. */
	private static final float SEX_Y = 3.1f, SEX_Z = -2f;
	/** Where the cheeks stand, and the turn of the bust and of the cheeks. */
	private static final float CHEEK_X = 2.05f, CHEEK_Y = 0.4f, CHEEK_Z = 0.6f, CHEEK_PITCH = 0.3f;
	private static final float BUST_X = 2f, BUST_Y = 1.4f, BUST_Z = -0.7f, BUST_PITCH = -0.25f, BUST_YAW = 0.06f;

	private final ModelPart pelvis;
	private final ModelPart rightForearm;
	private final ModelPart leftForearm;
	private final ModelPart rightShin;
	private final ModelPart leftShin;
	private final ModelPart bustRight;
	private final ModelPart bustLeft;
	private final ModelPart cheekRight;
	private final ModelPart cheekLeft;
	private final ModelPart cleft;
	private final ModelPart skirt;
	private final ModelPart bun;
	private final ModelPart longHair;
	private final ModelPart cane;
	private final ModelPart sex;
	private final ModelPart sac;

	public CitizenModel(ModelPart root) {
		super(root);
		this.pelvis = this.body.getChild("pelvis");
		this.bustRight = this.body.getChild("bust_right");
		this.bustLeft = this.body.getChild("bust_left");
		this.cheekRight = this.pelvis.getChild("cheek_right");
		this.cheekLeft = this.pelvis.getChild("cheek_left");
		this.cleft = this.pelvis.getChild("cleft");
		this.skirt = this.pelvis.getChild("skirt");
		this.sex = this.pelvis.getChild("sex");
		this.sac = this.pelvis.getChild("sac");
		this.rightForearm = this.rightArm.getChild("right_forearm");
		this.leftForearm = this.leftArm.getChild("left_forearm");
		this.rightShin = this.rightLeg.getChild("right_shin");
		this.leftShin = this.leftLeg.getChild("left_shin");
		this.bun = this.head.getChild("bun");
		this.longHair = this.head.getChild("long_hair");
		this.cane = this.rightForearm.getChild("cane");
		// Built at twice their size and drawn at half, so that their sheet is twice as fine as the body's
		for (ModelPart small : new ModelPart[] {this.sex, this.sac}) {
			small.xScale = 0.5f;
			small.yScale = 0.5f;
			small.zScale = 0.5f;
		}
		put(FolkRig.stand());
	}

	public static TexturedModelData data() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		ModelPartData head = root.addChild("head", ModelPartBuilder.create().uv(0, 0).cuboid(-4f, -8f, -4f, 8f, 8f, 8f), ModelTransform.NONE);
		root.addChild("hat", ModelPartBuilder.create().uv(32, 0).cuboid(-4f, -8f, -4f, 8f, 8f, 8f, new Dilation(0.5f)), ModelTransform.NONE);
		head.addChild("bun", ModelPartBuilder.create().uv(48, 36).cuboid(-2f, -7.5f, 3.6f, 4f, 4f, 2f), ModelTransform.NONE);
		head.addChild("long_hair", ModelPartBuilder.create().uv(0, 44).cuboid(-4f, 0f, 3.1f, 8f, 5f, 1f), ModelTransform.NONE);
		// The trunk: a chest, and the pelvis that hangs from its waist with the cheeks, the skirt and a man's sex
		ModelPartData body = root.addChild("body", ModelPartBuilder.create().uv(16, 16).cuboid(-4f, 0f, -2f, 8f, FolkRig.WAIST, 4f), ModelTransform.NONE);
		body.addChild("bust_right", ModelPartBuilder.create().uv(0, 36).cuboid(-2f, 0f, -3f, 4f, 4f, 3f, new Dilation(-0.05f)), ModelTransform.of(-BUST_X, BUST_Y, BUST_Z, BUST_PITCH, BUST_YAW, 0f));
		body.addChild("bust_left", ModelPartBuilder.create().uv(0, 36).mirrored().cuboid(-2f, 0f, -3f, 4f, 4f, 3f, new Dilation(-0.05f)), ModelTransform.of(BUST_X, BUST_Y, BUST_Z, BUST_PITCH, -BUST_YAW, 0f));
		ModelPartData pelvis = body.addChild("pelvis", ModelPartBuilder.create().uv(16, 28).cuboid(-4f, 0f, -2f, 8f, FolkRig.PELVIS_DEPTH, 4f), ModelTransform.pivot(0f, FolkRig.WAIST, 0f));
		// The cheeks stand out behind, further below than above, with the strip between them set back
		pelvis.addChild("cheek_right", ModelPartBuilder.create().uv(14, 36).cuboid(-2f, 0f, 0f, 4f, 4f, 3f, new Dilation(-0.1f)), ModelTransform.of(-CHEEK_X, CHEEK_Y, CHEEK_Z, CHEEK_PITCH, -0.08f, 0f));
		pelvis.addChild("cheek_left", ModelPartBuilder.create().uv(14, 36).mirrored().cuboid(-2f, 0f, 0f, 4f, 4f, 3f, new Dilation(-0.1f)), ModelTransform.of(CHEEK_X, CHEEK_Y, CHEEK_Z, CHEEK_PITCH, 0.08f, 0f));
		pelvis.addChild("cleft", ModelPartBuilder.create().uv(60, 36).cuboid(-0.5f, 0.4f, 1.1f, 1f, 3f, 1f), ModelTransform.NONE);
		pelvis.addChild("skirt", ModelPartBuilder.create().uv(20, 44).cuboid(-4f, 1.5f, -2f, 8f, 7f, 4f, new Dilation(0.55f)), ModelTransform.NONE);
		pelvis.addChild("sex", ModelPartBuilder.create().uv(30, 36).cuboid(-1f, 0f, -2f, 2f, 4f, 2f), ModelTransform.of(0f, SEX_Y, SEX_Z, FolkPose.HANGING, 0f, 0f));
		pelvis.addChild("sac", ModelPartBuilder.create().uv(38, 36).cuboid(-1.5f, 0.6f, -0.6f, 3f, 2f, 2f), ModelTransform.of(0f, SEX_Y, SEX_Z, FolkPose.HANGING, 0f, 0f));
		// Arms with an elbow and legs with a knee; the left of each is the right's, turned about
		ModelPartData rightArm = root.addChild("right_arm", ModelPartBuilder.create().uv(40, 16).cuboid(-3f, -2f, -2f, 4f, 7f, 4f), ModelTransform.pivot(-FolkRig.SHOULDER_X, FolkRig.SHOULDER_Y, 0f));
		ModelPartData rightForearm = rightArm.addChild("right_forearm", ModelPartBuilder.create().uv(40, 27).cuboid(-2f, 0f, -2f, 4f, 5f, 4f, new Dilation(-0.03f)), ModelTransform.pivot(-1f, FolkRig.UPPER_ARM, 0f));
		rightForearm.addChild("cane", ModelPartBuilder.create().uv(56, 16).cuboid(-0.5f, 0f, -0.5f, 1f, 13f, 1f), ModelTransform.pivot(0f, 4f, -1.5f));
		ModelPartData leftArm = root.addChild("left_arm", ModelPartBuilder.create().uv(40, 16).mirrored().cuboid(-1f, -2f, -2f, 4f, 7f, 4f), ModelTransform.pivot(FolkRig.SHOULDER_X, FolkRig.SHOULDER_Y, 0f));
		leftArm.addChild("left_forearm", ModelPartBuilder.create().uv(40, 27).mirrored().cuboid(-2f, 0f, -2f, 4f, 5f, 4f, new Dilation(-0.03f)), ModelTransform.pivot(1f, FolkRig.UPPER_ARM, 0f));
		ModelPartData rightLeg = root.addChild("right_leg", ModelPartBuilder.create().uv(0, 16).cuboid(-2f, 0f, -2f, 4f, 6f, 4f), ModelTransform.pivot(-FolkRig.HIP_X, FolkRig.HIP, 0f));
		rightLeg.addChild("right_shin", ModelPartBuilder.create().uv(0, 26).cuboid(-2f, 0f, -2f, 4f, 6f, 4f, new Dilation(-0.03f)), ModelTransform.pivot(0f, FolkRig.THIGH, 0f));
		ModelPartData leftLeg = root.addChild("left_leg", ModelPartBuilder.create().uv(0, 16).mirrored().cuboid(-2f, 0f, -2f, 4f, 6f, 4f), ModelTransform.pivot(FolkRig.HIP_X, FolkRig.HIP, 0f));
		leftLeg.addChild("left_shin", ModelPartBuilder.create().uv(0, 26).mirrored().cuboid(-2f, 0f, -2f, 4f, 6f, 4f, new Dilation(-0.03f)), ModelTransform.pivot(0f, FolkRig.THIGH, 0f));
		return TexturedModelData.of(data, 64, 64);
	}

	/** Who this villager is. */
	public static Look look(VillagerEntity villager) {
		int bits = dev.golfgti.village.Person.bits(villager);
		boolean female = (bits & 1) != 0;
		Look[] kind;
		if (villager.isBaby()) {
			kind = female ? GIRLS : BOYS;
		} else if ((bits >>> 1 & 0xFF) % 5 == 0) {
			kind = female ? OLD_WOMEN : OLD_MEN;
		} else {
			kind = female ? WOMEN : MEN;
		}
		return kind[(bits >>> 9 & 0xFF) % kind.length];
	}

	/** The pieces that are the trunk's, and are left out with it when it is not drawn. */
	public ModelPart[] trunk() {
		return new ModelPart[] {this.pelvis, this.bustRight, this.bustLeft, this.cheekRight, this.cheekLeft, this.cleft, this.skirt, this.sex, this.sac};
	}

	private static void set(ModelPart part, float[] joint) {
		part.pivotX = joint[0];
		part.pivotY = joint[1];
		part.pivotZ = joint[2];
		part.pitch = joint[3];
		part.yaw = joint[4];
		part.roll = joint[5];
	}

	/** Puts every joint where a rig has it. */
	public void put(float[] rig) {
		set(this.head, FolkRig.joint(rig, FolkRig.HEAD));
		this.hat.copyTransform(this.head);
		set(this.body, FolkRig.joint(rig, FolkRig.BODY));
		set(this.pelvis, FolkRig.joint(rig, FolkRig.PELVIS));
		set(this.rightArm, FolkRig.joint(rig, FolkRig.R_ARM));
		set(this.rightForearm, FolkRig.joint(rig, FolkRig.R_FORE));
		set(this.leftArm, FolkRig.joint(rig, FolkRig.L_ARM));
		set(this.leftForearm, FolkRig.joint(rig, FolkRig.L_FORE));
		set(this.rightLeg, FolkRig.joint(rig, FolkRig.R_LEG));
		set(this.rightShin, FolkRig.joint(rig, FolkRig.R_SHIN));
		set(this.leftLeg, FolkRig.joint(rig, FolkRig.L_LEG));
		set(this.leftShin, FolkRig.joint(rig, FolkRig.L_SHIN));
	}

	/**
	 * Shows what a grown one shows and the build it has: the bust of a woman, the cheeks and what lies between them of
	 * one bare, and a man's sex. A child shows none of that, bare or not.
	 */
	public void show(Look look, boolean grown, boolean bare, float sexTurn, float parted) {
		show(look, grown, bare, sexTurn, parted, Size.AVERAGE);
	}

	/** The same of a man whose sex is of this size: longer or shorter about the middle of it, thicker or slimmer, with a sac to match. */
	public void show(Look look, boolean grown, boolean bare, float sexTurn, float parted, Size size) {
		boolean nude = grown && bare;
		this.bustRight.visible = look.female() && grown;
		this.bustLeft.visible = this.bustRight.visible;
		this.cheekRight.visible = nude;
		this.cheekLeft.visible = nude;
		this.cleft.visible = nude;
		this.skirt.visible = look.has(SKIRT) && !bare;
		this.bun.visible = look.has(BUN);
		this.longHair.visible = look.has(LONG_HAIR);
		// A villager's own pose gives it a cane, after this; a player's bare body never has one
		this.cane.visible = false;
		this.sex.visible = !look.female() && nude;
		this.sac.visible = this.sex.visible;
		this.sex.pitch = sexTurn;
		float back = size.root();
		this.sex.pivotY = SEX_Y + back * (float) Math.cos(sexTurn);
		this.sex.pivotZ = SEX_Z + back * (float) Math.sin(sexTurn);
		this.sex.xScale = 0.5f * size.girth();
		this.sex.yScale = 0.5f * size.length() / Size.MID;
		this.sex.zScale = 0.5f * size.girth();
		this.sac.xScale = 0.5f * size.sac();
		this.sac.yScale = 0.5f * size.sac();
		this.sac.zScale = 0.5f * size.sac();
		float bust = grown ? look.bust() : 1f;
		for (ModelPart part : new ModelPart[] {this.bustRight, this.bustLeft}) {
			part.xScale = bust;
			part.yScale = bust;
			part.zScale = bust;
		}
		// Hips as wide as a build has them, but not into the arms that hang by them
		this.pelvis.xScale = grown ? 1f + 0.4f * (look.hips() - 1f) : 1f;
		this.pelvis.zScale = grown ? 0.5f + 0.5f * look.hips() : 1f;
		// The cheeks part as the hips are bent
		this.cheekRight.pivotX = -(CHEEK_X + 0.6f * parted);
		this.cheekLeft.pivotX = CHEEK_X + 0.6f * parted;
		this.cleft.pivotX = 0f;
	}

	/** A man's or woman's bare body is drawn without its head, for one that has a head of its own. */
	public void drawBody(MatrixStack matrices, VertexConsumer buffer, int light, int overlay) {
		drawBody(matrices, buffer, light, overlay, 0xFFFFFFFF);
	}

	/** The same, in a tint of the skin. */
	public void drawBody(MatrixStack matrices, VertexConsumer buffer, int light, int overlay, int color) {
		for (ModelPart part : new ModelPart[] {this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg}) {
			part.render(matrices, buffer, light, overlay, color);
		}
	}

	/** Only a man's sex and sac, hung or held out from where the pelvis is, over whatever else is drawn of the figure. */
	public void drawSex(MatrixStack matrices, VertexConsumer buffer, int light, int overlay, int color) {
		matrices.push();
		this.body.rotate(matrices);
		this.pelvis.rotate(matrices);
		this.sex.render(matrices, buffer, light, overlay, color);
		this.sac.render(matrices, buffer, light, overlay, color);
		matrices.pop();
	}

	@Override
	public void setArmAngle(Arm arm, MatrixStack matrices) {
		// What is held is in the hand, at the end of the forearm: turned about the elbow
		(arm == Arm.RIGHT ? this.rightArm : this.leftArm).rotate(matrices);
		matrices.translate(0f, FolkRig.UPPER_ARM / 16f, 0f);
		matrices.multiply(RotationAxis.POSITIVE_X.rotation((arm == Arm.RIGHT ? this.rightForearm : this.leftForearm).pitch));
		matrices.translate(0f, -FolkRig.UPPER_ARM / 16f, 0f);
	}

	@Override
	public void setAngles(VillagerEntity villager, float limbAngle, float limbDistance, float age, float headYaw, float headPitch) {
		put(FolkRig.stand());
		super.setAngles(villager, limbAngle, limbDistance, age, headYaw, headPitch);
		Look look = look(villager);
		boolean grown = !villager.isBaby();
		boolean afraid = Holdup.afraid(villager);
		boolean bare = Holdup.bare(villager);
		int pose = Intimacy.pose(villager);
		if (pose != 0) {
			// LovePose has it
			float[] rig = LovePose.rig(villager, FolkPose.scale(look.female(), look.elder()), age);
			put(rig);
			show(look, grown, bare, Intimacy.sexTurn(villager), parted(rig), Size.of(villager));
			this.cane.visible = false;
			return;
		}
		show(look, grown, bare, FolkPose.HANGING, 0f, Size.of(villager));
		this.cane.visible = look.has(CANE) && grown && !afraid;
		// A villager shakes its head at a trade it will not make
		this.head.roll = villager.getHeadRollingTimeLeft() > 0 ? 0.3f * MathHelper.sin(0.45f * age) : 0f;
		if (look.elder() && grown) {
			// Bent at the hips: they go back as the shoulders stay where they were
			this.body.pitch = 0.28f;
			this.body.pivotY = 0.5f;
			this.head.pivotY = 0.5f;
			this.rightArm.pivotY = 2.5f;
			this.leftArm.pivotY = 2.5f;
			this.rightLeg.pivotZ = 3.3f;
			this.leftLeg.pivotZ = 3.3f;
			this.head.pitch += 0.12f;
			if (this.cane.visible) {
				this.rightArm.pitch = -0.5f + this.rightArm.pitch * 0.25f;
				this.cane.pitch = -this.rightArm.pitch;
			}
		}
		if (afraid) {
			float shake = MathHelper.sin(age * 1.9f) * 0.05f;
			if (grown) {
				// Hands up
				this.rightArm.pitch = -2.85f + shake;
				this.leftArm.pitch = -2.85f - shake;
				this.rightArm.roll = -0.3f;
				this.leftArm.roll = 0.3f;
				this.rightForearm.pitch = -0.2f;
				this.leftForearm.pitch = -0.2f;
			} else {
				// A child hides its head in its arms
				this.rightArm.pitch = -2.5f + shake;
				this.leftArm.pitch = -2.5f - shake;
				this.rightArm.roll = 0.55f;
				this.leftArm.roll = -0.55f;
				this.head.pitch += 0.35f;
			}
			this.rightArm.yaw = 0f;
			this.leftArm.yaw = 0f;
			this.head.pitch += 0.15f;
			this.head.yaw += shake;
			this.body.yaw = shake * 0.6f;
		} else if (limbDistance > 0.01f && !villager.hasVehicle()) {
			walk(limbAngle, limbDistance);
		}
		if (villager.handSwingProgress > 0f && !afraid) {
			// A punch: the arm drawn back and driven out, the forearm after it, the shoulders into it
			float punch = MathHelper.sin(villager.handSwingProgress * MathHelper.PI);
			this.rightArm.pitch = -1.6f * punch;
			this.rightArm.yaw = 0.1f * punch;
			this.rightForearm.pitch = -0.5f * punch;
			this.body.yaw = -0.3f * punch;
		}
		this.hat.copyTransform(this.head);
	}

	/** Knees that give as a leg comes forward, and elbows that give with the arms. */
	private void walk(float limbAngle, float limbDistance) {
		float phase = limbAngle * 0.6662f;
		float amount = Math.min(1f, limbDistance * 1.4f);
		this.rightShin.pitch = 1.1f * amount * Math.max(0f, MathHelper.sin(phase));
		this.leftShin.pitch = 1.1f * amount * Math.max(0f, -MathHelper.sin(phase));
		this.rightForearm.pitch = -0.1f * amount - 0.6f * Math.max(0f, -this.rightArm.pitch);
		this.leftForearm.pitch = -0.1f * amount - 0.6f * Math.max(0f, -this.leftArm.pitch);
	}

	/** How far the cheeks are parted: as the hips are bent forward. */
	public static float parted(float[] rig) {
		return MathHelper.clamp(rig[FolkRig.HIP_P] - 0.3f, 0f, 1f);
	}
}
