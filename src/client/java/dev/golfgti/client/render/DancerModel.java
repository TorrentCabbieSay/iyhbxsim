package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.village.DancerEntity;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.minecraft.util.math.MathHelper;

/**
 * A dancer at her pole: one hand up on it, the other out, stepping round it with her head thrown back. Slim
 * arms, a bust, and the hair of all four looks, of which only her own is shown.
 */
public class DancerModel extends BipedEntityModel<DancerEntity> {
	public static final EntityModelLayer LAYER = new EntityModelLayer(GolfGti.id("dancer"), "main");
	/** The hair boxes of each look, in the order of {@link DancerEntity#look()}. */
	private final ModelPart[][] hair;
	/** Those that hang, and so stay upright whatever the head does. */
	private final ModelPart[] hanging;

	public DancerModel(ModelPart root) {
		super(root);
		ModelPart fall = this.head.getChild("hair_fall");
		ModelPart ponytail = this.head.getChild("ponytail");
		ModelPart tailRight = this.head.getChild("tail_right");
		ModelPart tailLeft = this.head.getChild("tail_left");
		this.hair = new ModelPart[][] {
				{fall, this.head.getChild("lock_right"), this.head.getChild("lock_left")},
				{ponytail, this.head.getChild("knot")},
				{this.head.getChild("bob")},
				{tailRight, tailLeft},
		};
		this.hanging = new ModelPart[] {fall, ponytail, tailRight, tailLeft};
	}

	public static TexturedModelData data() {
		ModelData data = BipedEntityModel.getModelData(Dilation.NONE, 0.0f);
		ModelPartData root = data.getRoot();
		// Arms three wide instead of four, as on the slim player figure
		root.addChild(EntityModelPartNames.RIGHT_ARM, ModelPartBuilder.create().uv(40, 16).cuboid(-2.0f, -2.0f, -2.0f, 3.0f, 12.0f, 4.0f),
				ModelTransform.pivot(-5.0f, 2.0f, 0.0f));
		root.addChild(EntityModelPartNames.LEFT_ARM, ModelPartBuilder.create().uv(40, 16).mirrored().cuboid(-1.0f, -2.0f, -2.0f, 3.0f, 12.0f, 4.0f),
				ModelTransform.pivot(5.0f, 2.0f, 0.0f));
		ModelPartData body = root.getChild(EntityModelPartNames.BODY);
		// Tilted so the underside stands out further than the top, as a bust does
		body.addChild("bust_right", ModelPartBuilder.create().uv(0, 32).cuboid(-2.0f, 0.0f, -3.0f, 4.0f, 4.0f, 3.0f, new Dilation(-0.05f)),
				ModelTransform.of(-2.0f, 1.3f, -1.2f, -0.3f, 0.08f, 0f));
		body.addChild("bust_left", ModelPartBuilder.create().uv(16, 32).cuboid(-2.0f, 0.0f, -3.0f, 4.0f, 4.0f, 3.0f, new Dilation(-0.05f)),
				ModelTransform.of(2.0f, 1.3f, -1.2f, -0.3f, -0.08f, 0f));
		// The hair is anywhere on the lower sheet, which is strands all over
		ModelPartData head = root.getChild(EntityModelPartNames.HEAD);
		head.addChild("hair_fall", ModelPartBuilder.create().uv(0, 40).cuboid(-4.0f, 0.0f, 0.0f, 8.0f, 9.0f, 1.0f, new Dilation(0.2f)),
				ModelTransform.pivot(0.0f, -0.5f, 3.4f));
		head.addChild("lock_right", ModelPartBuilder.create().uv(20, 40).cuboid(-4.7f, -0.5f, -2.0f, 1.0f, 5.0f, 3.0f), ModelTransform.NONE);
		head.addChild("lock_left", ModelPartBuilder.create().uv(30, 40).cuboid(3.7f, -0.5f, -2.0f, 1.0f, 5.0f, 3.0f), ModelTransform.NONE);
		head.addChild("knot", ModelPartBuilder.create().uv(40, 40).cuboid(-1.0f, -8.0f, 3.6f, 2.0f, 2.0f, 2.0f), ModelTransform.NONE);
		head.addChild("ponytail", ModelPartBuilder.create().uv(0, 50).cuboid(-1.5f, 0.0f, 0.0f, 3.0f, 11.0f, 2.0f),
				ModelTransform.pivot(0.0f, -7.5f, 5.0f));
		head.addChild("bob", ModelPartBuilder.create().uv(32, 50).cuboid(-4.5f, 0.5f, 2.5f, 9.0f, 1.0f, 2.0f), ModelTransform.NONE);
		head.addChild("tail_right", ModelPartBuilder.create().uv(12, 50).cuboid(-2.0f, 0.0f, -1.0f, 2.0f, 10.0f, 2.0f),
				ModelTransform.pivot(-4.4f, -6.5f, 1.0f));
		head.addChild("tail_left", ModelPartBuilder.create().uv(22, 50).cuboid(0.0f, 0.0f, -1.0f, 2.0f, 10.0f, 2.0f),
				ModelTransform.pivot(4.4f, -6.5f, 1.0f));
		return TexturedModelData.of(data, 64, 64);
	}

	@Override
	public void setAngles(DancerEntity dancer, float limbAngle, float limbDistance, float age, float headYaw, float headPitch) {
		super.setAngles(dancer, 0f, 0f, age, 0f, 0f);
		float beat = age * 0.25f;
		float sway = MathHelper.sin(beat);
		// The pole is straight ahead: the right hand holds it above the head
		this.rightArm.pitch = -2.5f + 0.1f * sway;
		this.rightArm.yaw = -0.25f;
		this.rightArm.roll = 0f;
		this.leftArm.pitch = 0.3f * sway;
		this.leftArm.yaw = 0f;
		this.leftArm.roll = -1.1f - 0.35f * MathHelper.cos(beat);
		this.rightLeg.pitch = -0.55f * Math.max(0f, sway);
		this.leftLeg.pitch = -0.55f * Math.max(0f, -sway);
		this.rightLeg.roll = 0.06f;
		this.leftLeg.roll = -0.06f;
		this.head.pitch = -0.25f + 0.1f * MathHelper.cos(beat);
		this.head.yaw = 0.5f * MathHelper.sin(beat * 0.5f);
		this.hat.copyTransform(this.head);
		int look = dancer.look();
		for (int i = 0; i < this.hair.length; i++) {
			for (ModelPart part : this.hair[i]) {
				part.visible = i == look;
			}
		}
		// Hanging hair undoes the head's tilt and swings a little behind the beat
		float swing = 0.12f * MathHelper.sin(beat - 0.8f);
		for (ModelPart part : this.hanging) {
			part.pitch = -this.head.pitch + 0.1f + swing;
			part.roll = 0f;
		}
		this.hair[3][0].roll = 0.22f + 0.5f * swing;
		this.hair[3][1].roll = -0.22f + 0.5f * swing;
	}
}
