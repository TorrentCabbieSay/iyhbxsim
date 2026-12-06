package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.village.Holdup;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.math.MathHelper;

/**
 * A villager as a person: a man, a woman, an old man or woman, a boy or a girl. Which one, and which of that
 * kind's skins, is told from the villager's own id, so it is the same for everyone and for good.
 */
public class CitizenModel extends BipedEntityModel<VillagerEntity> {
	public static final EntityModelLayer LAYER = new EntityModelLayer(GolfGti.id("citizen"), "main");

	private static final int SKIRT = 1;
	private static final int BUN = 2;
	private static final int LONG_HAIR = 4;
	private static final int CANE = 8;

	/** One look: its skin (tools/gen_citizens.py paints one of each name), and which of the extra boxes it shows. */
	public record Look(String skin, boolean female, boolean elder, int shows) {
		boolean has(int box) {
			return (this.shows & box) != 0;
		}
	}

	private static final Look[] MEN = {new Look("man_0", false, false, 0), new Look("man_1", false, false, 0), new Look("man_2", false, false, 0), new Look("man_3", false, false, 0)};
	private static final Look[] WOMEN = {new Look("woman_0", true, false, SKIRT | LONG_HAIR), new Look("woman_1", true, false, BUN),
			new Look("woman_2", true, false, SKIRT | BUN), new Look("woman_3", true, false, LONG_HAIR)};
	private static final Look[] OLD_MEN = {new Look("elder_man_0", false, true, CANE), new Look("elder_man_1", false, true, 0)};
	private static final Look[] OLD_WOMEN = {new Look("elder_woman_0", true, true, SKIRT | BUN), new Look("elder_woman_1", true, true, SKIRT | BUN | CANE)};
	private static final Look[] BOYS = {new Look("boy_0", false, false, 0), new Look("boy_1", false, false, 0)};
	private static final Look[] GIRLS = {new Look("girl_0", true, false, SKIRT | LONG_HAIR), new Look("girl_1", true, false, LONG_HAIR)};

	/** The turn of a man's sex when he is roused: out ahead of him and a little up. */
	public static final float ERECT = -1.9f;

	private final ModelPart bust;
	private final ModelPart skirt;
	private final ModelPart bun;
	private final ModelPart longHair;
	private final ModelPart cane;
	private final ModelPart sex;
	private final ModelPart sac;

	public CitizenModel(ModelPart root) {
		super(root);
		this.bust = this.body.getChild("bust");
		this.skirt = this.body.getChild("skirt");
		this.bun = this.head.getChild("bun");
		this.longHair = this.head.getChild("long_hair");
		this.cane = this.rightArm.getChild("cane");
		this.sex = this.body.getChild("sex");
		this.sac = this.body.getChild("sac");
	}

	public static TexturedModelData data() {
		ModelData data = BipedEntityModel.getModelData(Dilation.NONE, 0f);
		ModelPartData root = data.getRoot();
		ModelPartData body = root.getChild("body");
		body.addChild("bust", ModelPartBuilder.create().uv(0, 32).cuboid(-3f, 1.6f, -3.3f, 6f, 3f, 2f, new Dilation(-0.15f)), ModelTransform.NONE);
		body.addChild("skirt", ModelPartBuilder.create().uv(0, 38).cuboid(-4f, 9.5f, -2f, 8f, 7f, 4f, new Dilation(0.55f)), ModelTransform.NONE);
		// Built at twice its size and drawn at half, so that its sheet is twice as fine as the body's
		body.addChild("sex", ModelPartBuilder.create().uv(44, 32).cuboid(-1f, 0f, -2f, 2f, 4f, 2f)
				, ModelTransform.of(0f, 11.1f, -2f, 0.2f, 0f, 0f));
		body.addChild("sac", ModelPartBuilder.create().uv(44, 40).cuboid(-1.5f, 0.6f, -0.6f, 3f, 2f, 2f), ModelTransform.of(0f, 11.1f, -2f, 0.2f, 0f, 0f));
		ModelPartData head = root.getChild("head");
		head.addChild("bun", ModelPartBuilder.create().uv(24, 32).cuboid(-2f, -7.5f, 3.6f, 4f, 4f, 2f), ModelTransform.NONE);
		head.addChild("long_hair", ModelPartBuilder.create().uv(24, 40).cuboid(-4f, 0f, 3.1f, 8f, 5f, 1f), ModelTransform.NONE);
		root.getChild("right_arm").addChild("cane", ModelPartBuilder.create().uv(56, 16).cuboid(-0.5f, 0f, -0.5f, 1f, 13f, 1f), ModelTransform.pivot(-1f, 9f, -1.5f));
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

	@Override
	public void setAngles(VillagerEntity villager, float limbAngle, float limbDistance, float age, float headYaw, float headPitch) {
		super.setAngles(villager, limbAngle, limbDistance, age, headYaw, headPitch);
		Look look = look(villager);
		boolean grown = !villager.isBaby();
		boolean afraid = Holdup.afraid(villager);
		this.bust.visible = look.female() && grown;
		this.skirt.visible = look.has(SKIRT) && !Holdup.bare(villager);
		this.bun.visible = look.has(BUN);
		this.longHair.visible = look.has(LONG_HAIR);
		this.cane.visible = look.has(CANE) && grown && !afraid;
		this.sex.visible = !look.female() && grown && Holdup.bare(villager);
		this.sex.xScale = 0.5f;
		this.sex.yScale = 0.5f;
		this.sex.zScale = 0.5f;
		this.sex.pitch = dev.golfgti.village.Intimacy.roused(villager) ? ERECT : 0.2f;
		this.sac.visible = this.sex.visible;
		this.sac.xScale = 0.5f;
		this.sac.yScale = 0.5f;
		this.sac.zScale = 0.5f;
		if (dev.golfgti.village.Intimacy.pose(villager) != 0) {
			// LovePose has it
			this.cane.visible = false;
			this.head.roll = 0f;
			return;
		}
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
		}
		this.hat.copyTransform(this.head);
	}
}
