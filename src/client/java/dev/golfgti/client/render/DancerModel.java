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

/** A dancer at her pole: one hand up on it, the other out, stepping round it with her head thrown back. */
public class DancerModel extends BipedEntityModel<DancerEntity> {
	public static final EntityModelLayer LAYER = new EntityModelLayer(GolfGti.id("dancer"), "main");

	public DancerModel(ModelPart root) {
		super(root);
	}

	public static TexturedModelData data() {
		ModelData data = BipedEntityModel.getModelData(Dilation.NONE, 0.0f);
		ModelPartData body = data.getRoot().getChild(EntityModelPartNames.BODY);
		// Tilted so the underside stands out further than the top, as a bust does
		body.addChild("bust_right", ModelPartBuilder.create().uv(0, 32).cuboid(-2.0f, 0.0f, -3.0f, 4.0f, 4.0f, 3.0f, new Dilation(-0.05f)),
				ModelTransform.of(-2.0f, 1.3f, -1.2f, -0.3f, 0.08f, 0f));
		body.addChild("bust_left", ModelPartBuilder.create().uv(16, 32).cuboid(-2.0f, 0.0f, -3.0f, 4.0f, 4.0f, 3.0f, new Dilation(-0.05f)),
				ModelTransform.of(2.0f, 1.3f, -1.2f, -0.3f, -0.08f, 0f));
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
	}
}
